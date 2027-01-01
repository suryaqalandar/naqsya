/* 1. Mengenal angka */
const DAFTAR = [...Array(21).keys(), 30, 40, 50, 60, 70, 80, 90, 100];
const KISAH = { 1: 'Kiblat kita satu, yaitu Ka’bah.', 2: 'Shalat Subuh 2 rakaat.', 3: 'Shalat Maghrib 3 rakaat.', 4: 'Madzhab fiqih ada 4. Kita bermadzhab Syafi’i.', 5: 'Shalat wajib 5 waktu.', 6: 'Puasa sunnah Syawwal 6 hari.', 7: 'Sepekan ada 7 hari.', 8: 'Golongan penerima zakat ada 8.', 9: 'Wali Songo ada 9.', 10: 'Puasa sunnah Asyura tanggal 10 Muharram.' };
const GAMBAR = { 1: 'kabah', 2: 'sandal', 3: 'kurma', 4: 'buku', 5: 'bintang', 6: 'telur', 7: 'balon', 8: 'apel', 9: 'bunga', 10: 'pensil' };
const puluhan = n => `<div class="puluh">${Array.from({ length: n / 10 }, () => `<span>${'<i></i>'.repeat(10)}</span>`).join('')}</div>`;
if (POS.angka === undefined) POS.angka = 1;
const angka = () => sub('Mengenal angka', 'Dari 0 sampai 100', [['Kenali angka', '#FFC93C', '123', kenal], ['Tabel 1 sampai 100', '#A9DDB5', G$('tabel'), tabel]]);
function kenal() {
  lembar('angka', 'Kenali angka', DAFTAR.map(n => ({ n, kata: KISAH[n] || (n === 0 ? 'Nol artinya tidak ada.' : n > 20 ? `${nama(n / 10)[0].toUpperCase() + nama(n / 10).slice(1)} kelompok, masing-masing 10.` : 'Ketuk gambarnya sambil menghitung.') })),
    ({ n }) => `<div class="besar">${n}</div><div class="nama">${nama(n)}</div>${n === 0 ? '<div class="kosong0"></div>' : n > 20 ? puluhan(n) : kumpul(GAMBAR[n] || 'bintang', n, .8)}`, angka, ['Tiru dengan jari', d => tiru(d.n)]);
  const n = DAFTAR[POS.angka]; bisaHitung(app, i => bilang(i === n ? `${nama(i)}! ${KISAH[n] || ''}` : nama(i)));
}
function tabel() {
  baru(); layar('Tabel 1 sampai 100', 'Ketuk satu angka', `<div class="kartu isi lebar"><div class="tabel">${Array.from({ length: 100 }, (_, i) => `<button>${i + 1}</button>`).join('')}</div></div>${kata('Coba baca satu baris dari kiri ke kanan.')}`, null, angka, lup('tabel'));
  $$('.tabel button').forEach((b, i) => b.onclick = () => { $$('.tabel .aktif').forEach(x => x.classList.remove('aktif')); b.classList.add('aktif'); getar(8); bilang(`${i + 1}, ${nama(i + 1)}.`) });
}
const G = { 0: ['M100 30C50 30 40 85 40 120C40 165 60 210 100 210C140 210 160 165 160 120C160 75 142 30 101 30'], 1: ['M66 70L108 30V210'], 2: ['M50 82C48 48 74 30 101 30C136 30 154 54 151 82C147 122 86 158 50 210H156'], 3: ['M54 52C68 36 84 30 102 30C133 30 149 50 148 72C147 100 124 113 94 115C131 114 156 132 155 163C154 193 130 210 100 210C76 210 58 201 47 184'], 4: ['M112 30L42 150H168', 'M130 92V210'], 5: ['M146 30H70L60 110C74 98 89 94 105 94C139 94 157 119 156 151C155 186 131 210 99 210C77 210 60 202 48 187'], 6: ['M138 34C90 50 47 96 47 152C47 189 70 210 102 210C134 210 155 188 155 159C155 128 134 109 104 109C77 109 56 123 48 146'], 7: ['M46 30H156C125 86 100 142 90 210'], 8: ['M143 64C141 42 122 30 100 30C75 30 58 46 58 68C58 116 152 106 152 160C152 191 130 210 100 210C70 210 48 191 48 162C48 108 144 116 144 68'], 9: ['M152 84C148 114 127 130 100 130C70 130 49 110 49 80C49 50 72 30 100 30C132 30 152 50 152 88C152 138 141 184 107 210'] };
function tiru(n) { const d = [...String(n)]; goresan(`Tiru angka ${n}`, d.flatMap((c, i) => G[c].map(p => ({ p, x: i * 170 }))), `Bagus! Ini angka ${nama(n)}.`, () => tiru(n), ['Selesai', kenal], kenal) }

/* 2-5. Berhitung */
const JENIS = ['kurma', 'apel', 'jeruk', 'balon', 'bintang', 'buku', 'bunga', 'pensil', 'kue'], DIBERI = JENIS.filter(x => x !== 'bintang');
const dekat = (b, min = 0) => { const s = new Set([b]); while (s.size < 3) { const x = b + [-2, -1, 1, 2][acak(4)]; if (x >= min) s.add(x) } return [...s].sort((x, y) => x - y) };
const pasangan2 = (f, a, b) => { const r = []; for (let x = a; x <= b; x++) for (let y = 1; y < x; y++) if (f(x, y)) r.push([x, y]); return r };
const BANTU = '<button class="t p" data-h>Bantu menghitung</button>';
/* Kotak sepuluh: dua kali lima kotak yang diisi, untuk bilangan di atas 10. */
const kotak10 = (a, b, ambil) => { const n = a + b; return `<div class="kotak10">${[0, 10].filter(k => k < n).map(k => `<div>${Array.from({ length: 10 }, (_, i) => { const x = k + i; return `<i class="${x < a ? 'isi1' : x < n ? 'isi2' : ''} ${ambil && x >= n - ambil && x < n ? 'dmb' : ''}"></i>` }).join('')}</div>`).join('')}</div>` };
const isiHasil = (a, n) => { const z = a.beres; a.beres = s => { const k = $('.soal u'); k.textContent = n; k.className = 'ok'; z(s) } };

function hitung() {
  ronde('hitung', 'Menghitung', ['Sampai 5', 'Sampai 10', 'Sampai 20'], a => {
    const n = a.ambil([[2, 3, 4, 5], [6, 7, 8, 9, 10], [11, 12, 13, 14, 15, 16, 17, 18, 19, 20]][a.t - 1]), q = JENIS[acak(JENIS.length)];
    a.pasang(`<div class="kartu isi"><p class="tanya">Ada berapa ${q}?</p>${kumpul(q, n)}</div>${kata('Ketuk gambarnya satu per satu.')}${pilihan(dekat(n))}`, BANTU);
    bisaHitung(app, i => bilang(nama(i))); const h = () => hitungkan(app, a.g); $('[data-h]').onclick = h;
    a.jawab('.pilih button', n, `Betul, ada ${nama(n)}!`, 'Hampir! Kita hitung lagi bersama.', h);
  });
}
function tambah() {
  ronde('tambah', 'Tambah', ['Hasil sampai 5', 'Hasil sampai 10', 'Hasil sampai 20'], a => {
    const [h, b] = a.ambil(a.t === 1 ? pasangan2(() => 1, 2, 5) : a.t === 2 ? pasangan2(() => 1, 6, 10) : pasangan2((x, y) => y <= 9 && x - y <= 10 && x - y >= y, 11, 19)), x = h - b, q = DIBERI[acak(DIBERI.length)], u = Math.max(24, Math.min(56, Math.floor((ruang()[0] - 70) / 2 / Math.min(3, Math.max(x, b))) - 8, Math.floor(ruang()[1] * .75 / Math.ceil(Math.max(x, b) / 3)) - 4)), k = a.t === 3;
    a.pasang(`<div class="kartu isi"><p class="tanya">Ahmad punya ${x} ${q}. Ibu <nobr>memberi ${b} lagi.</nobr> Sekarang ada berapa?</p>${k ? kotak10(x, b) : `<div class="jumlah"><div class="kel">${benda(q, x, u)}</div><b>+</b><div class="kel">${benda(q, b, u)}</div></div>`}<div class="soal"><span>${x}</span><i>+</i><span>${b}</span><i>=</i><u>?</u></div></div>${kata(k ? 'Penuhi dulu kotak sepuluh, lalu hitung sisanya.' : 'Gabungkan, lalu hitung semuanya.')}${pilihan(dekat(h))}`, k ? BANTU : '<button class="t p" data-h>Gabungkan dan hitung</button>');
    bisaHitung(app, i => bilang(nama(i)));
    const f = () => { if (k) { kotakHitung(a.g, h); return } const m = $$('.kel'); if (m[1]) { const v = ukur(h, .72); m[0].append(...m[1].children); m[1].remove(); $('.jumlah>b').remove(); m[0].classList.add('gabung'); m[0].style.setProperty('--l', lebar(h, v) + 22 + 'px'); $$('.b', m[0]).forEach(e => e.style.setProperty('--b', v + 'px')); pas() } hitungkan(app, a.g) };
    $('[data-h]').onclick = f; isiHasil(a, h); a.jawab('.pilih button', h, `Betul! ${x} tambah ${b} sama dengan ${h}.`, 'Hampir! Kita hitung lagi bersama.', f);
  });
}
async function kotakHitung(g, n, dari = 0) { const saya = ++hitungKe, s = $$('.kotak10 .isi1, .kotak10 .isi2').filter(x => !x.classList.contains('dmb')); s.forEach(x => x.textContent = ''); for (let i = 0; i < n; i++) { await tunggu(i < 10 ? 160 : 420); if (!masih(g) || saya !== hitungKe) return; s[i].textContent = i + 1; bilang(nama(i + 1) + (i === n - 1 ? '!' : ' ...')) } }
function kurang() {
  ronde('kurang', 'Kurang', ['Dari 5', 'Dari 10', 'Dari 20'], a => {
    const [n, b] = a.ambil(a.t === 1 ? pasangan2((x, y) => y <= 3, 3, 5) : a.t === 2 ? pasangan2((x, y) => y <= 5, 6, 10) : pasangan2((x, y) => y <= 9, 11, 18)), q = DIBERI[acak(DIBERI.length)], mk = ['kurma', 'apel', 'jeruk', 'kue'].includes(q), sisa = n - b, k = a.t === 3;
    a.pasang(`<div class="kartu isi"><p class="tanya">${mk ? `Ahmad punya ${n} ${q}. Ahmad <nobr>memakan ${b}.</nobr>` : `Ada ${n} ${q}. Ahmad <nobr>menyimpan ${b}.</nobr>`} Sisanya berapa?</p>${k ? kotak10(n, 0) : kumpul(q, n, .72)}<div class="soal"><span>${n}</span><i>−</i><span>${b}</span><i>=</i><u>?</u></div></div>${kata(k ? `Ambil ${b} dari kotaknya.` : `Ketuk ${b} ${q} yang ${mk ? 'dimakan' : 'disimpan'}.`)}${pilihan(dekat(sisa))}`, BANTU);
    let ambil = 0; const buang = e => { if (ambil >= b || e.classList.contains('pergi')) return; ambil++; e.classList.remove('masuk'); e.classList.add('pergi'); getar(12); bilang(ambil < b ? `${b - ambil} lagi.` : 'Sekarang hitung sisanya.') };
    $$('.b').forEach(e => e.onclick = () => { if (ambil < b) buang(e); else if (!e.classList.contains('pergi') && !e.classList.contains('hit')) { const m = $$('.b.hit').length + 1; $('em', e).textContent = m; e.classList.add('hit'); bilang(nama(m)) } });
    const f = async () => { if (k) { const s = $$('.kotak10 .isi1'); s.slice(-b).forEach(x => { x.textContent = ''; x.classList.add('dmb') }); kotakHitung(a.g, sisa); return } for (const e of $$('.b').reverse()) { if (ambil >= b) break; buang(e); await tunggu(260); if (!masih(a.g)) return } hitungkan(app, a.g) };
    if (k) $$('.kotak10 .isi1').forEach((e, i, s) => e.onclick = () => { const t = s.filter(x => !x.classList.contains('dmb')); if (n - t.length < b) { t[t.length - 1].classList.add('dmb'); getar(12); bilang(t.length - 1 > sisa ? `${t.length - 1 - sisa} lagi.` : 'Sekarang hitung sisanya.') } });
    $('[data-h]').onclick = f; isiHasil(a, sisa); a.jawab('.pilih button', sisa, `Betul! Sisanya ${nama(sisa)}.`, 'Hampir! Kita hitung lagi bersama.', f);
  });
}
function banding() {
  ronde('banding', 'Bandingkan', ['Banyak dan sedikit', 'Angka besar dan kecil', 'Urutan angka'], a => {
    const t = a.t, q = JENIS[acak(JENIS.length)];
    if (t === 1 || t === 2) {
      const m = t === 1 ? 5 : 9, [macam, x, y] = a.ambil([...(t === 1 ? ['banyak', 'sedikit', 'sama'] : ['besar', 'kecil'])].flatMap(w => { const r = []; for (let x = 1; x <= m; x++) for (let y = 1; y <= m; y++) if (w === 'sama' ? x < 4 && y < 4 && x === y : x !== y) r.push([w, x, y]); return w === 'sama' ? [...r, ...r, ...r] : r }));
      if (macam === 'sama') {
        const z = [1, 2, 3, 4].filter(k => k !== x), l = kocok([x, ...kocok(z).slice(0, 1)]);
        a.pasang(`<div class="kartu isi"><p class="tanya">Mana yang sama banyak dengan ini?</p><div class="contoh">${sedikit(q, x, 44)}</div><div class="wadah">${l.map(k => `<button data-x="${k}" aria-label="${k}">${sedikit(DIBERI.find(d => d !== q), k)}</button>`).join('')}</div></div>${kata('Hitung dulu, lalu ketuk jawabannya.')}`);
        a.jawab('.wadah button', x, `Betul! Sama-sama ${nama(x)}.`, 'Coba hitung yang satunya.'); return;
      }
      const besar = macam === 'banyak' || macam === 'besar', b = besar ? Math.max(x, y) : Math.min(x, y);
      a.pasang(`<div class="kartu isi"><p class="tanya">${t === 1 ? 'Mana yang lebih' : 'Angka mana yang lebih'} <b class="mrh">${macam}</b>?</p><div class="wadah">${[x, y].map(n => `<button data-x="${n}" aria-label="${n}">${t === 1 ? sedikit(q, n) : `<span class="agk">${n}</span>`}</button>`).join('')}</div></div>${kata('Ketuk jawabannya.')}`);
      a.jawab('.wadah button', b, `Betul! ${b} lebih ${macam} daripada ${x + y - b}.`, 'Coba lihat yang satunya.'); return;
    }
    const mulai = a.ambil([...Array(14).keys()].map(x => ({ u: x % 2, m: x + 1 })));
    if (mulai.u) {
      const h = 1 + acak(3), d = [0, 1, 2, 3].map(k => mulai.m + k), b = d[h]; a.pasang(`<div class="kartu isi"><p class="tanya">Angka berapa yang hilang?</p><div class="soal">${d.map((x, k) => k === h ? '<u>?</u>' : `<span class="kt">${x}</span>`).join('')}</div></div>${kata('Sebutkan angkanya berurutan.')}${pilihan(dekat(b, 1))}`); isiHasil(a, b); a.jawab('.pilih button', b, `Betul! ${d.join(', ')}.`, 'Coba sebutkan dari awal.'); return;
    }
    const u = kocok([...Array(10).keys()].map(x => x + 1)).slice(0, 3).sort((x, y) => x - y); let d = kocok(u); if (d.join() === u.join()) d.reverse(); let i = 0;
    a.pasang(`<div class="kartu isi"><p class="tanya">Urutkan dari yang paling kecil.</p><div class="soal">${'<u></u>'.repeat(3)}</div></div>${kata('Ketuk angka yang paling kecil dulu.')}${pilihan(d)}`);
    $$('.pilih button').forEach(e => e.onclick = () => { if (+e.dataset.x === u[i]) { const k = $$('.soal u')[i++]; k.textContent = e.dataset.x; k.className = 'ok'; e.classList.add('pakai'); e.disabled = true; getar(12); nada(i * 2); i === 3 ? a.beres(`Betul! ${u.join(', ')}.`) : bilang('Lalu yang mana?') } else a.keliru(e, 'Cari yang lebih kecil lagi.') });
  });
}
const sedikit = (q, n, u) => { u = u || (n <= 2 ? 84 : n <= 4 ? 62 : 54); return `<div class="benda" style="--l:${u === 44 ? n * (u + 6) : (n <= 3 ? 1 : 2) * (u + 6) - 5}px">${Array.from({ length: n }, () => `<span class="b masuk" style="--b:${u}px">${G$(q)}</span>`).join('')}</div>` };

/* 6. Angka Arab */
const NAR = ['صِفْرٌ', 'وَاحِدٌ', 'اِثْنَانِ', 'ثَلَاثَةٌ', 'أَرْبَعَةٌ', 'خَمْسَةٌ', 'سِتَّةٌ', 'سَبْعَةٌ', 'ثَمَانِيَةٌ', 'تِسْعَةٌ', 'عَشَرَةٌ'], arabkan = n => [...String(n)].map(c => '٠١٢٣٤٥٦٧٨٩'[c]).join('');
if (POS.arab === undefined) POS.arab = 1;
function arab() { lembar('arab', 'Angka Arab', NAR.map((x, n) => ({ x, n })), ({ x, n }) => `<div class="arab ab">${arabkan(n)}</div><div class="arab an" lang="ar" dir="rtl">${x}</div><div class="nama rdp">${n}, ${nama(n)}</div>`, menu, ['Pasangkan', pasangArab], 'Angka ini dipakai untuk nomor ayat.') }
function pasangArab() { const d = kocok([1, 2, 3, 4, 5, 6, 7, 8, 9, 10]).slice(0, 4); pasangan('Pasangkan', 'Angka biasa dan angka Arab', d.map(x => [x, x, `<span class="arab">${arabkan(x)}</span>`]), 'Angka mana yang sama?', x => `Betul, ${nama(x[0])}.`, pasangArab, arab, 'pakaiarab') }
