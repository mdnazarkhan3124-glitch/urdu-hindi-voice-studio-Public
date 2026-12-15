# Project status

## Implemented in the current scaffold
- Android application module and manifest
- Urdu/Hindi language selector
- Android TextToSpeech adapter with offline voice preference
- Offline multilingual Whisper tiny speech recognition via sherpa-onnx (model bundled at build time)
- Offline Urdu/Hindi OCR using Tesseract 5; language data is downloaded during CI build and bundled in the APK
- GitHub Actions debug APK build workflow

## Still required
- Physical-device accuracy and performance testing for offline Urdu/Hindi Whisper recognition
- Bundled offline text-to-speech voices for Urdu and Hindi
- Physical-device OCR accuracy testing for Urdu and Hindi
- Local playback controls including pause and speed adjustment
- Airplane-mode tests on physical devices

The Android framework speech services are device-provided and may use network services. This build is not yet certified or claimed as fully offline.


## Offline OCR note
- Urdu (`urd`) and Hindi (`hin`) Tesseract data files are bundled into the APK by the CI build. No OCR model download is needed at runtime.
- Speech-to-text still uses Android's device speech service and is not yet a guaranteed offline feature.


## Offline speech recognition
- The CI build bundles the multilingual Whisper tiny INT8 model and sherpa-onnx runtime into the APK.
- Speech capture and transcription are intended to run on-device without network access. Real-world Urdu/Hindi accuracy and speed still require testing on the target phone.
