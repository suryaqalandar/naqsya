package com.suryaqalandar.naqsya

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.ExperimentalTextApi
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
    val BiruMuda = Color(0xFFD6E8F3); val Redup = Color(0xFF3B566E); val Putih = Color.White
}

@OptIn(ExperimentalTextApi::class)
private fun keluarga(r: Int) = FontFamily(listOf(400, 500, 600).map {
    Font(r, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
})
val Baloo = keluarga(R.font.baloo)
val Inter = keluarga(R.font.inter)
/** Naskh untuk belajar: huruf tidak ditumpuk, sehingga tiap huruf dan harakat mudah dikenali. */
val Naskh = FontFamily(Font(R.font.syahrazad))

@Composable
fun Tulis(
    isi: String, ukuran: Int, modifier: Modifier = Modifier, warna: Color = W.Tua, tebal: Int = 500,
    huruf: FontFamily = Baloo, rata: TextAlign? = null, baris: Double = 1.3,
) = Text(isi, modifier, warna, style = TextStyle(
    fontFamily = huruf, fontSize = ukuran.sp, lineHeight = (ukuran * baris).sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    fontWeight = FontWeight(tebal), textAlign = rata ?: TextAlign.Unspecified,
))

@Composable
fun Tombol(
    teks: String, modifier: Modifier = Modifier, latar: Color = W.Tua, warna: Color = W.Putih,
    huruf: FontFamily = Baloo, tekan: () -> Unit,
) = Box(
    modifier.clip(RoundedCornerShape(20.dp)).background(latar).clickable(role = Role.Button, onClick = tekan)
        .heightIn(min = 58.dp).padding(horizontal = 16.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
) { Tulis(teks, if (huruf == Baloo) 20 else 17, warna = warna, tebal = 600, huruf = huruf, rata = TextAlign.Center) }

/** Kerangka layar: lebar dibatasi agar rapi di tablet, dan bisa digulir bila layar pendek. */
@Composable
fun Layar(latar: Color, jarak: Dp = 20.dp, isi: @Composable ColumnScope.() -> Unit) =
    BoxWithConstraints(Modifier.fillMaxSize().background(latar).systemBarsPadding().imePadding(), Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight).padding(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(jarak), content = isi,
        )
    }

/** Pintu orang tua: lima ketukan berurutan, masing-masing paling lama berjarak 1,5 detik. */
fun Modifier.ketukLima(uraian: String, saatKetuk: (Int) -> Unit = {}, buka: () -> Unit): Modifier = composed {
    var n by remember { mutableIntStateOf(0) }
    var pada by remember { mutableLongStateOf(0L) }
    clickable(remember { MutableInteractionSource() }, null, onClickLabel = uraian) {
        val kini = System.nanoTime() / 1_000_000
        n = if (kini - pada > 1500) 1 else n + 1
        pada = kini; saatKetuk(n)
        if (n >= 5) { n = 0; saatKetuk(0); buka() }
    }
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

/** Ahmad: anak laki-laki berpeci, sengaja tanpa wajah. */
@Composable
fun Ahmad(modifier: Modifier = Modifier, melambai: Boolean = true) =
    Canvas(modifier.aspectRatio(200f / 290f).semantics { contentDescription = "Ahmad" }) {
        val kulit = Color(0xFFD9A074); val koko = Color.White; val garis = Color(0xFFC9D6DF)
        scale(size.width / 200f, Offset.Zero) {
            // kaki dan sandal
            drawRoundRect(kulit, Offset(74f, 250f), Size(18f, 26f)); drawRoundRect(kulit, Offset(108f, 250f), Size(18f, 26f))
            drawRoundRect(Color(0xFF7A4B2A), Offset(66f, 272f), Size(30f, 12f), CornerRadius(6f))
            drawRoundRect(Color(0xFF7A4B2A), Offset(104f, 272f), Size(30f, 12f), CornerRadius(6f))
            // sarung kotak
            val sarung = Path().apply { moveTo(62f, 180f); lineTo(138f, 180f); lineTo(144f, 260f); lineTo(56f, 260f); close() }
            drawPath(sarung, Color(0xFF2E7D5B))
            clipPath(sarung) {
                for (x in 64..140 step 19) drawLine(Color(0xFF9CD3B0), Offset(x.toFloat(), 178f), Offset(x.toFloat(), 262f), 3f)
                for (y in 200..258 step 19) drawLine(Color(0xFF9CD3B0), Offset(50f, y.toFloat()), Offset(150f, y.toFloat()), 3f)
            }
            // lengan kiri turun, lengan kanan melambai
            drawLine(koko, Offset(66f, 130f), Offset(48f, 176f), 22f, androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(kulit, 10f, Offset(44f, 190f))
            val tangan = if (melambai) Offset(170f, 92f) else Offset(152f, 176f)
            drawLine(koko, Offset(134f, 130f), tangan, 22f, androidx.compose.ui.graphics.StrokeCap.Round)
            drawCircle(kulit, 10f, if (melambai) Offset(179f, 79f) else Offset(156f, 190f))
            // baju koko
            drawPath(Path().apply {
                moveTo(76f, 112f); lineTo(124f, 112f); quadraticTo(144f, 114f, 144f, 134f)
                lineTo(146f, 200f); lineTo(54f, 200f); lineTo(56f, 134f); quadraticTo(56f, 114f, 76f, 112f); close()
            }, koko)
            drawLine(garis, Offset(100f, 116f), Offset(100f, 160f), 3f)
            for (y in listOf(128f, 142f, 156f)) drawCircle(W.Tua, 2.500f, Offset(100f, y))
            // leher, telinga, kepala, peci
            drawRoundRect(kulit, Offset(90f, 98f), Size(20f, 20f), CornerRadius(8f))
            drawCircle(kulit, 8f, Offset(62f, 72f)); drawCircle(kulit, 8f, Offset(138f, 72f))
            drawOval(kulit, Offset(62f, 30f), Size(76f, 78f))
            drawPath(Path().apply {
                moveTo(60f, 56f); lineTo(66f, 20f); quadraticTo(100f, 8f, 134f, 20f); lineTo(140f, 56f)
                quadraticTo(100f, 44f, 60f, 56f); close()
            }, Color(0xFF1B1F27))
        }
    }
