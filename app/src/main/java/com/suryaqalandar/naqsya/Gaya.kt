package com.suryaqalandar.naqsya

import android.app.Activity
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.delay
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.res.ResourcesCompat
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

object W {
    val Tua = Color(0xFF14304A); val Malam = Color(0xFF0B1A2B); val Langit = Color(0xFFBFE3F2)
    val Daun = Color(0xFF7CC08D); val Hijau = Color(0xFF23704F); val Matahari = Color(0xFFFFC93C)
    val Merah = Color(0xFFB83A2A); val Biru = Color(0xFF1F6FA8); val Kabut = Color(0xFFF3F7FA)
    val BiruMuda = Color(0xFFD6E8F3); val Redup = Color(0xFF3B566E); val Putih = Color.White; val Pudar = Color(0xFFB4C4D1)
}

val Baloo = FontFamily(Font(R.font.baloo_500, FontWeight(500)), Font(R.font.baloo_600, FontWeight(600)))
val Inter = FontFamily(Font(R.font.inter_400, FontWeight(400)), Font(R.font.inter_500, FontWeight(500)), Font(R.font.inter_600, FontWeight(600)))
/** Naskh untuk belajar: huruf tidak ditumpuk, sehingga tiap huruf dan harakat mudah dikenali. */
val Naskh = FontFamily(Font(R.font.syahrazad))

/** Selisih tinggi di atas dan di bawah garis dasar tiap font, dalam satuan ukuran hurufnya. */
private fun naikTurun(f: FontFamily) = when (f) { Baloo -> .554; Naskh -> 0.646; else -> .728 }

/**
 * Tinggi teks selalu tepat jumlah baris kali jarak baris. Compose menambah ruang di atas dan bawah untuk font yang tinggi
 * (Baloo, Naskh), sehingga jarak antarbagian menjadi renggang dan tidak sama; ruang itu dibuang rata di sini.
 */
@Composable
fun Tulis(
    isi: String, ukuran: Int, modifier: Modifier = Modifier, warna: Color = W.Tua, tebal: Int = 500,
    huruf: FontFamily = Baloo, rata: TextAlign? = null, baris: Double = 1.3, maks: Int = Int.MAX_VALUE,
) {
    val jumlah = remember { intArrayOf(1) }
    // Huruf sistem yang dibesarkan tidak naik sebanding: 22 sp lebih sedikit naiknya daripada 17 sp. Jarak baris mengikuti ukuran hurufnya, sama seperti di Compose.
    val besar = with(LocalDensity.current) { ukuran.sp.toPx() }; val tinggi = (besar * baris).toFloat()
    Text(isi, modifier.layout { m, c ->
        val p = m.measure(c.copy(minHeight = 0))
        val h = (jumlah[0] * tinggi).roundToInt().coerceIn(c.minHeight, maxOf(c.minHeight, c.maxHeight))
        // Garis dasar baris pertama selalu di tempat yang sama, apa pun hurufnya.
        val dasar = tinggi / 2 + besar * naikTurun(huruf) / 2
        layout(p.width, h) { p.place(0, (dasar - p[FirstBaseline]).roundToInt()) }
    }, warna, maxLines = maks, overflow = TextOverflow.Ellipsis, onTextLayout = { jumlah[0] = it.lineCount }, style = TextStyle(
        fontFamily = huruf, fontSize = ukuran.sp, lineHeight = (ukuran * baris).sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        fontWeight = FontWeight(tebal), textAlign = rata ?: TextAlign.Unspecified,
    ))
}

/** Seperti [Tulis], tetapi mengecil bila ada kata yang lebih lebar dari tempatnya, supaya tidak pernah terbelah di layar sempit atau saat huruf HP dibesarkan. */
@Composable
fun TulisKata(isi: String, ukuran: Int, modifier: Modifier = Modifier, warna: Color = W.Tua, tebal: Int = 600, huruf: FontFamily = Baloo, baris: Double = 1.2, maks: Int = Int.MAX_VALUE, sebaris: Boolean = false, tengah: Boolean = true) = BoxWithConstraints(modifier, if (tengah) Alignment.Center else Alignment.CenterStart) {
    val ukur = androidx.compose.ui.text.rememberTextMeasurer(); val d = LocalDensity.current; val lebar = constraints.maxWidth
    val pas = remember(isi, ukuran, lebar, d) {
        val kata = if (sebaris) listOf(isi) else isi.split(' ', '\n')
        (ukuran downTo 9).firstOrNull { u -> kata.all { ukur.measure(it, TextStyle(fontFamily = huruf, fontSize = u.sp, fontWeight = FontWeight(tebal)), softWrap = false, maxLines = 1).size.width + 2 <= lebar } } ?: 8
    }
    Tulis(isi, pas, warna = warna, tebal = tebal, huruf = huruf, rata = if (tengah) TextAlign.Center else null, baris = baris, maks = maks)
}

/** Panah digambar, bukan huruf, supaya tepat di tengah tombolnya. */
@Composable
fun Panah(kanan: Boolean, warna: Color = W.Tua) = Canvas(Modifier.size(20.dp)) {
    val x = size.width; val a = if (kanan) .36f else .64f; val b = if (kanan) .64f else .36f
    drawPath(Path().apply { moveTo(x * a, x * .2f); lineTo(x * b, x * .5f); lineTo(x * a, x * .8f) }, warna,
        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Tanda kurang atau tambah. Digambar, bukan ditulis: tanda dari font duduk di garis huruf sehingga tidak pernah tepat di tengah. */
@Composable
fun Tanda(tambah: Boolean, ukuran: Dp, tebal: Dp, warna: Color = W.Tua) = Canvas(Modifier.size(ukuran)) {
    val t = tebal.toPx(); val m = size.width / 2
    drawLine(warna, Offset(t / 2, m), Offset(size.width - t / 2, m), t, StrokeCap.Round)
    if (tambah) drawLine(warna, Offset(m, t / 2), Offset(m, size.height - t / 2), t, StrokeCap.Round)
}

/** Tanda bahwa tombol ini membuka atau menutup daftar di bawahnya. */
@Composable
fun PanahBawah(terbuka: Boolean, warna: Color = W.Tua) = Canvas(Modifier.size(14.dp)) {
    val x = size.width; val a = if (terbuka) .66f else .34f; val b = 1f - a
    drawPath(Path().apply { moveTo(x * .12f, x * a); lineTo(x * .5f, x * b); lineTo(x * .88f, x * a) }, warna,
        style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Satu huruf Arab, diletakkan menurut bentuk goresannya sehingga tepat di tengah. */
@Composable
fun HurufTengah(huruf: String, ukuran: Int, modifier: Modifier = Modifier) {
    val c = LocalContext.current
    val kuas = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = ResourcesCompat.getFont(c, R.font.syahrazad); color = W.Tua.toArgb() } }
    Canvas(modifier) {
        kuas.textSize = ukuran.dp.toPx()
        val b = Rect(); kuas.getTextBounds(huruf, 0, huruf.length, b)
        drawIntoCanvas { it.nativeCanvas.drawText(huruf, center.x - b.exactCenterX(), center.y - b.exactCenterY(), kuas) }
    }
}

@Composable
fun Tombol(
    teks: String, modifier: Modifier = Modifier, latar: Color = W.Tua, warna: Color = W.Putih,
    huruf: FontFamily = Baloo, tekan: () -> Unit,
) = Box(
    modifier.tekan(RoundedCornerShape(20.dp), tekan = tekan).background(latar)
        .heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
) { Tulis(teks, if (huruf == Baloo) 20 else 17, warna = warna, tebal = 600, huruf = huruf, rata = TextAlign.Center) }

/** Jalan cepat untuk orang tua: PIN, lalu langsung ke layar HP biasa. */
@Composable
fun TombolKeluar(modifier: Modifier = Modifier, latar: Color = W.Putih, warna: Color = W.Tua, tekan: () -> Unit) = Box(
    modifier.height(48.dp).clip(CircleShape).background(latar).clickable(role = Role.Button, onClick = tekan).padding(horizontal = 20.dp), Alignment.Center,
) { Tulis("Keluar", 17, warna = warna, tebal = 600, baris = 1.0) }

/** Lebar dan tinggi jendela Naqsya, untuk gambar yang harus mengalah di layar pendek. */
val Jendela = androidx.compose.runtime.staticCompositionLocalOf { androidx.compose.ui.unit.DpSize(360.dp, 760.dp) }
/** HP yang dimiringkan, layar luar HP lipat, atau jendela terbagi. */
val layarPendek: Boolean @Composable get() = Jendela.current.height < 480.dp

/**
 * Di tablet semuanya diperbesar bersama, sehingga susunannya sama dengan di HP dan layarnya terisi. Huruf sistem yang diperbesar
 * diikuti sampai satu setengah kali; tulisan Naqsya sudah besar, dan lebih dari itu bacaannya justru tidak muat.
 */
@Composable
fun SesuaiLayar(isi: @Composable () -> Unit) {
    val c = androidx.compose.ui.platform.LocalConfiguration.current; val d = LocalDensity.current
    val kali = minOf(c.screenWidthDp / 560f, c.screenHeightDp / 760f).coerceIn(1f, 1.5f)
    androidx.compose.runtime.CompositionLocalProvider(
        LocalDensity provides androidx.compose.ui.unit.Density(d.density * kali, d.fontScale.coerceAtMost(1.5f)),
        Jendela provides androidx.compose.ui.unit.DpSize((c.screenWidthDp / kali).dp, (c.screenHeightDp / kali).dp), content = isi,
    )
}

/** Dua tombol bertumpuk; di layar pendek berdampingan supaya isinya tetap terlihat. */
@Composable
fun DuaTombol(pertama: @Composable (Modifier) -> Unit, kedua: @Composable (Modifier) -> Unit, keduaDiKiri: Boolean = false) =
    if (layarPendek && Jendela.current.width >= 480.dp) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { if (keduaDiKiri) kedua(Modifier.weight(1f)); pertama(Modifier.weight(1f)); if (!keduaDiKiri) kedua(Modifier.weight(1f)) }
    else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { pertama(Modifier.fillMaxWidth()); kedua(Modifier.fillMaxWidth()) }

/** Tepi atas dan bawah memudar selama masih ada isi di baliknya, sehingga tulisan tidak tampak terpotong. */
fun Modifier.tepiPudar(latar: Color, atas: () -> Boolean, bawah: () -> Boolean) = drawWithContent {
    drawContent()
    val a = 18.dp.toPx(); val b = 30.dp.toPx()
    if (atas()) drawRect(Brush.verticalGradient(listOf(latar, latar.copy(alpha = 0f)), 0f, a), size = Size(size.width, a))
    if (bawah()) drawRect(Brush.verticalGradient(listOf(latar.copy(alpha = 0f), latar), size.height - b, size.height), Offset(0f, size.height - b), Size(size.width, b))
}

/** Goresan ikon pengaturan pada bidang 24 x 24. */
object Gores {
    const val BUKU = "M12 6.5C10 5 7 4.6 3.5 5V18C7 17.6 10 18 12 19.5C14 18 17 17.6 20.5 18V5C17 4.6 14 5 12 6.5ZM12 6.5V19.5"
    const val JAM = "M3.5 12A8.5 8.5 0 1 0 20.5 12A8.5 8.5 0 1 0 3.5 12M12 7.5V12L15 14"
    const val PERISAI = "M12 3.5L19 6V11.5C19 15.8 16.1 19 12 20.5C7.9 19 5 15.8 5 11.5V6ZM9 12L11.2 14.2L15.2 10"
    const val GEMBOK = "M8 10.5H16A3 3 0 0 1 19 13.5V17A3 3 0 0 1 16 20H8A3 3 0 0 1 5 17V13.5A3 3 0 0 1 8 10.5ZM8.5 10.5V8A3.5 3.5 0 0 1 15.5 8V10.5"
    const val KUNCI = "M4 12A4 4 0 1 0 12 12A4 4 0 1 0 4 12M12 12H20.5M17.5 12V15.2"
    const val UNDUH = "M12 4.5V15M7.5 10.5L12 15L16.5 10.5M5 19.5H19"
    const val SAMPAH = "M5 7H19M9.5 7V4.5H14.5V7M7 7L7.8 19.5H16.2L17 7"
    const val KELUAR = "M10 4.5H6.5A2 2 0 0 0 4.5 6.5V17.5A2 2 0 0 0 6.5 19.5H10M14.5 8L18.5 12L14.5 16M18 12H9.5"
    const val SUARA = "M4.5 9.5H7.5L12 5.5V18.5L7.5 14.5H4.5ZM15.5 9.2A4 4 0 0 1 15.5 14.8M17.8 6.6A7.6 7.6 0 0 1 17.8 17.4"
    const val CARI = "M4.5 11A6.5 6.5 0 1 0 17.5 11A6.5 6.5 0 1 0 4.5 11M16 16L20 20"
    const val SILANG = "M6 6L18 18M18 6L6 18"
    const val KOTAK = "M4.5 4.5H10V10H4.5ZM14 4.5H19.5V10H14ZM4.5 14H10V19.5H4.5ZM16.8 14V19.5M14 16.8H19.5"
}

@Composable
fun Gambar(gores: String, ukuran: Dp, warna: Color = W.Tua) {
    val jalur = remember(gores) { androidx.compose.ui.graphics.vector.PathParser().parsePathString(gores).toPath() }
    Canvas(Modifier.size(ukuran)) { scale(size.width / 24f, Offset.Zero) { drawPath(jalur, warna, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
}

/** Kerangka layar: lebar dibatasi agar rapi di tablet, dan bisa digulir bila layar pendek. */
@Composable
fun Layar(latar: Color, jarak: Dp = 20.dp, atas: Dp = 24.dp, bawah: (@Composable () -> Unit)? = null, isi: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxSize().background(latar).systemBarsPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
    IkonBilah(latar); val gulung = rememberScrollState()
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().tepiPudar(latar, { gulung.canScrollBackward }, { gulung.canScrollForward }), Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(gulung)
                .heightIn(min = maxHeight).padding(20.dp, atas, 20.dp, 14.dp),
            verticalArrangement = Arrangement.spacedBy(jarak), content = isi,
        )
    }
    if (bawah != null) Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(20.dp, 10.dp, 20.dp, 14.dp)) { bawah() }
}

/** Tombol gerigi menuju PIN orang tua; selalu ada di layar anak. */
@Composable
fun TombolAtur(modifier: Modifier = Modifier, warna: Color = W.Tua, tekan: () -> Unit) = Box(
    modifier.size(48.dp).clip(CircleShape).background(warna.copy(alpha = .12f)).clickable(role = Role.Button, onClick = tekan)
        .semantics { contentDescription = "Menu orang tua" }, Alignment.Center,
) {
    Canvas(Modifier.size(26.dp)) {
        val r = size.width / 2
        repeat(8) { i ->
            val a = Math.PI * i / 4; val x = kotlin.math.cos(a).toFloat(); val y = kotlin.math.sin(a).toFloat()
            drawLine(warna, Offset(r + x * r * .6f, r + y * r * .6f), Offset(r + x * r * .92f, r + y * r * .92f), r * .34f, androidx.compose.ui.graphics.StrokeCap.Round)
        }
        drawCircle(warna, r * .52f, style = androidx.compose.ui.graphics.drawscope.Stroke(r * .34f))
    }
}

/** Wajah Ahmad dalam lingkaran; gambarnya sama dengan yang di layar pembuka. */
@Composable
fun Ahmad(ukuran: Dp, modifier: Modifier = Modifier, latar: Color = W.BiruMuda) = Box(modifier.size(ukuran).clip(CircleShape).background(latar)) {
    // Sesekali berkedip. Menunggu dengan jeda, bukan animasi terus-menerus, supaya hemat baterai.
    var pejam by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { delay(6500); pejam = true; delay(140); pejam = false } }
    Image(painterResource(if (pejam) R.drawable.ahmad_tidur else R.drawable.ahmad_wajah), "Ahmad", Modifier.fillMaxSize())
}

/** Warna jam, sinyal, dan baterai mengikuti latar layar, supaya tetap terbaca walaupun HP memakai mode gelap. */
@Composable
fun IkonBilah(latar: Color) {
    val v = LocalView.current
    SideEffect {
        val w = (v.context as? Activity)?.window ?: return@SideEffect
        val terang = latar.luminance() > .4f
        WindowCompat.getInsetsController(w, v).run { isAppearanceLightStatusBars = terang; isAppearanceLightNavigationBars = terang }
    }
}
