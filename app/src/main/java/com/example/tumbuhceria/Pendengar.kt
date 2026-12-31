package com.example.tumbuhceria

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** Mendengarkan ucapan huruf beserta kata contohnya ("A, Apel") dalam bahasa Indonesia. */
class Pendengar(private val context: Context) {

    enum class Hasil { BENAR, BELUM, TIDAK_BISA }

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var sesi = 0

    /**
     * [siap] dipanggil saat mikrofon benar-benar terbuka. [selesai] membawa keterangan:
     * teks yang terdengar, atau penyebab gagal.
     */
    fun dengar(huruf: Char, kata: String, siap: () -> Unit, selesai: (Hasil, String) -> Unit) {
        berhenti()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            return selesai(Hasil.TIDAK_BISA, "Layanan suara Google tidak ditemukan")
        }
        mulai(++sesi, huruf, kata, ulang = 1, siap, selesai)
    }

    private fun mulai(
        id: Int, huruf: Char, kata: String, ulang: Int,
        siap: () -> Unit, selesai: (Hasil, String) -> Unit
    ) {
        // Satu pengenal dipakai terus; membuat-hapus berulang sering berakhir "sibuk" di sebagian HP.
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { recognizer = it }
        var terbuka = false
        var sudah = false

        fun lapor(hasil: Hasil, ket: String) {
            if (sudah || id != sesi) return
            sudah = true
            sesi++
            handler.removeCallbacksAndMessages(null)
            r.cancel()
            selesai(hasil, ket)
        }
        fun teks(data: Bundle?) =
            data?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
        fun cocok(daftar: List<String>) = daftar.any { sama(it, huruf, kata) }

        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (id != sesi) return
                terbuka = true
                siap()
            }
            override fun onResults(results: Bundle?) {
                val d = teks(results)
                lapor(if (cocok(d)) Hasil.BENAR else Hasil.BELUM, d.firstOrNull().orEmpty())
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val d = teks(partialResults)
                if (cocok(d)) lapor(Hasil.BENAR, d.first())
            }
            override fun onError(error: Int) {
                if (sudah || id != sesi) return
                val diam = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                // Gagal sebelum mikrofon terbuka bukan salah anak: coba sekali lagi dengan pengenal baru.
                val sementara = !terbuka && (diam ||
                    error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY)
                if (sementara && ulang > 0) {
                    sudah = true
                    buang()
                    handler.removeCallbacksAndMessages(null)
                    handler.postDelayed({ if (id == sesi) mulai(id, huruf, kata, ulang - 1, siap, selesai) }, 400)
                } else if (diam) {
                    lapor(Hasil.BELUM, "")
                } else {
                    buang()
                    lapor(Hasil.TIDAK_BISA, sebab(error))
                }
            }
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
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "id-ID")
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 10)
        )
        // Jaga-jaga bila layanan suara tidak pernah menjawab.
        handler.postDelayed({
            if (terbuka) lapor(Hasil.BELUM, "") else {
                buang()
                lapor(Hasil.TIDAK_BISA, "Layanan suara tidak menjawab")
            }
        }, 12_000)
    }

    fun berhenti() {
        sesi++
        handler.removeCallbacksAndMessages(null)
        recognizer?.cancel()
    }

    /** Dipanggil saat layar ditutup. */
    fun tutup() {
        berhenti()
        buang()
    }

    private fun buang() {
        recognizer?.destroy()
        recognizer = null
    }

    private fun sebab(error: Int) = when (error) {
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Tidak ada internet (kode $error)"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon aplikasi Google belum diberikan (kode $error)"
        SpeechRecognizer.ERROR_AUDIO -> "Mikrofon sedang dipakai atau bermasalah (kode $error)"
        12, 13 -> "Bahasa Indonesia belum tersedia di layanan suara (kode $error)"
        else -> "Layanan suara gagal (kode $error)"
    }

    /** Pengenal suara sering menulis bunyi huruf dengan beragam ejaan, jadi dibuat longgar. */
    private fun sama(teks: String, huruf: Char, kata: String): Boolean {
        val boleh = EJAAN.getValue(huruf)
        val bersih = teks.lowercase().filter { it.isLetter() || it == ' ' || it == '\'' }.replace("'", "")
        // Kata contoh jauh lebih mudah dikenali daripada bunyi satu huruf.
        return kata.lowercase() in bersih || bersih.split(" ").any { it in boleh }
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
