# Download and installation design

## ScummVM destination

KNULLI's documented ScummVM layout is:

```
/userdata/roms/scummvm/<game-folder>/
    <game data files>
```

Keep each game's data files directly in its game folder. Do not add an extra nested directory level. After installation, refresh KNULLI's game list so its ScummVM integration detects the game.

The installer must create the per-game folder, safely extract the archive, validate expected game data files, and create or confirm the ScummVM launcher metadata only where required by KNULLI's documented auto-detection/manual setup. Never overwrite an existing game without confirmation. Install to a temporary staging directory first; move into the final folder only after extraction and validation succeed. On failure, remove the incomplete staging directory and preserve existing files.

## Source and ownership model

- Official freeware: only download from the publisher's or ScummVM's explicitly authorised distribution page.
- GOG: require a verified owned library entitlement and use a provider-approved authorisation/token flow. Never collect or store a GOG account password. Do not scrape authenticated browser sessions or bypass DRM.
- Other stores: implement separate source adapters only where official APIs or permitted account export/download mechanisms exist.
- Internet Archive: list only items with a clear rights basis; public availability alone is not proof of permission to download or redistribute.

## Installer pipeline

1. Resolve the selected title to a source adapter and exact downloadable asset.
2. Confirm the user's entitlement or the asset's authorised freeware status.
3. Display source, version, file size, destination, and required free space.
4. Download to a staging/cache folder with progress, cancellation, and retry.
5. Verify checksums/signatures where the source publishes them; otherwise perform archive integrity checks.
6. Extract supported formats safely, rejecting path traversal, symlinks escaping the staging root, and unexpected oversized expansion.
7. Validate game-specific ScummVM data files and compatibility metadata.
8. Install atomically to `/userdata/roms/scummvm/<game-folder>/`.
9. Refresh KNULLI's game list using a supported KNULLI mechanism, or show the exact manual refresh instruction if no stable command/API exists.
10. Record installed state and source metadata locally; never store provider passwords.

## Provider account settings

The UI may show provider connection status, but authentication must be implemented per provider. Prefer OAuth/device authorisation or official token-based flows. Store refresh/access tokens only in a private app configuration location with restrictive permissions; provide disconnect/revoke controls. If a provider has no supported consumer API for owned-game downloads, show a clear limitation rather than pretending the account is connected.

## Current implementation boundary

The current native build is a UI prototype. It has no downloader, archive extractor, entitlement check, persistent library, or provider authentication. The Install Game control must remain clearly marked as unavailable until the full pipeline is implemented and tested on the target KNULLI device.
