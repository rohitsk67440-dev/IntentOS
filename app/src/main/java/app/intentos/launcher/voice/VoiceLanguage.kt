package app.intentos.launcher.voice

import java.util.Locale

enum class VoiceLanguage(
    val label: String,
    val nativeLabel: String,
    val speechLocaleTag: String,
    val locale: Locale
) {
    ENGLISH(
        label = "English",
        nativeLabel = "English",
        speechLocaleTag = "en-IN",
        locale = Locale.forLanguageTag("en-IN")
    ),
    HINDI(
        label = "Hindi",
        nativeLabel = "हिन्दी",
        speechLocaleTag = "hi-IN",
        locale = Locale.forLanguageTag("hi-IN")
    ),
    BENGALI(
        label = "Bengali",
        nativeLabel = "বাংলা",
        speechLocaleTag = "bn-IN",
        locale = Locale.forLanguageTag("bn-IN")
    )
}
