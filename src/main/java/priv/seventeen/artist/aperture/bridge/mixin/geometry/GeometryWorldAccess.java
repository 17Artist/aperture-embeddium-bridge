// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.bridge.mixin.geometry;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(value=SodiumWorldRenderer.class,remap=false)
public interface GeometryWorldAccess {
    @Accessor("renderSectionManager") RenderSectionManager aperture$sections();
}
