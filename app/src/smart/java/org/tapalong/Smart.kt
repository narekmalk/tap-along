package org.tapalong

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

object Smart {
    const val available = true
    private val lock = Mutex()
    private val cleanup = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var expiry: Job? = null
    private var engine: LocalModel? = null

    // Provisioned only in a debug installation after verifying the model on both hosts.
    private fun optional(context: Context) = File(context.noBackupFilesDir, "qwen-17.litertlm")
        .takeIf { it.length() == 2056729520L }

    fun modelName(context: Context) = if (optional(context) != null) "Qwen3 1.7B" else "Qwen3 0.6B"

    fun release() {
        cleanup.launch { lock.withLock { closeEngine() } }
    }

    private fun closeEngine() {
        val current = engine
        engine = null
        current?.close()
    }

    suspend fun resolve(context: Context, question: String): Destination? =
        Destination.parse(infer(context, Destination.prompt(question)))

    suspend fun guide(context: Context, goal: String, labels: List<String>): String =
        infer(context, MenuPrompt.build(goal, labels))

    private suspend fun infer(context: Context, prompt: String): String = withContext(Dispatchers.IO) {
        lock.withLock {
            val model = optional(context) ?: File(context.noBackupFilesDir, "qwen-03e7da1e.litertlm")
            if (!model.exists()) {
                val temp = File(context.noBackupFilesDir, "model.part")
                context.assets.open("qwen.litertlm").use { input ->
                    temp.outputStream().use { input.copyTo(it) }
                }
                check(temp.length() == 344671744L && temp.renameTo(model))
            }
            ensureActive()
            expiry?.cancel()
            try {
                val current = engine ?: LocalModel(model.absolutePath, context.cacheDir.absolutePath).also {
                    engine = it
                    it.initialize()
                }
                ensureActive()
                current.generate(prompt)
            } catch (error: Throwable) {
                closeEngine()
                throw error
            } finally {
                expiry = cleanup.launch {
                    delay(30000)
                    lock.withLock { closeEngine() }
                }
            }
        }
    }
}
