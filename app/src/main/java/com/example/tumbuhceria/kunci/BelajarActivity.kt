package com.example.tumbuhceria.kunci

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatActivity
import com.example.tumbuhceria.Audio
import com.example.tumbuhceria.GameActivity
import com.example.tumbuhceria.Song
import com.example.tumbuhceria.findArea

/** Layar waktu belajar. Tidak bisa ditutup sebelum semua permainan selesai (atau PIN orang tua). */
class BelajarActivity : AppCompatActivity() {

    companion object {
        private var terlihat = false

        /** true bila layar belajar atau permainan belajar sedang di depan. */
        fun tampil() = terlihat || GameActivity.pelajaranTampil

        fun buka(c: Context) {
            c.startActivity(
                Intent(c, BelajarActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this) { }
    }

    override fun onResume() {
        super.onResume()
        terlihat = true
        if (!Aturan.belajar(this)) return keluar()
        PenjagaService.jalankan(this)
        Pengunci.kunci(this)
        Audio.play(this, Song.MENU)
        gambar()
    }

    override fun onPause() {
        terlihat = false
        Audio.pause()
        super.onPause()
    }

    private fun gambar() {
        val daftar = Aturan.pelajaran(this)
        val selesai = Aturan.selesai(this)
        val tuntas = Aturan.semuaSelesai(this)

        val kolom = halaman()
        kolom.tulisan(if (tuntas) "🎉 Hebat!" else "📚 Waktunya belajar!", 30f)
        kolom.tulisan(
            if (tuntas) "Semua sudah selesai." else "Selesaikan ${daftar.size} permainan ini ya.", 18f
        )

        var berikutnya = true
        daftar.forEach { id ->
            val game = findArea(id)?.games?.first { it.id == id } ?: return@forEach
            val sudah = id in selesai
            val tombol = kolom.tombol(if (sudah) "✅ ${game.title}" else "${game.emoji} ${game.title}") {
                startActivity(
                    Intent(this, GameActivity::class.java)
                        .putExtra(GameActivity.EXTRA_GAME, id)
                        .putExtra(GameActivity.EXTRA_PELAJARAN, true)
                )
            }
            // Dikerjakan berurutan: hanya permainan berikutnya yang bisa ditekan.
            tombol.isEnabled = !sudah && berikutnya
            if (!sudah) berikutnya = false
        }

        if (tuntas) kolom.tombol("▶ Selesai") {
            Aturan.akhiriBelajar(this)
            keluar()
        }
        kolom.tombol("🔒 Orang tua") {
            mintaPin {
                Aturan.akhiriBelajar(this)
                keluar()
            }
        }
    }

    private fun keluar() {
        Pengunci.buka(this)
        finishAndRemoveTask()
        startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
