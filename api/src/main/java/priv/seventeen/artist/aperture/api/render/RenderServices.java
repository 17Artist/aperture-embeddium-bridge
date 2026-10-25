// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.render;

/** The API is MIT licensed; implementation is provided by the separately installed Aperture. */
public final class RenderServices {
  private static volatile RenderDataService service;

  public static RenderDataService current() {
    if (service == null) throw new IllegalStateException("Aperture render service is not ready");
    return service;
  }

  public static void install(RenderDataService value) {
    if (service != null) throw new IllegalStateException("Already installed");
    service = java.util.Objects.requireNonNull(value);
  }

  private RenderServices() {}
}
