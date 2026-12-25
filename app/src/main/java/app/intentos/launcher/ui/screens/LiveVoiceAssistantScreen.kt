package app.intentos.launcher.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.intentos.launcher.assistant.AssistantAction
import app.intentos.launcher.assistant.LocalDemoAssistantBrain
import app.intentos.launcher.data.AppInfo
import app.intentos.launcher.ui.theme.BorderGlow
import app.intentos.launcher.ui.theme.CardSurface
import app.intentos.launcher.ui.theme.DeepPlum
import app.intentos.launcher.ui.theme.DeepSpaceSurface
import app.intentos.launcher.ui.theme.ElectricAmethyst
import app.intentos.launcher.ui.theme.ElevatedSurface
import app.intentos.launcher.ui.theme.ErrorRose
import app.intentos.launcher.ui.theme.NeonOrchid
import app.intentos.launcher.ui.theme.ObsidianBg
import app.intentos.launcher.ui.theme.SuccessMint
import app.intentos.launcher.ui.theme.TextMuted
import app.intentos.launcher.ui.theme.TextPrimary
import app.intentos.launcher.ui.theme.TextSecondary
import app.intentos.launcher.ui.theme.VioletPrimary
import app.intentos.launcher.voice.DeviceVoiceOption
import app.intentos.launcher.voice.TextToSpeechManager
import app.intentos.launcher.voice.VoiceLanguage
import app.intentos.launcher.voice.VoiceRecognizerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

enum class LiveVoiceState {
    PERMISSION_REQUIRED,
    LISTENING,
    THINKING,
    SPEAKING,
    PAUSED,
    ERROR
}

private data class TranscriptEntry(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val suggestedApps: List<AppInfo> = emptyList(),
    val isConfirmationPrompt: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveVoiceAssistantScreen(
    apps: List<AppInfo>,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val brain = remember { LocalDemoAssistantBrain() }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var voiceState by remember {
        mutableStateOf(
            if (hasMicPermission) LiveVoiceState.LISTENING else LiveVoiceState.PERMISSION_REQUIRED
        )
    }
    var selectedLanguage by remember { mutableStateOf(VoiceLanguage.ENGLISH) }
    var availableVoices by remember { mutableStateOf<List<DeviceVoiceOption>>(emptyList()) }
    var selectedVoiceName by remember { mutableStateOf<String?>(null) }
    var isTtsReady by remember { mutableStateOf(false) }

    var audioLevel by remember { mutableFloatStateOf(0.15f) }
    var partialTranscript by remember { mutableStateOf("") }
    var statusDetail by remember { mutableStateOf("Tap Resume or speak naturally") }
    var consecutiveTimeouts by remember { mutableIntStateOf(0) }
    var pendingConfirmation by remember { mutableStateOf<AssistantAction?>(null) }
    var isSessionEnded by remember { mutableStateOf(false) }
    var showVoiceSettingsSheet by remember { mutableStateOf(false) }

    val transcript = remember {
        mutableStateListOf(
            TranscriptEntry(
                id = 1L,
                isUser = false,
                text = "Hi! I'm IntentOS Live Voice. Speak naturally — I'll listen, respond, and keep the conversation going."
            )
        )
    }
    val listState = rememberLazyListState()

    LaunchedEffect(transcript.size) {
        if (transcript.isNotEmpty()) {
            listState.animateScrollToItem(transcript.size - 1)
        }
    }

    var recognizerManager by remember { mutableStateOf<VoiceRecognizerManager?>(null) }
    var ttsManager by remember { mutableStateOf<TextToSpeechManager?>(null) }

    fun startListeningTurn() {
        if (isSessionEnded || !hasMicPermission) return
        val recognizer = recognizerManager ?: return
        if (!recognizer.isAvailable()) {
            voiceState = LiveVoiceState.ERROR
            statusDetail = "Speech recognition service is unavailable on this device."
            return
        }
        partialTranscript = ""
        voiceState = LiveVoiceState.LISTENING
        statusDetail = "Listening (${selectedLanguage.label})..."
        recognizer.startListening(selectedLanguage)
    }

    fun executeAction(action: AssistantAction) {
        when (action) {
            is AssistantAction.LaunchApp -> {
                voiceState = LiveVoiceState.PAUSED
                statusDetail = "Paused while opening ${action.app.label}"
                onLaunchApp(action.app)
            }
            is AssistantAction.OpenSettings -> {
                voiceState = LiveVoiceState.PAUSED
                statusDetail = "Paused while opening Settings"
                onOpenDeviceSettings()
            }
            is AssistantAction.CreateReminder -> {
                voiceState = LiveVoiceState.PAUSED
                statusDetail = "Opening reminder / calendar"
                val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
                    data = CalendarContract.Events.CONTENT_URI
                    putExtra(CalendarContract.Events.TITLE, action.message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching {
                    context.startActivity(calendarIntent)
                }.onFailure {
                    runCatching {
                        val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(alarmIntent)
                    }.onFailure {
                        Toast.makeText(
                            context,
                            "Reminder noted: ${action.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            is AssistantAction.ShowAppSearchResults -> Unit
        }
    }

    fun handleUserSpeech(spokenText: String) {
        if (isSessionEnded) return
        consecutiveTimeouts = 0
        partialTranscript = ""
        voiceState = LiveVoiceState.THINKING
        statusDetail = "Thinking..."

        val nextId = (transcript.lastOrNull()?.id ?: 0L) + 1L
        transcript.add(TranscriptEntry(id = nextId, isUser = true, text = spokenText))

        scope.launch {
            val response = brain.processInput(
                userText = spokenText,
                installedApps = apps,
                language = selectedLanguage,
                pendingConfirmation = pendingConfirmation
            )
            pendingConfirmation = response.pendingConfirmationAction

            val suggested = (response.action as? AssistantAction.ShowAppSearchResults)?.matches.orEmpty()
            transcript.add(
                TranscriptEntry(
                    id = nextId + 1L,
                    isUser = false,
                    text = response.replyText,
                    suggestedApps = suggested,
                    isConfirmationPrompt = response.pendingConfirmationAction != null
                )
            )

            val shouldPauseAfterSpeech = response.action is AssistantAction.LaunchApp ||
                response.action is AssistantAction.OpenSettings ||
                response.action is AssistantAction.CreateReminder

            val tts = ttsManager
            if (isTtsReady && tts != null) {
                voiceState = LiveVoiceState.SPEAKING
                statusDetail = "Speaking..."
                tts.speak(
                    text = response.replyText,
                    language = selectedLanguage,
                    selectedVoiceName = selectedVoiceName,
                    onDone = {
                        if (isSessionEnded) return@speak
                        when {
                            response.shouldEndConversation -> {
                                isSessionEnded = true
                                recognizerManager?.destroy()
                                ttsManager?.stop()
                                onClose()
                            }
                            shouldPauseAfterSpeech && response.action != null -> {
                                executeAction(response.action)
                            }
                            else -> {
                                scope.launch {
                                    delay(250L)
                                    if (!isSessionEnded && voiceState != LiveVoiceState.PAUSED) {
                                        startListeningTurn()
                                    }
                                }
                            }
                        }
                    },
                    onError = { errMsg ->
                        if (isSessionEnded) return@speak
                        statusDetail = errMsg
                        if (shouldPauseAfterSpeech && response.action != null) {
                            executeAction(response.action)
                        } else {
                            voiceState = LiveVoiceState.PAUSED
                        }
                    }
                )
            } else {
                if (response.shouldEndConversation) {
                    isSessionEnded = true
                    onClose()
                } else if (shouldPauseAfterSpeech && response.action != null) {
                    executeAction(response.action)
                } else {
                    delay(400L)
                    startListeningTurn()
                }
            }
        }
    }

    fun endConversationAndClose() {
        isSessionEnded = true
        recognizerManager?.destroy()
        ttsManager?.stop()
        onClose()
    }

    BackHandler(enabled = true) {
        endConversationAndClose()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            startListeningTurn()
        } else {
            voiceState = LiveVoiceState.PERMISSION_REQUIRED
            statusDetail = "Microphone access is needed for live voice conversation."
        }
    }

    DisposableEffect(context) {
        val tts = TextToSpeechManager(context) { ready, voices ->
            isTtsReady = ready
            availableVoices = voices
        }
        val recognizer = VoiceRecognizerManager(
            context = context,
            onReadyForSpeech = {
                if (!isSessionEnded) {
                    voiceState = LiveVoiceState.LISTENING
                    statusDetail = "Listening (${selectedLanguage.label})..."
                }
            },
            onRmsChanged = { level ->
                audioLevel = level
            },
            onPartialResult = { partial ->
                partialTranscript = partial
            },
            onFinalResult = { finalText ->
                handleUserSpeech(finalText)
            },
            onError = { _, message, isTimeoutOrNoMatch ->
                if (isSessionEnded) return@VoiceRecognizerManager
                audioLevel = 0.1f
                if (isTimeoutOrNoMatch) {
                    consecutiveTimeouts++
                    if (consecutiveTimeouts >= 2) {
                        // Prevent infinite listening loops on silence
                        voiceState = LiveVoiceState.PAUSED
                        statusDetail = "Paused after silence. Tap Resume to continue."
                    } else {
                        scope.launch {
                            delay(250L)
                            if (!isSessionEnded && voiceState == LiveVoiceState.LISTENING) {
                                startListeningTurn()
                            }
                        }
                    }
                } else {
                    voiceState = LiveVoiceState.PAUSED
                    statusDetail = message
                }
            }
        )
        ttsManager = tts
        recognizerManager = recognizer

        if (hasMicPermission) {
            if (!recognizer.isAvailable()) {
                voiceState = LiveVoiceState.ERROR
                statusDetail = "Speech recognition is unavailable on this device."
            } else {
                voiceState = LiveVoiceState.LISTENING
                statusDetail = "Listening (${selectedLanguage.label})..."
                recognizer.startListening(selectedLanguage)
            }
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }

        onDispose {
            isSessionEnded = true
            recognizer.destroy()
            tts.shutdown()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A0936), ObsidianBg, Color(0xFF0E051E))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Privacy & Mic Status Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MicPrivacyPill(voiceState = voiceState, language = selectedLanguage)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showVoiceSettingsSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Language and voice settings",
                            tint = NeonOrchid
                        )
                    }
                    IconButton(onClick = { endConversationAndClose() }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Live Voice",
                            tint = TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Animated Glowing AI Orb
            LiveVoiceOrb(
                voiceState = voiceState,
                audioLevel = audioLevel
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Audio Waveform
            AudioWaveformBar(
                voiceState = voiceState,
                audioLevel = audioLevel
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (partialTranscript.isNotBlank()) "\"$partialTranscript\"" else statusDetail,
                style = MaterialTheme.typography.bodyMedium,
                color = if (partialTranscript.isNotBlank()) NeonOrchid else TextSecondary,
                fontStyle = if (partialTranscript.isNotBlank()) FontStyle.Italic else FontStyle.Normal,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (voiceState == LiveVoiceState.PERMISSION_REQUIRED) {
                PermissionRequiredCard(
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenAppSettings = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                // Conversation Transcript
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(transcript, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (entry.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 300.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (entry.isUser) 18.dp else 4.dp,
                                            bottomEnd = if (entry.isUser) 4.dp else 18.dp
                                        )
                                    )
                                    .background(if (entry.isUser) DeepPlum else CardSurface.copy(alpha = 0.9f))
                                    .border(
                                        1.dp,
                                        if (entry.isUser) VioletPrimary.copy(alpha = 0.5f) else BorderGlow,
                                        RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (entry.isUser) 18.dp else 4.dp,
                                            bottomEnd = if (entry.isUser) 4.dp else 18.dp
                                        )
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = entry.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                                if (entry.suggestedApps.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(entry.suggestedApps) { app ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(ElevatedSurface)
                                                    .border(1.dp, VioletPrimary, RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        ttsManager?.stop()
                                                        recognizerManager?.stopListening()
                                                        executeAction(AssistantAction.LaunchApp(app))
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = NeonOrchid
                                                )
                                            }
                                        }
                                    }
                                }
                                if (entry.isConfirmationPrompt && pendingConfirmation != null) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(VioletPrimary)
                                                .clickable {
                                                    ttsManager?.stop()
                                                    recognizerManager?.stopListening()
                                                    handleUserSpeech("Yes")
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Confirm",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ElevatedSurface)
                                                .border(1.dp, BorderGlow, RoundedCornerShape(12.dp))
                                                .clickable {
                                                    ttsManager?.stop()
                                                    recognizerManager?.stopListening()
                                                    handleUserSpeech("No")
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "Cancel",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Conversation Controls (Pause/Resume & End Conversation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isPaused = voiceState == LiveVoiceState.PAUSED || voiceState == LiveVoiceState.ERROR
                OutlinedButton(
                    onClick = {
                        if (!hasMicPermission) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (isPaused) {
                            consecutiveTimeouts = 0
                            startListeningTurn()
                        } else {
                            recognizerManager?.stopListening()
                            ttsManager?.stop()
                            voiceState = LiveVoiceState.PAUSED
                            statusDetail = "Conversation paused. Tap Resume to continue."
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = NeonOrchid
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPaused) "Resume" else "Pause",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = { endConversationAndClose() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorRose.copy(alpha = 0.22f),
                        contentColor = ErrorRose
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .border(1.dp, ErrorRose.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = "End Conversation"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "End",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    if (showVoiceSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVoiceSettingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = DeepSpaceSurface
        ) {
            VoiceSettingsSheetContent(
                selectedLanguage = selectedLanguage,
                availableVoices = availableVoices,
                selectedVoiceName = selectedVoiceName,
                onSelectLanguage = { lang ->
                    selectedLanguage = lang
                    selectedVoiceName = null
                    if (voiceState == LiveVoiceState.LISTENING) {
                        startListeningTurn()
                    }
                },
                onSelectVoice = { voiceName ->
                    selectedVoiceName = voiceName
                },
                onDismiss = { showVoiceSettingsSheet = false }
            )
        }
    }
}

@Composable
private fun MicPrivacyPill(
    voiceState: LiveVoiceState,
    language: VoiceLanguage
) {
    val isMicLive = voiceState == LiveVoiceState.LISTENING
    val dotColor = when (voiceState) {
        LiveVoiceState.LISTENING -> SuccessMint
        LiveVoiceState.SPEAKING -> NeonOrchid
        LiveVoiceState.THINKING -> VioletPrimary
        LiveVoiceState.PAUSED,
        LiveVoiceState.PERMISSION_REQUIRED -> TextMuted
        LiveVoiceState.ERROR -> ErrorRose
    }
    val label = when (voiceState) {
        LiveVoiceState.LISTENING -> "MIC LIVE • ${language.label}"
        LiveVoiceState.SPEAKING -> "SPEAKING • ${language.label}"
        LiveVoiceState.THINKING -> "THINKING"
        LiveVoiceState.PAUSED -> "MIC OFF • PAUSED"
        LiveVoiceState.PERMISSION_REQUIRED -> "MIC PERMISSION NEEDED"
        LiveVoiceState.ERROR -> "VOICE ERROR"
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CardSurface.copy(alpha = 0.9f))
            .border(1.dp, dotColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isMicLive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
            contentDescription = null,
            tint = dotColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LiveVoiceOrb(
    voiceState: LiveVoiceState,
    audioLevel: Float
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orbTransition")
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val reactiveScale by animateFloatAsState(
        targetValue = when (voiceState) {
            LiveVoiceState.LISTENING -> 1f + (audioLevel * 0.25f)
            LiveVoiceState.SPEAKING -> breathe
            LiveVoiceState.THINKING -> 1.04f
            else -> 0.95f
        },
        animationSpec = tween(120),
        label = "reactiveScale"
    )

    val outerColor = when (voiceState) {
        LiveVoiceState.LISTENING -> SuccessMint.copy(alpha = 0.28f)
        LiveVoiceState.SPEAKING -> NeonOrchid.copy(alpha = 0.35f)
        LiveVoiceState.THINKING -> ElectricAmethyst.copy(alpha = 0.32f)
        else -> DeepPlum.copy(alpha = 0.22f)
    }

    Box(
        modifier = Modifier.size(170.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .scale(reactiveScale * 1.06f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(outerColor, Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(116.dp)
                .scale(reactiveScale)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(DeepPlum, ElectricAmethyst, VioletPrimary)
                    )
                )
                .border(2.dp, NeonOrchid.copy(alpha = 0.75f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when (voiceState) {
                    LiveVoiceState.LISTENING -> Icons.Rounded.GraphicEq
                    LiveVoiceState.SPEAKING -> Icons.Rounded.RecordVoiceOver
                    else -> Icons.Rounded.AutoAwesome
                },
                contentDescription = null,
                tint = TextPrimary,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

@Composable
private fun AudioWaveformBar(
    voiceState: LiveVoiceState,
    audioLevel: Float
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveTransition")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val barCount = 20
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val centerFactor = 1f - (kotlin.math.abs(i - barCount / 2f) / (barCount / 2f))
            val rawHeight = when (voiceState) {
                LiveVoiceState.LISTENING -> {
                    val wave = (sin(phase + i * 0.65f) + 1f) * 0.5f
                    (6f + (audioLevel * 28f * (0.4f + 0.6f * wave) * (0.5f + 0.5f * centerFactor)))
                }
                LiveVoiceState.SPEAKING -> {
                    val wave = (sin(phase * 1.4f + i * 0.55f) + 1f) * 0.5f
                    (8f + 24f * wave * (0.4f + 0.6f * centerFactor))
                }
                LiveVoiceState.THINKING -> {
                    val wave = (sin(phase + i * 0.4f) + 1f) * 0.5f
                    (6f + 12f * wave)
                }
                else -> 5f
            }

            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(rawHeight.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (voiceState == LiveVoiceState.LISTENING) SuccessMint.copy(alpha = 0.85f)
                        else NeonOrchid.copy(alpha = 0.8f)
                    )
            )
        }
    }
}

@Composable
private fun PermissionRequiredCard(
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(CardSurface)
            .border(1.dp, BorderGlow, RoundedCornerShape(22.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = null,
            tint = NeonOrchid,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Microphone Permission Needed",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "IntentOS only uses your microphone while Live Voice Assistant is active. Audio is never recorded in the background.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRequestPermission,
            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
        ) {
            Text("Allow Microphone", color = TextPrimary)
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenAppSettings) {
            Text("Open App Settings", color = NeonOrchid)
        }
    }
}

@Composable
private fun VoiceSettingsSheetContent(
    selectedLanguage: VoiceLanguage,
    availableVoices: List<DeviceVoiceOption>,
    selectedVoiceName: String?,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onSelectVoice: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val filteredVoices = remember(availableVoices, selectedLanguage) {
        val langPrefix = selectedLanguage.locale.language
        val matching = availableVoices.filter { it.languageCode == langPrefix }
        matching.ifEmpty { availableVoices }.take(10)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Language & Voice",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary
        )

        Text(
            text = "Speech & Response Language",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VoiceLanguage.entries.forEach { lang ->
                val isSelected = lang == selectedLanguage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) DeepPlum else CardSurface)
                        .border(
                            1.dp,
                            if (isSelected) VioletPrimary else BorderGlow,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectLanguage(lang) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${lang.label}\n${lang.nativeLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) TextPrimary else TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Text(
            text = "Device TTS Voices (${filteredVoices.size} available)",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                VoiceOptionRow(
                    label = "System Default (${selectedLanguage.label})",
                    isSelected = selectedVoiceName == null,
                    onClick = { onSelectVoice(null) }
                )
            }
            items(filteredVoices, key = { it.name }) { voice ->
                VoiceOptionRow(
                    label = voice.displayLabel,
                    isSelected = selectedVoiceName == voice.name,
                    onClick = { onSelectVoice(voice.name) }
                )
            }
        }

        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Done", color = TextPrimary)
        }
    }
}

@Composable
private fun VoiceOptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) DeepPlum.copy(alpha = 0.7f) else CardSurface)
            .border(1.dp, if (isSelected) VioletPrimary else BorderGlow, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = SuccessMint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
