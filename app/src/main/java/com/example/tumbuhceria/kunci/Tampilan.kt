package com.example.tumbuhceria.kunci

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.tumbuhceria.R
import com.example.tumbuhceria.dp
import com.google.android.material.button.MaterialButton

/** Halaman sederhana: satu kolom yang bisa digulir. */
fun Activity.halaman(): LinearLayout {
    val kolom = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(32), dp(24), dp(32))
    }
    setContentView(ScrollView(this).apply {
        setBackgroundColor(ContextCompat.getColor(context, R.color.cream))
        addView(kolom)
    })
    return kolom
}

fun LinearLayout.tulisan(teks: String, ukuran: Float = 16f) {
    addView(TextView(context).apply {
        text = teks
        textSize = ukuran
        setTextColor(ContextCompat.getColor(context, R.color.ink))
        setPadding(0, 0, 0, context.dp(12))
    })
}

fun LinearLayout.tombol(teks: String, aksi: () -> Unit): MaterialButton {
    val t = MaterialButton(context).apply {
        text = teks
        textSize = 18f
        isAllCaps = false
        minimumHeight = context.dp(60)
        setOnClickListener { aksi() }
    }
    addView(t, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = context.dp(8) })
    return t
}

fun Context.kolomAngka(petunjuk: String, rahasia: Boolean = false) = EditText(this).apply {
    hint = petunjuk
    inputType = InputType.TYPE_CLASS_NUMBER or
        (if (rahasia) InputType.TYPE_NUMBER_VARIATION_PASSWORD else 0)
}

private var salah = 0
private var tundaSampai = 0L

/** Meminta PIN orang tua. Setelah 3 kali salah harus menunggu 30 detik. */
fun Activity.mintaPin(benar: () -> Unit) {
    val kini = android.os.SystemClock.elapsedRealtime()
    if (kini < tundaSampai) {
        Pembaruan.pesan(this, "Tunggu sebentar sebelum mencoba lagi")
        return
    }
    val isian = kolomAngka("PIN orang tua", rahasia = true)
    AlertDialog.Builder(this)
        .setTitle("Khusus orang tua")
        .setView(isian)
        .setPositiveButton("Buka") { _, _ ->
            if (Aturan.pinBenar(this, isian.text.toString())) {
                salah = 0
                benar()
            } else {
                if (++salah >= 3) {
                    salah = 0
                    tundaSampai = android.os.SystemClock.elapsedRealtime() + 30_000
                }
                Pembaruan.pesan(this, "PIN salah")
            }
        }
        .setNegativeButton("Batal", null)
        .show()
}
