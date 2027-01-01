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

def waqaf(s):
    """Tanda waqaf tidak pernah terpisah ke baris berikutnya, dan diberi ruang bila bersebelahan dengan tanda lain."""
    s = re.sub("[ \u00A0]+(?=[\u06D6-\u06DC])", "\u00A0", s)
    s = re.sub("(\u06E4\u00A0)(?=[\u06D6-\u06DC])", "\\1\u00A0", s)
    return re.sub("([\u06D6-\u06DC]\u00A0)([\u06D6-\u06DC])", "\\1\u00A0\\2\u00A0", s)

def lafaz(s, tipis=True):
    """Lam pada lafaz Allah (juga lillah, billah, Allahumma) diberi fathah tegak karena dibaca panjang. Kata seperti al-lahab tidak ikut."""
    s = re.sub(f"(ل[{K}]?ل{SY}){F}(ه[{F}{K}{D}{SU}])(?![ء-ي]|{SY})|(ل[{K}]?ل{SY}){F}(ه{D}م{SY})", lambda m: (m[1] or m[3]) + KA + (m[2] or m[4]), s)
    # Fathah tegak menggantikan fathah, tidak ditulis bersama: satu tanda untuk satu bunyi, seperti mushaf Indonesia.
    s = alif_maqshurah(s.replace(F + KA, KA))
    return ana_pendek(waqaf(layar(nun_kecil(s) if tipis else s, tipis)))

def tanpa_layar(s):
    """Tanda layar adalah tanda tajwid mushaf. Doa, dzikir, niat, hadits, dan kutipan kitab cukup berharakat biasa."""
    return s.replace(TEBAL, "").replace(TIPIS, "")

def ana_pendek(s):
    """Alif pada "ana" tidak dibaca saat disambung, jadi diberi bulatan lonjong kecil seperti di mushaf."""
    return re.sub(f"(?<![ء-\u0652\u0670])([وف]{F})?أ{F}ن{F}ا(?=[ \u00A0])", "\\g<0>\u06E0", s)

def alif_maqshurah(s):
    """Aghnaa, 'alaa, muusaa: cukup satu tanda, fathah tegak di atas hurufnya, dan ya tanpa titiknya polos.
    Sebelum hamzah wasal ('alal ardhi) bacaannya pendek, jadi tetap fathah biasa."""
    return re.sub(f"{F}ى(?:{KA}|(?![ء-\u0652\u0670])(?![ \u00A0]+(?:[\u06D6-\u06DB][ \u00A0]+)?ا[ء-ي]))", KA + "ى", s)

# Dua tanda panjang, supaya anak langsung tahu lamanya: layar tebal enam ketukan, layar tipis empat atau lima ketukan.
TEBAL, TIPIS = "\u0653", "\u06E4"
HAMZAH = "ءأإؤئآ"
# Huruf panjang: alif, ya mati, wawu mati, fathah tegak, alif maqshurah, dan ha kata ganti yang dibaca panjang.
MAD = f"(?:{F}ا|ا{KA}|{F}ى{KA}?|ى{KA}|(?<=[ء-ي{SY}]){KA}|{K}ي{SU}|{D}و{SU}|ه[\u0656\u0657])"
def layar(s, tipis=True):
    """Memberi tanda pada bacaan yang lebih panjang dari dua ketukan.
    Tebal: mad lazim, alif panjang yang bertemu tasydid dalam satu kata.
    Tipis: mad wajib (bertemu hamzah dalam satu kata) dan mad jaiz (bertemu hamzah di awal kata berikutnya).
    Hamzah panjang (aamana) ditulis alif berfathah tegak seperti mushaf Indonesia, supaya tidak mirip tanda layar."""
    def lazim(m):
        w = m[0]
        # Alif sesudah wa, fa, ka, atau la di awal kata adalah hamzah wasal (walladzina, wattaqa), bukan bacaan panjang.
        if re.match(f"(أ{F})?[وفكل]{F}ا[لتدطزذ]{SY}", w): return w
        return re.sub(f"({F}ا|آ)(?=[ء-ي]{SY})", rf"\1{TEBAL}", w)
    s = re.sub("[ء-\u0652\u0670]+", lazim, s).replace("آ", "ا" + KA)
    if not tipis: return s
    s = re.sub(f"({MAD})(?=[{HAMZAH}])", rf"\1{TIPIS}", s)
    # Alif maqshurah tidak dibaca, jadi tandanya di atas fathah tegak sebelumnya. Alif pada "ana" tidak dibaca panjang. Alif sesudah wawu jamak tidak dibaca, jadi tandanya di wawu.
    jeda = "[ \u00A0]+(?:[\u06D6-\u06DB][ \u00A0]+)?"
    ana = f"(?<![ء-\u0652\u0670])[وف]?{F}?أ{F}ن"
    return re.sub(f"({ana})?({MAD})([اى]?)(?={jeda}(?:[{HAMZAH}]|ا{KA}))", lambda m: m[0] if m[1] and m[2] == F + "ا" or m[3] == "ا" and "و" not in m[2] or m[3] == "ى" and m[2] != KA else (m[1] or "") + m[2] + TIPIS + m[3], s)

NUN = "\u08D9"
def nun_kecil(s):
    """Tanwin yang bertemu hamzah wasal dibaca "ni" saat disambung: diberi nun kecil berkasrah di bawah alif wasalnya."""
    return re.sub(f"([{FT}{DT}{KT}][اى]?[ \u00A0]+(?:[\u06D6-\u06DB][ \u00A0]+)?ا)(?=[ء-ي])", rf"\1{NUN}", s)
