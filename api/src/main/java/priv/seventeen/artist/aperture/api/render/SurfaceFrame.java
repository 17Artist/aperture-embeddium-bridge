// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.render;

/** Read-only, borrowed data for native surface effects. GL names expire at reload. */
public record SurfaceFrame(
    boolean active,
    int weatherTexture,
    float originX,
    float originZ,
    float cameraY,
    float worldX,
    float worldZ,
    float time,
    float wetStrength,
    float waterStrength,
    float materialStrength,
    boolean opaqueReady,
    float[] rects,
    float[] types,
    float[] sky,
    float[] sun) {
  public static final SurfaceFrame EMPTY =
      new SurfaceFrame(
          false,
          0,
          0,
          0,
          0,
          0,
          0,
          0,
          0,
          0,
          0,
          false,
          new float[128],
          new float[32],
          new float[3],
          new float[] {0, 1, 0});
}
