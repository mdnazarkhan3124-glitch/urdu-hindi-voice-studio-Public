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
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaRecorder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.view.Gravity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.*
import com.googlecode.tesseract.android.TessBaseAPI
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.FileOutputStream
import java.io.InputStream
import androidx.core.app.ActivityCompat
import java.io.File
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var tts: TextToSpeech
    private var ttsReady = false
    private var audioRecord: AudioRecord? = null
    private lateinit var speechButton: Button
    @Volatile private var isRecording = false
    private lateinit var inputText: EditText
    private lateinit var status: TextView
    private var language = "ur"
    private var voiceGender = "female"
    private var playbackText = ""
    @Volatile private var playbackCharIndex = 0
    @Volatile private var playbackBaseIndex = 0
    @Volatile private var playbackPaused = false
    private lateinit var maleVoiceButton: Button
    private lateinit var femaleVoiceButton: Button
    @Volatile private var offlineTts: OfflineTts? = null
    @Volatile private var offlineTrack: AudioTrack? = null
    @Volatile private var offlinePaused = false
    @Volatile private var offlineGenerating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        status.text = "آواز کا انجن شروع ہو رہا ہے…"
        tts = TextToSpeech(this, this)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int = 18, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun buildUi() {
        val navy = Color.rgb(17, 55, 96)
        val blue = Color.rgb(30, 105, 190)
        val pale = Color.rgb(241, 247, 253)
        val ink = Color.rgb(31, 48, 68)
        val muted = Color.rgb(104, 121, 140)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(14))
            setBackgroundColor(pale)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(navy, blue)
            ).apply { cornerRadius = dp(24).toFloat() }
            elevation = dp(4).toFloat()
        }
        header.addView(TextView(this).apply {
            text = "URDU HINDI VOICE STUDIO"
            textSize = 12f
            letterSpacing = 0.12f
            setTextColor(0xFFD7E9FF.toInt())
            typeface = Typeface.DEFAULT_BOLD
        })
        header.addView(TextView(this).apply {
            text = "آپ کے الفاظ، آپ کی آواز"
            textSize = 21f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(4))
        })
        header.addView(TextView(this).apply {
            text = "اردو اور ہندی متن کو آواز میں سنیں"
            textSize = 15f
            setTextColor(0xFFEAF3FF.toInt())
        })
        page.addView(header, LinearLayout.LayoutParams(-1, -2))

        page.addView(sectionTitle("زبان منتخب کریں", "اپنی تحریر کی زبان منتخب کریں"), topMargin(6))
        val languageRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = rounded(Color.WHITE, 18, 0xFFDCE7F2.toInt())
        }
        lateinit var hindiButton: Button
        val urduButton = Button(this).apply {
            text = "اردو"
            isAllCaps = false
            textSize = 15f
            setTextColor(Color.WHITE)
            background = rounded(blue, 14)
            setOnClickListener {
                language = "ur"
                status.text = "اردو زبان منتخب ہے۔"
                setLanguageButtonState(this, true, blue)
                setLanguageButtonState(hindiButton, false, blue)
            }
        }
        hindiButton = Button(this).apply {
            text = "हिन्दी"
            isAllCaps = false
            textSize = 15f
            setTextColor(ink)
            background = rounded(Color.TRANSPARENT, 14)
            setOnClickListener {
                language = "hi"
                status.text = "हिन्दी भाषा चुनी गई है।"
                setLanguageButtonState(this, true, blue)
                setLanguageButtonState(urduButton, false, blue)
            }
        }
        languageRow.addView(urduButton, LinearLayout.LayoutParams(0, dp(42), 1f))
        languageRow.addView(hindiButton, LinearLayout.LayoutParams(0, dp(42), 1f))
        page.addView(languageRow)

        page.addView(sectionTitle("آواز کی قسم منتخب کریں", "مردانہ آواز ایپ کے اندر آف لائن ہے؛ زنانہ آواز فون کے TTS سے چلے گی"), topMargin(9))
        val voiceRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = rounded(Color.WHITE, 18, 0xFFDCE7F2.toInt())
        }
        maleVoiceButton = Button(this).apply {
            text = "♂ مردانہ آواز"
            isAllCaps = false
            textSize = 15f
            setOnClickListener { chooseVoiceGender("male") }
        }
        femaleVoiceButton = Button(this).apply {
            text = "♀ زنانہ آواز"
            isAllCaps = false
            textSize = 15f
            setOnClickListener { chooseVoiceGender("female") }
        }
        voiceRow.addView(maleVoiceButton, LinearLayout.LayoutParams(0, dp(42), 1f))
        voiceRow.addView(femaleVoiceButton, LinearLayout.LayoutParams(0, dp(42), 1f))
        page.addView(voiceRow)
        updateVoiceButtons(blue)

        page.addView(sectionTitle("اپنا متن لکھیں", "یہاں اپنا اردو یا ہندی پیغام درج کریں"), topMargin(11))
        val editorCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(Color.WHITE, 20, 0xFFDCE7F2.toInt())
        }
        inputText = EditText(this).apply {
            minLines = 3
            gravity = Gravity.TOP or Gravity.RIGHT
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            hint = "مثلاً: السلام علیکم، آپ کیسے ہیں؟"
            textSize = 17f
            setTextColor(ink)
            setHintTextColor(0xFF9AAABD.toInt())
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = null
        }
        editorCard.addView(inputText, LinearLayout.LayoutParams(-1, -2))
        editorCard.addView(secondaryButton("✕  تمام عبارت مٹائیں") {
            inputText.text.clear()
            status.text = "تحریری خانہ صاف کر دیا گیا۔"
        }, topMargin(8))
        editorCard.addView(TextView(this).apply {
            text = "آواز بنانے سے پہلے اپنا متن اچھی طرح دیکھ لیں۔"
            textSize = 12f
            setTextColor(muted)
            setPadding(dp(8), dp(8), dp(8), 0)
        })
        page.addView(editorCard)

        page.addView(sectionTitle("آواز کے اختیارات", "سنیں یا آڈیو فائل بنائیں"), topMargin(11))
        page.addView(primaryButton("▶   متن کو آواز میں سنیں", blue) { speak() }, topMargin(8))
        page.addView(primaryButton("♫   آڈیو فائل محفوظ کریں  (WAV)", navy) { saveAudio() }, topMargin(6))

        val playbackRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        playbackRow.addView(secondaryButton("Ⅱ  روکیں") { pauseSpeech() }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(5) })
        playbackRow.addView(secondaryButton("▶  دوبارہ چلائیں") { resumeSpeech() }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(5); marginEnd = dp(5) })
        playbackRow.addView(secondaryButton("■  اسٹاپ") { stopSpeech() }, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginStart = dp(5) })
        page.addView(playbackRow, topMargin(6))

        speechButton = primaryButton("🎙  بول کر لکھیں", blue) { startSpeechRecognition() }
        page.addView(speechButton, topMargin(6))
        page.addView(secondaryButton("▧  تصویر منتخب کریں") {
            val picker = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
            startActivityForResult(Intent.createChooser(picker, "تصویر منتخب کریں"), 41)
        }, topMargin(6))

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(0xFFE8F1FA.toInt(), 16)
        }
        statusCard.addView(TextView(this).apply {
            text = "حالت"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(blue)
        })
        status = TextView(this).apply {
            text = "آواز کا انجن شروع ہو رہا ہے…"
            textSize = 14f
            setTextColor(ink)
            setPadding(0, dp(5), 0, 0)
        }
        statusCard.addView(status)
        page.addView(statusCard, topMargin(9))

        page.addView(TextView(this).apply {
            text = "نوٹ: دستیاب آوازیں آپ کے فون کے Text-to-Speech انجن پر منحصر ہیں۔"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(muted)
            setPadding(dp(8), dp(16), dp(8), 0)
        })

        setContentView(ScrollView(this).apply {
            clipToPadding = false
            setPadding(0, 0, 0, dp(8))
            addView(page)
        })
    }

    private fun setLanguageButtonState(button: Button, selected: Boolean, blue: Int) {
        button.setTextColor(if (selected) Color.WHITE else Color.rgb(31, 48, 68))
        button.background = rounded(if (selected) blue else Color.TRANSPARENT, 14)
    }

    private fun topMargin(top: Int): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }

    private fun sectionTitle(title: String, subtitle: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 16f
                setTextColor(Color.rgb(25, 49, 75))
                typeface = Typeface.DEFAULT_BOLD
            })
            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                setTextColor(Color.rgb(104, 121, 140))
                setPadding(0, dp(3), 0, dp(9))
            })
        }
    }

    private fun primaryButton(label: String, color: Int, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = rounded(color, 16)
            elevation = dp(2).toFloat()
            setOnClickListener { action() }
        }

    private fun secondaryButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.rgb(30, 77, 126))
            background = rounded(Color.WHITE, 15, 0xFFD6E3F0.toInt())
            setOnClickListener { action() }
        }

    private fun selectedLocale(): Locale =
        if (language == "ur") Locale("ur", "PK") else Locale("hi", "IN")

    private fun updateVoiceButtons(blue: Int = Color.rgb(30, 105, 190)) {
        if (!::maleVoiceButton.isInitialized || !::femaleVoiceButton.isInitialized) return
        setLanguageButtonState(maleVoiceButton, voiceGender == "male", blue)
        setLanguageButtonState(femaleVoiceButton, voiceGender == "female", blue)
    }

    private fun findVoiceForGender(voices: List<Voice>, gender: String): Voice? {
        val markers = if (gender == "male")
            listOf("male", "man", "masculine", "m1", "pratham", "fasih")
        else
            listOf("female", "woman", "feminine", "f1", "priyamvada", "kalpana")
        return voices.firstOrNull { voice ->
            val n = voice.name.lowercase(Locale.ROOT)
            markers.any { marker -> n.contains(marker) }
        }
    }

    private fun chooseVoiceGender(gender: String) {
        voiceGender = gender
        updateVoiceButtons()
        if (gender == "male") {
            status.text = if (language == "ur") "اردو مردانہ آف لائن آواز منتخب ہے۔" else "हिंदी पुरुष ऑफलाइन आवाज़ चुनी गई है।"
            return
        }
        if (!ttsReady) {
            status.text = "آواز کا انجن ابھی تیار نہیں ہوا۔"
            return
        }
        if (tts.setLanguage(selectedLocale()) < TextToSpeech.LANG_AVAILABLE) {
            status.text = "منتخب زبان کی وائس اس فون میں موجود نہیں۔"
            return
        }
        val available = tts.voices.orEmpty().filter {
            it.locale.language == language && !it.isNetworkConnectionRequired
        }
        val match = findVoiceForGender(available, gender)
        if (match == null) {
            val names = available.joinToString { it.name }.ifBlank { "کوئی آف لائن وائس نہیں" }
            status.text = if (gender == "male")
                "مردانہ آواز دستیاب نہیں۔ ایپ زنانہ آواز کو مردانہ ظاہر نہیں کرے گی۔ دستیاب وائسز: $names"
            else
                "زنانہ آواز دستیاب نہیں۔ دستیاب وائسز: $names"
            return
        }
        tts.voice = match
        status.text = if (gender == "male") "مردانہ آواز منتخب ہے: ${match.name}" else "زنانہ آواز منتخب ہے: ${match.name}"
    }

    private fun prepareVoice(): Boolean {
        if (voiceGender == "male") return true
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
        val offlineVoices = tts.voices.orEmpty().filter {
            it.locale.language == language && !it.isNetworkConnectionRequired
        }
        val selectedVoice = findVoiceForGender(offlineVoices, voiceGender)
        if (selectedVoice == null) {
            val names = offlineVoices.joinToString { it.name }.ifBlank { "کوئی آف لائن وائس نہیں" }
            status.text = if (voiceGender == "male")
                "اس زبان کی مردانہ آف لائن آواز دستیاب نہیں۔ دستیاب وائسز: $names"
            else
                "اس زبان کی زنانہ آف لائن آواز دستیاب نہیں۔ دستیاب وائسز: $names"
            return false
        }
        tts.voice = selectedVoice
        status.text = if (voiceGender == "male") "مردانہ آواز منتخب ہے: ${selectedVoice.name}" else "زنانہ آواز منتخب ہے: ${selectedVoice.name}"
        return true
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            ttsReady = true
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    runOnUiThread { status.text = "آواز تیار ہو رہی ہے…" }
                }
                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    if (utteranceId == "studio-play") playbackCharIndex = playbackBaseIndex + start
                }
                override fun onDone(utteranceId: String?) {
                    runOnUiThread {
                        if (utteranceId == "studio-save") saveGeneratedAudio()
                        else {
                            playbackPaused = false
                            playbackCharIndex = 0
                            playbackText = ""
                            status.text = "آواز مکمل ہو گئی۔"
                        }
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
        if (voiceGender == "male") { speakOfflineMale(value); return }
        if (!prepareVoice()) return
        playbackText = value
        playbackCharIndex = 0
        playbackPaused = false
        speakFromCurrentPosition()
    }

    private fun speakFromCurrentPosition() {
        if (playbackText.isBlank()) {
            playbackText = inputText.text.toString().trim()
            playbackCharIndex = 0
        }
        if (playbackText.isBlank()) { status.text = "پہلے متن لکھیں۔"; return }
        if (!prepareVoice()) return
        val start = playbackCharIndex.coerceIn(0, playbackText.length)
        val remaining = playbackText.substring(start)
        playbackBaseIndex = start
        if (remaining.isBlank()) {
            playbackText = ""
            playbackCharIndex = 0
            status.text = "آواز مکمل ہو گئی۔"
            return
        }
        playbackPaused = false
        val result = tts.speak(remaining, TextToSpeech.QUEUE_FLUSH, null, "studio-play")
        if (result == TextToSpeech.ERROR) status.text = "آواز چلانے میں خرابی؛ فون کا TTS انجن چیک کریں۔"
    }

    private fun pauseSpeech() {
        if (voiceGender == "male") {
            offlineTrack?.pause()
            offlinePaused = true
            status.text = "مردانہ آواز روک دی گئی ہے۔ دوبارہ چلانے کے لیے Play دبائیں۔"
            return
        }
        if (!ttsReady || playbackText.isBlank()) return
        playbackPaused = true
        tts.stop()
        status.text = "آواز روک دی گئی ہے۔ دوبارہ چلانے کے لیے Play دبائیں۔"
    }

    private fun resumeSpeech() {
        if (voiceGender == "male") {
            val track = offlineTrack
            if (offlinePaused && track != null) { track.play(); offlinePaused = false; status.text = "مردانہ آواز دوبارہ چل رہی ہے۔" }
            else speak()
            return
        }
        if (playbackPaused && playbackText.isNotBlank()) speakFromCurrentPosition()
        else speak()
    }

    private fun stopSpeech() {
        offlineTrack?.let { try { it.pause(); it.flush(); it.stop(); it.release() } catch (_: Exception) {} }
        offlineTrack = null
        offlinePaused = false
        if (ttsReady) tts.stop()
        playbackPaused = false
        playbackText = ""
        playbackCharIndex = 0
        status.text = "آواز مکمل طور پر بند کر دی گئی۔"
    }

    private fun saveAudio() {
        val value = inputText.text.toString().trim()
        if (value.isEmpty()) { status.text = "پہلے متن لکھیں، پھر آڈیو محفوظ کریں۔"; return }
        if (voiceGender == "male") { saveOfflineMaleAudio(value); return }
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

    private fun copyAssetFolder(assetPath: String, target: File) {
        val children = assets.list(assetPath) ?: emptyArray()
        if (children.isEmpty()) {
            target.parentFile?.mkdirs()
            assets.open(assetPath).use { input -> target.outputStream().use { output -> input.copyTo(output) } }
        } else {
            if (!target.exists()) target.mkdirs()
            for (child in children) copyAssetFolder("$assetPath/$child", File(target, child))
        }
    }

    private fun createMaleOfflineTts(): OfflineTts {
        val langFolder = if (language == "ur") "vits-piper-ur_PK-fasih-medium" else "vits-piper-hi_IN-rohan-medium"
        val modelFile = if (language == "ur") "ur_PK-fasih-medium.onnx" else "hi_IN-rohan-medium.onnx"
        val root = File(filesDir, "piper/$langFolder")
        if (!File(root, modelFile).exists()) copyAssetFolder("piper/$langFolder", root)
        val model = OfflineTtsVitsModelConfig(
            model = File(root, modelFile).absolutePath,
            tokens = File(root, "tokens.txt").absolutePath,
            dataDir = File(root, "espeak-ng-data").absolutePath
        )
        return OfflineTts(config = OfflineTtsConfig(
            model = OfflineTtsModelConfig(vits = model, numThreads = 2, debug = false, provider = "cpu")
        ))
    }

    private fun speakOfflineMale(value: String) {
        if (offlineGenerating) { status.text = "مردانہ آواز تیار ہو رہی ہے، ذرا انتظار کریں۔"; return }
        offlineGenerating = true
        offlineTrack?.let { try { it.release() } catch (_: Exception) {} }
        offlineTrack = null
        status.text = if (language == "ur") "اردو مردانہ آواز تیار ہو رہی ہے…" else "हिंदी पुरुष आवाज़ तैयार हो रही है…"
        Thread {
            try {
                val engine = offlineTts ?: createMaleOfflineTts().also { offlineTts = it }
                val audio = engine.generate(value, sid = 0, speed = 1.0f)
                runOnUiThread {
                    try {
                        val track = AudioTrack.Builder()
                            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                            .setAudioFormat(android.media.AudioFormat.Builder().setEncoding(android.media.AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(audio.sampleRate).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build())
                            .setTransferMode(AudioTrack.MODE_STREAM)
                            .setBufferSizeInBytes(maxOf(audio.samples.size * 4, AudioTrack.getMinBufferSize(audio.sampleRate, AudioFormat.CHANNEL_OUT_MONO, android.media.AudioFormat.ENCODING_PCM_FLOAT)))
                            .build()
                        offlineTrack = track
                        track.play()
                        track.write(audio.samples, 0, audio.samples.size, AudioTrack.WRITE_BLOCKING)
                        track.setNotificationMarkerPosition(audio.samples.size)
                        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                            override fun onMarkerReached(t: AudioTrack) {
                                status.text = "مردانہ آواز مکمل ہو گئی۔"
                                try { t.release() } catch (_: Exception) {}
                                if (offlineTrack === t) offlineTrack = null
                            }
                            override fun onPeriodicNotification(t: AudioTrack) {}
                        })
                        status.text = if (language == "ur") "اردو مردانہ آواز چل رہی ہے۔" else "हिंदी पुरुष आवाज़ चल रही है।"
                    } catch (e: Exception) {
                        status.text = "مردانہ آواز چلانے میں خرابی: ${e.localizedMessage ?: "نامعلوم خرابی"}"
                    } finally { offlineGenerating = false }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "آف لائن مردانہ آواز تیار نہیں ہوئی: ${e.localizedMessage ?: "ماڈل کی خرابی"}"; offlineGenerating = false }
            }
        }.start()
    }

    private fun saveOfflineMaleAudio(value: String) {
        if (offlineGenerating) { status.text = "مردانہ آواز تیار ہو رہی ہے، ذرا انتظار کریں۔"; return }
        offlineGenerating = true
        status.text = "مردانہ آڈیو فائل بن رہی ہے…"
        Thread {
            try {
                val engine = offlineTts ?: createMaleOfflineTts().also { offlineTts = it }
                val audio = engine.generate(value, sid = 0, speed = 1.0f)
                val temp = File(cacheDir, "studio-male-${System.currentTimeMillis()}.wav")
                if (!audio.save(temp.absolutePath)) throw IllegalStateException("WAV فائل محفوظ نہیں ہوئی")
                tempFileForSave = temp
                runOnUiThread { offlineGenerating = false; saveGeneratedAudio() }
            } catch (e: Exception) {
                runOnUiThread { offlineGenerating = false; status.text = "مردانہ آڈیو محفوظ نہیں ہوئی: ${e.localizedMessage ?: "نامعلوم خرابی"}" }
            }
        }.start()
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
        if (isRecording) {
            isRecording = false
            try { audioRecord?.stop() } catch (_: Exception) {}
            speechButton.text = "🎙  بول کر لکھیں"
            status.text = "ریکارڈنگ بند ہو رہی ہے، آخری الفاظ مکمل کیے جا رہے ہیں…"
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 7)
            status.text = "بول کر لکھنے کے لیے مائیکروفون کی اجازت دیں، پھر دوبارہ بٹن دبائیں۔"
            return
        }
        isRecording = true
        inputText.setText("")
        speechButton.text = "■  ریکارڈنگ مکمل کریں"
        status.text = "آف لائن آواز کا ماڈل تیار ہو رہا ہے…"
        Thread {
            var localRecorder: AudioRecord? = null
            var localRecognizer: OfflineRecognizer? = null
            var partialThread: Thread? = null
            val recorded = java.util.Collections.synchronizedList(ArrayList<Float>())
            try {
                val modelDir = "whisper"
                val modelConfig = OfflineModelConfig(
                    whisper = OfflineWhisperModelConfig(
                        encoder = "$modelDir/tiny-encoder.int8.onnx",
                        decoder = "$modelDir/tiny-decoder.int8.onnx",
                        language = if (language == "ur") "ur" else "hi",
                        task = "transcribe"
                    ),
                    tokens = "$modelDir/tiny-tokens.txt",
                    modelType = "whisper"
                )
                localRecognizer = OfflineRecognizer(
                    assetManager = assets,
                    config = OfflineRecognizerConfig(
                        featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
                        modelConfig = modelConfig,
                        decodingMethod = "greedy_search"
                    )
                )
                if (!isRecording) {
                    runOnUiThread {
                        speechButton.text = "🎙  بول کر لکھیں"
                        status.text = "ریکارڈنگ منسوخ کر دی گئی۔"
                    }
                    return@Thread
                }
                val sampleRate = 16000
                val minBuffer = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                if (minBuffer <= 0) throw IllegalStateException("مائیکروفون شروع نہیں ہو سکا")
                localRecorder = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuffer * 4)
                audioRecord = localRecorder
                if (localRecorder.state != AudioRecord.STATE_INITIALIZED) throw IllegalStateException("مائیکروفون دستیاب نہیں")
                localRecorder.startRecording()
                runOnUiThread { status.text = "اب بولیں؛ آپ کے الفاظ بولتے وقت ہی لکھائی میں ظاہر ہوں گے۔" }

                // Whisper is an offline, non-streaming model. Re-decode the growing recording
                // periodically to show live partial text while the microphone keeps recording.
                partialThread = Thread {
                    var lastDecodedSamples = 0
                    while (isRecording) {
                        try { Thread.sleep(2500) } catch (_: InterruptedException) { break }
                        if (!isRecording) break
                        val snapshot = synchronized(recorded) { recorded.toFloatArray() }
                        if (snapshot.size < sampleRate * 2 || snapshot.size - lastDecodedSamples < sampleRate) continue
                        lastDecodedSamples = snapshot.size
                        try {
                            val recognizer = localRecognizer ?: break
                            val stream = recognizer.createStream()
                            stream.acceptWaveform(snapshot, sampleRate = sampleRate)
                            recognizer.decode(stream)
                            val partial = recognizer.getResult(stream).text.trim()
                            stream.release()
                            if (partial.isNotBlank()) runOnUiThread {
                                if (isRecording) {
                                    inputText.setText(partial)
                                    inputText.setSelection(inputText.text.length)
                                    status.text = "آواز سنی جا رہی ہے؛ تحریر ساتھ ساتھ آ رہی ہے…"
                                }
                            }
                        } catch (_: Exception) { }
                    }
                }.apply { start() }

                val buffer = ShortArray(2048)
                while (isRecording) {
                    val count = localRecorder.read(buffer, 0, buffer.size)
                    if (count > 0) synchronized(recorded) {
                        for (i in 0 until count) recorded.add(buffer[i] / 32768.0f)
                    }
                }
                try { localRecorder.stop() } catch (_: Exception) {}
                try { partialThread?.join() } catch (_: InterruptedException) {}
                localRecorder.release()
                audioRecord = null
                val finalSamples = synchronized(recorded) { recorded.toFloatArray() }
                if (finalSamples.isEmpty()) throw IllegalStateException("آواز ریکارڈ نہیں ہوئی؛ دوبارہ کوشش کریں۔")
                runOnUiThread { status.text = "آخری الفاظ کی شناخت مکمل ہو رہی ہے…"}
                val stream = localRecognizer.createStream()
                stream.acceptWaveform(finalSamples, sampleRate = sampleRate)
                localRecognizer.decode(stream)
                val resultText = localRecognizer.getResult(stream).text.trim()
                stream.release()
                runOnUiThread {
                    if (resultText.isNotBlank()) {
                        inputText.setText(resultText)
                        inputText.setSelection(inputText.text.length)
                        status.text = "آف لائن آواز سے متن مکمل ہو گیا۔"
                    } else status.text = "آواز سے متن نہیں بن سکا۔ واضح آواز کے ساتھ دوبارہ کوشش کریں۔"
                    speechButton.text = "🎙  بول کر لکھیں"
                }
            } catch (error: Exception) {
                runOnUiThread { status.text = "آف لائن آواز کی شناخت شروع نہیں ہو سکی: " + (error.localizedMessage ?: "خرابی"); speechButton.text = "🎙  بول کر لکھیں" }
            } finally {
                try { localRecorder?.release() } catch (_: Exception) {}
                audioRecord = null
                localRecognizer?.release()
                isRecording = false
                runOnUiThread { speechButton.text = "🎙  بول کر لکھیں" }
            }
        }.start()
    }
    private fun copyTessAssetsIfNeeded(): File {
        val tessDir = File(filesDir, "tessdata")
        if (!tessDir.exists()) tessDir.mkdirs()
        listOf("urd", "hin").forEach { code ->
            val target = File(tessDir, "$code.traineddata")
            if (!target.exists() || target.length() == 0L) {
                assets.open("tessdata/$code.traineddata").use { input ->
                    FileOutputStream(target).use { output -> input.copyTo(output) }
                }
            }
        }
        return filesDir
    }
    @Deprecated("Deprecated in Android, retained for compatibility with the image picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 41 || resultCode != RESULT_OK || data?.data == null) return
        val imageUri = data.data!!
        status.text = "تصویر سے متن نکالا جا رہا ہے…"
        Thread {
            var api: TessBaseAPI? = null
            try {
                val bitmap = contentResolver.openInputStream(imageUri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                } ?: throw IllegalStateException("تصویر نہیں کھل سکی")
                val dataPath = copyTessAssetsIfNeeded().absolutePath
                api = TessBaseAPI()
                val code = if (language == "ur") "urd" else "hin"
                if (!api.init(dataPath, code, TessBaseAPI.OEM_LSTM_ONLY)) {
                    throw IllegalStateException("منتخب زبان کا OCR ماڈل شروع نہیں ہو سکا")
                }
                api.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
                api.setVariable("preserve_interword_spaces", "1")
                // Enlarge small phone photos before OCR; keep aspect ratio and limit memory use.
                val scale = minOf(2.0f, 3200f / maxOf(bitmap.width, bitmap.height))
                val ocrBitmap = if (scale > 1.05f)
                    Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
                else bitmap
                api.setImage(ocrBitmap)
                val extracted = api.getUTF8Text()?.trim().orEmpty()
                api.recycle()
                if (ocrBitmap !== bitmap) ocrBitmap.recycle()
                bitmap.recycle()
                runOnUiThread {
                    if (extracted.isNotBlank()) {
                        inputText.setText(extracted)
                        status.text = if (language == "ur")
                            "تصویر سے اردو متن نکال کر تحریری خانے میں ڈال دیا گیا۔"
                        else "تصویر سے ہندی متن نکال کر تحریری خانے میں ڈال دیا گیا۔"
                    } else {
                        status.text = "تصویر میں متن نہیں ملا۔ صاف، روشن اور سیدھی تصویر منتخب کریں۔"
                    }
                }
            } catch (error: Exception) {
                api?.recycle()
                runOnUiThread {
                    status.text = "تصویر سے متن نہیں نکل سکا: ${error.localizedMessage ?: "OCR خرابی"}"
                }
            }
        }.start()
    }

    override fun onDestroy() {
        isRecording = false
        try { audioRecord?.stop() } catch (_: Exception) {}
        try { audioRecord?.release() } catch (_: Exception) {}
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        super.onDestroy()
    }
}
