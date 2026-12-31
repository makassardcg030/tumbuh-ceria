package com.example.tumbuhceria

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

class AreaActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_INDEX = "index"
    }

    private lateinit var area: Area
    private var color = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_area)

        area = areas[intent.getIntExtra(EXTRA_INDEX, 0)]
        color = ContextCompat.getColor(this, area.color)

        findViewById<ScrollView>(R.id.rootArea).setBackgroundColor(color)
        findViewById<TextView>(R.id.tvAreaEmoji).apply {
            text = area.emoji
            wobbleForever()
        }
        findViewById<TextView>(R.id.tvAreaTitle).text = area.title
        findViewById<MaterialButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<MaterialButton>(R.id.btnMusic).bindMusicToggle()
    }

    override fun onResume() {
        super.onResume()
        Audio.play(this, Song.MENU)
        buildGameList() // dibangun ulang agar bintang terbaik langsung terbarui setelah bermain
    }

    override fun onPause() {
        Audio.pause()
        super.onPause()
    }

    private fun buildGameList() {
        val list = findViewById<LinearLayout>(R.id.gameList)
        list.removeAllViews()

        if (area.title == "Huruf") {
            list.addView(MaterialButton(this).apply {
                text = "🔠  Urutan Alfabet"
                textSize = 20f
                isAllCaps = false
                minimumHeight = dp(72)
                setOnClickListener { startActivity(Intent(context, AlfabetActivity::class.java)) }
            })
        }

        area.games.forEachIndexed { i, game ->
            val best = Progress.bestStars(this, game.id)
            val stars = "⭐".repeat(best) + "☆".repeat(ROUNDS - best)

            val button = MaterialButton(this).apply {
                text = "${game.emoji}  ${game.title}\n$stars"
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                isAllCaps = false
                setTextColor(color)
                backgroundTintList = ColorStateList.valueOf(Color.WHITE)
                cornerRadius = dp(24)
                minimumHeight = dp(88)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(16) }
            }

            button.setOnClickListener {
                button.bounce()
                button.postDelayed({
                    startActivity(
                        Intent(this, GameActivity::class.java)
                            .putExtra(GameActivity.EXTRA_GAME, game.id)
                    )
                }, 150)
            }

            list.addView(button)
            button.slideUpIn(delay = 70L * i)
        }
    }
}
