package com.ems.education.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.ems.education.R
import com.ems.education.ui.theme.EmsRadius
import com.ems.education.ui.theme.EmsSize
import com.ems.education.ui.theme.EmsSpacing
import com.ems.education.ui.theme.LocalGlassPalette
import com.ems.education.ui.theme.crystalGlass
import com.ems.education.ui.theme.toneGradientSurface
import java.io.File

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
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = p.text,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailing.isNullOrBlank()) {
            if (onTrailingClick != null) {
                TextButton(
                    onClick = onTrailingClick,
                    contentPadding = PaddingValues(horizontal = EmsSpacing.xs, vertical = EmsSpacing.xxs),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                ) {
                    Text(
                        text = trailing,
                        style = MaterialTheme.typography.labelMedium,
                        color = p.accent
                    )
                }
            } else {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelMedium,
                    color = p.muted
                )
            }
        }
    }
}

@Composable
fun EmsSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false
) {
    val p = LocalGlassPalette.current
    if (scrollable) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .crystalGlass(p, EmsRadius.md, strong = false)
                .horizontalScroll(rememberScrollState())
                .padding(EmsSpacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .widthIn(min = 84.dp)
                        .defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                        .then(
                            if (selected) Modifier.toneGradientSurface(p, EmsRadius.sm)
                            else Modifier.clip(RoundedCornerShape(EmsRadius.sm))
                        )
                        .clickable(role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = 12.sp
                        ),
                        color = if (selected) p.accentInk else p.muted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .crystalGlass(p, EmsRadius.md, strong = false)
                .padding(EmsSpacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = EmsSize.compactButtonHeight)
                        .then(
                            if (selected) Modifier.toneGradientSurface(p, EmsRadius.sm)
                            else Modifier.clip(RoundedCornerShape(EmsRadius.sm))
                        )
                        .clickable(role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = EmsSpacing.xs, vertical = EmsSpacing.xs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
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
                style = MaterialTheme.typography.bodyMedium,
                color = p.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = p.muted,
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
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = p.text,
            unfocusedTextColor = p.text,
            focusedContainerColor = p.surfaceSubtle.copy(alpha = 0.5f),
            unfocusedContainerColor = p.surfaceSubtle.copy(alpha = 0.35f),
            focusedBorderColor = p.accent,
            unfocusedBorderColor = p.borderSubtle,
            cursorColor = p.accent
        ),
        modifier = modifier.fillMaxWidth()
    )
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
    val shape = if (isLogo) RoundedCornerShape(EmsRadius.sm) else CircleShape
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
                    style = if (size >= EmsSize.avatarLg) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
                    color = p.accent,
                    fontWeight = FontWeight.Bold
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
    onAction: (() -> Unit)? = null
) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .crystalGlass(p, EmsRadius.lg)
            .padding(EmsSpacing.lg),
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
        Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = p.text,
                textAlign = TextAlign.Start
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
                textAlign = TextAlign.Start
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(EmsRadius.sm),
                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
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
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = EmsSpacing.xs, vertical = EmsSpacing.xxs),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmsDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalGlassPalette.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = p.muted,
                textAlign = TextAlign.Start
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = EmsSize.buttonHeight)
                    .clip(RoundedCornerShape(EmsRadius.md))
                    .background(p.surfaceSubtle.copy(alpha = 0.72f))
                    .border(EmsSize.borderThin, p.border, RoundedCornerShape(EmsRadius.md))
                    .clickable(role = Role.Button) { expanded = true }
                    .padding(horizontal = EmsSpacing.sm, vertical = EmsSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = selectedValue,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = p.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = p.muted,
                    modifier = Modifier.size(EmsSize.iconMd)
                )
            }
        }

        if (expanded) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { expanded = false },
                sheetState = sheetState,
                containerColor = p.glassStrong,
                contentColor = p.text,
                shape = RoundedCornerShape(topStart = EmsRadius.lg, topEnd = EmsRadius.lg)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = EmsSpacing.md)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = p.text
                            )
                            Text(
                                text = "${options.size} option(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.muted
                            )
                        }
                        IconButton(onClick = { expanded = false }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = p.muted,
                                modifier = Modifier.size(EmsSize.iconMd)
                            )
                        }
                    }
                    EmsDivider()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        contentPadding = PaddingValues(vertical = EmsSpacing.xs)
                    ) {
                        itemsIndexed(options) { idx, option ->
                            val isSelected = option == selectedValue
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = EmsSize.minTouchTarget)
                                    .background(if (isSelected) p.accentContainer else Color.Transparent)
                                    .clickable(role = Role.RadioButton) {
                                        onSelect(option)
                                        expanded = false
                                    }
                                    .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium.copy(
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
                                        modifier = Modifier.size(EmsSize.iconMd)
                                    )
                                }
                            }
                            if (idx < options.lastIndex) {
                                EmsDivider(modifier = Modifier.padding(horizontal = EmsSpacing.md))
                            }
                        }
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
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val p = LocalGlassPalette.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = if (isError) p.bad else p.muted,
            textAlign = TextAlign.Start
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder?.let {
                { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.muted.copy(alpha = 0.78f)) }
            },
            isError = isError,
            supportingText = if (isError && !errorMessage.isNullOrBlank()) {
                { Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = p.bad) }
            } else null,
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(EmsRadius.md),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.text),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = p.text,
                unfocusedTextColor = p.text,
                disabledTextColor = p.muted,
                focusedContainerColor = p.surfaceSubtle.copy(alpha = 0.65f),
                unfocusedContainerColor = p.surfaceSubtle.copy(alpha = 0.42f),
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border,
                errorBorderColor = p.bad,
                cursorColor = p.accent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun EmsConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val p = LocalGlassPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.glassStrong,
        titleContentColor = p.text,
        textContentColor = p.muted,
        shape = RoundedCornerShape(EmsRadius.lg),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Start
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Start
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (destructive) {
                    ButtonDefaults.buttonColors(containerColor = p.bad, contentColor = p.accentInk)
                } else {
                    ButtonDefaults.buttonColors()
                },
                shape = RoundedCornerShape(EmsRadius.sm),
                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = EmsSize.compactButtonHeight)
            ) {
                Text("Cancel", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

/**
 * Keyboard-safe form dialog with sticky header, scrollable body with imePadding(),
 * and sticky footer action bar so primary buttons remain reachable when the soft keyboard is open.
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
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
                            .padding(start = EmsSpacing.md, end = EmsSpacing.xs, top = EmsSpacing.sm, bottom = EmsSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(EmsSpacing.xxs)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = p.text,
                                textAlign = TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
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
                            .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(EmsSpacing.md),
                        content = content
                    )

                    if (scrollState.canScrollForward) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(p.accentContainer.copy(alpha = 0.45f))
                                .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.xxs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.size(EmsSize.iconSm)
                            )
                            Spacer(Modifier.width(EmsSpacing.xxs))
                            Text(
                                text = "Scroll down for more fields",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = p.accent
                            )
                        }
                    }

                    EmsDivider()

                    // Sticky Footer Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.glassStrongLo)
                            .padding(horizontal = EmsSpacing.md, vertical = EmsSpacing.sm),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.defaultMinSize(minHeight = EmsSize.buttonHeight)
                        ) {
                            Text(dismissLabel, style = MaterialTheme.typography.labelLarge)
                        }
                        if (showConfirm) {
                            Spacer(Modifier.width(EmsSpacing.xs))
                            Button(
                                onClick = onConfirm,
                                shape = RoundedCornerShape(EmsRadius.sm),
                                modifier = Modifier.defaultMinSize(minHeight = EmsSize.buttonHeight)
                            ) {
                                Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
