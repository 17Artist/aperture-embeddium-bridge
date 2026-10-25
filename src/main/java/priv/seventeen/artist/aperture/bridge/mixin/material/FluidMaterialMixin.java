// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.material;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.FluidRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import me.jellysquid.mods.sodium.client.world.WorldSlice;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainMaterialApi;
import priv.seventeen.artist.aperture.bridge.material.MaterialScope;
import priv.seventeen.artist.aperture.bridge.shader.TerrainBridge;

@Mixin(value=ChunkBuilderMeshingTask.class,remap=false)
public abstract class FluidMaterialMixin {
    @WrapOperation(method="execute",at=@At(value="INVOKE",target="Lme/jellysquid/mods/sodium/client/render/chunk/compile/pipeline/FluidRenderer;render(Lme/jellysquid/mods/sodium/client/world/WorldSlice;Lnet/minecraft/world/level/material/FluidState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lme/jellysquid/mods/sodium/client/render/chunk/compile/ChunkBuildBuffers;)V"))
    private void aperture$fluid(FluidRenderer renderer,WorldSlice world,FluidState state,BlockPos position,
        BlockPos offset,ChunkBuildBuffers buffers,Operation<Void> original){
        if(!TerrainBridge.installed()||buffers.getVertexType()!=ChunkMeshFormats.COMPACT){
            original.call(renderer,world,state,position,offset,buffers);return;
        }
        try(var scope=MaterialScope.open(TerrainMaterialApi.fluidFlags(state),1,true)){
            original.call(renderer,world,state,position,offset,buffers);
        }
    }
}
