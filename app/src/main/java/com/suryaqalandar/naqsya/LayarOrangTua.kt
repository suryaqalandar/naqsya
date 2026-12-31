package com.suryaqalandar.naqsya

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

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

@Composable
private fun Saklar(nama: String, ket: String, nyala: Boolean, ikon: Mainan? = null, ganti: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(nyala, role = Role.Switch, onValueChange = ganti).heightIn(min = 68.dp).padding(vertical = 8.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    if (ikon != null) androidx.compose.foundation.Image(ikon.ikon, null, Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)))
    Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
        Tulis(nama, 16, huruf = Inter)
        if (ket.isNotEmpty()) Tulis(ket, 14, baris = 1.4, tebal = 400, huruf = Inter, warna = W.Redup)
    }
    Box(Modifier.size(50.dp, 30.dp).clip(CircleShape).background(if (nyala) W.Hijau else Color(0xFF7E93A5)).padding(3.dp), if (nyala) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(W.Putih))
    }
}

@Composable
private fun Kotak(judul: String, isi: @Composable ColumnScope.() -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Tulis(judul, 18, tebal = 600, huruf = Inter)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.Putih).padding(16.dp, 6.dp), content = isi)
}

@Composable
private fun Pemisah() = Box(Modifier.fillMaxWidth().height(1.dp).background(W.Kabut))

fun lamaTeks(menit: Int): String = listOfNotNull(
    (menit / 60).takeIf { it > 0 }?.let { "$it jam" }, (menit % 60).takeIf { it > 0 }?.let { "$it menit" },
).joinToString(" ")

@Composable
fun LayarPengaturan(
    a: Pengaturan, semua: List<Mainan>, terkunci: Boolean, menjaga: Boolean, admin: Boolean,
    ubah: (Pengaturan) -> Unit, iklan: Boolean, ubahIklan: (Boolean) -> Unit, izin: () -> Unit, gantiPin: () -> Unit, keluar: () -> Unit, copot: () -> Unit, kunciCopot: (Boolean) -> Unit, pembaruan: @Composable () -> Unit = {}, selesai: () -> Unit,
) = Layar(W.Kabut, 26.dp, bawah = { Tombol(if (terkunci) "Kembali ke layar anak" else "Kunci untuk anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = selesai) }) {
    Tulis("Pengaturan", 26, tebal = 600, huruf = Inter)
    if (terkunci) Tombol("Keluar dari Naqsya", Modifier.fillMaxWidth(), W.BiruMuda, W.Merah, Inter, keluar)
    if (!menjaga) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFE9AE)).padding(16.dp), Arrangement.spacedBy(10.dp)) {
        Tulis("Izin belum lengkap", 16, tebal = 600, huruf = Inter)
        Tulis("Tanpa izin ini, anak masih bisa keluar dan membuka aplikasi lain.", 15, tebal = 400, huruf = Inter, baris = 1.45)
        Tombol("Lengkapi izin", Modifier.fillMaxWidth(), huruf = Inter, tekan = izin)
    }
    Kotak("Waktu bermain") {
        Tulis(if (a.wajibMengaji) "Jatah setiap selesai mengaji" else "Jatah setiap hari", 15, Modifier.fillMaxWidth().padding(top = 10.dp), W.Redup, 400, Inter, TextAlign.Center)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Bulat(false, "Kurangi waktu") { ubah(a.copy(batasMenit = waktuSebelum(a.batasMenit))) }
            Tulis(lamaTeks(a.batasMenit), 26, tebal = 600, huruf = Inter)
            Bulat(true, "Tambah waktu") { ubah(a.copy(batasMenit = waktuSesudah(a.batasMenit))) }
        }
        Tulis("Kalau habis, layar mati. Ingin bermain lagi, mengaji lagi. PIN Anda diminta sebelum dan sesudahnya.", 14, Modifier.fillMaxWidth().padding(bottom = 12.dp), W.Redup, 400, Inter, TextAlign.Center, baris = 1.4)
    }
    Kotak("Aturan") {
        Saklar("Mengaji dulu", "Didampingi dan disetujui orang tua sebelum bermain", a.wajibMengaji) { ubah(a.copy(wajibMengaji = it)) }
        Pemisah()
        Saklar("Peringatan waktu", "10, 5, dan 1 menit sebelum habis", a.ingatkan) { ubah(a.copy(ingatkan = it)) }
        Pemisah()
        Saklar("Tolak iklan", "Iklan dan situs dewasa disaring selama HP dikunci untuk anak", a.tolakIklan && iklan, ganti = ubahIklan)
        Pemisah()
        Saklar("Copot harus dengan PIN", "Izin ini juga dipakai untuk mematikan layar saat waktu habis", admin, ganti = kunciCopot)
    }
    Kotak("Aplikasi yang diizinkan") {
        // HP orang tua bisa berisi ratusan aplikasi; daftar dipendekkan supaya tombol di bawahnya mudah dicapai.
        var buka by remember { mutableStateOf(false) }
        var tanya by remember { mutableStateOf<Mainan?>(null) }
        val pendek = semua.size > 8 && !buka
        val tampil = if (pendek) semua.filterIndexed { i, m -> i < 6 || m.paket in a.izin } else semua
        tampil.forEachIndexed { i, m -> if (i > 0) Pemisah(); Saklar(m.nama, if (m.bahaya != null) "Isinya tidak bisa disaring" else "", m.paket in a.izin, m) { ya -> if (ya && m.bahaya != null) tanya = m else ubah(a.copy(izin = if (ya) a.izin + m.paket else a.izin - m.paket)) } }
        tanya?.let { m ->
            Dialog({ tanya = null }) { PeringatanAplikasi(m, { tanya = null }) { tanya = null; ubah(a.copy(izin = a.izin + m.paket)) } }
        }
        if (pendek) { Pemisah(); Tombol("Tampilkan semua (${semua.size})", Modifier.fillMaxWidth(), Color.Transparent, W.Biru, Inter) { buka = true } }
        if (semua.isEmpty()) Tulis("Belum ada aplikasi lain di HP ini.", 15, Modifier.padding(vertical = 12.dp), huruf = Inter)
    }
    Tombol("Ganti PIN", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, gantiPin)
    pembaruan()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Tombol("Copot Naqsya dari HP ini", Modifier.fillMaxWidth(), Color.Transparent, W.Merah, Inter, copot)
        Tulis("PIN diminta sekali lagi. PIN dan catatan belajar di Naqsya ikut terhapus; aplikasi lain tidak berubah.", 14, Modifier.fillMaxWidth(), W.Redup, 400, Inter, TextAlign.Center, baris = 1.4)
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

/** Versi terpasang dan satu tombol yang mengikuti keadaannya: cek, unduh, lalu pasang. */
@Composable
fun KotakPembaruan(versi: String, s: StatusPembaruan, cek: () -> Unit, unduh: (Rilis) -> Unit, pasang: () -> Unit) = Kotak("Pembaruan") {
    Column(Modifier.padding(vertical = 10.dp), Arrangement.spacedBy(10.dp)) {
        Tulis("Versi $versi", 16, huruf = Inter)
        val ket = when (s) {
            StatusPembaruan.Diam -> "Internet hanya dipakai saat tombol ini ditekan."
            StatusPembaruan.Memeriksa -> "Memeriksa…"
            StatusPembaruan.Terbaru -> "Ini sudah versi terbaru."
            is StatusPembaruan.Ada -> "Ada versi ${s.rilis.versi}." + s.rilis.catatan.let { if (it.isEmpty()) "" else "\n$it" }
            is StatusPembaruan.Mengunduh -> "Mengunduh versi ${s.versi}: ${s.persen}%"
            is StatusPembaruan.Siap -> "Versi ${s.versi} siap dipasang. PIN dan catatan belajar tetap ada."
            is StatusPembaruan.Gagal -> s.pesan
        }
        Tulis(ket, 14, warna = if (s is StatusPembaruan.Gagal) W.Merah else W.Redup, tebal = 400, huruf = Inter, baris = 1.4, maks = 8)
        if (s is StatusPembaruan.Mengunduh) Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(W.BiruMuda)) {
            Box(Modifier.fillMaxWidth(s.persen / 100f).fillMaxHeight().background(W.Hijau))
        }
        when (s) {
            is StatusPembaruan.Ada -> Tombol("Unduh" + if (s.rilis.ukuran > 0) " (${ukuranTeks(s.rilis.ukuran)})" else "", Modifier.fillMaxWidth(), huruf = Inter) { unduh(s.rilis) }
            is StatusPembaruan.Siap -> Tombol("Pasang", Modifier.fillMaxWidth(), huruf = Inter, tekan = pasang)
            StatusPembaruan.Memeriksa, is StatusPembaruan.Mengunduh -> Unit
            else -> Tombol("Cek pembaruan", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, cek)
        }
    }
}

@Composable
private fun Bulat(tambah: Boolean, uraian: String, tekan: () -> Unit) = Box(
    Modifier.size(52.dp).clip(CircleShape).background(W.BiruMuda).clickable(role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
) { Tanda(tambah, 18.dp, 2.5.dp) }

@Composable
fun LayarTerbuka(kunci: () -> Unit, atur: () -> Unit) = Layar(W.Kabut, bawah = { DuaTombol({ Tombol("Pengaturan", it, W.BiruMuda, W.Tua, Inter, atur) }, { Tombol("Kunci untuk anak", it, huruf = Inter, tekan = kunci) }) }) {
    Spacer(Modifier.weight(1f))
    Ahmad(minOf(150.dp, Jendela.current.height * .25f), Modifier.align(Alignment.CenterHorizontally), W.BiruMuda)
    Tulis("Naqsya sedang ditutup", 26, Modifier.fillMaxWidth(), tebal = 600, huruf = Inter, rata = TextAlign.Center)
    Tulis("Semua aplikasi bisa dipakai. Kunci lagi sebelum HP diberikan kepada anak.", 16, Modifier.fillMaxWidth(), tebal = 400, huruf = Inter, rata = TextAlign.Center, baris = 1.5)
    Spacer(Modifier.weight(1f))
}

@Composable
fun LayarSambutan(lanjut: () -> Unit) = Layar(W.Langit, bawah = { Tombol("Mulai", Modifier.fillMaxWidth(), tekan = lanjut) }) {
    Spacer(Modifier.weight(1f))
    AhmadPembuka(Modifier.width(minOf(190.dp, Jendela.current.height * .25f)).align(Alignment.CenterHorizontally))
    TulisKata("Assalamu'alaikum,\nsaya Ahmad", 31, Modifier.fillMaxWidth(), baris = 1.15)
    Tulis("Di Naqsya, anak mengaji dulu, baru bermain. Ayah atau Ibu yang memilih aplikasinya dan menentukan waktunya.", 18, Modifier.fillMaxWidth(), rata = TextAlign.Center, baris = 1.4)
    Spacer(Modifier.weight(1f))
}
