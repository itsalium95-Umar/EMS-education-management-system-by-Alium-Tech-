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
    val glass: Color,
    val glassStrong: Color,
    val border: Color,
    val specular: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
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
        bgGlowTopLeft = Color(0x2438BDF8),
        bgGlowTopRight = Color(0x1F6366F1),
        glass = Color(0x0DFFFFFF),
        glassStrong = Color(0xEE121216),
        border = Color(0x29FFFFFF),
        specular = Color(0x52FFFFFF),
        text = Color(0xFFF8FAFC),
        muted = Color(0xFF94A3B8),
        accent = Color(0xFF38BDF8),
        accentInk = Color(0xFF021019),
        good = Color(0xFF22C55E),
        warn = Color(0xFFF59E0B),
        bad = Color(0xFFEF4444),
        dockBg = Color(0xF00A0A0C),
        isDark = true
    )
    ThemeSkin.NAVY -> LiquidGlassPalette(
        bg = Color(0xFF071226),
        bgGlowTopLeft = Color(0x383B82F6),
        bgGlowTopRight = Color(0x290EA5E9),
        glass = Color(0x0FFFFFFF),
        glassStrong = Color(0xF00C1A34),
        border = Color(0x3893C5FD),
        specular = Color(0x61BFDBFE),
        text = Color(0xFFF1F5F9),
        muted = Color(0xFF93C5FD),
        accent = Color(0xFF60A5FA),
        accentInk = Color(0xFF06152F),
        good = Color(0xFF22C55E),
        warn = Color(0xFFF59E0B),
        bad = Color(0xFFEF4444),
        dockBg = Color(0xF208142A),
        isDark = true
    )
    ThemeSkin.DAYLIGHT -> LiquidGlassPalette(
        bg = Color(0xFFEEF4FB),
        bgGlowTopLeft = Color(0x3338BDF8),
        bgGlowTopRight = Color(0x1F6366F1),
        glass = Color(0xC8FFFFFF),
        glassStrong = Color(0xF5FFFFFF),
        border = Color(0x220F172A),
        specular = Color(0xF2FFFFFF),
        text = Color(0xFF0F172A),
        muted = Color(0xFF475569),
        accent = Color(0xFF0284C7),
        accentInk = Color(0xFFFFFFFF),
        good = Color(0xFF16A34A),
        warn = Color(0xFFD97706),
        bad = Color(0xFFDC2626),
        dockBg = Color(0xF2FFFFFF),
        isDark = false
    )
    ThemeSkin.EMERALD -> LiquidGlassPalette(
        bg = Color(0xFF041714),
        bgGlowTopLeft = Color(0x3810B981),
        bgGlowTopRight = Color(0x242DD4BF),
        glass = Color(0x0EFFFFFF),
        glassStrong = Color(0xF007221D),
        border = Color(0x336EE7B7),
        specular = Color(0x59A7F3D0),
        text = Color(0xFFECFDF5),
        muted = Color(0xFF86EFAC),
        accent = Color(0xFF34D399),
        accentInk = Color(0xFF022C22),
        good = Color(0xFF22C55E),
        warn = Color(0xFFF59E0B),
        bad = Color(0xFFEF4444),
        dockBg = Color(0xF2051A16),
        isDark = true
    )
}

val LocalGlassPalette = staticCompositionLocalOf { paletteFor(ThemeSkin.AMOLED) }

/**
 * Pure Crystal-Clear Liquid Glass modifier: zero RenderEffect/blur for battery efficiency.
 */
fun Modifier.crystalGlass(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = 20.dp,
    strong: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val fill = if (strong) palette.glassStrong else palette.glass
    val borderBrush = Brush.verticalGradient(
        colors = listOf(palette.specular, palette.border)
    )
    return this
        .clip(shape)
        .background(fill, shape)
        .border(BorderStroke(0.8.dp, borderBrush), shape)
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
            onPrimary = palette.accentInk,
            background = palette.bg,
            surface = palette.glassStrong,
            onBackground = palette.text,
            onSurface = palette.text
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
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
