package com.example.tumbuhceria

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/** Dua lagu latar. Keduanya ditulis sendiri (tangga nada pentatonik C mayor), bukan lagu berhak cipta. */
enum class Song { MENU, PLAY }

/**
 * Musik latar dan efek suara.
 *
 * Semua suara dibuat lewat kode (sintesis bunyi kotak musik) sehingga tidak ada berkas audio
 * dan tidak ada izin yang diperlukan. Suara bacaan (Text-to-Speech) ada di GameActivity.
 */
object Audio {
    private const val SR = 16000

    private val main = Handler(Looper.getMainLooper())
    private val cache = HashMap<Song, ShortArray>()

    private var track: AudioTrack? = null
    private var playing: Song? = null
    private var wanted: Song = Song.MENU
    private var generation = 0

    private val stopRunnable = Runnable { stopNow() }

    // ---------- MUSIK LATAR ----------

    /** Dipanggil di onResume. Tidak melakukan apa-apa jika lagu yang sama sudah berputar. */
    fun play(context: Context, song: Song) {
        val app = context.applicationContext
        main.removeCallbacks(stopRunnable)
        wanted = song
        if (!Progress.musicOn(app)) return
        if (playing == song && track != null) return

        stopNow()
        playing = song
        val gen = ++generation
        Thread {
            val pcm = synchronized(cache) { cache.getOrPut(song) { renderSong(song) } }
            main.post { if (gen == generation) start(pcm) }
        }.start()
    }

    /** Dipanggil di onPause. Ditunda sebentar agar pindah layar tidak membuat lagu putus. */
    fun pause() {
        main.removeCallbacks(stopRunnable)
        main.postDelayed(stopRunnable, 600)
    }

    fun setMusicOn(context: Context, on: Boolean) {
        Progress.setMusicOn(context, on)
        if (on) play(context, wanted) else stopNow()
    }

    private fun start(pcm: ShortArray) {
        try {
            val t = buildTrack(pcm)
            t.setLoopPoints(0, pcm.size, -1)
            t.setVolume(0.30f)
            t.play()
            track = t
        } catch (e: Exception) {
            track = null
        }
    }

    private fun stopNow() {
        generation++
        playing = null
        track?.let {
            try {
                it.stop()
            } catch (e: Exception) {
            }
            it.release()
        }
        track = null
    }

    private fun buildTrack(pcm: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SR)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        t.write(pcm, 0, pcm.size)
        return t
    }

    // ---------- EFEK SUARA ----------

    private val sfxCorrect by lazy { renderSequence(listOf(72 to 0.0, 76 to 0.11, 79 to 0.22, 84 to 0.33), 0.30) }
    private val sfxWin by lazy {
        renderSequence(
            listOf(72 to 0.0, 76 to 0.12, 79 to 0.24, 84 to 0.36, 79 to 0.52, 84 to 0.64, 88 to 0.80),
            0.55
        )
    }
    private val sfxWrong by lazy { renderSequence(listOf(60 to 0.0, 57 to 0.16), 0.22) }

    fun correct(context: Context) = sfx(context, sfxCorrect)
    fun win(context: Context) = sfx(context, sfxWin)
    fun wrong(context: Context) = sfx(context, sfxWrong)

    /** Satu nada lonceng. Dipakai saat mengetuk benda: do, re, mi, ... naik satu per satu. */
    fun note(context: Context, midi: Int) = sfx(context, renderSequence(listOf(midi to 0.0), 0.30))

    private fun sfx(context: Context, pcm: ShortArray) {
        if (!Progress.musicOn(context)) return
        try {
            val t = buildTrack(pcm)
            t.setVolume(0.85f)
            t.play()
            val ms = pcm.size * 1000L / SR + 150
            main.postDelayed({
                try {
                    t.stop()
                } catch (e: Exception) {
                }
                t.release()
            }, ms)
        } catch (e: Exception) {
        }
    }

    // ---------- SINTESIS ----------

    private class Ev(val midi: Int, val start: Double, val dur: Double, val amp: Float, val bass: Boolean)

    private fun freq(midi: Int) = 440.0 * 2.0.pow((midi - 69) / 12.0)

    /** Satu nada: melodi berbunyi seperti kotak musik, bass lebih bulat dan pendek. */
    private fun addNote(buf: FloatArray, ev: Ev, loop: Boolean) {
        val f = freq(ev.midi)
        val start = (ev.start * SR).toInt()
        val body = (ev.dur * SR).toInt()
        val tail = (0.20 * SR).toInt()
        val attack = (0.008 * SR).toInt()
        val decay = if (ev.bass) 2.4 else 3.2
        for (i in 0 until body + tail) {
            val t = i.toDouble() / SR
            var env = if (i < attack) i.toDouble() / attack else exp(-(t - attack.toDouble() / SR) * decay)
            if (i > body) env *= max(0.0, 1.0 - (i - body).toDouble() / tail)
            val w = 2.0 * PI * f * t
            val s = if (ev.bass) {
                sin(w) + 0.6 * sin(2 * w)
            } else {
                sin(w) + 0.35 * sin(2 * w) + 0.12 * sin(3 * w)
            }
            var idx = start + i
            if (idx >= buf.size) {
                if (!loop) break
                idx %= buf.size
            }
            buf[idx] += (s * env * ev.amp).toFloat()
        }
    }

    private fun toPcm(buf: FloatArray): ShortArray {
        var peak = 0f
        for (v in buf) peak = max(peak, abs(v))
        val gain = if (peak > 0f) 0.8f / peak else 1f
        return ShortArray(buf.size) { (buf[it] * gain * Short.MAX_VALUE).toInt().toShort() }
    }

    private fun renderSequence(notes: List<Pair<Int, Double>>, noteLen: Double): ShortArray {
        val total = notes.maxOf { it.second } + noteLen + 0.4
        val buf = FloatArray((total * SR).toInt())
        notes.forEach { (midi, at) -> addNote(buf, Ev(midi, at, noteLen, 0.6f, false), false) }
        return toPcm(buf)
    }

    private fun renderSong(song: Song): ShortArray {
        val bpm = if (song == Song.MENU) 96.0 else 116.0
        val melody = if (song == Song.MENU) MELODY_MENU else MELODY_PLAY
        val beat = 60.0 / bpm
        val totalBeats = 32.0
        val buf = FloatArray((totalBeats * beat * SR).toInt())

        var at = 0.0
        melody.forEach { (midi, beats) ->
            addNote(buf, Ev(midi, at * beat, beats * beat * 0.95, 0.55f, false), true)
            at += beats
        }

        // Bass: akar pada ketukan ganjil, kuint pada ketukan genap.
        BASS_ROOTS.forEachIndexed { bar, root ->
            if (song == Song.MENU) {
                addNote(buf, Ev(root, (bar * 4 + 0) * beat, beat * 1.8, 0.30f, true), true)
                addNote(buf, Ev(root + 7, (bar * 4 + 2) * beat, beat * 1.8, 0.22f, true), true)
            } else {
                for (b in 0 until 4) {
                    val m = if (b % 2 == 0) root else root + 7
                    addNote(buf, Ev(m, (bar * 4 + b) * beat, beat * 0.8, 0.26f, true), true)
                }
            }
        }
        return toPcm(buf)
    }

    // Pasangan (nada MIDI, panjang dalam ketukan). Delapan birama masing-masing 4 ketukan.
    private val MELODY_MENU = listOf(
        64 to 1.0, 67 to 1.0, 69 to 1.0, 67 to 1.0,
        64 to 2.0, 62 to 1.0, 60 to 1.0,
        62 to 1.0, 64 to 1.0, 67 to 1.0, 64 to 1.0,
        62 to 2.0, 60 to 2.0,
        67 to 1.0, 69 to 1.0, 72 to 1.0, 69 to 1.0,
        67 to 2.0, 64 to 1.0, 67 to 1.0,
        69 to 1.0, 67 to 1.0, 64 to 1.0, 62 to 1.0,
        60 to 4.0
    )

    private val MELODY_PLAY = listOf(
        72 to 0.5, 69 to 0.5, 67 to 0.5, 69 to 0.5, 72 to 1.0, 67 to 1.0,
        64 to 0.5, 67 to 0.5, 69 to 0.5, 67 to 0.5, 64 to 2.0,
        69 to 0.5, 72 to 0.5, 74 to 0.5, 72 to 0.5, 69 to 1.0, 67 to 1.0,
        64 to 1.0, 62 to 1.0, 60 to 2.0,
        67 to 0.5, 64 to 0.5, 67 to 0.5, 69 to 0.5, 72 to 1.0, 69 to 1.0,
        67 to 0.5, 64 to 0.5, 62 to 0.5, 64 to 0.5, 67 to 2.0,
        69 to 0.5, 67 to 0.5, 64 to 0.5, 62 to 0.5, 64 to 1.0, 67 to 1.0,
        62 to 1.0, 60 to 1.0, 60 to 2.0
    )

    // C, C, Am, Am, C, C, G, C
    private val BASS_ROOTS = listOf(48, 48, 45, 45, 48, 48, 43, 48)
}
