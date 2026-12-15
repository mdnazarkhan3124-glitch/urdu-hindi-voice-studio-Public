package com.mhq.urduhindivoicestudio

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.view.Gravity
import android.widget.*
import androidx.core.app.ActivityCompat
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private var recognizer: SpeechRecognizer? = null
    private lateinit var inputText: EditText
    private lateinit var status: TextView
    private var language = "ur"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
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
        page.addView(actionButton("پلے") { speak() })
        page.addView(actionButton("پاز / اسٹاپ") { if (::tts.isInitialized) tts.stop() })

        status = TextView(this).apply {
            text = "تیاری: زبان کی دستیابی فون کے آف لائن ماڈلز پر منحصر ہے۔"
            textSize = 14f
            setPadding(0, 14, 0, 0)
        }
        page.addView(status)
        setContentView(page)
    }

    private fun actionButton(label: String, action: () -> Unit) =
        Button(this).apply { text = label; setOnClickListener { action() } }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val locale = if (language == "ur") Locale("ur", "PK") else Locale("hi", "IN")
            val availability = tts.isLanguageAvailable(locale)
            if (::status.isInitialized) {
                status.text = if (availability >= TextToSpeech.LANG_AVAILABLE)
                    "TTS زبان دستیاب ہے؛ آف لائن ہونے کی تصدیق الگ سے ضروری ہے۔"
                else "اس فون کے TTS انجن میں منتخب زبان دستیاب نہیں۔"
            }
        }
    }

    private fun speak() {
        val value = inputText.text.toString().trim()
        if (value.isEmpty()) { status.text = "پہلے متن لکھیں۔"; return }
        val locale = if (language == "ur") Locale("ur", "PK") else Locale("hi", "IN")
        if (tts.setLanguage(locale) < TextToSpeech.LANG_AVAILABLE) {
            status.text = "منتخب زبان کی آواز اس فون میں دستیاب نہیں۔"
            return
        }
        val offlineVoice: Voice? = tts.voices?.firstOrNull {
            it.locale.language == language && !it.isNetworkConnectionRequired
        }
        if (offlineVoice != null) {
            tts.voice = offlineVoice
            status.text = "آف لائن وائس منتخب ہے۔"
        } else {
            status.text = "آف لائن وائس نہیں ملی؛ موجودہ TTS سروس نیٹ ورک استعمال کر سکتی ہے۔"
        }
        tts.speak(value, TextToSpeech.QUEUE_FLUSH, null, "studio-utterance")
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
