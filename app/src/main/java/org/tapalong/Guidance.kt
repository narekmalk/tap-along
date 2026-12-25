package org.tapalong

enum class Step { OPEN, DISPLAY, SIZE, FONT, ADJUST, MAX, DONE, LOST, NAVIGATE, FOUND, THINKING, SEARCH, BRIGHTNESS }

data class Box(val x: Int, val y: Int, val width: Int, val height: Int)
data class Control(val name: String, val box: Box, val slider: Boolean = false, val max: Boolean = false,
    val navigation: Boolean = false)
data class Hint(val step: Step, val target: Box? = null, val label: String = "")

object English {
    private val requests = setOf(
        "make text bigger", "make the text bigger", "make the letters bigger",
        "increase font size", "increase the font size", "make my text bigger",
        "make the font bigger", "make the writing bigger", "make letters bigger"
    )
    fun wantsLargerText(question: String): Boolean {
        val words = question.lowercase().trim().trimEnd('?', '.', '!')
        val request = words.removePrefix("please ").removePrefix("how do i ")
            .removePrefix("how can i ").removePrefix("can you ").removeSuffix(" please")
        return request in requests
    }

    // Match known visible labels only. Never infer which of two sliders controls text.
    fun next(items: List<Control>): Hint {
        val labels = items.filterNot { it.slider }
        val sliders = items.filter { it.slider }
        val fonts = labels.filter { it.name == "font size" }
        if (sliders.isNotEmpty() && (fonts.isNotEmpty() || sliders.any { it.name == "font size" })) {
            val named = sliders.filter { it.name == "font size" }
            val slider = if (named.isNotEmpty()) named.singleOrNull()
                else sliders.singleOrNull()?.takeIf { it.name.isBlank() && fonts.size == 1 &&
                    items.none { other -> other.name == "display size" } }
            return when {
                slider == null -> Hint(Step.LOST)
                slider.max -> Hint(Step.MAX)
                else -> Hint(Step.ADJUST, slider.box)
            }
        }
        val style = labels.filter { it.name == "font size and style" && it.navigation }
        if (fonts.isEmpty() && style.size == 1) return Hint(Step.NAVIGATE, style.first().box, "Font size and style")
        for ((name, step) in listOf("font size" to Step.FONT,
            "display size and text" to Step.SIZE, "display" to Step.DISPLAY)) {
            val matches = labels.filter { it.name == name }
            if (matches.isNotEmpty()) return matches.singleOrNull()?.let { Hint(step, it.box) }
                ?: Hint(Step.LOST)
        }
        return Hint(Step.LOST)
    }
}
