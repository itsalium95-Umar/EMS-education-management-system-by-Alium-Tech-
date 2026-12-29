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
    val surfaceSubtle: Color,
    val border: Color,
    val borderSubtle: Color,
    val specular: Color,
    val rimBottom: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val tone2: Color,
    val tone3: Color,
    val accentInk: Color,
    val accentContainer: Color,
    val good: Color,
    val warn: Color,
    val bad: Color,
    val dockBg: Color,
    val isDark: Boolean
)

fun paletteFor(skin: ThemeSkin): LiquidGlassPalette = when (skin) {
    ThemeSkin.AMOLED -> LiquidGlassPalette(
        bg = Color(0xFF000000),
        bgGlowTopLeft = Color(0x1C38BDF8),
        bgGlowTopRight = Color(0x14818CF8),
        bgGlowBottom = Color(0x100EA5E9),
        glassHi = Color(0xFF141821),
        glass = Color(0xFF0F131B),
        glassLo = Color(0xFF0C1017),
        glassStrong = Color(0xFF161B25),
        glassStrongLo = Color(0xFF11151E),
        surfaceSubtle = Color(0xFF1A202C),
        border = Color(0x28FFFFFF),
        borderSubtle = Color(0x16FFFFFF),
        specular = Color(0x3DFFFFFF),
        rimBottom = Color(0x1A818CF8),
        text = Color(0xFFF8FAFC),
        muted = Color(0xFF94A3B8),
        accent = Color(0xFF38BDF8),
        tone2 = Color(0xFF818CF8),
        tone3 = Color(0xFF0EA5E9),
        accentInk = Color(0xFF03141E),
        accentContainer = Color(0x2438BDF8),
        good = Color(0xFF22C55E),
        warn = Color(0xFFF59E0B),
        bad = Color(0xFFF87171),
        dockBg = Color(0xF50E1219),
        isDark = true
    )
    ThemeSkin.NAVY -> LiquidGlassPalette(
        bg = Color(0xFF071123),
        bgGlowTopLeft = Color(0x2460A5FA),
        bgGlowTopRight = Color(0x1A38BDF8),
        bgGlowBottom = Color(0x14A78BFA),
        glassHi = Color(0xFF10203C),
        glass = Color(0xFF0C1A32),
        glassLo = Color(0xFF0A162B),
        glassStrong = Color(0xFF132544),
        glassStrongLo = Color(0xFF0E1D37),
        surfaceSubtle = Color(0xFF182D50),
        border = Color(0x2E93C5FD),
        borderSubtle = Color(0x1A93C5FD),
        specular = Color(0x42DBEAFE),
        rimBottom = Color(0x1FA78BFA),
        text = Color(0xFFF1F5F9),
        muted = Color(0xFF9BBCE8),
        accent = Color(0xFF60A5FA),
        tone2 = Color(0xFF38BDF8),
        tone3 = Color(0xFFA78BFA),
        accentInk = Color(0xFF05142C),
        accentContainer = Color(0x2660A5FA),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        bad = Color(0xFFF87171),
        dockBg = Color(0xF50D1C36),
        isDark = true
    )
    ThemeSkin.DAYLIGHT -> LiquidGlassPalette(
        bg = Color(0xFFF3F6FA),
        bgGlowTopLeft = Color(0x1A0284C7),
        bgGlowTopRight = Color(0x124F46E5),
        bgGlowBottom = Color(0x0F0D9488),
        glassHi = Color(0xFFFFFFFF),
        glass = Color(0xFFFCFDFF),
        glassLo = Color(0xFFF8FAFC),
        glassStrong = Color(0xFFFFFFFF),
        glassStrongLo = Color(0xFFF8FAFD),
        surfaceSubtle = Color(0xFFE9EFF7),
        border = Color(0x240F172A),
        borderSubtle = Color(0x140F172A),
        specular = Color(0xFFFFFFFF),
        rimBottom = Color(0x1F0284C7),
        text = Color(0xFF0F172A),
        muted = Color(0xFF526277),
        accent = Color(0xFF0369A1),
        tone2 = Color(0xFF4338CA),
        tone3 = Color(0xFF0F766E),
        accentInk = Color(0xFFFFFFFF),
        accentContainer = Color(0x1A0369A1),
        good = Color(0xFF15803D),
        warn = Color(0xFFB45309),
        bad = Color(0xFFDC2626),
        dockBg = Color(0xFAFFFFFF),
        isDark = false
    )
    ThemeSkin.EMERALD -> LiquidGlassPalette(
        bg = Color(0xFF041411),
        bgGlowTopLeft = Color(0x2234D399),
        bgGlowTopRight = Color(0x182DD4BF),
        bgGlowBottom = Color(0x12A3E635),
        glassHi = Color(0xFF0A221D),
        glass = Color(0xFF081C18),
        glassLo = Color(0xFF061714),
        glassStrong = Color(0xFF0D2923),
        glassStrongLo = Color(0xFF09201B),
        surfaceSubtle = Color(0xFF12342C),
        border = Color(0x2E6EE7B7),
        borderSubtle = Color(0x186EE7B7),
        specular = Color(0x40D1FAE5),
        rimBottom = Color(0x1E2DD4BF),
        text = Color(0xFFECFDF5),
        muted = Color(0xFF9BE4C3),
        accent = Color(0xFF34D399),
        tone2 = Color(0xFF2DD4BF),
        tone3 = Color(0xFFA3E635),
        accentInk = Color(0xFF03231B),
        accentContainer = Color(0x2434D399),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        bad = Color(0xFFF87171),
        dockBg = Color(0xF5081D18),
        isDark = true
    )
    ThemeSkin.TWILIGHT -> LiquidGlassPalette(
        bg = Color(0xFF0C0818),
        bgGlowTopLeft = Color(0x24C084FC),
        bgGlowTopRight = Color(0x18F472B6),
        bgGlowBottom = Color(0x1238BDF8),
        glassHi = Color(0xFF18112D),
        glass = Color(0xFF140E26),
        glassLo = Color(0xFF100B1F),
        glassStrong = Color(0xFF1D1536),
        glassStrongLo = Color(0xFF16102A),
        surfaceSubtle = Color(0xFF261C45),
        border = Color(0x2ED8B4FE),
        borderSubtle = Color(0x1AD8B4FE),
        specular = Color(0x40F3E8FF),
        rimBottom = Color(0x20F472B6),
        text = Color(0xFFFAF5FF),
        muted = Color(0xFFCBB1EA),
        accent = Color(0xFFC084FC),
        tone2 = Color(0xFFF472B6),
        tone3 = Color(0xFF38BDF8),
        accentInk = Color(0xFF180826),
        accentContainer = Color(0x26C084FC),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        bad = Color(0xFFFB7185),
        dockBg = Color(0xF5140E27),
        isDark = true
    )
    ThemeSkin.AMBER -> LiquidGlassPalette(
        bg = Color(0xFF120D08),
        bgGlowTopLeft = Color(0x22FBBF24),
        bgGlowTopRight = Color(0x16FB7185),
        bgGlowBottom = Color(0x1234D399),
        glassHi = Color(0xFF21170F),
        glass = Color(0xFF1B130C),
        glassLo = Color(0xFF17100A),
        glassStrong = Color(0xFF271C12),
        glassStrongLo = Color(0xFF1F160E),
        surfaceSubtle = Color(0xFF312316),
        border = Color(0x2EFCD34D),
        borderSubtle = Color(0x1AFCD34D),
        specular = Color(0x40FEF9C3),
        rimBottom = Color(0x1EFB7185),
        text = Color(0xFFFFFBEB),
        muted = Color(0xFFE7C778),
        accent = Color(0xFFFBBF24),
        tone2 = Color(0xFFFB7185),
        tone3 = Color(0xFF34D399),
        accentInk = Color(0xFF1C1003),
        accentContainer = Color(0x24FBBF24),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        bad = Color(0xFFFB7185),
        dockBg = Color(0xF51B130C),
        isDark = true
    )
}

val LocalGlassPalette = staticCompositionLocalOf { paletteFor(ThemeSkin.AMOLED) }

/**
 * Refined surface modifier with clean hairline specular border and zero heavy blur.
 */
fun Modifier.crystalGlass(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = EmsRadius.lg,
    strong: Boolean = false
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = if (strong) {
        Brush.verticalGradient(colors = listOf(palette.glassStrong, palette.glassStrongLo))
    } else {
        Brush.verticalGradient(colors = listOf(palette.glassHi, palette.glass))
    }
    val borderBrush = Brush.verticalGradient(
        colors = listOf(palette.border, palette.borderSubtle)
    )
    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(BorderStroke(EmsSize.borderThin, borderBrush), shape)
}

/**
 * Tonal gradient surface reserved for primary CTAs and active navigation pills.
 */
fun Modifier.toneGradientSurface(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = EmsRadius.md,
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
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.text,
            secondary = palette.tone2,
            onSecondary = palette.accentInk,
            tertiary = palette.tone3,
            onTertiary = palette.accentInk,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.glassStrong,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceSubtle,
            onSurfaceVariant = palette.muted,
            surfaceContainerLowest = palette.bg,
            surfaceContainerLow = palette.glassLo,
            surfaceContainer = palette.glass,
            surfaceContainerHigh = palette.glassStrong,
            surfaceContainerHighest = palette.surfaceSubtle,
            outline = palette.border,
            outlineVariant = palette.borderSubtle,
            error = palette.bad,
            onError = palette.accentInk
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentInk,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.text,
            secondary = palette.tone2,
            onSecondary = palette.accentInk,
            tertiary = palette.tone3,
            onTertiary = palette.accentInk,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.glassStrong,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceSubtle,
            onSurfaceVariant = palette.muted,
            surfaceContainerLowest = palette.glassHi,
            surfaceContainerLow = palette.glassLo,
            surfaceContainer = palette.glass,
            surfaceContainerHigh = palette.glassStrong,
            surfaceContainerHighest = palette.surfaceSubtle,
            outline = palette.border,
            outlineVariant = palette.borderSubtle,
            error = palette.bad,
            onError = palette.accentInk
        )
    }

    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EmsTypography,
            content = content
        )
    }
}
