// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.material;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import me.jellysquid.mods.sodium.client.model.light.data.QuadLightData;
import me.jellysquid.mods.sodium.client.model.quad.BakedQuadView;
import me.jellysquid.mods.sodium.client.model.quad.properties.ModelQuadFlags;
import me.jellysquid.mods.sodium.client.SodiumClientMod;
import net.caffeinemc.mods.sodium.api.util.NormI8;
import me.jellysquid.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import me.jellysquid.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.*;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.*;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.embeddedt.embeddium.render.chunk.ChunkColorWriter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainMaterialApi;
import priv.seventeen.artist.aperture.bridge.material.MaterialScope;
import priv.seventeen.artist.aperture.bridge.shader.TerrainBridge;

@Mixin(value=BlockRenderer.class,remap=false)
public abstract class BlockMaterialMixin {
    @WrapOperation(method="renderQuadList",at=@At(value="INVOKE",target="Lme/jellysquid/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderer;writeGeometry(Lme/jellysquid/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderContext;Lme/jellysquid/mods/sodium/client/render/chunk/compile/buffers/ChunkModelBuilder;Lnet/minecraft/world/phys/Vec3;Lme/jellysquid/mods/sodium/client/render/chunk/terrain/material/Material;Lme/jellysquid/mods/sodium/client/model/quad/BakedQuadView;[ILme/jellysquid/mods/sodium/client/model/light/data/QuadLightData;)V"))
    private void aperture$quad(BlockRenderer renderer,BlockRenderContext context,ChunkModelBuilder builder,
        Vec3 offset,Material material,BakedQuadView quad,int[] colors,QuadLightData light,Operation<Void> original){
        if(!TerrainBridge.installed()){original.call(renderer,context,builder,offset,material,quad,colors,light);return;}
        for(int i=0;i<4;i++)if((colors[i]>>>24)!=255||(quad.getColor(i)>>>24)!=255){
            original.call(renderer,context,builder,offset,material,quad,colors,light);return;
        }
        float shade;
        if((quad.getFlags()&ModelQuadFlags.IS_VANILLA_SHADED)==0&&SodiumClientMod.options().quality.useQuadNormalsForShading){
            int normal=quad.getModFaceNormal();
            shade=context.localSlice().getShade(NormI8.unpackX(normal),NormI8.unpackY(normal),NormI8.unpackZ(normal),quad.hasShade());
        }else shade=context.localSlice().getShade(quad.getLightFace(),quad.hasShade());
        try(var scope=MaterialScope.open(TerrainMaterialApi.blockFlags(context.state()),
                shade,false)){
            original.call(renderer,context,builder,offset,material,quad,colors,light);
        }
    }
    @Redirect(method="writeGeometry",at=@At(value="INVOKE",target="Lorg/embeddedt/embeddium/render/chunk/ChunkColorWriter;writeColor(IF)I"))
    private int aperture$color(ChunkColorWriter writer,int color,float brightness){
        return MaterialScope.current()==null?writer.writeColor(color,brightness):MaterialScope.rawColor(color,brightness);
    }
    @Redirect(method="renderModel",at=@At(value="INVOKE",target="Lme/jellysquid/mods/sodium/client/render/chunk/terrain/material/DefaultMaterials;forRenderLayer(Lnet/minecraft/client/renderer/RenderType;)Lme/jellysquid/mods/sodium/client/render/chunk/terrain/material/Material;"))
    private Material aperture$route(RenderType layer,BlockRenderContext context,ChunkBuildBuffers buffers){
        return TerrainBridge.ready()&&buffers.getVertexType()==ChunkMeshFormats.COMPACT&&TerrainMaterialApi.translucent(context.state())?
            DefaultMaterials.TRANSLUCENT:DefaultMaterials.forRenderLayer(layer);
    }
}
