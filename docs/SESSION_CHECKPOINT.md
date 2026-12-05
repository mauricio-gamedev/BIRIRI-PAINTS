# Session checkpoint

Date: 2026-12-05  
Branch: feat/portrait-amoled-studio  
Project: BIRIRI PAINTS

## Repository state
- Main remains unchanged by feature work.
- The new portrait/AMOLED UI work is isolated on feat/portrait-amoled-studio, based on the previously tested drawing foundation.

## Product direction
- Portrait-first phone drawing workspace, based on the owner's device testing and preference.
- Immersive full-screen mode hides the status and navigation bars while the workspace is active. Android may reveal them temporarily on an edge swipe.
- AMOLED black background, deep-purple panels, and violet accent colors.
- The drawing surface remains light for ink contrast.
- Compact top actions, a horizontal tool strip, dominant canvas, and bottom brush controls.

## Implemented in this checkpoint
- Native Android/Compose project structure.
- Portrait-locked activity orientation.
- Full-screen immersive system-bar hiding with Android 11+ and legacy fallbacks.
- Replaced the Quarto Verde green interface palette with a dedicated BIRIRI AMOLED theme.
- Portrait layout with undo/redo, brush/eraser selector, canvas, thickness and opacity controls, color swatches, and pressure toggle.
- Updated README and agent instructions to match the current product direction.

## Validation
- Previous baseline commit 35933f22818c0ac45d6f96d1abf8281bcf362070 passed GitHub Actions unit tests and debug APK assembly, with artifact upload.
- Portrait/AMOLED implementation commit: 08920c17fd35b1db344dcd925c1b6b8065173aa9.
- A follow-up checkpoint commit triggers CI for the updated branch; physical-device validation is still pending.

## Known gaps
- Multi-touch zoom/pan, stylus tilt, palm rejection, stabilization, real layers, project saving, and animation are not implemented.
- Original Quarto Verde artwork and font files remain unintegrated; see docs/THEME_ASSETS.md.
- Full-screen edge-swipe behavior and the new portrait layout must be tested on the target Samsung phone.

## Next work
1. Verify unit tests and debug APK assembly for this branch.
2. Install and test the portrait UI on the physical phone.
3. Measure stroke sampling and rendering before adding stabilization and zoom/pan.
4. Add a persistent layer model and project save/load.
5. Build the 2D animation timeline only after the drawing foundation is stable.


## Startup diagnostics
- Added a connected Android emulator smoke test that launches MainActivity and confirms the Compose host remains attached.
- CI captures emulator logcat and test reports, including on failure.
- Physical-device validation on the target Samsung remains required.


## Emulator CI adjustment
- The first API 36 emulator runner could not expose `emulator-5554` to ADB before starting the test.
- Updated the smoke-test runner to Android API 35 / Google APIs x86_64, enabled KVM explicitly, and extended emulator boot timeout to 600 seconds.
- The application startup test is not considered passed until the connected Android test succeeds.
