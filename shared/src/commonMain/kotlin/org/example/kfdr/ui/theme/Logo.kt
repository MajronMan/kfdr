package org.example.kfdr.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

/**
 * The kfdr logo, "the callout": what the app draws on a photo to point at a spot. A vermilion dot,
 * a 45° leader and a shelf, with "kfdr" lettered on the shelf. The letters are NormStroke glyph
 * outlines, so no text layout is involved. tools/logo/generate.py builds this geometry, on the
 * launcher icon's 100-unit grid, and prints [LETTERS]; the launcher icons come from the same script.
 */
private const val LETTERS =
    "M39.45 28.09Q39.5 27.89 39.63 27.72Q39.76 27.56 39.92 27.46Q40.09 27.36 40.29 27.33Q40.48 27.3 40.68 27.36Q40.88 27.42 41.04 27.54Q41.21 27.67 41.31 27.84Q41.41 28 41.44 28.2Q41.46 28.4 41.41 28.59L38.47 39.57L47.06 34.19Q47.23 34.11 47.43 34.07Q47.62 34.02 47.82 34.08Q48.02 34.14 48.17 34.25Q48.32 34.36 48.44 34.53Q48.55 34.7 48.58 34.89Q48.6 35.09 48.56 35.28Q48.52 35.48 48.41 35.65Q48.3 35.82 48.13 35.93L42.64 39.32L44.96 48.25Q45.02 48.44 44.99 48.64Q44.96 48.84 44.85 49Q44.74 49.17 44.59 49.3Q44.43 49.42 44.24 49.48Q44.04 49.54 43.84 49.51Q43.65 49.48 43.48 49.37Q43.31 49.26 43.19 49.1Q43.06 48.95 43 48.75L40.85 40.44L37.68 42.42L36 48.75Q35.95 48.95 35.82 49.12Q35.7 49.28 35.53 49.38Q35.36 49.48 35.16 49.51Q34.97 49.54 34.77 49.48Q34.58 49.42 34.41 49.3Q34.24 49.17 34.14 49Q34.04 48.84 34.02 48.64Q33.99 48.44 34.04 48.25L35.84 41.53L35.86 41.5ZM53.25 48.75Q53.2 48.95 53.07 49.12Q52.94 49.28 52.78 49.38Q52.61 49.48 52.41 49.51Q52.22 49.54 52.02 49.48Q51.82 49.42 51.66 49.3Q51.49 49.17 51.39 49Q51.29 48.84 51.26 48.64Q51.24 48.44 51.29 48.25L54.57 36.07H53.64Q53.42 36.07 53.24 36Q53.06 35.93 52.92 35.77Q52.78 35.62 52.71 35.44Q52.64 35.26 52.64 35.06Q52.64 34.86 52.71 34.68Q52.78 34.5 52.92 34.35Q53.06 34.19 53.24 34.12Q53.42 34.05 53.64 34.05H55.1L55.8 31.45Q56.25 29.71 57.76 28.54Q59.27 27.33 61.04 27.33H62.16Q62.35 27.33 62.53 27.4Q62.72 27.47 62.86 27.63Q63 27.78 63.08 27.96Q63.16 28.14 63.16 28.34Q63.16 28.54 63.08 28.72Q63 28.9 62.86 29.05Q62.72 29.21 62.53 29.28Q62.35 29.35 62.16 29.35H61.04Q59.97 29.35 59.02 30.1Q58.04 30.89 57.76 31.95L57.2 34.05H60.36Q60.56 34.05 60.74 34.12Q60.92 34.19 61.06 34.35Q61.2 34.5 61.29 34.68Q61.37 34.86 61.37 35.06Q61.37 35.26 61.29 35.44Q61.2 35.62 61.06 35.77Q60.92 35.93 60.74 36Q60.56 36.07 60.36 36.07H56.64ZM76.18 28.09Q76.24 27.89 76.37 27.72Q76.49 27.56 76.66 27.46Q76.83 27.36 77.02 27.33Q77.22 27.3 77.42 27.36Q77.61 27.42 77.78 27.54Q77.95 27.67 78.05 27.84Q78.14 28 78.17 28.2Q78.2 28.4 78.14 28.59L76.35 35.31Q76.32 35.31 76.32 35.34L72.74 48.75Q72.66 49.09 72.38 49.3Q72.1 49.51 71.76 49.51H66.16Q64.26 49.51 63.22 48.11Q62.24 46.74 62.72 44.89L64.54 38.17Q64.98 36.43 66.5 35.26Q68.01 34.05 69.77 34.05H74.59ZM74.06 36.07H69.77Q68.71 36.07 67.76 36.82Q66.78 37.61 66.47 38.67L64.68 45.39Q64.42 46.34 64.84 46.93Q65.26 47.49 66.16 47.49H70.98ZM78.79 48.75Q78.73 48.95 78.61 49.12Q78.48 49.28 78.31 49.38Q78.14 49.48 77.95 49.51Q77.75 49.54 77.56 49.48Q77.36 49.42 77.19 49.3Q77.02 49.17 76.93 49Q76.83 48.84 76.8 48.64Q76.77 48.44 76.83 48.25L80.44 34.81Q80.52 34.47 80.79 34.26Q81.06 34.05 81.42 34.05H88.14Q88.34 34.05 88.52 34.12Q88.7 34.19 88.84 34.35Q88.98 34.5 89.06 34.68Q89.15 34.86 89.15 35.06Q89.15 35.2 89.09 35.31L88.5 37.55Q88.45 37.75 88.32 37.92Q88.2 38.08 88.03 38.18Q87.86 38.28 87.66 38.31Q87.47 38.34 87.27 38.28Q87.08 38.22 86.92 38.1Q86.77 37.97 86.66 37.8Q86.54 37.64 86.53 37.44Q86.52 37.24 86.54 37.05L86.82 36.07H82.18Z"

private const val LEADER = "M17.5 66L31.5 52H90.5"
private const val DOT = "M11.5 66a6 6 0 1 0 12 0a6 6 0 1 0 -12 0Z"

// The logo without its tile: the part of the icon grid the drawing covers.
private const val LEFT = 10f
private const val TOP = 26.5f
private const val WIDTH = 81f
private const val HEIGHT = 47f

val KfdrLogoVector: ImageVector = ImageVector.Builder(
    name = "KfdrLogo",
    defaultWidth = Dp(WIDTH),
    defaultHeight = Dp(HEIGHT),
    viewportWidth = WIDTH,
    viewportHeight = HEIGHT,
).apply {
    group(translationX = -LEFT, translationY = -TOP) {
        addPath(addPathNodes(LEADER), stroke = SolidColor(Palette.Ink), strokeLineWidth = 2.2f)
        addPath(
            addPathNodes(DOT),
            fill = SolidColor(Palette.Red),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 1.7f,
        )
        addPath(addPathNodes(LETTERS), fill = SolidColor(Palette.Ink))
    }
}.build()

/** The logo at [height]; its width follows. */
@Composable
fun KfdrLogo(height: Dp, modifier: Modifier = Modifier) {
    Image(
        rememberVectorPainter(KfdrLogoVector),
        contentDescription = null,
        modifier = modifier.semantics {
            contentDescription = "kfdr logo"
            role = Role.Image
        }.height(height).width(height * (WIDTH / HEIGHT)),
    )
}
