#!/usr/bin/env python3
"""Menyusun app/src/main/assets/ragam.html: semua pelajaran umum dalam satu berkas, tanpa internet.

Perlu: npm pack @iconify-json/fluent-emoji-flat (letaknya di FLUENT), playwright dengan Chrome, fonttools, brotli.
Tiap gambar diukur pikselnya lalu diberi bingkai persegi yang tepat di tengah; metrik huruf Baloo dan Syahrazad
diatur supaya angka dan huruf besar berdiri tepat di tengah wadahnya.
"""
import base64, json, os, re, sys, io
from pathlib import Path
from fontTools.ttLib import TTFont
from fontTools import subset
from playwright.sync_api import sync_playwright
DI = Path(__file__).parent; AKAR = DI.parent.parent
FLUENT = Path(os.environ.get('FLUENT', '/tmp/ikon/package/icons.json')); HURUF = Path(os.environ.get('HURUF', '/home/claude/mock2'))
baca = lambda n: (DI / n).read_text()

def huruf(berkas, unicodes, tengah, tinggi):
    """tengah: tinggi titik tengah huruf dari garis dasar, tinggi: jumlah naik dan turun; keduanya dalam satuan em."""
    t = TTFont(HURUF / berkas); u = t['head'].unitsPerEm
    o = subset.Options(); o.layout_features = ['*']; o.flavor = 'woff2'; s = subset.Subsetter(o); s.populate(unicodes=unicodes); s.subset(t)
    naik, turun = round((tinggi / 2 + tengah) * u), round((tinggi / 2 - tengah) * u)
    h, q = t['hhea'], t['OS/2']; h.ascent, h.descent, h.lineGap = naik, -turun, 0
    q.sTypoAscender, q.sTypoDescender, q.sTypoLineGap, q.usWinAscent, q.usWinDescent = naik, -turun, 0, naik, turun
    b = io.BytesIO(); t.flavor = 'woff2'; t.save(b); return base64.b64encode(b.getvalue()).decode()

def gambar(p):
    F = json.loads(FLUENT.read_text())['icons']
    F['coconut']['body'] = re.sub(r'(?i)#(?:9b9b9b|998ea4|e6e6e6)', '#FFFDF6', re.sub(r'(?i)#d3d3d3', '#EFE3CF', F['coconut']['body']))
    g = p.new_page(); g.set_content('<body></body>')
    semua = g.evaluate("(k)=>{%s; return {B, FLUENT}}" % ("const KAOS=k;" + baca('gambar.js')), F['t-shirt']['body'])
    isi = {n: ('0 0 64 64', re.sub(r'^<svg[^>]*>|</svg>$', '', v)) for n, v in semua['B'].items()}
    for n, f in semua['FLUENT'].items():
        if n not in isi: isi[n] = ('0 0 32 32', F[f]['body'])
    ukur = """async ([vb, d]) => { const n = 640, [,, w] = vb.split(' ').map(Number), t = w * .125; const s = `<svg xmlns="http://www.w3.org/2000/svg" width="${n}" height="${n}" viewBox="${-t} ${-t} ${w + 2 * t} ${w + 2 * t}">${d}</svg>`;
      const i = new Image; i.src = 'data:image/svg+xml;utf8,' + encodeURIComponent(s); await i.decode(); const c = document.createElement('canvas'); c.width = c.height = n; const x = c.getContext('2d'); x.drawImage(i, 0, 0); const p = x.getImageData(0, 0, n, n).data;
      let a = n, b = n, e = 0, f = 0; for (let y = 0; y < n; y++) for (let k = 0; k < n; k++) if (p[(y * n + k) * 4 + 3] > 90) { a = Math.min(a, k); e = Math.max(e, k + 1); b = Math.min(b, y); f = Math.max(f, y + 1) } const q = (w + 2 * t) / n; return [a * q - t, b * q - t, e * q - t, f * q - t] }"""
    hasil = {}
    for n, (vb, d) in sorted(isi.items()):
        a, b, e, f = g.evaluate(ukur, [vb, d]); s = max(e - a, f - b) * 1.04
        hasil[n] = [' '.join(f'{x:.2f}'.rstrip('0').rstrip('.') for x in ((a + e - s) / 2, (b + f - s) / 2, s, s)), d]
    return hasil

DALAM = 'benda b gbr gc besar dua2 nama rdp ktr kosong0 puluh jumlah kel gabung kotak10 soal wadah agk contoh ab an pas petak ejaan kosong suku kataeja slot rapat kalimat cerita noda diam pola lawan tny petunjuk alur jam tarik pilih kotak2 deret menu lgk saklar baris tiga dua'.split()
SIFAT = 'font-size line-height width height min-width min-height max-width max-height gap padding padding-left padding-right --u --b --l'.split()
def pecah(v):
    """Memecah nilai CSS di spasi terluar saja."""
    out, d, k = [], 0, ''
    for ch in v:
        d += (ch == '(') - (ch == ')')
        if ch == ' ' and d == 0: out.append(k); k = ''
        else: k += ch
    return out + [k]
def berskala(css):
    """Ukuran di dalam kartu dan di tombol jawaban dikalikan --z, yang diatur oleh pas() di dasar.js."""
    def aturan(m):
        sel, isi = m.group(1), m.group(2)
        if sel.startswith('@') or not any(re.search(r'\.' + k + r'(?![\w-])', sel) for k in DALAM) or '.lama' in sel or 'header' in sel or '.kata ' in sel: return m.group(0)
        def nilai(d):
            n, _, v = d.partition(':')
            if n not in SIFAT or 'var(--z' in v: return d
            return n + ':' + ' '.join(f'calc(({x})*var(--z,1))' if re.search(r'\dpx|vh|vw|var\(--[bl]\)', x) and x != 'var(--u)' else x for x in pecah(v))
        return sel + '{' + ';'.join(nilai(d) for d in isi.split(';')) + '}'
    return re.sub(r'([^{}]+)\{([^{}]*)\}', aturan, css)

def susun():
    with sync_playwright() as pw:
        p = pw.chromium.launch(executable_path=os.environ.get('CHROME', '/usr/bin/google-chrome')); G = gambar(p); p.close()
    data = lambda n: 'data:image/svg+xml;base64,' + base64.b64encode((HURUF / n).read_bytes()).decode()
    latin = [*range(0x20, 0x7F), 0x2212, *range(0x2018, 0x201E), 0x2026, 0x2013]; arab = [0x20, *range(0x621, 0x653), *range(0x660, 0x66A), 0x670, 0x671, 0xFDFA]
    js = '\n'.join(baca(n) for n in ('dasar.js', 'angka.js', 'huruf.js', 'sekitar.js', 'menu.js'))
    dipakai = G
    css = berskala(baca('ragam.css')).replace('%%BALOO%%', huruf('baloo_600.ttf', latin, .304, 1.3)).replace('%%NASKH%%', huruf('syahrazad.ttf', arab, .218, 2.04))
    kepala = f"const WAJAH='{data('ahmad_wajah.svg')}',BADAN='{data('ahmad_badan.svg')}',LAMBAI='{data('ahmad_lambai.svg')}',TIDUR='{data('ahmad_tidur.svg')}',GBR={json.dumps(dipakai, ensure_ascii=False, separators=(',', ':'))};\nconst G$=n=>`<svg viewBox=\"${{GBR[n][0]}}\" aria-hidden=\"true\">${{GBR[n][1]}}</svg>`;"
    h = f'<!DOCTYPE html>\n<html lang="id"><head><meta charset="utf-8"><title>Belajar bersama Ahmad</title><meta name="viewport" content="width=device-width,initial-scale=1"><style>{css}</style></head><body><div id="app"></div><script>{{\n{kepala}\n{js}\n}}</script></body></html>\n'
    k = AKAR / 'app/src/main/assets/ragam.html'; k.write_text(h); print(k, len(h) // 1024, 'KB', len(dipakai), 'gambar')
LAMBANG = 'angka hitung banding tambah kurang arab huruf eja membaca warna sekitar waktu'.split()
def lambang():
    """Lambang bulat tiap pelajaran untuk menu belajar di aplikasi, dari menu contoh di berkas yang sama."""
    from PIL import Image
    with sync_playwright() as pw:
        p = pw.chromium.launch(executable_path=os.environ.get('CHROME', '/usr/bin/google-chrome')); g = p.new_page(viewport={'width': 400, 'height': 1200}, device_scale_factor=4)
        g.goto((AKAR / 'app/src/main/assets/ragam.html').as_uri()); g.wait_for_timeout(300)
        for n, e in zip(LAMBANG, g.query_selector_all('.lgk'), strict=True):
            b = Image.open(io.BytesIO(e.screenshot())).convert('RGBA'); k = Image.new('L', (b.width * 4,) * 2, 0)
            from PIL import ImageDraw; ImageDraw.Draw(k).ellipse((2, 2, k.width - 3, k.height - 3), fill=255); b.putalpha(k.resize((b.width, b.height)))
            b.resize((192, 192), Image.LANCZOS).save(AKAR / f'app/src/main/res/drawable-nodpi/ragam_{n}.webp', quality=88, method=6)
        p.close()
if __name__ == '__main__': susun(); lambang()
