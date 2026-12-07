# Prompt Tahap 3 — AlarmManager, Exact Alarm, dan BroadcastReceiver

Saya sedang melanjutkan pengembangan aplikasi Android native bernama **Interactive Alarm Pose** menggunakan Kotlin dan Jetpack Compose.

Aplikasi menggunakan desain monokrom bergaya editorial yang sudah diterapkan pada tahap sebelumnya. Pertahankan bahasa visual tersebut dan jangan mengembalikan tampilan menjadi Material 3 bawaan.

## Kondisi Project Sebelum Tahap Ini

Tahap sebelumnya seharusnya sudah memiliki:

- Home Screen.
- Add/Edit Alarm Screen.
- Navigation Compose.
- Room Database.
- CRUD alarm.
- Switch aktif dan nonaktif.
- Penyimpanan alarm yang tetap tersedia setelah aplikasi ditutup.
- Desain monokrom yang konsisten.
- Project dapat dibuild tanpa error.

Pada tahap ini, fokus hanya pada **mesin penjadwalan alarm Android**.

## Batas Tahap 3

Tahap ini mencakup:

- `AlarmManager`.
- Exact alarm.
- `PendingIntent`.
- `BroadcastReceiver`.
- Integrasi jadwal alarm dengan Room Database.
- Pembatalan alarm.
- Penjadwalan ulang alarm.
- Penanganan restart perangkat.
- Penanganan perubahan waktu dan zona waktu.
- Notifikasi sederhana untuk membuktikan alarm berhasil terpanggil.
- Pengujian alarm.

Tahap ini belum mencakup:

- Suara alarm yang terus berulang.
- Pemutaran ringtone penuh.
- Getaran alarm penuh.
- Foreground Service.
- Full-screen intent.
- Membuka layar alarm di atas lock screen.
- CameraX.
- MediaPipe.
- Pose estimation.
- Penghitungan sit-up.
- Riwayat penyelesaian alarm.
- Snooze.

Jangan melanjutkan ke fitur tersebut.

---

# 1. Tujuan Tahap 3

Setelah tahap ini selesai, aplikasi harus dapat:

1. Menjadwalkan alarm sesuai waktu yang dipilih pengguna.
2. Menjalankan alarm meskipun aplikasi sedang tidak dibuka.
3. Menerima alarm melalui `BroadcastReceiver`.
4. Menampilkan notifikasi pengujian ketika alarm terpanggil.
5. Membatalkan jadwal ketika alarm dinonaktifkan.
6. Membatalkan jadwal ketika alarm dihapus.
7. Menjadwalkan ulang alarm ketika waktu atau hari diubah.
8. Menghitung jadwal berikutnya untuk alarm berulang.
9. Menonaktifkan alarm sekali jalan setelah alarm terpanggil.
10. Menjadwalkan kembali alarm berulang setelah alarm terpanggil.
11. Memulihkan jadwal setelah perangkat restart.
12. Menyesuaikan jadwal setelah waktu atau zona waktu perangkat berubah.
13. Menangani izin exact alarm dengan benar.
14. Menampilkan informasi waktu alarm berikutnya pada Home Screen.

---

# 2. Analisis Awal Wajib

Sebelum mengubah kode:

1. Periksa struktur project.
2. Periksa package name.
3. Periksa `minSdk`, `targetSdk`, dan `compileSdk`.
4. Periksa `AndroidManifest.xml`.
5. Periksa implementasi Room Database.
6. Periksa `AlarmEntity`, `AlarmDao`, repository, dan ViewModel.
7. Periksa cara ID alarm dibuat.
8. Periksa cara switch aktif atau nonaktif bekerja.
9. Periksa alur tambah, edit, dan hapus alarm.
10. Periksa apakah project sudah memiliki class scheduler atau receiver.
11. Periksa apakah project sudah mendeklarasikan:
    - `SCHEDULE_EXACT_ALARM`
    - `USE_EXACT_ALARM`
    - `POST_NOTIFICATIONS`
    - `RECEIVE_BOOT_COMPLETED`
12. Jangan mendeklarasikan `SCHEDULE_EXACT_ALARM` dan `USE_EXACT_ALARM` secara bersamaan tanpa alasan.
13. Jangan menghapus implementasi yang sudah benar.
14. Berikan ringkasan analisis dan rencana perubahan file sebelum mulai mengedit.

Jika menemukan implementasi alarm lama, audit dahulu sebelum mengganti atau menambahkannya.

---

# 3. Strategi Exact Alarm

Aplikasi ini memiliki fungsi utama sebagai alarm pengguna sehingga membutuhkan waktu yang presisi.

Gunakan API exact alarm yang sesuai dengan aplikasi alarm.

## Strategi Permission

Periksa konfigurasi project saat ini.

Gunakan salah satu strategi berikut secara konsisten.

### Strategi A — `SCHEDULE_EXACT_ALARM`

Gunakan strategi ini apabila project saat ini sudah menggunakan special app access atau masih dalam tahap pengembangan.

Ketentuan:

- Deklarasikan `android.permission.SCHEDULE_EXACT_ALARM`.
- Pada Android 12 atau lebih baru, cek `AlarmManager.canScheduleExactAlarms()`.
- Jika izin belum tersedia, jangan memanggil API exact alarm secara langsung.
- Arahkan pengguna ke halaman sistem menggunakan `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`.
- Periksa kembali status izin ketika aplikasi kembali ke foreground.
- Tangani `AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.
- Setelah izin diberikan, jadwalkan kembali seluruh alarm aktif.

### Strategi B — `USE_EXACT_ALARM`

Gunakan strategi ini hanya apabila project memang diposisikan sebagai aplikasi alarm utama dan memenuhi ketentuan distribusi aplikasi alarm.

Ketentuan:

- Deklarasikan `android.permission.USE_EXACT_ALARM`.
- Jangan sekaligus mendeklarasikan `SCHEDULE_EXACT_ALARM`.
- Jelaskan pilihan ini pada laporan akhir.
- Tetap tangani kemungkinan kegagalan penjadwalan tanpa membuat aplikasi crash.

## Keputusan Implementasi

Jika project belum memiliki strategi permission:

- Gunakan `SCHEDULE_EXACT_ALARM` untuk tahap pengembangan ini.
- Implementasikan alur permintaan special app access secara jelas.
- Jangan menggunakan fallback inexact secara diam-diam untuk alarm yang pengguna harapkan berbunyi tepat waktu.
- Jika izin belum diberikan, alarm tetap boleh disimpan tetapi harus dalam kondisi nonaktif atau gagal diaktifkan dengan pesan yang jelas.
- Jangan biarkan database menyatakan alarm aktif apabila alarm sebenarnya tidak berhasil dijadwalkan.

Tangkap `SecurityException` sebagai perlindungan tambahan.

---

# 4. Permission Manifest

Tambahkan permission yang memang dibutuhkan pada tahap ini:

```xml
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

Jangan menyalin deklarasi tersebut secara buta.

Sesuaikan berdasarkan strategi exact alarm yang dipilih.

Ketentuan:

- Jangan menambahkan permission kamera.
- Jangan menambahkan permission foreground service.
- Jangan menambahkan permission vibrate apabila belum digunakan.
- Jangan menambahkan `USE_FULL_SCREEN_INTENT`.
- Jangan menambahkan permission yang belum dibutuhkan.

---

# 5. Komponen yang Harus Dibuat

Buat atau rapikan komponen berikut:

```text
AlarmScheduler
AndroidAlarmScheduler
AlarmReceiver
AlarmRescheduleReceiver
AlarmTimeCalculator
AlarmNotificationManager
AlarmPermissionManager
```

Nama dapat disesuaikan dengan struktur project, tetapi tanggung jawabnya harus tetap terpisah dan jelas.

## `AlarmScheduler`

Buat interface sederhana:

```kotlin
interface AlarmScheduler {
    fun schedule(alarm: AlarmEntity): ScheduleResult
    fun cancel(alarmId: Long)
}
```

Bentuk `ScheduleResult` dapat disesuaikan, tetapi minimal dapat membedakan:

```text
Success
ExactAlarmPermissionRequired
InvalidSchedule
Failure
```

Operasi tidak boleh membuat aplikasi crash.

## `AndroidAlarmScheduler`

Bertanggung jawab untuk:

- Menghitung waktu alarm berikutnya.
- Membuat `Intent`.
- Membuat `PendingIntent`.
- Menjadwalkan exact alarm.
- Membatalkan alarm.
- Menangani permission.
- Menangani `SecurityException`.
- Mengembalikan hasil penjadwalan.

Jangan memasukkan kode UI ke dalam scheduler.

## `AlarmReceiver`

Receiver harus:

1. Membaca `alarmId` dari `Intent`.
2. Memastikan ID valid.
3. Mengambil data alarm dari database.
4. Memastikan alarm masih aktif.
5. Menampilkan notifikasi pengujian.
6. Jika alarm sekali jalan, ubah `isEnabled` menjadi `false`.
7. Jika alarm berulang, hitung dan jadwalkan occurrence berikutnya.
8. Menyelesaikan pekerjaan dengan aman.

Jangan menjalankan operasi database panjang secara blocking di `onReceive()`.

Gunakan `goAsync()` dan coroutine IO jika diperlukan, lalu selalu panggil `finish()`.

Receiver tidak boleh:

- Memutar ringtone terus-menerus.
- Membuka kamera.
- Membuka full-screen activity.
- Memulai foreground service.
- Menghitung sit-up.

## `AlarmRescheduleReceiver`

Dukung minimal:

```text
Intent.ACTION_BOOT_COMPLETED
Intent.ACTION_TIME_CHANGED
Intent.ACTION_TIMEZONE_CHANGED
Intent.ACTION_MY_PACKAGE_REPLACED
AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
```

Ketika menerima event:

1. Ambil seluruh alarm aktif dari Room.
2. Periksa exact alarm permission.
3. Jadwalkan ulang setiap alarm aktif.
4. Jangan menampilkan UI secara langsung.
5. Jangan memulai kamera atau foreground service.
6. Jangan mengubah alarm aktif menjadi nonaktif hanya karena proses boot sementara belum selesai.
7. Catat kegagalan secara aman untuk debugging.

Gunakan `goAsync()` apabila melakukan akses database.

## `AlarmTimeCalculator`

Class ini harus pure dan mudah diuji.

Sediakan fungsi seperti:

```kotlin
fun calculateNextTrigger(
    hour: Int,
    minute: Int,
    repeatDays: List<Int>,
    now: ZonedDateTime
): ZonedDateTime?
```

Gunakan API `java.time`.

Jika `minSdk` membutuhkan desugaring, aktifkan core library desugaring secara benar.

Jangan menambahkan library tanggal eksternal apabila tidak diperlukan.

## `AlarmNotificationManager`

Bertanggung jawab untuk:

- Membuat notification channel.
- Menampilkan notifikasi ketika alarm terpanggil.
- Membuat notification ID yang stabil.
- Membuat `PendingIntent` agar notifikasi membuka aplikasi.

Tahap ini hanya menggunakan notifikasi sebagai indikator pengujian.

## `AlarmPermissionManager`

Bertanggung jawab untuk:

- Mengecek exact alarm permission.
- Membuat intent menuju pengaturan exact alarm.
- Mengecek notification permission.
- Menyediakan status permission yang mudah digunakan ViewModel atau UI.

Jangan menyimpan reference Activity secara permanen.

---

# 6. Perhitungan Jadwal Alarm

## Alarm Sekali Jalan

Jika `repeatDays` kosong:

- Jadwalkan untuk hari ini jika waktunya belum lewat.
- Jika waktunya sudah lewat, jadwalkan untuk besok.
- Setelah alarm terpanggil, ubah `isEnabled` menjadi `false`.

Contoh:

```text
Sekarang      : Senin 05:30
Waktu alarm   : 06:00
Jadwal        : Senin 06:00
```

```text
Sekarang      : Senin 07:00
Waktu alarm   : 06:00
Jadwal        : Selasa 06:00
```

## Alarm Berulang

Jika `repeatDays` berisi hari tertentu:

- Cari hari terpilih terdekat mulai dari hari ini.
- Jika hari ini terpilih dan waktunya belum lewat, gunakan hari ini.
- Jika waktunya sudah lewat, cari hari terpilih berikutnya.
- Setelah alarm terpanggil, jadwalkan occurrence berikutnya.
- Jangan menggunakan `setRepeating()`.
- Jadwalkan hanya satu occurrence berikutnya.

Gunakan mapping:

```text
1 = Senin
2 = Selasa
3 = Rabu
4 = Kamis
5 = Jumat
6 = Sabtu
7 = Minggu
```

Pastikan mapping sesuai dengan `DayOfWeek.value`.

## Validasi

Tolak jadwal jika:

- `hour` di luar 0–23.
- `minute` di luar 0–59.
- Hari pengulangan mengandung nilai selain 1–7.
- Hasil waktu trigger tidak valid.
- Alarm ID belum tersedia.

---

# 7. PendingIntent yang Stabil dan Unik

Setiap alarm harus memiliki `PendingIntent` yang unik dan dapat dibatalkan dengan tepat.

Gunakan:

- Explicit Intent menuju `AlarmReceiver`.
- Extra `alarmId`.
- Data URI unik berdasarkan ID alarm.
- Request code yang stabil.
- `PendingIntent.FLAG_UPDATE_CURRENT`.
- `PendingIntent.FLAG_IMMUTABLE`.

Contoh konsep data URI:

```text
interactivealarmpose://alarm/{alarmId}
```

Jangan menggunakan request code acak setiap kali menjadwalkan.

Method pembuat `PendingIntent` untuk schedule dan cancel harus menggunakan identitas yang sama.

Jangan bergantung hanya pada extra karena extra tidak menentukan identitas `PendingIntent`.

---

# 8. API Penjadwalan

Prioritaskan:

```text
AlarmManager.setAlarmClock()
```

atau, jika ada alasan teknis yang jelas:

```text
AlarmManager.setExactAndAllowWhileIdle()
```

Jika menggunakan `setAlarmClock()`:

- Buat `AlarmClockInfo`.
- Sediakan `showIntent` yang membuka aplikasi atau detail alarm.
- Gunakan trigger time hasil kalkulasi.
- Jelaskan alasan pemilihan pada laporan akhir.

Jangan menggunakan:

```text
setRepeating()
setInexactRepeating()
Timer
Handler untuk jadwal jangka panjang
Coroutine delay untuk alarm sistem
WorkManager untuk alarm presisi
```

---

# 9. Integrasi dengan Room dan CRUD

## Menambah Alarm

1. Validasi form.
2. Simpan alarm ke Room dan dapatkan ID.
3. Jika ingin diaktifkan, periksa permission dan jadwalkan.
4. Simpan `isEnabled = true` hanya jika penjadwalan berhasil.
5. Jika gagal, pertahankan atau kembalikan ke `isEnabled = false`.
6. Tampilkan pesan hasil yang jelas.

Jangan menjadwalkan alarm sebelum memiliki ID database yang stabil.

## Mengedit Alarm

1. Ambil data lama.
2. Batalkan jadwal lama.
3. Update data Room.
4. Jika alarm aktif, jadwalkan ulang.
5. Jika penjadwalan gagal, jangan meninggalkan state aktif palsu.
6. Tampilkan hasil kepada pengguna.

Perubahan jam, menit, hari, atau status aktif harus menyebabkan reschedule.

## Menonaktifkan Alarm

1. Batalkan `PendingIntent`.
2. Update `isEnabled = false`.
3. Perbarui Home Screen.

## Mengaktifkan Alarm

1. Periksa exact alarm permission.
2. Jika belum tersedia, jangan menetapkan state aktif secara permanen.
3. Tampilkan penjelasan dan tombol menuju pengaturan.
4. Jika tersedia, jadwalkan alarm.
5. Update `isEnabled = true` hanya setelah berhasil.
6. Tampilkan waktu alarm berikutnya.

## Menghapus Alarm

1. Batalkan jadwal alarm.
2. Hapus data dari Room.
3. Pastikan receiver lama tidak memicu perilaku tidak valid.
4. Jika broadcast tetap datang karena race condition, receiver harus mengabaikan ID yang sudah tidak ada.

---

# 10. Query DAO Tambahan

Tambahkan query yang diperlukan tanpa merusak CRUD lama:

```kotlin
suspend fun getAlarmById(id: Long): AlarmEntity?

suspend fun getEnabledAlarms(): List<AlarmEntity>

suspend fun setAlarmEnabled(id: Long, enabled: Boolean)
```

Jangan membuat instance database baru pada setiap broadcast.

Gunakan application-level singleton atau app container yang sudah tersedia.

---

# 11. Notifikasi Pengujian

Buat notification channel:

```text
Channel ID   : alarm_events
Channel Name : Alarm
Importance   : HIGH
```

Contoh notifikasi:

```text
Judul : Alarm Pagi
Isi   : Waktunya bangun. Mesin alarm berhasil dijalankan.
Target: 15 sit-up
```

Ketentuan:

- Buat channel satu kali.
- Gunakan ikon kecil yang valid.
- PendingIntent membuka aplikasi.
- Gunakan category alarm jika sesuai.
- Jangan memutar suara alarm custom pada tahap ini.
- Jangan membuat notifikasi full-screen.
- Jangan menggunakan ongoing notification.
- Jangan membuat notifikasi tidak dapat dihapus.

## Permission Notifikasi

Pada Android 13 atau lebih baru:

- Deklarasikan `POST_NOTIFICATIONS`.
- Minta runtime permission pada konteks yang masuk akal.
- Jelaskan manfaat sebelum meminta izin.
- Jangan langsung meminta semua permission tanpa konteks.
- Jika ditolak, receiver tidak boleh crash.
- UI harus memberi tahu bahwa notifikasi pengujian tidak akan terlihat.

---

# 12. UI Permission dan Status Alarm

Pertahankan desain monokrom editorial.

Jika exact alarm permission belum tersedia, tampilkan:

```text
ALARM PERMISSION REQUIRED

Allow exact alarms so alarms can run
at the selected time.

[ OPEN SETTINGS ]
```

Jika notification permission belum tersedia:

```text
NOTIFICATIONS DISABLED

Enable notifications to see alarm test alerts.

[ ENABLE ]
```

Ketentuan desain:

- Border tipis.
- Radius rendah.
- Tanpa gradient.
- Tidak menggunakan card berwarna-warni.
- Banner hilang jika izin sudah tersedia.

## Informasi Alarm Berikutnya

Jika ada alarm aktif:

```text
NEXT ALARM

06:00
SENIN · 15 SIT-UP
```

Jika tidak ada:

```text
NO ACTIVE ALARM
```

Informasi harus berdasarkan alarm yang benar-benar berhasil dijadwalkan.

---

# 13. Mode Pengujian Developer

Tambahkan fungsi debug-only:

```text
TEST ALARM IN 1 MINUTE
```

Ketentuan:

- Hanya tampil pada `BuildConfig.DEBUG`.
- Tidak tampil pada release build.
- Menggunakan scheduler yang sama dengan alarm normal.
- Tidak membuat jalur implementasi terpisah total.
- Beri label bahwa fitur ini hanya untuk pengujian.

Jangan menambahkan tombol debug permanen pada release.

---

# 14. Lifecycle dan Permission Refresh

Saat aplikasi kembali ke foreground:

- Periksa ulang exact alarm permission.
- Periksa ulang notification permission.
- Perbarui banner status.
- Jika exact alarm baru diberikan, reschedule alarm aktif yang valid.
- Hindari menjadwalkan duplikat.
- Jangan meminta permission berulang kali otomatis.

Gunakan lifecycle-aware API.

Jangan membuat polling permission.

---

# 15. Manifest Receiver

Deklarasikan receiver secara eksplisit.

Konsep:

```xml
<receiver
    android:name=".alarm.receiver.AlarmReceiver"
    android:enabled="true"
    android:exported="false" />

<receiver
    android:name=".alarm.receiver.AlarmRescheduleReceiver"
    android:enabled="true"
    android:exported="false">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
        <action android:name="android.intent.action.TIME_SET" />
        <action android:name="android.intent.action.TIMEZONE_CHANGED" />
        <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
        <action android:name="android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" />
    </intent-filter>
</receiver>
```

Jangan menyalin action string tanpa memeriksa constant resmi yang sesuai.

Pastikan:

- Path class benar.
- Tidak ada duplicate receiver.
- Tidak ada exported receiver yang tidak diperlukan.
- `RECEIVE_BOOT_COMPLETED` tersedia.
- Manifest dapat diproses tanpa error.

---

# 16. Logging

Tambahkan logging minimal:

```text
Alarm scheduled
Alarm cancelled
Alarm received
Alarm ignored because disabled
Alarm ignored because missing
Alarm rescheduled
Exact alarm permission unavailable
Notification permission unavailable
Schedule calculation failed
```

Gunakan tag yang konsisten dan jangan mencetak data sensitif.

---

# 17. Error Handling

Tangani tanpa crash:

- Exact alarm permission tidak tersedia.
- Notification permission ditolak.
- Alarm ID tidak ada.
- Data alarm sudah dihapus.
- Alarm sudah nonaktif.
- Waktu trigger tidak valid.
- `PendingIntent` gagal dibuat.
- `SecurityException`.
- Database gagal dibaca.
- Receiver menerima action yang tidak didukung.
- Perangkat restart ketika tidak ada alarm aktif.
- Zona waktu berubah.
- Pengguna mengubah jam secara manual.
- Alarm diedit sesaat sebelum terpanggil.

UI harus menampilkan pesan yang dapat dipahami pengguna.

---

# 18. Unit Test

Buat unit test untuk `AlarmTimeCalculator`.

Minimal uji:

1. Alarm sekali jalan masih tersedia hari ini.
2. Alarm sekali jalan sudah lewat dan pindah ke besok.
3. Alarm berulang pada hari yang sama dan waktu belum lewat.
4. Alarm berulang pada hari yang sama tetapi waktu sudah lewat.
5. Alarm berulang mencari hari berikutnya.
6. Alarm berulang melewati akhir minggu.
7. Alarm Senin sampai Jumat dari hari Jumat setelah jam alarm.
8. Alarm setiap hari.
9. Input hari tidak valid.
10. Jam atau menit tidak valid.
11. Perhitungan menggunakan zona waktu yang diberikan.
12. Perubahan daylight saving jika test environment mendukung.

Jangan mengandalkan waktu sistem langsung dalam unit test.

Gunakan `Clock`, `ZonedDateTime`, atau parameter `now` yang dapat dikontrol.

---

# 19. Pengujian Manual

## Penjadwalan Dasar

1. Buat alarm dua menit dari sekarang.
2. Aktifkan alarm.
3. Pastikan waktu alarm berikutnya tampil.
4. Pindahkan aplikasi ke background.
5. Pastikan notifikasi muncul saat waktunya.
6. Ulangi saat layar terkunci.
7. Ulangi setelah aplikasi dihapus dari recent apps.

## CRUD dan Jadwal

8. Edit waktu alarm aktif.
9. Pastikan jadwal lama dibatalkan.
10. Pastikan jadwal baru berjalan.
11. Nonaktifkan alarm.
12. Pastikan alarm tidak terpanggil.
13. Aktifkan kembali alarm.
14. Hapus alarm aktif.
15. Pastikan alarm yang dihapus tidak menghasilkan notifikasi.

## Alarm Berulang

16. Buat alarm dengan satu hari pengulangan.
17. Pastikan next trigger benar.
18. Simulasikan alarm terpanggil.
19. Pastikan occurrence berikutnya dijadwalkan.
20. Pastikan alarm sekali jalan menjadi nonaktif setelah terpanggil.

## Permission

21. Tolak exact alarm permission.
22. Pastikan switch tidak menetap aktif secara palsu.
23. Berikan exact alarm permission.
24. Pastikan alarm dapat dijadwalkan.
25. Tolak notification permission.
26. Pastikan aplikasi tidak crash.
27. Berikan notification permission.
28. Pastikan notifikasi muncul.

## Perubahan Sistem

29. Restart perangkat.
30. Pastikan alarm aktif dijadwalkan kembali.
31. Ubah zona waktu.
32. Pastikan jadwal dihitung ulang.
33. Ubah jam perangkat.
34. Pastikan jadwal dihitung ulang.

## Beberapa Alarm

35. Buat beberapa alarm aktif.
36. Pastikan setiap `PendingIntent` unik.
37. Pastikan membatalkan satu alarm tidak membatalkan alarm lain.
38. Pastikan notifikasi menunjukkan data alarm yang benar.

---

# 20. Verifikasi dengan ADB

Jika environment mendukung ADB, gunakan perintah yang relevan untuk:

- Memeriksa exact alarm permission.
- Memeriksa scheduled alarm.
- Mengirim broadcast untuk pengujian.
- Memeriksa log receiver.
- Mengubah status notification permission pada debug build.

Jangan menjalankan perintah destruktif tanpa kebutuhan.

Catat command yang digunakan pada laporan akhir.

---

# 21. Struktur Package yang Disarankan

```text
alarm/
├── scheduler/
│   ├── AlarmScheduler.kt
│   ├── AndroidAlarmScheduler.kt
│   └── AlarmTimeCalculator.kt
├── receiver/
│   ├── AlarmReceiver.kt
│   └── AlarmRescheduleReceiver.kt
├── notification/
│   └── AlarmNotificationManager.kt
└── permission/
    └── AlarmPermissionManager.kt
```

Sesuaikan dengan project yang ada.

Jangan memindahkan semua file jika berisiko merusak project.

---

# 22. Ketentuan Implementasi

- Gunakan Kotlin idiomatis.
- Gunakan coroutine secara lifecycle-aware.
- Jangan melakukan database query blocking pada main thread.
- Jangan membuat singleton yang memegang Activity.
- Jangan membuat duplicate `PendingIntent`.
- Jangan menyimpan `Context` Activity pada object jangka panjang.
- Jangan menambahkan library alarm pihak ketiga.
- Jangan menggunakan WorkManager untuk alarm presisi.
- Jangan menggunakan coroutine delay sebagai alarm.
- Jangan menggunakan timer sebagai alarm utama.
- Jangan menggunakan `setRepeating()`.
- Jangan membuat foreground service.
- Jangan membuat full-screen intent.
- Jangan menyalakan kamera.
- Jangan membuat penghitung sit-up.
- Jangan mengubah desain secara besar-besaran.
- Jangan menghapus CRUD yang sudah bekerja.
- Jangan meninggalkan alarm aktif palsu di database.
- Jangan melanjutkan ke tahap berikutnya.

---

# 23. Urutan Pengerjaan

1. Analisis project.
2. Tentukan strategi exact alarm permission.
3. Buat `AlarmTimeCalculator`.
4. Buat unit test kalkulasi waktu.
5. Buat `AlarmScheduler`.
6. Buat `PendingIntent` yang stabil.
7. Buat `AlarmReceiver`.
8. Buat notification channel dan notifikasi pengujian.
9. Integrasikan scheduler dengan tambah alarm.
10. Integrasikan scheduler dengan edit alarm.
11. Integrasikan scheduler dengan switch aktif.
12. Integrasikan scheduler dengan hapus alarm.
13. Buat `AlarmRescheduleReceiver`.
14. Implementasikan permission UI.
15. Tambahkan informasi alarm berikutnya.
16. Tambahkan debug test alarm jika diperlukan.
17. Jalankan unit test.
18. Jalankan build debug.
19. Lakukan pengujian manual.
20. Perbaiki seluruh error.

Jangan mengerjakan semuanya sekaligus tanpa build bertahap.

---

# 24. Kriteria Selesai

Tahap 3 dianggap selesai apabila:

- Alarm dapat dijadwalkan menggunakan `AlarmManager`.
- Exact alarm permission ditangani dengan benar.
- Alarm aktif memiliki `PendingIntent` yang unik.
- Alarm dapat dibatalkan.
- Alarm yang diedit dijadwalkan ulang.
- Alarm yang dihapus tidak terpanggil.
- `AlarmReceiver` menerima alarm.
- Notifikasi pengujian muncul.
- Alarm sekali jalan menjadi nonaktif setelah terpanggil.
- Alarm berulang menjadwalkan occurrence berikutnya.
- Alarm aktif dipulihkan setelah restart.
- Perubahan waktu dan zona waktu ditangani.
- Status permission tampil pada UI.
- Next alarm tampil dengan benar.
- Unit test kalkulasi waktu lulus.
- CRUD lama tetap berfungsi.
- Desain monokrom tetap konsisten.
- Project berhasil dibuild tanpa error.
- Tidak ada Foreground Service.
- Tidak ada full-screen alarm.
- Tidak ada kamera atau pose estimation.

---

# 25. Laporan Akhir

Setelah selesai, berikan laporan berisi:

1. Hasil analisis project awal.
2. Strategi exact alarm permission yang dipilih.
3. Alasan pemilihan API penjadwalan.
4. Dependency yang ditambahkan atau diubah.
5. Permission manifest yang ditambahkan.
6. Receiver yang didaftarkan.
7. File yang dibuat.
8. File yang diubah.
9. Alur penjadwalan alarm.
10. Alur pembatalan alarm.
11. Alur reschedule setelah restart.
12. Hasil unit test.
13. Hasil build.
14. Hasil pengujian manual.
15. Command ADB yang digunakan jika ada.
16. Masalah yang ditemukan dan cara memperbaikinya.
17. Hal yang sengaja belum dibuat karena termasuk Tahap 4.

Berhenti setelah mesin penjadwalan dan notifikasi pengujian berfungsi stabil.

Jangan melanjutkan ke ringtone, Foreground Service, full-screen intent, kamera, atau pose estimation.
