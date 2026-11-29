package com.zeni.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeni.app.core.util.CategoryIcons
import com.zeni.app.domain.model.ProfileAvatarPreset
import com.zeni.app.domain.model.TransactionType
import com.zeni.app.domain.usecase.CalculateBudgetUsage
import com.zeni.app.presentation.theme.DeepForest
import com.zeni.app.presentation.theme.Lavender
import com.zeni.app.presentation.theme.LimeGreen
import com.zeni.app.presentation.theme.expense
import com.zeni.app.presentation.theme.expenseContainer
import com.zeni.app.presentation.theme.onPrimaryAction
import com.zeni.app.presentation.theme.primaryActionContainer
import com.zeni.app.presentation.theme.primaryInk
import com.zeni.app.presentation.theme.warning

/** Shared Orchard-inspired surfaces for the five Stage 3 screens. Home keeps its own copy. */
val Stage3PanelShape = RoundedCornerShape(20.dp)
val Stage3TileShape = RoundedCornerShape(16.dp)

@Composable
fun Stage3Panel(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(Stage3PanelShape)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), Stage3PanelShape)
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun Stage3Header(
    title: String,
    caption: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (action != null) {
            action()
        }
    }
}

@Composable
fun Stage3SectionTitle(
    title: String,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (action != null) {
            action()
        }
    }
}

@Composable
fun Stage3FieldLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun Stage3StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    caption: String? = null,
) {
    Box(
        modifier = modifier
            .clip(Stage3TileShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .heightIn(min = 96.dp)
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = valueColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 10.dp),
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
fun Stage3ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val containerColor = if (selected) LimeGreen else MaterialTheme.colorScheme.surface
    val borderColor = if (selected) LimeGreen else MaterialTheme.colorScheme.outlineVariant
    val contentColor = if (selected) DeepForest else MaterialTheme.colorScheme.onSurface
    val semanticsModifier = if (role != null) {
        Modifier.semantics {
            this.role = role
            this.selected = selected
            contentDescription = label
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(50))
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(50))
            .background(containerColor)
            .clickable(onClick = onClick)
            .then(semanticsModifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (leadingIcon == null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                leadingIcon()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

enum class Stage3Tone {
    NEUTRAL,
    POSITIVE,
    CAUTION,
    NEGATIVE,
}

@Composable
fun Stage3Pill(
    text: String,
    tone: Stage3Tone = Stage3Tone.NEUTRAL,
    modifier: Modifier = Modifier,
) {
    val containerColor = when (tone) {
        Stage3Tone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant
        Stage3Tone.POSITIVE -> LimeGreen
        Stage3Tone.CAUTION -> Lavender
        Stage3Tone.NEGATIVE -> MaterialTheme.colorScheme.expenseContainer
    }
    val contentColor = when (tone) {
        Stage3Tone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
        Stage3Tone.POSITIVE -> DeepForest
        Stage3Tone.CAUTION -> DeepForest
        Stage3Tone.NEGATIVE -> MaterialTheme.colorScheme.expense
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun Stage3PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp),
        shape = Stage3TileShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryActionContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryAction,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.onPrimaryAction,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.size(10.dp))
        } else if (leadingIcon != null) {
            leadingIcon()
            Spacer(modifier = Modifier.size(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun Stage3TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    isError: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = textStyle,
        shape = Stage3TileShape,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        prefix = prefix,
        suffix = suffix,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            errorContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = LimeGreen,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
            errorBorderColor = MaterialTheme.colorScheme.error,
            focusedLabelColor = MaterialTheme.colorScheme.primaryInk,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            errorLabelColor = MaterialTheme.colorScheme.error,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            errorTextColor = MaterialTheme.colorScheme.onSurface,
            cursorColor = MaterialTheme.colorScheme.primaryInk,
            errorCursorColor = MaterialTheme.colorScheme.error,
            focusedLeadingIconColor = MaterialTheme.colorScheme.primaryInk,
            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedTrailingIconColor = MaterialTheme.colorScheme.primaryInk,
            unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            focusedPrefixColor = MaterialTheme.colorScheme.primaryInk,
            unfocusedPrefixColor = MaterialTheme.colorScheme.primaryInk,
        ),
    )
}

@Composable
fun Stage3ProgressBar(
    status: CalculateBudgetUsage.BudgetStatus,
    utilizationBasisPoints: Int,
    modifier: Modifier = Modifier,
) {
    val clamped = utilizationBasisPoints
        .coerceAtLeast(0)
        .coerceAtMost(CalculateBudgetUsage.EXCEEDED_THRESHOLD_BASIS_POINTS)
    val progress = clamped.toFloat() /
        CalculateBudgetUsage.EXCEEDED_THRESHOLD_BASIS_POINTS.toFloat()
    val indicatorColor = when (status) {
        CalculateBudgetUsage.BudgetStatus.NORMAL -> MaterialTheme.colorScheme.primaryInk
        CalculateBudgetUsage.BudgetStatus.WARNING -> MaterialTheme.colorScheme.warning
        CalculateBudgetUsage.BudgetStatus.EXCEEDED -> MaterialTheme.colorScheme.error
    }
    LinearProgressIndicator(
        progress = { progress },
        color = indicatorColor,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50)),
    )
}

@Composable
fun Stage3PeriodStrip(
    label: String,
    previousDescription: String,
    nextDescription: String,
    canNavigateNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Stage3Panel(modifier = modifier, contentPadding = 6.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = previousDescription,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onNext, enabled = canNavigateNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = nextDescription,
                )
            }
        }
    }
}

@Composable
fun Stage3CenteredMonthHeading(
    label: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .border(
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                RoundedCornerShape(50),
            )
            .background(MaterialTheme.colorScheme.surface)
            .heightIn(min = 52.dp)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun Stage3CategoryBadge(
    icon: String,
    name: String,
    type: TransactionType,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val palette = listOf(
        LimeGreen,
        Lavender,
        Color(0xFFDCE9D5),
        Color(0xFFF1D9CF),
        Color(0xFFDCE6F2),
        Color(0xFFEFE1B8),
        Color(0xFFE6DDF6),
    )
    val key = name.ifBlank { icon }
    val background = palette[Math.floorMod(key.hashCode(), palette.size)]
    val ring = if (type == TransactionType.INCOME) {
        LimeGreen
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .border(BorderStroke(1.dp, ring), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = CategoryIcons.glyph(icon),
            style = if (size >= 40.dp) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.labelLarge
            },
            color = DeepForest,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

@Composable
fun Stage3CategoryChoiceChip(
    label: String,
    icon: String,
    type: TransactionType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Stage3ChoiceChip(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        role = Role.RadioButton,
        leadingIcon = {
            Stage3CategoryBadge(
                icon = icon,
                name = label,
                type = type,
                size = 28.dp,
            )
        },
    )
}

@Composable
fun Stage3Avatar(
    imageBitmap: ImageBitmap?,
    displayName: String?,
    avatarPreset: ProfileAvatarPreset?,
    size: Dp,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val clickableModifier = if (onClick != null) {
        modifier.clickable(
            onClickLabel = contentDescription ?: "Open profile",
            onClick = onClick,
        )
    } else {
        modifier
    }
    Box(
        modifier = clickableModifier
            .size(size)
            .clip(CircleShape)
            .background(stage3PresetColor(avatarPreset))
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), CircleShape)
            .semantics { this.contentDescription = contentDescription ?: "Profile avatar" },
        contentAlignment = Alignment.Center,
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val initial = displayName?.trim()?.firstOrNull()?.uppercaseChar()?.toString()
            Text(
                text = initial ?: stage3PresetSymbol(avatarPreset),
                style = if (size >= 72.dp) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.titleLarge
                },
                color = DeepForest,
            )
        }
    }
}

@Composable
fun Stage3PresetPicker(
    selectedPreset: ProfileAvatarPreset?,
    onSelectPreset: (ProfileAvatarPreset) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileAvatarPreset.entries.forEach { preset ->
            val isSelected = selectedPreset == preset
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.RadioButton) {
                        onSelectPreset(preset)
                    }
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) {
                            LimeGreen
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = CircleShape,
                    )
                    .padding(3.dp)
                    .background(stage3PresetColor(preset), CircleShape)
                    .semantics {
                        contentDescription = preset.label
                        this.selected = isSelected
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stage3PresetSymbol(preset),
                    style = MaterialTheme.typography.titleLarge,
                    color = DeepForest,
                )
            }
        }
    }
}

@Composable
private fun stage3PresetColor(preset: ProfileAvatarPreset?): Color = when (preset) {
    ProfileAvatarPreset.SAGE_LEAF -> Color(0xFFCBE3C2)
    ProfileAvatarPreset.SUNRISE -> Color(0xFFF2D2B4)
    ProfileAvatarPreset.OCEAN_WAVE -> Color(0xFFC7E1E8)
    ProfileAvatarPreset.MOUNTAIN_PEAK -> Lavender
    null -> LimeGreen
}

private fun stage3PresetSymbol(preset: ProfileAvatarPreset?): String = when (preset) {
    ProfileAvatarPreset.SAGE_LEAF -> "❦"
    ProfileAvatarPreset.SUNRISE -> "☀"
    ProfileAvatarPreset.OCEAN_WAVE -> "≈"
    ProfileAvatarPreset.MOUNTAIN_PEAK -> "▲"
    null -> "Z"
}
