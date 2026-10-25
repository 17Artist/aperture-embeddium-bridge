// SPDX-License-Identifier: MIT
// Copyright (c) 2026 17Artist
package priv.seventeen.artist.aperture.api.settings;
/** Optional UI host metadata; the standalone screen remains usable without integrations. */
public interface VisualSettingsHost<S> {
  S parentScreen();
}
