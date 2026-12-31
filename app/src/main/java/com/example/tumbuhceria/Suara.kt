package com.example.tumbuhceria

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice

/** Suara bacaan bahasa Indonesia: memakai mesin Google bila ada dan suara terbaik yang terpasang. */
object Suara {
    const val MESIN_GOOGLE = "com.google.android.tts"

    fun adaGoogle(context: Context) =
        runCatching { context.packageManager.getPackageInfo(MESIN_GOOGLE, 0) }.isSuccess

    /** [siap] menerima false bila bahasa Indonesia tidak tersedia. */
    fun buat(context: Context, siap: (TextToSpeech, Boolean) -> Unit): TextToSpeech {
        lateinit var tts: TextToSpeech
        val dengar = TextToSpeech.OnInitListener { status ->
            siap(tts, status == TextToSpeech.SUCCESS && atur(context, tts))
        }
        tts = if (adaGoogle(context)) TextToSpeech(context, dengar, MESIN_GOOGLE)
        else TextToSpeech(context, dengar)
        return tts
    }

    /** Suara Indonesia yang terpasang, dari yang kualitasnya paling tinggi; yang tanpa internet didahulukan. */
    fun daftar(tts: TextToSpeech): List<Voice> =
        runCatching { tts.voices.orEmpty() }.getOrDefault(emptySet())
            .filter { it.locale.language == "id" || it.locale.language == "in" }
            .filter { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() }
            .sortedWith(
                compareBy<Voice> { it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.name }
            )

    private fun atur(context: Context, tts: TextToSpeech): Boolean {
        val hasil = tts.setLanguage(java.util.Locale("id", "ID"))
        if (hasil == TextToSpeech.LANG_MISSING_DATA || hasil == TextToSpeech.LANG_NOT_SUPPORTED) return false
        val suara = daftar(tts)
        val pilihan = suara.firstOrNull { it.name == Progress.suara(context) } ?: suara.firstOrNull()
        if (pilihan != null) tts.voice = pilihan
        // Sedikit lebih pelan dan lebih tinggi agar terdengar ramah untuk anak.
        tts.setSpeechRate(0.9f)
        tts.setPitch(1.1f)
        return true
    }
}
