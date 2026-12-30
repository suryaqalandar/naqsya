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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Tempat anak di menu belajar: menu, daftar isi satu pelajaran, atau satu butirnya. */
data class Tempat(val id: String? = null, val butir: Int? = null)

/** Menu belajar. [minta] null berarti belajar bebas yang tidak perlu persetujuan. */
@Composable
fun LayarBelajar(t: Tempat, pindah: (Tempat) -> Unit, minta: (() -> Unit)?, kembali: () -> Unit, orangTua: () -> Unit) {
    BackHandler(t.id != null) { pindah(if (t.butir != null) Tempat(t.id) else Tempat()) }
    val p = Materi.pelajaran.firstOrNull { it.id == t.id }
    val naik = { pindah(Tempat()) }
    when {
        p == null -> Kerangka(t, "Ayo belajar bersama Ahmad!", if (minta != null) "Pilih satu, didampingi Ayah atau Ibu, ya." else "Pilih pelajaran yang kamu suka.", null, orangTua,
            if (minta == null) ({ Tombol("Kembali", Modifier.fillMaxWidth(), tekan = kembali) }) else null) {
            Materi.pelajaran.forEachIndexed { i, x ->
                val akhir = Naqsya.terakhir[x.id] ?: -1
                val ket = if (x.id == Materi.JILID) "Jilid ${Naqsya.jilid}, halaman ${Naqsya.halaman}" else x.isi.getOrNull(akhir)?.let { "Terakhir: ${it.judul}" } ?: x.ket
                Kartu(x.judul, ket, { Lambang(WARNA[i], 56) { HurufTengah("جسدصا"[i].toString(), 27, Modifier.fillMaxSize()) } }) { pindah(Tempat(x.id)) }
            }
            UntukPendamping(Materi.pelajaran[0].ulama)
        }
        p.id == Materi.JILID -> Kerangka(t to Naqsya.bacaan, "Jilid ${Naqsya.jilid}", if (minta != null) "Didampingi Ayah atau Ibu, ya." else "Pilih halaman sesukamu.", naik, orangTua,
            { if (minta != null) Tombol("Sudah mengaji", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = minta) else Tombol("Kembali", Modifier.fillMaxWidth(), tekan = naik) }) {
            PilihBacaan(Naqsya.bacaan, W.Putih, Naqsya::pindahBacaan)
            if (minta != null && Naqsya.ulang.isNotEmpty()) KartuUlang(Naqsya.ulang, Naqsya.tanda, Naqsya::tandai)
            KartuHalaman(Naqsya.bacaan, Naqsya.tanda, if (minta != null) Naqsya::tandai else null)
            if (minta != null) Tulis(
                when { Naqsya.tanda.isEmpty() -> "Ketuk kata yang masih keliru supaya diulang di pertemuan berikutnya."
                    Naqsya.perluDiulang -> "Masih banyak yang keliru. Halaman ini dibaca lagi di pertemuan berikutnya."
                    else -> "Kata yang ditandai diulang di pertemuan berikutnya." },
                14, Modifier.fillMaxWidth(), rata = TextAlign.Center, baris = 1.35)
        }
        t.butir == null -> Kerangka(t, p.judul, p.ket, naik, orangTua, null) {
            p.isi.forEachIndexed { i, x ->
                Kartu(x.judul, x.sub, { Angka("${i + 1}", if (Naqsya.terakhir[p.id] == i) W.Matahari else W.BiruMuda) }) { Naqsya.ingatButir(p.id, i); pindah(Tempat(p.id, i)) }
            }
            UntukPendamping(p.ulama)
        }
        else -> {
            val n = t.butir.coerceIn(p.isi.indices); val b = p.isi[n]
            val daftar = { pindah(Tempat(p.id)) }
            fun ke(x: Int) { if (x in p.isi.indices) { Naqsya.ingatButir(p.id, x); pindah(Tempat(p.id, x)) } }
            Kerangka(t, b.judul, b.sub, daftar, orangTua,
                { if (minta != null) Tombol("Sudah belajar", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = minta) else Tombol("Kembali", Modifier.fillMaxWidth(), tekan = daftar) }) {
                KartuButir(b)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    listOf(n - 1 to "Sebelumnya", n + 1 to "Berikutnya").forEach { (x, nama) ->
                        if (x in p.isi.indices) Tombol(nama, Modifier.weight(1f), W.Putih, W.Tua) { ke(x) } else Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private val WARNA = listOf(W.Matahari, Color(0xFFA9DDB5), Color(0xFFF6B8A6), Color(0xFFB9CDF5), Color(0xFFD9C4EE))

/** Judul di atas, isi yang bisa digulir, dan [bawah] yang tetap terlihat. Gulungan kembali ke atas tiap [kunci] berganti. */
@Composable
private fun Kerangka(
    kunci: Any, judul: String, ket: String, naik: (() -> Unit)?, orangTua: () -> Unit, bawah: (@Composable () -> Unit)?, isi: @Composable ColumnScope.() -> Unit,
) = Column(Modifier.fillMaxSize().background(W.Langit).systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    val gulung = key(kunci) { rememberScrollState() }
    Column(
        Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().drawWithContent {
            drawContent()  // tepi bawah memudar selama masih ada isi di bawahnya
            if (gulung.canScrollForward) drawRect(Brush.verticalGradient(listOf(W.Langit.copy(alpha = 0f), W.Langit), size.height - 28.dp.toPx(), size.height))
        }.verticalScroll(gulung).padding(20.dp, 14.dp, 20.dp, 14.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(bottom = 4.dp)) {
            if (naik == null) Ahmad(Modifier.width(52.dp))
            else Box(Modifier.size(48.dp).clip(CircleShape).background(W.Putih).clickable(role = Role.Button, onClick = naik).semantics { contentDescription = "Ke daftar" }, Alignment.Center) { Panah(false) }
            Column(Modifier.weight(1f).heightIn(min = if (naik == null) 75.dp else 48.dp).padding(horizontal = 14.dp), Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
                Tulis(judul, 23, tebal = 600, baris = 1.12); Tulis(ket, 15, baris = 1.25)
            }
            TombolAtur(tekan = orangTua)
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

/** Surat, doa, atau bacaan shalat. Rukun dan Asmaul Husna yang bernomor ditulis ringkas satu baris. */
@Composable
fun KartuButir(b: Butir) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(14.dp),
) {
    if (b.isi.isNotEmpty()) Tulis(b.isi, 16, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W.BiruMuda).padding(14.dp, 12.dp), baris = 1.4)
    b.baris.forEachIndexed { i, x ->
        // Ayat dibaca bersambung, jadi tanpa garis; doa dan rukun dipisah garis tipis.
        if (i > 0 && x.arti.isNotEmpty()) Garis()
        if (x.label.toIntOrNull() != null) Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Angka(x.label)
            Tulis(x.arti, 16, Modifier.weight(1f), baris = 1.3)
            Tulis(x.arab, 25, Modifier.weight(1.15f), huruf = Naskh, rata = TextAlign.End, baris = 1.7)
        } else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            if (x.label.isNotEmpty()) Tulis(x.label, 15, Modifier.clip(CircleShape).background(W.BiruMuda).padding(14.dp, 4.dp), tebal = 600)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Tulis(x.arab, 28, Modifier.fillMaxWidth(), huruf = Naskh, rata = TextAlign.Center, baris = 1.8)
            }
            if (x.arti.isNotEmpty()) Tulis(x.arti, 16, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.4)
        }
    }
    Garis()
    Tulis(b.sumber, 14, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.35)
}

/** Kartu satu halaman, dibaca dari kanan. Ukuran huruf mengikuti panjang kata supaya tidak terpotong. */
@Composable
fun KartuHalaman(hal: Halaman, tanda: List<String> = emptyList(), tandai: ((String) -> Unit)? = null) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(12.dp),
) {
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        Tulis(hal.judul, 18, Modifier.fillMaxWidth(), tebal = 600, rata = TextAlign.Center, baris = 1.2)
        if (hal.petunjuk.isNotEmpty()) Tulis(hal.petunjuk, 14, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.35)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (hal.baru.isNotEmpty()) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W.BiruMuda).padding(vertical = 8.dp)) {
            hal.baru.forEach { (arab, ket) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Tulis(arab, if (hal.jilid == 1) 38 else 32, huruf = Naskh, baris = 1.8)
                    if (ket.isNotEmpty()) Tulis(ket, if (hal.baru.size > 3) 12 else 14, Modifier.padding(horizontal = 2.dp), W.Redup, rata = TextAlign.Center, baris = 1.2)
                }
            }
        }
        DaftarKata(hal.latihan, hal.kolom, tanda, tandai)
    }
}

/** Kata yang kemarin keliru, dibaca lebih dulu sebelum halaman baru. */
@Composable
private fun KartuUlang(kata: List<String>, tanda: List<String>, tandai: (String) -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(12.dp),
) {
    Tulis("Ulang dulu yang kemarin", 18, Modifier.fillMaxWidth(), tebal = 600, rata = TextAlign.Center, baris = 1.2)
    val panjang = kata.maxOf { t -> t.count { it.isLetter() } }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { DaftarKata(kata, if (panjang > 14) 1 else if (panjang > 7) 2 else 3, tanda, tandai) }
}

/** Deretan kata latihan. Bila [tandai] ada, kata bisa diketuk untuk ditandai keliru. */
@Composable
private fun DaftarKata(kata: List<String>, kolom: Int, tanda: List<String>, tandai: ((String) -> Unit)?) {
    val hurufTerpanjang = kata.maxOf { t -> t.count { it.isLetter() } }
    val ukuran = when {
        kolom == 1 -> 28
        kolom == 2 -> if (hurufTerpanjang > 13) 20 else if (hurufTerpanjang > 11) 24 else if (hurufTerpanjang > 8) 26 else 31
        hurufTerpanjang <= 2 -> 36
        hurufTerpanjang <= 5 -> 34
        else -> 30
    }
    kata.chunked(kolom).forEach { baris ->
        Row(Modifier.fillMaxWidth()) {
            baris.forEach { k ->
                val keliru = k in tanda
                val m = Modifier.weight(1f).background(if (keliru) W.Matahari.copy(alpha = .55f) else Color.Transparent, RoundedCornerShape(14.dp))  // tanpa clip, supaya harakat bawah tidak terpotong
                Tulis(k, ukuran, if (tandai == null) m else m.clickable(null, null) { tandai(k) }.semantics { selected = keliru }, huruf = Naskh, rata = TextAlign.Center, baris = 1.75)
            }
            repeat(kolom - baris.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Jilid dan halaman dipilih sendiri; ketuk tulisan halaman untuk melihat semua nomor. Enam kolomnya sama untuk jilid dan halaman. */
@Composable
fun PilihBacaan(kini: Halaman, redup: Color, pindah: (Int, Int) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    var buka by remember { mutableStateOf(false) }
    val jumlah = Materi.jilid[kini.jilid - 1].size
    @Composable fun Kotak(uraian: String, dipilih: Boolean, m: Modifier, tekan: () -> Unit, isi: @Composable () -> Unit) = Box(
        m.height(48.dp).clip(RoundedCornerShape(16.dp)).background(if (dipilih) W.Tua else redup)
            .clickable(role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
    ) { isi() }
    @Composable fun Nomor(teks: String, uraian: String, dipilih: Boolean, m: Modifier, tekan: () -> Unit) =
        Kotak(uraian, dipilih, m, tekan) { Tulis(teks, 19, tebal = 600, baris = 1.0, warna = if (dipilih) W.Putih else W.Tua) }
    @Composable fun Deret(isi: List<Int>, kata: String, dipilih: Int, pilih: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        isi.forEach { x -> Nomor("$x", "$kata $x", x == dipilih, Modifier.weight(1f)) { pilih(x) } }
        repeat(6 - isi.size) { Spacer(Modifier.weight(1f)) }
    }
    Tulis("Pilih jilid", 15, tebal = 600)
    Deret(Materi.jilid.indices.map { it + 1 }, "Jilid", kini.jilid) { if (it != kini.jilid) pindah(it, 1) }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) { val lajur = (maxWidth - 40.dp) / 6; Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Kotak("Halaman sebelumnya", false, Modifier.width(lajur), { if (kini.nomor > 1) pindah(kini.jilid, kini.nomor - 1) }) { Panah(false, if (kini.nomor > 1) W.Tua else W.Pudar) }
        Kotak("Pilih halaman", false, Modifier.weight(1f), { buka = !buka }) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Tulis(if (buka) "Tutup daftar" else "Halaman ${kini.nomor}", 19, tebal = 600, baris = 1.0)
                if (!buka) Tulis("dari $jumlah", 15, warna = W.Redup, baris = 1.0)
            }
        }
        Kotak("Halaman berikutnya", false, Modifier.width(lajur), { if (kini.nomor < jumlah) pindah(kini.jilid, kini.nomor + 1) }) { Panah(true, if (kini.nomor < jumlah) W.Tua else W.Pudar) }
    } }
    if (buka) (1..jumlah).chunked(6).forEach { b -> Deret(b, "Buka halaman", kini.nomor) { pindah(kini.jilid, it); buka = false } }
}
