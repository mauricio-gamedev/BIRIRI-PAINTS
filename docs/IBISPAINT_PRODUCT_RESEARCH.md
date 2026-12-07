# BIRIRI PAINTS — Product research: mobile drawing studio

Research date: 2026-12-05

## Reference product

ibisPaint is used as a workflow reference, not as a code, asset, trademark, or pixel-perfect UI source. The objective is to adapt its strongest drawing workflows to a fast, thumb-reachable Android phone interface while retaining BIRIRI's own AMOLED-black and deep-purple visual identity.

The official Google Play listing and ibisPaint's own tutorial library describe a broad drawing workflow: a project gallery, configurable canvas creation, a dedicated canvas editor, a tool selector, brush properties and color windows, a layer manager, stabilization, selection/transform tools, materials, filters, rulers, vector drawing, and frame-based animation.

## Reference interface structure

### Main editor chrome

The official ibisPaint toolbar is organized around:
- Brush / eraser switching
- Tool selector
- Tool properties
- Color window
- Full-screen canvas view
- Undo and redo
- Layer window
- Return to gallery

Additional toolbar actions include view options, selection area, stabilizer, shape, ruler, and material tools. The tool selector contains transform, magic wand, lasso, filters, brush, eraser, smudge, blur, special pen, bucket, vector, text, frame divider, eyedropper, and canvas tools.

BIRIRI adaptation:
- Keep the canvas visually dominant.
- Keep frequent actions on the top bar.
- Put the current tool and its key parameters where a thumb can reach them without covering the canvas.
- Use contextual panels instead of opening many full-screen settings pages.
- Keep tool labels available for learnability, with a compact mode possible later.
- Keep the workspace portrait-first and immersive, but preserve two-finger canvas navigation.

### Drawing and viewport

Reference workflows:
- One-finger drawing.
- Two-finger pinch to zoom.
- Two-finger drag to pan.
- Canvas sizes and resolution are chosen based on device performance.
- Brush width and opacity are available as quick controls.
- Stabilization is independently configurable and can be tuned per brush.
- Pressure response can differ by brush.

BIRIRI adaptation:
- Store strokes in document coordinates rather than screen coordinates.
- Fit the page to the available screen and maintain its document scale during zoom/pan.
- Keep tool settings captured on each stroke.
- Use layer raster caching so committed artwork is not re-rendered as thousands of individual points on every frame.
- Use modest default document dimensions and a bounded layer count for phones with 6 GB RAM.

### Layers

Reference workflow concepts:
- Transparent layers above a page background.
- Separate sketch, line-art, color, and background work.
- Reorder layers.
- Select the current layer.
- Change layer opacity.
- Hide or show layers.
- Lock layers against accidental modification.
- Duplicate and merge layers.
- Clip content to other layers and use alpha lock.
- Use vector layers for later editable strokes.

BIRIRI adaptation:
- Start with independent raster stroke layers and a clear layer stack.
- Keep the current layer highlighted.
- Make visibility, selection, opacity, lock, reorder, duplicate, and delete accessible from one compact layer panel.
- Introduce clipping, alpha lock, merge, and vector layers after the document model and compositing engine are stable.

### Brushes and color

Reference concepts:
- Brush library, custom brushes, categorized presets, size, opacity, start/end fade, pressure curves, and stabilization.
- Color window with color wheel / HSB, RGB sliders, hex input, palette, and color history.
- Brush settings can be saved as reusable custom presets.

BIRIRI adaptation:
- Ship original built-in presets first: Pen, Pencil, and Marker.
- Use one contextual settings dock for size, opacity, stabilizer, and pressure.
- Support hex color selection and recent/custom colors.
- Store brush kind and settings in each stroke so later changes do not rewrite existing artwork.
- A brush authoring system and texture/material brushes will be added only after the renderer supports them properly.

### Selection, transformations, shapes, filters, and rulers

The official tutorial library documents lasso and magic-wand selections, transforms, line/rectangle/ellipse and other shapes, text, bucket fill, color adjustments, blur and artistic filters, grids, perspective, circular/radial and symmetry rulers, and materials.

BIRIRI implementation order:
1. Basic geometric strokes first.
2. Selection masks and non-destructive transforms.
3. Fill, eyedropper, blur, and smudge using raster layers.
4. Color and style filters with preview and undo.
5. Rulers, symmetry, and perspective assistance.
6. Text, vector paths, and manga tools.

The interface must not expose non-working controls. A tool appears in the selectable tool list only after its operation is implemented and tested.

### Projects, import/export, and recovery

The reference application separates the gallery from the active canvas, supports canvas creation, import, output, recovery, and cloud storage.

BIRIRI adaptation:
- Keep a versioned local project format as the source of truth.
- Generate small local project thumbnails from the saved canvas for the project gallery.
- Autosave the active project locally.
- Export flattened PNG first; then add layered interchange formats.
- Add a project gallery and image import once multiple named documents are supported.
- Treat cloud sync and account features as later optional integrations, not prerequisites for drawing offline.

### Animation

The reference animation workflow uses a frame sequence, FPS setting, frame timeline, frame duplication/addition, playback, video export, and optional audio tracks.

BIRIRI adaptation:
- Reuse the same drawing document/layer model per frame.
- Add frame thumbnails, timing, onion-skin overlays, playback preview, and export.
- Add audio only after frame editing and export are reliable.
- Provide beginner-friendly presets for common animation tasks rather than forcing users to configure every parameter.

## BIRIRI editor shell expansion (0.4.0)

The 0.3 editor placed its entire tool strip, brush controls, palette, zoom, layer status, save, and export actions in one combined screen. This was too dense and reduced the usable drawing area. The 0.4 shell separates those responsibilities:

- A compact top bar holds project navigation, project name, zoom reset, undo/redo, and the overflow menu.
- A persistent vertical rail holds only implemented drawing tools: brush, eraser, line, rectangle, ellipse, eyedropper, and fill.
- The canvas occupies the central workspace and remains the largest element.
- A bottom action bar opens brush properties, colors, layers, image import, save, and export.
- Brush properties and the color palette open as separate contextual docks; neither occupies the workspace until requested.
- The layer manager remains a dedicated panel/dialog with layer operations rather than being mixed into the brush controls.
- The editor retains BIRIRI's black/deep-purple/violet design and does not reuse ibisPaint's UI artwork or brand assets.

The 0.4 shell changes navigation and control hierarchy only. It does not claim that missing tools such as lasso, transform, smudge, blur, text, or animation have been implemented.

## Current implementation status in 0.4.0

### Implemented in the current rebuild
- Native Android Activity and View-based editor; no Compose runtime in the startup path.
- Portrait-first immersive screen and BIRIRI AMOLED black/purple palette.
- Drawing document with a light page on a dark workspace.
- Document-coordinate strokes.
- Two-finger zoom and pan.
- Pen, pencil, and marker presets.
- Brush size, opacity, stabilizer, and pressure toggle.
- Brush, eraser, line, rectangle, and ellipse tools.
- Layers with select, create, duplicate, delete, reorder, visibility, lock, opacity, rename, and Normal/Multiply/Screen/Add blend modes.
- Raster cache per layer for committed strokes.
- Versioned local binary project save/load for the document.
- Automatic save when the Activity pauses.
- PNG export through Android's document picker.

### Not yet implemented
- Separate project gallery and multiple documents.
- Contiguous flood fill and merged-canvas eyedropper sampling are implemented.
- Image import is implemented as an embedded raster layer.
- Eyedropper sampling reads the visible merged image.
- Lasso/magic-wand selection and transform handles.
- Smudge, blur, non-destructive filters, blend modes, clipping, alpha lock, and layer folders.
- Brush texture engine, custom brush editor, imported materials, screen tones, and reference window.
- Vector paths, text layers, manga panels, and advanced rulers.
- Animation frame timeline, onion skin, playback, audio, and video export.
- Cloud synchronization and recovery history beyond the local autosave file.

## Source references

- Google Play — ibis Paint X overview and feature categories: https://play.google.com/store/apps/details?id=jp.ne.ibis.ibispaintx.app
- Official Android release history: https://ibispaint.com/historyAndRights.jsp
- Official tutorials index: https://ibispaint.com/lecture/index.jsp?lang=en&no=0
- Toolbar and tool selector: https://ibispaint.com/lecture/index.jsp?no=04
- Start a new artwork / gallery / canvas: https://ibispaint.com/lecture/index.jsp?no=03
- Layer basics: https://ibispaint.com/lecture/index.jsp?no=06
- Stabilizer: https://ibispaint.com/lecture/index.jsp?no=50
- Brush presets and custom brush: https://ibispaint.com/lecture/index.jsp?no=104
- Settings and gestures: https://ibispaint.com/lecture/index.jsp?lang=en&no=81
- Animation features: https://ibispaint.com/newFeature.jsp?lang=pt

This document is a product analysis and implementation map, not a statement that BIRIRI PAINTS currently contains every reference feature.


## BIRIRI workflow expansion (0.5.0)

The 0.5.0 milestone builds on the 0.4 editor shell instead of replacing it.

### Layers and compositing workflow
- The layer stack now uses a compact thumbnail list with clear active-layer highlighting.
- Visibility, lock state, layer type, opacity, and blend mode are surfaced directly in the stack.
- Rows can be reordered by dragging their handle. Duplicate, rename, delete, blend mode, and transparent PNG export are available through contextual actions.
- The layer budget remains eight for the 6 GB target device. This is intentionally conservative until memory profiling supports a larger document budget.
- Image layers can be imported as semi-transparent locked tracing references or as ordinary editable raster layers.
- An extracted line-art image creates a transparent ink layer and an empty color layer underneath; the color layer is selected after import.

### Image trace extraction
- Users can import a photograph or sketch and select "Extract line art".
- Black point, white point, and midpoint controls map luminance into transparent ink alpha.
- White paper becomes transparent while darker lines remain as BIRIRI ink, allowing recoloring below the extracted line art.
- The original source image is not modified. The extracted result is embedded in the native project.
- Exporting an individual raster layer produces a transparent PNG, separate from the flattened canvas export.

### Brush library and stroke response
- Original built-in presets now include Pen, Soft Dip Pen, Pencil, Felt Tip, Marker, and Airbrush.
- Each committed stroke stores its brush kind and settings.
- Fast-stroke correction is a separate control from the constant stabilizer. The drawing engine applies a speed-sensitive low-pass correction during input instead of adding a fixed artificial wait.
- The fast correction setting defaults to a restrained value and remains independently adjustable.

### File compatibility and validation
- Project format advances to version 4 to store fast-stroke correction with each stroke.
- Versions 1–3 remain readable; old strokes receive the default correction value when loaded.
- APK version advances to 0.5.0 / versionCode 5. Application ID and persistent signing identity remain unchanged.
- Automated validation covers JVM logic and APK assembly. Physical-device testing on the Galaxy S21 FE remains required before calling the update fully verified.


## BIRIRI 0.6.0 — floating canvas workspace

- The editor now runs landscape and treats the canvas as the full-screen base layer.
- Tool rail, header, brush/color properties, bottom actions, layer manager, and reference window use floating translucent overlays instead of taking layout space from the drawing surface.
- The side tool rail starts collapsed and opens from a floating handle.
- Two-finger gestures support pan, pinch zoom, and free rotation with inverse input mapping for accurate painting on rotated canvases.
- A separate reference window can show a selected image while drawing. It is movable, resizable, and independent of project layers; the existing locked reference-layer option remains available when the reference must be composited with artwork.
- Android 10+ PNG export writes to Pictures/BIRIRI PAINTS via MediaStore and publishes only after successful encoding. Older OS versions retain the SAF fallback.
- The app launcher icon is the user's own screenshot crop of the drawing, with all surrounding ibisPaint controls excluded.
