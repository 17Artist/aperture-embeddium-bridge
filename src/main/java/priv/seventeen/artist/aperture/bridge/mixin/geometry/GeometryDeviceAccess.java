// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.bridge.mixin.geometry;
import me.jellysquid.mods.sodium.client.gl.device.GLRenderDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(value=GLRenderDevice.class,remap=false)
public interface GeometryDeviceAccess {
    @Accessor("isActive") boolean aperture$active();
}
