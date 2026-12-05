# Session checkpoint

Date: 2026-12-05  
Branch: feat/creative-studio-rebuild  
Project: BIRIRI PAINTS

## User direction

Rebuild the drawing application as a full mobile creative studio inspired by the workflows and feature breadth of ibisPaint. Keep the existing BIRIRI AMOLED-black/deep-purple/violet visual identity. Keep the editor portrait-first and phone-friendly. Do not copy ibisPaint branding, UI assets, or proprietary content.

## Reference analysis

- Reviewed the official Google Play feature listing, official ibisPaint release history, toolbar/tool-selector guide, gallery/canvas creation, layers, brush presets, stabilizer, settings/gestures, and animation guide.
- Full feature breakdown and adaptation decisions are in docs/IBISPAINT_PRODUCT_RESEARCH.md.
- The official reference toolset includes brush/eraser, selection, transform, filters, smudge/blur, special pen, bucket fill, vector, text, frame divider, eyedropper, canvas tools, stabilizer, shapes, rulers, materials, and layers.

## Implemented in this rebuild

- Kept the native Android Activity/View architecture introduced in the startup fix.
- Reworked the editor into a portrait drawing studio with a contextual tool row and a bottom brush dock.
- Added document-coordinate drawing and a two-finger zoom/pan viewport.
- Added Pen, Pencil, and Marker presets.
- Added brush size, opacity, stabilizer, pressure toggle, and custom hex color input.
- Added Brush, Eraser, Line, Rectangle, and Ellipse operations.
- Added editable layers: create, select, duplicate, delete, reorder, rename, visibility, lock, and opacity.
- Added a raster cache per committed layer to avoid replaying every stroke on every view invalidation.
- Added a versioned local binary project save/load, Activity-pause autosave, and PNG export through Android's document picker.
- Added product research documentation and a clear list of features not yet implemented.

## Target device and performance constraints

- Primary device: Samsung Galaxy S21 FE 5G, 6 GB RAM.
- Avoid an unbounded number of full-resolution layer bitmaps; this version caps the stack at 8 layers.
- Use a 1800 × 2400 document default and layer raster cache to reduce repeated stroke replay.
- The app remains offline-first. No account or cloud dependency is required to draw.

## Validation

- The previous native-startup branch passed CI and generated app version 0.2.0.
- The current rebuild branch requires a fresh JVM unit-test + Android debug APK build.
- No emulator stage is included in CI.
- No physical-device validation is claimed until the owner tests this rebuild on the S21 FE.

## Next milestones

1. Verify the current build, then test canvas navigation, drawing, save/load, export, and layer operations on the phone.
2. Add a separate local project gallery, new-canvas dimension presets, and image import.
3. Add fill, eyedropper, selection, transform, smudge, and blur.
4. Add non-destructive filters, blend modes, clipping, alpha lock, and brush texture support.
5. Add reference/material panels, vector/text tools, and rulers.
6. Build animation documents, frame timeline, onion skin, playback, and export.
