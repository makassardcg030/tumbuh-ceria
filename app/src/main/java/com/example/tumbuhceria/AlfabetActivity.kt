package com.example.tumbuhceria

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

/** Papan alfabet A-Z berurutan. Huruf yang diketuk disebutkan beserta contohnya. */
class AlfabetActivity : AppCompatActivity() {

    private var tts: TextToSpeech? = null
    private var siap = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val warna = ContextCompat.getColor(this, R.color.area_huruf)

        val kolom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }
        kolom.addView(MaterialButton(this).apply {
            text = "⬅ Kembali"
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            setTextColor(warna)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(-2, -2))

        val besar = TextView(this).apply {
            text = "🔤\nKetuk sebuah huruf"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            minLines = 3
        }
        kolom.addView(besar)

        // Huruf besar dan kecil ditampilkan terpisah.
        var kecil = false
        var dipilih: Char? = null
        val tombolHuruf = mutableListOf<MaterialButton>()
        fun bentuk(huruf: Char) = if (kecil) huruf.lowercaseChar().toString() else huruf.toString()
        // Mode berurutan (bawaan): huruf berikutnya terbuka setelah huruf sebelumnya diketuk.
        var acak = false
        val terbuka = intArrayOf(0, 0) // jumlah huruf yang sudah diketuk: [besar, kecil]
        fun indeksJenis() = if (kecil) 1 else 0
        fun perbaruiKunci() {
            tombolHuruf.forEachIndexed { i, t ->
                val bisa = acak || i <= terbuka[indeksJenis()]
                t.isEnabled = bisa
                t.alpha = if (bisa) 1f else 0.35f
            }
        }
        fun tampilkan() {
            val huruf = dipilih ?: return
            val (kata, gambar) = contohHuruf[huruf - 'A']
            besar.text = "${bentuk(huruf)}\n$gambar $kata"
        }

        val pilihan = LinearLayout(this)
        val jenis = listOf("ABC  Huruf Besar", "abc  Huruf Kecil").mapIndexed { i, label ->
            MaterialButton(this).apply {
                text = label
                isAllCaps = false
                strokeColor = ColorStateList.valueOf(Color.WHITE)
                strokeWidth = dp(2)
                pilihan.addView(this, LinearLayout.LayoutParams(0, dp(60), 1f).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                })
            }
        }
        fun gantiJenis(pakaiKecil: Boolean) {
            kecil = pakaiKecil
            jenis.forEachIndexed { i, t ->
                val aktif = (i == 1) == kecil
                t.backgroundTintList = ColorStateList.valueOf(if (aktif) Color.WHITE else warna)
                t.setTextColor(if (aktif) warna else Color.WHITE)
            }
            tombolHuruf.forEachIndexed { i, t -> t.text = bentuk('A' + i) }
            dipilih = null
            besar.text = "🔤\nKetuk sebuah huruf"
            perbaruiKunci()
        }
        jenis[0].setOnClickListener { gantiJenis(false) }
        jenis[1].setOnClickListener { gantiJenis(true) }
        kolom.addView(pilihan, LinearLayout.LayoutParams(-1, -2))

        val pilihanMode = LinearLayout(this)
        val mode = listOf("➡️ Berurutan", "🔀 Acak").map { label ->
            MaterialButton(this).apply {
                text = label
                isAllCaps = false
                strokeColor = ColorStateList.valueOf(Color.WHITE)
                strokeWidth = dp(2)
                pilihanMode.addView(this, LinearLayout.LayoutParams(0, dp(60), 1f).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                })
            }
        }
        fun gantiMode(pakaiAcak: Boolean) {
            acak = pakaiAcak
            mode.forEachIndexed { i, t ->
                val aktif = (i == 1) == acak
                t.backgroundTintList = ColorStateList.valueOf(if (aktif) Color.WHITE else warna)
                t.setTextColor(if (aktif) warna else Color.WHITE)
            }
            perbaruiKunci()
        }
        mode[0].setOnClickListener { gantiMode(false) }
        mode[1].setOnClickListener { gantiMode(true) }
        kolom.addView(pilihanMode, LinearLayout.LayoutParams(-1, -2))

        val papan = GridLayout(this).apply { columnCount = 4 }
        ('A'..'Z').forEach { huruf ->
            val kata = contohHuruf[huruf - 'A'].first
            val tombol = MaterialButton(this).apply {
                textSize = 30f
                isAllCaps = false
                setPadding(0, 0, 0, 0)
                backgroundTintList = ColorStateList.valueOf(Color.WHITE)
                setTextColor(warna)
                setOnClickListener {
                    bounce()
                    dipilih = huruf
                    tampilkan()
                    val posisi = huruf - 'A'
                    if (!acak && posisi == terbuka[indeksJenis()]) {
                        terbuka[indeksJenis()] = posisi + 1
                        perbaruiKunci()
                    }
                    // Hurufnya cukup disebut sekali.
                    if (siap) tts?.speak("$huruf, $kata.", TextToSpeech.QUEUE_FLUSH, null, "huruf")
                }
            }
            tombolHuruf.add(tombol)
            papan.addView(tombol, GridLayout.LayoutParams().apply {
                width = 0
                height = dp(80)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        kolom.addView(papan, LinearLayout.LayoutParams(-1, -2))
        gantiJenis(false)
        gantiMode(false)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(warna)
            addView(kolom)
        })

        tts = Suara.buat(this) { _, bisa -> siap = bisa }
    }

    override fun onPause() {
        tts?.stop()
        super.onPause()
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
