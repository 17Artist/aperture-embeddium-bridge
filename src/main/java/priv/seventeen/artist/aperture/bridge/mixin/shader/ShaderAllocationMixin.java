// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.shader;
import me.jellysquid.mods.sodium.client.gl.shader.GlShader;
import org.lwjgl.opengl.GL20C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import priv.seventeen.artist.aperture.bridge.shader.CompileScope;
@Mixin(value=GlShader.class,remap=false)
public abstract class ShaderAllocationMixin {
    @Redirect(method="<init>",at=@At(value="INVOKE",target="Lorg/lwjgl/opengl/GL20C;glCreateShader(I)I"))
    private int aperture$allocation(int type){return CompileScope.shader(GL20C.glCreateShader(type));}
}
