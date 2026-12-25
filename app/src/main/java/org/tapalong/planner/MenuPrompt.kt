package org.tapalong

object MenuPrompt {
    fun build(goal: String, labels: List<String>) = """
        On my Android phone I need help with this: ${goal.take(160)}.
        Which Settings menu should I tap next?
        Options: ${labels.joinToString(", ")}
        Reply with just the best matching option name, or Unknown if unrelated. /no_think
    """.trimIndent()

    // Never pass free-form model text to TTS or render it as UI.
    fun select(reply: String, labels: List<String>): String? {
        val answer = reply.trim().removeSuffix(".")
        val label = answer.removePrefix("Tap ")
        return labels.singleOrNull { it.equals(label, ignoreCase = true) }
    }
}
