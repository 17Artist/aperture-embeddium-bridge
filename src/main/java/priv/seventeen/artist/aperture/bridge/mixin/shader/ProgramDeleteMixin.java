// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.shader;
import me.jellysquid.mods.sodium.client.gl.shader.GlProgram;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainShaderApi;
@Mixin(value=GlProgram.class,remap=false)
public abstract class ProgramDeleteMixin {
    @Inject(method="delete",at=@At("HEAD"))
    private void aperture$forget(CallbackInfo ci){TerrainShaderApi.forget(((GlProgram<?>)(Object)this).handle());}
}
