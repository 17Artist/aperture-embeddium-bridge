// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.shader;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.jellysquid.mods.sodium.client.gl.device.CommandList;
import me.jellysquid.mods.sodium.client.render.chunk.*;
import me.jellysquid.mods.sodium.client.render.chunk.lists.ChunkRenderListIterable;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import me.jellysquid.mods.sodium.client.render.viewport.CameraTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainShaderApi;
@Mixin(value=RenderSectionManager.class,remap=false)
public abstract class TerrainDrawScopeMixin {
    @WrapOperation(method="renderLayer",at=@At(value="INVOKE",target="Lme/jellysquid/mods/sodium/client/render/chunk/ChunkRenderer;render(Lme/jellysquid/mods/sodium/client/render/chunk/ChunkRenderMatrices;Lme/jellysquid/mods/sodium/client/gl/device/CommandList;Lme/jellysquid/mods/sodium/client/render/chunk/lists/ChunkRenderListIterable;Lme/jellysquid/mods/sodium/client/render/chunk/terrain/TerrainRenderPass;Lme/jellysquid/mods/sodium/client/render/viewport/CameraTransform;)V"))
    private void aperture$scope(ChunkRenderer renderer,ChunkRenderMatrices matrices,CommandList commands,
        ChunkRenderListIterable lists,TerrainRenderPass pass,CameraTransform camera,Operation<Void> original){
        try{original.call(renderer,matrices,commands,lists,pass,camera);}
        finally{TerrainShaderApi.unbind();}
    }
}
