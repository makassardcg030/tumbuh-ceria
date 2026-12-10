package com.example.tumbuhceria

import androidx.annotation.ColorRes

const val ROUNDS = 6

data class Round(
    val emoji: String,
    val prompt: String,
    val options: List<String>,
    val answer: Int
)

data class Game(
    val id: String,
    val title: String,
    val emoji: String,
    val makeRounds: () -> List<Round>
)

data class Area(
    val title: String,
    val emoji: String,
    @ColorRes val color: Int,
    val games: List<Game>
)

private data class Routine(
    val emoji: String,
    val question: String,
    val correct: String,
    val wrong: List<String>
)

private val animals = listOf(
    "🐶" to "Anjing", "🐱" to "Kucing", "🐟" to "Ikan", "🍎" to "Apel",
    "🚗" to "Mobil", "🌞" to "Matahari", "🌙" to "Bulan", "🏠" to "Rumah",
    "🐘" to "Gajah", "🐰" to "Kelinci"
)

private val colors = listOf(
    "merah" to "🔴", "biru" to "🔵", "hijau" to "🟢",
    "kuning" to "🟡", "oranye" to "🟠", "ungu" to "🟣"
)

private val feelings = listOf(
    "😊" to "Senang", "😢" to "Sedih", "😠" to "Marah", "😨" to "Takut", "😲" to "Kaget"
)

private val fruits = listOf("🍎", "🍌", "🍇", "🍓", "🍉", "🍒")

private val toyPlaces = listOf(
    "🧸" to "Keranjang mainan", "📚" to "Rak buku", "👟" to "Rak sepatu", "🍽️" to "Rak piring"
)

private val routines = listOf(
    Routine("🧼", "Sebelum makan, kita lakukan apa dulu?", "Cuci tangan", listOf("Main bola", "Tidur siang")),
    Routine("☀️", "Setelah bangun tidur, apa yang dilakukan?", "Merapikan tempat tidur", listOf("Main hujan-hujanan", "Makan permen")),
    Routine("🪥", "Sebelum tidur malam, apa yang dilakukan?", "Sikat gigi", listOf("Makan es krim", "Lari-larian")),
    Routine("👟", "Mau main di luar rumah, pakai apa di kaki?", "Sepatu", listOf("Topi", "Sarung tangan")),
    Routine("🛁", "Badan kotor setelah main, apa yang dilakukan?", "Mandi", listOf("Tidur di lantai", "Mencoret tembok"))
)

/** Satu pertanyaan: jawaban benar diletakkan di posisi acak. */
private fun round(correct: String, wrong: List<String>, emoji: String, prompt: String): Round {
    val options = (listOf(correct) + wrong).shuffled()
    return Round(emoji, prompt, options, options.indexOf(correct))
}

// ---------- KOGNITIF ----------

private fun countStars() = List(ROUNDS) {
    val n = (1..5).random()
    val wrong = (1..6).filter { it != n }.shuffled().take(2).map { it.toString() }
    round(n.toString(), wrong, List(n) { "⭐" }.joinToString(" "), "Ada berapa bintang?")
}

private fun colorMatch() = List(ROUNDS) {
    val (name, dot) = colors.random()
    val wrong = colors.filter { it.first != name }.shuffled().take(3).map { it.second }
    round(dot, wrong, "🎨", "Pilih yang warnanya $name!")
}

// ---------- BAHASA ----------

private fun guessPicture() = List(ROUNDS) {
    val (emoji, word) = animals.random()
    val wrong = animals.filter { it.second != word }.shuffled().take(2).map { it.second }
    round(word, wrong, emoji, "Ini gambar apa?")
}

private fun firstLetter() = List(ROUNDS) {
    val (emoji, word) = animals.random()
    val letter = word.first().uppercaseChar().toString()
    val wrong = ('A'..'Z').filter { it.toString() != letter }.shuffled().take(2).map { it.toString() }
    round(letter, wrong, emoji, "Huruf pertama dari gambar ini apa?")
}

// ---------- MOTORIK ----------

private fun followPattern() = List(ROUNDS) {
    val len = (2..3).random()
    val cycle = colors.map { it.second }.shuffled().take(len)
    val shown = (0 until 6).joinToString(" ") { cycle[it % len] }
    val next = cycle[6 % len]
    val wrong = colors.map { it.second }.filter { it != next }.shuffled().take(3)
    round(next, wrong, "$shown ❓", "Apa warna berikutnya?")
}

private fun findSame() = List(ROUNDS) {
    val target = fruits.random()
    val wrong = fruits.filter { it != target }.shuffled().take(3)
    round(target, wrong, target, "Cari gambar yang sama!")
}

// ---------- SOSIAL-EMOSIONAL ----------

private fun guessFeeling() = List(ROUNDS) {
    val (emoji, name) = feelings.random()
    val wrong = feelings.filter { it.second != name }.shuffled().take(2).map { it.second }
    round(name, wrong, emoji, "Dia sedang merasa apa?")
}

private fun shareFairly() = List(ROUNDS) {
    val total = listOf(4, 6, 8).random()
    val each = total / 2
    val wrong = listOf((each + 1).toString(), (each - 1).toString())
    round(
        each.toString(),
        wrong,
        List(total) { "🍪" }.joinToString(" "),
        "$total kue dibagi rata untuk 2 teman. Masing-masing dapat berapa?"
    )
}

// ---------- KEMANDIRIAN ----------

private fun routineSteps() = List(ROUNDS) {
    val r = routines.random()
    round(r.correct, r.wrong, r.emoji, r.question)
}

private fun tidyUp() = List(ROUNDS) {
    val (emoji, place) = toyPlaces.random()
    val wrong = toyPlaces.map { it.second }.filter { it != place }.shuffled().take(2)
    round(place, wrong, emoji, "Barang ini disimpan di mana?")
}

// ---------- DAFTAR AREA ----------

val areas: List<Area> = listOf(
    Area("Kognitif", "🧠", R.color.area_kognitif, listOf(
        Game("hitung_bintang", "Hitung Bintang", "⭐", ::countStars),
        Game("warna_ajaib", "Warna Ajaib", "🎨", ::colorMatch)
    )),
    Area("Bahasa", "💬", R.color.area_bahasa, listOf(
        Game("tebak_gambar", "Tebak Gambar", "🖼️", ::guessPicture),
        Game("huruf_awal", "Huruf Awal", "🔤", ::firstLetter)
    )),
    Area("Motorik", "🤸", R.color.area_motorik, listOf(
        Game("ikuti_pola", "Ikuti Pola", "🔁", ::followPattern),
        Game("cari_sama", "Cari yang Sama", "🔍", ::findSame)
    )),
    Area("Sosial-Emosional", "💛", R.color.area_sosial, listOf(
        Game("tebak_perasaan", "Tebak Perasaan", "🙂", ::guessFeeling),
        Game("berbagi_adil", "Berbagi Adil", "🤝", ::shareFairly)
    )),
    Area("Kemandirian", "🌟", R.color.area_kemandirian, listOf(
        Game("urutan_kegiatan", "Urutan Kegiatan", "📅", ::routineSteps),
        Game("rapikan_mainan", "Rapikan Mainan", "🧺", ::tidyUp)
    ))
)

fun findArea(gameId: String): Area? =
    areas.firstOrNull { area -> area.games.any { it.id == gameId } }
