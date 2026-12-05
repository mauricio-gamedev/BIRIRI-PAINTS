# BIRIRI PAINTS

An Android-first drawing studio designed around a portrait phone workflow.

## Current foundation

- Native Android Activity and native Android view hierarchy for a minimal, direct startup path.
- Portrait-locked, immersive workspace; the status and navigation bars remain hidden while drawing.
- AMOLED black interface with deep-purple panels and violet accents.
- Custom Android drawing surface with touch input and historical MotionEvent samples.
- Brush and eraser tools, thickness, opacity, color swatches, pressure option, undo, and redo.
- Light neutral canvas for contrast against the ink.

## Product roadmap

1. High-precision drawing engine: stylus input, stabilization, zoom/pan, and rendering performance.
2. Brush Studio: brush families, thickness, texture, pressure, tilt, and custom presets.
3. Animated ink brushes: Wiggly-style movement, particles, fluid ink, neon, glitch, and configurable dynamics.
4. Layers and document model: non-destructive editing, masks, blend modes, autosave, and import/export.
5. 2D animation: frame timeline, onion skin, playback, and guided in-between frames.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 36. GitHub Actions runs JVM unit tests and assembles the debug APK. It does not rely on an emulator.

## Visual identity

The interface uses AMOLED black, deep-purple surfaces, and violet accents. The drawing canvas remains a clean light surface for contrast. The previously supplied Quarto Verde pack is documented separately as a source-asset archive; its green palette is not the active app theme. See docs/THEME_ASSETS.md.

## Engineering notes

- Package: com.biriri.paints
- Min SDK: 26
- Target SDK: 36
- See AGENTS.md and docs/SESSION_CHECKPOINT.md.
