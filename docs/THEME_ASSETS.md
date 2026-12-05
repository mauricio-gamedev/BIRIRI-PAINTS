# Quarto Verde asset integration

The supplied archive is the visual source of truth. Its exact color values are already centralized in QuartoVerdeTheme.kt.

## Source archive mapping

Copy the supplied source files without redrawing or replacing them:

- tema/assets/wallpaper.gif -> app/src/main/assets/quarto_verde/wallpaper.gif
- tema/assets/wallpaper.webp -> app/src/main/assets/quarto_verde/wallpaper.webp
- tema/assets/poster.png -> app/src/main/assets/quarto_verde/poster.png
- tema/assets/blur.jpg -> app/src/main/assets/quarto_verde/blur.jpg

The animation background and image-loader integration are not wired into this first code checkpoint yet. Until those original files are placed in the app assets and the animated image loader is integrated, the workspace uses the pack's exact dark background and palette colors.

## Palette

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
