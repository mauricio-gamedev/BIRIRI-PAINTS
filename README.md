# BIRIRI PAINTS

A portrait-first Android drawing studio with a BIRIRI AMOLED visual identity.

## Current editor

- Native Android Activity and View architecture.
- AMOLED black workspace with deep-purple panels and violet accents.
- Light 1800 × 2400 drawing page.
- Pen, Pencil, Marker, Eraser, Line, Rectangle, and Ellipse.
- Two-finger pinch zoom and pan.
- Brush size, opacity, stabilizer, pressure toggle, and custom hex color.
- Editable layers: create, select, duplicate, delete, reorder, rename, visibility, lock, and opacity.
- Per-layer raster cache for committed strokes.
- Local binary project save/load, automatic save on app pause, and PNG export.

## Product direction

The product research in `docs/IBISPAINT_PRODUCT_RESEARCH.md` maps the major workflows of professional mobile drawing apps into a staged BIRIRI roadmap. The current implementation is the first real editor foundation, not a claim of feature parity.

Planned areas include a multi-project gallery, image import, fill and color sampling, selection and transforms, smudge/blur, non-destructive filters, blending/clipping, texture/custom brushes, materials, rulers, vector/text tools, and frame-by-frame animation.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 36. GitHub Actions runs JVM unit tests and assembles the debug APK without an emulator.

## Engineering

- Package: `com.biriri.paints`
- Min SDK: 26
- Target SDK: 36
- App architecture: native Android UI; no Compose runtime in the startup path.
- See `AGENTS.md`, `docs/SESSION_CHECKPOINT.md`, and `docs/THEME_ASSETS.md`.
