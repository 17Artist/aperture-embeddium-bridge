// SPDX-License-Identifier: LGPL-3.0-only
package priv.seventeen.artist.aperture.bridge.mixin.shader;
import me.jellysquid.mods.sodium.client.gl.shader.GlProgram;
import org.lwjgl.opengl.GL20C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import priv.seventeen.artist.aperture.bridge.shader.CompileScope;
@Mixin(value=GlProgram.Builder.class,remap=false)
public abstract class ProgramAllocationMixin {
    @Redirect(method="<init>",at=@At(value="INVOKE",target="Lorg/lwjgl/opengl/GL20C;glCreateProgram()I"))
    private int aperture$allocation(){return CompileScope.program(GL20C.glCreateProgram());}
}
