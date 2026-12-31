# Naqsya

Ruang HP untuk anak: **mengaji dulu, baru bermain.** Teman belajarnya bernama Ahmad.

*Naqsy* (نَقْش) berarti ukiran: apa yang masuk ke hati anak sejak kecil akan membekas.

**[Unduh APK terbaru](https://github.com/suryaqalandar/naqsya/releases/latest)** (Android 9 ke atas)

## Cara kerjanya

1. Anak belajar satu pelajaran, didampingi orang tua.
2. Orang tua menyetujui dengan PIN, lalu waktu bermain terbuka (awalnya 1 jam, bisa diatur mulai 5 menit).
3. Waktu habis, layar mati. Ingin bermain lagi? Mengaji lagi, dibuka dengan PIN orang tua.

Hanya aplikasi pilihan orang tua yang bisa dibuka. Aplikasi lain ditolak, juga bila dibuka oleh iklan; iklan dan situs dewasa disaring, dan tombol Home tetap kembali ke Naqsya. Orang tua bisa keluar kapan saja lewat tombol **Keluar** dan PIN.

## Pelajaran

Jilid 1-6 (196 halaman), Juz 'Amma, surat pilihan, tajwid, doa harian, dzikir dan shalawat, wudhu dan shalat, aqidah, hadits pendek, dan Asmaul Husna.

Materi masih menunggu pemeriksaan guru ngaji: [jilid](PERIKSA_JILID.md) dan [pelajaran lain](PERIKSA_PELAJARAN.md). Bila menemukan kesalahan, silakan laporkan lewat [Issues](https://github.com/suryaqalandar/naqsya/issues).

## Memasang

1. Unduh APK, ketuk, lalu **Instal**.
2. Buka Naqsya, tekan **Mulai**, dan buat PIN.
3. Ikuti panduannya: satu izin per layar, lengkap dengan gambar tombol yang harus ditekan.
4. Pilih aplikasi untuk anak, lalu tekan **Kunci untuk anak**.

- **Memperbarui:** Pengaturan, **Cek pembaruan**. PIN dan catatan belajar tetap ada.
- **Mencopot:** Pengaturan, **Copot Naqsya dari HP ini**.

## Privasi

PIN dan catatan belajar hanya disimpan di HP. Tidak ada akun, rekaman, atau pelacakan. Naqsya memakai internet hanya untuk **Cek pembaruan**. Bila *Tolak iklan* menyala, nama situs yang dibuka aplikasi anak ditanyakan ke AdGuard DNS.

## Keterbatasan

- Layar utama bawaan HP tidak diganti. Saat Home ditekan, tirai bergambar Ahmad menutup layar sampai Naqsya kembali. Setelah HP dinyalakan ulang, Naqsya baru kembali beberapa saat kemudian.
- Bilah notifikasi masih bisa ditarik, dan mode aman HP mematikan penjagaan.
- Ucapan, tulisan, dan komentar di dalam aplikasi seperti TikTok tidak bisa disaring; Naqsya memperingatkan orang tua sebelum mengizinkannya.
- Iklan di dalam video YouTube dan sebagian game tidak bisa disaring.
- Layar panggilan WhatsApp mungkin tertutup Naqsya.
- Anak yang tahu kunci layar HP bisa mengganti PIN.

## Untuk pengembang

Kotlin dan Jetpack Compose. Uji dengan `gradle testDebugUnitTest`. Rakit dengan `gradle -PkunciNaqsya=/jalur/kunci.properties assembleRelease`; kuncinya disimpan di luar repo. Materi disusun oleh skrip di `alat/`. Font: `pisah_lam_alif.py`, lalu `geser_harakat.py`. Versi baru diterbitkan lewat cabang `rilis`.

Teks Al-Qur'an: *quran-simple*. Font: Scheherazade New (diubah), Baloo 2, dan Inter, berlisensi OFL (lihat `lisensi/`).
