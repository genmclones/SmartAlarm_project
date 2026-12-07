# Prompt Tahap 4 — Alarm Berbunyi, Foreground Service, Full-Screen Intent, dan Lock Screen

Saya sedang melanjutkan pengembangan aplikasi Android native bernama **Interactive Alarm Pose** menggunakan Kotlin dan Jetpack Compose.

Aplikasi memiliki konsep alarm yang nantinya hanya dapat dihentikan setelah pengguna menyelesaikan sejumlah gerakan sit-up. Namun, pada tahap ini jangan mengimplementasikan kamera, pose estimation, atau penghitung sit-up terlebih dahulu.

Pertahankan desain aplikasi yang sudah dibuat:

- Monokrom.
- Editorial.
- Minimalis.
- Kontras tinggi.
- Sudut komponen rendah.
- Tidak terlihat seperti template Material 3 bawaan.

---

# Kondisi Project Sebelum Tahap Ini

Tahap sebelumnya seharusnya sudah memiliki:

- Home Screen.
- Add/Edit Alarm Screen.
- Room Database.
- CRUD alarm.
- Switch aktif dan nonaktif.
- `AlarmManager`.
- Exact alarm permission.
- `PendingIntent` unik untuk setiap alarm.
- `AlarmReceiver`.
- Reschedule setelah restart, perubahan waktu, dan perubahan zona waktu.
- Notifikasi pengujian ketika alarm terpanggil.
- Kalkulasi alarm berikutnya.
- Unit test perhitungan jadwal.
- Project berhasil dibuild tanpa error.

Sebelum mengubah kode, audit implementasi Tahap 3 yang sudah ada.

Jangan membuat mesin penjadwalan kedua jika implementasi lama masih dapat digunakan.

---

# 1. Fokus Tahap 4

Tahap ini hanya mencakup:

1. Foreground Service khusus alarm berbunyi.
2. Pemutaran ringtone alarm secara berulang.
3. Audio focus.
4. Getaran alarm.
5. Ongoing notification kategori alarm.
6. Full-screen intent.
7. Halaman alarm berbunyi.
8. Menampilkan halaman alarm di atas lock screen.
9. Menyalakan layar ketika alarm aktif.
10. Menghentikan suara dan getaran melalui jalur debug atau emergency sementara.
11. Menjaga state alarm aktif tetap konsisten.
12. Menangani proses aplikasi mati, activity ditutup, atau notifikasi ditekan.
13. Pengujian alarm pada berbagai kondisi perangkat.

Tahap ini belum mencakup:

- CameraX.
- Permission kamera.
- Foreground service type kamera.
- MediaPipe.
- Pose estimation.
- Landmark tubuh.
- Penghitung sit-up.
- Validasi gerakan.
- Riwayat penyelesaian.
- Snooze final.
- Pemilihan ringtone dari storage.
- Sinkronisasi cloud.
- Login.
- Server.

Jangan melanjutkan ke fitur tersebut.

---

# 2. Tujuan Tahap 4

Setelah tahap ini selesai, aplikasi harus dapat:

1. Menerima exact alarm dari `AlarmReceiver`.
2. Memulai `AlarmRingingService`.
3. Segera membuat foreground notification.
4. Memutar suara alarm berulang.
5. Menjalankan getaran jika opsi getaran aktif.
6. Menampilkan `AlarmRingingActivity` melalui full-screen intent.
7. Menampilkan activity di atas lock screen.
8. Menyalakan layar ketika alarm berbunyi.
9. Tetap berbunyi meskipun activity ditutup atau aplikasi tidak sedang terbuka.
10. Membuka kembali halaman alarm ketika notifikasi ditekan.
11. Menghindari dua service atau dua suara untuk alarm yang sama.
12. Menghentikan seluruh resource dengan bersih saat alarm dihentikan.
13. Menangani full-screen intent permission pada Android modern.
14. Tetap berfungsi sebagai heads-up notification jika full-screen intent tidak diizinkan.
15. Menjaga jadwal alarm berulang tetap berjalan.
16. Menonaktifkan alarm sekali jalan sesuai implementasi Tahap 3.

---

# 3. Analisis Awal Wajib

Sebelum melakukan perubahan:

1. Periksa `minSdk`, `targetSdk`, dan `compileSdk`.
2. Periksa seluruh permission manifest.
3. Periksa `AlarmReceiver`.
4. Periksa notification channel Tahap 3.
5. Periksa `AlarmEntity`.
6. Periksa repository dan DAO.
7. Periksa cara ringtone dan getaran disimpan.
8. Periksa apakah `isVibrationEnabled` sudah tersedia.
9. Periksa apakah entity sudah memiliki field ringtone.
10. Periksa navigation dan activity utama.
11. Periksa apakah project menggunakan satu Activity Compose atau beberapa Activity.
12. Periksa theme untuk dark mode.
13. Periksa apakah notification permission sudah ditangani.
14. Periksa apakah exact alarm permission sudah ditangani.
15. Periksa apakah full-screen intent permission belum ditangani.
16. Periksa apakah sudah ada service lama.
17. Jangan menggandakan service atau notification channel.
18. Berikan ringkasan hasil analisis dan daftar file yang akan diubah sebelum mulai implementasi.

Jika struktur project berbeda dari prompt ini, sesuaikan tanpa merusak fitur yang sudah berjalan.

---

# 4. Arsitektur Tahap 4

Gunakan alur berikut:

```text
AlarmManager
    ↓
AlarmReceiver
    ↓
AlarmRingingService
    ├── Foreground Notification
    ├── Full-Screen Intent
    ├── Alarm Audio
    └── Vibration
            ↓
AlarmRingingActivity
    ├── Menampilkan waktu
    ├── Menampilkan label
    ├── Menampilkan target sit-up
    ├── Menampilkan placeholder challenge
    └── Mengirim perintah stop sementara
```

Pisahkan tanggung jawab secara tegas:

- `AlarmReceiver` hanya menerima event dan memulai service.
- `AlarmRingingService` mengendalikan audio, getaran, foreground lifecycle, dan notification.
- `AlarmRingingActivity` hanya mengendalikan tampilan serta interaksi pengguna.
- Repository mengambil data alarm.
- Database tetap menjadi sumber data alarm.
- Jangan menaruh pemutaran audio langsung di Composable.
- Jangan menaruh database query blocking di Activity atau Receiver.

---

# 5. Komponen yang Harus Dibuat atau Dirapikan

Buat atau rapikan komponen berikut:

```text
AlarmRingingService
AlarmRingingActivity
AlarmPlaybackController
AlarmVibrationController
AlarmRingingNotificationFactory
FullScreenIntentPermissionManager
AlarmRingingContract
AlarmRingingUiState
AlarmRingingViewModel
```

Nama dapat disesuaikan, tetapi tanggung jawabnya harus tetap jelas.

## AlarmRingingContract

Buat constant terpusat untuk:

```text
ACTION_START_ALARM
ACTION_STOP_ALARM
EXTRA_ALARM_ID
EXTRA_TRIGGER_TOKEN
NOTIFICATION_ID_BASE
RINGING_CHANNEL_ID
```

Jangan menyebarkan string action hardcoded di banyak file.

Gunakan nama action yang mencakup package aplikasi agar tidak bentrok.

Contoh konsep:

```text
com.example.interactivealarmpose.action.START_ALARM
com.example.interactivealarmpose.action.STOP_ALARM
```

Gunakan package project sebenarnya.

---

# 6. Perubahan pada AlarmReceiver

Ubah `AlarmReceiver` dari Tahap 3 agar:

1. Membaca `alarmId`.
2. Memvalidasi ID.
3. Mengambil data alarm dari Room.
4. Memastikan alarm masih aktif.
5. Memastikan alarm memang occurrence yang valid.
6. Memulai `AlarmRingingService` menggunakan explicit intent.
7. Mengirim `alarmId`, action start, dan trigger token jika digunakan.
8. Tidak lagi hanya menampilkan notifikasi pengujian.
9. Tetap menjalankan logika alarm berikutnya sesuai Tahap 3.
10. Menggunakan `goAsync()` jika membutuhkan query database.
11. Selalu menyelesaikan `PendingResult`.
12. Menangani kegagalan start service tanpa crash.

Gunakan:

```kotlin
ContextCompat.startForegroundService(context, serviceIntent)
```

atau API ekuivalen yang sesuai.

Exact alarm yang memang diminta pengguna dapat menjadi konteks yang sah untuk memulai foreground service dari background. Tetap tangani:

```text
ForegroundServiceStartNotAllowedException
SecurityException
IllegalStateException
```

Jangan memulai service dari `BOOT_COMPLETED`.

Boot receiver hanya menjadwalkan ulang alarm.

---

# 7. Foreground Service

Buat `AlarmRingingService` sebagai service yang tidak exported.

## Manifest Service

Deklarasikan service dengan konsep:

```xml
<service
    android:name=".alarm.service.AlarmRingingService"
    android:enabled="true"
    android:exported="false"
    android:foregroundServiceType="mediaPlayback" />
```

Sesuaikan path dengan project.

Tambahkan permission yang sesuai:

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
```

Jangan menambahkan type camera pada tahap ini.

Jangan menggunakan `specialUse` jika kebutuhan utama service adalah playback audio.

## Lifecycle Service

`AlarmRingingService` harus:

1. Membaca action pada `onStartCommand()`.
2. Memvalidasi `alarmId`.
3. Mengambil data alarm.
4. Segera memanggil `startForeground()`.
5. Membuat notification yang benar.
6. Memulai audio.
7. Memulai getaran jika diaktifkan.
8. Mencegah pemutaran ganda.
9. Menangani action stop.
10. Membersihkan seluruh resource saat dihentikan.
11. Menghentikan dirinya sendiri jika data alarm tidak ditemukan.
12. Menghentikan dirinya sendiri jika alarm sudah tidak valid.
13. Menangani service dibuat ulang oleh sistem.
14. Tidak menyimpan reference Activity.
15. Tidak memulai CameraX.
16. Tidak meminta permission dari service.

## Return Value

Pilih return value secara sengaja.

Rekomendasi:

```text
START_NOT_STICKY
```

Alasannya:

- Alarm baru harus dimulai dari trigger alarm yang valid.
- Jangan membuat service tiba-tiba berbunyi lagi tanpa extra setelah dibunuh sistem.
- Jika menggunakan strategi lain, jelaskan alasannya.

Jangan memilih `START_STICKY` secara otomatis tanpa menangani intent null.

---

# 8. Start Foreground dengan Cepat

Setelah service dimulai, foreground notification harus dibuat secepat mungkin.

Urutan yang aman:

1. Baca data minimum dari intent.
2. Buat notification awal.
3. Panggil `startForeground()`.
4. Lanjutkan mengambil data lengkap jika masih diperlukan.
5. Perbarui notification setelah data tersedia.
6. Mulai audio dan getaran.

Jangan melakukan query berat sebelum `startForeground()`.

Jika service membutuhkan data dari Room:

- Kirim data minimum yang aman melalui intent untuk notification awal; atau
- Buat notification generik sementara;
- Kemudian update setelah query selesai.

Gunakan foreground notification behavior immediate jika API dan kompatibilitas memungkinkan karena alarm adalah interupsi yang mendesak.

---

# 9. Notification Channel Alarm

Buat channel khusus untuk alarm berbunyi.

Jangan menggunakan channel notifikasi pengujian jika konfigurasi channel-nya tidak sesuai.

Contoh:

```text
Channel ID           : ringing_alarms
Channel Name         : Alarm berbunyi
Importance           : HIGH
Category             : ALARM
Lockscreen visibility: PUBLIC atau sesuai kebutuhan
Badge                : false
```

Ketentuan:

- Channel dibuat pada startup aplikasi.
- Jangan membuat channel baru untuk setiap alarm.
- Jangan terus menghapus dan membuat ulang channel.
- Ingat bahwa setelah channel dibuat, beberapa atribut dikontrol pengguna.
- Jika channel lama salah selama development, gunakan channel ID versi baru secara terkontrol.
- Jangan mengandalkan suara channel jika audio alarm diputar sendiri oleh service.
- Hindari suara ganda dari channel dan player.
- Pilih salah satu sumber audio utama.

Rekomendasi:

- Notification channel dibuat tanpa suara tambahan.
- Audio utama dikendalikan oleh `AlarmPlaybackController`.
- Notification tetap berimportance tinggi untuk heads-up dan full-screen intent.

---

# 10. Foreground Notification Alarm

Notification harus:

- Ongoing.
- Tidak auto-cancel selama alarm aktif.
- Menggunakan `CATEGORY_ALARM`.
- Berpriority tinggi.
- Memiliki small icon valid.
- Menampilkan waktu atau label alarm.
- Membuka `AlarmRingingActivity`.
- Memiliki full-screen intent.
- Memiliki content intent.
- Memiliki action stop hanya untuk development atau emergency sementara.
- Menggunakan `PendingIntent.FLAG_IMMUTABLE`.
- Menggunakan explicit intent.
- Memiliki notification ID stabil berdasarkan alarm yang sedang berbunyi.

Contoh konten:

```text
Judul: 06:00 · Alarm Pagi
Isi  : Alarm sedang berbunyi
Target: 15 sit-up
```

## Tombol Stop Sementara

Karena kamera dan pose belum dibuat, sediakan tombol:

```text
STOP TEST ALARM
```

Namun tombol tersebut harus:

- Diberi label jelas sebagai fitur sementara.
- Hanya muncul pada debug build bila memungkinkan.
- Tidak dianggap sebagai desain final.
- Mengirim action stop ke service.
- Menghentikan audio dan getaran dengan benar.
- Tidak membuat jalur logic yang berbeda total dari stop final.

Pada release atau demo sementara, jika tombol harus tersedia, beri keterangan:

```text
Emergency stop — development only
```

Jangan membuat tombol tersembunyi yang sulit ditemukan selama pengembangan.

---

# 11. Full-Screen Intent

Tambahkan permission:

```xml
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />
```

Aplikasi ini memang memiliki fungsi inti sebagai aplikasi alarm sehingga full-screen intent sesuai dengan use case.

## Notification Full-Screen PendingIntent

Buat explicit `PendingIntent` menuju `AlarmRingingActivity`.

Gunakan:

```text
setFullScreenIntent(pendingIntent, true)
```

Pastikan:

- Intent explicit.
- Extra `alarmId` tersedia.
- Data URI atau identifier unik tersedia jika diperlukan.
- PendingIntent immutable.
- Activity tidak exported kecuali ada alasan.
- Intent flags mencegah duplikasi activity yang tidak perlu.

Flags yang dapat dipertimbangkan:

```text
FLAG_ACTIVITY_NEW_TASK
FLAG_ACTIVITY_CLEAR_TOP
FLAG_ACTIVITY_SINGLE_TOP
```

Pilih berdasarkan behavior task project.

Jangan menambahkan flags tanpa memahami efeknya.

## Android 14 dan Lebih Baru

Implementasikan pengecekan:

```text
NotificationManager.canUseFullScreenIntent()
```

Jika tidak diizinkan:

- Jangan crash.
- Tetap tampilkan heads-up notification.
- Tampilkan status permission di halaman pengaturan atau Home.
- Sediakan tombol menuju `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`.
- Jelaskan bahwa izin diperlukan agar alarm dapat langsung memenuhi layar.
- Jangan membuka halaman settings berulang kali secara otomatis.

Buat `FullScreenIntentPermissionManager` agar logika API version tidak tersebar.

---

# 12. AlarmRingingActivity

Buat Activity khusus untuk layar alarm.

Jangan memaksakan screen ini masuk ke navigation utama jika lifecycle khusus activity lebih aman untuk full-screen alarm.

## Manifest Activity

Konsep:

```xml
<activity
    android:name=".alarm.ui.AlarmRingingActivity"
    android:excludeFromRecents="true"
    android:exported="false"
    android:launchMode="singleTop"
    android:showWhenLocked="true"
    android:turnScreenOn="true"
    android:theme="@style/Theme.InteractiveAlarmPose.Alarm" />
```

Sesuaikan style dan struktur project.

Untuk kompatibilitas, panggil juga API activity:

```kotlin
setShowWhenLocked(true)
setTurnScreenOn(true)
```

Jangan menggunakan API lama untuk menonaktifkan keyguard secara paksa.

Jangan meminta pengguna melewati keamanan perangkat.

Activity hanya menutupi lock screen sesuai izin sistem.

## Behavior Activity

Activity harus:

1. Membaca `alarmId`.
2. Mengambil state alarm.
3. Menampilkan UI segera.
4. Menampilkan fallback jika data belum tersedia.
5. Membuka service jika activity dibuka dari notification tetapi service belum aktif.
6. Tidak memulai audio kedua jika service sudah berjalan.
7. Menangani intent baru melalui `onNewIntent()`.
8. Menjaga satu instance untuk alarm yang sama.
9. Selesai ketika service berhenti.
10. Tidak menampilkan dirinya di recent apps.
11. Tidak membocorkan data sensitif di lock screen.
12. Menangani tombol back secara khusus.
13. Tidak mengizinkan back menghentikan suara.
14. Tidak menutup service hanya karena activity pause.
15. Tidak memulai kamera pada tahap ini.

---

# 13. Desain Alarm Ringing Screen

Gunakan dark theme secara konsisten.

## Struktur Visual

```text
ALARM

06:00
ALARM PAGI

0 / 15
SIT-UP

────────────────────────

TANTANGAN GERAKAN
Kamera akan ditambahkan pada tahap berikutnya.

[ PLACEHOLDER AREA ]

ALARM SEDANG BERBUNYI

[ HENTIKAN ALARM UJI ]
```

## Ketentuan Desain

- Background hitam.
- Teks putih.
- Waktu berukuran sangat besar.
- Label alarm terlihat tetapi tidak mengalahkan waktu.
- Target sit-up terlihat jelas.
- Placeholder kamera menggunakan border tipis.
- Tidak menggunakan rounded card besar.
- Tidak menggunakan gradient.
- Tidak menggunakan warna ungu.
- Tidak menggunakan animasi berlebihan.
- Gunakan safe drawing insets.
- Gunakan layout responsif.
- Screen tidak boleh sleep selama alarm aktif jika memang diperlukan.

Boleh menggunakan:

```text
FLAG_KEEP_SCREEN_ON
```

atau Compose equivalent pada activity, tetapi lepaskan behavior setelah activity selesai.

Jangan menggunakan wakelock manual jika `setTurnScreenOn()` dan UI aktif sudah cukup.

Jika wakelock benar-benar diperlukan berdasarkan pengujian perangkat, gunakan secara terbatas dan selalu release.

---

# 14. Penanganan Tombol Back, Home, dan Recent Apps

## Tombol Back

Selama alarm aktif:

- Tombol back tidak boleh menghentikan service.
- Tampilkan pesan singkat bahwa alarm belum selesai.
- Untuk development, arahkan pengguna ke tombol emergency stop.
- Jangan membuat navigation loop.

Gunakan predictive back handling yang sesuai dengan Compose dan target SDK.

## Tombol Home

Jika pengguna menekan Home:

- Activity boleh masuk background.
- Service tetap berbunyi.
- Ongoing notification tetap tersedia.
- Pengguna dapat kembali melalui notification.

## Recent Apps

Activity alarm tidak perlu tampil sebagai task permanen di recent apps.

Jika pengguna menghapus aplikasi dari recent apps:

- Service tidak boleh langsung kehilangan cleanup logic.
- Behavior harus diuji pada perangkat.
- Jangan mengandalkan `onTaskRemoved()` sebagai satu-satunya mekanisme.

---

# 15. AlarmPlaybackController

Pisahkan logic audio ke class khusus.

Tanggung jawab:

1. Menyiapkan player.
2. Mengatur audio attributes untuk alarm.
3. Meminta audio focus.
4. Memulai playback loop.
5. Menangani error sumber audio.
6. Menggunakan default alarm ringtone sebagai fallback.
7. Menghentikan playback.
8. Me-release player.
9. Mengembalikan audio focus.
10. Mencegah double playback.

## Sumber Audio

Untuk tahap ini gunakan:

1. Ringtone alarm yang tersimpan jika format dan URI valid; atau
2. Default alarm ringtone sistem; atau
3. File alarm bawaan aplikasi sebagai fallback terakhir.

Jangan membaca file storage arbitrer tanpa permission yang benar.

Jika field ringtone belum siap, gunakan default alarm ringtone sistem.

## Audio Attributes

Gunakan:

```text
AudioAttributes.USAGE_ALARM
AudioAttributes.CONTENT_TYPE_SONIFICATION
```

Jangan menggunakan `USAGE_MEDIA`.

Jangan mengandalkan `STREAM_MUSIC`.

## Playback Loop

Pastikan suara berulang selama alarm aktif.

Jika menggunakan `MediaPlayer`:

- Set looping.
- Handle `setDataSource`.
- Gunakan try/catch.
- Gunakan `prepareAsync()` jika sesuai.
- Tangani `onPrepared`.
- Tangani `onError`.
- Release pada stop dan destroy.

Jika menggunakan `Ringtone`:

- Audit dukungan looping pada rentang API target.
- Jangan mengasumsikan looping tersedia sama pada semua versi.
- Pilih pendekatan yang paling stabil.

Jangan membuat instance player baru setiap kali activity recomposition.

---

# 16. Audio Focus

Buat audio focus request yang sesuai.

Ketentuan:

- Minta audio focus sebelum playback.
- Gunakan `AudioAttributes.USAGE_ALARM`.
- Tangani hasil gagal.
- Jangan crash jika focus ditolak.
- Jangan mengulang request tanpa batas.
- Abandon audio focus saat alarm berhenti.
- Tangani perubahan focus secara masuk akal.

Untuk alarm:

- Hormati panggilan telepon dan kebijakan sistem.
- Jangan mencoba melewati Do Not Disturb secara ilegal.
- Jangan mengubah volume sistem pengguna secara paksa.
- Jangan menaikkan volume alarm otomatis tanpa persetujuan.
- Jangan menulis ke system settings.

Tambahkan logging untuk hasil audio focus.

---

# 17. AlarmVibrationController

Pisahkan getaran ke class khusus.

Tambahkan permission:

```xml
<uses-permission android:name="android.permission.VIBRATE" />
```

Gunakan:

- `VibratorManager` pada API modern.
- `Vibrator` fallback pada API lama.
- `VibrationEffect.createWaveform()` untuk pola berulang.
- Usage alarm jika API mendukung.

Contoh pola:

```text
0 ms diam
700 ms getar
500 ms diam
700 ms getar
1000 ms diam
ulang
```

Ketentuan:

- Hanya aktif jika `isVibrationEnabled = true`.
- Cek apakah perangkat memiliki vibrator.
- Stop getaran saat alarm berhenti.
- Stop getaran saat service destroy.
- Jangan membuat pola sangat rapat tanpa jeda.
- Jangan mengabaikan pengaturan sistem secara paksa.
- Jangan menggunakan vibrator dari Composable.

---

# 18. State Alarm yang Sedang Berbunyi

Buat state internal yang konsisten.

Minimal:

```text
Idle
Starting
Ringing
Stopping
Stopped
Error
```

State dapat disimpan di:

- Service singleton state holder yang aman.
- Repository in-memory application scoped.
- `StateFlow` dari controller.
- Mekanisme lain yang sederhana.

Jangan menyimpan Activity reference.

## Single Active Alarm

Untuk versi awal, pilih kebijakan:

```text
Hanya satu alarm boleh berbunyi pada satu waktu.
```

Jika alarm kedua terpanggil saat alarm pertama masih berbunyi, rekomendasi:

- Hentikan sesi alarm lama secara bersih.
- Mulai alarm baru.
- Catat log bahwa alarm diganti.

Alternatifnya, abaikan alarm kedua dan catat kegagalan.

Pilih satu dan dokumentasikan.

Jangan membiarkan dua player dan dua vibrator berjalan bersamaan.

---

# 19. Stop Alarm

Buat satu jalur penghentian terpusat.

```text
ACTION_STOP_ALARM
    ↓
AlarmRingingService.stopAlarm()
    ├── Stop audio
    ├── Abandon audio focus
    ├── Stop vibration
    ├── Cancel notification
    ├── Update ringing state
    ├── Notify UI
    ├── stopForeground
    └── stopSelf
```

Jangan menghentikan audio hanya dari Activity.

Activity harus mengirim command ke service.

## Setelah Stop

- Activity ditutup.
- Notification dihapus.
- Service berhenti.
- Player release.
- Vibrator cancel.
- State kembali idle.
- Alarm berikutnya tetap terjadwal.
- Alarm sekali jalan tetap nonaktif sesuai Tahap 3.
- Alarm berulang tetap aktif.
- Jangan menghapus data alarm.

---

# 20. Emergency Stop Sementara

Karena sit-up belum diimplementasikan, sediakan emergency stop sementara.

Aturan:

- Untuk debug build, tombol selalu tersedia.
- Untuk release demo, dapat menggunakan tekan dan tahan selama tiga detik.
- Tampilkan countdown atau progress sederhana.
- Beri label bahwa ini hanya untuk tahap pengembangan.
- Jangan menyamarkan tombol.
- Jangan menggunakan kombinasi tombol hardware rahasia.
- Jangan membuat pengguna terjebak tanpa cara menghentikan alarm.

Contoh:

```text
TEKAN DAN TAHAN 3 DETIK
HENTIKAN ALARM UJI
```

Pada tahap kamera dan pose, tombol ini akan diubah menjadi fallback darurat, bukan metode utama.

---

# 21. Full-Screen Intent Permission UI

Tambahkan status permission di Home atau Settings.

Jika permission tersedia:

```text
FULL-SCREEN ALARM
ENABLED
```

Jika belum tersedia:

```text
FULL-SCREEN ALARM REQUIRED

Izinkan aplikasi menampilkan alarm layar penuh
saat perangkat terkunci.

[ BUKA PENGATURAN ]
```

Ketentuan:

- Gunakan desain monokrom.
- Border tipis.
- Radius kecil.
- Jangan membuka settings otomatis.
- Periksa ulang permission saat aplikasi kembali ke foreground.
- Jangan terus menampilkan dialog.
- Jika pengguna menolak, alarm tetap berjalan melalui notification dan service.

---

# 22. Notification Permission

Pertahankan alur notification permission dari Tahap 3.

Jika notification permission ditolak:

- Service tetap harus menangani kondisi secara aman.
- Jelaskan bahwa alarm mungkin tidak tampil penuh atau di notification drawer sesuai versi sistem.
- Jangan memulai alarm dalam keadaan yang membuat pengguna tidak dapat menghentikannya.
- Selama development, cegah aktivasi alarm jika notification permission yang dibutuhkan belum tersedia.
- Tampilkan status permission dengan jelas.

Jangan meminta permission saat alarm sudah sedang berbunyi.

Permission harus disiapkan saat pengguna membuat atau mengaktifkan alarm.

---

# 23. Ringtone Field dan Database

Jika `AlarmEntity` belum memiliki ringtone, tambahkan field sederhana:

```kotlin
ringtoneUri: String?
```

Gunakan migration Room yang benar.

Jangan menggunakan destructive migration pada data pengguna kecuali project masih benar-benar development dan keputusan tersebut dijelaskan.

Pada tahap ini:

- `null` berarti default alarm ringtone sistem.
- Jangan membuat ringtone picker kompleks.
- Jangan meminta storage permission.
- Jangan membaca file path mentah.
- Simpan URI dalam bentuk string jika tersedia.

Jika field sudah ada, gunakan implementasi lama.

---

# 24. AlarmRingingViewModel

ViewModel bertanggung jawab untuk:

- Mengambil `alarmId`.
- Memuat data alarm.
- Menyediakan `AlarmRingingUiState`.
- Mengamati ringing state.
- Mengirim command stop ke service.
- Menyediakan label, waktu, dan target sit-up.
- Menangani alarm tidak ditemukan.
- Menutup activity setelah service berhenti.

ViewModel tidak boleh:

- Memegang `MediaPlayer`.
- Memegang `Vibrator`.
- Memegang Activity.
- Memutar audio.
- Membuat notification.

---

# 25. Sinkronisasi Activity dan Service

Activity harus mengetahui apakah service masih aktif.

Gunakan salah satu pendekatan sederhana:

- Shared `StateFlow` application-scoped.
- Broadcast internal explicit.
- Repository status in-memory.
- Bound service jika benar-benar diperlukan.

Rekomendasi:

- Gunakan state holder application-scoped yang sederhana.
- Jangan menggunakan deprecated LocalBroadcastManager.
- Jangan melakukan polling service setiap detik.
- Jangan memeriksa daftar running service melalui API deprecated.

Activity selesai ketika state berubah menjadi stopped.

---

# 26. Handling Intent Baru

Jika activity sudah terbuka lalu alarm lain datang:

- `onNewIntent()` harus memperbarui `alarmId`.
- UI harus mengganti data.
- Jangan membuat activity duplikat.
- Pastikan service dan activity sepakat alarm mana yang aktif.

Jika notification ditekan beberapa kali:

- Jangan membuat banyak activity.
- Jangan membuat banyak player.
- Jangan mereset playback tanpa alasan.

---

# 27. Screen On dan Lock Screen

Gunakan API modern:

```text
Activity.setShowWhenLocked(true)
Activity.setTurnScreenOn(true)
```

Manifest attributes juga dapat digunakan.

Ketentuan:

- Jangan menggunakan deprecated `KeyguardLock.disableKeyguard()`.
- Jangan meminta permission overlay.
- Jangan menggunakan `SYSTEM_ALERT_WINDOW`.
- Jangan menghapus keamanan lock screen.
- Jangan mencoba unlock perangkat.
- Activity hanya tampil di atas lock screen sesuai kontrol sistem.
- Setelah activity selesai, layar dan lock screen kembali mengikuti sistem.

---

# 28. Dark Theme Khusus Alarm

Gunakan theme khusus untuk `AlarmRingingActivity`.

Karakteristik:

- Background hitam.
- Status bar hitam.
- Navigation bar hitam.
- Ikon system bar terang.
- Edge-to-edge.
- Tidak ada action bar bawaan.
- Tidak ada transisi terang yang mengganggu.
- Tidak mengikuti dynamic color.
- Kontras tinggi.

Pastikan system bar insets ditangani.

Jangan menyembunyikan navigation gesture tanpa alasan.

---

# 29. Accessibility dan Safety

Alarm screen harus:

- Memiliki content description untuk ikon.
- Memiliki tombol emergency stop yang dapat diakses TalkBack.
- Memiliki target sentuh minimal 48dp.
- Tidak hanya mengandalkan warna.
- Menampilkan target sit-up dalam teks.
- Tetap terbaca pada font scale besar.
- Tidak menggunakan flashing cepat.
- Tidak menggunakan animasi yang dapat memicu fotosensitivitas.
- Tidak membuat suara melebihi kontrol volume alarm sistem.
- Tidak memaksa volume maksimum.
- Tidak memblokir tombol emergency perangkat.
- Tidak mengganggu akses panggilan darurat.

---

# 30. Error Handling

Tangani kondisi berikut:

1. `alarmId` hilang.
2. Alarm tidak ditemukan di database.
3. Alarm sudah dinonaktifkan.
4. Service dimulai dengan intent null.
5. Audio URI tidak valid.
6. Default ringtone tidak tersedia.
7. MediaPlayer gagal prepare.
8. Audio focus ditolak.
9. Perangkat tidak memiliki vibrator.
10. Notification permission ditolak.
11. Full-screen intent permission ditolak.
12. Foreground service gagal dimulai.
13. `SecurityException`.
14. `ForegroundServiceStartNotAllowedException`.
15. Notification channel diblokir pengguna.
16. Activity dibuka tanpa service aktif.
17. Service berhenti saat activity masih terbuka.
18. Alarm kedua masuk ketika alarm pertama aktif.
19. Process dibuat ulang.
20. Stop command dipanggil lebih dari sekali.

Tidak boleh ada crash.

Tampilkan fallback yang dapat dipahami jika memungkinkan.

---

# 31. Logging

Gunakan tag konsisten.

Log minimal:

```text
AlarmReceiver received alarm
AlarmRingingService start requested
Foreground notification posted
Playback start requested
Playback started
Playback fallback used
Audio focus granted or denied
Vibration started
Full-screen intent available or unavailable
AlarmRingingActivity opened
Stop requested
Playback released
Vibration cancelled
Service stopped
Duplicate alarm ignored or replaced
```

Jangan mencetak URI sensitif secara penuh jika tidak diperlukan.

Jangan memenuhi log setiap beberapa milidetik.

---

# 32. Unit Test

Buat unit test untuk komponen yang dapat diuji tanpa Android framework bila memungkinkan.

Minimal:

- Mapping entity ke ringing UI.
- Pemilihan fallback ringtone.
- State transition:
  - idle ke starting;
  - starting ke ringing;
  - ringing ke stopping;
  - stopping ke stopped.
- Duplicate start policy.
- Stop idempotent.
- Alarm data tidak ditemukan.
- Label kosong memakai fallback.

Untuk player dan vibrator, gunakan interface agar dapat dibuat fake pada test.

Jangan memaksakan unit test untuk API Android yang lebih cocok diuji secara instrumented.

---

# 33. Instrumentation atau Integration Test

Jika environment memungkinkan, buat test untuk:

- Activity dapat dibuka dengan `alarmId`.
- Activity menampilkan waktu.
- Tombol debug stop mengirim action.
- Intent baru memperbarui alarm.
- Activity selesai setelah state stopped.
- Full-screen pending intent dibuat dengan target yang benar.
- Notification memiliki category alarm.
- Notification ongoing.
- Service stop membersihkan state.

Gunakan fake playback controller agar test tidak benar-benar membunyikan alarm.

---

# 34. Pengujian Manual

Lakukan pengujian di emulator dan minimal satu perangkat fisik jika tersedia.

## Kondisi Aplikasi

1. Aplikasi terbuka.
2. Aplikasi di background.
3. Aplikasi dihapus dari recent apps.
4. Layar menyala.
5. Layar mati.
6. Perangkat terkunci.
7. Mode Doze atau idle.
8. Mode hemat baterai.
9. Setelah perangkat restart.
10. Setelah aplikasi diperbarui.

## Audio

11. Volume alarm rendah.
12. Volume alarm tinggi.
13. Musik sedang diputar.
14. Video sedang diputar.
15. Earphone terhubung.
16. Bluetooth audio terhubung.
17. Ringtone URI valid.
18. Ringtone URI invalid.
19. Default alarm ringtone tidak tersedia.
20. Stop alarm dua kali.

## Getaran

21. Getaran aktif.
22. Getaran nonaktif.
23. Perangkat tanpa vibrator.
24. Silent mode.
25. Do Not Disturb.

Jangan mencoba melewati Do Not Disturb.

Catat behavior yang dikontrol sistem.

## Full-Screen

26. Permission full-screen diberikan.
27. Permission full-screen ditolak.
28. Notifikasi aktif.
29. Notifikasi ditolak.
30. Screen terkunci dengan PIN.
31. Screen terkunci tanpa PIN.
32. User sedang menggunakan aplikasi lain.
33. User sedang berada di Home launcher.

## Lifecycle

34. Tekan Home saat alarm berbunyi.
35. Tekan Back.
36. Tekan notification.
37. Tekan notification berulang kali.
38. Rotasi perangkat jika didukung.
39. Ubah font scale.
40. Aktifkan dark theme sistem.
41. Bunyi alarm kedua saat alarm pertama aktif.
42. Hentikan service dari Task Manager Android jika tersedia.
43. Buka ulang aplikasi setelah service dihentikan sistem.

---

# 35. Verifikasi dengan ADB

Jika ADB tersedia, gunakan command yang relevan untuk:

- Memicu receiver debug.
- Melihat log service.
- Memeriksa notification.
- Memeriksa permission full-screen intent.
- Mengubah notification permission pada debug build.
- Menyalakan dan mematikan layar.
- Mensimulasikan Doze dengan hati-hati.
- Menghentikan process untuk menguji cleanup.
- Memeriksa service yang sedang aktif.

Jangan menjalankan command destruktif tanpa kebutuhan.

Cantumkan command yang digunakan pada laporan akhir.

---

# 36. Struktur Package yang Disarankan

Sesuaikan dengan project.

```text
alarm/
├── contract/
│   └── AlarmRingingContract.kt
├── service/
│   └── AlarmRingingService.kt
├── playback/
│   ├── AlarmPlaybackController.kt
│   └── AndroidAlarmPlaybackController.kt
├── vibration/
│   ├── AlarmVibrationController.kt
│   └── AndroidAlarmVibrationController.kt
├── notification/
│   └── AlarmRingingNotificationFactory.kt
├── permission/
│   └── FullScreenIntentPermissionManager.kt
├── state/
│   ├── AlarmRingingState.kt
│   └── AlarmRingingStateHolder.kt
└── ui/
    ├── AlarmRingingActivity.kt
    ├── AlarmRingingScreen.kt
    ├── AlarmRingingUiState.kt
    └── AlarmRingingViewModel.kt
```

Jangan memindahkan semua file hanya demi mengikuti struktur jika berisiko.

---

# 37. Ketentuan Implementasi

- Gunakan Kotlin idiomatis.
- Gunakan explicit intent.
- Gunakan immutable PendingIntent.
- Gunakan foreground service type yang sesuai.
- Gunakan notification category alarm.
- Gunakan audio attributes alarm.
- Gunakan audio focus.
- Gunakan getaran yang dapat dihentikan.
- Gunakan satu sumber kebenaran state alarm aktif.
- Pastikan stop idempotent.
- Pastikan release resource selalu dipanggil.
- Jangan memutar audio dari Activity.
- Jangan memutar audio dari ViewModel.
- Jangan memutar audio dari Composable.
- Jangan memulai kamera.
- Jangan meminta camera permission.
- Jangan menambahkan MediaPipe.
- Jangan menggunakan overlay permission.
- Jangan mematikan keyguard.
- Jangan memaksa volume maksimum.
- Jangan melewati Do Not Disturb.
- Jangan menggunakan WorkManager.
- Jangan menggunakan coroutine delay sebagai mesin alarm.
- Jangan menggunakan service sticky tanpa alasan.
- Jangan membuat service exported.
- Jangan membuat activity exported tanpa alasan.
- Jangan menghapus fitur Tahap 3.
- Jangan melanjutkan ke tahap berikutnya.

---

# 38. Urutan Pengerjaan

Kerjakan bertahap:

1. Audit Tahap 3.
2. Tentukan manifest permission.
3. Buat ringing contract.
4. Buat notification channel alarm.
5. Buat notification factory.
6. Buat playback controller.
7. Buat vibration controller.
8. Buat ringing state holder.
9. Buat foreground service.
10. Hubungkan receiver ke service.
11. Buat activity alarm.
12. Terapkan lock screen dan turn screen on.
13. Buat UI ringing screen.
14. Implementasikan debug stop.
15. Implementasikan full-screen permission manager.
16. Tambahkan permission status UI.
17. Uji duplicate start.
18. Uji cleanup.
19. Jalankan unit test.
20. Jalankan build.
21. Lakukan pengujian manual.
22. Perbaiki error dan warning penting.

Build setelah beberapa perubahan besar.

Jangan menunggu seluruh fitur selesai sebelum build pertama.

---

# 39. Kriteria Selesai

Tahap 4 dianggap selesai apabila:

- AlarmReceiver berhasil memulai Foreground Service.
- Service memanggil `startForeground()` dengan benar.
- Notification alarm ongoing muncul.
- Notification menggunakan category alarm.
- Full-screen intent dikonfigurasi.
- Full-screen permission ditangani.
- Activity dapat tampil di atas lock screen.
- Layar menyala ketika alarm berbunyi.
- Alarm memutar ringtone berulang.
- Audio menggunakan usage alarm.
- Audio focus ditangani.
- Getaran berjalan sesuai setting.
- Alarm tetap berbunyi ketika Activity masuk background.
- Notification dapat membuka kembali Activity.
- Tidak ada double playback.
- Stop alarm menghentikan seluruh resource.
- Emergency stop sementara tersedia.
- Alarm berulang tetap dijadwalkan.
- Alarm sekali jalan tetap ditangani sesuai Tahap 3.
- CRUD tetap bekerja.
- Desain monokrom tetap konsisten.
- Unit test relevan lulus.
- Project berhasil dibuild tanpa error.
- Belum ada CameraX.
- Belum ada MediaPipe.
- Belum ada penghitungan sit-up.

---

# 40. Laporan Akhir

Setelah selesai, berikan laporan berisi:

1. Hasil audit implementasi Tahap 3.
2. Keputusan arsitektur Foreground Service.
3. Foreground service type yang digunakan.
4. Permission manifest yang ditambahkan.
5. Notification channel yang dibuat.
6. Strategi full-screen intent.
7. Strategi lock screen.
8. Strategi pemutaran audio.
9. Strategi audio focus.
10. Strategi getaran.
11. Strategi duplicate alarm.
12. Strategi stop dan cleanup.
13. File yang dibuat.
14. File yang diubah.
15. Hasil unit test.
16. Hasil instrumentation test jika ada.
17. Hasil build.
18. Hasil pengujian manual.
19. Command ADB yang digunakan jika ada.
20. Masalah yang ditemukan dan cara memperbaikinya.
21. Hal yang sengaja belum dibuat karena termasuk Tahap 5.

Berhenti setelah alarm dapat berbunyi, bergetar, tampil penuh, dan dihentikan melalui emergency stop pengembangan.

Jangan melanjutkan ke CameraX, MediaPipe, pose estimation, atau penghitung sit-up.
