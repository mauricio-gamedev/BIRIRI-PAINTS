# BIRIRI PAINTS — Agent Instructions

## Product constraints
- Android-first, landscape-first drawing and animation studio.
- The Quarto Verde pack is the visual source of truth. Use its exact palette and supplied artwork.
- Never invent replacement illustrations, generate decorative artwork, or create procedural art to fill visual gaps.
- Do not use emoji as interface icons. Prefer established line-icon assets.
- Keep the drawing surface visually dominant. The workspace should remain horizontal and tool-oriented.

## Engineering constraints
- Keep drawing/input/rendering code independent from Compose screens.
- Capture Android MotionEvent historical samples as well as current samples.
- Keep brush settings attached to each committed stroke so later brush edits do not mutate old work.
- Avoid doing expensive work inside onDraw. Optimize only with measurements.
- Do not claim high precision, low latency, or device compatibility without tests on physical hardware.
- Prefer small, testable changes. Add tests for engine behavior where practical.

## Git workflow
- Never commit feature work directly to main.
- Create a focused branch for each change, review the diff, run tests/CI, and open a pull request.
- Update docs/SESSION_CHECKPOINT.md at the end of each meaningful work session.
- Do not merge a pull request unless the user explicitly asks.

## Theme rules
- Use only the Quarto Verde palette supplied in the theme pack.
- Use the supplied wallpaper/poster/blur artwork; do not replace missing files with generated or gradient artwork.
- The theme pack does not include font binaries. Do not silently substitute downloaded/generated fonts; document the missing assets and use a temporary system fallback only where necessary.
