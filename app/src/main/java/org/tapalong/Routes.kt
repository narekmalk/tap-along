package org.tapalong

// Ordered by proximity to the goal. Re-evaluate after each screen change.
object Routes {
    private val display = listOf("Display")
    private val sound = listOf("Sounds and vibration", "Sound & vibration")
    private val paths = mapOf(
        Destination.BRIGHTNESS to display,
        Destination.TIMEOUT to display,
        Destination.DARK to display,
        Destination.WIFI to listOf("Internet", "Connections", "Network & internet"),
        Destination.BLUETOOTH to listOf("Connection preferences", "Connections", "Connected devices"),
        Destination.VOLUME to sound,
        Destination.RINGTONE to sound,
        Destination.BATTERY to listOf("Device care", "Battery and device care"),
        Destination.STORAGE to listOf("Device care", "Battery and device care"),
        Destination.WALLPAPER to listOf("Wallpaper and style", "Wallpaper & style"),
        Destination.VIBRATION to sound
    )
    private val aliases = mapOf(
        Destination.WIFI to listOf("Wi‑Fi", "WiFi"),
        Destination.DARK to listOf("Dark theme", "Dark"),
        Destination.VOLUME to listOf("Media volume"),
        Destination.RINGTONE to listOf("Phone ringtone")
    )
    private fun targets(goal: Destination) = listOf(goal.title) + aliases[goal].orEmpty()
    // Only canonical Settings titles can reach inference. Never accept arbitrary node text.
    private val menus = (paths.values.flatten() + listOf(
        "Notifications", "Advanced settings", "Advanced features", "General management",
        "Accessibility", "Vision enhancements", "Hearing enhancements", "Visibility enhancements",
        "Font size and style", "Display size and text", "Home screen", "Navigation bar",
        "Screen zoom", "Screen mode", "Screen resolution", "Motion smoothness", "Edge panels",
        "Language", "Languages", "Languages & input", "Keyboard list and default",
        "Samsung Keyboard settings", "Languages and types", "Date and time", "Date & time",
        "Notification sound", "Notification pop-up style", "App notifications", "Sound quality and effects",
        "Magnification", "Text-to-speech output", "Themes", "Color palette", "Wallpapers",
        "Buttons", "System", "Gestures", "Modes and Routines", "About phone"
    )).associateBy { it.lowercase() }
    private val leaves = paths.keys.flatMap(::targets).associateBy { it.lowercase() }
    private val names = (menus.values + leaves.values +
        listOf("Font size and style", "Font size", "Display size", "Display size and text"))
        .associateBy { it.lowercase() }

    fun known(name: String) = name in names

    // Prefer a recognized visible title over longer spoken descriptions. A merged
    // Samsung row can expose its title and summary as separate lines.
    fun title(text: CharSequence?, description: CharSequence?): String? {
        for (field in listOfNotNull(text, description)) {
            val lines = field.toString().lineSequence().map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }.take(6).toList()
            val title = lines.firstOrNull() ?: continue
            if (known(title) && lines.drop(1).none { known(it) && it != title }) return title
        }
        return null
    }

    fun searchTerm(goal: Destination) = if (goal == Destination.TEXT) "Font size" else goal.title

    fun options(items: List<Control>): Map<String, Box> {
        val counts = items.groupingBy { it.name }.eachCount()
        val brightness = Brightness.slider(items)
        return items.mapNotNull { item ->
            if (item == brightness) return@mapNotNull "Brightness" to item.box
            if (counts[item.name] != 1) return@mapNotNull null
            val label = leaves[item.name] ?: menus[item.name]?.takeIf { item.navigation && !item.slider }
                ?: return@mapNotNull null
            label to item.box
        }.take(18).toMap()
    }

    fun validated(reply: String, options: Map<String, Box>): Hint? {
        val choice = MenuPrompt.select(reply, options.keys.toList()) ?: return null
        val step = if (choice.lowercase() in leaves) Step.FOUND else Step.NAVIGATE
        return Hint(step, options.getValue(choice), choice)
    }

    fun choose(goal: Destination?, reply: String, options: Map<String, Box>, fallback: Hint,
        request: String = ""): Hint {
        val proposed = validated(reply, options) ?: return fallback
        if (goal == null && !MenuRelevance.allows(request, proposed.label)) return fallback
        // A recognized destination can only route through menus that lead to it.
        if (goal != null && proposed.label !in paths[goal].orEmpty()) return fallback
        return proposed
    }

    fun next(goal: Destination, controls: List<Control>): Hint {
        if (goal == Destination.TEXT) return English.next(controls)
        if (goal == Destination.BRIGHTNESS) {
            Brightness.slider(controls)?.let { return Hint(Step.BRIGHTNESS, it.box) }
        }
        for (name in targets(goal) + paths.getValue(goal)) {
            val matches = controls.filter { it.name == name.lowercase() }
            if (matches.isEmpty()) continue
            val target = matches.singleOrNull() ?: return Hint(Step.LOST)
            if (name in targets(goal)) return Hint(Step.FOUND, target.box, name)
            if (!target.navigation) continue
            return Hint(Step.NAVIGATE, target.box, name)
        }
        return Hint(Step.LOST)
    }
}
