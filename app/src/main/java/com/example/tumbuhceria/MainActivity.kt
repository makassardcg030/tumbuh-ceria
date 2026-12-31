package com.example.tumbuhceria

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.example.tumbuhceria.kunci.Aturan
import com.example.tumbuhceria.kunci.BelajarActivity
import com.example.tumbuhceria.kunci.OrangTuaActivity
import com.example.tumbuhceria.kunci.Pembaruan
import com.example.tumbuhceria.kunci.PenjagaService

class MainActivity : AppCompatActivity() {

    private var logoAnimator: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<MaterialButton>(R.id.btnMusic).bindMusicToggle()
        logoAnimator = findViewById<TextView>(R.id.tvLogo).wobbleForever()

        // Kartu area dibuat dari daftar `areas` di Content.kt, jadi menambah area tidak perlu mengubah layout.
        val list = findViewById<LinearLayout>(R.id.areaList)
        areas.forEachIndexed { index, area ->
            val card = areaCard(area, index)
            list.addView(card)
            card.slideUpIn(delay = 90L * index)
        }

        list.addView(MaterialButton(this).apply {
            text = "🔒 Menu Orang Tua"
            isAllCaps = false
            setOnClickListener { startActivity(Intent(this@MainActivity, OrangTuaActivity::class.java)) }
        })

        Pembaruan.cek(this)
    }

    override fun onResume() {
        super.onResume()
        if (Aturan.aktif(this)) PenjagaService.jalankan(this)
        if (Aturan.belajar(this)) {
            BelajarActivity.buka(this)
            return
        }
        Audio.play(this, Song.MENU)
        refreshStars()
    }

    override fun onPause() {
        Audio.pause()
        super.onPause()
    }

    override fun onDestroy() {
        logoAnimator?.cancel()
        super.onDestroy()
    }

    private fun refreshStars() {
        val total = Progress.totalStars(this)
        findViewById<TextView>(R.id.tvSubtitle).text =
            if (total == 0) "Pilih area bermain kamu!" else "Pilih area bermain kamu!  ⭐ $total"
    }

    private fun areaCard(area: Area, index: Int): MaterialCardView {
        val card = MaterialCardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(16) }
            radius = dp(28).toFloat()
            cardElevation = dp(6).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(context, area.color))
            isClickable = true
            isFocusable = true
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }

        val emoji = TextView(this).apply {
            text = area.emoji
            textSize = 44f
            setPadding(0, 0, dp(16), 0)
        }

        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(this).apply {
            text = area.title
            textSize = 24f
            setTextColor(0xFFFFFFFF.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        texts.addView(TextView(this).apply {
            text = area.subtitle
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
        })

        val arrow = TextView(this).apply {
            text = "▶"
            textSize = 22f
            setTextColor(0xCCFFFFFF.toInt())
        }

        row.addView(emoji)
        row.addView(texts)
        row.addView(arrow)
        card.addView(row)

        card.setOnClickListener { view ->
            view.bounce()
            view.postDelayed({
                startActivity(
                    Intent(this, AreaActivity::class.java)
                        .putExtra(AreaActivity.EXTRA_INDEX, index)
                )
            }, 150)
        }
        return card
    }
}
