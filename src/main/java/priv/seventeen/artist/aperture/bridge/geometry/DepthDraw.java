// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.bridge.geometry;

import java.nio.IntBuffer;
import java.util.*;
import me.jellysquid.mods.sodium.client.gl.attribute.GlVertexAttribute;
import me.jellysquid.mods.sodium.client.gl.device.RenderDevice;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.data.SectionRenderDataUnsafe;
import me.jellysquid.mods.sodium.client.render.chunk.region.RenderRegion;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkMeshAttribute;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.InventoryMenu;
import org.lwjgl.PointerBuffer;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainGeometryApi.*;
import priv.seventeen.artist.aperture.bridge.mixin.geometry.GeometryDeviceAccess;

/**
 * Original depth-only renderer over the host's documented attribute and slice accessors.
 * Owns only a VAO, generic quad index buffer, draw command arrays and two small programs.
 * Never installs its VAO/IBO into RenderRegion's main-renderer cache.
 */
final class DepthDraw implements AutoCloseable {
    record Result(int sections,int commands){}
    private static final int MAX_COMMANDS=RenderRegion.REGION_SIZE*7;
    private int vao,indexBuffer,indexCapacity,compactProgram,wideProgram;
    private IntBuffer counts,bases;
    private PointerBuffer offsets;
    private final Map<Integer,Map<String,Integer>> locations=new HashMap<>();
    Map<String,Object> resources(){
        return Map.of("vaos",vao==0?0:1,"buffers",indexBuffer==0?0:1,
                "programs",(compactProgram==0?0:1)+(wideProgram==0?0:1),"indexBytes",(long)indexCapacity*4,
                "commandCapacity",counts==null?0:MAX_COMMANDS);
    }
    static boolean supports(ChunkVertexType type){
        return type==ChunkMeshFormats.COMPACT||type==ChunkMeshFormats.VANILLA_LIKE;
    }
    Result draw(DepthView view,ChunkVertexType type,List<RenderSection> sections){
        if(!supports(type))throw new IllegalStateException("Unsupported terrain vertex format");
        try(State state=new State()){
            if(vao==0)vao=GL30.glGenVertexArrays();
            if(indexBuffer==0)indexBuffer=GL15.glGenBuffers();
            if(counts==null){
                counts=MemoryUtil.memAllocInt(MAX_COMMANDS);bases=MemoryUtil.memAllocInt(MAX_COMMANDS);
                offsets=MemoryUtil.memAllocPointer(MAX_COMMANDS);
            }
            boolean compact=type==ChunkMeshFormats.COMPACT;
            int program=compact?compactProgram:wideProgram;
            if(program==0){
                program=program(compact);
                if(compact)compactProgram=program;else wideProgram=program;
            }
            GL20.glUseProgram(program);GL30.glBindVertexArray(vao);
            priv.seventeen.artist.aperture.api.render.terrain.TerrainMotionApi.bind(program,view.originX(),view.originY(),view.originZ());
            matrix(program,"projection",view.projection());matrix(program,"modelView",view.modelView());
            GL20.glUniform1f(location(program,"positionScale"),type.getPositionScale());
            GL20.glUniform1f(location(program,"positionBias"),type.getPositionOffset());
            GL20.glUniform1f(location(program,"uvScale"),type.getTextureScale());
            if(view.clip()!=null){
                GL11.glEnable(GL30.GL_CLIP_DISTANCE0);
                GL20.glUniform4f(location(program,"clipPlane"),view.clip().x(),view.clip().y(),view.clip().z(),view.clip().w());
            }else{
                GL11.glDisable(GL30.GL_CLIP_DISTANCE0);
                GL20.glUniform4f(location(program,"clipPlane"),0,0,0,1);
            }
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,Minecraft.getInstance().getTextureManager().getTexture(InventoryMenu.BLOCK_ATLAS).getId());
            GL20.glUniform1i(location(program,"atlas"),0);
            GL11.glEnable(GL11.GL_DEPTH_TEST);GL11.glDepthMask(true);
            GL11.glDepthFunc(view.purpose()==Purpose.SHADOW?GL11.GL_LESS:GL11.GL_LEQUAL);
            GL11.glDisable(GL11.GL_CULL_FACE);GL11.glDisable(GL11.GL_SCISSOR_TEST);
            for(int i=0;i<4;i++)GL30.glColorMaski(i,false,false,false,false);
            Map<RenderRegion,List<RenderSection>> groups=new LinkedHashMap<>();
            for(RenderSection section:sections){
                groups.computeIfAbsent(section.getRegion(),r->new ArrayList<>()).add(section);
                if(section.getAnimatedSprites()!=null)for(var sprite:section.getAnimatedSprites())
                    me.jellysquid.mods.sodium.client.render.texture.SpriteUtil.markSpriteActive(sprite);
            }
            Set<RenderSection> rendered=Collections.newSetFromMap(new IdentityHashMap<>());
            int draws=0;
            for(TerrainRenderPass pass:new TerrainRenderPass[]{DefaultTerrainRenderPasses.SOLID,DefaultTerrainRenderPasses.CUTOUT}){
                GL20.glUniform1f(location(program,"cutoff"),pass==DefaultTerrainRenderPasses.SOLID?0:view.alphaCutoff());
                for(var group:groups.entrySet()){
                    var region=group.getKey();var resources=region.getResources();var storage=region.getStorage(pass);
                    if(resources==null||storage==null)continue;
                    counts.clear();bases.clear();offsets.clear();int largest=0;
                    for(RenderSection section:group.getValue()){
                        long ptr=storage.getDataPointer(section.getSectionIndex());
                        int mask=SectionRenderDataUnsafe.getSliceMask(ptr);
                        // All uploaded face slices. Main-camera face culling is invalid for this view.
                        for(int face=0;face<7;face++){
                            if((mask&(1<<face))==0)continue;
                            int count=SectionRenderDataUnsafe.getElementCount(ptr,face);
                            if(count<=0)continue;
                            counts.put(count);bases.put(SectionRenderDataUnsafe.getVertexOffset(ptr,face));offsets.put(0L);
                            largest=Math.max(largest,count);rendered.add(section);
                        }
                    }
                    int size=counts.position();if(size==0)continue;
                    ensureIndices(largest);
                    GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER,resources.getVertexBuffer().handle());
                    attribute(0,type.getVertexFormat().getAttribute(ChunkMeshAttribute.POSITION_MATERIAL_MESH));
                    attribute(1,type.getVertexFormat().getAttribute(ChunkMeshAttribute.BLOCK_TEXTURE));
                    attribute(2,type.getVertexFormat().getAttribute(ChunkMeshAttribute.LIGHT_TEXTURE));
                    GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER,indexBuffer);
                    GL20.glUniform3f(location(program,"regionOffset"),(float)(region.getOriginX()-view.originX()),
                            (float)(region.getOriginY()-view.originY()),(float)(region.getOriginZ()-view.originZ()));
                    counts.flip();bases.flip();offsets.flip();
                    GL32.glMultiDrawElementsBaseVertex(GL11.GL_TRIANGLES,counts,GL11.GL_UNSIGNED_INT,offsets,bases);
                    draws+=size;
                }
            }
            return new Result(rendered.size(),draws);
        }
    }
    private static void attribute(int index,GlVertexAttribute attribute){
        GL20.glEnableVertexAttribArray(index);
        if(attribute.isIntType())GL30.glVertexAttribIPointer(index,attribute.getCount(),attribute.getFormat(),attribute.getStride(),attribute.getPointer());
        else GL20.glVertexAttribPointer(index,attribute.getCount(),attribute.getFormat(),attribute.isNormalized(),attribute.getStride(),attribute.getPointer());
    }
    private void ensureIndices(int count){
        if(count<=indexCapacity)return;
        if(count>16_000_000)throw new IllegalStateException("Invalid quad index count");
        int capacity=Math.max(1536,indexCapacity);
        while(capacity<count)capacity*=2;
        capacity=(capacity+5)/6*6;
        IntBuffer data=MemoryUtil.memAllocInt(capacity);
        try{
            for(int q=0;q<capacity/6;q++){int v=q*4;data.put(v).put(v+1).put(v+2).put(v+2).put(v+3).put(v);}
            data.flip();GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER,indexBuffer);
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER,data,GL15.GL_STATIC_DRAW);indexCapacity=capacity;
        }finally{MemoryUtil.memFree(data);}
    }
    private int location(int program,String name){
        return locations.computeIfAbsent(program,key->new HashMap<>()).computeIfAbsent(name,key->GL20.glGetUniformLocation(program,key));
    }
    private void matrix(int program,String name,org.joml.Matrix4fc matrix){
        try(var stack=MemoryStack.stackPush()){GL20.glUniformMatrix4fv(location(program,name),false,matrix.get(stack.mallocFloat(16)));}
    }
    private static int program(boolean compact){
        String input=compact?"in uvec4 packedPosition;\nin vec2 texCoord;\nin ivec2 terrainLight;\n":
                "in vec3 packedPosition;\nin vec2 texCoord;\nin uint packedLight;\n";
        String vertex="""
                #version 150
                %s
                %s
                uniform mat4 projection,modelView;
                uniform vec3 regionOffset;
                uniform float positionScale,positionBias,uvScale;
                uniform vec4 clipPlane;
                out vec2 uv;
                void main(){
                    uint mesh=%s;
                    vec3 sectionOffset=16.0*vec3(float(mesh/32u),float(mesh%%4u),float((mesh/4u)%%8u));
                    vec3 localPosition=%s;
                    vec3 displaced=apFoliage(localPosition+sectionOffset+regionOffset,%s);
                    gl_Position=projection*modelView*vec4(displaced,1.0);
                    gl_ClipDistance[0]=dot(gl_Position,clipPlane);
                    uv=texCoord*uvScale;
                }
                """.formatted(input,priv.seventeen.artist.aperture.api.render.terrain.TerrainMotionApi.vertexLibrary(),compact?"packedPosition.w/256u":"(packedLight>>8u)&255u",
                        compact?"vec3(packedPosition.xyz)*positionScale+positionBias":"packedPosition",compact?"(terrainLight.y>>8)&251":"0");
        String fragment="""
                #version 150
                uniform sampler2D atlas;
                uniform float cutoff;
                in vec2 uv;
                void main(){if(cutoff>0.0 && texture(atlas,uv).a<cutoff)discard;}
                """;
        int v=0,f=0,p=0;
        try{
            v=compile(GL20.GL_VERTEX_SHADER,vertex);f=compile(GL20.GL_FRAGMENT_SHADER,fragment);
            p=GL20.glCreateProgram();GL20.glAttachShader(p,v);GL20.glAttachShader(p,f);
            GL20.glBindAttribLocation(p,0,"packedPosition");GL20.glBindAttribLocation(p,1,"texCoord");
            GL20.glBindAttribLocation(p,2,compact?"terrainLight":"packedLight");
            GL20.glLinkProgram(p);
            if(GL20.glGetProgrami(p,GL20.GL_LINK_STATUS)==0)throw new IllegalStateException(GL20.glGetProgramInfoLog(p));
            return p;
        }catch(RuntimeException e){if(p!=0)GL20.glDeleteProgram(p);throw e;}
        finally{if(v!=0)GL20.glDeleteShader(v);if(f!=0)GL20.glDeleteShader(f);}
    }
    private static int compile(int type,String text){
        int shader=GL20.glCreateShader(type);GL20.glShaderSource(shader,text);GL20.glCompileShader(shader);
        if(GL20.glGetShaderi(shader,GL20.GL_COMPILE_STATUS)==0){
            String error=GL20.glGetShaderInfoLog(shader);GL20.glDeleteShader(shader);throw new IllegalStateException(error);
        }return shader;
    }
    @Override public void close(){
        if(vao!=0)GL30.glDeleteVertexArrays(vao);if(indexBuffer!=0)GL15.glDeleteBuffers(indexBuffer);
        if(compactProgram!=0){priv.seventeen.artist.aperture.api.render.terrain.TerrainMotionApi.forget(compactProgram);GL20.glDeleteProgram(compactProgram);}
        if(wideProgram!=0){priv.seventeen.artist.aperture.api.render.terrain.TerrainMotionApi.forget(wideProgram);GL20.glDeleteProgram(wideProgram);}
        if(counts!=null)MemoryUtil.memFree(counts);if(bases!=null)MemoryUtil.memFree(bases);if(offsets!=null)MemoryUtil.memFree(offsets);
        counts=bases=null;offsets=null;vao=indexBuffer=indexCapacity=compactProgram=wideProgram=0;
        locations.clear();
    }
    /** Only the states touched by this isolated raw draw; no foreign state tracker is left stale. */
    private static final class State implements AutoCloseable {
        final boolean managed=MaintainedTerrainAccess.available()?MaintainedTerrainAccess.deviceActive()
                :((GeometryDeviceAccess)RenderDevice.INSTANCE).aperture$active();
        final int program=GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM),vao=GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        final int array=GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING),active=GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        final int depthFunc=GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        final boolean depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),depthMask=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final boolean cull=GL11.glIsEnabled(GL11.GL_CULL_FACE),scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        final boolean clip=GL11.glIsEnabled(GL30.GL_CLIP_DISTANCE0);
        final boolean[][] masks=new boolean[4][4];
        final int texture;
        State(){
            RenderDevice.INSTANCE.makeInactive();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);texture=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            try(var stack=MemoryStack.stackPush()){
                var mask=stack.malloc(4);
                for(int i=0;i<4;i++){GL30.glGetBooleani_v(GL11.GL_COLOR_WRITEMASK,i,mask);for(int c=0;c<4;c++)masks[i][c]=mask.get(c)!=0;}
            }
        }
        @Override public void close(){
            // makeActive invalidates the upload/VAO cache; restore raw bindings afterwards.
            if(managed)RenderDevice.INSTANCE.makeActive();
            GL20.glUseProgram(program);GL30.glBindVertexArray(vao);GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER,array);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);GL13.glActiveTexture(active);
            set(GL11.GL_DEPTH_TEST,depth);GL11.glDepthMask(depthMask);GL11.glDepthFunc(depthFunc);
            set(GL11.GL_CULL_FACE,cull);set(GL11.GL_SCISSOR_TEST,scissor);set(GL30.GL_CLIP_DISTANCE0,clip);
            for(int i=0;i<4;i++)GL30.glColorMaski(i,masks[i][0],masks[i][1],masks[i][2],masks[i][3]);
            com.mojang.blaze3d.vertex.BufferUploader.invalidate();
        }
        static void set(int cap,boolean enabled){if(enabled)GL11.glEnable(cap);else GL11.glDisable(cap);}
    }
}
