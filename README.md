# TARA Voice Studio

A separate Android app project for experimenting with a personal Hindi/English voice studio.

## Current prototype

- Dark navy and cyan interface
- Text entry, language selection, speaking speed, play and stop controls
- Uses Android's installed TextToSpeech engine
- No API key, Firebase SDK, account sign-in, or app network permission
- Package: `com.tara.voicestudio`
- Minimum Android version: Android 6.0 (API 23)

## Offline speech note

Speech availability and offline operation depend on the TTS engine and voice data installed on the device. Download the Hindi and English voice data from Android Text-to-speech settings for offline use where the selected engine supports it.

This prototype does **not** yet contain a custom TARA neural voice model. A dedicated offline voice model and its Android runtime must be integrated and tested in a later step; voice quality and model size must not be assumed before that verification.

## Build

GitHub Actions builds a debug APK on pushes to `main` and when manually started from the Actions tab. Download the `TARA-Voice-Studio-debug-apk` artifact from a successful run.
