package com.example.tumbuhceria

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import androidx.activity.addCallback
import com.example.tumbuhceria.kunci.Aturan
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.tumbuhceria.databinding.ActivityGameBinding
import com.google.android.material.button.MaterialButton

class GameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_GAME = "game"
        const val EXTRA_PELAJARAN = "pelajaran"

        /** true selama permainan bagian dari sesi belajar sedang di depan. */
        var pelajaranTampil = false
            private set
        private val PRAISE = listOf("Hebat!", "Pintar sekali!", "Keren!", "Luar biasa!", "Mantap!")

        /** Warna-warni pilihan jawaban, diputar berurutan. */
        private val TONES = intArrayOf(
            0xFFE5533D.toInt(), 0xFF3F7DF0.toInt(), 0xFF1FA463.toInt(),
            0xFFD17B00.toInt(), 0xFF8E5CF0.toInt()
        )
        private val CORRECT_GREEN = 0xFF1FA463.toInt()

        /** Nada do-re-mi-fa-sol-la-si-do untuk setiap ketukan: makin banyak makin tinggi. */
        private val SCALE = intArrayOf(72, 74, 76, 77, 79, 81, 83, 84)

        /** Bintang hanya diberikan bila benar pada percobaan pertama, supaya skor bermakna. */
        private const val STAR_ONLY_FIRST_TRY = true
    }

    private lateinit var binding: ActivityGameBinding
    private lateinit var game: Game
    private val handler = Handler(Looper.getMainLooper())
    private var areaColor = 0
    private var rounds: List<Round> = emptyList()
    private var index = 0
    private var stars = 0
    private var locked = false
    private var missed = false
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pelajaran = false
    private val pendengar by lazy { Pendengar(this) }
    private var menungguDengar = false
    private var percobaan = 0
    private var penjelasan = ""
    private var didepan = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val gameId = intent.getStringExtra(EXTRA_GAME) ?: return finish()
        val area = findArea(gameId) ?: return finish()
        game = area.games.first { it.id == gameId }
        areaColor = ContextCompat.getColor(this, area.color)
        binding.rootGame.setBackgroundColor(areaColor)

        pelajaran = intent.getBooleanExtra(EXTRA_PELAJARAN, false)
        if (pelajaran) {
            // Dalam sesi belajar permainan harus diselesaikan: tidak ada tombol kembali.
            onBackPressedDispatcher.addCallback(this) { }
            binding.btnBack.visibility = View.INVISIBLE
            binding.btnReplay.visibility = View.GONE
            binding.btnHome.text = "Lanjut ▶"
        }

        binding.btnLanjut.setOnClickListener {
            binding.btnLanjut.visibility = View.GONE
            next()
        }
        binding.btnBack.setOnClickListener { finish() }
        binding.btnHome.setOnClickListener { finish() }
        binding.btnReplay.setOnClickListener { startGame() }
        binding.btnSpeak.setOnClickListener {
            if (binding.btnLanjut.visibility == View.VISIBLE) speak(penjelasan)
            else if (rounds[index].kind != Kind.SPEAK) speak(rounds[index].speech)
            else if (!locked) bacakanLaluDengar()
        }
        binding.btnMusic.bindMusicToggle()

        // Suara dibaca dengan Text-to-Speech bawaan Android, tanpa perlu izin apa pun.
        tts = Suara.buat(this) { mesin, siap ->
                ttsReady = siap
                // Mikrofon baru dibuka setelah contoh selesai dibacakan, agar tidak mendengar dirinya sendiri.
                mesin.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        handler.post { if (menungguDengar) mulaiDengar() }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) = Unit
                })
                if (ttsReady && rounds.isNotEmpty() && binding.layoutPlay.visibility == View.VISIBLE) {
                    speak(rounds[index].speech)
                }
        }

        if (game.id == "ucap_huruf") binding.btnMusic.visibility = View.GONE
        startGame()
    }

    override fun onResume() {
        super.onResume()
        pelajaranTampil = pelajaran
        didepan = true
        // Musik dimatikan saat latihan bicara agar tidak masuk ke mikrofon.
        if (game.id == "ucap_huruf") Audio.pause() else Audio.play(this, Song.PLAY)
    }

    override fun onPause() {
        pelajaranTampil = false
        didepan = false
        menungguDengar = false
        pendengar.berhenti()
        Audio.pause()
        tts?.stop()
        super.onPause()
    }

    override fun onDestroy() {
        pendengar.tutup()
        handler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    // ---------- ALUR PERMAINAN ----------

    private fun startGame() {
        handler.removeCallbacksAndMessages(null)
        rounds = game.makeRounds()
        if (rounds.first().kind == Kind.SPEAK) {
            rounds = rounds.drop(Progress.hurufMulai(this)).take(Progress.hurufPerSesi(this))
        }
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
        binding.btnLanjut.visibility = View.GONE
        locked = false
        missed = false
        binding.tvTitle.text = "${game.title}  ${index + 1}/${rounds.size}"
        binding.progressBar.progress = index
        binding.tvStars.text = "⭐ $stars"

        binding.tvEmoji.apply {
            text = round.emoji
            setTextSize(TypedValue.COMPLEX_UNIT_SP, round.size.toFloat())
            popIn()
        }
        binding.tvPrompt.text = round.prompt

        binding.tapContainer.removeAllViews()
        binding.tapContainer.visibility = View.GONE
        binding.slotsContainer.removeAllViews()
        binding.slotsContainer.visibility = View.GONE
        binding.optionsContainer.removeAllViews()

        when (round.kind) {
            Kind.CHOICE -> setupChoice(round)
            Kind.TAP_COUNT -> setupTapCount(round)
            Kind.SPELL -> setupSpell(round)
            Kind.SPEAK -> setupSpeak()
        }
        if (round.kind == Kind.SPEAK) bacakanLaluDengar() else speak(round.speech)
    }

    private fun next() {
        index++
        if (index < rounds.size) showRound() else finishGame()
    }

    private fun finishGame() {
        // Bintang terbaik disimpan pada skala 0..ROUNDS karena jumlah huruf bisa diatur.
        Progress.saveBest(this, game.id, stars * ROUNDS / rounds.size)
        if (rounds.first().kind == Kind.SPEAK) {
            Progress.setHurufMulai(this, rounds.last().word[0] - 'A' + 1)
        }
        if (pelajaran) Aturan.tandaiSelesai(this, game.id)
        binding.progressBar.progress = rounds.size
        binding.layoutPlay.visibility = View.GONE
        binding.layoutEnd.visibility = View.VISIBLE

        val perfect = stars == rounds.size
        binding.tvEndEmoji.text = when {
            perfect -> "🏆"
            stars >= 3 -> "🌟"
            else -> "🌱"
        }
        binding.tvEndTitle.text = when {
            perfect -> "Hebat sekali!"
            stars >= 3 -> "Kerja bagus!"
            else -> "Ayo main lagi, pasti bisa!"
        }
        binding.tvEndStars.text = "⭐".repeat(stars) + "☆".repeat(rounds.size - stars)
        binding.tvEndScore.text = "Kamu dapat $stars dari ${rounds.size} bintang"
        binding.tvEndEmoji.popIn()

        Audio.win(this)
        binding.rootGame.post { binding.rootGame.confetti(if (perfect) 46 else 26) }
        speak("${binding.tvEndTitle.text}. Kamu dapat $stars bintang")
    }

    /** Dipanggil setelah soal terjawab benar. Memberi bintang, suara, konfeti, lalu lanjut. */
    private fun celebrate(speech: String, big: Boolean = false) {
        locked = true
        menungguDengar = false
        pendengar.berhenti()
        val earned = !STAR_ONLY_FIRST_TRY || !missed
        if (earned) stars++
        binding.tvStars.text = "⭐ $stars"
        if (earned) binding.tvStars.bounce()

        if (big) Audio.win(this) else Audio.correct(this)
        binding.rootGame.confetti(if (big) 34 else 20)
        // Ulas jawabannya; anak yang menekan Lanjut bila sudah paham.
        val ulasan = rounds[index].ulasan.ifEmpty { speech }
        binding.tvPrompt.text = "✅ $ulasan"
        penjelasan = "${if (earned) PRAISE.random() else "Bagus, sudah benar!"} $ulasan"
        speak(penjelasan)
        handler.postDelayed({
            binding.btnLanjut.visibility = View.VISIBLE
            binding.btnLanjut.popIn()
        }, 1500)
    }

    // ---------- MODE 1: PILIH JAWABAN ----------

    private fun setupChoice(round: Round) {
        // Pilihan pendek (huruf, angka, satu gambar) dibuat berjajar besar. Selebihnya menurun.
        val compact = round.options.size >= 3 &&
                round.options.all { it.codePointCount(0, it.length) <= 2 }
        binding.optionsContainer.orientation =
            if (compact) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL

        round.options.forEachIndexed { choice, label ->
            val button = makeOption(label, choice, compact)
            button.setOnClickListener { onAnswer(choice, button) }
            binding.optionsContainer.addView(button)
            button.popIn(delay = 70L * choice)
        }
    }

    private fun onAnswer(choice: Int, button: MaterialButton) {
        if (locked) return

        if (choice == rounds[index].answer) {
            button.backgroundTintList = ColorStateList.valueOf(0xFFB9F6CA.toInt())
            button.strokeColor = ColorStateList.valueOf(CORRECT_GREEN)
            button.setTextColor(CORRECT_GREEN)
            button.bounce()
            celebrate("Jawabanmu benar.")
        } else {
            // Tidak ada kata "salah". Anak diajak mencoba lagi dengan lembut.
            missed = true
            button.shake()
            button.isEnabled = false
            button.alpha = 0.45f
            Audio.wrong(this)
            speak("Coba lagi ya")
        }
    }

    private fun makeOption(label: String, position: Int, compact: Boolean): MaterialButton {
        val tone = TONES[position % TONES.size]
        return MaterialButton(this).apply {
            text = label
            textSize = if (compact) 38f else 22f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setTextColor(tone)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(tone)
            strokeWidth = dp(4)
            cornerRadius = dp(24)
            insetTop = 0
            insetBottom = 0
            minimumHeight = dp(if (compact) 92 else 76)
            if (compact) {
                minWidth = 0
                minimumWidth = 0
                setPadding(0, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply {
                        marginStart = dp(5)
                        marginEnd = dp(5)
                    }
            } else {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(10) }
            }
        }
    }

    // ---------- MODE 2: KETUK & HITUNG ----------

    private fun setupTapCount(round: Round) {
        val container = binding.tapContainer
        container.visibility = View.VISIBLE
        var counted = 0

        // 5 benda -> 3 + 2, 8 benda -> 4 + 4, supaya selalu muat di layar.
        val perRow = if (round.count <= 4) round.count else (round.count + 1) / 2

        (0 until round.count).chunked(perRow).forEach { ids ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            ids.forEach { _ ->
                val item = TextView(this).apply {
                    text = round.tapEmoji
                    textSize = 44f
                    gravity = Gravity.CENTER
                }
                val badge = TextView(this).apply {
                    textSize = 22f
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setTextColor(areaColor)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.WHITE)
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
                    visibility = View.INVISIBLE
                }
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(7), dp(4), dp(7), dp(6))
                }
                cell.addView(item)
                cell.addView(badge)

                cell.setOnClickListener {
                    if (locked || badge.visibility == View.VISIBLE) return@setOnClickListener
                    counted++
                    badge.text = counted.toString()
                    badge.visibility = View.VISIBLE
                    badge.popIn()
                    item.bounce()
                    Audio.note(this, SCALE[(counted - 1) % SCALE.size])
                    speak(numberWords[counted])
                    if (counted == round.count) {
                        // Hitungan selesai: tunggu sebentar agar "delapan" tidak terpotong.
                        locked = true
                        handler.postDelayed({
                            if (isDestroyed) return@postDelayed
                            locked = false
                            celebrate(
                                "Ada ${numberWords[round.count]} ${round.tapName}.",
                                big = true
                            )
                        }, 900)
                    }
                }
                row.addView(cell)
                cell.popIn(delay = 60L * (counted + row.childCount))
            }
            container.addView(row)
        }
    }

    // ---------- MODE 3: SUSUN HURUF ----------

    private fun setupSpell(round: Round) {
        val slots = binding.slotsContainer
        slots.visibility = View.VISIBLE

        val slotViews = round.word.map {
            TextView(this).apply {
                textSize = 34f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(areaColor)
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(0x55FFFFFF)
                }
                layoutParams = LinearLayout.LayoutParams(0, dp(66), 1f).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                }
            }
        }
        slotViews.forEach { slots.addView(it) }

        binding.optionsContainer.orientation = LinearLayout.HORIZONTAL
        var filled = 0

        round.options.forEachIndexed { position, letter ->
            val tile = makeOption(letter, position, compact = true)
            tile.setOnClickListener {
                if (locked) return@setOnClickListener

                if (letter == round.word[filled].toString()) {
                    slotViews[filled].apply {
                        text = letter
                        (background as GradientDrawable).setColor(Color.WHITE)
                        popIn()
                    }
                    filled++
                    tile.isEnabled = false
                    tile.alpha = 0.25f
                    Audio.note(this, SCALE[(filled - 1) % SCALE.size])
                    speak(letter)

                    if (filled == round.word.length) {
                        locked = true
                        handler.postDelayed({
                            if (isDestroyed) return@postDelayed
                            celebrate(round.word.lowercase())
                        }, 700)
                    }
                } else {
                    missed = true
                    tile.shake()
                    Audio.wrong(this)
                    speak("Coba lagi ya")
                }
            }
            binding.optionsContainer.addView(tile)
            tile.popIn(delay = 70L * position)
        }
    }

    // ---------- MODE 4: DENGAR & UCAPKAN ----------

    private val tombolMik by lazy { makeOption("", 1, compact = false) }

    private fun setupSpeak() {
        pendengar.berhenti()
        percobaan = 0
        binding.optionsContainer.orientation = LinearLayout.VERTICAL
        tombolMik.text = "🎤 Ucapkan"
        tombolMik.setOnClickListener { if (!locked) mulaiDengar() }
        binding.optionsContainer.addView(tombolMik)
    }

    private fun bacakanLaluDengar() {
        pendengar.berhenti()
        tombolMik.text = "🔊 Dengarkan..."
        menungguDengar = true
        speak(rounds[index].speech)
        // Tanpa suara bacaan, langsung mendengarkan.
        if (!ttsReady) tombolMik.text = "🎤 Ucapkan"
    }

    private fun mulaiDengar() {
        menungguDengar = false
        if (!didepan || locked) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            tombolLanjut("Mikrofon belum diizinkan. Minta bantuan orang tua.")
            return
        }
        tombolMik.text = "⏳ Tunggu..."
        val huruf = rounds[index].word[0]
        val kata = rounds[index].tapName
        val siap = {
            tombolMik.text = "👂 Bicara sekarang!"
            tombolMik.bounce()
        }
        pendengar.dengar(huruf, kata, siap) { hasil, ket ->
            tombolMik.text = "🎤 Ucapkan"
            when (hasil) {
                Pendengar.Hasil.BENAR -> celebrate("$huruf untuk $kata.")
                Pendengar.Hasil.BELUM -> {
                    missed = true
                    tombolMik.shake()
                    // Ditampilkan agar orang tua tahu apa yang ditangkap mikrofon.
                    binding.tvPrompt.text = "Ucapkan: $huruf, $kata\n" +
                        if (ket.isEmpty()) "(belum terdengar)" else "(terdengar: $ket)"
                    if (++percobaan >= 3) tombolLanjut("Sudah berusaha, bagus!") else {
                        menungguDengar = true
                        speak("Coba lagi ya. $huruf, $kata")
                    }
                }
                Pendengar.Hasil.TIDAK_BISA -> tombolLanjut("Suara belum bisa dikenali.\n$ket")
            }
        }
    }

    /** Jalan keluar agar anak tidak pernah tersangkut bila suaranya tidak dikenali. Tanpa bintang. */
    private fun tombolLanjut(pesan: String) {
        binding.tvPrompt.text = pesan
        speak(pesan)
        if (binding.optionsContainer.childCount > 1) return
        val lanjut = makeOption("✅ Sudah saya ucapkan", 2, compact = false)
        lanjut.setOnClickListener {
            if (locked) return@setOnClickListener
            locked = true
            pendengar.berhenti()
            next()
        }
        binding.optionsContainer.addView(lanjut)
    }

    // ---------- SUARA ----------

    private fun speak(text: String) {
        if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tumbuh")
    }
}
