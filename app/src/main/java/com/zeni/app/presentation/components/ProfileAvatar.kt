package com.zeni.app.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zeni.app.domain.model.ProfileAvatarPreset

/** Circular identity marker used on Home; shares the Stage 3 solid-colour avatar language. */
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
    Stage3Avatar(
        imageBitmap = imageBitmap,
        displayName = displayName,
        avatarPreset = avatarPreset,
        size = size,
        contentDescription = contentDescription,
        modifier = modifier,
        onClick = onClick,
    )
}
