package org.tapalong

import com.google.ai.edge.litertlm.*

class LocalModel(path: String, cache: String) : AutoCloseable {
    private val engine = Engine(EngineConfig(modelPath = path, backend = Backend.CPU(threadCount = 4),
        maxNumTokens = 512, cacheDir = cache))

    fun initialize() = engine.initialize()

    fun answer(question: String): String = generate(Destination.prompt(question))

    fun generate(prompt: String): String {
        val config = ConversationConfig(
            systemInstruction = Contents.of("Follow the requested answer format exactly. Be concise."),
            extraContext = mapOf("enable_thinking" to false),
            samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.1),
            maxOutputToken = 24
        )
        return engine.createConversation(config).use {
            it.sendMessage(prompt, mapOf("enable_thinking" to false)).toString().trim()
        }
    }

    override fun close() = engine.close()
}
