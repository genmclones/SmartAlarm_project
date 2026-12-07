# Prompt Tahap 6 — MediaPipe Pose Landmarker dan Visualisasi Landmark Real-Time

Saya sedang melanjutkan pengembangan aplikasi Android native bernama **Interactive Alarm Pose** menggunakan Kotlin, Jetpack Compose, CameraX, dan desain monokrom editorial.

Konsep akhir aplikasi adalah alarm yang hanya dapat dihentikan setelah pengguna menyelesaikan sejumlah gerakan sit-up.

Pada tahap ini, fokus hanya pada:

- Integrasi MediaPipe Pose Landmarker.
- Analisis frame CameraX secara real-time.
- Deteksi satu tubuh.
- Visualisasi 33 landmark tubuh.
- Status tubuh terdeteksi atau tidak.
- Pengukuran latensi dan performa.
- Validasi bahwa landmark penting terlihat.

Jangan mengimplementasikan penghitungan sit-up, sudut gerakan, finite state machine, atau penghentian alarm berdasarkan gerakan pada tahap ini.

---

# Kondisi Project Sebelum Tahap Ini

Project seharusnya sudah memiliki:

- Home Screen dan Add/Edit Alarm Screen.
- Room Database dan CRUD alarm.
- AlarmManager dan exact alarm.
- BroadcastReceiver dan reschedule receiver.
- Foreground Service untuk ringtone dan getaran.
- Ongoing notification kategori alarm.
- Full-screen intent.
- AlarmRingingActivity di atas lock screen.
- CameraX preview pada AlarmRingingActivity.
- Permission kamera.
- Kamera belakang dan depan.
- Lifecycle CameraX.
- Switch kamera.
- Error dan retry kamera.
- Emergency stop sementara untuk development.
- Interface CameraFrameAnalyzer.
- Project dapat dibuild tanpa error.

Audit implementasi Tahap 5 sebelum melakukan perubahan.

Jangan membuat camera controller, preview, alarm service, atau activity alarm kedua jika implementasi yang ada masih dapat digunakan.

---

# 1. Ruang Lingkup Tahap 6

Tahap ini mencakup:

1. Dependency MediaPipe Tasks Vision.
2. Model Pose Landmarker lokal.
3. Pose Landmarker mode live stream.
4. ImageAnalysis CameraX.
5. Konversi frame kamera menjadi input MediaPipe.
6. Rotasi frame.
7. Penanganan kamera depan dan belakang.
8. Result listener asynchronous.
9. Error listener.
10. Deteksi maksimal satu pose.
11. 33 normalized landmarks.
12. World landmarks bila tersedia.
13. Visibility dan presence landmark.
14. Overlay skeleton pada preview.
15. Transformasi koordinat overlay.
16. Status tubuh terdeteksi.
17. Status tubuh belum lengkap.
18. Pengukuran inference latency.
19. Pengukuran approximate analysis FPS.
20. Throttling dan backpressure.
21. Cleanup Pose Landmarker.
22. Unit test untuk pure logic.
23. Pengujian pada beberapa kondisi kamera.

Tahap ini belum mencakup:

- Perhitungan sudut tubuh.
- Deteksi posisi atas atau bawah.
- State machine sit-up.
- Penghitungan repetisi.
- Validasi kecepatan sit-up.
- Penghentian alarm otomatis.
- Dataset training.
- Klasifikasi ML tambahan.
- Penyimpanan video.
- Penyimpanan gambar.
- Upload frame.
- Riwayat hasil latihan.

Berhenti setelah pose dan landmark tampil stabil.

---

# 2. Tujuan Tahap 6

Setelah tahap ini selesai, aplikasi harus dapat:

- Mengaktifkan Pose Landmarker saat CameraX aktif.
- Mendeteksi maksimal satu orang.
- Menampilkan landmark tubuh di atas preview.
- Menampilkan koneksi skeleton.
- Menangani kamera depan dan belakang.
- Menangani rotasi frame.
- Menampilkan pesan jika tubuh tidak ditemukan.
- Menampilkan pesan jika tubuh hanya terlihat sebagian.
- Mengidentifikasi landmark penting untuk sit-up.
- Menampilkan latency inferensi pada debug build.
- Menampilkan FPS analisis pada debug build.
- Tidak membuat preview tersendat berlebihan.
- Tidak menumpuk frame kamera.
- Menutup setiap ImageProxy.
- Membersihkan Pose Landmarker saat activity selesai.
- Tetap membiarkan alarm berbunyi melalui service.
- Tidak menghitung sit-up pada tahap ini.

---

# 3. Analisis Awal Wajib

Sebelum mengubah kode:

1. Periksa versi Kotlin, Gradle, Compose, dan CameraX.
2. Periksa version catalog.
3. Periksa minSdk, targetSdk, dan compileSdk.
4. Periksa struktur CameraFrameAnalyzer.
5. Periksa AlarmCameraController.
6. Periksa ImageAnalysis yang sudah ada.
7. Periksa format output ImageAnalysis.
8. Periksa executor kamera.
9. Periksa CameraLens.
10. Periksa rotasi preview.
11. Periksa scaling PreviewView.
12. Periksa mirroring kamera depan.
13. Periksa AlarmRingingScreen.
14. Periksa lifecycle cleanup kamera.
15. Periksa apakah MediaPipe dependency sudah ada.
16. Periksa apakah model `.task` sudah tersedia.
17. Periksa kemungkinan kode pose lama.
18. Jangan menggandakan analyzer atau model.
19. Berikan ringkasan analisis.
20. Berikan rencana file yang akan dibuat atau diubah.

---

# 4. Dependency MediaPipe

Gunakan artifact:

```text
com.google.mediapipe:tasks-vision
```

Gunakan versi stabil yang kompatibel dengan project saat implementasi.

Jika project memakai version catalog:

- Tambahkan version dan library alias pada catalog.
- Jangan hardcode versi di banyak file.

Jangan menggunakan pada tahap ini:

- Legacy MediaPipe Solution API.
- ML Kit Pose Detection.
- OpenCV.
- TensorFlow Lite manual.
- YOLO Pose.
- Library pose pihak ketiga.
- Dua engine pose sekaligus.

Gunakan hanya satu engine:

```text
MediaPipe Tasks Pose Landmarker
```

---

# 5. Model Pose Landmarker

Pose Landmarker membutuhkan model bundle `.task`.

Simpan model di:

```text
app/src/main/assets/
```

Nama model awal yang direkomendasikan:

```text
pose_landmarker_lite.task
```

Gunakan model Lite untuk integrasi awal real-time dan kompatibilitas perangkat.

Ketentuan:

- Model harus tersedia secara lokal.
- Jangan mengunduh model setiap aplikasi dijalankan.
- Jangan mengambil model dari URL runtime.
- Jangan menyimpan model di external storage.
- Jangan mengubah nama model di banyak lokasi.
- Simpan nama model dalam satu constant.
- Validasi bahwa asset tersedia.
- Jika model tidak ditemukan, tampilkan error yang jelas.
- Jangan membuat aplikasi crash.

Siapkan desain agar model dapat diganti pada eksperimen berikutnya, tetapi jangan menambahkan beberapa model sekarang.

---

# 6. Konfigurasi Pose Landmarker

Gunakan:

```text
RunningMode.LIVE_STREAM
```

Konfigurasi awal:

```text
numPoses                    = 1
minPoseDetectionConfidence  = 0.5
minPosePresenceConfidence   = 0.5
minTrackingConfidence       = 0.5
outputSegmentationMasks     = false
```

Ketentuan:

- Gunakan result listener.
- Gunakan error listener.
- Jangan menggunakan mode IMAGE untuk kamera.
- Jangan memanggil detect blocking pada main thread.
- Jangan mengaktifkan segmentation mask.
- Jangan mendeteksi lebih dari satu orang.
- Gunakan CPU delegate terlebih dahulu untuk kompatibilitas.
- Jangan menambahkan GPU delegate sebelum CPU stabil.
- Jangan mengubah threshold berdasarkan setiap frame.

Threshold dapat dijadikan constant atau debug configuration.

---

# 7. Komponen yang Harus Dibuat atau Dirapikan

Buat atau rapikan:

```text
PoseLandmarkerEngine
MediaPipePoseLandmarkerEngine
PoseFrameAnalyzer
PoseDetectionResult
PoseLandmarkData
PoseWorldLandmarkData
PoseDetectionState
PosePerformanceMetrics
PoseOverlay
PoseCoordinateTransformer
PoseLandmarkValidator
```

Nama boleh disesuaikan.

## PoseLandmarkerEngine

Buat interface agar implementasi dapat diuji:

```kotlin
interface PoseLandmarkerEngine {
    fun detectAsync(frame: PoseInputFrame)
    fun close()
}
```

Engine bertanggung jawab untuk:

- Membuat PoseLandmarker.
- Mengirim frame.
- Menerima callback.
- Mengubah hasil MediaPipe menjadi model aplikasi.
- Menangani error.
- Cleanup.

Engine tidak boleh:

- Memutar alarm.
- Memegang Activity secara permanen.
- Menggambar UI.
- Menghitung sit-up.
- Menyimpan frame.

## PoseFrameAnalyzer

Mengimplementasikan CameraFrameAnalyzer atau ImageAnalysis.Analyzer.

Bertanggung jawab untuk:

- Menerima ImageProxy.
- Membaca rotationDegrees.
- Menyiapkan input untuk MediaPipe.
- Membuat timestamp monotonik.
- Mengirim frame ke engine.
- Menutup ImageProxy dengan aman.
- Menghindari frame overlap.

## PoseOverlay

Bertanggung jawab untuk:

- Menggambar titik landmark.
- Menggambar koneksi skeleton.
- Menyesuaikan koordinat dengan preview.
- Menangani kamera depan.
- Tidak melakukan inference.

---

# 8. ImageAnalysis CameraX

Aktifkan ImageAnalysis dan bind bersamaan dengan Preview:

```text
Preview
ImageAnalysis
```

Gunakan:

```text
ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
```

Alasan:

- Pose inference lebih lambat dari frame kamera.
- Frame lama tidak perlu diproses.
- Preview tidak boleh ikut terblokir.

Gunakan hanya satu analyzer aktif.

Ketentuan:

- Jangan menggunakan STRATEGY_BLOCK_PRODUCER.
- Jangan membuat queue frame besar.
- Jangan bind ImageAnalysis berulang pada recomposition.
- Gunakan executor background tunggal.
- Clear analyzer saat selesai.
- Unbind saat lifecycle selesai.
- Tutup setiap ImageProxy.
- Jangan memanggil Media.Image.close() secara langsung.
- Gunakan ImageProxy.close().

---

# 9. Format Frame

Pilih satu pipeline yang stabil.

## Rekomendasi Awal

Gunakan output:

```text
RGBA_8888
```

jika mempermudah konversi ke Bitmap dan MPImage secara konsisten.

Alternatif:

```text
YUV_420_888
```

boleh digunakan apabila implementasi converter sudah benar dan efisien.

Ketentuan:

- Jangan membuat dua jalur konversi aktif.
- Jangan mengalokasikan Bitmap besar tanpa kontrol pada setiap frame jika dapat menggunakan ulang buffer.
- Jangan menyimpan bitmap.
- Jangan mengirim bitmap ke UI.
- Jangan mengonversi di main thread.
- Dokumentasikan pilihan format dan alasannya.

Prioritaskan correctness terlebih dahulu, lalu optimasi setelah stabil.

---

# 10. Rotasi Frame

Gunakan:

```kotlin
imageProxy.imageInfo.rotationDegrees
```

MediaPipe harus menerima gambar dalam orientasi yang benar.

Ketentuan:

- 0, 90, 180, dan 270 derajat harus ditangani.
- Jangan menganggap kamera selalu portrait.
- Jangan mengandalkan rotasi PreviewView untuk analysis frame.
- Rotasi input MediaPipe dan transformasi overlay harus konsisten.
- Jangan melakukan rotasi ganda.
- Uji kamera depan dan belakang.
- Uji rotasi activity bila didukung.

Jika menggunakan Bitmap rotation:

- Gunakan Matrix.
- Hindari allocation berlebihan.
- Reuse resource jika aman.
- Jangan recycle bitmap yang masih digunakan proses async.

---

# 11. Timestamp Live Stream

Setiap frame harus memiliki timestamp yang:

- Dalam milidetik.
- Monotonik.
- Lebih besar dari frame sebelumnya.

Gunakan:

```kotlin
SystemClock.uptimeMillis()
```

atau sumber monotonic equivalent.

Jangan menggunakan `System.currentTimeMillis()` untuk timestamp live stream karena perubahan jam sistem dapat membuat nilai mundur.

Jika dua frame mendapat timestamp sama:

- Pastikan timestamp berikutnya tetap lebih besar.
- Jangan mengirim timestamp duplikat.

---

# 12. Pemrosesan Async dan Ownership Frame

Pose Landmarker live stream bersifat asynchronous.

Pastikan ownership frame jelas.

Gunakan salah satu pipeline aman.

## Pipeline A — Copy ke Bitmap

1. Terima ImageProxy.
2. Konversi atau salin data ke Bitmap.
3. Terapkan rotasi.
4. Buat MPImage dari Bitmap.
5. Tutup ImageProxy.
6. Panggil detectAsync dengan MPImage yang masih valid.
7. Release resource setelah ownership aman.

## Pipeline B — MPImage dari MediaImage

Gunakan hanya jika lifecycle underlying image dipahami dengan benar.

Jangan menutup ImageProxy sebelum MediaPipe selesai menggunakan underlying MediaImage.

Untuk menghindari masalah ownership pada tahap awal, gunakan pipeline Bitmap yang mengikuti contoh resmi atau implementasi yang sudah terbukti.

Ketentuan:

- Tidak boleh ada ImageProxy leak.
- Tidak boleh menggunakan bitmap yang sudah recycled.
- Tidak boleh memproses frame yang sama dua kali.
- Jangan membuat proses async tanpa batas.

---

# 13. In-Flight Frame Guard

Tambahkan mekanisme agar hanya satu frame inferensi aktif jika pipeline membutuhkannya.

Contoh:

```text
AtomicBoolean isProcessing
```

Alur:

1. Jika sedang memproses frame, tutup frame baru.
2. Jika tidak, tandai processing.
3. Proses frame.
4. Pada result atau error, kembalikan state.
5. Pastikan state kembali meskipun exception terjadi.

Jangan menggandakan fungsi backpressure CameraX tanpa alasan.

Gunakan guard hanya untuk mencegah resource overlap pada konversi dan inferensi async.

---

# 14. Result Listener

Pada callback hasil:

1. Hitung latency inferensi.
2. Ambil pose pertama.
3. Jika tidak ada pose, state menjadi NoPose.
4. Jika ada pose:
   - ambil normalized landmarks;
   - ambil world landmarks;
   - validasi jumlah landmark;
   - map ke model aplikasi;
   - state menjadi PoseDetected.
5. Kirim hasil ke StateFlow.
6. Update UI dari main-safe state.
7. Jangan mengakses Activity yang sudah destroyed.
8. Jangan menggambar langsung dari callback background.

Hasil normal memiliki 33 landmark per pose.

Jika jumlah landmark tidak sesuai:

- Tandai sebagai hasil invalid.
- Jangan crash.
- Jangan menggunakan index tanpa pemeriksaan.

---

# 15. Landmark yang Relevan

Walaupun belum menghitung sit-up, identifikasi landmark berikut:

```text
NOSE
LEFT_SHOULDER
RIGHT_SHOULDER
LEFT_HIP
RIGHT_HIP
LEFT_KNEE
RIGHT_KNEE
LEFT_ANKLE
RIGHT_ANKLE
```

Boleh juga memantau:

```text
LEFT_EAR
RIGHT_EAR
LEFT_ELBOW
RIGHT_ELBOW
```

Jangan menghitung sudut pada tahap ini.

Tujuan tahap ini hanya memeriksa bahwa landmark yang dibutuhkan tersedia dan terlihat.

---

# 16. Model Data Landmark

Jangan menyebarkan class MediaPipe langsung ke seluruh UI dan domain.

Buat model aplikasi:

```kotlin
data class PoseLandmarkData(
    val index: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val visibility: Float?,
    val presence: Float?
)
```

World landmark:

```kotlin
data class PoseWorldLandmarkData(
    val index: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val visibility: Float?,
    val presence: Float?
)
```

PoseDetectionResult dapat memiliki:

```text
normalizedLandmarks
worldLandmarks
timestamp
inferenceTimeMs
imageWidth
imageHeight
rotationDegrees
isFrontCamera
```

Jangan simpan Bitmap atau ImageProxy di result state.

---

# 17. Pose Detection State

Minimal:

```text
Initializing
Ready
NoPose
PartialPose
PoseDetected
Error
Stopped
```

Tambahkan reason atau message jika dibutuhkan.

Contoh:

```kotlin
sealed interface PoseDetectionState {
    data object Initializing : PoseDetectionState
    data object Ready : PoseDetectionState
    data object NoPose : PoseDetectionState
    data class PartialPose(val missingLandmarks: Set<Int>) : PoseDetectionState
    data class PoseDetected(val result: PoseDetectionResult) : PoseDetectionState
    data class Error(val message: String) : PoseDetectionState
    data object Stopped : PoseDetectionState
}
```

Jangan membuat state baru setiap milidetik jika datanya identik.

---

# 18. Validasi Landmark Penting

Buat PoseLandmarkValidator.

Gunakan threshold awal:

```text
visibility >= 0.5
presence >= 0.5
```

Landmark penting dianggap valid jika:

- Index tersedia.
- Nilai koordinat finite.
- Visibility memenuhi threshold jika tersedia.
- Presence memenuhi threshold jika tersedia.

Untuk status tubuh lengkap, minimal landmark berikut harus valid:

```text
Shoulder
Hip
Knee
Ankle
```

Rekomendasi awal:

- Gunakan kedua sisi untuk status FullBodyVisible.
- Jika hanya satu sisi terlihat tetapi cukup jelas, tandai PartialPose.
- Jangan menghitung sit-up.

---

# 19. Status Panduan Pengguna

Tampilkan pesan berdasarkan state.

## Model Loading

```text
MENYIAPKAN DETEKSI POSE
```

## Tidak Ada Tubuh

```text
TUBUH BELUM TERDETEKSI

Mundur dan pastikan seluruh tubuh
terlihat di dalam kamera.
```

## Tubuh Terpotong

```text
SELURUH TUBUH BELUM TERLIHAT

Pastikan bahu, pinggul, lutut,
dan pergelangan kaki masuk frame.
```

## Pose Terdeteksi

```text
POSE TERDETEKSI

Tetap berada di dalam area kamera.
```

## Error Model

```text
DETEKSI POSE GAGAL

[ COBA LAGI ]
```

Alarm tetap berbunyi pada seluruh kondisi.

---

# 20. Overlay Skeleton

Gambar overlay tepat di atas PreviewView.

Overlay minimal:

- Titik landmark.
- Garis koneksi tubuh.
- Tidak menggambar nomor landmark.
- Tidak menggambar seluruh debug text pada release.

Gunakan warna sederhana yang terlihat pada preview.

Karena desain aplikasi monokrom:

- Gunakan putih dengan outline hitam; atau
- Hitam dengan outline putih.

Jangan menggunakan banyak warna neon.

## Koneksi Skeleton

Gunakan koneksi yang relevan:

```text
Shoulder to shoulder
Shoulder to elbow
Elbow to wrist
Shoulder to hip
Hip to hip
Hip to knee
Knee to ankle
```

Boleh menggunakan daftar koneksi resmi MediaPipe.

Jangan menghubungkan landmark secara sembarangan.

---

# 21. Transformasi Koordinat Overlay

Landmark normalized memiliki x dan y relatif terhadap gambar input.

Overlay harus memperhitungkan:

- Ukuran input analysis.
- Rotasi input.
- Ukuran PreviewView.
- Scale type PreviewView.
- Letterboxing FIT_CENTER.
- Crop jika konfigurasi berubah.
- Kamera depan mirrored.
- Kamera belakang tidak mirrored.

Buat `PoseCoordinateTransformer`.

Jangan hanya menggunakan:

```text
x * viewWidth
y * viewHeight
```

tanpa memperhitungkan aspect ratio dan offset.

## FIT_CENTER

Jika preview menggunakan FIT_CENTER:

1. Hitung scale minimum agar seluruh image masuk.
2. Hitung ukuran rendered image.
3. Hitung offset horizontal dan vertikal.
4. Terapkan normalized coordinate pada rendered image.
5. Terapkan mirroring kamera depan jika preview mirrored.

Overlay dan preview harus tetap sinkron.

---

# 22. Implementasi Overlay Compose

Gunakan Canvas di atas PreviewView dalam Box.

Struktur:

```text
Box
├── CameraPreview
└── PoseOverlay Canvas
```

Ketentuan:

- Overlay tidak boleh menangkap gesture tanpa kebutuhan.
- Hindari allocation berlebihan saat draw.
- Jangan memicu recomposition seluruh screen untuk setiap frame.
- Pisahkan state overlay dari state teks umum jika perlu.
- Gunakan immutable result model.
- Pastikan drawing berhenti saat pose engine ditutup.

---

# 23. Performa

Target awal:

```text
Analysis FPS stabil: 10–20 FPS
UI preview: tetap halus
Inference latency: dicatat
```

Jangan menjanjikan angka tetap pada semua perangkat.

Optimasi:

- Gunakan model Lite.
- Num poses = 1.
- Segmentation disabled.
- STRATEGY_KEEP_ONLY_LATEST.
- Satu analyzer executor.
- Hindari allocation besar.
- Hindari update UI yang tidak perlu.
- Jangan log setiap frame.
- Jangan menjalankan inference saat activity background.
- Pause analysis jika kamera inactive.

Mulai dengan resolusi analysis yang wajar, misalnya:

```text
640 × 480
```

atau aspect ratio 4:3.

Biarkan CameraX memilih ukuran kompatibel jika hardcoded resolution menyebabkan masalah.

---

# 24. Frame Throttling

Jika perangkat terlalu lambat, tambahkan throttling yang dapat dikonfigurasi.

Contoh target:

```text
maksimal 15 inferensi per detik
```

Gunakan timestamp untuk melewati frame yang datang terlalu cepat.

Ketentuan:

- Frame yang dilewati harus langsung ditutup.
- Jangan menggunakan Thread.sleep.
- Jangan memblokir camera executor.
- Throttling hanya dilakukan jika dibutuhkan.
- Catat target interval dalam constant.
- Debug UI boleh menampilkan dropped frame count.

---

# 25. Performance Metrics

Buat metrics sederhana:

```text
inferenceTimeMs
analysisFps
processedFrames
droppedFrames
lastResultTimestamp
```

Pada debug build tampilkan kecil:

```text
POSE: DETECTED
INFERENCE: 42 ms
ANALYSIS: 14 FPS
```

Pada release:

- Sembunyikan latency dan FPS.
- Tetap tampilkan status pengguna.

Jangan menyimpan metrics ke database pada tahap ini.

---

# 26. Error Handling

Tangani:

1. Dependency gagal initialize.
2. Model asset tidak ditemukan.
3. Model gagal dibuka.
4. PoseLandmarker creation gagal.
5. Error listener terpanggil.
6. detectAsync melempar exception.
7. Timestamp tidak monotonik.
8. ImageProxy image null.
9. Rotasi tidak didukung.
10. Bitmap conversion gagal.
11. Frame analyzer sudah ditutup.
12. Result callback datang setelah activity destroyed.
13. Jumlah landmark bukan 33.
14. Nilai landmark NaN atau infinite.
15. World landmarks kosong.
16. Kamera diganti saat inference berlangsung.
17. Kamera unbind saat callback belum selesai.
18. Permission kamera dicabut.
19. Low-memory condition.
20. Engine close dipanggil lebih dari sekali.

Tidak boleh ada crash.

---

# 27. Cleanup

Saat activity atau camera controller selesai:

1. Clear ImageAnalysis analyzer.
2. Unbind ImageAnalysis.
3. Stop menerima frame.
4. Tutup PoseLandmarker.
5. Shutdown executor bila dimiliki komponen.
6. Release bitmap atau buffer reusable.
7. Hapus overlay result.
8. State menjadi Stopped.
9. Abaikan callback terlambat.
10. Jangan menghentikan alarm service kecuali pengguna melakukan emergency stop.

`close()` harus idempotent.

---

# 28. Hubungan Pose dengan Alarm Service

Aturan:

- Pose gagal tidak menghentikan audio.
- Model loading tidak mengulang audio.
- Kamera switch tidak membuat service baru.
- Error MediaPipe tidak membuat player baru.
- Activity recreation tidak membuat alarm ganda.
- Emergency stop masih menjadi satu-satunya cara stop pada tahap ini.
- Pose result tidak boleh langsung memanggil stop.
- Counter tetap `0 / target`.
- Jangan menampilkan seolah-olah sit-up sudah dihitung.

---

# 29. UI Alarm Tahap 6

Contoh:

```text
ALARM

06:00
ALARM PAGI

0 / 15
SIT-UP

────────────────────

[ CAMERA PREVIEW + SKELETON ]

STATUS
POSE TERDETEKSI

Pastikan seluruh tubuh tetap terlihat.

DEBUG
42 ms · 14 FPS

[ HENTIKAN ALARM UJI ]
```

Jika pose tidak terlihat:

```text
TUBUH BELUM TERDETEKSI

Mundur dari kamera dan pastikan
kepala hingga kaki masuk frame.
```

Ketentuan:

- Waktu tetap elemen utama.
- Overlay tidak terlalu tebal.
- Status mudah dibaca.
- Debug metrics hanya untuk debug build.
- Tidak ada tombol mulai sit-up.
- Tidak ada counter palsu.
- Tidak ada progress palsu.

---

# 30. Privacy

Pastikan:

- Model berjalan on-device.
- Tidak ada frame dikirim ke server.
- Tidak ada frame disimpan.
- Tidak ada video direkam.
- Tidak ada screenshot otomatis.
- Tidak ada landmark disimpan ke database.
- Tidak ada biometric identification.
- Pose digunakan hanya untuk analisis gerakan.

Tampilkan keterangan singkat bila diperlukan:

```text
Deteksi pose diproses langsung di perangkat.
Gambar kamera tidak disimpan atau dikirim.
```

---

# 31. Unit Test

Buat unit test pure logic:

1. Mapping hasil 33 landmark.
2. Hasil tanpa pose.
3. Hasil jumlah landmark tidak valid.
4. Validasi landmark visible.
5. Validasi landmark presence.
6. Landmark NaN ditolak.
7. Full body visible.
8. Partial body.
9. Landmark penting hilang.
10. Mapping kamera depan.
11. Mapping kamera belakang.
12. Timestamp monotonic helper.
13. Frame throttling.
14. Performance FPS calculator.
15. State Initializing ke Ready.
16. Ready ke NoPose.
17. NoPose ke PoseDetected.
18. PoseDetected ke PartialPose.
19. Error recovery.
20. Close idempotent.

Gunakan fake engine dan fake result.

---

# 32. Instrumentation Test

Jika environment memungkinkan:

1. Overlay container tampil.
2. Loading state tampil.
3. NoPose state tampil.
4. PartialPose state tampil.
5. PoseDetected state tampil.
6. Fake 33 landmark digambar.
7. Kamera depan menerapkan mirror.
8. Kamera belakang tidak mirror.
9. Debug metrics hanya muncul pada debug.
10. Retry model bekerja.
11. Activity stop menutup engine.
12. Alarm service tidak dibuat ulang.
13. Emergency stop tetap bekerja.

Jangan bergantung pada manusia berdiri di depan kamera untuk seluruh automated test.

---

# 33. Pengujian Manual

Uji:

## Model

1. Model asset tersedia.
2. Model asset dihapus untuk menguji error.
3. Pose Landmarker berhasil initialize.
4. Retry setelah error.
5. Engine close dan reopen.

## Pose

6. Tidak ada orang.
7. Satu orang.
8. Dua orang.
9. Tubuh penuh.
10. Kepala terpotong.
11. Kaki terpotong.
12. Hanya tubuh bagian atas.
13. Tubuh menyamping.
14. Tubuh berbaring.
15. Jarak dekat.
16. Jarak sedang.
17. Jarak jauh.
18. Cahaya terang.
19. Cahaya redup.
20. Background ramai.

## Kamera

21. Kamera belakang.
22. Kamera depan.
23. Switch kamera.
24. Rotasi.
25. Home lalu kembali.
26. Lock screen.
27. Notification ditekan.
28. Permission dicabut.

## Performa

29. Perangkat low-end jika tersedia.
30. Perangkat mid-range.
31. Jalankan selama lima menit.
32. Periksa suhu perangkat.
33. Periksa memory growth.
34. Periksa preview tersendat.
35. Periksa latency.
36. Periksa FPS.
37. Periksa dropped frames.

## Alarm

38. Audio tetap berjalan.
39. Getaran tetap berjalan.
40. MediaPipe error tidak menghentikan alarm.
41. Emergency stop membersihkan kamera dan model.
42. Tidak ada double service.
43. Tidak ada double analyzer.

---

# 34. Struktur Package yang Disarankan

```text
pose/
├── engine/
│   ├── PoseLandmarkerEngine.kt
│   └── MediaPipePoseLandmarkerEngine.kt
├── analyzer/
│   └── PoseFrameAnalyzer.kt
├── model/
│   ├── PoseLandmarkData.kt
│   ├── PoseWorldLandmarkData.kt
│   ├── PoseDetectionResult.kt
│   ├── PoseDetectionState.kt
│   └── PosePerformanceMetrics.kt
├── validation/
│   └── PoseLandmarkValidator.kt
├── transform/
│   └── PoseCoordinateTransformer.kt
└── ui/
    └── PoseOverlay.kt
```

Sesuaikan dengan struktur project.

Jangan memindahkan semua file lama jika berisiko.

---

# 35. Ketentuan Implementasi

- Gunakan MediaPipe Tasks Pose Landmarker.
- Gunakan model lokal `.task`.
- Gunakan LIVE_STREAM.
- Gunakan result listener.
- Gunakan error listener.
- Gunakan maksimal satu pose.
- Gunakan model Lite terlebih dahulu.
- Gunakan CPU terlebih dahulu.
- Gunakan ImageAnalysis KEEP_ONLY_LATEST.
- Gunakan timestamp monotonik.
- Tutup setiap ImageProxy.
- Gunakan background executor.
- Transformasikan overlay dengan benar.
- Tangani mirror kamera depan.
- Jangan menyimpan frame.
- Jangan mengirim frame.
- Jangan menggunakan segmentation mask.
- Jangan menghitung sudut.
- Jangan menghitung sit-up.
- Jangan menghentikan alarm dari pose result.
- Jangan menambahkan classifier.
- Jangan menambahkan dataset.
- Jangan melanjutkan ke tahap berikutnya.

---

# 36. Urutan Pengerjaan

1. Audit Tahap 5.
2. Tambahkan dependency MediaPipe.
3. Tambahkan model `.task` ke assets.
4. Buat model data pose.
5. Buat PoseLandmarkerEngine.
6. Uji initialisasi model.
7. Aktifkan ImageAnalysis.
8. Buat PoseFrameAnalyzer.
9. Implementasikan rotasi.
10. Implementasikan timestamp.
11. Implementasikan result listener.
12. Map hasil ke model aplikasi.
13. Buat PoseLandmarkValidator.
14. Buat UI status pose.
15. Buat PoseCoordinateTransformer.
16. Buat PoseOverlay.
17. Integrasikan overlay dengan preview.
18. Tangani kamera depan.
19. Tambahkan performance metrics.
20. Tambahkan throttling jika diperlukan.
21. Implementasikan cleanup.
22. Jalankan unit test.
23. Jalankan instrumentation test.
24. Jalankan build debug.
25. Lakukan pengujian manual.
26. Perbaiki error dan warning.

Build bertahap.

---

# 37. Kriteria Selesai

Tahap 6 selesai apabila:

- MediaPipe dependency berhasil digunakan.
- Model lokal berhasil dimuat.
- Pose Landmarker menggunakan LIVE_STREAM.
- CameraX ImageAnalysis aktif.
- Frame dianalisis di background.
- Setiap ImageProxy ditutup.
- Satu pose dapat terdeteksi.
- 33 landmark tersedia ketika pose valid.
- World landmarks ditangani bila tersedia.
- Skeleton tampil di atas preview.
- Overlay selaras dengan preview.
- Kamera depan mirrored dengan benar.
- Kamera belakang tampil benar.
- NoPose dan PartialPose tampil jelas.
- Latency dan FPS tersedia pada debug.
- Preview tetap cukup halus.
- Tidak ada frame leak.
- Engine dibersihkan saat activity selesai.
- Alarm audio tetap berjalan.
- Emergency stop tetap bekerja.
- Counter masih 0.
- Belum ada perhitungan sudut.
- Belum ada penghitung sit-up.
- Belum ada penghentian alarm otomatis.
- Unit test relevan lulus.
- Project berhasil dibuild tanpa error.

---

# 38. Laporan Akhir

Setelah selesai, berikan laporan:

1. Hasil audit Tahap 5.
2. Versi MediaPipe yang digunakan.
3. Model yang digunakan.
4. Alasan memilih model tersebut.
5. Konfigurasi Pose Landmarker.
6. Format ImageAnalysis.
7. Resolusi analysis.
8. Strategi rotasi.
9. Strategi timestamp.
10. Strategi ownership ImageProxy.
11. Strategi overlay transform.
12. Strategi mirror kamera depan.
13. Threshold visibility dan presence.
14. Hasil latency.
15. Hasil FPS.
16. File yang dibuat.
17. File yang diubah.
18. Hasil unit test.
19. Hasil instrumentation test.
20. Hasil build.
21. Hasil pengujian manual.
22. Masalah dan perbaikannya.
23. Hal yang belum dibuat karena termasuk Tahap 7.

Berhenti setelah Pose Landmarker dan overlay landmark berjalan stabil.

Jangan melanjutkan ke perhitungan sudut, state machine sit-up, penghitung repetisi, atau penghentian alarm otomatis.
