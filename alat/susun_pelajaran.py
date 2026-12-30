"""Menyusun pelajaran selain Jilid 1-6: surat pendek, doa harian, wudhu dan shalat, Asmaul Husna.

python3 susun_pelajaran.py ara-quransimple.json FOLDER_HADIS FOLDER_KITAB pelajaran.json PERIKSA_PELAJARAN.md

Ayat diambil langsung dari teks Al-Qur'an. Doa harian harus sama dengan bacaan di NU Online; bila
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
    for a, b in (("لاَّ", "لَّا"), ("لاّ", "لَّا"), ("لاَ", "لَا"), ("لاً", "لًا"), ("شَىْء", "شَيْء"), ("ىَ", "يَ"), ("هَذ", "هَٰذ"), ("ذَلِك", "ذَٰلِك"),
                 ("إِلَهَ", "إِلَٰهَ"), ("السَّمَو", "السَّمَٰو")): t = t.replace(rapi(a), rapi(b))
    return re.sub("ال(?=[أإآ])", "الْ", t)
def cocokkan_nu(judul, teks, nu):
    """Bacaan harus sama huruf dan harakatnya dengan yang dimuat NU Online."""
    d = lambda t: dasar(t).replace("باسم", "بسم").replace(" ", "")
    if d(teks) != d(nu): sys.exit(f"BEDA dengan NU Online: {judul}\n{d(teks)}\n{d(nu)}")
    a, b = ([x for x in huruf_vokal(t.replace("بِاسْمِ ال", "بِسْمِ ال")) if x[0] not in "اء"] for t in (teks, nu))  # alif dan hamzah ditulis berbeda-beda
    beda = [(x, y) for x, y in zip(a, b) if x[1] and y[1] and x[1] != y[1]]
    if len(a) != len(b) or beda: catatan.append(f"harakat beda dengan NU Online: {judul} {len(a)}/{len(b)} {beda[:4]}")
def tulis(t): t = seragam(t); return rapi(sukunkan(rapi(t)))
def baris(arab, latin="", arti="", label=""): return dict(arab=tulis(arab), latin=latin, arti=arti, label=label)

# ---------- Surat pendek ----------
SURAT = {
 1: ("Al-Fatihah", "Pembuka", "Memuji Allah, menyembah hanya kepada-Nya, lalu meminta ditunjukkan jalan yang lurus. Surat ini dibaca di setiap rakaat shalat."),
 114: ("An-Nas", "Manusia", "Berlindung kepada Allah dari bisikan setan, supaya hati tidak terdorong berbuat buruk."),
 113: ("Al-Falaq", "Waktu subuh", "Berlindung kepada Allah dari kejahatan makhluk, gelapnya malam, sihir, dan orang yang dengki."),
 112: ("Al-Ikhlas", "Memurnikan", "Allah itu satu. Allah tidak beranak dan tidak diperanakkan. Tidak ada yang serupa dengan-Nya."),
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
 93: ("Ad-Dhuha", "Waktu dhuha", "Allah tidak meninggalkan Nabi. Sayangi anak yatim, jangan bentak orang yang meminta, dan syukuri nikmat."),
}
ANGKA = lambda n: "".join(chr(0x660 + int(c)) for c in str(n))
surat = []
for no, (nama, makna, isi) in SURAT.items():
    ay = [ayat[no, i] for i in range(1, 300) if (no, i) in ayat]
    if no != 1:
        assert ay[0].startswith(BASMALAH + " "), no
        ay[0] = ay[0][len(BASMALAH) + 1:]
    b = ([] if no == 1 else [baris(BASMALAH)]) + [baris(t) for t in ay]
    for i, x in enumerate(b[0 if no == 1 else 1:], 1): x["arab"] += f"\u00A0﴿{ANGKA(i)}﴾"
    surat.append(dict(judul=nama, sub=f"{makna}, {len(ay)} ayat", isi=isi, sumber=f"QS {nama} ({no})", baris=b))

def qs(s, a, awal=None, akhir=None):
    t = rapi(ayat[s, a]); awal = awal and rapi(awal); akhir = akhir and rapi(akhir)
    if awal: t = t[t.index(awal):]
    if akhir: t = t[:t.index(akhir) + len(akhir)]
    return t

# ---------- Doa harian ----------
def doa(judul, sub, sumber, *brs, cek=(), isi="", nu=None):
    for (k, no), b in zip(cek, brs): cocokkan(b[0], k, no)
    if nu: cocokkan_nu(judul, " ".join(b[0] for b in brs), nu)
    return dict(judul=judul, sub=sub, isi=isi, sumber=sumber, baris=[baris(*b) for b in brs])

DOA = [
 doa("Sebelum makan", "Baca bismillah, lalu doa ini", "NU Online, dari al-Adzkar Imam an-Nawawi",
  ("اللَّهُمَّ بَارِكْ لَنَا فِيمَا رَزَقْتَنَا وَقِنَا عَذَابَ النَّارِ", "Allahumma baarik lanaa fiimaa razaqtanaa wa qinaa 'adzaaban naar", "Ya Allah, berkahilah rezeki yang Engkau berikan kepada kami, dan jagalah kami dari siksa neraka."),
  cek=[("malik", 1705)], nu="اَللّٰهُمَّ بَارِكْ لَنَا فِيْمَا رَزَقْتَنَا وَقِنَا عَذَابَ النَّارِ"),
 doa("Sesudah makan", "Bersyukur setelah kenyang", "NU Online, dari Maslakul Akhyar Sayid Utsman bin Yahya",
  ("الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مِنَ الْمُسْلِمِينَ", "Alhamdu lillaahil ladzii ath'amanaa wa saqaanaa wa ja'alanaa minal muslimiin", "Segala puji bagi Allah yang memberi kami makan dan minum, dan menjadikan kami termasuk orang muslim."),
  nu="اَلْحَمْدُ لِلّٰهِ الَّذِيْ أَطْعَمَنَا وَسَقَــــانَا وَجَعَلَنَا مِنَ الْمُسْلِمِيْنَ"),
 doa("Sebelum tidur", "Berwudhu dulu, lalu berbaring", "NU Online",
  # NU Online menulis "بسمك"; di sini memakai alif, karena alif "ism" hanya dibuang pada basmalah lengkap. Bacaannya sama.
  ("اللَّهُمَّ بِاسْمِكَ أَحْيَا وَبِاسْمِكَ أَمُوتُ", "Allahumma bismika ahyaa wa bismika amuut", "Ya Allah, dengan nama-Mu aku hidup, dan dengan nama-Mu aku mati."), nu="اَللّٰهُمَّ بِسْمِكَ أَحْيَا وَبِسْمِكَ أَمُوْتُ"),
 doa("Bangun tidur", "Begitu mata terbuka", "NU Online, dari HR al-Bukhari",
  ("الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ", "Alhamdu lillaahil ladzii ahyaanaa ba'da maa amaatanaa wa ilaihin nusyuur", "Segala puji bagi Allah yang menghidupkan kami setelah mematikan kami. Kepada-Nya kami dibangkitkan."),
  cek=[("bukhari", 6312)], nu="اَلْحَمْدُ لِلّٰهِ الَّذِيْ أَحْيَانَا بَعْدَمَا أَمَاتَنَا وَإِلَيْهِ النُّشُوْرُ"),
 doa("Masuk kamar mandi", "Dibaca di luar, masuk dengan kaki kiri", "NU Online, dari HR al-Bukhari dan Muslim",
  ("بِسْمِ اللَّهِ", "Bismillaah", "Dengan nama Allah."),
  ("اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ", "Allahumma innii a'uudzu bika minal khubutsi wal khabaa-its", "Ya Allah, aku berlindung kepada-Mu dari setan laki-laki dan setan perempuan."),
  nu="بِسْمِ اللهِ اَللّٰهُمَّ إِنِّيْ أَعُوْذُ بِكَ مِنَ الْخُبُثِ وَالْخَبَائِثِ"),
 doa("Keluar kamar mandi", "Keluar dengan kaki kanan", "NU Online, dari HR at-Tirmidzi dan Ibnu Majah",
  ("غُفْرَانَكَ", "Ghufraanak", "Aku memohon ampunan-Mu."),
  ("الْحَمْدُ لِلَّهِ الَّذِي أَذْهَبَ عَنِّي الأَذَى وَعَافَانِي", "Alhamdu lillaahil ladzii adzhaba 'annil adzaa wa 'aafaanii", "Segala puji bagi Allah yang menghilangkan kotoran dariku dan menyehatkanku."),
  cek=[("tirmidhi", 7), ("ibnmajah", 301)], nu="غُفْرَانَكَ الْحَمْدُ لِلّٰهِ الَّذِيْ أَذْهَبَ عَنِّيْ الْأَذَى وَعَافَانِيْ"),
 doa("Masuk rumah", "Lalu ucapkan salam", "NU Online, dari al-Adzkar Imam an-Nawawi",
  ("اللَّهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ الْمَوْلَجِ وَخَيْرَ الْمَخْرَجِ", "Allahumma innii as-aluka khairal maulaji wa khairal makhraj", "Ya Allah, aku meminta kepada-Mu tempat masuk yang baik dan tempat keluar yang baik."),
  ("بِسْمِ اللَّهِ وَلَجْنَا وَبِسْمِ اللَّهِ خَرَجْنَا وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا", "Bismillaahi walajnaa wa bismillaahi kharajnaa wa 'alallaahi rabbinaa tawakkalnaa", "Dengan nama Allah kami masuk, dengan nama Allah kami keluar, dan kepada Allah, Tuhan kami, kami berserah diri."),
  nu="اَللّٰهُمَّ إِنِّي أَسْأَلُكَ خَيْرَ الْمَوْلَجِ وَخَيْرَ الْمَخْرَجِ بِاسْمِ اللهِ وَلَجْنَا، وبِاسْمِ اللهِ خَرَجْنَا، وَعَلَى اللهِ رَبِّنَا تَوَكَّلْنَا"),
 doa("Keluar rumah", "Sebelum sekolah atau bermain", "NU Online",
  ("بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "Bismillaahi tawakkaltu 'alallaahi wa laa haula wa laa quwwata illaa billaah", "Dengan nama Allah, aku berserah diri kepada Allah. Tidak ada daya dan kekuatan kecuali dengan pertolongan Allah."),
  nu="بِسْمِ اللهِ تَوَكَّلْتُ عَلَى اللهِ وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللهِ"),
 doa("Masuk masjid", "Masuk dengan kaki kanan", "NU Online, dari HR Muslim",
  ("اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ", "Allahummaftah lii abwaaba rahmatik", "Ya Allah, bukakanlah untukku pintu-pintu rahmat-Mu."), cek=[("muslim", 1652)], nu="اَللّٰهُمَّ افْتَحْ لِيْ اَبْوَابَ رَحْمَتِكَ"),
 doa("Keluar masjid", "Keluar dengan kaki kiri", "NU Online, dari HR Muslim",
  ("اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ", "Allahumma innii as-aluka min fadhlik", "Ya Allah, aku meminta kepada-Mu sebagian karunia-Mu."), cek=[("muslim", 1652)], nu="اَللّٰهُمَّ اِنِّى اَسْأَلُكَ مِنْ فَضْلِكَ"),
 doa("Sebelum belajar", "Meminta paham dan hafal", "NU Online, ijazah KH Ma'shum Lasem dan KH Abdullah Faqih Langitan",
  ("اللَّهُمَّ ارْزُقْنَا فَهْمَ النَّبِيِّينَ وَحِفْظَ الْمُرْسَلِينَ", "Allahummarzuqnaa fahman nabiyyiina wa hifzhal mursaliin", "Ya Allah, berilah kami pemahaman seperti para nabi, hafalan seperti para rasul,"),
  ("وَإِلْهَامَ الْمَلَائِكَةِ الْمُقَرَّبِينَ بِرَحْمَتِكَ يَا أَرْحَمَ الرَّاحِمِينَ", "wa ilhaamal malaa-ikatil muqarrabiin, birahmatika yaa arhamar raahimiin", "dan ilham seperti para malaikat yang dekat dengan-Mu, dengan rahmat-Mu, wahai Yang Maha Penyayang."),
  nu="اَللّٰهُمَّ ارْزُقْنَا فَهْمَ النَّبِيِّيْنَ وَحِفْظَ الْمُرْسَلِيْنَ وَإِلْهَامَ الْمَلَائِكَةِ الْمُقَرَّبِيْنَ، بِرَحْمَتِكَ يَا أَرْحَمَ الرَّاحِمِيْنَ"),
 doa("Untuk Ayah dan Ibu", "Dibaca setiap selesai shalat", "NU Online",
  ("رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا", "Rabbighfir lii wa liwaalidayya warhamhumaa kamaa rabbayaanii shaghiiraa", "Ya Tuhanku, ampunilah aku dan kedua orang tuaku, dan sayangilah keduanya sebagaimana mereka mendidikku waktu kecil."),
  nu="رَبِّ اغْفِرْ لِيْ وَلِوَالِدَيَّ وَارْحَمْهُمَا كَمَا رَبَّيَانِيْ صَغِيْرًا"),
 doa("Kebaikan dunia akhirat", "Doa sapu jagat", "NU Online, dari QS Al-Baqarah (2): 201",
  (qs(2, 201, "رَبَّنَا"), "Rabbanaa aatinaa fid dun-yaa hasanah, wa fil aakhirati hasanah, wa qinaa 'adzaaban naar", "Ya Tuhan kami, berilah kami kebaikan di dunia dan kebaikan di akhirat, dan jagalah kami dari siksa neraka."),
  nu="رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ"),
 doa("Naik kendaraan", "Baca bismillah, lalu doa ini", "NU Online, dari QS Az-Zukhruf (43): 13-14",
  (qs(43, 13, "سُبْحَانَ"), "Subhaanal ladzii sakhkhara lanaa haadzaa wa maa kunnaa lahuu muqriniin", "Mahasuci Allah yang menundukkan kendaraan ini untuk kami, padahal kami tidak mampu menguasainya."),
  (qs(43, 14), "Wa innaa ilaa rabbinaa lamunqalibuun", "Dan sungguh, kepada Tuhan kami, kami akan kembali."),
  nu="سُبْحَانَ الَّذِى سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ"),
 doa("Memakai baju", "Mulai dari tangan kanan", "NU Online, dari al-Adzkar Imam an-Nawawi",
  ("اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ خَيْرِهِ وَخَيْرِ مَا هُوَ لَهُ", "Allahumma innii as-aluka min khairihii wa khairi maa huwa lah", "Ya Allah, aku meminta kepada-Mu kebaikan baju ini dan kebaikan kegunaannya."),
  ("وَأَعُوذُ بِكَ مِنْ شَرِّهِ وَشَرِّ مَا هُوَ لَهُ", "Wa a'uudzu bika min syarrihii wa syarri maa huwa lah", "Aku berlindung kepada-Mu dari keburukan baju ini dan keburukan kegunaannya."),
  nu="اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ خَيْرِهِ وَخَيْرِ مَا هُوَ لَهُ ، وَأَعُوْذُ بِكَ مِنْ شَرِّهِ وَشَرِّ مَا هُوَ لَهُ"),
 doa("Bercermin", "Meminta akhlak yang baik", "NU Online, dari Maslakul Akhyar Sayid Utsman bin Yahya",
  ("اللَّهُمَّ كَمَا حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي", "Allahumma kamaa hassanta khalqii fahassin khuluqii", "Ya Allah, sebagaimana Engkau membaguskan rupaku, baguskanlah akhlakku."), nu="اَللّٰهُمَّ كَمَا حَسَّنْتَ خَلْقِيْ فَحَسِّنْ خُلُقِيْ"),
 doa("Bersin", "Saling mendoakan", "NU Online, dari HR al-Bukhari",
  ("الْحَمْدُ لِلَّهِ", "Alhamdu lillaah", "Segala puji bagi Allah.", "Yang bersin"),
  ("يَرْحَمُكَ اللَّهُ", "Yarhamukallaah", "Semoga Allah menyayangimu.", "Yang mendengar"),
  ("يَهْدِيكُمُ اللَّهُ وَيُصْلِحُ بَالَكُمْ", "Yahdiikumullaahu wa yushlihu baalakum", "Semoga Allah memberi kalian petunjuk dan memperbaiki keadaan kalian.", "Yang bersin menjawab"),
  cek=[("bukhari", 6224)] * 3, nu="الْحَمْدُ لِلهِ يَرْحَمُكَ اللهُ يَهْدِيْكُمُ اللهُ وَيُصْلِحُ بَالَكُمْ"),
 doa("Turun hujan", "Hujan adalah rahmat", "NU Online, dari HR al-Bukhari", ("اللَّهُمَّ صَيِّبًا نَافِعًا", "Allahumma shayyiban naafi'aa", "Ya Allah, turunkanlah hujan yang bermanfaat."), nu="اَللّٰهُمَّ صَيِّبًا نَافِعًا"),
 doa("Menjenguk orang sakit", "Mendoakan kesembuhan", "NU Online, dari HR at-Tirmidzi",
  ("اللَّهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَأْسَ وَاشْفِ أَنْتَ الشَّافِي", "Allahumma rabban naasi adzhibil ba'sa wasyfi antasy syaafii", "Ya Allah, Tuhan manusia, hilangkanlah penyakit ini dan sembuhkanlah. Engkaulah Yang Maha Menyembuhkan."),
  ("لَا شِفَاءَ إِلَّا شِفَاؤُكَ شِفَاءً لَا يُغَادِرُ سَقَمًا", "Laa syifaa-a illaa syifaa-uka syifaa-al laa yughaadiru saqamaa", "Tidak ada kesembuhan kecuali dari-Mu, kesembuhan yang tidak menyisakan sakit."),
  nu="اَللّٰهُمَّ رَبَّ النَّاسِ أَذْهِبِ الْبَأْسَ، وَاشْفِ أَنْتَ الشَّافِيْ، لَاشِفَاءَ إِلَّا شِفَاؤُكَ شِفَـــاءً لَا يُغَادِرُ سَقَمًا"),
 doa("Sesudah adzan", "Setelah menjawab adzan dan bershalawat", "NU Online",
  ("اللَّهُمَّ رَبَّ هَذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ", "Allahumma rabba haadzihid da'watit taammah, wash shalaatil qaa-imah", "Ya Allah, Tuhan pemilik seruan yang sempurna ini dan shalat yang didirikan,"),
  ("آتِ سَيِّدَنَا مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ وَالدَّرَجَةَ الرَّفِيعَةَ", "aati sayyidanaa muhammadanil wasiilata wal fadhiilah, wad darajatar rafii'ah", "berilah junjungan kami Nabi Muhammad wasilah, keutamaan, dan derajat yang tinggi,"),
  ("وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ إِنَّكَ لَا تُخْلِفُ الْمِيعَادَ", "wab'atshu maqaamam mahmuudanil ladzii wa'adtah, innaka laa tukhliful mii'aad", "dan tempatkanlah beliau di tempat terpuji yang Engkau janjikan. Sungguh, Engkau tidak mengingkari janji."),
  nu="اَللّٰهُمَّ رَبَّ هٰذِهِ الدَّعْوَةِ التَّامَّةِ وَالصَّلَاةِ الْقَائِمَةِ اٰتِ سَيِّدَنَـا مُحَمَّـدًا الْوَسِيْلَةَ وَالْفَضِيْلَةَ وَالدَّرَجَةَ الرَّفِيْعَةَ وَابْعَثْهُ مَقَامًا مَحْمُوْدًا الَّذِيْ وَعَدْتَهُ إِنَّكَ لَا تُخْلِفُ الْمِيْعَادَ"),
 doa("Berbuka puasa", "Dibaca sesudah berbuka", "NU Online, dari HR Abu Dawud",
  ("اللَّهُمَّ لَكَ صُمْتُ وَعَلَى رِزْقِكَ أَفْطَرْتُ", "Allahumma laka shumtu wa 'alaa rizqika afthart", "Ya Allah, untuk-Mu aku berpuasa, dan dengan rezeki-Mu aku berbuka."), cek=[("abudawud", 2358)], nu="اللَّهُمَّ لَكَ صُمْتُ، وَعَلَى رِزْقِكَ أَفْطَرْتُ"),
 doa("Pagi dan sore", "Meminta perlindungan, dibaca 3 kali", "NU Online, dari HR Abu Dawud dan at-Tirmidzi",
  ("بِسْمِ اللَّهِ الَّذِي لاَ يَضُرُّ مَعَ اسْمِهِ شَىْءٌ فِي الأَرْضِ وَلاَ فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ", "Bismillaahil ladzii laa yadhurru ma'asmihii syai-un fil ardhi wa laa fis samaa-i wa huwas samii'ul 'aliim", "Dengan nama Allah yang bersama nama-Nya tidak ada sesuatu pun di bumi dan di langit yang membahayakan. Dialah Yang Maha Mendengar, Maha Mengetahui."),
  cek=[("abudawud", 5088)], nu="بِسْمِ اللهِ الَّذِيْ لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيْعُ الْعَلِيْمُ"),
 doa("Penutup majelis", "Selesai belajar atau berkumpul", "NU Online, dari HR at-Tirmidzi",
  ("سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ أَنْتَ أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ", "Subhaanakallaahumma wa bihamdika asyhadu allaa ilaaha illaa anta, astaghfiruka wa atuubu ilaik", "Mahasuci Engkau, ya Allah, dan segala puji bagi-Mu. Aku bersaksi tidak ada tuhan selain Engkau. Aku memohon ampun dan bertobat kepada-Mu."),
  cek=[("tirmidhi", 3433)], nu="سُبْحانَكَ اللَّهُمَّ وبِحَمْدِكَ أشْهَدُ أنْ لا إِلهَ إِلاَّ أنْتَ أسْتَغْفِرُكَ وأتُوبُ إِلَيْكَ"),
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
  ("اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ", "Allahummaj'alnii minat tawwaabiin, waj'alnii minal mutathahhiriin", "Ya Allah, jadikanlah aku termasuk orang yang bertobat dan orang yang bersuci."), cek=[("tirmidhi", 55)] * 2),
 doa("Rukun shalat", "Tujuh belas", "Safinatun Najah, Syekh Salim bin Sumair al-Hadhrami", *safinah(
  ("النِّيَّةُ", "", "Niat", "1"), ("تَكْبِيرَةُ الْإِحْرَامِ", "", "Takbiratul ihram", "2"), ("الْقِيَامُ عَلَى الْقَادِرِ فِي الْفَرْضِ", "", "Berdiri bagi yang mampu, dalam shalat fardhu", "3"), ("قِرَاءَةُ الْفَاتِحَةِ", "", "Membaca Al-Fatihah", "4"),
  ("الرُّكُوعُ", "", "Rukuk", "5"), ("الطُّمَأْنِينَةُ", "", "Tenang sejenak dalam rukuk", "6"), ("الِاعْتِدَالُ", "", "I'tidal", "7"), ("الطُّمَأْنِينَةُ", "", "Tenang sejenak dalam i'tidal", "8"),
  ("السُّجُودُ مَرَّتَيْنِ", "", "Sujud dua kali", "9"), ("الطُّمَأْنِينَةُ", "", "Tenang sejenak dalam sujud", "10"), ("الْجُلُوسُ بَيْنَ السَّجْدَتَيْنِ", "", "Duduk di antara dua sujud", "11"), ("الطُّمَأْنِينَةُ", "", "Tenang sejenak dalam duduk itu", "12"),
  ("التَّشَهُّدُ الْأَخِيرُ", "", "Tasyahud akhir", "13"), ("الْقُعُودُ", "", "Duduk tasyahud akhir", "14"), ("الصَّلَاةُ عَلَى النَّبِيِّ", "", "Shalawat kepada Nabi", "15"), ("السَّلَامُ", "", "Salam", "16"), ("التَّرْتِيبُ", "", "Berurutan", "17"))),
 doa("Niat shalat lima waktu", "Niat dalam hati saat takbir", "Amalan madzhab Syafi'i",
  *[(f"أُصَلِّي فَرْضَ {a} مُسْتَقْبِلَ الْقِبْلَةِ أَدَاءً لِلَّهِ تَعَالَى", f"Ushallii fardha{l} mustaqbilal qiblati adaa-al lillaahi ta'aalaa", f"Aku niat shalat fardhu {n} {r} rakaat, menghadap kiblat, pada waktunya, karena Allah Ta'ala.", n) for n, a, l, r in NIAT]),
 doa("Takbir dan iftitah", "Rakaat pertama, sebelum Al-Fatihah", "HR Muslim",
  ("اللَّهُ أَكْبَرُ كَبِيرًا وَالْحَمْدُ لِلَّهِ كَثِيرًا وَسُبْحَانَ اللَّهِ بُكْرَةً وَأَصِيلاً", "Allaahu akbaru kabiiraa, wal hamdu lillaahi katsiiraa, wa subhaanallaahi bukrataw wa ashiilaa", "Allah Mahabesar dengan segala kebesaran, segala puji yang banyak bagi Allah, Mahasuci Allah pagi dan petang."),
  ("وَجَّهْتُ وَجْهِيَ لِلَّذِي فَطَرَ السَّمَوَاتِ وَالأَرْضَ حَنِيفًا", "Wajjahtu wajhiya lilladzii fatharas samaawaati wal ardha haniifaa", "Kuhadapkan wajahku kepada Allah yang menciptakan langit dan bumi, dengan lurus,"),
  ("مُسْلِمًا وَمَا أَنَا مِنَ الْمُشْرِكِينَ", "muslimaw wa maa ana minal musyrikiin", "sebagai muslim, dan aku bukan orang yang menyekutukan Allah."),
  ("إِنَّ صَلاَتِي وَنُسُكِي وَمَحْيَاىَ وَمَمَاتِي لِلَّهِ رَبِّ الْعَالَمِينَ", "Inna shalaatii wa nusukii wa mahyaaya wa mamaatii lillaahi rabbil 'aalamiin", "Sungguh shalatku, ibadahku, hidupku, dan matiku hanya untuk Allah, Tuhan semesta alam."),
  ("لاَ شَرِيكَ لَهُ وَبِذَلِكَ أُمِرْتُ وَأَنَا مِنَ الْمُسْلِمِينَ", "Laa syariika lahuu wa bidzaalika umirtu wa ana minal muslimiin", "Tidak ada sekutu bagi-Nya. Untuk itulah aku diperintah, dan aku termasuk orang muslim."),
  cek=[("muslim", 1358), ("muslim", 1812), ("abudawud", 760), ("muslim", 1812), ("muslim", 1812)], isi="Sesudah iftitah, baca ta'awudz, Al-Fatihah, lalu surat pendek."),
 doa("Rukuk", "Dibaca 3 kali", "HR Abu Dawud", ("سُبْحَانَ رَبِّيَ الْعَظِيمِ وَبِحَمْدِهِ", "Subhaana rabbiyal 'azhiimi wa bihamdih", "Mahasuci Tuhanku Yang Mahaagung, dan segala puji bagi-Nya."), cek=[("abudawud", 870)]),
 doa("I'tidal", "Bangun dari rukuk", "HR Muslim",
  ("سَمِعَ اللَّهُ لِمَنْ حَمِدَهُ", "Sami'allaahu liman hamidah", "Allah mendengar orang yang memuji-Nya.", "Saat bangun"),
  ("رَبَّنَا لَكَ الْحَمْدُ مِلْءَ السَّمَوَاتِ وَمِلْءَ الأَرْضِ وَمِلْءَ مَا شِئْتَ مِنْ شَىْءٍ بَعْدُ", "Rabbanaa lakal hamdu mil-as samaawaati wa mil-al ardhi wa mil-a maa syi'ta min syai-im ba'd", "Ya Tuhan kami, bagi-Mu segala puji sepenuh langit, sepenuh bumi, dan sepenuh apa saja yang Engkau kehendaki sesudahnya.", "Setelah tegak"), cek=[("bukhari", 722), ("muslim", 1067)]),
 doa("Sujud", "Dibaca 3 kali", "HR Abu Dawud", ("سُبْحَانَ رَبِّيَ الأَعْلَى وَبِحَمْدِهِ", "Subhaana rabbiyal a'laa wa bihamdih", "Mahasuci Tuhanku Yang Mahatinggi, dan segala puji bagi-Nya."), cek=[("abudawud", 870)]),
 doa("Duduk di antara dua sujud", "Duduk iftirasy", "Bersumber dari HR at-Tirmidzi; bacaan lengkap dari NU Online",
  ("رَبِّ اغْفِرْ لِي وَارْحَمْنِي وَاجْبُرْنِي وَارْفَعْنِي", "Rabbighfir lii, warhamnii, wajburnii, warfa'nii", "Ya Tuhanku, ampunilah aku, sayangilah aku, cukupkanlah kekuranganku, angkatlah derajatku,"),
  ("وَارْزُقْنِي وَاهْدِنِي وَعَافِنِي وَاعْفُ عَنِّي", "warzuqnii, wahdinii, wa 'aafinii, wa'fu 'annii", "berilah aku rezeki, tunjukilah aku, sehatkanlah aku, dan maafkanlah aku.")),
 doa("Tasyahud awal", "Rakaat kedua", "HR Muslim dari Ibnu Abbas", *TAHIYAT, ("اللَّهُمَّ صَلِّ عَلَى سَيِّدِنَا مُحَمَّدٍ", "Allahumma shalli 'alaa sayyidinaa muhammad", "Ya Allah, limpahkanlah rahmat kepada junjungan kami Nabi Muhammad."), cek=[("muslim", 902)] * 4),
 doa("Tasyahud akhir", "Rakaat terakhir", "HR Muslim dari Ibnu Abbas; shalawat Ibrahimiyah dari NU Online", *TAHIYAT, *SHALAWAT, cek=[("muslim", 902)] * 4),
 doa("Doa qunut", "I'tidal rakaat kedua shalat Subuh", "HR Abu Dawud dan at-Tirmidzi; bacaan lengkap dari NU Online",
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
ASMA = [dict(judul=f"Nama {i + 1} sampai {i + 9}", sub=", ".join(x["latin"] for x in asma[i:i + 2]) + ", ...", isi="", sumber="HR at-Tirmidzi", baris=asma[i:i + 9]) for i in range(0, 99, 9)]

# ---------- Untuk pendamping: perkataan ulama, dicocokkan dengan naskah kitabnya ----------
def ulama(kunci, arab, arti, sumber):
    # Naskah digital Ihya' (3/72) tertulis "والصبيان أمانة"; kata gantinya tunggal, dan cetakan lain menulis "والصبي".
    assert dasar(arab) in isi_kitab(kunci).replace("الصبيان امانه", "الصبي امانه"), arab
    return dict(arab=rapi(arab), arti=arti, sumber=sumber)
P = [
 dict(id="jilid", judul="Jilid 1-6", ket="Belajar membaca Al-Qur'an", isi=[], ulama=ulama("ihya",
  "الصَّبِيُّ أَمَانَةٌ عِنْدَ وَالِدَيْهِ وَقَلْبُهُ الطَّاهِرُ جَوْهَرَةٌ نَفِيسَةٌ", "Anak adalah amanah bagi kedua orang tuanya, dan hatinya yang bersih adalah permata yang berharga.", "Imam al-Ghazali, Ihya' Ulumiddin")),
 dict(id="surat", judul="Surat pendek", ket="Al-Fatihah, An-Nas sampai Ad-Dhuha", isi=surat, ulama=ulama("tibyan",
  "وَأَمَّا تَعْلِيمُ الصِّبْيَانِ مِنْ آخِرِ الْمُصْحَفِ إِلَى أَوَّلِهِ فَحَسَنٌ", "Mengajari anak-anak dari akhir mushaf ke awalnya itu baik.", "Imam an-Nawawi, at-Tibyan fi Adab Hamalat al-Qur'an")),
 dict(id="doa", judul="Doa harian", ket=f"{len(DOA)} doa sehari-hari", isi=DOA, ulama=ulama("adzkar",
  "لَا يُحْسَبُ شَيْءٌ مِنْهَا وَلَا يُعْتَدُّ بِهِ حَتَّى يَتَلَفَّظَ بِهِ بِحَيْثُ يُسْمِعُ نَفْسَهُ", "Dzikir belum terhitung sampai dilafalkan dengan suara yang terdengar oleh dirinya sendiri.", "Imam an-Nawawi, al-Adzkar")),
 dict(id="shalat", judul="Wudhu dan shalat", ket="Dari niat sampai salam", isi=SHALAT, ulama=ulama("safinah",
  "النِّيَّةُ قَصْدُ الشَّيْءِ مُقْتَرِنًا بِفِعْلِهِ وَمَحَلُّهَا الْقَلْبُ وَالتَّلَفُّظُ بِهَا سُنَّةٌ", "Niat adalah menyengaja sesuatu bersamaan dengan mengerjakannya. Tempatnya di hati, dan melafalkannya sunnah.", "Syekh Salim bin Sumair al-Hadhrami, Safinatun Najah")),
 dict(id="asma", judul="Asmaul Husna", ket="99 nama Allah", isi=ASMA, ulama=ulama("adzkar",
  "وَمَعْنَى أَحْصَاهَا حَفِظَهَا هَكَذَا فَسَّرَهُ الْبُخَارِيُّ وَالْأَكْثَرُونَ", "Arti \"menghitungnya\" adalah menghafalnya. Begitulah al-Bukhari dan kebanyakan ulama menafsirkannya.", "Imam an-Nawawi, al-Adzkar")),
]
json.dump(P, open(keluar, "w"), ensure_ascii=False, separators=(",", ":"))
with open(periksa, "w") as f:
    f.write("# Daftar periksa pelajaran\n\nDisusun otomatis oleh `alat/susun_pelajaran.py`. Tandai bila ada tulisan, latin, atau arti yang perlu diperbaiki.\n")
    for p in P:
        f.write(f"\n## {p['judul']}\n\n> {p['ulama']['arab']}\n>\n> {p['ulama']['arti']} ({p['ulama']['sumber']})\n")
        for x in p["isi"]:
            f.write(f"\n### {x['judul']}\n\n{x['sub']}. Sumber: {x['sumber']}\n" + (f"\n{x['isi']}\n" if x["isi"] else "") + "\n")
            for b in x["baris"]: f.write("- " + "  \n  ".join(filter(None, [(b["label"] + ". " if b["label"] else "") + b["arab"], b["latin"], b["arti"]])) + "\n")
print({p["id"]: len(p["isi"]) for p in P}, *catatan, sep="\n")
