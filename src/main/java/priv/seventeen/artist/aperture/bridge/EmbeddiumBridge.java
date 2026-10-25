// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 17Artist
package priv.seventeen.artist.aperture.bridge;

import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import priv.seventeen.artist.aperture.bridge.geometry.GeometryBridge;
import priv.seventeen.artist.aperture.bridge.shader.TerrainBridge;

/** Optional application integration; the unconnected library remains usable. */
@Mod(EmbeddiumBridge.MOD_ID)
public final class EmbeddiumBridge {
    public static final String MOD_ID = "aperture_embeddium_bridge";

    public EmbeddiumBridge() {
        if (FMLEnvironment.dist != Dist.CLIENT || !ModList.get().isLoaded("aperture")) return;
        ClientRegistration.install();
        LogUtils.getLogger().info("Aperture Embeddium Bridge registered");
    }

    // Defer classes referring to Aperture until the optional application exists.
    private static final class ClientRegistration {
        static void install() {
            GeometryBridge.install();
            EmbeddiumSettingsBridge.install();
            TerrainBridge.install();
        }
    }
}
