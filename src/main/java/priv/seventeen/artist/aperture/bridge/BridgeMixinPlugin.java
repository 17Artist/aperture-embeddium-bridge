// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 17Artist
package priv.seventeen.artist.aperture.bridge;

import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/** An absent application leaves the library's original behavior intact. */
public final class BridgeMixinPlugin implements IMixinConfigPlugin {
    private Boolean terrainApiPresent;
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) {
        if (mixin.contains(".mixin.geometry.") && hasTerrainApi()) return false;
        var list = LoadingModList.get();
        return list != null && list.getMods().stream()
                .anyMatch(mod -> mod.getModId().equals("aperture"));
    }
    private boolean hasTerrainApi() {
        if (terrainApiPresent == null) {
            try {
                // Inspect bytes only: loading a target here would precede Mixin transformation.
                MixinService.getService().getBytecodeProvider()
                        .getClassNode("org.embeddedt.embeddium.api.render.TerrainRenderAccess");
                terrainApiPresent = true;
            } catch (ClassNotFoundException | java.io.IOException absent) {
                terrainApiPresent = false;
            }
        }
        return terrainApiPresent;
    }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
