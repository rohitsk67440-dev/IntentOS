package app.intentos.launcher.assistant

import app.intentos.launcher.data.AppInfo
import app.intentos.launcher.voice.VoiceLanguage

sealed interface AssistantAction {
    data class LaunchApp(val app: AppInfo) : AssistantAction
    data object OpenSettings : AssistantAction
    data class ShowAppSearchResults(val query: String, val matches: List<AppInfo>) : AssistantAction
    data class CreateReminder(val message: String) : AssistantAction
}

data class BrainResponse(
    val replyText: String,
    val action: AssistantAction? = null,
    val pendingConfirmationAction: AssistantAction? = null,
    val shouldEndConversation: Boolean = false
)

/**
 * Modular AI brain contract. Version 0.2 uses [LocalDemoAssistantBrain],
 * and future versions can swap in an on-device or cloud LLM provider without
 * changing the voice loop or UI.
 */
interface AssistantBrain {
    suspend fun processInput(
        userText: String,
        installedApps: List<AppInfo>,
        language: VoiceLanguage,
        pendingConfirmation: AssistantAction? = null
    ): BrainResponse
}
