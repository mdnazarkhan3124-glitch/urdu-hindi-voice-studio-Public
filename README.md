# Urdu Hindi Voice Studio

A separate Android project for Urdu/Hindi voice and text tools. This repository is independent of `my-wazaif-android`.

## Current status
This is an initial source scaffold, not a completed offline app or APK.

- Language selection: Urdu / Hindi
- Text-to-speech: Android device TTS adapter (offline availability depends on installed voice data)
- Speech-to-text: Android speech recognition adapter with offline preference (provider may still require network)
- Image OCR: not yet implemented
- Bundled offline speech/OCR models: not yet included

## Important
The app must not be described as fully offline until all required models are bundled and airplane-mode testing confirms operation. No translation feature is planned.

## Build
Open in Android Studio and build the app module. A Gradle wrapper is not included yet.
