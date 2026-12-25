package app.intentos.launcher.assistant

import app.intentos.launcher.data.AppInfo
import app.intentos.launcher.search.LocalIntentSearch
import app.intentos.launcher.voice.VoiceLanguage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class LocalDemoAssistantBrain(
    private val nowProvider: () -> LocalDateTime = { LocalDateTime.now() }
) : AssistantBrain {

    override suspend fun processInput(
        userText: String,
        installedApps: List<AppInfo>,
        language: VoiceLanguage,
        pendingConfirmation: AssistantAction?
    ): BrainResponse {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) {
            return BrainResponse(
                replyText = localizedEmptyPrompt(language)
            )
        }

        val lower = trimmed.lowercase()

        // 1. Handle pending confirmation for sensitive actions (e.g. CreateReminder)
        if (pendingConfirmation != null) {
            return when {
                isAffirmative(lower) -> {
                    when (pendingConfirmation) {
                        is AssistantAction.CreateReminder -> BrainResponse(
                            replyText = "Confirmed. Opening your clock or reminder app to save: ${pendingConfirmation.message}.",
                            action = pendingConfirmation
                        )
                        else -> BrainResponse(
                            replyText = "Done. Executing that now.",
                            action = pendingConfirmation
                        )
                    }
                }
                isNegative(lower) -> {
                    BrainResponse(
                        replyText = "Okay, I cancelled that action. What else can I help with?"
                    )
                }
                else -> {
                    // User asked something new instead of confirming; proceed normally
                    processNormalCommand(trimmed, lower, installedApps, language)
                }
            }
        }

        return processNormalCommand(trimmed, lower, installedApps, language)
    }

    private fun processNormalCommand(
        raw: String,
        lower: String,
        installedApps: List<AppInfo>,
        language: VoiceLanguage
    ): BrainResponse {
        // End conversation commands
        if (lower in listOf("bye", "goodbye", "stop", "exit", "end conversation", "close assistant") ||
            lower.contains("bye intentos") || lower.contains("stop listening")
        ) {
            return BrainResponse(
                replyText = when (language) {
                    VoiceLanguage.HINDI -> "अलविदा! जब भी ज़रूरत हो मुझे बुलाएँ।"
                    VoiceLanguage.BENGALI -> "বিদায়! প্রয়োজন হলে আমাকে আবার ডাকবেন।"
                    VoiceLanguage.ENGLISH -> "Goodbye! Tap the AI orb whenever you need me."
                },
                shouldEndConversation = true
            )
        }

        // Time query
        if (lower.contains("what time") || lower.contains("current time") ||
            lower == "time" || lower.contains("समय") || lower.contains("কটা বাজে") || lower.contains("সময়")
        ) {
            val timeStr = nowProvider().format(DateTimeFormatter.ofPattern("h:mm a"))
            val reply = when (language) {
                VoiceLanguage.HINDI -> "अभी समय है $timeStr."
                VoiceLanguage.BENGALI -> "এখন সময় $timeStr."
                VoiceLanguage.ENGLISH -> "It is currently $timeStr."
            }
            return BrainResponse(replyText = reply)
        }

        // Date query
        if (lower.contains("today's date") || lower.contains("what date") || lower.contains("what day") ||
            lower.contains("date today") || lower.contains("तारीख") || lower.contains("আজকের তারিখ") || lower.contains("তারিখ")
        ) {
            val dateStr = nowProvider().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy"))
            val reply = when (language) {
                VoiceLanguage.HINDI -> "आज $dateStr है."
                VoiceLanguage.BENGALI -> "আজ $dateStr."
                VoiceLanguage.ENGLISH -> "Today is $dateStr."
            }
            return BrainResponse(replyText = reply)
        }

        // Create reminder (sensitive action -> ask confirmation first!)
        if (lower.contains("remind me") || lower.contains("create a reminder") ||
            lower.contains("set a reminder") || lower.contains("add reminder") ||
            lower.contains("रिमाइंडर") || lower.contains("রিমাইন্ডার")
        ) {
            val reminderText = extractReminderMessage(raw)
            return BrainResponse(
                replyText = "I can set a reminder for \"$reminderText\". Would you like me to open your reminder or alarm app to create it? Say yes to confirm.",
                pendingConfirmationAction = AssistantAction.CreateReminder(reminderText)
            )
        }

        // Open Settings
        if (lower == "open settings" || lower == "settings" ||
            lower.contains("open device settings") || lower.contains("सेटिंग्स खोलो") || lower.contains("সেটিংস খোলো")
        ) {
            return BrainResponse(
                replyText = when (language) {
                    VoiceLanguage.HINDI -> "डिवाइस सेटिंग्स खोल रही हूँ।"
                    VoiceLanguage.BENGALI -> "ডিভাইস সেটিংস খুলছি।"
                    VoiceLanguage.ENGLISH -> "Opening Settings."
                },
                action = AssistantAction.OpenSettings
            )
        }

        // Search installed applications
        if (lower.startsWith("search ") || lower.startsWith("find ") ||
            lower.contains("search apps") || lower.contains("installed app")
        ) {
            val searchTerm = raw
                .replace(Regex("(?i)^(search for|search installed applications for|search apps for|search|find)\\s*"), "")
                .trim()
                .ifEmpty { "settings" }
            val matches = LocalIntentSearch.search(installedApps, searchTerm).take(4).map { it.app }
            return if (matches.isNotEmpty()) {
                val names = matches.joinToString(", ") { it.label }
                BrainResponse(
                    replyText = "I found ${matches.size} matching apps: $names. Would you like me to open ${matches.first().label}?",
                    action = AssistantAction.ShowAppSearchResults(searchTerm, matches)
                )
            } else {
                BrainResponse(
                    replyText = "I couldn't find any installed apps matching \"$searchTerm\"."
                )
            }
        }

        // Open <App> (e.g. "Open YouTube", "Launch Chrome", "YouTube खोलो")
        if (lower.startsWith("open ") || lower.startsWith("launch ") || lower.startsWith("start ") ||
            lower.contains("खोलो") || lower.contains("খোলো")
        ) {
            val target = raw
                .replace(Regex("(?i)^(open|launch|start)\\s+"), "")
                .replace("खोलो", "")
                .replace("খোলো", "")
                .trim()

            if (target.isNotEmpty()) {
                val matches = LocalIntentSearch.search(installedApps, target)
                val best = matches.firstOrNull()?.app
                if (best != null) {
                    return BrainResponse(
                        replyText = when (language) {
                            VoiceLanguage.HINDI -> "${best.label} खोल रही हूँ।"
                            VoiceLanguage.BENGALI -> "${best.label} খুলছি।"
                            VoiceLanguage.ENGLISH -> "Opening ${best.label}."
                        },
                        action = AssistantAction.LaunchApp(best)
                    )
                }
                return BrainResponse(
                    replyText = "I couldn't find an installed app named \"$target\"."
                )
            }
        }

        // Greetings & capabilities
        if (lower in listOf("hi", "hello", "hey", "namaste", "नमस्ते", "হ্যালো", "নমস্কার") ||
            lower.startsWith("hello ") || lower.startsWith("hi ")
        ) {
            return BrainResponse(
                replyText = when (language) {
                    VoiceLanguage.HINDI -> "नमस्ते! मैं IntentOS हूँ। आप मुझसे यूट्यूब खोलने, समय या तारीख पूछने, या ऐप्स खोजने के लिए कह सकते हैं।"
                    VoiceLanguage.BENGALI -> "হ্যালো! আমি IntentOS। আপনি আমাকে ইউটিউব খুলতে, সময় বা তারিখ জিজ্ঞাসা করতে, বা অ্যাপ খুঁজতে বলতে পারেন।"
                    VoiceLanguage.ENGLISH -> "Hello! I'm IntentOS. You can ask me to open YouTube, check the time or date, create a reminder, or search your apps."
                }
            )
        }

        if (lower.contains("who are you") || lower.contains("what can you do") || lower.contains("help")) {
            return BrainResponse(
                replyText = "I am IntentOS Live Voice Assistant running in offline demo mode. Try saying \"Open YouTube\", \"What time is it?\", \"What is today's date?\", \"Create a reminder\", or \"Search music apps\"."
            )
        }

        // Fallback: try matching an app name directly if user just spoke an app name
        val directMatch = LocalIntentSearch.search(installedApps, raw).firstOrNull()
        if (directMatch != null && raw.split(" ").size <= 2) {
            return BrainResponse(
                replyText = "Opening ${directMatch.app.label}.",
                action = AssistantAction.LaunchApp(directMatch.app)
            )
        }

        return BrainResponse(
            replyText = when (language) {
                VoiceLanguage.HINDI -> "मैंने सुना: \"$raw\"। डेमो मोड में मैं ऐप्स खोल सकती हूँ, समय और तारीख बता सकती हूँ, या रिमाइंडर सेट करने में मदद कर सकती हूँ।"
                VoiceLanguage.BENGALI -> "আমি শুনেছি: \"$raw\"। ডেমো মোডে আমি অ্যাপ খুলতে, সময় ও তারিখ বলতে এবং রিমাইন্ডার সেট করতে সাহায্য করতে পারি।"
                VoiceLanguage.ENGLISH -> "I heard \"$raw\". In demo mode, I can open apps like YouTube or Settings, tell you the time and date, search installed apps, or help create a reminder."
            }
        )
    }

    private fun extractReminderMessage(raw: String): String {
        val cleaned = raw
            .replace(Regex("(?i)^(create a reminder to|set a reminder to|create a reminder|set a reminder|add reminder|remind me to|remind me)\\s*"), "")
            .trim()
        return cleaned.ifEmpty { "Important task" }
    }

    private fun isAffirmative(lower: String): Boolean {
        val yesWords = listOf("yes", "yeah", "yep", "confirm", "sure", "ok", "okay", "do it", "haan", "हां", "हाँ", "হ্যাঁ")
        return yesWords.any { lower == it || lower.startsWith("$it ") }
    }

    private fun isNegative(lower: String): Boolean {
        val noWords = listOf("no", "nope", "cancel", "stop", "don't", "nahi", "नहीं", "না")
        return noWords.any { lower == it || lower.startsWith("$it ") }
    }

    private fun localizedEmptyPrompt(language: VoiceLanguage): String = when (language) {
        VoiceLanguage.HINDI -> "मैं सुन रही हूँ, कृपया फिर से बोलें।"
        VoiceLanguage.BENGALI -> "আমি শুনছি, অনুগ্রহ করে আবার বলুন।"
        VoiceLanguage.ENGLISH -> "I'm listening. Please go ahead."
    }
}
