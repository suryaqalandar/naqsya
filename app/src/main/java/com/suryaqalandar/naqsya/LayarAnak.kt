package com.suryaqalandar.naqsya

import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

data class Mainan(val paket: String, val nama: String, val ikon: ImageBitmap)
fun Drawable.gambar() = toBitmap(144, 144).asImageBitmap()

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
    val isi = Materi.jilid[kini.jilid - 1]
    val jumlah = isi.size
    @Composable fun Kotak(teks: String, uraian: String, dipilih: Boolean, m: Modifier, tekan: () -> Unit) = Box(
        m.height(48.dp).clip(RoundedCornerShape(16.dp)).background(if (dipilih) W.Tua else redup)
            .clickable(role = Role.Button, onClick = tekan).semantics { contentDescription = uraian }, Alignment.Center,
    ) { Tulis(teks, if (teks in "‹›") 30 else 19, tebal = 600, baris = 1.0, warna = if (dipilih) W.Putih else W.Tua) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Tulis("Jilid", 17, tebal = 600)
        for (x in 1..Materi.JUMLAH) {
            val ada = Materi.jilid[x - 1].isNotEmpty()
            Kotak("$x", if (ada) "Jilid $x" else "Jilid $x belum ada", x == kini.jilid, Modifier.weight(1f).alpha(if (ada) 1f else .35f)) { if (ada && x != kini.jilid) pindah(x, 1) }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Kotak("‹", "Halaman sebelumnya", false, Modifier.width(56.dp)) { if (kini.nomor > 1) pindah(kini.jilid, kini.nomor - 1) }
        Kotak(if (buka) "Tutup daftar" else "Halaman ${kini.cetak}", "Pilih halaman", false, Modifier.weight(1f)) { buka = !buka }
        Kotak("›", "Halaman berikutnya", false, Modifier.width(56.dp)) { if (kini.nomor < jumlah) pindah(kini.jilid, kini.nomor + 1) }
    }
    if (buka) (1..jumlah).chunked(6).forEach { baris ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            baris.forEach { x -> val c = isi[x - 1].cetak; Kotak("$c", "Buka halaman $c", x == kini.nomor, Modifier.weight(1f)) { pindah(kini.jilid, x); buka = false } }
            repeat(6 - baris.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Satu halaman buku, selebar layar. */
@Composable
fun GambarHalaman(hal: Halaman) {
    val gambar by produceState<ImageBitmap?>(null, hal) {
        value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(hal.gambar!!.path)?.asImageBitmap() }
    }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(W.Putih).padding(4.dp).heightIn(min = 300.dp), Alignment.Center) {
        gambar?.let { Image(it, "Jilid ${hal.jilid} halaman ${hal.cetak}", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth) }
    }
}

/** Mengaji didampingi orang tua. [minta] null berarti latihan bebas yang tidak perlu persetujuan. */
@Composable
fun LayarMengaji(hal: Halaman, pindah: (Int, Int) -> Unit, minta: (() -> Unit)?, kembali: () -> Unit, orangTua: () -> Unit) =
    Column(Modifier.fillMaxSize().background(W.Langit).systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(if (hal.gambar != null) 10.dp else 20.dp, 14.dp, if (hal.gambar != null) 10.dp else 20.dp, 8.dp),
            Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ahmad(Modifier.width(56.dp)); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Tulis("Ayo mengaji bersama Ahmad!", 23, tebal = 600, baris = 1.1)
                    Spacer(Modifier.height(4.dp))
                    Tulis(if (minta != null) "Didampingi Ayah atau Ibu, ya." else "Pilih halaman yang kamu suka.", 15)
                }
                TombolAtur(Modifier.align(Alignment.Top), tekan = orangTua)
            }
            PilihBacaan(hal, W.Putih, pindah)
            if (hal.gambar != null) GambarHalaman(hal) else KartuHalaman(hal)
        }
        // Tetap terlihat di bawah walau halamannya panjang dan digulir.
        Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp, 8.dp, 20.dp, 14.dp)) {
            if (minta != null) Tombol("Sudah mengaji", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = minta)
            else Tombol("Kembali", Modifier.fillMaxWidth(), tekan = kembali)
        }
    }

@Composable
fun LayarBeranda(
    sisa: Long, batas: Long, mainan: List<Mainan>, buka: (Mainan) -> Unit, mengaji: () -> Unit, orangTua: () -> Unit,
) = Box(Modifier.fillMaxSize().background(W.Langit).systemBarsPadding(), Alignment.TopCenter) {
    val menit = ceil(sisa / MENIT.toDouble()).toInt()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(270.dp), Alignment.BottomCenter) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Matahari turun mengikuti sisa waktu, tinggal $menit menit" }) {
                val r = minOf(size.width / 2 - 40.dp.toPx(), 155.dp.toPx())
                val o = Offset(size.width / 2, 222.dp.toPx())
                drawArc(W.Putih, 180f, 180f, false, Offset(o.x - r, o.y - r), Size(2 * r, 2 * r),
                    style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 15.dp.toPx()))))
                val bagian = 1f - (sisa.toFloat() / batas.coerceAtLeast(1)).coerceIn(0f, 1f)
                val sudut = PI * (1 - bagian)
                drawCircle(W.Matahari, 32.dp.toPx(), Offset(o.x + r * cos(sudut).toFloat(), o.y - r * sin(sudut).toFloat()))
                drawPath(Path().apply {
                    val w = size.width; val b = size.height
                    moveTo(0f, b - 30.dp.toPx()); quadraticTo(w * .23f, b - 72.dp.toPx(), w * .5f, b - 44.dp.toPx())
                    quadraticTo(w * .8f, b - 16.dp.toPx(), w, b - 58.dp.toPx()); lineTo(w, b + 1); lineTo(0f, b + 1); close()
                }, W.Daun)
            }
            Column(Modifier.align(Alignment.TopCenter).padding(top = 94.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Tulis("$menit", 58, tebal = 600, baris = 1.0); Tulis("menit lagi", 20)
            }
            TombolAtur(Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 16.dp), tekan = orangTua)
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).background(W.Daun).padding(20.dp, 8.dp, 20.dp, 24.dp),
            Arrangement.spacedBy(20.dp), Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(W.Matahari)
                    .clickable(role = Role.Button, onClick = mengaji).padding(18.dp, 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ahmad(Modifier.width(48.dp)); Spacer(Modifier.width(16.dp))
                Column { Tulis("Mengaji lagi", 21, tebal = 600); Tulis("Tidak mengurangi waktu bermain", 15) }
            }
            BoxWithConstraints(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                val lajur = (maxWidth / 112.dp).toInt().coerceIn(3, 6)
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    mainan.chunked(lajur).forEach { baris ->
                        Row {
                            baris.forEach { m ->
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) { buka(m) }.padding(4.dp),
                                    Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                                ) {
                                    Image(m.ikon, null, Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)))
                                    Tulis(m.nama, 16, tebal = 600, rata = TextAlign.Center, baris = 1.15)
                                }
                            }
                            repeat(lajur - baris.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            if (mainan.isEmpty()) Tulis("Belum ada aplikasi. Minta Ayah atau Ibu memilihkan, ya.", 18, rata = TextAlign.Center)
        }
    }
}

@Composable
fun LayarHabis(mengaji: () -> Unit, orangTua: () -> Unit) = Layar(W.Malam) {
    var n by remember { mutableIntStateOf(0) }
    TombolAtur(Modifier.align(Alignment.End), W.Putih, orangTua)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
        repeat(5) { i -> Canvas(Modifier.size(32.dp)) { bintang(i < n) } }
    }
    Canvas(Modifier.size(190.dp).align(Alignment.CenterHorizontally).ketukLima("Menu orang tua", { n = it }, orangTua)) {
        val s = size.width / 200f
        val penuh = Path().apply { addOval(Rect(Offset(100 * s, 100 * s), 84 * s)) }
        val potong = Path().apply { addOval(Rect(Offset(146 * s, 66 * s), 70 * s)) }
        drawPath(Path.combine(PathOperation.Difference, penuh, potong), W.Matahari)
    }
    Tulis("Waktunya istirahat", 36, Modifier.fillMaxWidth(), W.Putih, 600, rata = TextAlign.Center, baris = 1.1)
    Tulis("Waktu bermain hari ini sudah habis. Sampai jumpa besok, insyaallah.", 19, Modifier.fillMaxWidth(), Color(0xFFC9DBEA), rata = TextAlign.Center)
    Spacer(Modifier.weight(1f))
    Tombol("Mengaji bersama Ahmad", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = mengaji)
    Tulis("Orang tua: ketuk bulan 5 kali", 15, Modifier.fillMaxWidth(), Color(0xFFC9DBEA), rata = TextAlign.Center)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.bintang(nyala: Boolean) {
    val o = center; val r = size.width / 2 - 2
    val jalur = Path().apply {
        repeat(10) { i ->
            val a = -PI / 2 + i * PI / 5; val j = if (i % 2 == 0) r else r * .45f
            val x = o.x + j * cos(a).toFloat(); val y = o.y + j * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    if (nyala) drawPath(jalur, W.Matahari) else drawPath(jalur, Color(0xFF5F7C96), style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
}

@Composable
fun LayarPintu(kembali: () -> Unit) = Layar(W.Biru) {
    Spacer(Modifier.weight(1f))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(W.Putih).padding(24.dp, 28.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
        Box(Modifier.size(170.dp).clip(CircleShape).background(W.Langit), Alignment.Center) { Ahmad(Modifier.width(96.dp), melambai = false) }
        Tulis("Pintu ini terkunci", 31, tebal = 600, rata = TextAlign.Center, baris = 1.1)
        Tulis("Game ini ingin membuka Play Store. Kalau ingin aplikasi baru, bilang ke Ayah atau Ibu, ya.", 18, rata = TextAlign.Center)
        Tombol("Kembali bermain", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = kembali)
    }
    Spacer(Modifier.weight(1f))
}
