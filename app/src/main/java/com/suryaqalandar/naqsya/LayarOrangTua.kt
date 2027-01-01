package com.suryaqalandar.naqsya

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Papan angka. [periksa] mengembalikan pesan kesalahan, atau null bila diterima. */
@Composable
fun LayarPin(
    judul: String, panjang: Int = 4, ket: String? = null,
    lupa: (() -> Unit)? = null, batal: (() -> Unit)? = null, periksa: (String) -> String?,
) = BoxWithConstraints(Modifier.fillMaxSize().background(W.Kabut).systemBarsPadding(), Alignment.TopCenter) {
    IkonBilah(W.Kabut)
    var isi by remember(judul) { mutableStateOf("") }
    var salah by remember(judul) { mutableStateOf<String?>(null) }
    // Seluruh papan angka selalu terlihat tanpa digulir: di layar yang melebar letaknya di samping judul, dan tombolnya mengikuti tempat yang ada.
    val melebar = maxWidth >= maxHeight && maxHeight < 620.dp
    val pendek = maxHeight < 700.dp
    val lebar = if (melebar) (maxWidth - 60.dp) / 2 else maxWidth - 40.dp
    val tinggi = if (melebar) maxHeight - 24.dp else maxHeight - 230.dp - 60.sp.let { with(LocalDensity.current) { it.toDp() } }
    val sisi = minOf(80.dp, lebar * .27f, tinggi * .22f).coerceAtLeast(48.dp); val sela = minOf(26.dp, (lebar - sisi * 3) / 2); val selaBaris = minOf(16.dp, (tinggi - sisi * 4) / 3).coerceAtLeast(4.dp)
    @Composable fun Kepala() = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) {
        Tulis(judul, 25, tebal = 600, huruf = Inter, rata = TextAlign.Center)
        Row(Modifier.semantics { contentDescription = "${isi.length} dari $panjang angka terisi" }, Arrangement.spacedBy(if (panjang > 4) 10.dp else 20.dp)) {
            repeat(panjang) { Box(Modifier.size(18.dp).clip(CircleShape).background(if (it < isi.length) W.Tua else Color.Transparent).border(2.dp, W.Tua, CircleShape)) }
        }
        Tulis(salah ?: ket ?: "", 15, Modifier.heightIn(min = 40.dp), if (salah != null) W.Merah else W.Redup, 400, Inter, TextAlign.Center)
    }
    @Composable fun Papan() = Column(verticalArrangement = Arrangement.spacedBy(selaBaris)) {
        listOf("123", "456", "789", "-0<").forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(sela)) {
                baris.forEach { k ->
                    val angka = k.isDigit()
                    val label = when (k) { '-' -> if (batal != null) "Batal" else ""; '<' -> "Hapus"; else -> k.toString() }
                    Box(
                        Modifier.size(sisi).clip(CircleShape).background(if (angka) W.Putih else Color.Transparent)
                            .clickable(enabled = label.isNotEmpty(), role = Role.Button) {
                                when (k) {
                                    '-' -> batal?.invoke()
                                    '<' -> isi = isi.dropLast(1)
                                    else -> if (isi.length < panjang) {
                                        isi += k; salah = null
                                        if (isi.length == panjang) { val p = periksa(isi); isi = ""; salah = p }
                                    }
                                }
                            },
                        Alignment.Center,
                    ) { TulisKata(label, if (angka) 29 else 16, tebal = 500, huruf = Inter) }
                }
            }
        }
    }
    @Composable fun Lupa() { if (lupa != null) Tombol("Lupa PIN", Modifier.fillMaxWidth(), Color.Transparent, W.Biru, Inter, lupa) }
    if (melebar) Row(Modifier.fillMaxSize().padding(20.dp, 12.dp), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) { Kepala(); Lupa() }
        Box(Modifier.weight(1f), Alignment.Center) { Papan() }
    } else Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(20.dp, 24.dp, 20.dp, 14.dp), Arrangement.SpaceBetween, Alignment.CenterHorizontally) {
        Column(Modifier.padding(top = if (pendek) 0.dp else 24.dp)) { Kepala() }
        Box(Modifier.padding(vertical = 12.dp)) { Papan() }; Column(Modifier.heightIn(min = 14.dp)) { Lupa() }
    }
}

@Composable
fun LayarKode(kode: String, lanjut: () -> Unit) = Layar(W.Kabut, bawah = { Tombol("Sudah saya tulis", Modifier.fillMaxWidth(), huruf = Inter, tekan = lanjut) }) {
    Tulis("Simpan kode pemulihan", 26, tebal = 600, huruf = Inter)
    Tulis("Dipakai bila Anda lupa PIN. Kode ini hanya tampil sekali. Tulis di kertas dan simpan di tempat yang tidak dijangkau anak.", 16, huruf = Inter, tebal = 400, baris = 1.5)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.Putih).padding(24.dp), Alignment.Center) {
        Tulis(kode.chunked(4).joinToString("  "), 34, huruf = Inter, tebal = 600)
    }
    Tulis("Tanpa PIN atau kode ini, pengaturan dan tombol keluar tidak bisa dibuka.", 15, huruf = Inter, tebal = 400, warna = W.Redup, baris = 1.5)
}

/** Baris daftar: gambar, nama dengan keterangan satu baris, lalu sakelar atau panah. */
@Composable
private fun Baris(nama: String, ket: String, modifier: Modifier, warna: Color = W.Tua, kiri: @Composable () -> Unit, kanan: @Composable () -> Unit) = Row(
    modifier.fillMaxWidth().heightIn(min = 66.dp).padding(16.dp, 10.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically,
) {
    kiri()
    Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
        Tulis(nama, 16, huruf = Inter, tebal = 600, warna = warna)
        if (ket.isNotEmpty()) Tulis(ket, 14, baris = 1.36, tebal = 400, huruf = Inter, warna = W.Redup)
    }
    kanan()
}

@Composable
private fun Saklar(nama: String, ket: String, nyala: Boolean, modifier: Modifier = Modifier, kiri: @Composable () -> Unit, ganti: (Boolean) -> Unit) =
    Baris(nama, ket, modifier.toggleable(nyala, role = Role.Switch, onValueChange = ganti), kiri = kiri) {
        Box(Modifier.size(50.dp, 30.dp).clip(CircleShape).background(if (nyala) W.Hijau else Color(0xFF7E93A5)).padding(3.dp), if (nyala) Alignment.CenterEnd else Alignment.CenterStart) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(W.Putih))
        }
    }

@Composable
private fun Menu(nama: String, ket: String, ikon: String, latar: Color = Color(0xFFE6EEF4), warna: Color = W.Tua, panah: Boolean = true, tekan: () -> Unit) =
    Baris(nama, ket, Modifier.clickable(role = Role.Button, onClick = tekan), warna, { Bulatan(ikon, latar, warna) }) { if (panah) Panah(true, W.Redup) }

@Composable
private fun Bulatan(ikon: String, latar: Color, warna: Color = W.Tua) = Box(Modifier.size(42.dp).clip(CircleShape).background(latar), Alignment.Center) { Gambar(ikon, 21.dp, warna) }

@Composable
private fun IkonAplikasi(m: Mainan, sisi: Dp = 42.dp) = Image(m.ikon, null, Modifier.size(sisi).clip(RoundedCornerShape(sisi * .28f)))

@Composable
private fun Kotak(judul: String, isi: @Composable ColumnScope.() -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Tulis(judul, 17, tebal = 600, huruf = Inter)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(W.Putih), content = isi)
}

@Composable
private fun Pemisah() = Box(Modifier.fillMaxWidth().padding(start = 71.dp, end = 16.dp).height(1.dp).background(Color(0xFFE8EFF4)))

fun lamaTeks(menit: Int): String = listOfNotNull(
    (menit / 60).takeIf { it > 0 }?.let { "$it jam" }, (menit % 60).takeIf { it > 0 }?.let { "$it menit" },
).joinToString(" ")

@Composable
fun LayarPengaturan(
    a: Pengaturan, semua: List<Mainan>, terkunci: Boolean, menjaga: Boolean, admin: Boolean,
    ubah: (Pengaturan) -> Unit, iklan: Boolean, ubahIklan: (Boolean) -> Unit, izin: () -> Unit, gantiPin: () -> Unit, keluar: () -> Unit, copot: () -> Unit, kunciCopot: (Boolean) -> Unit, pembaruan: @Composable () -> Unit = {},
    sisa: Long = 0, batas: Long = 1, belumMengaji: Boolean = false, aplikasi: () -> Unit = {}, selesai: () -> Unit,
) = Layar(W.Kabut, 22.dp, atas = 14.dp, bawah = { Tombol(if (terkunci) "Kembali ke layar anak" else "Kunci untuk anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = selesai) }) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            TulisKata("Pengaturan", 27, Modifier.weight(1f), huruf = Inter, sebaris = true, tengah = false)
            if (terkunci) Row(
                Modifier.heightIn(min = 48.dp).clip(CircleShape).background(W.Putih).clickable(role = Role.Button, onClickLabel = "Keluar dari Naqsya", onClick = keluar).padding(start = 15.dp, end = 19.dp),
                Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
            ) { Gambar(Gores.KELUAR, 20.dp); Tulis("Keluar", 16, tebal = 600, huruf = Inter) }
        }
        if (menjaga) Keadaan(terkunci, sisa, batas, belumMengaji)
        else Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFFFFE9AE)).padding(16.dp), Arrangement.spacedBy(10.dp)) {
            Tulis("Izin belum lengkap", 17, tebal = 600, huruf = Inter)
            Tulis("Tanpa izin ini, anak masih bisa keluar dan membuka aplikasi lain.", 15, tebal = 400, huruf = Inter, baris = 1.45)
            Tombol("Lengkapi izin", Modifier.fillMaxWidth(), huruf = Inter, tekan = izin)
        }
    }
    Kotak("Waktu bermain") {
        Row(Modifier.fillMaxWidth().padding(18.dp, 18.dp, 18.dp, 15.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Bulat(false, "Kurangi waktu") { ubah(a.copy(batasMenit = waktuSebelum(a.batasMenit))) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                // Tinggi tetap satu baris, sehingga tombolnya tidak bergeser saat waktunya diubah.
                TulisKata(lamaTeks(a.batasMenit), 29, Modifier.fillMaxWidth().height(with(LocalDensity.current) { 35.sp.toDp() }), huruf = Inter, sebaris = true)
                Tulis("setiap hari", 14, warna = W.Redup, tebal = 400, huruf = Inter, rata = TextAlign.Center)
            }
            Bulat(true, "Tambah waktu") { ubah(a.copy(batasMenit = waktuSesudah(a.batasMenit))) }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(Color(0xFFE8EFF4)))
        FlowRow(Modifier.fillMaxWidth().padding(12.dp, 12.dp), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Tulis("Tambahan", 14, warna = W.Redup, tebal = 400, huruf = Inter); Lencana(lamaTeks(jatahMenit(a.batasMenit, 1)))
            Tulis("lalu", 14, warna = W.Redup, tebal = 400, huruf = Inter); Lencana(lamaTeks(jatahMenit(a.batasMenit, 2)))
        }
    }
    Kotak("Aplikasi anak") { PilihanAplikasi(semua.filter { it.paket in a.izin }, aplikasi) }
    Kotak("Aturan") {
        Saklar("Mengaji dulu", "Sebelum bermain", a.wajibMengaji, kiri = { Bulatan(Gores.BUKU, Color(0xFFFFE08A)) }) { ubah(a.copy(wajibMengaji = it)) }
        Pemisah()
        Saklar("Ingatkan waktu", "10, 5, dan 1 menit lagi", a.ingatkan, kiri = { Bulatan(Gores.JAM, Color(0xFFA9DDB6)) }) { ubah(a.copy(ingatkan = it)) }
        Pemisah()
        val nol = androidx.compose.ui.platform.LocalContext.current.let { c -> remember(a.suara) { Suara.volumeNol(c) } }
        Saklar("Suara", if (a.suara && nol) "Volume media HP masih nol" else "Hening saat mengaji", a.suara, kiri = { Bulatan(Gores.SUARA, Color(0xFFF6C9DC)) }) { ubah(a.copy(suara = it)) }
        Pemisah()
        Saklar("Tolak iklan", if (a.tolakIklan && iklan && SaringIklan.terhalang) "Terhalang jaringan ini" else "Juga situs dewasa", a.tolakIklan && iklan, kiri = { Bulatan(Gores.PERISAI, Color(0xFFA5DAD9)) }, ganti = ubahIklan)
        Pemisah()
        Saklar("Copot dengan PIN", "Juga agar layar bisa mati", admin, kiri = { Bulatan(Gores.GEMBOK, Color(0xFFC3CDF7)) }, ganti = kunciCopot)
    }
    Kotak("Lainnya") {
        Menu("Ganti PIN", "", Gores.KUNCI, tekan = gantiPin)
        Pemisah(); pembaruan(); Pemisah()
        Menu("Copot Naqsya", "", Gores.SAMPAH, Color(0xFFFBE3DF), W.Merah, tekan = copot)
    }
}

/** Yang pertama ingin diketahui orang tua: HP ini terkunci atau belum, dan berapa sisa waktu bermainnya. */
@Composable
private fun Keadaan(terkunci: Boolean, sisa: Long, batas: Long, belumMengaji: Boolean) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(W.Langit).padding(16.dp, 14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Ahmad(62.dp, latar = Color(0xFFEAF6FB))
    Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
        Tulis(if (terkunci) "Terkunci untuk anak" else "HP belum dikunci", 17, tebal = 600, huruf = Inter)
        Tulis(when {
            !terkunci -> "Semua aplikasi bisa dibuka"
            belumMengaji -> "Menunggu anak mengaji"
            sisa <= 0 -> "Waktu bermain habis"
            else -> "Sisa bermain " + lamaTeks(ceil(sisa / MENIT.toDouble()).toInt())
        }, 14, warna = W.Redup, tebal = 400, huruf = Inter, baris = 1.36)
        if (terkunci && !belumMengaji) Box(Modifier.padding(top = 7.dp).fillMaxWidth().height(7.dp).clip(CircleShape).background(W.Putih.copy(alpha = .7f))) {
            Box(Modifier.fillMaxWidth((sisa.toFloat() / batas.coerceAtLeast(1)).coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(W.Hijau))
        }
    }
}

/** Ikon aplikasi yang sudah diizinkan, bertumpuk; jumlahnya mengikuti lebar layar supaya tulisannya selalu muat. */
@Composable
private fun PilihanAplikasi(boleh: List<Mainan>, tekan: () -> Unit) = BoxWithConstraints(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = tekan)) {
    val teks = with(LocalDensity.current) { 104.sp.toDp() }
    val muat = ((maxWidth - teks - 88.dp) / 34.dp).toInt().coerceIn(1, 4)
    Row(Modifier.fillMaxWidth().heightIn(min = 78.dp).padding(16.dp, 12.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically) {
        if (boleh.isEmpty()) Bulatan(Gores.KOTAK, W.BiruMuda)
        else Row(horizontalArrangement = Arrangement.spacedBy((-13).dp)) {
            boleh.take(muat).forEach { Box(Modifier.clip(RoundedCornerShape(15.dp)).background(W.Putih).padding(3.dp)) { IkonAplikasi(it, 44.dp) } }
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
            Tulis(if (boleh.isEmpty()) "Belum ada" else "${boleh.size} diizinkan", 16, tebal = 600, huruf = Inter)
            Tulis(if (boleh.isEmpty()) "Ketuk untuk memilih" else "Ubah pilihan", 14, warna = W.Redup, tebal = 400, huruf = Inter, baris = 1.36)
        }
        Panah(true, W.Redup)
    }
}

/**
 * Semua aplikasi di HP ini. Yang sudah diizinkan ada di atas menurut keadaan saat halaman dibuka; sesudah itu barisnya
 * tidak berpindah, supaya orang tua bisa menyalakan beberapa berturut-turut tanpa salah ketuk.
 */
@Composable
fun LayarAplikasi(a: Pengaturan, semua: List<Mainan>, ubah: (Pengaturan) -> Unit, selesai: () -> Unit) = Column(Modifier.fillMaxSize().background(W.Kabut).systemBarsPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    IkonBilah(W.Kabut)
    val awal = remember { a.izin }
    var cari by remember { mutableStateOf("") }
    var tanya by remember { mutableStateOf<Mainan?>(null) }
    val cocok = remember(semua, cari) { semua.filter { it.nama.contains(cari.trim(), ignoreCase = true) }.sortedBy { it.nama.lowercase() } }
    val (atas, lain) = remember(cocok) { cocok.partition { it.paket in awal } }
    val daftar = rememberLazyListState()
    fun ganti(m: Mainan, ya: Boolean) { if (ya && m.bahaya != null) tanya = m else ubah(a.copy(izin = if (ya) a.izin + m.paket else a.izin - m.paket)) }
    fun LazyListScope.kelompok(judul: String, jumlah: Int?, isi: List<Mainan>) {
        if (isi.isEmpty()) return
        item(judul) { Row(Modifier.padding(top = 22.dp, bottom = 10.dp), Arrangement.spacedBy(7.dp)) { Tulis(judul, 17, tebal = 600, huruf = Inter); if (jumlah != null) Tulis("$jumlah", 17, tebal = 400, huruf = Inter, warna = W.Redup) } }
        itemsIndexed(isi, { _, m -> m.paket }) { i, m ->
            val u = if (i == 0) 22.dp else 0.dp; val k = if (i == isi.lastIndex) 22.dp else 0.dp
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(u, u, k, k)).background(W.Putih)) {
                if (i > 0) Pemisah()
                Saklar(m.nama, m.bahaya?.singkat ?: "", m.paket in a.izin, kiri = { IkonAplikasi(m) }) { ganti(m, it) }
            }
        }
    }
    LazyColumn(Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().tepiPudar(W.Kabut, { daftar.canScrollBackward }, { daftar.canScrollForward }), daftar, PaddingValues(20.dp, 14.dp, 20.dp, 24.dp)) {
        item("kepala") {
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(W.Putih).clickable(role = Role.Button, onClick = selesai).semantics { contentDescription = "Kembali" }, Alignment.Center) { Panah(false) }
                TulisKata("Aplikasi anak", 23, Modifier.weight(1f), huruf = Inter, sebaris = true, tengah = false)
            }
        }
        if (semua.isEmpty()) item("kosong") { Tulis("Belum ada aplikasi lain di HP ini.", 15, huruf = Inter, tebal = 400, warna = W.Redup) }
        else item("cari") { KotakCari(cari) { cari = it } }
        kelompok("Diizinkan", if (cari.isBlank()) a.izin.count { p -> semua.any { it.paket == p } } else null, atas)
        kelompok(if (atas.isEmpty() && cari.isBlank()) "Semua aplikasi" else "Aplikasi lain", null, lain)
        if (semua.isNotEmpty() && cocok.isEmpty()) item("nihil") { Tulis("Tidak ada aplikasi bernama \u201C${cari.trim()}\u201D.", 15, Modifier.fillMaxWidth().padding(top = 24.dp), W.Redup, 400, Inter, TextAlign.Center) }
    }
    Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp, 10.dp, 20.dp, 14.dp)) { Tombol("Selesai", Modifier.fillMaxWidth(), huruf = Inter, tekan = selesai) }
    tanya?.let { m -> Tengah({ tanya = null }) { PeringatanAplikasi(m, { tanya = null }) { tanya = null; ubah(a.copy(izin = a.izin + m.paket)) } } }
}

@Composable
private fun KotakCari(isi: String, ubah: (String) -> Unit) {
    val papan = LocalFocusManager.current
    BasicTextField(isi, ubah, Modifier.fillMaxWidth().semantics { contentDescription = "Cari aplikasi" }, singleLine = true, cursorBrush = SolidColor(W.Biru),
        textStyle = TextStyle(W.Tua, 16.sp, FontWeight(500), fontFamily = Inter),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { papan.clearFocus() }),
    ) { kolom ->
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(CircleShape).background(W.Putih).padding(start = 18.dp, end = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Gambar(Gores.CARI, 20.dp, W.Redup)
            Box(Modifier.weight(1f), Alignment.CenterStart) { if (isi.isEmpty()) Tulis("Cari aplikasi", 16, tebal = 400, huruf = Inter, warna = W.Redup, maks = 1); kolom() }
            if (isi.isNotEmpty()) Box(Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { ubah("") }.semantics { contentDescription = "Hapus pencarian" }, Alignment.Center) { Gambar(Gores.SILANG, 18.dp, W.Redup) }
        }
    }
}

/** Keputusan tetap pada orang tua; pilihan yang lebih aman dibuat paling mudah ditekan. */
@Composable
fun PeringatanAplikasi(m: Mainan, jangan: () -> Unit, izinkan: () -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp),
) {
    val b = m.bahaya ?: return@Column
    Tulis("Izinkan ${m.nama}?", 21, tebal = 600, huruf = Inter, baris = 1.25)
    Tulis(b.alasan, 15, tebal = 400, huruf = Inter, baris = 1.5)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(W.BiruMuda).padding(14.dp), Arrangement.spacedBy(4.dp)) {
        Tulis("Yang lebih aman", 14, tebal = 600, huruf = Inter); Tulis(b.saran, 15, tebal = 400, huruf = Inter, baris = 1.45)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Tombol("Jangan izinkan", Modifier.fillMaxWidth(), huruf = Inter, tekan = jangan)
        Tombol("Tetap izinkan", Modifier.fillMaxWidth(), Color.Transparent, W.Merah, Inter, izinkan)
    }
}

/** Satu baris di Pengaturan: ketuk untuk memeriksa, atau untuk membuka lagi pemberitahuannya bila ada versi baru. */
@Composable
fun KotakPembaruan(versi: String, s: StatusPembaruan, cek: () -> Unit, buka: () -> Unit) {
    val ket = when (s) {
        StatusPembaruan.Diam -> "Versi $versi"
        StatusPembaruan.Memeriksa -> "Memeriksa…"
        StatusPembaruan.Terbaru -> "Versi $versi sudah yang terbaru"
        is StatusPembaruan.Ada -> "Ada versi ${s.rilis.versi}"
        is StatusPembaruan.Mengunduh -> "Mengunduh versi ${s.versi}: ${s.persen}%"
        is StatusPembaruan.Siap -> "Versi ${s.versi} siap dipasang"
        is StatusPembaruan.Gagal -> s.pesan
    }
    val ada = s is StatusPembaruan.Ada || s is StatusPembaruan.Siap || s is StatusPembaruan.Mengunduh
    Menu(if (ada) "Pembaruan" else "Cek pembaruan", ket, Gores.UNDUH, if (ada) Color(0xFFFFE08A) else Color(0xFFE6EEF4), panah = s != StatusPembaruan.Memeriksa) { if (ada) buka() else if (s != StatusPembaruan.Memeriksa) cek() }
}

/** Pemberitahuan di tengah layar. Satu ketukan mengunduh lalu langsung membuka pemasangnya. Tombolnya selalu terlihat; hanya catatannya yang digulir. */
@Composable
fun PemberitahuanPembaruan(s: StatusPembaruan, tawaran: Rilis?, unduh: () -> Unit, pasang: () -> Unit, nanti: () -> Unit) = Column(
    Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(W.Putih).padding(20.dp), Arrangement.spacedBy(16.dp),
) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Ahmad(56.dp, latar = W.Langit)
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Tulis(when (s) { is StatusPembaruan.Mengunduh -> "Mengunduh…"; is StatusPembaruan.Siap -> "Siap dipasang"; is StatusPembaruan.Gagal -> "Belum berhasil"; else -> "Ada pembaruan" }, 20, tebal = 600, huruf = Inter, baris = 1.25)
            if (tawaran != null) Tulis("Naqsya ${tawaran.versi}" + if (tawaran.ukuran > 0) " · ${ukuranTeks(tawaran.ukuran)}" else "", 14, warna = W.Redup, tebal = 400, huruf = Inter, baris = 1.36)
        }
    }
    val pendek = Jendela.current.height < 480.dp; val gulung = rememberScrollState()
    val butir = remember(tawaran) { butirCatatan(tawaran?.catatan.orEmpty()) }
    if (s is StatusPembaruan.Gagal) Tulis(s.pesan, 15, tebal = 400, huruf = Inter, baris = 1.45)
    else if (butir.isNotEmpty()) Column(Modifier.weight(1f, fill = false).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(W.Kabut).tepiPudar(W.Kabut, { gulung.canScrollBackward }, { gulung.canScrollForward }).verticalScroll(gulung).padding(16.dp, 14.dp), Arrangement.spacedBy(9.dp)) {
        Tulis("Yang baru", 14, tebal = 600, huruf = Inter)
        butir.forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.height(with(LocalDensity.current) { 21.sp.toDp() }), Alignment.Center) { Box(Modifier.size(6.dp).clip(CircleShape).background(W.Hijau)) }
                Tulis(it, 15, Modifier.weight(1f), tebal = 400, huruf = Inter, baris = 1.4)
            }
        }
    }
    if (s is StatusPembaruan.Mengunduh) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(W.BiruMuda)) { Box(Modifier.fillMaxWidth(s.persen / 100f).fillMaxHeight().clip(CircleShape).background(W.Hijau)) }
        Tulis("${s.persen}%", 14, Modifier.fillMaxWidth(), W.Redup, 400, Inter, TextAlign.Center)
    } else if (!pendek) Tulis("PIN dan catatan belajar tetap ada.", 14, Modifier.fillMaxWidth(), W.Redup, 400, Inter, TextAlign.Center, baris = 1.36)
    val utama: @Composable (Modifier) -> Unit = { m ->
        when (s) {
            is StatusPembaruan.Siap -> Tombol("Pasang", m, huruf = Inter, tekan = pasang)
            is StatusPembaruan.Gagal -> Tombol("Coba lagi", m, huruf = Inter, tekan = unduh)
            else -> Tombol("Perbarui", m, huruf = Inter, tekan = unduh)
        }
    }
    val kedua: @Composable (Modifier) -> Unit = { m -> Tombol(if (s is StatusPembaruan.Mengunduh) "Sembunyikan" else "Nanti", m, W.BiruMuda, W.Tua, Inter, nanti) }
    // Di layar pendek tombolnya bersebelahan supaya catatannya tetap terbaca.
    when {
        s is StatusPembaruan.Mengunduh -> kedua(Modifier.fillMaxWidth())
        pendek -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { kedua(Modifier.weight(1f)); utama(Modifier.weight(1f)) }
        else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { utama(Modifier.fillMaxWidth()); kedua(Modifier.fillMaxWidth()) }
    }
}

/** "Kalimat satu. Kalimat dua." menjadi dua butir; titik di dalam angka versi bukan akhir kalimat. */
fun butirCatatan(t: String) = t.split(Regex("(?<=\\.)\\s+|\\n+")).map { it.trim().removeSuffix(".") }.filter { it.isNotEmpty() }

/** Dialog punya ukuran hurufnya sendiri; disamakan dengan layarnya supaya batas pembesaran huruf tetap berlaku. */
@Composable
fun Tengah(tutup: () -> Unit, isi: @Composable () -> Unit) {
    val d = LocalDensity.current; val tinggi = Jendela.current.height
    // Lebarnya ditentukan di sini, bukan oleh tema HP yang bisa berbeda-beda.
    Dialog(tutup, DialogProperties(usePlatformDefaultWidth = false)) { CompositionLocalProvider(LocalDensity provides d) { Box(Modifier.padding(horizontal = 20.dp).widthIn(max = 420.dp).fillMaxWidth().heightIn(max = tinggi * .9f), Alignment.Center) { isi() } } }
}

@Composable
private fun Bulat(tambah: Boolean, uraian: String, tekan: () -> Unit) = Box(
    Modifier.size(54.dp).clip(CircleShape).background(W.BiruMuda).clickable(role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
) { Tanda(tambah, 18.dp, 2.5.dp) }

@Composable
fun LayarTerbuka(kunci: () -> Unit, atur: () -> Unit) = Layar(W.Kabut, bawah = { DuaTombol({ Tombol("Pengaturan", it, W.BiruMuda, W.Tua, Inter, atur) }, { Tombol("Kunci untuk anak", it, huruf = Inter, tekan = kunci) }) }) {
    Spacer(Modifier.weight(1f))
    Ahmad(minOf(150.dp, Jendela.current.height * .25f), Modifier.align(Alignment.CenterHorizontally), W.BiruMuda)
    Tulis("Naqsya sedang ditutup", 26, Modifier.fillMaxWidth(), tebal = 600, huruf = Inter, rata = TextAlign.Center)
    Tulis("Semua aplikasi bisa dipakai. Kunci lagi sebelum HP diberikan kepada anak.", 16, Modifier.fillMaxWidth(), tebal = 400, huruf = Inter, rata = TextAlign.Center, baris = 1.5)
    Spacer(Modifier.weight(1f))
}

/** Angka dan satuannya tidak terpisah baris. */
private fun rapat(t: String) = t.replace(Regex("(?<=\\d) "), "\u00A0")

@Composable
private fun Lencana(t: String) = Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFEAF1F6)).padding(9.dp, 5.dp)) { Tulis(t, 14, tebal = 600, huruf = Inter, maks = 1) }

/**
 * Sesudah PIN, sebelum mengaji lagi: orang tua diajak menimbang dulu. Ditanyakan sebelum mengaji, supaya anak
 * tidak kecewa sudah mengaji tetapi HP-nya tidak jadi diberikan.
 */
@Composable
fun LayarYakin(batas: Int, isiUlang: Int, terpakai: Long, cukup: () -> Unit, tetap: () -> Unit) {
    val kini = (isiUlang + 1).coerceAtMost(2); val tambah = lamaTeks(jatahMenit(batas, kini))
    Layar(W.Kabut, 10.dp, bawah = { DuaTombol({ Tombol("Cukup untuk hari ini", it, huruf = Inter, tekan = cukup) }, { Tombol("Tetap berikan $tambah", it, W.BiruMuda, W.Tua, Inter, tetap) }, keduaDiKiri = true) }) {
        Spacer(Modifier.weight(1f))
        if (!layarPendek) Ahmad(minOf(124.dp, Jendela.current.height * .18f), Modifier.align(Alignment.CenterHorizontally), W.Langit)
        Tulis("Yakin memberikan HP lagi?", 25, Modifier.fillMaxWidth().padding(top = 8.dp), tebal = 600, huruf = Inter, rata = TextAlign.Center, baris = 1.25)
        Column {
            Tulis("Hari ini anak sudah bermain ${rapat(lamaTeks((terpakai / MENIT.toDouble()).roundToInt().coerceAtLeast(1)))}.", 16, Modifier.fillMaxWidth(), W.Redup, 400, Inter, TextAlign.Center, baris = 1.45)
            Tulis("Mengaji lagi menambah ${rapat(tambah)}.", 16, Modifier.fillMaxWidth(), W.Redup, 400, Inter, TextAlign.Center, baris = 1.45)
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
            // Tinggi tetap, sehingga ketiganya sejajar walau hurufnya mengecil supaya muat.
            val (tinggiJudul, tinggiKet) = with(LocalDensity.current) { 25.sp.toDp() to 20.sp.toDp() }
            for (i in 0..2) Column(
                Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (i == kini) Color(0xFFFFE08A) else if (i < kini) Color(0xFFE3EBF1) else W.Putih).padding(6.dp, 13.dp),
                Arrangement.spacedBy(1.dp), Alignment.CenterHorizontally,
            ) {
                TulisKata(lamaTeks(jatahMenit(batas, i)), 18, Modifier.fillMaxWidth().height(tinggiJudul), warna = if (i < kini) W.Redup else W.Tua, huruf = Inter, sebaris = true)
                TulisKata(if (i < kini) "sudah" else if (i == kini) "sekarang" else "berikutnya", 14, Modifier.fillMaxWidth().height(tinggiKet), warna = if (i == kini) W.Tua else W.Redup, tebal = 500, huruf = Inter, sebaris = true)
            }
        }
        Tulis("Besok kembali ${lamaTeks(batas)}.", 14, Modifier.fillMaxWidth().padding(top = 4.dp), W.Redup, 400, Inter, TextAlign.Center, baris = 1.4)
        Spacer(Modifier.weight(1f))
    }
}

@Composable
fun LayarSambutan(lanjut: () -> Unit) = Layar(W.Langit, bawah = { Tombol("Mulai", Modifier.fillMaxWidth(), tekan = lanjut) }) {
    Spacer(Modifier.weight(1f))
    AhmadPembuka(Modifier.width(minOf(190.dp, Jendela.current.height * .25f)).align(Alignment.CenterHorizontally))
    TulisKata("Assalamu'alaikum,\nsaya Ahmad", 31, Modifier.fillMaxWidth(), baris = 1.15)
    Tulis("Di Naqsya, anak mengaji dulu, baru bermain. Ayah atau Ibu yang memilih aplikasinya dan menentukan waktunya.", 18, Modifier.fillMaxWidth(), rata = TextAlign.Center, baris = 1.4)
    Spacer(Modifier.weight(1f))
}
