package com.example.tumbuhceria

import android.content.Context

/**
 * Menyimpan skor terbaik per permainan secara lokal di perangkat.
 * Tidak ada data pribadi anak yang disimpan atau dikirim.
 */
object Progress {
    private const val PREFS = "tumbuh_ceria_progress"

    fun bestStars(context: Context, gameId: String): Int =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(gameId, 0)

    fun saveBest(context: Context, gameId: String, stars: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (stars > prefs.getInt(gameId, 0)) {
            prefs.edit().putInt(gameId, stars).apply()
        }
    }
}
