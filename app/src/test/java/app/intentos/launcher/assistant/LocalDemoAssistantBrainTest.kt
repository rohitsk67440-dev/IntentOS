package app.intentos.launcher.assistant

import app.intentos.launcher.data.AppInfo
import app.intentos.launcher.voice.VoiceLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class LocalDemoAssistantBrainTest {

    private val fixedNow = LocalDateTime.of(2026, 12, 25, 14, 30)
    private val brain = LocalDemoAssistantBrain(nowProvider = { fixedNow })

    private val sampleApps = listOf(
        AppInfo("YouTube", "com.google.android.youtube", "HomeActivity", null),
        AppInfo("Camera", "com.android.camera", "CameraActivity", null),
        AppInfo("Spotify", "com.spotify.music", "MainActivity", null),
        AppInfo("Settings", "com.android.settings", "Settings", null)
    )

    @Test
    fun `open youtube returns launch app action`() = runBlocking {
        val response = brain.processInput("Open YouTube", sampleApps, VoiceLanguage.ENGLISH)
        val action = response.action as? AssistantAction.LaunchApp
        assertNotNull(action)
        assertEquals("YouTube", action?.app?.label)
    }

    @Test
    fun `open settings returns OpenSettings action`() = runBlocking {
        val response = brain.processInput("Open Settings", sampleApps, VoiceLanguage.ENGLISH)
        assertTrue(response.action is AssistantAction.OpenSettings)
    }

    @Test
    fun `what time is it returns formatted current time`() = runBlocking {
        val response = brain.processInput("What time is it?", sampleApps, VoiceLanguage.ENGLISH)
        assertTrue(response.replyText.contains("2:30"))
    }

    @Test
    fun `what is today's date returns formatted date`() = runBlocking {
        val response = brain.processInput("What is today's date?", sampleApps, VoiceLanguage.ENGLISH)
        assertTrue(response.replyText.contains("December 25, 2026"))
    }

    @Test
    fun `create reminder asks for confirmation then executes on yes`() = runBlocking {
        val first = brain.processInput("Create a reminder to buy milk", sampleApps, VoiceLanguage.ENGLISH)
        assertNull(first.action)
        assertTrue(first.pendingConfirmationAction is AssistantAction.CreateReminder)

        val confirmed = brain.processInput(
            "Yes",
            sampleApps,
            VoiceLanguage.ENGLISH,
            pendingConfirmation = first.pendingConfirmationAction
        )
        assertTrue(confirmed.action is AssistantAction.CreateReminder)
    }

    @Test
    fun `create reminder cancels on no`() = runBlocking {
        val first = brain.processInput("Remind me to call mom", sampleApps, VoiceLanguage.ENGLISH)
        val cancelled = brain.processInput(
            "No",
            sampleApps,
            VoiceLanguage.ENGLISH,
            pendingConfirmation = first.pendingConfirmationAction
        )
        assertNull(cancelled.action)
        assertTrue(cancelled.replyText.contains("cancelled", ignoreCase = true))
    }

    @Test
    fun `search installed applications returns matching apps`() = runBlocking {
        val response = brain.processInput("Search music", sampleApps, VoiceLanguage.ENGLISH)
        val action = response.action as? AssistantAction.ShowAppSearchResults
        assertNotNull(action)
        assertTrue(action!!.matches.any { it.label == "Spotify" })
    }

    @Test
    fun `hindi and bengali time queries return localized responses`() = runBlocking {
        val hindi = brain.processInput("अभी क्या समय है", sampleApps, VoiceLanguage.HINDI)
        assertTrue(hindi.replyText.contains("2:30"))

        val bengali = brain.processInput("এখন কটা বাজে", sampleApps, VoiceLanguage.BENGALI)
        assertTrue(bengali.replyText.contains("2:30"))
    }

    @Test
    fun `goodbye ends conversation`() = runBlocking {
        val response = brain.processInput("Goodbye", sampleApps, VoiceLanguage.ENGLISH)
        assertTrue(response.shouldEndConversation)
    }
}
