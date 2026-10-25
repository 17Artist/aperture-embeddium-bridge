// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.render.terrain;

import java.util.Map;
import java.util.List;
import java.util.Objects;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

/**
 * Optional terrain GPU geometry service. Render-thread only. No renderer implementation types,
 * native pointers or buffer ownership cross this boundary. Installing a service does not change
 * Aperture's mode. A lease is valid only until the next terrain upload/reload/world transition.
 */
public final class TerrainGeometryApi {
    public enum Purpose { SHADOW, REFLECTION_OCCLUSION }
    public enum Validity { COMPLETE, INCOMPLETE, UNAVAILABLE }
    public record Bounds(double minX,double minY,double minZ,double maxX,double maxY,double maxZ) {
        public Bounds {
            if(!Double.isFinite(minX)||!Double.isFinite(minY)||!Double.isFinite(minZ)
                    ||!Double.isFinite(maxX)||!Double.isFinite(maxY)||!Double.isFinite(maxZ)
                    ||minX>maxX||minY>maxY||minZ>maxZ)throw new IllegalArgumentException("Invalid bounds");
        }
        public boolean intersects(Bounds b) {
            return minX<b.maxX&&maxX>b.minX&&minY<b.maxY&&maxY>b.minY&&minZ<b.maxZ&&maxZ>b.minZ;
        }
    }
    /** Matrices consume positions relative to origin. Clip is a homogeneous clip-space plane. */
    public record DepthView(Purpose purpose,Matrix4fc projection,Matrix4fc modelView,
            double originX,double originY,double originZ,Bounds bounds,Vector4fc clip,
            float alphaCutoff,int sectionBudget) {
        public DepthView {
            Objects.requireNonNull(purpose);Objects.requireNonNull(bounds);
            projection=new Matrix4f(Objects.requireNonNull(projection));
            modelView=new Matrix4f(Objects.requireNonNull(modelView));
            clip=clip==null?null:new Vector4f(clip);
            if(!Double.isFinite(originX)||!Double.isFinite(originY)||!Double.isFinite(originZ)
                    ||!Float.isFinite(alphaCutoff)||alphaCutoff<0||alphaCutoff>1
                    ||sectionBudget<1||sectionBudget>65536)throw new IllegalArgumentException("Invalid depth view");
        }
    }
    public record Coverage(Validity validity,int readySections,int uncertainSections,String reason) {
        public boolean complete(){return validity==Validity.COMPLETE;}
    }
    public record DrawResult(boolean drawn,int sections,int drawCommands,Coverage coverage) {}
    public interface FrameLease extends AutoCloseable {
        Coverage coverage(Bounds required);
        /** Existing host metadata only, for the caller's independent block-entity caster pass. */
        default List<net.minecraft.world.level.block.entity.BlockEntity> blockEntities(){return List.of();}
        /** Draws into the caller's current framebuffer, preserving its GL state; never clears it. */
        DrawResult drawDepth();
        @Override void close();
    }
    public interface Provider {
        String id();
        boolean available();
        FrameLease prepare(DepthView request);
        Map<String,Object> status();
        /** Release auxiliary resources only. The provider never owns the main terrain meshes. */
        void release();
    }
    private static volatile Provider provider;
    private static Runnable readyListener=()->{};
    public static synchronized void install(Provider value){
        Objects.requireNonNull(value);
        if(provider!=null&&provider!=value)throw new IllegalStateException("Terrain provider already installed");
        provider=value;
    }
    public static Provider provider(){return provider;}
    public static boolean installed(){return provider!=null;}
    public static Map<String,Object> status(){return provider==null?Map.of("installed",false):provider.status();}
    public static void onTerrainReady(Runnable listener){readyListener=Objects.requireNonNull(listener);}
    /** Host calls after the current frame's terrain uploads, before its first terrain draw. */
    public static void terrainReady(){readyListener.run();}
    public static void release(){Provider value=provider;if(value!=null)value.release();}
    private TerrainGeometryApi(){}
}
