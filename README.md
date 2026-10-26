# Aperture Embeddium Bridge

Embeddium integration for Aperture on Minecraft 1.20.1 and Forge 47.3.0+.

[Source code](https://github.com/17Artist/aperture-embeddium-bridge) · [Issue tracker](https://github.com/17Artist/aperture-embeddium-bridge/issues)

The bridge connects terrain materials, foliage motion, secondary depth views and video options.
Embeddium continues to own terrain compilation and ordinary draw submission.

## Installation

Place the bridge, Embeddium 0.3.31 (or Gene Fork) and Aperture 3.4.1+ in the client's `mods` directory.
The bridge is inactive when Aperture is absent. Removing the bridge leaves
Embeddium usable; Aperture reports the unavailable integration.

Interface-compatible modified bridge and Embeddium builds may replace the
installed JARs. There is no binary hash or signature restriction. Retain a
compatible version identifier and mod ID so Forge can resolve dependencies.
Do not install two copies of the same mod.

## Build

Use JDK 17:

```sh
./gradlew build
```

The public MIT API source under `api/` supplies the compile-time contract.
It is excluded from the bridge runtime JAR. Building the bridge does not require
the private Aperture source. Gradle resolves Minecraft Forge, Embeddium and
MixinExtras; Embeddium supplies MixinExtras at runtime.

Gene Fork's public terrain API is bound once at initialization. On API v1 builds,
five legacy geometry access/lifetime Mixins are disabled. Official 0.3.31 retains
the original compatibility path. Terrain materials and shader integration remain
in this bridge; no fork implementation classes are bundled in it.

## Source distribution

The public source repository is [https://github.com/17Artist/aperture-embeddium-bridge](https://github.com/17Artist/aperture-embeddium-bridge).
Distribute each release JAR with its matching source archive, or provide
an equally accessible download of that exact source revision. The source
archive includes the build scripts, Gradle wrapper and compile-only API.
The current default branch may differ from an installed release.

## License

LGPL-3.0-only. See [COPYING.LESSER](COPYING.LESSER), [COPYING](COPYING) and
[NOTICE.md](NOTICE.md). The API source retains its separate MIT license.

Embeddium-specific integration is maintained here. Aperture's interface
implementation and visual algorithms remain in Aperture.
