package app.intentos.launcher.search

import app.intentos.launcher.data.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalIntentSearchTest {

    private val sampleApps = listOf(
        AppInfo("Camera", "com.android.camera", "CameraActivity", null),
        AppInfo("Chrome", "com.android.chrome", "Main", null),
        AppInfo("Messages", "com.google.android.apps.messaging", "HomeActivity", null),
        AppInfo("Spotify", "com.spotify.music", "MainActivity", null),
        AppInfo("YouTube", "com.google.android.youtube", "HomeActivity", null),
        AppInfo("Settings", "com.android.settings", "Settings", null)
    )

    @Test
    fun `direct name search returns exact match first`() {
        val results = LocalIntentSearch.search(sampleApps, "Camera")
        assertTrue(results.isNotEmpty())
        assertEquals("Camera", results.first().app.label)
    }

    @Test
    fun `natural language intent matches camera for photo`() {
        val results = LocalIntentSearch.search(sampleApps, "take a photo")
        assertTrue(results.any { it.app.label == "Camera" })
    }

    @Test
    fun `natural language intent matches spotify for music`() {
        val results = LocalIntentSearch.search(sampleApps, "listen to music")
        assertTrue(results.any { it.app.label == "Spotify" })
    }
}
