# Prompt Tahap 5 — Integrasi CameraX pada Layar Alarm

Saya sedang melanjutkan aplikasi Android native **Interactive Alarm Pose** menggunakan Kotlin, Jetpack Compose, dan desain monokrom editorial.

Konsep aplikasi adalah alarm yang nantinya hanya dapat dihentikan setelah pengguna menyelesaikan sejumlah gerakan sit-up.

Pada tahap ini, fokus hanya pada **integrasi CameraX yang stabil di halaman alarm berbunyi**.

Jangan mengimplementasikan MediaPipe, pose estimation, landmark tubuh, atau penghitung sit-up pada tahap ini.

---

## Kondisi Project Sebelum Tahap Ini

Project seharusnya sudah memiliki:

- Home Screen dan Add/Edit Alarm Screen.
- Room Database dan CRUD alarm.
- AlarmManager dan exact alarm.
- AlarmReceiver dan reschedule receiver.
- Foreground Service untuk ringtone dan getaran.
- Ongoing notification kategori alarm.
- Full-screen intent.
- AlarmRingingActivity yang tampil di atas lock screen.
- Emergency stop sementara untuk development.
- Project dapat dibuild tanpa error.

Audit implementasi Tahap 4 sebelum melakukan perubahan.

Jangan membuat activity alarm, service alarm, atau mesin audio kedua apabila implementasi lama masih berfungsi.

---

# 1. Ruang Lingkup Tahap 5

Tahap ini mencakup:

1. Permission kamera.
2. Dependency CameraX.
3. Preview kamera pada AlarmRingingActivity.
4. Lifecycle kamera.
5. Kamera depan dan belakang.
6. Pergantian kamera.
7. Rotasi dan scaling preview.
8. Status loading, aktif, unavailable, dan error.
9. Retry kamera.
10. Cleanup kamera.
11. Persiapan interface frame analyzer untuk tahap berikutnya.
12. Pengujian kamera ketika alarm berbunyi.

Tahap ini belum mencakup:

- MediaPipe.
- Pose Landmarker.
- Deteksi tubuh.
- Overlay landmark.
- Penghitungan sudut.
- State machine sit-up.
- Counter sit-up.
- Penghentian alarm dengan gerakan.
- Perekaman video.
- Pengambilan foto.
- Penyimpanan frame.
- Upload gambar.
- Dataset atau training model.

Berhenti setelah preview CameraX berjalan stabil.

---

# 2. Tujuan Tahap 5

Setelah tahap ini selesai, aplikasi harus dapat:

- Meminta permission kamera dari UI yang sedang terlihat.
- Menampilkan preview kamera pada layar alarm.
- Menggunakan kamera belakang sebagai default.
- Berpindah ke kamera depan.
- Melakukan fallback jika salah satu kamera tidak tersedia.
- Menampilkan pesan jika perangkat tidak memiliki kamera.
- Menampilkan error tanpa crash.
- Menghentikan kamera ketika activity selesai.
- Memulai kembali kamera ketika activity kembali aktif.
- Tetap memutar ringtone dan getaran melalui AlarmRingingService.
- Tidak membuat audio alarm bergantung pada lifecycle kamera.
- Tidak membuka kamera dari service atau receiver.
- Tidak menyimpan atau mengirim frame kamera.
- Menyediakan interface analyzer untuk Tahap 6.

---

# 3. Arsitektur yang Wajib Dipertahankan

Gunakan pembagian tanggung jawab berikut:

```text
AlarmRingingService
├── Ringtone
├── Audio focus
├── Getaran
└── Notification

AlarmRingingActivity
├── Permission kamera
├── CameraX lifecycle
├── Camera preview
└── UI kamera
```

Kamera harus dimiliki oleh AlarmRingingActivity atau controller lifecycle-aware yang terikat pada activity.

Jangan membuka kamera dari:

- AlarmReceiver.
- AlarmRescheduleReceiver.
- AlarmManager.
- AlarmRingingService.
- Boot receiver.
- ViewModel tanpa lifecycle owner.

Foreground Service Tahap 4 tetap menggunakan type:

```text
mediaPlayback
```

Jangan menambahkan foreground service type camera pada tahap ini.

---

# 4. Analisis Awal Wajib

Sebelum mengubah kode:

1. Periksa minSdk, targetSdk, dan compileSdk.
2. Periksa versi Kotlin dan Compose.
3. Periksa version catalog atau file Gradle.
4. Periksa AndroidManifest.xml.
5. Periksa AlarmRingingActivity.
6. Periksa AlarmRingingScreen.
7. Periksa AlarmRingingViewModel.
8. Periksa lifecycle activity.
9. Periksa theme dark alarm.
10. Periksa emergency stop.
11. Periksa dependency CameraX yang mungkin sudah ada.
12. Periksa implementasi kamera lama jika ada.
13. Periksa apakah project sudah memakai PreviewView.
14. Periksa apakah terdapat dependency kamera yang duplikat.
15. Jangan menghapus kode yang masih berfungsi.
16. Berikan ringkasan analisis dan rencana perubahan file sebelum implementasi.

---

# 5. Dependency CameraX

Gunakan versi stabil CameraX yang kompatibel dengan project.

Tambahkan minimal:

```text
androidx.camera:camera-core
androidx.camera:camera-camera2
androidx.camera:camera-lifecycle
androidx.camera:camera-view
```

Jika project menggunakan version catalog, masukkan dependency melalui catalog.

Jangan menambahkan pada tahap ini:

- Camera2 manual.
- Library kamera pihak ketiga.
- Video capture.
- Image capture.
- MediaPipe.
- OpenCV.
- ML Kit.

## Pendekatan Preview

Gunakan `PreviewView` di dalam `AndroidView`.

Contoh struktur:

```text
Jetpack Compose
    ↓
AndroidView
    ↓
PreviewView
    ↓
CameraX Preview
```

Gunakan pendekatan Compose-native hanya apabila project sudah menggunakannya dan dependency yang dipakai stabil.

Jangan mencampur PreviewView dan Compose viewfinder dalam screen yang sama.

---

# 6. Manifest dan Permission

Tambahkan:

```xml
<uses-permission android:name="android.permission.CAMERA" />
```

Tambahkan feature:

```xml
<uses-feature
    android:name="android.hardware.camera.any"
    android:required="false" />
```

Jangan menambahkan:

```text
FOREGROUND_SERVICE_CAMERA
RECORD_AUDIO
READ_MEDIA_IMAGES
READ_EXTERNAL_STORAGE
WRITE_EXTERNAL_STORAGE
```

Permission tersebut belum diperlukan.

---

# 7. Alur Permission Kamera

Gunakan Activity Result API melalui Compose:

```kotlin
rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
)
```

Alur:

1. AlarmRingingActivity terbuka.
2. Periksa permission kamera.
3. Jika sudah diberikan, mulai kamera.
4. Jika belum diberikan, tampilkan penjelasan.
5. Pengguna menekan tombol `IZINKAN KAMERA`.
6. Tampilkan dialog permission sistem.
7. Jika diberikan, mulai kamera.
8. Jika ditolak, tampilkan pesan.
9. Jika ditolak permanen, tampilkan tombol menuju App Settings.
10. Alarm tetap berbunyi selama permission belum tersedia.
11. Emergency stop development tetap dapat digunakan.

Jangan:

- Meminta permission dari service.
- Meminta permission dari receiver.
- Meminta permission berulang kali otomatis.
- Mematikan alarm hanya karena permission kamera ditolak.

---

# 8. Persiapan Permission Sebelum Alarm

Tambahkan section pada Home atau Settings:

```text
AKSES KAMERA

Kamera diperlukan untuk mendeteksi gerakan
sit-up saat alarm berbunyi.

[ IZINKAN KAMERA ]
```

Jika sudah diberikan:

```text
AKSES KAMERA
AKTIF
```

Ketentuan:

- Pertahankan desain monokrom.
- Gunakan border tipis.
- Gunakan radius kecil.
- Jangan membuka settings otomatis.
- Periksa ulang status saat aplikasi kembali ke foreground.

Tujuannya agar pengguna memberi izin sebelum alarm pertama berbunyi.

---

# 9. Komponen yang Dibuat

Buat atau rapikan:

```text
CameraLens
CameraPermissionState
CameraUiState
AlarmCameraController
CameraPreview
CameraPermissionSection
CameraErrorContent
CameraFrameAnalyzer
NoOpCameraFrameAnalyzer
```

Nama boleh disesuaikan.

## CameraLens

```kotlin
enum class CameraLens {
    FRONT,
    BACK
}
```

## CameraPermissionState

Minimal:

```text
Granted
NotRequested
Denied
PermanentlyDenied
```

## CameraUiState

Minimal:

```text
PermissionRequired
Starting
Active
Unavailable
Error
Stopped
```

## AlarmCameraController

Bertanggung jawab untuk:

- Mendapatkan ProcessCameraProvider.
- Memeriksa kamera yang tersedia.
- Membuat Preview use case.
- Menetapkan surface provider.
- Memilih lens.
- Bind ke lifecycle.
- Mengganti lens.
- Unbind ketika diperlukan.
- Menangani error.
- Menyediakan state kamera.
- Membersihkan resource.

Controller tidak boleh:

- Memutar alarm.
- Menyimpan frame.
- Mengambil foto.
- Menjalankan MediaPipe.
- Memegang Activity secara permanen.
- Menjalankan kamera dari background.

---

# 10. Lifecycle CameraX

Bind CameraX ke lifecycle AlarmRingingActivity menggunakan:

```text
ProcessCameraProvider.bindToLifecycle()
```

Ketentuan:

- Gunakan activity sebagai LifecycleOwner.
- Jangan membuat lifecycle owner palsu.
- Jangan mengambil provider setiap recomposition.
- Jangan bind kamera setiap recomposition.
- Gunakan DisposableEffect atau effect lifecycle-aware.
- Lakukan cleanup saat composable atau activity selesai.
- Saat mengganti kamera, lakukan bind ulang dengan aman.
- Jangan membuat lebih dari satu camera session aktif.

Ketika pengguna menekan Home:

- Alarm service tetap berjalan.
- Audio dan getaran tetap berjalan.
- Kamera menjadi inactive mengikuti lifecycle activity.
- Kamera tidak boleh digunakan diam-diam di background.

Ketika pengguna kembali melalui notification:

- Preview aktif kembali.
- Audio tidak dimulai ulang.
- Service kedua tidak dibuat.

---

# 11. PreviewView

Konfigurasi yang disarankan:

```text
Scale type: FIT_CENTER
Background: hitam
```

Aplikasi sit-up membutuhkan seluruh tubuh terlihat, sehingga hindari crop berlebihan.

Preview harus:

- Menggunakan `fillMaxWidth()`.
- Menggunakan aspect ratio yang konsisten.
- Responsif pada layar kecil.
- Tidak menggunakan ukuran pixel hardcoded.
- Tidak memiliki rounded corner besar.
- Memiliki border tipis.
- Tidak menutupi waktu alarm dan tombol emergency.

Rasio awal yang dapat diuji:

```text
3:4
```

Sesuaikan jika hasil kamera perangkat menunjukkan rasio lain lebih tepat.

---

# 12. Kamera Default dan Fallback

Gunakan kebijakan:

```text
Default: BACK
Fallback: FRONT
```

Alasannya adalah pengguna dapat meletakkan HP menghadap tubuh dan kamera belakang umumnya cocok untuk mengambil seluruh tubuh.

Alur:

1. Cek kamera belakang.
2. Jika tersedia, gunakan belakang.
3. Jika tidak tersedia, cek kamera depan.
4. Jika tersedia, gunakan depan.
5. Jika keduanya tidak tersedia, tampilkan `Unavailable`.

Jangan menganggap seluruh perangkat memiliki dua kamera.

---

# 13. Tombol Ganti Kamera

Tambahkan tombol:

```text
GANTI KAMERA
```

atau ikon switch camera.

Ketentuan:

- Hanya tampil jika kamera depan dan belakang tersedia.
- Disable ketika state `Starting`.
- Jangan menerima klik berulang sangat cepat.
- Setelah ditekan:
  - ubah selected lens;
  - bind ulang kamera;
  - update state.
- Jika gagal:
  - tampilkan error;
  - kembali ke lens sebelumnya bila memungkinkan.
- Ikon harus memiliki contentDescription.

Switch kamera tidak boleh:

- Mengulang ringtone.
- Membuat service baru.
- Membuat activity baru.
- Membuat dua preview aktif.

---

# 14. Mirroring dan Rotasi

Preview kamera depan boleh mirrored agar natural bagi pengguna.

Namun simpan informasi lens yang aktif agar Tahap 6 dapat melakukan transformasi landmark dengan benar.

Pada tahap ini:

- Jangan menggambar overlay landmark.
- Jangan membalik raw frame secara manual.
- Jangan mengubah buffer analysis tanpa kebutuhan.

Pastikan:

- Preview tidak terbalik.
- Portrait tampil benar.
- Rotasi perangkat tidak menyebabkan crash.
- Activity recreation tidak membuat camera session duplikat.

Jangan mengunci orientasi hanya untuk menyembunyikan bug.

Versi awal boleh portrait-first jika keputusan tersebut didokumentasikan.

---

# 15. Persiapan ImageAnalysis

Tahap ini belum menjalankan model AI.

Buat contract:

```kotlin
interface CameraFrameAnalyzer {
    fun analyze(imageProxy: ImageProxy)
    fun close()
}
```

Buat implementation sementara:

```text
NoOpCameraFrameAnalyzer
```

NoOp analyzer wajib langsung:

```kotlin
imageProxy.close()
```

Jika ImageAnalysis diaktifkan, gunakan:

```text
STRATEGY_KEEP_ONLY_LATEST
```

Ketentuan:

- Jangan menyimpan frame.
- Jangan mengubah frame menjadi Bitmap pada setiap frame.
- Jangan log setiap frame.
- Jangan menumpuk ImageProxy.
- Setiap ImageProxy wajib ditutup.
- Jangan menjalankan pekerjaan berat di main thread.

Pilihan paling aman:

- Preview diaktifkan.
- Interface analyzer disiapkan.
- ImageAnalysis baru benar-benar diaktifkan pada Tahap 6.

---

# 16. UI Alarm dengan Preview Kamera

Ganti placeholder Tahap 4 dengan preview nyata.

Contoh layout:

```text
ALARM

06:00
ALARM PAGI

0 / 15
SIT-UP

────────────────────

KAMERA

[ LIVE CAMERA PREVIEW ]

STATUS
KAMERA SIAP

[ GANTI KAMERA ]

Deteksi gerakan akan ditambahkan
pada tahap berikutnya.

[ HENTIKAN ALARM UJI ]
```

Ketentuan:

- Background tetap hitam.
- Teks utama putih.
- Waktu tetap elemen paling besar.
- Preview memiliki border tipis.
- Counter tetap `0 / target`.
- Jangan membuat counter palsu.
- Jangan menambahkan skeleton.
- Jangan menambahkan indikator AI.
- Emergency stop development tetap tersedia.

---

# 17. Tampilan State Kamera

## Permission Belum Ada

```text
AKSES KAMERA DIPERLUKAN

Kamera digunakan untuk mendeteksi gerakan
sit-up. Frame diproses langsung di perangkat.

[ IZINKAN KAMERA ]
```

## Permission Ditolak

```text
AKSES KAMERA DITOLAK

Alarm tetap berbunyi. Berikan izin kamera
untuk melanjutkan tantangan gerakan.

[ COBA LAGI ]
```

## Permission Diblokir

```text
AKSES KAMERA DIBLOKIR

Aktifkan izin kamera melalui pengaturan
aplikasi Android.

[ BUKA PENGATURAN ]
```

## Kamera Tidak Tersedia

```text
KAMERA TIDAK TERSEDIA

Tidak ditemukan kamera yang didukung
pada perangkat ini.
```

## Kamera Error

```text
KAMERA GAGAL DIMULAI

Periksa apakah kamera sedang digunakan
aplikasi lain.

[ COBA LAGI ]
```

Gunakan desain monokrom dan jangan menggunakan card berwarna-warni.

---

# 18. Retry Kamera

Sediakan retry manual.

Saat pengguna menekan `COBA LAGI`:

1. Reset error state.
2. Periksa permission.
3. Periksa camera availability.
4. Ambil provider jika diperlukan.
5. Bind ulang.
6. Jangan membuat provider duplikat.
7. Jangan membuat loop retry.

Boleh melakukan satu retry otomatis untuk error sementara.

Jangan retry tanpa batas.

---

# 19. Privacy

Pastikan implementasi tahap ini benar-benar:

- Tidak mengambil foto.
- Tidak merekam video.
- Tidak menyimpan frame.
- Tidak mengirim frame ke server.
- Tidak menulis data kamera ke storage.
- Tidak membuat screenshot otomatis.
- Tidak mencetak raw image ke log.

Tampilkan penjelasan:

```text
Frame kamera diproses langsung di perangkat
dan tidak disimpan atau dikirim.
```

Jangan membuat klaim tersebut jika implementasi tidak sesuai.

---

# 20. Hubungan Kamera dengan Alarm Service

Aturan wajib:

- Audio tetap berbunyi jika kamera gagal.
- Getaran tetap berjalan jika kamera gagal.
- Permission dialog tidak membuat service baru.
- Switch kamera tidak mengulang audio.
- Activity recreation tidak membuat player kedua.
- Stop service menutup activity.
- Activity selesai melepaskan kamera.
- Menutup activity tidak otomatis menghentikan service.
- Kamera hanya memiliki satu session aktif.
- Notification membuka activity yang sama.

---

# 21. Camera Availability dan Error

Tangani:

- Kamera belakang tidak tersedia.
- Kamera depan tidak tersedia.
- Kedua kamera tidak tersedia.
- Kamera sedang digunakan aplikasi lain.
- Camera provider gagal.
- Bind gagal.
- Activity destroyed saat provider sedang dimuat.
- Permission dicabut saat aplikasi berjalan.
- Kebijakan perangkat menonaktifkan kamera.
- Emulator tidak memiliki camera source.
- Switch camera dilakukan saat proses bind.
- Preview surface belum siap.

Tidak boleh ada crash.

---

# 22. State Management

ViewModel boleh menyimpan:

- Lens terpilih.
- Permission state.
- Camera UI state.
- Pesan error.
- Apakah switch camera tersedia.
- Apakah retry sedang berjalan.

ViewModel tidak boleh menyimpan:

- PreviewView.
- Activity.
- Surface provider.
- Raw image.
- Bitmap.
- MediaPlayer.
- Camera object yang lifecycle-nya sulit dikendalikan.

Gunakan controller lifecycle-aware untuk resource CameraX.

---

# 23. Logging

Gunakan tag konsisten.

Log minimal:

```text
Camera permission granted
Camera permission denied
Camera provider requested
Camera provider ready
Camera binding started
Camera bound
Camera lens switched
Camera unbound
Camera unavailable
Camera binding failed
Camera retry requested
Camera controller closed
```

Jangan log setiap frame.

Jangan log data gambar.

---

# 24. Unit Test

Buat unit test untuk pure logic:

1. Kamera belakang menjadi default.
2. Fallback belakang ke depan.
3. Fallback depan ke belakang.
4. Tidak ada kamera tersedia.
5. Mapping string setting ke CameraLens.
6. Permission state mapping.
7. State transition dari Starting ke Active.
8. State transition dari Starting ke Error.
9. Retry dari Error.
10. Switch ditolak jika hanya satu kamera tersedia.
11. Error message mapping.
12. Cleanup state menjadi Stopped.

Gunakan fake camera availability provider.

---

# 25. Instrumentation Test

Jika environment memungkinkan, buat test:

1. Permission content tampil ketika izin belum ada.
2. Tombol izin memanggil launcher.
3. Preview container tampil ketika permission ada.
4. State Starting tampil.
5. State Active tampil melalui fake controller.
6. Error content tampil.
7. Tombol retry bekerja.
8. Tombol switch hanya tampil jika dua kamera tersedia.
9. Activity stop membersihkan controller.
10. Emergency stop tetap berfungsi.
11. Camera screen tidak membuat service baru.

Hindari test yang selalu membuka kamera fisik jika membuat test flaky.

---

# 26. Pengujian Manual

Uji pada emulator dan perangkat fisik jika tersedia.

## Permission

1. Permission belum pernah diminta.
2. Permission diberikan.
3. Permission ditolak.
4. Permission ditolak permanen.
5. Permission dicabut dari settings.
6. Kembali dari settings.

## Kamera

7. Kamera belakang.
8. Kamera depan.
9. Switch kamera.
10. Hanya satu kamera tersedia.
11. Tidak ada kamera.
12. Kamera sedang digunakan aplikasi lain.
13. Retry.
14. Activity recreation.
15. Rotasi perangkat.
16. Layar mati dan menyala.
17. Lock screen.
18. Tombol Home.
19. Kembali melalui notification.
20. Notification ditekan beberapa kali.

## Alarm

21. Audio tetap berjalan saat permission dialog tampil.
22. Audio tetap berjalan saat kamera error.
23. Audio tidak restart ketika switch kamera.
24. Getaran tetap berjalan.
25. Emergency stop menghentikan service.
26. Kamera dilepas setelah alarm berhenti.
27. Tidak ada camera indicator setelah activity selesai.
28. Alarm kedua tidak membuat dua camera session.
29. Menghapus activity dari recent tidak membuat resource bocor.
30. Membuka notification berkali-kali tidak membuat duplicate preview.

## Visual

31. Layar 360dp.
32. Layar 393–412dp.
33. Layar besar.
34. Font scale besar.
35. Gesture navigation.
36. Three-button navigation.
37. Preview tidak crop berlebihan.
38. Tombol tidak tertutup system bar.
39. Seluruh tubuh dapat masuk frame pada jarak yang sesuai.
40. Layout tetap monokrom dan konsisten.

---

# 27. Struktur Package yang Disarankan

```text
camera/
├── controller/
│   ├── AlarmCameraController.kt
│   └── AndroidAlarmCameraController.kt
├── analyzer/
│   ├── CameraFrameAnalyzer.kt
│   └── NoOpCameraFrameAnalyzer.kt
├── model/
│   ├── CameraLens.kt
│   ├── CameraUiState.kt
│   └── CameraPermissionState.kt
├── permission/
│   └── CameraPermissionManager.kt
└── ui/
    ├── CameraPreview.kt
    ├── CameraPermissionSection.kt
    └── CameraErrorContent.kt
```

Sesuaikan dengan project.

Jangan memindahkan semua file hanya demi mengikuti struktur jika berisiko merusak project.

---

# 28. Ketentuan Implementasi

- Gunakan CameraX.
- Gunakan lifecycle binding.
- Gunakan PreviewView.
- Gunakan satu ProcessCameraProvider per process.
- Gunakan explicit UI state.
- Tutup setiap ImageProxy.
- Release executor.
- Unbind camera saat selesai.
- Jangan meminta permission dari service.
- Jangan menjalankan kamera di background.
- Jangan menambahkan foreground service type camera.
- Jangan merekam video.
- Jangan mengambil foto.
- Jangan menyimpan frame.
- Jangan mengirim frame.
- Jangan menggunakan MediaPipe.
- Jangan menggunakan OpenCV.
- Jangan menggunakan ML Kit.
- Jangan menghitung sit-up.
- Jangan membuat overlay landmark.
- Jangan mengubah audio service tanpa kebutuhan.
- Jangan menghapus emergency stop development.
- Jangan melanjutkan ke Tahap 6.

---

# 29. Urutan Pengerjaan

1. Audit Tahap 4.
2. Tambahkan dependency CameraX.
3. Tambahkan permission manifest.
4. Buat model state kamera.
5. Buat permission UI.
6. Buat AlarmCameraController.
7. Buat CameraPreview dengan PreviewView.
8. Bind kamera belakang.
9. Uji lifecycle.
10. Tambahkan fallback kamera depan.
11. Tambahkan switch kamera.
12. Tambahkan error dan retry.
13. Tambahkan permission section pada Home atau Settings.
14. Siapkan CameraFrameAnalyzer.
15. Integrasikan preview ke AlarmRingingScreen.
16. Uji hubungan kamera dan service.
17. Jalankan unit test.
18. Jalankan instrumentation test jika ada.
19. Jalankan build debug.
20. Lakukan pengujian manual.
21. Perbaiki error dan warning penting.

Build secara bertahap.

---

# 30. Kriteria Selesai

Tahap 5 selesai apabila:

- Permission kamera ditangani.
- Permission tidak diminta dari receiver atau service.
- CameraX berhasil diintegrasikan.
- Preview muncul di AlarmRingingActivity.
- Kamera belakang menjadi default.
- Fallback kamera depan bekerja.
- Switch kamera bekerja.
- Perangkat dengan satu kamera ditangani.
- Perangkat tanpa kamera ditangani.
- Error kamera tidak menyebabkan crash.
- Retry bekerja.
- Kamera mengikuti lifecycle activity.
- Kamera berhenti setelah activity selesai.
- Kamera tidak berjalan diam-diam di background.
- Audio tetap berjalan ketika kamera gagal.
- Switch kamera tidak membuat audio ganda.
- Emergency stop tetap bekerja.
- Tidak ada frame disimpan atau dikirim.
- Analyzer contract siap untuk Tahap 6.
- Belum ada MediaPipe.
- Belum ada landmark.
- Belum ada penghitung sit-up.
- Unit test relevan lulus.
- Project berhasil dibuild tanpa error.

---

# 31. Laporan Akhir

Setelah selesai, berikan laporan:

1. Hasil audit Tahap 4.
2. Versi CameraX.
3. Dependency yang ditambahkan.
4. Permission manifest.
5. Pendekatan preview yang digunakan.
6. Strategi lifecycle.
7. Strategi permission.
8. Strategi kamera default dan fallback.
9. Strategi switch kamera.
10. Strategi error dan retry.
11. Strategi privacy.
12. File yang dibuat.
13. File yang diubah.
14. Hasil unit test.
15. Hasil instrumentation test.
16. Hasil build.
17. Hasil pengujian manual.
18. Command ADB jika digunakan.
19. Masalah dan perbaikannya.
20. Hal yang belum dibuat karena termasuk Tahap 6.

Berhenti setelah preview CameraX berjalan stabil pada layar alarm.

Jangan melanjutkan ke MediaPipe, pose estimation, landmark tubuh, atau penghitung sit-up.
