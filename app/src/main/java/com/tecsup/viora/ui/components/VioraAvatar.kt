package com.tecsup.viora.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.tecsup.viora.ui.theme.VioraBlack
import com.tecsup.viora.ui.theme.VioraGreen
import com.tecsup.viora.ui.theme.VioraGreenMuted
import com.tecsup.viora.ui.theme.VioraWhite

@Composable
fun VioraAvatar(
    name: String,
    modifier: Modifier = Modifier,
    email: String = "",
    photoUrl: String? = null,
    size: Dp = 48.dp,
    showEditBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val imageUrl = AvatarUrlResolver.resolve(photoUrl, name, email)
    val avatarModifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(VioraGreenMuted)
        .border(2.dp, VioraWhite, CircleShape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(contentAlignment = Alignment.BottomEnd) {
        Image(
            painter = rememberAsyncImagePainter(imageUrl),
            contentDescription = "Foto de perfil de $name",
            modifier = avatarModifier,
            contentScale = ContentScale.Crop
        )
        if (showEditBadge) {
            Surface(
                modifier = Modifier.size((size * 0.34f).coerceAtLeast(22.dp)),
                shape = CircleShape,
                color = VioraGreen,
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Cambiar foto",
                        modifier = Modifier.size((size * 0.18f).coerceAtLeast(12.dp)),
                        tint = VioraBlack
                    )
                }
            }
        }
    }
}
