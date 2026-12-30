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
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** Papan angka. [periksa] mengembalikan pesan kesalahan, atau null bila diterima. */
@Composable
fun LayarPin(
    judul: String, panjang: Int = 4, ket: String? = null,
    lupa: (() -> Unit)? = null, batal: (() -> Unit)? = null, periksa: (String) -> String?,
) = Layar(W.Kabut) {
    var isi by remember(judul) { mutableStateOf("") }
    var salah by remember(judul) { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) {
        Tulis(judul, 25, tebal = 600, huruf = Inter, rata = TextAlign.Center)
        Row(Modifier.semantics { contentDescription = "${isi.length} dari $panjang angka terisi" }, Arrangement.spacedBy(if (panjang > 4) 12.dp else 20.dp)) {
            repeat(panjang) { Box(Modifier.size(18.dp).clip(CircleShape).background(if (it < isi.length) W.Tua else Color.Transparent).border(2.dp, W.Tua, CircleShape)) }
        }
        Tulis(salah ?: ket ?: "", 15, Modifier.heightIn(min = 40.dp), if (salah != null) W.Merah else W.Redup, 400, Inter, TextAlign.Center)
    }
    Spacer(Modifier.weight(1f))
    Column(Modifier.align(Alignment.CenterHorizontally), Arrangement.spacedBy(16.dp)) {
        listOf("123", "456", "789", "-0<").forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                baris.forEach { k ->
                    val angka = k.isDigit()
                    val label = when (k) { '-' -> if (batal != null) "Batal" else ""; '<' -> "Hapus"; else -> k.toString() }
                    Box(
                        Modifier.size(80.dp).clip(CircleShape).background(if (angka) W.Putih else Color.Transparent)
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
                    ) { Tulis(label, if (angka) 29 else 16, huruf = Inter) }
                }
            }
        }
    }
    Spacer(Modifier.weight(1f))
    if (lupa != null) Tombol("Lupa PIN", Modifier.fillMaxWidth(), Color.Transparent, W.Biru, Inter, lupa)
}

@Composable
fun LayarKode(kode: String, lanjut: () -> Unit) = Layar(W.Kabut) {
    Tulis("Simpan kode pemulihan", 26, tebal = 600, huruf = Inter)
    Tulis("Dipakai bila Anda lupa PIN. Kode ini hanya tampil sekali. Tulis di kertas dan simpan di tempat yang tidak dijangkau anak.", 16, huruf = Inter, tebal = 400, baris = 1.5)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.Putih).padding(24.dp), Alignment.Center) {
        Tulis(kode.chunked(4).joinToString("  "), 34, huruf = Inter, tebal = 600)
    }
    Tulis("Tanpa PIN atau kode ini, pengaturan dan tombol keluar tidak bisa dibuka.", 15, huruf = Inter, tebal = 400, warna = W.Redup, baris = 1.5)
    Spacer(Modifier.weight(1f))
    Tombol("Sudah saya tulis", Modifier.fillMaxWidth(), huruf = Inter, tekan = lanjut)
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
) = Layar(W.Kabut, 26.dp) {
    Tulis("Pengaturan", 26, tebal = 600, huruf = Inter)
    if (terkunci) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Tombol("Kembali ke layar anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = selesai)
        Tombol("Keluar dari Naqsya", Modifier.fillMaxWidth(), W.BiruMuda, W.Merah, Inter, keluar)
    }
    if (!menjaga) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFE9AE)).padding(16.dp), Arrangement.spacedBy(10.dp)) {
        Tulis("Play Store belum ditolak", 16, tebal = 600, huruf = Inter)
        Tulis("Berikan satu izin supaya Naqsya tahu saat anak membuka aplikasi yang tidak diizinkan.", 15, tebal = 400, huruf = Inter, baris = 1.45)
        Tombol("Beri izin", Modifier.fillMaxWidth(), huruf = Inter, tekan = izin)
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Tombol("Ganti PIN", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, gantiPin)
        if (!terkunci) Tombol("Kunci untuk anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = selesai)
    }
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

/** Satu-satunya izin saat pemasangan. Bantuan setelan terbatas baru muncul bila percobaan pertama belum berhasil. */
@Composable
fun LayarIzin(dicoba: Boolean, beri: () -> Unit, info: () -> Unit, lanjut: () -> Unit) = Layar(W.Kabut, 16.dp) {
    Tulis("Satu izin lagi", 26, tebal = 600, huruf = Inter)
    Tulis("Supaya Play Store dan aplikasi yang tidak Anda pilih bisa ditolak.", 16, tebal = 400, huruf = Inter, baris = 1.5)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        listOf("Tekan tombol di bawah.", "Bila yang muncul daftar aplikasi, pilih Naqsya.", "Nyalakan sakelarnya.").forEachIndexed { i, t ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(W.BiruMuda), Alignment.Center) { Tulis("${i + 1}", 15, tebal = 600, huruf = Inter, baris = 1.0) }
                Tulis(t, 16, Modifier.weight(1f), tebal = 400, huruf = Inter, baris = 1.35)
            }
        }
    }
    if (dicoba) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFE9AE)).padding(16.dp), Arrangement.spacedBy(10.dp)) {
        Tulis("Sakelarnya abu-abu?", 16, tebal = 600, huruf = Inter)
        Tulis("Buka Info aplikasi, ketuk titik tiga di kanan atas, pilih Izinkan setelan terbatas. Lalu kembali ke sini dan coba lagi.", 15, tebal = 400, huruf = Inter, baris = 1.45)
        Tombol("Buka Info aplikasi", Modifier.fillMaxWidth(), W.Putih, W.Tua, Inter, info)
    }
    Spacer(Modifier.weight(1f))
    Tombol("Beri izin", Modifier.fillMaxWidth(), huruf = Inter, tekan = beri)
    Tombol("Nanti saja", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, lanjut)
}

/** Satu izin yang dibutuhkan. [nyala] null berarti HP tidak memberi tahu keadaannya. */
data class Syarat(val judul: String, val ket: String, val nyala: Boolean?, val wajib: Boolean, val setelan: android.content.Intent)

/** Khusus Xiaomi, Redmi, dan POCO: Naqsya tidak menjadi layar utama, jadi perlu izin untuk muncul kembali. */
@Composable
fun LayarIzinXiaomi(syarat: List<Syarat>, buka: (android.content.Intent) -> Unit, info: () -> Unit, batal: () -> Unit, kunci: () -> Unit) = Layar(W.Kabut, 14.dp) {
    Tulis("Izin untuk HP Xiaomi", 26, tebal = 600, huruf = Inter)
    Tulis("Cukup sekali. Dengan izin ini, layar utama bawaan HP tidak perlu diganti.", 16, tebal = 400, huruf = Inter, baris = 1.5)
    syarat.forEach { x ->
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Tulis(x.judul, 16, Modifier.weight(1f), tebal = 600, huruf = Inter)
                Tulis(when { x.nyala == true -> "Menyala"; x.nyala == null -> "Periksa"; x.wajib -> "Belum"; else -> "Disarankan" }, 14, warna = if (x.nyala == true) W.Hijau else if (x.nyala == false && x.wajib) W.Merah else W.Redup, tebal = 600, huruf = Inter)
            }
            if (x.nyala != true) {
                Tulis(x.ket, 14, warna = W.Redup, tebal = 400, huruf = Inter, baris = 1.4)
                Tombol("Buka setelan", Modifier.fillMaxWidth().semantics { contentDescription = "Buka setelan ${x.judul}" }, W.BiruMuda, W.Tua, Inter) { buka(x.setelan) }
            }
        }
    }
    val lengkap = syarat.none { it.wajib && it.nyala == false }
    if (!lengkap) {
        Tulis("Kalau sakelarnya abu-abu: buka Info aplikasi, ketuk titik tiga di kanan atas, lalu pilih Izinkan setelan terbatas.", 14, warna = W.Redup, tebal = 400, huruf = Inter, baris = 1.4)
        Tombol("Buka Info aplikasi", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, info)
    }
    Spacer(Modifier.height(4.dp))
    if (lengkap) Tombol("Kunci untuk anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = kunci)
    Tombol("Nanti saja", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, batal)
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
            is StatusPembaruan.Ada -> Tombol("Unduh" + if (s.rilis.ukuran > 0) " (${(s.rilis.ukuran + 999_999) / 1_000_000} MB)" else "", Modifier.fillMaxWidth(), huruf = Inter) { unduh(s.rilis) }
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
fun LayarTerbuka(kunci: () -> Unit, atur: () -> Unit) = Layar(W.Kabut) {
    Spacer(Modifier.weight(1f))
    Ahmad(150.dp, Modifier.align(Alignment.CenterHorizontally), W.BiruMuda)
    Tulis("Naqsya sedang ditutup", 26, Modifier.fillMaxWidth(), tebal = 600, huruf = Inter, rata = TextAlign.Center)
    Tulis("Semua aplikasi bisa dipakai. Kunci lagi sebelum HP diberikan kepada anak.", 16, Modifier.fillMaxWidth(), tebal = 400, huruf = Inter, rata = TextAlign.Center, baris = 1.5)
    Spacer(Modifier.weight(1f))
    Tombol("Pengaturan", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, atur)
    Tombol("Kunci untuk anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = kunci)
}

@Composable
fun LayarSambutan(lanjut: () -> Unit) = Layar(W.Langit) {
    Spacer(Modifier.weight(1f))
    AhmadPembuka(Modifier.width(190.dp).align(Alignment.CenterHorizontally))
    Tulis("Assalamu'alaikum,\nsaya Ahmad", 31, Modifier.fillMaxWidth(), tebal = 600, rata = TextAlign.Center, baris = 1.15)
    Tulis("Di Naqsya, anak mengaji dulu, baru bermain. Ayah atau Ibu yang memilih aplikasinya dan menentukan waktunya.", 18, Modifier.fillMaxWidth(), rata = TextAlign.Center, baris = 1.4)
    Spacer(Modifier.weight(1f))
    Tombol("Mulai", Modifier.fillMaxWidth(), tekan = lanjut)
}
