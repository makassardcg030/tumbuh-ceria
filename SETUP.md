# Setup Tumbuh Ceria (tanpa Android Studio)

1. Upload seluruh isi folder ini ke repo GitHub Anda (pada halaman repo: Add file → Upload files, lalu seret semua file dan folder).
2. Buka tab **Actions** → pilih **Bootstrap Gradle Wrapper** → **Run workflow**. Tunggu sampai hijau.
   Workflow ini menambahkan file `gradlew` dan folder `gradle/` ke repo.
3. Setelah itu, workflow **Build & Release** berjalan otomatis. Unduh APK debug dari tab Actions → artifact `debug-apk`.
4. Untuk rilis: buat tag `v1.0.0` di halaman Releases, atau jalankan `git tag v1.0.0 && git push origin v1.0.0`.
