// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.bridge.mixin.geometry;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainGeometryApi;
import priv.seventeen.artist.aperture.bridge.geometry.GeometryBridge;
@Mixin(value=SodiumWorldRenderer.class,remap=false)
abstract class GeometryReadyMixin {
    @Inject(method="setupTerrain",at=@At("RETURN"),require=1)
    private void aperture$ready(CallbackInfo ci){GeometryBridge.ready();TerrainGeometryApi.terrainReady();}
}
