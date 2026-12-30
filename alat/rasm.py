"""Aturan tulisan Arab yang dipakai bersama: ya/wawu mati diberi sukun, ha panjang diberi kasrah tegak atau dhammah terbalik."""
import re

F, D, K, FT, DT, KT, SY, SU, KA = "\u064E", "\u064F", "\u0650", "\u064B", "\u064C", "\u064D", "\u0651", "\u0652", "\u0670"
rapi = lambda s: re.sub("([\u064B-\u0650])\u0651", "\u0651\\1", s)  # tasydid selalu ditulis sebelum harakat
polos = lambda s: re.sub("[\u064B-\u0652\u0670]", "", s)
HAA = f"[{F}{K}{D}]ه[{K}{D}]$"   # ha kata ganti sesudah vokal pendek: panjangnya diajarkan tersendiri

def sukunkan(t):
    """Ya dan wawu mati pada bacaan panjang diberi sukun, seperti kebiasaan mushaf Indonesia."""
    ks = t.split(" "); hasil = []
    for i, w in enumerate(ks):
        wasal = i + 1 < len(ks) and ks[i + 1].startswith("ا")       # sebelum hamzah wasal bacaannya tidak panjang
        x = re.sub(f"(?<={K})ي(?![{FT}-{SU}{KA}])", "ي" + SU, w)
        if not re.match(f"[وفكبل]?[{F}{K}]?أ{D}ول", w): x = re.sub(f"(?<={D})و(?![{FT}-{SU}{KA}])", "و" + SU, x)   # wawu ulaaika tidak dibaca
        if wasal: x = re.sub(f"([يو]){SU}(ا?)$", r"\1\2", x) if x != w else x
        elif i + 1 < len(ks) and re.search(HAA, x) and not re.search("(الله|لله|إله|ينته)$", polos(x)):  # ha pada lafaz Allah dan "yantahi" bukan kata ganti
            x = panjang_ha(x)
        hasil.append(x)
    return " ".join(hasil)
panjang_ha = lambda w: w[:-1] + ("\u0656" if w[-1] == K else "\u0657")

def lafaz(s):
    """Lam pada lafaz Allah (juga lillah, billah, Allahumma) diberi fathah tegak karena dibaca panjang. Kata seperti al-lahab tidak ikut."""
    s = re.sub(f"(ل[{K}]?ل{SY}){F}(ه[{F}{K}{D}{SU}])(?![ء-ي]|{SY})|(ل[{K}]?ل{SY}){F}(ه{D}م{SY})", lambda m: (m[1] or m[3]) + KA + (m[2] or m[4]), s)
    # Fathah tegak menggantikan fathah, tidak ditulis bersama: satu tanda untuk satu bunyi, seperti mushaf Indonesia.
    return s.replace(F + KA, KA)
