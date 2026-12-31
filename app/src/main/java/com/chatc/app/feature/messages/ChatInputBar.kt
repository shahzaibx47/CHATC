package com.chatc.app.feature.messages

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Contact
import com.chatc.app.domain.model.MessageType
import kotlinx.coroutines.delay
import java.io.File

@SuppressLint("MissingPermission")
@Composable
fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    replyPreview: String?,
    onCancelReply: () -> Unit,
    editing: Boolean,
    onCancelEdit: () -> Unit,
    contacts: List<Contact>,
    onSendText: () -> Unit,
    onSendMedia: (uri: String, type: MessageType, fileName: String?, mimeType: String?, fileSize: Long?) -> Unit,
    onSendVoice: (uri: String, durationMs: Long) -> Unit,
    onSendLocation: (latitude: Double, longitude: Double) -> Unit,
    onSendContact: (name: String, phone: String) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
    onTyping: (Boolean) -> Unit = {},
) {
    val colors = ChatcTheme.colors
    val context = LocalContext.current

    var showAttachSheet by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }

    // Media pickers
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onSendMedia(
                uri.toString(),
                MessageType.IMAGE,
                "photo_${System.currentTimeMillis()}.jpg",
                "image/jpeg",
                null,
            )
        }
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onSendMedia(
                uri.toString(),
                MessageType.VIDEO,
                "video_${System.currentTimeMillis()}.mp4",
                "video/mp4",
                null,
            )
        }
    }
    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            var name: String? = null
            var size: Long? = null
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) name = cursor.getString(nameIdx)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    }
                }
            }
            onSendMedia(
                uri.toString(),
                MessageType.DOCUMENT,
                name ?: "document_${System.currentTimeMillis()}",
                context.contentResolver.getType(uri),
                size,
            )
        }
    }

    // Voice recording state
    var recording by remember { mutableStateOf(false) }
    var recordStartMs by remember { mutableStateOf(0L) }
    var elapsedMs by remember { mutableStateOf(0L) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordFile by remember { mutableStateOf<File?>(null) }

    fun startRecording() {
        val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        try {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(64000)
            rec.setAudioSamplingRate(44100)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            recordFile = file
            recordStartMs = SystemClock.elapsedRealtime()
            elapsedMs = 0L
            recording = true
        } catch (t: Throwable) {
            runCatching { file.delete() }
            onError("Could not start recording: ${t.message ?: "microphone unavailable"}")
        }
    }

    fun stopRecording(send: Boolean) {
        val rec = recorder
        recorder = null
        recording = false
        var success = false
        runCatching {
            rec?.stop()
            success = true
        }.onFailure {
            success = false
        }
        runCatching { rec?.release() }
        val file = recordFile
        recordFile = null
        val duration = (SystemClock.elapsedRealtime() - recordStartMs).coerceAtLeast(0L)
        if (send && success && file != null && file.exists() && duration >= 500) {
            onSendVoice(Uri.fromFile(file).toString(), duration)
        } else {
            runCatching { file?.delete() }
            if (send && !success) onError("Recording too short. Try again.")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecording() else onError("Microphone permission is needed for voice notes")
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            sendCurrentLocation(context, onSendLocation, onError)
        } else {
            onError("Location permission is needed to share your location")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            sendCurrentLocation(context, onSendLocation, onError)
        } else {
            onError("Location permission is needed to share your location")
        }
    }

    LaunchedEffect(recording) {
        while (recording) {
            elapsedMs = SystemClock.elapsedRealtime() - recordStartMs
            delay(100)
            if (elapsedMs >= 5 * 60 * 1000L) {
                stopRecording(send = true)
            }
        }
    }

    LaunchedEffect(value) {
        onTyping(value.isNotBlank() && !editing)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (editing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceElevated)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Editing message", style = MaterialTheme.typography.labelMedium, color = colors.brandPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Edit your message below and press send",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
                IconButton(onClick = onCancelEdit) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancel edit", tint = colors.textSecondary)
                }
            }
        } else if (replyPreview != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceElevated)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.bubbleReply)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("Reply to message", style = MaterialTheme.typography.labelSmall, color = colors.brandPrimary, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = replyPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onCancelReply) {
                    Icon(Icons.Filled.Close, contentDescription = "Cancel reply", tint = colors.textSecondary)
                }
            }
        }

        if (recording) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.inputBar)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { stopRecording(send = false) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Cancel recording", tint = colors.danger)
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.danger),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = DateTimeUtils.formatMillisDuration(elapsedMs),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Recording…",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { stopRecording(send = true) },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.brandPrimary),
                ) {
                    Icon(Icons.Filled.Send, contentDescription = "Send voice note", tint = Color.White)
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.inputBar)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                IconButton(onClick = { showAttachSheet = true }) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = "Attach", tint = colors.textSecondary)
                }
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 130.dp),
                    placeholder = { Text(if (editing) "Edit message" else "Message", color = colors.textSecondary) },
                    maxLines = 5,
                    shape = RoundedCornerShape(22.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.brandPrimary,
                        unfocusedBorderColor = colors.outline,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        cursorColor = colors.brandPrimary,
                    ),
                )
                Spacer(Modifier.width(4.dp))
                val hasText = value.isNotBlank()
                Box(
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.brandPrimary)
                        .clickable {
                            if (hasText) {
                                onSendText()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) startRecording() else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (hasText) Icons.Filled.Send else Icons.Filled.Mic,
                        contentDescription = if (hasText) "Send" else "Record voice note",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }

    if (showAttachSheet) {
        OptionSheet(
            title = "Send",
            options = listOf(
                SheetOption(label = "Photo", icon = Icons.Outlined.Image),
                SheetOption(label = "Video", icon = Icons.Outlined.Videocam),
                SheetOption(label = "Document", icon = Icons.Outlined.Description),
                SheetOption(label = "Location", icon = Icons.Outlined.LocationOn),
                SheetOption(label = "Contact", icon = Icons.Outlined.Person),
            ),
            onDismiss = { showAttachSheet = false },
            onSelect = { index ->
                showAttachSheet = false
                when (index) {
                    0 -> imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    1 -> videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    2 -> documentPicker.launch(arrayOf("*/*"))
                    3 -> {
                        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        if (fine || coarse) {
                            sendCurrentLocation(context, onSendLocation, onError)
                        } else {
                            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    }
                    4 -> showContactDialog = true
                }
            },
        )
    }

    if (showContactDialog) {
        ContactPickerDialog(
            contacts = contacts,
            onDismiss = { showContactDialog = false },
            onPick = { name, phone ->
                showContactDialog = false
                onSendContact(name, phone)
            },
        )
    }
}

@SuppressLint("MissingPermission")
private fun sendCurrentLocation(
    context: Context,
    onSendLocation: (Double, Double) -> Unit,
    onError: (String) -> Unit,
) {
    runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: error("Location service unavailable")
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        val candidates = providers.mapNotNull { provider ->
            runCatching { if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null }.getOrNull()
        }.filterNotNull()
        val best = candidates.maxByOrNull { it.time }
        if (best != null) {
            onSendLocation(best.latitude, best.longitude)
        } else {
            onError("Location unavailable. Turn on GPS/location and try again.")
        }
    }.onFailure { onError(it.message ?: "Location unavailable") }
}

@Composable
private fun ContactPickerDialog(
    contacts: List<Contact>,
    onDismiss: () -> Unit,
    onPick: (name: String, phone: String) -> Unit,
) {
    val colors = ChatcTheme.colors
    var manual by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (manual) "Share a contact" else "Choose contact",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (manual) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (contacts.isEmpty()) {
                    Text(
                        text = "No contacts yet. Add a contact manually.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { manual = true }) { Text("Enter manually") }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        items(contacts, key = { it.userId }) { contact ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPick(contact.name, "@${contact.username}")
                                    }
                                    .padding(vertical = 8.dp),
                            ) {
                                Text(contact.name, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                Text(
                                    text = "@${contact.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { manual = true }) { Text("Enter number manually") }
                }
            }
        },
        confirmButton = {
            if (manual) {
                TextButton(
                    onClick = { if (name.isNotBlank() && phone.isNotBlank()) onPick(name.trim(), phone.trim()) },
                    enabled = name.isNotBlank() && phone.isNotBlank(),
                ) { Text("Send", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        },
    )
}
