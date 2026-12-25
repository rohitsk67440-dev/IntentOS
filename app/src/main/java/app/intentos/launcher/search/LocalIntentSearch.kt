package app.intentos.launcher.search

import app.intentos.launcher.data.AppInfo
import app.intentos.launcher.data.SearchMatch

object LocalIntentSearch {

    private data class IntentRule(
        val intentLabel: String,
        val triggers: List<String>,
        val appKeywords: List<String>
    )

    private val intentRules = listOf(
        IntentRule(
            intentLabel = "Phone & Calling",
            triggers = listOf("call", "dial", "phone", "ring", "contact", "contacts"),
            appKeywords = listOf("phone", "dialer", "contacts", "truecaller")
        ),
        IntentRule(
            intentLabel = "Messaging & Chat",
            triggers = listOf("text", "sms", "message", "messages", "chat", "dm"),
            appKeywords = listOf("message", "messages", "whatsapp", "telegram", "signal", "sms", "chat")
        ),
        IntentRule(
            intentLabel = "Camera & Photos",
            triggers = listOf("photo", "photos", "picture", "selfie", "camera", "snap", "gallery"),
            appKeywords = listOf("camera", "photos", "gallery")
        ),
        IntentRule(
            intentLabel = "Web & Browsing",
            triggers = listOf("web", "internet", "browse", "browser", "search", "website", "google"),
            appKeywords = listOf("chrome", "browser", "firefox", "brave", "edge", "opera", "google")
        ),
        IntentRule(
            intentLabel = "Music & Audio",
            triggers = listOf("music", "song", "songs", "listen", "audio", "podcast", "playlist"),
            appKeywords = listOf("spotify", "music", "youtube music", "soundcloud", "apple music")
        ),
        IntentRule(
            intentLabel = "Video & Streaming",
            triggers = listOf("video", "videos", "watch", "movie", "movies", "stream"),
            appKeywords = listOf("youtube", "netflix", "prime", "vlc", "video", "mx player")
        ),
        IntentRule(
            intentLabel = "Maps & Navigation",
            triggers = listOf("map", "maps", "navigate", "navigation", "directions", "gps", "route"),
            appKeywords = listOf("maps", "waze", "uber", "ola")
        ),
        IntentRule(
            intentLabel = "Email",
            triggers = listOf("mail", "email", "inbox", "send email"),
            appKeywords = listOf("gmail", "mail", "outlook", "proton")
        ),
        IntentRule(
            intentLabel = "Time & Alarms",
            triggers = listOf("alarm", "timer", "stopwatch", "clock", "wake"),
            appKeywords = listOf("clock", "alarm", "calendar")
        ),
        IntentRule(
            intentLabel = "Calculator & Math",
            triggers = listOf("calc", "calculate", "math", "numbers"),
            appKeywords = listOf("calculator", "calc")
        ),
        IntentRule(
            intentLabel = "Device Settings",
            triggers = listOf("settings", "wifi", "bluetooth", "battery", "display", "sound"),
            appKeywords = listOf("settings")
        )
    )

    fun search(apps: List<AppInfo>, rawQuery: String): List<SearchMatch> {
        val query = rawQuery.trim().lowercase()
        if (query.isEmpty()) {
            return apps.map { SearchMatch(it) }
        }

        val cleanedQuery = query
            .removePrefix("open ")
            .removePrefix("launch ")
            .removePrefix("start ")
            .removePrefix("find ")
            .trim()

        val scored = mutableListOf<Pair<Int, SearchMatch>>()

        for (app in apps) {
            val labelLower = app.label.lowercase()
            val pkgLower = app.packageName.lowercase()

            var bestScore = 0
            var reason: String? = null

            when {
                labelLower == cleanedQuery -> {
                    bestScore = 100
                }
                labelLower.startsWith(cleanedQuery) -> {
                    bestScore = 85
                }
                labelLower.contains(cleanedQuery) -> {
                    bestScore = 70
                }
                matchesInitials(labelLower, cleanedQuery) -> {
                    bestScore = 60
                    reason = "Matched initials"
                }
            }

            if (bestScore == 0) {
                val queryTokens = cleanedQuery.split(" ", "-", "_").filter { it.isNotBlank() }
                for (rule in intentRules) {
                    val triggerMatched = rule.triggers.any { trigger ->
                        cleanedQuery == trigger ||
                            cleanedQuery.contains(trigger) ||
                            queryTokens.any { it == trigger }
                    }
                    if (triggerMatched) {
                        val appMatched = rule.appKeywords.any { keyword ->
                            labelLower.contains(keyword) || pkgLower.contains(keyword)
                        }
                        if (appMatched) {
                            bestScore = 55
                            reason = "Intent: ${rule.intentLabel}"
                            break
                        }
                    }
                }
            }

            if (bestScore > 0) {
                scored.add(bestScore to SearchMatch(app = app, matchReason = reason))
            }
        }

        return scored
            .sortedWith(compareByDescending<Pair<Int, SearchMatch>> { it.first }
                .thenBy { it.second.app.label.lowercase() })
            .map { it.second }
    }

    fun pickQuickShortcuts(apps: List<AppInfo>, maxCount: Int = 5): List<AppInfo> {
        if (apps.isEmpty()) return emptyList()
        val preferredKeywords = listOf(
            listOf("phone", "dialer"),
            listOf("message", "messages", "whatsapp"),
            listOf("chrome", "browser", "firefox"),
            listOf("camera"),
            listOf("settings")
        )

        val picked = mutableListOf<AppInfo>()
        for (keywords in preferredKeywords) {
            val match = apps.firstOrNull { app ->
                app !in picked && keywords.any { kw -> app.label.lowercase().contains(kw) }
            }
            if (match != null) {
                picked.add(match)
            }
        }

        for (app in apps) {
            if (picked.size >= maxCount) break
            if (app !in picked) {
                picked.add(app)
            }
        }

        return picked.take(maxCount)
    }

    private fun matchesInitials(label: String, query: String): Boolean {
        if (query.length < 2) return false
        val words = label.split(" ").filter { it.isNotBlank() }
        if (words.size < 2) return false
        val initials = words.map { it.first() }.joinToString("")
        return initials.startsWith(query)
    }
}
