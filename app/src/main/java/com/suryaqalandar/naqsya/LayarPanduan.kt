package com.suryaqalandar.naqsya

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity

/** Yang akan dilihat orang tua di HP: daftar aplikasi bersakelar, daftar izin, atau pertanyaan dengan dua tombol. */
sealed interface Contoh {
    data class Sakelar(val halaman: String) : Contoh
    data class Daftar(val halaman: String, val baris: String, val pilih: String) : Contoh
    data class Pertanyaan(val isi: String, val tidak: String, val ya: String) : Contoh
}

/** Langkah pemasangan: satu izin, satu alasan, satu gambar, satu tombol. Yang tidak [wajib] boleh dilewati. */
enum class Langkah(val judul: String, val alasan: String, val contoh: Contoh, val wajib: Boolean) {
    PENGGUNAAN("Kenali aplikasi yang dibuka", "Supaya Naqsya bisa menolak aplikasi yang tidak Anda pilih.", Contoh.Sakelar("Akses penggunaan"), true),
    DI_ATAS("Kembali saat Home ditekan", "Supaya anak tidak keluar dari Naqsya tanpa PIN Anda.", Contoh.Sakelar("Tampil di atas aplikasi lain"), true),
    /** Hanya di HP yang punya halaman izin sendiri untuk ini. */
    MUNCUL("Kembali lebih cepat", "Supaya HP ini tidak menahan Naqsya saat hendak tampil lagi.", Contoh.Daftar("Izin lainnya", "Buka jendela baru dari latar belakang", "Selalu izinkan"), true),
    /** HP lain yang ketahuan menahan Naqsya; letak izinnya berbeda-beda. */
    TERTAHAN("Kembali lebih cepat", "HP ini tadi menahan Naqsya saat hendak tampil lagi.", Contoh.Daftar("Info aplikasi", "Izin", "Muncul dari latar belakang"), false),
    BATERAI("Tetap berjalan", "Supaya HP tidak menghentikan Naqsya saat anak bermain.", Contoh.Pertanyaan("Izinkan Naqsya berjalan di latar belakang?", "Tolak", "Izinkan"), false),
    MULAI("Terkunci lagi sesudah HP dinyalakan", "Supaya Naqsya langsung berjalan setelah HP dimulai ulang.", Contoh.Sakelar("Mulai otomatis"), false),
    COPOT("Hanya Anda yang bisa mencopot", "Supaya layar bisa mati saat waktu habis, dan Naqsya tidak dicopot anak.", Contoh.Pertanyaan("Aktifkan aplikasi admin perangkat?", "Batal", "Aktifkan"), false),
    IKLAN("Tolak iklan", "Supaya iklan dan situs dewasa disaring selama anak bermain.", Contoh.Pertanyaan("Permintaan sambungan dari Naqsya", "Batal", "OK"), false),
}

/** Satu izin per layar. Setelah izinnya menyala, layar ini maju sendiri ke langkah berikutnya. */
@Composable
fun LayarPanduan(ke: Int, dari: Int, l: Langkah, dicoba: Boolean, buka: () -> Unit, info: () -> Unit, lewati: () -> Unit) = Layar(W.Kabut, 16.dp, bawah = {
    DuaTombol({ Tombol("Buka sekarang", it, huruf = Inter, tekan = buka) }, { Tombol(if (l.wajib) "Nanti saja" else "Lewati", it, Color.Transparent, W.Redup, Inter, lewati) }, keduaDiKiri = true)
}) {
    Row(Modifier.semantics { contentDescription = "Langkah $ke dari $dari" }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        repeat(dari) { Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (it < ke) W.Hijau else W.BiruMuda)) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Tulis("Langkah $ke dari $dari", 14, warna = W.Redup, tebal = 500, huruf = Inter)
        Tulis(l.judul, 25, tebal = 600, huruf = Inter, baris = 1.25)
        Tulis(l.alasan, 16, tebal = 400, huruf = Inter, baris = 1.45)
    }
    Tulis("Yang akan muncul di HP Anda", 14, Modifier.padding(top = 4.dp), W.Redup, 600, Inter)
    GambarHp(l.contoh)
    when (val c = l.contoh) {
        is Contoh.Sakelar -> { Petunjuk(1, "Ketuk Naqsya"); Petunjuk(2, "Nyalakan sakelarnya") }
        is Contoh.Daftar -> { Petunjuk(1, "Ketuk ${c.baris}"); Petunjuk(2, "Pilih ${c.pilih}") }
        is Contoh.Pertanyaan -> Petunjuk(1, "Ketuk ${c.ya}")
    }
    if (dicoba && l.contoh is Contoh.Sakelar) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFFFFE9AE)).padding(16.dp), Arrangement.spacedBy(10.dp)) {
        Tulis("Sakelarnya abu-abu?", 16, tebal = 600, huruf = Inter)
        Tulis("Buka Info aplikasi, ketuk titik tiga di kanan atas, lalu pilih Izinkan setelan terbatas. Sesudah itu coba lagi.", 15, tebal = 400, huruf = Inter, baris = 1.45)
        Tombol("Buka Info aplikasi", Modifier.fillMaxWidth(), W.Putih, W.Tua, Inter, info)
    }
}

@Composable
private fun Petunjuk(n: Int, t: String) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { Nomor(n); Tulis(t, 17, tebal = 600, huruf = Inter) }

@Composable
private fun Nomor(n: Int, m: Modifier = Modifier) = Box(m.size(28.dp).clip(CircleShape).background(W.Matahari), Alignment.Center) { Tulis("$n", 15, tebal = 600, huruf = Inter, baris = 1.0) }

/** Gambaran sederhana, bukan tiruan merek HP mana pun: hanya bagian yang perlu ditekan yang berwarna. */
@Composable
private fun GambarHp(c: Contoh) = Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).border(2.dp, W.BiruMuda, RoundedCornerShape(24.dp)).padding(16.dp), Arrangement.spacedBy(12.dp)) {
    val abu = Color(0xFFE3EAF0)
    @Composable fun Samar() = Row(Modifier.padding(horizontal = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(abu)); Box(Modifier.width(110.dp).height(10.dp).clip(CircleShape).background(abu)); Spacer(Modifier.weight(1f))
        Box(Modifier.size(42.dp, 24.dp).clip(CircleShape).background(abu))
    }
    when (c) {
        is Contoh.Sakelar -> {
            Tulis(c.halaman, 15, Modifier.padding(horizontal = 10.dp), W.Redup, 600, Inter)
            Samar()
            BoxWithConstraints { val sempit = maxWidth < 206.dp + with(LocalDensity.current) { 60.sp.toDp() }; Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFF6DC)).border(2.dp, W.Matahari, RoundedCornerShape(16.dp)).padding(10.dp), Arrangement.spacedBy(if (sempit) 6.dp else 10.dp), Alignment.CenterVertically) {
                if (!sempit) Image(painterResource(R.drawable.ikon), null, Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(W.Langit))
                Tulis("Naqsya", 16, tebal = 600, huruf = Inter); Nomor(1)
                Spacer(Modifier.weight(1f)); Nomor(2)
                Box(Modifier.size(46.dp, 27.dp).clip(CircleShape).background(W.Hijau).padding(3.dp), Alignment.CenterEnd) { Box(Modifier.size(21.dp).clip(CircleShape).background(W.Putih)) }
            } }
            Samar()
        }
        is Contoh.Daftar -> {
            Tulis(c.halaman, 15, Modifier.padding(horizontal = 10.dp), W.Redup, 600, Inter)
            Samar()
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFF6DC)).border(2.dp, W.Matahari, RoundedCornerShape(16.dp)).padding(12.dp, 10.dp), Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Tulis(c.baris, 16, Modifier.weight(1f), tebal = 600, huruf = Inter, baris = 1.35); Nomor(1) }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Tulis(c.pilih, 16, Modifier.weight(1f), W.Hijau, 600, Inter, baris = 1.35); Nomor(2) }
            }
        }
        is Contoh.Pertanyaan -> {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ikon), null, Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(W.Langit))
                Tulis(c.isi, 16, Modifier.weight(1f), tebal = 600, huruf = Inter, baris = 1.35)
            }
            Box(Modifier.fillMaxWidth(.9f).height(10.dp).clip(CircleShape).background(abu)); Box(Modifier.fillMaxWidth(.6f).height(10.dp).clip(CircleShape).background(abu))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp, Alignment.End), Alignment.CenterVertically) {
                Tulis(c.tidak, 16, Modifier.padding(12.dp), Color(0xFF7E93A5), 600, Inter)
                Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFFFFF6DC)).border(2.dp, W.Matahari, RoundedCornerShape(14.dp)).padding(12.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Tulis(c.ya, 16, tebal = 600, huruf = Inter); Nomor(1) }
            }
        }
    }
}

/** Semua sudah menyala, atau yang disarankan dilewati. */
@Composable
fun LayarSiap(lanjut: () -> Unit) = Layar(W.Kabut, 16.dp, bawah = { Tombol("Pilih aplikasi", Modifier.fillMaxWidth(), huruf = Inter, tekan = lanjut) }) {
    Spacer(Modifier.weight(1f))
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
        Ahmad(minOf(150.dp, Jendela.current.height * .25f))
        Tulis("Naqsya sudah siap", 26, tebal = 600, huruf = Inter, rata = TextAlign.Center)
        Tulis("Langkah tadi tidak perlu diulang. Sekarang pilih aplikasi yang boleh dibuka anak.", 16, tebal = 400, huruf = Inter, baris = 1.5, rata = TextAlign.Center)
    }
    Spacer(Modifier.weight(1f))
}
