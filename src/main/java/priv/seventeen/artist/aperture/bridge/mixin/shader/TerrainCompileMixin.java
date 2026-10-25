// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.shader;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.jellysquid.mods.sodium.client.gl.shader.GlProgram;
import me.jellysquid.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.shader.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import priv.seventeen.artist.aperture.bridge.shader.*;
@Mixin(value=ShaderChunkRenderer.class,remap=false)
public abstract class TerrainCompileMixin {
    @Shadow @Final private java.util.Map<ChunkShaderOptions,GlProgram<ChunkShaderInterface>> programs;
    @WrapOperation(method="compileProgram",at=@At(value="INVOKE",target="Lme/jellysquid/mods/sodium/client/render/chunk/ShaderChunkRenderer;createShader(Ljava/lang/String;Lme/jellysquid/mods/sodium/client/render/chunk/shader/ChunkShaderOptions;)Lme/jellysquid/mods/sodium/client/gl/shader/GlProgram;"))
    private GlProgram<ChunkShaderInterface> aperture$compile(ShaderChunkRenderer renderer,String path,
        ChunkShaderOptions options,Operation<GlProgram<ChunkShaderInterface>> original){
        if(!TerrainBridge.ready())return original.call(renderer,path,options);
        try(var scope=new CompileScope()){
            var result=original.call(renderer,path,options);scope.commit();return result;
        }catch(RuntimeException error){
            TerrainBridge.failure(error);
            // Previously compiled AP variants must not survive with stale enhanced uniforms.
            for(var cached:programs.values())cached.delete();
            programs.clear();
            // Known raw vertices still need lossless light-byte cleanup and brightness unpacking.
            // No AP optics or HDR outputs in this single native retry.
            try(var retry=new CompileScope()){
                var result=original.call(renderer,path,options);retry.commit();return result;
            }
        }
    }
}
