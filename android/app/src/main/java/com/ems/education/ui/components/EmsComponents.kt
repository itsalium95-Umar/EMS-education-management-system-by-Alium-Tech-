package com.ems.education.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.ems.education.R
import com.ems.education.ui.theme.EmsRadius
import com.ems.education.ui.theme.EmsSize
import com.ems.education.ui.theme.EmsSpacing
import com.ems.education.ui.theme.EmsType
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.LocalSpecularPhase
import com.ems.education.ui.theme.crystalGlass
import com.ems.education.ui.theme.toneGradientSurface
import com.ems.education.viewmodel.DynamicIslandTask
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

/**
 * Momentum projection & spring rubber-band overscroll modifier for vertical scrollable lists.
 * Intercepts edge overscroll without interfering with normal flings.
 */
fun Modifier.emsRubberBandOverscroll(enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this
    val scope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val cur = offsetY.value
                if (cur != 0f && source == NestedScrollSource.UserInput) {
                    val sameDirection = (cur > 0f && available.y < 0f) || (cur < 0f && available.y > 0f)
                    if (sameDirection) {
                        val next = if (cur > 0f) (cur + available.y).coerceAtLeast(0f) else (cur + available.y).coerceAtMost(0f)
                        val consumed = next - cur
                        scope.launch { offsetY.snapTo(next) }
                        return Offset(0f, consumed)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    val cur = offsetY.value
                    val damping = 0.34f / (1f + abs(cur) / 140f)
                    val target = (cur + available.y * damping).coerceIn(-120f, 120f)
                    scope.launch { offsetY.snapTo(target) }
                    return available
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (abs(available.y) > 400f && offsetY.value == 0f) {
                    val kick = (available.y * 0.015f).coerceIn(-48f, 48f)
                    offsetY.snapTo(kick)
                }
                if (offsetY.value != 0f) {
                    offsetY.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                return Velocity.Zero
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer { translationY = offsetY.value }
}

/**
 * Lightweight AMOLED-safe progressive top/bottom gradient fade masks (zero blur).
 */
fun Modifier.emsProgressiveFadeEdges(
    edgeColor: Color,
    topFade: Dp = 16.dp,
    bottomFade: Dp = 32.dp
): Modifier = drawWithContent {
    drawContent()
    val topPx = topFade.toPx().coerceAtMost(size.height * 0.2f)
    val bottomPx = bottomFade.toPx().coerceAtMost(size.height * 0.25f)
    if (topPx > 0f) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(edgeColor.copy(alpha = 0.85f), Color.Transparent),
                startY = 0f,
                endY = topPx
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, topPx)
        )
    }
    if (bottomPx > 0f) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, edgeColor.copy(alpha = 0.92f)),
                startY = size.height - bottomPx,
                endY = size.height
            ),
            topLeft = Offset(0f, size.height - bottomPx),
            size = Size(size.width, bottomPx)
        )
    }
}

/**
 * Compact persistent Dynamic Island morph pill displaying real live background tasks
 * (PDF generation, backup export/restore, attendance saves) or today's active exam/period.
 */
@Composable
fun EmsDynamicIsland(
    task: DynamicIslandTask,
    activePeriodText: String?,
    onClickActivePeriod: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalGlassPalette.current
    val specularPhase = LocalSpecularPhase.current
    val haptics = LocalHapticFeedback.current

    val isLive = task !is DynamicIslandTask.Idle
    val hasPeriod = !activePeriodText.isNullOrBlank()

    Surface(
        modifier = modifier
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMedium
                )
            )
            .clip(RoundedCornerShape(EmsRadius.pill))
            .then(
                if (!isLive && hasPeriod && onClickActivePeriod != null) {
                    Modifier.clickable(role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClickActivePeriod()
                    }
                } else Modifier
            ),
        shape = RoundedCornerShape(EmsRadius.pill),
        color = p.glassStrong,
        border = BorderStroke(
            width = EmsSize.borderThin,
            brush = Brush.linearGradient(
                colors = listOf(
                    if (isLive) p.accent.copy(alpha = 0.7f) else p.specular,
                    p.border
                )
            )
        )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isLive || hasPeriod) EmsSpacing.sm else EmsSpacing.xs,
                vertical = EmsSpacing.xs
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
        ) {
            when (task) {
                is DynamicIslandTask.Running -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = p.accent
                    )
                    Text(
                        text = task.label,
                        style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                is DynamicIslandTask.Completed -> {
                    Icon(
                        imageVector = if (task.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (task.isError) p.bad else p.good,
                        modifier = Modifier.size(EmsSize.iconSm)
                    )
                    Text(
                        text = task.label,
                        style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                        color = if (task.isError) p.bad else p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DynamicIslandTask.Idle -> {
                    val dotColor = if (hasPeriod) p.accent else p.good
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                dotColor.copy(
                                    alpha = (0.72f + 0.25f * kotlin.math.sin(specularPhase * 6.28f)).coerceIn(0.45f, 1f)
                                )
                            )
                    )
                    Text(
                        text = activePeriodText ?: "Offline Vault",
                        style = EmsType.Label.copy(fontWeight = FontWeight.Medium),
                        color = if (hasPeriod) p.text else p.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun EmsDivider(modifier: Modifier = Modifier) {
    val p = LocalGlassPalette.current
    HorizontalDivider(
        modifier = modifier,
        thickness = EmsSize.borderThin,
        color = p.borderSubtle
    )
}

@Composable
fun EmsSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    val p = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = EmsType.SectionHeading,
            color = p.text,
            textAlign = TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailing.isNullOrBlank()) {
            Spacer(Modifier.width(EmsSpacing.xs))
            if (onTrailingClick != null) {
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTrailingClick()
                    },
                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs, vertical = EmsSpacing.xxs),
                    modifier = Modifier
                        .widthIn(max = 176.dp)
                        .defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                ) {
                    Text(
                        text = trailing,
                        style = EmsType.Secondary.copy(fontWeight = FontWeight.SemiBold),
                        color = p.accent,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = trailing,
                    style = EmsType.Secondary,
                    color = p.muted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 176.dp)
                )
            }
        }
    }
}

/**
 * Spatial Liquid Glass segmented control with sliding liquid capsule for uniform tabs
 * and horizontal scroll mode for multi-item sections.
 */
@Composable
fun EmsSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    val p = LocalGlassPalette.current
    val specularPhase = LocalSpecularPhase.current
    val haptics = LocalHapticFeedback.current
    val safeSelected = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    val useScrollable = scrollable || options.size >= 4 || options.isEmpty()

    if (useScrollable) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .crystalGlass(p, EmsRadius.md, strong = false, specularPhase = specularPhase)
                .horizontalScroll(rememberScrollState())
                .padding(EmsSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == safeSelected
                Box(
                    modifier = Modifier
                        .widthIn(min = 88.dp)
                        .defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                        .then(
                            if (selected) Modifier.toneGradientSurface(p, EmsRadius.xs)
                            else Modifier.clip(RoundedCornerShape(EmsRadius.xs))
                        )
                        .clickable(role = Role.Tab) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        }
                        .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = EmsType.Label.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (selected) p.accentInk else p.muted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    } else {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .crystalGlass(p, EmsRadius.md, strong = false, specularPhase = specularPhase)
                .padding(EmsSpacing.xs)
        ) {
            val count = options.size.coerceAtLeast(1)
            val gap = EmsSpacing.xs
            val totalGap = gap * (count - 1)
            val slotWidth = ((maxWidth - totalGap) / count).coerceAtLeast(0.dp)
            val indicatorX by animateDpAsState(
                targetValue = (slotWidth + gap) * safeSelected,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "segment_pill_slide"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorX)
                    .width(slotWidth)
                    .height(EmsSize.compactButtonHeight)
                    .toneGradientSurface(p, EmsRadius.xs)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                options.forEachIndexed { index, label ->
                    val selected = index == safeSelected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(EmsSize.compactButtonHeight)
                            .clip(RoundedCornerShape(EmsRadius.xs))
                            .clickable(role = Role.Tab) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(index)
                            }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = EmsType.Label.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            color = if (selected) p.accentInk else p.muted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fluid Expanding Search Bar: displays section title + sleek glass Search icon button,
 * expanding smoothly on tap into an active search field with clear & collapse support.
 */
@Composable
fun EmsExpandingSearchHeader(
    title: String,
    subtitle: String? = null,
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    isPageTitle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalGlassPalette.current
    val specularPhase = LocalSpecularPhase.current
    val haptics = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(query.isNotEmpty()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(expanded) {
        if (expanded) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    AnimatedContent(
        targetState = expanded || query.isNotEmpty(),
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(
                initialScale = 0.96f,
                transformOrigin = TransformOrigin(1f, 0.5f),
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
            )).togetherWith(
                fadeOut(tween(140)) + scaleOut(
                    targetScale = 0.97f,
                    transformOrigin = TransformOrigin(1f, 0.5f)
                )
            )
        },
        modifier = modifier.fillMaxWidth(),
        label = "fluid_expanding_search"
    ) { isSearching ->
        if (!isSearching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = EmsSize.minTouchTarget),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = if (isPageTitle) EmsType.PageHeading else EmsType.SectionHeading,
                        color = p.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = EmsType.Secondary,
                            color = p.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                        .crystalGlass(p, EmsRadius.pill, strong = false, specularPhase = specularPhase)
                        .clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            expanded = true
                        }
                        .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search $title",
                        tint = p.accent,
                        modifier = Modifier.size(EmsSize.iconSm)
                    )
                    Text(
                        text = "Search",
                        style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                        color = p.text,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
            ) {
                EmsSearchField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = placeholder,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                )
                Box(
                    modifier = Modifier
                        .size(EmsSize.buttonHeight)
                        .crystalGlass(p, EmsRadius.md, strong = false, specularPhase = specularPhase)
                        .clickable(role = Role.Button) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQueryChange("")
                            expanded = false
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close search",
                        tint = p.muted,
                        modifier = Modifier.size(EmsSize.iconMd)
                    )
                }
            }
        }
    }
}

@Composable
fun EmsSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val p = LocalGlassPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                style = EmsType.Secondary,
                color = p.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(EmsSize.iconMd)
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = p.muted,
                        modifier = Modifier.size(EmsSize.iconSm)
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = RoundedCornerShape(EmsRadius.md),
        textStyle = EmsType.Body.copy(color = p.text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = p.text,
            unfocusedTextColor = p.text,
            focusedContainerColor = p.surfaceSubtle.copy(alpha = 0.72f),
            unfocusedContainerColor = p.surfaceSubtle.copy(alpha = 0.56f),
            focusedBorderColor = p.accent,
            unfocusedBorderColor = p.border,
            cursorColor = p.accent
        ),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = EmsSize.buttonHeight)
    )
}

/**
 * Water-drop squash-and-stretch spring switch with tactile haptic feedback.
 */
@Composable
fun EmsSquashSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    val trackColor by animateColorAsState(
        targetValue = if (checked) p.accent else p.surfaceSubtle,
        animationSpec = tween(180),
        label = "switch_track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = spring(
            dampingRatio = 0.64f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_thumb_x"
    )
    val thumbWidth by animateDpAsState(
        targetValue = if (pressed) 28.dp else 24.dp,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_squash_w"
    )
    val thumbScaleY by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_squash_y"
    )

    Box(
        modifier = modifier
            .width(56.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(EmsRadius.pill))
            .background(trackColor)
            .border(
                width = EmsSize.borderThin,
                color = if (checked) p.accent else p.border,
                shape = RoundedCornerShape(EmsRadius.pill)
            )
            .pointerInput(checked) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCheckedChange(!checked)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = if (checked && pressed) thumbOffset - 4.dp else thumbOffset)
                .width(thumbWidth)
                .height(24.dp)
                .graphicsLayer { scaleY = thumbScaleY }
                .clip(RoundedCornerShape(EmsRadius.pill))
                .background(if (checked) p.accentInk else p.text)
        )
    }
}

/**
 * Tactile water-drop squash-and-stretch toggle pill for P/A/L attendance and AB exam toggles.
 */
@Composable
fun EmsSquashToggleChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    val scaleX by animateFloatAsState(
        targetValue = when {
            pressed -> 1.14f
            selected -> 1.04f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "chip_squash_x"
    )
    val scaleY by animateFloatAsState(
        targetValue = when {
            pressed -> 0.86f
            selected -> 1f
            else -> 0.96f
        },
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "chip_squash_y"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeColor else p.surfaceSubtle,
        animationSpec = tween(160),
        label = "chip_bg"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = EmsSize.compactButtonHeight, minHeight = EmsSize.compactButtonHeight)
            .graphicsLayer {
                this.scaleX = scaleX
                this.scaleY = scaleY
            }
            .clip(RoundedCornerShape(EmsRadius.xs))
            .background(bgColor)
            .border(
                width = EmsSize.borderThin,
                color = if (selected) activeColor else p.borderSubtle,
                shape = RoundedCornerShape(EmsRadius.xs)
            )
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                )
            }
            .padding(horizontal = EmsSpacing.xs),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = EmsType.Label.copy(fontWeight = FontWeight.Bold),
            color = if (selected) p.accentInk else p.text,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Tactile Hold-to-Confirm button with fluid progress fill and haptic completion tick
 * to protect destructive actions, restores, fee voiding, and report finalization.
 */
@Composable
fun EmsHoldToConfirmButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = true,
    holdDurationMs: Long = 850L
) {
    val p = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    var holding by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val scale by animateFloatAsState(
        targetValue = if (holding) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "hold_scale"
    )

    LaunchedEffect(holding) {
        if (holding) {
            completed = false
            val startTime = System.currentTimeMillis()
            while (holding) {
                val elapsed = System.currentTimeMillis() - startTime
                val pVal = (elapsed.toFloat() / holdDurationMs.toFloat()).coerceIn(0f, 1f)
                progress = pVal
                if (pVal >= 1f) {
                    completed = true
                    holding = false
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirmed()
                    break
                }
                delay(16L)
            }
        } else if (!completed) {
            progress = 0f
        }
    }

    val toneColor = if (destructive) p.bad else p.accent
    val shape = RoundedCornerShape(EmsRadius.md)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = EmsSize.buttonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(toneColor.copy(alpha = 0.14f))
            .border(EmsSize.borderThin, toneColor.copy(alpha = 0.55f), shape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        tryAwaitRelease()
                        holding = false
                        if (!completed) progress = 0f
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        drawRect(
                            color = toneColor.copy(alpha = 0.85f),
                            size = Size(size.width * progress, size.height)
                        )
                    }
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
        ) {
            Icon(
                imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = if (progress > 0.45f) p.accentInk else toneColor,
                modifier = Modifier.size(EmsSize.iconSm)
            )
            Text(
                text = if (holding) "Keep holding..." else label,
                style = EmsType.Label.copy(fontWeight = FontWeight.Bold),
                color = if (progress > 0.45f) p.accentInk else toneColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmsAvatar(
    name: String,
    imagePath: String,
    size: Dp = EmsSize.avatarSm,
    isLogo: Boolean = false,
    useDefaultBrandLogo: Boolean = false,
    modifier: Modifier = Modifier
) {
    val p = LocalGlassPalette.current
    val shape = if (isLogo) RoundedCornerShape(EmsRadius.xs) else CircleShape
    val hasValidFile = remember(imagePath) {
        imagePath.isNotBlank() && runCatching { File(imagePath).exists() }.getOrDefault(false)
    }

    when {
        hasValidFile -> {
            AsyncImage(
                model = File(imagePath),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .border(EmsSize.borderThin, p.borderSubtle, shape)
            )
        }
        useDefaultBrandLogo -> {
            Image(
                painter = painterResource(id = R.drawable.ems_brand_logo),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = modifier
                    .size(size)
                    .clip(shape)
            )
        }
        else -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(p.accentContainer)
                    .border(EmsSize.borderThin, p.border, shape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name.trim().take(1).uppercase().ifBlank { "E" },
                    style = if (size >= EmsSize.avatarLg) EmsType.Title else EmsType.Body.copy(fontWeight = FontWeight.Bold),
                    color = p.accent
                )
            }
        }
    }
}

@Composable
fun EmsEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    secondaryAction: Boolean = true,
    onAction: (() -> Unit)? = null
) {
    val p = LocalGlassPalette.current
    val specularPhase = LocalSpecularPhase.current
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .crystalGlass(p, EmsRadius.lg, specularPhase = specularPhase)
            .padding(EmsSpacing.md),
        verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .size(EmsSize.avatarSm)
                .clip(RoundedCornerShape(EmsRadius.sm))
                .background(p.accentContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(EmsSize.iconMd)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = EmsType.CardHeading,
                color = p.text,
                textAlign = TextAlign.Start
            )
            Text(
                text = subtitle,
                style = EmsType.Secondary,
                color = p.muted,
                textAlign = TextAlign.Start
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            if (secondaryAction) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction()
                    },
                    shape = RoundedCornerShape(EmsRadius.sm),
                    border = BorderStroke(EmsSize.borderThin, p.accent.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = EmsSpacing.md, vertical = 0.dp),
                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                ) {
                    Text(
                        text = actionLabel,
                        style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                        color = p.accent
                    )
                }
            } else {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAction()
                    },
                    shape = RoundedCornerShape(EmsRadius.sm),
                    contentPadding = PaddingValues(horizontal = EmsSpacing.md, vertical = 0.dp),
                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                ) {
                    Text(actionLabel, style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

@Composable
fun EmsStatusLabel(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(EmsRadius.xs))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = EmsSpacing.xs, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Origin-Aware Menu Dropdown Field: expands anchored directly to the trigger button
 * with spring TransformOrigin scale + constrained scrollable list.
 */
@Composable
fun EmsDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }

    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "dropdown_arrow"
    )

    Box(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = label,
                style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                color = p.muted,
                textAlign = TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = EmsSize.fieldHeight)
                    .clip(RoundedCornerShape(EmsRadius.md))
                    .background(p.surfaceSubtle.copy(alpha = 0.72f))
                    .border(EmsSize.borderThin, if (expanded) p.accent else p.border, RoundedCornerShape(EmsRadius.md))
                    .clickable(role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expanded = true
                    }
                    .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xs)
            ) {
                Text(
                    text = selectedValue,
                    style = EmsType.Body.copy(fontWeight = FontWeight.Medium),
                    color = p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (expanded) p.accent else p.muted,
                    modifier = Modifier
                        .size(EmsSize.iconMd)
                        .graphicsLayer { rotationZ = arrowRotation }
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .widthIn(min = 216.dp, max = 320.dp)
                .background(p.glassStrong, RoundedCornerShape(EmsRadius.md))
                .border(EmsSize.borderThin, p.border, RoundedCornerShape(EmsRadius.md))
        ) {
            var appear by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { appear = true }
            val menuScale by animateFloatAsState(
                targetValue = if (appear) 1f else 0.88f,
                animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
                label = "origin_menu_scale"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 312.dp)
                    .verticalScroll(rememberScrollState())
                    .graphicsLayer {
                        scaleX = menuScale
                        scaleY = menuScale
                        transformOrigin = TransformOrigin(0.15f, 0f)
                    }
            ) {
                Text(
                    text = label,
                    style = EmsType.Label.copy(fontWeight = FontWeight.Bold),
                    color = p.muted,
                    modifier = Modifier.padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs)
                )
                EmsDivider()
                options.forEachIndexed { idx, option ->
                    val isSelected = option == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = EmsSize.minTouchTarget)
                            .background(if (isSelected) p.accentContainer else Color.Transparent)
                            .clickable(role = Role.RadioButton) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(option)
                                expanded = false
                            }
                            .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = option,
                            style = EmsType.Body.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) p.accent else p.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(EmsSpacing.xs))
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = p.accent,
                                modifier = Modifier.size(EmsSize.iconSm)
                            )
                        }
                    }
                    if (idx < options.lastIndex) {
                        EmsDivider(modifier = Modifier.padding(horizontal = EmsSpacing.sm))
                    }
                }
            }
        }
    }
}

@Composable
fun EmsTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
            color = if (isError) p.bad else p.muted,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder?.let {
                { Text(it, style = EmsType.Secondary, color = p.muted.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            isError = isError,
            supportingText = if (isError && !errorMessage.isNullOrBlank()) {
                { Text(errorMessage, style = EmsType.Label, color = p.bad) }
            } else null,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines.coerceAtLeast(2),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(EmsRadius.md),
            textStyle = EmsType.Body.copy(color = p.text),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.text,
                unfocusedTextColor = p.text,
                disabledTextColor = p.muted,
                focusedContainerColor = p.surfaceSubtle.copy(alpha = 0.72f),
                unfocusedContainerColor = p.surfaceSubtle.copy(alpha = 0.54f),
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border,
                errorBorderColor = p.bad,
                cursorColor = p.accent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = EmsSize.fieldHeight)
        )
    }
}

@Composable
fun EmsConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = true,
    requireHold: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val p = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        titleContentColor = p.text,
        textContentColor = p.muted,
        shape = RoundedCornerShape(EmsRadius.lg),
        title = {
            Text(
                text = title,
                style = EmsType.Title,
                textAlign = TextAlign.Start
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.sm)) {
                Text(
                    text = message,
                    style = EmsType.Body,
                    textAlign = TextAlign.Start
                )
                if (requireHold) {
                    EmsHoldToConfirmButton(
                        label = "Hold to $confirmLabel",
                        destructive = destructive,
                        onConfirmed = onConfirm
                    )
                }
            }
        },
        confirmButton = {
            if (!requireHold) {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirm()
                    },
                    colors = if (destructive) {
                        ButtonDefaults.buttonColors(containerColor = p.bad, contentColor = p.accentInk)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    shape = RoundedCornerShape(EmsRadius.xs),
                    modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                ) {
                    Text(confirmLabel, style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(EmsRadius.sm),
                border = BorderStroke(EmsSize.borderThin, p.border),
                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
            ) {
                Text("Cancel", style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold), color = p.text)
            }
        }
    )
}

/**
 * Keyboard-safe form dialog with sticky header, scrollable body with imePadding(),
 * and sticky footer action bar conforming to the 8-pt grid & 4-level type scale.
 */
@Composable
fun EmsFormDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    subtitle: String? = null,
    showConfirm: Boolean = true,
    dismissLabel: String = "Cancel",
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalGlassPalette.current
    val scrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (p.isDark) 0.76f else 0.56f))
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.md),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(EmsRadius.lg),
                color = p.glassStrong,
                border = BorderStroke(EmsSize.borderThin, p.border)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Sticky Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = EmsSpacing.screen, end = EmsSpacing.sm, top = EmsSpacing.sm, bottom = EmsSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = title,
                                style = EmsType.SectionHeading,
                                color = p.text,
                                textAlign = TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = EmsType.Secondary,
                                    color = p.muted,
                                    textAlign = TextAlign.Start,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = p.muted,
                                modifier = Modifier.size(EmsSize.iconMd)
                            )
                        }
                    }

                    EmsDivider()

                    // Scrollable Form Content
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(scrollState)
                            .padding(horizontal = EmsSpacing.screen, vertical = EmsSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(EmsSpacing.md),
                        content = content
                    )

                    if (scrollState.canScrollForward) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(p.accentContainer.copy(alpha = 0.35f))
                                .padding(horizontal = EmsSpacing.md, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.size(EmsSize.iconSm)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Scroll down for more fields",
                                style = EmsType.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = p.accent
                            )
                        }
                    }

                    EmsDivider()

                    // Sticky Footer Action Bar with balanced Primary vs Secondary buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.glassStrongLo)
                            .padding(horizontal = EmsSpacing.screen, vertical = EmsSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(EmsSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(EmsRadius.sm),
                            border = BorderStroke(EmsSize.borderThin, p.border),
                            modifier = Modifier
                                .then(if (showConfirm) Modifier.weight(1f) else Modifier.fillMaxWidth())
                                .height(EmsSize.buttonHeight)
                        ) {
                            Text(
                                text = dismissLabel,
                                style = EmsType.Body.copy(fontWeight = FontWeight.SemiBold),
                                color = p.text,
                                maxLines = 1
                            )
                        }
                        if (showConfirm) {
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onConfirm()
                                },
                                shape = RoundedCornerShape(EmsRadius.sm),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(EmsSize.buttonHeight)
                            ) {
                                Text(
                                    text = confirmLabel,
                                    style = EmsType.Body.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
