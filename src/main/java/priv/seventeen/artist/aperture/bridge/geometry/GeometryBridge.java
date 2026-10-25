// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.bridge.geometry;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainGeometryApi;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainGeometryApi.*;
import priv.seventeen.artist.aperture.bridge.mixin.geometry.GeometrySectionsAccess;
import priv.seventeen.artist.aperture.bridge.mixin.geometry.GeometryWorldAccess;

/**
 * Indexed, read-only access to meshes which Embeddium already compiled and uploaded.
 * No meshing jobs, world-block traversal, main-view visibility mutation, or mesh copies.
 */
public final class GeometryBridge implements Provider {
    private static final GeometryBridge INSTANCE=new GeometryBridge();
    private final DepthDraw renderer=new DepthDraw();
    private long generation,queries,draws,commands;
    private boolean terrainReady;
    private String reason="not_ready";
    private int uncertain,readyCount;
    public static void install(){MaintainedTerrainAccess.install();TerrainGeometryApi.install(INSTANCE);}
    public static void invalidate(){INSTANCE.generation++;INSTANCE.terrainReady=false;}
    public static void ready(){INSTANCE.terrainReady=true;}
    @Override public String id(){return "embeddium-geometry";}
    private static RenderSectionManager manager(){
        if(MaintainedTerrainAccess.available())return MaintainedTerrainAccess.manager();
        SodiumWorldRenderer world=SodiumWorldRenderer.instanceNullable();
        return world==null?null:((GeometryWorldAccess)world).aperture$sections();
    }
    @Override public boolean available(){
        return terrainReady&&Minecraft.getInstance().level!=null&&manager()!=null;
    }
    @Override public FrameLease prepare(DepthView request){
        RenderSystem.assertOnRenderThread();queries++;
        var mc=Minecraft.getInstance();var manager=manager();
        if(!terrainReady||mc.level==null||manager==null)return unavailable(request,"terrain_not_ready");
        if(!DepthDraw.supports(manager.getVertexType()))return unavailable(request,"unsupported_vertex_format");
        Matrix4f mvp=new Matrix4f(request.projection()).mul(request.modelView());
        FrustumIntersection frustum=new FrustumIntersection(mvp);
        Vector4f clip=request.clip()==null?null:new Matrix4f(mvp).transpose().transform(new Vector4f(request.clip()));
        Bounds bounds=request.bounds();
        int minX=section(bounds.minX()),maxX=section(bounds.maxX());
        int minZ=section(bounds.minZ()),maxZ=section(bounds.maxZ());
        // Outside the dimension's build height is proven absent, not an unloaded occluder.
        int minY=Math.max(section(bounds.minY()),mc.level.getMinSection());
        int maxY=Math.min(section(bounds.maxY()),mc.level.getMaxSection()-1);
        if(maxY<minY)return new Lease(request,manager,generation,List.of(),List.of(),null);
        long cells=(long)(maxX-minX+1)*(maxY-minY+1)*(maxZ-minZ+1);
        if(cells<0||cells>65536)return unavailable(request,"query_budget");
        List<RenderSection> present=new ArrayList<>();
        List<Bounds> missing=new ArrayList<>();
        int accepted=0;
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++)for(int y=minY;y<=maxY;y++){
            double wx=x*16.0,wy=y*16.0,wz=z*16.0;
            float rx=(float)(wx-request.originX()),ry=(float)(wy-request.originY()),rz=(float)(wz-request.originZ());
            if(!frustum.testAab(rx,ry,rz,rx+16,ry+16,rz+16))continue;
            if(clip!=null&&clip.x*(clip.x>=0?rx+16:rx)+clip.y*(clip.y>=0?ry+16:ry)
                    +clip.z*(clip.z>=0?rz+16:rz)+clip.w<0)continue;
            if(++accepted>request.sectionBudget())return unavailable(request,"section_budget");
            RenderSection s=MaintainedTerrainAccess.available()?MaintainedTerrainAccess.section(manager,x,y,z)
                    :((GeometrySectionsAccess)manager).aperture$section(x,y,z);
            boolean pending=s!=null&&((s.getPendingUpdate()!=null&&!s.getPendingUpdate().isSort())
                    ||s.getBuildCancellationToken()!=null);
            boolean dynamic=s!=null&&(nonempty(s.getCulledBlockEntities())||nonempty(s.getGlobalBlockEntities()));
            if(s==null||s.isDisposed()||!s.isBuilt()||pending||dynamic){
                missing.add(new Bounds(wx,wy,wz,wx+16,wy+16,wz+16));
            }
            if(s==null||s.isDisposed()||!s.isBuilt())continue;
            // A built section without geometry is a proven empty occluder. No block queries needed.
            // Pending/BE uncertainty does not erase already uploaded static walls from shadows.
            // Mirrors separately reject actors whose corridors intersect those uncertain sections.
            present.add(s);
        }
        readyCount=present.size();uncertain=missing.size();reason=missing.isEmpty()?"complete":"partial";
        return new Lease(request,manager,generation,present,missing,null);
    }
    private static boolean nonempty(Object[] array){return array!=null&&array.length!=0;}
    private static int section(double coordinate){return (int)Math.floor(coordinate/16.0);}
    private FrameLease unavailable(DepthView view,String why){
        reason=why;readyCount=uncertain=0;
        return new Lease(view,null,generation,List.of(),List.of(),why);
    }
    private final class Lease implements FrameLease {
        final DepthView view;
        final RenderSectionManager manager;
        final long epoch;
        final List<RenderSection> sections;
        final List<Bounds> missing;
        final String unavailable;
        final List<BlockEntity> blockEntities;
        boolean closed;
        Lease(DepthView view,RenderSectionManager manager,long epoch,List<RenderSection> sections,List<Bounds> missing,String unavailable){
            this.view=view;this.manager=manager;this.epoch=epoch;this.sections=sections;this.missing=missing;this.unavailable=unavailable;
            Set<BlockEntity> blocks=new LinkedHashSet<>();
            for(RenderSection section:sections){
                if(section.getCulledBlockEntities()!=null)Collections.addAll(blocks,section.getCulledBlockEntities());
                if(section.getGlobalBlockEntities()!=null)Collections.addAll(blocks,section.getGlobalBlockEntities());
            }
            if(manager!=null&&view.purpose()==Purpose.SHADOW)for(RenderSection section:manager.getSectionsWithGlobalEntities())
                if(section.getGlobalBlockEntities()!=null)Collections.addAll(blocks,section.getGlobalBlockEntities());
            blockEntities=List.copyOf(blocks);
        }
        @Override public List<BlockEntity> blockEntities(){return stale()?List.of():blockEntities;}
        private boolean stale(){return closed||epoch!=generation||manager!=GeometryBridge.manager()||!terrainReady;}
        @Override public Coverage coverage(Bounds required){
            if(unavailable!=null||stale())return new Coverage(Validity.UNAVAILABLE,0,0,unavailable!=null?unavailable:"stale_lease");
            if(required.minX()<view.bounds().minX()||required.minY()<view.bounds().minY()||required.minZ()<view.bounds().minZ()
                    ||required.maxX()>view.bounds().maxX()||required.maxY()>view.bounds().maxY()||required.maxZ()>view.bounds().maxZ())
                return new Coverage(Validity.UNAVAILABLE,0,0,"outside_request");
            int count=0;for(Bounds b:missing)if(b.intersects(required))count++;
            return new Coverage(count==0?Validity.COMPLETE:Validity.INCOMPLETE,sections.size(),count,count==0?"complete":"uncertain_occluders");
        }
        @Override public DrawResult drawDepth(){
            RenderSystem.assertOnRenderThread();Coverage coverage=coverage(view.bounds());
            if(coverage.validity()==Validity.UNAVAILABLE)return new DrawResult(false,0,0,coverage);
            // An upload cannot interleave on this render thread. Validate object lifetime nevertheless.
            for(RenderSection s:sections)if(s.isDisposed())return new DrawResult(false,0,0,new Coverage(Validity.UNAVAILABLE,0,0,"disposed_section"));
            DepthDraw.Result result;
            try{result=renderer.draw(view,manager.getVertexType(),sections);}
            catch(RuntimeException failure){renderer.close();reason="depth_failed:"+failure.getClass().getSimpleName();throw failure;}
            draws++;commands+=result.commands();
            return new DrawResult(true,result.sections(),result.commands(),coverage);
        }
        @Override public void close(){closed=true;}
    }
    @Override public Map<String,Object> status(){
        return Map.ofEntries(Map.entry("installed",true),Map.entry("id",id()),Map.entry("available",available()),
                Map.entry("access",MaintainedTerrainAccess.available()?"terrain_api_v1":"legacy_mixins"),
                Map.entry("reason",reason),Map.entry("generation",generation),Map.entry("queries",queries),
                Map.entry("draws",draws),Map.entry("commands",commands),Map.entry("readySections",readyCount),
                Map.entry("uncertainSections",uncertain),Map.entry("resources",renderer.resources()));
    }
    @Override public void release(){
        RenderSystem.assertOnRenderThread();generation++;terrainReady=false;renderer.close();reason="released";
    }
    private GeometryBridge(){}
}
