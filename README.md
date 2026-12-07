# TARA Voice Studio

A small Android text-to-speech studio with an on-device Hindi neural voice.

## Current features
- Hindi neural TTS powered by sherpa-onnx and the Piper Hindi `hi_IN-priyamvada-medium-int8` model.
- Download the compressed Hindi model once (about 21.1 MB); after setup, speech generation runs locally without internet.
- English currently uses the Android device's installed TTS voice.
- Text input, speed control, generate and stop.
- No account, API key, Firebase, or analytics integration.

## First launch
1. Open TARA Voice Studio.
2. Connect to the internet once.
3. Tap **Download Hindi Neural Voice** and wait for setup to finish.
4. Enter Hindi text and tap **Generate Voice**.
5. After the model is installed, Hindi speech generation works offline.

The app uses internet access only to download the optional voice model. The model and generated audio are stored in app-private local storage.

## Build
GitHub Actions downloads the official sherpa-onnx Android AAR, verifies its SHA-256 checksum, and builds the debug APK.

## Model and engine
- Engine: [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx)
- Hindi model: [Piper hi_IN-priyamvada-medium](https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models)
- Piper phonemizer: [piper-phonemize](https://github.com/csukuangfj/piper-phonemize)

Model quality and speed vary by device. The neural voice is a pre-trained general voice, not a clone of a specific person.
