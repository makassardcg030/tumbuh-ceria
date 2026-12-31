package com.example.tumbuhceria

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Mendengarkan satu ucapan huruf dalam bahasa Indonesia. */
class Pendengar(private val context: Context) {

    enum class Hasil { BENAR, BELUM, TIDAK_BISA }

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    fun dengar(huruf: Char, selesai: (Hasil) -> Unit) {
        berhenti()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) return selesai(Hasil.TIDAK_BISA)

        val r = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = r
        // Hanya hasil dari sesi yang masih aktif yang diteruskan, dan hanya sekali.
        fun lapor(hasil: Hasil) {
            if (recognizer !== r) return
            berhenti()
            selesai(hasil)
        }
        fun cocok(data: Bundle?) =
            data?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty().any { sama(it, huruf) }

        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) = lapor(if (cocok(results)) Hasil.BENAR else Hasil.BELUM)
            override fun onPartialResults(partialResults: Bundle?) {
                if (cocok(partialResults)) lapor(Hasil.BENAR)
            }
            override fun onError(error: Int) = lapor(
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) Hasil.BELUM
                else Hasil.TIDAK_BISA
            )
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        r.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        )
        // Jaga-jaga bila layanan suara tidak pernah menjawab.
        handler.postDelayed({ lapor(Hasil.BELUM) }, 10_000)
    }

    fun berhenti() {
        handler.removeCallbacksAndMessages(null)
        val r = recognizer ?: return
        recognizer = null
        r.cancel()
        r.destroy()
    }

    /** Pengenal suara sering menulis bunyi huruf dengan beragam ejaan, jadi dibuat longgar. */
    private fun sama(teks: String, huruf: Char): Boolean {
        val boleh = EJAAN.getValue(huruf)
        return teks.lowercase().split(Regex("[^a-z]+")).any { it in boleh }
    }

    private companion object {
        val EJAAN: Map<Char, Set<String>> = listOf(
            "a ah ha", "b be bee beh", "c ce se che", "d de deh", "e eh he", "f ef ep eff",
            "g ge geh", "h ha hah", "i ih hi", "j je jeh", "k ka kah", "l el ell",
            "m em emm", "n en enn", "o oh", "p pe peh", "q ki qi kyu qiu", "r er air",
            "s es ess", "t te teh", "u uh", "v ve vi fe", "w we weh", "x ex eks ek",
            "y ye ya", "z zet set jet"
        ).mapIndexed { i, s -> ('A' + i) to s.split(" ").toSet() }.toMap()
    }
}
