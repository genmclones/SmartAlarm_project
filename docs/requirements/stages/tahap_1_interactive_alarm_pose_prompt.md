# Prompt Tahap 1 — Fondasi Aplikasi Interactive Alarm Pose

Saya sedang membuat aplikasi Android native menggunakan Kotlin bernama **Interactive Alarm Pose**.

Konsep utama aplikasi ini adalah alarm yang hanya dapat dimatikan setelah pengguna menyelesaikan sejumlah gerakan sit-up. Namun, untuk tahap ini jangan mengerjakan fitur alarm, kamera, pose estimation, database, atau penghitung sit-up terlebih dahulu.

## Tugas Tahap 1

Buat fondasi awal aplikasi Android yang rapi dan mudah dikembangkan menggunakan:

- Kotlin
- Jetpack Compose
- Material 3
- Arsitektur MVVM sederhana
- Navigation Compose
- Gradle Kotlin DSL jika project saat ini sudah menggunakannya

Sebelum melakukan perubahan, periksa terlebih dahulu struktur project, file Gradle, package name, AndroidManifest, dan kode yang sudah ada.

Jangan menghapus atau menulis ulang kode yang masih berfungsi tanpa alasan yang jelas. Sesuaikan implementasi dengan struktur project yang sudah ada.

## Target Tahap Ini

Aplikasi harus dapat dibuild dan dijalankan tanpa error serta memiliki dua halaman dasar:

1. Home Screen
2. Add Alarm Screen

Belum perlu membuat fungsi alarm sebenarnya.

## Home Screen

Buat tampilan beranda dengan komponen berikut:

- Top app bar dengan judul **Interactive Alarm Pose**.
- Teks informasi apabila belum ada alarm:
  - `Belum ada alarm yang dibuat.`
- Tombol floating action button dengan ikon tambah.
- Ketika tombol tambah ditekan, pengguna diarahkan ke Add Alarm Screen.
- Siapkan area daftar alarm menggunakan `LazyColumn`, tetapi gunakan data dummy terlebih dahulu.

Tambahkan satu contoh alarm dummy dengan informasi:

- Waktu: `06:00`
- Label: `Alarm Pagi`
- Hari: `Senin–Jumat`
- Target: `15 sit-up`
- Status: aktif

Tampilkan alarm dummy dalam bentuk card.

## Add Alarm Screen

Buat tampilan sederhana untuk menambahkan alarm dengan komponen:

- Tombol kembali.
- Judul **Tambah Alarm**.
- Pemilih jam dan menit sederhana.
- Text field untuk label alarm.
- Input target jumlah sit-up.
- Pilihan hari Senin sampai Minggu.
- Switch getaran.
- Tombol **Simpan Alarm**.

Untuk tahap ini, tombol simpan belum perlu menyimpan ke database.

Ketika tombol simpan ditekan:

- Validasi target sit-up harus lebih dari `0`.
- Jika valid, kembali ke Home Screen.
- Jika tidak valid, tampilkan pesan error.

## Struktur Package

Rapikan package minimal menjadi:

```text
ui/navigation
ui/screens/home
ui/screens/addalarm
ui/theme
data/model
domain
```

Buat model sementara bernama `AlarmUiModel` yang memiliki properti:

```text
id
hour
minute
label
repeatDays
targetSitUp
isEnabled
```

Model ini hanya digunakan untuk data dummy pada tahap pertama.

## Navigation

Buat navigation route:

```text
home
add_alarm
```

Home menjadi halaman awal aplikasi.

Gunakan satu `NavHost` utama dan jangan membuat navigation logic tersebar di banyak file.

## Ketentuan Implementasi

- Gunakan Material 3.
- Gunakan state Compose dengan benar.
- Hindari hardcoded string apabila mudah dipindahkan ke `strings.xml`.
- Jangan menambahkan library yang belum dibutuhkan.
- Jangan menggunakan Room.
- Jangan menggunakan AlarmManager.
- Jangan menggunakan BroadcastReceiver.
- Jangan menggunakan Foreground Service.
- Jangan menggunakan CameraX.
- Jangan menggunakan MediaPipe.
- Jangan membuat fitur login atau koneksi server.
- Jangan membuat perubahan di luar ruang lingkup tahap ini.
- Pastikan tampilan dapat digunakan pada ukuran layar smartphone standar.
- Gunakan nama class dan function yang jelas.
- Tambahkan komentar hanya pada bagian yang memang membutuhkan penjelasan.

## Langkah Kerja

1. Analisis project yang sudah ada.
2. Jelaskan singkat struktur dan masalah yang ditemukan.
3. Buat rencana perubahan file.
4. Implementasikan perubahan secara bertahap.
5. Jalankan build atau test yang tersedia.
6. Perbaiki seluruh error sampai build berhasil.
7. Tampilkan ringkasan file yang dibuat atau diubah.

Jangan langsung melanjutkan ke tahap berikutnya setelah selesai.

## Kriteria Selesai

Berhenti setelah:

- Home Screen berhasil ditampilkan.
- Add Alarm Screen berhasil ditampilkan.
- Navigasi antarhalaman berfungsi.
- Validasi target sit-up berfungsi.
- Project berhasil dibuild tanpa error.

## Laporan Akhir

Di akhir, berikan laporan singkat berisi:

- File yang dibuat.
- File yang diubah.
- Fitur yang sudah berfungsi.
- Cara menjalankan project.
- Hal yang belum dibuat karena termasuk tahap selanjutnya.
