/* Kerangka semua pelajaran umum Naqsya. Disusun menjadi satu berkas oleh susun.py. */
const HP = self.HP || null;                       // jembatan ke aplikasi; null saat dibuka di komputer
const $ = (s, e = document) => e.querySelector(s), $$ = (s, e = document) => [...e.querySelectorAll(s)], app = $('#app');
const acak = n => Math.floor(Math.random() * n);
const kocok = a => { a = [...a]; for (let i = a.length - 1; i > 0; i--) { const j = acak(i + 1); [a[i], a[j]] = [a[j], a[i]] } return a };
const lain = (a, b, n) => kocok(a.filter(x => x !== b)).slice(0, n);
const tunggu = ms => new Promise(r => setTimeout(r, ms));
const getar = m => { try { HP ? HP.getar() : navigator.vibrate && navigator.vibrate(m) } catch (e) { } };
/* Bunyi dimainkan oleh aplikasi; tombol yang tidak punya bunyi sendiri berbunyi ketukan. Nama: ketuk, hitung0-9, benar, belum, kertas, gores. */
let sudahBunyi = false;
const bunyi = n => { sudahBunyi = true; try { HP && HP.bunyi && HP.bunyi(n) } catch (e) { } };
const nada = i => bunyi('hitung' + i % 10);       // naik satu per satu; sesudah sepuluh mulai lagi dari bawah
document.addEventListener('click', () => { sudahBunyi = false }, true);
document.addEventListener('click', e => { if (!sudahBunyi && e.target.closest('button')) bunyi('ketuk') });
const ahmadGerak = c => { const w = $('.kata .wj'); if (w) { w.classList.remove('angguk', 'miring'); void w.offsetWidth; w.classList.add(c) } };
const benarSuara = () => { getar([15, 40, 15]); bunyi('benar'); ahmadGerak('angguk') };
const belumSuara = () => { bunyi('belum'); ahmadGerak('miring') };
const SATU = ['nol', 'satu', 'dua', 'tiga', 'empat', 'lima', 'enam', 'tujuh', 'delapan', 'sembilan', 'sepuluh', 'sebelas'];
const nama = n => n < 12 ? SATU[n] : n < 20 ? SATU[n - 10] + ' belas' : n === 100 ? 'seratus' : SATU[Math.floor(n / 10)] + ' puluh' + (n % 10 ? ' ' + SATU[n % 10] : '');

/* WebView lama belum mengenal jarak antarisi (gap) di baris; diganti dengan margin. */
(() => { const d = document.createElement('div'); d.style.cssText = 'display:flex;flex-direction:column;gap:1px;position:absolute'; d.innerHTML = '<i></i><i></i>'; document.body.append(d); if (d.scrollHeight !== 1) document.documentElement.classList.add('lama'); d.remove() })();

/* Catatan anak: tingkat tiap permainan, halaman terakhir, dan soal yang pernah sulit. */
let CATAT = { tk: {}, pos: {}, sulit: {}, besar: {}, kartu: 3, seret: 0 };
try { const x = JSON.parse(HP ? HP.baca() : self.SIMPANAN || ''); if (x && x.tk) CATAT = { ...CATAT, ...x } } catch (e) { }
const simpan = () => { try { HP && HP.simpan(JSON.stringify(CATAT)) } catch (e) { } };
const TK = CATAT.tk, POS = CATAT.pos;
const hariIni = () => { const d = new Date; return d.getFullYear() * 10000 + (d.getMonth() + 1) * 100 + d.getDate() };

const PK = '<svg class="pnh" viewBox="0 0 24 24" fill="none" stroke="#14304A" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M14 5l-7 7 7 7"/></svg>', PN = PK.replace('M14 5l-7 7 7 7', 'M10 5l7 7-7 7');
let giliran = 0, balik = null;
const baru = () => ++giliran, masih = g => g === giliran;
function layar(judul, ket, isi, kaki, kembali, titik = '') {
  balik = kembali || menu;
  app.innerHTML = `<header><button class="bulat" data-ke aria-label="Kembali">${PK}</button><div class="jdl"><h1>${judul}</h1><p>${ket}</p></div>${titik}</header><main>${isi}</main>${kaki === null ? '' : `<footer>${kaki}</footer>`}`;
  $('[data-ke]').onclick = () => balik(); gede(); pas();
}
/*
 * Isi kartu dibesarkan sampai mengisi ruangnya, atau dikecilkan sampai muat, sehingga selalu sebesar mungkin tanpa ada yang terpotong.
 * Ukuran di dalam kartu dikalikan --z; perkaliannya ditambahkan ke ragam.css oleh susun.py.
 */
/* Tombol kaca pembesar untuk layar yang isinya padat. Pilihannya diingat per layar; isi yang besar digeser ke bawah. */
const lup = id => `<button class="bulat lup" data-besar="${id}"></button>`;
function gede() {
  const b = $('[data-besar]'), m = $('main'); if (!b) return;
  const atur = () => {
    const ya = !!CATAT.besar[b.dataset.besar]; m.classList.toggle('gede', ya); b.classList.toggle('on', ya); b.setAttribute('aria-label', ya ? 'Kecilkan lagi' : 'Perbesar');
    b.innerHTML = `<svg class="pnh" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round"><circle cx="10.500" cy="10.500" r="7"/><path d="M15.800 15.800L21 21M7.500 10.500h6${ya ? '' : 'M10.500 7.500v6'}"/></svg>`;
  };
  atur(); b.onclick = () => { CATAT.besar[b.dataset.besar] = CATAT.besar[b.dataset.besar] ? 0 : 1; simpan(); getar(8); atur(); pas(); const a = $('.aktif', m); m.scrollTop = 0; if (a) m.scrollTop = a.getBoundingClientRect().top - m.getBoundingClientRect().top - m.clientHeight / 2 };
}
const luber = e => e.scrollWidth > e.clientWidth + 1 || e.scrollHeight > e.clientHeight + 2;
function pas() {
  const h = $('header h1'), m = $('main'), k = $('main>.isi'), G = m.classList.contains('gede');
  if (h) { h.style.fontSize = ''; const lb = () => { const r = document.createRange(); r.selectNodeContents(h); return r.getBoundingClientRect().width }; for (let u = 25; lb() > h.getBoundingClientRect().width - .5 && u > 11; u--) h.style.fontSize = u + 'px' }
  $$('.pilih,.kotak2,.deret,.menu,.saklar').forEach(g => { g.style.setProperty('--z', 1); for (let z = .95; z > .5 && $$('button,b', g).some(e => e.tagName === 'B' ? e.scrollWidth > e.clientWidth + 1 : luber(e)); z -= .05) g.style.setProperty('--z', z) });
  if (!k || k.matches('.tiru')) return;
  const penuh = () => {
    if (m.scrollHeight > m.clientHeight + 1 || k.scrollHeight > k.clientHeight + 1) return true;
    const r = k.getBoundingClientRect(), t = parseFloat(getComputedStyle(k).paddingLeft) - 1;
    return $$('*', k).some(e => {
      if (e.closest('svg') && e.tagName !== 'svg' || e.tagName === 'EM') return false;
      const q = e.getBoundingClientRect(); if (!q.width) return false;
      if (e.matches('.benda') && parseFloat(getComputedStyle(e).maxWidth) > e.parentNode.clientWidth - (e.parentNode === k ? 2 * t : 0) + 1) return true;
      return q.left < r.left + t || q.right > r.right - t || q.top < r.top + 6 || q.bottom > r.bottom - 6 || (e.matches('button,.kel,.kos,u,.lawan div') && !e.matches('.b') && (e.querySelector('.arab') ? e.scrollWidth > e.clientWidth + 1 : luber(e)));
    });
  };
  if (G && k.querySelector('.tabel')) { k.style.setProperty('--z', 1); return }
  k.classList.add('ukur'); let z = k.querySelector('.kalimat,.petunjuk,.cerita button') || k.matches('.cerita') ? 1.4 : 1.8;
  for (k.style.setProperty('--z', z); z > .45 && penuh();) { z -= .05; k.style.setProperty('--z', z.toFixed(2)) }
  if (G) for (z = Math.max(z * 1.4, 1.5); z > .6 && (k.style.setProperty('--z', z.toFixed(2)), $$('button', k).some(e => e.scrollWidth > e.clientWidth + 1)); z -= .05);
  k.classList.remove('ukur');
}
addEventListener('resize', () => requestAnimationFrame(pas));
const kata = t => `<div class="kata" role="status"><i class="wj"><img src="${WAJAH}" alt=""><img class="kedip" src="${TIDUR}" alt=""></i><span id="kata">${t}</span></div>`;
const bilang = t => { const k = $('#kata'); if (k) k.textContent = t };
/* Tombol Kembali di HP. Dari halaman pertama sebuah pelajaran, anak kembali ke menu belajar Naqsya. */
self.naqsyaMundur = () => balik ? balik() : tutup();
const tutup = () => { if (HP) HP.tutup() };

/* Setelah 15 menit belajar, Ahmad menawarkan istirahat. Hanya tawaran: boleh lanjut, tanpa PIN. */
let belajar = 0;
setInterval(() => { if (document.visibilityState === 'visible') belajar += 5 }, 5000);
const jeda = f => { if (belajar >= 900) { istirahat(f); return true } return false };

/* Daftar pilihan. tata: 'baris' untuk sedikit pilihan, 'tiga' untuk petak. */
const petak = (d, i, mulai = 0) => `<button data-m="${i + mulai}"><span class="lgk" style="background:${d[1]}">${d[2]}</span><b>${d[0].replace('Al-Qur’an', '<nobr>Al-Qur’an</nobr>')}</b></button>`;
function sub(judul, ket, bagian, kembali) {
  if (jeda(() => sub(judul, ket, bagian, kembali))) return; baru();
  if (!Array.isArray(bagian[0][1]) || typeof bagian[0][0] !== 'string' || !Array.isArray(bagian[0][1][0])) bagian = [['', bagian]];
  let n = 0; const f = bagian.flatMap(b => b[1]);
  layar(judul, ket, bagian.map(b => `${b[0] ? `<h2 class="klp">${b[0]}</h2>` : ''}<div class="menu ${b[2] || (b[1].length < 5 ? 'baris' : 'tiga')}">${b[1].map(d => petak(d, n++)).join('')}</div>`).join(''), null, kembali);
  $$('[data-m]').forEach(b => b.onclick = f[b.dataset.m][3]);
}

/* Halaman bergambar yang dibalik satu per satu. */
function lembar(id, judul, data, gambar, kembali, main, ahmad) {
  if (jeda(() => lembar(id, judul, data, gambar, kembali, main, ahmad))) return; baru();
  const i = POS[id] = Math.max(0, Math.min(data.length - 1, POS[id] || 0)), d = data[i], k = d.kata || ahmad; simpan();
  layar(judul, `${i + 1} dari ${data.length}`, `<div class="kartu isi">${gambar(d, i)}</div>${k ? kata(k) : ''}`,
    `<button class="kecil" data-a ${i ? '' : 'disabled'} aria-label="Sebelumnya">${PK}</button>${main ? `<button class="t" data-t>${main[0]}</button>` : `<div class="sela">${data.length < 13 ? `<div class="titik">${data.map((_, x) => `<i class="${x === i ? 'kini' : ''}"></i>`).join('')}</div>` : ''}</div>`}<button class="kecil" data-z ${i < data.length - 1 ? '' : 'disabled'} aria-label="Berikutnya">${PN}</button>`, kembali);
  const pg = x => { bunyi('kertas'); POS[id] = i + x; lembar(id, judul, data, gambar, kembali, main, ahmad) };
  $('[data-a]').onclick = () => pg(-1); $('[data-z]').onclick = () => pg(1); if (main) $('[data-t]').onclick = () => main[1](d, i);
  const p = $('.gbr'); if (p) p.onclick = () => { p.classList.remove('masuk', 'hit'); void p.offsetWidth; p.classList.add('hit'); getar(12) };
}

/* Satu putaran lima soal. Tiga jawaban lancar menaikkan tingkat, dua kali kesulitan menurunkannya. */
const TERAKHIR = {};
function ronde(id, judul, ket, buat, kembali) {
  let no = 0, lancar = 0, susah = 0; const maks = ket.length; TK[id] = Math.min(maks, TK[id] || 1);
  const soal = () => {
    const g = baru(), t = TK[id]; let salah = 0, kunci = null;
    const api = {
      g, t,
      pasang(isi, kaki = '') { layar(judul, ket[t - 1], isi, kaki, kembali, `<div class="titik" aria-label="Soal ${no + 1} dari 5">${[0, 1, 2, 3, 4].map(i => `<i class="${i < no ? 'ok' : i === no ? 'kini' : ''}"></i>`).join('')}</div>`) },
      keliru(e, s, ringan) { if (!ringan) salah++; getar(8); belumSuara(); if (e) { e.classList.remove('geleng'); void e.offsetWidth; e.classList.add('geleng') } bilang(s) },
      beres(s) {
        api.beres = () => { }; giliran++; benarSuara();
        const S = CATAT.sulit[id] = CATAT.sulit[id] || {};
        if (kunci) { if (salah) S[kunci] = hariIni(); else delete S[kunci]; const k = Object.keys(S); if (k.length > 12) delete S[k[0]] }
        if (!salah) { lancar++; susah = 0; if (lancar >= 3 && TK[id] < maks) { TK[id]++; lancar = 0 } } else { lancar = 0; if (++susah >= 2 && TK[id] > 1) { TK[id]--; susah = 0 } }
        simpan(); bilang(s); $('footer').innerHTML = `<button class="t">${no < 4 ? 'Soal berikutnya' : 'Selesai'}</button>`;
        $('footer .t').onclick = () => { no++; no < 5 ? soal() : tamat(() => ronde(id, judul, ket, buat, kembali), kembali, 'Lima soal sudah selesai.') };
      },
      /* Soal yang sulit di hari sebelumnya didahulukan sesekali; selain itu acak dan tidak sama dengan yang baru saja. */
      ambil(a, nm = x => JSON.stringify(x)) {
        const S = CATAT.sulit[id] || {}, lama = a.filter(x => S[t + nm(x)] && S[t + nm(x)] < hariIni() && nm(x) !== TERAKHIR[id]); let x;
        if (lama.length && Math.random() < .5) x = lama[acak(lama.length)]; else do x = a[acak(a.length)]; while (a.length > 1 && nm(x) === TERAKHIR[id]);
        TERAKHIR[id] = nm(x); kunci = t + nm(x); return x;
      },
      jawab(sel, benar, s, salahnya = 'Hampir! Coba lihat lagi.', bantu) {
        $$(sel).forEach(e => e.onclick = () => {
          if (e.dataset.x == benar) { e.classList.add('benar'); $$(sel).forEach(o => o.disabled = true); api.beres(s) }
          else { api.keliru(e, salahnya); e.classList.add('pudar'); e.disabled = true; bantu && bantu() }
        });
      },
    };
    buat(api);
  };
  soal();
}
const pilihan = (isi, k = '', l = x => x) => `<div class="pilih ${k}">${isi.map(x => `<button data-x="${x}">${l(x)}</button>`).join('')}</div>`;
const pilihGbr = (isi, l) => `<div class="pilih gmb">${isi.map(x => `<button data-x="${x}" aria-label="${x}">${G$(x)}${l ? `<b>${l(x)}</b>` : ''}</button>`).join('')}</div>`;

const ahmad = () => `<div class="tubuh"><div><img src="${BADAN}" alt="Ahmad melambaikan tangan"><img src="${LAMBAI}" alt=""></div></div>`;
function tamat(lagi, kembali, s) {
  if (jeda(() => tamat(lagi, kembali, s))) return; baru(); balik = kembali || menu;
  app.innerHTML = `<div class="akhir"><h2>Alhamdulillah!</h2><p>${s}</p>${ahmad()}<div class="tbl"><button class="t p">Pelajaran lain</button><button class="t">Main lagi</button></div></div>`;
  const [a, b] = $$('.t'); a.onclick = kembali || menu; b.onclick = lagi;
}
function istirahat(lanjut) {
  baru(); const ya = () => { belajar = 0; lanjut() }; balik = ya;
  app.innerHTML = `<div class="akhir"><h2 class="tny2">Istirahat sebentar?</h2><p>Kita sudah belajar 15 menit. Mata dan badan boleh istirahat dulu, ya.</p>${ahmad()}<div class="tbl"><button class="t p">Lanjut belajar</button><button class="t">Istirahat dulu</button></div></div>`;
  const [a, b] = $$('.t'); a.onclick = ya; b.onclick = () => { belajar = 0; menu() };
}

/* Benda yang dihitung: tiap ketukan memberi nomor. Lima sebaris, supaya jumlahnya mudah dilihat. */
const benda = (j, n, u, o = '') => Array.from({ length: n }, (_, i) => `<button class="b masuk ${o}" aria-label="${j}" style="--b:${u}px;animation-delay:${i * 45}ms">${G$(j)}<em></em></button>`).join('');
const ruang = () => { const pendek = innerHeight < 520; return [(pendek ? innerWidth * .52 : Math.min(innerWidth, 560)) - 76, (pendek ? innerHeight - 190 : innerHeight * .34)] };
const lajur = n => n === 4 ? 2 : n <= 6 ? 3 : 5;
const ukur = (n, tinggi = 1) => { const [w, h] = ruang(), l = Math.min(n, lajur(n)), b = Math.ceil(n / lajur(n)); return Math.floor(Math.max(26, Math.min(n === 1 ? 170 : 96, w / l - 10, h * tinggi / b - 8))) };
const lebar = (n, u) => Math.min(n, lajur(n)) * (u + 6) - 5;
const kumpul = (j, n, tinggi) => { const u = ukur(n, tinggi); return `<div class="benda" style="--l:${lebar(n, u)}px">${benda(j, n, u)}</div>` };
function bisaHitung(e, f) { let n = 0; $$('.b', e).forEach(b => b.onclick = () => { if (b.classList.contains('hit')) return; b.classList.remove('masuk'); b.classList.add('hit'); $('em', b).textContent = ++n; getar(12); nada(n - 1); f && f(n) }) }
let hitungKe = 0;
async function hitungkan(e, g) {
  const saya = ++hitungKe, terus = () => masih(g) && saya === hitungKe, s = $$('.b:not(.pergi)', e);
  s.forEach(b => { b.classList.remove('hit', 'masuk'); $('em', b).textContent = '' });
  for (let i = 0; i < s.length; i++) { await tunggu(420); if (!terus()) return; $('em', s[i]).textContent = i + 1; s[i].classList.add('hit'); nada(i); bilang(nama(i + 1) + (i === s.length - 1 ? '!' : ' ...')) }
}

/*
 * Meniru dengan jari. Warnanya berhenti tepat di titik goresan yang paling dekat dengan jari, tidak mendahului.
 * Semua titik sentuh di antara dua gambar layar ikut dihitung, sehingga jari yang cepat pun tidak tertinggal.
 */
const JARI = 30, JARI_LAYAR = 30;                 // sejauh ini jari boleh meleset dari garis: dalam satuan bidang gambar, dan paling sedikit sekian piksel di layar
function goresan(judul, garis, bagus, lagi, usai, kembali, bantu) {
  baru(); let kini = 0;
  layar(judul, 'Mulai dari bulatan hijau', `<div class="kartu isi tiru"><svg role="img" aria-label="${judul}">${bantu ? '<path d="M-200 30H400M-200 210H400" stroke="#C9DBE6" stroke-width="2"/><path d="M-200 100H400" stroke="#C9DBE6" stroke-width="2" stroke-dasharray="6 7"/>' : ''}<g id="glf">${garis.map((s, i) => `<g transform="translate(${s.x} 0)"><path d="${s.p}" class="jln" stroke="#E3EDF3"/><path data-w="${i}" d="${s.p}" class="jln" stroke="#FFC93C"/><path d="${s.p}" class="ttk"/></g>`).join('')}</g><g id="ujung"><circle r="25" fill="#23704F" opacity=".18"/><circle r="16" fill="#23704F"/><path id="arah" d="M-4-6.500L4.500 0L-4 6.500" fill="none" stroke="#fff" stroke-width="4.500" stroke-linecap="round" stroke-linejoin="round"/></g></svg></div>${kata('Ikuti titik-titiknya, ya.')}`,
    `<button class="t p" data-u>Ulangi</button><button class="t" data-s>${usai[0]}</button>`, kembali);
  const S = $('.tiru svg'), b = $('#glf').getBBox(), t = 24;
  S.setAttribute('viewBox', [b.x - t, b.y - t, b.width + 2 * t, b.height + 2 * t].map(x => x.toFixed(1)).join(' '));
  const W = garis.map((s, i) => {
    const e = $(`[data-w="${i}"]`), L = e.getTotalLength(), n = Math.max(1, Math.round(L / 2)), P = [];
    for (let k = 0; k <= n; k++) { const q = e.getPointAtLength(L * k / n); P.push([q.x + s.x, q.y]) }
    e.style.strokeDasharray = `0 ${L * 2}`; e.style.visibility = 'hidden'; return { e, L, P, n, t: 0 };
  }), U = $('#ujung'), A = $('#arah');
  const letak = () => { const s = W[kini]; if (!s) { U.style.display = 'none'; return } const a = s.P[s.t], c = s.P[Math.max(0, Math.min(s.t, s.n - 3))], d = s.P[Math.min(s.n, Math.min(s.t, s.n - 3) + 3)] || a; U.setAttribute('transform', `translate(${a[0]} ${a[1]})`); A.setAttribute('transform', `rotate(${Math.atan2(d[1] - c[1], d[0] - c[0]) * 180 / Math.PI || 0})`) };
  const isiWarna = s => { s.e.style.visibility = 'visible'; s.e.style.strokeDasharray = `${Math.max(.1, s.L * s.t / s.n)} ${s.L * 2}` };
  letak(); let tekan = false, akhir = null, M = null, batas = JARI;
  const titik = (x, y) => {
    const s = W[kini]; if (!s) return; let dekat = Infinity, di = s.t;
    for (let k = s.t; k <= Math.min(s.n, s.t + 24); k++) { const d = Math.hypot(s.P[k][0] - x, s.P[k][1] - y); if (d < dekat) { dekat = d; di = k } }
    if (dekat > batas) return;
    if (s.n - di <= 5) di = s.n;                  // sepuluh satuan terakhir dianggap sampai
    if (di <= s.t && s.n > 5) return;
    s.t = di; isiWarna(s);
    if (di === s.n) { getar(18); bunyi('gores'); kini++; if (kini === W.length) { W.forEach(q => q.e.style.stroke = '#80C08F'); bilang(bagus) } else bilang('Lanjut ke goresan berikutnya.') }
  };
  const gerak = v => {
    if (!tekan) return; const semua = v.getCoalescedEvents ? v.getCoalescedEvents() : []; if (!semua.length) semua.push(v);
    for (const p of semua) {
      const q = new DOMPoint(p.clientX, p.clientY).matrixTransform(M), a = akhir || q, n = Math.max(1, Math.ceil(Math.hypot(q.x - a.x, q.y - a.y) / 4));
      for (let k = 1; k <= n; k++) titik(a.x + (q.x - a.x) * k / n, a.y + (q.y - a.y) * k / n); akhir = q;
    }
    letak();
  };
  S.onpointerdown = v => { v.preventDefault(); try { S.setPointerCapture(v.pointerId) } catch (e) { } M = S.getScreenCTM().inverse(); batas = Math.min(48, Math.max(JARI, JARI_LAYAR * M.a)); tekan = true; akhir = null; gerak(v) };
  S.onpointermove = gerak; S.onpointerup = S.onpointercancel = () => { tekan = false };
  $('[data-u]').onclick = lagi; $('[data-s]').onclick = usai[1];
}

/* Empat pasang yang dihubungkan garis. D: [kunci, tampilan kiri, tampilan kanan] */
function pasangan(judul, ket, D, mula, ucap, lagi, kembali, kelas = '') {
  baru(); const e = kocok(D); let pil = null, ada = 0;
  layar(judul, ket, `<div class="kartu isi"><div class="pas ${kelas}"><svg></svg>${D.map((x, i) => `<button data-k="${x[0]}">${x[1]}</button><button data-r="${e[i][0]}">${e[i][2]}</button>`).join('')}</div></div>${kata(mula)}`, '', kembali);
  $$('.pas button').forEach(b => b.onclick = () => {
    if (b.classList.contains('jodoh')) return; const sisi = b.dataset.k ? 'k' : 'r';
    if (!pil || pil.dataset[sisi]) { pil && pil.classList.remove('aktif'); pil = b; b.classList.add('aktif'); getar(8); return }
    const x = pil.dataset.k || pil.dataset.r, y = b.dataset.k || b.dataset.r;
    if (x === y) {
      const L = sisi === 'r' ? pil : b, R = sisi === 'r' ? b : pil;[L, R].forEach(z => { z.classList.remove('aktif'); z.classList.add('jodoh') });
      const x1 = L.offsetLeft + L.offsetWidth, y1 = L.offsetTop + L.offsetHeight / 2, x2 = R.offsetLeft, y2 = R.offsetTop + R.offsetHeight / 2, m = (x2 - x1) / 2;
      $('.pas svg').innerHTML += `<path d="M${x1} ${y1}C${x1 + m} ${y1} ${x2 - m} ${y2} ${x2} ${y2}" stroke="#23704F" stroke-width="6" fill="none" stroke-linecap="round"/>`;
      benarSuara(); bilang(ucap(D.find(q => String(q[0]) === x))); pil = null;
      if (++ada === D.length) { $('footer').innerHTML = '<button class="t">Selesai</button>'; $('footer .t').onclick = () => tamat(lagi, kembali, 'Semua pasangan sudah ketemu.') }
    } else { b.classList.remove('geleng'); void b.offsetWidth; b.classList.add('geleng'); belumSuara(); bilang('Belum sama. Coba yang lain.') }
  });
}
