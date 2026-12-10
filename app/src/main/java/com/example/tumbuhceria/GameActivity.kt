package com.example.tumbuhceria

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.tumbuhceria.databinding.ActivityGameBinding
import com.google.android.material.button.MaterialButton
import java.util.Locale

class GameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_GAME = "game"
        private val PRAISE = listOf("Hebat!", "Pintar sekali!", "Keren!", "Luar biasa!", "Mantap!")
    }

    private lateinit var binding: ActivityGameBinding
    private lateinit var game: Game
    private var areaColor = 0
    private var rounds: List<Round> = emptyList()
    private var index = 0
    private var stars = 0
    private var locked = false
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val gameId = intent.getStringExtra(EXTRA_GAME) ?: return finish()
        val area = findArea(gameId) ?: return finish()
        game = area.games.first { it.id == gameId }
        areaColor = ContextCompat.getColor(this, area.color)
        binding.rootGame.setBackgroundColor(areaColor)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnHome.setOnClickListener { finish() }
        binding.btnReplay.setOnClickListener { startGame() }
        binding.btnSpeak.setOnClickListener { speak(rounds[index].prompt) }

        // Suara dibaca dengan Text-to-Speech bawaan Android, tanpa perlu izin apa pun.
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("id", "ID"))
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                if (ttsReady && rounds.isNotEmpty()) speak(rounds[index].prompt)
            }
        }

        startGame()
    }

    private fun startGame() {
        rounds = game.makeRounds()
        index = 0
        stars = 0
        binding.layoutEnd.visibility = View.GONE
        binding.layoutPlay.visibility = View.VISIBLE
        binding.progressBar.max = rounds.size
        binding.progressBar.progress = 0
        showRound()
    }

    private fun showRound() {
        val round = rounds[index]
        locked = false
        binding.tvTitle.text = "${game.title}  ${index + 1}/${rounds.size}"
        binding.progressBar.progress = index
        binding.tvStars.text = "⭐ $stars"
        binding.tvEmoji.text = round.emoji
        binding.tvPrompt.text = round.prompt
        binding.optionsContainer.removeAllViews()
        round.options.forEachIndexed { choice, label -> addOption(label, choice) }
        speak(round.prompt)
    }

    private fun addOption(label: String, choice: Int) {
        val button = MaterialButton(this).apply {
            text = label
            textSize = 24f
            isAllCaps = false
            setTextColor(areaColor)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            cornerRadius = dp(24)
            minimumHeight = dp(80)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }
        button.setOnClickListener { onAnswer(choice, button) }
        binding.optionsContainer.addView(button)
    }

    private fun onAnswer(choice: Int, button: MaterialButton) {
        if (locked) return

        if (choice == rounds[index].answer) {
            locked = true
            stars++
            binding.tvStars.text = "⭐ $stars"
            button.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#B9F6CA"))
            button.bounce()
            speak(PRAISE.random())
            binding.root.postDelayed({ if (!isDestroyed) next() }, 1300)
        } else {
            // Tidak ada kata "salah". Anak diajak mencoba lagi dengan lembut.
            button.shake()
            speak("Coba lagi ya")
        }
    }

    private fun next() {
        index++
        if (index < rounds.size) showRound() else finishGame()
    }

    private fun finishGame() {
        Progress.saveBest(this, game.id, stars)
        binding.progressBar.progress = rounds.size
        binding.layoutPlay.visibility = View.GONE
        binding.layoutEnd.visibility = View.VISIBLE

        val perfect = stars == rounds.size
        binding.tvEndEmoji.text = if (perfect) "🏆" else "🌟"
        binding.tvEndTitle.text = if (perfect) "Hebat sekali!" else "Kerja bagus!"
        binding.tvEndScore.text = "Kamu dapat $stars dari ${rounds.size} bintang ⭐"
        speak("${binding.tvEndTitle.text}. Kamu dapat $stars bintang")
    }

    private fun speak(text: String) {
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tumbuh")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
