// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.render;

/**
 * Protocol 4: borrowed GL resources, render thread only. Field texels are padded sparse pages;
 * lightPages is a world-addressed R16UI page table. Bounds use origin/size, offsets address the
 * repeating page table. Slots are 10-cube blocks arranged 16 by 16, with an 8-cube interior.
 */
public record RenderFrame(
    int protocol,
    boolean nativeActive,
    int lightTexture,
    boolean lightReady,
    int sizeX,
    int sizeY,
    int sizeZ,
    float originX,
    float originY,
    float originZ,
    int lensTexture,
    float wetness,
    float rainExposure,
    float rainClimate,
    boolean fogValid,
    float fogStart,
    float fogEnd,
    int fogShape,
    float fogRestricted,
    float[] fogColor,
    int glassColor,
    int glassDepth,
    boolean glassReady,
    float colorStrength,
    float[] glassRects,
    float[] glassTints,
    int offsetX,
    int offsetY,
    int offsetZ,
    int lightPages) {}
