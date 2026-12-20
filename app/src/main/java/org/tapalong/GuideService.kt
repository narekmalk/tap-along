package org.tapalong

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Rect
import android.os.*
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.runtime.*

class GuideService : AccessibilityService() {
    companion object {
        var connected by mutableStateOf<GuideService?>(null)
            private set
    }

    private lateinit var overlay: Overlay
    private val main = Handler(Looper.getMainLooper())
    private var pending = false
    private val refresh = Runnable { pending = false; inspect() }
    private var active = false
    private var initialScale = 0f
    private var last: Step? = null
    private var speech: TextToSpeech? = null
    private var voiceReady = false

    override fun onServiceConnected() {
        if (!getSharedPreferences("privacy", MODE_PRIVATE).getBoolean("allowed", false)) {
            disableSelf()
            return
        }
        if (::overlay.isInitialized) overlay.close()
        overlay = Overlay(this, ::ask, ::repeatHint, ::stop)
        connected = this
    }

    fun ask() {
        startActivity(Intent(this, AskActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun showButton(show: Boolean) {
        if (!active) overlay.showButton(show)
    }

    fun begin() {
        initialScale = resources.configuration.fontScale
        active = true
        render(Hint(Step.OPEN))
        if (speech == null) {
            speech = TextToSpeech(this) { status ->
                main.post {
                    val engine = speech ?: return@post
                    val voice = engine.voices.orEmpty().firstOrNull {
                        it.locale.language == "en" && !it.isNetworkConnectionRequired &&
                            TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
                    }
                    voiceReady = status == TextToSpeech.SUCCESS && voice != null &&
                        engine.setVoice(voice) == TextToSpeech.SUCCESS
                    if (active) {
                        if (voiceReady) repeatHint() else overlay.noVoice()
                    }
                }
            }
        } else if (!voiceReady) overlay.noVoice()
        schedule()
    }

    private fun schedule() {
        if (active && !pending) {
            pending = true
            main.postDelayed(refresh, 220)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!active || event == null || event.packageName == packageName) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) overlay.clearTarget()
        schedule()
    }

    override fun onConfigurationChanged(config: android.content.res.Configuration) {
        super.onConfigurationChanged(config)
        if (active) {
            overlay.clearTarget()
            schedule()
        }
    }

    private fun inspect() {
        if (!active) return
        if (getSystemService(KeyguardManager::class.java).isKeyguardLocked) return stop()
        val root = rootInActiveWindow
        if (root?.packageName != "com.android.settings") {
            render(Hint(Step.OPEN))
            return
        }
        val controls = readControls(root) ?: return stop()
        val hint = English.next(controls)
        if (resources.configuration.fontScale > initialScale) {
            render(Hint(Step.DONE))
        } else render(hint)
    }

    private fun render(hint: Hint) {
        val changed = last != hint.step
        last = hint.step
        overlay.display(hint)
        if (changed) repeatHint()
        if (hint.step == Step.DONE || hint.step == Step.MAX) {
            active = false
            main.postDelayed({ stop() }, 6000)
        }
    }

    private fun repeatHint() {
        val step = last ?: return
        if (voiceReady) speech?.speak(getString(step.message()), TextToSpeech.QUEUE_FLUSH, null, step.name)
    }

    private fun stop() {
        main.removeCallbacks(refresh)
        pending = false
        active = false
        last = null
        speech?.stop()
        if (::overlay.isInitialized) overlay.showButton(true)
    }

    override fun onInterrupt() = stop()

    override fun onDestroy() {
        if (connected === this) connected = null
        stop()
        speech?.shutdown()
        speech = null
        if (::overlay.isInitialized) overlay.close()
        super.onDestroy()
    }
}

private fun readControls(root: AccessibilityNodeInfo): List<Control>? {
    val result = mutableListOf<Control>()
    val queue = java.util.ArrayDeque<AccessibilityNodeInfo>()
    queue.add(root)
    var remaining = 350
    while (queue.isNotEmpty()) {
        val node = queue.removeFirst()
        if (--remaining < 0 || node.isPassword || (node.isEditable && node.isFocused) ||
            (Build.VERSION.SDK_INT >= 34 && node.isAccessibilityDataSensitive)) return null
        if (node.isEditable || node.packageName != "com.android.settings") continue
        if (node.isVisibleToUser && node.isEnabled) {
            val bounds = Rect().also(node::getBoundsInScreen)
            val slider = node.className == "android.widget.SeekBar"
            val name = (node.contentDescription ?: node.text)?.toString()?.trim()?.lowercase().orEmpty()
            val known = name == "display" || name == "font size" || name == "display size and text" ||
                name == "display size"
            if (!bounds.isEmpty && (slider || known)) {
                val box = Box(bounds.left, bounds.top, bounds.width(), bounds.height())
                val max = node.rangeInfo?.let { it.current >= it.max } == true
                result.add(Control(if (known || name.isBlank()) name else "other", box, slider, max))
            }
        }
        if (node.childCount > remaining) return null
        for (i in 0 until node.childCount) node.getChild(i)?.let(queue::add)
    }
    return result
}

fun Step.message() = when (this) {
    Step.OPEN -> R.string.open
    Step.DISPLAY -> R.string.display
    Step.SIZE -> R.string.size
    Step.FONT -> R.string.font
    Step.ADJUST -> R.string.adjust
    Step.MAX -> R.string.max_size
    Step.DONE -> R.string.done
    Step.LOST -> R.string.lost
}
