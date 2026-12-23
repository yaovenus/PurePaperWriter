package com.purepaper.writer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.purepaper.writer.data.prefs.EditorFontChoice
import com.purepaper.writer.data.prefs.PaperThemeId

@Immutable
data class PaperPalette(
    val id: PaperThemeId,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val divider: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkHint: Color,
    val accent: Color,
    val accentSoft: Color,
    val danger: Color,
    val success: Color,
    val codeBackground: Color,
    val highlightMatch: Color,
    val highlightActiveMatch: Color,
)

val WarmPaperPalette = PaperPalette(
    id = PaperThemeId.WARM_PAPER,
    isDark = false,
    background = Color(0xFFFBF7F0),
    surface = Color(0xFFF3ECE0),
    surfaceElevated = Color(0xFFFFFDF9),
    divider = Color(0xFFE5DAC8),
    ink = Color(0xFF2C2825),
    inkSecondary = Color(0xFF6B6259),
    inkHint = Color(0xFFA69B8D),
    accent = Color(0xFF8C6D46),
    accentSoft = Color(0x248C6D46),
    danger = Color(0xFFB34B42),
    success = Color(0xFF4F7A5A),
    codeBackground = Color(0xFFEEE6D8),
    highlightMatch = Color(0x40E2B857),
    highlightActiveMatch = Color(0x88E29D37),
)

val PureWhitePalette = PaperPalette(
    id = PaperThemeId.PURE_WHITE,
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF5F5F3),
    surfaceElevated = Color(0xFFFFFFFF),
    divider = Color(0xFFE6E6E2),
    ink = Color(0xFF222222),
    inkSecondary = Color(0xFF666666),
    inkHint = Color(0xFFA8A8A8),
    accent = Color(0xFF3A6EA5),
    accentSoft = Color(0x1F3A6EA5),
    danger = Color(0xFFC0392B),
    success = Color(0xFF3B7A57),
    codeBackground = Color(0xFFF2F3F5),
    highlightMatch = Color(0x40F4D35E),
    highlightActiveMatch = Color(0x88F2A93B),
)

val SageEyeCarePalette = PaperPalette(
    id = PaperThemeId.SAGE_EYE_CARE,
    isDark = false,
    background = Color(0xFFECF2EA),
    surface = Color(0xFFE1E9DE),
    surfaceElevated = Color(0xFFF5F8F3),
    divider = Color(0xFFCED8CB),
    ink = Color(0xFF253027),
    inkSecondary = Color(0xFF566658),
    inkHint = Color(0xFF8A9A8C),
    accent = Color(0xFF4A7856),
    accentSoft = Color(0x244A7856),
    danger = Color(0xFFB04A42),
    success = Color(0xFF3E704B),
    codeBackground = Color(0xFFDCE5D9),
    highlightMatch = Color(0x40E5C158),
    highlightActiveMatch = Color(0x88D99B30),
)

val NightInkPalette = PaperPalette(
    id = PaperThemeId.NIGHT_INK,
    isDark = true,
    background = Color(0xFF1D1E21),
    surface = Color(0xFF25272B),
    surfaceElevated = Color(0xFF2C2F34),
    divider = Color(0xFF363940),
    ink = Color(0xFFDCD8D0),
    inkSecondary = Color(0xFF9C9890),
    inkHint = Color(0xFF66635E),
    accent = Color(0xFFC4A47C),
    accentSoft = Color(0x29C4A47C),
    danger = Color(0xFFD4726A),
    success = Color(0xFF7DAE87),
    codeBackground = Color(0xFF2A2D33),
    highlightMatch = Color(0x44C4A47C),
    highlightActiveMatch = Color(0x99D99B43),
)

fun paletteFor(themeId: PaperThemeId): PaperPalette = when (themeId) {
    PaperThemeId.WARM_PAPER -> WarmPaperPalette
    PaperThemeId.PURE_WHITE -> PureWhitePalette
    PaperThemeId.SAGE_EYE_CARE -> SageEyeCarePalette
    PaperThemeId.NIGHT_INK -> NightInkPalette
}

fun fontFamilyFor(choice: EditorFontChoice): FontFamily = when (choice) {
    EditorFontChoice.SERIF -> FontFamily.Serif
    EditorFontChoice.SANS -> FontFamily.SansSerif
    EditorFontChoice.MONO -> FontFamily.Monospace
}

val LocalPaperPalette = staticCompositionLocalOf { WarmPaperPalette }

@Composable
fun PurePaperTheme(
    themeId: PaperThemeId,
    content: @Composable () -> Unit,
) {
    val palette = paletteFor(themeId)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = Color(0xFF1A1714),
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.divider,
            error = palette.danger,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.divider,
            error = palette.danger,
        )
    }

    CompositionLocalProvider(LocalPaperPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
