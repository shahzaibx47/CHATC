package com.chatc.app.feature.messages

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Message
import com.chatc.app.domain.model.MessageStatus
import com.chatc.app.domain.model.MessageType

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: Message,
    isOwn: Boolean,
    senderName: String? = null,
    senderPhoto: String? = null,
    showSender: Boolean = false,
    showAvatar: Boolean = false,
    onLongClick: (Message) -> Unit,
    onRetry: (Message) -> Unit,
    onOpenMedia: ((Message) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = ChatcTheme.colors
    val context = LocalContext.current
    val bubbleColor = if (isOwn) colors.bubbleOwn else colors.bubbleOther
    val textColor = if (isOwn) colors.bubbleOwnText else colors.bubbleOtherText

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        horizontalArrangement = if (isOwn) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isOwn && showAvatar) {
            ChatcAvatar(name = senderName ?: "?", photoUrl = senderPhoto, size = 30.dp)
            Spacer(Modifier.width(6.dp))
        }
        Column(
            modifier = Modifier.widthIn(max = 290.dp),
            horizontalAlignment = if (isOwn) Alignment.End else Alignment.Start,
        ) {
            if (!isOwn && showSender && !senderName.isNullOrBlank()) {
                Text(
                    text = senderName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.brandSecondary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 3.dp),
                )
            }
            Column(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isOwn) 18.dp else 4.dp,
                            bottomEnd = if (isOwn) 4.dp else 18.dp,
                        ),
                    )
                    .background(bubbleColor)
                    .combinedClickable(onClick = {}, onLongClick = { onLongClick(message) })
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                if (message.forwardedFrom != null) {
                    Text(
                        text = "Forwarded",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = textColor.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }

                if (message.replyToId != null && !message.isDeletedForEveryone && message.replyPreview != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 5.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isOwn) Color.Black.copy(alpha = 0.18f) else colors.bubbleReply)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "Reply",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOwn) textColor.copy(alpha = 0.8f) else colors.brandPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = message.replyPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = textColor.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }

                if (message.isDeletedForEveryone) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = textColor.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "This message was deleted",
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = textColor.copy(alpha = 0.7f),
                        )
                    }
                } else {
                    when (message.type) {
                        MessageType.TEXT -> Unit
                        MessageType.IMAGE -> {
                            MessageImage(message, onOpenMedia)
                        }
                        MessageType.VIDEO -> {
                            MessageVideo(message, onOpenMedia)
                        }
                        MessageType.DOCUMENT -> {
                            MessageDocument(message)
                        }
                        MessageType.VOICE, MessageType.AUDIO -> {
                            VoiceMessageContent(message, isOwn, textColor)
                        }
                        MessageType.LOCATION -> {
                            MessageLocation(message, textColor)
                        }
                        MessageType.CONTACT -> {
                            MessageContact(message, textColor)
                        }
                    }

                    if (message.text.isNotBlank() && message.type != MessageType.TEXT) {
                        Spacer(Modifier.height(4.dp))
                    }
                    if (message.text.isNotBlank()) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor,
                        )
                    }
                }

                // Footer: time + edited + status ticks
                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (message.isStarred) {
                        Icon(
                            Icons.Outlined.Star,
                            contentDescription = "Starred",
                            tint = textColor.copy(alpha = 0.8f),
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    if (message.isPinned) {
                        Icon(
                            Icons.Outlined.PushPin,
                            contentDescription = "Pinned",
                            tint = textColor.copy(alpha = 0.8f),
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                    }
                    if (message.isEdited && !message.isDeletedForEveryone) {
                        Text(
                            text = "edited ",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = textColor.copy(alpha = 0.7f),
                        )
                    }
                    Text(
                        text = DateTimeUtils.formatChatTime(message.timestamp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = textColor.copy(alpha = 0.75f),
                    )
                    if (isOwn) {
                        Spacer(Modifier.width(4.dp))
                        MessageStatusIndicator(message, textColor)
                    }
                }

                if (message.status == MessageStatus.FAILED && isOwn) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = Color(0xFFFFB4B4), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Not sent",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFB4B4),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.25f))
                                .clickable { onRetry(message) }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                if (message.status == MessageStatus.UPLOADING && isOwn) {
                    LinearProgressIndicator(
                        progress = { message.uploadProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f),
                    )
                }
            }

            if (message.reactions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    message.reactions.entries.take(4).forEach { (emoji, users) ->
                        Text(
                            text = "$emoji ${if (users.size > 1) users.size.toString() else ""}".trim(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageStatusIndicator(message: Message, tint: Color) {
    val alphaTint = tint.copy(alpha = 0.75f)
    when (message.status) {
        MessageStatus.PENDING -> Icon(Icons.Filled.Schedule, "Pending", tint = alphaTint, modifier = Modifier.size(12.dp))
        MessageStatus.UPLOADING -> Icon(Icons.Filled.Schedule, "Uploading", tint = alphaTint, modifier = Modifier.size(12.dp))
        MessageStatus.SENT -> Icon(Icons.Filled.Done, "Sent", tint = alphaTint, modifier = Modifier.size(13.dp))
        MessageStatus.DELIVERED -> Icon(Icons.Filled.DoneAll, "Delivered", tint = alphaTint, modifier = Modifier.size(14.dp))
        MessageStatus.READ -> Icon(Icons.Filled.DoneAll, "Read", tint = Color(0xFF34B7F1), modifier = Modifier.size(14.dp))
        MessageStatus.FAILED -> Icon(Icons.Filled.ErrorOutline, "Failed", tint = Color(0xFFFFB4B4), modifier = Modifier.size(13.dp))
    }
}

@Composable
private fun MessageImage(message: Message, onOpenMedia: ((Message) -> Unit)?) {
    val model = message.mediaUrl ?: message.localUri
    Box(
        modifier = Modifier
            .widthIn(max = 230.dp)
            .heightIn(min = 120.dp, max = 260.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.15f))
            .then(if (onOpenMedia != null) Modifier.clickable { onOpenMedia(message) } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (!model.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = model,
                contentDescription = "Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.widthIn(max = 230.dp).heightIn(max = 260.dp),
                error = {
                    Text(
                        text = "Photo unavailable",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(24.dp),
                    )
                },
            )
        } else {
            Text("Photo", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(24.dp))
        }
    }
}

@Composable
private fun MessageVideo(message: Message, onOpenMedia: ((Message) -> Unit)?) {
    Box(
        modifier = Modifier
            .width(220.dp)
            .height(150.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.4f))
            .then(if (onOpenMedia != null) Modifier.clickable { onOpenMedia(message) } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Videocam, contentDescription = "Video", tint = Color.White, modifier = Modifier.size(42.dp))
        Text(
            text = "Tap to open video",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun MessageDocument(message: Message) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.14f))
            .clickable {
                val uri = message.mediaUrl ?: message.localUri
                if (uri != null) {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW).apply { setDataAndType(Uri.parse(uri), message.mimeType ?: "*/*") }
                        context.startActivity(intent)
                    }
                }
            }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Description, contentDescription = null, tint = ChatcTheme.colors.brandSecondary, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.widthIn(max = 170.dp)) {
            Text(
                text = message.fileName ?: "Document",
                style = MaterialTheme.typography.bodySmall,
                color = ChatcTheme.colors.textPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            if (message.fileSize != null) {
                Text(
                    text = DateTimeUtils.formatFileSize(message.fileSize),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChatcTheme.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun VoiceMessageContent(message: Message, isOwn: Boolean, textColor: Color) {
    val context = LocalContext.current
    var playing by remember(message.id) { mutableStateOf(false) }
    var player by remember(message.id) { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(message.id) {
        onDispose {
            runCatching { player?.release() }
        }
    }

    val source = message.mediaUrl ?: message.localUri
    val durationLabel = message.durationMs?.let { DateTimeUtils.formatMillisDuration(it) } ?: "0:00"

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (isOwn) Color.White.copy(alpha = 0.22f) else ChatcTheme.colors.brandPrimary)
                .clickable(enabled = source != null) {
                    if (playing) {
                        runCatching { player?.stop() }
                        runCatching { player?.release() }
                        player = null
                        playing = false
                    } else if (source != null) {
                        runCatching {
                            val mp = MediaPlayer()
                            mp.setDataSource(context, Uri.parse(source))
                            mp.setOnCompletionListener {
                                playing = false
                                runCatching { it.release() }
                                player = null
                            }
                            mp.setOnErrorListener { _, _, _ ->
                                playing = false
                                true
                            }
                            mp.prepare()
                            mp.start()
                            player = mp
                            playing = true
                        }.onFailure { playing = false }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                contentDescription = if (playing) "Stop" else "Play voice message",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Outlined.Mic, contentDescription = null, tint = textColor.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = durationLabel,
            style = MaterialTheme.typography.labelMedium,
            color = textColor.copy(alpha = 0.9f),
        )
        Spacer(Modifier.width(14.dp))
    }
}

@Composable
private fun MessageLocation(message: Message, textColor: Color) {
    val context = LocalContext.current
    val lat = message.latitude
    val lng = message.longitude
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.14f))
            .clickable(enabled = lat != null && lng != null) {
                if (lat != null && lng != null) {
                    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                }
            }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = "Live location shared",
                style = MaterialTheme.typography.bodySmall,
                color = textColor,
                fontWeight = FontWeight.SemiBold,
            )
            if (lat != null && lng != null) {
                Text(
                    text = "%.4f, %.4f · Tap to open map".format(lat, lng),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun MessageContact(message: Message, textColor: Color) {
    val context = LocalContext.current
    val phone = message.contactPhone
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black.copy(alpha = 0.14f))
            .clickable(enabled = !phone.isNullOrBlank()) {
                if (!phone.isNullOrBlank()) {
                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
                }
            }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(ChatcTheme.colors.brandSecondary.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = message.contactName ?: "Contact",
                style = MaterialTheme.typography.bodySmall,
                color = textColor,
                fontWeight = FontWeight.SemiBold,
            )
            if (!phone.isNullOrBlank()) {
                Text(
                    text = phone,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.8f),
                )
            }
        }
    }
}
