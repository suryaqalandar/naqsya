"""Menyusun pelajaran selain Jilid 1-6: surat pendek, doa harian, wudhu dan shalat, Asmaul Husna.

python3 susun_pelajaran.py ara-quransimple.json FOLDER_HADIS FOLDER_KITAB pelajaran.json PERIKSA_PELAJARAN.md

Ayat diambil langsung dari teks Al-Qur'an. Doa harian harus sama dengan bacaan pembanding yang masyhur; bila
ada di kitab hadis yang tersedia, huruf dan harakatnya juga dibandingkan ke sana. Penyusunan berhenti bila ada teks yang tidak ditemukan. Arti dan keterangan ditulis sendiri.
"""
import json, re, sys
from rasm import *

quran, hadis, kitab, keluar, periksa = sys.argv[1:6]
ayat = {(a["chapter"], a["verse"]): a["text"] for a in json.load(open(quran))["quran"]}
BASMALAH = ayat[1, 1]

def dasar(t):  # hanya huruf, tanpa beda penulisan alif/ya/hamzah
    t = re.sub("[^\u0621-\u064A ]", "", re.sub("[\u064B-\u065F\u0670ـ]", "", t))
    for a, b in ("أا", "إا", "آا", "ٱا", "ىي", "ؤو", "ئي", "ةه"): t = t.replace(a, b)
    return re.sub(" +", " ", t.replace("ء", "")).strip()

_h = {}
def isi_hadis(k, no):
    if k not in _h: _h[k] = {str(h["hadithnumber"]): h["text"] for h in json.load(open(f"{hadis}/{k}.json"))["hadiths"]}
    return _h[k][str(no)]
_k = {}
def isi_kitab(k):
    if k not in _k: _k[k] = dasar(re.sub(r"PageV\d+P\d+|ms\d+|[#~|$]", "", open(f"{kitab}/{k}.txt").read()).replace("\n", " "))
    return _k[k]

catatan = []
VOKAL = {F, D, K, FT, DT, KT}
def huruf_vokal(t):  # [(huruf, vokal)]
    hasil = []
    for c in t.replace("ٰ", ""):
        if c in VOKAL and hasil: hasil[-1][1] = c
        elif "\u0621" <= c <= "\u064A" and c != "ـ": hasil.append([dasar(c) or "ء", ""])
    return [x for x in hasil if x[0] != "ء" or x[1]]

def cocokkan(teks, k, no):
    asal = isi_hadis(k, no)
    if dasar(teks) not in dasar(asal): catatan.append(f"TIDAK ADA di {k} {no}: {teks}"); return
    a = huruf_vokal(teks); b = huruf_vokal(asal); ha = "".join(x[0] for x in a); hb = "".join(x[0] for x in b); i = hb.find(ha)
    if i < 0: catatan.append(f"harakat belum terbanding: {teks}"); return
    beda = [f"{x[0]}: {x[1]!r} / {y[1]!r}" for x, y in zip(a[:-1], b[i:]) if x[1] and y[1] and x[1] != y[1]]
    if beda: catatan.append(f"harakat beda ({k} {no}) {teks}: {beda}")

def seragam(t):  # penulisan disamakan dengan teks Al-Qur'an yang dipakai di surat pendek
    t = rapi(t).replace("۞ ", "")
    for a, b in (("لاَّ", "لَّا"), ("لاّ", "لَّا"), ("لاَ", "لَا"), ("لاً", "لًا"), ("شَىْء", "شَيْء"), ("ىَ", "يَ"), ("ىَّ", "يَّ"), ("هَذ", "هَٰذ"), ("ذَلِك", "ذَٰلِك"),
                 ("إِلَهَ", "إِلَٰهَ"), ("السَّمَو", "السَّمَٰو")): t = t.replace(rapi(a), rapi(b))
    return re.sub("ال(?=[أإآ])", "الْ", t)
def cocokkan_bacaan(judul, teks, banding):
    """Bacaan harus sama huruf dan harakatnya dengan bacaan pembanding."""
    d = lambda t: dasar(t).replace("باسم", "بسم").replace(" ", "")
    if d(teks) != d(banding): sys.exit(f"BEDA dengan pembanding: {judul}\n{d(teks)}\n{d(banding)}")
    a, b = ([x for x in huruf_vokal(t.replace("بِاسْمِ ال", "بِسْمِ ال")) if x[0] not in "اء"] for t in (teks, banding))  # alif dan hamzah ditulis berbeda-beda
    beda = [(x, y) for x, y in zip(a, b) if x[1] and y[1] and x[1] != y[1]]
    if len(a) != len(b) or beda: catatan.append(f"harakat beda dengan pembanding: {judul} {len(a)}/{len(b)} {beda[:4]}")
def tulis(t): t = seragam(t); return rapi(sukunkan(rapi(t)))
def baris(arab, latin="", arti="", label=""): return dict(arab=tulis(arab), arti=arti, label=label)  # latin hanya catatan penyusun, tidak ikut ke aplikasi

# ---------- Surat pendek ----------
SURAT = {
 1: ("Al-Fatihah", "Pembuka", "Memuji Allah, menyembah hanya kepada-Nya, lalu meminta ditunjukkan jalan yang lurus. Surat ini dibaca di setiap rakaat shalat."),
 114: ("An-Nas", "Manusia", "Berlindung kepada Allah dari bisikan setan, supaya hati tidak terdorong berbuat buruk."),
 113: ("Al-Falaq", "Waktu subuh", "Berlindung kepada Allah dari kejahatan makhluk, gelapnya malam, sihir, dan orang yang dengki."),
 112: ("Al-Ikhlas", "Memurnikan", "Allah itu Esa. Allah tidak beranak dan tidak diperanakkan. Tidak ada yang serupa dengan-Nya."),
 111: ("Al-Lahab", "Gejolak api", "Abu Lahab memusuhi Nabi. Harta dan usahanya tidak bisa menolongnya."),
 110: ("An-Nashr", "Pertolongan", "Ketika mendapat pertolongan dan kemenangan, kita memuji Allah dan memohon ampun."),
 109: ("Al-Kafirun", "Orang-orang kafir", "Kita teguh menyembah Allah. Untukmu agamamu, dan untukku agamaku."),
 108: ("Al-Kautsar", "Nikmat yang banyak", "Allah memberi Nabi nikmat yang banyak. Kita bersyukur dengan shalat dan berkurban."),
 107: ("Al-Ma'un", "Barang berguna", "Jangan menghardik anak yatim, jangan lalai shalat, jangan pamer, dan jangan enggan menolong."),
 106: ("Quraisy", "Suku Quraisy", "Allah memberi makan dan rasa aman. Karena itu, sembahlah Tuhan pemilik Ka'bah."),
 105: ("Al-Fil", "Gajah", "Pasukan bergajah ingin merusak Ka'bah. Allah menggagalkannya dengan mengirim burung-burung."),
 104: ("Al-Humazah", "Pengumpat", "Jangan mengejek dan mencela orang. Harta tidak membuat orang hidup selamanya."),
 103: ("Al-'Ashr", "Masa", "Manusia itu rugi, kecuali yang beriman, beramal saleh, dan saling menasihati dalam kebenaran dan kesabaran."),
 102: ("At-Takatsur", "Berlomba memperbanyak", "Jangan sibuk berlomba memperbanyak harta sampai lupa akhirat. Semua nikmat akan ditanya."),
 101: ("Al-Qari'ah", "Hari yang mengetuk", "Pada hari Kiamat amal ditimbang. Yang berat timbangan baiknya hidup senang."),
 100: ("Al-'Adiyat", "Kuda yang berlari", "Manusia sering lupa berterima kasih kepada Allah dan terlalu cinta harta. Allah Maha Mengetahui isi hati."),
 99: ("Az-Zalzalah", "Guncangan", "Kebaikan dan keburukan sekecil apa pun akan terlihat balasannya."),
 98: ("Al-Bayyinah", "Bukti yang nyata", "Kita diperintah menyembah Allah dengan ikhlas, mendirikan shalat, dan menunaikan zakat."),
 97: ("Al-Qadr", "Kemuliaan", "Al-Qur'an diturunkan pada Lailatul Qadar, malam yang lebih baik daripada seribu bulan."),
 96: ("Al-'Alaq", "Segumpal darah", "Bacalah dengan nama Tuhanmu. Allah mengajari manusia apa yang belum diketahuinya. Ayat terakhirnya ayat sajdah."),
 95: ("At-Tin", "Buah tin", "Allah menciptakan manusia dalam bentuk yang paling baik. Balasan untuk iman dan amal saleh tidak putus."),
 94: ("Al-Insyirah", "Kelapangan", "Bersama kesulitan ada kemudahan. Kalau satu pekerjaan selesai, kerjakan yang lain, dan berharaplah kepada Allah."),
 92: ("Al-Lail", "Malam", "Orang yang suka memberi dan bertakwa dimudahkan jalannya. Orang kikir akan menyesal."),
 91: ("Asy-Syams", "Matahari", "Beruntung orang yang membersihkan jiwanya, dan rugi orang yang mengotorinya."),
 90: ("Al-Balad", "Negeri", "Jalan yang mendaki adalah menolong: memerdekakan budak, memberi makan anak yatim dan orang miskin."),
 89: ("Al-Fajr", "Fajar", "Muliakan anak yatim dan jangan terlalu cinta harta. Jiwa yang tenang dipanggil masuk surga."),
 88: ("Al-Ghasyiyah", "Hari yang menyelimuti", "Perhatikan unta, langit, gunung, dan bumi. Semuanya tanda kekuasaan Allah."),
 87: ("Al-A'la", "Yang Mahatinggi", "Sucikan nama Tuhanmu Yang Mahatinggi. Akhirat lebih baik dan lebih kekal."),
 86: ("Ath-Thariq", "Yang datang malam hari", "Setiap orang ada malaikat yang menjaganya. Al-Qur'an adalah firman yang memisahkan benar dan salah."),
 85: ("Al-Buruj", "Gugusan bintang", "Allah menolong orang beriman yang disakiti. Al-Qur'an terjaga di Lauh Mahfuzh."),
 84: ("Al-Insyiqaq", "Terbelah", "Pada hari Kiamat, orang yang menerima catatan dengan tangan kanan akan gembira. Ayat 21 ayat sajdah."),
 83: ("Al-Muthaffifin", "Orang yang curang", "Jangan curang saat menakar dan menimbang. Semua perbuatan dicatat."),
 82: ("Al-Infithar", "Terbelah", "Ada malaikat mulia yang mencatat dan mengetahui semua yang kita kerjakan."),
 81: ("At-Takwir", "Menggulung", "Pada hari Kiamat matahari digulung, dan setiap orang tahu apa yang telah dikerjakannya."),
 80: ("'Abasa", "Bermuka masam", "Hargai setiap orang yang ingin belajar. Perhatikan makananmu, semuanya dari Allah."),
 79: ("An-Nazi'at", "Yang mencabut", "Kisah Nabi Musa menghadapi Fir'aun. Orang yang menahan hawa nafsu tempatnya di surga."),
 78: ("An-Naba'", "Berita besar", "Hari Kiamat pasti datang. Bumi, gunung, tidur, siang, dan malam adalah nikmat dari Allah."),
 93: ("Ad-Dhuha", "Waktu dhuha", "Allah tidak meninggalkan Nabi. Sayangi anak yatim, jangan bentak orang yang meminta, dan syukuri nikmat."),
}
ANGKA = lambda n: "".join(chr(0x660 + int(c)) for c in str(n))
def susun_surat(no, nama, makna, isi):
    ay = [ayat[no, i] for i in range(1, 300) if (no, i) in ayat]
    if no != 1:
        assert ay[0].startswith(BASMALAH + " "), no
        ay[0] = ay[0][len(BASMALAH) + 1:]
    if no == 36: ay[0] = "ي" + KA + "سٓ"  # ya dibaca panjang dua ketukan, sin enam ketukan
    b = ([] if no == 1 else [baris(BASMALAH)]) + [baris(t) for t in ay]
    for i, x in enumerate(b[0 if no == 1 else 1:], 1): x["arab"] += f"\u00A0﴿{ANGKA(i)}﴾"
    return dict(judul=nama, sub=f"{makna}, {len(ay)} ayat", isi=isi, sumber=f"QS {nama} ({no})", baris=b)
surat = [susun_surat(no, *SURAT[no]) for no in (1, *range(114, 77, -1))]

def qs(s, a, awal=None, akhir=None):
    t = rapi(ayat[s, a]); awal = awal and rapi(awal); akhir = akhir and rapi(akhir)
    if awal: t = t[t.index(awal):]
    if akhir: t = t[:t.index(akhir) + len(akhir)]
    return t

def potongan(judul, sub, isi, no, daftar):
    b = [baris(ayat[no, a]) for a in daftar]
    for x, a in zip(b, daftar): x["arab"] += f"\u00A0﴿{ANGKA(a)}﴾"
    return dict(judul=judul, sub=sub, isi=isi, sumber=f"QS ({no}): {daftar[0]}-{daftar[-1]}", baris=b)
PILIHAN = [
 potongan("Ayat Kursi", "Al-Baqarah ayat 255", "Ayat paling agung dalam Al-Qur'an. Dibaca sesudah shalat dan sebelum tidur.", 2, [255]),
 potongan("Akhir Al-Baqarah", "Al-Baqarah ayat 285-286", "Dua ayat yang dianjurkan dibaca setiap malam. Allah tidak membebani kita melebihi kemampuan.", 2, [285, 286]),
 susun_surat(36, "Yasin", "Huruf pembuka", "Tentang kebangkitan, tanda kekuasaan Allah, dan balasan bagi orang yang mengikuti para rasul."),
 susun_surat(67, "Al-Mulk", "Kerajaan", "Allah menciptakan langit tanpa cacat. Dianjurkan dibaca setiap malam."),
 susun_surat(56, "Al-Waqi'ah", "Hari Kiamat", "Pada hari Kiamat manusia dibagi tiga golongan. Allah yang menumbuhkan tanaman dan menurunkan air."),
]

# ---------- Doa harian ----------
def doa(judul, sub, sumber, *brs, cek=(), isi="", banding=None):
    for c, b in zip(cek, brs):
        if c: cocokkan(b[0], *c)
    if banding: cocokkan_bacaan(judul, " ".join(b[0] for b in brs), banding)
    if len(brs) > 1 and all(len(b) < 4 for b in brs):  # satu bacaan: teks Arab utuh dulu, baru artinya
        no = re.search(r"QS .*: (\d+)-", sumber)
        arab = " ".join(f"{b[0]}\u00A0﴿{ANGKA(int(no[1]) + i)}﴾" for i, b in enumerate(brs)) if no else "، ".join(b[0] for b in brs).replace("حَنِيفًا، ", "حَنِيفًا ")
        brs = [(arab, "", " ".join(b[2] for b in brs))]
    brs = [(*b[:2], re.sub(",$", ".", b[2]), *b[3:]) for b in brs]
    return dict(judul=judul, sub=sub, isi=isi, sumber=sumber, baris=[baris(*b) for b in brs])

DOA = [
 doa("Sebelum makan", "Baca bismillah, lalu doa ini", "al-Adzkar Imam an-Nawawi",
  ("اللَّهُمَّ بَارِكْ لَنَا فِيمَا رَزَقْتَنَا وَقِنَا عَذَابَ النَّارِ", "Allahumma baarik lanaa fiimaa razaqtanaa wa qinaa 'adzaaban naar", "Ya Allah, berkahilah rezeki yang Engkau berikan kepada kami, dan jagalah kami dari siksa neraka."),
  cek=[("malik", 1705)], banding="اَللّٰهُمَّ بَارِكْ لَنَا فِيْمَا رَزَقْتَنَا وَقِنَا عَذَابَ النَّارِ"),
 doa("Sesudah makan", "Bersyukur setelah kenyang", "Maslakul Akhyar Sayid Utsman bin Yahya",
  ("الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مِنَ الْمُسْلِمِينَ", "Alhamdu lillaahil ladzii ath'amanaa wa saqaanaa wa ja'alanaa minal muslimiin", "Segala puji bagi Allah yang memberi kami makan dan minum, dan menjadikan kami termasuk orang muslim."),
  banding="اَلْحَمْدُ لِلّٰهِ الَّذِيْ أَطْعَمَنَا وَسَقَــــانَا وَجَعَلَنَا مِنَ الْمُسْلِمِيْنَ"),
 doa("Sebelum tidur", "Berwudhu dulu, lalu berbaring", "Bacaan masyhur",
  ("بِاسْمِكَ اللَّهُمَّ أَحْيَا وَبِاسْمِكَ أَمُوتُ", "Bismikallaahumma ahyaa wa bismika amuut", "Dengan nama-Mu, ya Allah, aku hidup, dan dengan nama-Mu aku mati."), banding="بِاسْمِكَ اللّهُمَّ أَحْيَا وَبِاسْمِكَ أَمُوتُ"),
 doa("Bangun tidur", "Begitu mata terbuka", "HR al-Bukhari",
  ("الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ", "Alhamdu lillaahil ladzii ahyaanaa ba'da maa amaatanaa wa ilaihin nusyuur", "Segala puji bagi Allah yang menghidupkan kami setelah mematikan kami. Kepada-Nya kami dibangkitkan."),
  cek=[("bukhari", 6312)], banding="اَلْحَمْدُ لِلّٰهِ الَّذِيْ أَحْيَانَا بَعْدَمَا أَمَاتَنَا وَإِلَيْهِ النُّشُوْرُ"),
 doa("Masuk kamar mandi", "Dibaca di luar, masuk dengan kaki kiri", "HR al-Bukhari dan Muslim",
  ("بِسْمِ اللَّهِ", "Bismillaah", "Dengan nama Allah."),
  ("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ", "Allahumma innii a'uudzu bika minal khubutsi wal khabaa-its", "Ya Allah, aku berlindung kepada-Mu dari setan laki-laki dan setan perempuan."),
  banding="بِسْمِ اللهِ اَللّٰهُمَّ إِنِّيْ أَعُوْذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ"),
 doa("Keluar kamar mandi", "Keluar dengan kaki kanan", "HR at-Tirmidzi dan Ibnu Majah",
  ("غُفْرَانَكَ", "Ghufraanak", "Aku memohon ampunan-Mu."),
  ("الْحَمْدُ لِلَّهِ الَّذِي أَذْهَبَ عَنِّي الأَذَى وَعَافَانِي", "Alhamdu lillaahil ladzii adzhaba 'annil adzaa wa 'aafaanii", "Segala puji bagi Allah yang menghilangkan kotoran dariku dan menyehatkanku."),
  cek=[("tirmidhi", 7), ("ibnmajah", 301)], banding="غُفْرَانَكَ الْحَمْدُ لِلّٰهِ الَّذِيْ أَذْهَبَ عَنِّيْ الْأَذَى وَعَافَانِيْ"),
 doa("Masuk rumah", "Lalu ucapkan salam", "al-Adzkar Imam an-Nawawi",
  ("اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ الْمَوْلَجِ وَخَيْرَ الْمَخْرَجِ", "Allahumma innii as-aluka khairal maulaji wa khairal makhraj", "Ya Allah, aku meminta kepada-Mu tempat masuk yang baik dan tempat keluar yang baik."),
  ("بِسْمِ اللَّهِ وَلَجْنَا وَبِسْمِ اللَّهِ خَرَجْنَا وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا", "Bismillaahi walajnaa wa bismillaahi kharajnaa wa 'alallaahi rabbinaa tawakkalnaa", "Dengan nama Allah kami masuk, dengan nama Allah kami keluar, dan kepada Allah, Tuhan kami, kami berserah diri."),
  banding="اَللّٰهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ الْمَوْلَجِ وَخَيْرَ الْمَخْرَجِ بِاسْمِ اللهِ وَلَجْنَا، وبِاسْمِ اللهِ خَرَجْنَا، وَعَلَى اللهِ رَبِّنَا تَوَكَّلْنَا"),
 doa("Keluar rumah", "Sebelum sekolah atau bermain", "Bacaan masyhur",
  ("بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "Bismillaahi tawakkaltu 'alallaahi wa laa haula wa laa quwwata illaa billaah", "Dengan nama Allah, aku berserah diri kepada Allah. Tidak ada daya dan kekuatan kecuali dengan pertolongan Allah."),
  banding="بِسْمِ اللهِ تَوَكَّلْتُ عَلَى اللهِ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللهِ"),
 doa("Masuk masjid", "Masuk dengan kaki kanan", "HR Muslim",
  ("اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ", "Allahummaftah lii abwaaba rahmatik", "Ya Allah, bukakanlah untukku pintu-pintu rahmat-Mu."), cek=[("muslim", 1652)], banding="اَللّٰهُمَّ افْتَحْ لِيْ اَبْوَابَ رَحْمَتِكَ"),
 doa("Keluar masjid", "Keluar dengan kaki kiri", "HR Muslim",
  ("اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ", "Allahumma innii as-aluka min fadhlik", "Ya Allah, aku meminta kepada-Mu sebagian karunia-Mu."), cek=[("muslim", 1652)], banding="اَللّٰهُمَّ اِنِّى اَسْأَلُكَ مِنْ فَضْلِكَ"),
 doa("Sebelum belajar", "Meminta paham dan hafal", "Ijazah KH Ma'shum Lasem dan KH Abdullah Faqih Langitan",
  ("اللَّهُمَّ ارْزُقْنَا فَهْمَ النَّبِيِّينَ وَحِفْظَ الْمُرْسَلِينَ", "Allahummarzuqnaa fahman nabiyyiina wa hifzhal mursaliin", "Ya Allah, berilah kami pemahaman seperti para nabi, hafalan seperti para rasul,"),
  ("وَإِلْهَامَ الْمَلَائِكَةِ الْمُقَرَّبِينَ بِرَحْمَتِكَ يَا أَرْحَمَ الرَّاحِمِينَ", "wa ilhaamal malaa-ikatil muqarrabiin, birahmatika yaa arhamar raahimiin", "dan ilham seperti para malaikat yang dekat dengan-Mu, dengan rahmat-Mu, wahai Yang Maha Penyayang."),
  banding="اَللّٰهُمَّ ارْزُقْنَا فَهْمَ النَّبِيِّيْنَ وَحِفْظَ الْمُرْسَلِيْنَ وَإِلْهَامَ الْمَلَائِكَةِ الْمُقَرَّبِيْنَ، بِرَحْمَتِكَ يَا أَرْحَمَ الرَّاحِمِيْنَ"),
 doa("Untuk Ayah dan Ibu", "Dibaca setiap selesai shalat", "Bacaan masyhur",
  ("رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا", "Rabbighfir lii wa liwaalidayya warhamhumaa kamaa rabbayaanii shaghiiraa", "Ya Tuhanku, ampunilah aku dan kedua orang tuaku, dan sayangilah keduanya sebagaimana mereka mendidikku waktu kecil."),
  banding="رَبِّ اغْفِرْ لِيْ وَلِوَالِدَيَّ وَارْحَمْهُمَا كَمَا رَبَّيَانِيْ صَغِيْرًا"),
 doa("Doa sapu jagat", "Kebaikan dunia dan akhirat", "QS Al-Baqarah (2): 201",
  (qs(2, 201, "رَبَّنَا"), "Rabbanaa aatinaa fid dun-yaa hasanah, wa fil aakhirati hasanah, wa qinaa 'adzaaban naar", "Ya Tuhan kami, berilah kami kebaikan di dunia dan kebaikan di akhirat, dan jagalah kami dari siksa neraka."),
  banding="رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ"),
 doa("Naik kendaraan", "Baca bismillah, lalu doa ini", "QS Az-Zukhruf (43): 13-14",
  (qs(43, 13, "سُبْحَانَ"), "Subhaanal ladzii sakhkhara lanaa haadzaa wa maa kunnaa lahuu muqriniin", "Mahasuci Allah yang menundukkan kendaraan ini untuk kami, padahal kami tidak mampu menguasainya."),
  (qs(43, 14), "Wa innaa ilaa rabbinaa lamunqalibuun", "Dan sungguh, kepada Tuhan kami, kami akan kembali."),
  banding="سُبْحَانَ الَّذِى سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ"),
 doa("Memakai baju", "Mulai dari tangan kanan", "al-Adzkar Imam an-Nawawi",
  ("اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ خَيْرِهِ وَخَيْرِ مَا هُوَ لَهُ", "Allahumma innii as-aluka min khairihii wa khairi maa huwa lah", "Ya Allah, aku meminta kepada-Mu kebaikan baju ini dan kebaikan kegunaannya."),
  ("وَأَعُوذُ بِكَ مِنْ شَرِّهِ وَشَرِّ مَا هُوَ لَهُ", "Wa a'uudzu bika min syarrihii wa syarri maa huwa lah", "Aku berlindung kepada-Mu dari keburukan baju ini dan keburukan kegunaannya."),
  banding="اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ خَيْرِهِ وَخَيْرِ مَا هُوَ لَهُ ، وَأَعُوْذُ بِكَ مِنْ شَرِّهِ وَشَرِّ مَا هُوَ لَهُ"),
 doa("Bercermin", "Meminta akhlak yang baik", "Maslakul Akhyar Sayid Utsman bin Yahya",
  ("اللَّهُمَّ كَمَا حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي", "Allahumma kamaa hassanta khalqii fahassin khuluqii", "Ya Allah, sebagaimana Engkau membaguskan rupaku, baguskanlah akhlakku."), banding="اَللّٰهُمَّ كَمَا حَسَّنْتَ خَلْقِيْ فَحَسِّنْ خُلُقِيْ"),
 doa("Bersin", "Saling mendoakan", "HR al-Bukhari",
  ("الْحَمْدُ لِلَّهِ", "Alhamdu lillaah", "Segala puji bagi Allah.", "Yang bersin"),
  ("يَرْحَمُكَ اللَّهُ", "Yarhamukallaah", "Semoga Allah menyayangimu.", "Yang mendengar"),
  ("يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ", "Yahdiikumullaahu wa yushlihu baalakum", "Semoga Allah memberi kalian petunjuk dan memperbaiki keadaan kalian.", "Yang bersin menjawab"),
  cek=[("bukhari", 6224)] * 3, banding="الْحَمْدُ لِلهِ يَرْحَمُكَ اللهُ يَهْدِيْكُمُ اللهُ وَيُصْلِحُ بَالَكُمْ"),
 doa("Turun hujan", "Hujan adalah rahmat", "HR al-Bukhari", ("اللَّهُمَّ صَيِّبًا نَافِعًا", "Allahumma shayyiban naafi'aa", "Ya Allah, turunkanlah hujan yang bermanfaat."), banding="اَللّٰهُمَّ صَيِّبًا نَافِعًا"),
 doa("Menjenguk orang sakit", "Mendoakan kesembuhan", "HR at-Tirmidzi",
  ("اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَأْسَ وَاشْفِ أَنْتَ الشَّافِي", "Allahumma rabban naasi adzhibil ba'sa wasyfi antasy syaafii", "Ya Allah, Tuhan manusia, hilangkanlah penyakit ini dan sembuhkanlah. Engkaulah Yang Maha Menyembuhkan."),
  ("لَا شِفَاءَ إِلَّا شِفَاؤُكَ شِفَاءً لَا يُغَادِرُ سَقَمًا", "Laa syifaa-a illaa syifaa-uka syifaa-al laa yughaadiru saqamaa", "Tidak ada kesembuhan kecuali dari-Mu, kesembuhan yang tidak menyisakan sakit."),
  banding="اَللّٰهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَأْسَ، وَاشْفِ أَنْتَ الشَّافِيْ، لَاشِفَاءَ إِلَّا شِفَاؤُكَ شِفَـــاءً لَا يُغَادِرُ سَقَمًا"),
 doa("Sesudah adzan", "Dibaca setelah bershalawat", "Bacaan masyhur",
  ("اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ", "Allahumma rabba haadzihid da'watit taammah, wash shalaatil qaa-imah", "Ya Allah, Tuhan pemilik seruan yang sempurna ini dan shalat yang didirikan,"),
  ("آتِ سَيِّدَنَا مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ وَالشَّرَفَ وَالدَّرَجَةَ الْعَالِيَةَ الرَّفِيعَةَ", "", "berilah junjungan kami Nabi Muhammad wasilah, keutamaan, kemuliaan, dan derajat yang tinggi lagi luhur,"),
  ("وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ إِنَّكَ لَا تُخْلِفُ الْمِيعَادَ", "wab'atshu maqaamam mahmuudanil ladzii wa'adtah, innaka laa tukhliful mii'aad", "dan tempatkanlah beliau di tempat terpuji yang Engkau janjikan. Sungguh, Engkau tidak mengingkari janji."),
  banding="اَللّٰهُمَّ رَبَّ هٰذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ اٰتِ سَيِّدَنَـا مُحَمَّـدًا الْوَسِيْلَةَ وَالْفَضِيْلَةَ وَالشَّرَفَ وَالدَّرَجَةَ الْعَالِيَةَ الرَّفِيْعَةَ وَابْعَثْهُ مَقَامًا مَحْمُوْدًا الَّذِيْ وَعَدْتَهُ إِنَّكَ لَا تُخْلِفُ الْمِيْعَادَ"),
 doa("Berbuka puasa", "Dibaca sesudah berbuka", "HR Abu Dawud, dengan tambahan yang masyhur",
  ("اللَّهُمَّ لَكَ صُمْتُ وَبِكَ آمَنْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ بِرَحْمَتِكَ يَا أَرْحَمَ الرَّاحِمِينَ", "", "Ya Allah, untuk-Mu aku berpuasa, kepada-Mu aku beriman, dan dengan rezeki-Mu aku berbuka, dengan rahmat-Mu, wahai Yang Maha Penyayang di antara semua penyayang."), banding="اَللّٰهُمَّ لَكَ صُمْتُ وَبِكَ آمَنْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ بِرَحْمَتِكَ يَا اَرْحَمَ الرَّاحِمِيْنَ"),
 doa("Pagi dan sore", "Meminta perlindungan, dibaca 3 kali", "HR Abu Dawud dan at-Tirmidzi",
  ("بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَىْءٌ فِي الأَرْضِ وَلاَ فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ", "Bismillaahil ladzii laa yadhurru ma'asmihii syai-un fil ardhi wa laa fis samaa-i wa huwas samii'ul 'aliim", "Dengan nama Allah yang bersama nama-Nya tidak ada sesuatu pun di bumi dan di langit yang membahayakan. Dialah Yang Maha Mendengar, Maha Mengetahui."),
  cek=[("abudawud", 5088)], banding="بِسْمِ اللهِ الَّذِيْ لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيْعُ الْعَلِيْمُ"),
 doa("Penutup majelis", "Selesai belajar atau berkumpul", "HR at-Tirmidzi",
  ("سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ أَنْتَ أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ", "Subhaanakallaahumma wa bihamdika asyhadu allaa ilaaha illaa anta, astaghfiruka wa atuubu ilaik", "Mahasuci Engkau, ya Allah, dan segala puji bagi-Mu. Aku bersaksi tidak ada tuhan selain Engkau. Aku memohon ampun dan bertobat kepada-Mu."),
  cek=[("tirmidhi", 3433)], banding="سُبْحانَكَ اللَّهُمَّ وبِحَمْدِكَ أشْهَدُ أنْ لا إِلهَ إِلاَّ أنْتَ أسْتَغْفِرُكَ وأتُوبُ إِلَيْكَ"),
]
ALQ = "Doa dari Al-Qur'an"
DOA += [
 doa("Minta tambahan ilmu", "Sebelum belajar", "QS Thaha (20) ayat 114, dengan tambahan yang masyhur", (qs(20, 114, "رَبِّ زِدْنِي") + " وَارْزُقْنِي فَهْمًا وَاجْعَلْنِي مِنْ عِبَادِكَ الصَّالِحِينَ", "", "Ya Tuhanku, tambahkanlah ilmu kepadaku, berilah aku pemahaman, dan jadikanlah aku termasuk hamba-hamba-Mu yang saleh.")),
 doa("Supaya lancar berbicara", "Doa Nabi Musa", "QS Thaha (20): 25-28",
  (qs(20, 25, "رَبِّ"), "", "Ya Tuhanku, lapangkanlah dadaku,"), (qs(20, 26), "", "mudahkanlah urusanku,"),
  (qs(20, 27), "", "dan lepaskanlah kekakuan lidahku,"), (qs(20, 28), "", "supaya mereka mengerti perkataanku.")),
 doa("Memohon ampun", "Doa Nabi Adam", "QS Al-A'raf (7): 23", (qs(7, 23, "رَبَّنَا"), "", "Ya Tuhan kami, kami telah menzalimi diri sendiri. Jika Engkau tidak mengampuni dan menyayangi kami, pasti kami termasuk orang yang rugi.")),
 doa("Saat susah", "Doa Nabi Yunus", "QS Al-Anbiya' (21): 87", (qs(21, 87, "لَا إِلَٰهَ", "الظَّالِمِينَ"), "", "Tidak ada tuhan selain Engkau. Mahasuci Engkau. Sungguh, aku termasuk orang yang zalim.")),
 doa("Supaya rajin shalat", "Doa Nabi Ibrahim", "QS Ibrahim (14): 40", (qs(14, 40), "", "Ya Tuhanku, jadikanlah aku dan anak cucuku orang yang tetap mendirikan shalat. Ya Tuhan kami, kabulkanlah doaku.")),
 doa("Supaya hati tetap lurus", ALQ, "QS Ali Imran (3): 8", (qs(3, 8), "", "Ya Tuhan kami, jangan Engkau condongkan hati kami sesudah Engkau beri petunjuk, dan karuniakanlah rahmat kepada kami. Sungguh, Engkau Maha Pemberi.")),
 doa("Untuk keluarga", ALQ, "QS Al-Furqan (25): 74", (qs(25, 74, "رَبَّنَا"), "", "Ya Tuhan kami, karuniakanlah kepada kami pasangan dan keturunan yang menyejukkan hati, dan jadikanlah kami teladan bagi orang yang bertakwa.")),
 doa("Saat takut", "Berserah kepada Allah", "QS Ali Imran (3): 173", (qs(3, 173, "حَسْبُنَا"), "", "Cukuplah Allah bagi kami, dan Dia sebaik-baik pelindung.")),
 doa("Saat kehilangan", "Juga saat mendengar orang meninggal", "QS Al-Baqarah (2): 156", (qs(2, 156, "إِنَّا لِلَّهِ"), "", "Sungguh, kami milik Allah, dan kepada-Nya kami kembali.")),
 doa("Supaya tidak malas", "Berlindung dari sifat lemah", "HR al-Bukhari", ("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْعَجْزِ وَالْكَسَلِ", "", "Ya Allah, aku berlindung kepada-Mu dari sifat lemah dan malas."), cek=[("bukhari", 2823)]),
 doa("Saat marah", "Lalu diam dan duduk", "HR al-Bukhari dan Muslim", ("أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ", "", "Aku berlindung kepada Allah dari setan yang terkutuk."), cek=[("bukhari", 6115)]),
]
for d in DOA:
    if "Adzkar" in d["sumber"]:
        for b in d["baris"]: assert dasar(re.sub("[\u0656\u0657]", "", b["arab"])) in isi_kitab("adzkar").replace("باسم الله", "بسم الله"), d["judul"]

# ---------- Wudhu dan shalat (madzhab Syafi'i) ----------
def safinah(*brs):
    for b in brs: assert dasar(b[0]) in isi_kitab("safinah"), b[0]
    return brs
NIAT = [("Subuh", "الصُّبْحِ رَكْعَتَيْنِ", "sh shubhi rak'ataini", "dua"), ("Zhuhur", "الظُّهْرِ أَرْبَعَ رَكَعَاتٍ", "zh zhuhri arba'a raka'aatin", "empat"),
        ("Ashar", "الْعَصْرِ أَرْبَعَ رَكَعَاتٍ", "l 'ashri arba'a raka'aatin", "empat"), ("Maghrib", "الْمَغْرِبِ ثَلَاثَ رَكَعَاتٍ", "l maghribi tsalaatsa raka'aatin", "tiga"),
        ("Isya", "الْعِشَاءِ أَرْبَعَ رَكَعَاتٍ", "l 'isyaa-i arba'a raka'aatin", "empat")]
SHALAWAT = [("اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ", "Allahumma shalli 'alaa sayyidinaa muhammad, wa 'alaa aali sayyidinaa muhammad", "Ya Allah, limpahkanlah rahmat kepada junjungan kami Nabi Muhammad dan keluarganya,"),
  ("كَمَا صَلَّيْتَ عَلَى سَيِّدِنَا إِبْرَاهِيمَ وَعَلَى آلِ سَيِّدِنَا إِبْرَاهِيمَ", "kamaa shallaita 'alaa sayyidinaa ibraahiim, wa 'alaa aali sayyidinaa ibraahiim", "sebagaimana Engkau merahmati junjungan kami Nabi Ibrahim dan keluarganya."),
  ("وَبَارِكْ عَلَى سَيِّدِنَا مُحَمَّدٍ وَعَلَى آلِ سَيِّدِنَا مُحَمَّدٍ", "Wa baarik 'alaa sayyidinaa muhammad, wa 'alaa aali sayyidinaa muhammad", "Limpahkanlah berkah kepada junjungan kami Nabi Muhammad dan keluarganya,"),
  ("كَمَا بَارَكْتَ عَلَى سَيِّدِنَا إِبْرَاهِيمَ وَعَلَى آلِ سَيِّدِنَا إِبْرَاهِيمَ", "kamaa baarakta 'alaa sayyidinaa ibraahiim, wa 'alaa aali sayyidinaa ibraahiim", "sebagaimana Engkau memberkahi junjungan kami Nabi Ibrahim dan keluarganya."),
  ("فِي الْعَالَمِينَ إِنَّكَ حَمِيدٌ مَجِيدٌ", "Fil 'aalamiina innaka hamiidum majiid", "Di seluruh alam, sungguh Engkau Maha Terpuji lagi Mahamulia.")]
TAHIYAT = [("التَّحِيَّاتُ الْمُبَارَكَاتُ الصَّلَوَاتُ الطَّيِّبَاتُ لِلَّهِ", "Attahiyyaatul mubaarakaatush shalawaatuth thayyibaatu lillaah", "Segala penghormatan yang diberkahi, segala shalawat yang baik, adalah milik Allah."),
  ("السَّلاَمُ عَلَيْكَ أَيُّهَا النَّبِيُّ وَرَحْمَةُ اللَّهِ وَبَرَكَاتُهُ", "Assalaamu 'alaika ayyuhan nabiyyu wa rahmatullaahi wa barakaatuh", "Semoga keselamatan, rahmat Allah, dan berkah-Nya tercurah kepadamu, wahai Nabi."),
  ("السَّلاَمُ عَلَيْنَا وَعَلَى عِبَادِ اللَّهِ الصَّالِحِينَ", "Assalaamu 'alainaa wa 'alaa 'ibaadillaahish shaalihiin", "Semoga keselamatan tercurah kepada kami dan hamba-hamba Allah yang saleh."),
  ("أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ اللَّهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ", "Asyhadu allaa ilaaha illallaah, wa asyhadu anna muhammadar rasuulullaah", "Aku bersaksi tidak ada tuhan selain Allah, dan aku bersaksi Nabi Muhammad utusan Allah.")]
SHALAT = [
 doa("Niat wudhu", "Diniatkan saat membasuh muka", "Amalan madzhab Syafi'i",
  ("نَوَيْتُ الْوُضُوءَ لِرَفْعِ الْحَدَثِ الْأَصْغَرِ فَرْضًا لِلَّهِ تَعَالَى", "Nawaitul wudhuu-a liraf'il hadatsil ashghari fardhal lillaahi ta'aalaa", "Aku niat berwudhu untuk menghilangkan hadas kecil, fardhu karena Allah Ta'ala.")),
 doa("Rukun wudhu", "Enam, harus berurutan", "Safinatun Najah, Syekh Salim bin Sumair al-Hadhrami", *safinah(
  ("النِّيَّةُ", "An-niyyah", "Niat", "1"), ("غَسْلُ الْوَجْهِ", "Ghaslul wajh", "Membasuh muka", "2"), ("غَسْلُ الْيَدَيْنِ مَعَ الْمِرْفَقَيْنِ", "Ghaslul yadaini ma'al mirfaqain", "Membasuh kedua tangan sampai siku", "3"),
  ("مَسْحُ شَيْءٍ مِنَ الرَّأْسِ", "Mas-hu syai-im minar ra's", "Mengusap sebagian kepala", "4"), ("غَسْلُ الرِّجْلَيْنِ مَعَ الْكَعْبَيْنِ", "Ghaslur rijlaini ma'al ka'bain", "Membasuh kedua kaki sampai mata kaki", "5"), ("التَّرْتِيبُ", "At-tartiib", "Berurutan", "6"))),
 doa("Sesudah wudhu", "Menghadap kiblat, tangan diangkat", "HR at-Tirmidzi",
  ("أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ", "Asyhadu allaa ilaaha illallaahu wahdahuu laa syariika lah, wa asyhadu anna muhammadan 'abduhuu wa rasuuluh", "Aku bersaksi tidak ada tuhan selain Allah, Yang Esa, tidak ada sekutu bagi-Nya. Aku bersaksi Nabi Muhammad hamba dan utusan-Nya."),
  ("اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ وَاجْعَلْنِي مِنْ عِبَادِكَ الصَّالِحِينَ", "", "Ya Allah, jadikanlah aku termasuk orang yang bertobat, orang yang bersuci, dan hamba-hamba-Mu yang saleh."), cek=[("tirmidhi", 55)]),
 doa("Rukun shalat", "Tujuh belas", "Safinatun Najah, Syekh Salim bin Sumair al-Hadhrami", *safinah(
  ("النِّيَّةُ", "", "Niat", "1"), ("تَكْبِيرَةُ الْإِحْرَامِ", "", "Takbiratul ihram", "2"), ("الْقِيَامُ عَلَى الْقَادِرِ فِي الْفَرْضِ", "", "Berdiri bagi yang mampu, dalam shalat fardhu", "3"), ("قِرَاءَةُ الْفَاتِحَةِ", "", "Membaca Al-Fatihah", "4"),
  ("الرُّكُوعُ", "", "Rukuk", "5"), ("الطُّمَأْنِينَةُ", "", "Tenang sejenak dalam rukuk", "6"), ("الِاعْتِدَالُ", "", "I'tidal", "7"), ("الطُّمَأْنِينَةُ", "", "Tenang sejenak dalam i'tidal", "8"),
  ("السُّجُودُ مَرَّتَيْنِ", "", "Sujud dua kali", "9"), ("الطُّمَأْنِينَةُ", "", "Tenang sejenak dalam sujud", "10"), ("الْجُلُوسُ بَيْنَ السَّجْدَتَيْنِ", "", "Duduk di antara dua sujud", "11"), ("الطُّمَأْنِينَةُ", "", "Tenang sejenak dalam duduk itu", "12"),
  ("التَّشَهُّدُ الْأَخِيرُ", "", "Tasyahud akhir", "13"), ("الْقُعُودُ", "", "Duduk tasyahud akhir", "14"), ("الصَّلَاةُ عَلَى النَّبِيِّ", "", "Shalawat kepada Nabi", "15"), ("السَّلَامُ", "", "Salam", "16"), ("التَّرْتِيبُ", "", "Berurutan", "17"))),
 doa("Niat shalat lima waktu", "Niat dalam hati saat takbir", "Amalan madzhab Syafi'i",
  *[(f"أُصَلِّي فَرْضَ {a} مُسْتَقْبِلَ الْقِبْلَةِ أَدَاءً لِلَّهِ تَعَالَى", f"Ushallii fardha{l} mustaqbilal qiblati adaa-al lillaahi ta'aalaa", f"Aku niat shalat fardhu {n} {r} rakaat, menghadap kiblat, pada waktunya, karena Allah Ta'ala.", n) for n, a, l, r in NIAT]),
 doa("Takbir dan iftitah", "Rakaat pertama, sebelum Al-Fatihah", "HR Muslim",
  ("اللَّهُ أَكْبَرُ كَبِيرًا وَالْحَمْدُ لِلَّهِ كَثِيرًا وَسُبْحَانَ اللَّهِ بُكْرَةً وَأَصِيلاً", "Allaahu akbaru kabiiraa, wal hamdu lillaahi katsiiraa, wa subhaanallaahi bukrataw wa ashiilaa", "Allah Mahabesar dengan segala kebesaran, segala puji yang banyak bagi Allah, Mahasuci Allah pagi dan petang."),
  ("إِنِّي وَجَّهْتُ وَجْهِيَ لِلَّذِي فَطَرَ السَّمَوَاتِ وَالأَرْضَ حَنِيفًا", "Inni wajjahtu wajhiya lilladzii fatharas samaawaati wal ardha haniifaa", "Sungguh, kuhadapkan wajahku kepada Allah yang menciptakan langit dan bumi, dengan lurus,"),
  ("مُسْلِمًا وَمَا أَنَا مِنَ الْمُشْرِكِينَ", "muslimaw wa maa ana minal musyrikiin", "sebagai muslim, dan aku bukan orang yang menyekutukan Allah."),
  ("إِنَّ صَلاَتِي وَنُسُكِي وَمَحْيَاىَ وَمَمَاتِي لِلَّهِ رَبِّ الْعَالَمِينَ", "Inna shalaatii wa nusukii wa mahyaaya wa mamaatii lillaahi rabbil 'aalamiin", "Sungguh shalatku, ibadahku, hidupku, dan matiku hanya untuk Allah, Tuhan semesta alam."),
  ("لاَ شَرِيكَ لَهُ وَبِذَلِكَ أُمِرْتُ وَأَنَا مِنَ الْمُسْلِمِينَ", "Laa syariika lahuu wa bidzaalika umirtu wa ana minal muslimiin", "Tidak ada sekutu bagi-Nya. Untuk itulah aku diperintah, dan aku termasuk orang muslim."),
  cek=[("muslim", 1358), None, ("abudawud", 760), ("muslim", 1812), ("muslim", 1812)], isi="Sesudah iftitah, baca ta'awudz, Al-Fatihah, lalu surat pendek."),
 doa("Rukuk", "Dibaca 3 kali", "HR Abu Dawud", ("سُبْحَانَ رَبِّيَ الْعَظِيمِ وَبِحَمْدِهِ", "Subhaana rabbiyal 'azhiimi wa bihamdih", "Mahasuci Tuhanku Yang Mahaagung, dan segala puji bagi-Nya."), cek=[("abudawud", 870)]),
 doa("I'tidal", "Bangun dari rukuk", "HR Muslim",
  ("سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ", "Sami'allaahu liman hamidah", "Allah mendengar orang yang memuji-Nya.", "Saat bangun"),
  ("رَبَّنَا لَكَ الْحَمْدُ مِلْءَ السَّمَوَاتِ وَمِلْءَ الأَرْضِ وَمِلْءَ مَا شِئْتَ مِنْ شَىْءٍ بَعْدُ", "Rabbanaa lakal hamdu mil-as samaawaati wa mil-al ardhi wa mil-a maa syi'ta min syai-im ba'd", "Ya Tuhan kami, bagi-Mu segala puji sepenuh langit, sepenuh bumi, dan sepenuh apa saja yang Engkau kehendaki sesudahnya.", "Setelah tegak"), cek=[("bukhari", 722), ("muslim", 1067)]),
 doa("Sujud", "Dibaca 3 kali", "HR Abu Dawud", ("سُبْحَانَ رَبِّيَ الأَعْلَى وَبِحَمْدِهِ", "Subhaana rabbiyal a'laa wa bihamdih", "Mahasuci Tuhanku Yang Mahatinggi, dan segala puji bagi-Nya."), cek=[("abudawud", 870)]),
 doa("Duduk di antara dua sujud", "Duduk iftirasy", "Bersumber dari HR at-Tirmidzi; bacaan lengkap yang masyhur",
  ("رَبِّ اغْفِرْ لِي وَارْحَمْنِي وَاجْبُرْنِي وَارْفَعْنِي", "Rabbighfir lii, warhamnii, wajburnii, warfa'nii", "Ya Tuhanku, ampunilah aku, sayangilah aku, cukupkanlah kekuranganku, angkatlah derajatku,"),
  ("وَارْزُقْنِي وَاهْدِنِي وَعَافِنِي وَاعْفُ عَنِّي", "warzuqnii, wahdinii, wa 'aafinii, wa'fu 'annii", "berilah aku rezeki, tunjukilah aku, sehatkanlah aku, dan maafkanlah aku.")),
 doa("Tasyahud awal", "Rakaat kedua", "HR Muslim dari Ibnu Abbas", *TAHIYAT, ("اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ", "Allahumma shalli 'alaa sayyidinaa muhammad", "Ya Allah, limpahkanlah rahmat kepada junjungan kami Nabi Muhammad."), cek=[("muslim", 902)] * 4),
 doa("Tasyahud akhir", "Rakaat terakhir", "HR Muslim dari Ibnu Abbas; shalawat Ibrahimiyah yang masyhur", *TAHIYAT, *SHALAWAT, cek=[("muslim", 902)] * 4),
 doa("Doa qunut", "I'tidal rakaat kedua shalat Subuh", "HR Abu Dawud dan at-Tirmidzi; bacaan lengkap yang masyhur",
  ("اللَّهُمَّ اهْدِنِي فِيمَنْ هَدَيْتَ وَعَافِنِي فِيمَنْ عَافَيْتَ", "Allahummahdinii fiiman hadait, wa 'aafinii fiiman 'aafait", "Ya Allah, tunjukilah aku bersama orang yang Engkau tunjuki, sehatkanlah aku bersama orang yang Engkau sehatkan,"),
  ("وَتَوَلَّنِي فِيمَنْ تَوَلَّيْتَ وَبَارِكْ لِي فِيمَا أَعْطَيْتَ", "wa tawallanii fiiman tawallait, wa baarik lii fiimaa a'thait", "lindungilah aku bersama orang yang Engkau lindungi, berkahilah apa yang Engkau berikan kepadaku,"),
  ("وَقِنِي شَرَّ مَا قَضَيْتَ فَإِنَّكَ تَقْضِي وَلاَ يُقْضَى عَلَيْكَ", "wa qinii syarra maa qadhait, fa innaka taqdhii wa laa yuqdhaa 'alaik", "jagalah aku dari buruknya ketetapan-Mu. Engkaulah yang menetapkan, dan tidak ada yang menetapkan atas-Mu."),
  ("وَإِنَّهُ لاَ يَذِلُّ مَنْ وَالَيْتَ وَلاَ يَعِزُّ مَنْ عَادَيْتَ", "Wa innahuu laa yadzillu maw waalait, wa laa ya'izzu man 'aadait", "Tidak akan hina orang yang Engkau tolong, dan tidak akan mulia orang yang Engkau musuhi."),
  ("تَبَارَكْتَ رَبَّنَا وَتَعَالَيْتَ", "Tabaarakta rabbanaa wa ta'aalait", "Mahaberkah Engkau, ya Tuhan kami, dan Mahatinggi."),
  ("فَلَكَ الْحَمْدُ عَلَى مَا قَضَيْتَ أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ", "Falakal hamdu 'alaa maa qadhait, astaghfiruka wa atuubu ilaik", "Segala puji bagi-Mu atas apa yang Engkau tetapkan. Aku memohon ampun dan bertobat kepada-Mu."),
  ("وَصَلَّى اللَّهُ عَلَى سَيِّدِنَا مُحَمَّدٍ النَّبِيِّ الْأُمِّيِّ وَعَلَى آلِهِ وَصَحْبِهِ وَبَارَكَ وَسَلَّمَ", "Wa shallallaahu 'alaa sayyidinaa muhammadinin nabiyyil ummiyyi wa 'alaa aalihii wa shahbihii wa baaraka wa sallam", "Semoga Allah melimpahkan rahmat, berkah, dan keselamatan kepada junjungan kami Nabi Muhammad, Nabi yang ummi, keluarga, dan sahabatnya."),
  cek=[("abudawud", 1425)] * 2 + [("tirmidhi", 464)] + [("abudawud", 1425)] * 2),
 doa("Salam", "Menoleh ke kanan, lalu ke kiri", "HR Abu Dawud", ("السَّلاَمُ عَلَيْكُمْ وَرَحْمَةُ اللَّهِ", "Assalaamu 'alaikum wa rahmatullaah", "Semoga keselamatan dan rahmat Allah tercurah kepada kalian."), cek=[("abudawud", 996)]),
]

# ---------- Asmaul Husna ----------
t = rapi(isi_hadis("tirmidhi", 3507)); t = t[t.index(rapi("الرَّحْمَنُ الرَّحِيمُ")):]; t = t[:t.index(rapi("الصَّبُورُ")) + len("الصَّبُورُ")]
t = t.replace("مَالِكُ ", "مَالِكُ_").replace("ذُو ", "ذُو_").replace("لِ وَ", "لِ_وَ")
nama = ["اللَّهُ"] + [x.replace("_", " ") for x in t.split()]
ARTI = """Allaah|Allah
Ar-Rahmaan|Maha Pengasih
Ar-Rahiim|Maha Penyayang
Al-Malik|Maharaja
Al-Qudduus|Mahasuci
As-Salaam|Pemberi keselamatan
Al-Mu'min|Pemberi rasa aman
Al-Muhaimin|Maha Mengawasi
Al-'Aziiz|Mahaperkasa
Al-Jabbaar|Kehendak-Nya pasti terjadi
Al-Mutakabbir|Pemilik kebesaran
Al-Khaaliq|Maha Pencipta
Al-Baari'|Mengadakan dari tiada
Al-Mushawwir|Pembentuk rupa
Al-Ghaffaar|Maha Pengampun
Al-Qahhaar|Maha Menundukkan
Al-Wahhaab|Maha Pemberi
Ar-Razzaaq|Pemberi rezeki
Al-Fattaah|Maha Pembuka
Al-'Aliim|Maha Mengetahui
Al-Qaabidh|Yang menyempitkan
Al-Baasith|Yang melapangkan
Al-Khaafidh|Yang merendahkan
Ar-Raafi'|Yang meninggikan
Al-Mu'izz|Yang memuliakan
Al-Mudzill|Yang menghinakan
As-Samii'|Maha Mendengar
Al-Bashiir|Maha Melihat
Al-Hakam|Maha Memutuskan
Al-'Adl|Mahaadil
Al-Lathiif|Mahalembut
Al-Khabiir|Mahateliti
Al-Haliim|Maha Penyantun
Al-'Azhiim|Mahaagung
Al-Ghafuur|Maha Pengampun
Asy-Syakuur|Pembalas kebaikan
Al-'Aliyy|Mahatinggi
Al-Kabiir|Mahabesar
Al-Hafiizh|Maha Menjaga
Al-Muqiit|Pemberi kecukupan
Al-Hasiib|Pembuat perhitungan
Al-Jaliil|Mahaluhur
Al-Kariim|Mahamulia
Ar-Raqiib|Maha Mengawasi
Al-Mujiib|Yang mengabulkan doa
Al-Waasi'|Mahaluas
Al-Hakiim|Mahabijaksana
Al-Waduud|Maha Mencintai
Al-Majiid|Mahamulia
Al-Baa'its|Yang membangkitkan
Asy-Syahiid|Maha Menyaksikan
Al-Haqq|Mahabenar
Al-Wakiil|Tempat berserah diri
Al-Qawiyy|Mahakuat
Al-Matiin|Mahakokoh
Al-Waliyy|Maha Melindungi
Al-Hamiid|Maha Terpuji
Al-Muhshii|Maha Menghitung
Al-Mubdi'|Yang memulai
Al-Mu'iid|Yang mengembalikan
Al-Muhyii|Yang menghidupkan
Al-Mumiit|Yang mematikan
Al-Hayy|Mahahidup
Al-Qayyuum|Maha Berdiri Sendiri
Al-Waajid|Mahakaya
Al-Maajid|Mahamulia
Al-Waahid|Maha Esa
Ash-Shamad|Tempat meminta
Al-Qaadir|Mahakuasa
Al-Muqtadir|Maha Berkuasa
Al-Muqaddim|Yang mendahulukan
Al-Mu'akhkhir|Yang mengakhirkan
Al-Awwal|Yang Pertama
Al-Aakhir|Yang Terakhir
Azh-Zhaahir|Yang Nyata
Al-Baathin|Yang Tersembunyi
Al-Waalii|Yang memerintah
Al-Muta'aalii|Mahatinggi
Al-Barr|Maha Melimpahkan Kebaikan
At-Tawwaab|Penerima tobat
Al-Muntaqim|Pembalas kejahatan
Al-'Afuww|Maha Pemaaf
Ar-Ra-uuf|Maha Belas Kasih
Maalikul Mulk|Pemilik kerajaan
Dzul Jalaali wal Ikraam|Pemilik keagungan dan kemuliaan
Al-Muqsith|Mahaadil
Al-Jaami'|Yang mengumpulkan
Al-Ghaniyy|Mahakaya
Al-Mughnii|Pemberi kekayaan
Al-Maani'|Yang mencegah
Adh-Dhaarr|Yang memberi mudarat
An-Naafi'|Yang memberi manfaat
An-Nuur|Pemberi cahaya
Al-Haadii|Pemberi petunjuk
Al-Badii'|Pencipta tanpa contoh
Al-Baaqii|Mahakekal
Al-Waarits|Yang mewarisi
Ar-Rasyiid|Yang memberi bimbingan
Ash-Shabuur|Mahasabar""".split("\n")
assert len(nama) == len(ARTI) == 99, (len(nama), len(ARTI))
asma = [baris(n.replace("حْمَنُ", "حْمَٰنُ").replace(rapi("الْحَىُّ"), rapi("الْحَيُّ")).replace("ءُوف", "ءُوْف"), *a.split("|"), str(i)) for i, (n, a) in enumerate(zip(nama, ARTI), 1)]
ASMA = [dict(judul=f"Nama {i + 1} sampai {i + 9}", sub="9 nama Allah", isi="", sumber="HR at-Tirmidzi", baris=asma[i:i + 9]) for i in range(0, 99, 9)]

ULAMA_PILIHAN = ("وَيَنْبَغِي أَنْ يُحَافِظَ عَلَى قِرَاءَةِ يس وَالْوَاقِعَةِ وَتَبَارَكَ الْمُلْكُ", "Hendaklah menjaga bacaan surat Yasin, Al-Waqi'ah, dan Tabarak (Al-Mulk).", "Imam an-Nawawi, at-Tibyan fi Adab Hamalat al-Qur'an")
ULAMA_DZIKIR = ("كُلُّ عَامِلٍ لِلَّهِ تَعَالَى بِطَاعَةٍ فَهُوَ ذَاكِرٌ لِلَّهِ تَعَالَى", "Setiap orang yang beramal taat karena Allah, ia sedang berdzikir kepada Allah.", "Imam an-Nawawi, al-Adzkar")
ULAMA_HADITS = ("وَيَنْبَغِي لِكُلِّ رَاغِبٍ فِي الْآخِرَةِ أَنْ يَعْرِفَ هَذِهِ الْأَحَادِيثَ", "Setiap orang yang menginginkan akhirat hendaknya mengenal hadits-hadits ini.", "Imam an-Nawawi, al-Arba'in an-Nawawiyyah")

# ---------- Untuk pendamping: perkataan ulama, dicocokkan dengan naskah kitabnya ----------
def ulama(kunci, arab, arti, sumber):
    # Naskah digital Ihya' (3/72) tertulis "والصبيان أمانة"; kata gantinya tunggal, dan cetakan lain menulis "والصبي".
    assert dasar(arab) in isi_kitab(kunci).replace("الصبيان امانه", "الصبي امانه"), arab
    return dict(arab=rapi(arab), arti=arti, sumber=sumber)

# ---------- Dzikir dan shalawat ----------
DZIKIR = [
 doa("Istighfar", "Sesudah shalat, 3 kali", "HR at-Tirmidzi", ("أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لاَ إِلَهَ إِلاَّ هُوَ الْحَيُّ الْقَيُّومُ وَأَتُوبُ إِلَيْهِ", "", "Aku memohon ampun kepada Allah Yang Mahaagung, yang tidak ada tuhan selain Dia, Yang Mahahidup lagi Maha Berdiri Sendiri, dan aku bertobat kepada-Nya."), cek=[("tirmidhi", 3397)]),
 doa("Memohon keselamatan", "Sesudah istighfar", "HR Muslim, dengan tambahan yang masyhur (sebagiannya di Ihya' Ulumiddin)", ("اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ وَإِلَيْكَ يَعُودُ السَّلَامُ فَحَيِّنَا رَبَّنَا بِالسَّلَامِ وَأَدْخِلْنَا الْجَنَّةَ دَارَ السَّلَامِ تَبَارَكْتَ رَبَّنَا وَتَعَالَيْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ", "", "Ya Allah, Engkau Mahasejahtera, dari-Mu kesejahteraan, dan kepada-Mu kesejahteraan kembali. Hidupkanlah kami, ya Tuhan kami, dengan kesejahteraan, dan masukkanlah kami ke surga, negeri kesejahteraan. Mahasuci dan Mahatinggi Engkau, ya Tuhan kami, wahai Pemilik keagungan dan kemuliaan.")),
 doa("Tasbih, tahmid, takbir", "Masing-masing 33 kali", "HR Muslim",
  ("سُبْحَانَ اللَّهِ", "", "Mahasuci Allah.", "33 kali"), ("الْحَمْدُ لِلَّهِ", "", "Segala puji bagi Allah.", "33 kali"), ("اللَّهُ أَكْبَرُ", "", "Allah Mahabesar.", "33 kali")),
 doa("Penutup tasbih", "Menggenapkan seratus", "HR Muslim, dengan tambahan dari riwayat at-Tirmidzi", ("لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ يُحْيِي وَيُمِيتُ وَهُوَ عَلَى كُلِّ شَىْءٍ قَدِيرٌ", "", "Tidak ada tuhan selain Allah Yang Esa, tidak ada sekutu bagi-Nya. Milik-Nya kerajaan dan segala puji. Dia menghidupkan dan mematikan, dan Dia Mahakuasa atas segala sesuatu."), cek=[("tirmidhi", 3474)]),
 doa("Supaya pandai berdzikir", "Sesudah shalat", "HR Abu Dawud", ("اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", "", "Ya Allah, tolonglah aku untuk mengingat-Mu, bersyukur kepada-Mu, dan beribadah dengan baik kepada-Mu."), cek=[("abudawud", 1522)]),
 doa("Kalimat thayyibah", "Diucapkan sehari-hari", "Amalan sehari-hari",
  ("بِسْمِ اللَّهِ", "", "Dengan nama Allah.", "Memulai pekerjaan"), ("الْحَمْدُ لِلَّهِ", "", "Segala puji bagi Allah.", "Mendapat nikmat"),
  ("سُبْحَانَ اللَّهِ", "", "Mahasuci Allah.", "Saat kagum"), (qs(18, 39, "مَا شَاءَ اللَّهُ", "إِلَّا بِاللَّهِ"), "", "Inilah kehendak Allah. Tidak ada kekuatan kecuali dengan pertolongan Allah.", "Melihat yang indah"),
  ("أَسْتَغْفِرُ اللَّهَ", "", "Aku memohon ampun kepada Allah.", "Berbuat salah"), ("إِنْ شَاءَ اللَّهُ", "", "Jika Allah menghendaki.", "Berjanji")),
 doa("Dua kalimat ringan", "Ringan di lisan, berat di timbangan", "HR al-Bukhari dan Muslim", ("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ سُبْحَانَ اللَّهِ الْعَظِيمِ", "", "Mahasuci Allah dan segala puji bagi-Nya. Mahasuci Allah Yang Mahaagung."), cek=[("muslim", 6846)]),
 doa("Shalawat", "Dibaca sebanyak-banyaknya", "Amalan sehari-hari", SHALAWAT[0]),
 doa("Dzikir pagi", "Dibaca sesudah Subuh", "HR at-Tirmidzi", ("اللَّهُمَّ بِكَ أَصْبَحْنَا وَبِكَ أَمْسَيْنَا وَبِكَ نَحْيَا وَبِكَ نَمُوتُ", "", "Ya Allah, dengan-Mu kami memasuki pagi dan sore, dengan-Mu kami hidup, dan dengan-Mu kami mati."), cek=[("tirmidhi", 3391)]),
 doa("Sayyidul istighfar", "Istighfar paling utama", "HR al-Bukhari",
  ("اللَّهُمَّ أَنْتَ رَبِّي لاَ إِلَهَ إِلاَّ أَنْتَ خَلَقْتَنِي وَأَنَا عَبْدُكَ", "", "Ya Allah, Engkau Tuhanku. Tidak ada tuhan selain Engkau. Engkau menciptakanku dan aku hamba-Mu."),
  ("وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ", "", "Aku memegang janji kepada-Mu semampuku."),
  ("أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ", "", "Aku berlindung kepada-Mu dari keburukan perbuatanku."),
  ("أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَىَّ وَأَبُوءُ بِذَنْبِي", "", "Aku mengakui nikmat-Mu kepadaku, dan aku mengakui dosaku."),
  ("فَاغْفِرْ لِي فَإِنَّهُ لاَ يَغْفِرُ الذُّنُوبَ إِلاَّ أَنْتَ", "", "Maka ampunilah aku, karena tidak ada yang mengampuni dosa selain Engkau."), cek=[("bukhari", 6306)] * 3 + [None, ("bukhari", 6306)]),
]
# "Wa abuu-u bidzanbii" tanpa "laka": al-Adzkar an-Nawawi (naskah yang disyarah Ibnu 'Allan, al-Futuhat ar-Rabbaniyyah 3/81) dan HR Abu Dawud 5070.
# Sebagian cetakan al-Adzkar dan HR al-Bukhari 6306 memakai "laka"; keduanya sah.

# ---------- Tajwid: contoh diambil dari Al-Qur'an ----------
SEMUA_AYAT = " | ".join(rapi(re.sub(" +", " ", re.sub("[\u06D6-\u06ED]", "", t))) for t in ayat.values())
def tajwid(judul, sub, isi, huruf, *contoh):
    for c in contoh: assert re.search(f"(?:^|[ |]){re.escape(rapi(c[0]))}(?:$|[ |])", SEMUA_AYAT), (judul, c[0])
    return dict(judul=judul, sub=sub, isi=isi, sumber="Tuhfatul Athfal", baris=([baris(huruf, label="Huruf")] if huruf else []) + [baris(c[0], arti=c[1]) for c in contoh])
TAJWID = [
 tajwid("Izhar", "Nun mati dibaca jelas", "Nun mati atau tanwin bertemu salah satu dari enam huruf ini dibaca jelas, tanpa dengung.", "ء ه ع ح غ خ",
  ("مَنْ آمَنَ", "Nun mati bertemu hamzah"), ("مِنْ خَوْفٍ", "Nun mati bertemu kha"), ("نَارٌ حَامِيَةٌ", "Tanwin bertemu ha")),
 tajwid("Idgham bighunnah", "Melebur dengan dengung", "Nun mati atau tanwin masuk ke huruf berikutnya sambil berdengung dua ketukan.", "ي ن م و",
  ("مَنْ يَقُولُ", "Bertemu ya"), ("مِنْ نِعْمَةٍ", "Bertemu nun"), ("مِنْ مَسَدٍ", "Bertemu mim"), ("لَهَبٍ وَتَبَّ", "Bertemu wawu")),
 tajwid("Idgham bilaghunnah", "Melebur tanpa dengung", "Nun mati atau tanwin masuk ke huruf lam atau ra, tanpa dengung.", "ل ر", ("مِنْ رَبِّهِمْ", "Bertemu ra"), ("وَيْلٌ لِكُلِّ", "Bertemu lam"), ("هُمَزَةٍ لُمَزَةٍ", "Bertemu lam")),
 tajwid("Iqlab", "Nun mati menjadi mim", "Nun mati atau tanwin bertemu ba berubah menjadi bunyi mim yang berdengung.", "ب", ("مِنْ بَعْدِ", "Dibaca seperti mim"), ("سَمِيعًا بَصِيرًا", "Tanwin bertemu ba")),
 tajwid("Ikhfa", "Nun mati dibaca samar", "Nun mati atau tanwin bertemu lima belas huruf ini dibaca samar sambil berdengung dua ketukan.", "ت ث ج د ذ ز س ش ص ض ط ظ ف ق ك",
  ("مِنْ قَبْلِ", "Bertemu qaf"), ("مِنْ شَرِّ", "Bertemu syin"), ("أَنْتَ", "Dalam satu kata"), ("حُبًّا جَمًّا", "Tanwin bertemu jim")),
 tajwid("Ghunnah", "Nun dan mim bertasydid", "Nun atau mim yang bertasydid didengungkan dua ketukan.", "نّ مّ", ("إِنَّ", "Nun bertasydid"), ("ثُمَّ", "Mim bertasydid"), ("النَّاسِ", "Nun bertasydid")),
 tajwid("Ikhfa syafawi", "Mim mati bertemu ba", "Bibir hampir rapat, dibaca samar sambil berdengung.", "ب", ("تَرْمِيهِمْ بِحِجَارَةٍ", "Mim mati bertemu ba"), ("هُمْ بِالسَّاهِرَةِ", "Mim mati bertemu ba")),
 tajwid("Idgham mimi", "Mim mati bertemu mim", "Dua mim menjadi satu dengan dengung.", "م", ("عَلَيْهِمْ مُؤْصَدَةٌ", "Mim bertemu mim"), ("لَهُمْ مَا", "Mim bertemu mim")),
 tajwid("Izhar syafawi", "Mim mati dibaca jelas", "Mim mati bertemu huruf selain mim dan ba dibaca jelas. Hati-hati saat bertemu wawu dan fa.", "", ("لَكُمْ دِينُكُمْ", "Bertemu dal"), ("هُمْ فِيهَا", "Bertemu fa"), ("أَلَمْ تَرَ", "Bertemu ta")),
 tajwid("Alif lam qamariyah", "Bunyi l terdengar", "Alif lam bertemu empat belas huruf ini dibaca jelas.", "ا ب غ ح ج ك و خ ف ع ق ي م ه", ("الْقَمَرَ", "Bertemu qaf"), ("الْفَلَقِ", "Bertemu fa"), ("الْكَوْثَرَ", "Bertemu kaf")),
 tajwid("Alif lam syamsiyah", "Bunyi l melebur", "Alif lam bertemu empat belas huruf ini masuk ke huruf sesudahnya.", "ط ث ص ر ت ض ذ ن د س ظ ز ش ل", ("الشَّمْسُ", "Bertemu syin"), ("النَّاسِ", "Bertemu nun"), ("الصَّمَدُ", "Bertemu shad")),
 tajwid("Qalqalah", "Huruf yang memantul", "Lima huruf ini dipantulkan saat mati. Pantulannya lebih kuat bila di akhir bacaan.", "ب ج د ط ق", ("يَجْعَلْ", "Di tengah: pantulan ringan"), ("أَطْعَمَهُمْ", "Di tengah: pantulan ringan"), ("الْفَلَقِ", "Saat berhenti: pantulan kuat"), ("أَحَدٌ", "Saat berhenti: pantulan kuat")),
 tajwid("Mad thabi'i", "Panjang dua ketukan", "Fathah diikuti alif, kasrah diikuti ya mati, dan dhammah diikuti wawu mati.", "ا ي و", ("قَالَ", "Panjang aa"), ("قِيلَ", "Panjang ii"), ("يَقُولُ", "Panjang uu")),
 tajwid("Mad wajib muttashil", "Bertemu hamzah dalam satu kata", "Ditarik empat atau lima ketukan. Tandanya layar tipis.", "", ("جَاءَ", "Hamzah di kata yang sama"), ("السَّمَاءِ", "Hamzah di kata yang sama"), ("سِيءَ", "Hamzah di kata yang sama")),
 tajwid("Mad jaiz munfashil", "Bertemu hamzah di kata berikutnya", "Boleh ditarik dua, empat, atau lima ketukan, asalkan sama dari awal sampai akhir. Tandanya layar tipis: di Naqsya empat atau lima ketukan.", "", ("إِنَّا أَعْطَيْنَاكَ", "Hamzah di kata sesudahnya"), ("يَا أَيُّهَا", "Hamzah di kata sesudahnya"), ("وَمَا أَدْرَاكَ", "Hamzah di kata sesudahnya")),
 tajwid("Mad 'aridh lissukun", "Berhenti di akhir ayat", "Bacaan panjang yang hurufnya menjadi mati karena berhenti. Boleh dua, empat, atau enam ketukan.", "", ("الْعَالَمِينَ", "Saat berhenti"), ("نَسْتَعِينُ", "Saat berhenti"), ("الْمُفْلِحُونَ", "Saat berhenti")),
 tajwid("Mad lazim", "Panjang enam ketukan", "Bacaan panjang bertemu huruf mati atau bertasydid dalam satu kata. Tandanya layar tebal.", "", ("الضَّالِّينَ", "Bertemu tasydid"), ("الْحَاقَّةُ", "Bertemu tasydid"), ("الطَّامَّةُ", "Bertemu tasydid")),
 tajwid("Mad 'iwadh", "Tanwin fathah saat berhenti", "Bunyi an berubah menjadi aa dua ketukan. Ta marbuthah tidak termasuk.", "", ("أَفْوَاجًا", "Saat berhenti, akhirnya dibaca panjang"), ("تَوَّابًا", "Saat berhenti, akhirnya dibaca panjang")),
 tajwid("Lafaz Allah", "Tebal atau tipis", "Tebal sesudah fathah atau dhammah, tipis sesudah kasrah.", "", ("هُوَ اللَّهُ", "Tebal"), ("نَصْرُ اللَّهِ", "Tebal"), ("بِسْمِ اللَّهِ", "Tipis")),
 tajwid("Huruf ra", "Tebal atau tipis", "Ra berharakat fathah atau dhammah dibaca tebal. Ra berharakat kasrah dibaca tipis.", "ر", ("رَبِّ", "Tebal"), ("رُدُّوا", "Tebal"), ("رِجَالٌ", "Tipis")),
]

# ---------- Aqidah ----------
rapat = lambda t: dasar(t).replace(" ", "")
def aqidah(judul, sub, kunci, *brs, isi="", nomor=1, sumber="Matan Sanusiyyah"):
    for b in brs:
        if kunci: assert rapat(b[0]) in rapat(isi_kitab(kunci)) or len(b) > 2, (judul, b[0])
    return dict(judul=judul, sub=sub, isi=isi, sumber=sumber, baris=[baris(b[0], arti=b[1], label=str(i)) for i, b in enumerate(brs, nomor)])
NABI = """آدَمُ Adam|إِدْرِيسُ Idris|نُوحٌ Nuh|هُودٌ Hud|صَالِحٌ Shalih|إِبْرَاهِيمُ Ibrahim|لُوطٌ Luth|إِسْمَاعِيلُ Ismail|إِسْحَاقُ Ishaq|يَعْقُوبُ Ya'qub|يُوسُفُ Yusuf|أَيُّوبُ Ayyub|شُعَيْبٌ Syu'aib|مُوسَىٰ Musa|هَارُونُ Harun|ذُو_الْكِفْلِ Dzulkifli|دَاوُودُ Dawud|سُلَيْمَانُ Sulaiman|إِلْيَاسُ Ilyas|الْيَسَعُ Ilyasa'|يُونُسُ Yunus|زَكَرِيَّا Zakariya|يَحْيَىٰ Yahya|عِيسَىٰ Isa|مُحَمَّدٌ Muhammad""".split("|")
nabi = [(a.replace("_", " "), "Nabi " + b) for a, b in (x.split(" ") for x in NABI)]; assert len(nabi) == 25
teks_quran = " ".join(dasar(t) for t in ayat.values())
for a, b in nabi: assert dasar(a).replace("ذو ", "") in teks_quran, b
X = True  # nama yang memang tidak ada di matan rujukannya
GHAZALI = "تَعَالَى عَنْ أَنْ يَحْوِيَهُ مَكَانٌ كَمَا تَقَدَّسَ عَنْ أَنْ يَحُدَّهُ زَمَانٌ بَلْ كَانَ قَبْلَ أَنْ خَلَقَ الزَّمَانَ وَالْمَكَانَ وَهُوَ الْآنَ عَلَى مَا عَلَيْهِ كَانَ"
assert dasar(GHAZALI) in isi_kitab("ihya")
# Aqidah Ahlussunnah wal Jama'ah: Asy'ariyah dan Maturidiyah, lewat Aqaid Lima Puluh.
AQIDAH = [
 aqidah("Rukun Islam", "Lima", "safinah", ("شَهَادَةُ أَنْ لَا إِلَٰهَ إِلَّا اللَّهُ وَأَنَّ مُحَمَّدًا رَسُولُ اللَّهِ", "Mengucapkan dua kalimat syahadat", X), ("إِقَامُ الصَّلَاةِ", "Mendirikan shalat"), ("إِيتَاءُ الزَّكَاةِ", "Menunaikan zakat"), ("صَوْمُ رَمَضَانَ", "Berpuasa Ramadhan"), ("حَجُّ الْبَيْتِ", "Berhaji ke Baitullah bagi yang mampu"), sumber="Safinatun Najah"),
 aqidah("Rukun iman", "Enam", None, ("الْإِيمَانُ بِاللَّهِ", "Beriman kepada Allah"), ("وَمَلَائِكَتِهِ", "Beriman kepada malaikat-Nya"), ("وَكُتُبِهِ", "Beriman kepada kitab-kitab-Nya"), ("وَرُسُلِهِ", "Beriman kepada rasul-rasul-Nya"), ("وَالْيَوْمِ الْآخِرِ", "Beriman kepada hari akhir"), ("وَالْقَدَرِ خَيْرِهِ وَشَرِّهِ", "Beriman kepada takdir baik dan buruk"), sumber="Safinatun Najah; HR Muslim"),
 doa("Dua kalimat syahadat", "Pintu masuk Islam", "Safinatun Najah", TAHIYAT[3], isi="Arti la ilaha illallah: tidak ada yang berhak disembah kecuali Allah."),
 aqidah("Imam aqidah kita", "Ahlussunnah wal Jama'ah", None, ("الْإِمَامُ أَبُو الْحَسَنِ الْأَشْعَرِيُّ", "Imam Abul Hasan al-Asy'ari"), ("الْإِمَامُ أَبُو مَنْصُورٍ الْمَاتُرِيدِيُّ", "Imam Abu Manshur al-Maturidi"), isi="Dalam aqidah, kita mengikuti dua imam ini.", sumber="Rumusan masyhur"),
 aqidah("Empat madzhab fiqih", "Kita bermadzhab Syafi'i", None, ("الْإِمَامُ أَبُو حَنِيفَةَ", "Imam Abu Hanifah"), ("الْإِمَامُ مَالِكٌ", "Imam Malik"), ("الْإِمَامُ الشَّافِعِيُّ", "Imam asy-Syafi'i"), ("الْإِمَامُ أَحْمَدُ بْنُ حَنْبَلٍ", "Imam Ahmad bin Hanbal"), isi="Dalam fiqih, kita mengikuti salah satu dari empat madzhab.", sumber="Rumusan masyhur"),
 aqidah("Imam tasawuf", "Belajar membersihkan hati", None, ("الْإِمَامُ الْجُنَيْدُ الْبَغْدَادِيُّ", "Imam al-Junaid al-Baghdadi"), ("الْإِمَامُ الْغَزَالِيُّ", "Imam al-Ghazali"), isi="Dalam tasawuf, kita mengikuti dua imam ini.", sumber="Rumusan masyhur"),
 aqidah("Sikap Aswaja", "Empat", None, ("التَّوَسُّطُ", "Tengah-tengah, tidak berlebihan"), ("الِاعْتِدَالُ", "Tegak lurus dan adil"), ("التَّسَامُحُ", "Menghargai perbedaan"), ("التَّوَازُنُ", "Seimbang"), sumber="Rumusan masyhur"),
*[aqidah(f"Sifat wajib Allah ({n})", f"Nomor {a} sampai {b}", "sanusiyya", *isi, nomor=a) for n, a, b, isi in (
  (1, 1, 6, [("الْوُجُودُ", "Ada, tanpa tempat dan tanpa arah"), ("الْقِدَمُ", "Tidak ada permulaannya"), ("الْبَقَاءُ", "Kekal, tidak akan berakhir"), ("الْمُخَالَفَةُ لِلْحَوَادِثِ", "Tidak serupa dengan makhluk", X), ("الْقِيَامُ بِالنَّفْسِ", "Berdiri sendiri, tidak butuh siapa pun", X), ("الْوَحْدَانِيَّةُ", "Esa")]),
  (2, 7, 13, [("الْقُدْرَةُ", "Berkuasa"), ("الْإِرَادَةُ", "Berkehendak"), ("الْعِلْمُ", "Mengetahui segala sesuatu"), ("الْحَيَاةُ", "Hidup, tidak seperti hidupnya makhluk"), ("السَّمْعُ", "Mendengar tanpa telinga"), ("الْبَصَرُ", "Melihat tanpa mata"), ("الْكَلَامُ", "Berfirman, tanpa huruf dan suara")]),
  (3, 14, 20, [("كَوْنُهُ قَادِرًا", "Allah Mahakuasa", X), ("كَوْنُهُ مُرِيدًا", "Allah Maha Berkehendak", X), ("كَوْنُهُ عَالِمًا", "Allah Maha Mengetahui", X), ("كَوْنُهُ حَيًّا", "Allah Mahahidup", X), ("كَوْنُهُ سَمِيعًا", "Allah Maha Mendengar", X), ("كَوْنُهُ بَصِيرًا", "Allah Maha Melihat", X), ("كَوْنُهُ مُتَكَلِّمًا", "Allah Maha Berfirman", X)]))],
 *[aqidah(f"Sifat mustahil Allah ({n})", f"Nomor {a} sampai {b}", None, *isi, nomor=a, isi="Sifat-sifat ini tidak mungkin ada pada Allah.") for n, a, b, isi in (
  (1, 1, 6, [("الْعَدَمُ", "Tidak ada"), ("الْحُدُوثُ", "Ada permulaannya"), ("الْفَنَاءُ", "Binasa"), ("الْمُمَاثَلَةُ لِلْحَوَادِثِ", "Serupa dengan makhluk"), ("الِاحْتِيَاجُ إِلَى الْغَيْرِ", "Butuh kepada yang lain"), ("التَّعَدُّدُ", "Berbilang")]),
  (2, 7, 13, [("الْعَجْزُ", "Lemah"), ("الْكَرَاهَةُ", "Terpaksa"), ("الْجَهْلُ", "Tidak tahu"), ("الْمَوْتُ", "Mati"), ("الصَّمَمُ", "Tuli"), ("الْعَمَى", "Buta"), ("الْبَكَمُ", "Bisu")]),
  (3, 14, 20, [("كَوْنُهُ عَاجِزًا", "Keadaan lemah"), ("كَوْنُهُ مُكْرَهًا", "Keadaan terpaksa"), ("كَوْنُهُ جَاهِلًا", "Keadaan tidak tahu"), ("كَوْنُهُ مَيِّتًا", "Keadaan mati"), ("كَوْنُهُ أَصَمَّ", "Keadaan tuli"), ("كَوْنُهُ أَعْمَى", "Keadaan buta"), ("كَوْنُهُ أَبْكَمَ", "Keadaan bisu")]))],
 aqidah("Sifat jaiz Allah", "Satu", "sanusiyya", ("فِعْلُ كُلِّ مُمْكِنٍ أَوْ تَرْكُهُ", "Allah bebas berbuat atau tidak berbuat sesuatu yang mungkin")),
 aqidah("Sifat wajib rasul", "Empat", None, ("الصِّدْقُ", "Jujur"), ("الْأَمَانَةُ", "Dapat dipercaya"), ("التَّبْلِيغُ", "Menyampaikan wahyu"), ("الْفَطَانَةُ", "Cerdas")),
 aqidah("Sifat mustahil rasul", "Empat", None, ("الْكَذِبُ", "Dusta"), ("الْخِيَانَةُ", "Khianat"), ("الْكِتْمَانُ", "Menyembunyikan wahyu"), ("الْبَلَادَةُ", "Bodoh"), isi="Sifat-sifat ini tidak mungkin ada pada para rasul."),
 aqidah("Sifat jaiz rasul", "Satu", "sanusiyya", ("الْأَعْرَاضُ الْبَشَرِيَّةُ", "Mengalami hal manusiawi yang tidak mengurangi kemuliaannya, seperti makan, tidur, dan sakit"), isi="Dua puluh sifat wajib, dua puluh mustahil, dan satu jaiz bagi Allah, ditambah empat wajib, empat mustahil, dan satu jaiz bagi rasul, disebut Aqaid Lima Puluh."),
 doa("Allah ada tanpa tempat", "Imam al-Ghazali, Ihya' Ulumiddin", "Ihya' Ulumiddin, Qawa'id al-'Aqa'id", (GHAZALI, "", "Mahatinggi Allah dari diliputi tempat, sebagaimana Mahasuci Allah dari dibatasi waktu. Allah sudah ada sebelum menciptakan waktu dan tempat, dan Dia sekarang tetap sebagaimana semula."), isi="Allah tidak serupa dengan makhluk, jadi Allah tidak membutuhkan tempat."),
 aqidah("Sepuluh malaikat", "Nama dan tugasnya", None, ("جِبْرِيلُ", "Menyampaikan wahyu"), ("مِيكَائِيلُ", "Mengatur hujan dan rezeki"), ("إِسْرَافِيلُ", "Meniup sangkakala"), ("عِزْرَائِيلُ", "Mencabut nyawa"), ("مُنْكَرٌ", "Bertanya di alam kubur"), ("نَكِيرٌ", "Bertanya di alam kubur"), ("رَقِيبٌ", "Mencatat amal baik"), ("عَتِيدٌ", "Mencatat amal buruk"), ("مَالِكٌ", "Menjaga neraka"), ("رِضْوَانُ", "Menjaga surga"), sumber="Pelajaran aqidah"),
 aqidah("Empat kitab", "Kitab dan rasulnya", None, ("التَّوْرَاةُ", "Taurat, Nabi Musa"), ("الزَّبُورُ", "Zabur, Nabi Dawud"), ("الْإِنْجِيلُ", "Injil, Nabi Isa"), ("الْقُرْآنُ", "Al-Qur'an, Nabi Muhammad"), sumber="Pelajaran aqidah"),
 aqidah("Nabi dan rasul (1)", "Nomor 1 sampai 13", None, *nabi[:13], sumber="Nama-nama dalam Al-Qur'an"), aqidah("Nabi dan rasul (2)", "Nomor 14 sampai 25", None, *nabi[13:], nomor=14, sumber="Nama-nama dalam Al-Qur'an"),
 aqidah("Rasul ulul azmi", "Lima rasul yang sangat sabar", None, ("نُوحٌ", "Nabi Nuh"), ("إِبْرَاهِيمُ", "Nabi Ibrahim"), ("مُوسَىٰ", "Nabi Musa"), ("عِيسَىٰ", "Nabi Isa"), ("مُحَمَّدٌ", "Nabi Muhammad"), sumber="Pelajaran aqidah"),
 aqidah("Keluarga Nabi", "Mengenal Nabi Muhammad", None, ("عَبْدُ اللَّهِ", "Ayah beliau"), ("آمِنَةُ", "Ibu beliau"), ("حَلِيمَةُ السَّعْدِيَّةُ", "Ibu susuan beliau"), ("عَبْدُ الْمُطَّلِبِ", "Kakek beliau"), ("أَبُو طَالِبٍ", "Paman yang mengasuh beliau"), ("خَدِيجَةُ", "Istri pertama beliau"), sumber="Sirah Nabi"),
 aqidah("Putra-putri Nabi", "Tujuh", None, ("الْقَاسِمُ", "Qasim"), ("زَيْنَبُ", "Zainab"), ("رُقَيَّةُ", "Ruqayyah"), ("أُمُّ كُلْثُومٍ", "Ummu Kultsum"), ("فَاطِمَةُ", "Fathimah"), ("عَبْدُ اللَّهِ", "Abdullah"), ("إِبْرَاهِيمُ", "Ibrahim"), sumber="Sirah Nabi"),
 aqidah("Khulafaur Rasyidin", "Empat sahabat pengganti Nabi", None, ("أَبُو بَكْرٍ الصِّدِّيقُ", "Abu Bakar ash-Shiddiq"), ("عُمَرُ بْنُ الْخَطَّابِ", "Umar bin Khattab"), ("عُثْمَانُ بْنُ عَفَّانَ", "Utsman bin Affan"), ("عَلِيُّ بْنُ أَبِي طَالِبٍ", "Ali bin Abi Thalib"), sumber="Sirah Nabi"),
]
for b in "العدم الحدوث المماثله العجز الجهل الموت الصمم العمي البكم الكذب الخيانه".split(): assert dasar(b)[2:] in isi_kitab("sanusiyya"), b
for b in "قادرا مريدا عالما حيا سميعا بصيرا متكلما".split(): assert b in isi_kitab("sanusiyya"), b

# ---------- Hadits pendek ----------
hadits = lambda judul, perawi, k, no, arab, arti, isi: doa(judul, f"HR {perawi}", f"HR {perawi} (nomor {no})", (arab, "", arti), cek=[(k, no)], isi=isi)
HADITS = [
 hadits("Niat", "al-Bukhari dan Muslim", "bukhari", 1, "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ", "Sesungguhnya amal itu tergantung niatnya.", "Sebelum berbuat baik, niatkan karena Allah."),
 hadits("Belajar Al-Qur'an", "al-Bukhari", "bukhari", 5027, "خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ", "Sebaik-baik kalian adalah yang belajar Al-Qur'an dan mengajarkannya.", "Mengaji setiap hari, lalu ajarkan kepada adik."),
 hadits("Mencari ilmu", "Muslim", "muslim", 6853, "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ", "Siapa menempuh jalan untuk mencari ilmu, Allah memudahkan baginya jalan ke surga.", "Berangkat sekolah dan mengaji termasuk jalan ke surga."),
 hadits("Kebersihan", "Muslim", "muslim", 534, "الطُّهُورُ شَطْرُ الإِيمَانِ", "Bersuci itu separuh dari iman.", "Jaga badan, baju, dan tempatmu tetap bersih."),
 hadits("Sayang teman", "al-Bukhari dan Muslim", "bukhari", 13, "لاَ يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ", "Belum sempurna iman seseorang sampai ia menyukai untuk saudaranya apa yang ia sukai untuk dirinya.", "Berbagilah, dan jangan pelit kepada teman."),
 hadits("Menjaga lisan dan tangan", "al-Bukhari dan Muslim", "bukhari", 10, "الْمُسْلِمُ مَنْ سَلِمَ الْمُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ", "Orang muslim adalah yang orang muslim lainnya selamat dari lisan dan tangannya.", "Jangan mengejek dan jangan memukul."),
 hadits("Berkata baik", "al-Bukhari dan Muslim", "bukhari", 6018, "مَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَالْيَوْمِ الآخِرِ فَلْيَقُلْ خَيْرًا أَوْ لِيَصْمُتْ", "Siapa beriman kepada Allah dan hari akhir, hendaklah berkata baik atau diam.", "Pikirkan dulu sebelum berbicara."),
 hadits("Jangan marah", "al-Bukhari", "bukhari", 6116, "لاَ تَغْضَبْ", "Jangan marah.", "Kalau marah, baca ta'awudz lalu duduk tenang."),
 hadits("Senyum", "at-Tirmidzi", "tirmidhi", 1956, "تَبَسُّمُكَ فِي وَجْهِ أَخِيكَ لَكَ صَدَقَةٌ", "Senyummu kepada saudaramu adalah sedekah bagimu.", "Tersenyumlah saat bertemu teman."),
 hadits("Hormat dan sayang", "at-Tirmidzi", "tirmidhi", 1920, "لَيْسَ مِنَّا مَنْ لَمْ يَرْحَمْ صَغِيرَنَا وَيَعْرِفْ شَرَفَ كَبِيرِنَا", "Bukan golongan kami orang yang tidak menyayangi yang kecil dan tidak menghormati yang besar.", "Sayangi adik, dan hormati kakak serta orang tua."),
 hadits("Kasih sayang", "al-Bukhari dan Muslim", "bukhari", 6013, "مَنْ لاَ يَرْحَمُ لاَ يُرْحَمُ", "Siapa tidak menyayangi, tidak akan disayangi.", "Sayangi juga hewan dan tumbuhan."),
 hadits("Ucapan yang baik", "al-Bukhari dan Muslim", "bukhari", 2989, "وَالْكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ", "Ucapan yang baik adalah sedekah.", "Biasakan bilang tolong, maaf, dan terima kasih."),
 hadits("Adab makan", "al-Bukhari dan Muslim", "bukhari", 5376, "يَا غُلاَمُ سَمِّ اللَّهَ وَكُلْ بِيَمِينِكَ وَكُلْ مِمَّا يَلِيكَ", "Wahai anak, bacalah bismillah, makanlah dengan tangan kananmu, dan makanlah yang dekat denganmu.", "Nabi sendiri yang mengajarkan ini kepada seorang anak."),
 hadits("Memudahkan", "al-Bukhari dan Muslim", "bukhari", 69, "يَسِّرُوا وَلاَ تُعَسِّرُوا", "Mudahkanlah, dan jangan mempersulit.", "Bantu teman yang sedang kesulitan."),
 hadits("Setiap kebaikan", "al-Bukhari dan Muslim", "bukhari", 6021, "كُلُّ مَعْرُوفٍ صَدَقَةٌ", "Setiap kebaikan adalah sedekah.", "Kebaikan kecil pun ada pahalanya."),
 hadits("Rasa malu", "al-Bukhari dan Muslim", "bukhari", 24, "الْحَيَاءَ مِنَ الإِيمَانِ", "Malu itu sebagian dari iman.", "Malulah berbuat buruk, karena Allah melihat."),
 hadits("Allah suka keindahan", "Muslim", "muslim", 265, "إِنَّ اللَّهَ جَمِيلٌ يُحِبُّ الْجَمَالَ", "Sesungguhnya Allah itu indah dan menyukai keindahan.", "Rapikan rambut, baju, dan kamarmu."),
 hadits("Menyebarkan salam", "Muslim", "muslim", 194, "أَفْشُوا السَّلاَمَ بَيْنَكُمْ", "Sebarkanlah salam di antara kalian.", "Ucapkan salam saat bertemu dan saat masuk rumah."),
 hadits("Shalawat", "Muslim", "muslim", 912, "مَنْ صَلَّى عَلَىَّ وَاحِدَةً صَلَّى اللَّهُ عَلَيْهِ عَشْرًا", "Siapa bershalawat kepadaku sekali, Allah merahmatinya sepuluh kali.", "Perbanyak shalawat kepada Nabi."),
 hadits("Dekat saat sujud", "Muslim", "muslim", 1083, "أَقْرَبُ مَا يَكُونُ الْعَبْدُ مِنْ رَبِّهِ وَهُوَ سَاجِدٌ", "Saat paling dekat seorang hamba dengan Tuhannya adalah ketika ia sujud.", "Dekat di sini artinya dekat dengan rahmat dan karunia-Nya, bukan dekat tempat. Sujudlah dengan tenang, dan berdoalah."),
]

P = [
 dict(id="jilid", judul="Jilid 1-6", ket="Belajar membaca Al-Qur'an", isi=[], ulama=ulama("ihya",
  "الصَّبِيُّ أَمَانَةٌ عِنْدَ وَالِدَيْهِ وَقَلْبُهُ الطَّاهِرُ جَوْهَرَةٌ نَفِيسَةٌ", "Anak adalah amanah bagi kedua orang tuanya, dan hatinya yang bersih adalah permata yang berharga.", "Imam al-Ghazali, Ihya' Ulumiddin")),
 dict(id="surat", judul="Juz 'Amma", ket="Al-Fatihah dan 37 surat", isi=surat, ulama=ulama("tibyan",
  "وَأَمَّا تَعْلِيمُ الصِّبْيَانِ مِنْ آخِرِ الْمُصْحَفِ إِلَى أَوَّلِهِ فَحَسَنٌ", "Mengajari anak-anak dari akhir mushaf ke awalnya itu baik.", "Imam an-Nawawi, at-Tibyan fi Adab Hamalat al-Qur'an")),
 dict(id="pilihan", judul="Surat pilihan", ket="Ayat Kursi, Yasin, dan lainnya", isi=PILIHAN, ulama=ulama("tibyan", *ULAMA_PILIHAN)),
 dict(id="tajwid", judul="Tajwid", ket=f"{len(TAJWID)} hukum bacaan", isi=TAJWID, ulama=ulama("tuhfah",
  "لِلنُّونِ إِنْ تَسْكُنْ وَلِلتَّنْوِينِ أَرْبَعُ أَحْكَامٍ فَخُذْ تَبْيِينِي", "Nun mati dan tanwin punya empat hukum, maka ambillah penjelasanku.", "Syekh Sulaiman al-Jamzuri, Tuhfatul Athfal")),
 dict(id="doa", judul="Doa harian", ket=f"{len(DOA)} doa sehari-hari", isi=DOA, ulama=ulama("adzkar",
  "لَا يُحْسَبُ شَيْءٌ مِنْهَا وَلَا يُعْتَدُّ بِهِ حَتَّى يَتَلَفَّظَ بِهِ بِحَيْثُ يُسْمِعُ نَفْسَهُ", "Dzikir belum terhitung sampai dilafalkan dengan suara yang terdengar oleh dirinya sendiri.", "Imam an-Nawawi, al-Adzkar")),
 dict(id="dzikir", judul="Dzikir dan shalawat", ket=f"{len(DZIKIR)} bacaan", isi=DZIKIR, ulama=ulama("adzkar", *ULAMA_DZIKIR)),
 dict(id="shalat", judul="Wudhu dan shalat", ket="Dari niat sampai salam", isi=SHALAT, ulama=ulama("safinah",
  "النِّيَّةُ قَصْدُ الشَّيْءِ مُقْتَرِنًا بِفِعْلِهِ وَمَحَلُّهَا الْقَلْبُ وَالتَّلَفُّظُ بِهَا سُنَّةٌ", "Niat adalah menyengaja sesuatu bersamaan dengan mengerjakannya. Tempatnya di hati, dan melafalkannya sunnah.", "Syekh Salim bin Sumair al-Hadhrami, Safinatun Najah")),
 dict(id="aqidah", judul="Aqidah", ket="Ahlussunnah wal Jama'ah", isi=AQIDAH, ulama=ulama("sanusiyya",
  "وَيَجِبُ عَلَى كُلِّ مُكَلَّفٍ شَرْعًا أَنْ يَعْرِفَ مَا يَجِبُ فِي حَقِّ مَوْلَانَا جَلَّ وَعَزَّ وَمَا يَسْتَحِيلُ وَمَا يَجُوزُ", "Setiap mukalaf wajib menurut syariat mengetahui apa yang wajib, mustahil, dan boleh bagi Allah.", "Imam as-Sanusi, Matan Sanusiyyah")),
 dict(id="hadits", judul="Hadits pendek", ket=f"{len(HADITS)} hadits akhlak", isi=HADITS, ulama=ulama("arbain", *ULAMA_HADITS)),
 dict(id="asma", judul="Asmaul Husna", ket="99 nama Allah", isi=ASMA, ulama=ulama("adzkar",
  "وَمَعْنَى أَحْصَاهَا حَفِظَهَا هَكَذَا فَسَّرَهُ الْبُخَارِيُّ وَالْأَكْثَرُونَ", "Arti \"menghitungnya\" adalah menghafalnya. Begitulah al-Bukhari dan kebanyakan ulama menafsirkannya.", "Imam an-Nawawi, al-Adzkar")),
]
P = json.loads(lafaz(json.dumps(P, ensure_ascii=False, separators=(",", ":"))))
# Tanda layar hanya untuk Al-Qur'an dan pelajaran membacanya.
for p in P:
    p["ulama"]["arab"] = tanpa_layar(p["ulama"]["arab"])
    if p["id"] in ("surat", "pilihan", "tajwid"): continue
    for x in p["isi"]:
        for b in x["baris"]:
            if not x["sumber"].startswith("QS ") and b["label"] != "Melihat yang indah": b["arab"] = tanpa_layar(b["arab"])
open(keluar, "w").write(json.dumps(P, ensure_ascii=False, separators=(",", ":")))
with open(periksa, "w") as f:
    f.write("# Daftar periksa pelajaran\n\nDisusun otomatis oleh `alat/susun_pelajaran.py`. Tandai bila ada tulisan atau arti yang perlu diperbaiki.\n")
    for p in P:
        f.write(f"\n## {p['judul']}\n\n> {p['ulama']['arab']}\n>\n> {p['ulama']['arti']} ({p['ulama']['sumber']})\n")
        for x in p["isi"]:
            f.write(f"\n### {x['judul']}\n\n{x['sub']}. Sumber: {x['sumber']}\n" + (f"\n{x['isi']}\n" if x["isi"] else "") + "\n")
            for b in x["baris"]: f.write("- " + "  \n  ".join(filter(None, [(b["label"] + ". " if b["label"] else "") + b["arab"], b["arti"]])) + "\n")
print({p["id"]: len(p["isi"]) for p in P}, *catatan, sep="\n")
