# Session checkpoint

Date: 2026-12-05  
Branch: fix/biriri-paints-0.6.1-portrait-export-reference  
Project: BIRIRI PAINTS  
Version: 0.6.1 / versionCode 7

## User direction

Rebuild the drawing application as a full mobile creative studio inspired by the workflows and feature breadth of ibisPaint. Keep the existing BIRIRI AMOLED-black/deep-purple/violet visual identity. Keep the editor landscape-first and phone-friendly. Do not copy ibisPaint branding, UI assets, proprietary brush content, or material libraries.

## Reference analysis

- Reviewed the official ibisPaint Google Play listing, official release history, toolbar/tool-selector guide, project gallery/canvas creation, layers, brush presets, stabilizer, settings/gestures, and animation guide.
- Full feature breakdown and adaptation decisions are in docs/IBISPAINT_PRODUCT_RESEARCH.md.
- The reference toolset includes brush/eraser, selection, transform, filters, smudge/blur, special pen, bucket fill, vector, text, frame divider, eyedropper, canvas tools, stabilizer, shapes, rulers, materials, layers, and animation.

## Implemented in this rebuild

- Native Android Activity/View architecture, with no Compose startup dependency.
- Landscape AMOLED-black workspace with deep-purple panels and violet accents.
- Local project gallery: create, open, rename, delete, and timestamp local projects, with generated canvas thumbnails.
- One-time migration of the earlier 0.2.0 workspace save into the new project gallery.
- Thumbnail files are generated on save and remain paired with project rename/delete operations.
- New-canvas presets: portrait 1800×2400, square 1800×1800, story 1080×1920, landscape 2400×1600.
- Image import from Android's document picker into a separate embedded raster layer (stored inside the .bpaint file).
- Eyedropper sampling from the visible merged canvas; it returns directly to the brush.
- Image-backed layers are embedded in the project file using project format v2.
- Layer blend modes: Normal, Multiply, Screen, and Add; project format v3 stores blend mode per layer.
- Eyedropper samples the visible merged canvas and returns to the brush tool.
- Canvas dimensions are stored in the project file and detected when reopening.
- Document-coordinate drawing with two-finger pinch zoom and pan.
- Pen, Pencil, and Marker brush presets.
- Brush size, opacity, stabilizer, pressure toggle, and a color selector with HSB, alpha, and HEX controls.
- Brush, Eraser, Line, Rectangle, Ellipse, Eyedropper, and contiguous Fill tools.
- Editable raster stroke layers: create, select, duplicate, delete, reorder, rename, visibility, lock, opacity, and Normal/Multiply/Screen/Add blending.
- Per-layer raster bitmap cache to avoid replaying all points on every redraw.
- Global undo/redo across strokes and layer creation.
- Fill samples the visible composite, finds the contiguous region with bounded pixel memory, and inserts the fill bitmap below the active line-art layer.
- Versioned local binary project save/load and Activity-pause autosave.
- PNG export through Android's document picker.
- Unit tests for brush settings and stroke pressure behavior.
- Product research doc and explicit list of not-yet-implemented features.

## Target device and performance constraints

- Primary device: Samsung Galaxy S21 FE 5G, 6 GB RAM.
- Bounded to 8 layers in the editor. Full-resolution ARGB layer bitmaps can be memory-heavy.
- New portrait document default: 1800×2400; user can choose square, story, and landscape presets.
- The app remains offline-first. No account or cloud dependency is required to draw.

## Validation

- The native startup fix (0.2.0) was opened successfully by the owner on the target phone.
- This 0.3.0 creative studio rebuild must pass JVM unit tests and Android debug APK assembly in GitHub Actions.
- CI intentionally does not use an emulator, per the owner's request.
- CI caches the Android debug signing key privately with Actions cache so future APKs from this workflow retain the same signing identity; the key is not committed to the public repository.
- The signing cache was initialized successfully in Android CI run #105; the follow-up run checks that the restored key produces the same APK certificate.
- Physical-device validation of the new UI and feature set is still required; no claim of 0.3.0 device testing is made here.

## Not yet implemented

- Lasso/magic-wand selection and transform handles.
- Smudge, blur, non-destructive filters, blending modes, clipping, alpha lock, and layer folders.
- Texture/custom brush engine, material library, screen tones, rulers/perspective/symmetry.
- Vector paths/layers, editable text, manga panels.
- Animation frames, onion skin, FPS playback, audio, GIF/video export.
- Multiple artboards and layered PSD interchange/cloud synchronization.

## Next milestones

1. Verify current build, then test gallery, canvas presets, drawing, gestures, save/reopen, export, and layer operations on the phone.
2. Add image import/reference, image-backed layers, eyedropper, and flood fill.
3. Add selection/transform, smudge/blur, non-destructive filters, blend modes, clipping, and alpha lock.
4. Add brush textures, custom presets, materials, rulers, vector/text tools.
5. Build the animation document model, timeline, onion skin, playback, and export.


## Expansion 0.4.0 — editor navigation

### User feedback
- The 0.3 editor placed most controls in a single dense screen.
- Owner requested a structural expansion inspired by ibisPaint's toolbar/panel workflow, while preserving the BIRIRI visual identity.
- Owner confirmed that 0.3.0 passed and was tested on the target Samsung device.

### Interface changes in this branch
- Reorganized the editor into a compact top bar, persistent vertical tool rail, central drawing canvas, contextual dock, and bottom action bar.
- The vertical rail exposes only implemented tools: brush, eraser, line, rectangle, ellipse, eyedropper, and fill.
- The top bar contains project navigation/name, zoom reset, undo, redo, and overflow actions.
- The bottom bar opens brush properties, colors, layers, image import, save, and export.
- Brush settings and the palette are separate contextual docks; they are not permanently displayed over the canvas.
- Layer management remains a separate layer panel.
- Added live color preview/HEX refresh in the color dock.
- Kept local project storage and the .bpaint file format unchanged.

### Version and signing
- Application ID remains com.biriri.paints.
- Version advanced to 0.4.0 / versionCode 4.
- Gradle now declares the debug signing config once and explicitly uses the existing private CI debug keystore.
- The 0.3.0 APK from Actions run #108 was inspected: its APK signing certificate SHA-256 matches the certificate fingerprint of the cached key. The 0.4.0 workflow must compare the APK certificate against the same key before upload. GitHub Actions cache is not an absolute permanent secret store and can be evicted. The CI now pins the expected public certificate fingerprint and rejects a missing/changed key instead of silently creating an incompatible APK. For long-term release signing, migrate the private keystore to an encrypted repository secret or external secret store.
- Never generate a replacement debug key, change the application ID, or commit the keystore.

### Validation status
- 0.3.0 Actions run #108 passed JVM tests and debug APK assembly and was installed/tested by the owner.
- 0.4.0 code in this branch has not yet been device-tested.
- Run GitHub Actions unit tests and assembleDebug before opening the expansion PR.
- Validate toolbar taps, tool changes, panel show/hide, color updates, undo/redo, project save/reopen, import, layers, and PNG export on the S21 FE.

### Remaining gaps
- Lasso/magic-wand selection, transform handles, smudge/blur, non-destructive filters, custom texture brushes, materials, rulers, vector/text tools, and animation are not implemented in this expansion.


## Expansion 0.5.0 — layers, line extraction, brushes, stroke response

### User direction
- Owner tested the 0.4.0 interface and requested a major workflow expansion based on the strengths of ibisPaint: layer management, importing an image for tracing, line extraction, brush variety, and more controlled stroke response.
- Keep BIRIRI's own visual identity, keep the editor shell, and do not copy proprietary artwork or brush assets.

### Implemented in this branch
- Added three brush types alongside the existing presets: Soft Dip Pen, Felt Tip, and Airbrush.
- Added independent speed-sensitive stroke correction to BrushSettings; it is serialized per stroke.
- The drawing engine now uses a restrained combination of constant stabilization and speed-dependent correction rather than adding a fixed artificial wait.
- Added a tonal line-art extractor with black, white, and midpoint levels.
- Imported images can be added as standard raster layers, semi-transparent locked tracing references, or converted to transparent ink.
- Line extraction creates a transparent "Traço extraído" layer and a blank "Cores" layer underneath; "Cores" is selected.
- Improved the layer panel with thumbnails, active layer selection, visibility, lock, blend-mode context, opacity slider, drag ordering, duplicate, rename, delete, and per-layer transparent PNG export.
- Advanced .bpaint document format to v4, retaining read support for v1–v3 and defaulting older strokes to standard fast correction.
- Preserved application ID com.biriri.paints and the pinned signing certificate.

### Engineering notes
- The layer limit remains 8 to avoid increasing memory use without profiling on the target phone.
- Airbrush uses radial-gradient stamps, felt tip has a square cap, and soft dip pen uses tapered ends. These are original render behaviors, not copied ibisPaint brush assets.
- Line-art extraction is performed on a new bitmap and does not modify the source image.
- CI workflow now accepts feature-branch PR targets.

### Validation status
- New JVM tests cover tonal line mapping and expanded brush settings.
- CI must pass testDebugUnitTest and assembleDebug, including APK certificate verification.
- Physical validation on the user's Galaxy S21 FE is still pending. In particular, test drag reorder, import/reference, extraction levels, layer exports, brush feel, memory, and undo/redo with a real document.

### Follow-up candidates
- Layer folders, clipping masks, alpha lock, merge-down, and a more advanced transform tool.
- Cubic stroke interpolation and after-stroke correction, guided by measured device latency and user feel.
- Brush customization and textured brushes after the renderer has memory/performance instrumentation.


## Expansion 0.6.0 — floating workspace, canvas rotation, reference window, export, icon

### User direction
- Keep the current editor identity and improve the existing layout rather than redesigning it.
- Controls and panels must overlay the canvas with translucent surfaces; they must not take width or height away from the drawing area.
- Make tool rail collapsible, add free canvas rotation, fix PNG export, simplify reference-image use, and use the supplied screenshot's cropped drawing as the official app icon.

### Implemented
- Activity launches in landscape, matching the requested horizontal editor workspace.
- DrawingSurfaceView fills the full studio frame. Header, tool rail, bottom bar, and brush/color docks are overlaid with translucent backgrounds.
- Tool rail is collapsed by default behind a floating handle; it can be expanded and dismissed without resizing the canvas.
- Layer panel is a compact translucent right-side panel with a reduced layer-list viewport and a dedicated close control.
- Two-finger gesture now combines pinch zoom, pan, and rotation. Touch coordinates are inverse-transformed so painting remains aligned at any angle. Reset viewport returns zoom and angle to defaults.
- Header readout displays zoom and rotation.
- Image import now offers a separate floating reference window in addition to a locked reference layer, extracted line-art layers, or a normal image layer.
- Reference window supports moving by its header, resizing by its lower corner, hiding/showing from the bottom bar, and persistent local image storage across projects.
- Android 10+ exports PNG directly to Pictures/BIRIRI PAINTS with MediaStore and publishes the item only after a successful PNG encode. Android 8/9 retains the document-picker fallback with explicit output-stream and compression checks.
- App icon uses the user's supplied screenshot cropped to the actual sketch area, excluding system bars, the right toolbar, and bottom controls. No generated replacement art is used.
- Application ID and signing configuration remain unchanged.

### Known validation requirements
- CI must pass unit tests, APK assembly, and persistent-certificate verification.
- Device test on Galaxy S21 FE: install over 0.5.0, confirm landscape startup, collapsed/expanded rail touch areas, docking, two-finger rotation in both directions, drawing alignment at several angles, reference drag/resize/hide/restore, gallery persistence, MediaStore save in Pictures/BIRIRI PAINTS, layer PNG export, and memory behavior on large images.


### CI signing note
- PR #6 targets `feat/creative-studio-rebuild`, the same validated base branch used by the successful 0.5.0 build, so the workflow restores the pinned 0.4/0.5-compatible keystore cache.
- Never regenerate or replace the debug signing key. A certificate mismatch must fail closed instead of producing an APK that cannot update the installed app.


## Hotfix 0.6.1 — portrait, icon, export and trace setup

- Restored the Activity's explicit screen orientation to portrait. The 0.6.0 landscape change was not requested by the user and must not be reintroduced.
- Replaced the blurry 256px launcher resource with a 480px crop from the user's original screenshot. Cropping removes system/status bars, side toolbar, and bottom controls while preserving the drawing itself.
- Image picker import now opens the selected URI once, stages bytes to cache, decodes from the staged file, caps import size at 80 MB, and reports import errors separately.
- PNG export to MediaStore now falls back to ACTION_CREATE_DOCUMENT if the media provider rejects the save or publish step. The SAF writer validates output stream and PNG compression result.
- Added importTraceWorkspace: locked Imagem-base layer below, Cores layer in the middle, and transparent Contorno layer on top, with Contorno selected for immediate tracing. The existing extracted-line workflow remains available separately.
- Version 0.6.1 / versionCode 7. Application ID, native .bpaint file format, and persistent signing certificate are unchanged.
- CI and on-device validation on Galaxy S21 FE remain required. Device tests must cover portrait, image picker import, manual trace layer ordering, MediaStore export, SAF fallback, and icon sharpness.


## 0.6.3 — corrected Selection Layer behavior (Stage 1)

### Source interpretation
The supplied ibisPaint screenshots show its dedicated Selection Layer, not a normal blue-ink art layer. The pink-checker row is a fixed special mask layer at the top. While that row is active, the mask is shown as a translucent blue overlay; after switching to a normal layer, its boundary is shown as marching ants.

### Implemented in this branch
- Permanent top-level `Seleção de Camada` special row; it is never manually created, deleted, renamed, locked, or reordered.
- White/transparent alpha mask stored independently from artwork. The blue tint is editor-only.
- Brush and eraser edit the mask. Other tools and the color picker are disabled for this layer.
- Animated black/white marching-ants boundary when a normal art layer is selected.
- Normal drawing strokes capture a selection-mask snapshot ID. Rendering clips each stroke against that historical mask; later changes to the selection do not modify completed strokes.
- Selection mask snapshot bytes are stored once per mask revision, with memory/file limits, and persisted in `.bpaint` format v7.
- Up to eight reorderable art layers remain below the fixed selection row. Image imports are inserted below the selection row.
- Selection layer is omitted from flattened PNG and cannot be exported alone.
- Legacy .bpaint v1–v4 remain readable. v5 blue-ink layer data is preserved as normal artwork and a separate selection row is added. v6 selection flag format is also readable.

### Validation required
- CI: unit tests, APK assembly, and pinned signing-certificate verification.
- Device: draw selection with a non-blue chosen color and confirm blue overlay; switch to a regular layer and confirm marching ants; paint, change/clear the selection, and confirm previous strokes remain unchanged; hide/show selection; save/reopen; export and confirm no selection tint appears.
- Version 0.6.3 / versionCode 9.

## Expansion 0.6.4 — selection contour refinement and studio polish

### Current branch
- Branch: `feat/0.6.4-animated-studio-brush-library`
- Application version remains 0.6.4 / versionCode 10. Do not increment until CI and device validation are complete.
- Keep portrait orientation. `AndroidManifest.xml` explicitly pins `.MainActivity` to portrait; do not change it.

### Implemented and committed
- Selection contour sampling now uses document-pixel resolution for canvases up to 4.5 million pixels; exceptionally large documents retain half-resolution sampling to bound memory.
- Marching-ants phase speed and redraw cadence were reduced to 220 ms to calm the flashing effect.
- Brush dock contains six presets (Pen, Pencil, Soft Dip Pen, Felt Tip, Marker, Airbrush), each with a live-rendered stroke preview and selected-state indicator.
- Brush size and opacity controls remain directly below the preset list; advanced controls remain expandable.
- Selection contour refinement commit: `65ded95215c0994a3c16b93b8151e69a44522822`.

### Sakura gallery wallpaper — not yet integrated
- The supplied `BIRIRI-PAINTS-site.zip` includes `assets/wallpaper.gif` at 360×640 with 72 frames.
- `AnimatedWallpaperView` currently searches `assets/wallpaper_parts/*.b64` and safely falls back to its generated sakura drawing when those assets are missing.
- No complete, verified animation payload has been committed to `wallpaper_parts`; incomplete fragments were removed. Do not claim the supplied GIF is active until the complete asset is packaged and decoded successfully.
- Keep the gallery's portrait layout, existing gradient overlay, and current BIRIRI visual identity.

### Required validation before release
- GitHub Actions: `:app:testDebugUnitTest`, `:app:assembleDebug`, and persistent signing-certificate verification.
- Physical Galaxy S21 FE validation: confirm the selection boundary is no longer visibly strobing or jagged at common canvas sizes; test brush previews and selection state; confirm gallery animation, memory use, and launch time after the wallpaper asset is integrated.
- Keep the work on this feature branch; do not merge to `main` without explicit approval.

- Android CI now runs on pushes to `feat/**` as well as `main` and `fix/**`, so feature-branch commits can be validated without requiring a PR to `main`.

- Expanded the floating tool rail to 72 dp, enlarged its icon samples to 30 dp, and increased tile height for easier selection.
- Expanded the bottom action bar and moved Save and Export PNG out of the overflow menu into direct actions. The canvas remains full-frame beneath overlays.
- Increased the custom vector icon stroke weight to 2 dp for improved legibility.
- Static source review confirms the app still targets portrait, remains version 0.6.4 / versionCode 10, and retains all six brush presets with live previews and size/opacity controls.
- No Android Actions run or build result has been returned for the current head yet; APK validity and device behavior remain unverified.
