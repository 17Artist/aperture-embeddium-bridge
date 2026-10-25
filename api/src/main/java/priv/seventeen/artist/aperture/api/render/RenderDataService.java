// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.render;

/** Exchanges numeric snapshots and plain context values. Never transfers source or callbacks. */
public interface RenderDataService {
  void context(RenderRequest request);
  RenderFrame frame();
  default SurfaceFrame surface() { return SurfaceFrame.EMPTY; }
}
