# Build notes

## Local Linux build

Requires CMake 3.16+, a C++17 compiler, pkg-config and SDL2 development files.

```sh
cmake -S . -B build -DCMAKE_BUILD_TYPE=Release
cmake --build build --parallel
```

## GitHub Actions AArch64 candidate

Pushing source changes to `main` triggers `.github/workflows/build-arm64.yml`.
It installs Ubuntu's ARM64 SDL2 development package and an AArch64 GNU compiler,
then uploads `knulli-game-store-arm64-candidate.zip` as a workflow artifact.

This confirms an AArch64 compile only. It does not prove that the executable is
ABI-compatible with KNULLI Scarab or that SDL can open the handheld's display
and controller devices. Hardware validation is still required.