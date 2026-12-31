package com.example.tumbuhceria

import androidx.annotation.ColorRes

const val ROUNDS = 6

/** Cara anak menjawab satu soal. */
enum class Kind {
    /** Pilih satu dari beberapa pilihan. */
    CHOICE,

    /** Ketuk benda satu per satu sambil berhitung. */
    TAP_COUNT,

    /** Susun huruf-huruf acak menjadi sebuah kata. */
    SPELL,

    /** Dengar huruf lalu ucapkan ke mikrofon. */
    SPEAK
}

data class Round(
    val emoji: String,
    val prompt: String,
    val options: List<String> = emptyList(),
    val answer: Int = 0,
    val kind: Kind = Kind.CHOICE,
    /** Kalimat yang dibacakan suara. Jika kosong, memakai [prompt]. */
    val speech: String = prompt,
    /** Ukuran (sp) tulisan besar di atas soal. */
    val size: Int = 64,
    /** Penjelasan yang ditampilkan dan dibacakan setelah jawaban benar. */
    val ulasan: String = "",
    // Khusus TAP_COUNT
    val tapEmoji: String = "",
    val tapName: String = "",
    val count: Int = 0,
    // Khusus SPELL
    val word: String = ""
)

data class Game(
    val id: String,
    val title: String,
    val emoji: String,
    val makeRounds: () -> List<Round>
)

data class Area(
    val title: String,
    val subtitle: String,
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

/** Kata-kata bergambar. Dipakai untuk tebak gambar, huruf awal, huruf hilang, dan susun huruf. */
private val vocab = listOf(
    "🐶" to "Anjing", "🐱" to "Kucing", "🐟" to "Ikan", "🍎" to "Apel",
    "🚗" to "Mobil", "🌞" to "Matahari", "🌙" to "Bulan", "🏠" to "Rumah",
    "🐘" to "Gajah", "🐰" to "Kelinci", "🦆" to "Bebek", "🐮" to "Sapi",
    "🐴" to "Kuda", "⚽" to "Bola", "📚" to "Buku", "🌸" to "Bunga",
    "🍌" to "Pisang", "🧢" to "Topi"
)

private val colors = listOf(
    "merah" to "🔴", "biru" to "🔵", "hijau" to "🟢",
    "kuning" to "🟡", "oranye" to "🟠", "ungu" to "🟣"
)

private val feelings = listOf(
    "😊" to "Senang", "😢" to "Sedih", "😠" to "Marah", "😨" to "Takut", "😲" to "Kaget"
)

private val fruits = listOf("🍎", "🍌", "🍇", "🍓", "🍉", "🍒")

private val countThings = listOf(
    "⭐" to "bintang", "🍎" to "apel", "🐟" to "ikan", "🎈" to "balon",
    "🐥" to "anak ayam", "🍓" to "stroberi", "🚗" to "mobil", "🌸" to "bunga"
)

private val animalSounds = listOf(
    Triple("🐶", "Guk guk!", "guk guk"),
    Triple("🐱", "Meong!", "meong"),
    Triple("🐮", "Mooo!", "mooo"),
    Triple("🐔", "Kukuruyuk!", "kukuruyuk"),
    Triple("🦆", "Kwek kwek!", "kwek kwek"),
    Triple("🐑", "Mbeee!", "mbeee")
)

private val animalNames = mapOf(
    "🐶" to "Anjing", "🐱" to "Kucing", "🐮" to "Sapi", "🐔" to "Ayam", "🦆" to "Bebek", "🐑" to "Domba"
)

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

val numberWords = listOf(
    "nol", "satu", "dua", "tiga", "empat", "lima",
    "enam", "tujuh", "delapan", "sembilan", "sepuluh"
)

// ---------- ALAT BANTU ----------

/** Satu pertanyaan pilihan: jawaban benar diletakkan di posisi acak. */
private fun choice(
    correct: String,
    wrong: List<String>,
    emoji: String,
    prompt: String,
    speech: String = prompt,
    size: Int = 64,
    ulasan: String = ""
): Round {
    val options = (listOf(correct) + wrong).shuffled()
    return Round(emoji, prompt, options, options.indexOf(correct), speech = speech, size = size, ulasan = ulasan)
}

/** Menyusun [n] benda menjadi baris-baris berisi paling banyak 5 benda. */
private fun rows(emoji: String, n: Int): String =
    List(n) { emoji }.chunked(5).joinToString("\n") { it.joinToString(" ") }

private fun randomLetters(except: Char, count: Int): List<Char> =
    ('A'..'Z').filter { it != except }.shuffled().take(count)

// ---------- BERHITUNG ----------

/** Anak mengetuk benda satu per satu dan mendengar hitungannya: satu, dua, tiga... */
private fun tapCount() = List(ROUNDS) {
    val (emoji, name) = countThings.random()
    Round(
        emoji = "👆",
        prompt = "Ketuk dan hitung $name-nya!",
        kind = Kind.TAP_COUNT,
        size = 56,
        tapEmoji = emoji,
        tapName = name,
        count = (2..8).random()
    )
}

private fun howMany() = List(ROUNDS) {
    val (emoji, name) = countThings.random()
    val n = (1..10).random()
    val wrong = (1..10).filter { it != n }.shuffled().take(2).map { it.toString() }
    choice(n.toString(), wrong, rows(emoji, n), "Ada berapa $name?", size = 40,
        ulasan = "Kita hitung: ${(1..n).joinToString(", ") { numberWords[it] }}. Ada ${numberWords[n]} $name.")
}

private fun hearNumber() = List(ROUNDS) {
    val n = (0..10).random()
    val wrong = (0..10).filter { it != n }.shuffled().take(2).map { it.toString() }
    choice(n.toString(), wrong, "👂", "Mana angka ${numberWords[n]}?", size = 88,
        ulasan = "Ini angka $n, dibaca ${numberWords[n]}.")
}

private fun addFruit() = List(ROUNDS) {
    val a = (1..4).random()
    val b = (1..5).random()
    val sum = a + b
    val e = fruits.random()
    val wrong = listOf(sum + 1, sum - 1, sum + 2).filter { it > 0 }.shuffled().take(2).map { it.toString() }
    choice(
        correct = sum.toString(),
        wrong = wrong,
        emoji = "${List(a) { e }.joinToString("")}  ➕  ${List(b) { e }.joinToString("")}",
        prompt = "$a + $b = ?",
        speech = "${numberWords[a]} tambah ${numberWords[b]} sama dengan berapa?",
        size = 40,
        ulasan = "${numberWords[a]} tambah ${numberWords[b]} sama dengan ${numberWords[sum]}."
    )
}

private fun moreOrLess() = List(ROUNDS) {
    val e = fruits.random()
    val a = (1..5).random()
    var b = (1..5).random()
    while (b == a) b = (1..5).random()
    val askMore = (0..1).random() == 0
    val options = listOf(List(a) { e }.joinToString(" "), List(b) { e }.joinToString(" "))
    val bigger = if (a > b) 0 else 1
    Round(
        emoji = "🤔",
        prompt = if (askMore) "Mana yang lebih banyak?" else "Mana yang lebih sedikit?",
        options = options,
        answer = if (askMore) bigger else 1 - bigger,
        ulasan = "${numberWords[maxOf(a, b)]} lebih banyak daripada ${numberWords[minOf(a, b)]}.",
        size = 80
    )
}

private fun nextNumber() = List(ROUNDS) {
    val start = (1..6).random()
    val next = start + 3
    val wrong = listOf(next - 1, next + 1, next + 2).shuffled().take(2).map { it.toString() }
    choice(
        next.toString(), wrong,
        "$start  ${start + 1}  ${start + 2}  ❓",
        "Angka berikutnya apa?",
        size = 44,
        ulasan = "Urutannya: ${(start..next).joinToString(", ") { numberWords[it] }}."
    )
}

// ---------- HURUF ----------

private fun hearLetter() = List(ROUNDS) {
    val l = ('A'..'Z').random()
    choice(
        l.toString(), randomLetters(l, 2).map { it.toString() },
        "👂", "Mana huruf $l?", "Mana huruf $l?", size = 88,
        ulasan = "Ini huruf $l."
    )
}

private fun bigSmall() = List(ROUNDS) {
    val l = ('A'..'Z').random()
    val wrong = randomLetters(l, 2).map { it.lowercaseChar().toString() }
    choice(
        l.lowercaseChar().toString(), wrong,
        "$l", "Mana huruf kecil dari $l?", "Mana huruf kecilnya huruf $l?", size = 110,
        ulasan = "Huruf besar $l, huruf kecilnya ${l.lowercaseChar()}."
    )
}

private fun firstLetter() = List(ROUNDS) {
    val (emoji, word) = vocab.random()
    val letter = word.first().uppercaseChar()
    choice(
        letter.toString(), randomLetters(letter, 2).map { it.toString() },
        emoji, "$word dimulai dengan huruf apa?",
        "Ini $word. $word dimulai dengan huruf apa?", size = 88,
        ulasan = "$word dimulai dengan huruf $letter."
    )
}

private fun missingLetter() = List(ROUNDS) {
    val (emoji, word) = vocab.filter { it.second.length in 3..6 }.random()
    val up = word.uppercase()
    val hole = (1 until up.length).random()
    val shown = up.mapIndexed { i, c -> if (i == hole) "_" else c.toString() }.joinToString(" ")
    choice(
        up[hole].toString(), randomLetters(up[hole], 2).map { it.toString() },
        "$emoji\n$shown", "Huruf apa yang hilang?",
        "Huruf apa yang hilang dari kata $word?", size = 48,
        ulasan = "Huruf yang hilang ${up[hole]}. ${up.toList().joinToString(", ")}, dibaca $word."
    )
}

/** Susun huruf acak menjadi kata. Setiap ketukan yang benar dibacakan hurufnya. */
private fun spellWord() = List(ROUNDS) {
    val (emoji, word) = vocab.filter { it.second.length <= 5 }.random()
    val up = word.uppercase()
    Round(
        emoji = emoji,
        prompt = "Susun huruf menjadi kata!",
        speech = "Susun huruf menjadi kata $word",
        options = up.map { it.toString() }.shuffled(),
        kind = Kind.SPELL,
        size = 88,
        word = up,
        ulasan = "${up.toList().joinToString(", ")}, dibaca $word."
    )
}

// ---------- KOGNITIF ----------

private fun colorMatch() = List(ROUNDS) {
    val (name, dot) = colors.random()
    val wrong = colors.filter { it.first != name }.shuffled().take(3).map { it.second }
    choice(dot, wrong, "🎨", "Pilih yang warnanya $name!", size = 88,
        ulasan = "Ini warna $name.")
}

private fun oddOneOut() = List(ROUNDS) {
    val picks = fruits.shuffled()
    val same = picks[0]
    val odd = picks[1]
    val oddIndex = (0..3).random()
    Round(
        emoji = "🧐",
        prompt = "Mana yang berbeda?",
        options = List(4) { if (it == oddIndex) odd else same },
        answer = oddIndex,
        ulasan = "Yang ini berbeda. Gambar lainnya sama semua.",
        size = 88
    )
}

// ---------- BAHASA ----------

private fun guessPicture() = List(ROUNDS) {
    val (emoji, word) = vocab.random()
    val wrong = vocab.filter { it.second != word }.shuffled().take(2).map { it.second }
    choice(word, wrong, emoji, "Ini gambar apa?", size = 88, ulasan = "Ini gambar $word.")
}

private fun animalSound() = List(ROUNDS) {
    val (emoji, written, spoken) = animalSounds.random()
    val wrong = animalSounds.filter { it.first != emoji }.shuffled().take(2).map { it.first }
    choice(
        emoji, wrong,
        "🔊\n$written", "Siapa yang bersuara begitu?",
        "Siapa yang bersuara $spoken?", size = 48,
        ulasan = "${animalNames.getValue(emoji)} bersuara $spoken."
    )
}

// ---------- MOTORIK ----------

private fun followPattern() = List(ROUNDS) {
    val len = (2..3).random()
    val cycle = colors.map { it.second }.shuffled().take(len)
    val shown = (0 until 6).joinToString(" ") { cycle[it % len] }
    val next = cycle[6 % len]
    val wrong = colors.map { it.second }.filter { it != next }.shuffled().take(3)
    val nama = cycle.map { dot -> colors.first { it.second == dot }.first }
    choice(next, wrong, "$shown ❓", "Apa warna berikutnya?", size = 32,
        ulasan = "Polanya ${nama.joinToString(", ")}, lalu berulang. Jadi berikutnya ${nama[6 % len]}.")
}

private fun findSame() = List(ROUNDS) {
    val target = fruits.random()
    val wrong = fruits.filter { it != target }.shuffled().take(3)
    choice(target, wrong, target, "Cari gambar yang sama!", size = 96, ulasan = "Betul, gambarnya sama persis.")
}

// ---------- SOSIAL-EMOSIONAL ----------

private fun guessFeeling() = List(ROUNDS) {
    val (emoji, name) = feelings.random()
    val wrong = feelings.filter { it.second != name }.shuffled().take(2).map { it.second }
    choice(name, wrong, emoji, "Dia sedang merasa apa?", size = 96, ulasan = "Dia sedang merasa ${name.lowercase()}.")
}

private fun shareFairly() = List(ROUNDS) {
    val total = listOf(4, 6, 8).random()
    val each = total / 2
    val wrong = listOf((each + 1).toString(), (each - 1).toString())
    choice(
        each.toString(), wrong, rows("🍪", total),
        "$total kue dibagi rata untuk 2 teman. Masing-masing dapat berapa?",
        size = 40,
        ulasan = "$total kue dibagi dua. Setiap teman dapat ${numberWords[each]} kue."
    )
}

// ---------- KEMANDIRIAN ----------

private fun routineSteps() = List(ROUNDS) {
    val r = routines.random()
    choice(r.correct, r.wrong, r.emoji, r.question, size = 88,
        ulasan = "${r.question} Jawabannya: ${r.correct}.")
}

private fun tidyUp() = List(ROUNDS) {
    val (emoji, place) = toyPlaces.random()
    val wrong = toyPlaces.map { it.second }.filter { it != place }.shuffled().take(2)
    choice(place, wrong, emoji, "Barang ini disimpan di mana?", size = 88,
        ulasan = "Barang ini disimpan di ${place.lowercase()}.")
}

// ---------- TAMBAHAN USIA 4-5 TAHUN ----------

private fun syllables() = List(ROUNDS) {
    val consonant = "bcdmnpst".random()
    val all = "aiueo".map { "$consonant$it" }.shuffled()
    choice(all[0], all.subList(1, 3), "👂", "Mana suku kata ${all[0]}?", size = 88,
        ulasan = "$consonant dan ${all[0].last()}, dibaca ${all[0]}.")
}

private val shapes = listOf(
    "lingkaran" to "⚪", "kotak" to "⬜", "segitiga" to "🔺", "bintang" to "⭐", "hati" to "❤️"
)

private fun shapeMatch() = List(ROUNDS) {
    val (name, picture) = shapes.random()
    val wrong = shapes.filter { it.first != name }.shuffled().take(2).map { it.second }
    choice(picture, wrong, "🔷", "Mana yang bentuknya $name?", size = 88)
}

private val bodyParts = listOf(
    "👁️" to "mata", "👂" to "telinga", "👃" to "hidung", "👄" to "mulut", "✋" to "tangan", "🦶" to "kaki"
)

private fun bodyMatch() = List(ROUNDS) {
    val (picture, name) = bodyParts.random()
    val wrong = bodyParts.filter { it.second != name }.shuffled().take(2).map { it.first }
    choice(picture, wrong, "🧒", "Mana gambar $name?", size = 88)
}

private val manners = listOf(
    Routine("🎁", "Kalau diberi hadiah, kita bilang apa?", "Terima kasih", listOf("Diam saja", "Mana lagi")),
    Routine("🙇", "Kalau tidak sengaja menyenggol teman, kita bilang apa?", "Maaf", listOf("Awas", "Biarkan saja")),
    Routine("🙏", "Kalau mau minta bantuan, kita bilang apa?", "Tolong", listOf("Cepat", "Sini")),
    Routine("🍚", "Sebelum makan, kita apa?", "Berdoa", listOf("Berteriak", "Berlari")),
    Routine("🚪", "Mau masuk rumah orang, kita apa dulu?", "Ketuk pintu dan beri salam", listOf("Langsung masuk", "Tendang pintu")),
    Routine("👵", "Bertemu kakek dan nenek, kita apa?", "Memberi salam", listOf("Bersembunyi", "Menjulurkan lidah"))
)

private fun goodManners() = List(ROUNDS) {
    val r = manners.random()
    choice(r.correct, r.wrong, r.emoji, r.question, size = 88,
        ulasan = "${r.question} Jawabannya: ${r.correct}.")
}

// ---------- DENGAR & UCAPKAN ----------

val contohHuruf = listOf(
    "Apel" to "🍎", "Bola" to "⚽", "Cicak" to "🦎", "Domba" to "🐑", "Ember" to "🪣", "Foto" to "📷",
    "Gajah" to "🐘", "Harimau" to "🐯", "Ikan" to "🐟", "Jeruk" to "🍊", "Kucing" to "🐱", "Lampu" to "💡",
    "Mobil" to "🚗", "Nanas" to "🍍", "Obat" to "💊", "Payung" to "☂️", "Quran" to "📖", "Rumah" to "🏠",
    "Sapi" to "🐮", "Topi" to "🧢", "Ular" to "🐍", "Vas" to "🏺", "Wortel" to "🥕", "Xilofon" to "🎼",
    "Yoyo" to "🪀", "Zebra" to "🦓"
)

/** Seluruh alfabet berurutan; GameActivity mengambil beberapa huruf tiap sesi. */
private fun sayLetters() = ('A'..'Z').map { l ->
    val (kata, gambar) = contohHuruf[l - 'A']
    Round(
        // Gambar lama seperti 🪣 dan 🪀 bisa tampil kotak di Android lama, tetapi katanya tetap tertulis.
        emoji = "$l ${l.lowercaseChar()}\n$gambar",
        prompt = "Ucapkan: $l, $kata",
        speech = "$l. $kata. Ayo ucapkan, $l, $kata",
        kind = Kind.SPEAK,
        size = 80,
        tapName = kata,
        ulasan = "$l untuk $kata.",
        word = l.toString()
    )
}

// ---------- DAFTAR AREA ----------

val areas: List<Area> = listOf(
    Area("Berhitung", "Hitung, tambah & angka", "🔢", R.color.area_berhitung, listOf(
        Game("hitung_bintang", "Ketuk & Hitung", "👆", ::tapCount),
        Game("berapa_banyak", "Berapa Banyak?", "🧮", ::howMany),
        Game("kenali_angka", "Dengar & Pilih Angka", "👂", ::hearNumber),
        Game("tambah_buah", "Tambah Buah", "➕", ::addFruit),
        Game("lebih_banyak", "Mana Lebih Banyak?", "⚖️", ::moreOrLess),
        Game("angka_berikutnya", "Angka Berikutnya", "➡️", ::nextNumber)
    )),
    Area("Huruf", "Kenali huruf & susun kata", "🔤", R.color.area_huruf, listOf(
        Game("ucap_huruf", "Dengar & Ucapkan Huruf", "🎤", ::sayLetters),
        Game("kenali_huruf", "Dengar & Pilih Huruf", "👂", ::hearLetter),
        Game("huruf_besar_kecil", "Besar & Kecil", "🅰️", ::bigSmall),
        Game("suku_kata", "Suku Kata", "🗣️", ::syllables),
        Game("huruf_awal", "Huruf Awal", "🔤", ::firstLetter),
        Game("huruf_hilang", "Huruf yang Hilang", "❓", ::missingLetter),
        Game("susun_huruf", "Susun Huruf", "🧩", ::spellWord)
    )),
    Area("Kognitif", "Warna & logika", "🧠", R.color.area_kognitif, listOf(
        Game("warna_ajaib", "Warna Ajaib", "🎨", ::colorMatch),
        Game("mana_beda", "Mana yang Beda?", "🧐", ::oddOneOut),
        Game("bentuk", "Kenali Bentuk", "🔷", ::shapeMatch),
        Game("anggota_tubuh", "Anggota Tubuh", "🧒", ::bodyMatch)
    )),
    Area("Bahasa", "Kosakata & suara", "💬", R.color.area_bahasa, listOf(
        Game("tebak_gambar", "Tebak Gambar", "🖼️", ::guessPicture),
        Game("suara_hewan", "Suara Hewan", "🐮", ::animalSound)
    )),
    Area("Motorik", "Pola & ketelitian", "🤸", R.color.area_motorik, listOf(
        Game("ikuti_pola", "Ikuti Pola", "🔁", ::followPattern),
        Game("cari_sama", "Cari yang Sama", "🔍", ::findSame)
    )),
    Area("Sosial-Emosional", "Perasaan & berbagi", "💛", R.color.area_sosial, listOf(
        Game("tebak_perasaan", "Tebak Perasaan", "🙂", ::guessFeeling),
        Game("berbagi_adil", "Berbagi Adil", "🤝", ::shareFairly),
        Game("adab_baik", "Adab Baik", "🙏", ::goodManners)
    )),
    Area("Kemandirian", "Kebiasaan & kerapian", "🌟", R.color.area_kemandirian, listOf(
        Game("urutan_kegiatan", "Urutan Kegiatan", "📅", ::routineSteps),
        Game("rapikan_mainan", "Rapikan Mainan", "🧺", ::tidyUp)
    ))
)

fun findArea(gameId: String): Area? =
    areas.firstOrNull { area -> area.games.any { it.id == gameId } }
