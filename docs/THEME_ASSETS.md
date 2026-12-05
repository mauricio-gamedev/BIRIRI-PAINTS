# Source theme assets

This file records the original Quarto Verde source archive and its supplied files. That green visual palette has been superseded for the active app interface by the BIRIRI AMOLED direction requested by the owner. The active colors are centralized in BiririTheme.kt.

## Source archive mapping

Copy the supplied source files without redrawing or replacing them, only when their later integration is requested:

- tema/assets/wallpaper.gif -> app/src/main/assets/quarto_verde/wallpaper.gif
- tema/assets/wallpaper.webp -> app/src/main/assets/quarto_verde/wallpaper.webp
- tema/assets/poster.png -> app/src/main/assets/quarto_verde/poster.png
- tema/assets/blur.jpg -> app/src/main/assets/quarto_verde/blur.jpg

These source images are not currently loaded into the workspace. The interface uses a pure-black background, deep-purple panels, and violet accents; the drawing canvas remains light.

## Active BIRIRI AMOLED palette

- Background: #000000
- Panel: #0D0914
- Selected surface: #211432
- Divider: #30233F
- Violet accent: #9565EA
- Bright violet: #C5A8FF
- Primary text: #F4EFFA
- Muted text: #9B90A8
- Drawing canvas: #FFFDFF
- Default ink: #17121F

## Archived Quarto Verde palette

The following values describe the original pack only. They are not used by the active app theme:

- Background: #32362C
- Surface: #3F4A3C
- Teal: #426354
- Moss: #597B68
- Sage: #7E9582
- Mist: #C2D2C5
- Paper: #E3ECE3
- Accent: #A9D36A
- Warm: #D9783C
- Glass: rgba(50, 54, 44, 0.55)

## Fonts

The archive references Press Start 2P or Silkscreen for titles and Inter for body text, but does not contain font files. This checkpoint uses system fallbacks only. Add licensed font binaries when supplied or otherwise approved; do not fabricate font assets.
