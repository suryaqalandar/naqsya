#!/usr/bin/env python3
"""Memeriksa setiap layar ragam.html di banyak ukuran: tidak ada yang terpotong, bertumpuk, atau meleset dari tengah wadahnya."""
import sys, io, os
from pathlib import Path
from PIL import Image, ImageChops
from playwright.sync_api import sync_playwright
H = Path(__file__).parent.parent.parent / 'app/src/main/assets/ragam.html'
UKURAN = [(320,480),(320,568),(360,640),(360,740),(393,820),(412,870),(480,980),(280,600),(640,340),(915,390),(853,480),(560,900)]
if len(sys.argv) > 1: UKURAN = [tuple(map(int, x.split('x'))) for x in sys.argv[1].split(',')]
K = lambda id, t, f: f"UJI.TK['{id}']={t};UJI.layar.{f}()"
def P(id, n, f): return f"UJI.POS['{id}']={n};UJI.layar.{f}()"
L = [('pendamping','UJI.layar.pendamping()'),('angka','UJI.layar.angka()')] + [(f'kenal{n}',P('angka',n,'kenal')) for n in (0,1,2,4,6,10,20,28)] + [('tabel','UJI.layar.tabel()'),('tiru5','UJI.layar.tiru(5)'),('tiru100','UJI.layar.tiru(100)')]
for f in ('hitung','tambah','kurang','banding'): L += [(f'{f}{t}.{i}',K(f,t,f)) for t in (1,2,3) for i in range(3)]
L += [('arab3',P('arab',3,'arab')),('arab10',P('arab',10,'arab')),('pasangArab','UJI.layar.pasangArab()'),('huruf','UJI.layar.huruf()')] + [(f'huruf{n}',P('huruf',n,'kenalHuruf')) for n in (0,4,6,12,16,22)] + [('tiruB',"UJI.layar.tiruHuruf('b',1)"),('tirug',"UJI.layar.tiruHuruf('g',0)")]
L += [(f'hrf{t}',K('hrf',t,'mainHuruf')) for t in (1,2,3)] + [('pasangHuruf','UJI.layar.pasangHuruf()'),('eja','UJI.layar.eja()'),('eja0',P('eja',0,'bacaEja')),('eja3',P('eja',3,'bacaEja'))] + [(f'panjang{n}',P('panjang',n,'bacaPanjang')) for n in (0,4,5,8)] + [(f'susun{t}.{i}',K('susun',t,'susun')) for t in (1,2,3) for i in range(3)]
L += [('membaca','UJI.layar.membaca()')] + [(f'kal{n}',P('kal',n,'bacaKalimat')) for n in (3,6,7)] + [(f'cerita{n}',f'UJI.layar.cerita({n})') for n in (0,3,5)] + [('tanya5',"UJI.layar.cerita(5);document.querySelector('footer .t').click()"),('tanya1',"UJI.layar.cerita(1);document.querySelector('footer .t').click()"),('warna','UJI.layar.warna()')] + [(f'mw{t}',K('warna',t,'mainWarna')) for t in (1,2,3)]
kl = lambda f, n, g='': f"UJI.layar.{f}();document.querySelectorAll('[data-m]')[{n}].click();{g}"
L += [('wrn',kl('warna',0)),('btk',kl('warna',1)),('sekitar','UJI.layar.sekitar()')] + [(f'sek{i}',kl('sekitar',i)) for i in range(8)] + [(f'tebak{t}',K('tebak',t,'tebak')) for t in (1,3)] + [(f'ingat{n}',f'UJI.CATAT.kartu={n};UJI.layar.ingat()') for n in (3,4,6)] + [('seret','UJI.layar.seret()'),('waktu','UJI.layar.waktu()'),('shalat',kl('waktu',0)),('hari','UJI.layar.hari()')] + [(f'mh{t}',K('hari',t,'mainHari')) for t in (1,3)] + [('bulan1','UJI.layar.bulan(1)'),('bulan0','UJI.layar.bulan(0)')] + [(f'jam{t}',K('jam',t,'jam')) for t in (1,2,3)] + [('tamat',"UJI.layar.tamat(()=>{},null,'Lima soal sudah selesai.')"),('istirahat','UJI.layar.istirahat(()=>{})')]
gd = lambda id, f: f"UJI.CATAT.besar['{id}']=1;UJI.layar.{f};UJI.CATAT.besar['{id}']=0"
L += [('tabelB',gd('tabel','tabel()')),('bulanB',gd('bulan','bulan(1)')),('pendampingB',gd('pendamping','pendamping()'))] + [(f'ceritaB{n}',gd('cerita',f'cerita({n})')) for n in range(6)]
GULIR = {'tabelB','bulanB','pendampingB','ceritaB0','ceritaB1','ceritaB2','ceritaB3','ceritaB4','ceritaB5','menu','pendamping','angka','huruf','eja','membaca','warna','sekitar','waktu','bulan1','bulan0','hari','tabel'}
CEK = """(gulir) => { const o = [], m = document.querySelector('main'), nm = e => (e.className + ':' + (e.textContent || e.getAttribute('aria-label') || '')).slice(0, 34);
 if (document.documentElement.scrollWidth > innerWidth) o.push('LEBAR'); if (m && !gulir && m.scrollHeight > m.clientHeight + 6) o.push('gulir ' + (m.scrollHeight - m.clientHeight));
 const isi = e => { const r = document.createRange(); r.selectNodeContents(e); return r.getBoundingClientRect() };
 document.querySelectorAll('button,.kata,.kel,.kos,.ok,.kt,.lawan div,h1').forEach(e => { const a = e.getBoundingClientRect(), b = isi(e); if (!a.width || !b.width || e.closest('.ingat') || e.classList.contains('gbr') || e.classList.contains('b') || e.classList.contains('kartu') && e.querySelector('.geleng')) return;
   if (b.left < a.left - 1.5 || b.right > a.right + 1.5 || b.top < a.top - 6 && !e.querySelector('.arab') || b.bottom > a.bottom + 6 && !e.querySelector('.arab')) o.push('LUBER ' + nm(e) + ' ' + [b.left - a.left, a.right - b.right, b.top - a.top, a.bottom - b.bottom].map(Math.round)); if (e.tagName === 'H1' && e.scrollWidth > e.clientWidth) o.push('judul terpotong ' + e.textContent) });
 document.querySelectorAll('.kartu').forEach(e => { if (e.scrollHeight > e.clientHeight + 4 || e.scrollWidth > e.clientWidth + 4) o.push('KARTU penuh ' + (e.scrollHeight - e.clientHeight)) }); return o }"""
SATUAN = '.lgk,.pilih button,.petak button,.isi .dua button,.pas button,.bulat,.kecil,.deret i,.soal u,.soal .kt,.t,.pil,.suku button,.tabel button,.wadah button .agk,.tny,.saklar button,.alur u,.slot .ok,.agk,.gbr,.tarik,.kosong'
def tengah(g, nama):
    """Kotak piksel isi tiap wadah dibandingkan dengan wadahnya. Huruf diukur dari tinggi huruf besarnya, jadi hanya angka dan gambar yang diperiksa tegak lurus."""
    out = []
    for e in g.query_selector_all(SATUAN):
        b = e.bounding_box(); t = (e.text_content() or '').strip()
        if not b or b['width'] < 12 or b['y'] < 0 or b['y'] + b['height'] > g.viewport_size['height'] or b['x'] < 0: continue
        gbr = e.query_selector('svg') is not None
        im = Image.open(io.BytesIO(g.screenshot(clip=dict(x=b['x'], y=b['y'], width=b['width'], height=b['height'])))).convert('RGB'); w, h = im.size
        latar = im.getpixel((w // 2, 5 if h > 30 else 1)) if not gbr or e.evaluate("e=>getComputedStyle(e).backgroundColor!=='rgba(0, 0, 0, 0)'") else im.getpixel((1, 1))
        d = ImageChops.difference(im, Image.new('RGB', im.size, latar)).convert('L').point(lambda x: 255 if x > 40 else 0)
        r = e.evaluate("e=>parseFloat(getComputedStyle(e).borderRadius)||0") ; bulat = e.evaluate("e=>getComputedStyle(e).borderRadius==='50%'")
        s = w / b['width']; m = int((b['width'] * .15 if bulat else min(r * .32, 8) + 1) * s); d = d.crop((m, m, w - m, h - m)); x = d.getbbox()
        if not x: continue
        dx = (x[0] + x[2]) / 2 - d.width / 2; dy = (x[1] + x[3]) / 2 - d.height / 2; dx /= s; dy /= s
        angka = t.isdigit() or t in '?' and t; tol = 2.2
        if abs(dx) > tol or (gbr or (angka and t.isascii())) and abs(dy) > tol: out.append(f"{e.evaluate('e=>e.className||e.parentNode.className')}:{t[:12] or e.get_attribute('aria-label') or '-'} geser {dx:.1f},{dy:.1f}")
    return out
if __name__ == '__main__':
    n = 0
    with sync_playwright() as pw:
        b = pw.chromium.launch(executable_path=os.environ.get('CHROME', '/usr/bin/google-chrome'))
        for w, h in UKURAN:
            c = b.new_context(viewport={'width': w, 'height': h}, device_scale_factor=2, reduced_motion='reduce'); g = c.new_page(); err = []
            g.on('pageerror', lambda e: err.append(str(e))); g.on('console', lambda m: m.type == 'error' and err.append(m.text)); g.goto(H.as_uri()); I = []
            for nm, j in L:
                g.evaluate("()=>{" + j + "}"); g.wait_for_timeout(30); o = g.evaluate(CEK, nm in GULIR)
                if (w, h) in ((360,640),(393,820)) or len(UKURAN) == 1: o += tengah(g, nm)
                if o: n += 1; print(f'{w}x{h}', nm, '|', '; '.join(dict.fromkeys(o)))
                I.append(Image.open(io.BytesIO(g.screenshot())).convert('RGB').resize((w, h)))
            if err: n += 1; print('GALAT', set(err))
            kol = max(1, 2600 // (w + 8)); per = kol * max(1, 1900 // (h + 8))
            for z in range(0, len(I), per):
                s = I[z:z + per]; k = Image.new('RGB', (kol * (w + 8), -(-len(s) // kol) * (h + 8)), 'red'); [k.paste(i, (q % kol * (w + 8), q // kol * (h + 8))) for q, i in enumerate(s)]; k.save(f'/tmp/r_{w}x{h}_{z // per}.png')
            c.close()
        b.close()
    print('masalah:', n); sys.exit(bool(n))
