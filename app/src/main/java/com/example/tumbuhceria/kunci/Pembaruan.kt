package com.example.tumbuhceria.kunci

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cek pembaruan dari GitHub Releases. Dengan Device Owner pemasangan berjalan otomatis;
 * tanpa itu Android meminta persetujuan.
 */
object Pembaruan {
    private const val API = "https://api.github.com/repos/makassardcg030/tumbuh-ceria/releases/latest"
    private const val TAG = "Pembaruan"

    @Volatile private var berjalan = false
    private val main = Handler(Looper.getMainLooper())

    fun cek(context: Context, beriTahu: Boolean = false, selesai: () -> Unit = {}) {
        val app = context.applicationContext
        // APK debug bertanda tangan berbeda dari rilis, jadi tidak bisa ditimpa.
        val debug = app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        // Jangan memperbarui di tengah sesi belajar.
        if (debug || berjalan || Aturan.belajar(app)) {
            if (beriTahu) pesan(app, if (debug) "Versi uji coba tidak bisa diperbarui otomatis" else "Coba lagi nanti")
            selesai()
            return
        }
        berjalan = true
        Thread {
            try {
                val rilis = JSONObject(buka(API).inputStream.bufferedReader().use { it.readText() })
                val versi = rilis.getString("tag_name").removePrefix("v")
                val terpasang = app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty()
                val aset = rilis.getJSONArray("assets")
                val url = (0 until aset.length())
                    .map { aset.getJSONObject(it).getString("browser_download_url") }
                    .firstOrNull { it.endsWith(".apk") }

                if (url == null && lebihBaru(versi, terpasang)) {
                    if (beriTahu) pesan(app, "Versi $versi sedang disiapkan. Coba lagi beberapa menit.")
                } else if (url != null && lebihBaru(versi, terpasang)) {
                    if (beriTahu) pesan(app, "Mengunduh versi $versi ...")
                    pasang(app, unduh(app, url))
                } else if (beriTahu) {
                    pesan(app, "Aplikasi sudah versi terbaru ($terpasang)")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gagal cek pembaruan", e)
                if (beriTahu) pesan(app, "Belum bisa cek pembaruan. Periksa internet.")
            } finally {
                berjalan = false
                selesai()
            }
        }.start()
    }

    private fun lebihBaru(baru: String, lama: String): Boolean {
        val a = baru.split(".").map { it.toIntOrNull() ?: 0 }
        val b = lama.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun buka(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("User-Agent", "TumbuhCeria")
    }

    private fun unduh(c: Context, url: String): File {
        val file = File(c.cacheDir, "pembaruan.apk")
        buka(url).inputStream.use { masuk -> file.outputStream().use { masuk.copyTo(it) } }
        return file
    }

    /** Android hanya menerima APK ini bila kunci tanda tangannya sama dengan yang terpasang. */
    private fun pasang(c: Context, apk: File) {
        val installer = c.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(c.packageName)
        val id = installer.createSession(params)
        installer.openSession(id).use { sesi ->
            sesi.openWrite("apk", 0, apk.length()).use { keluar ->
                apk.inputStream().use { it.copyTo(keluar) }
                sesi.fsync(keluar)
            }
            val flag = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val hasil = PendingIntent.getBroadcast(c, id, Intent(c, PasangReceiver::class.java), flag)
            sesi.commit(hasil.intentSender)
        }
        apk.delete()
    }

    fun pesan(c: Context, teks: String) {
        main.post { Toast.makeText(c, teks, Toast.LENGTH_LONG).show() }
    }
}

class PasangReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val tanya = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                context.startActivity(tanya.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> Pembaruan.pesan(context, "Pembaruan gagal dipasang")
        }
    }
}
