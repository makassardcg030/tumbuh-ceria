package com.example.tumbuhceria

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_area)

        val area = areas[intent.getIntExtra(EXTRA_INDEX, 0)]
        val color = ContextCompat.getColor(this, area.color)

        findViewById<ScrollView>(R.id.rootArea).setBackgroundColor(color)
        findViewById<TextView>(R.id.tvAreaEmoji).text = area.emoji
        findViewById<TextView>(R.id.tvAreaTitle).text = area.title
        findViewById<MaterialButton>(R.id.btnBack).setOnClickListener { finish() }

        val list = findViewById<LinearLayout>(R.id.gameList)

        area.games.forEach { game ->
            val best = Progress.bestStars(this, game.id)

            val button = MaterialButton(this).apply {
                text = "${game.emoji}  ${game.title}\nTerbaik: $best dari $ROUNDS ⭐"
                textSize = 18f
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
        }
    }
}
