"""Membuat huruf statis dari font variabel Baloo 2 dan Inter (keduanya berlisensi OFL).

python3 rapikan_font.py baloo.ttf inter.ttf ../app/src/main/res/font
Garis huruf yang bertumpuk pada font variabel tampak bergerigi di layar; di sini tumpukannya dilebur. Hanya huruf Latin yang disimpan.
"""
import sys
from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.ttLib.removeOverlaps import removeOverlaps
from fontTools.varLib.instancer import instantiateVariableFont

for asal, nama, tebal in ((sys.argv[1], "baloo", (500, 600)), (sys.argv[2], "inter", (400, 500, 600))):
    for t in tebal:
        f = TTFont(asal)
        o = subset.Options(); o.layout_features = ["kern", "mark", "mkmk", "ccmp", "locl"]; o.hinting = False; o.name_IDs = ["*"]
        s = subset.Subsetter(o); s.populate(unicodes=[*range(0x20, 0x250), 0x2010, 0x2013, 0x2014, 0x2018, 0x2019, 0x201C, 0x201D, 0x2026, 0x2212]); s.subset(f)
        f = instantiateVariableFont(f, {a.axisTag: t if a.axisTag == "wght" else a.defaultValue for a in f["fvar"].axes})
        removeOverlaps(f); f["OS/2"].usWeightClass = t
        f.save(f"{sys.argv[3]}/{nama}_{t}.ttf"); print(nama, t, len(f.getGlyphOrder()), "huruf", f["hhea"].ascent, f["hhea"].descent, f["head"].unitsPerEm)
