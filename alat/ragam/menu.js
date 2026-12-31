/* Menu utama: tiga kelompok, dan qaul ulama pembukanya untuk Ayah dan Ibu. */
const ULAMA = [
  ['Angka dan berhitung', 'وَمَنْ نَظَرَ فِي الْحِسَابِ جَزُلَ رَأْيُهُ', 'Siapa mendalami ilmu hitung, kuatlah pendapatnya.', 'Imam asy-Syafi’i, dalam al-Baihaqi, Manaqib asy-Syafi’i 1/282'],
  ['Huruf dan membaca', 'وَمَنْ نَظَرَ فِي اللُّغَةِ رَقَّ طَبْعُهُ', 'Siapa mendalami bahasa, haluslah tabiatnya.', 'Imam asy-Syafi’i, dalam al-Baihaqi, Manaqib asy-Syafi’i 1/282'],
  ['Mengenal sekitar', 'وَيَنْبَغِي أَنْ يُؤْذَنَ لَهُ بَعْدَ الِانْصِرَافِ مِنَ الْكُتَّابِ أَنْ يَلْعَبَ لَعِبًا جَمِيلًا يَسْتَرِيحُ إِلَيْهِ مِنْ تَعَبِ الْمَكْتَبِ', 'Sepulang belajar, anak hendaknya diizinkan bermain dengan permainan yang baik, tempat ia beristirahat dari lelahnya belajar.', 'Imam al-Ghazali, Ihya’ Ulumiddin 3/73'],
];
function menu() {
  if (jeda(menu)) return; baru(); balik = null;
  const K = [
    ['Angka dan berhitung', [['Mengenal angka', '#FFC93C', '123', angka], ['Menghitung', '#A9DDB5', G$('kurma'), hitung], ['Bandingkan', '#F6B8A6', '<small>5 > 3</small>', banding], ['Tambah', '#9FD8D8', '<svg viewBox="0 0 64 64"><path d="M32 12v40M12 32h40" stroke="#14304A" stroke-width="10" stroke-linecap="round"/></svg>', tambah], ['Kurang', '#F9CDA0', '<svg viewBox="0 0 64 64"><path d="M12 32h40" stroke="#14304A" stroke-width="10" stroke-linecap="round"/></svg>', kurang], ['Angka Arab', '#F3BBD0', '<span class="arab">٣</span>', arab]]],
    ['Huruf dan membaca', [['Huruf A–Z', '#FFC93C', 'Aa', huruf], ['Mengeja', '#A9DDB5', '<small>bu-ku</small>', eja], ['Membaca', '#F6B8A6', G$('open-book'), membaca]]],
    ['Mengenal sekitar', [['Warna dan bentuk', '#D9CBF1', '<svg viewBox="4 4 56 56"><circle cx="19" cy="20" r="13" fill="#E9594B"/><path d="M45 8l14 25H31z" fill="#FFC93C"/><rect x="20" y="36" width="22" height="22" rx="4" fill="#4D9DE0"/></svg>', warna], ['Di sekitar kita', '#9FD8D8', G$('gajah'), sekitar], ['Waktu', '#F9CDA0', jamSvg(3, 0), waktu]]],
  ], f = K.flatMap(k => k[1]); let n = 0;
  app.innerHTML = `<header class="hd"><button class="bulat" data-t aria-label="Kembali">${PK}</button><button class="pil" data-k>Keluar</button><button class="bulat ger" data-g aria-label="Menu orang tua"><svg viewBox="0 0 26 26" stroke="#14304A" fill="none">${Array.from({ length: 8 }, (_, i) => { const a = i * Math.PI / 4, x = Math.cos(a), y = Math.sin(a); return `<path d="M${13 + x * 7.8} ${13 + y * 7.8}L${13 + x * 12} ${13 + y * 12}" stroke-width="4.4" stroke-linecap="round"/>` }).join('')}<circle cx="13" cy="13" r="6.8" stroke-width="4.4"/></svg></button></header>
  <main class="utama"><div class="sapa"><img src="${WAJAH}" alt=""><div><h1>Belajar bersama Ahmad</h1><p>Sekarang mau belajar apa?</p></div></div>${K.map(k => `<h2 class="klp">${k[0]}</h2><div class="menu tiga">${k[1].map(m => petak(m, n++)).join('')}</div>`).join('')}<button class="dmp" data-u>Untuk Ayah dan Ibu</button></main>`;
  $$('[data-m]').forEach(b => b.onclick = f[b.dataset.m][3]); $('[data-t]').onclick = tutup; $('[data-k]').onclick = () => HP && HP.keluar(); $('[data-g]').onclick = () => HP && HP.atur(); $('[data-u]').onclick = pendamping;
}
function pendamping() {
  baru(); layar('Untuk Ayah dan Ibu', 'Dari kitab para ulama', `${ULAMA.map(u => `<div class="kartu ulm"><h2>${u[0]}</h2><p class="arab" lang="ar" dir="rtl">${u[1]}</p><p>“${u[2]}”</p><small>${u[3]}</small></div>`).join('')}<div class="kartu ulm"><h2>Cara mendampingi</h2><p>Sebutkan dulu, lalu biarkan anak meniru. Pelajaran di sini tidak menambah dan tidak mengurangi waktu bermain.</p></div>`, null, menu);
}
/* Dari aplikasi: di tablet halaman dianggap lebih sempit, sehingga semuanya tampil lebih besar. 0 berarti lebar HP apa adanya. */
self.naqsyaLebar = w => { const m = $('meta[name=viewport]'), isi = w ? `width=${w}` : 'width=device-width,initial-scale=1'; if (m.content !== isi) m.content = isi };
self.UJI={lewat15:()=>{belajar=900},layar:{menu,pendamping,angka,kenal,tabel,tiru,hitung,tambah,kurang,banding,arab,pasangArab,huruf,kenalHuruf,tiruHuruf,mainHuruf,pasangHuruf,eja,bacaEja,bacaPanjang,susun,membaca,bacaKalimat,cerita,warna,mainWarna,sekitar,tebak,ingat,seret,waktu,hari,mainHari,bulan,jam,tamat,istirahat},CATAT,TK,POS,GH,TEBAK,EJA,PANJANG,KALIMAT,HURUF};
menu();
