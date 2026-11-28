# KNULLI Game Store

Native-first game catalogue and launcher for KNULLI handhelds, targeting the Anbernic RG35XX H (H700).

## Status

This repository is the project source and build pipeline. A successful CI build produces an ARM64 Linux candidate; it is **not automatically certified for KNULLI Scarab**. Test on-device before treating a build as a release.

The v0.6 browser prototype is the visual reference. Keep its layout and interaction model stable: large controls, simple navigation, 4:3 640x480 target, retro 16-bit aesthetic.

## Build

The GitHub Actions workflow `Build ARM64` builds the SDL2 application for a generic AArch64 Linux target and uploads a zip artifact. Runtime ABI and SDL dependencies must be validated against the target KNULLI image.

## Install layout (after compatibility validation)

```
/userdata/roms/ports/
  KNULLI Game Store.sh
  knulli-game-store/
    knulli-game-store
    assets/
```

## Current scope

- Native SDL2 UI skeleton and controller navigation.
- Seed catalogue for ScummVM point-and-click titles.
- Source URLs only; no copyrighted game files are bundled.
- No store account, payment, DRM bypass, or unauthorised download functionality.

See [BUILDING.md](BUILDING.md) and [docs/DEVICE_TEST.md](docs/DEVICE_TEST.md).