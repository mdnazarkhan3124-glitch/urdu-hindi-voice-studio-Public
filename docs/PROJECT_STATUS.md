# Project status

## Implemented in the current scaffold
- Android application module and manifest
- Urdu/Hindi language selector
- Android TextToSpeech adapter with offline voice preference
- Android SpeechRecognizer adapter with offline preference
- Image picker entry point (OCR not wired yet)
- GitHub Actions debug APK build workflow

## Still required
- Bundled offline speech recognition models for Urdu and Hindi
- Bundled offline text-to-speech voices for Urdu and Hindi
- Integrated OCR engine and Urdu/Devanagari trained data
- Local playback controls including pause and speed adjustment
- Airplane-mode tests on physical devices

The Android framework speech services are device-provided and may use network services. This build is not yet certified or claimed as fully offline.
