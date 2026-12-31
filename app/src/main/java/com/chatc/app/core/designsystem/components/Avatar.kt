package com.chatc.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.chatc.app.core.designsystem.theme.ChatcDimens
import com.chatc.app.core.designsystem.theme.ChatcTheme
import kotlin.math.abs

private val avatarPalette = listOf(
    Color(0xFF5145D9), Color(0xFF8B5CF6), Color(0xFF0EA5E9), Color(0xFF10B981),
    Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFEC4899), Color(0xFF14B8A6),
)

fun avatarColorFor(name: String): Color {
    val idx = abs(name.hashCode()) % avatarPalette.size
    return avatarPalette[idx]
}

@Composable
fun InitialsAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = ChatcDimens.avatarMd,
) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }
        .let { parts ->
            when {
                parts.isEmpty() -> "?"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
            }
        }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(avatarColorFor(name)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.36f).sp,
        )
    }
}

/**
 * Circular avatar with image (Coil) or deterministic initials fallback,
 * optional online presence dot.
 */
@Composable
fun ChatcAvatar(
    name: String,
    photoUrl: String?,
    modifier: Modifier = Modifier,
    size: Dp = ChatcDimens.avatarMd,
    showOnline: Boolean = false,
    isOnline: Boolean = false,
) {
    val colors = ChatcTheme.colors
    Box(modifier = modifier.size(size)) {
        if (!photoUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = photoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                error = { InitialsAvatar(name = name, size = size) },
                loading = { InitialsAvatar(name = name, size = size) },
            )
        } else {
            InitialsAvatar(name = name, size = size)
        }
        if (showOnline) {
            Box(
                modifier = Modifier
                    .size(size * 0.30f)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(2.dp, colors.surface, CircleShape)
                    .background(if (isOnline) colors.online else colors.textSecondary, CircleShape),
            )
        }
    }
}
