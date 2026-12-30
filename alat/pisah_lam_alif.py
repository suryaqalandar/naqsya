"""Memecah lam-alif pada font Scheherazade New menjadi dua huruf, supaya harakat lam dan harakat alif selalu punya tempat sendiri.

Aslinya lam-alif adalah satu gambar gabungan. Di sebagian HP, semua harakatnya lalu menumpuk di atas alif (misalnya pada
wa lal-aakhiratu). Di sini gambar utuhnya dipegang lam, sedangkan alif menjadi huruf tanpa gambar yang hanya memegang harakatnya.
Pakai: python3 pisah_lam_alif.py font-asli.ttf font-hasil.ttf
"""
import copy, sys
from fontTools.ttLib import TTFont
from fontTools.ttLib.tables import otTables as ot
from fontTools.ttLib.tables._g_l_y_f import Glyph
from fontTools.otlLib import builder as B

t = TTFont(sys.argv[1]); GSUB, GPOS, GDEF = t["GSUB"].table, t["GPOS"].table, t["GDEF"].table
buka = lambda s: getattr(s, "ExtSubTable", s)
GAB = {"uni06440627": ("lamalif.lam", "lamalif.alif"), "uni06440627.fina": ("lamalif.lam.fina", "lamalif.alif.fina")}

for asal, (lam, alif) in GAB.items():
    t["glyf"][lam] = copy.deepcopy(t["glyf"][asal]); t["hmtx"][lam] = t["hmtx"][asal]
    t["glyf"][alif] = Glyph(); t["hmtx"][alif] = (0, 0)
    GDEF.GlyphClassDef.classDefs[lam] = GDEF.GlyphClassDef.classDefs[alif] = 1
t.setGlyphOrder(t["glyf"].glyphOrder); urut = t.getReverseGlyphMap(rebuild=True)

def tambah(tabel, l):
    tabel.LookupList.Lookup.append(l); tabel.LookupList.LookupCount = len(tabel.LookupList.Lookup); return len(tabel.LookupList.Lookup) - 1
def lookup(jenis, subs, flag=0):
    l = ot.Lookup(); l.LookupType, l.LookupFlag, l.SubTable, l.SubTableCount = jenis, flag, subs, len(subs); return l

# 1. Aturan penggabungan diganti aturan berpasangan: lam -> lam bergambar utuh, alif -> alif tanpa gambar.
pasangan = {}
for n, l in enumerate(list(GSUB.LookupList.Lookup)):
    for s in map(buka, l.SubTable):
        if s.LookupType != 4: continue
        for awal, isi in list(s.ligatures.items()):
            for x in [x for x in isi if x.LigGlyph in GAB and len(x.Component) == 1]:
                pasangan.setdefault((n, l.LookupFlag, x.LigGlyph), []).append((awal, x.Component[0])); isi.remove(x)
            if not isi: del s.ligatures[awal]
aturan, tempat = [], set()
for (n, flag, gab), ps in pasangan.items():
    lams, alifs = sorted({a for a, _ in ps}, key=urut.get), sorted({b for _, b in ps}, key=urut.get)
    assert len(ps) == len(lams) * len(alifs) and flag == 8
    a = tambah(GSUB, lookup(1, [B.buildSingleSubstSubtable({g: GAB[gab][0] for g in lams})]))
    b = tambah(GSUB, lookup(1, [B.buildSingleSubstSubtable({g: GAB[gab][1] for g in alifs})]))
    c = ot.ChainContextSubst(); c.Format = 3
    c.BacktrackCoverage, c.LookAheadCoverage = [], []
    c.InputCoverage = [B.buildCoverage(lams, urut), B.buildCoverage(alifs, urut)]
    c.BacktrackGlyphCount = c.LookAheadGlyphCount = 0; c.InputGlyphCount = 2; c.SubstLookupRecord = []
    for i, lk in ((0, a), (1, b)):
        r = ot.SubstLookupRecord(); r.SequenceIndex, r.LookupListIndex = i, lk; c.SubstLookupRecord.append(r)
    c.SubstCount = 2; aturan.append(c); tempat.add(n)
utama = tambah(GSUB, lookup(6, aturan, 8))
for r in GSUB.FeatureList.FeatureRecord:
    f = r.Feature
    if tempat & set(f.LookupListIndex): f.LookupListIndex.append(utama); f.LookupCount = len(f.LookupListIndex)

# 2. Titik tempel harakat tiap bagian dipindahkan ke huruf pemiliknya.
langsung = {i for r in GPOS.FeatureList.FeatureRecord if r.FeatureTag == "mark" for i in r.Feature.LookupListIndex}
sasaran = next(l for i, l in enumerate(GPOS.LookupList.Lookup) if i in langsung and buka(l.SubTable[0]).LookupType == 4 and l.LookupFlag == 0)
def bungkus(l, subs, jenis):
    """Menambah subtabel, dengan pembungkus bila tabelnya memakai jenis perluasan."""
    for s in subs:
        if l.LookupType == 9: e = ot.ExtensionPos(); e.Format = 1; e.ExtensionLookupType = jenis; e.ExtSubTable = s; s = e
        l.SubTable.append(s)
    l.SubTableCount = len(l.SubTable)
khusus = None
for n, l in enumerate(list(GPOS.LookupList.Lookup)):
    for s in map(buka, list(l.SubTable)):
        if s.LookupType != 5: continue
        tanda = {g: (m.Class, m.MarkAnchor) for g, m in zip(s.MarkCoverage.glyphs, s.MarkArray.MarkRecord)}
        dasar = {}
        for g, la in zip(s.LigatureCoverage.glyphs, s.LigatureArray.LigatureAttach):
            if g in GAB:
                for nama, komp in zip(GAB[g], la.ComponentRecord): dasar[nama] = {i: a for i, a in enumerate(komp.LigatureAnchor) if a}
        if not dasar: continue
        if n in langsung: bungkus(sasaran, [B.buildMarkBasePosSubtable(tanda, dasar, urut)], 4)
        else: khusus = B.buildMarkBasePosSubtable(tanda, {k: v for k, v in dasar.items() if ".alif" in k}, urut)
# Dua harakat bawah berdampingan (misalnya li-i): harakat alif digeser ke kiri supaya tidak bertabrakan.
nk = tambah(GPOS, lookup(4, [khusus]))
for l in GPOS.LookupList.Lookup:
    for s in map(buka, list(l.SubTable)):
        if s.LookupType != 8 or s.Format != 3 or len(s.BacktrackCoverage) != 2 or not set(GAB) & set(s.BacktrackCoverage[1].glyphs): continue
        c = ot.ChainContextPos(); c.Format = 3; bawah = s.InputCoverage[0].glyphs
        c.BacktrackCoverage = [B.buildCoverage([a for _, a in GAB.values()], urut), B.buildCoverage(bawah, urut), B.buildCoverage([a for a, _ in GAB.values()], urut)]
        c.InputCoverage, c.LookAheadCoverage = [B.buildCoverage(bawah, urut)], []
        c.BacktrackGlyphCount, c.InputGlyphCount, c.LookAheadGlyphCount = 3, 1, 0
        r = ot.PosLookupRecord(); r.SequenceIndex, r.LookupListIndex = 0, nk; c.PosLookupRecord, c.PosCount = [r], 1
        bungkus(l, [c], 8); break

# 3. Jarak antarhuruf mengikuti gabungan aslinya: lam terhadap huruf sebelum, alif terhadap huruf sesudah.
anggota = lambda c, i: c.glyphs.extend(GAB[g][i] for g in GAB if g in c.glyphs) or c.glyphs.sort(key=urut.get)
dipanggil = set()
for l in GPOS.LookupList.Lookup:
    for s in map(buka, l.SubTable):
        if s.LookupType == 8 and s.Format == 3 and s.LookAheadCoverage and set(GAB) & set(s.InputCoverage[0].glyphs):
            anggota(s.InputCoverage[0], 1); dipanggil |= {r.LookupListIndex for r in s.PosLookupRecord}
        if s.LookupType == 2 and s.Format == 2 and set(GAB) & set(s.Coverage.glyphs):
            for g, (lam, alif) in GAB.items():
                if g in s.ClassDef1.classDefs: s.ClassDef1.classDefs[alif] = s.ClassDef1.classDefs[g]
                if g in s.ClassDef2.classDefs: s.ClassDef2.classDefs[lam] = s.ClassDef2.classDefs[g]
            anggota(s.Coverage, 1)
for n in dipanggil:
    for s in map(buka, GPOS.LookupList.Lookup[n].SubTable):
        if s.LookupType == 1 and s.Format == 1: anggota(s.Coverage, 1)
for x in ("Silt", "Silf", "Glat", "Gloc", "Feat", "Sill", "JSTF"):
    if x in t: del t[x]
for r in t["name"].names:  # lisensi OFL: font yang diubah tidak memakai nama aslinya
    if r.nameID in (1, 3, 4, 6, 16): r.string = "NaqsyaNaskh" if r.nameID == 6 else "Naqsya Naskh"
t.save(sys.argv[2])
