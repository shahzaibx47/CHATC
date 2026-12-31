package com.chatc.app.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val ChatcShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object ChatcDimens {
    val spacingXs = 4.dp
    val spacingSm = 8.dp
    val spacingMd = 12.dp
    val spacingLg = 16.dp
    val spacingXl = 24.dp
    val spacingXxl = 32.dp

    val screenPadding = 16.dp
    val cardRadius = 18.dp
    val fieldRadius = 14.dp
    val bubbleRadius = 18.dp

    val avatarSm = 36.dp
    val avatarMd = 48.dp
    val avatarLg = 56.dp
    val avatarXl = 96.dp

    val iconSm = 18.dp
    val iconMd = 22.dp
    val iconLg = 26.dp

    val touchTarget = 48.dp
    val bottomBarHeight = 68.dp
    val messageMaxWidth = 300.dp
}
