package app.intentos.launcher.data

import androidx.compose.ui.graphics.ImageBitmap

data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap?
)

data class SearchMatch(
    val app: AppInfo,
    val matchReason: String? = null
)
