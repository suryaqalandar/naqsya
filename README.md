<p align="center"><img src="gambar/sampul.png" alt="Naqsya. Mengaji dulu, baru bermain." width="100%"></p>

<p align="center"><a href="https://github.com/suryaqalandar/naqsya/releases/download/v1.6.2/Naqsya-1.6.2.apk"><img src="gambar/unduh.png" alt="Unduh Naqsya, gratis untuk Android 9 ke atas" width="480"></a></p>

<p align="center"><a href="#memasang">Cara memasang</a> · <a href="https://github.com/suryaqalandar/naqsya/releases">Semua versi</a> · <a href="https://github.com/suryaqalandar/naqsya/issues">Laporkan kesalahan</a></p>

*Naqsy* (نَقْش) berarti ukiran: apa yang masuk ke hati anak sejak kecil akan membekas.

<p align="center">
<img src="gambar/layar-1.png" alt="Halaman belajar mengaji" width="155">
<img src="gambar/layar-2.png" alt="Menu pelajaran" width="155">
<img src="gambar/layar-3.png" alt="Perayaan sesudah mengaji" width="155">
<img src="gambar/layar-4.png" alt="Layar istirahat" width="155">
</p>

## Cara kerjanya

1. **Mengaji.** Anak belajar satu pelajaran, didampingi orang tua.
2. **Bermain.** Orang tua menyetujui dengan PIN, lalu waktu bermain terbuka. Awalnya 1 jam, bisa diatur mulai 5 menit. Kalau habis dan anak mengaji lagi, tambahannya 30 menit, lalu 15 menit, dan orang tua ditanya dulu.
3. **Istirahat.** Waktu habis, layar mati. Ingin bermain lagi? Mengaji lagi, dibuka dengan PIN orang tua.

## Yang dijaga

- **Hanya aplikasi pilihan orang tua** yang bisa dibuka. Aplikasi lain ditolak, juga bila dibuka oleh iklan.
- **Iklan dan situs dewasa** disaring selama anak bermain, walaupun tidak semuanya tertangkap.
- **Tombol Home** tetap kembali ke Naqsya.
- **Orang tua bisa keluar kapan saja** lewat tombol **Keluar** dan PIN.

## Pelajaran

| Mengaji | Doa dan ibadah | Aqidah dan akhlak |
|---|---|---|
| Jilid 1-6 (196 halaman) | Doa harian | Aqidah |
| Juz 'Amma | Dzikir dan shalawat | Hadits pendek |
| Surat pilihan | Wudhu dan shalat | Asmaul Husna |
| Tajwid | | |

Di menu yang sama ada pelajaran **angka, huruf, dan mengenal sekitar** sambil bermain. Pelajaran ini boleh dibuka kapan saja, tetapi waktu bermain tetap dibuka lewat mengaji.

Materi masih menunggu pemeriksaan guru ngaji: [jilid](PERIKSA_JILID.md), [pelajaran agama](PERIKSA_PELAJARAN.md), dan [angka dan huruf](PERIKSA_RAGAM.md). Bila menemukan kesalahan, silakan [laporkan](https://github.com/suryaqalandar/naqsya/issues).

## Memasang

1. Tekan **Unduh Naqsya** di atas, buka berkasnya, lalu ketuk **Instal**.
2. Buka Naqsya, tekan **Mulai**, dan buat PIN.
3. Ikuti panduannya: satu izin per layar, lengkap dengan gambar tombol yang harus ditekan.
4. Pilih aplikasi untuk anak, lalu tekan **Kunci untuk anak**.

Sesudah terpasang:

- **Memperbarui:** Naqsya memberi tahu Anda bila ada versi baru, tinggal ketuk **Perbarui**. Bisa juga lewat Pengaturan, **Cek pembaruan**. PIN dan catatan belajar tetap ada.
- **Mencopot:** Pengaturan, **Copot Naqsya**.

## Privasi

PIN dan catatan belajar hanya disimpan di HP. Tidak ada akun, rekaman, atau pelacakan. Naqsya memakai internet hanya untuk memeriksa dan mengunduh pembaruan, saat orang tua membukanya. Bila *Tolak iklan* menyala, nama situs yang dibuka HP selama dikunci untuk anak ditanyakan ke AdGuard DNS lewat sambungan terenkripsi.

## Keterbatasan

- Layar utama bawaan HP tidak diganti. Saat Home ditekan, tirai bergambar Ahmad menutup layar sampai Naqsya kembali. Setelah HP dinyalakan ulang, Naqsya baru kembali beberapa saat kemudian.
- Bilah notifikasi masih bisa ditarik, dan mode aman HP mematikan penjagaan.
- Ucapan, tulisan, dan komentar di dalam aplikasi seperti TikTok tidak bisa disaring; Naqsya memperingatkan orang tua sebelum mengizinkannya.
- Iklan di dalam video YouTube, TikTok, dan iklan buatan game itu sendiri tidak bisa disaring.
- Layar panggilan WhatsApp mungkin tertutup Naqsya.
- Anak yang tahu kunci layar HP bisa mengganti PIN.

<details>
<summary><b>Untuk pengembang</b></summary>

Kotlin dan Jetpack Compose. Uji dengan `gradle testDebugUnitTest`. Rakit dengan `gradle -PkunciNaqsya=/jalur/kunci.properties assembleRelease`; kuncinya disimpan di luar repo. Materi disusun oleh skrip di `alat/`. Font: `pisah_lam_alif.py`, lalu `geser_harakat.py`. Versi baru diterbitkan lewat cabang `rilis`.

Teks Al-Qur'an: *quran-simple*. Font: Scheherazade New (diubah), Baloo 2, dan Inter, berlisensi OFL (lihat `lisensi/`).

</details>
