package app.intentos.launcher.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.intentos.launcher.data.AppInfo
import app.intentos.launcher.search.LocalIntentSearch
import app.intentos.launcher.ui.components.AppIconTile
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
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(
    apps: List<AppInfo>,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenLiveVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(15_000L)
        }
    }

    val timeText = remember(now) {
        now.format(DateTimeFormatter.ofPattern("h:mm a"))
    }
    val dateText = remember(now) {
        now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
    }
    val greetingText = remember(now) {
        when (now.hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Late Night Focus"
        }
    }

    val quickShortcuts = remember(apps) {
        LocalIntentSearch.pickQuickShortcuts(apps, maxCount = 5)
    }

    val searchResults = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else LocalIntentSearch.search(apps, searchQuery).take(6)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 28.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = greetingText,
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonOrchid
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Search apps or intents (e.g. \"take a photo\")",
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = VioletPrimary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardSurface.copy(alpha = 0.9f),
                    unfocusedContainerColor = CardSurface.copy(alpha = 0.75f),
                    focusedBorderColor = VioletPrimary,
                    unfocusedBorderColor = BorderGlow,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = NeonOrchid
                )
            )
        }

        if (searchQuery.isNotBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(CardSurface.copy(alpha = 0.9f))
                        .border(1.dp, BorderGlow, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (searchResults.isEmpty()) "No matching apps found" else "Matches",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    if (searchResults.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(searchResults, key = { "${it.app.packageName}/${it.app.activityName}" }) { match ->
                                AppIconTile(
                                    app = match.app,
                                    subtitle = match.matchReason,
                                    onClick = {
                                        searchQuery = ""
                                        onLaunchApp(match.app)
                                    },
                                    modifier = Modifier.width(76.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(DeepPlum, ElectricAmethyst.copy(alpha = 0.75f))
                        )
                    )
                    .border(1.dp, NeonOrchid.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenAssistant)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(TextPrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "IntentOS AI",
                                tint = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Ask IntentOS AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Tap to open assistant preview",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NeonOrchid
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(CardSurface.copy(alpha = 0.65f))
                    .border(1.dp, BorderGlow.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Shortcuts",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedSurface)
                            .clickable(onClick = onOpenDrawer)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "All Apps",
                            tint = NeonOrchid,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "All Apps",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonOrchid
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (quickShortcuts.isEmpty()) {
                    Text(
                        text = "Loading installed apps...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        quickShortcuts.forEach { app ->
                            AppIconTile(
                                app = app,
                                onClick = { onLaunchApp(app) },
                                iconSize = 48.dp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
        }

        FloatingActionButton(
            onClick = onOpenLiveVoice,
            containerColor = DeepPlum,
            contentColor = NeonOrchid,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(62.dp)
                .border(1.5.dp, NeonOrchid.copy(alpha = 0.75f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = "Open Live Voice Assistant",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
