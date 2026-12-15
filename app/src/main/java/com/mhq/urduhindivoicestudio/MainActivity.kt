package com.mhq.urduhindivoicestudio

import android.Manifest
import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.view.Gravity
import android.widget.*
import androidx.core.app.ActivityCompat
import java.io.File
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null
    private lateinit var inputText: EditText
    private lateinit var status: TextView
    private var language = "ur"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        status.text = "آواز کا انجن شروع ہو رہا ہے…"
        tts = TextToSpeech(this, this)
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFFF3F7FC.toInt())
        }
        page.addView(TextView(this).apply {
            text = "Urdu Hindi Voice Studio"
            textSize = 24f
            setTextColor(0xFF123B68.toInt())
            gravity = Gravity.CENTER
        })
        page.addView(TextView(this).apply {
            text = "اردو اور हिन्दी — آواز اور متن"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 18)
        })

        val languageRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        languageRow.addView(Button(this).apply {
            text = "اردو"
            setOnClickListener { language = "ur"; status.text = "زبان: اردو" }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        languageRow.addView(Button(this).apply {
            text = "हिन्दी"
            setOnClickListener { language = "hi"; status.text = "भाषा: हिन्दी" }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(languageRow)

        inputText = EditText(this).apply {
            minLines = 5
            gravity = Gravity.TOP
            hint = "یہاں اردو یا ہندی متن لکھیں…"
            textSize = 19f
        }
        page.addView(inputText, LinearLayout.LayoutParams(-1, 0, 1f))
        page.addView(actionButton("متن کو آواز میں سنیں") { speak() })
        page.addView(actionButton("آواز کو تحریر میں بدلیں") { startSpeechRecognition() })
        page.addView(actionButton("تصویر منتخب کریں") {
            status.text = "تصویر کا OCR ماڈیول ابھی شامل ہونا باقی ہے۔"
            startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, 41)
        })
        page.addView(actionButton("آواز MP3 / آڈیو فائل میں محفوظ کریں") { saveAudio() })
        page.addView(actionButton("اسٹاپ") { if (ttsReady) tts.stop() })

        status = TextView(this).apply {
            text = "آواز کا انجن شروع ہو رہا ہے…"
            textSize = 14f
            setPadding(0, 14, 0, 0)
        }
        page.addView(status)
        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun actionButton(label: String, action: () -> Unit) =
        Button(this).apply { text = label; setOnClickListener { action() } }

    private fun selectedLocale(): Locale =
        if (language == "ur") Locale("ur", "PK") else Locale("hi", "IN")

    private fun prepareVoice(): Boolean {
        if (!ttsReady) {
            status.text = "آواز کا انجن ابھی تیار نہیں؛ چند لمحے بعد دوبارہ کوشش کریں۔"
            return false
        }
        val locale = selectedLocale()
        val availability = tts.isLanguageAvailable(locale)
        if (availability < TextToSpeech.LANG_AVAILABLE) {
            status.text = if (language == "ur")
                "اس فون کے TTS انجن میں اردو آواز موجود نہیں۔ فون کی Text-to-Speech settings میں اردو وائس انسٹال کریں۔"
            else
                "اس فون کے TTS انجن میں ہندی آواز موجود نہیں۔ فون کی Text-to-Speech settings میں ہندی وائس انسٹال کریں۔"
            return false
        }
        val languageResult = tts.setLanguage(locale)
        if (languageResult < TextToSpeech.LANG_AVAILABLE) {
            status.text = "منتخب زبان کی آواز شروع نہیں ہو سکی۔ TTS انجن یا زبان کا وائس ڈیٹا چیک کریں۔"
            return false
        }
        val offlineVoice: Voice? = tts.voices?.firstOrNull {
            it.locale.language == language && !it.isNetworkConnectionRequired
        }
        if (offlineVoice != null) {
            tts.voice = offlineVoice
            status.text = "فون کی دستیاب آف لائن آواز منتخب کر لی گئی ہے۔"
        } else {
            status.text = "آف لائن آواز نہیں ملی؛ فون کا موجودہ TTS انجن نیٹ ورک مانگ سکتا ہے۔"
        }
        return true
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    runOnUiThread { status.text = "آواز تیار ہو رہی ہے…" }
                }
                override fun onDone(utteranceId: String?) {
                    runOnUiThread {
                        if (utteranceId == "studio-save") saveGeneratedAudio()
                        else status.text = "آواز مکمل ہو گئی۔"
                    }
                }
                override fun onError(utteranceId: String?) {
                    runOnUiThread { status.text = "آواز بنانے میں خرابی آئی۔ فون کے TTS انجن میں اس زبان کی وائس چیک کریں۔" }
                }
            })
            status.text = "آواز کا انجن تیار ہے۔ متن لکھ کر آواز سنیں یا آڈیو محفوظ کریں۔"
        } else {
            ttsReady = false
            status.text = "فون کا Text-to-Speech انجن شروع نہیں ہو سکا۔"
        }
    }

    private fun speak() {
        val value = inputText.text.toString().trim()
        if (value.isEmpty()) { status.text = "پہلے متن لکھیں۔"; return }
        if (!prepareVoice()) return
        val result = tts.speak(value, TextToSpeech.QUEUE_FLUSH, null, "studio-play")
        if (result == TextToSpeech.ERROR) status.text = "آواز چلانے میں خرابی؛ فون کا TTS انجن چیک کریں۔"
    }

    private fun saveAudio() {
        val value = inputText.text.toString().trim()
        if (value.isEmpty()) { status.text = "پہلے متن لکھیں، پھر آڈیو محفوظ کریں۔"; return }
        if (!prepareVoice()) return
        val temp = File(cacheDir, "studio-audio-${System.currentTimeMillis()}.wav")
        tempFileForSave = temp
        status.text = "آڈیو فائل بن رہی ہے…"
        val result = tts.synthesizeToFile(value, Bundle(), temp, "studio-save")
        if (result == TextToSpeech.ERROR) {
            tempFileForSave = null
            status.text = "آڈیو فائل نہیں بن سکی؛ TTS انجن نے درخواست قبول نہیں کی۔"
        }
    }

    private var tempFileForSave: File? = null

    private fun saveGeneratedAudio() {
        val temp = tempFileForSave
        if (temp == null || !temp.exists() || temp.length() == 0L) {
            status.text = "آڈیو فائل خالی بنی؛ اس زبان کی وائس دستیاب نہیں ہو سکتی۔"
            return
        }
        try {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "UrduHindiVoice-${System.currentTimeMillis()}.wav")
                put(MediaStore.MediaColumns.MIME_TYPE, "audio/wav")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Music/UrduHindiVoiceStudio")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }
            val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

            val uri = contentResolver.insert(collection, values)
                ?: throw IllegalStateException("فائل محفوظ کرنے کی جگہ نہیں ملی")
            contentResolver.openOutputStream(uri)?.use { output ->
                temp.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IllegalStateException("فائل لکھنے کا راستہ نہیں ملا")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                contentResolver.update(uri, done, null, null)
            }
            temp.delete()
            tempFileForSave = null
            status.text = "آڈیو محفوظ ہو گئی۔ فون کے Music فولڈر میں UrduHindiVoiceStudio دیکھیں۔"
        } catch (e: Exception) {
            status.text = "آڈیو محفوظ نہیں ہو سکی: ${e.localizedMessage ?: "نامعلوم خرابی"}"
        }
    }

    private fun startSpeechRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "اس فون پر Speech Recognition سروس دستیاب نہیں۔"
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 7)
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = "اب بولیں…" }
            override fun onResults(results: Bundle?) {
                val recognized = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (recognized != null) inputText.setText(recognized)
                status.text = "شناخت مکمل؛ آف لائن کام کرنا منتخب provider پر منحصر ہے۔"
            }
            override fun onError(error: Int) { status.text = "آواز شناخت نہیں ہو سکی (خرابی: $error)" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (language == "ur") "ur-PK" else "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer?.startListening(intent)
    }

    override fun onDestroy() {
        recognizer?.destroy()
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        super.onDestroy()
    }
}
