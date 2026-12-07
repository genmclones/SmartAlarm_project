# Prompt Revisi UI — Desain GOAT-Inspired untuk Interactive Alarm Pose

Saya sedang membuat aplikasi Android native menggunakan Kotlin dan Jetpack Compose bernama **Interactive Alarm Pose**.

Saya ingin mengubah bahasa visual aplikasi agar terinspirasi dari tampilan aplikasi GOAT iOS pada referensi Mobbin yang saya berikan.

Gunakan referensi tersebut hanya sebagai **arah gaya visual**, bukan untuk menyalin identitas merek, logo, teks, aset, tata letak produk, atau desain secara identik.

Aplikasi ini tetap merupakan aplikasi alarm yang hanya dapat dimatikan dengan menyelesaikan gerakan sit-up.

## Tujuan Utama

Buat tampilan aplikasi yang:

- Minimalis.
- Monokrom.
- Modern.
- Editorial.
- Tegas.
- Berkontras tinggi.
- Terlihat premium.
- Tidak terlihat seperti template Material 3 bawaan.
- Tetap nyaman digunakan pada Android.

Fokus pada tampilan dan komponen UI yang sudah tersedia di project.

Jangan mengubah business logic, Room Database, navigation, atau fungsi yang sudah berjalan tanpa alasan teknis yang jelas.

## Analisis Sebelum Implementasi

Sebelum mengubah kode:

1. Periksa struktur project.
2. Periksa screen dan komponen UI yang sudah tersedia.
3. Periksa implementasi theme.
4. Periksa apakah project menggunakan Material 3 dan Jetpack Compose.
5. Periksa navigation yang sudah berjalan.
6. Periksa state dan ViewModel yang sudah tersedia.
7. Identifikasi kode UI yang dapat digunakan ulang.
8. Jangan menghapus fungsi yang masih berjalan.
9. Berikan rencana perubahan file secara singkat sebelum mulai mengedit.

## Prinsip Visual

### 1. Warna

Gunakan palet utama hitam dan putih.

#### Light Theme

```text
Background utama     : #FFFFFF
Surface utama        : #FFFFFF
Teks utama           : #0A0A0A
Teks sekunder        : #666666
Border dan divider   : #D8D8D8
Tombol utama         : #0A0A0A
Teks tombol utama    : #FFFFFF
Surface sekunder     : #F5F5F5
```

#### Dark Theme

```text
Background utama     : #050505
Surface utama        : #050505
Teks utama           : #FFFFFF
Teks sekunder        : #A0A0A0
Border dan divider   : #333333
Tombol utama         : #FFFFFF
Teks tombol utama    : #050505
Surface sekunder     : #121212
```

Ketentuan:

- Jangan menggunakan warna ungu bawaan Material 3.
- Jangan menggunakan gradient.
- Jangan menggunakan banyak warna aksen.
- Jangan mengaktifkan dynamic color.
- Status aktif harus tetap jelas melalui isi, border, ikon, atau tipografi.

### 2. Tipografi

Gunakan tipografi yang tegas dan sederhana.

```text
Display Time     : 48–64sp
Screen Title     : 24–30sp
Section Label    : 11–13sp uppercase
Body             : 14–16sp
Metadata         : 12–14sp
Button Label     : 12–14sp
```

Ketentuan:

- Angka waktu menjadi elemen paling menonjol.
- Gunakan hierarki teks yang jelas.
- Gunakan letter spacing secukupnya.
- Jangan menggunakan terlalu banyak variasi ketebalan font.

### 3. Bentuk Komponen

- Gunakan radius `0dp`, `2dp`, `4dp`, atau maksimal `8dp`.
- Gunakan border tipis sekitar `1dp`.
- Hindari shadow dan elevation berlebihan.
- Gunakan daftar datar dengan divider.
- Tombol utama berbentuk persegi panjang penuh.
- Tombol sekunder menggunakan outline.
- Chip hari berbentuk kotak atau rounded kecil.
- Hindari pill besar.

### 4. Spacing

Gunakan skala:

```text
4dp
8dp
12dp
16dp
20dp
24dp
32dp
40dp
```

Padding horizontal utama antara `20dp` sampai `24dp`.

## Komponen UI Global

Buat komponen reusable bila benar-benar diperlukan:

```text
AppTopBar
PrimaryButton
OutlinedButton
SectionHeader
AlarmListItem
DaySelector
MonochromeSwitch
EmptyState
LabeledValueRow
ThinDivider
```

Jangan membuat abstraksi berlebihan.

## Desain Home Screen

Home Screen tidak boleh terlihat seperti daftar card Material biasa.

### Struktur

```text
Header
Informasi alarm berikutnya
Divider
Daftar alarm
Tombol tambah alarm
```

### Header

Gunakan salah satu:

```text
ALARMS
Interactive Alarm Pose
```

atau:

```text
INTERACTIVE
ALARMS
```

Jangan menggunakan logo atau nama GOAT.

### Next Alarm Section

Jika ada alarm aktif:

```text
NEXT ALARM
06:00
MON–FRI · 15 SIT-UPS
```

Jika belum ada alarm:

```text
NO ACTIVE ALARM
Create an alarm to get started.
```

Gunakan Bahasa Indonesia bila aplikasi saat ini menggunakan Bahasa Indonesia.

### Daftar Alarm

Gunakan baris datar:

```text
06:00                         ON
Alarm Pagi
SEN–JUM · 15 SIT-UP
────────────────────────────────
```

Ketentuan:

- Waktu tampil besar.
- Label berada di bawah waktu.
- Hari dan target sit-up sebagai metadata.
- Gunakan divider antar-alarm.
- Card dapat ditekan untuk membuka edit.
- Status aktif harus jelas.
- Jangan menggunakan background berbeda pada setiap alarm tanpa kebutuhan.

### Tombol Tambah Alarm

Gunakan tombol penuh:

```text
+ ADD ALARM
```

atau versi Indonesia:

```text
+ TAMBAH ALARM
```

Hindari FAB bulat bawaan Material.

## Desain Add/Edit Alarm Screen

Gunakan satu screen untuk tambah dan edit bila memungkinkan.

### Header

```text
BATAL          ALARM BARU          SIMPAN
```

atau gunakan tombol kembali yang sederhana.

### Pemilih Waktu

Tampilkan waktu secara besar:

```text
06 : 00
```

### Section Form

Bagi form menjadi:

```text
WAKTU
LABEL
ULANGI
TANTANGAN
GETARAN
```

Gunakan label uppercase kecil, divider, dan jarak vertikal yang cukup.

### Label Alarm

Gunakan text field minimalis:

- Background transparan.
- Garis bawah atau border tipis.
- Tidak menggunakan filled text field berwarna.
- Placeholder sederhana.

### Pilihan Hari

Gunakan tujuh tombol kecil:

```text
SEN SEL RAB KAM JUM SAB MIN
```

Terpilih:

- Background hitam.
- Teks putih.

Tidak terpilih:

- Background putih.
- Teks hitam.
- Border abu-abu.

Pastikan target sentuh tetap nyaman.

### Target Sit-up

Gunakan kontrol:

```text
SIT-UP TARGET

−          15          +
```

Ketentuan:

- Minus dan plus berbentuk kotak outline.
- Nilai berada di tengah.
- Validasi tetap aktif.
- Batas minimum dan maksimum mengikuti business logic.

### Getaran

Gunakan row:

```text
VIBRATION                         ON
```

atau versi Bahasa Indonesia.

### Tombol Simpan

Gunakan tombol persegi panjang penuh:

```text
SIMPAN ALARM
```

Karakteristik:

- Background hitam.
- Teks putih.
- Tinggi sekitar `52dp` sampai `56dp`.
- Radius rendah.
- Tanpa elevation besar.

## Empty State

Gunakan empty state berbasis tipografi:

```text
BELUM ADA ALARM

Buat alarm pertama dan tentukan
jumlah sit-up untuk mematikannya.

[ TAMBAH ALARM ]
```

Jangan menggunakan ilustrasi besar.

## Dialog Hapus

Gunakan dialog monokrom dengan:

- Radius rendah.
- Judul tegas.
- Deskripsi singkat.
- Tombol `BATAL` dan `HAPUS`.
- Merah hanya untuk tindakan destruktif bila diperlukan.

## Alarm Ringing Screen

Jika screen ini sudah ada, sesuaikan tampilannya tanpa menambahkan fitur baru.

Gunakan dark theme.

```text
ALARM
06:00
ALARM PAGI

0 / 15
SIT-UPS COMPLETED

CAMERA PREVIEW

POSITION YOUR BODY IN FRAME
```

Ketentuan:

- Background hitam.
- Teks putih.
- Waktu sangat besar.
- Progress sit-up jelas.
- Area kamera memiliki border tipis.
- Tidak perlu mengaktifkan kamera jika tahapnya belum sampai sana.

## Theme Compose

Rapikan minimal:

```text
Color.kt
Type.kt
Theme.kt
Shape.kt
Dimens.kt
```

Ketentuan:

- Gunakan `MaterialTheme`.
- Override color scheme menjadi monokrom.
- Override typography.
- Override shapes.
- Matikan dynamic color.
- Sesuaikan status bar dan navigation bar.
- Jangan hardcode warna berulang di setiap Composable.

## Accessibility

- Target sentuh minimal sekitar `48dp`.
- Kontras teks harus jelas.
- Berikan `contentDescription` pada ikon penting.
- Jangan menyampaikan status hanya melalui warna.
- Pastikan layout tetap berfungsi saat font scale diperbesar.
- Gunakan semantic role bila membuat komponen custom.
- Jangan mengunci orientasi tanpa alasan.

## Responsiveness

Uji pada:

```text
360dp
393dp–412dp
480dp
```

Pastikan:

- Tidak ada teks terpotong.
- Tombol tidak keluar layar.
- Form dapat di-scroll.
- Keyboard tidak menutupi tombol simpan.
- Gunakan `imePadding()` jika diperlukan.
- Gunakan system bar insets dengan benar.

## Animasi

Gunakan animasi minimal:

- Perubahan switch.
- Perubahan tombol hari.
- Pergantian empty state ke list.
- Perubahan angka target.

Jangan gunakan:

- Bounce besar.
- Efek neon.
- Gradient bergerak.
- Animasi yang menghambat interaksi.

## Hal yang Dilarang

- Jangan menyalin logo GOAT.
- Jangan menulis kata GOAT di aplikasi.
- Jangan menyalin screen secara pixel-perfect.
- Jangan menambahkan fitur marketplace.
- Jangan menggunakan warna ungu Material bawaan.
- Jangan menggunakan terlalu banyak card membulat.
- Jangan menggunakan gradient.
- Jangan menggunakan glassmorphism.
- Jangan menggunakan shadow berat.
- Jangan mengubah Room Database atau business logic tanpa kebutuhan.
- Jangan membuat AlarmManager, CameraX, atau MediaPipe jika belum termasuk tahap saat ini.
- Jangan menambahkan dependency hanya untuk visual sederhana.
- Jangan menghapus test atau fungsi yang sudah berjalan.

## Langkah Implementasi

1. Analisis screen dan theme yang sudah ada.
2. Buat daftar file yang perlu diubah.
3. Rapikan color scheme.
4. Rapikan typography dan shape.
5. Buat komponen reusable yang diperlukan.
6. Ubah Home Screen.
7. Ubah Add/Edit Alarm Screen.
8. Ubah dialog dan empty state.
9. Sesuaikan screen lain yang sudah tersedia.
10. Jalankan build.
11. Perbaiki error.
12. Periksa light dan dark theme.
13. Pastikan fungsi lama tetap berjalan.

## Kriteria Selesai

- Palet monokrom konsisten.
- UI tidak terlihat seperti Material 3 bawaan.
- Home Screen menggunakan daftar datar dengan divider.
- Waktu menjadi elemen visual utama.
- Add/Edit Alarm memiliki section jelas.
- Tombol dan pilihan hari bergaya geometris.
- Rounded card dan elevation berlebihan sudah dihilangkan.
- Light dan dark theme terbaca.
- Navigation tetap bekerja.
- CRUD tetap bekerja.
- Validasi tetap bekerja.
- Project berhasil dibuild tanpa error.

## Laporan Akhir

Setelah selesai, tampilkan:

1. Ringkasan analisis awal.
2. Konsep desain yang diterapkan.
3. File yang dibuat.
4. File yang diubah.
5. Komponen reusable yang ditambahkan.
6. Fungsi lama yang tetap bekerja.
7. Hasil build.
8. Hal yang belum diubah karena di luar ruang lingkup.
9. Screenshot atau deskripsi tampilan akhir jika environment memungkinkan.

Berhenti setelah revisi UI selesai.

Jangan melanjutkan ke fitur alarm sistem, kamera, atau pose estimation.
