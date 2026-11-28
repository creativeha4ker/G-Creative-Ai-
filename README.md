# G-Creative JARVIS AI

A privacy-first Android assistant with Hausa and English device commands, voice features, saved chat history, and optional fully offline generative AI using a local GGUF model.

## Features

- Hausa/English text chat and built-in local command responses.
- Optional generative AI chat using llama.cpp on the phone (GGUF model imported by the user).
- The LLM runs locally after model import; prompts and answers are not sent to a server.
- Chat history saved on the device (last 100 messages).
- Optional spoken replies using the Android Text-to-Speech engine installed on the phone.
- Optional on-device-only speech input on Android 12+ when the device provides an on-device recognition service and requested language model.
- Flashlight on/off/toggle.
- Open WhatsApp, Facebook and YouTube when installed.
- Open Android Settings, Wi-Fi, Bluetooth and Sound settings.
- Open the device alarm screen.
- Increase/decrease media volume.
- Read battery percentage and charging state.
- Read the current date and time.
- Microphone permission is requested only when the user taps the voice button.
- No INTERNET permission in the app manifest.

## Enable offline generative AI

The APK does not bundle model weights. Import a compatible GGUF model from your phone's file picker:

1. Download a small **Qwen2.5-0.5B-Instruct GGUF Q4** model file from the [Qwen GGUF model page](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF). Choose the Q4_K_M quantization file if available (around 400 MB; exact size varies).
2. Save the .gguf file on your phone.
3. Open G-Creative JARVIS AI and tap **Saka AI Model**.
4. Select the .gguf file. The app copies it into its private storage and loads it.
5. Once loaded, ask open-ended questions. The model then answers offline. The model stays on the phone until you remove it or uninstall the app.

The app currently uses a small context window (1024 tokens) and two CPU threads to reduce memory pressure on entry-level phones. Generation may be slow, and Hausa answer quality depends on the model. The selected llama.cpp runtime currently packages the **arm64-v8a** native library; devices without that ABI cannot load it. If model loading fails, built-in device commands and text history remain available.

**Important:** The model file is separate from the APK. Downloading the model requires internet once, but after it is stored locally, inference works without internet. Do not choose a multi-gigabyte model for a phone with 4 GB RAM.

## Voice and language limitations

Offline speech input uses Android's on-device SpeechRecognizer only. It does not fall back to a network recognizer. Availability depends on the phone's installed speech service and downloaded language packs. Hausa speech recognition may not be offered by the device. If it is unavailable, text chat continues to work offline.

Hausa text-to-speech depends on whether the installed Android TTS engine includes a Hausa voice. If not, the app uses the device's English voice as a fallback.

## Build

1. Open this repository in Android Studio.
2. Use JDK 17 and Android SDK Platform 35.
3. Allow Gradle to download build dependencies while online.
4. Run the app on an Android 8.0+ device (API 26+).

The app itself does not request internet access. An internet connection may still be needed on a development computer to download Gradle and Android build dependencies.

## Build with GitHub Actions

Open the **Actions** tab and run **Build Android APK** manually, or push a commit to the main branch. The workflow uploads the app-debug.apk file as the G-Creative-JARVIS-AI-debug artifact after a successful build.

## Target device

Initial target: itel A665L, Android 13, 4 GB RAM. The app is configured conservatively for a small local model, but actual performance, ABI compatibility, memory use, and Hausa output quality still need to be verified on the physical phone.

## Privacy

- No INTERNET permission is declared.
- Chat messages are stored in app-private SharedPreferences on the phone.
- Imported model files are stored in app-private local storage.
- The app does not upload chats, model files, or audio.
- Voice recognition is attempted only through Android's on-device recognition service.
