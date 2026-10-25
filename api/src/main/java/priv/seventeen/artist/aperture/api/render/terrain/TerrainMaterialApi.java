// SPDX-License-Identifier: MIT
package priv.seventeen.artist.aperture.api.render.terrain;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Version 1 material service. Safe for mesh worker threads. No renderer implementation types.
 * Light words retain all eight low light-coordinate bits; high bytes carry ambient and material.
 */
public final class TerrainMaterialApi {
    public interface Backend {
        int blockFlags(BlockState state);
        int fluidFlags(FluidState state);
        boolean translucent(BlockState state);
    }
    private static volatile Backend backend;
    public static void installBackend(Backend value) { backend = java.util.Objects.requireNonNull(value); }
    public static int blockFlags(BlockState state) { var b=backend;return b==null?0:b.blockFlags(state); }
    public static int fluidFlags(FluidState state) { var b=backend;return b==null?0:b.fluidFlags(state); }
    public static boolean translucent(BlockState state) { var b=backend;return b!=null&&b.translucent(state); }
    /** Ambient 1..255 marks a managed vertex. Zero is reserved for an untouched foreign vertex. */
    public static int encodeLight(int original,int ambient,int material) {
        return (original&0x00ff00ff)|((ambient&255)<<8)|((material&255)<<24);
    }
    private TerrainMaterialApi() {}
}
