// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.bridge.geometry;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSection;
import me.jellysquid.mods.sodium.client.render.chunk.RenderSectionManager;
import priv.seventeen.artist.aperture.api.render.terrain.TerrainGeometryApi;

/**
 * Binds the fork's public versioned API once. Keeping this optional avoids a compile/runtime
 * dependency on the fork: official Embeddium continues to use the existing Mixin adapter.
 * No private reflection, per-section lookup, or reflective invocation argument arrays.
 */
final class MaintainedTerrainAccess {
    private static final String API = "org.embeddedt.embeddium.api.render.TerrainRenderAccess";
    private static MethodHandle manager, section, active;
    private static AutoCloseable subscription;
    private static boolean installed;

    static boolean install() {
        if (installed) return true;
        final Class<?> api;
        try { api = Class.forName(API); }
        catch (ClassNotFoundException absent) { return false; }
        try {
            var lookup = MethodHandles.publicLookup();
            var version = lookup.findStatic(api, "apiVersion", MethodType.methodType(int.class));
            if ((int) version.invokeExact() != 1) throw new IllegalStateException("Unsupported terrain API");
            manager = lookup.findStatic(api, "manager", MethodType.methodType(RenderSectionManager.class));
            section = lookup.findStatic(api, "section", MethodType.methodType(RenderSection.class,
                    RenderSectionManager.class, int.class, int.class, int.class));
            active = lookup.findStatic(api, "deviceActive", MethodType.methodType(boolean.class));
            var listen = lookup.findStatic(api, "listen", MethodType.methodType(AutoCloseable.class,
                    Runnable.class, Runnable.class));
            Runnable invalidated = GeometryBridge::invalidate;
            Runnable prepared = () -> { GeometryBridge.ready(); TerrainGeometryApi.terrainReady(); };
            subscription = (AutoCloseable) listen.invokeExact(invalidated, prepared);
            installed = true;
            return true;
        } catch (Throwable failure) { throw failure(failure); }
    }

    static boolean available() { return installed; }
    static RenderSectionManager manager() {
        try { return (RenderSectionManager) manager.invokeExact(); }
        catch (Throwable failure) { throw failure(failure); }
    }
    static RenderSection section(RenderSectionManager owner, int x, int y, int z) {
        try { return (RenderSection) section.invokeExact(owner, x, y, z); }
        catch (Throwable failure) { throw failure(failure); }
    }
    static boolean deviceActive() {
        try { return (boolean) active.invokeExact(); }
        catch (Throwable failure) { throw failure(failure); }
    }
    private static RuntimeException failure(Throwable cause) {
        if (cause instanceof Error error) throw error;
        if (cause instanceof RuntimeException runtime) return runtime;
        return new IllegalStateException("Terrain API invocation failed", cause);
    }
    private MaintainedTerrainAccess() {}
}
