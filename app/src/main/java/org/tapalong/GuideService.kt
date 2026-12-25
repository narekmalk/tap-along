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
import kotlinx.coroutines.*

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
    private var last: String? = null
    private var goal: Destination? = Destination.TEXT
    private var request = ""
    private var useMenuModel = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var inference: Job? = null
    private var menu: List<String>? = null
    private var decision: String? = null
    private var generation = 0
    private val dismiss = Runnable { stop() }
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

    fun begin(destination: Destination? = Destination.TEXT, question: String = "") {
        main.removeCallbacks(dismiss)
        resetMenu()
        goal = destination
        useMenuModel = Smart.available && question.isNotBlank()
        request = question.take(160).ifBlank { destination?.title.orEmpty() }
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
            resetMenu()
            render(Hint(Step.OPEN))
            return
        }
        val controls = readControls(root) ?: return stop()
        val hint = goal?.let { Routes.next(it, controls) } ?: Hint(Step.LOST)
        if (goal == Destination.TEXT && resources.configuration.fontScale > initialScale) {
            resetMenu()
            render(Hint(Step.DONE))
        } else if (!useMenuModel || goal == Destination.TEXT || hint.step == Step.FOUND ||
            hint.step == Step.BRIGHTNESS) {
            resetMenu()
            render(hint)
        } else guideFromMenu(controls, hint)
    }

    private fun resetMenu() {
        generation++
        inference?.cancel()
        inference = null
        menu = null
        decision = null
    }

    private fun guideFromMenu(controls: List<Control>, fallback: Hint) {
        val options = Routes.options(controls)
        val labels = options.keys.toList()
        if (labels.isEmpty()) {
            resetMenu()
            return render(fallback)
        }
        if (menu != labels) {
            resetMenu()
            menu = labels
            val token = generation
            val question = request
            inference = scope.launch {
                delay(180)
                val answer = try {
                    Smart.guide(applicationContext, question, labels)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    ""
                } catch (_: LinkageError) {
                    ""
                }
                if (active && token == generation) {
                    decision = answer
                    // Read the active window again. Never highlight coordinates from before inference.
                    inspect()
                }
            }
        }
        val answer = decision ?: return render(Hint(Step.THINKING))
        render(Routes.choose(goal, answer, options, fallback, request))
    }

    private fun render(result: Hint) {
        val destination = goal
        val hint = if (result.step == Step.LOST && destination != null)
            Hint(Step.SEARCH, label = Routes.searchTerm(destination)) else result
        val sentence = getString(hint.step.message(), hint.label)
        val changed = last != sentence
        last = sentence
        overlay.display(hint)
        if (changed && hint.step != Step.THINKING) repeatHint()
        if (changed && hint.step == Step.THINKING) speech?.stop()
        if (hint.step == Step.DONE || hint.step == Step.MAX) {
            active = false
            main.postDelayed(dismiss, 6000)
        }
    }

    private fun repeatHint() {
        val sentence = last ?: return
        if (voiceReady) speech?.speak(sentence, TextToSpeech.QUEUE_FLUSH, null, "guide")
    }

    private fun stop() {
        resetMenu()
        Smart.release()
        request = ""
        main.removeCallbacks(dismiss)
        main.removeCallbacks(refresh)
        pending = false
        active = false
        last = null
        speech?.stop()
        if (::overlay.isInitialized) overlay.showButton(true)
    }

    override fun onInterrupt() = stop()

    override fun onDestroy() {
        scope.cancel()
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
    val queue = java.util.ArrayDeque<Pair<AccessibilityNodeInfo, Boolean>>()
    queue.add(root to false)
    var remaining = 350
    while (queue.isNotEmpty()) {
        val (node, clickableParent) = queue.removeFirst()
        if (--remaining < 0 || node.isPassword || (node.isEditable && node.isFocused) ||
            (Build.VERSION.SDK_INT >= 34 && node.isAccessibilityDataSensitive)) return null
        if (node.isEditable || node.packageName != "com.android.settings") continue
        val navigation = node.isEnabled && !node.isCheckable && (node.isClickable || clickableParent)
        if (node.isVisibleToUser && node.isEnabled) {
            val bounds = Rect().also(node::getBoundsInScreen)
            val slider = node.className.toString().endsWith("SeekBar") ||
                (node.rangeInfo != null && node.actionList.contains(
                    AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS))
            val name = if (slider && Brightness.matchesId(node.viewIdResourceName)) "brightness"
                else Routes.title(node.text, node.contentDescription)
            if (!bounds.isEmpty && (slider || name != null)) {
                val box = Box(bounds.left, bounds.top, bounds.width(), bounds.height())
                val max = node.rangeInfo?.let { it.current >= it.max } == true
                val sliderLabel = if (node.text.isNullOrBlank() && node.contentDescription.isNullOrBlank()) "" else "other"
                result.add(Control(name ?: sliderLabel, box, slider, max, navigation))
            }
        }
        if (node.childCount > remaining) return null
        for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it to navigation) }
    }
    return result
}

fun Step.message() = when (this) {
    Step.BRIGHTNESS -> R.string.brightness_step
    Step.SEARCH -> R.string.search_setting
    Step.THINKING -> R.string.checking_menu
    Step.NAVIGATE -> R.string.navigate
    Step.FOUND -> R.string.found
    Step.OPEN -> R.string.open
    Step.DISPLAY -> R.string.display
    Step.SIZE -> R.string.size
    Step.FONT -> R.string.font
    Step.ADJUST -> R.string.adjust
    Step.MAX -> R.string.max_size
    Step.DONE -> R.string.done
    Step.LOST -> R.string.lost
}
