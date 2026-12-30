package com.suryaqalandar.naqsya

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Papan angka. [periksa] mengembalikan pesan kesalahan, atau null bila diterima. */
@Composable
fun LayarPin(
    judul: String, panjang: Int = 4, ket: String? = null, tunggu: () -> Long = { 0 },
    lupa: (() -> Unit)? = null, batal: (() -> Unit)? = null, periksa: (String) -> String?,
) = Layar(W.Kabut) {
    var isi by remember(judul) { mutableStateOf("") }
    var salah by remember(judul) { mutableStateOf<String?>(null) }
    var sisa by remember { mutableLongStateOf(tunggu()) }
    LaunchedEffect(Unit) { while (true) { sisa = tunggu(); delay(500) } }
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) {
        Tulis(judul, 25, tebal = 600, huruf = Inter, rata = TextAlign.Center)
        Row(Modifier.semantics { contentDescription = "${isi.length} dari $panjang angka terisi" }, Arrangement.spacedBy(if (panjang > 4) 12.dp else 20.dp)) {
            repeat(panjang) { Box(Modifier.size(18.dp).clip(CircleShape).background(if (it < isi.length) W.Tua else Color.Transparent).border(2.dp, W.Tua, CircleShape)) }
        }
        val teks = if (sisa > 0) "Terlalu banyak salah. Coba lagi dalam ${(sisa + 999) / 1000} detik." else salah ?: ket ?: ""
        Tulis(teks, 15, Modifier.heightIn(min = 40.dp), if (sisa > 0 || salah != null) W.Merah else W.Redup, 400, Inter, TextAlign.Center)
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
                                    else -> if (sisa <= 0 && isi.length < panjang) {
                                        isi += k; salah = null
                                        if (isi.length == panjang) { val p = periksa(isi); isi = ""; salah = p; sisa = tunggu() }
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
    Tulis("Simpan kode pemulihan ini", 26, tebal = 600, huruf = Inter)
    Tulis("Dipakai bila Anda lupa PIN. Kode ini hanya tampil sekali. Tulis di kertas dan simpan di tempat yang tidak dijangkau anak.", 16, huruf = Inter, tebal = 400, baris = 1.5)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.Putih).padding(24.dp), Alignment.Center) {
        Tulis(kode.chunked(4).joinToString("  "), 34, huruf = Inter, tebal = 600)
    }
    Tulis("Bila PIN dan kode ini hilang, HP anak hanya bisa dibuka dengan reset pabrik.", 15, huruf = Inter, tebal = 400, warna = W.Redup, baris = 1.5)
    Spacer(Modifier.weight(1f))
    Tombol("Sudah saya tulis", Modifier.fillMaxWidth(), huruf = Inter, tekan = lanjut)
}

@Composable
fun LayarMenu(
    menunggu: Boolean, halaman: String, adaRekaman: Boolean, bolehTambah: Boolean, putar: () -> Unit, setuju: () -> Unit, ulang: () -> Unit,
    tambah: () -> Unit, atur: () -> Unit, tutup: () -> Unit, keluar: () -> Unit,
) = Layar(W.Kabut) {
    Tulis("Menu orang tua", 26, tebal = 600, huruf = Inter)
    if (menunggu) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Tulis("Bacaan hari ini", 17, tebal = 600, huruf = Inter)
                Tulis(halaman, 15, tebal = 400, huruf = Inter, warna = W.Redup)
            }
            if (adaRekaman) Tombol("Putar", huruf = Inter, tekan = putar)
        }
        Tombol("Setujui bacaan", Modifier.fillMaxWidth(), W.Hijau, huruf = Inter, tekan = setuju)
        Tombol("Minta baca lagi", Modifier.fillMaxWidth(), W.Putih, W.Tua, Inter, ulang)
    }
    Spacer(Modifier.weight(1f))
    if (bolehTambah) Tombol("Tambah waktu 15 menit", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, tambah)
    Tombol("Pengaturan", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, atur)
    Tombol("Tutup Naqsya", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, keluar)
    Tombol("Kembali ke layar anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = tutup)
}

@Composable
private fun Saklar(nama: String, ket: String, nyala: Boolean, ikon: Mainan? = null, ganti: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(nyala, role = Role.Switch, onValueChange = ganti).heightIn(min = 68.dp).padding(vertical = 8.dp),
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    if (ikon != null) androidx.compose.foundation.Image(ikon.ikon, null, Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)))
    Column(Modifier.weight(1f)) {
        Tulis(nama, 16, huruf = Inter)
        if (ket.isNotEmpty()) Tulis(ket, 14, tebal = 400, huruf = Inter, warna = W.Redup)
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
private fun Nomor(label: String, nilai: String, ubah: (String) -> Unit) = Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
    Tulis(label, 14, tebal = 400, huruf = Inter, warna = W.Redup)
    BasicTextField(
        nilai, { t -> ubah(t.filter { it.isDigit() || it == '+' }.take(16)) },
        Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(top = 8.dp).semantics { contentDescription = label },
        textStyle = TextStyle(fontFamily = Inter, fontSize = 18.sp, color = W.Tua), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        decorationBox = { d -> Box { if (nilai.isEmpty()) Tulis("Ketuk untuk mengisi", 18, tebal = 400, huruf = Inter, warna = W.Redup); d() } },
    )
}

fun lamaTeks(menit: Int): String = listOfNotNull(
    (menit / 60).takeIf { it > 0 }?.let { "$it jam" }, (menit % 60).takeIf { it > 0 }?.let { "$it menit" },
).joinToString(" ")

@Composable
fun LayarPengaturan(
    a: Pengaturan, semua: List<Mainan>, terkunci: Boolean, bisaLepas: Boolean, pengelola: Boolean, bacaan: Halaman,
    ubah: (Pengaturan) -> Unit, pindah: (Int, Int) -> Unit, izin: () -> Unit, gantiPin: () -> Unit, lepas: () -> Unit, selesai: () -> Unit,
) = Layar(W.Kabut, 26.dp) {
    var yakin by remember { mutableStateOf(false) }
    Tulis("Pengaturan", 28, tebal = 600, huruf = Inter)
    if (!terkunci) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFE9AE)).padding(16.dp), Arrangement.spacedBy(10.dp)) {
        Tulis("HP belum terkunci", 16, tebal = 600, huruf = Inter)
        Tulis("Anak masih bisa keluar dari Naqsya. Berikan dua izin dulu supaya ia selalu dikembalikan ke sini.", 15, tebal = 400, huruf = Inter, baris = 1.45)
        Tombol("Aktifkan penguncian", Modifier.fillMaxWidth(), huruf = Inter, tekan = izin)
    }
    Kotak("Waktu bermain per hari") {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Bulat("−", "Kurangi 15 menit") { ubah(a.copy(batasMenit = (a.batasMenit - 15).coerceAtLeast(15))) }
            Tulis(lamaTeks(a.batasMenit), 22, tebal = 600, huruf = Inter)
            Bulat("+", "Tambah 15 menit") { ubah(a.copy(batasMenit = (a.batasMenit + 15).coerceAtMost(240))) }
        }
    }
    Kotak("Aturan") {
        Saklar("Mengaji dulu", "Sebelum HP bisa dipakai bermain", a.wajibMengaji) { ubah(a.copy(wajibMengaji = it)) }
        Saklar("Peringatan waktu", "10 dan 5 menit sebelum habis", a.ingatkan) { ubah(a.copy(ingatkan = it)) }
    }
    Kotak("Bacaan anak sekarang") {
        Tangga("Jilid ${bacaan.jilid}", "jilid", { pindah(bacaan.jilid - 1, 1) }, { pindah(bacaan.jilid + 1, 1) })
        Tangga("Halaman ${bacaan.nomor}", "halaman", { pindah(bacaan.jilid, bacaan.nomor - 1) }, { pindah(bacaan.jilid, bacaan.nomor + 1) })
        Tulis(bacaan.judul, 14, Modifier.fillMaxWidth().padding(bottom = 10.dp), W.Redup, 400, Inter, TextAlign.Center)
    }
    Kotak("Nomor yang bisa ditelepon anak") {
        Nomor("Nomor Ayah", a.telponAyah) { ubah(a.copy(telponAyah = it)) }
        Nomor("Nomor Ibu", a.telponIbu) { ubah(a.copy(telponIbu = it)) }
    }
    Kotak("Aplikasi yang diizinkan") {
        semua.forEach { m -> Saklar(m.nama, "", m.paket in a.izin, m) { ya -> ubah(a.copy(izin = if (ya) a.izin + m.paket else a.izin - m.paket)) } }
        if (semua.isEmpty()) Tulis("Belum ada aplikasi lain di HP ini.", 15, Modifier.padding(vertical = 12.dp), huruf = Inter)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Tombol("Ganti PIN", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, gantiPin)
        if (terkunci && !pengelola) Tombol("Izin penguncian", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, izin)
        if (bisaLepas) {
            if (yakin) Tulis(if (pengelola) "Semua penguncian hilang dan Naqsya bisa dihapus. Mengunci penuh lagi perlu mereset HP." else "Naqsya tidak lagi menjaga HP ini dan bisa dihapus.", 15, tebal = 400, huruf = Inter, baris = 1.45)
            Tombol(if (yakin) "Ya, lepaskan" else "Lepas Naqsya dari HP ini", Modifier.fillMaxWidth(), if (yakin) W.Merah else W.Putih, if (yakin) W.Putih else W.Merah, Inter) { if (yakin) lepas() else yakin = true }
        }
        Tombol("Kunci untuk anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = selesai)
    }
}

@Composable
private fun Tangga(teks: String, apa: String, kurang: () -> Unit, lebih: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Bulat("−", "Kurangi $apa", kurang); Tulis(teks, 19, tebal = 600, huruf = Inter); Bulat("+", "Tambah $apa", lebih)
    }

@Composable
private fun Langkah(nomor: Int, judul: String, ket: String, sudah: Boolean, beri: () -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(W.Putih).padding(16.dp), Arrangement.spacedBy(10.dp),
) {
    Tulis("$nomor. $judul", 17, tebal = 600, huruf = Inter)
    Tulis(ket, 15, tebal = 400, huruf = Inter, warna = W.Redup, baris = 1.45)
    if (sudah) Tulis("Sudah diizinkan", 16, warna = W.Hijau, tebal = 600, huruf = Inter)
    else Tombol("Izinkan", Modifier.fillMaxWidth(), huruf = Inter, tekan = beri)
}

/** Izin untuk penguncian tanpa mereset HP. */
@Composable
fun LayarIzin(lihat: Boolean, atas: Boolean, layar: Boolean, beriLihat: () -> Unit, beriAtas: () -> Unit, beriLayar: () -> Unit, info: () -> Unit, lanjut: () -> Unit) = Layar(W.Kabut, 16.dp) {
    Tulis("Aktifkan penguncian", 26, tebal = 600, huruf = Inter)
    Tulis("Supaya anak tidak bisa meninggalkan Naqsya. Pilih Naqsya di daftar, lalu nyalakan izinnya.", 16, tebal = 400, huruf = Inter, baris = 1.45)
    Langkah(1, "Akses penggunaan", "Untuk mengetahui aplikasi apa yang sedang dibuka anak.", lihat, beriLihat)
    Langkah(2, "Tampil di atas aplikasi lain", "Untuk mengembalikan anak ke Naqsya saat ia keluar.", atas, beriAtas)
    Langkah(3, "Mematikan layar (boleh dilewati)", "Untuk mematikan layar saat waktu bermain habis.", layar, beriLayar)
    if (!(lihat && atas)) Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        Tulis("Muncul tulisan \"Setelan terbatas\"? Buka Info aplikasi, ketuk titik tiga di kanan atas, pilih Izinkan setelan terbatas, lalu ulangi.", 15, tebal = 400, huruf = Inter, warna = W.Redup, baris = 1.45)
        Tombol("Buka Info aplikasi", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, info)
    }
    Spacer(Modifier.weight(1f))
    Tombol(if (lihat && atas) "Lanjut" else "Nanti saja", Modifier.fillMaxWidth(), huruf = Inter, tekan = lanjut)
}

@Composable
private fun Bulat(t: String, uraian: String, tekan: () -> Unit) = Box(
    Modifier.size(52.dp).clip(CircleShape).background(W.BiruMuda).clickable(role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
) { Tulis(t, 27, huruf = Inter, baris = 1.0) }

@Composable
fun LayarTerbuka(kunci: () -> Unit, atur: () -> Unit) = Layar(W.Kabut) {
    Spacer(Modifier.weight(1f))
    Ahmad(Modifier.width(120.dp).align(Alignment.CenterHorizontally))
    Tulis("Naqsya sedang ditutup", 26, Modifier.fillMaxWidth(), tebal = 600, huruf = Inter, rata = TextAlign.Center)
    Tulis("Semua aplikasi bisa dipakai. Kunci lagi sebelum HP diberikan kepada anak.", 16, Modifier.fillMaxWidth(), tebal = 400, huruf = Inter, rata = TextAlign.Center, baris = 1.5)
    Spacer(Modifier.weight(1f))
    Tombol("Pengaturan", Modifier.fillMaxWidth(), W.BiruMuda, W.Tua, Inter, atur)
    Tombol("Kunci untuk anak", Modifier.fillMaxWidth(), huruf = Inter, tekan = kunci)
}

@Composable
fun LayarSambutan(lanjut: () -> Unit) = Layar(W.Langit) {
    Spacer(Modifier.weight(1f))
    Ahmad(Modifier.width(170.dp).align(Alignment.CenterHorizontally))
    Tulis("Assalamu'alaikum, saya Ahmad", 31, Modifier.fillMaxWidth(), tebal = 600, rata = TextAlign.Center, baris = 1.15)
    Tulis("Di Naqsya, anak mengaji dulu, baru bermain. Ayah atau Ibu yang memilih aplikasinya dan menentukan waktunya.", 18, Modifier.fillMaxWidth(), rata = TextAlign.Center, baris = 1.4)
    Spacer(Modifier.weight(1f))
    Tombol("Mulai", Modifier.fillMaxWidth(), tekan = lanjut)
}
