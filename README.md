# DisiplinKu

<!-- APK_DOWNLOAD_START -->
[![Unduh APK Android](https://img.shields.io/badge/Unduh_APK-Android-1B5E4B?style=for-the-badge&logo=android&logoColor=white)](https://github.com/afgan12-co/Disiplinku/releases/latest/download/DisiplinKu-debug.apk)

**[Klik di sini untuk langsung mengunduh DisiplinKu-debug.apk (Android)](https://github.com/afgan12-co/Disiplinku/releases/latest/download/DisiplinKu-debug.apk)**
<!-- APK_DOWNLOAD_END -->

Aplikasi Android untuk membangun pola kebiasaan yang teratur dan jelas dengan pengingat harian inspiratif, grafik kemajuan, catatan harian, evaluasi harian, mode gelap, serta widget layar utama interaktif.

## Cara Instal di HP Android (Xiaomi 15T & Android Lainnya)

1. Unduh **`DisiplinKu-debug.apk`** dari tombol unduh di atas atau dari halaman **Releases** repositori ini.
2. Buka file yang sudah terunduh, lalu izinkan **Instal dari Sumber Tidak Dikenal** jika diminta oleh sistem.
3. Khusus **HP Xiaomi (HyperOS/MIUI)**: setelah terinstal, buka **Info Aplikasi > Penghemat Baterai > Tanpa Pembatasan** dan aktifkan **Notifikasi** agar pengingat harian dan pembaruan widget berjalan lancar.

## Konfigurasi Build APK

Sebelum menjalankan workflow **Build DisiplinKu Android APK**, tambahkan repository secret bernama `GOOGLE_SERVICES_JSON` di **Settings > Secrets and variables > Actions**. Isinya dapat berupa teks dari `app/google-services.json` atau konten file tersebut yang sudah di-encode base64. Jangan commit file konfigurasi Firebase ke repositori. Workflow akan menghentikan build jika secret belum tersedia atau tidak valid.

## Fitur Utama

- **Pola Kebiasaan Terstruktur**: Kelompokkan kebiasaan berdasarkan waktu (**Pagi**, **Siang**, **Sore**, **Malam**) lengkap dengan target mingguan dan pengingat jadwal.
- **Pengingat Harian & Motivasi Inspiratif**: Notifikasi terjadwal dengan kutipan motivasi pilihan dan tema motivasi yang dapat disesuaikan.
- **Grafik Kemajuan & Peta Konsistensi**: Grafik batang 7 hari terakhir, peta panas konsistensi 28 hari, tren skor evaluasi harian, dan performa per kebiasaan.
- **Evaluasi Harian & Catatan Harian**: Penilaian kedisiplinan harian (skor 1–5, suasana fokus, pencapaian, hambatan, dan rencana esok) serta jurnal catatan bertag.
- **Mode Gelap (Dark Mode)**: Pilihan mode Terang, Gelap, atau Ikuti Sistem.
- **Widget Layar Utama Interaktif**: Centang kebiasaan harian dan ganti kutipan motivasi langsung dari layar utama ponsel.
- **Sinkronisasi Cloud**: Masuk dengan akun Google menggunakan Firebase Authentication dan Cloud Firestore.
