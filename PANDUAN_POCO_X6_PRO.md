# SportTrack HR — Panduan Instalasi & Pengujian (POCO X6 Pro • Android 16)

## 1. Identitas & Arsitektur Proyek
- **Nama Aplikasi:** SportTrack HR
- **Application ID / Package Name:** `id.sporttrack.hr`
- **Penyimpanan Lokal:** Room Database (`sporttrack_hr.db`) + DataStore Preferences (permanen di perangkat, bertahan setelah aplikasi ditutup atau HP direstart).
- **Layanan Latar Belakang:** `SportTrackingService` (`foregroundServiceType="location|connectedDevice"`).
- **Peta:** OpenStreetMap (`osmdroid`) saat online + **Offline Vector Route Canvas** otomatis saat tanpa internet.

---

## 2. Cara Mendapatkan & Menginstal APK Debug di POCO X6 Pro

### A. Mengunduh APK dari AI Studio / GitHub Actions
1. **Dari AI Studio:** Gunakan menu ekspor/generate APK di menu pengaturan AI Studio, atau ekspor proyek ke GitHub.
2. **Dari GitHub Actions:** Workflow `.github/workflows/android-build.yml` otomatis menjalankan unit test dan merakit APK debug (`app/build/outputs/apk/debug/app-debug.apk`) sebagai artifact `SportTrack-HR-debug-apk`.

### B. Langkah Instalasi di POCO X6 Pro (Android 16 / HyperOS)
1. Salin file `app-debug.apk` ke penyimpanan internal POCO X6 Pro (mis. folder `Download`).
2. Buka aplikasi **File Manager**, ketuk `app-debug.apk`.
3. Jika muncul peringatan keamanan HyperOS *"Install from unknown sources"*, pilih **Pengaturan** -> aktifkan **Izinkan dari sumber ini** untuk File Manager.
4. Ketuk **Instal** dan tunggu hingga selesai.
5. **Pengaturan Wajib HyperOS agar GPS Tidak Mati Saat Layar Mati:**
   - Tekan lama ikon **SportTrack HR** -> **Info Aplikasi** -> **Penghemat baterai** -> pilih **Tanpa pembatasan (No restrictions)**.
   - Masuk ke **Izin Aplikasi** -> **Lokasi** -> pilih **Izinkan sepanjang waktu** (atau *Izinkan hanya saat aplikasi digunakan* bila tracking selalu dibuka sebelum mengunci layar) dan pastikan **Gunakan lokasi presisi** aktif.
   - Aktifkan **Notifikasi** agar status Foreground Service dan pencapaian target tampil.

---

## 3. Petunjuk Pengujian GPS (Lari & Bersepeda)
1. Pastikan **Lokasi (GPS)** aktif di Quick Settings POCO X6 Pro.
2. Buka **SportTrack HR**, ketuk **Mulai Lari** atau **Mulai Bersepeda**.
3. Berikan izin **Lokasi Presisi** dan **Notifikasi** saat diminta.
4. Di area terbuka, tunggu status GPS di kanan atas berubah dari `Cari GPS…` menjadi `GPS ±Xm`.
5. **Uji Layar Mati (Background FGS):**
   - Kunci layar POCO X6 Pro selama 1–2 menit sambil berjalan/berlari/bersepeda.
   - Buka layar kembali: durasi, jarak, pace/kecepatan, dan titik rute pada peta harus terus bertambah.
6. **Uji Mode Offline:**
   - Matikan Wi-Fi dan Data Seluler, lalu mulai sesi latihan. Aplikasi tetap merekam GPS, menghitung pace/kecepatan, menampilkan rute di **Offline Vector Map**, dan menyimpan sesi ke Room Database.
7. Tekan **Selesai** -> **Simpan**, lalu tutup aplikasi dari Recent Apps atau restart POCO X6 Pro. Buka kembali aplikasi dan masuk ke tab **Riwayat** untuk memastikan data tetap ada.

---

## 4. Petunjuk Pengujian Huawei Band 11 (BLE Heart Rate)

> **Catatan Kejujuran Teknis:** SportTrack HR mengimplementasikan standar **Bluetooth SIG Heart Rate Service (`0x180D`)** dengan characteristic **Heart Rate Measurement (`0x2A37`)**. Kompatibilitas dengan **Huawei Band 11** baru dapat dipastikan setelah pengujian perangkat nyata.

### Langkah Uji:
1. Pada **Huawei Band 11**, buka menu **Pengaturan** atau mulai mode latihan di jam, lalu aktifkan fitur **HR Data Broadcasts** (Siaran Data Detak Jantung).
2. Di **SportTrack HR**, ketuk chip **Band HR** di pojok kanan atas Beranda (atau di halaman **Pengaturan** -> **Pindai / Hubungkan**).
3. Berikan izin **Perangkat Sekitar (Bluetooth Scan & Connect)**.
4. Ketuk **Cari Huawei Band 11**, lalu pilih perangkat **HUAWEI Band 11** dari daftar.
5. **Hasil yang Diharapkan:**
   - Jika firmware Huawei Band 11 menyiarkan GATT Service `0x180D` & `0x2A37`, aplikasi menampilkan status **Terhubung (BLE HRS 0x180D aktif)** dan **BPM real-time** muncul di Beranda serta halaman Pelacakan Live.
   - Coba matikan Bluetooth sebentar atau menjauhkan jam >10 meter lalu dekatkan kembali untuk menguji mekanisme **Sambung Ulang Otomatis**.

### Jika Muncul Pesan "Tidak Kompatibel HRS Standar":
Jika Huawei Band 11 terhubung tetapi aplikasi melaporkan UUID `0x180D` / `0x2A37` tidak ditemukan:
1. Periksa ulang apakah **HR Data Broadcasts** pada Huawei Band 11 benar-benar sedang aktif (beberapa jam Huawei hanya menyiarkan BLE HR saat sesi olahraga berjalan di jam atau ketika tidak terikat eksklusif ke aplikasi Huawei Health).
2. Verifikasi GATT service dengan aplikasi **nRF Connect** di Play Store untuk melihat UUID apa yang dibuka oleh firmware Huawei Band 11.
3. **Jalur Integrasi Alternatif:** Apabila Huawei Band 11 tidak membuka GATT `0x180D` standar untuk aplikasi pihak ketiga, integrasi resmi memerlukan **Huawei Health Kit SDK** (memerlukan akun Huawei Developer, persetujuan AppGallery Connect, serta aplikasi Huawei Health terpasang di ponsel).
