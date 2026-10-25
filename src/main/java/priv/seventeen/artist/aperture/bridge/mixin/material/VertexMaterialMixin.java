// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.material;
import me.jellysquid.mods.sodium.client.render.chunk.terrain.material.Material;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.builder.ChunkMeshBufferBuilder;
import me.jellysquid.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import priv.seventeen.artist.aperture.bridge.material.MaterialScope;
@Mixin(value=ChunkMeshBufferBuilder.class,remap=false)
public abstract class VertexMaterialMixin {
    @Inject(method="push",at=@At("HEAD"))
    private void aperture$encode(ChunkVertexEncoder.Vertex[] vertices,Material material,CallbackInfo ci){
        MaterialScope.encode(vertices);
    }
}
