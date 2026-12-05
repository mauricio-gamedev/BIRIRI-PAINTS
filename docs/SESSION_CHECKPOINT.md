# Session checkpoint

Date: 2026-12-05  
Branch: feat/creative-studio-rebuild  
Project: BIRIRI PAINTS  
Version: 0.3.0 / versionCode 3

## User direction

Rebuild the drawing application as a full mobile creative studio inspired by the workflows and feature breadth of ibisPaint. Keep the existing BIRIRI AMOLED-black/deep-purple/violet visual identity. Keep the editor portrait-first and phone-friendly. Do not copy ibisPaint branding, UI assets, proprietary brush content, or material libraries.

## Reference analysis

- Reviewed the official ibisPaint Google Play listing, official release history, toolbar/tool-selector guide, project gallery/canvas creation, layers, brush presets, stabilizer, settings/gestures, and animation guide.
- Full feature breakdown and adaptation decisions are in docs/IBISPAINT_PRODUCT_RESEARCH.md.
- The reference toolset includes brush/eraser, selection, transform, filters, smudge/blur, special pen, bucket fill, vector, text, frame divider, eyedropper, canvas tools, stabilizer, shapes, rulers, materials, layers, and animation.

## Implemented in this rebuild

- Native Android Activity/View architecture, with no Compose startup dependency.
- Portrait AMOLED-black workspace with deep-purple panels and violet accents.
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
