// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.shader;
import me.jellysquid.mods.sodium.client.gl.shader.GlProgram;
import me.jellysquid.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.shader.ChunkShaderInterface;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainShaderApi;
import priv.seventeen.artist.aperture.bridge.shader.TerrainBridge;
@Mixin(value=ShaderChunkRenderer.class,remap=false)
public abstract class TerrainProgramMixin {
    @Shadow protected GlProgram<ChunkShaderInterface> activeProgram;
    @Inject(method="begin",at=@At("HEAD"))
    private void aperture$prepare(TerrainRenderPass pass,CallbackInfo ci){
        if(TerrainBridge.ready())TerrainShaderApi.beforePass(pass==DefaultTerrainRenderPasses.TRANSLUCENT);
    }
    @Inject(method="begin",at=@At("RETURN"))
    private void aperture$bind(TerrainRenderPass pass,CallbackInfo ci){
        if(TerrainBridge.ready()){
            TerrainShaderApi.bind(activeProgram.handle(),pass==DefaultTerrainRenderPasses.TRANSLUCENT);
            TerrainBridge.programBound();
        }
    }
    @Inject(method="end",at=@At("HEAD"))
    private void aperture$unbind(TerrainRenderPass pass,CallbackInfo ci){
        if(TerrainBridge.installed())TerrainShaderApi.unbind();
    }
}
