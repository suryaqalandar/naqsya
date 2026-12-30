package com.suryaqalandar.naqsya

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
    BackHandler(t.id != null) { pindah(if (t.butir != null) Tempat(t.id) else Tempat()) }
    val p = Materi.pelajaran.firstOrNull { it.id == t.id }
    val naik = { pindah(Tempat()) }
    when {
        p == null -> Kerangka(t, "Ayo belajar bersama Ahmad!", if (minta != null) "Didampingi Ayah atau Ibu, ya." else "Pilih pelajaran yang kamu suka.", if (bisaKembali) kembali else null, orangTua, keluar, null, sambut = true) {
            KartuLanjutkan(pindah)
            Materi.pelajaran.forEachIndexed { i, x ->
                val akhir = Naqsya.terakhir[x.id] ?: -1
                val ket = if (x.id == Materi.JILID) "Jilid ${Naqsya.jilid}, halaman ${Naqsya.halaman}" else x.isi.getOrNull(akhir)?.let { "Terakhir: ${it.judul}" } ?: x.ket
                Kartu(x.judul, ket, { Lambang(WARNA[i], 56) { HurufTengah("جسيتدذصعحا"[i].toString(), 27, Modifier.fillMaxSize()) } }) { pindah(Tempat(x.id)) }
            }
            UntukPendamping(Materi.pelajaran[0].ulama)
        }
        p.id == Materi.JILID -> Kerangka(t to Naqsya.bacaan, p.judul, if (minta != null) "Didampingi Ayah atau Ibu, ya." else "Pilih halaman sesukamu.", naik, orangTua, keluar,
            if (minta != null) ({ Tombol("Sudah mengaji", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = minta) }) else null) {
            PilihBacaan(Naqsya.bacaan, W.Putih, Naqsya::pindahBacaan)
            KartuHalaman(Naqsya.bacaan)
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
            Kerangka(t, b.judul, b.sub, daftar, orangTua, keluar,
                {
                    // Tempatnya tetap, sepanjang apa pun bacaannya.
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        TombolPanah("Sebelumnya", false, n > 0) { ke(n - 1) }
                        if (minta != null) Tombol("Sudah belajar", Modifier.weight(1f), W.Matahari, W.Tua, tekan = minta)
                        else Tulis("${n + 1} dari ${p.isi.size}", 17, Modifier.weight(1f), tebal = 600, rata = TextAlign.Center, baris = 1.0)
                        TombolPanah("Berikutnya", true, n < p.isi.lastIndex) { ke(n + 1) }
                    }
                }) {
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
    Modifier.size(58.dp).clip(RoundedCornerShape(20.dp)).background(W.Putih.copy(alpha = if (bisa) 1f else .45f))
        .clickable(bisa, role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
) { Panah(kanan, if (bisa) W.Tua else W.Pudar) }

private val WARNA = listOf(W.Matahari, Color(0xFFA9DDB5), Color(0xFF9FD8D8), Color(0xFFF9CDA0), Color(0xFFF6B8A6), Color(0xFFF3BBD0), Color(0xFFB9CDF5), Color(0xFFCBD98F), Color(0xFFE3CFA4), Color(0xFFD9C4EE))

/** Judul di atas, isi yang bisa digulir, dan [bawah] yang tetap terlihat. Gulungan kembali ke atas tiap [kunci] berganti. */
@Composable
private fun Kerangka(
    kunci: Any, judul: String, ket: String, naik: (() -> Unit)?, orangTua: () -> Unit, keluar: () -> Unit, bawah: (@Composable () -> Unit)?, sambut: Boolean = false, isi: @Composable ColumnScope.() -> Unit,
) = Column(Modifier.fillMaxSize().background(W.Langit).systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    IkonBilah(W.Langit)
    val gulung = key(kunci) { rememberScrollState() }
    // Baris ini tidak ikut tergulir, sehingga orang tua selalu bisa keluar.
    Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp, 14.dp, 20.dp, 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (naik != null) Box(Modifier.size(48.dp).clip(CircleShape).background(W.Putih).clickable(role = Role.Button, onClick = naik).semantics { contentDescription = "Kembali" }, Alignment.Center) { Panah(false) }
        Spacer(Modifier.weight(1f))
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
        Row(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            if (sambut) Ahmad(68.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Tulis(judul, 23, tebal = 600, baris = 1.12); Tulis(ket, 15, baris = 1.25) }
        }
        isi()
    }
    if (bawah != null) Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp, 6.dp, 20.dp, 14.dp)) { bawah() }
}

@Composable
private fun Lambang(latar: Color, ukuran: Int, isi: @Composable () -> Unit) = Box(Modifier.size(ukuran.dp).clip(CircleShape).background(latar), Alignment.Center) { isi() }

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
    Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Tulis(judul, 20, tebal = 600, baris = 1.2, maks = 2); Tulis(ket, 15, warna = W.Redup, baris = 1.25, maks = 1) }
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

private const val LAYAR_TEBAL = '\u0653'
private const val LAYAR_TIPIS = '\u06E4'
private const val NUN_KECIL = '\u08D9'

/** Arti tanda layar dan nun kecil, hanya untuk tanda yang memang ada di halaman ini. */
@Composable
private fun KeteranganLayar(teks: List<String>, petunjuk: String = "") {
    val ada = remember(teks) {
        listOf(LAYAR_TIPIS to "Layar tipis: tarik empat atau lima ketukan.", LAYAR_TEBAL to "Layar tebal: tarik enam ketukan.",
            NUN_KECIL to "Nun kecil: kalau disambung, dibaca ni.").filter { (t, _) -> teks.any { t in it } }
    }.filterNot { (_, k) -> k.substringBefore(':').lowercase() in petunjuk.lowercase().replace("berlayar", "layar") }
    if (ada.isNotEmpty()) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFF1C9)).padding(14.dp, 4.dp, 14.dp, if (ada.last().first == NUN_KECIL) 12.dp else 4.dp)) {
            ada.forEach { (t, k) ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tulis("ا$t", 28, Modifier.width(34.dp), huruf = Naskh, rata = TextAlign.Center, baris = 1.7); Tulis(k, 15, Modifier.weight(1f), baris = 1.35)
                }
            }
        }
    }
}

/** Surat, doa, atau bacaan shalat. Rukun dan Asmaul Husna yang bernomor ditulis ringkas satu baris. */
@Composable
fun KartuButir(b: Butir) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(14.dp),
) {
    UbahUkuran { Tulis("Ukuran tulisan", 15, warna = W.Redup, baris = 1.0) }
    if (b.isi.isNotEmpty()) Tulis(b.isi, 16, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W.BiruMuda).padding(14.dp, 12.dp), baris = 1.4)
    KeteranganLayar(b.baris.map { it.arab })
    b.baris.forEachIndexed { i, x ->
        // Ayat dibaca bersambung, jadi tanpa garis; doa dan rukun dipisah garis tipis.
        if (i > 0 && x.arti.isNotEmpty()) Garis()
        if (x.label.toIntOrNull() != null) BarisBernomor(x, ringkas = b.baris.none { ' ' in it.arab } && Naqsya.ukuran(PelajaranKini.current) <= UKURAN_AWAL)
        else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            if (x.label.isNotEmpty()) Tulis(x.label, 15, Modifier.clip(CircleShape).background(W.BiruMuda).padding(14.dp, 4.dp), tebal = 600)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                BoxWithConstraints(Modifier.fillMaxWidth()) { Tulis(x.arab, muat(listOf(x.arab), (28 * skala).toInt(), maxWidth), Modifier.fillMaxWidth(), huruf = Naskh, rata = TextAlign.Center, baris = 1.8) }
            }
            if (x.arti.isNotEmpty()) Tulis(x.arti, 16, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.4)
        }
    }
}

/** Rukun, sifat, atau nama. Yang pendek berdampingan; yang lebih dari satu kata ditulis di atas artinya supaya tidak terpotong-potong. */
@Composable
private fun BarisBernomor(x: Baris, ringkas: Boolean) = Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Angka(x.label)
    if (ringkas) {
        Tulis(x.arti, 16, Modifier.weight(1f), baris = 1.3)
        BoxWithConstraints(Modifier.weight(1f)) { Tulis(x.arab, muat(listOf(x.arab), (23.2f * skala).roundToInt(), maxWidth), Modifier.fillMaxWidth(), huruf = Naskh, rata = TextAlign.End, baris = 1.7) }
    } else Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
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
        UbahUkuran { Tulis(hal.judul, 18, tebal = 600, rata = TextAlign.Center, baris = 1.2) }
        if (hal.petunjuk.isNotEmpty()) Tulis(hal.petunjuk, 14, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.35)
    }
    KeteranganLayar(hal.latihan, hal.petunjuk)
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

/** Satu baris saja supaya hurufnya cepat terlihat; ketuk tulisannya untuk memilih jilid dan halaman. */
@Composable
fun PilihBacaan(kini: Halaman, redup: Color, pindah: (Int, Int) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    var buka by remember { mutableStateOf(false) }
    val jumlah = Materi.jilid[kini.jilid - 1].size
    @Composable fun Kotak(uraian: String, dipilih: Boolean, m: Modifier, tekan: () -> Unit, isi: @Composable () -> Unit) = Box(
        m.height(48.dp).clip(RoundedCornerShape(16.dp)).background(if (dipilih) W.Tua else redup)
            .clickable(role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
    ) { isi() }
    @Composable fun Deret(isi: List<Int>, kata: String, dipilih: Int, pilih: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        isi.forEach { x -> Kotak("$kata $x", x == dipilih, Modifier.weight(1f), { pilih(x) }) { Tulis("$x", 19, tebal = 600, baris = 1.0, warna = if (x == dipilih) W.Putih else W.Tua) } }
        repeat(6 - isi.size) { Spacer(Modifier.weight(1f)) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Kotak("Halaman sebelumnya", false, Modifier.width(48.dp), { if (kini.nomor > 1) pindah(kini.jilid, kini.nomor - 1) }) { Panah(false, if (kini.nomor > 1) W.Tua else W.Pudar) }
        Kotak("Pilih halaman", false, Modifier.weight(1f), { buka = !buka }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Tulis("Jilid ${kini.jilid}, halaman ${kini.nomor}", 17, tebal = 600, baris = 1.0); PanahBawah(buka)
            }
        }
        Kotak("Halaman berikutnya", false, Modifier.width(48.dp), { if (kini.nomor < jumlah) pindah(kini.jilid, kini.nomor + 1) }) { Panah(true, if (kini.nomor < jumlah) W.Tua else W.Pudar) }
    }
    if (buka) {
        Tulis("Jilid", 15, Modifier.padding(top = 4.dp), tebal = 600)
        Deret(Materi.jilid.indices.map { it + 1 }, "Jilid", kini.jilid) { if (it != kini.jilid) pindah(it, 1) }
        Tulis("Halaman", 15, Modifier.padding(top = 4.dp), tebal = 600)
        (1..jumlah).chunked(6).forEach { b -> Deret(b, "Buka halaman", kini.nomor) { pindah(kini.jilid, it); buka = false } }
    }
}
