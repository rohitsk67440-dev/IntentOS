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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.intentos.launcher.BuildConfig
import app.intentos.launcher.ui.theme.BorderGlow
import app.intentos.launcher.ui.theme.CardSurface
import app.intentos.launcher.ui.theme.DeepPlum
import app.intentos.launcher.ui.theme.ElevatedSurface
import app.intentos.launcher.ui.theme.NeonOrchid
import app.intentos.launcher.ui.theme.SuccessMint
import app.intentos.launcher.ui.theme.TextPrimary
import app.intentos.launcher.ui.theme.TextSecondary
import app.intentos.launcher.ui.theme.VioletPrimary
import app.intentos.launcher.ui.theme.WallpaperStyle

@Composable
fun SettingsScreen(
    isDefaultLauncher: Boolean,
    selectedWallpaper: WallpaperStyle,
    onSelectWallpaper: (WallpaperStyle) -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.Home,
                title = "Home Launcher",
                subtitle = if (isDefaultLauncher) {
                    "IntentOS is currently your default launcher."
                } else {
                    "Set IntentOS as your default Android Home screen."
                }
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRequestDefaultLauncher,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDefaultLauncher) ElevatedSurface else VioletPrimary,
                        contentColor = if (isDefaultLauncher) NeonOrchid else TextPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isDefaultLauncher) "Open Home App Settings" else "Set as Default Launcher",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.Palette,
                title = "Theme",
                subtitle = "Futuristic Dark Purple (Active)"
            )
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.Wallpaper,
                title = "Wallpaper Customization",
                subtitle = "Choose an ambient background preset. Custom photo wallpapers are planned for v0.2."
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallpaperStyle.entries.forEach { style ->
                        val isSelected = style == selectedWallpaper
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) DeepPlum.copy(alpha = 0.7f) else ElevatedSurface)
                                .border(
                                    1.dp,
                                    if (isSelected) VioletPrimary else BorderGlow,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectWallpaper(style) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = style.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = SuccessMint
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(
                icon = Icons.Rounded.Info,
                title = "About IntentOS",
                subtitle = "AI-powered Android Launcher with a built-in assistant."
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                InfoRow("App Name", "IntentOS")
                InfoRow("Version", "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                InfoRow("Package", BuildConfig.APPLICATION_ID)
                InfoRow("Min SDK / Target SDK", "API 26 / API 36")
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardSurface.copy(alpha = 0.85f))
            .border(1.dp, BorderGlow, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ElevatedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeonOrchid,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        content?.invoke()
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = NeonOrchid,
            fontWeight = FontWeight.Medium
        )
    }
}
