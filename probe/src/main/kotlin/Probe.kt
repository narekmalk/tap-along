import org.tapalong.*

suspend fun main() {
    val examples = listOf(
        "the screen is so dim i can barely see it" to Destination.BRIGHTNESS,
        "how do i connect my wireless headphones" to Destination.BLUETOOTH,
        "the letters are tiny" to Destination.TEXT,
        "how much room is left on this phone" to Destination.STORAGE,
        "my screen keeps turning off too soon" to Destination.TIMEOUT,
        "change the tune when someone calls" to Destination.RINGTONE,
        "send my daughter a message" to null,
        "what is the weather tomorrow" to null,
        "my phone is running out of space" to Destination.STORAGE,
        "i want to see how much charge is remaining" to Destination.BATTERY,
        "the display hurts my eyes at night" to Destination.BRIGHTNESS,
        "how can i pair my earbuds" to Destination.BLUETOOTH
    )
    LocalModel("../qwen.litertlm", "build").use { model ->
        model.initialize()
        for ((question, expected) in examples) {
            var source = "direct"
            val answer = EnglishResolver.resolve(question) {
                source = "model"
                val raw = model.answer(it)
                source = "model [$raw]"
                Destination.parse(raw)
            }
            println("$source: $question -> $answer (expected $expected)")
        }
    }
}
