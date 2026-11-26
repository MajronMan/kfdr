package org.example.kfdr.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kfdr.shared.generated.resources.Res
import kfdr.shared.generated.resources.iosevka_aile_bold
import kfdr.shared.generated.resources.iosevka_aile_regular
import kfdr.shared.generated.resources.normstroke_slanted
import org.jetbrains.compose.resources.Font

/**
 * A drawing sheet: cold grey paper, graphite ink, and vermilion kept for the few things that point
 * at a place (marks, the compass needle) or destroy something. There is no dark variant.
 */
object Palette {
    val Sheet = Color(0xFFECEEEF)
    val Ink = Color(0xFF1E2124)

    /** Secondary text: 5.9:1 on [Sheet]. */
    val InkSoft = Color(0xFF545C65)

    /** Light rules between list rows. */
    val Rule = Color(0xFFBFC5CA)

    /** A row lifted above a scrim, and pressed rows. */
    val Highlight = Color(0xFFDDE1E4)

    /** Marks on photos, the compass needle, destructive actions. */
    val Red = Color(0xFFC8321E)

    /** Disabled text, and the dashed (hidden-line) frame of disabled controls. */
    val Disabled = Color(0xFF8D949B)

    /** Behind photos, and the camera's frame. */
    val Photo = Color(0xFF3A3F44)
    val Darkroom = Color(0xFF17191B)

    val Scrim = Color(0x8C1E2124)
}

/** The drawing's two line weights, and the heavy rule of primary actions. */
object Lines {
    /** Visible contours: frames, primary rules. */
    val Contour = 2.dp

    /** Dimension, leader, extension and hatch lines; row rules. */
    val Thin = 0.75.dp

    /** The frame of a primary action. */
    val Heavy = 2.75.dp
}

/**
 * Two voices. Lettering (NormStroke, ISO 3098 type B, slanted 15°) for item names, titles, readouts
 * and every annotation on a drawing. Text (Iosevka Aile, upright) for anything small: subtitles,
 * notes, labels, buttons and prose.
 */
@Immutable
class KfdrType(val lettering: FontFamily, val text: FontFamily) {
    /** Screen titles. */
    val title = TextStyle(fontFamily = lettering, fontSize = 26.sp, lineHeight = 30.sp, color = Palette.Ink)

    val itemName = TextStyle(fontFamily = lettering, fontSize = 22.sp, lineHeight = 26.sp, color = Palette.Ink)

    /** A primary action's label: "TOOK IT". */
    val value = TextStyle(fontFamily = lettering, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = 0.04.em, color = Palette.Ink)

    /** Dialog questions. */
    val question = TextStyle(fontFamily = lettering, fontSize = 21.sp, lineHeight = 27.sp, color = Palette.Ink)

    /** Readouts: "40 m", "NE". */
    val readout = TextStyle(fontFamily = lettering, fontSize = 22.sp, lineHeight = 26.sp, color = Palette.Ink)

    /** Numbers and words written on a drawing: position numbers, dimension values, views. */
    val annotation = TextStyle(fontFamily = lettering, fontSize = 17.sp, lineHeight = 20.sp, color = Palette.Ink)

    val body = TextStyle(fontFamily = text, fontSize = 16.sp, lineHeight = 23.sp, color = Palette.Ink)
    val bodySoft = body.copy(color = Palette.InkSoft)

    /** Typed text: notes and names being written. */
    val note = TextStyle(fontFamily = text, fontSize = 17.sp, lineHeight = 24.sp, color = Palette.Ink)

    /** Second lines and captions. */
    val small = TextStyle(fontFamily = text, fontSize = 13.sp, lineHeight = 18.sp, color = Palette.InkSoft)

    /** Capitals: header actions, field labels, section labels. Set in capitals by the caller. */
    val label = TextStyle(
        fontFamily = text, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp,
        letterSpacing = 0.1.em, color = Palette.Ink,
    )

    /** Capitals on buttons: "CANCEL | ADD". */
    val button = TextStyle(
        fontFamily = text, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp,
        letterSpacing = 0.06.em, color = Palette.Ink,
    )
}

private val LocalType = staticCompositionLocalOf<KfdrType> { error("KfdrTheme missing") }

object Kfdr {
    val type: KfdrType
        @Composable @ReadOnlyComposable get() = LocalType.current
}

@Composable
fun KfdrTheme(content: @Composable () -> Unit) {
    // Declared upright: the slant is drawn into the glyphs, and nothing should slant it again.
    val lettering = FontFamily(Font(Res.font.normstroke_slanted, FontWeight.Normal))
    val text = FontFamily(
        Font(Res.font.iosevka_aile_regular, FontWeight.Normal),
        Font(Res.font.iosevka_aile_bold, FontWeight.Bold),
    )
    val type = remember(lettering, text) { KfdrType(lettering, text) }
    val colors = lightColorScheme(
        primary = Palette.Ink, onPrimary = Palette.Sheet,
        secondary = Palette.Ink, onSecondary = Palette.Sheet,
        tertiary = Palette.Red, error = Palette.Red,
        background = Palette.Sheet, onBackground = Palette.Ink,
        surface = Palette.Sheet, onSurface = Palette.Ink,
        surfaceVariant = Palette.Highlight, onSurfaceVariant = Palette.InkSoft,
        surfaceContainerLowest = Palette.Sheet, surfaceContainerLow = Palette.Sheet,
        surfaceContainer = Palette.Sheet, surfaceContainerHigh = Palette.Sheet, surfaceContainerHighest = Palette.Highlight,
        outline = Palette.Ink, outlineVariant = Palette.Rule,
    )
    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = lettering),
        displayMedium = base.displayMedium.copy(fontFamily = lettering),
        displaySmall = base.displaySmall.copy(fontFamily = lettering),
        headlineLarge = base.headlineLarge.copy(fontFamily = lettering),
        headlineMedium = base.headlineMedium.copy(fontFamily = lettering),
        headlineSmall = base.headlineSmall.copy(fontFamily = lettering),
        titleLarge = base.titleLarge.copy(fontFamily = lettering),
        titleMedium = base.titleMedium.copy(fontFamily = text),
        titleSmall = base.titleSmall.copy(fontFamily = text),
        bodyLarge = base.bodyLarge.copy(fontFamily = text),
        bodyMedium = base.bodyMedium.copy(fontFamily = text),
        bodySmall = base.bodySmall.copy(fontFamily = text),
        labelLarge = base.labelLarge.copy(fontFamily = text),
        labelMedium = base.labelMedium.copy(fontFamily = text),
        labelSmall = base.labelSmall.copy(fontFamily = text),
    )
    MaterialTheme(colorScheme = colors, typography = typography) {
        CompositionLocalProvider(
            LocalType provides type,
            LocalContentColor provides Palette.Ink,
            LocalTextStyle provides type.body,
            content = content,
        )
    }
}
