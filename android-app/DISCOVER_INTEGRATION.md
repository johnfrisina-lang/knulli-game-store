# Discover integration specification

## Product direction

RetroBox for Android is the single user-facing hub for the complete game lifecycle:

**Discover → evaluate → find a source → download → verify → install over Wi-Fi → synchronise the handheld library.**

The Discover project is not a separate product or a replacement for the Android installer. Its recommendation engine, game catalogue, inventory and play-history signals become core RetroBox services.

## Current collection snapshot

Source exports in the user's Library, generated 1 December 2026:

- `KNULLI_Installed_Editions.csv`: 2,991 detected edition/gamelist records across 32 platform identifiers.
- `KNULLI_Unique_Games.csv`: 2,547 deduplicated title records.
- `KNULLI_First_Recommendations.csv`: 10 initial recommendations with platform, ownership, rationale and metadata.
- The installed-editions export contains 2,919 distinct platform/title pairs; duplicate gamelist records and non-game entries need reconciliation rather than silent deletion.

This is a dated baseline, not a claim about the handheld's live state. On first successful connection, the Android app must read the live KNULLI gamelists and reconcile them with the baseline. The live handheld inventory becomes authoritative; the baseline remains useful for restoring metadata and preserving history. The app must never overwrite or remove existing ROMs during reconciliation.

### Platform coverage in the baseline

`snes`, `mame`, `nes`, `gb`, `mastersystem`, `megadrive`, `ports`, `msx1`, `pico8`, `psx`, `virtualboy`, `dos`, `gba`, `naomi`, `dreamcast`, `n64`, `psp`, `nds`, `sega32x`, `scummvm`, `xash3d_fwgs`, `saturn`, `devilutionx`, `emulators`, `pygame`, `prboom`, `pcengine`, `c64`, `mrboom`, `cannonball`, `odcommander`, `sdlpop`.

Do not limit discovery or recommendation logic to popular consoles. Preserve obscure systems and ports where metadata and source availability can be established.

## Recommendation engine requirements

- Cover every supported platform/system in the user's collection, including obscure systems.
- Balance the user's demonstrated taste with broad critical/game quality; do not recommend only one genre.
- Strong narrative, adventure, point-and-click, science-fiction, RPG/action-RPG, stealth and survival-horror are useful affinity signals, not hard genre restrictions.
- Use play history, playcount, last-played data, explicit likes/dislikes and completed/played status to personalise ranking.
- `Grim Fandango` is already played and must not be presented as an unplayed recommendation.
- Recommend both installed games and games not currently owned. Label ownership/installation status clearly.
- Every recommendation needs a concise, specific explanation of why it was selected.
- Include artwork/screenshots and gameplay videos where available.
- Support feedback signals (interested, not interested, played, completed, favourite) to improve ranking.
- Keep catalogue and recommendations current when online; cache the catalogue and recommendation results for offline browsing.

## Unified Android navigation

1. **Discover** — personalised recommendations with reasons, ownership, media and actions.
2. **Find** — search by title, platform, genre and catalogue/source; show free and paid options with source and price.
3. **Collection** — live installed inventory, platform filters, play history and metadata.
4. **Downloads** — queue, progress, pause/retry, integrity checks and extracted-file staging.
5. **Install** — connected handheld, destination preview, transfer queue and sync status.
6. **Wishlist** — saved games with free/paid source availability and installed status.

Use large touch targets, simple navigation, a restrained 16-bit retro visual language and readable phone layouts. Avoid making the app a general-purpose file manager.

## End-to-end install lifecycle

- Resolve a selected title to a specific platform, edition and legitimate source.
- Display source, price, ownership/account requirement, file format and expected destination before download.
- Require explicit confirmation before any paid purchase or download requiring payment.
- Download to phone staging storage; support resume/retry and verify hashes when supplied by the source.
- Safely inspect/extract archives; preserve multi-disc and multi-file structures (including ScummVM game folders).
- Discover the connected KNULLI ROM root and platform folder mappings rather than assuming paths.
- Preview the target path and detect duplicates before transfer.
- Transfer with SFTP to a temporary name/path, verify byte count/hash, then atomically rename into place.
- Never overwrite or delete an existing game without explicit confirmation.
- Refresh/re-read the KNULLI gamelist after installation and reconcile the Android Collection.
- For ScummVM, preserve the expected folder-per-game structure (historically `/userdata/roms/scummvm/<game-folder>/`); validate the actual device layout before writing.

## Sources and account integrations

- Search lawful freeware, open-source releases, public-domain releases and stores where the user owns the game.
- GOG and other account integrations must use supported authorisation flows; do not scrape credentials or bypass DRM.
- Clearly distinguish free, paid, already-owned and unavailable results.
- Respect source terms, regional availability and copyright. Do not imply that a game's presence in a search result means it is authorised for download.

## Architecture

- Android native app: Kotlin + Jetpack Compose.
- Local catalogue, inventory, preferences and queue: Room.
- Network refresh and durable downloads: WorkManager.
- Handheld transfer: SSH/SFTP with host-key verification and Android Keystore-backed credentials.
- Repository/domain layer separates catalogue providers, recommendation ranking, local collection, downloads and device sync.
- A provider adapter interface allows source integrations to be added without coupling the UI to one store.
- Keep an offline cache and clearly display the last successful catalogue/device sync time.

## Milestones

1. Android shell + integrated Discover screens and collection baseline (in progress).
2. Secure SFTP connect, live inventory scan and reconciliation.
3. Searchable collection and local recommendation engine backed by the full inventory/play history.
4. Source adapters and legal download workflows.
5. Verified install pipeline, artwork/metadata refresh and robust sync.
6. User testing on the Android phone and RG35XX H; produce a signed installable APK only after CI passes.

## Data provenance and implementation note

The 2,991/2,547 figures above come from the user's exported KNULLI data, not a live scan performed by RetroBox. The app scaffold currently contains the ten starter recommendation records and collection snapshot figures for UI prototyping. The full current game list must be populated from the live handheld scan and/or a proper import of the complete CSV exports; do not claim the full 2,547-title catalogue is already embedded in the APK.
