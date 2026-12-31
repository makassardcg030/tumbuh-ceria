package com.example.tumbuhceria.kunci

/** Susunan materi: satu permainan dari tiap kelompok, bergiliran supaya selalu ada yang baru. */
object Pelajaran {
    private val huruf = listOf("kenali_huruf", "suku_kata", "huruf_awal", "huruf_besar_kecil")
    private val angka = listOf("hitung_bintang", "berapa_banyak", "kenali_angka", "lebih_banyak", "tambah_buah")
    private val sekitar = listOf("warna_ajaib", "bentuk", "tebak_gambar", "anggota_tubuh", "suara_hewan")
    private val karakter = listOf("adab_baik", "tebak_perasaan", "urutan_kegiatan", "rapikan_mainan")

    private val kelompok = listOf(huruf, angka, sekitar, karakter)

    fun untukSesi(sesi: Int): List<String> = kelompok.map { it[sesi % it.size] }
}
