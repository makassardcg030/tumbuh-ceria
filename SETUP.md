# Setup Tumbuh Ceria (tanpa Android Studio)

1. Upload seluruh isi folder ini ke repo GitHub Anda (pada halaman repo: Add file → Upload files, lalu seret semua file dan folder).
2. Buka tab **Actions** → pilih **Bootstrap Gradle Wrapper** → **Run workflow**. Tunggu sampai hijau.
   Workflow ini menambahkan file `gradlew` dan folder `gradle/` ke repo.
3. Setelah itu, workflow **Build & Release** berjalan otomatis. Unduh APK debug dari tab Actions → artifact `debug-apk`.
4. Untuk rilis: buat tag `v1.0.0` di halaman Releases, atau jalankan `git tag v1.0.0 && git push origin v1.0.0`.

## Isi aplikasi

- **7 area bermain**: Berhitung, Huruf, Kognitif, Bahasa, Motorik, Sosial-Emosional, Kemandirian.
- **Berhitung**: Ketuk & Hitung (ketuk benda satu per satu, terdengar "satu, dua, tiga"), Berapa Banyak, Dengar & Pilih Angka, Tambah Buah, Mana Lebih Banyak, Angka Berikutnya.
- **Huruf**: Dengar & Pilih Huruf, Besar & Kecil, Huruf Awal, Huruf yang Hilang, Susun Huruf.
- **Musik & efek suara** dibuat lewat kode (`Audio.kt`), tanpa berkas audio dan tanpa izin. Tombol 🎵 mematikan/menyalakan musik.
- **Ikon**: dibuat sebagai PNG semua densitas (adaptive + legacy + monokrom). Versi 512 px untuk Play Store ada di `store/ic_launcher-512.png`.
- Menambah game: tulis fungsi pembuat soal di `Content.kt`, lalu daftarkan di `areas`. Layar tidak perlu diubah.
