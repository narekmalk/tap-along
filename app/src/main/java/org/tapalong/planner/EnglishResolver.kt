package org.tapalong

object EnglishResolver {
    private val patterns = mapOf(
        Destination.TEXT to "bigger (letters|text|writing)|small print|tiny (letters|text)|letters are (tiny|small)|text is too small|increase (the )?font",
        Destination.BRIGHTNESS to "brightness|brighter|dim|too bright|too dark",
        Destination.TIMEOUT to "screen time ?out|screen (keeps )?(turning|turns|shuts) off|stay awake|goes (dark|black) too (soon|quickly)",
        Destination.DARK to "dark (mode|theme)",
        Destination.WIFI to "wi ?fi|wireless internet",
        Destination.BLUETOOTH to "blue ?tooth|(pair(ing)? (my |the )?|wireless )(headphones|speaker|ear ?buds)",
        Destination.VOLUME to "volume|louder|quieter|too (quiet|loud)|adjust (the )?sound",
        Destination.RINGTONE to "ring ?tone|tune when|incoming call sound",
        Destination.BATTERY to "battery|power saving",
        Destination.STORAGE to "storage|free space|room is left|space is left|running out of space",
        Destination.WALLPAPER to "wall ?paper|background picture|picture behind (my|the) icons",
        Destination.VIBRATION to "vibration|vibrate"
    ).mapValues { Regex("\\b(${it.value})\\b") }

    suspend fun resolve(question: String, infer: suspend (String) -> Destination?): Destination? {
        val words = question.lowercase().replace('-', ' ').trim()
        if (words.isBlank() || words.length > 160) return null
        val matches = patterns.filterValues { it.containsMatchIn(words) }
        return when (matches.size) {
            0 -> infer(words)
            1 -> matches.keys.first()
            else -> null
        }
    }
}
