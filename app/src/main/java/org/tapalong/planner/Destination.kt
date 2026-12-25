package org.tapalong

// English model vocabulary. The model can select a destination, never an action.
enum class Destination(val title: String, val description: String) {
    TEXT("Make text bigger", "letters too small, enlarge writing or increase font size"),
    BRIGHTNESS("Brightness", "screen too dim or too bright"),
    TIMEOUT("Screen timeout", "screen goes black too soon, stay awake longer"),
    DARK("Dark mode", "dark theme, black background"),
    WIFI("Wi-Fi", "wireless internet network"),
    BLUETOOTH("Bluetooth", "pair wireless headphones, speaker or car"),
    VOLUME("Volume", "sound too quiet or loud, adjust volume"),
    RINGTONE("Ringtone", "change the sound of incoming calls"),
    BATTERY("Battery", "battery usage, power saving or charging"),
    STORAGE("Storage", "check free space, phone is full"),
    WALLPAPER("Wallpaper", "home screen picture or background image"),
    VIBRATION("Vibration intensity", "strength of phone vibrations");

    companion object {
        fun parse(answer: String): Destination? {
            val clean = answer.trim().removeSuffix(".").trim('*', '"')
            return entries.singleOrNull { it.name.equals(clean, true) || it.title.equals(clean, true) }
        }

        fun prompt(question: String) = buildString {
            appendLine("I have an Android phone. ${question.take(160).replace('\n', ' ')}.")
            appendLine("Which setting should I use? Choose from: " + entries.joinToString(", ") { it.title })
            append("Reply with only the setting name. If unrelated reply Unknown. /no_think")
        }
    }
}
