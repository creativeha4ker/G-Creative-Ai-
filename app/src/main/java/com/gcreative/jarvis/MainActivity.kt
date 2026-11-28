package com.gcreative.jarvis

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.io.File
import kotlinx.coroutines.launch
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel

data class ChatLine(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var speaker: TextToSpeech? = null
    private var ttsReady = false
    private var flashOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speaker = TextToSpeech(this, this)
        setContent {
            MaterialTheme {
                AssistantScreen(
                    onSpeak = { say(it) },
                    onCommand = { command -> handleCommand(command) },
                    onStopSpeaking = { speaker?.stop() }
                )
            }
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            val hausa = Locale("ha", "NG")
            val availability = speaker?.isLanguageAvailable(hausa) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                speaker?.setLanguage(hausa)
            } else {
                speaker?.setLanguage(Locale.ENGLISH)
            }
        }
    }

    private fun say(text: String) {
        if (ttsReady) speaker?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    private fun handleCommand(raw: String): String {
        val q = raw.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return "Ka rubuta umarni ko ka yi magana."

        return when {
            q.contains("kashe tocila") || q.contains("turn off flashlight") || q.contains("turn off torch") ->
                setFlashlight(false)
            q.contains("kunna tocila") || q.contains("kunna fitila") || q.contains("turn on flashlight") || q.contains("turn on torch") ->
                setFlashlight(true)
            q.contains("flashlight") || q.contains("tocila") || q.contains("fitila") -> setFlashlight(null)

            q.contains("whatsapp") -> openApp("com.whatsapp", "WhatsApp")
            q.contains("facebook") -> openApp("com.facebook.katana", "Facebook")
            q.contains("youtube") -> openApp("com.google.android.youtube", "YouTube")
            q.contains("settings") || q.contains("saitunan waya") || q.contains("saituna") ->
                openSettings(Settings.ACTION_SETTINGS, "Saitunan waya")
            q.contains("wifi") || q.contains("wi-fi") ->
                openSettings(Settings.ACTION_WIFI_SETTINGS, "Saitunan Wi-Fi")
            q.contains("bluetooth") ->
                openSettings(Settings.ACTION_BLUETOOTH_SETTINGS, "Saitunan Bluetooth")
            q.contains("sound settings") || q.contains("saitunan sauti") ->
                openSettings(Settings.ACTION_SOUND_SETTINGS, "Saitunan sauti")
            q.contains("bude alarm") || q.contains("open alarm") || q.contains("set alarm") ->
                openAlarm()

            q.contains("kara sauti") || q.contains("volume up") || q.contains("increase volume") ->
                changeVolume(AudioManager.ADJUST_RAISE)
            q.contains("rage sauti") || q.contains("volume down") || q.contains("decrease volume") ->
                changeVolume(AudioManager.ADJUST_LOWER)
            q.contains("matakin batir") || q.contains("battery") || q.contains("batir") ->
                batteryStatus()
            q.contains("lokaci") || q == "time" || q.contains("what time") ->
                "Yanzu ƙarfe " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())) + " ne."
            q.contains("kwanan wata") || q.contains("date") || q.contains("what day") ->
                "Yau " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("ha"))) + " ne."

            q == "sannu" || q.contains("ina kwana") || q.contains("ina wuni") || q.contains("barka da") ->
                "Sannu! Ina nan, a shirye nake in taimaka maka."
            q.contains("waye kai") || q.contains("who are you") ->
                "Ni ne G-Creative JARVIS AI, mataimakinka na waya."
            q.contains("me zaka iya") || q.contains("me za ka iya") || q.contains("what can you do") || q == "help" || q.contains("taimako") ->
                "Zan iya amsa umarnin Hausa da Turanci offline, nuna lokaci da ranar yau, duba batir, kunna tocila, daidaita sauti, bude saitunan waya, alarm, WhatsApp, Facebook da YouTube. Ka ce 'taimako' domin sake ganin wannan jerin."
            q.contains("waye ya kirkiro ka") || q.contains("who made you") ->
                "G-Creative ne ya kirkiro ni. G-Best Sound."
            q.contains("daina magana") || q.contains("stop speaking") ->
                "To, na daina magana."
            else ->
                "Na ji: \"$raw\". Ban gane wannan umarnin ba tukuna. Ka ce 'taimako' domin ganin umarnin da nake iya yi."
        }
    }

    private fun setFlashlight(requested: Boolean?): String {
        return try {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return "Wayarka ba ta da flashlight da zan iya sarrafawa."
            val next = requested ?: !flashOn
            manager.setTorchMode(cameraId, next)
            flashOn = next
            if (flashOn) "Na kunna tocila." else "Na kashe tocila."
        } catch (_: Exception) {
            "Ban iya sarrafa tocila ba. Ka duba ko wani app yana amfani da camera."
        }
    }

    private fun openApp(packageName: String, label: String): String {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
            ?: return "Ban ga $label a wayarka ba. Ka fara girka shi."
        return try {
            startActivity(launch)
            "Ina buɗe $label."
        } catch (_: Exception) {
            "Ban iya buɗe $label ba."
        }
    }

    private fun openSettings(action: String, label: String): String {
        return try {
            startActivity(Intent(action))
            "Na buɗe $label."
        } catch (_: Exception) {
            "Ban iya buɗe $label kai tsaye ba. Ka buɗe shi daga Settings."
        }
    }

    private fun openAlarm(): String {
        return try {
            startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))
            "Na buɗe shafin alarm."
        } catch (_: Exception) {
            "Ba a samu manhajar alarm ba."
        }
    }

    private fun changeVolume(direction: Int): String {
        return try {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
            if (direction == AudioManager.ADJUST_RAISE) "Na ƙara sautin media." else "Na rage sautin media."
        } catch (_: Exception) {
            "Ban iya canza sauti ba."
        }
    }

    private fun batteryStatus(): String {
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        if (level < 0 || scale <= 0) return "Ban iya karanta matakin batir ba."
        val percent = (level * 100) / scale
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return "Batirin wayarka yana da kashi $percent cikin 100." +
            if (charging) " Yana caji." else " Ba ya caji yanzu."
    }

    override fun onDestroy() {
        speaker?.stop()
        speaker?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun AssistantScreen(
    onSpeak: (String) -> Unit,
    onCommand: (String) -> String,
    onStopSpeaking: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("jarvis_settings", Context.MODE_PRIVATE) }
    var input by remember { mutableStateOf("") }
    var voiceReplies by remember { mutableStateOf(preferences.getBoolean("voice_replies", true)) }
    var voiceStatus by remember { mutableStateOf("Murya offline tana aiki ne idan wayarka tana da speech model.") }
    var modelStatus by remember { mutableStateOf("Babu AI model da aka saka tukuna.") }
    var localModel by remember { mutableStateOf<LlamaModel?>(null) }
    var isGenerating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val messages = remember(context) {
        mutableStateListOf<ChatLine>().apply { addAll(loadHistory(context)) }
    }

    fun saveCurrentHistory() = saveHistory(context, messages)

    DisposableEffect(localModel) {
        onDispose { localModel?.let { Llama.releaseModel(it) } }
    }

    LaunchedEffect(Unit) {
        val savedModel = File(context.filesDir, "models/jarvis-model.gguf")
        if (savedModel.exists()) {
            modelStatus = "Ana loda AI model..."
            try {
                localModel = Llama.loadModel(
                    savedModel.absolutePath,
                    LlamaConfig(contextSize = 1024, threads = 2)
                )
                modelStatus = "AI model ya shirya. Yanzu yana aiki offline."
            } catch (error: Exception) {
                modelStatus = "An kasa loda AI model: ${error.message ?: "duba GGUF file"}"
            }
        }
    }

    fun submitMessage(question: String) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank() || isGenerating) return
        messages.add(ChatLine(cleanQuestion, true))
        val localAnswer = onCommand(cleanQuestion)
        val model = localModel
        input = ""
        if (localAnswer.startsWith("Na ji:") && model != null) {
            val placeholderIndex = messages.size
            messages.add(ChatLine("Ina tunani...", false))
            isGenerating = true
            scope.launch {
                try {
                    val conversation = messages.dropLast(1).takeLast(8).joinToString("\n") {
                        (if (it.fromUser) "User: " else "Assistant: ") + it.text
                    }
                    val result = Llama.complete(
                        model = model,
                        prompt = conversation,
                        systemPrompt = "You are G-Creative JARVIS AI, a helpful offline assistant. Reply naturally in Hausa when the user writes Hausa, otherwise use English. Be accurate, concise, and clear. You cannot access the internet or claim to perform actions you did not perform.",
                        maxTokens = 192
                    )
                    val response = result.text.trim().ifBlank { "Ban samu amsa ba. Ka sake tambaya." }
                    messages[placeholderIndex] = ChatLine(response, false)
                    if (voiceReplies) onSpeak(response)
                } catch (error: Exception) {
                    messages[placeholderIndex] = ChatLine("An samu matsala wajen AI model: ${error.message ?: "ka sake gwadawa"}.", false)
                } finally {
                    isGenerating = false
                    while (messages.size > 100) messages.removeAt(0)
                    saveCurrentHistory()
                }
            }
        } else {
            messages.add(ChatLine(localAnswer, false))
            while (messages.size > 100) messages.removeAt(0)
            saveCurrentHistory()
            if (voiceReplies) onSpeak(localAnswer)
        }
    }

    val speechRecognizer = remember(context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            ) SpeechRecognizer.createOnDeviceSpeechRecognizer(context) else null
        } catch (_: Exception) {
            null
        }
    }
    DisposableEffect(speechRecognizer) {
        onDispose { speechRecognizer?.destroy() }
    }

    fun beginVoiceInput() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            voiceStatus = "Ba a samu on-device speech recognition a wayarka ba. Ka iya amfani da rubutu; ba za mu tura muryarka zuwa internet ba."
            return
        }
        try {
            voiceStatus = "Ina sauraro... Yi magana."
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ha-NG")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ha-NG")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { voiceStatus = "Ina sauraronka..." }
                override fun onBeginningOfSpeech() { voiceStatus = "Na ji ka fara magana..." }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { voiceStatus = "Ina sarrafa maganarka..." }
                override fun onError(error: Int) {
                    voiceStatus = when (error) {
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Ba a samu Hausa offline speech model ba. Ka yi amfani da rubutu ko ka saka Hausa speech model a wayarka."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "An hana izinin microphone."
                        SpeechRecognizer.ERROR_NO_MATCH -> "Ban gane maganar ba. Ka sake gwadawa."
                        else -> "Gane magana bai yi nasara ba. Ka sake gwadawa ko ka yi amfani da rubutu."
                    }
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!spoken.isNullOrBlank()) {
                        voiceStatus = "An gane maganarka."
                        submitMessage(spoken)
                    } else {
                        voiceStatus = "Ban samu kalmomin da ka faɗa ba."
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            recognizer.startListening(intent)
        } catch (_: Exception) {
            voiceStatus = "Ba a iya fara microphone ba. Ka duba izinin microphone da speech model."
        }
    }

    val microphonePermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) beginVoiceInput() else voiceStatus = "Ka ba JARVIS izinin microphone domin amfani da murya."
    }

    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                modelStatus = "Ana kwafe AI model zuwa ajiyar wayarka..."
                try {
                    localModel?.let { Llama.releaseModel(it) }
                    localModel = null
                    val modelDirectory = File(context.filesDir, "models").apply { mkdirs() }
                    val modelFile = File(modelDirectory, "jarvis-model.gguf")
                    val source = context.contentResolver.openInputStream(uri)
                        ?: error("Ba a iya karanta wannan file ba.")
                    source.use { inputStream ->
                        modelFile.outputStream().use { outputStream -> inputStream.copyTo(outputStream) }
                    }
                    modelStatus = "Ana loda model. Wannan na iya ɗaukar lokaci..."
                    localModel = Llama.loadModel(
                        modelFile.absolutePath,
                        LlamaConfig(contextSize = 1024, threads = 2)
                    )
                    modelStatus = "AI model ya shirya. Yanzu yana aiki offline."
                } catch (error: Exception) {
                    modelStatus = "An kasa loda model: ${error.message ?: "tabbatar GGUF file da sararin waya"}"
                }
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("G-Creative JARVIS AI", style = MaterialTheme.typography.headlineSmall)
            Text("HAUSA OFFLINE ASSISTANT • VERSION 0.2", style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Amsa da murya", style = MaterialTheme.typography.bodyMedium)
                    Text("Yi magana da amsoshi ta TTS", style = MaterialTheme.typography.labelSmall)
                }
                Switch(
                    checked = voiceReplies,
                    onCheckedChange = {
                        voiceReplies = it
                        preferences.edit().putBoolean("voice_replies", it).apply()
                        if (!it) onStopSpeaking()
                    }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { submitMessage("taimako") }) { Text("Taimako") }
                OutlinedButton(onClick = { submitMessage("lokaci") }) { Text("Lokaci") }
                OutlinedButton(onClick = { submitMessage("batir") }) { Text("Batir") }
                OutlinedButton(onClick = {
                    messages.clear()
                    messages.add(ChatLine("An share tarihin hira. Sannu! Me zan taimaka maka?", false))
                    saveCurrentHistory()
                    onStopSpeaking()
                }) { Text("Share hira") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    enabled = !isGenerating,
                    onClick = { modelPicker.launch(arrayOf("*/*")) }
                ) { Text(if (localModel == null) "Saka AI Model" else "Canza AI Model") }
                OutlinedButton(
                    enabled = localModel != null && !isGenerating,
                    onClick = {
                        val savedModel = File(context.filesDir, "models/jarvis-model.gguf")
                        localModel = null
                        savedModel.delete()
                        modelStatus = "An cire AI model daga wannan app."
                    }
                ) { Text("Cire Model") }
            }
            Text(modelStatus, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { line ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (line.fromUser)
                                MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = (if (line.fromUser) "Kai: " else "JARVIS: ") + line.text,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            Text(voiceStatus, style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Rubuta umarni a Hausa ko Turanci") },
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    onClick = { submitMessage(input) }
                ) { Text("Aika") }
                OutlinedButton(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    onClick = {
                        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            beginVoiceInput()
                        } else {
                            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                ) { Text("🎙 Murya") }
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) saveHistory(context, messages)
    }
}

private fun loadHistory(context: Context): List<ChatLine> {
    return try {
        val stored = context.getSharedPreferences("jarvis_chat", Context.MODE_PRIVATE)
            .getString("messages", null) ?: return listOf(
                ChatLine("Sannu! Ni ne G-Creative JARVIS AI. Zan taimaka maka da umarni na waya ba tare da internet ba.", false)
            )
        val array = JSONArray(stored)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            ChatLine(item.optString("text"), item.optBoolean("fromUser"))
        }
    } catch (_: Exception) {
        listOf(ChatLine("Sannu! Ni ne G-Creative JARVIS AI. Me zan taimaka maka?", false))
    }
}

private fun saveHistory(context: Context, messages: List<ChatLine>) {
    try {
        val array = JSONArray()
        messages.takeLast(100).forEach { line ->
            array.put(JSONObject().put("text", line.text).put("fromUser", line.fromUser))
        }
        context.getSharedPreferences("jarvis_chat", Context.MODE_PRIVATE)
            .edit().putString("messages", array.toString()).apply()
    } catch (_: Exception) {
        // Chat remains usable if local history storage is unavailable.
    }
}
