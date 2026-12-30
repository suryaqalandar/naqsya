# Naqsya

Ruang HP untuk anak: **mengaji dulu, baru bermain.** Teman belajarnya bernama Ahmad.

*Naqsy* (نَقْش) berarti ukiran: apa yang masuk ke hati anak sejak kecil akan membekas.

## Isi versi 0.2.0

- Hanya aplikasi pilihan orang tua yang tampil; keluar dari Naqsya otomatis dikembalikan
- Batas waktu bermain per hari (awal: 1 jam), peringatan 10 dan 5 menit
- Tombol gerigi di setiap layar anak: PIN, lalu menu orang tua, termasuk **Tutup Naqsya** kapan saja
- Mengaji Jilid 1-6 (113 halaman) sambil direkam, disetujui orang tua sebelum bermain
- Play Store ditolak, juga dari dalam game
- Telepon Ayah atau Ibu

Rekaman dan semua data hanya disimpan di HP. Aplikasi tidak meminta izin internet.

## Dua tingkat penguncian

**Ringan, tanpa reset HP**: orang tua memberi izin *Akses penggunaan* dan *Tampil di atas aplikasi lain* dari dalam aplikasi. Naqsya memeriksa aplikasi yang tampil dua kali per detik dan mengembalikan anak. Masih ada celah: bilah notifikasi bisa ditarik, dan mode aman mematikan penjaga.

**Penuh**: Naqsya dijadikan pengelola HP (*Device Owner*). HP harus baru direset dan belum punya akun Google:

    adb shell dpm set-device-owner com.suryaqalandar.naqsya/.KunciAdmin

Untuk melepas keduanya: Menu orang tua > Pengaturan > Lepas Naqsya dari HP ini.

## Bahan mengaji

Disusun `alat/susun_jilid.py` menjadi `app/src/main/assets/jilid.json`. Susunannya buatan sendiri, bukan salinan buku Iqro'. Kata Jilid 2-6 diambil dari teks Al-Qur'an edisi *quran-simple* (api.alquran.cloud, lewat fawazahmed0/quran-api). Daftar lengkap untuk diperiksa pengajar: [PERIKSA_JILID.md](PERIKSA_JILID.md).

## Peta kode

| Berkas | Isi |
|---|---|
| `Aturan.kt` | Hitungan waktu, PIN, aturan pencegatan |
| `Materi.kt` | Jilid 1-6 |
| `Naqsya.kt` | Keadaan aplikasi dan penyimpanan |
| `Kunci.kt` | Penguncian HP |
| `PenjagaWaktu.kt` | Penghitung waktu dan penjaga di latar |
| `LayarAnak.kt`, `LayarOrangTua.kt`, `Gaya.kt` | Tampilan |

Uji: `gradle testDebugUnitTest` (gambar tiap layar ada di `app/build/gambar`).

`app/uji.keystore` hanya untuk APK uji. Rilis umum harus memakai kunci lain.
