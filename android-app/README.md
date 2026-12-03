# RetroBox for Android

This is the Android-first direction for RetroBox. The existing KNULLI handheld application and related work remain in the repository unchanged; this app is being developed alongside them in `android-app/`.

## Product goal

Use an Android phone as the game discovery, download, library-management and installation hub for KNULLI handhelds, starting with the Anbernic RG35XX H.

## Initial implementation

The first scaffold establishes a native Kotlin + Jetpack Compose Android project and the five primary destinations:

- Library
- Discover
- Downloads
- Install
- Wishlist

The Install screen is currently a UI scaffold only. It does **not** connect to the handheld yet.

## Transfer design

The planned device connection is SSH/SFTP over the local network:

1. Phone and handheld join the same Wi-Fi network.
2. User enables SSH in KNULLI and enters the handheld's address.
3. RetroBox authenticates using an explicitly configured credential or key.
4. App verifies the remote KNULLI filesystem and ROM root before writing.
5. User selects a game and confirms its platform/destination.
6. RetroBox transfers to a temporary filename, verifies the transfer, then renames into place.
7. App reports success/failure and refreshes the library.

No default password should be assumed or embedded. Credentials must be stored using Android Keystore-backed encryption. Host-key verification must be implemented; do not silently trust changed SSH host keys.

## Safety and compatibility requirements

- Never overwrite an existing game without explicit confirmation.
- Never delete or modify unrelated files.
- Do not assume a ROM folder layout: detect and let the user confirm it.
- Support pause/retry and interrupted-transfer recovery.
- Keep downloads separate from installation until the user confirms the destination.
- Only index or retrieve game files from sources the user is authorised to access.
- Treat archives and disc images carefully; preserve multi-file game structures and provide platform-specific guidance.

## Milestones

1. Android project foundation and navigation (current scaffold).
2. Secure SSH/SFTP connection and remote filesystem inspection.
3. Safe file transfer, verification, retry and install queue.
4. Game catalogue and legal source integrations.
5. Metadata/artwork, wishlist and installed-library synchronisation.

## Build

Open this directory in Android Studio. Use JDK 17 and a compatible Android Gradle Plugin 8.7.x installation. The project currently has no Gradle wrapper checked in.
