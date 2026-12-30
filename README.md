# Naqsya

Ruang HP untuk anak: **mengaji dulu, baru bermain.** Teman belajarnya bernama Ahmad.

*Naqsy* (نَقْش) berarti ukiran: apa yang masuk ke hati anak sejak kecil akan membekas.

## Isi versi 0.5.0

- Mengaji Jilid 1-6 (129 halaman); jilid dan halaman bebas dipilih. Didampingi orang tua, lalu disetujui dengan PIN. Tanpa rekaman.
- Hanya aplikasi pilihan orang tua yang tampil; Play Store ditolak, juga dari dalam game
- Batas waktu bermain per hari (awal: 1 jam), peringatan 10 dan 5 menit
- Tombol Home tidak membawa keluar. Satu-satunya jalan keluar: gerigi, PIN, **Keluar dari Naqsya**

Semua data hanya disimpan di HP. Aplikasi tidak meminta izin internet, mikrofon, atau telepon.

## Cara penguncian bekerja

1. Saat **Kunci untuk anak** ditekan, Naqsya menjadi layar utama HP, jadi tombol Home selalu kembali ke Naqsya. Saat keluar, layar utama bawaan dipakai lagi.
2. Dengan izin *Data penggunaan aplikasi*, penjaga memeriksa aplikasi yang tampil dua kali per detik dan mengembalikan anak dari aplikasi yang tidak diizinkan.
3. Izin admin perangkat (boleh dilewati) hanya untuk mematikan layar saat waktu habis.

Celah yang diketahui: bilah notifikasi masih bisa ditarik, dan mode aman mematikan penjaga.

## Bahan mengaji

**Buku TPQ**: Pengaturan > Buku mengaji > Pasang buku, lalu pilih berkas zip berisi `jilid/halaman.webp` (mis. `1/05.webp`). Buku hanya disimpan di HP; jangan dimasukkan ke repositori atau APK karena hak ciptanya milik penyusunnya. Sumber bacaan bisa ditukar kapan saja: Bawaan atau Buku saya.

**Bawaan**: ya dan wawu mati pada bacaan panjang diberi sukun, ha panjang diberi kasrah tegak atau dhammah terbalik, dan tiap halaman berisi petunjuk untuk pendamping. Disusun `alat/susun_jilid.py` menjadi `app/src/main/assets/jilid.json`. Susunannya buatan sendiri, bukan salinan buku Iqro'. Kata Jilid 2-6 diambil dari teks Al-Qur'an edisi *quran-simple* (api.alquran.cloud, lewat fawazahmed0/quran-api). Daftar lengkap untuk diperiksa pengajar: [PERIKSA_JILID.md](PERIKSA_JILID.md).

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
