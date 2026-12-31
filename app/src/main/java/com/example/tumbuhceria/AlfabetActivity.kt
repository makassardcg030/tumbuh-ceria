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

        val papan = GridLayout(this).apply { columnCount = 4 }
        ('A'..'Z').forEach { huruf ->
            val (kata, gambar) = contohHuruf[huruf - 'A']
            val tombol = MaterialButton(this).apply {
                text = "$huruf${huruf.lowercaseChar()}"
                textSize = 26f
                isAllCaps = false
                setPadding(0, 0, 0, 0)
                backgroundTintList = ColorStateList.valueOf(Color.WHITE)
                setTextColor(warna)
                setOnClickListener {
                    bounce()
                    besar.text = "$huruf ${huruf.lowercaseChar()}\n$gambar $kata"
                    if (siap) tts?.speak("$huruf. $huruf untuk $kata.", TextToSpeech.QUEUE_FLUSH, null, "huruf")
                }
            }
            papan.addView(tombol, GridLayout.LayoutParams().apply {
                width = 0
                height = dp(80)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        kolom.addView(papan, LinearLayout.LayoutParams(-1, -2))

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
