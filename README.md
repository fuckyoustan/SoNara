<div align="center">
  <img alt="SoNara" src="Assets/logo.png" width="120">

  <h1>SoNara</h1>

  <h3>Klien YouTube dan YouTube Music untuk Android: bebas iklan, bisa login Google, dengan pemutar mengambang.</h3>

  <p>
    <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
    <img alt="Material 3 Expressive" src="https://img.shields.io/badge/Material%203-Expressive-C8323C?logo=materialdesign&logoColor=white">
    <a href="https://github.com/fuckyoustan/SoNara/releases"><img alt="Rilis" src="https://img.shields.io/github/v/release/fuckyoustan/SoNara?include_prereleases"></a>
    <a href="License"><img alt="Lisensi: GPL-3.0" src="https://img.shields.io/badge/Lisensi-GPL--3.0-blue"></a>
  </p>

  <p>
    SoNara menggabungkan YouTube dan YouTube Music dalam satu aplikasi yang dibangun dengan Jetpack Compose dan Material 3.<br>
    Tanpa iklan, dengan Beranda yang mengikuti akun Google Anda, dan pemutar mini yang tetap ada di atas aplikasi lain.
  </p>

  <p>
    <a href="https://appsonara.vercel.app/"><b>Situs web</b></a> ·
    <a href="https://github.com/fuckyoustan/SoNara/releases"><b>Unduh APK</b></a> ·
    <a href="https://github.com/fuckyoustan/SoNara/issues"><b>Laporkan masalah</b></a>
  </p>
</div>

---

## Mengapa SoNara?

Aplikasi resmi penuh iklan, dan klien alternatif biasanya memisahkan video dari musik atau tidak tersambung ke akun Anda. SoNara menyatukan keduanya: satu aplikasi untuk menonton dan mendengarkan, dengan perpustakaan, langganan, dan riwayat yang tetap sama dengan YouTube asli.

SoNara adalah fork dari [Flow](https://github.com/Flow-Tube/Flow) karya A-EDev dan menambahkan login Google, sinkronisasi akun, dan antarmuka musik yang baru.

---

## Fitur

### Akun Google
- Masuk dengan akun Google dari menu profil di header, dan keluar kapan saja
- Tambah beberapa akun Google dan berpindah akun tanpa logout
- Beranda video dan musik mengikuti rekomendasi akun Anda
- Sinkronisasi perpustakaan, playlist, dan langganan dari YouTube
- Subscribe dan unsubscribe di SoNara ikut berlaku di YouTube; yang gagal terkirim dicoba lagi saat sinkronisasi berikutnya
- Riwayat tontonan ikut tercatat di YouTube asli, dan riwayat serta "lanjutkan menonton" dari YouTube muncul di SoNara dalam hitungan detik
- Menulis komentar dari pemutar video dan Shorts
- Tanpa akun pun SoNara tetap bisa dipakai penuh, tanpa permintaan ke akun apa pun

### Video
- Pemutaran berkualitas tinggi lewat ExoPlayer (Media3) dengan pilihan resolusi
- Bebas iklan
- SponsorBlock, DeArrow, dan Return YouTube Dislike
- Pemutaran di latar belakang dengan layar mati
- Picture-in-Picture dan pemutar mini mengambang
- Cast ke TV dan perangkat streaming
- Kecepatan pemutaran, bab video, kontrol gestur, dan subtitle yang bisa diatur
- Unduhan dengan format VP9, AV1, dan standar
- Lanjutkan dari posisi terakhir
- Shorts dengan penanda
- Penanda hijau "Members only" pada video khusus anggota berbayar, seperti di YouTube asli

### Musik
- Pemutar musik khusus dengan sampul album dan visualisasi audio
- Beranda musik dengan speed dial, pin lagu, album, dan playlist, serta rak yang bisa digeser
- Lirik yang tersinkron
- Antrean dengan tambah, hapus, dan urutkan ulang
- Shuffle dan ulangi
- Pemutar mini dengan tombol sebelumnya, putar/jeda, dan berikutnya
- Lagu berbatas usia bisa diputar saat masuk dengan akun

### Rekomendasi (FlowNeuro)
- Mesin rekomendasi yang berjalan di perangkat
- Belajar dari apa yang Anda tonton, lewati, sukai, cari, dan berapa lama Anda menonton
- Menjaga umpan agar tidak menyempit ke beberapa topik saja
- Dasbor transparansi: lihat apa yang diketahui algoritma dan mengapa sebuah video muncul
- Ekspor dan impor profil rekomendasi

### Privasi dan tampilan
- Tanpa iklan, analitik, atau pelacakan dari SoNara
- Data tersimpan di perangkat Anda; ekspor atau hapus kapan saja
- Impor langganan dan riwayat dari NewPipe
- Tema bawaan SoNara berwarna merah klasik, dengan pilihan Material You (warna dinamis dari wallpaper), OLED Black, dan tema kustom
- Dibangun sepenuhnya dengan Jetpack Compose dan Material 3 Expressive: bentuk, gerak, dan tipografi mengikuti pedoman Material
- Tampilan komentar yang ringkas dan rapi, serta mode ambient di sekitar pemutar

---

## Unduh

Unduh APK dari halaman [Releases](https://github.com/fuckyoustan/SoNara/releases). Kebutuhan minimum: Android 8.0.

| Perangkat Anda | Berkas |
| :--- | :--- |
| Sebagian besar ponsel dan tablet (64-bit, `arm64-v8a`) | APK `arm64-v8a` |
| Ponsel 32-bit lama (`armeabi-v7a`) | APK `armeabi-v7a` |
| Semua perangkat (universal, unduhan lebih besar) | APK universal |

Ragu? APK `arm64-v8a` berjalan di hampir semua ponsel, dan APK universal berjalan di semuanya.

### Build nightly
> ⚠️ Build nightly tidak stabil dan bisa mengandung bug.

**SoNara Nightly** terpasang berdampingan dengan versi biasa sebagai aplikasi terpisah dengan datanya sendiri.

---

## Membangun dari sumber

Butuh JDK 21 dan Android SDK.

```bash
git clone https://github.com/fuckyoustan/SoNara.git
cd SoNara
./gradlew :app:assembleGithubNightly
```

Sebelum membuka PR: `./gradlew spotlessCheck`, jalankan tes unit, dan tambahkan catatan nightly di `.github/nightly-notes/`. Aturan lengkap ada di [AGENTS.md](AGENTS.md).

---

## Ucapan terima kasih

SoNara berdiri di atas karya banyak proyek:

* **[Flow](https://github.com/Flow-Tube/Flow)** oleh A-EDev: dasar aplikasi ini, termasuk mesin rekomendasi FlowNeuro.
* **[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor)** dan **[NewPipe](https://github.com/TeamNewPipe/NewPipe)**: ekstraksi data YouTube dan daftar kata tanggal relatif.
* **[PipePipe](https://codeberg.org/NullPointerException/PipePipe)**: implementasi SABR dan InnerTube yang menjadi acuan jalur streaming.
* **[Metrolist](https://github.com/MetrolistGroup/Metrolist)**: acuan beranda musik, speed dial, lirik, dan gaya antarmuka musik.
* **[LibreTube](https://github.com/LibreTube/LibreTube)**: acuan SponsorBlock dan DeArrow.
* **[ExoPlayer](https://github.com/google/ExoPlayer)**, **[Jetpack Compose](https://developer.android.com/jetpack/compose)**, dan **[Material Design 3](https://m3.material.io/)**.

---

## Lisensi

SoNara adalah perangkat lunak bebas di bawah **GNU General Public License v3 (GPLv3)**. Lihat berkas [License](License).

Hak cipta © 2025-2026 A-EDev (Flow) dan kontributor SoNara.

> Lisensi ini mewajibkan proyek apa pun yang memakai kode SoNara, termasuk algoritma `FlowNeuroEngine`, juga bersumber terbuka di bawah GPLv3.

SoNara bukan produk resmi YouTube atau Google dan tidak berafiliasi dengan keduanya.
