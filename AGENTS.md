# BIRIRI PAINTS — Agent Instructions

## Product constraints
- Android-first, portrait-first drawing and animation studio for phones.
- Current visual direction: AMOLED black, deep-purple surfaces, violet accents.
- Keep the drawing canvas visually dominant and drawing controls reachable in portrait.
- Do not invent decorative artwork or generate placeholder images.
- Do not use emoji as interface icons.

## Engineering constraints
- Keep drawing/input/rendering logic independent from Activity UI construction.
- Use native Android Activity and View APIs for the app entry path unless the owner explicitly requests a different UI framework.
- Capture Android MotionEvent historical samples as well as current samples.
- Keep brush settings attached to each committed stroke.
- Avoid expensive work inside onDraw. Optimize only with measurements.
- Do not claim device compatibility or runtime stability without physical-device testing.
- Add JVM tests for engine behavior where practical.

## Git workflow
- Never commit feature work directly to main.
- Use focused branches, review diffs, run tests/CI, and open a pull request.
- Update docs/SESSION_CHECKPOINT.md at the end of each meaningful work session.
- Do not merge a pull request unless the user explicitly asks.

## Theme rules
- Use the BIRIRI AMOLED palette: black base, deep-purple surfaces, and violet accents.
- Keep a neutral/light drawing canvas for ink contrast.
- The Quarto Verde source artwork remains separately documented and is not the active app theme.
- Do not silently replace missing original fonts or assets with downloaded/generated files.
