package com.example.tumbuhceria

import android.animation.ObjectAnimator
import android.content.Context
import android.view.View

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
