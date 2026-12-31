package com.suryaqalandar.naqsya

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Tempat anak di menu belajar: menu, daftar isi satu pelajaran, atau satu butirnya. */
data class Tempat(val id: String? = null, val butir: Int? = null)

/** Menu belajar. [minta] null berarti belajar bebas yang tidak perlu persetujuan. */
@Composable
fun LayarBelajar(t: Tempat, pindah: (Tempat) -> Unit, minta: (() -> Unit)?, kembali: () -> Unit, orangTua: () -> Unit, keluar: () -> Unit = {}, bisaKembali: Boolean = minta == null) {
    BackHandler(t.id != null && !t.id.startsWith(RAGAM)) { pindah(if (t.butir != null) Tempat(t.id) else Tempat()) }
    val gulungMenu = rememberScrollState()  // sekembalinya dari satu pelajaran, menu tetap di tempat yang tadi
    val umum = t.id?.takeIf { it.startsWith(RAGAM) }
    val p = Materi.pelajaran.firstOrNull { it.id == t.id }
    val naik = { pindah(Tempat()) }
    when {
        umum != null -> LayarRagam(umum.removePrefix(RAGAM), naik)
        p == null -> Kerangka(t, "Ayo belajar bersama Ahmad!", if (minta != null) "Didampingi Ayah atau Ibu, ya." else "Pilih pelajaran yang kamu suka.", if (bisaKembali) kembali else null, orangTua, keluar, null, sambut = true, gulungan = gulungMenu) {
            KartuLanjutkan(pindah)
            KELOMPOK.forEach { (nama, isi) ->
                Tulis(nama, 17, Modifier.padding(top = 6.dp), tebal = 600, baris = 1.2)
                if (Materi.JILID in isi) Kartu(Materi.pelajaran[0].judul, "Jilid ${Naqsya.jilid}, halaman ${Naqsya.halaman}", { LambangPelajaran(0, 56) }) { pindah(Tempat(Materi.JILID)) }
                BoxWithConstraints { val dua = maxWidth < 420.dp; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    isi.filter { it != Materi.JILID }.forEach { id -> val i = Materi.pelajaran.indexOfFirst { it.id == id }; Petak(i, dua, Modifier.weight(1f)) { pindah(Tempat(id)) } }
                } }
            }
            if (minta != null) Tulis("Waktu bermain dibuka lewat pelajaran di atas. Yang di bawah ini boleh dipelajari kapan saja.", 15, Modifier.padding(top = 6.dp), W.Redup, baris = 1.35)
            KELOMPOK_UMUM.forEach { (nama, isi) ->
                Tulis(nama, 17, Modifier.padding(top = 6.dp), tebal = 600, baris = 1.2)
                BoxWithConstraints { val dua = maxWidth < 420.dp; Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    isi.chunked(3).forEach { b -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { b.forEach { u -> PetakMenu(u.judul, dua, Modifier.weight(1f), { Image(painterResource(u.lambang), null, Modifier.size(56.dp)) }) { pindah(Tempat(RAGAM + u.id)) } } } }
                } }
            }
            UntukPendamping(Materi.pelajaran[0].ulama)
            Kartu("Mendampingi belajar", "Nasihat ulama untuk Ayah dan Ibu", { Ahmad(56.dp) }) { pindah(Tempat(RAGAM + "pendamping")) }
        }
        p.id == Materi.JILID -> {
            var pilih by remember { mutableStateOf(false) }
            val h = Naqsya.bacaan; val jumlah = Materi.jilid[h.jilid - 1].size
            Kerangka(t to h, p.judul, "", naik, orangTua, keluar, {
                BarisBawah({ TombolPanah("Halaman sebelumnya", false, h.nomor > 1) { Naqsya.pindahBacaan(h.jilid, h.nomor - 1) } }, { TombolPanah("Halaman berikutnya", true, h.nomor < jumlah) { Naqsya.pindahBacaan(h.jilid, h.nomor + 1) } }, "Sudah mengaji", minta, "${h.nomor} dari $jumlah")
            }, kepala = { KepalaBacaan(p.id) { PilihBacaan(h, W.Putih, pilih) { pilih = !pilih } } }) {
                if (pilih) DaftarHalaman(h, Naqsya::pindahBacaan) { pilih = false }
                KartuHalaman(h)
            }
        }
        t.butir == null -> Kerangka(t, p.judul, p.ket, naik, orangTua, keluar, null) {
            p.isi.forEachIndexed { i, x ->
                Kartu(x.judul, x.sub, { Angka("${i + 1}", if (Naqsya.terakhir[p.id] == i) W.Matahari else W.BiruMuda) }) { Naqsya.ingatButir(p.id, i); pindah(Tempat(p.id, i)) }
            }
            UntukPendamping(p.ulama)
        }
        else -> {
            val n = t.butir.coerceIn(p.isi.indices); val b = p.isi[n]
            val daftar = { pindah(Tempat(p.id)) }
            fun ke(x: Int) { if (x in p.isi.indices) { Naqsya.ingatButir(p.id, x); pindah(Tempat(p.id, x)) } }
            Kerangka(t, b.judul, b.sub, daftar, orangTua, keluar, {
                BarisBawah({ TombolPanah("Sebelumnya", false, n > 0) { ke(n - 1) } }, { TombolPanah("Berikutnya", true, n < p.isi.lastIndex) { ke(n + 1) } }, "Sudah belajar", minta, "${n + 1} dari ${p.isi.size}")
            }, kepala = { KepalaBacaan(p.id) { Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Tulis(b.judul, 23, tebal = 600, baris = 1.12); Tulis(b.sub, 15, baris = 1.25) } } }) {
                CompositionLocalProvider(PelajaranKini provides p.id) { KartuButir(b) }
            }
        }
    }
}

/** Langsung ke bacaan terakhir, tanpa mencari di daftar. Belum tampil sebelum ada yang dibaca. */
@Composable
private fun KartuLanjutkan(pindah: (Tempat) -> Unit) {
    val p = Materi.pelajaran.firstOrNull { it.id == Naqsya.pelajaranAkhir } ?: return
    val n = Naqsya.terakhir[p.id] ?: -1
    val (tempat, ket) = if (p.id == Materi.JILID) Tempat(p.id) to "Jilid ${Naqsya.jilid}, halaman ${Naqsya.halaman}"
    else p.isi.getOrNull(n)?.let { Tempat(p.id, n) to "${p.judul}: ${it.judul}" } ?: return
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Tua).clickable(role = Role.Button) { pindah(tempat) }.padding(20.dp, 14.dp, 14.dp, 14.dp),
        Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Tulis("Lanjutkan", 20, warna = W.Putih, tebal = 600, baris = 1.2); Tulis(ket, 15, warna = W.Putih.copy(alpha = .85f), baris = 1.25, maks = 1) }
        Lambang(W.Matahari, 40) { Panah(true) }
    }
}

@Composable
private fun TombolPanah(uraian: String, kanan: Boolean, bisa: Boolean, tekan: () -> Unit) = Box(
    Modifier.size(if (Jendela.current.width < 340.dp) 50.dp else 58.dp, 58.dp).clip(RoundedCornerShape(20.dp)).background(W.Putih.copy(alpha = if (bisa) 1f else .45f))
        .clickable(bisa, role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
) { Panah(kanan, if (bisa) W.Tua else W.Pudar) }

private val WARNA = listOf(W.Matahari, Color(0xFFA9DDB5), Color(0xFF9FD8D8), Color(0xFFF9CDA0), Color(0xFFF6B8A6), Color(0xFFF3BBD0), Color(0xFFB9CDF5), Color(0xFFCBD98F), Color(0xFFE3CFA4), Color(0xFFD9C4EE))

/** Judul di atas, isi yang bisa digulir, dan [bawah] yang tetap terlihat. Gulungan kembali ke atas tiap [kunci] berganti. */
@Composable
private fun Kerangka(
    kunci: Any, judul: String, ket: String, naik: (() -> Unit)?, orangTua: () -> Unit, keluar: () -> Unit, bawah: (@Composable () -> Unit)?, sambut: Boolean = false, gulungan: ScrollState? = null, kepala: (@Composable () -> Unit)? = null, isi: @Composable ColumnScope.() -> Unit,
) = Column(Modifier.fillMaxSize().background(W.Langit).systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    IkonBilah(W.Langit)
    val gulung = gulungan ?: key(kunci) { rememberScrollState() }
    // Di HP yang dimiringkan judulnya naik ke baris tombol, supaya bacaannya tetap mendapat tempat.
    val naikkan = layarPendek && Jendela.current.width >= 520.dp
    @Composable fun Judul() {
        if (kepala != null) kepala() else Row(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            if (sambut) Ahmad(if (naikkan) 48.dp else 68.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Tulis(judul, 23, tebal = 600, baris = 1.12); Tulis(ket, 15, baris = 1.25) }
        }
    }
    // Baris ini tidak ikut tergulir, sehingga orang tua selalu bisa keluar.
    Row(Modifier.widthIn(max = if (naikkan) 760.dp else 560.dp).fillMaxWidth().padding(20.dp, if (naikkan) 8.dp else 14.dp, 20.dp, 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (naik != null) Box(Modifier.size(48.dp).clip(CircleShape).background(W.Putih).clickable(role = Role.Button, onClick = naik).semantics { contentDescription = "Kembali" }, Alignment.Center) { Panah(false) }
        Box(Modifier.weight(1f)) { if (naikkan) Judul() }
        TombolKeluar(tekan = keluar)
        TombolAtur(tekan = orangTua)
    }
    Column(
        Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().drawWithContent {
            drawContent()  // tepi memudar selama masih ada isi di baliknya
            if (gulung.canScrollForward) drawRect(Brush.verticalGradient(listOf(W.Langit.copy(alpha = 0f), W.Langit), size.height - 28.dp.toPx(), size.height))
            if (gulung.canScrollBackward) drawRect(Brush.verticalGradient(listOf(W.Langit, W.Langit.copy(alpha = 0f)), 0f, 20.dp.toPx()))
        }.verticalScroll(gulung).padding(20.dp, 4.dp, 20.dp, 14.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        if (!naikkan) Judul()
        isi()
    }
    if (bawah != null) Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp, 6.dp, 20.dp, if (naikkan) 8.dp else 14.dp)) { bawah() }
}

@Composable
private fun Lambang(latar: Color, ukuran: Int, isi: @Composable () -> Unit) = Box(Modifier.size(ukuran.dp).clip(CircleShape).background(latar), Alignment.Center) { isi() }

@Composable
private fun LambangPelajaran(i: Int, ukuran: Int) = Lambang(WARNA[i], ukuran) { HurufTengah("جسيتدذصعحا"[i].toString(), 27, Modifier.fillMaxSize()) }

/** Awalan [Tempat.id] untuk pelajaran umum, yang isinya ada di halaman bawaan ragam.html. */
const val RAGAM = "ragam:"
class PelajaranUmum(val id: String, val judul: String, val lambang: Int)
/** Tidak membuka dan tidak mengurangi waktu bermain. Nama [PelajaranUmum.id] sama dengan PELAJARAN di alat/ragam/menu.js. */
val KELOMPOK_UMUM = listOf(
    "Angka dan berhitung" to listOf(
        PelajaranUmum("angka", "Mengenal angka", R.drawable.ragam_angka), PelajaranUmum("hitung", "Menghitung", R.drawable.ragam_hitung), PelajaranUmum("banding", "Bandingkan", R.drawable.ragam_banding),
        PelajaranUmum("tambah", "Tambah", R.drawable.ragam_tambah), PelajaranUmum("kurang", "Kurang", R.drawable.ragam_kurang), PelajaranUmum("arab", "Angka Arab", R.drawable.ragam_arab)),
    "Huruf dan membaca" to listOf(PelajaranUmum("huruf", "Huruf A-Z", R.drawable.ragam_huruf), PelajaranUmum("eja", "Mengeja", R.drawable.ragam_eja), PelajaranUmum("membaca", "Membaca", R.drawable.ragam_membaca)),
    "Mengenal sekitar" to listOf(PelajaranUmum("warna", "Warna dan bentuk", R.drawable.ragam_warna), PelajaranUmum("sekitar", "Di sekitar kita", R.drawable.ragam_sekitar), PelajaranUmum("waktu", "Waktu", R.drawable.ragam_waktu)),
)

/** Susunan menu; tiap pelajaran muncul sekali. */
private val KELOMPOK = listOf("Mengaji" to listOf(Materi.JILID, "surat", "pilihan", "tajwid"), "Doa dan ibadah" to listOf("doa", "dzikir", "shalat"), "Aqidah dan akhlak" to listOf("aqidah", "hadits", "asma"))

@Composable
private fun Petak(i: Int, dua: Boolean, m: Modifier, tekan: () -> Unit) = PetakMenu(Materi.pelajaran[i].judul, dua, m, { LambangPelajaran(i, 56) }, tekan)

@Composable
private fun PetakMenu(judul: String, dua: Boolean, m: Modifier, lambang: @Composable () -> Unit, tekan: () -> Unit) = Column(
    m.clip(RoundedCornerShape(24.dp)).background(W.Putih).clickable(role = Role.Button, onClick = tekan).padding(6.dp, 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
) {
    lambang()
    // Di HP ruang judul selalu dua baris, sehingga petak yang berdampingan sama tinggi.
    Box(Modifier.heightIn(min = if (dua) with(LocalDensity.current) { 38.4.sp.toDp() } else 0.dp), Alignment.Center) { TulisKata(judul, 16) }
}

@Composable
private fun Angka(t: String, latar: Color = W.BiruMuda) = Lambang(latar, 40) { Tulis(t, 17, tebal = 600, baris = 1.0) }

@Composable
private fun Garis() = Box(Modifier.fillMaxWidth().height(1.dp).background(W.BiruMuda))

@Composable
private fun Kartu(judul: String, ket: String, depan: @Composable () -> Unit, tekan: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).clickable(role = Role.Button, onClick = tekan).padding(14.dp, 12.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    depan()
    Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { TulisKata(judul, 20, tengah = false); Tulis(ket, 15, warna = W.Redup, baris = 1.25) }
    Panah(true, W.Redup)
}

/** Perkataan ulama untuk orang tua yang mendampingi. */
@Composable
private fun UntukPendamping(u: Ulama) = Column(
    Modifier.padding(top = 4.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih.copy(alpha = .5f)).padding(16.dp, 14.dp), Arrangement.spacedBy(8.dp),
) {
    Tulis("Untuk Ayah dan Ibu", 15, tebal = 600)
    Tulis(u.arab, 21, Modifier.fillMaxWidth(), huruf = Naskh, rata = TextAlign.Center, baris = 1.8)
    Tulis(u.arti, 15, baris = 1.4)
    Tulis(u.sumber, 14, warna = W.Redup, baris = 1.35)
}

/** Pelajaran yang sedang dibuka, supaya ukuran tulisannya tidak terbawa ke pelajaran lain. */
val PelajaranKini = compositionLocalOf { Materi.JILID }

/** Tombol di bawah: tempatnya tetap dan sama di semua pelajaran, sepanjang apa pun bacaannya. */
@Composable
private fun BarisBawah(kiri: @Composable () -> Unit, kanan: @Composable () -> Unit, teks: String, minta: (() -> Unit)?, tempat: String) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    kiri()
    if (minta != null) Box(Modifier.weight(1f).heightIn(min = 58.dp).clip(RoundedCornerShape(20.dp)).background(W.Matahari).clickable(role = Role.Button, onClick = minta).padding(10.dp, if (Jendela.current.width < 300.dp) 4.dp else 12.dp), Alignment.Center) { TulisKata(teks, if (Jendela.current.width < 300.dp) 18 else 20, baris = if (Jendela.current.width < 300.dp) 1.15 else 1.3, sebaris = Jendela.current.width >= 300.dp) } else Tulis(tempat, 17, Modifier.weight(1f), tebal = 600, rata = TextAlign.Center, baris = 1.0)
    kanan()
}

/** Judul atau pemilih halaman, lalu satu tombol Aa. Pengatur ukuran baru terbuka bila diketuk, supaya bacaan cepat terlihat. */
@Composable
private fun KepalaBacaan(id: String, isi: @Composable RowScope.() -> Unit) = Column(Modifier.padding(bottom = 2.dp), Arrangement.spacedBy(12.dp)) {
    var ukuran by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        isi()
        Box(Modifier.size(48.dp).clip(CircleShape).background(if (ukuran) W.Tua else W.Putih).clickable(role = Role.Button) { ukuran = !ukuran }.semantics { contentDescription = "Ukuran tulisan" }, Alignment.Center) {
            Row(verticalAlignment = Alignment.Bottom) { val w = if (ukuran) W.Putih else W.Tua; Tulis("A", 21, warna = w, tebal = 600, huruf = Inter, baris = 1.0); Tulis("a", 16, warna = w, tebal = 600, huruf = Inter, baris = 1.0) }
        }
    }
    if (ukuran) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(8.dp)) { CompositionLocalProvider(PelajaranKini provides id) { UbahUkuran { Tulis("Ukuran tulisan", 16, tebal = 600, baris = 1.0) } } }
}

/** Mengecilkan dan membesarkan tulisan Arab. [tengah] mengisi ruang di antara kedua tombolnya. */
@Composable
private fun UbahUkuran(tengah: @Composable () -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    val id = PelajaranKini.current; val kini = Naqsya.ukuran(id)
    @Composable fun Huruf(tambah: Boolean, besar: Int, uraian: String, tuju: Int) {
        val bisa = tuju in UKURAN.indices
        Box(Modifier.size(48.dp).clip(CircleShape).background(W.BiruMuda.copy(alpha = if (bisa) 1f else .5f)).clickable(bisa, role = Role.Button) { Naqsya.ubahUkuran(id, tuju) }.semantics { contentDescription = uraian }, Alignment.Center) {
            val w = if (bisa) W.Tua else W.Pudar
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Tulis("A", besar, warna = w, tebal = 600, huruf = Inter, baris = 1.0); Tanda(tambah, (besar * .55f).dp, 2.dp, w)
            }
        }
    }
    Huruf(false, 15, "Perkecil tulisan", kini - 1)
    Box(Modifier.weight(1f), Alignment.Center) { tengah() }
    Huruf(true, 19, "Perbesar tulisan", kini + 1)
}

private val skala: Float @Composable get() = UKURAN[Naqsya.ukuran(PelajaranKini.current)]

/** Lebar tulisan Naskh satu baris yang terpanjang. Cukup beberapa yang hurufnya paling banyak yang diukur. */
private fun TextMeasurer.terlebar(kata: List<String>, ukuran: Int, d: Density): Dp = with(d) {
    kata.distinct().sortedByDescending { k -> k.count { it.isLetter() } }.take(24).maxOf { measure(it, TextStyle(fontFamily = Naskh, fontSize = ukuran.sp), softWrap = false, maxLines = 1).size.width }.toDp()
}

/** Di jendela yang sangat sempit pun tulisan tidak pernah lebih kecil dari ini. */
private const val TERKECIL = 12

/** Ukuran terbesar sampai [mau] yang tidak memotong satu kata pun di [lebar] ini. */
@Composable
private fun muat(teks: List<String>, mau: Int, lebar: Dp): Int {
    val ukur = rememberTextMeasurer(); val d = LocalDensity.current
    return remember(teks, mau, lebar, d) {
        // Sedikit saja kepanjangan: dikecilkan supaya tetap satu baris, tidak menyisakan satu kata di baris kedua.
        val utuh = if (teks.size == 1) ukur.terlebar(teks, mau, d) + 2.dp else 0.dp
        if (utuh > lebar && utuh <= lebar * 1.22f) return@remember (mau * (lebar / utuh)).toInt().coerceAtLeast(TERKECIL)
        val w = ukur.terlebar(teks.flatMap { it.split(' ', '\n') }.filter { it.isNotEmpty() }, mau, d)
        if (w <= lebar) mau else (mau * (lebar / w)).toInt().coerceAtLeast(TERKECIL)
    }
}

/** Surat, doa, atau bacaan shalat. Rukun dan Asmaul Husna yang bernomor ditulis ringkas satu baris. */
@Composable
fun KartuButir(b: Butir) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(14.dp),
) {
    if (b.isi.isNotEmpty()) Tulis(b.isi, 16, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W.BiruMuda).padding(14.dp, 12.dp), baris = 1.4)
    b.baris.forEachIndexed { i, x ->
        // Ayat dibaca bersambung, jadi tanpa garis; doa dan rukun dipisah garis tipis.
        if (i > 0 && x.arti.isNotEmpty()) Garis()
        if (x.label.toIntOrNull() != null) BarisBernomor(x)
        else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            if (x.label.isNotEmpty()) Tulis(x.label, 15, Modifier.clip(CircleShape).background(W.BiruMuda).padding(14.dp, 4.dp), tebal = 600)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                BoxWithConstraints(Modifier.fillMaxWidth()) { Tulis(x.arab, muat(listOf(x.arab), (28 * skala).toInt(), maxWidth), Modifier.fillMaxWidth(), huruf = Naskh, rata = TextAlign.Center, baris = 1.8) }
            }
            if (x.arti.isNotEmpty()) Tulis(x.arti, 16, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.4)
        }
    }
}

/** Rukun, sifat, atau nama: Arab di atas, artinya di bawah, sama di semua pelajaran. */
@Composable
private fun BarisBernomor(x: Baris) = Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Angka(x.label)
    Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            BoxWithConstraints(Modifier.fillMaxWidth()) { Tulis(x.arab, muat(listOf(x.arab), (25 * skala).toInt(), maxWidth), Modifier.fillMaxWidth(), huruf = Naskh, rata = TextAlign.Start, baris = 1.7) }
        }
        Tulis(x.arti, 16, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.End, baris = 1.35)
    }
}

/** Kartu satu halaman, dibaca dari kanan. Ukuran huruf mengikuti panjang kata supaya tidak terpotong. */
@Composable
fun KartuHalaman(hal: Halaman) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(12.dp),
) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Tulis(hal.judul, 18, Modifier.fillMaxWidth(), tebal = 600, rata = TextAlign.Center, baris = 1.2)
        if (hal.petunjuk.isNotEmpty()) Tulis(hal.petunjuk, 14, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.35)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (hal.baru.isNotEmpty()) BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W.BiruMuda).padding(vertical = 8.dp)) {
            val besar = muat(hal.baru.map { it.first }, ((if (hal.jilid == 1) 38 else 32) * skala).toInt(), maxWidth / hal.baru.size - 14.dp)
            Row(Modifier.fillMaxWidth()) {
                hal.baru.forEach { (arab, ket) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Tulis(arab, besar, huruf = Naskh, rata = TextAlign.Center, baris = 1.8)
                        if (ket.isNotEmpty()) Tulis(ket, if (hal.baru.size > 3) 12 else 14, Modifier.padding(horizontal = 2.dp), W.Redup, rata = TextAlign.Center, baris = 1.2)
                    }
                }
            }
        }
        DaftarKata(hal.latihan, hal.kolom, hal.petunjuk.startsWith("Kanan"))
    }
}

/** Deretan kata latihan. Bila tulisannya diperbesar sampai tidak cukup, kolomnya berkurang; kata tidak pernah terpotong. [berpasangan]: kanan dan kiri harus tetap berdampingan. */
@Composable
private fun DaftarKata(kata: List<String>, kolom: Int, berpasangan: Boolean) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val hurufTerpanjang = kata.maxOf { t -> t.count { it.isLetter() } }
    val dasar = when {
        kolom == 1 -> 32
        kolom == 2 -> 31
        hurufTerpanjang <= 2 -> 36
        hurufTerpanjang <= 5 -> 34
        else -> 30
    }
    val mau = (dasar * skala).toInt()
    val ukur = rememberTextMeasurer(); val d = LocalDensity.current; val lebar = maxWidth
    // Berpasangan: ruang dibagi menurut isi tiap kolom, supaya yang panjang pun masih bisa membesar.
    val (bobot, cukup) = remember(kata, kolom, mau, lebar, d, berpasangan) {
        if (berpasangan) {
            val w = (0 until kolom).map { k -> ukur.terlebar(kata.filterIndexed { n, _ -> n % kolom == k }, mau, d) + 10.dp }
            val jumlah = w.reduce { a, b -> a + b }
            w.map { it / jumlah } to if (jumlah > lebar) (mau * (lebar / jumlah)).toInt().coerceAtLeast(TERKECIL) else mau
        } else {
            val w = ukur.terlebar(kata, mau, d) + 20.dp
            List((kolom downTo 1).firstOrNull { w <= lebar / it } ?: 1) { 1f } to mau
        }
    }
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        kata.chunked(bobot.size).forEach { baris ->
            Row(Modifier.fillMaxWidth()) {
                bobot.forEachIndexed { n, b ->
                    if (n < baris.size) Tulis(baris[n], if (bobot.size > 1) cukup else muat(listOf(baris[n]), cukup, lebar), Modifier.weight(b), huruf = Naskh, rata = TextAlign.Center, baris = 1.75) else Spacer(Modifier.weight(b))
                }
            }
        }
    }
}

/** Ketuk untuk memilih jilid dan halaman. */
@Composable
fun RowScope.PilihBacaan(kini: Halaman, latar: Color, buka: Boolean, tekan: () -> Unit) = Row(
    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(16.dp)).background(latar).clickable(role = Role.Button) { tekan() }.semantics { contentDescription = "Pilih halaman" },
    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
) { Tulis("Jilid ${kini.jilid}, halaman ${kini.nomor}", 19, tebal = 600, baris = 1.0); PanahBawah(buka) }

@Composable
private fun DaftarHalaman(kini: Halaman, pindah: (Int, Int) -> Unit, tutup: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    @Composable fun Deret(isi: List<Int>, kata: String, dipilih: Int, pilih: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        isi.forEach { x ->
            Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(16.dp)).background(if (x == dipilih) W.Tua else W.Putih).clickable(role = Role.Button) { pilih(x) }.semantics { contentDescription = "$kata $x" }, Alignment.Center) {
                Tulis("$x", 19, tebal = 600, baris = 1.0, warna = if (x == dipilih) W.Putih else W.Tua)
            }
        }
        repeat(6 - isi.size) { Spacer(Modifier.weight(1f)) }
    }
    Tulis("Jilid", 15, tebal = 600)
    Deret(Materi.jilid.indices.map { it + 1 }, "Jilid", kini.jilid) { if (it != kini.jilid) pindah(it, 1) }
    Tulis("Halaman", 15, Modifier.padding(top = 4.dp), tebal = 600)
    (1..Materi.jilid[kini.jilid - 1].size).chunked(6).forEach { b -> Deret(b, "Buka halaman", kini.nomor) { pindah(kini.jilid, it); tutup() } }
}
