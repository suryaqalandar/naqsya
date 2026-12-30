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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
                Kartu(x.judul, ket, { Lambang("جسدصا"[i].toString(), WARNA[i]) }) { pindah(Tempat(x.id)) }
            }
            UntukPendamping(Materi.pelajaran[0].ulama)
        }
        p.id == Materi.JILID -> Kerangka(t to Naqsya.bacaan, p.judul, if (minta != null) "Didampingi Ayah atau Ibu, ya." else "Pilih halaman yang kamu suka.", naik, orangTua,
            { if (minta != null) Tombol("Sudah mengaji", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = minta) else Tombol("Kembali", Modifier.fillMaxWidth(), tekan = naik) }) {
            PilihBacaan(Naqsya.bacaan, W.Putih, Naqsya::pindahBacaan)
            KartuHalaman(Naqsya.bacaan)
        }
        t.butir == null -> Kerangka(t, p.judul, p.ket, naik, orangTua, null) {
            p.isi.forEachIndexed { i, x ->
                Kartu(x.judul, x.sub, { Lambang("${i + 1}", if (Naqsya.terakhir[p.id] == i) W.Matahari else W.BiruMuda, false) }) { Naqsya.ingatButir(p.id, i); pindah(Tempat(p.id, i)) }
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
    Column(
        Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().verticalScroll(key(kunci) { rememberScrollState() }).padding(20.dp, 14.dp, 20.dp, 12.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (naik == null) Ahmad(Modifier.width(56.dp))
            else Box(Modifier.size(48.dp).clip(CircleShape).background(W.Putih).clickable(role = Role.Button, onClick = naik).semantics { contentDescription = "Ke daftar" }, Alignment.Center) {
                Tulis("‹", 34, tebal = 600, baris = 1.0)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Tulis(judul, 23, tebal = 600, baris = 1.1); Spacer(Modifier.height(3.dp)); Tulis(ket, 15, baris = 1.2)
            }
            Spacer(Modifier.width(8.dp)); TombolAtur(Modifier.align(Alignment.Top), tekan = orangTua)
        }
        isi()
    }
    if (bawah != null) Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp, 8.dp, 20.dp, 14.dp)) { bawah() }
}

@Composable
private fun Lambang(t: String, latar: Color, arab: Boolean = true) =
    Box(Modifier.size(if (arab) 58.dp else 42.dp).clip(CircleShape).background(latar), Alignment.Center) {
        if (arab) Tulis(t, 28, Modifier.offset(y = (-5).dp), huruf = Naskh, baris = 1.5) else Tulis(t, 18, tebal = 600, baris = 1.0)
    }

@Composable
private fun Kartu(judul: String, ket: String, depan: @Composable () -> Unit, tekan: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).clickable(role = Role.Button, onClick = tekan).padding(14.dp, 11.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    depan()
    Column(Modifier.weight(1f)) { Tulis(judul, 20, tebal = 600, baris = 1.15); Tulis(ket, 15, warna = W.Redup, baris = 1.2) }
}

/** Perkataan ulama untuk orang tua yang mendampingi. */
@Composable
private fun UntukPendamping(u: Ulama) = Column(Modifier.fillMaxWidth().padding(6.dp, 10.dp), Arrangement.spacedBy(6.dp)) {
    Tulis("Untuk Ayah dan Ibu", 15, tebal = 600)
    Tulis(u.arab, 21, Modifier.fillMaxWidth(), huruf = Naskh, rata = TextAlign.Center, baris = 1.7)
    Tulis(u.arti, 15, baris = 1.35)
    Tulis(u.sumber, 14, warna = W.Redup, baris = 1.3)
}

/** Surat, doa, atau bacaan shalat. Rukun dan Asmaul Husna yang bernomor ditulis ringkas satu baris. */
@Composable
fun KartuButir(b: Butir) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(W.Putih).padding(16.dp, 16.dp), Arrangement.spacedBy(14.dp),
) {
    if (b.isi.isNotEmpty()) Tulis(b.isi, 16, Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W.BiruMuda).padding(14.dp, 10.dp), baris = 1.35)
    b.baris.forEach { x ->
        if (x.label.toIntOrNull() != null) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Lambang(x.label, W.BiruMuda, false)
            Column(Modifier.weight(1f)) {
                if (x.latin.isNotEmpty()) Tulis(x.latin, 16, tebal = 600, baris = 1.2)
                Tulis(x.arti, 15, warna = W.Redup, baris = 1.25)
            }
            Tulis(x.arab, 25, Modifier.weight(1f), huruf = Naskh, rata = TextAlign.Center, baris = 1.55)
        } else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally) {
            if (x.label.isNotEmpty()) Tulis(x.label, 15, Modifier.clip(CircleShape).background(W.BiruMuda).padding(14.dp, 3.dp), tebal = 600)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Tulis(x.arab, 28, Modifier.fillMaxWidth(), huruf = Naskh, rata = TextAlign.Center, baris = 1.7)
            }
            if (x.latin.isNotEmpty()) Tulis(x.latin, 16, Modifier.fillMaxWidth(), rata = TextAlign.Center, baris = 1.3)
            if (x.arti.isNotEmpty()) Tulis(x.arti, 15, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.35)
        }
    }
    Tulis(b.sumber, 14, Modifier.fillMaxWidth(), W.Redup, rata = TextAlign.Center, baris = 1.3)
}

/** Kartu satu halaman, dibaca dari kanan. Ukuran huruf mengikuti panjang kata supaya tidak terpotong. */
@Composable
fun KartuHalaman(hal: Halaman) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(W.Putih).padding(14.dp, 14.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    Tulis(hal.judul, 16, Modifier.fillMaxWidth(), tebal = 600, rata = TextAlign.Center, baris = 1.2)
    if (hal.petunjuk.isNotEmpty()) Tulis(hal.petunjuk, 14, Modifier.fillMaxWidth().padding(horizontal = 6.dp), W.Redup, rata = TextAlign.Center, baris = 1.3)
    val hurufTerpanjang = hal.latihan.maxOf { t -> t.count { it.isLetter() } }
    val ukuran = when {
        hal.kolom == 1 -> 29
        hal.kolom == 2 -> if (hurufTerpanjang > 11) 25 else if (hurufTerpanjang > 8) 26 else 31
        hurufTerpanjang <= 2 -> 36
        hurufTerpanjang <= 5 -> 34
        else -> 30
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (hal.baru.isNotEmpty()) Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.BiruMuda), Arrangement.SpaceEvenly,
        ) {
            hal.baru.forEach {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Tulis(it.first, if (hal.jilid == 1) 38 else 32, Modifier.padding(top = 8.dp), huruf = Naskh, baris = 1.45)
                    Tulis(it.second, 16, Modifier.padding(bottom = 8.dp), W.Redup)
                }
            }
        }
        hal.latihan.chunked(hal.kolom).forEach { baris ->
            Row(Modifier.fillMaxWidth()) {
                baris.forEach { Tulis(it, ukuran, Modifier.weight(1f), huruf = Naskh, rata = TextAlign.Center, baris = if (hal.kolom == 1) 1.6 else 1.55) }
                repeat(hal.kolom - baris.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Jilid dan halaman dipilih sendiri; ketuk tulisan halaman untuk melihat semua nomor. */
@Composable
fun PilihBacaan(kini: Halaman, redup: Color, pindah: (Int, Int) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    var buka by remember { mutableStateOf(false) }
    val jumlah = Materi.jilid[kini.jilid - 1].size
    @Composable fun Kotak(teks: String, uraian: String, dipilih: Boolean, m: Modifier, tekan: () -> Unit) = Box(
        m.height(48.dp).clip(RoundedCornerShape(16.dp)).background(if (dipilih) W.Tua else redup)
            .clickable(role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
    ) { Tulis(teks, if (teks in "‹›") 30 else 19, tebal = 600, baris = 1.0, warna = if (dipilih) W.Putih else W.Tua) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Tulis("Jilid", 17, tebal = 600)
        for (x in 1..Materi.jilid.size) {
            Kotak("$x", "Jilid $x", x == kini.jilid, Modifier.weight(1f)) { if (x != kini.jilid) pindah(x, 1) }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Kotak("‹", "Halaman sebelumnya", false, Modifier.width(56.dp)) { if (kini.nomor > 1) pindah(kini.jilid, kini.nomor - 1) }
        Kotak(if (buka) "Tutup daftar" else "Halaman ${kini.nomor}", "Pilih halaman", false, Modifier.weight(1f)) { buka = !buka }
        Kotak("›", "Halaman berikutnya", false, Modifier.width(56.dp)) { if (kini.nomor < jumlah) pindah(kini.jilid, kini.nomor + 1) }
    }
    if (buka) (1..jumlah).chunked(6).forEach { baris ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            baris.forEach { x -> Kotak("$x", "Buka halaman $x", x == kini.nomor, Modifier.weight(1f)) { pindah(kini.jilid, x); buka = false } }
            repeat(6 - baris.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
