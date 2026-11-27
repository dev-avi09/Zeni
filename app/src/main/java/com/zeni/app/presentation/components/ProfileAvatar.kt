package com.zeni.app.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zeni.app.domain.model.ProfileAvatarPreset

/** Circular identity marker used on Home, My Profile and Settings. */
@Composable
fun ProfileAvatar(
    imageBitmap: ImageBitmap?,
    displayName: String?,
    modifier: Modifier = Modifier,
    avatarPreset: ProfileAvatarPreset? = null,
    size: Dp = 42.dp,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null,
) {
    val initial = displayName?.trim()?.takeIf { it.isNotEmpty() }
        ?.first()
        ?.uppercaseChar()
        ?.toString()
        ?: "Z"

    val clickableModifier = if (onClick != null) {
        modifier.clickable(onClickLabel = contentDescription ?: "Open profile menu", onClick = onClick)
    } else {
        modifier
    }

    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer

    Box(
        modifier = clickableModifier
            .size(size)
            .clip(CircleShape)
            .border(width = 1.5.dp, color = ringColor, shape = CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(primaryContainer, secondaryContainer),
                ),
            )
            .semantics { this.contentDescription = contentDescription ?: "Profile avatar" },
        contentAlignment = Alignment.Center,
    ) {
        when {
            imageBitmap != null -> {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            avatarPreset != null -> {
                PresetAvatarIllustration(
                    preset = avatarPreset,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                Text(
                    text = initial,
                    style = if (size >= 72.dp) {
                        MaterialTheme.typography.headlineMedium
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

/** Horizontal row of the four built-in illustrated avatars. */
@Composable
fun AvatarPresetPicker(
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
            val borderColor = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = borderColor,
                        shape = CircleShape,
                    )
                    .padding(3.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.RadioButton) {
                        onSelectPreset(preset)
                    }
                    .semantics {
                        this.contentDescription = preset.label
                        this.selected = isSelected
                    },
            ) {
                PresetAvatarIllustration(
                    preset = preset,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun PresetAvatarIllustration(
    preset: ProfileAvatarPreset,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (preset) {
            ProfileAvatarPreset.SAGE_LEAF -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF9EB99A), Color(0xFF5D7B59)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    ),
                )
                drawCircle(
                    color = Color(0x26FFFFFF),
                    radius = w * 0.34f,
                    center = Offset(w * 0.72f, h * 0.28f),
                )
                val leaf = Path().apply {
                    moveTo(w * 0.28f, h * 0.72f)
                    cubicTo(w * 0.26f, h * 0.38f, w * 0.50f, h * 0.22f, w * 0.76f, h * 0.24f)
                    cubicTo(w * 0.78f, h * 0.50f, w * 0.62f, h * 0.74f, w * 0.28f, h * 0.72f)
                    close()
                }
                drawPath(leaf, color = Color(0xFFF3F6EE))
                drawLine(
                    color = Color(0xFF5D7B59),
                    start = Offset(w * 0.28f, h * 0.72f),
                    end = Offset(w * 0.62f, h * 0.38f),
                    strokeWidth = w * 0.045f,
                    cap = StrokeCap.Round,
                )
            }

            ProfileAvatarPreset.SUNRISE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFF6C28B), Color(0xFFE08D6D)),
                    ),
                )
                drawCircle(
                    color = Color(0xFFFFF1C9),
                    radius = w * 0.22f,
                    center = Offset(w * 0.5f, h * 0.44f),
                )
                val backHill = Path().apply {
                    moveTo(0f, h * 0.66f)
                    quadraticTo(w * 0.32f, h * 0.48f, w * 0.68f, h * 0.66f)
                    lineTo(w, h * 0.60f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(backHill, color = Color(0xFFC26A53))
                val frontHill = Path().apply {
                    moveTo(0f, h * 0.76f)
                    quadraticTo(w * 0.56f, h * 0.58f, w, h * 0.76f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(frontHill, color = Color(0xFF8E4739))
            }

            ProfileAvatarPreset.OCEAN_WAVE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF9AC5CE), Color(0xFF4F8291)),
                    ),
                )
                drawCircle(
                    color = Color(0xFFF5F8F6),
                    radius = w * 0.11f,
                    center = Offset(w * 0.70f, h * 0.28f),
                )
                val wave1 = Path().apply {
                    moveTo(0f, h * 0.58f)
                    cubicTo(w * 0.28f, h * 0.44f, w * 0.52f, h * 0.70f, w, h * 0.52f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave1, color = Color(0xFF396775))
                val wave2 = Path().apply {
                    moveTo(0f, h * 0.74f)
                    cubicTo(w * 0.34f, h * 0.62f, w * 0.64f, h * 0.84f, w, h * 0.70f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave2, color = Color(0xFF284D58))
            }

            ProfileAvatarPreset.MOUNTAIN_PEAK -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF8B95B8), Color(0xFF4C567A)),
                    ),
                )
                drawCircle(
                    color = Color(0xFFEDEFF7),
                    radius = w * 0.10f,
                    center = Offset(w * 0.28f, h * 0.28f),
                )
                val farPeak = Path().apply {
                    moveTo(w * 0.25f, h)
                    lineTo(w * 0.64f, h * 0.36f)
                    lineTo(w * 1.05f, h)
                    close()
                }
                drawPath(farPeak, color = Color(0xFF374060))
                val nearPeak = Path().apply {
                    moveTo(-w * 0.05f, h)
                    lineTo(w * 0.42f, h * 0.44f)
                    lineTo(w * 0.85f, h)
                    close()
                }
                drawPath(nearPeak, color = Color(0xFF262D47))
                drawPath(
                    path = Path().apply {
                        moveTo(w * 0.31f, h * 0.58f)
                        lineTo(w * 0.42f, h * 0.44f)
                        lineTo(w * 0.53f, h * 0.58f)
                    },
                    color = Color(0xFFE7ECF8),
                    style = Stroke(width = w * 0.045f, cap = StrokeCap.Round),
                )
            }
        }
    }
}
