package app.intentos.launcher.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.intentos.launcher.data.AppInfo
import app.intentos.launcher.search.LocalIntentSearch
import app.intentos.launcher.ui.theme.BorderGlow
import app.intentos.launcher.ui.theme.CardSurface
import app.intentos.launcher.ui.theme.DeepPlum
import app.intentos.launcher.ui.theme.ElectricAmethyst
import app.intentos.launcher.ui.theme.ElevatedSurface
import app.intentos.launcher.ui.theme.NeonOrchid
import app.intentos.launcher.ui.theme.TextMuted
import app.intentos.launcher.ui.theme.TextPrimary
import app.intentos.launcher.ui.theme.TextSecondary
import app.intentos.launcher.ui.theme.VioletPrimary

private data class ChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val suggestedApps: List<AppInfo> = emptyList()
)

@Composable
fun AssistantScreen(
    apps: List<AppInfo>,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenLiveVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                id = 1L,
                isUser = false,
                text = "Welcome to IntentOS AI (v0.1 Preview). Full cloud/on-device AI will arrive in a future update. For now, ask me to find or open any installed app!"
            )
        )
    }
    var inputText by remember { mutableStateOf("") }
    var micListeningUi by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val quickPrompts = remember {
        listOf("Open Camera", "Find music apps", "What can you do?", "Open Settings")
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun sendUserMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return

        val nextId = (messages.lastOrNull()?.id ?: 0L) + 1L
        messages.add(ChatMessage(id = nextId, isUser = true, text = text))

        val lower = text.lowercase()
        val reply = when {
            lower.contains("what can you do") || lower.contains("help") -> {
                ChatMessage(
                    id = nextId + 1L,
                    isUser = false,
                    text = "In IntentOS v0.1, I run 100% locally with zero paid APIs. Try asking me to open or find apps like \"Open Camera\", \"music\", or \"browse the web\". Voice input and full AI conversations are planned for v0.2."
                )
            }
            else -> {
                val matches = LocalIntentSearch.search(apps, text).take(3).map { it.app }
                if (matches.isNotEmpty()) {
                    ChatMessage(
                        id = nextId + 1L,
                        isUser = false,
                        text = "Here are the best local matches for \"$text\". Tap one to launch:",
                        suggestedApps = matches
                    )
                } else {
                    ChatMessage(
                        id = nextId + 1L,
                        isUser = false,
                        text = "I couldn't find a matching app for \"$text\" in v0.1. Full conversational AI will be added in a later version."
                    )
                }
            }
        }
        messages.add(reply)
    }

    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (micListeningUi) 1.12f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 18.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(DeepPlum, VioletPrimary))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "IntentOS AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = "v0.2 • Offline Demo",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonOrchid
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(DeepPlum)
                    .border(1.dp, VioletPrimary, RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenLiveVoice)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Live Voice",
                    tint = NeonOrchid,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Live Voice",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                    bottomEnd = if (msg.isUser) 4.dp else 18.dp
                                )
                            )
                            .background(
                                if (msg.isUser) DeepPlum else CardSurface
                            )
                            .border(
                                1.dp,
                                if (msg.isUser) VioletPrimary.copy(alpha = 0.5f) else BorderGlow,
                                RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                    bottomEnd = if (msg.isUser) 4.dp else 18.dp
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                        if (msg.suggestedApps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                msg.suggestedApps.forEach { app ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ElevatedSurface)
                                            .border(1.dp, VioletPrimary.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                            .clickable { onLaunchApp(app) }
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
                    }
                }
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            items(quickPrompts) { prompt ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardSurface)
                        .border(1.dp, BorderGlow, RoundedCornerShape(16.dp))
                        .clickable { sendUserMessage(prompt) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = "Ask IntentOS...",
                        color = TextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface,
                    focusedBorderColor = VioletPrimary,
                    unfocusedBorderColor = BorderGlow,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = NeonOrchid
                ),
                trailingIcon = {
                    if (inputText.isNotBlank()) {
                        IconButton(onClick = {
                            sendUserMessage(inputText)
                            inputText = ""
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = NeonOrchid
                            )
                        }
                    }
                }
            )

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = if (micListeningUi) {
                                listOf(VioletPrimary, ElectricAmethyst)
                            } else {
                                listOf(DeepPlum, ElectricAmethyst)
                            }
                        )
                    )
                    .border(1.dp, NeonOrchid.copy(alpha = 0.7f), CircleShape)
                    .clickable {
                        micListeningUi = !micListeningUi
                        if (micListeningUi) {
                            val nextId = (messages.lastOrNull()?.id ?: 0L) + 1L
                            messages.add(
                                ChatMessage(
                                    id = nextId,
                                    isUser = false,
                                    text = "Microphone UI activated! Voice recognition is a placeholder in v0.1 and will be connected in v0.2."
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Voice Assistant",
                    tint = TextPrimary
                )
            }
        }
    }
}
