package app.intentos.launcher

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.intentos.launcher.data.AppInfo
import app.intentos.launcher.data.AppRepository
import app.intentos.launcher.ui.components.IntentOSBackground
import app.intentos.launcher.ui.screens.AppDrawerScreen
import app.intentos.launcher.ui.screens.AssistantScreen
import app.intentos.launcher.ui.screens.HomeScreen
import app.intentos.launcher.ui.screens.SettingsScreen
import app.intentos.launcher.ui.theme.DeepPlum
import app.intentos.launcher.ui.theme.DeepSpaceSurface
import app.intentos.launcher.ui.theme.IntentOSTheme
import app.intentos.launcher.ui.theme.NeonOrchid
import app.intentos.launcher.ui.theme.TextMuted
import app.intentos.launcher.ui.theme.TextPrimary
import app.intentos.launcher.ui.theme.WallpaperStyle
import kotlinx.coroutines.launch

private enum class LauncherTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    APPS("Apps", Icons.Rounded.Apps),
    ASSISTANT("AI", Icons.Rounded.AutoAwesome),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {

    private var returnHomeSignal by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            IntentOSTheme {
                IntentOSLauncherApp(
                    returnHomeSignal = returnHomeSignal
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            returnHomeSignal++
        }
    }
}

@Composable
private fun IntentOSLauncherApp(
    returnHomeSignal: Int
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(LauncherTab.HOME) }
    var showLiveVoice by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var isDefaultLauncher by remember { mutableStateOf(false) }
    var wallpaperStyle by remember { mutableStateOf(WallpaperStyle.NEBULA_GLOW) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultLauncher = AppRepository.isDefaultLauncher(context)
    }

    fun refreshAppsAndStatus() {
        scope.launch {
            if (apps.isEmpty()) isLoadingApps = true
            apps = AppRepository.loadLaunchableApps(context)
            isDefaultLauncher = AppRepository.isDefaultLauncher(context)
            isLoadingApps = false
        }
    }

    LaunchedEffect(returnHomeSignal) {
        if (returnHomeSignal > 0) {
            showLiveVoice = false
            currentTab = LauncherTab.HOME
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshAppsAndStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = !showLiveVoice) {
        if (currentTab != LauncherTab.HOME) {
            currentTab = LauncherTab.HOME
        }
    }

    fun handleLaunchApp(app: AppInfo) {
        AppRepository.launchApp(context, app).onFailure {
            Toast.makeText(
                context,
                "Unable to open ${app.label}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun handleOpenDeviceSettings() {
        runCatching {
            val intent = Intent(android.provider.Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun handleRequestDefaultLauncher() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        AppRepository.openHomeSettings(context)
    }

    IntentOSBackground(wallpaperStyle = wallpaperStyle) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(
                    containerColor = DeepSpaceSurface.copy(alpha = 0.92f)
                ) {
                    LauncherTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = NeonOrchid,
                                selectedTextColor = TextPrimary,
                                indicatorColor = DeepPlum,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    LauncherTab.HOME -> HomeScreen(
                        apps = apps,
                        onLaunchApp = ::handleLaunchApp,
                        onOpenDrawer = { currentTab = LauncherTab.APPS },
                        onOpenAssistant = { currentTab = LauncherTab.ASSISTANT },
                        onOpenLiveVoice = { showLiveVoice = true }
                    )
                    LauncherTab.APPS -> AppDrawerScreen(
                        apps = apps,
                        isLoading = isLoadingApps,
                        onLaunchApp = ::handleLaunchApp
                    )
                    LauncherTab.ASSISTANT -> AssistantScreen(
                        apps = apps,
                        onLaunchApp = ::handleLaunchApp,
                        onOpenLiveVoice = { showLiveVoice = true }
                    )
                    LauncherTab.SETTINGS -> SettingsScreen(
                        isDefaultLauncher = isDefaultLauncher,
                        selectedWallpaper = wallpaperStyle,
                        onSelectWallpaper = { wallpaperStyle = it },
                        onRequestDefaultLauncher = ::handleRequestDefaultLauncher
                    )
                }
            }
        }

        if (showLiveVoice) {
            app.intentos.launcher.ui.screens.LiveVoiceAssistantScreen(
                apps = apps,
                onLaunchApp = ::handleLaunchApp,
                onOpenDeviceSettings = ::handleOpenDeviceSettings,
                onClose = { showLiveVoice = false }
            )
        }
    }
}
