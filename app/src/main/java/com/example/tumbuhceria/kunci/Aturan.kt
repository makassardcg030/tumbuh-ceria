package com.example.tumbuhceria.kunci

import android.content.Context
import java.security.MessageDigest
import java.util.UUID

/**
 * Semua keadaan batas waktu disimpan di sini, sehingga tetap ada setelah HP dimatikan.
 * Waktu pakai hanya berkurang saat layar menyala (lihat PenjagaService).
 */
object Aturan {
    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences("batas_waktu", Context.MODE_PRIVATE)

    fun aktif(c: Context) = prefs(c).getBoolean("aktif", false)
    fun belajar(c: Context) = aktif(c) && prefs(c).getBoolean("belajar", false)
    fun batasMenit(c: Context) = prefs(c).getInt("batas_menit", 30)
    fun sisaMs(c: Context) = prefs(c).getLong("sisa_ms", batasMenit(c) * 60_000L)

    /** Menyalakan pembatasan dengan jatah waktu penuh. */
    fun mulai(c: Context, menit: Int) {
        prefs(c).edit()
            .putBoolean("aktif", true)
            .putBoolean("belajar", false)
            .putInt("batas_menit", menit)
            .putLong("sisa_ms", menit * 60_000L)
            .commit()
    }

    fun matikan(c: Context) {
        prefs(c).edit().putBoolean("aktif", false).putBoolean("belajar", false).commit()
    }

    /** Mengurangi jatah waktu. Mengembalikan true tepat saat jatah habis. */
    fun pakai(c: Context, ms: Long): Boolean {
        if (!aktif(c) || belajar(c)) return false
        val sisa = sisaMs(c) - ms
        if (sisa > 0) {
            prefs(c).edit().putLong("sisa_ms", sisa).apply()
            return false
        }
        mulaiBelajar(c)
        return true
    }

    fun pelajaranPertama(c: Context): String = prefs(c).getString("pertama", null) ?: "ucap_huruf"

    fun setPelajaranPertama(c: Context, id: String) {
        prefs(c).edit().putString("pertama", id).apply()
    }

    fun mulaiBelajar(c: Context) {
        val sesi = prefs(c).getInt("sesi", 0)
        prefs(c).edit()
            .putBoolean("belajar", true)
            .putLong("sisa_ms", 0)
            .putString("pelajaran", Pelajaran.untukSesi(sesi, pelajaranPertama(c)).joinToString(","))
            .putStringSet("selesai", emptySet())
            .putInt("sesi", sesi + 1)
            .commit()
    }

    /** Daftar id permainan pada sesi belajar ini. */
    fun pelajaran(c: Context): List<String> =
        prefs(c).getString("pelajaran", "").orEmpty().split(",").filter { it.isNotEmpty() }

    fun selesai(c: Context): Set<String> =
        prefs(c).getStringSet("selesai", emptySet()).orEmpty()

    fun tandaiSelesai(c: Context, id: String) {
        prefs(c).edit().putStringSet("selesai", selesai(c) + id).commit()
    }

    fun semuaSelesai(c: Context) = selesai(c).containsAll(pelajaran(c))

    /** Belajar selesai: jatah waktu diisi penuh lagi. */
    fun akhiriBelajar(c: Context) {
        prefs(c).edit()
            .putBoolean("belajar", false)
            .putLong("sisa_ms", batasMenit(c) * 60_000L)
            .commit()
    }

    // ---------- PIN ORANG TUA ----------

    fun adaPin(c: Context) = prefs(c).contains("pin")

    fun simpanPin(c: Context, pin: String) {
        val garam = UUID.randomUUID().toString()
        prefs(c).edit().putString("garam", garam).putString("pin", acak(garam, pin)).commit()
    }

    fun pinBenar(c: Context, pin: String) =
        prefs(c).getString("pin", null) == acak(prefs(c).getString("garam", "").orEmpty(), pin)

    private fun acak(garam: String, pin: String) =
        MessageDigest.getInstance("SHA-256")
            .digest((garam + pin).toByteArray())
            .joinToString("") { "%02x".format(it) }
}
