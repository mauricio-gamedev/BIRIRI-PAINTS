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
- Min SDK 26; target/compile SDK 36.
- Quarto Verde palette is centralized in QuartoVerdeTheme.kt.
- No generated or procedural decorative artwork.

## Implemented in this checkpoint
- Android/Compose project structure and Gradle configuration.
- Horizontal studio shell with tool rail, canvas area, and brush inspector.
- Basic brush and eraser tools.
- Native touch capture with MotionEvent historical samples.
- Pressure-aware brush width setting, undo, and redo.
- Unit tests for pressure width scaling.
- Android CI workflow.

## Known gaps
- The original Quarto Verde wallpaper, poster, and blur images are not yet copied into the repository; see docs/THEME_ASSETS.md.
- Font files are not included in the supplied archive. System typography fallbacks are temporary.
- CI now installs Android SDK 36 successfully. The first Gradle compile exposed the duplicate org.jetbrains.kotlin.android plugin under AGP 9 built-in Kotlin; the plugin has been removed and the compile options now inherit the Java 17 target. The next compile attempt could not resolve the Compose compiler plugin 2.4.21, so the root plugin declaration is now aligned to the published Kotlin/Compose 2.5.0 release. A fresh CI run must verify this.
- Touch latency and stroke fidelity still require measurements on the target physical device.
- Multi-touch zoom, stylus tilt, palm rejection, stabilization, layers, project saving, and animation are not implemented.

## Next work
1. Confirm Android CI can install SDK 36, run unit tests, and assemble the debug APK.
2. Integrate the original Quarto Verde wallpaper animation and included image assets without altering their artwork.
3. Validate touch sampling and rendering on a physical device.
4. Add zoom/pan, stylus support, brush presets, and a persistent layer model.
5. Build the 2D animation timeline and assisted-animation tools only after the drawing foundation is stable.
