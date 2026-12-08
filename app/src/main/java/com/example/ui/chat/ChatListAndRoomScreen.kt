package com.example.ui.chat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.QrAndPrintUtils
import com.example.core.stringsFor
import com.example.data.model.AppConstants
import com.example.data.model.CallSession
import com.example.data.model.ChatMessage
import com.example.data.model.ContractChat
import com.example.data.model.ServiceContract
import com.example.data.model.UserProfile
import com.example.ui.components.CreatorFooter
import com.example.ui.components.DoualaNetworkImage
import com.example.ui.components.LegalContractQrDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun ChatRootScreen(
    viewModel: MainViewModel,
    profile: UserProfile,
    language: AppLanguage,
    initialContractChatId: String?,
    onClearInitialChatId: () -> Unit
) {
    val strings = remember(language) { stringsFor(language) }
    val chatsState by viewModel.myChatsState.collectAsStateWithLifecycle()
    val callsState by viewModel.myCallsState.collectAsStateWithLifecycle()
    var activeChatId by remember { mutableStateOf(initialContractChatId) }

    LaunchedEffect(initialContractChatId) {
        if (!initialContractChatId.isNullOrBlank()) {
            activeChatId = initialContractChatId
            viewModel.selectChat(initialContractChatId)
            onClearInitialChatId()
        }
    }

    val chats = (chatsState as? UiState.Success)?.data.orEmpty()
    val selectedChat = chats.firstOrNull { it.contractId == activeChatId }

    val activeCall = (callsState as? UiState.Success)?.data
        ?.firstOrNull { it.status == "RINGING" || it.status == "CONNECTED" }

    Box(modifier = Modifier.fillMaxSize()) {
        if (selectedChat != null) {
            BackHandler {
                activeChatId = null
                viewModel.selectChat(null)
            }
            ChatRoomScreen(
                viewModel = viewModel,
                chat = selectedChat,
                profile = profile,
                strings = strings,
                language = language,
                onBack = {
                    activeChatId = null
                    viewModel.selectChat(null)
                }
            )
        } else {
            ChatListScreen(
                chatsState = chatsState,
                profile = profile,
                strings = strings,
                onOpenChat = { contractId ->
                    activeChatId = contractId
                    viewModel.selectChat(contractId)
                }
            )
        }

        if (activeCall != null) {
            ActiveCallOverlay(
                call = activeCall,
                myUid = profile.userId,
                strings = strings,
                onAccept = { viewModel.updateCallStatus(activeCall.id, "CONNECTED") },
                onDecline = { viewModel.updateCallStatus(activeCall.id, "DECLINED") },
                onEnd = { viewModel.updateCallStatus(activeCall.id, "ENDED") }
            )
        }
    }
}

@Composable
private fun ChatListScreen(
    chatsState: UiState<List<ContractChat>>,
    profile: UserProfile,
    strings: AppStrings,
    onOpenChat: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.navChats, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Lock, null, modifier = Modifier.size(18.dp))
                    Text(strings.chatLockedNotice, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        when (chatsState) {
            UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                Text(chatsState.message, color = StatusDanger)
            }
            is UiState.Success -> {
                if (chatsState.data.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.ChatBubbleOutline, null, modifier = Modifier.size(40.dp), tint = GoldPrimary)
                                Text(
                                    "No unlocked contract chats yet.",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                } else {
                    items(chatsState.data, key = { it.contractId }) { chat ->
                        val peerName = if (profile.userId == chat.clientUid) chat.companyName else chat.clientName
                        Card(
                            onClick = { onOpenChat(chat.contractId) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().testTag("chat_room_card_${chat.contractId}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(chat.contractTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    StatusPill("LEGALIZED")
                                }
                                Text("With: $peerName", style = MaterialTheme.typography.labelLarge, color = GoldPrimary)
                                Text(
                                    chat.lastMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }

        item { CreatorFooter(strings = strings) }
    }
}

@Composable
private fun ChatRoomScreen(
    viewModel: MainViewModel,
    chat: ContractChat,
    profile: UserProfile,
    strings: AppStrings,
    language: AppLanguage,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val messagesState by viewModel.activeChatMessagesState.collectAsStateWithLifecycle()
    val createdContracts by viewModel.myCreatedContractsState.collectAsStateWithLifecycle()
    val wonContracts by viewModel.myWonContractsState.collectAsStateWithLifecycle()

    val contract: ServiceContract? = remember(createdContracts, wonContracts, chat.contractId) {
        ((createdContracts as? UiState.Success)?.data.orEmpty() +
            (wonContracts as? UiState.Success)?.data.orEmpty())
            .firstOrNull { it.id == chat.contractId }
    }

    var inputMessage by remember { mutableStateOf("") }
    var showQrDialog by remember { mutableStateOf(false) }
    var pendingCallType by remember { mutableStateOf<String?>(null) }

    val callPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val audioOk = perms[Manifest.permission.RECORD_AUDIO] == true
        val type = pendingCallType
        pendingCallType = null
        if (audioOk && type != null) {
            viewModel.startCall(chat, profile.name, type) {}
        } else {
            viewModel.showBanner("Microphone/Camera permissions are needed for calls.")
        }
    }

    fun launchCall(type: String) {
        val needed = if (type == "VIDEO") {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
        val allGranted = needed.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            viewModel.startCall(chat, profile.name, type) {}
        } else {
            pendingCallType = type
            callPermLauncher.launch(needed)
        }
    }

    val peerName = if (profile.userId == chat.clientUid) chat.companyName else chat.clientName

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = EmeraldDeep, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(peerName, style = MaterialTheme.typography.titleMedium, color = GoldBright, maxLines = 1)
                    Text(chat.contractTitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
                }
                IconButton(
                    onClick = { launchCall("VOICE") },
                    modifier = Modifier.testTag("voice_call_btn")
                ) {
                    Icon(Icons.Default.Call, contentDescription = strings.voiceCall, tint = GoldBright)
                }
                IconButton(
                    onClick = { launchCall("VIDEO") },
                    modifier = Modifier.testTag("video_call_btn")
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = strings.videoCall, tint = GoldBright)
                }
                if (contract != null) {
                    IconButton(
                        onClick = { showQrDialog = true },
                        modifier = Modifier.testTag("chat_qr_contract_btn")
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = strings.viewLegalContract, tint = Color.White)
                    }
                }
            }
        }

        val messages = (messagesState as? UiState.Success)?.data.orEmpty()
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                when (msg.messageType) {
                    "CONTRACT_DOCUMENT" -> {
                        LegalContractFirstMessageCard(
                            msg = msg,
                            contract = contract,
                            strings = strings,
                            language = language,
                            onViewQr = { if (contract != null) showQrDialog = true }
                        )
                    }
                    "CALL_EVENT" -> {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    "${msg.senderName}: ${msg.text}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    else -> {
                        val isMine = msg.senderUid == profile.userId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isMine) EmeraldDeep else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.widthIn(max = 300.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        msg.senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) GoldBright else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        msg.text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputMessage,
                onValueChange = { inputMessage = it },
                placeholder = { Text(if (language == AppLanguage.FR) "Discuter des termes..." else "Agree on contract terms...") },
                modifier = Modifier.weight(1f).testTag("chat_message_input"),
                maxLines = 3
            )
            IconButton(
                onClick = {
                    val txt = inputMessage.trim()
                    if (txt.isNotEmpty()) {
                        viewModel.sendChatMessage(chat, profile.name, txt)
                        inputMessage = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(GoldPrimary, CircleShape)
                    .testTag("send_chat_message_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = EmeraldDeep)
            }
        }
    }

    if (showQrDialog && contract != null) {
        LegalContractQrDialog(
            contract = contract,
            strings = strings,
            lang = language,
            onDismiss = { showQrDialog = false }
        )
    }
}

@Composable
private fun LegalContractFirstMessageCard(
    msg: ChatMessage,
    contract: ServiceContract?,
    strings: AppStrings,
    language: AppLanguage,
    onViewQr: () -> Unit
) {
    val context = LocalContext.current
    val qrPayload = contract?.qrPayload ?: "AUCTIONMARKET|CTR=${msg.contractId}"
    val qrBitmap = remember(qrPayload) { QrAndPrintUtils.generateQrBitmap(qrPayload, 220) }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, GoldPrimary),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth().testTag("first_message_contract_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DoualaNetworkImage(
                    imageUrl = AppConstants.DOUALA_BONANJO_PLAZA_URL,
                    contentDescription = "Douala Bonanjo Legalized Contract",
                    modifier = Modifier.size(48.dp).clip(CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Verified, null, tint = StatusSuccess, modifier = Modifier.size(18.dp))
                        Text("OFFICIAL LEGALIZED CONTRACT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Surface(shape = RoundedCornerShape(4.dp), color = GoldContainer) {
                        Text(
                            "SIGNED • STAMPED • QR VERIFIED",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldOnContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Contract QR",
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            HorizontalDivider()
            Text(msg.text, style = MaterialTheme.typography.bodyMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (contract != null) {
                    Button(
                        onClick = { QrAndPrintUtils.printLegalContract(context, contract, language) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                        modifier = Modifier.weight(1f).testTag("print_contract_in_chat_btn")
                    ) {
                        Icon(Icons.Default.Print, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.printContract, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onViewQr,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.QrCode2, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.viewLegalContract, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveCallOverlay(
    call: CallSession,
    myUid: String,
    strings: AppStrings,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onEnd: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var muted by remember { mutableStateOf(false) }
    var speakerOn by remember { mutableStateOf(call.callType == "VIDEO") }
    var elapsedSecs by remember { mutableIntStateOf(0) }

    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    DisposableEffect(muted, speakerOn) {
        audioManager?.isMicrophoneMute = muted
        audioManager?.isSpeakerphoneOn = speakerOn
        onDispose {
            audioManager?.isMicrophoneMute = false
            audioManager?.isSpeakerphoneOn = false
        }
    }

    LaunchedEffect(call.status) {
        if (call.status == "CONNECTED") {
            while (true) {
                delay(1000L)
                elapsedSecs++
            }
        }
    }

    val isIncomingRinging = call.status == "RINGING" && call.calleeUid == myUid
    val peerName = if (call.callerUid == myUid) call.calleeName else call.callerName

    Surface(
        color = EmeraldDeep.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxSize().testTag("active_call_overlay")
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(if (call.callType == "VIDEO") "VIDEO CALL" else "VOICE CALL")
                Spacer(Modifier.height(8.dp))
                Text(peerName, style = MaterialTheme.typography.headlineMedium, color = GoldBright)
                Text(
                    text = when (call.status) {
                        "RINGING" -> if (isIncomingRinging) "Incoming ${call.callType.lowercase()} call..." else "Ringing..."
                        "CONNECTED" -> String.format("%02d:%02d • Connected", elapsedSecs / 60, elapsedSecs % 60)
                        else -> call.status
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            if (call.callType == "VIDEO" &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                try {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_FRONT_CAMERA,
                                        preview
                                    )
                                } catch (_: Exception) {
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = GoldPrimary.copy(alpha = 0.2f),
                    border = BorderStroke(2.dp, GoldBright),
                    modifier = Modifier.size(120.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (call.callType == "VIDEO") Icons.Default.Videocam else Icons.Default.Call,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { muted = !muted },
                    modifier = Modifier.size(56.dp).background(Color.White.copy(alpha = 0.15f), CircleShape)
                ) {
                    Icon(if (muted) Icons.Default.MicOff else Icons.Default.Mic, "Mute", tint = Color.White)
                }

                IconButton(
                    onClick = { speakerOn = !speakerOn },
                    modifier = Modifier.size(56.dp).background(
                        if (speakerOn) GoldPrimary else Color.White.copy(alpha = 0.15f),
                        CircleShape
                    )
                ) {
                    Icon(Icons.Default.VolumeUp, "Speaker", tint = if (speakerOn) EmeraldDeep else Color.White)
                }

                if (isIncomingRinging) {
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(Icons.Default.Call, "Accept", tint = Color.White)
                    }
                    Button(
                        onClick = onDecline,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Icon(Icons.Default.CallEnd, "Decline", tint = Color.White)
                    }
                } else {
                    Button(
                        onClick = onEnd,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp).testTag("end_call_btn")
                    ) {
                        Icon(Icons.Default.CallEnd, strings.endCall, tint = Color.White)
                    }
                }
            }
        }
    }
}
