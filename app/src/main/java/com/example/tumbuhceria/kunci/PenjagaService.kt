package com.example.tumbuhceria.kunci

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.tumbuhceria.R

/** Berjalan terus di latar belakang: menghitung waktu pakai dan membuka layar belajar saat habis. */
class PenjagaService : Service() {

    companion object {
        private const val SALURAN = "penjaga"

        fun jalankan(c: Context) {
            ContextCompat.startForegroundService(c, Intent(c, PenjagaService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var terakhir = 0L
    private var hilang = 0
    private var callback: ConnectivityManager.NetworkCallback? = null

    private val detak = object : Runnable {
        override fun run() {
            val sekarang = SystemClock.elapsedRealtime()
            // Dibatasi 2 detik agar waktu saat HP "tidur" tidak ikut terhitung.
            val selisih = (sekarang - terakhir).coerceIn(0, 2000)
            terakhir = sekarang

            if (dipakai()) {
                val habis = Aturan.pakai(this@PenjagaService, selisih)
                // Buka (atau buka kembali) layar belajar bila sedang waktunya belajar.
                // Tunggu 2 detik "hilang" agar perpindahan antar layar tidak terganggu,
                // dan jangan menutupi panggilan telepon.
                val lepas = Aturan.belajar(this@PenjagaService) && !BelajarActivity.tampil() && !menelepon()
                hilang = if (lepas) hilang + 1 else 0
                if (habis || hilang >= 2) {
                    hilang = 0
                    BelajarActivity.buka(this@PenjagaService)
                }
            }
            handler.postDelayed(this, 1000)
        }
    }

    private fun menelepon() =
        (getSystemService(Context.AUDIO_SERVICE) as AudioManager).mode != AudioManager.MODE_NORMAL

    private fun dipakai(): Boolean {
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return power.isInteractive && !keyguard.isKeyguardLocked
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(1, notifikasi())
        if (Aturan.aktif(this)) Pengunci.terapkanPembatasan(this, true)
        terakhir = SystemClock.elapsedRealtime()
        handler.post(detak)
        cekPembaruanSaatAdaInternet()
    }

    /** Setelah HP menyala, internet sering belum siap. Cek dilakukan begitu jaringan tersambung. */
    private fun cekPembaruanSaatAdaInternet() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        callback = object : ConnectivityManager.NetworkCallback() {
            private var sudah = false
            override fun onAvailable(network: Network) {
                if (sudah) return
                sudah = true
                Pembaruan.cek(this@PenjagaService)
            }
        }.also { cm.registerDefaultNetworkCallback(it) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        callback?.let {
            (getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).unregisterNetworkCallback(it)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun notifikasi(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(SALURAN, "Batas waktu", NotificationManager.IMPORTANCE_LOW)
            )
        }
        return NotificationCompat.Builder(this, SALURAN)
            .setSmallIcon(R.mipmap.ic_launcher_monochrome)
            .setContentTitle("Tumbuh Ceria")
            .setContentText("Batas waktu HP sedang aktif")
            .setOngoing(true)
            .build()
    }
}

/** Dijalankan setelah HP menyala atau aplikasi selesai diperbarui. */
class MulaiReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        if (Aturan.aktif(context)) {
            PenjagaService.jalankan(context)
            if (Aturan.belajar(context)) BelajarActivity.buka(context)
        } else {
            val hasil = goAsync()
            Pembaruan.cek(context) { hasil.finish() }
        }
    }
}
