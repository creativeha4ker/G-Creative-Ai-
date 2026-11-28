package com.gcreative.jarvis

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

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
                    onCommand = { command -> handleCommand(command) }
                )
            }
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            val result = speaker?.setLanguage(Locale("ha", "NG"))
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED) {
                speaker?.setLanguage(Locale.getDefault())
            }
        }
    }

    private fun say(text: String) {
        if (ttsReady) speaker?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    private fun handleCommand(raw: String): String {
        val q = raw.trim().lowercase(Locale.ROOT)
        return when {
            q.contains("flashlight") || q.contains("tocila") || q.contains("fitila") -> toggleFlashlight()
            q.contains("whatsapp") -> openApp("com.whatsapp", "WhatsApp")
            q.contains("facebook") -> openApp("com.facebook.katana", "Facebook")
            q.contains("youtube") -> openApp("com.google.android.youtube", "YouTube")
            q == "sannu" || q.contains("ina kwana") || q.contains("ina wuni") ->
                "Sannu! Ina nan, a shirye nake in taimaka maka."
            q.contains("waye kai") || q.contains("who are you") ->
                "Ni ne G-Creative JARVIS AI, mataimakinka na waya."
            q.contains("me zaka iya") || q.contains("what can you do") ->
                "Zan iya amsa wasu tambayoyi ba tare da internet ba, kunna tocila, da bude wasu manhajoji."
            q.isBlank() -> "Ka rubuta umarni."
            else -> "Na karɓi sakonka. Wannan sigar farko ce; ba a saka babban AI model a ciki ba tukuna."
        }
    }

    private fun toggleFlashlight(): String {
        return try {
            val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = manager.cameraIdList.firstOrNull {
                manager.getCameraCharacteristics(it)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return "Wayarka ba ta da flashlight da zan iya sarrafawa."
            manager.setTorchMode(cameraId, !flashOn)
            flashOn = !flashOn
            if (flashOn) "Na kunna tocila." else "Na kashe tocila."
        } catch (_: Exception) {
            "Ban iya sarrafa tocila ba. Ka gwada daga Quick Settings."
        }
    }

    private fun openApp(packageName: String, label: String): String {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
            ?: return "Ban ga $label a wayarka ba."
        return try {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
            "Ina buɗe $label."
        } catch (_: Exception) {
            "Ban iya buɗe $label ba."
        }
    }

    override fun onDestroy() {
        speaker?.stop()
        speaker?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun AssistantScreen(onSpeak: (String) -> Unit, onCommand: (String) -> String) {
    var input by remember { mutableStateOf("") }
    val messages = remember {
        mutableStateListOf(ChatLine("Sannu! Ni ne G-Creative JARVIS AI. Zan iya taimaka maka offline da umarni na asali.", false))
    }
    fun submitMessage(question: String) {
        if (question.isNotBlank()) {
            messages.add(ChatLine(question, true))
            val answer = onCommand(question)
            messages.add(ChatLine(answer, false))
            onSpeak(answer)
            input = ""
        }
    }
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                input = spoken
                submitMessage(spoken)
            }
        }
    }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("G-Creative JARVIS AI", style = MaterialTheme.typography.headlineSmall)
            Text("OFFLINE ASSISTANT • VERSION 0.1", style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(12.dp))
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
                    ) { Text(line.text, modifier = Modifier.padding(12.dp)) }
                }
            }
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
                    onClick = { submitMessage(input.trim()) }
                ) { Text("Aika") }
                OutlinedButton(
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ha-NG")
                            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Yi magana da Hausa")
                        }
                        try {
                            voiceLauncher.launch(intent)
                        } catch (_: Exception) {
                            messages.add(ChatLine("Ba a samu speech recognition a wayarka ba. Ka gwada shigar da Hausa offline voice pack ko ka yi amfani da rubutu.", false))
                        }
                    }
                ) { Text("🎙 Murya") }
            }
        }
    }
}
