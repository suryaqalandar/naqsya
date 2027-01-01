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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

data class Mainan(val paket: String, val nama: String, val ikon: ImageBitmap, val bahaya: Bahaya? = null)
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
) = CompositionLocalProvider(Berbunyi provides true) {
    // Sepulang bermain, matahari turun perlahan ke tempatnya yang baru.
    val bagian by animateFloatAsState(1f - (sisa.toFloat() / batas.coerceAtLeast(1)).coerceIn(0f, 1f), tween(1400, easing = FastOutSlowInEasing), label = "matahari")
    val senja = ((bagian - .72f) / .28f).coerceIn(0f, 1f); val pendek = layarPendek; val langit = if (pendek) 150.dp else 270.dp
    // Biru, lalu keemasan, baru senja; dari biru langsung ke jingga warnanya menjadi abu-abu keruh.
    fun warnaLangit(emas: Color, akhir: Color) = if (senja < .5f) lerp(W.Langit, emas, senja * 2) else lerp(emas, akhir, senja * 2 - 1)
    val atas = warnaLangit(Color(0xFF9CC6EA), Color(0xFF34477F)); val kaki = warnaLangit(Color(0xFFFFDCA8), Color(0xFFF98F3C))
    val teksLangit = if (senja > .86f) W.Putih else W.Tua; val teksAtas = if (senja > .68f) W.Putih else W.Tua
    BoxWithConstraints(Modifier.fillMaxSize().drawBehind {
        drawRect(if (senja == 0f) SolidColor(W.Langit) else Brush.verticalGradient(0f to atas, .9f to kaki, endY = langit.toPx() + 40.dp.toPx()))
    }.systemBarsPadding(), Alignment.TopCenter) {
    IkonBilah(atas)
    val sisaTinggi = maxHeight - langit  // batas bawah saja; daftar aplikasi yang panjang harus bisa digulir
    val menit = ceil(sisa / MENIT.toDouble()).toInt()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(langit), Alignment.BottomCenter) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Matahari turun mengikuti sisa waktu, tinggal $menit menit" }) {
                val r = minOf(size.width / 2 - 40.dp.toPx(), 155.dp.toPx())
                val o = Offset(size.width / 2, 222.dp.toPx())
                // 25 titik berjarak sama, simetris kiri dan kanan; di layar pendek cukup angkanya
                if (!pendek) for (i in 0..24) { val s = PI * i / 24; drawCircle(W.Putih, 3.dp.toPx(), Offset(o.x - r * cos(s).toFloat(), o.y - r * sin(s).toFloat())) }
                val sudut = PI * (1 - bagian)
                if (!pendek) drawCircle(W.Matahari, minOf(32.dp.toPx(), r * .23f), Offset(o.x + r * cos(sudut).toFloat(), o.y - r * sin(sudut).toFloat()))
                drawPath(Path().apply {
                    val w = size.width; val b = size.height
                    moveTo(0f, b - 30.dp.toPx()); quadraticTo(w * .23f, b - 72.dp.toPx(), w * .5f, b - 44.dp.toPx())
                    quadraticTo(w * .8f, b - 16.dp.toPx(), w, b - 58.dp.toPx()); lineTo(w, b + 1); lineTo(0f, b + 1); close()
                }, W.Daun)
            }
            Column(Modifier.align(Alignment.TopCenter).padding(top = if (pendek) 14.dp else 116.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Tulis("$menit", if (pendek) 44 else 58, warna = teksLangit, tebal = 600, baris = 1.0); Tulis("menit lagi", 20, warna = teksLangit, baris = 1.2)
            }
            TombolKeluar(Modifier.align(Alignment.TopStart).padding(top = 14.dp, start = 20.dp), tekan = keluar)
            TombolAtur(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 20.dp), teksAtas, tekan = orangTua)
        }
        Column(
            Modifier.fillMaxWidth().heightIn(min = sisaTinggi).background(W.Daun).padding(20.dp, 8.dp, 20.dp, 24.dp),
            Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().tekan(RoundedCornerShape(24.dp), tekan = mengaji).background(W.Matahari)
                    .padding(16.dp, 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ahmad(58.dp); Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Tulis("Belajar lagi", 21, tebal = 600, baris = 1.2); Tulis("Waktu bermain tetap utuh", 15, baris = 1.25) }
                Panah(true)
            }
            BintangPekan()
            if (mainan.isNotEmpty()) BoxWithConstraints(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih.copy(alpha = .4f)).padding(8.dp, 16.dp)) {
                val lajur = (maxWidth / 100.dp).toInt().coerceIn(3, 6)
                Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    mainan.chunked(lajur).forEach { baris ->
                        Row {
                            baris.forEach { m ->
                                Column(
                                    Modifier.weight(1f).tekan(RoundedCornerShape(24.dp)) { buka(m) }.padding(4.dp),
                                    Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                                ) {
                                    Image(m.ikon, null, Modifier.size(76.dp).clip(RoundedCornerShape(20.dp)))
                                    TulisKata(m.nama, 16, maks = 2)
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
}

/** Sesaat setelah orang tua menyetujui; ketuk untuk melewati. Di layar yang melebar, Ahmad berdiri di samping tulisannya. */
@Composable
fun LayarSelesai(menit: Int, lagi: Boolean = false, lanjut: () -> Unit) = BoxWithConstraints(Modifier.fillMaxSize().background(W.Langit).clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Lanjut", onClick = lanjut)) {
    IkonBilah(W.Langit)
    val melebar = maxWidth >= maxHeight
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height; val y = h * if (melebar) .8f else .66f
        drawPath(Path().apply { moveTo(0f, y); quadraticTo(w * .5f, y - h * .07f, w, y); lineTo(w, h); lineTo(0f, h); close() }, W.Daun)
    }
    @Composable fun Judul() { TulisKata("Alhamdulillah!", 40, baris = 1.1); Tulis(if (lagi) "Kamu sudah mengaji lagi." else "Kamu sudah mengaji hari ini.", 19, rata = TextAlign.Center) }
    @Composable fun Waktu() = Tulis("Waktu bermain ${lamaTeks(menit)}", 21, Modifier.padding(top = 6.dp), tebal = 600, rata = TextAlign.Center)
    val m = Modifier.fillMaxSize().systemBarsPadding().padding(20.dp)
    if (melebar) Row(m, Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        AhmadPembuka(Modifier.heightIn(max = 520.dp).fillMaxHeight().weight(.4f, fill = false))
        Column(Modifier.weight(.6f, fill = false).widthIn(max = 480.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) { Judul(); BintangPekan(terbang = true); Waktu() }
    } else Column(m, Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(.6f)); Judul()
        Box(Modifier.weight(5f).padding(vertical = 16.dp), Alignment.Center) { AhmadPembuka(Modifier.fillMaxHeight()) }
        BintangPekan(terbang = true); Waktu(); Spacer(Modifier.weight(.6f))
    }
}

/** Ahmad tidur di bawah bulan; diam, supaya anak ikut tenang. */
@Composable
private fun AhmadTidur(modifier: Modifier) = Box(modifier) {
    Canvas(Modifier.fillMaxSize()) {
        val s = 1.dp.toPx()
        fun bulan(x: Float, y: Float, r: Float) = Path().apply { addOval(Rect(Offset(x * s, y * s), r * s)) }
        drawPath(Path.combine(PathOperation.Difference, bulan(246f, 42f, 30f), bulan(262f, 30f, 25f)), W.Matahari)
        listOf(Triple(28f, 34f, 3f), Triple(66f, 14f, 2f), Triple(196f, 12f, 2.5f), Triple(14f, 92f, 2f), Triple(276f, 104f, 2.5f)).forEach { (x, y, r) -> drawCircle(W.Putih.copy(alpha = .8f), r * s, Offset(x * s, y * s)) }
        drawRoundRect(Color(0xFFDCE8F2), Offset(38 * s, 104 * s), Size(214 * s, 116 * s), CornerRadius(44 * s))
    }
    Image(painterResource(R.drawable.ahmad_tidur), null, Modifier.align(Alignment.TopCenter).padding(top = 18.dp).size(200.dp))
    Canvas(Modifier.fillMaxSize()) {
        val s = 1.dp.toPx()
        drawRoundRect(W.Biru, Offset(10 * s, 178 * s), Size(270 * s, 72 * s), CornerRadius(30 * s))
        drawRoundRect(Color(0xFF8FC4E8), Offset(10 * s, 172 * s), Size(270 * s, 26 * s), CornerRadius(13 * s))
    }
}

@Composable
fun LayarHabis(mengaji: () -> Unit, orangTua: () -> Unit, keluar: () -> Unit = {}) = Layar(W.Malam, atas = 14.dp, bawah = { Tombol("Mengaji lagi", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = mengaji) }) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { TombolKeluar(latar = W.Putih.copy(alpha = .14f), warna = W.Putih, tekan = keluar); TombolAtur(warna = W.Putih, tekan = orangTua) }
    Spacer(Modifier.height(8.dp))
    val besar = minOf(1f, (Jendela.current.width - 40.dp) / 290.dp, Jendela.current.height * (if (layarPendek) .24f else .34f) / 250.dp)
    Box(Modifier.align(Alignment.CenterHorizontally).size(290.dp * besar, 250.dp * besar).clearAndSetSemantics { contentDescription = "Ahmad sudah tidur" }, Alignment.Center) { AhmadTidur(Modifier.requiredSize(290.dp, 250.dp).graphicsLayer { scaleX = besar; scaleY = besar }) }
    Tulis("Waktunya istirahat", 36, Modifier.fillMaxWidth(), W.Putih, 600, rata = TextAlign.Center, baris = 1.1)
    Tulis("Waktu bermain sudah habis. Kalau ingin bermain lagi, ajak Ayah atau Ibu mengaji bersama dulu, ya.", 19, Modifier.fillMaxWidth(), Color(0xFFC9DBEA), rata = TextAlign.Center)
    BintangPekan(gelap = true)
}

private fun jalurBintang(sisi: Float) = Path().apply {
    val o = sisi / 2; val r = o * .96f
    repeat(10) { i ->
        val a = -PI / 2 + i * PI / 5; val j = if (i % 2 == 0) r else r * .5f
        val x = o + j * cos(a).toFloat(); val y = o * 1.06f + j * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * Satu bintang untuk tiap hari mengaji, Senin sampai Ahad. Hari yang terlewat cukup kosong, tanpa teguran.
 * [terbang]: baru saja disetujui, bintang hari ini datang dari atas lalu berbunyi saat sampai di tempatnya.
 */
@Composable
fun BintangPekan(gelap: Boolean = false, terbang: Boolean = false) {
    if (!Naqsya.atur.wajibMengaji && Naqsya.hariNgaji.isEmpty()) return
    val hari = pekan(LocalDate.parse(Naqsya.hari.tanggal), Naqsya.hariNgaji)
    val n = hari.count { it.mengaji }
    val teks = if (gelap) W.Putih else W.Tua; val kosong = if (gelap) W.Putih.copy(alpha = .16f) else W.BiruMuda
    Column(
        Modifier.zIndex(1f).widthIn(max = 560.dp).fillMaxWidth().background(if (gelap) W.Putih.copy(alpha = .08f) else W.Putih, RoundedCornerShape(24.dp)).padding(14.dp, 12.dp)
            .clearAndSetSemantics { contentDescription = "Bintang mengaji pekan ini: $n dari 7 hari" },
        Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
    ) {
        Tulis("Bintang mengaji", 17, warna = teks, tebal = 600, baris = 1.2)
        Row(Modifier.fillMaxWidth()) {
            hari.forEachIndexed { i, h ->
                val datang = terbang && h.hariIni && h.mengaji; val jalan = remember { Animatable(if (datang) 0f else 1f) }
                if (datang) LaunchedEffect(Unit) { jalan.animateTo(1f, tween(900, 350, FastOutSlowInEasing)); Suara.main("bintang") }
                val besar = remember(h.mengaji) { Animatable(if (h.mengaji && h.hariIni && !datang) .3f else 1f) }
                LaunchedEffect(h.mengaji) { besar.animateTo(1f, spring(dampingRatio = .4f, stiffness = 200f)) }
                Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                    Canvas(Modifier.size(32.dp).graphicsLayer {
                        // Busur dari atas tengah layar: membesar di puncaknya, berputar sekali, lalu duduk di harinya.
                        val t = jalan.value; val sisa = 1f - t; val puncak = 1f + 2.2f * sin(PI * (.35 + .65 * t)).toFloat() * (if (t < 1f) 1f else 0f)
                        scaleX = besar.value * puncak; scaleY = scaleX; rotationZ = -300f * sisa; alpha = (t * 6f).coerceIn(0f, 1f)
                        translationX = (3 - i) * 46.dp.toPx() * sisa; translationY = -(230.dp.toPx() * sisa + 70.dp.toPx() * sin(PI * t).toFloat() * sisa)
                    }) {
                        val j = jalurBintang(size.width); val sudut = Stroke(3.dp.toPx(), join = StrokeJoin.Round)
                        val w = if (h.mengaji) W.Matahari else kosong
                        drawPath(j, w); if (h.mengaji) drawPath(j, w, style = sudut)
                    }
                    TulisKata(h.nama, 13, warna = if (h.hariIni) teks else teks.copy(alpha = .65f), tebal = if (h.hariIni) 600 else 500, baris = 1.2)
                }
            }
        }
    }
}

@Composable
fun LayarPintu(keluar: () -> Unit = {}, kembali: () -> Unit) = Layar(W.Biru, atas = 14.dp) {
    TombolKeluar(tekan = keluar)
    Spacer(Modifier.weight(1f))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(W.Putih).padding(20.dp, 24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
        if (!layarPendek) Ahmad(minOf(170.dp, Jendela.current.height * .23f), latar = W.Langit)
        Tulis("Pintu ini terkunci", 31, tebal = 600, rata = TextAlign.Center, baris = 1.1)
        Tulis("Tadi ada yang ingin membuka aplikasi lain. Kalau kamu ingin membukanya, bilang ke Ayah atau Ibu, ya.", 18, rata = TextAlign.Center)
        Tombol("Kembali bermain", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = kembali)
    }
    Spacer(Modifier.weight(1f))
}
