package org.tapalong

/** Coarse subject checks for open requests. They never select a button or supply a route. */
object MenuRelevance {
    private val topics = listOf(
        "connection connections internet network wireless wifi wi fi hotspot bluetooth pair earbuds headphones headset speaker data",
        "display brightness bright dim dark screen timeout awake sleep font letters text size zoom style vision visibility resolution motion smoothness scroll scrolling refresh navigation gestures buttons edge panels",
        "wallpaper wallpapers background themes color palette picture photo icons style home",
        "management keyboard keyboards typing type language languages input samsung time clock date timezone system",
        "sound sounds audio notification notifications ringtone ring rings volume louder loud quiet vibration vibrate intensity hearing effects",
        "notification notifications alerts badges popup pop app",
        "device care battery power charging charge storage space room memory full",
        "accessibility magnification magnify vision visibility hearing enhancements speech read aloud text",
        "advanced features gestures buttons motion routines modes",
        "phone model serial about information"
    ).map { it.split(' ').toSet() }

    private fun words(text: String) = text.lowercase().split(Regex("[^a-z]+")).filter {
        it.length > 1 && it !in setOf("my", "the", "phone", "device", "samsung", "app", "wi", "fi")
    }.toSet()

    fun allows(question: String, label: String): Boolean {
        val request = words(question.replace("wi fi", "wifi", ignoreCase = true))
        val title = words(label.replace("Wi-Fi", "wifi").replace("Wi‑Fi", "wifi"))
        if (title.any { it in request }) return true
        return topics.any { group -> request.any { it in group } && title.any { it in group } }
    }
}
