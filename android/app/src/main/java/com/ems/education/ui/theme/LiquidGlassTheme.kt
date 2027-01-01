package com.ems.education.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.ems.education.model.ThemeSkin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class LiquidGlassPalette(
    val bg: Color,
    val bgGlowTopLeft: Color,
    val bgGlowTopRight: Color,
    val bgGlowBottom: Color,
    val heroStart: Color,
    val heroEnd: Color,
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
        bgGlowTopLeft = Color(0x2A38BDF8),
        bgGlowTopRight = Color(0x20818CF8),
        bgGlowBottom = Color(0x140EA5E9),
        heroStart = Color(0x380EA5E9),
        heroEnd = Color(0x00000000),
        glassHi = Color(0xD6151B26),
        glass = Color(0xB80C1018),
        glassLo = Color(0xA6070A0F),
        glassStrong = Color(0xEB181F2D),
        glassStrongLo = Color(0xDB0E131C),
        surfaceSubtle = Color(0xBD1A2130),
        border = Color(0x38FFFFFF),
        borderSubtle = Color(0x1FFFFFFF),
        specular = Color(0x66FFFFFF),
        rimBottom = Color(0x26818CF8),
        text = Color(0xFFF8FAFC),
        muted = Color(0xFF94A3B8),
        accent = Color(0xFF38BDF8),
        tone2 = Color(0xFF818CF8),
        tone3 = Color(0xFF0EA5E9),
        accentInk = Color(0xFF03141E),
        accentContainer = Color(0x2938BDF8),
        good = Color(0xFF22C55E),
        warn = Color(0xFFF59E0B),
        bad = Color(0xFFF87171),
        dockBg = Color(0x520B111C),
        isDark = true
    )
    ThemeSkin.NAVY -> LiquidGlassPalette(
        bg = Color(0xFF061022),
        bgGlowTopLeft = Color(0x2C60A5FA),
        bgGlowTopRight = Color(0x2238BDF8),
        bgGlowBottom = Color(0x18A78BFA),
        heroStart = Color(0x423B82F6),
        heroEnd = Color(0x00061022),
        glassHi = Color(0xD4122444),
        glass = Color(0xBA0C1A34),
        glassLo = Color(0xA609142A),
        glassStrong = Color(0xEB162B50),
        glassStrongLo = Color(0xDE0E1E3B),
        surfaceSubtle = Color(0xBF1A3056),
        border = Color(0x3A93C5FD),
        borderSubtle = Color(0x1F93C5FD),
        specular = Color(0x66DBEAFE),
        rimBottom = Color(0x28A78BFA),
        text = Color(0xFFF1F5F9),
        muted = Color(0xFF9BBCE8),
        accent = Color(0xFF60A5FA),
        tone2 = Color(0xFF38BDF8),
        tone3 = Color(0xFFA78BFA),
        accentInk = Color(0xFF05142C),
        accentContainer = Color(0x2B60A5FA),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        bad = Color(0xFFF87171),
        dockBg = Color(0x5C0C1D3A),
        isDark = true
    )
    ThemeSkin.DAYLIGHT -> LiquidGlassPalette(
        bg = Color(0xFFF1F5F9),
        bgGlowTopLeft = Color(0x240284C7),
        bgGlowTopRight = Color(0x1A6366F1),
        bgGlowBottom = Color(0x140D9488),
        heroStart = Color(0x2E0284C7),
        heroEnd = Color(0x00F1F5F9),
        glassHi = Color(0xEBFFFFFF),
        glass = Color(0xD9F8FBFF),
        glassLo = Color(0xCCF1F6FC),
        glassStrong = Color(0xF7FFFFFF),
        glassStrongLo = Color(0xEBF4F8FD),
        surfaceSubtle = Color(0xCCE5EDF6),
        border = Color(0x2E0F172A),
        borderSubtle = Color(0x180F172A),
        specular = Color(0xFFFFFFFF),
        rimBottom = Color(0x240284C7),
        text = Color(0xFF0F172A),
        muted = Color(0xFF475569),
        accent = Color(0xFF0284C7),
        tone2 = Color(0xFF4F46E5),
        tone3 = Color(0xFF0D9488),
        accentInk = Color(0xFFFFFFFF),
        accentContainer = Color(0x1F0284C7),
        good = Color(0xFF15803D),
        warn = Color(0xFFB45309),
        bad = Color(0xFFDC2626),
        dockBg = Color(0x94FFFFFF),
        isDark = false
    )
    ThemeSkin.EMERALD -> LiquidGlassPalette(
        bg = Color(0xFF03120F),
        bgGlowTopLeft = Color(0x2834D399),
        bgGlowTopRight = Color(0x1E2DD4BF),
        bgGlowBottom = Color(0x14A3E635),
        heroStart = Color(0x3D10B981),
        heroEnd = Color(0x0003120F),
        glassHi = Color(0xD40C2721),
        glass = Color(0xB8081C18),
        glassLo = Color(0xA6051612),
        glassStrong = Color(0xEB0E2E27),
        glassStrongLo = Color(0xDE08201B),
        surfaceSubtle = Color(0xBD13372E),
        border = Color(0x386EE7B7),
        borderSubtle = Color(0x1F6EE7B7),
        specular = Color(0x5CECFDF5),
        rimBottom = Color(0x262DD4BF),
        text = Color(0xFFECFDF5),
        muted = Color(0xFF9BE4C3),
        accent = Color(0xFF34D399),
        tone2 = Color(0xFF2DD4BF),
        tone3 = Color(0xFFA3E635),
        accentInk = Color(0xFF03231B),
        accentContainer = Color(0x2934D399),
        good = Color(0xFF34D399),
        warn = Color(0xFFFBBF24),
        bad = Color(0xFFF87171),
        dockBg = Color(0x58071E19),
        isDark = true
    )
    ThemeSkin.TWILIGHT -> LiquidGlassPalette(
        bg = Color(0xFF0C0818),
        bgGlowTopLeft = Color(0x24C084FC),
        bgGlowTopRight = Color(0x18F472B6),
        bgGlowBottom = Color(0x1238BDF8),
        heroStart = Color(0x38C084FC),
        heroEnd = Color(0x000C0818),
        glassHi = Color(0xD418112D),
        glass = Color(0xB8140E26),
        glassLo = Color(0xA6100B1F),
        glassStrong = Color(0xEB1D1536),
        glassStrongLo = Color(0xDE16102A),
        surfaceSubtle = Color(0xBF261C45),
        border = Color(0x38D8B4FE),
        borderSubtle = Color(0x1FD8B4FE),
        specular = Color(0x5CF3E8FF),
        rimBottom = Color(0x24F472B6),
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
        dockBg = Color(0x5C150E2B),
        isDark = true
    )
    ThemeSkin.AMBER -> LiquidGlassPalette(
        bg = Color(0xFF120D08),
        bgGlowTopLeft = Color(0x22FBBF24),
        bgGlowTopRight = Color(0x16FB7185),
        bgGlowBottom = Color(0x1234D399),
        heroStart = Color(0x38F59E0B),
        heroEnd = Color(0x00120D08),
        glassHi = Color(0xD421170F),
        glass = Color(0xB81B130C),
        glassLo = Color(0xA617100A),
        glassStrong = Color(0xEB271C12),
        glassStrongLo = Color(0xDE1F160E),
        surfaceSubtle = Color(0xBF312316),
        border = Color(0x38FCD34D),
        borderSubtle = Color(0x1FFCD34D),
        specular = Color(0x5CFEF9C3),
        rimBottom = Color(0x24FB7185),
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
        dockBg = Color(0x5C1E140B),
        isDark = true
    )
}

val LocalGlassPalette = staticCompositionLocalOf { paletteFor(ThemeSkin.AMOLED) }
val LocalSpecularPhase = staticCompositionLocalOf { 0f }

/**
 * Lightweight 120Hz directional ambient light wash over pure AMOLED / dark canvas.
 * Zero RenderEffect, zero BlurMaskFilter — pure radial gradient washes.
 */
@Composable
fun AmbientLightBackdrop(
    palette: LiquidGlassPalette,
    modifier: Modifier = Modifier
) {
    val phase = LocalSpecularPhase.current
    Canvas(modifier = modifier.fillMaxSize()) {
        val driftX = sin(phase * 2.0 * PI).toFloat() * (size.width * 0.06f)
        val driftY = cos(phase * 2.0 * PI).toFloat() * (size.height * 0.03f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.bgGlowTopLeft, Color.Transparent),
                center = Offset(size.width * 0.18f + driftX, size.height * 0.04f + driftY),
                radius = size.width * 0.85f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.bgGlowTopRight, Color.Transparent),
                center = Offset(size.width * 0.86f - driftX, size.height * 0.16f - driftY),
                radius = size.width * 0.72f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.bgGlowBottom, Color.Transparent),
                center = Offset(size.width * 0.5f + driftX * 0.5f, size.height * 0.92f),
                radius = size.width * 0.78f
            )
        )
    }
}

/**
 * Spatial Liquid Glass surface using translucent layered fills and dynamic specular edge highlights.
 * Zero heavy blur — silky smooth 120Hz performance and battery safe on AMOLED.
 */
fun Modifier.crystalGlass(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = EmsRadius.lg,
    strong: Boolean = false,
    specularPhase: Float = 0f
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = if (strong) {
        Brush.linearGradient(
            colors = listOf(palette.glassStrong, palette.glassStrongLo),
            start = Offset(0f, 0f),
            end = Offset(600f, 900f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(palette.glassHi, palette.glass, palette.glassLo),
            start = Offset(0f, 0f),
            end = Offset(650f, 950f)
        )
    }

    val sweepShift = sin(specularPhase * 2.0 * PI).toFloat() * 140f
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            palette.specular,
            palette.border,
            palette.borderSubtle,
            palette.rimBottom
        ),
        start = Offset(sweepShift, 0f),
        end = Offset(620f + sweepShift, 620f)
    )

    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(BorderStroke(EmsSize.borderThin, borderBrush), shape)
}

/**
 * Elevated spotlight glass card modifier for critical hero KPIs.
 */
fun Modifier.spotlightGlass(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = EmsRadius.lg,
    specularPhase: Float = 0f
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.linearGradient(
        colors = listOf(
            palette.accentContainer.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
            palette.glassStrong,
            palette.glassLo
        ),
        start = Offset(0f, 0f),
        end = Offset(720f, 680f)
    )
    val sweepShift = cos(specularPhase * 2.0 * PI).toFloat() * 140f
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            palette.specular,
            palette.accent.copy(alpha = 0.34f),
            palette.borderSubtle
        ),
        start = Offset(sweepShift, 0f),
        end = Offset(700f + sweepShift, 520f)
    )
    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(BorderStroke(EmsSize.borderThin, borderBrush), shape)
}

/**
 * Tonal gradient surface reserved for primary CTAs and sliding Liquid Glass navigation pills.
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

/**
 * Subtle translucent Liquid Glass bottom dock shell (zero heavy blur).
 */
fun Modifier.crystalGlassDock(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = EmsRadius.lg,
    specularPhase: Float = 0f
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            if (palette.isDark) palette.glassHi.copy(alpha = 0.86f) else palette.glassStrong.copy(alpha = 0.94f),
            palette.dockBg
        )
    )
    val sweepShift = sin(specularPhase * 2.0 * PI).toFloat() * 110f
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            palette.specular.copy(alpha = if (palette.isDark) 0.22f else 0.72f),
            palette.border,
            palette.borderSubtle
        ),
        start = Offset(sweepShift, 0f),
        end = Offset(640f + sweepShift, 180f)
    )
    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(BorderStroke(EmsSize.borderThin, rimBrush), shape)
}

/**
 * Understated translucent active pill indicator inside the navigation dock.
 */
fun Modifier.crystalGlassPill(
    palette: LiquidGlassPalette,
    cornerRadius: Dp = EmsRadius.md,
    specularPhase: Float = 0f
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.14f),
            palette.accent.copy(alpha = if (palette.isDark) 0.10f else 0.08f)
        )
    )
    val sweepShift = cos(specularPhase * 2.0 * PI).toFloat() * 80f
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            palette.accent.copy(alpha = 0.36f),
            palette.border,
            palette.borderSubtle
        ),
        start = Offset(sweepShift, 0f),
        end = Offset(240f + sweepShift, 140f)
    )
    return this
        .clip(shape)
        .background(fillBrush, shape)
        .border(BorderStroke(EmsSize.borderThin, rimBrush), shape)
}

@Composable
fun EmsLiquidGlassTheme(
    skin: ThemeSkin,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(skin)
    val transition = rememberInfiniteTransition(label = "liquid_specular")
    val specularPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "specular_phase"
    )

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

    CompositionLocalProvider(
        LocalGlassPalette provides palette,
        LocalSpecularPhase provides specularPhase
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EmsTypography,
            content = content
        )
    }
}
