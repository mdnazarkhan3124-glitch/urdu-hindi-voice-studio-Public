# Project status

## Implemented in the current scaffold
- Android application module and manifest
- Urdu/Hindi language selector
- Android TextToSpeech adapter with offline voice preference
- Android SpeechRecognizer adapter with offline preference
- Offline Urdu/Hindi OCR using Tesseract 5; language data is downloaded during CI build and bundled in the APK
- GitHub Actions debug APK build workflow

## Still required
- Bundled offline speech recognition models for Urdu and Hindi
- Bundled offline text-to-speech voices for Urdu and Hindi
- Physical-device OCR accuracy testing for Urdu and Hindi
- Local playback controls including pause and speed adjustment
- Airplane-mode tests on physical devices

The Android framework speech services are device-provided and may use network services. This build is not yet certified or claimed as fully offline.


## Offline OCR note
- Urdu (`urd`) and Hindi (`hin`) Tesseract data files are bundled into the APK by the CI build. No OCR model download is needed at runtime.
- Speech-to-text still uses Android's device speech service and is not yet a guaranteed offline feature.
