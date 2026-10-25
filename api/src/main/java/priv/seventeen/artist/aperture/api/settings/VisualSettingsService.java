// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.settings;

import java.util.*;

public final class VisualSettingsService {
  public record Option(
      String id,
      String translationKey,
      String group,
      double min,
      double max,
      double step,
      boolean toggle) {}

  public interface Provider {
    List<Option> options();

    Map<String, Double> values();

    Map<String, Double> preset(String name);

    void apply(Map<String, Double> values);
  }

  private static volatile Provider provider;

  public static Provider current() {
    return Objects.requireNonNull(provider, "Aperture settings are not ready");
  }

  public static void install(Provider value) {
    if (provider != null) throw new IllegalStateException("Already installed");
    provider = Objects.requireNonNull(value);
  }

  private VisualSettingsService() {}
}
