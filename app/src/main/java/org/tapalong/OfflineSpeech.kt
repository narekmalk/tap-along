package org.tapalong

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File

object OfflineSpeech {
    private const val MODEL = "vosk-model-small-en-us-0.15"
    private val lock = Mutex()

    // Only immutable model files go to internal storage. Audio lives in a short RAM buffer.
    private fun modelPath(context: Context): String {
        val dest = File(context.noBackupFilesDir, MODEL)
        val marker = File(dest, ".ready")
        if (!marker.exists()) {
            fun copy(path: String, file: File) {
                val children = context.assets.list(path).orEmpty()
                if (children.isEmpty()) {
                    context.assets.open(path).use { input -> file.outputStream().use { input.copyTo(it) } }
                } else {
                    file.mkdirs()
                    children.forEach { copy("$path/$it", File(file, it)) }
                }
            }
            copy(MODEL, dest)
            marker.createNewFile()
        }
        return dest.absolutePath
    }

    @SuppressLint("MissingPermission")
    suspend fun question(context: Context, ready: suspend () -> Unit): String = lock.withLock {
        Model(modelPath(context)).use { model ->
            Recognizer(model, 16000f).use { recognizer ->
                currentCoroutineContext().ensureActive()
                val mono = AudioFormat.CHANNEL_IN_MONO
                val pcm = AudioFormat.ENCODING_PCM_16BIT
                val size = AudioRecord.getMinBufferSize(16000, mono, pcm)
                require(size > 0)
                val mic = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, 16000,
                    mono, pcm, maxOf(size, 16000))
                try {
                    ready()
                    mic.startRecording()
                    check(mic.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                    val buffer = ShortArray(1600)
                    var result: String? = null
                    for (frame in 1..100) {
                        currentCoroutineContext().ensureActive()
                        val count = mic.read(buffer, 0, buffer.size)
                        check(count > 0)
                        if (recognizer.acceptWaveForm(buffer, count)) {
                            val words = JSONObject(recognizer.result).optString("text")
                            if (words.isNotBlank()) {
                                result = words
                                break
                            }
                        }
                    }
                    result ?: JSONObject(recognizer.finalResult).optString("text")
                } finally {
                    mic.release()
                }
            }
        }
    }
}
