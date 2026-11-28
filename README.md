# G-Creative JARVIS AI

Android offline-first Hausa assistant starter for Android 8+.

## Starter features
- Hausa/English text chat with built-in offline command replies
- Text-to-speech using a voice installed on the device
- Flashlight toggle
- Launch WhatsApp, Facebook and YouTube when installed
- No INTERNET permission; messages stay on device

## Important limitation
This starter is **not yet a generative AI model** and does not include offline speech recognition. It is a working foundation with local command handling. A true conversational offline AI requires adding a compatible quantized language model and an on-device inference runtime. Offline Hausa speech recognition also depends on a suitable speech model being available locally.

## Build
1. Open this repository in Android Studio.
2. Let Gradle sync while connected to the internet (to fetch build dependencies).
3. Run the app on an Android device.
4. After installation, the included command replies and app-launch actions work offline. TTS uses installed system voices.

Target phone: itel A665L, Android 13, 4 GB RAM. Model size and speed must be tested on-device before selecting an LLM.

## Privacy
The app declares no INTERNET permission and does not send chat messages anywhere.
