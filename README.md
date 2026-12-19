# Maleo Scan

Aplikasi pemindai dan koreksi lembar jawaban otomatis (OMR) berbasis Android Native (Kotlin & Jetpack Compose), 100% offline.

## Cara Build File `.APK` di GitHub (Gratis & Otomatis)

Repository ini sudah dilengkapi workflow GitHub Actions (`.github/workflows/build-apk.yml`) yang langsung membangun file **`.APK` rilis yang ringan** (sudah melalui optimasi R8 & penyusutan resource) tanpa perlu menginstal Android Studio.

### Langkah-langkah:
1. **Push proyek ke GitHub** melalui tombol **Push to GitHub** di AI Studio (atau unggah hasil Export ZIP ke repository GitHub Anda).
2. Buka repository Anda di GitHub, lalu klik tab **Actions**.
3. Pilih workflow **Build Maleo Scan APK**.
   - Build berjalan otomatis setiap kali ada push ke branch `main`/`master`.
   - Anda juga bisa klik **Run workflow** kapan saja dan memilih jenis build (`release`, `debug`, atau `both`).
4. Setelah proses selesai (tanda centang hijau), gulir ke bagian bawah halaman hasil build (**Artifacts**) lalu klik **MaleoScan-APK** untuk mengunduh file `.APK`.
5. Ekstrak file ZIP hasil unduhan, pindahkan `MaleoScan-release.apk` ke HP Android, lalu instal langsung.

### Opsional: Kunci Tanda Tangan Permanen (Untuk Update Tanpa Uninstall / Play Store)
Secara bawaan, workflow otomatis membuat kunci sementara agar build langsung berhasil tanpa pengaturan tambahan. Jika Anda ingin pembaruan aplikasi di masa depan bisa menimpa versi lama tanpa uninstall, tambahkan 3 **Repository Secrets** di menu *Settings → Secrets and variables → Actions*:
- `KEYSTORE_BASE64`: isi file `.jks` Anda yang sudah di-encode ke Base64 (`base64 -w 0 my-upload-key.jks`) dengan alias `upload`
- `STORE_PASSWORD`: kata sandi keystore
- `KEY_PASSWORD`: kata sandi alias key
