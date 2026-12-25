package org.tapalong

object Brightness {
    fun matchesId(id: String?): Boolean {
        val key = id?.substringAfterLast('/')?.lowercase() ?: return false
        return "brightness" in key && "adaptive" !in key && "auto" !in key && "extra" !in key
    }

    fun slider(items: List<Control>): Control? {
        val sliders = items.filter { it.slider }
        val named = sliders.filter { it.name == "brightness" }
        if (named.isNotEmpty()) return named.singleOrNull()

        // Some One UI versions expose a named group, a duplicate title and a
        // percentage-only slider inside the group. Never pick by screen order.
        val groups = items.filter { !it.slider && it.name == "brightness" }
        return sliders.singleOrNull { slider ->
            (slider.name.isBlank() || slider.name == "other") &&
                groups.any { group -> group.box.contains(slider.box) }
        }
    }

    private fun Box.contains(child: Box) =
        child.x >= x && child.y >= y && child.x + child.width <= x + width &&
            child.y + child.height <= y + height
}
