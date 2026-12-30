#!/usr/bin/env python3
"""Menyusun latihan Jilid 1-6 untuk Naqsya.

Kata latihan Jilid 2-6 diambil utuh dari teks Al-Qur'an (rasm imla'i berharakat, edisi "simple"),
dipilih menurut kaidah tiap halaman. Kaidah tiap halaman hanya memakai bacaan yang sudah diajarkan.
Pakai: susun_jilid.py <ara-quransimple.json> <jilid.json> <daftar-periksa.md>
"""
import json, random, re, sys
from collections import defaultdict

F, D, K, FT, DT, KT, SY, SU, KA = "\u064E", "\u064F", "\u0650", "\u064B", "\u064C", "\u064D", "\u0651", "\u0652", "\u0670"
HURUF = "ابتثجحخدذرزسشصضطظعغفقكلمنوهي"
LATIN = "a ba ta tsa ja ḥa kha da dza ra za sa sya ṣa ḍa ṭa ẓa 'a gha fa qa ka la ma na wa ha ya".split()
C = "[ءأؤإئبةتثجحخدذرزسشصضطظعغفقكلمنهوي]"
BASMALAH = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"

rapi = lambda s: re.sub("([\u064B-\u0650])\u0651", "\u0651\\1", s)  # tasydid selalu ditulis sebelum harakat
mentah = json.load(open(sys.argv[1]))["quran"]
ayat = {}
BASMALAH = rapi(BASMALAH)
for v in mentah:
    t = rapi(" ".join(re.sub("[\u06D6-\u06ED]", "", v["text"]).split()))
    if v["verse"] == 1 and v["chapter"] != 1 and t.startswith(BASMALAH): t = t[len(BASMALAH):].strip()
    ayat[v["chapter"], v["verse"]] = t
assert len(ayat) == 6236

# Kata yang maknanya kurang pas berdiri sendiri untuk anak.
HINDARI = re.compile("|".join("كفر عذب عذاب قتل لعن جهنم زني زان فرج حيض نكح خنزير خمر شيط نار سقر موت مات هلك غضب ملعون خبيث ذبح دم حمي قبر فسق نفق رجس شرك جحيم ضرب سعير حريق نجس طلق شهو بغي ظلم حرب عدو يهود نصار سحر خبث سخط نزغ جاثم مجنون مجرم كذب مائة لصالو حاضري الله".split()))
polos = lambda s: re.sub("[\u064B-\u0652\u0670]", "", s)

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
HAA = f"[{F}{K}{D}]ه[{K}{D}]$"   # ha kata ganti sesudah vokal pendek: panjangnya diajarkan tersendiri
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
    return hasil

jilid, asli = [[] for _ in range(6)], {}
PETUNJUK = {
    "Huruf baru": "Contohkan bunyinya sekali, lalu biarkan anak membaca sendiri. Pendek saja.",
    "Ulangan": "Kalau masih banyak yang keliru, ulangi dulu halaman sebelumnya.",
    "Bentuk huruf saat disambung": "Hurufnya sama, hanya bentuknya berubah. Perhatikan titiknya.",
    "Huruf yang tidak menyambung ke kiri": "Huruf dal, dzal, ra, zai, dan wawu tidak disambung ke huruf sesudahnya.",
    "Hamzah dan ta marbuthah": "Semua bentuk hamzah berbunyi sama. Ta bulat berbunyi ta.",
    "Membaca kata": "Baca tiap huruf sama pendeknya, jangan ada yang ditarik.",
    "Bacaan panjang dengan alif": "Yang diikuti alif dibaca dua ketukan, yang lain satu ketukan.",
    "Alif berbentuk ya": "Ya tanpa titik di akhir kata dibaca seperti alif: panjang aa.",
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
    "Lafaz Allah dibaca tebal": "Sesudah fathah atau dhammah, lam dibaca tebal.", "Lafaz Allah dibaca tipis": "Sesudah kasrah, lam dibaca tipis.",
    "Alif kecil di atas dibaca panjang": "Fathah tegak dibaca panjang aa.", "Dibaca lebih panjang: bertemu hamzah": "Bacaan panjang yang diikuti hamzah ditarik lebih lama.",
    "Waqaf: huruf terakhir dibaca mati": "Kanan bila dilanjutkan, kiri bila berhenti.", "Waqaf: ta marbuthah dibaca ha": "Saat berhenti, ta bulat berbunyi h.", "Waqaf: tanwin fathah dibaca panjang": "Saat berhenti, an menjadi aa.",
    "Izhar: nun mati dibaca jelas": "Bunyi n jelas, tanpa dengung.", "Idgham dengan dengung": "Bunyi n masuk ke huruf berikutnya sambil berdengung.", "Idgham tanpa dengung": "Bunyi n hilang ke lam atau ra, tanpa dengung.",
    "Iqlab: nun mati menjadi mim": "Bunyi n menjadi m yang berdengung.", "Ikhfa: nun mati dibaca samar": "Bunyi n samar, berdengung dua ketukan.", "Ikhfa di tengah kata": "Sama seperti ikhfa, tetapi di dalam satu kata.",
    "Mim mati bertemu ba: samar": "Bibir hampir rapat sambil berdengung.", "Mim mati bertemu mim: melebur": "Dua mim menjadi satu dengan dengung.", "Mim mati bertemu huruf lain: jelas": "Bunyi m jelas, tanpa dengung.",
}
def sukunkan(t):
    """Ya dan wawu mati pada bacaan panjang diberi sukun, seperti kebiasaan mushaf Indonesia."""
    ks = t.split(" "); hasil = []
    for i, w in enumerate(ks):
        wasal = i + 1 < len(ks) and ks[i + 1].startswith("ا")       # sebelum hamzah wasal bacaannya tidak panjang
        x = re.sub(f"(?<={K})ي(?![{FT}-{SU}{KA}])", "ي" + SU, w)
        if not re.match(f"[وفكبل]?[{F}{K}]?أ{D}ول", w): x = re.sub(f"(?<={D})و(?![{FT}-{SU}{KA}])", "و" + SU, x)   # wawu ulaaika tidak dibaca
        if wasal: x = re.sub(f"([يو]){SU}(ا?)$", r"\1\2", x) if x != w else x
        elif i + 1 < len(ks) and re.search(HAA, x) and not re.search("(الله|لله|إله)$", polos(x)):  # ha pada lafaz Allah bukan kata ganti
            x = panjang_ha(x)
        hasil.append(x)
    return " ".join(hasil)
panjang_ha = lambda w: w[:-1] + ("\u0656" if w[-1] == K else "\u0657")
def tambah(j, judul, latihan, baru=(), kolom=3):
    jilid[j - 1].append(dict(judul=judul, baru=[[sukunkan(rapi(b[0])), b[1]] for b in baru], latihan=[sukunkan(rapi(x)) for x in latihan], kolom=kolom, petunjuk="Baca pelan, satu ayat satu napas bila mampu." if judul.startswith("Surat") else PETUNJUK[judul]))
    asli.update({sukunkan(rapi(x)): rapi(x) for x in latihan})
def ulangan(j, n=12, kolom=3):
    r = random.Random(j * 100 + len(jilid[j - 1]))
    sudah = [w for h in jilid[j - 1] if h["judul"] != "Ulangan" and not h["judul"].startswith("Waqaf") and h["kolom"] == kolom for w in h["latihan"]]
    tambah(j, "Ulangan", r.sample(list(dict.fromkeys(sudah)), n), kolom=kolom)

def acak(benih, baru, dekat, n=12):
    r = random.Random(benih); kumpulan = list(dict.fromkeys(baru + dekat))
    while True:
        h = list(baru) + [r.choice(baru * (len(dekat) // 2 if len(baru) == 1 else 2) + dekat) for _ in range(n - len(baru))]
        r.shuffle(h)
        if all(h[i] != h[i + 1] for i in range(n - 1)) and all(h[i] != h[i + 3] for i in range(n - 3)) and len(set(h)) >= min(4, len(kumpulan)) and (len(baru) > 1 or h.count(baru[0]) >= 5): return h

# Jilid 1: huruf berharakat fathah
h1 = [h + F for h in HURUF]
tambah(1, "Huruf baru", [h1[int(c)] for c in "010110001101001"], [(h1[0], LATIN[0]), (h1[1], LATIN[1])])
for i in range(2, 28):
    tambah(1, "Huruf baru", acak(i, h1[i:i + 1], h1[max(0, i - 5):i], 15), [(h1[i], LATIN[i])])
    if i in (6, 12, 18, 23, 27): tambah(1, "Ulangan", acak(100 + i, h1[max(0, i - 5):i + 1], h1[:i + 1], 15))

# Jilid 2: huruf sambung dan bacaan panjang
for a, b in ((1, 4), (4, 7), (11, 15), (15, 19), (19, 23), (23, 28)):
    hs = [h for h in HURUF[a:b] if h not in "دذرزو"]
    tambah(2, "Bentuk huruf saat disambung", [h + F + (h + F) * (k % 2 + 1) for k in range(12 // len(hs) + 1) for h in hs][:12],
           [((h + F) * 3, " ".join([LATIN[HURUF.index(h)]] * 3)) for h in hs[:2]])
tambah(2, "Huruf yang tidak menyambung ke kiri", [b + F + h + F + b + F for h, b in zip("دذرزودذرزودذ", "بتسكلمنقفهيج")], [("بَدَ", "bada"), ("بَرَ", "bara")])
tambah(2, "Hamzah dan ta marbuthah", ["أَ", "ءَ", "ئَ", "ؤَ", "ةَ", "تَ", "هَ", "ءَ", "أَ", "ةَ", "ؤَ", "ئَ"], [("ءَ أَ", "a"), ("ةَ", "ta")])
pf = f"(?:{C}{F})+"
tambah(2, "Membaca kata", pilih(pf, 12, maks=3)); tambah(2, "Membaca kata", pilih(pf, 12, maks=4)); ulangan(2)
pa = f"(?:{C}{F}ا?)+"
tambah(2, "Bacaan panjang dengan alif", ["بَا", "بَ", "تَا", "سَا", "سَ", "مَا", "قَا", "كَا", "كَ", "نَا", "لَا", "يَا"], [("بَ", "ba"), ("بَا", "baa")])
for m in (4, 5, 6): tambah(2, "Bacaan panjang dengan alif", pilih(pa, 12, F + "ا", m))
pm = f"(?:{C}{F}ا?)*{C}{F}ى"
tambah(2, "Alif berbentuk ya", pilih(pm, 9, maks=5), [("عَلَى", "'alaa")]); ulangan(2); ulangan(2)

# Jilid 3: kasrah dan dhammah
def lanjut(w):  # benar bila di Al-Qur'an kata ini pernah diikuti huruf hidup, sehingga ha-nya panjang
    return any(re.search(rf"(?:^| ){re.escape(w)} [^ا]", t) for t in ayat.values())
def halaman_ha(judul, pola, tanda, contoh):
    ws = [w for w in pilih(pola, 16, f"[{F}{K}{D}]ه{tanda}$", 7, haa=True) if lanjut(w)][:12]
    assert len(ws) >= 9, ws
    tambah(3, judul, [panjang_ha(w) for w in ws[:12 if len(ws) == 12 else 9]], contoh)
    for w in ws: asal[panjang_ha(w)] = asal[w]
for tanda, nama, v in ((K, "Kasrah", "i"), (D, "Dhammah", "u")):
    hv = [h + tanda for h in HURUF]; lv = [x[:-1] + v for x in LATIN]
    for i in range(0, 28, 7):
        dekat = [h + t for h in HURUF[i:i + 7] for t in ((F, K) if tanda == D else (F,))]
        tambah(3, nama, acak(300 + i + ord(tanda), hv[i:i + 7], dekat, 12), [(hv[i], lv[i]), (hv[i + 1], lv[i + 1])])
    ps = f"(?:{C}[{F}{K}{D if tanda == D else ''}]|{F}ا|(?<={F})ا)+"
    for m in (4, 5): tambah(3, f"Kata dengan {nama.lower()}", pilih(ps, 12, tanda, m))
    if tanda == K:
        pk = f"(?:{C}[{F}{K}]|(?<={F})ا|(?<={K})ي)+"
        tambah(3, "Bacaan panjang dengan ya", ["بِي", "بِ", "فِي", "سِي", "سِ", "نِي", "لِي", "دِي", "دِ", "رِي", "قِي", "مِي"], [("بِ", "bi"), ("بِي", "bii")])
        for m in (5, 6): tambah(3, "Bacaan panjang dengan ya", pilih(pk, 12, K + "ي(?![\u064B-\u0652])", m))
        ulangan(3)
pv = f"(?:{C}[{F}{K}{D}]|(?<={F})ا|(?<={K})ي|(?<={D})و)+"
tambah(3, "Bacaan panjang dengan wawu", ["بُو", "بُ", "نُو", "سُو", "سُ", "ذُو", "قُو", "كُو", "كُ", "رُو", "لُو", "مُو"], [("بُ", "bu"), ("بُو", "buu")])
for m in (5, 6): tambah(3, "Bacaan panjang dengan wawu", pilih(pv, 12, D + "و(?![\u064B-\u0652])", m))
halaman_ha("Hii: ha dibaca panjang", pv, K, [("بِهِ"[:-1] + "\u0656", "bihii")])
halaman_ha("Huu: ha dibaca panjang", pv, D, [("لَهُ"[:-1] + "\u0657", "lahuu")])
tambah(3, "Alif di akhir yang tidak dibaca", pilih(pv + "ا", 9, D + "وا$", 7), [("قَالُوا", "qaaluu")]); ulangan(3); ulangan(3)

# Jilid 4: tanwin, sukun, qalqalah
pt = pv[:-2] + f")+(?:{C}[{DT}{KT}]|{C}{FT}[اى]?)" ; pt = f"(?:{C}[{F}{K}{D}]|(?<={F})ا|(?<={K})ي|(?<={D})و)+(?:{C}[{DT}{KT}]|{C}{FT}[اى]?)"
for t, nama, k in ((FT, "Tanwin fathah", ("بًا", "ban")), (KT, "Tanwin kasrah", ("بٍ", "bin")), (DT, "Tanwin dhammah", ("بٌ", "bun"))):
    tambah(4, nama, pilih(pt, 12, t, 5), [k])
tambah(4, "Tanwin", pilih(pt, 12, maks=6)); ulangan(4)
V = f"{C}[{F}{K}{D}]"
ds = lambda S: f"(?:{V}|(?<={F})ا|(?<={K})ي|(?<={D})و|(?<=[{F}{K}{D}])[{S}]{SU})+(?:(?<={D}و)ا|{C}[{DT}{KT}]|{C}{FT}[اى]?)?"
mati = lambda w: set(re.findall(f"(.){SU}", w))
for S, k in (("لمن", ("مَنْ", "man")), ("سشصض", ("بَسْ", "bas")), ("ثحخذزظ", ("بَحْ", "baḥ")), ("تركفغ", ("بَرْ", "bar")), ("عهء", ("بَعْ", "ba'"))):
    S2 = S + ("أؤئ" if "ء" in S else "")
    # Nun sukun yang dibaca dengung/samar baru diajarkan di Jilid 6; di sini hanya yang jelas atau di akhir kata.
    pakai = ds(S2)
    saring = f"^(?!.*ن{SU}[^ءأإهعحغخ]).*[{S2}]{SU}"
    tambah(4, "Huruf mati (sukun)", pilih(pakai, 12, saring, 6, mati), [k])
SEM = "لمنسشصضثحخذزظتركفغعهءأؤئ"
nj = f"^(?!.*ن{SU}[^ءأإهعحغخ])"
tambah(4, "Fathah bertemu ya mati", pilih(ds(SEM + "ي"), 12, nj + f".*{F}ي{SU}", 6), [("بَيْ", "bai")])
tambah(4, "Fathah bertemu wawu mati", pilih(ds(SEM + "و"), 12, nj + f".*{F}و{SU}", 6), [("بَوْ", "bau")]); ulangan(4)
for S, k in (("قط", (("بَقْ", "baq"), ("بَطْ", "baṭ"))), ("بجد", (("بَبْ", "bab"), ("بَجْ", "baj"), ("بَدْ", "bad")))):
    tambah(4, "Qalqalah: huruf mati yang memantul", pilih(ds(SEM + "يوقطبجد"), 12, nj + f".*[{S}]{SU}", 6, lambda w, S=S: mati(w) & set(S)), k)
ulangan(4); ulangan(4)

# Jilid 5: tasydid, alif lam, waqaf
SEMUA = HURUF[1:] + "ءأؤئ"
dasar = f"{V}|(?<={F})ا|(?<={K})ي|(?<={D})و|(?<=[{F}{K}{D}])[{SEMUA}]{SU}|(?<=[{F}{K}{D}])[{SEMUA}]{SY}[{F}{K}{D}]"
akhir = f"(?:(?<={D}و)ا|(?<={F})ى|{C}{SY}?[{DT}{KT}]|{C}{SY}?{FT}[اى]?)?"
p5 = f"(?:{dasar})+{akhir}"
syd = lambda w: set(re.findall(f"(.){SY}", w))
tanpa_dengung = f"^(?!.*ن{SU}[^ءأإهعحغخ])(?!.*[نم]{SY})"
for m in (5, 6): tambah(5, "Tasydid: huruf dobel", pilih(p5, 12, tanpa_dengung + f".*{SY}", m, syd), [("رَبَّ", "rabba")] if m == 5 else ())
tambah(5, "Nun dan mim bertasydid: dengung", pilih(p5, 12, f"^(?!.*ن{SU}[^ءأإهعحغخ]).*[نم]{SY}", 6), [("إِنَّ", "inna"), ("ثُمَّ", "tsumma")]); ulangan(5)
al = lambda isi: f"(?:[وف]{F}|ب{K})?ال{isi}(?:{dasar})*{akhir}"
pq = f"(?:[وف]{F})?ال{SU}(?:{dasar})+{akhir}"; psy = f"(?:[وف]{F})?ال(?:[{SEMUA}]{SY}[{F}{K}{D}])(?:{dasar})*{akhir}"
awal = lambda w: {re.sub("^[وف]", "", polos(w))[2]}
nn = f"^(?!.*ن{SU}[^ءأإهعحغخ])"
for m in (7, 8): tambah(5, "Alif lam dibaca jelas (qamariyah)", pilih(pq, 10, nn, m, awal), [("اَلْ", "al")] if m == 7 else (), 2)
for m in (7, 8): tambah(5, "Alif lam melebur (syamsiyah)", pilih(psy, 10, nn, m, awal), [("اَلشَّ", "asy-sya")] if m == 7 else (), 2)
def cek(daftar):
    daftar = [rapi(f) for f in daftar]
    semua = " | ".join(ayat.values())
    for f in daftar:
        assert re.search(rf"(?:^|[ |]){re.escape(f)}(?:$|[ |])", semua), f
        if " " in f: f in frasa or frasa.setdefault(f, next(k for k, t in ayat.items() if f in t))
    return daftar
tambah(5, "Lafaz Allah dibaca tebal", cek(["هُوَ اللَّهُ", "إِنَّ اللَّهَ", "نَصْرُ اللَّهِ", "رَسُولُ اللَّهِ", "عَبْدُ اللَّهِ", "خَلَقَ اللَّهُ", "سُبْحَانَ اللَّهِ", "نَاقَةَ اللَّهِ"]), [("هُوَ اللَّهُ", "huwallaahu")], 2)
tambah(5, "Lafaz Allah dibaca tipis", cek(["بِسْمِ اللَّهِ", "بِاللَّهِ", "الْحَمْدُ لِلَّهِ", "دِينِ اللَّهِ", "سَبِيلِ اللَّهِ", "آيَاتِ اللَّهِ", "بِإِذْنِ اللَّهِ", "رَحْمَةِ اللَّهِ"]), [("بِسْمِ اللَّهِ", "bismillaahi")], 2)
tambah(5, "Alif kecil di atas dibaca panjang", cek(["هَٰذَا", "هَٰذِهِ", "ذَٰلِكَ", "هَٰؤُلَاءِ", "أُولَٰئِكَ", "وَلَٰكِنْ", "وَلَٰكِنَّ", "كَذَٰلِكَ", "فَذَٰلِكَ", "الرَّحْمَٰنِ", "الرَّحْمَٰنُ", "وَذَٰلِكَ"]), [("هَٰذَا", "haadzaa")])
p5m = f"(?:{dasar}|آ)+{akhir}"
tambah(5, "Dibaca lebih panjang: bertemu hamzah", pilih(p5m, 12, nn + f".*(?:{F}ا|{K}ي|{D}و)[ءئؤأ]", 7), [("جَاءَ", "jaa-a")])
def waqaf(w):
    if re.search(f"{FT}[اى]?$", w) and not w.endswith("ة" + FT): return re.sub(f"{FT}([اى]?)$", F + r"\1", w)
    return re.sub(f"ة[{F}{K}{D}{FT}{DT}{KT}]$", "ه" + SU, w) if "ة" in w[-2:] else re.sub(f"[{F}{K}{D}{DT}{KT}]$", SU, w)
for judul, ws in (("Waqaf: huruf terakhir dibaca mati", ["الْعَالَمِينَ", "نَسْتَعِينُ", "الْفَلَقِ", "حَسَدَ"]),
                  ("Waqaf: ta marbuthah dibaca ha", ["الْقَارِعَةُ", "الْقَيِّمَةِ", "الْبَرِيَّةِ", "رَاضِيَةً"]),
                  ("Waqaf: tanwin fathah dibaca panjang", ["أَفْوَاجًا", "تَوَّابًا", "أَحَدًا", "يُسْرًا"])):
    cek(ws); tambah(5, judul, [x for w in map(rapi, ws) for x in (w, waqaf(w))], [(ws[0], "bila lanjut"), (waqaf(rapi(ws[0])), "bila berhenti")], 2)
ulangan(5); ulangan(5, 10, 2)

# Jilid 6: nun mati, tanwin, mim mati, lalu surat pendek
nunmati = lambda x: bool(re.search(f"(?:ن{SU}|[{DT}{KT}]|{FT}[اى]?)$", x))
depan = lambda f: f.split(" ")[1][0]
def aturan(judul, huruf, baru, kali=1):
    for i in range(kali):
        tambah(6, judul, pilih_frasa(lambda x, y: nunmati(x) and y[0] in huruf, 8, depan), baru if i == 0 else (), 2)
aturan("Izhar: nun mati dibaca jelas", "أإعحغخه", [("مَنْ آمَنَ", "man aamana")])
aturan("Idgham dengan dengung", "ينمو", [("مَنْ يَقُولُ", "may yaquulu")], 2)
aturan("Idgham tanpa dengung", "لر", [("مِنْ رَبِّهِمْ", "mir rabbihim")])
aturan("Iqlab: nun mati menjadi mim", "ب", [("مِنْ بَعْدِ", "mim ba'di")]); ulangan(6, 8, 2)
aturan("Ikhfa: nun mati dibaca samar", "تثجدذزسشصضطظفقك", [("مِنْ قَبْلِ", "ming qabli")], 2)
tambah(6, "Ikhfa di tengah kata", pilih(p5, 12, f"ن{SU}[تثجدذزسشصضطظفقك]", 6, lambda w: set(re.findall(f"ن{SU}(.)", w))), [("أَنْتَ", "anta")])
mm = lambda x: x.endswith("م" + SU)
for judul, syarat, b in (("Mim mati bertemu ba: samar", lambda x, y: mm(x) and y[0] == "ب", ("تَرْمِيهِمْ بِحِجَارَةٍ", "tarmiihim biḥijaaratin")),
                         ("Mim mati bertemu mim: melebur", lambda x, y: mm(x) and y[0] == "م", ("لَهُمْ مَا", "lahum maa")),
                         ("Mim mati bertemu huruf lain: jelas", lambda x, y: mm(x) and y[0] not in "بما", ("لَكُمْ دِينُكُمْ", "lakum diinukum"))):
    cek([b[0]]); tambah(6, judul, pilih_frasa(syarat, 8, depan if "lain" in judul else (lambda f: f.split(" ")[0])), [b], 2)
ulangan(6, 8, 2)
for s, nama in ((1, "Al-Fatihah"), (114, "An-Nas"), (113, "Al-Falaq"), (112, "Al-Ikhlas"), (110, "An-Nashr"), (108, "Al-Kautsar"), (106, "Quraisy"), (103, "Al-'Ashr")):
    isi = [t for (x, _), t in sorted(ayat.items()) if x == s]
    tambah(6, f"Surat {nama}", isi if s == 1 else [BASMALAH] + isi, kolom=1)

json.dump(jilid, open(sys.argv[2], "w"), ensure_ascii=False, separators=(",", ":"))
with open(sys.argv[3], "w") as f:
    f.write("# Daftar periksa Jilid 1-6\n\nKata Jilid 2-6 diambil dari teks Al-Qur'an; angka di belakangnya adalah surat:ayat contoh tempat kata itu ada.\n")
    for j, hal in enumerate(jilid, 1):
        f.write(f"\n## Jilid {j}\n")
        for n, h in enumerate(hal, 1):
            f.write(f"\n**Halaman {n}. {h['judul']}**" + (" (contoh: " + ", ".join(f"{a} = {b}" for a, b in h["baru"]) + ")" if h["baru"] else "") + "\n\n")
            f.write(f"Petunjuk: {h['petunjuk']}\n\n")
            for x in h["latihan"]:
                x0 = asli.get(x, x); k = frasa.get(x0) if " " in x else asal.get(x0) or asal.get(x)
                f.write(f"- {x}" + (f" ({k[0]}:{k[1]})" if k and not h["judul"].startswith("Surat") and j > 1 else "") + "\n")
print([len(h) for h in jilid], sum(map(len, jilid)))
