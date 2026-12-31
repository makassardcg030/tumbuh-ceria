package com.example.tumbuhceria

import android.content.Context

/**
 * Menyimpan skor terbaik per permainan dan pilihan musik secara lokal di perangkat.
 * Tidak ada data pribadi anak yang disimpan atau dikirim.
 */
object Progress {
    private const val PREFS = "tumbuh_ceria_progress"
    private const val KEY_MUSIC = "musik_aktif"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun bestStars(context: Context, gameId: String): Int =
        prefs(context).getInt(gameId, 0)

    fun saveBest(context: Context, gameId: String, stars: Int) {
        if (stars > bestStars(context, gameId)) {
            prefs(context).edit().putInt(gameId, stars).apply()
        }
    }

    /** Posisi huruf berikutnya pada latihan ucapkan (0 = A). */
    fun hurufMulai(context: Context): Int = prefs(context).getInt("huruf_mulai", 0)

    fun setHurufMulai(context: Context, posisi: Int) {
        prefs(context).edit().putInt("huruf_mulai", posisi % 26).apply()
    }

    fun hurufPerSesi(context: Context): Int = prefs(context).getInt("huruf_per_sesi", 6)

    fun setHurufPerSesi(context: Context, jumlah: Int) {
        prefs(context).edit().putInt("huruf_per_sesi", jumlah).apply()
    }

    /** Nama suara bacaan pilihan orang tua; null berarti otomatis. */
    fun suara(context: Context): String? = prefs(context).getString("suara", null)

    fun setSuara(context: Context, nama: String) {
        prefs(context).edit().putString("suara", nama).apply()
    }

    /** Total bintang terbaik dari semua permainan. */
    fun totalStars(context: Context): Int =
        areas.sumOf { area -> area.games.sumOf { bestStars(context, it.id) } }

    fun musicOn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_MUSIC, true)

    fun setMusicOn(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY_MUSIC, on).apply()
    }
}
