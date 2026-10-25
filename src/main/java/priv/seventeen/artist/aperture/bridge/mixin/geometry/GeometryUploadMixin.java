// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.bridge.mixin.geometry;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import priv.seventeen.artist.aperture.bridge.geometry.GeometryBridge;
@Mixin(value=RenderSectionManager.class,remap=false)
abstract class GeometryUploadMixin {
    @Inject(method={"uploadChunks","destroy"},at=@At("HEAD"),require=1)
    private void aperture$invalidate(CallbackInfo ci){GeometryBridge.invalidate();}
}
