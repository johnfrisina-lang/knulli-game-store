# RetroBox for Android

RetroBox is being developed as the single Android hub for game discovery, recommendations, collection management, downloads and wireless installation to KNULLI handhelds.

The Android app brings the Discover project's recommendation engine and the KNULLI game inventory into the same workflow as the downloader and SFTP installer.

## Current scaffold

- Native Kotlin + Jetpack Compose Android project.
- Main sections: Collection, Discover, Find, Downloads, Install and Wishlist.
- Ten starter recommendations from the existing Discover export, each with a platform and rationale.
- Collection snapshot indicators based on the user's KNULLI exports: 2,547 unique title records, 2,991 edition/gamelist records and 32 platform identifiers (1 December 2026).
- Initial Anbernic connection form.

The ten recommendations are a UI seed, not the complete recommendation catalogue. The full game list is not yet embedded in the APK. It must be imported from the complete exports and reconciled with a live KNULLI inventory scan; the live handheld becomes authoritative after connection.

## Product and integration specification

See [DISCOVER_INTEGRATION.md](DISCOVER_INTEGRATION.md) for the complete Discover feature requirements, data provenance, recommendation rules, source/account requirements, install lifecycle and milestones.

## Transfer design

The planned device connection is SSH/SFTP over the local network:

1. Phone and handheld join the same Wi-Fi network.
2. User enables SSH in KNULLI and enters the handheld's address.
3. RetroBox authenticates using an explicitly configured credential or key.
4. App verifies the remote KNULLI filesystem and ROM root before writing.
5. User selects a game and confirms its platform/destination.
6. RetroBox transfers to a temporary filename/path, verifies the transfer, then renames into place.
7. App re-reads the KNULLI gamelists and refreshes the Android Collection.

No default password should be assumed or embedded. Credentials must be stored using Android Keystore-backed encryption. Host-key verification must be implemented; do not silently trust changed SSH host keys.

## Safety and compatibility requirements

- Never overwrite an existing game without explicit confirmation.
- Never delete or modify unrelated files.
- Do not assume a ROM folder layout: detect and let the user confirm it.
- Support pause/retry and interrupted-transfer recovery.
- Keep downloads separate from installation until the user confirms the destination.
- Preserve multi-file and multi-disc game structures.
- Only retrieve game files from sources the user is authorised to access.

## Build

Open this directory in Android Studio. Use JDK 17 and a compatible Android Gradle Plugin 8.7.x installation. GitHub Actions validates the debug APK build.

## Importing the existing collection

The Collection screen now has an Android document picker for the exported `KNULLI_Unique_Games.csv` file. Select that CSV from Downloads or another file provider. RetroBox parses the exported title, platform, genre, rating, artwork/video availability and edition-count fields, then makes the imported records searchable from Find.

The importer deliberately uses the deduplicated unique-games export (2,547 title records), not the 2,991 edition-level export. The edition-level file remains the source for later reconciliation and per-installation details. The CSV import is a baseline; a live handheld scan is still required to establish current installed status and play counts.

The import is currently in-memory for the app session. Persistent Room storage, artwork/video retrieval and live SFTP reconciliation are subsequent milestones.
