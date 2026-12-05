# BIRIRI PAINTS — Agent Instructions

## Product constraints
- Android-first, portrait-first drawing and animation studio for phones.
- The current visual direction is AMOLED black, deep-purple surfaces, and violet accents.
- Keep the drawing canvas visually dominant. Prefer compact mobile tool strips and controls that do not consume the canvas.
- Keep drawing controls reachable without leaving the portrait workspace.
- Never invent replacement illustrations, generate decorative artwork, or create procedural art to fill visual gaps.
- Do not use emoji as interface icons. Prefer established line-icon assets.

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
- Use the BIRIRI AMOLED palette defined in BiririTheme.kt.
- Do not reapply the old Quarto Verde green palette to the current interface.
- Original Quarto Verde source artwork remains separately documented; only integrate it when explicitly requested.
- Do not silently substitute downloaded/generated fonts; document missing assets and use system fallbacks only where necessary.
