package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.data.model.ChatMessageEntity
import com.example.data.model.Shop
import com.example.data.model.ShopPartner
import com.example.data.repository.MediaStorageHelper
import com.example.ui.components.FormatUtils
import com.example.ui.theme.FruitBackground
import com.example.ui.theme.FruitBorder
import com.example.ui.theme.FruitGreen
import com.example.ui.theme.FruitGreenSoft
import com.example.ui.theme.FruitInk
import com.example.ui.theme.FruitMutedInk
import com.example.ui.theme.FruitRed
import com.example.ui.theme.FruitRedSoft
import com.example.ui.theme.FruitWhite
import com.example.ui.theme.FruitYellow
import com.example.ui.viewmodel.ActiveMemberInfo
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale
import java.util.UUID

private val OwnBubbleYellow = Color(0xFFFFF3B8)
private val OwnBubbleYellowBorder = Color(0xFFE7CE68)
private val OtherBubbleGrey = Color(0xFFECEDEF)
private val OtherBubbleGreyBorder = Color(0xFFD6D8DC)

@Composable
fun ShopMessagingScreen(
    shop: Shop,
    activeMember: ActiveMemberInfo,
    partners: List<ShopPartner>,
    messages: List<ChatMessageEntity>,
    totalStockValue: Double,
    totalStockKg: Double,
    isLoading: Boolean,
    onSwitchMember: (ActiveMemberInfo) -> Unit,
    onAddPartner: (name: String, phone: String, password: String, onSuccess: () -> Unit) -> Unit,
    onRemovePartner: (ShopPartner) -> Unit,
    onSendText: (senderId: String, senderName: String, senderRole: String, text: String) -> Unit,
    onSendPhoto: (senderId: String, senderName: String, senderRole: String, caption: String?, mediaBase64: String?, localPath: String?) -> Unit,
    onSendAudio: (senderId: String, senderName: String, senderRole: String, mediaBase64: String?, localPath: String?, durationMs: Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddPartnerDialog by remember { mutableStateOf(false) }
    var showSwitchMemberDialog by remember { mutableStateOf(false) }
    var previewPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var messageText by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    // Audio Recording State
    var isRecording by remember { mutableStateOf(false) }
    var recordingStartMs by remember { mutableLongStateOf(0L) }
    var recordingDurationMs by remember { mutableLongStateOf(0L) }
    var recorderRef by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingFilePath by remember { mutableStateOf<String?>(null) }

    // Audio Playback State
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    fun releaseRecorder() {
        try {
            recorderRef?.apply {
                try {
                    stop()
                } catch (_: Exception) {
                }
                release()
            }
        } catch (_: Exception) {
        }
        recorderRef = null
    }

    fun releasePlayer() {
        try {
            mediaPlayerRef?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        }
        mediaPlayerRef = null
        playingMessageId = null
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseRecorder()
            releasePlayer()
        }
    }

    fun startVoiceRecording() {
        try {
            releasePlayer()
            val dir = File(context.filesDir, "smartfruit_media/${shop.id.ifBlank { "shared" }}/audio")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, "voice_${UUID.randomUUID().toString().take(8)}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(16000)
            recorder.setAudioEncodingBitRate(16000)
            recorder.setOutputFile(outFile.absolutePath)
            recorder.prepare()
            recorder.start()
            recorderRef = recorder
            recordingFilePath = outFile.absolutePath
            recordingStartMs = System.currentTimeMillis()
            recordingDurationMs = 0L
            isRecording = true
        } catch (e: Exception) {
            releaseRecorder()
            isRecording = false
            Toast.makeText(
                context,
                "Microphone unavailable: ${e.localizedMessage ?: "Use Audio file"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun stopAndSendVoiceRecording() {
        val outPath = recordingFilePath
        val duration = recordingDurationMs.coerceAtLeast(1000L)
        releaseRecorder()
        isRecording = false
        recordingFilePath = null
        if (!outPath.isNullOrBlank()) {
            val b64 = MediaStorageHelper.encodeFileToBase64(outPath)
            if (b64 == null) {
                Toast.makeText(context, "Voice note is too large or empty. Keep under 60 seconds.", Toast.LENGTH_LONG).show()
            } else {
                onSendAudio(
                    activeMember.id,
                    activeMember.name.ifBlank { shop.ownerName },
                    activeMember.role,
                    b64,
                    outPath,
                    duration
                )
            }
        }
    }

    fun cancelVoiceRecording() {
        val outPath = recordingFilePath
        releaseRecorder()
        isRecording = false
        recordingFilePath = null
        if (!outPath.isNullOrBlank()) {
            runCatching { File(outPath).delete() }
        }
    }

    // Live ticker while recording (cap at 60 seconds so base64 stays safely compact)
    LaunchedEffect(isRecording) {
        while (isRecording) {
            recordingDurationMs = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(0L)
            if (recordingDurationMs >= 60_000L) {
                stopAndSendVoiceRecording()
                break
            }
            delay(250L)
        }
    }

    fun toggleAudioPlayback(msg: ChatMessageEntity) {
        if (playingMessageId == msg.id) {
            releasePlayer()
            return
        }
        releasePlayer()
        val audioFile = MediaStorageHelper.materializeAudioFile(
            context = context,
            messageId = msg.id,
            mediaBase64 = msg.mediaBase64,
            mediaLocalPath = msg.mediaLocalPath
        )
        if (audioFile == null || !audioFile.exists()) {
            Toast.makeText(context, "Audio clip is unavailable.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val player = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                setOnCompletionListener { releasePlayer() }
                setOnErrorListener { _, _, _ ->
                    releasePlayer()
                    Toast.makeText(context, "Unable to play this audio.", Toast.LENGTH_SHORT).show()
                    true
                }
                prepare()
                start()
            }
            mediaPlayerRef = player
            playingMessageId = msg.id
        } catch (e: Exception) {
            releasePlayer()
            Toast.makeText(context, "Playback error: ${e.localizedMessage ?: "Unsupported audio"}", Toast.LENGTH_SHORT).show()
        }
    }

    // Launchers for Photo (Camera + Gallery) and Audio (Mic Permission + Audio File)
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        if (success && !path.isNullOrBlank()) {
            val bmp = MediaStorageHelper.decodeBitmapFromPath(path, 480)
            if (bmp != null) {
                val savedPath = MediaStorageHelper.saveBitmapToInternalMedia(context, shop.id, bmp, "chat_cam")
                val b64 = MediaStorageHelper.encodeBitmapToBase64(bmp, 480, 68)
                onSendPhoto(
                    activeMember.id,
                    activeMember.name.ifBlank { shop.ownerName },
                    activeMember.role,
                    null,
                    b64,
                    savedPath
                )
            }
        }
        pendingCameraPath = null
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        val temp = createCameraImageUri(context)
        if (temp == null) {
            Toast.makeText(context, "Could not prepare camera capture.", Toast.LENGTH_SHORT).show()
            return
        }
        pendingCameraUri = temp.first
        pendingCameraPath = temp.second
        cameraCaptureLauncher.launch(temp.first)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
        else Toast.makeText(context, "Camera permission is required to take a photo.", Toast.LENGTH_SHORT).show()
    }

    val galleryPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = MediaStorageHelper.decodeScaledBitmapFromUri(context, uri, 480)
            if (bmp != null) {
                val savedPath = MediaStorageHelper.saveBitmapToInternalMedia(context, shop.id, bmp, "chat_img")
                val b64 = MediaStorageHelper.encodeBitmapToBase64(bmp, 480, 68)
                onSendPhoto(
                    activeMember.id,
                    activeMember.name.ifBlank { shop.ownerName },
                    activeMember.role,
                    null,
                    b64,
                    savedPath
                )
            } else {
                Toast.makeText(context, "Could not load selected photo.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceRecording()
        else Toast.makeText(context, "Microphone permission is required to record voice messages.", Toast.LENGTH_SHORT).show()
    }

    val audioFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val savedPath = MediaStorageHelper.saveAudioUriToInternalMedia(context, shop.id, uri)
            val b64 = MediaStorageHelper.encodeFileToBase64(savedPath)
            if (savedPath == null || b64 == null) {
                Toast.makeText(context, "Select an audio clip smaller than 450 KB.", Toast.LENGTH_LONG).show()
            } else {
                val dur = readAudioDurationMs(savedPath)
                onSendAudio(
                    activeMember.id,
                    activeMember.name.ifBlank { shop.ownerName },
                    activeMember.role,
                    b64,
                    savedPath,
                    dur
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FruitBackground)
    ) {
        // Header Band
        Surface(
            color = FruitYellow,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("messaging_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Dashboard",
                                tint = FruitInk
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Team Chat & Partners",
                                style = MaterialTheme.typography.titleLarge,
                                color = FruitInk,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeMember.name.ifBlank { shop.ownerName }} (${activeMember.role}) • Stock: ${FormatUtils.bdt(totalStockValue)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FruitInk.copy(alpha = 0.85f),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { showSwitchMemberDialog = true },
                            color = FruitWhite.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("switch_member_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = "Switch Sender",
                                    tint = FruitInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { showAddPartnerDialog = true },
                            color = FruitInk,
                            contentColor = FruitYellow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("open_add_partner_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PersonAdd,
                                    contentDescription = "Add Partner",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add Partner",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = FruitWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tabs: Group Chat & Partners
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = FruitWhite,
            contentColor = FruitInk
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Group Chat (${messages.size})", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("tab_group_chat")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Partners (${partners.size + 1})", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("tab_partners")
            )
        }

        if (selectedTab == 0) {
            // Group Chat Body + Composer
            val listState = rememberLazyListState()
            LaunchedEffect(messages.size) {
                if (messages.isNotEmpty()) {
                    listState.animateScrollToItem(messages.lastIndex)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding()
            ) {
                // Shop Stock + Team Summary Bar
                Surface(
                    color = FruitWhite,
                    border = BorderStroke(1.dp, FruitBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = FruitInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Stock: ${FormatUtils.bdt(totalStockValue)} (${FormatUtils.kg(totalStockKg)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = FruitInk,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${partners.size + 1} members",
                            style = MaterialTheme.typography.labelMedium,
                            color = FruitMutedInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = FruitWhite),
                                border = BorderStroke(1.dp, FruitBorder),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.Group,
                                        contentDescription = null,
                                        tint = FruitInk,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Start Shop Group Chat",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FruitInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Add partners above and share text messages, fruit photos, or voice notes together.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = FruitMutedInk
                                    )
                                }
                            }
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        val isOwnMessage = msg.senderId == activeMember.id
                        ChatMessageBubble(
                            message = msg,
                            isOwnMessage = isOwnMessage,
                            isPlayingAudio = playingMessageId == msg.id,
                            onPhotoClick = { bmp -> previewPhotoBitmap = bmp },
                            onToggleAudio = { toggleAudioPlayback(msg) }
                        )
                    }
                }

                // Bottom Composer
                Surface(
                    color = FruitWhite,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, FruitBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        if (isRecording) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(FruitRedSoft)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.GraphicEq,
                                        contentDescription = "Recording voice",
                                        tint = FruitRed
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Recording Voice... ${formatDurationMs(recordingDurationMs)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = FruitRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { cancelVoiceRecording() },
                                        modifier = Modifier.testTag("cancel_voice_recording_button")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Cancel recording", tint = FruitRed)
                                    }
                                    Surface(
                                        onClick = { stopAndSendVoiceRecording() },
                                        shape = CircleShape,
                                        color = FruitInk,
                                        contentColor = FruitYellow,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .testTag("send_voice_recording_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send voice message")
                                        }
                                    }
                                }
                            }
                        } else {
                            // Media attachment quick row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MediaQuickChip(
                                    icon = Icons.Default.CameraAlt,
                                    label = "Camera",
                                    tag = "chat_camera_button",
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                            PackageManager.PERMISSION_GRANTED
                                        if (granted) launchCameraCapture()
                                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                )
                                MediaQuickChip(
                                    icon = Icons.Default.PhotoLibrary,
                                    label = "Photo",
                                    tag = "chat_gallery_button",
                                    onClick = {
                                        galleryPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )
                                MediaQuickChip(
                                    icon = Icons.Default.Mic,
                                    label = "Voice",
                                    tag = "chat_mic_button",
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                            PackageManager.PERMISSION_GRANTED
                                        if (granted) startVoiceRecording()
                                        else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                )
                                MediaQuickChip(
                                    icon = Icons.Default.AudioFile,
                                    label = "Audio",
                                    tag = "chat_audio_file_button",
                                    onClick = { audioFileLauncher.launch("audio/*") }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = messageText,
                                    onValueChange = { messageText = it },
                                    placeholder = { Text("Type message as ${activeMember.name.ifBlank { shop.ownerName }}...") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("chat_text_input"),
                                    shape = RoundedCornerShape(24.dp),
                                    maxLines = 3
                                )
                                Surface(
                                    onClick = {
                                        val clean = messageText.trim()
                                        if (clean.isNotEmpty()) {
                                            messageText = ""
                                            onSendText(
                                                activeMember.id,
                                                activeMember.name.ifBlank { shop.ownerName },
                                                activeMember.role,
                                                clean
                                            )
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (messageText.isNotBlank()) FruitYellow else FruitBorder,
                                    contentColor = FruitInk,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .testTag("chat_send_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = FruitInk
                                            )
                                        } else {
                                            Icon(
                                                Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Send message",
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Partners Management Tab
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = FruitInk),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Partner Access & Total Stock",
                                style = MaterialTheme.typography.titleMedium,
                                color = FruitYellow,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Partners you add can log in with their Name, Phone Number, and Password to manage sales, inventory, and view Total Stock Value (${FormatUtils.bdt(totalStockValue)} / ${FormatUtils.kg(totalStockKg)}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = FruitWhite.copy(alpha = 0.88f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { showAddPartnerDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("partners_tab_add_button")
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add New Partner", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Owner Card
                item {
                    val ownerIsCurrent = activeMember.id == "owner"
                    MemberAccountCard(
                        name = shop.ownerName,
                        phone = shop.phone,
                        role = "OWNER",
                        isActiveSender = ownerIsCurrent,
                        canRemove = false,
                        onSwitchSender = {
                            onSwitchMember(
                                ActiveMemberInfo(
                                    id = "owner",
                                    name = shop.ownerName,
                                    phone = shop.phone,
                                    role = "OWNER"
                                )
                            )
                            selectedTab = 0
                        },
                        onRemove = {}
                    )
                }

                if (partners.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = FruitWhite),
                            border = BorderStroke(1.dp, FruitBorder),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No partners added yet. Tap 'Add New Partner' above to invite a business partner.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FruitMutedInk,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(partners, key = { it.id }) { partner ->
                        val isCurrent = activeMember.id == partner.id || activeMember.id == partner.userId
                        MemberAccountCard(
                            name = partner.name,
                            phone = partner.phone,
                            role = "PARTNER",
                            isActiveSender = isCurrent,
                            canRemove = activeMember.role == "OWNER",
                            onSwitchSender = {
                                onSwitchMember(
                                    ActiveMemberInfo(
                                        id = partner.userId.ifBlank { partner.id },
                                        name = partner.name,
                                        phone = partner.phone,
                                        role = "PARTNER"
                                    )
                                )
                                selectedTab = 0
                            },
                            onRemove = { onRemovePartner(partner) }
                        )
                    }
                }
            }
        }
    }

    if (showAddPartnerDialog) {
        AddPartnerDialog(
            isLoading = isLoading,
            onDismiss = { showAddPartnerDialog = false },
            onSave = { name, phone, pass ->
                onAddPartner(name, phone, pass) {
                    showAddPartnerDialog = false
                }
            }
        )
    }

    if (showSwitchMemberDialog) {
        SwitchMemberDialog(
            shop = shop,
            activeMember = activeMember,
            partners = partners,
            onSelect = {
                onSwitchMember(it)
                showSwitchMemberDialog = false
            },
            onDismiss = { showSwitchMemberDialog = false }
        )
    }

    if (previewPhotoBitmap != null) {
        Dialog(
            onDismissRequest = { previewPhotoBitmap = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewPhotoBitmap = null },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = previewPhotoBitmap!!.asImageBitmap(),
                    contentDescription = "Full photo preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = { previewPhotoBitmap = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close preview", tint = FruitWhite)
                }
            }
        }
    }
}

@Composable
private fun MediaQuickChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = FruitBackground,
        border = BorderStroke(1.dp, FruitBorder),
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = FruitInk, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = FruitInk,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    isOwnMessage: Boolean,
    isPlayingAudio: Boolean,
    onPhotoClick: (Bitmap) -> Unit,
    onToggleAudio: () -> Unit
) {
    val bubbleColor = if (isOwnMessage) OwnBubbleYellow else OtherBubbleGrey
    val borderColor = if (isOwnMessage) OwnBubbleYellowBorder else OtherBubbleGreyBorder
    val alignment = if (isOwnMessage) Alignment.End else Alignment.Start

    val photoBitmap = remember(message.id, message.mediaBase64, message.mediaLocalPath) {
        if (message.messageType == "PHOTO") {
            MediaStorageHelper.decodeBitmapFromPath(message.mediaLocalPath, 480)
                ?: MediaStorageHelper.decodeBase64ToBitmap(message.mediaBase64)
        } else {
            null
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = bubbleColor,
            border = BorderStroke(1.dp, borderColor),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isOwnMessage) 18.dp else 4.dp,
                bottomEnd = if (isOwnMessage) 4.dp else 18.dp
            ),
            modifier = Modifier
                .widthIn(min = 120.dp, max = 300.dp)
                .testTag("chat_bubble_${message.id}")
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isOwnMessage) "${message.senderName} (You)" else message.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        color = FruitInk,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(FruitInk.copy(alpha = 0.09f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = message.senderRole,
                            style = MaterialTheme.typography.labelSmall,
                            color = FruitInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                when (message.messageType) {
                    "PHOTO" -> {
                        if (photoBitmap != null) {
                            Image(
                                bitmap = photoBitmap.asImageBitmap(),
                                contentDescription = "Shared photo",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPhotoClick(photoBitmap) },
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = "Photo attachment",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FruitMutedInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!message.textContent.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = message.textContent,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FruitInk,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    "AUDIO" -> {
                        Surface(
                            onClick = onToggleAudio,
                            color = FruitWhite.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_audio_play_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(FruitInk),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingAudio) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlayingAudio) "Pause audio" else "Play audio",
                                        tint = FruitYellow,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isPlayingAudio) "Playing Audio..." else "Voice / Audio Clip",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FruitInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = formatDurationMs(message.audioDurationMs ?: 0L),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FruitMutedInk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(
                                    Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = FruitInk.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = message.textContent.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = FruitInk,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = FormatUtils.dateTime(message.sentAtMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = FruitMutedInk
                )
            }
        }
    }
}

@Composable
private fun MemberAccountCard(
    name: String,
    phone: String,
    role: String,
    isActiveSender: Boolean,
    canRemove: Boolean,
    onSwitchSender: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = FruitWhite),
        border = BorderStroke(if (isActiveSender) 2.dp else 1.dp, if (isActiveSender) FruitYellow else FruitBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            color = FruitInk,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (role == "OWNER") FruitYellow else FruitGreenSoft)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = role,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (role == "OWNER") FruitInk else FruitGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Phone: $phone",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FruitMutedInk,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (canRemove) {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove partner", tint = FruitRed)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSwitchSender,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isActiveSender) "Active in Chat — Open Chat" else "Chat as $name",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AddPartnerDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, password: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = FruitWhite,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Shop Partner",
                        style = MaterialTheme.typography.titleLarge,
                        color = FruitInk,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close dialog")
                    }
                }
                Text(
                    text = "Partner can log in with their name, phone, and password to view Total Stock & all shop tools.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FruitMutedInk
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; localError = null },
                    label = { Text("Partner Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_name_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; localError = null },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_phone_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; localError = null },
                    label = { Text("Password (min 6 chars)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle password"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_password_input")
                )

                if (localError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = FruitRed,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val digits = phone.filter { it.isDigit() }
                            when {
                                name.trim().isEmpty() -> localError = "Partner name is required."
                                digits.length !in 6..20 -> localError = "Enter a valid phone number."
                                password.length < 6 -> localError = "Password must be at least 6 characters."
                                else -> onSave(name.trim(), phone.trim(), password)
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = FruitYellow, contentColor = FruitInk),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_partner_button")
                    ) {
                        Text(if (isLoading) "Saving..." else "Add Partner", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchMemberDialog(
    shop: Shop,
    activeMember: ActiveMemberInfo,
    partners: List<ShopPartner>,
    onSelect: (ActiveMemberInfo) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = FruitWhite,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Switch Active Sender",
                    style = MaterialTheme.typography.titleLarge,
                    color = FruitInk,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your sent messages appear in Light Yellow; other team members appear in Light Grey.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FruitMutedInk
                )
                Spacer(modifier = Modifier.height(12.dp))

                val members = buildList {
                    add(
                        ActiveMemberInfo(
                            id = "owner",
                            name = shop.ownerName,
                            phone = shop.phone,
                            role = "OWNER"
                        )
                    )
                    partners.forEach { p ->
                        add(
                            ActiveMemberInfo(
                                id = p.userId.ifBlank { p.id },
                                name = p.name,
                                phone = p.phone,
                                role = "PARTNER"
                            )
                        )
                    }
                }

                members.forEachIndexed { idx, member ->
                    if (idx > 0) HorizontalDivider(color = FruitBorder)
                    val selected = member.id == activeMember.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(member) }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = FruitInk,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${member.role} • ${member.phone}",
                                style = MaterialTheme.typography.bodySmall,
                                color = FruitMutedInk
                            )
                        }
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(FruitYellow)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FruitInk,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun createCameraImageUri(context: Context): Pair<Uri, String>? {
    return try {
        val dir = File(context.cacheDir, "camera")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "chat_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        uri to file.absolutePath
    } catch (_: Exception) {
        null
    }
}

private fun readAudioDurationMs(path: String): Long {
    val player = MediaPlayer()
    return try {
        player.setDataSource(path)
        player.prepare()
        player.duration.toLong().coerceAtLeast(0L)
    } catch (_: Exception) {
        0L
    } finally {
        runCatching { player.release() }
    }
}

private fun formatDurationMs(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
