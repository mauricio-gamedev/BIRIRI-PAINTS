# BIRIRI PAINTS

A portrait-first Android drawing studio with its own BIRIRI AMOLED visual identity.

## Current editor foundation (0.3.0)

- Native Android Activity and View architecture.
- AMOLED black workspace, deep-purple panels, violet accents, and an immersive portrait layout.
- Local project gallery: create, open, rename, delete, and keep separate projects on-device, with real canvas thumbnails.
- Canvas presets: portrait, square, story, and landscape.
- Import photos as embedded raster layers; imported images remain inside the project.
- Eyedropper samples visible merged colors.
- Document-coordinate drawing with two-finger pinch zoom and pan.
- Pen, Pencil, Marker, Brush, Eraser, Line, Rectangle, Ellipse, Eyedropper, and contiguous Fill.
- Brush size, opacity, stabilizer, pressure toggle, and a color selector with HSB, alpha, and HEX controls.
- Editable layers: add, select, duplicate, delete, rename, reorder, show/hide, lock, opacity, and Normal/Multiply/Screen/Add blending.
- Per-layer raster caching, global undo/redo across strokes and layer creation, and a bounded layer count for phone memory.
- Versioned local project format, automatic save on pause, and PNG export through Android's file picker.

## Product research and roadmap

`docs/IBISPAINT_PRODUCT_RESEARCH.md` maps the principal ibisPaint workflows and separates implemented features from future work. BIRIRI does not copy ibisPaint branding, proprietary assets, brushes, materials, or UI artwork.

Next milestones:
- Flood fill, selection, and transform tools.
- Smudge/blur, non-destructive filters, blend modes, clipping, and alpha lock.
- Brush texture engine, custom brushes, materials, rulers, vector paths, and text tools.
- Animation frames, onion skin, FPS preview, and export.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 36. GitHub Actions runs JVM unit tests and assembles the debug APK without an emulator. The CI workflow caches its development signing key privately so successive debug APK builds keep the same signing identity.

## Engineering

- Package: `com.biriri.paints`
- Min SDK: 26
- Target SDK: 36
- App architecture: native Android UI; no Compose runtime in the startup path.
- See `AGENTS.md`, `docs/SESSION_CHECKPOINT.md`, `docs/THEME_ASSETS.md`, and `docs/IBISPAINT_PRODUCT_RESEARCH.md`.
