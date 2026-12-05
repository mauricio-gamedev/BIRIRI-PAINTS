# BIRIRI PAINTS

An Android-first drawing and animation studio designed around a phone-first workflow.

## Current foundation

- Portrait-first native Android app using Kotlin and Jetpack Compose.
- Full-screen immersive workspace; status and navigation bars stay hidden while drawing.
- AMOLED black interface with deep-purple panels and violet accents.
- Native Android drawing View hosted inside Compose.
- MotionEvent historical touch samples are consumed before the current sample.
- Brush and eraser tools, brush thickness, opacity, color swatches, pressure option, undo, and redo.
- Light neutral canvas kept separate from the dark application interface.

## Product roadmap

1. High-precision drawing engine: touch/stylus input, stabilization, zoom/pan, rendering performance.
2. Brush Studio: conventional brush families, thickness, texture, pressure, tilt, and custom presets.
3. Animated ink brushes: Wiggly-style movement, particles, fluid ink, neon, glitch, and configurable dynamics.
4. Layers and document model: non-destructive editing, masks, blend modes, autosave, and import/export.
5. 2D animation: frame timeline, onion skin, playback, and guided in-between frames.

## Build

Open the project in a current Android Studio installation with JDK 17 and Android SDK 36. The GitHub Actions workflow uses Gradle 9.6.0 to run unit tests and assemble the debug APK.

## Visual identity

The current interface direction is AMOLED black with deep-purple surfaces and violet accents. The drawing canvas remains a clean light surface for contrast. The previously supplied Quarto Verde pack is documented separately as a source-asset archive; its green palette is no longer the active app theme. See docs/THEME_ASSETS.md.

## Engineering notes

- Package: com.biriri.paints
- Min SDK: 26
- Target SDK: 36
- See AGENTS.md, docs/SESSION_CHECKPOINT.md, and docs/THEME_ASSETS.md.
