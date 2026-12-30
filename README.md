# Naqsya

Ruang HP untuk anak: **mengaji dulu, baru bermain.** Teman belajarnya bernama Ahmad.

*Naqsy* (نَقْش) berarti ukiran: apa yang masuk ke hati anak sejak kecil akan membekas.

## Isi versi 0.1.0

- Hanya aplikasi pilihan orang tua yang tampil
- Batas waktu bermain per hari (awal: 1 jam), peringatan 10 dan 5 menit
- Waktu habis: aplikasi ditutup dan layar mati; ketuk bulan 5 kali lalu PIN untuk membuka
- Mengaji Jilid 1 (18 halaman) sambil direkam, disetujui orang tua sebelum bermain
- Tautan Play Store dari dalam game ditolak
- Telepon Ayah atau Ibu

Rekaman dan semua data hanya disimpan di HP. Aplikasi tidak meminta izin internet.

## Dua mode

**Mode coba**: pasang APK seperti biasa. Semua layar bisa dicoba, tetapi HP tidak terkunci.

**Terkunci penuh**: Naqsya dijadikan pengelola HP (*Device Owner*). HP harus baru direset dan belum punya akun Google. Pasang APK, lalu dari perangkat lain yang punya ADB:

    adb shell dpm set-device-owner com.suryaqalandar.naqsya/.KunciAdmin

Untuk melepasnya: Menu orang tua > Pengaturan > Lepas Naqsya dari HP ini.

## Peta kode

| Berkas | Isi |
|---|---|
| `Aturan.kt` | Hitungan waktu, PIN, susunan Jilid 1 |
| `Naqsya.kt` | Keadaan aplikasi dan penyimpanan |
| `Kunci.kt` | Penguncian HP |
| `PenjagaWaktu.kt` | Penghitung waktu di latar |
| `LayarAnak.kt`, `LayarOrangTua.kt`, `Gaya.kt` | Tampilan |

Uji: `gradle testDebugUnitTest` (gambar tiap layar ada di `app/build/gambar`).

`app/uji.keystore` hanya untuk APK uji. Rilis umum harus memakai kunci lain.

Jilid 1 disusun sendiri, bukan salinan buku Iqro', dan perlu diperiksa pengajar sebelum dipakai luas.
