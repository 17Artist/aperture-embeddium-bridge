// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.render;

public record RenderRequest(
    int protocol,
    boolean shadersActive,
    boolean coloredField,
    boolean lensFilm,
    boolean terrainAdapter,
    String packName) {}
