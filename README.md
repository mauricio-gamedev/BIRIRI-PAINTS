# BIRIRI PAINTS

A portrait-first Android drawing studio with its own BIRIRI AMOLED visual identity.

## Editor foundation (0.4.0)

- Native Android Activity and View architecture.
- AMOLED-black workspace with deep-purple panels and violet accents.
- Local project gallery, canvas presets, thumbnails, autosave, and PNG export.
- Drawing surface with one-finger ink and two-finger pan/zoom.
- Persistent vertical tool rail for the implemented brush, eraser, line, rectangle, ellipse, eyedropper, and fill tools.
- Compact top bar for project navigation, zoom reset, undo, redo, and editor options.
- Bottom action bar for brush properties, colors, layers, image import, save, and export.
- Contextual brush-properties and color docks; controls are hidden until requested so the canvas remains clear.
- Pen, Pencil, and Marker presets; size, opacity, stabilizer, and pressure settings.
- HSB/alpha/HEX color selector and custom palette swatches.
- Editable raster layers: add, select, duplicate, delete, rename, reorder, visibility, lock, opacity, and Normal/Multiply/Screen/Add blending.
- Image import as an embedded raster layer, merged-canvas eyedropper, and contiguous fill.
- Versioned .bpaint project format and bounded layer memory for phone hardware.

## Product research and roadmap

docs/IBISPAINT_PRODUCT_RESEARCH.md maps the principal ibisPaint workflows and separates implemented features from future work. BIRIRI adapts the interaction model without copying ibisPaint branding, proprietary UI artwork, brushes, materials, or asset packs.

Next milestones:
- Lasso/magic-wand selection and transform handles.
- Smudge/blur and non-destructive filters.
- Advanced brush textures, custom brush creation, materials, rulers, vectors, and text.
- Animation timeline, onion skin, playback, and export.

## Build

Open the project in Android Studio with JDK 17 and Android SDK 36. GitHub Actions runs JVM unit tests and assembles the debug APK without an emulator. The workflow uses a private persistent debug signing key; keep that key and the application ID unchanged for install-over updates.

## Engineering

- Package: com.biriri.paints
- Version: 0.4.0 / versionCode 4
- Min SDK: 26
- Target SDK: 36
- App architecture: native Android UI; no Compose runtime in the startup path.
- See AGENTS.md, docs/SESSION_CHECKPOINT.md, docs/THEME_ASSETS.md, and docs/IBISPAINT_PRODUCT_RESEARCH.md.
