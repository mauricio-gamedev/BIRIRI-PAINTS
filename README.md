# BIRIRI PAINTS

A landscape-first Android drawing studio with its own BIRIRI AMOLED visual identity.

## Editor foundation (0.6.0)

- Native Android Activity and View architecture.
- AMOLED-black workspace with deep-purple panels and violet accents.
- Local project gallery, canvas presets, thumbnails, autosave, and PNG export.
- Drawing surface with one-finger ink and two-finger pan/zoom.
- Persistent vertical tool rail for the implemented brush, eraser, line, rectangle, ellipse, eyedropper, and fill tools.
- Compact top bar for project navigation, zoom reset, undo, redo, and editor options.
- Bottom action bar for brush properties, colors, layers, image import, save, and export.
- Contextual brush-properties and color docks; controls are hidden until requested so the canvas remains clear.
- Six distinct brush presets: Pen, soft dip pen, Pencil, felt tip, Marker, and Airbrush.
- Size, opacity, pressure, regular stabilization, and speed-sensitive stroke correction.
- HSB/alpha/HEX color selector and custom palette swatches.
- Floating translucent layer panel with image thumbnails, selection, drag reorder, visibility, lock, opacity, duplication, deletion, rename, and Normal/Multiply/Screen/Add blending.
- Transparent per-layer PNG export.
- Full-screen landscape canvas: tool rail collapses to a floating handle and opens as a translucent overlay without shrinking the drawing area.
- Floating brush/color properties docks and bottom controls overlay the canvas instead of reserving layout space.
- Two-finger viewport gestures support independent panning, pinch zoom, and free rotation while keeping strokes aligned with the rotated canvas.
- Independent draggable/resizable reference-image window with hide/show and persistent local reference storage.
- PNG export saves directly to Pictures/BIRIRI PAINTS through MediaStore on Android 10+, with a document-picker fallback on older Android.
- Import artwork as a normal image layer or a locked, semi-transparent tracing reference.
- Extract photographed line art with black/white/midpoint controls into a transparent ink layer, with a blank color layer beneath it.
- Merged-canvas eyedropper and contiguous fill.
- Versioned .bpaint v4 format with backward-compatible loading for v1–v3 projects; bounded layer memory remains tuned for phone hardware.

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
- Version: 0.6.3 / versionCode 9
- Min SDK: 26
- Target SDK: 36
- App architecture: native Android UI; no Compose runtime in the startup path.
- See AGENTS.md, docs/SESSION_CHECKPOINT.md, docs/THEME_ASSETS.md, and docs/IBISPAINT_PRODUCT_RESEARCH.md.


## 0.6.1 hotfix
- Restores portrait orientation; landscape was not an approved user requirement.
- Replaces the 256px launcher image with a 480px crop made directly from the supplied screenshot, removing screenshot UI while preserving the drawing.
- Gallery imports now stage the selected content URI to a temporary file once before decoding, instead of opening the provider stream twice. Import size is capped at 80 MB and errors identify image import separately from export.
- PNG export now falls back to Android's document picker if MediaStore cannot create or publish the image.
- Image import adds a one-tap manual tracing setup: locked image base at the bottom, transparent Contorno layer at the top, and Cores layer between them.


## 0.6.3 — ibis-style Selection Layer (Stage 1 correction)

- Replaces the previous blue-ink interpretation with a dedicated, permanent `Seleção de Camada` row at the top of the stack.
- The layer stores a white/transparent alpha mask. Blue is only the editing overlay while the Selection Layer is active; when the user selects a normal art layer, its boundary is displayed with animated black/white marching ants.
- Brush and eraser edit the mask. Fill, eyedropper, shape tools, and normal artwork color selection do not paint into the selection mask.
- The special row cannot be deleted, renamed, locked, or reordered. It can be hidden, shown, and cleared. Normal art layers remain reorderable beneath it; there are up to eight art layers plus the fixed selection row.
- Normal artwork strokes capture the active selection mask revision. Each stroke stays clipped to the mask that existed when it was made, even if the selection is later edited or cleared. The mask is snapshotted once per revision and shared by strokes from that revision.
- The selection mask and its historical snapshots are persisted in `.bpaint` v7. Older v1–v4 files receive an empty selection row. A v5 blue-ink layer is preserved as normal artwork during migration so existing blue drawing data is not silently converted or omitted.
- The special Selection Layer is excluded from flattened and per-layer PNG export.
- The implementation is original and uses ibisPaint as a behavioral reference only; no proprietary ibisPaint code, assets, brushes, or UI artwork are copied.
