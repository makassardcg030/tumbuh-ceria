package com.example.tumbuhceria

import android.animation.ObjectAnimator
import android.content.Context
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import kotlin.random.Random

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

/** Efek kenyal kecil saat disentuh, agar terasa seperti tombol mainan. */
fun View.bounce() {
    animate().scaleX(1.12f).scaleY(1.12f).setDuration(120).withEndAction {
        animate().scaleX(1f).scaleY(1f).setDuration(120).start()
    }.start()
}

/** Getaran lembut untuk jawaban yang belum tepat, tanpa rasa gagal yang keras. */
fun View.shake() {
    ObjectAnimator.ofFloat(this, View.TRANSLATION_X, 0f, 25f, -25f, 15f, -15f, 0f)
        .setDuration(450)
        .start()
}

/** Muncul membesar dengan efek memantul, seperti benda yang "pop" keluar. */
fun View.popIn(delay: Long = 0) {
    scaleX = 0f
    scaleY = 0f
    animate().scaleX(1f).scaleY(1f)
        .setStartDelay(delay)
        .setDuration(420)
        .setInterpolator(OvershootInterpolator(2.5f))
        .start()
}

/** Meluncur masuk dari bawah sambil memudar masuk. */
fun View.slideUpIn(delay: Long = 0) {
    alpha = 0f
    translationY = context.dp(36).toFloat()
    animate().alpha(1f).translationY(0f)
        .setStartDelay(delay)
        .setDuration(380)
        .start()
}

/** Bergoyang pelan terus-menerus. Hentikan dengan memanggil cancel() pada hasilnya. */
fun View.wobbleForever(): ObjectAnimator =
    ObjectAnimator.ofFloat(this, View.ROTATION, -7f, 7f).apply {
        duration = 900
        repeatCount = ObjectAnimator.INFINITE
        repeatMode = ObjectAnimator.REVERSE
        start()
    }

private val CONFETTI = listOf("🎉", "⭐", "✨", "🌟", "🎈", "💖", "🎊", "🌈")

/** Hujan konfeti dan bintang untuk merayakan jawaban benar. */
fun FrameLayout.confetti(count: Int = 24) {
    val w = width
    val h = height
    if (w == 0 || h == 0) return
    repeat(count) {
        val piece = TextView(context).apply {
            text = CONFETTI.random()
            textSize = (22..34).random().toFloat()
            isClickable = false
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
            x = Random.nextFloat() * (w - context.dp(48))
            y = -context.dp(60).toFloat()
        }
        addView(piece)
        piece.animate()
            .y(h * (0.55f + Random.nextFloat() * 0.45f))
            .rotation(Random.nextFloat() * 720f - 360f)
            .alpha(0f)
            .setStartDelay(Random.nextLong(0, 300))
            .setDuration(Random.nextLong(1000, 1700))
            .setInterpolator(AccelerateInterpolator(0.8f))
            .withEndAction { removeView(piece) }
            .start()
    }
}

/** Tombol musik: menyalakan atau mematikan musik latar dan efek suara. */
fun MaterialButton.bindMusicToggle() {
    fun refresh() {
        text = if (Progress.musicOn(context)) "🎵 Musik" else "🔇 Hening"
    }
    refresh()
    setOnClickListener {
        Audio.setMusicOn(context, !Progress.musicOn(context))
        refresh()
        bounce()
    }
}
