// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.shader;
import me.jellysquid.mods.sodium.client.gl.shader.ShaderLoader;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import priv.seventeen.artist.aperture.bridge.shader.TerrainSourceAdapter;
@Mixin(value=ShaderLoader.class,remap=false)
public abstract class TerrainSourceMixin {
    @Inject(method="getShaderSource",at=@At("RETURN"),cancellable=true)
    private static void aperture$source(ResourceLocation name,CallbackInfoReturnable<String> cir){
        cir.setReturnValue(TerrainSourceAdapter.adapt(name,cir.getReturnValue()));
    }
}
