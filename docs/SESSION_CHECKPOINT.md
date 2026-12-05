# Session checkpoint

Date: 2026-12-05  
Branch: feat/android-drawing-foundation  
Project: BIRIRI PAINTS

## Repository state
- The GitHub repository was empty.
- A minimal repository bootstrap README was created on main because an empty repository has no commit from which a feature branch can be created.
- All implementation work is on feat/android-drawing-foundation.

## Decisions
- Native Android app using Kotlin, Jetpack Compose, and a dedicated native Android drawing View.
- Landscape-first workspace.
- Package: com.biriri.paints.
- Min SDK 26, compile SDK 37, target SDK 36.
- Compose BOM 2026.08.00 is used to stay on the stable Compose 1.12 generation that targets API 37. The November BOM pulled Compose 1.13 dependencies requiring API 37.1, beyond AGP 9.5's documented API 37 maximum.
- Target SDK remains 36 until runtime behavior is deliberately validated.
- Quarto Verde palette is centralized in QuartoVerdeTheme.kt.
- No generated or procedural decorative artwork.

## Implemented in this checkpoint
- Android/Compose project structure and Gradle configuration.
- Horizontal studio shell with tool rail, canvas area, and brush inspector.
- Basic brush and eraser tools.
- Native touch capture with MotionEvent historical samples.
- Pressure-aware brush width setting, undo, and redo.
- Unit tests for pressure width scaling.
- Android CI workflow with debug APK artifact upload.

## Known gaps
- The original Quarto Verde wallpaper, poster, and blur images are not yet copied into the repository; see docs/THEME_ASSETS.md.
- Font files are not included in the supplied archive. System typography fallbacks are temporary.
- Previous CI runs reached Android SDK setup and Gradle dependency validation. The latest failed because the Compose 2026.11 BOM required compileSdk 37.1 while the project was set to 36. The build now uses compileSdk 37 and Compose BOM 2026.08.00. The next CI run must verify compilation and tests.
- Touch latency and stroke fidelity still require measurements on the target physical device.
- Multi-touch zoom, stylus tilt, palm rejection, stabilization, layers, project saving, and animation are not implemented.

## Next work
1. Confirm Android CI can install SDK 37, run unit tests, and assemble the debug APK.
2. Integrate the original Quarto Verde wallpaper animation and included image assets without altering their artwork.
3. Validate touch sampling and rendering on a physical device.
4. Add zoom/pan, stylus support, brush presets, and a persistent layer model.
5. Build the 2D animation timeline and assisted-animation tools only after the drawing foundation is stable.
