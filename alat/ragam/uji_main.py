#!/usr/bin/env python3
"""Memainkan semua permainan ragam.html seperti anak: tiap soal harus punya tepat satu jawaban benar, dan semua angka serta huruf bisa ditiru."""
import math, os, re
from pathlib import Path
from playwright.sync_api import sync_playwright
H = Path(__file__).parent.parent.parent / 'app/src/main/assets/ragam.html'; HARI = 'Senin Selasa Rabu Kamis Jumat Sabtu Ahad'.split()
with sync_playwright() as pw:
    b = pw.chromium.launch(executable_path=os.environ.get('CHROME', '/usr/bin/google-chrome')); g = b.new_page(viewport={'width': 393, 'height': 800}); err = []; g.on('pageerror', lambda e: err.append(str(e)))
    g.add_init_script("self.CTT=[];self.HP={baca:()=>self.SIMPANAN||'',simpan:s=>{self.SIMPANAN=s},getar(){},bunyi(n){(self.BNY=self.BNY||{})[n]=(BNY[n]||0)+1},tutup(){CTT.push('tutup')},keluar(){CTT.push('keluar')},atur(){CTT.push('atur')}}"); g.goto(H.as_uri()); e = g.evaluate; e("naqsyaBuka('angka')")
    kata = lambda: e("(document.querySelector('#kata')||{}).textContent||''"); D = lambda s: e("s=>[...document.querySelectorAll(s)].map(x=>x.dataset.x)", s)
    klik = lambda s, x: e("([s,x])=>[...document.querySelectorAll(s)].find(q=>q.dataset.x==x&&!q.disabled).click()", [s, str(x)])
    def coba(s, ok, salah=True):
        o = D(s); ok = str(ok); assert o.count(ok) == 1 and len(set(o)) == len(o), (o, ok, g.inner_text('main'))
        if salah: w = [x for x in o if x != ok][0]; klik(s, w); assert 'Betul' not in kata(), (w, ok, g.inner_text('main'))
        klik(s, ok)
    def gores():
        for i in range(e("document.querySelectorAll('[data-w]').length")):
            P = e(f"(()=>{{const e=document.querySelector('[data-w=\"{i}\"]'),m=e.getScreenCTM(),L=e.getTotalLength(),o=[];for(let t=0;t<=L;t+=12){{const q=e.getPointAtLength(t).matrixTransform(m);o.push([q.x+4,q.y-3])}}const q=e.getPointAtLength(L).matrixTransform(m);o.push([q.x,q.y]);return o}})()")
            g.mouse.move(*P[0]); g.mouse.down(); [g.mouse.move(*x) for x in P]; g.mouse.up()
        assert 'Bagus' in kata(), kata()
    for n in [*range(21), 100]: e(f"UJI.layar.tiru({n})"); gores()
    for h in 'abcdefghijklmnopqrstuvwxyz':
        for B in (1, 0): e(f"UJI.layar.tiruHuruf('{h}',{B})"); gores()
    e("UJI.layar.tiru(8)"); B = g.query_selector('.tiru svg').bounding_box(); g.mouse.move(B['x'] + 20, B['y'] + B['height'] - 20); g.mouse.down(); g.mouse.move(B['x'] + B['width'] / 2, B['y'] + B['height'] / 2); g.mouse.up(); assert 'Bagus' not in kata()
    # Jari anak: meleset sampai 14 piksel, dan cepat (hanya sedikit titik sentuh). Warnanya tidak boleh mendahului jari.
    import random; random.seed(7)
    def jari(kode, langkah, goyang):
        e(kode); beda = []
        for i in range(e("document.querySelectorAll('[data-w]').length")):
            P = e(f"(()=>{{const e=document.querySelector('[data-w=\"{i}\"]'),m=e.getScreenCTM(),L=e.getTotalLength(),o=[];for(let t=0;t<L;t+={langkah})o.push(t);o.push(L);return o.map(t=>{{const q=e.getPointAtLength(t).matrixTransform(m);return[q.x,q.y]}})}})()")
            for k, (x, y) in enumerate(P):
                a, r = random.uniform(0, 6.28), random.uniform(0, goyang) if 0 < k < len(P) - 1 else 0; g.mouse.move(x + r * math.cos(a), y + r * math.sin(a)); k or g.mouse.down()
                u = e("(()=>{const u=document.querySelector('#ujung');if(u.style.display==='none')return null;const c=u.querySelector('circle').getBoundingClientRect();return[c.x+c.width/2,c.y+c.height/2]})()")
                if u and k < len(P) - 1 - 14 // langkah - 1: beda.append(math.hypot(u[0] - x, u[1] - y))
            g.mouse.up()
        assert 'Bagus' in kata(), (kode, langkah, kata()); return max(beda)
    jauh = max(jari(f"UJI.layar.tiru({n})", s, 14) for n in range(10) for s in (12, 40)); jauh2 = max(jari(f"UJI.layar.tiruHuruf('{h}',{B})", 30, 12) for h in 'abcdefghijklmnopqrstuvwxyz' for B in (0, 1)); print('jarak terjauh warna dari jari', round(jauh), round(jauh2), 'piksel'); assert jauh < 34
    jml = {}
    def main(id, f, jawab, kali=6):
        for t in (1, 2, 3):
            for r in range(kali):
                e(f"UJI.TK['{id}']={t};UJI.layar.{f}()")
                for k in range(5): jawab(e(f"UJI.TK['{id}']"), k % 2); assert 'Betul' in kata(), (id, kata(), g.inner_text('main')); jml[id] = jml.get(id, 0) + 1; e("document.querySelector('footer .t').click()")
                assert 'Alhamdulillah' in g.inner_text('#app')
    ang = lambda: [int(x) for x in re.findall(r'\d+', g.inner_text('.tanya'))]; ada = lambda s='.kartu .b': e("s=>document.querySelectorAll(s).length", s)
    main('hitung', 'hitung', lambda t, s: coba('.pilih button', ada(), s))
    def tb(t, s): a = ang(); assert (ada('.isi1,.isi2') if t == 3 else ada()) == sum(a); coba('.pilih button', sum(a), s)
    main('tambah', 'tambah', tb)
    def kr(t, s): a = ang(); assert (ada('.isi1') if t == 3 else ada()) == a[0]; coba('.pilih button', a[0] - a[1], s)
    main('kurang', 'kurang', kr)
    def bd(t, s):
        q = g.inner_text('.tanya'); w = D('.wadah button')
        if 'sama banyak' in q: coba('.wadah button', ada('.contoh .b'), s)
        elif w: v = sorted(map(int, w)); coba('.wadah button', v[1] if re.search('banyak|besar', q) else v[0], s)
        elif 'Urutkan' in q: [klik('.pilih button', x) for x in sorted(map(int, D('.pilih button')))]
        else: d = [x.strip() for x in e("[...document.querySelectorAll('.soal>*')].map(x=>x.textContent)")]; i = [k for k, x in enumerate(d) if x != '?'][0]; coba('.pilih button', int(d[i]) - i + d.index('?'), s)
    main('banding', 'banding', bd, 14)
    def hrf(t, s):
        if t == 1: coba('.pilih button', g.inner_text('.besar').lower(), s)
        elif t == 2: coba('.pilih button', e("document.querySelector('.gbr').getAttribute('aria-label')")[0], s)
        else: h = g.inner_text('.tanya .mrh'); assert D('.petak button').count(h) == 4; [klik('.petak button', h) for _ in range(4)]
    main('hrf', 'mainHuruf', hrf)
    def sus(t, s):
        w = e("document.querySelector('.gbr').getAttribute('aria-label')")
        while w: c = sorted([x for x in e("[...document.querySelectorAll('.pilih button')].filter(q=>!q.disabled).map(q=>q.dataset.x)") if w.startswith(x)], key=len); klik('.pilih button', c[-1]); w = w[len(c[-1]):]
    main('susun', 'susun', sus)
    def wrn(t, s):
        if t < 3: coba('.dua button', g.inner_text('.tanya .mrh'), s); return
        W = e("[...document.querySelectorAll('.pola span svg')].map(x=>x.getAttribute('fill'))"); O = e("[...document.querySelectorAll('.pilih button')].map(x=>[x.querySelector('svg').getAttribute('fill'),x.dataset.x])"); n = next(p for p in (2, 3) if all(W[i] == W[i % p] for i in range(5))); coba('.pilih button', dict(map(tuple, O))[W[5 % n]], s)
    main('warna', 'mainWarna', wrn)
    TB = e("UJI.TEBAK")
    def tbk(t, s): p = e("[...document.querySelectorAll('.petunjuk p')].map(x=>x.textContent)"); coba('.pilih button', next(x[0] for x in TB if x[1:4] == p), s)
    main('tebak', 'tebak', tbk)
    def hr(t, s): u = [x.strip() for x in e("[...document.querySelectorAll('.alur u')].map(x=>x.textContent)")]; i = HARI.index([x for x in u if x != '?'][0]); coba('.pilih button', HARI[(i + 1) % 7] if u[0] != '?' else HARI[i - 1], s)
    main('hari', 'mainHari', hr)
    N = 'satu dua tiga empat lima enam tujuh delapan sembilan sepuluh sebelas'.split() + ['dua belas']
    def jm(t, s):
        if t < 3: a = float(e("document.querySelector('.jarum').style.transform.match(/[\\d.]+/)[0]")); coba('.pilih button', int(a // 30) or 12, s); return
        j = N.index(' '.join(g.inner_text('.tanya .mrh').split()[1:])) + 1; B = g.query_selector('.putar svg').bounding_box(); x, y = B['x'] + B['width'] / 2, B['y'] + B['height'] / 2; g.mouse.move(x, y - 60); g.mouse.down()
        for k in range(1, j + 1): g.mouse.move(x + 60 * math.sin(math.radians(k * 30)), y - 60 * math.cos(math.radians(k * 30)))
        g.mouse.up(); e("document.querySelector('footer .t').click()")
    main('jam', 'jam', jm)
    for f in ('pasangHuruf', 'pasangArab'):
        e(f"UJI.layar.{f}()"); [e(f"document.querySelector('[data-k=\"{x}\"]').click();document.querySelector('[data-r=\"{x}\"]').click()") for x in e("[...document.querySelectorAll('[data-k]')].map(q=>q.dataset.k)")]; assert 'Selesai' in g.inner_text('footer')
    e("UJI.CATAT.kartu=3;UJI.layar.ingat()"); X = D('.ingat button'); q = lambda i: e(f"document.querySelectorAll('.ingat button')[{i}].click()")
    for x in dict.fromkeys(X): [q(i) for i, y in enumerate(X) if y == x]; g.wait_for_timeout(450)
    assert 'Selesai' in g.inner_text('footer') and e("UJI.CATAT.kartu") == 4
    for r in range(3):
        e("UJI.layar.seret()")
        for i in range(6):
            nm = e("document.querySelector('.tarik').getAttribute('data-n')"); B = g.query_selector('.tarik').bounding_box()
            for k in [z.bounding_box() for z in g.query_selector_all('.kotak2 button')]:
                g.wait_for_timeout(430); g.mouse.move(B['x'] + 60, B['y'] + 60); g.mouse.down(); g.mouse.move(k['x'] + 70, k['y'] + 60, steps=4); g.mouse.up()
                if not g.query_selector('.tarik') or e("document.querySelector('.tarik').dataset.n") != nm: break
            else: raise SystemExit('seret ' + nm)
        assert 'Selesai' in g.inner_text('footer')
    # Soal yang sulit kemarin muncul lagi hari ini
    e("()=>{const d=UJI.CATAT.sulit;for(const k in d)delete d[k];d.hitung={'14':20200101};UJI.TK.hitung=1}"); n = 0
    for _ in range(40): e("UJI.TK.hitung=1;UJI.layar.hitung()"); n += ada() == 4; e("UJI.layar.menu()")
    assert n >= 12, n
    # Tawaran istirahat dan tombol Kembali
    e("naqsyaBuka('huruf');CTT=[];UJI.lewat15();UJI.layar.huruf()"); assert 'Istirahat sebentar' in g.inner_text('#app'); g.click('text=Lanjut belajar'); assert 'Kenali huruf' in g.inner_text('#app') and e("CTT") == []
    e("UJI.lewat15();UJI.layar.huruf()"); g.click('button:has-text("Istirahat dulu")'); assert e("CTT") == ['tutup']; e("CTT=[]")
    for id in e("Object.keys(UJI.PELAJARAN)"): e(f"naqsyaBuka('{id}')"); assert g.inner_text('header h1'); e("naqsyaMundur()"); assert e("CTT") == ['tutup'], id; e("CTT=[]")
    e("UJI.layar.kenalHuruf()"); e("naqsyaMundur()"); assert 'Kenali huruf' in g.inner_text('main') and e("CTT") == []; assert e("naqsyaBuka('tidakada')") is False
    assert '"tk"' in e("SIMPANAN"); print(jml, 'galat', err); assert not err; n = e('self.BNY'); print('bunyi', n); assert {'ketuk', 'hitung0', 'benar', 'belum', 'kertas', 'gores'} <= set(n); b.close()
