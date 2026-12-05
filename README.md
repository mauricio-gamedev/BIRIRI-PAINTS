# BIRIRI PAINTS

An Android-first drawing and animation studio built around a high-precision drawing engine and the Quarto Verde visual identity pack.

## Current foundation

- Native Android app using Kotlin and Jetpack Compose.
- Landscape-first creative workspace with a large central drawing surface.
- Native Android drawing View hosted inside Compose.
- MotionEvent historical touch samples are consumed before the current sample.
- Basic brush/eraser, pressure-width option, undo, and redo.
- Quarto Verde palette is centralized in the app theme.

## Product roadmap

1. High-precision drawing engine: touch/stylus input, stabilization, zoom/pan, rendering performance.
2. Brush Studio: conventional brush families, thickness, texture, pressure, tilt, and custom presets.
3. Animated ink brushes: Wiggly-style movement, particles, fluid ink, neon, glitch, and configurable dynamics.
4. Layers and document model: non-destructive editing, masks, blend modes, autosave, and import/export.
5. 2D animation: frame timeline, onion skin, playback, and guided in-between frames.

## Build

Open the project in a current Android Studio installation with JDK 17 and Android SDK 36. The GitHub Actions workflow uses Gradle 9.6.0 to run unit tests and assemble the debug APK.

## Visual identity

Quarto Verde is the source of truth. See docs/THEME_ASSETS.md for the exact source-asset mapping and pending image/font integration. Decorative artwork must come from the supplied pack; no generated or procedural substitute artwork is allowed.

## Engineering notes

- Package: com.biriri.paints
- Min SDK: 26
- Target SDK: 36
- See AGENTS.md, docs/SESSION_CHECKPOINT.md, and docs/THEME_ASSETS.md.
