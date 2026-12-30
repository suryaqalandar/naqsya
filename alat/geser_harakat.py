"""Menaruh harakat atas tepat di atas hurufnya, untuk anak yang baru belajar membaca.

Font aslinya menaruh harakat di tengah lebar huruf, sehingga pada fa, qaf, syin, dhad, lam, atau zai harakatnya jatuh di samping
titik atau batang huruf. Di sini harakat berpusat di atas titiknya; huruf tanpa titik mengikuti saudaranya (sin seperti syin).
Tingginya dinaikkan bila perlu, supaya selalu ada jarak dengan huruf.
Pakai: python3 geser_harakat.py font-masuk.ttf font-hasil.ttf   (setelah pisah_lam_alif.py)
"""
import copy, sys
from fontTools.ttLib import TTFont
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from shapely.geometry import LineString, Polygon
from shapely.ops import unary_union

t = TTFont(sys.argv[1]); glyf, gs, GPOS = t["glyf"], t.getGlyphSet(), t["GPOS"].table
buka = lambda s: getattr(s, "ExtSubTable", s)
JARAK, HARAKAT = 125, ("uni064E", "uni064F", "uni0652", "uni0651", "uni064B", "uni064C")

def bentuk(nama):
    p = DecomposingRecordingPen(gs); gs[nama].draw(p); hasil, kini = [], []
    for op, a in p.value:
        if op == "moveTo": kini = [a[0]]
        elif op == "lineTo": kini.append(a[0])
        elif op == "qCurveTo":
            titik = list(a)
            for i in range(len(titik) - 1):
                c = titik[i]; e = titik[i + 1] if i == len(titik) - 2 else ((c[0] + titik[i + 1][0]) / 2, (c[1] + titik[i + 1][1]) / 2)
                s = kini[-1]; kini += [((1 - u) ** 2 * s[0] + 2 * u * (1 - u) * c[0] + u * u * e[0], (1 - u) ** 2 * s[1] + 2 * u * (1 - u) * c[1] + u * u * e[1]) for u in (.25, .5, .75, 1)]
        elif op == "closePath" and len(kini) > 2: hasil.append(Polygon(kini).buffer(0))
    return unary_union(hasil)

def titik_atas(nama):
    """Pusat titik atau hamzah di atas huruf, atau None."""
    g = glyf[nama]
    if not g.isComposite(): return None
    for c in g.components[1:]:
        k = glyf[c.glyphName]
        if c.y + k.yMin > 250: return c.x + (k.xMin + k.xMax) / 2
    return None

def puncak(nama):
    x0, y0, x1, y1 = bentuk(nama).bounds; a = bentuk(nama).intersection(Polygon([(x0, y1 - 220), (x1, y1 - 220), (x1, y1), (x0, y1)])).bounds
    return (a[0] + a[2]) / 2

def titik_bawah(nama):
    """Pusat titik di bawah huruf, atau None."""
    g = glyf[nama]
    if not g.isComposite(): return None
    for c in g.components[1:]:
        k = glyf[c.glyphName]
        if c.y + k.yMax < 50: return c.x + (k.xMin + k.xMax) / 2
    return None

def kepala(nama):
    """Tengah kepala huruf: lubang terbesar pada shad, atau bagian teratas pada mim."""
    if nama[3:7] == "0645":
        x0, _, x1, y1 = bentuk(nama).bounds; a = bentuk(nama).intersection(Polygon([(x0, y1 - 260), (x1, y1 - 260), (x1, y1), (x0, y1)])).bounds
        return (a[0] + a[2]) / 2
    p = DecomposingRecordingPen(gs); gs[nama].draw(p); kontur, kini = [], []
    for op, a in p.value:
        if op == "moveTo": kini = [a[0]]
        elif op in ("lineTo", "qCurveTo"): kini += [q for q in a if q]
        elif op == "closePath" and len(kini) > 2: kontur.append(Polygon(kini).buffer(0))
    badan = max(kontur, key=lambda k: k.area); lubang = max((k for k in kontur if k is not badan and badan.buffer(5).contains(k)), key=lambda k: k.area)
    return (lubang.bounds[0] + lubang.bounds[2]) / 2

def keluarga(nama):
    """Huruf itu sendiri dan semua huruf bertitik yang memakai badannya."""
    return [nama] + [n for n in glyf.keys() if n != nama and glyf[n].isComposite() and glyf[n].components[0].glyphName == nama]

def geser_titik(nama, dx):
    for l in GPOS.LookupList.Lookup:
        for s in map(buka, l.SubTable):
            if s.LookupType == 4 and nama in s.BaseCoverage.glyphs:
                for x in s.BaseArray.BaseRecord[s.BaseCoverage.glyphs.index(nama)].BaseAnchor:
                    if x is not None: x.XCoordinate += dx

def ruang(nama, kiri, kanan=0):
    """Memberi ruang kosong di kiri dan kanan huruf yang tidak bersambung ke sisi itu."""
    semua = keluarga(nama); glyf[nama].coordinates.translate((kiri, 0))
    for n in semua:
        if n != nama:
            for c in glyf[n].components[1:]: c.x += kiri
    for n in semua:
        glyf[n].recalcBounds(glyf); t["hmtx"][n] = (t["hmtx"][n][0] + kiri + kanan, glyf[n].xMin); geser_titik(n, kiri)

# Alif, ra, zai, dan wawu tidak bersambung ke kiri: diberi ruang supaya harakat dan ekornya tidak menyentuh huruf berikutnya.
ruang("uni0627", 120); ruang("uni0627.fina", 120); ruang("uni0631", 110, 70); ruang("uni0631.fina", 130); ruang("uni0648", 50, 30); ruang("uni0648.fina", 60)
ruang("uni0645", 0, 150); ruang("uni0644", 0, 90)  # kasrah lam berdiri sendiri tidak menyentuh ekor wawu sebelumnya: rasuulin
t["hmtx"]["uni0629"] = (t["hmtx"]["uni0629"][0] + 50, t["hmtx"]["uni0629"][1])  # quwwatin

# Alif pada lam-alif tidak bergambar (lihat pisah_lam_alif.py); ruangnya ditambah lewat lebarnya.
for n in ("lamalif.alif", "lamalif.alif.fina"): t["hmtx"][n] = (t["hmtx"][n][0] + 100, 0); geser_titik(n, 100)
# Huruf bersambung yang sempit dipanjangkan sambungannya (kiri, kanan), supaya tiap harakat punya ruang sendiri: an-niyyatu, rabbi, yara.
LEBAR = {"uni066E.init": (260, 0), "uni066E.medi": (170, 170), "uni06A1.init": (200, 0), "uni06A1.medi": (80, 80), "uni0644.init": (260, 0),
         "uni0644.medi": (140, 140), "uni0639.medi": (60, 60), "uni0645.init": (80, 0), "uni0645.fina": (0, 150), "uni0631.fina": (0, 220), "uni0648.fina": (0, 200),
         "uni06D5.fina": (0, 170), "uni0627.fina": (0, 80), "uni062F.fina": (0, 60)}
UJUNG = [(239, 91), (239, 57), (225, 0), (181, 0), (0, 0), (-43, 0), (-58, 57), (-58, 91), (-58, 125), (-43, 181), (0, 181), (181, 181), (225, 181), (239, 125)]
def panjangkan(nama, kiri, kanan):
    """Menambah batang sambungan (bentuknya kashida font ini) di kiri dan kanan huruf, tanpa mengubah hurufnya."""
    lama = t["hmtx"][nama][0]; semua = keluarga(nama)
    pena = TTGlyphPen(None); glyf[nama].draw(TransformPen(pena, (1, 0, 0, 1, kiri, 0)), glyf)
    for a, b in ((0, kiri), (kiri + lama, kiri + lama + kanan)):
        if a == b: continue
        # Ujungnya dilebihkan ke dalam huruf supaya menyatu.
        a, b = (a, b + 60) if a == 0 else (a - 60, b); titik = [(x + a if x < 90 else x - 181 + b, y) for x, y in UJUNG]
        asli = t["glyf"]["absAutoKashida"].flags; k = [i for i in range(len(titik)) if asli[i] & 1]
        pena.moveTo(titik[k[0]])
        for p, q in zip(k, k[1:] + [k[0]]):
            antara = [titik[i % len(titik)] for i in range(p + 1, q if q > p else q + len(titik))]
            pena.qCurveTo(*antara, titik[q]) if antara else pena.lineTo(titik[q])
        pena.closePath()
    glyf[nama] = pena.glyph(); glyf[nama].flags[0] |= 0x40  # bentuknya bertumpuk
    for n in semua:
        if n != nama:
            for c in glyf[n].components[1:]: c.x += kiri
        glyf[n].recalcBounds(glyf); t["hmtx"][n] = (t["hmtx"][n][0] + kiri + kanan, glyf[n].xMin)
        geser_titik(n, kiri)
for n, (a, b) in LEBAR.items(): panjangkan(n, a, b)

# Tanda waqaf berdiri di spasi; digeser ke kiri supaya tidak menimpa kata sebelumnya.
for l in GPOS.LookupList.Lookup:
    for s in map(buka, l.SubTable):
        if s.LookupType != 4: continue
        for n in ("space", "uni00A0"):
            if n in s.BaseCoverage.glyphs:
                for x in s.BaseArray.BaseRecord[s.BaseCoverage.glyphs.index(n)].BaseAnchor:
                    if x is not None: x.XCoordinate -= 330


# Kasrah yang bertemu tasydid ditaruh di bawah huruf seperti mushaf Indonesia; di atas huruf anak bisa mengiranya fathah.
lepas = 0
for l in t["GSUB"].table.LookupList.Lookup:
    for s in map(buka, l.SubTable):
        if s.LookupType != 4: continue
        for awal, isi in list(s.ligatures.items()):
            baru = [x for x in isi if x.LigGlyph not in ("uni06510650", "uni0651064D")]; lepas += len(isi) - len(baru)
            if baru: s.ligatures[awal] = baru
            else: del s.ligatures[awal]
assert lepas

U = lambda c: f"uni{ord(c):04X}"
SAUDARA = {"ب": "ت", "ج": "خ", "ح": "خ", "د": "ذ", "ر": "ز", "س": "ش", "ص": "ض", "ع": "غ"}
sasaran = {}
for c in "بتثجحخدذرزسشصضطظعغفقكلمنوهيىةئؤ":
    for akhir in ("", ".fina", ".medi", ".init"):
        n = U(c) + akhir
        if n not in glyf.glyphs: continue
        x0, _, x1, _ = bentuk(n).bounds
        if c in "طظ": x = puncak(n)
        elif titik_atas(n) is not None: x = titik_atas(n)
        elif c in SAUDARA: x = titik_atas(U(SAUDARA[c]) + akhir)
        elif c == "ل": x = puncak(n)
        elif c == "ي" and akhir in (".init", ".medi"): x = titik_atas(U("ت") + akhir)
        elif c in "كيى": x = (x0 + x1) / 2
        elif c == "و": x = titik_atas(U("ؤ") + akhir) or (x0 + x1) / 2
        elif c == "م" and akhir in ("", ".fina"): x = kepala(n)
        else: continue  # ha sudah tepat
        sasaran[n] = kepala(n) if c == "ص" else x

# Harakat bawah berada di bawah kepala hurufnya, segaris dengan harakat atas, bukan di bawah lengkungnya: fi, shi, qi, si, li.
# Yang bertitik di bawah mengikuti titiknya.
bawah = {}
for n, x in sasaran.items():
    c, akhir = chr(int(n[3:7], 16)), n[7:]
    if c in "مكىئ" or c in "جي" and akhir in ("", ".fina"): continue  # sudah tepat
    bawah[n] = titik_bawah(n) or (kepala(n) if c in "صض" else (bentuk(n).bounds[0] + bentuk(n).bounds[2]) / 2 if c in "طظ" else x)

def tinggi(nama, tanda, ma, x, jarak):
    """Tinggi titik tempel terendah yang masih menyisakan jarak antara tanda dan huruf."""
    h, m = bentuk(nama), bentuk(tanda); a = m.bounds; perlu = -9999
    for i in range(25):
        dx = a[0] + (a[2] - a[0]) * i / 24
        km = m.intersection(LineString([(dx, -3000), (dx, 3000)])); kh = h.intersection(LineString([(x + dx - ma[0], -3000), (x + dx - ma[0], 3000)]))
        if not km.is_empty and not kh.is_empty: perlu = max(perlu, kh.bounds[3] + jarak - (km.bounds[1] - ma[1]))
    return perlu

from functools import lru_cache
from shapely.affinity import translate
RENGGANG = 150; rupa = lru_cache(None)(bentuk)
taruh = lambda m, ma, a: translate(rupa(m), a.XCoordinate - ma[1], a.YCoordinate - ma[2])
jarak = lambda g, m, ma, a: taruh(m, ma, a).distance(rupa(g))
def di_bawah(g, m, ma, a):
    """Seluruh tanda lebih rendah daripada bagian huruf yang tepat di atasnya."""
    k = taruh(m, ma, a); x0, y0, x1, y1 = k.bounds
    return rupa(g).intersection(Polygon([(x0, y0 - 3000), (x1, y0 - 3000), (x1, (y0 + y1) / 2), (x0, (y0 + y1) / 2)])).is_empty

for l in GPOS.LookupList.Lookup:
    for s in map(buka, l.SubTable):
        if s.LookupType != 4 or len(s.BaseCoverage.glyphs) < 500: continue
        tanda = {g: (m.Class, m.MarkAnchor.XCoordinate, m.MarkAnchor.YCoordinate) for g, m in zip(s.MarkCoverage.glyphs, s.MarkArray.MarkRecord)}
        tegak = "uni064E" not in tanda  # tabel khusus fathah tegak
        ukur = ("uni0670",) if tegak else HARAKAT; kelas = tanda[ukur[0]][0]
        for g, r in zip(s.BaseCoverage.glyphs, s.BaseArray.BaseRecord):
            if g not in sasaran or r.BaseAnchor[kelas] is None: continue
            if tegak and g in ("uni0649", "uni0649.fina", "uni064A", "uni064A.fina"): continue  # di sini fathah tegak sudah pas di cekungannya
            b = bentuk(ukur[0]).bounds; geser = tanda[ukur[0]][1] - (b[0] + b[2]) / 2  # titik tempel tanda belum tentu di tengahnya
            x = sasaran[g] + geser; a = copy.copy(r.BaseAnchor[kelas])
            perlu = max(tinggi(g, m, tanda[m][1:], x, JARAK) for m in ukur)
            a.XCoordinate, a.YCoordinate = round(x), round(perlu if tegak else max(perlu, a.YCoordinate)); r.BaseAnchor[kelas] = a
            if len(sys.argv) > 3 and not tegak: print(g, round(x), a.YCoordinate)
            if not tegak:
                while any(jarak(g, m, tanda[m], a) < RENGGANG for m in ukur): a.YCoordinate += 5
        if not tegak:
            kasrah = ("uni0650", "uni064D", "uni0656"); kb = tanda[kasrah[0]][0]
            b = bentuk(kasrah[0]).bounds; geser = tanda[kasrah[0]][1] - (b[0] + b[2]) / 2
            for g, r in zip(s.BaseCoverage.glyphs, s.BaseArray.BaseRecord):
                pokok, akhir = g.split(".")[0], g.split(".")[-1] in (g, "fina")
                if r.BaseAnchor[kb] is None or g not in bawah and not (pokok in ("uni0625", "uni0645", "uni062C", "uni062D", "uni062E") and akhir): continue
                a = copy.copy(r.BaseAnchor[kb]); lama = a.YCoordinate
                if pokok == "uni0645":  # mim: tepat di bawah kepalanya, di antara kepala dan ekor, supaya tidak dikira milik huruf sebelumnya
                    h = rupa(g); iris = h.intersection(Polygon([(-999, -110), (3000, -110), (3000, -90), (-999, -90)]))
                    tengah = max(getattr(iris, "geoms", [iris]), key=lambda k: k.bounds[2]).bounds if g.endswith("fina") else None
                    x = (tengah[0] + tengah[2]) / 2 if tengah else kepala(g)
                    def cocok():
                        for dx in range(0, 400, 5):
                            for y in range(lama + (790 if tengah else 900), lama + 650, -5):
                                a.XCoordinate, a.YCoordinate = round(x + dx + geser), y
                                if all(jarak(g, m, tanda[m], a) >= 95 and di_bawah(g, m, tanda[m], a) for m in kasrah[:2]): return
                    cocok(); r.BaseAnchor[kb] = a; continue
                if g in bawah: a.XCoordinate = round(bawah[g] + geser + (70 if pokok in ("uni0633", "uni0634") and akhir else 0))  # sin: menjauh dari lengkungnya
                # Pada shad dan sin, harakatnya naik mendekati kepala, di samping lengkungnya.
                a.YCoordinate = lama + 700 if pokok in ("uni0633", "uni0634", "uni0635", "uni0636") and akhir else lama
                while any(jarak(g, m, tanda[m], a) < RENGGANG or not di_bawah(g, m, tanda[m], a) for m in kasrah): a.YCoordinate -= 5
                r.BaseAnchor[kb] = a
        # Ujung bawah fathah tegak runcing, jadi jaraknya diukur ke segala arah dan dibuat lebih lega: aghnaa, yakhsyaa, muusaa.
        if tegak:
            tk = bentuk("uni0670"); _, mx, my = tanda["uni0670"]
            for g, r in zip(s.BaseCoverage.glyphs, s.BaseArray.BaseRecord):
                a = r.BaseAnchor[kelas]
                if a is None or g not in sasaran and g.split(".")[0] not in ("uni0623", "uni0645", "uni0647"): continue
                if g in ("uni0649", "uni0649.fina", "uni064A", "uni064A.fina"): continue
                h = bentuk(g); a = copy.copy(a)
                while translate(tk, a.XCoordinate - mx, a.YCoordinate - my).distance(h) < 195: a.YCoordinate += 5
                r.BaseAnchor[kelas] = a

# Fathah tegak di atas tasydid (shallaa, hattaa) juga dilonggarkan.
for l in GPOS.LookupList.Lookup:
    for s in map(buka, l.SubTable):
        if s.LookupType == 6 and "uni0670" in s.Mark1Coverage.glyphs and "uni0651" in s.Mark2Coverage.glyphs:
            m = s.Mark1Array.MarkRecord[s.Mark1Coverage.glyphs.index("uni0670")]; m.MarkAnchor = copy.copy(m.MarkAnchor); m.MarkAnchor.YCoordinate -= 50

# Alif bertanda layar (mad lazim) menjadi satu gambar: tandanya lebar dan tebal, tepat di tengah atas alif, dan alifnya diberi ruang
# di kedua sisi supaya tanda itu tidak menyentuh harakat huruf sebelah. Panjangnya jadi terlihat, bukan hanya terdengar.
from fontTools.otlLib import builder as B
from fontTools.ttLib.tables import otTables as ot
from fontTools.ttLib.tables._g_l_y_f import Glyph
LX, LY, SELA, KIRI, KANAN = 1.08, 1.3, 150, 230, 150
def alif_bertanda(asal, baru, bersambung, tanda, LX, LY, KIRI, KANAN):
    b = bentuk(asal).bounds; atas = b[3]; x = puncak(asal); m = glyf[tanda]; m.recalcBounds(glyf)
    separuh = (m.xMax - m.xMin) / 2 * LX; lebar = t["hmtx"][asal][0]
    kiri, kanan = max(0, round(separuh + KIRI - x)), max(0, round(separuh + KANAN - (lebar - x)))
    glyf[baru] = Glyph(); t["hmtx"][baru] = (lebar, 0); glyf[baru] = copy.deepcopy(glyf[asal])
    if bersambung: panjangkan(baru, 0, kanan)
    else: t["hmtx"][baru] = (lebar + kanan, 0)
    pena = TTGlyphPen(None); glyf[baru].draw(TransformPen(pena, (1, 0, 0, 1, kiri, 0)), glyf)
    glyf[tanda].draw(TransformPen(pena, (LX, 0, 0, LY, kiri + x - (m.xMin + m.xMax) / 2 * LX, atas + SELA - m.yMin * LY)), glyf)
    glyf[baru] = pena.glyph(); glyf[baru].flags[0] |= 0x40; glyf[baru].recalcBounds(glyf)
    t["hmtx"][baru] = (t["hmtx"][baru][0] + kiri, glyf[baru].xMin); t["GDEF"].table.GlyphClassDef.classDefs[baru] = 1
alif_bertanda("uni0627.fina", "alif.layar.fina", True, "_madda", LX, LY, KIRI, KANAN); alif_bertanda("uni0627", "alif.layar", False, "_madda", LX, LY, KIRI, KANAN)
# Layar tipis: lebih kecil dan ramping daripada layar tebal, supaya bedanya langsung terlihat.
p = TTGlyphPen(None); lama = glyf["uni06E4"]; m = glyf["_madda"]; m.recalcBounds(glyf); TX, TY = .72, .8
glyf["_madda"].draw(TransformPen(p, (TX, 0, 0, TY, (lama.xMin + lama.xMax) / 2 - (m.xMin + m.xMax) / 2 * TX, lama.yMin + 75 - m.yMin * TY)), glyf)
glyf["uni06E4"] = p.glyph(); glyf["uni06E4"].recalcBounds(glyf); t["hmtx"]["uni06E4"] = (0, glyf["uni06E4"].xMin)
alif_bertanda("uni0627.fina", "alif.tipis.fina", True, "uni06E4", 1, 1, 150, 90); alif_bertanda("uni0627", "alif.tipis", False, "uni06E4", 1, 1, 150, 90)
# Fathah tegak pada alif (aamana, qur'aan) berdiri lurus di atas alifnya, tidak di sampingnya.
alif_bertanda("uni0627.fina", "alif.tegak.fina", True, "uni0670", 1, .85, 0, 0); alif_bertanda("uni0627", "alif.tegak", False, "uni0670", 1, .85, 0, 0)
# Nun kecil berkasrah (tanwin bertemu hamzah wasal, dibaca "ni") tepat di bawah alifnya, cukup besar untuk dibaca anak.
def alif_nun(asal, baru, skala, sela):
    n = glyf["uni08D9"]; n.recalcBounds(glyf); x = 230; separuh = (n.xMax - n.xMin) / 2 * skala; lebar = t["hmtx"][asal][0]
    kiri, kanan = max(0, round(separuh + 60 - x)), max(0, round(separuh + 60 - (lebar - x)))
    pena = TTGlyphPen(None); glyf[asal].draw(TransformPen(pena, (1, 0, 0, 1, kiri, 0)), glyf)
    n.draw(TransformPen(pena, (skala, 0, 0, skala, kiri + x - (n.xMin + n.xMax) / 2 * skala, -sela - n.yMax * skala)), glyf)
    glyf[baru] = Glyph(); t["hmtx"][baru] = (lebar + kiri + kanan, 0); glyf[baru] = pena.glyph(); glyf[baru].recalcBounds(glyf)
    t["hmtx"][baru] = (lebar + kiri + kanan, glyf[baru].xMin); t["GDEF"].table.GlyphClassDef.classDefs[baru] = 1
alif_nun("uni0627", "alif.nun", 1.35, 165)
t.setGlyphOrder(glyf.glyphOrder); t.getReverseGlyphMap(rebuild=True)
# Alif-madda bawaan font (hasil gabungan alif dan layar tebal) memakai gambar yang sama.
for a, b in (("uni0622", "alif.layar"), ("uni0622.fina", "alif.layar.fina")): glyf[a] = copy.deepcopy(glyf[b]); t["hmtx"][a] = t["hmtx"][b]
# Lam-alif berlayar tipis diberi ruang di kiri, supaya layarnya tidak menimpa hamzah sesudahnya (malaa'ikah).
from fontTools.ttLib.tables import otBase
urut = t.getReverseGlyphMap(rebuild=True); LA = ["lamalif.alif", "lamalif.alif.fina"]
v = otBase.ValueRecord(); v.XPlacement = v.XAdvance = 170
satu = ot.Lookup(); satu.LookupType, satu.LookupFlag, satu.SubTable, satu.SubTableCount = 1, 0, B.buildSinglePos({g: v for g in LA}, urut), 1
satu.SubTableCount = len(satu.SubTable); GPOS.LookupList.Lookup.append(satu)
c = ot.ChainContextPos(); c.Format = 3; c.BacktrackCoverage, c.InputCoverage, c.LookAheadCoverage = [], [B.buildCoverage(LA, urut)], [B.buildCoverage(["uni06E4"], urut)]
c.BacktrackGlyphCount, c.InputGlyphCount, c.LookAheadGlyphCount = 0, 1, 1
r = ot.PosLookupRecord(); r.SequenceIndex, r.LookupListIndex = 0, len(GPOS.LookupList.Lookup) - 1; c.PosLookupRecord, c.PosCount = [r], 1
k = ot.Lookup(); k.LookupType, k.LookupFlag, k.SubTable, k.SubTableCount = 8, 0, [c], 1; GPOS.LookupList.Lookup.append(k); GPOS.LookupList.LookupCount = len(GPOS.LookupList.Lookup)
for f in GPOS.FeatureList.FeatureRecord:
    if f.FeatureTag == "mark": f.Feature.LookupListIndex.append(GPOS.LookupList.LookupCount - 1); f.Feature.LookupCount += 1
GSUB = t["GSUB"].table; l = ot.Lookup(); l.LookupType, l.LookupFlag = 4, 0
l.SubTable = [B.buildLigatureSubstSubtable({("uni0627.fina", "uni0653"): "alif.layar.fina", ("uni0627", "uni0653"): "alif.layar",
                                                 ("uni0627.fina", "uni0653.small"): "alif.layar.fina", ("uni0627", "uni0653.small"): "alif.layar",  # font mengecilkannya di atas alif
                                                 ("uni0627.fina", "uni06E4"): "alif.tipis.fina", ("uni0627", "uni06E4"): "alif.tipis",
                                                 ("uni0627.fina", "uni0670"): "alif.tegak.fina", ("uni0627", "uni0670"): "alif.tegak", ("uni0627", "uni08D9"): "alif.nun"})]; l.SubTableCount = 1
GSUB.LookupList.Lookup.append(l); GSUB.LookupList.LookupCount += 1
for r in GSUB.FeatureList.FeatureRecord:  # sesudah aturan lam-alif, supaya lam-alif tetap utuh
    if r.FeatureTag == "liga": r.Feature.LookupListIndex.append(GSUB.LookupList.LookupCount - 1); r.Feature.LookupCount += 1
# Tanda layar pada huruf pembuka surat ikut ditebalkan.
c = glyf["uni0653"].components[0]; m = glyf["_madda"]; c.transform = ((1, 0), (0, LY)); c.y -= round(m.yMin * (LY - 1)); c.flags |= 0x40; glyf["uni0653"].recalcBounds(glyf)
t.save(sys.argv[2])
