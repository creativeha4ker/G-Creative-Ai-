# G-Creative JARVIS AI

A lightweight, privacy-first Android assistant with Hausa and English command handling. Designed to run locally on Android phones, including entry-level devices.

## Current features

- Hausa/English text chat with local command responses.
- Chat history saved on the device (last 100 messages).
- Optional spoken replies using the Android Text-to-Speech engine installed on the phone.
- Optional **on-device-only** speech input on Android 12+ when the device provides an on-device recognition service and the requested language model.
- Flashlight on/off/toggle.
- Open WhatsApp, Facebook and YouTube when installed.
- Open Android Settings, Wi-Fi, Bluetooth and Sound settings.
- Open the device alarm screen.
- Increase/decrease media volume.
- Read battery percentage and charging state.
- Read the current date and time.
- Microphone permission is requested only when the user taps the voice button.
- No INTERNET permission. Chat history and command processing stay on the device.

## Important AI and language limitations

This release is an **offline command assistant, not a generative large language model (LLM)**. It understands the built-in commands and replies locally; it does not yet generate open-ended answers like ChatGPT.

Offline speech input uses Android's on-device SpeechRecognizer only. It does not fall back to a network recognizer. Availability depends on the phone's installed speech service and downloaded language packs. Hausa speech recognition may not be offered by the device. If it is unavailable, text chat continues to work offline.

Hausa text-to-speech also depends on whether the installed Android TTS engine includes a Hausa voice. If not, the app uses the device's English voice as a fallback.

## Build

1. Open this repository in Android Studio.
2. Use JDK 17 and Android SDK Platform 35.
3. Allow Gradle to download build dependencies while online.
4. Run the app on an Android 8.0+ device (API 26+).

The app itself does not request internet access. An internet connection may still be needed on a development computer to download Gradle and Android build dependencies.

## Build with GitHub Actions

Open the **Actions** tab and run **Build Android APK** manually, or push a commit to the `main` branch. The workflow uploads `app-debug.apk` as the `G-Creative-JARVIS-AI-debug` artifact.

## Target device

Initial target: itel A665L, Android 13, 4 GB RAM. This build avoids bundling a large model so it remains lightweight. A real generative offline LLM would require a separate compatible quantized model and an on-device inference runtime; memory use, speed and Hausa quality must be tested on the phone before choosing one.

## Privacy

- No `INTERNET` permission is declared.
- Chat messages are stored in app-private SharedPreferences on the phone.
- The app does not upload chats or audio.
- Voice recognition is attempted only through Android's on-device recognition service.
