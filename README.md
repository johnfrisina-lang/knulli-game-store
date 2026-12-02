# KNULLI Game Store — native SDL2 development build

**Visual reference:** v0.6 browser prototype. **Target:** Anbernic RG35XX H / KNULLI Scarab (H700, AArch64).

This repository contains a native C++17/SDL2 application source and an automated AArch64 build. The app does not require a browser. It renders at a 640×480 logical resolution, uses large high-contrast controls, and supports D-pad plus A/B controller input.

## Implemented
- 4:3 native UI with Amiga/C64 neon palette toggle.
- Platform → genre → recommended games → game details navigation.
- ScummVM is the only populated platform; other platform tiles clearly indicate that their catalogues are not connected.
- Twelve ScummVM genre categories, including point-and-click and graphic-adventure aggregate categories.
- Curated starter entries with official ScummVM or GOG source URLs.
- Controller input, keyboard fallback, and SDL URL-open action where the runtime supplies a URL handler.
- Scroll handling for longer game lists.

## Browser integration
- A **Settings → Web Browser** entry launches the independently installed Retsurf PortMaster browser.
- RetroBox releases SDL2 before launch and restores its window/controller when Retsurf exits.
- Retsurf remains an upstream dependency; it is not bundled or forked. Install it from its official PortMaster release.
- See [docs/RETSURF_INTEGRATION.md](docs/RETSURF_INTEGRATION.md) for setup and limitations.

## Not implemented
This is not yet a production game store. There is no online catalogue service, account/OAuth integration, box-art or screenshot provider, download manager, archive verification, ScummVM content installer, or persistent installed-games library. Commercial game files are not bundled. Source links do not automatically download or install games.

## Build
A push to `main` triggers GitHub Actions workflow **Build KNULLI ARM64 candidate**. The workflow compiles against Ubuntu's ARM64 SDL2 package and uploads a candidate ZIP. Download it from the completed workflow run's Artifacts section.

This is an AArch64 build candidate, not a KNULLI Scarab-certified executable. It may need rebuilding against the exact KNULLI toolchain/sysroot if the device's SDL2/glibc ABI differs.

See [BUILDING.md](BUILDING.md) and [docs/DEVICE_TEST.md](docs/DEVICE_TEST.md).