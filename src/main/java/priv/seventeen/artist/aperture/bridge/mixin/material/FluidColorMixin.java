// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.material;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.jellysquid.mods.sodium.client.model.color.ColorProvider;
import me.jellysquid.mods.sodium.client.model.light.LightPipeline;
import me.jellysquid.mods.sodium.client.model.quad.ModelQuadView;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.FluidRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.builder.ChunkMeshBufferBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import me.jellysquid.mods.sodium.client.world.WorldSlice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import org.embeddedt.embeddium.render.chunk.ChunkColorWriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import priv.seventeen.artist.aperture.bridge.material.MaterialScope;

@Mixin(value=FluidRenderer.class,remap=false)
public abstract class FluidColorMixin {
    @WrapOperation(method="updateQuad",at=@At(value="INVOKE",target="Lme/jellysquid/mods/sodium/client/model/color/ColorProvider;getColors(Lme/jellysquid/mods/sodium/client/world/WorldSlice;Lnet/minecraft/core/BlockPos;Ljava/lang/Object;Lme/jellysquid/mods/sodium/client/model/quad/ModelQuadView;[I)V"))
    private void aperture$checkTint(ColorProvider<FluidState> provider,WorldSlice world,BlockPos pos,Object state,
        ModelQuadView quad,int[] colors,Operation<Void> original){
        original.call(provider,world,pos,state,quad,colors);
        var scope=MaterialScope.current();
        if(scope!=null){scope.tintSupported=true;for(int color:colors)if((color>>>24)!=255){scope.tintSupported=false;break;}}
    }
    @WrapOperation(method="writeQuad",at=@At(value="INVOKE",target="Lme/jellysquid/mods/sodium/client/render/chunk/vertex/builder/ChunkMeshBufferBuilder;push([Lme/jellysquid/mods/sodium/client/render/chunk/vertex/format/ChunkVertexEncoder$Vertex;Lme/jellysquid/mods/sodium/client/render/chunk/terrain/material/Material;)V"))
    private void aperture$nativeQuad(ChunkMeshBufferBuilder builder,ChunkVertexEncoder.Vertex[] vertices,Material material,Operation<Void> original){
        var scope=MaterialScope.current();
        if(scope==null){original.call(builder,vertices,material);return;}
        boolean previous=scope.managed;
        scope.managed=scope.tintSupported;
        try{original.call(builder,vertices,material);}finally{scope.managed=previous;}
    }
    @Inject(method="updateQuad",at=@At("HEAD"))
    private void aperture$shade(ModelQuadView quad,WorldSlice world,BlockPos pos,LightPipeline light,
        Direction direction,float brightness,ColorProvider<FluidState> provider,FluidState state,CallbackInfo ci){
        var scope=MaterialScope.current();
        // Use the vanilla contract without resolving optional Fabric interfaces on WorldSlice.
        if(scope!=null)scope.shade=Math.max(.01f,
            ((BlockAndTintGetter)world).getShade(direction,false)*brightness);
    }
    @Redirect(method="updateQuad",at=@At(value="INVOKE",target="Lorg/embeddedt/embeddium/render/chunk/ChunkColorWriter;writeColor(IF)I"))
    private int aperture$color(ChunkColorWriter writer,int color,float brightness){
        var scope=MaterialScope.current();
        return scope==null||!scope.tintSupported?writer.writeColor(color,brightness):MaterialScope.rawColor(color,brightness);
    }
}
