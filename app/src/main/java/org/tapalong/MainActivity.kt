package org.tapalong

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.*

@Composable
private fun Page(content: @Composable ColumnScope.() -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xff006454))) {
        Surface(Modifier.fillMaxSize(), color = Color(0xfff3faf7)) {
            Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp, androidx.compose.ui.Alignment.CenterVertically)) {
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        style = MaterialTheme.typography.titleMedium, color = Color(0xff344f48))
                }
                ProvideTextStyle(MaterialTheme.typography.titleLarge) { content() }
            }
        }
    }
}

@Composable
private fun Action(label: Int, click: () -> Unit) {
    Action(stringResource(label), click)
}

@Composable
private fun Action(label: String, click: () -> Unit) {
    Button(click, Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
        Text(label, fontSize = 21.sp, lineHeight = 27.sp)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Page {
                val service = GuideService.connected
                Text(stringResource(R.string.disclosure))
                if (service == null) {
                    Text(stringResource(R.string.enable))
                    Action(R.string.accept) {
                        getSharedPreferences("privacy", MODE_PRIVATE).edit().putBoolean("allowed", true).apply()
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                    Action(R.string.decline) {
                        getSharedPreferences("privacy", MODE_PRIVATE).edit().clear().apply()
                        finish()
                    }
                } else {
                    Action(R.string.help) { service.ask() }
                    Action(R.string.disable) {
                        getSharedPreferences("privacy", MODE_PRIVATE).edit().clear().apply()
                        service.disableSelf()
                    }
                }
            }
        }
    }
}

class AskActivity : ComponentActivity() {
    private val example = if (Smart.available) R.string.smart_example else R.string.example
    private var message by mutableIntStateOf(example)
    private var proposal by mutableStateOf<Destination?>(null)
    private var spoken by mutableStateOf("")
    private var showTopics by mutableStateOf(false)
    private var recording: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                if (it) listen() else message = R.string.failed
            }
            Page {
                Text(stringResource(R.string.ready), style = MaterialTheme.typography.headlineMedium)
                if (Smart.available) Text(stringResource(R.string.local_model, Smart.modelName(applicationContext)),
                    fontSize = 16.sp)
                val suggested = proposal
                Text(if (suggested == null) stringResource(message)
                    else stringResource(R.string.suggestion, suggested.title),
                    color = MaterialTheme.colorScheme.primary)
                if (showTopics) {
                    Action(R.string.back) { showTopics = false }
                    Destination.entries.forEach { goal ->
                        Action(goal.title) { startGuide(goal) }
                    }
                } else if (spoken.isNotBlank()) {
                    Text(stringResource(R.string.screen_request, spoken), fontSize = 18.sp)
                    if (suggested != null) Action(R.string.confirm) { startGuide(suggested) }
                    Action(R.string.screen_help) {
                        GuideService.connected?.begin(suggested, spoken)
                        finish()
                    }
                    Action(R.string.topics) { showTopics = true }
                    Action(R.string.retry) { spoken = ""; proposal = null; message = example }
                } else if (message !in listOf(R.string.listen, R.string.loading, R.string.thinking)) {
                    Text(stringResource(R.string.mic), fontSize = 18.sp)
                    Action(R.string.ask) { mic.launch(Manifest.permission.RECORD_AUDIO) }
                    Action(R.string.manual) { startGuide() }
                    if (Smart.available) Action(R.string.topics) { showTopics = true }
                }
                Action(R.string.stop) { finish() }
            }
        }
    }

    private fun listen() {
        message = R.string.loading
        recording = lifecycleScope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    OfflineSpeech.question(applicationContext) {
                        withContext(Dispatchers.Main) { message = R.string.listen }
                    }
                }
                when {
                    English.wantsLargerText(text) -> startGuide()
                    !Smart.available -> message = R.string.unknown
                    text.isBlank() -> message = R.string.unsupported
                    else -> {
                        message = R.string.thinking
                        proposal = EnglishResolver.resolve(text) { Smart.resolve(applicationContext, it) }
                        spoken = text.take(160)
                        message = R.string.no_topic
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = if (message == R.string.thinking) R.string.fallback else R.string.failed
            } catch (_: LinkageError) {
                message = if (message == R.string.thinking) R.string.fallback else R.string.failed
            }
        }
    }

    private fun startGuide(destination: Destination = Destination.TEXT) {
        GuideService.connected?.begin(destination)
        finish()
    }

    override fun onResume() {
        super.onResume()
        GuideService.connected?.showButton(false) ?: finish()
    }

    override fun onPause() {
        recording?.cancel()
        if (message in listOf(R.string.loading, R.string.listen, R.string.thinking)) message = example
        GuideService.connected?.showButton(true)
        super.onPause()
    }
}
