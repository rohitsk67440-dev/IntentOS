package app.intentos.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

enum class WallpaperStyle(
    val title: String,
    val subtitle: String
) {
    NEBULA_GLOW(
        title = "Nebula Glow",
        subtitle = "Deep obsidian with radial violet aurora"
    ),
    OBSIDIAN_VOID(
        title = "Obsidian Void",
        subtitle = "Ultra-minimal dark purple OLED surface"
    ),
    CYBER_AMETHYST(
        title = "Cyber Amethyst",
        subtitle = "Rich cosmic plum gradient"
    )
}

private val IntentOSColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = ObsidianBg,
    primaryContainer = DeepPlum,
    onPrimaryContainer = NeonOrchid,
    secondary = ElectricAmethyst,
    onSecondary = TextPrimary,
    secondaryContainer = ElevatedSurface,
    onSecondaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = DeepSpaceSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    outline = BorderGlow,
    error = ErrorRose,
    onError = ObsidianBg
)

@Composable
fun IntentOSTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IntentOSColorScheme,
        typography = IntentOSTypography,
        content = content
    )
}
