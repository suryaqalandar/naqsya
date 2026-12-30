# Naqsya

Ruang HP untuk anak: **mengaji dulu, baru bermain.** Teman belajarnya bernama Ahmad.

*Naqsy* (نَقْش) berarti ukiran: apa yang masuk ke hati anak sejak kecil akan membekas.

## Isi versi 0.17.0

- Menu belajar: Jilid 1-6 (196 halaman), Juz 'Amma dan Al-Fatihah, surat pilihan, tajwid (20), doa harian (34), dzikir dan shalawat (10), wudhu dan shalat (14), aqidah Ahlussunnah wal Jama'ah An-Nahdliyah (26), hadits pendek (20), Asmaul Husna
- Kartu Lanjutkan ke bacaan terakhir, dan bintang mengaji untuk tiap hari dalam sepekan
- Sebelum bermain, anak belajar satu pelajaran pilihannya, didampingi orang tua, lalu disetujui dengan PIN. Tanpa rekaman.
- Hanya aplikasi pilihan orang tua yang tampil; Play Store ditolak, juga dari dalam game
- Iklan dan situs dewasa disaring lewat DNS keluarga AdGuard; internet tetap mengikuti HP
- Batas waktu bermain per hari (awal: 1 jam), peringatan 10 dan 5 menit
- Tombol Home tidak membawa keluar. Orang tua keluar lewat tombol **Keluar** (atau pemberitahuan Naqsya) lalu PIN; salah PIN berapa kali pun tidak mengunci

Semua data hanya disimpan di HP. Aplikasi tidak meminta izin internet, mikrofon, atau telepon.

## Memasang

1. Ketuk berkas APK, lalu **Instal**. Bila diminta, izinkan pemasangan dari aplikasi ini.
2. Buka Naqsya, tekan **Mulai**, buat PIN dua kali.
3. Tekan **Beri izin**, nyalakan sakelar Naqsya.
4. Pilih aplikasi yang boleh dibuka anak, lalu **Kunci untuk anak**.

Kode pemulihan hanya diminta bila HP tidak punya kunci layar. Bila punya, lupa PIN dibuka dengan kunci layar HP.

## Mencopot

Gerigi, PIN, **Copot Naqsya dari HP ini**, PIN lagi, lalu **OK**. Selama sakelar *Copot harus dengan PIN* menyala, Android menolak pencopotan langsung dari ikon. Kunci, layar utama, dan izin admin dilepas otomatis.

## Cara penguncian bekerja

1. Saat **Kunci untuk anak** ditekan, Naqsya menjadi layar utama HP, jadi tombol Home selalu kembali ke Naqsya. Saat keluar, layar utama bawaan dipakai lagi.
2. Dengan izin *Data penggunaan aplikasi*, penjaga memeriksa aplikasi yang tampil dua kali per detik dan mengembalikan anak dari aplikasi yang tidak diizinkan.
3. Izin admin perangkat mencegah pencopotan dari ikon dan, bila dipilih, mematikan layar saat waktu habis.

Celah yang diketahui: bilah notifikasi masih bisa ditarik, dan mode aman mematikan penjaga.

**Penolak iklan** (`SaringIklan.kt`) memakai VPN lokal di dalam HP, hanya untuk aplikasi pilihan orang tua dan hanya selama HP dikunci. Nama situs yang dibuka ditanyakan ke AdGuard DNS "Family protection". Iklan yang dikirim dari server yang sama dengan isinya (misalnya di YouTube) tidak bisa disaring dengan cara ini, dan iklan yang tertanam di dalam game tetap ada. VPN lain di HP terputus selama dikunci.

## Bahan belajar

**Jilid 1-6**: ya dan wawu mati pada bacaan panjang diberi sukun, ha panjang diberi kasrah tegak atau dhammah terbalik, dan tiap halaman berisi petunjuk untuk pendamping. Disusun `alat/susun_jilid.py` menjadi `app/src/main/assets/jilid.json`. Urutan pokok bahasan dan cara mengajarnya mengikuti metode Iqro' (langsung dibaca, bertahap, pendamping hanya menyimak, EBTA di akhir jilid); isi halamannya disusun sendiri, bukan salinan buku Iqro'. Tambahannya: halaman bunyi mirip, dari huruf ke kata, campuran hukum nun mati, ulangan yang memuat pelajaran jilid sebelumnya. Kata Jilid 2-6 diambil dari teks Al-Qur'an edisi *quran-simple* (api.alquran.cloud, lewat fawazahmed0/quran-api). Daftar lengkap untuk diperiksa pengajar: [PERIKSA_JILID.md](PERIKSA_JILID.md).

**Pelajaran lain**: disusun `alat/susun_pelajaran.py` menjadi `app/src/main/assets/pelajaran.json`. Ayat diambil dari teks Al-Qur'an yang sama. Doa harian mengikuti bacaan di NU Online; yang juga ada di kitab hadis dibandingkan ke sana (fawazahmed0/hadith-api); perkataan ulama dan rukun dicocokkan dengan naskah digital *al-Adzkar*, *at-Tibyan*, *Ihya'*, *Safinatun Najah*, *Matan Sanusiyyah*, *Tuhfatul Athfal*, dan *al-Arba'in an-Nawawiyyah* (OpenITI). Niat, shalawat Ibrahimiyah, dan penutup qunut mengikuti bacaan di NU Online dan tidak dicocokkan otomatis. Arti dan isi surat ditulis sendiri. Aplikasi tidak menampilkan latin. Daftar untuk diperiksa: [PERIKSA_PELAJARAN.md](PERIKSA_PELAJARAN.md).

Font Arab adalah Scheherazade New (SIL, lisensi OFL) yang lam-alifnya dipecah dengan `alat/pisah_lam_alif.py`, supaya harakatnya tidak menumpuk di sebagian HP.

Logo "Nun Qalam" (`alat/logo.svg`): huruf nun dari kata *naqsy*, dengan titik belah ketupat seperti goresan qalam.

## Peta kode

| Berkas | Isi |
|---|---|
| `Aturan.kt` | Hitungan waktu, PIN, aturan pencegatan |
| `Materi.kt` | Bahan belajar |
| `LayarBelajar.kt` | Menu dan layar belajar |
| `Naqsya.kt` | Keadaan aplikasi dan penyimpanan |
| `Kunci.kt` | Penguncian HP |
| `PenjagaWaktu.kt` | Penghitung waktu dan penjaga di latar |
| `LayarAnak.kt`, `LayarOrangTua.kt`, `Gaya.kt` | Tampilan |

Uji: `gradle testDebugUnitTest` (gambar tiap layar ada di `app/build/gambar`).

`app/uji.keystore` hanya untuk APK uji. Rilis umum harus memakai kunci lain.
