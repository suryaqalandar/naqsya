"""Menggambar Ahmad: seluruh badan dan kepala saja: gamis putih, peci hitam, ransel biru-merah.

python3 gambar_ahmad.py pratinjau.svg ../app/src/main/res/drawable
Satu daftar bentuk menghasilkan SVG (untuk dilihat) dan VectorDrawable (untuk aplikasi).
"""
import re, sys
L, T = 400, 640
bentuk = []  # (path, isi, garis, tebal)
bagian = "tubuh"  # "turun": lengan yang menjuntai; "atas" dan "lambai": lengan yang menyapa
def isi(d, warna): bentuk.append((d, warna, None, 0, bagian))
def garis(d, warna, tebal): bentuk.append((d, None, warna, tebal, bagian))
def bulat(x, y, rx, ry=None): ry = ry or rx; return f"M{x-rx} {y}A{rx} {ry} 0 1 1 {x+rx} {y}A{rx} {ry} 0 1 1 {x-rx} {y}Z"
def cermin(d):  # dicerminkan terhadap sumbu tengah x = 200; hanya M L C Q Z mutlak
    n = 0; h = []
    for t in re.findall(r"[MLCQZ]|-?[\d.]+", d):
        if t.isalpha(): h.append(t); n = 0
        else: h.append(f"{400 - float(t):g}" if n % 2 == 0 else t); n += 1
    return " ".join(h)

KULIT, KULIT2, KULIT3 = "#F0C6A0", "#DDA57C", "#F8D9BC"
PUTIH, TEDUH, LIPAT = "#FFFFFF", "#EEF3F7", "#D8E2EA"
PECI, PECI2 = "#1B1F27", "#2E3440"
BIRU, BIRU2, MERAH, MERAH2 = "#22315C", "#33467C", "#D9405A", "#B52C46"
EMAS, TINTA = "#B98A4A", "#3A3F55"

# kaki dan sandal
for m in (lambda d: d, cermin):
    isi(m("M116 528 L156 528 L154 584 L114 584 Z"), KULIT2)
    isi(m("M78 604 C80 580 104 566 130 568 C156 570 170 586 170 606 C170 622 150 628 124 628 C96 628 76 622 78 604 Z"), "#5F6B78")
    isi(m("M84 598 C88 578 108 566 130 568 C152 570 164 584 164 600 C164 612 146 618 124 618 C100 618 82 612 84 598 Z"), KULIT)
    for x, r in ((95, 7), (107, 7.5), (120, 8), (134, 8.5), (150, 10)): isi(m(f"M{x-r} 606 C{x-r} {606-r*1.3} {x+r} {606-r*1.3} {x+r} 606 C{x+r} {606+r*1.3} {x-r} {606+r*1.3} {x-r} 606 Z"), KULIT3)
    isi(m("M90 578 C104 560 150 560 164 580 L166 592 C152 588 146 594 142 606 L134 606 C130 592 112 588 86 594 Z"), MERAH)
    garis(m("M90 580 C106 566 148 566 164 582"), "#4A5562", 4)

# lengan di belakang badan, lalu tangan
for m in (lambda d: d, cermin):
    bagian = "turun" if m is cermin else "tubuh"
    isi(m("M72 420 L102 424 C105 436 105 450 101 461 C98 470 89 475 80 472 C70 469 66 458 67 446 Z"), KULIT); isi(m("M97 432 C107 437 112 448 110 458 C108 464 101 463 100 457 C99 450 97 446 94 443 Z"), KULIT)
    garis(m("M78 456 C79 461 79 465 78 469"), KULIT2, 2); garis(m("M88 456 C89 462 89 466 88 471"), KULIT2, 2); garis(m("M99 445 C101 450 101 454 100 458"), KULIT2, 2)
    isi(m("M132 280 C112 288 104 306 98 330 L56 424 C72 434 92 438 112 436 L140 350 Z"), PUTIH)
    isi(m("M120 372 L140 330 L140 350 L112 436 L100 436 Z"), TEDUH)
    garis(m("M60 414 C76 424 94 427 114 426"), LIPAT, 2)

# lengan menyapa: pangkalnya diam, lengan bawah berputar pada siku (330, 322)
bagian = "lambai"
isi("M343 232 L369 236 L366 262 L341 258 Z", KULIT2)
isi("M340 214 C338 200 346 192 358 193 C371 194 378 202 375 217 C373 232 366 242 354 241 C344 240 341 228 340 214 Z", KULIT)
for x1, y1, x2, y2, t in ((345, 203, 339, 176, 10), (354, 197, 352, 168, 10.5), (363, 198, 366, 171, 10), (371, 206, 379, 183, 9)): garis(f"M{x1} {y1} L{x2} {y2}", KULIT, t)
garis("M344 226 C335 222 329 215 326 207", KULIT, 10)
garis("M349 220 C354 224 361 225 367 222", KULIT2, 2)
isi("M309 312 C317 290 326 266 331 246 L380 254 C378 282 368 312 352 332 C338 346 304 338 309 312 Z", PUTIH)
isi("M331 246 C346 238 368 242 380 254 C366 258 346 256 331 246 Z", LIPAT)
garis("M328 256 C344 266 364 268 379 263", LIPAT, 2)
bagian = "atas"
isi("M262 274 C286 272 306 288 330 300 C348 310 352 330 338 340 C322 350 300 344 284 336 L262 326 Z", PUTIH)
garis("M286 337 C302 344 322 349 338 340", LIPAT, 2.5)
bagian = "tubuh"

# gamis
isi("M150 266 C134 270 124 280 122 296 L118 400 L92 540 C120 556 160 560 200 560 C240 560 280 556 308 540 L282 400 L278 296 C276 280 266 270 250 266 Z", PUTIH)
isi("M282 400 L308 540 C296 547 282 551 268 554 L262 420 L268 330 L279 320 Z", TEDUH)
isi("M118 400 L92 540 C98 544 106 547 114 549 L132 410 L130 340 L121 330 Z", TEDUH)
garis("M168 430 C166 476 160 520 154 554", LIPAT, 3); garis("M232 436 C236 480 240 520 244 555", LIPAT, 3); garis("M203 450 C204 490 204 520 203 552", LIPAT, 2.5)
garis("M96 530 C130 546 166 549 200 549 C234 549 270 546 304 530", LIPAT, 2)

# tali ransel
for m in (lambda d: d, cermin):
    isi(m("M150 264 L170 262 C156 290 150 322 148 352 L126 350 C126 316 132 284 150 264 Z"), BIRU)
    garis(m("M155 270 C142 292 136 320 135 346"), BIRU2, 2.5)
    isi(m("M127 340 L149 342 L148 366 L125 364 Z"), MERAH); isi(m("M122 362 L150 365 L149 379 L121 376 Z"), MERAH2)
isi("M125 376 L145 379 L138 442 L120 440 Z", MERAH)
isi("M255 379 L275 376 L279 412 L261 415 Z", MERAH); isi("M259 408 L282 402 L288 420 L265 428 Z", MERAH2)

# saku
isi("M222 340 L252 340 L252 372 C246 379 238 382 230 382 L222 374 Z", PUTIH); garis("M222 340 L222 374 L231 382 C240 382 247 379 252 372", LIPAT, 2)
isi("M221 334 L253 334 L253 346 L221 346 Z", "#F3E9D8"); garis("M221 334 L253 334 M221 346 L253 346", TINTA, 1.6); garis("M225 340 C229 335 233 345 237 340 C241 335 245 345 249 340", EMAS, 2)

# leher, kerah, dan bordir depan
isi("M180 222 L220 222 L223 262 C215 270 185 270 177 262 Z", KULIT); isi("M180 222 L220 222 L221 246 C210 255 190 255 179 246 Z", KULIT2)
isi("M166 250 C178 266 222 266 234 250 L238 268 C222 284 178 284 162 268 Z", "#F3E9D8")
garis("M166 250 C178 266 222 266 234 250", TINTA, 2); garis("M162 268 C178 284 222 284 238 268", TINTA, 1.6)
garis("M168 262 C172 257 176 270 181 268 C185 262 188 276 192 273", EMAS, 2.2); garis("M232 262 C228 257 224 270 219 268 C215 262 212 276 208 273", EMAS, 2.2)
isi("M189 277 L211 277 L211 420 L200 434 L189 420 Z", "#F8F1E4"); garis("M189 277 L189 420 L200 434 L211 420 L211 277", TINTA, 1.8)
for y in range(304, 410, 26): garis(f"M200 {y-9} C192 {y-7} 193 {y+1} 200 {y} C207 {y-1} 208 {y+7} 200 {y+9}", EMAS, 2.2)
for y in (286, 317, 343, 369): isi(bulat(200, y, 3.6), "#8A6A3C"); isi(bulat(200, y, 1.4), "#F8F1E4")

# telinga, wajah
for m in (lambda d: d, cermin):
    isi(m("M130 146 C118 136 107 144 108 160 C109 177 121 190 135 184 Z"), KULIT); garis(m("M126 154 C118 152 114 161 118 170 C120 174 124 176 128 175"), KULIT2, 3)
isi("M124 78 L276 78 C284 142 280 184 256 212 C240 230 220 240 200 240 C180 240 160 230 144 212 C120 184 116 142 124 78 Z", KULIT)
isi("M122 80 L278 80 L279 146 C264 121 236 109 200 109 C164 109 136 121 121 146 Z", KULIT2)
for m in (lambda d: d, cermin): isi(m("M121 110 L138 110 C133 122 131 138 129 156 C123 150 120 134 121 110 Z"), "#3B2A22")  # rambut di sisi peci
for m in (lambda d: d, cermin):
    garis(m("M150 138 C157 130 170 129 180 134"), "#3B2A22", 5)
    bagian = "mata"
    isi(bulat(166, 161, 14.5, 12) if m("M0 0")=="M0 0" else bulat(234, 161, 14.5, 12), PUTIH)
    x = 167 if m("M0 0") == "M0 0" else 233
    isi(bulat(x, 161, 9.5, 11), "#2A1B16"); isi(bulat(x + 3.2, 156.5, 3.2), PUTIH); isi(bulat(x - 3, 166, 1.6), "#8C6A58")
    garis(m("M150 158 C154 146 176 144 183 157"), "#2A1B16", 3.6)
    bagian = "pejam"; garis(m("M150 160 C155 171 177 171 182 160"), "#2A1B16", 4.2); bagian = "tubuh"
    isi(m("M136 190 C136 182 158 182 158 190 C158 198 136 198 136 190 Z"), "#F0A78F")
garis("M192 186 C194 192 206 192 208 186", KULIT2, 3.6)
garis("M184 207 C190 215 210 215 216 207", "#B25A4C", 4); garis("M196 222 C199 224 202 224 205 222", KULIT2, 2.4)

# peci: menyempit ke atas, pas di lebar kepala, sisi bawahnya turun sampai tepat di atas telinga
isi("M117 139 C114 110 119 74 133 42 C137 33 144 28 153 24 C167 18 183 15 200 15 C217 15 233 18 247 24 C256 28 263 33 267 42 C281 74 286 110 283 139 C282 143 278 143 276 139 C266 116 238 101 200 101 C162 101 134 116 124 139 C122 143 118 143 117 139 Z", PECI)
isi("M146 38 C152 33 160 31 168 29 C154 52 146 78 143 107 C137 110 132 114 128 119 C127 90 133 62 146 38 Z", "#252B36")
garis("M137 45 C152 34 176 29 200 29 C224 29 248 34 263 45", PECI2, 2.2)
garis("M122 129 C136 106 164 93 200 93 C236 93 264 106 278 129", PECI2, 2.4)

with open(sys.argv[1], "w") as f:
    f.write(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {L} {T}">')
    for d, i, g, t, b in sorted((x for x in bentuk if x[4] not in ("turun", "pejam")), key=lambda x: x[4] != "lambai"): f.write(f'<path d="{d}" fill="{i or "none"}"' + (f' stroke="{g}" stroke-width="{t}" stroke-linecap="round" stroke-linejoin="round"' if g else "") + "/>")
    f.write("</svg>")
def tulis(berkas, lebar, tinggi, pakai, geser=None, batas=None):
    with open(berkas, "w") as f:
        f.write(f'<!-- Dibuat oleh alat/gambar_ahmad.py -->\n<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{lebar}dp" android:height="{tinggi}dp" android:viewportWidth="{lebar}" android:viewportHeight="{tinggi}">\n')
        if geser: f.write(f'  <group android:translateX="{geser[0]}" android:translateY="{geser[1]}">\n')
        for d, i, g, t, b in bentuk:
            if b not in pakai: continue
            if batas and min(float(y) for y in re.findall(r"[-\d.]+ ([-\d.]+)", d)) > batas: continue
            f.write(f'    <path android:pathData="{d}"' + (f' android:fillColor="{i}"' if i else "") + (f' android:strokeColor="{g}" android:strokeWidth="{t}" android:strokeLineCap="round" android:strokeLineJoin="round"' if g else "") + "/>\n")
        f.write("  </group>\n" if geser else ""); f.write("</vector>\n")
folder = sys.argv[2]
tulis(f"{folder}/ahmad_badan.xml", L, T, ("tubuh", "mata", "atas"))
tulis(f"{folder}/ahmad_lambai.xml", L, T, ("lambai",))
tulis(f"{folder}/ahmad_wajah.xml", 320, 320, ("tubuh", "mata", "turun"), (-40, 14), 335)  # kepala dan bahu
tulis(f"{folder}/ahmad_tidur.xml", 320, 320, ("tubuh", "pejam", "turun"), (-40, 14), 335)
