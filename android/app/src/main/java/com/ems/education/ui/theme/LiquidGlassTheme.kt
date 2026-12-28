package com.ems.education.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ems.education.model.ThemeSkin

data class LiquidGlassPalette(
    val bg: Color,
    val bgGlowTopLeft: Color,
    val bgGlowTopRight: Color,
    val bgGlowBottom: Color,
    val glassHi: Color,
    val glass: Color,
    val glassLo: Color,
    val glassStrong: Color,
    val glassStrongLo: Color,
    val border: Color,
    val specular: Color,
    val rimBottom: Color,
    val text: Color,
    val muted: Color,
    val accent: Color, // Tone 1
    val tone2: Color,  // Tone 2
    val tone3: Color,  // Tone 3
    val accentInk: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
    val dockBg: Color,
    val isDark: Boolean
)

fun paletteFor(skin: ThemeSkin): LiquidGlassPalette = when (skin) {
    ThemeSkin.AMOLED -> LiquidGlassPalette(
        bg = Color(0xFF000000),
        bgGlowTopLeft = Color(0x2938BDF8),
        bgGlowTopRight = Color(0x24818CF8),
        bgGlowBottom = Color(0x1A0EA5E9),
        glassHi = Color(0x1AFFFFFF),
        glass = Color(0x0DFFFFFF),
        glassLo = Color(0x0A38BDF8),
        glassStrong = Color(0xF210121A),
        glassStrongLo = Color(0xF5090C14),
        border = Color(0x2BFFFFFF),
        specular = Color(0x70FFFFFF),
        rimBottom = Color(0x2E818CF8),
        text = Color(0xFFF8FAFC),
        muted = Color(0xFF94A3B8),
        accent = Color(0xFF38BDF8),
        tone2 = Color(0xFF818CF8),
        tone3 = Color(0xFF0EA5E9),
        accentInk = Color(0xFF021019),
        good = Color(0xFF22C55E),
        warn = Color(0xFFF59E0B),
        bad = Color(0xFFEF4444),
        dockBg = Color(0xF50A0C12),
        isDark = true
    )
    ThemeSkin.NAVY -> LiquidGlassPalette(
        bg = Color(0xFF061024),
        bgGlowTopLeft = Color(0x3D60A5FA),
        bgGlowTopRight = Color(0x2E38BDF8),
        bgGlowBottom = Color(0x24A78BFA),
        glassHi = Color(0x21BFDBFE),
        glass = Color(0x1193C5FD),
        glassLo = Color(0x0A38BDF8),
        glassStrong = Color(0xF20D1D3A),
        glassStrongLo = Color(0xF508142A),
        border = Color(0x3893C5FD),
        specular = Color(0x75DBEAFE),
        rimBottom = Color(0x38A78BFA),
        text = Color(0xFFF1F5F9),
        muted = Color(0xFF93C5FD),
        accent = Color(0xFF60A5FA),
        tone2 = Color(0xFF38BDF8),
        tone3 = Color(0xFFA78BFA),
        accentInk = Color(0xFF06152F),
        good = Color(0xFF22C55E),
        warn = Color(0xFFF59E0B),
        bad = Color(0xFFEF4444),
        dockBg = Color(0xF508142C),
        isDark = true
    )
    ThemeSkin.DAYLIGHT -> LiquidGlassPalette(
        bg = Color(0xFFEDF4FC),
        bgGlowTopLeft = Color(0x2E0284C7),
        bgGlowTopRight = Color(0x214F46E5),
        bgGlowBottom = Color(0x1A0D9488),
        glassHi = Color(0xF0FFFFFF),
        glass = Color(0xD6F8FBFF),
        glassLo = Color(0xB8E0F2FE),
        glassStrong = Color(0xFAFFFFFF),
        glassStrongLo = Color(0xF5F0F7FF),
        border = Color(0x1F0F172A),
        specular = Color(0xFFFFFFFF),
        rimBottom = Color(0x294F46E5),
        text = Color(0xFF0F172A),
        muted = Color(0xFF475569),
        accent = Color(0xFF0284C7),
        tone2 = Color(0xFF4F46E5),
        tone3 = Color(0xFF0D9488),
        accentInk = Color(0xFFFFFFFF),
        good = Color(0xFF16A34A),
        warn = Color(0xFFD97706),
        bad = Color(0xFFDC2626),
        dockBg = Color(0xF5FFFFFF),
        isDark = false
    )
    ThemeSkin.EMERALD -> LiquidGlassPalette(
        bg = Color(0xFF031411),
        bgGlowTopLeft = Color(0x3834D399),
        bgGlowTopRight = Color(0x292DD4BF),
        bgGlowBottom = Color(0x17A3E635),
        glassHi = Color(0x1CA7F3D0),
        glass = Color(0x0E6EE7B7),
        glassLo = Color(0x092DD4BF),
        glassStrong = Color(0xF207241E),
        glassStrongLo = Color(0xF5041814),
        border = Color(0x366EE7B7),
        specular = Color(0x73D1FAE5),
        rimBottom = Color(0x332DD4BF),
        text = Color(0xFFECFDF5),
        muted = Color(0xFF86EFAC),
        accent = Color(0xFF34D399),
        tone2 = Color(0xFF2DD4BF),
        tone3 = Color(0xFFA3E635),
        accentInk = Color(0xFF022C22),
        good = Color(0xFF22C55E),
        warn = Color(0xFFF59E0B),
        bad = Color(0xFFEF4444),
        dockBg = Color(0xF5051C17),
        isDark = true
    )
    ThemeSkin.TWILIGHT -> LiquidGlassPalette(
        bg = Color(0xFF0B0718),
        bgGlowTopLeft = Color(0x38C084FC),
        bgGlowTopRight = Color(0x29F472B6),
        bgGlowBottom = Color(0x1F38BDF8),
        glassHi = Color(0x1CE9D5FF),
        glass = Color(0x0ED8B4FE),
        glassLo = Color(0x0AF472B6),
        glassStrong = Color(0xF218102E),
        glassStrongLo = Color(0xF50F0A20),
        border = Color(0x38D8B4FE),
        specular = Color(0x70F3E8FF),
        rimBottom = Color(0x38F472B6),
        text = Color(0xFFFAF5FF),
        muted = Color(0xFFD8B4FE),
        accent = Color(0xFFC084FC),
        tone2 = Color(0xFFF472B6),
        tone3 = Color(0xFF38BDF8),
        accentInk = Color(0xFF180826),
        good = Color(0xFF22C55E),
        warn = Color(0xFFFBBF24),
        bad = Color(0xFFFB7185),
        dockBg = Color(0xF5110B24),
        isDark = true
    )
    ThemeSkin.AMBER -> LiquidGlassPalette(
        bg = Color(0xFF120D08),
        bgGlowTopLeft = Color(0x33FBBF24),
        bgGlowTopRight = Color(0x26FB7185),
        bgGlowBottom = Color(0x1734D399),
        glassHi = Color(0x1CFEF3C7),
        glass = Color(0x0EFDE68A),
        glassLo = Color(0x09FB7185),
        glassStrong = Color(0xF222170E),
        glassStrongLo = Color(0xF5160F09),
        border = Color(0x36FDE047),
        specular = Color(0x70FEF9C3),
        rimBottom = Color(0x33FB7185),
        text = Color(0xFFFFFBEB),
        muted = Color(0xFFFCD34D),
        accent = Color(0xFFFBBF24),
        tone2 = Color(0xFFFB7185),
        tone3 = Color(0xFF34D399),
        accentInk = Color(0xFF1C1003),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        bad = Color(0xFFFB7185),
        dockBg = Color(0xF518100A),
        isDark = true
    )
}

val LocalGlassPalette = staticCompositionLocalOf { paletteFor(ThemeSkin.AMOLED) }

/**
 * 3-Layer Pure Crystal-Clear Liquid Glass modifier:
 * Shell (diagonal 3-tone specular rim) -> Plate (multi-tone sheen gradient) -> Content.
 * Strictly zero RenderEffect / blur for maximum battery efficiency.
 */
fun Modifier.crystalGlass(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = 20.dp,
    strong: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = if (strong) {
        Brush.verticalGradient(colors = listOf(palette.glassStrong, palette.glassStrongLo))
    } else {
        Brush.linearGradient(colors = listOf(palette.glassHi, palette.glass, palette.glassLo))
    }
    val borderBrush = Brush.linearGradient(
        colors = listOf(palette.specular, palette.border, palette.rimBottom)
    )
    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(BorderStroke(0.9.dp, borderBrush), shape)
}

/**
 * 2/3-Tone Luminous Gradient Surface for primary CTAs, active tabs, and icon wells.
 */
fun Modifier.toneGradientSurface(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = 14.dp,
    toneOffset: Int = 0
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val colors = when (toneOffset % 3) {
        1 -> listOf(palette.tone2, palette.tone3)
        2 -> listOf(palette.tone3, palette.accent)
        else -> listOf(palette.accent, palette.tone2)
    }
    return this
        .clip(shape)
        .background(Brush.linearGradient(colors), shape)
        .border(BorderStroke(0.7.dp, Color(0x47FFFFFF)), shape)
}

@Composable
fun EmsLiquidGlassTheme(
    skin: ThemeSkin,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(skin)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.tone2,
            tertiary = palette.tone3,
            onPrimary = palette.accentInk,
            background = palette.bg,
            surface = palette.glassStrong,
            onBackground = palette.text,
            onSurface = palette.text
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.tone2,
            tertiary = palette.tone3,
            onPrimary = palette.accentInk,
            background = palette.bg,
            surface = palette.glassStrong,
            onBackground = palette.text,
            onSurface = palette.text
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
