#!/usr/bin/env python3
"""Menyusun latihan Jilid 1-6 untuk Naqsya.

Kata latihan Jilid 2-6 diambil utuh dari teks Al-Qur'an (rasm imla'i berharakat, edisi "simple"),
dipilih menurut kaidah tiap halaman. Kaidah tiap halaman hanya memakai bacaan yang sudah diajarkan.
Urutan pokok bahasan mengikuti metode Iqro' (KH. As'ad Humam): langsung dibaca tanpa dieja, bertahap, dan ditutup EBTA.
Isi latihannya disusun sendiri. Tambahannya: halaman bunyi mirip, dari huruf ke kata, campuran hukum nun mati, dan ulangan berjarak.
Pakai: susun_jilid.py <ara-quransimple.json> <jilid.json> <daftar-periksa.md>
"""
import json, random, re, sys
from collections import defaultdict
from rasm import *
from rasm import HAA

HURUF = "ابتثجحخدذرزسشصضطظعغفقكلمنوهي"
LATIN = "a ba ta tsa ja ḥa kha da dza ra za sa sya ṣa ḍa ṭa ẓa 'a gha fa qa ka la ma na wa ha ya".split()
C = "[ءأؤإئبةتثجحخدذرزسشصضطظعغفقكلمنهوي]"
BASMALAH = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"

mentah = json.load(open(sys.argv[1]))["quran"]
ayat = {}
BASMALAH = rapi(BASMALAH)
for v in mentah:
    t = rapi(" ".join(re.sub("[\u06D6-\u06ED]", "", v["text"]).split()))
    if v["verse"] == 1 and v["chapter"] != 1 and t.startswith(BASMALAH): t = t[len(BASMALAH):].strip()
    ayat[v["chapter"], v["verse"]] = t
assert len(ayat) == 6236

# Kata yang maknanya kurang pas berdiri sendiri untuk anak.
HINDARI = re.compile("|".join("كفر قطعن عذب عذاب قتل لعن جهنم زني زان فرج حيض نكح خنزير خمر شيط نار سقر موت مات هلك غضب ملعون خبيث ذبح دم حمي قبر فسق نفق رجس شرك جحيم ضرب سعير حريق نجس طلق شهو بغي ظلم حرب عدو يهود نصار سحر خبث سخط نزغ جاثم مجنون مجرم كذب مائة لصالو حاضري الله".split()))


sering, asal = defaultdict(int), {}
for (s, a), t in ayat.items():
    for w in t.split():
        sering[w] += 1 + (6 if s >= 78 or s == 1 else 0)
        asal[w] = max(asal.get(w, (0, 0)), (s, a))
kunci = lambda w: re.sub("^[وف](?=ال)", "", polos(w))
kata = [w for w in sorted(sering, key=lambda w: (-sering[w], w)) if not HINDARI.search(polos(w)) and polos(w) not in ("أنا", "وأنا", "لله")]  # أَنَا: alif akhirnya tidak dibaca panjang

frasa = {}
for (s, a), t in ayat.items():
    ks = t.split()
    for n in (2,):
        for i in range(len(ks) - n + 1):
            f = " ".join(ks[i:i + n])
            # Potongan dari kalimat yang menafikan bisa berbalik makna, jadi dilewati.
            if re.search(r"(^| )[وف]?[أ]?(لا|ما|لم|لن|ليس|لست|لستم|ليسوا|إن|أن|لو)$", " ".join(polos(k) for k in ks[max(0, i - 1):i])) or any(re.fullmatch("[وفأ]*(لا|ما|لم|لن|ليس|لست|ليسوا)", polos(k)) for k in ks[max(0, i - 3):i]): continue
            if f not in frasa or s > frasa[f][0]: frasa[f] = (s, a)

dipakai = set()
riwayat = {}  # halaman mana memakai pilihan yang mana, supaya bisa dibuatkan latihan tambahan
def pilih(pola, n, wajib=None, maks=6, sasaran=None, haa=False):
    """Pilih n kata yang seluruhnya cocok [pola]; utamakan juz 30 dan huruf yang belum terwakili."""
    p, q = re.compile(pola + r"\Z"), re.compile(wajib or "")
    calon = [w for w in kata if kunci(w) not in dipakai and 3 <= len(polos(w)) <= maks and p.match(w) and q.search(w) and (haa or not re.search(HAA, w))][:260]
    hasil, huruf, akar = [], defaultdict(int), set()
    while calon and len(hasil) < n:
        def nilai(w):
            ambil = sasaran(w) if sasaran else set(polos(w))
            return sum(1 / (1 + huruf[h]) for h in ambil) / max(1, len(ambil)) * 3 + min(sering[w], 40) / 40
        w = max(calon, key=nilai); calon.remove(w)
        a = re.sub("[اويىةءأإؤئ]", "", polos(w))[-3:]
        if a in akar: continue
        akar.add(a); hasil.append(w); dipakai.add(kunci(w))
        for h in (sasaran(w) if sasaran else set(polos(w))): huruf[h] += 1
    assert len(hasil) == n, (pola, wajib, len(hasil), hasil)
    riwayat[id(hasil)] = (hasil, lambda m: pilih(pola, m, wajib, maks + 1, sasaran, haa))
    return hasil

def pilih_frasa(syarat, n, sasaran, maks=15):
    calon = []
    for f, (s, a) in frasa.items():
        x, y = f.split(" ")
        if not syarat(x, y) or HINDARI.search(polos(f)) or f in dipakai: continue
        # Potongan yang maknanya menggantung (penafian, lafaz Allah, seruan) tidak dipakai.
        if re.search(r"(^| )[وف]?(لا|ما|لم|لن|ليس|إله|الله|لله|بالله|رب|يا|إلا|غير)( |$)", polos(f)) or "الله" in polos(f): continue
        if y[-1] in "اى" and len(polos(y)) < 3 or not 6 <= len(polos(f)) <= maks or len(polos(y)) < 3: continue
        calon.append((f, s))
    hasil, pakai, kt = [], defaultdict(int), defaultdict(int)
    while calon and len(hasil) < n:
        f = max(calon, key=lambda c: (-pakai[sasaran(c[0])] * 3 - 2 * sum(kt[w] for w in c[0].split()), c[1] >= 78, c[1] >= 50, c[1], -len(c[0])))
        calon.remove(f); f = f[0]; hasil.append(f); dipakai.add(f); pakai[sasaran(f)] += 1
        for w in f.split(): kt[w] += 1
    assert len(hasil) == n, hasil
    riwayat[id(hasil)] = (hasil, lambda m: pilih_frasa(syarat, m, sasaran, maks + 1))
    return hasil

AYAT_WAQAF = ((36, 76), (37, 138), (51, 21), (37, 24), (39, 33))  # satu ayat pendek untuk tiap tanda
jilid, asli = [[] for _ in range(6)], {}
PETUNJUK = {
    "Bunyi mirip": "Bunyinya hampir sama. Contohkan bedanya, lalu biarkan anak membaca.",
    "Dari huruf ke kata": "Kanan dibaca satu-satu, kiri dibaca bersambung.",
    "Fathah tegak": "Garis tegak di atas huruf dibaca panjang, sama seperti ada alif.",
    "Dibaca sangat panjang": "Layar tebal di atas alif: tarik enam ketukan, lalu masuk ke tasydid.",
    "Nun mati: campuran": "Jelas, melebur, menjadi mim, atau samar? Dengarkan huruf sesudahnya.",
    "Waqaf: pantulan lebih kuat": "Huruf qalqalah di akhir dipantulkan lebih jelas saat berhenti.",
    "Tanda waqaf": "Tunjuk tandanya, lalu berhenti atau lanjut sesuai artinya.",
    "Huruf pembuka surat": "Kanan yang tertulis, kiri cara membacanya. Huruf berlayar tebal ditarik enam ketukan.",
    "Huruf baru": "Contohkan bunyinya sekali, lalu biarkan anak membaca sendiri. Pendek saja.",
    "Ulangan": "Kata yang sudah benar tidak perlu diulang. Yang keliru, benarkan lalu ulang.",
    "Bentuk huruf saat disambung": "Hurufnya sama, hanya bentuknya berubah. Perhatikan titiknya.",
    "Huruf yang tidak menyambung ke kiri": "Huruf alif, dal, dzal, ra, zai, dan wawu tidak disambung ke huruf sesudahnya.",
    "Hamzah dan ta marbuthah": "Semua bentuk hamzah berbunyi sama. Ta bulat berbunyi ta.",
    "Membaca kata": "Baca tiap huruf sama pendeknya, jangan ada yang ditarik.",
    "Bacaan panjang dengan alif": "Yang diikuti alif dibaca dua ketukan, yang lain satu ketukan.",
    "Alif berbentuk ya": "Fathah tegak dibaca panjang aa. Ya tanpa titik sesudahnya tidak dibunyikan.",
    "Kasrah": "Garis di bawah huruf berbunyi i. Bacanya pendek.", "Kata dengan kasrah": "Bedakan bunyi a dan i dengan jelas.",
    "Dhammah": "Tanda di atas huruf ini berbunyi u. Bibir dimajukan.", "Kata dengan dhammah": "Bedakan bunyi a, i, dan u dengan jelas.",
    "Bacaan panjang dengan ya": "Ya sukun sesudah kasrah: bunyi i dipanjangkan dua ketukan.",
    "Bacaan panjang dengan wawu": "Wawu sukun sesudah dhammah: bunyi u dipanjangkan dua ketukan.",
    "Hii: ha dibaca panjang": "Kasrah tegak di bawah ha dibaca panjang seperti ada ya sukun.",
    "Huu: ha dibaca panjang": "Dhammah terbalik di atas ha dibaca panjang seperti ada wawu sukun.",
    "Alif di akhir yang tidak dibaca": "Alif sesudah wawu di akhir kata hanya ditulis, tidak dibaca.",
    "Tanwin fathah": "Dua garis di atas berbunyi an.", "Tanwin kasrah": "Dua garis di bawah berbunyi in.", "Tanwin dhammah": "Berbunyi un.", "Tanwin": "Bunyi n di akhir harus terdengar.",
    "Huruf mati (sukun)": "Huruf bersukun tidak punya bunyi vokal. Jangan ditambah e.",
    "Fathah bertemu ya mati": "Dibaca ai, lembut dan tidak ditarik.", "Fathah bertemu wawu mati": "Dibaca au, lembut dan tidak ditarik.",
    "Qalqalah: huruf mati yang memantul": "Ba, jim, dal, tha, dan qaf yang mati dipantulkan sedikit.",
    "Tasydid: huruf dobel": "Tahan sebentar pada huruf bertasydid.", "Nun dan mim bertasydid: dengung": "Dengungkan sekitar dua ketukan.",
    "Alif lam dibaca jelas (qamariyah)": "Bunyi l terdengar jelas.", "Alif lam melebur (syamsiyah)": "Bunyi l hilang, masuk ke huruf bertasydid sesudahnya.",
    "Lafaz Allah dibaca tebal": "Sesudah fathah atau dhammah, lam dibaca tebal dan panjang dua ketukan.", "Lafaz Allah dibaca tipis": "Sesudah kasrah, lam dibaca tipis dan panjang dua ketukan.",
    "Alif kecil di atas dibaca panjang": "Fathah tegak dibaca panjang aa.", "Dibaca lebih panjang: bertemu hamzah": "Layar tipis, karena bertemu hamzah: tarik empat atau lima ketukan.",
    "Waqaf: huruf terakhir dibaca mati": "Kanan bila dilanjutkan, kiri bila berhenti.", "Waqaf: ta marbuthah dibaca ha": "Saat berhenti, ta bulat berbunyi h.", "Waqaf: tanwin fathah dibaca panjang": "Saat berhenti, an menjadi aa.",
    "Izhar: nun mati dibaca jelas": "Bunyi n jelas, tanpa dengung.", "Idgham dengan dengung": "Bunyi n masuk ke huruf berikutnya sambil berdengung.", "Idgham tanpa dengung": "Bunyi n hilang ke lam atau ra, tanpa dengung.",
    "Iqlab: nun mati menjadi mim": "Bunyi n menjadi m yang berdengung.", "Ikhfa: nun mati dibaca samar": "Bunyi n samar, berdengung dua ketukan.", "Ikhfa di tengah kata": "Sama seperti ikhfa, tetapi di dalam satu kata.",
    "Mim mati bertemu ba: samar": "Bibir hampir rapat sambil berdengung.", "Mim mati bertemu mim: melebur": "Dua mim menjadi satu dengan dengung.", "Mim mati bertemu huruf lain: jelas": "Bunyi m jelas, tanpa dengung.",
}
catatan, tanpa_tambahan = [], {"Bentuk huruf saat disambung"}
def tambah(j, judul, latihan, baru=(), kolom=3):
    jilid[j - 1].append(dict(judul=judul, baru=[[sukunkan(rapi(b[0])), b[1]] for b in baru], latihan=[sukunkan(rapi(x)) for x in latihan], kolom=kolom, petunjuk="Baca pelan, satu ayat satu napas bila mampu." if judul.startswith("Surat") else ("Ujian akhir jilid. Simak saja tanpa menuntun; bila lancar, " + ("naik ke jilid berikutnya." if j < 6 else "lanjut membaca Al-Qur'an.")) if judul.startswith("EBTA") else PETUNJUK[judul]))
    asli.update({sukunkan(rapi(x)): rapi(x) for x in latihan})
    lagi = riwayat.pop(id(latihan), None)
    if lagi and judul not in tanpa_tambahan:
        for m in ((12, 9) if kolom == 3 else (10, 8, 6)):
            sebelum = set(dipakai)
            try: kata2 = lagi[1](m)
            except AssertionError: dipakai.clear(); dipakai.update(sebelum); continue
            riwayat.pop(id(kata2), None); tambah(j, judul, kata2, kolom=kolom); break
        else: catatan.append(f"{j}: {judul}")
def ulangan(j, n=12, kolom=3):
    r = random.Random(j * 100 + len(jilid[j - 1]))
    sudah = [w for h in jilid[j - 1] if h["judul"] != "Ulangan" and not h["judul"].startswith("Waqaf") and h["kolom"] >= kolom for w in h["latihan"]]
    # Seperempatnya diambil dari jilid sebelumnya supaya pelajaran lama tidak lupa.
    lama = [w for h in jilid[j - 2] if h["judul"] not in ("Ulangan", f"EBTA Jilid {j - 1}") for w in h["latihan"]] if j > 1 else []
    lama = r.sample(sorted(set(lama)), n // 4) if lama else []
    pilihan = lama + r.sample([w for w in dict.fromkeys(sudah) if w not in lama], n - len(lama))
    r.shuffle(pilihan); tambah(j, "Ulangan", pilihan, kolom=kolom)

def ebta(j, n=15, kolom=3):
    """Ujian akhir jilid: bergiliran mengambil satu kata dari tiap pokok bahasan."""
    r = random.Random(j); lewat = ("Ulangan", "Waqaf", "Surat", "Tanda", "Huruf pembuka", "Dari huruf", "Bunyi mirip")
    sumber = [r.sample(h["latihan"], len(h["latihan"])) for h in jilid[j - 1] if not h["judul"].startswith(lewat)]
    hasil = []
    while len(hasil) < n:
        for x in sumber:
            w = next((w for w in x if w not in hasil), None)
            if w and len(hasil) < n: hasil.append(w); x.remove(w)
    r.shuffle(hasil); tambah(j, f"EBTA Jilid {j}", hasil, kolom=kolom)

def acak(benih, baru, dekat, n=12):
    r = random.Random(benih); kumpulan = list(dict.fromkeys(baru + dekat))
    while True:
        h = list(baru) + [r.choice(baru * (len(dekat) // 2 if len(baru) == 1 else 2) + dekat) for _ in range(n - len(baru))]
        r.shuffle(h)
        if all(h[i] != h[i + 1] for i in range(n - 1)) and all(h[i] != h[i + 3] for i in range(n - 3)) and len(set(h)) >= min(4, len(kumpulan)) and (len(baru) > 1 or h.count(baru[0]) >= 5): return h

# Jilid 1: huruf berharakat fathah
h1 = [h + F for h in HURUF]
tambah(1, "Huruf baru", [h1[int(c)] for c in "010110001101001"], [(h1[0], LATIN[0]), (h1[1], LATIN[1])])
MIRIP = {10: "ذز", 13: "سصشث", 16: "ذظزض", 18: "اعغخ", 21: "قك", 26: "حهخ"}  # yang sering tertukar
for i in range(2, 28):
    tambah(1, "Huruf baru", acak(i, h1[i:i + 1], h1[max(0, i - 5):i], 15), [(h1[i], LATIN[i])])
    if i in MIRIP:
        p = [h + F for h in MIRIP[i]]
        tambah(1, "Bunyi mirip", acak(200 + i, p, p, 12), [(x, "") for x in p])
    if i in (9, 15, 21, 25): tambah(1, "Ulangan", acak(400 + i, h1[max(0, i - 4):i + 1], h1[:i + 1], 18))
    if i in (6, 12, 18, 23): tambah(1, "Ulangan", acak(100 + i, h1[max(0, i - 5):i + 1], h1[:i + 1], 15))
tambah(1, "EBTA Jilid 1", random.Random(1).sample(h1, 28) + [h1[5], h1[17]])

# Jilid 2: huruf sambung dan bacaan panjang
for a, b in ((1, 4), (4, 7), (11, 15), (15, 19), (19, 23), (23, 28)):
    hs = [h for h in HURUF[a:b] if h not in "دذرزو"]
    tambah(2, "Bentuk huruf saat disambung", [h + F + (h + F) * (k % 2 + 1) for k in range(12 // len(hs) + 1) for h in hs][:12],
           [((h + F) * 3, " ".join([LATIN[HURUF.index(h)]] * 3)) for h in hs[:2]])
tambah(2, "Huruf yang tidak menyambung ke kiri", [b + F + h + F + b + F for h, b in zip("دذرزودذرزودذ", "بتسكلمنقفهيج")], [("بَدَ", "bada"), ("بَرَ", "bara")])
tambah(2, "Hamzah dan ta marbuthah", ["أَ", "ءَ", "ئَ", "ؤَ", "ةَ", "تَ", "هَ", "ءَ", "أَ", "ةَ", "ؤَ", "ئَ"], [("ءَ أَ", "a"), ("ةَ", "ta")])
pf = f"(?:{C}{F})+"
kata3 = pilih(pf, 12, maks=3)
tambah(2, "Dari huruf ke kata", [x for w in map(rapi, kata3[:7]) for x in (" ".join(re.findall(f"{C}{F}", w)), w)], kolom=2)
tambah(2, "Membaca kata", kata3); tambah(2, "Membaca kata", pilih(pf, 12, maks=4)); ulangan(2)
pa = f"(?:{C}{F}ا?)+"
tambah(2, "Bacaan panjang dengan alif", ["بَا", "بَ", "تَا", "سَا", "سَ", "مَا", "قَا", "كَا", "كَ", "نَا", "لَا", "يَا"], [("بَ", "ba"), ("بَا", "baa")])
for m in (4, 5, 6): tambah(2, "Bacaan panjang dengan alif", pilih(pa, 12, F + "ا", m))
T = F + KA
tambah(2, "Fathah tegak", ["سَا", "س" + T, "سَ", "م" + T, "مَ", "مَا", "كَ", "كَا", "ك" + T, "ل" + T, "هَٰذَا", "وَهَٰذَا"], [("بَا", ""), ("ب" + T, "")])
pm = f"(?:{C}{F}ا?)*{C}{F}ى"
tambah(2, "Alif berbentuk ya", pilih(pm, 9, maks=5), [("عَلَى", "'alaa")]); ulangan(2); ebta(2)

# Jilid 3: kasrah dan dhammah
def lanjut(w):  # benar bila di Al-Qur'an kata ini pernah diikuti huruf hidup, sehingga ha-nya panjang
    return any(re.search(rf"(?:^| ){re.escape(w)} [^ا]", t) for t in ayat.values())
def halaman_ha(judul, pola, tanda, contoh):
    ws = [w for w in pilih(pola, 16, f"[{F}{K}{D}]ه{tanda}$", 7, haa=True) if lanjut(w)][:12]
    assert len(ws) >= 9, ws
    tambah(3, judul, [panjang_ha(w) for w in ws[:12 if len(ws) == 12 else 9]], contoh)
    for w in ws: asal[panjang_ha(w)] = asal[w]
pk = f"(?:{C}[{F}{K}]|(?<={F})ا|(?<={K})ي)+"
for tanda, nama, v in ((K, "Kasrah", "i"), (D, "Dhammah", "u")):
    hv = [h + tanda for h in HURUF]; lv = [x[:-1] + v for x in LATIN]
    for i in range(0, 28, 7):
        dekat = [h + t for h in HURUF[i:i + 7] for t in ((F, K) if tanda == D else (F,))]
        tambah(3, nama, acak(300 + i + ord(tanda), hv[i:i + 7], dekat, 12), [(hv[i], lv[i]), (hv[i + 1], lv[i + 1])])
    ps = f"(?:{C}[{F}{K}{D if tanda == D else ''}]|{F}ا|(?<={F})ا)+"
    for m in (4, 5): tambah(3, f"Kata dengan {nama.lower()}", pilih(ps, 12, tanda, m))
    if tanda == K:
        tambah(3, "Bacaan panjang dengan ya", ["بِي", "بِ", "فِي", "سِي", "سِ", "نِي", "لِي", "دِي", "دِ", "رِي", "قِي", "مِي"], [("بِ", "bi"), ("بِي", "bii")])
        for m in (5, 6): tambah(3, "Bacaan panjang dengan ya", pilih(pk, 12, K + "ي(?![\u064B-\u0652])", m))
        halaman_ha("Hii: ha dibaca panjang", pk, K, [("بِهِ"[:-1] + "\u0656", "bihii")])
        ulangan(3)
pv = f"(?:{C}[{F}{K}{D}]|(?<={F})ا|(?<={K})ي|(?<={D})و)+"
tambah(3, "Bacaan panjang dengan wawu", ["بُو", "بُ", "نُو", "سُو", "سُ", "ذُو", "قُو", "كُو", "كُ", "رُو", "لُو", "مُو"], [("بُ", "bu"), ("بُو", "buu")])
for m in (5, 6): tambah(3, "Bacaan panjang dengan wawu", pilih(pv, 12, D + "و(?![\u064B-\u0652])", m))
halaman_ha("Huu: ha dibaca panjang", pv, D, [("لَهُ"[:-1] + "\u0657", "lahuu")])
tambah(3, "Alif di akhir yang tidak dibaca", pilih(pv + "ا", 9, D + "وا$", 7), [("قَالُوا", "qaaluu")])
tambah(3, "Fathah tegak", ["هَٰذَا", "ذَٰلِكَ", "هَٰذِهِ", "كَذَٰلِكَ", "أُولَٰئِكَ", "فَذَٰلِكَ", "هَٰؤُلَاءِ", "وَذَٰلِكَ", "وَهَٰذَا"], [("هَٰذَا", "")]); ulangan(3); ebta(3)

# Jilid 4: tanwin, sukun, qalqalah
pt = pv[:-2] + f")+(?:{C}[{DT}{KT}]|{C}{FT}[اى]?)" ; pt = f"(?:{C}[{F}{K}{D}]|(?<={F})ا|(?<={K})ي|(?<={D})و)+(?:{C}[{DT}{KT}]|{C}{FT}[اى]?)"
for t, nama, k in ((FT, "Tanwin fathah", ("بًا", "ban")), (KT, "Tanwin kasrah", ("بٍ", "bin")), (DT, "Tanwin dhammah", ("بٌ", "bun"))):
    tambah(4, nama, pilih(pt, 12, t, 5), [k])
tambah(4, "Tanwin", pilih(pt, 12, maks=6)); ulangan(4)
V = f"{C}[{F}{K}{D}]"
ds = lambda S: f"(?:{V}|(?<={F})ا|(?<={K})ي|(?<={D})و|(?<=[{F}{K}{D}])[{S}]{SU})+(?:(?<={D}و)ا|{C}[{DT}{KT}]|{C}{FT}[اى]?)?"
mati = lambda w: set(re.findall(f"(.){SU}", w))
nj = f"^(?!.*ن{SU}[^ءأإهعحغخ])"  # nun mati yang dengung/samar baru diajarkan di Jilid 5-6
sudah = "ي"
tambah(4, "Fathah bertemu ya mati", pilih(ds(sudah), 12, f".*{F}ي{SU}", 6), [("بَيْ", "bai")]); sudah += "و"
tambah(4, "Fathah bertemu wawu mati", pilih(ds(sudah), 12, f".*{F}و{SU}", 6), [("بَوْ", "bau")])
def halaman_mati(judul, S, k):  # hanya memakai huruf mati yang sudah diajarkan
    global sudah
    sudah += S
    tambah(4, judul, pilih(ds(sudah), 12, nj + f".*[{S}]{SU}", 6, lambda w: mati(w) & set(S)), k)
halaman_mati("Huruf mati (sukun)", "م", [("لَمْ", "")]); halaman_mati("Huruf mati (sukun)", "ن", [("مَنْ", "")]); ulangan(4)
halaman_mati("Qalqalah: huruf mati yang memantul", "قط", [("بَقْ", ""), ("بَطْ", "")])
halaman_mati("Qalqalah: huruf mati yang memantul", "بجد", [("بَبْ", ""), ("بَجْ", ""), ("بَدْ", "")])
halaman_mati("Huruf mati (sukun)", "سشصض", [("بَسْ", ""), ("بَصْ", "")]); halaman_mati("Huruf mati (sukun)", "لرتكفغ", [("بَلْ", ""), ("بَرْ", "")])
halaman_mati("Huruf mati (sukun)", "ثحخذزظ", [("بَحْ", ""), ("بَخْ", "")]); halaman_mati("Huruf mati (sukun)", "عهءأؤئ", [("بَعْ", ""), ("بَأْ", "")])
ulangan(4); ebta(4)

# Jilid 5: tasydid, alif lam, waqaf
SEMUA = HURUF[1:] + "ءأؤئ"
dasar = f"{V}|(?<={F})ا|(?<={K})ي|(?<={D})و|(?<=[{F}{K}{D}])[{SEMUA}]{SU}|(?<=[{F}{K}{D}])[{SEMUA}]{SY}[{F}{K}{D}]"
akhir = f"(?:(?<={D}و)ا|(?<={F})ى|{C}{SY}?[{DT}{KT}]|{C}{SY}?{FT}[اى]?)?"
p5 = f"(?:{dasar})+{akhir}"
syd = lambda w: set(re.findall(f"(.){SY}", w))
tanpa_dengung = f"^(?!.*ن{SU}[^ءأإهعحغخ])(?!.*[نم]{SY})"
nn = f"^(?!.*ن{SU}[^ءأإهعحغخ])"
dasar0 = f"{V}|(?<={F})ا|(?<={K})ي|(?<={D})و|(?<=[{F}{K}{D}])[{SEMUA}]{SU}"  # belum memakai tasydid
akhir0 = f"(?:(?<={D}و)ا|(?<={F})ى|{C}[{DT}{KT}]|{C}{FT}[اى]?)?"
pq = f"(?:[وف]{F})?ال{SU}(?:{dasar0})+{akhir0}"; psy = f"(?:[وف]{F})?ال(?:[{SEMUA}]{SY}[{F}{K}{D}])(?:{dasar})*{akhir}"
awal = lambda w: {re.sub("^[وف]", "", polos(w))[2]}
def cek(daftar):
    daftar = [rapi(f) for f in daftar]
    semua = " | ".join(ayat.values())
    for f in daftar:
        assert re.search(rf"(?:^|[ |]){re.escape(f)}(?:$|[ |])", semua), f
        if " " in f: f in frasa or frasa.setdefault(f, next(k for k, t in ayat.items() if f in t))
    return daftar
def waqaf(w):
    if re.search(f"{FT}[اى]?$", w) and not w.endswith("ة" + FT): return re.sub(f"{FT}([اى]?)$", F + r"\1", w)
    return re.sub(f"ة[{F}{K}{D}{FT}{DT}{KT}]$", "ه" + SU, w) if "ة" in w[-2:] else re.sub(f"[{F}{K}{D}{DT}{KT}]$", SU, w)
def halaman_waqaf(j, judul, ws):
    cek(ws); tambah(j, judul, [x for w in map(rapi, ws) for x in (w, waqaf(w))], [(ws[0], "bila lanjut"), (waqaf(rapi(ws[0])), "bila berhenti")], 2)
nunmati = lambda x: bool(re.search(f"(?:ن{SU}|[{DT}{KT}]|{FT}[اى]?)$", x))
depan = lambda f: f.split(" ")[1][0]
def aturan(j, judul, huruf, baru, kali=1):
    # Di Jilid 5 belum ada ikhfa dan alif lam yang melebur.
    boleh = lambda x, y: j == 6 or not re.search(f"ن{SU}[^ءأإهعحغخ]|ال.{SY}", x + " " + y)
    for i in range(kali):
        tambah(j, judul, pilih_frasa(lambda x, y: nunmati(x) and y[0] in huruf and boleh(x, y), 8, depan), baru if i == 0 else (), 2)

for m in (7, 8): tambah(5, "Alif lam dibaca jelas (qamariyah)", pilih(pq, 10, nn, m, awal), [("اَلْ", "")] if m == 7 else (), 2)
halaman_waqaf(5, "Waqaf: huruf terakhir dibaca mati", ["الْعَالَمِينَ", "الْفَلَقِ", "حَسَدَ", "الْقَدْرِ"])
halaman_waqaf(5, "Waqaf: ta marbuthah dibaca ha", ["الْقَارِعَةُ", "رَاضِيَةٍ", "حَامِيَةٌ", "الْآخِرَةَ"])
halaman_waqaf(5, "Waqaf: tanwin fathah dibaca panjang", ["أَفْوَاجًا", "أَحَدًا", "يُسْرًا", "نَارًا"])
tambah(5, "Dibaca lebih panjang: bertemu hamzah", pilih(f"(?:{dasar0}|آ)+{akhir0}", 12, nn + f".*(?:{F}ا|{K}ي|{D}و)[ءئؤأ]", 7), [("جَاءَ", "")]); ulangan(5, 10, 2)
for m in (5, 6): tambah(5, "Tasydid: huruf dobel", pilih(p5, 12, tanpa_dengung + f".*{SY}", m, syd), [("رَبَّ", "")] if m == 5 else ())
tambah(5, "Nun dan mim bertasydid: dengung", pilih(p5, 12, nn + f".*[نم]{SY}", 6), [("إِنَّ", ""), ("ثُمَّ", "")])
aturan(5, "Izhar: nun mati dibaca jelas", "أإعحغخه", [("مَنْ آمَنَ", "")])
aturan(5, "Idgham dengan dengung", "ينمو", [("مَنْ يَقُولُ", "")], 2)
for m in (7, 8): tambah(5, "Alif lam melebur (syamsiyah)", pilih(psy, 10, nn, m, awal), [("اَلشَّ", "")] if m == 7 else (), 2)
tambah(5, "Lafaz Allah dibaca tebal", cek(["هُوَ اللَّهُ", "إِنَّ اللَّهَ", "نَصْرُ اللَّهِ", "رَسُولُ اللَّهِ", "عَبْدُ اللَّهِ", "خَلَقَ اللَّهُ", "سُبْحَانَ اللَّهِ", "نَاقَةَ اللَّهِ"]), [("هُوَ اللَّهُ", "")], 2)
tambah(5, "Lafaz Allah dibaca tipis", cek(["بِسْمِ اللَّهِ", "بِاللَّهِ", "الْحَمْدُ لِلَّهِ", "دِينِ اللَّهِ", "سَبِيلِ اللَّهِ", "آيَاتِ اللَّهِ", "بِإِذْنِ اللَّهِ", "رَحْمَةِ اللَّهِ"]), [("بِسْمِ اللَّهِ", "")], 2)
aturan(5, "Idgham tanpa dengung", "لر", [("مِنْ رَبِّهِمْ", "")])
tambah(5, "Dibaca sangat panjang", cek(["الضَّالِّينَ", "الْحَاقَّةُ", "الطَّامَّةُ", "الصَّاخَّةُ", "دَابَّةٍ", "كَافَّةً", "خَاصَّةً", "صَوَافَّ"]), [("الضَّالِّينَ", "")], 2)
ulangan(5, 10, 2); ebta(5, 16, 2)

# Jilid 6: iqlab, ikhfa, mim mati, waqaf, huruf pembuka surat, lalu surat pendek
IKHFA = "تثجدذزسشصضطظفقك"
aturan(6, "Iqlab: nun mati menjadi mim", "ب", [("مِنْ بَعْدِ", "")])
aturan(6, "Ikhfa: nun mati dibaca samar", IKHFA, [("مِنْ قَبْلِ", "")], 2)
tambah(6, "Ikhfa di tengah kata", pilih(p5, 12, f"ن{SU}[{IKHFA}]", 6, lambda w: set(re.findall(f"ن{SU}(.)", w))), [("أَنْتَ", "")])
campur = [pilih_frasa(lambda x, y, H=H: nunmati(x) and y[0] in H, n, depan) for H, n in (("أإعحغخه", 2), ("ينمو", 2), ("لر", 2), ("ب", 1), (IKHFA, 3))]
campur = [w for x in campur for w in x]; random.Random(66).shuffle(campur); tambah(6, "Nun mati: campuran", campur, kolom=2)
mm = lambda x: x.endswith("م" + SU)
for judul, syarat, b in (("Mim mati bertemu ba: samar", lambda x, y: mm(x) and y[0] == "ب", "تَرْمِيهِمْ بِحِجَارَةٍ"),
                         ("Mim mati bertemu mim: melebur", lambda x, y: mm(x) and y[0] == "م", "لَهُمْ مَا"),
                         ("Mim mati bertemu huruf lain: jelas", lambda x, y: mm(x) and y[0] not in "بما", "لَكُمْ دِينُكُمْ")):
    cek([b]); tambah(6, judul, pilih_frasa(syarat, 8, depan if "lain" in judul else (lambda f: f.split(" ")[0])), [(b, "")], 2)
ulangan(6, 10, 2)
halaman_waqaf(6, "Waqaf: pantulan lebih kuat", ["الْفَلَقِ", "أَحَدٌ", "كَسَبَ", "الْبُرُوجِ"])
bertanda = {(v["chapter"], v["verse"]): rapi(" ".join(v["text"].split())) for v in mentah}
TANDA = (("م", "harus berhenti"), ("قلى", "sebaiknya berhenti"), ("ج", "boleh berhenti"), ("صلى", "sebaiknya lanjut"), ("لا", "jangan berhenti"))
tambah(6, "Tanda waqaf", [bertanda[k] for k in AYAT_WAQAF], TANDA, 1)
PEMBUKA = (("الٓمٓ", 2, "أَلِفْ لَامْ مِيمْ"), ("الٓرٰ", 10, "أَلِفْ لَامْ رَا"), ("الٓمٓرٰ", 13, "أَلِفْ لَامْ مِيمْ رَا"), ("الٓمٓصٓ", 7, "أَلِفْ لَامْ مِيمْ صَادْ"),
           ("طٰهٰ", 20, "طَا هَا"), ("يٰسٓ", 36, "يَا سِينْ"), ("حٰمٓ", 40, "حَا مِيمْ"), ("طٰسٓ", 27, "طَا سِينْ"), ("طٰسٓمٓ", 26, "طَا سِينْ مِيمْ"),
           ("صٓ", 38, "صَادْ"), ("قٓ", 50, "قَافْ"), ("نٓ", 68, "نُونْ"), ("عٓسٓقٓ", 42, "عَيْنْ سِينْ قَافْ"), ("كٓهٰيٰعٓصٓ", 19, "كَافْ هَا يَا عَيْنْ صَادْ"))
for i in (0, 7):
    for tulisan, surat, _ in PEMBUKA[i:i + 7]: assert polos(ayat[surat, 2 if surat == 42 else 1]).split()[0] == polos(tulisan.replace("\u0653", "")), tulisan
    tambah(6, "Huruf pembuka surat", [x for t, _, b in PEMBUKA[i:i + 7] for x in (t, b)], kolom=2)
for s, nama in ((1, "Al-Fatihah"), (114, "An-Nas"), (113, "Al-Falaq"), (112, "Al-Ikhlas"), (110, "An-Nashr"), (108, "Al-Kautsar"), (106, "Quraisy"), (103, "Al-'Ashr")):
    isi = [t for (x, _), t in sorted(ayat.items()) if x == s]
    tambah(6, f"Surat {nama}", isi if s == 1 else [BASMALAH] + isi, kolom=1)
ebta(6, 16, 2)

for h in jilid[5]:  # tanda waqaf menempel pada kata sebelumnya, tidak terpisah saat ganti baris
    if h["judul"] == "Tanda waqaf": h["latihan"] = [re.sub(" ([ۘۗۚۖۙ])", "\u00a0\\1", x) for x in h["latihan"]]
for h in (h for hal in jilid for h in hal):  # latin tidak ditampilkan; yang disimpan hanya keterangan cara membaca
    h["baru"] = [(a, b if b.startswith("bila ") or b.endswith((" berhenti", " lanjut")) else "") for a, b in h["baru"]]
# Layar tipis baru dipakai mulai halaman yang mengajarkannya; sebelum itu anak belum mengenal tandanya.
MULAI = next((j, n) for j, hal in enumerate(jilid) for n, h in enumerate(hal) if h["judul"].startswith("Dibaca lebih panjang"))
hias = lambda o, tipis: [[a if isinstance(a, int) else hias(a, tipis) for a in o] if isinstance(o, (list, tuple)) else {k: hias(v, tipis) for k, v in o.items()} if isinstance(o, dict) else lafaz(o, tipis) if isinstance(o, str) else o][0]
tampil = [[hias(h, (j, n) >= MULAI) for n, h in enumerate(hal)] for j, hal in enumerate(jilid)]
open(sys.argv[2], "w").write(json.dumps(tampil, ensure_ascii=False, separators=(",", ":")))
with open(sys.argv[3], "w") as f:
    f.write("# Daftar periksa Jilid 1-6\n\nKata Jilid 2-6 diambil dari teks Al-Qur'an; angka di belakangnya adalah surat:ayat contoh tempat kata itu ada.\n")
    for j, hal in enumerate(jilid, 1):
        f.write(f"\n## Jilid {j}\n")
        for n, h in enumerate(hal, 1):
            f.write(f"\n**Halaman {n}. {h['judul']}**" + (" (contoh: " + ", ".join(a + (f" = {b}" if b else "") for a, b in h["baru"]) + ")" if h["baru"] else "") + "\n\n")
            f.write(f"Petunjuk: {h['petunjuk']}\n\n")
            for x in h["latihan"]:
                x0 = asli.get(x, x); k = frasa.get(x0) if " " in x else asal.get(x0) or asal.get(x)
                f.write(f"- {x}" + (f" ({k[0]}:{k[1]})" if k and not h["judul"].startswith("Surat") and j > 1 else "") + "\n")
print([len(h) for h in jilid], sum(map(len, jilid)))
daftar = open(sys.argv[3]).read(); batas = daftar.index("**Halaman", daftar.index("Dibaca lebih panjang") - 14); open(sys.argv[3], "w").write(lafaz(daftar[:batas], False) + lafaz(daftar[batas:]))
print("tanpa halaman tambahan:", catatan)
