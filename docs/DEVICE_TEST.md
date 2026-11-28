# RG35XX H device test checklist

Record the exact KNULLI Scarab build/date before testing. The GitHub Actions
binary is an Ubuntu ARM64 candidate, not an exact KNULLI sysroot build.

- [ ] Extract under SHARE/roms/ports/ and verify launcher/executable permissions.
- [ ] Ports entry appears in EmulationStation.
- [ ] App starts without black screen or missing-library error.
- [ ] 640x480 logical layout scales correctly on the panel.
- [ ] D-pad moves across platform and genre buttons.
- [ ] A selects; B/Escape returns to the previous screen.
- [ ] ScummVM genres with entries show games; empty genres show an empty state.
- [ ] Long game lists scroll to the last entry and back.
- [ ] Source link action behaves safely if a system URL handler is present.
- [ ] Start changes the Amiga/C64 palette.
- [ ] App exits cleanly back to EmulationStation.

Do not call this a release until relevant checks pass on actual hardware.