# Setup Tumbuh Ceria (tanpa Android Studio)

1. Upload seluruh isi folder ini ke repo GitHub Anda (pada halaman repo: Add file → Upload files, lalu seret semua file dan folder).
2. Buka tab **Actions** → pilih **Bootstrap Gradle Wrapper** → **Run workflow**. Tunggu sampai hijau.
   Workflow ini menambahkan file `gradlew` dan folder `gradle/` ke repo.
3. Setelah itu, workflow **Build & Release** berjalan otomatis. Unduh APK debug dari tab Actions → artifact `debug-apk`.
4. Untuk rilis: buat tag `v1.0.0` di halaman Releases, atau jalankan `git tag v1.0.0 && git push origin v1.0.0`.

## Batas waktu HP

Buka aplikasi → **Menu Orang Tua** (paling bawah) → buat PIN → isi menit → **Aktifkan**.

- Waktu dihitung hanya saat layar menyala. Sisa waktu tetap tersimpan walau HP dimatikan.
- Waktu habis → 4 permainan (huruf, angka, sekitar, adab). Selesai → HP bebas lagi dan waktu diisi penuh.
- HP dimatikan saat belajar → setelah menyala kembali ke layar belajar, permainan yang sudah selesai tetap tercatat.

## Latihan ucapkan huruf

Pelajaran pertama bawaan: anak mendengar huruf lalu mengucapkannya, berurutan A–Z (6 huruf per sesi). Keduanya bisa diubah di Menu Orang Tua.

- Izinkan mikrofon lewat Menu Orang Tua.
- Perlu layanan suara Google. Agar jalan tanpa internet, unduh bahasa Indonesia untuk pengenalan suara offline. Suara anak dapat diproses oleh layanan tersebut.
- Pengenalan satu huruf tidak selalu tepat. Setelah 3 kali belum dikenali, muncul tombol untuk lanjut.

## Kunci ketat (sekali saja, perlu komputer)

Pasang **APK rilis** (bukan debug). Lakukan di HP anak:

1. Cadangkan data, lalu hapus semua akun (Google dan lainnya) dari Pengaturan → Akun. Hapus juga aplikasi ganda/ruang anak bila ada.
2. Aktifkan Opsi pengembang → USB debugging. Di HP Realme/Oppo, nyalakan juga "Disable permission monitoring" bila ada.
3. Sambungkan ke komputer yang punya [platform-tools](https://developer.android.com/tools/releases/platform-tools), lalu jalankan:

       adb shell dpm set-device-owner com.example.tumbuhceria/.kunci.AdminReceiver

4. Akun boleh ditambahkan lagi. Matikan USB debugging.
5. Di Realme/Oppo: izinkan **Mulai otomatis** dan matikan penghemat baterai untuk Tumbuh Ceria.

Untuk menghapus aplikasi: Menu Orang Tua → **Lepas kunci ketat**.
Jika PIN lupa saat kunci ketat aktif, satu-satunya jalan adalah reset pabrik.

## Merilis pembaruan

1. Sekali saja: isi Settings → Secrets and variables → Actions dengan `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Simpan cadangannya; kunci yang berbeda membuat pembaruan ditolak.
2. Setiap versi baru: Releases → Draft a new release → tag baru (`v1.1.0`, lalu `v1.2.0`, dst).
3. HP mengecek saat menyala dan saat aplikasi dibuka, lalu memasang otomatis (dengan kunci ketat). Repo harus tetap publik.

## Isi aplikasi

- **7 area bermain**: Berhitung, Huruf, Kognitif, Bahasa, Motorik, Sosial-Emosional, Kemandirian.
- **Berhitung**: Ketuk & Hitung (ketuk benda satu per satu, terdengar "satu, dua, tiga"), Berapa Banyak, Dengar & Pilih Angka, Tambah Buah, Mana Lebih Banyak, Angka Berikutnya.
- **Huruf**: Dengar & Pilih Huruf, Besar & Kecil, Huruf Awal, Huruf yang Hilang, Susun Huruf.
- **Musik & efek suara** dibuat lewat kode (`Audio.kt`), tanpa berkas audio dan tanpa izin. Tombol 🎵 mematikan/menyalakan musik.
- **Ikon**: dibuat sebagai PNG semua densitas (adaptive + legacy + monokrom). Versi 512 px untuk Play Store ada di `store/ic_launcher-512.png`.
- Menambah game: tulis fungsi pembuat soal di `Content.kt`, lalu daftarkan di `areas`. Layar tidak perlu diubah.
