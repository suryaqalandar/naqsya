package com.suryaqalandar.naqsya

import android.graphics.drawable.Drawable
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

data class Mainan(val paket: String, val nama: String, val ikon: ImageBitmap)
fun Drawable.gambar() = toBitmap(144, 144).asImageBitmap()

/** Ahmad melambai menyapa. Lengan bawahnya lapisan sendiri yang berputar pada siku; digambar oleh alat/gambar_ahmad.py. */
@Composable
fun AhmadPembuka(modifier: Modifier = Modifier) = Box(modifier.aspectRatio(400f / 640f)) {
    val ayun by rememberInfiniteTransition(label = "salam").animateFloat(
        -15f, 9f, infiniteRepeatable(tween(360, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "tangan",
    )
    Image(painterResource(R.drawable.ahmad_lambai), null, Modifier.fillMaxSize().graphicsLayer { transformOrigin = TransformOrigin(330f / 400f, 322f / 640f); rotationZ = ayun })
    Image(painterResource(R.drawable.ahmad_badan), "Ahmad melambai", Modifier.fillMaxSize())
}

/** Tampil sebentar setiap Naqsya dibuka; ketuk untuk melewati. */
@Composable
fun LayarPembuka(lanjut: () -> Unit) = Box(Modifier.fillMaxSize().background(W.Langit).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Lewati", onClick = lanjut)) {
    IkonBilah(W.Langit)
    val muncul = remember { Animatable(.9f) }
    LaunchedEffect(Unit) { muncul.animateTo(1f, spring(dampingRatio = .5f, stiffness = 260f)) }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        drawPath(Path().apply { moveTo(0f, h * .77f); quadraticTo(w * .5f, h * .70f, w, h * .77f); lineTo(w, h); lineTo(0f, h); close() }, W.Daun)
    }
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp, 24.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(.5f))
        Tulis("Naqsya", 44, tebal = 600, baris = 1.1)
        Tulis("Mengaji dulu, baru bermain", 18, rata = TextAlign.Center)
        Box(Modifier.weight(5f).padding(top = 14.dp), Alignment.Center) {
            AhmadPembuka(Modifier.fillMaxHeight().graphicsLayer { scaleX = muncul.value; scaleY = muncul.value; transformOrigin = TransformOrigin(.5f, 1f) })
        }
        Tulis("Assalamu'alaikum!", 26, Modifier.padding(top = 14.dp), tebal = 600, rata = TextAlign.Center)
        Spacer(Modifier.weight(.5f))
    }
}

@Composable
fun LayarBeranda(
    sisa: Long, batas: Long, mainan: List<Mainan>, buka: (Mainan) -> Unit, mengaji: () -> Unit, orangTua: () -> Unit, keluar: () -> Unit = {},
) = Box(Modifier.fillMaxSize().background(W.Langit).systemBarsPadding(), Alignment.TopCenter) {
    IkonBilah(W.Langit)
    val menit = ceil(sisa / MENIT.toDouble()).toInt()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(270.dp), Alignment.BottomCenter) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Matahari turun mengikuti sisa waktu, tinggal $menit menit" }) {
                val r = minOf(size.width / 2 - 40.dp.toPx(), 155.dp.toPx())
                val o = Offset(size.width / 2, 222.dp.toPx())
                // 25 titik berjarak sama, simetris kiri dan kanan
                for (i in 0..24) { val s = PI * i / 24; drawCircle(W.Putih, 3.dp.toPx(), Offset(o.x - r * cos(s).toFloat(), o.y - r * sin(s).toFloat())) }
                val bagian = 1f - (sisa.toFloat() / batas.coerceAtLeast(1)).coerceIn(0f, 1f)
                val sudut = PI * (1 - bagian)
                drawCircle(W.Matahari, 32.dp.toPx(), Offset(o.x + r * cos(sudut).toFloat(), o.y - r * sin(sudut).toFloat()))
                drawPath(Path().apply {
                    val w = size.width; val b = size.height
                    moveTo(0f, b - 30.dp.toPx()); quadraticTo(w * .23f, b - 72.dp.toPx(), w * .5f, b - 44.dp.toPx())
                    quadraticTo(w * .8f, b - 16.dp.toPx(), w, b - 58.dp.toPx()); lineTo(w, b + 1); lineTo(0f, b + 1); close()
                }, W.Daun)
            }
            Column(Modifier.align(Alignment.TopCenter).padding(top = 116.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Tulis("$menit", 58, tebal = 600, baris = 1.0); Tulis("menit lagi", 20, baris = 1.2)
            }
            TombolKeluar(Modifier.align(Alignment.TopStart).padding(top = 14.dp, start = 20.dp), tekan = keluar)
            TombolAtur(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 20.dp), tekan = orangTua)
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).background(W.Daun).padding(20.dp, 8.dp, 20.dp, 24.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Matahari)
                    .clickable(role = Role.Button, onClick = mengaji).padding(16.dp, 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ahmad(58.dp); Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Tulis("Belajar lagi", 21, tebal = 600, baris = 1.2); Tulis("Waktu bermain tetap utuh", 15, baris = 1.25) }
                Panah(true)
            }
            if (mainan.isNotEmpty()) BoxWithConstraints(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih.copy(alpha = .4f)).padding(8.dp, 16.dp)) {
                val lajur = (maxWidth / 100.dp).toInt().coerceIn(3, 6)
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    mainan.chunked(lajur).forEach { baris ->
                        Row {
                            baris.forEach { m ->
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button) { buka(m) }.padding(4.dp),
                                    Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                                ) {
                                    Image(m.ikon, null, Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)))
                                    Tulis(m.nama, 16, tebal = 600, rata = TextAlign.Center, baris = 1.2, maks = 2)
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
fun LayarHabis(mengaji: () -> Unit, orangTua: () -> Unit, keluar: () -> Unit = {}) = Layar(W.Malam, atas = 14.dp) {
    var n by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { TombolKeluar(latar = W.Putih.copy(alpha = .14f), warna = W.Putih, tekan = keluar); TombolAtur(warna = W.Putih, tekan = orangTua) }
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
    Tombol("Belajar bersama Ahmad", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = mengaji)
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
fun LayarPintu(keluar: () -> Unit = {}, kembali: () -> Unit) = Layar(W.Biru, atas = 14.dp) {
    TombolKeluar(tekan = keluar)
    Spacer(Modifier.weight(1f))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(20.dp, 24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
        Ahmad(170.dp, latar = W.Langit)
        Tulis("Pintu ini terkunci", 31, tebal = 600, rata = TextAlign.Center, baris = 1.1)
        Tulis("Game ini ingin membuka Play Store. Kalau ingin aplikasi baru, bilang ke Ayah atau Ibu, ya.", 18, rata = TextAlign.Center)
        Tombol("Kembali bermain", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = kembali)
    }
    Spacer(Modifier.weight(1f))
}
