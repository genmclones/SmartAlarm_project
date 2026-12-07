# Prompt Tahap 2 — Room Database dan CRUD Alarm

Saya sedang melanjutkan pengembangan aplikasi Android native bernama **Interactive Alarm Pose** menggunakan Kotlin dan Jetpack Compose.

Tahap sebelumnya sudah menghasilkan:

- Home Screen.
- Add Alarm Screen.
- Navigasi antara Home dan Add Alarm.
- Model sementara `AlarmUiModel`.
- Tampilan alarm dummy.
- Validasi target sit-up.
- Project dapat dibuild tanpa error.

Pada tahap ini, fokus hanya pada penyimpanan data alarm menggunakan Room Database dan fitur CRUD dasar.

Jangan mengerjakan AlarmManager, BroadcastReceiver, Foreground Service, CameraX, MediaPipe, pose estimation, atau penghitung sit-up pada tahap ini.

## Tujuan Tahap 2

Setelah tahap ini selesai, pengguna harus dapat:

1. Menambahkan alarm.
2. Melihat daftar alarm dari database.
3. Mengedit alarm.
4. Menghapus alarm.
5. Mengaktifkan dan menonaktifkan alarm.
6. Menutup dan membuka kembali aplikasi tanpa kehilangan data alarm.

Semua data disimpan secara lokal menggunakan Room Database.

## Analisis Awal

Sebelum melakukan perubahan:

1. Periksa struktur project yang sudah ada.
2. Periksa package name.
3. Periksa versi Kotlin, Compose, Room, KSP, dan Gradle.
4. Periksa apakah project menggunakan version catalog.
5. Periksa implementasi Navigation Compose yang sudah ada.
6. Periksa model `AlarmUiModel`.
7. Jangan menghapus kode tahap pertama yang masih berfungsi.
8. Sesuaikan implementasi dengan struktur project yang sudah ada.

Berikan ringkasan singkat hasil analisis sebelum mulai mengubah file.

## Teknologi yang Digunakan

Gunakan:

- Kotlin.
- Jetpack Compose.
- Material 3.
- Room Database.
- Kotlin Coroutines.
- Flow atau StateFlow.
- ViewModel.
- Navigation Compose.
- KSP untuk Room apabila project mendukungnya.

Jangan menambahkan dependency injection seperti Hilt pada tahap ini kecuali project memang sudah menggunakannya.

## Struktur Data Alarm

Buat entity Room bernama `AlarmEntity`.

Data minimal yang harus disimpan:

```text
id
hour
minute
label
repeatDays
targetSitUp
isVibrationEnabled
isEnabled
createdAt
updatedAt
```

Gunakan tipe data yang wajar.

Rekomendasi:

```kotlin
id: Long
hour: Int
minute: Int
label: String
repeatDays: List<Int>
targetSitUp: Int
isVibrationEnabled: Boolean
isEnabled: Boolean
createdAt: Long
updatedAt: Long
```

Gunakan auto-generate pada primary key.

## Penyimpanan Repeat Days

Hari pengulangan harus mendukung Senin sampai Minggu.

Gunakan salah satu pendekatan berikut:

- `List<Int>` dengan TypeConverter Room.
- String terstruktur yang dikonversi oleh TypeConverter.

Gunakan angka hari yang konsisten.

Contoh:

```text
1 = Senin
2 = Selasa
3 = Rabu
4 = Kamis
5 = Jumat
6 = Sabtu
7 = Minggu
```

Jangan menyimpan nama hari dalam bahasa tampilan secara langsung di database.

## Room Database

Buat komponen berikut:

```text
AlarmEntity
AlarmDao
AlarmDatabase
AlarmConverters
AlarmRepository
```

### AlarmDao

Sediakan fungsi minimal:

```text
insertAlarm
updateAlarm
deleteAlarm
getAlarmById
observeAllAlarms
updateAlarmEnabled
```

Ketentuan:

- `observeAllAlarms` mengembalikan `Flow<List<AlarmEntity>>`.
- Daftar alarm diurutkan berdasarkan jam dan menit.
- Operasi insert, update, dan delete menggunakan fungsi `suspend`.
- Gunakan `OnConflictStrategy.REPLACE` atau strategi yang lebih tepat.

## Repository

Buat `AlarmRepository` sebagai perantara antara DAO dan ViewModel.

Repository harus menyediakan fungsi:

```text
observeAllAlarms
getAlarmById
insertAlarm
updateAlarm
deleteAlarm
setAlarmEnabled
```

Jangan akses DAO langsung dari Composable.

## ViewModel

Buat ViewModel yang diperlukan.

Minimal:

```text
HomeViewModel
AddEditAlarmViewModel
```

### HomeViewModel

Bertanggung jawab untuk:

- Mengambil daftar alarm dari repository.
- Menyediakan state daftar alarm.
- Mengaktifkan dan menonaktifkan alarm.
- Menghapus alarm.

Gunakan `StateFlow` atau state management Compose yang rapi.

### AddEditAlarmViewModel

Bertanggung jawab untuk:

- Menyimpan state form.
- Memuat data alarm saat mode edit.
- Memvalidasi input.
- Menambahkan alarm baru.
- Memperbarui alarm yang sudah ada.

Jangan menaruh business logic penyimpanan langsung di Composable.

## Model UI

Pisahkan entity database dari model UI.

Boleh tetap menggunakan `AlarmUiModel`, tetapi buat mapper:

```text
AlarmEntity.toUiModel()
AlarmUiModel.toEntity()
```

Pastikan Composable tidak bergantung langsung pada detail internal Room apabila tidak diperlukan.

## Home Screen

Ubah Home Screen agar tidak lagi menggunakan data dummy.

Home Screen harus:

- Mengambil data dari `HomeViewModel`.
- Menampilkan daftar alarm dari Room.
- Menampilkan pesan:
  `Belum ada alarm yang dibuat.`
  apabila database kosong.
- Menampilkan alarm menggunakan `LazyColumn`.
- Memiliki tombol tambah alarm.
- Memiliki switch aktif atau nonaktif.
- Memiliki aksi edit ketika card ditekan.
- Memiliki aksi hapus.

Setiap card alarm menampilkan:

- Jam dan menit dalam format dua digit.
- Label alarm.
- Hari pengulangan.
- Target sit-up.
- Status aktif atau nonaktif.
- Tombol atau menu hapus.

Untuk alarm tanpa hari pengulangan, tampilkan:

```text
Sekali
```

Untuk semua hari, tampilkan:

```text
Setiap hari
```

Untuk Senin sampai Jumat, tampilkan:

```text
Senin–Jumat
```

Untuk kombinasi lain, tampilkan singkatan hari yang mudah dibaca.

## Add Alarm Screen

Hubungkan Add Alarm Screen dengan Room Database.

Ketika pengguna menekan **Simpan Alarm**:

1. Validasi input.
2. Simpan alarm melalui ViewModel.
3. Kembali ke Home Screen setelah berhasil.
4. Daftar Home harus otomatis diperbarui.
5. Jangan membuat data dummy lagi.

Validasi minimal:

- Jam antara 0 sampai 23.
- Menit antara 0 sampai 59.
- Target sit-up lebih dari 0.
- Target sit-up memiliki batas yang wajar, misalnya maksimal 100.
- Label boleh kosong, tetapi jika kosong gunakan nilai default `Alarm`.

## Edit Alarm Screen

Gunakan screen yang sama untuk tambah dan edit apabila memungkinkan.

Route edit dapat menggunakan:

```text
edit_alarm/{alarmId}
```

Saat alarm card ditekan:

1. Navigasikan ke halaman edit.
2. Ambil data berdasarkan `alarmId`.
3. Tampilkan data lama pada form.
4. Pengguna dapat mengubah data.
5. Tombol simpan memperbarui database.
6. Pengguna kembali ke Home setelah berhasil.

Judul halaman:

- `Tambah Alarm` untuk data baru.
- `Edit Alarm` untuk data lama.

## Hapus Alarm

Penghapusan alarm harus memiliki dialog konfirmasi.

Teks contoh:

```text
Hapus alarm?
Alarm ini akan dihapus secara permanen.
```

Tombol:

```text
Batal
Hapus
```

Setelah dihapus, daftar Home harus otomatis diperbarui.

## Aktif dan Nonaktif Alarm

Switch pada Home harus memperbarui nilai `isEnabled` di Room.

Pada tahap ini, perubahan switch hanya mengubah data database.

Jangan menjadwalkan alarm sungguhan menggunakan AlarmManager.

## State UI

Buat state yang jelas untuk kondisi berikut:

```text
Loading
Success
Empty
Error
Saving
```

Tidak harus menggunakan sealed class apabila terlalu kompleks, tetapi state harus tetap mudah dibaca dan dirawat.

Saat penyimpanan berlangsung:

- Cegah tombol simpan ditekan berulang kali.
- Tampilkan indikator progres kecil jika diperlukan.

Saat terjadi error:

- Tampilkan Snackbar atau pesan yang mudah dipahami.
- Jangan membuat aplikasi crash.

## Database Instance

Buat satu instance database untuk seluruh aplikasi.

Jangan membuat instance Room berulang kali di setiap screen.

Gunakan salah satu pendekatan sederhana:

- Application class.
- App container sederhana.
- Singleton database.

Pilih pendekatan yang paling sesuai dengan struktur project saat ini.

## Navigation

Pastikan route minimal menjadi:

```text
home
add_alarm
edit_alarm/{alarmId}
```

Gunakan satu `NavHost`.

Jangan menduplikasi navigation logic.

## Strings

Pindahkan teks UI penting ke `strings.xml`, termasuk:

- Judul halaman.
- Tombol simpan.
- Tombol hapus.
- Pesan database kosong.
- Pesan validasi.
- Dialog konfirmasi.
- Label hari.

Jangan memaksakan semua string internal atau debug ke resource.

## Ketentuan Implementasi

- Gunakan kode yang sederhana dan mudah dipahami.
- Jangan membuat clean architecture yang berlebihan.
- Jangan menggunakan server.
- Jangan menggunakan Supabase.
- Jangan menggunakan Firebase.
- Jangan menggunakan API eksternal.
- Jangan membuat login.
- Jangan membuat fitur riwayat pada tahap ini.
- Jangan membuat alarm yang benar-benar berbunyi.
- Jangan membuat notifikasi.
- Jangan menggunakan WorkManager.
- Jangan menggunakan DataStore untuk data alarm.
- Jangan mengubah tema aplikasi tanpa kebutuhan.
- Jangan menambahkan library yang tidak relevan.
- Jangan meninggalkan data dummy setelah Room berhasil digunakan.
- Jangan menggunakan operasi database di main thread.
- Jangan membuat perubahan besar di luar ruang lingkup tahap ini.

## Struktur Package yang Disarankan

Sesuaikan dengan project, tetapi minimal dapat menggunakan:

```text
data/local
data/local/dao
data/local/entity
data/local/converter
data/repository
data/mapper
ui/navigation
ui/screens/home
ui/screens/addedit
ui/components
domain/model
```

Tidak perlu memindahkan semua file apabila perubahan tersebut berisiko merusak project.

## Pengujian Manual

Lakukan pengujian berikut:

1. Jalankan aplikasi dengan database kosong.
2. Pastikan pesan belum ada alarm tampil.
3. Tambahkan satu alarm.
4. Pastikan alarm muncul di Home.
5. Tutup aplikasi.
6. Buka kembali aplikasi.
7. Pastikan alarm masih tersimpan.
8. Tambahkan beberapa alarm.
9. Pastikan daftar diurutkan berdasarkan waktu.
10. Edit waktu alarm.
11. Edit label alarm.
12. Edit hari pengulangan.
13. Edit target sit-up.
14. Aktifkan dan nonaktifkan alarm.
15. Hapus alarm.
16. Batalkan dialog hapus.
17. Uji target sit-up bernilai 0.
18. Uji target sit-up melebihi batas.
19. Uji label kosong.
20. Pastikan aplikasi tidak crash.

## Build dan Verifikasi

Setelah implementasi:

1. Jalankan build debug.
2. Jalankan unit test yang tersedia.
3. Perbaiki seluruh error kompilasi.
4. Periksa warning penting.
5. Pastikan Room schema dan KSP berhasil diproses.
6. Pastikan tidak ada reference ke data dummy.
7. Pastikan project dapat dibuka dan dijalankan.

Gunakan command build yang sesuai dengan sistem operasi dan struktur project.

Contoh:

```bash
./gradlew assembleDebug
```

atau pada Windows:

```powershell
gradlew.bat assembleDebug
```

## Kriteria Selesai

Tahap ini dianggap selesai apabila:

- Room Database berhasil dibuat.
- Pengguna dapat menambahkan alarm.
- Alarm tersimpan setelah aplikasi ditutup.
- Home menampilkan data dari database.
- Pengguna dapat mengedit alarm.
- Pengguna dapat menghapus alarm.
- Pengguna dapat mengaktifkan dan menonaktifkan alarm.
- Validasi form bekerja.
- Tidak ada data dummy tersisa.
- Project berhasil dibuild tanpa error.

## Laporan Akhir

Setelah selesai, berikan laporan singkat berisi:

1. Hasil analisis project awal.
2. Daftar dependency yang ditambahkan.
3. File yang dibuat.
4. File yang diubah.
5. Struktur database.
6. Fitur yang sudah berfungsi.
7. Hasil build dan test.
8. Masalah yang ditemukan dan cara memperbaikinya.
9. Hal yang sengaja belum dibuat karena termasuk tahap berikutnya.

Jangan melanjutkan ke AlarmManager atau fitur alarm sebenarnya.

Berhenti setelah Room Database dan CRUD alarm berfungsi dengan stabil.
