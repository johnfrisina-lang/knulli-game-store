# RetroBox + Retsurf browser integration

## Design

RetroBox remains the native C++17/SDL2 front end and game-store shell. Retsurf
remains an independently maintained browser executable built on Servo. This
repository does not copy, fork, or bundle Retsurf's source or binary.

The browser is launched from **Settings → Web Browser**. RetroBox locates the
PortMaster launcher in this order:

1. The executable path in `RETROBOX_RETSURF_LAUNCHER`, if set.
2. `Retsurf.sh` beside the RetroBox PortMaster launcher (the normal shared
   `/roms/ports/` layout).
3. `/roms/ports/Retsurf.sh`.
4. `/roms/ports/retsurf.sh`.

RetroBox releases its SDL window and controller before starting Retsurf, waits
for the browser to exit, then recreates its SDL window/controller and resumes.
This avoids two applications competing for the handheld display and input.

## Device setup

1. Install RetroBox from its release package into the KNULLI `SHARE/roms/ports/`
   folder as described in [INSTALL.txt](../packaging/INSTALL.txt).
2. Install the official **Retsurf PortMaster package** from its upstream
   release page: https://github.com/mxmgorin/retsurf/releases/latest
3. Keep the default PortMaster layout, with `Retsurf.sh` in `roms/ports/`
   and the `retsurf/` data/binary directory beside it.
4. Start RetroBox → Settings → Web Browser.

If Retsurf is installed elsewhere, set `RETROBOX_RETSURF_LAUNCHER` to the
absolute path of its executable launcher in the RetroBox launch environment.

## Downloads and game staging

Retsurf's PortMaster launcher stores browser downloads in the Retsurf port's
own `downloads/` directory. RetroBox does not yet import, classify, verify,
extract, or install those files. That is a separate next phase: add a staging
screen that scans the Retsurf download folder, displays file type and source,
requires confirmation for paid/commercial content, and only then copies
supported game data into a user-selected platform folder.

Do not assume that a downloaded archive is a playable game. The installer
must validate format, required files, platform compatibility and available
storage before changing the games library.

## Current limitations

- The browser is not embedded in the RetroBox SDL window; it is a coordinated
  external application with a return-to-RetroBox flow.
- Retsurf/Servo is still evolving and some modern websites are unsupported.
- Streaming services requiring DRM or Media Source Extensions are not expected
  to work.
- This integration has not yet been hardware-tested on the user's RG35XX H.
- The RetroBox build workflow currently produces an Ubuntu ARM64 SDL2 candidate;
  it is not yet a KNULLI-specific sysroot build.

## Upstream project and licence

Retsurf upstream: https://github.com/mxmgorin/retsurf

Retsurf is distributed under GPL-3.0-or-later with additional terms in its
NOTICE and trademark policy. Install and update it from the upstream PortMaster
package. Do not repackage its binaries or branding as RetroBox-owned assets.
