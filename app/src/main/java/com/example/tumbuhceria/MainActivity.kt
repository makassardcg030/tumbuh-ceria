package com.example.tumbuhceria

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Urutan id harus sama dengan urutan `areas` di Content.kt
        val cards = listOf(
            R.id.cardKognitif,
            R.id.cardBahasa,
            R.id.cardMotorik,
            R.id.cardSosialEmosional,
            R.id.cardKemandirian
        )

        cards.forEachIndexed { index, id ->
            findViewById<View>(id).setOnClickListener { view ->
                view.bounce()
                view.postDelayed({
                    startActivity(
                        Intent(this, AreaActivity::class.java)
                            .putExtra(AreaActivity.EXTRA_INDEX, index)
                    )
                }, 150)
            }
        }
    }
}
