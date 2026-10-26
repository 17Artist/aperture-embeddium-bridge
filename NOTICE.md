# Notices

Copyright © 2026 17Artist.

Aperture Embeddium Bridge is distributed under LGPL-3.0-only. The complete
GPLv3 and LGPLv3 texts are in `COPYING` and `COPYING.LESSER`.

Bridge source and build instructions: https://github.com/17Artist/aperture-embeddium-bridge
Bridge issue tracker: https://github.com/17Artist/aperture-embeddium-bridge/issues
When redistributing this bridge, supply its matching complete source
archive or an equally accessible download of the corresponding revision,
including the build scripts, Gradle wrapper and supplied MIT API sources.

This module uses and adapts the interfaces of Embeddium 0.3.31 for Minecraft
1.20.1. Embeddium is based on Sodium and contains additional components with
their own notices. Their original notices accompany the corresponding source
and separately distributed binary.

- Embeddium: https://github.com/FiniteReality/embeddium
- Gene Fork maintenance branch: https://github.com/17Artist/embeddium/tree/1.20.1
- Inspected source revision: `87d1a75aecc230a25a1c152df8fbd7d2ca8bd2fd`
- Embeddium license: LGPL-3.0-only.
- Complete source files in the supplied Aperture render and settings SDK: MIT,
  including method bodies and compiled forms. Private renderer implementations
  outside those SDK source paths are not covered by that grant.

The bridge does not include Aperture implementation code. Its runtime
connection uses Aperture's published interface declarations. The bridge can
be replaced independently by an interface-compatible modified build.

When redistributing Embeddium itself, retain its complete notices and make its
corresponding source available under its license. Supplying only this bridge's
source does not fulfill the source obligations for Embeddium.

Upstream credits retained from Embeddium 0.3.31: embeddedt; JellySquid and the
CaffeineMC team (Sodium); Asek3 (initial Forge port); XFactHD; Pepper;
CelestialAbyss and input-Here (logo). These credits do not imply endorsement.
Embeddium's README, license files and per-component notices are authoritative
for those works. The FSF copyright in COPYING is for the license text itself.
