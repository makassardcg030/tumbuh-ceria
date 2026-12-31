package com.example.tumbuhceria.kunci

import android.Manifest
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.appcompat.app.AppCompatActivity
import com.example.tumbuhceria.Progress
import com.example.tumbuhceria.Suara
import com.example.tumbuhceria.areas

/** Pengaturan batas waktu, hanya bisa dibuka dengan PIN. */
class OrangTuaActivity : AppCompatActivity() {

    private var diizinkan = false
    private var memintaPin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        halaman()
    }

    override fun onResume() {
        super.onResume()
        when {
            diizinkan -> gambar()
            !Aturan.adaPin(this) -> buatPin()
            !memintaPin -> {
                memintaPin = true
                mintaPin { diizinkan = true; gambar() }
            }
            else -> Unit
        }
    }

    override fun onStop() {
        // Harus memasukkan PIN lagi setelah meninggalkan halaman ini.
        diizinkan = false
        memintaPin = false
        super.onStop()
    }

    private fun buatPin() {
        val kolom = halaman()
        kolom.tulisan("Buat PIN orang tua", 26f)
        kolom.tulisan("4 sampai 8 angka. Catat baik-baik, PIN tidak bisa dipulihkan.")
        val pin = kolomAngka("PIN baru", rahasia = true)
        val ulang = kolomAngka("Ulangi PIN", rahasia = true)
        kolom.addView(pin)
        kolom.addView(ulang)
        kolom.tombol("Simpan PIN") {
            val p = pin.text.toString()
            if (p.length !in 4..8 || p != ulang.text.toString()) {
                Pembaruan.pesan(this, "PIN harus 4 sampai 8 angka dan sama")
            } else {
                Aturan.simpanPin(this, p)
                diizinkan = true
                gambar()
            }
        }
    }

    private var tts: TextToSpeech? = null

    /** Tiap suara langsung diperdengarkan saat dipilih. */
    private fun pilihSuara() {
        tts?.shutdown()
        tts = Suara.buat(this) { mesin, siap ->
            val daftar = if (siap) Suara.daftar(mesin) else emptyList()
            if (isFinishing || isDestroyed) return@buat
            if (daftar.isEmpty()) {
                Pembaruan.pesan(this, "Suara Indonesia belum ada. Tekan Unduh suara Indonesia.")
                return@buat
            }
            val nama = daftar.mapIndexed { i, v ->
                "Suara ${i + 1}" + if (v.isNetworkConnectionRequired) " (perlu internet)" else ""
            }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("Ketuk untuk mendengar")
                .setSingleChoiceItems(nama, daftar.indexOfFirst { it.name == mesin.voice?.name }) { _, i ->
                    Progress.setSuara(this, daftar[i].name)
                    mesin.voice = daftar[i]
                    mesin.speak("Halo! Ayo belajar huruf. A, Apel.", TextToSpeech.QUEUE_FLUSH, null, "contoh")
                }
                .setPositiveButton("Selesai", null)
                .show()
        }
    }

    private fun unduhSuara() {
        val niat = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
        if (Suara.adaGoogle(this)) niat.setPackage(Suara.MESIN_GOOGLE)
        try {
            startActivity(niat)
        } catch (e: ActivityNotFoundException) {
            Pembaruan.pesan(this, "Pasang atau perbarui Speech Services by Google dari Play Store")
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }

    private fun gambar() {
        val kolom = halaman()
        kolom.tulisan("Menu Orang Tua", 28f)

        val ketat = Pengunci.pemilik(this)
        kolom.tulisan(
            if (ketat) "🔒 Kunci ketat (Device Owner) aktif."
            else "⚠️ Kunci ketat BELUM aktif. Anak masih bisa keluar dari layar belajar. Lihat SETUP.md."
        )
        if (!ketat && !Settings.canDrawOverlays(this)) {
            kolom.tombol("Izinkan tampil di atas aplikasi lain") {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }

        if (Aturan.aktif(this)) {
            val sisa = Aturan.sisaMs(this) / 1000
            kolom.tulisan("Batas: ${Aturan.batasMenit(this)} menit. Sisa: ${sisa / 60} menit ${sisa % 60} detik.", 18f)
        } else {
            kolom.tulisan("Pembatasan sedang mati.", 18f)
        }

        val menit = kolomAngka("Lama pemakaian HP (menit)")
        menit.setText(Aturan.batasMenit(this).toString())
        kolom.addView(menit)

        kolom.tombol(if (Aturan.aktif(this)) "Simpan dan mulai ulang waktu" else "Aktifkan batas waktu") {
            val m = menit.text.toString().toIntOrNull()
            if (m == null || m !in 1..600) {
                Pembaruan.pesan(this, "Isi 1 sampai 600 menit")
            } else {
                Aturan.mulai(this, m)
                Pengunci.terapkanPembatasan(this, true)
                PenjagaService.jalankan(this)
                gambar()
            }
        }

        if (Aturan.aktif(this)) kolom.tombol("Matikan batas waktu") {
            Aturan.matikan(this)
            Pengunci.terapkanPembatasan(this, false)
            Pengunci.lepasBeranda(this)
            stopService(Intent(this, PenjagaService::class.java))
            gambar()
        }

        kolom.tulisan("Pelajaran pertama", 20f)
        val permainan = areas.flatMap { it.games }
        val pilihan = permainan.indexOfFirst { it.id == Aturan.pelajaranPertama(this) }.coerceAtLeast(0)
        kolom.tombol("${permainan[pilihan].emoji} ${permainan[pilihan].title}") {
            AlertDialog.Builder(this)
                .setTitle("Pelajaran pertama")
                .setSingleChoiceItems(permainan.map { "${it.emoji} ${it.title}" }.toTypedArray(), pilihan) { dialog, i ->
                    Aturan.setPelajaranPertama(this, permainan[i].id)
                    dialog.dismiss()
                    gambar()
                }
                .show()
        }

        kolom.tulisan("Ucapkan huruf: berikutnya mulai dari ${'A' + Progress.hurufMulai(this)}.")
        val jumlah = kolomAngka("Jumlah huruf per sesi (1-26)")
        jumlah.setText(Progress.hurufPerSesi(this).toString())
        kolom.addView(jumlah)
        kolom.tombol("Simpan jumlah huruf") {
            val n = jumlah.text.toString().toIntOrNull()
            if (n == null || n !in 1..26) Pembaruan.pesan(this, "Isi 1 sampai 26")
            else {
                Progress.setHurufPerSesi(this, n)
                Pembaruan.pesan(this, "Disimpan")
            }
        }
        kolom.tombol("Mulai lagi dari A") {
            Progress.setHurufMulai(this, 0)
            gambar()
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            kolom.tombol("🎤 Izinkan mikrofon") {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
            }
        }

        kolom.tulisan("Suara bacaan", 20f)
        kolom.tombol("🗣️ Pilih suara") { pilihSuara() }
        kolom.tombol("Unduh suara Indonesia") { unduhSuara() }

        kolom.tombol("Cek pembaruan") { Pembaruan.cek(this, beriTahu = true) }

        if (ketat) kolom.tombol("Lepas kunci ketat (sebelum hapus aplikasi)") {
            AlertDialog.Builder(this)
                .setTitle("Lepas kunci ketat?")
                .setMessage("Untuk memasangnya lagi perlu komputer.")
                .setPositiveButton("Lepas") { _, _ ->
                    Pengunci.lepasPemilik(this)
                    gambar()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }
}
