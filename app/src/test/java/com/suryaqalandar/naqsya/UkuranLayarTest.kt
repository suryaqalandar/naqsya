package com.suryaqalandar.naqsya

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Setiap layar di berbagai ukuran HP, HP lipat, dan tablet, tegak dan miring, dengan huruf sistem biasa dan besar. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class UkuranLayarTest(private val nama: String, private val ukuran: String, private val huruf: Float) {
    companion object {
        val UTAMA = setOf("Mulai", "Sudah saya tulis", "Buka sekarang", "Pilih aplikasi", "Kunci untuk anak", "Kembali ke layar anak", "Sudah mengaji", "Sudah belajar", "Mengaji lagi", "Kembali bermain", "Keluar", "Selesai", "Cukup untuk hari ini", "Perbarui", "Nanti", "Coba lagi", "0", "Hapus")
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}") fun semua() = listOf(
            arrayOf("hp-320x480-mdpi", "w320dp-h480dp-mdpi", 1f), arrayOf("hp-320x568-besar", "w320dp-h568dp-xhdpi", 1.3f),
            arrayOf("hp-360x640", "w360dp-h640dp-hdpi", 1f), arrayOf("hp-360x800-besar", "w360dp-h800dp-xhdpi", 1.3f), arrayOf("hp-360x800-terbesar", "w360dp-h800dp-xhdpi", 2f),
            arrayOf("hp-393x873", "w393dp-h873dp-440dpi", 1f), arrayOf("hp-412x915", "w412dp-h915dp-420dpi", 1.15f), arrayOf("hp-480x1040", "w480dp-h1040dp-xhdpi", 1f),
            arrayOf("hp-miring-640x360", "w640dp-h360dp-land-xhdpi", 1f), arrayOf("hp-miring-915x412", "w915dp-h412dp-land-xhdpi", 1.3f), arrayOf("jendela-360x360", "w360dp-h360dp-xhdpi", 1f),
            arrayOf("lipat-luar-280x653", "w280dp-h653dp-xhdpi", 1f), arrayOf("lipat-dalam-673x841", "w673dp-h841dp-hdpi", 1f),
            arrayOf("tablet-600x960", "w600dp-h960dp-tvdpi", 1f), arrayOf("tablet-800x1280", "w800dp-h1280dp-hdpi", 1f), arrayOf("tablet-800x1280-besar", "w800dp-h1280dp-mdpi", 1.3f),
            arrayOf("tablet-miring-960x600", "w960dp-h600dp-land-hdpi", 1f), arrayOf("tablet-miring-1280x800", "w1280dp-h800dp-land-mdpi", 1f), arrayOf("tablet-1024x1366", "w1024dp-h1366dp-mdpi", 1f),
        )
    }
    init { RuntimeEnvironment.setQualifiers(ukuran); RuntimeEnvironment.setFontScale(huruf); Naqsya.muat(ApplicationProvider.getApplicationContext()) }
    @get:Rule val r = createAndroidComposeRule<ComponentActivity>()

    private val mainan = List(9) { Mainan("app$it", listOf("Murattal", "Mewarnai Binatang", "YouTube Kids")[it % 3], ImageBitmap(144, 144).also { b -> Canvas(b).drawRect(0f, 0f, 144f, 144f, Paint().apply { color = W.Biru }) }) }
    private val layar: List<Pair<String, @Composable () -> Unit>> = listOf(
        "pembuka" to { LayarPembuka {} }, "sambutan" to { LayarSambutan {} }, "pin" to { LayarPin("Persetujuan orang tua", ket = "Ayah atau Ibu mendampingi belajarnya, lalu memasukkan PIN.", lupa = {}, batal = {}) { null } },
        "kode" to { LayarKode("48210937") {} }, "panduan" to { LayarPanduan(1, 7, Langkah.PENGGUNAAN, true, {}, {}, {}) }, "panduan-daftar" to { LayarPanduan(3, 7, Langkah.MUNCUL, false, {}, {}, {}) }, "panduan-tanya" to { LayarPanduan(6, 7, Langkah.COPOT, false, {}, {}, {}) },
        "siap" to { LayarSiap {} }, "terbuka" to { LayarTerbuka({}, {}) }, "atur" to { LayarPengaturan(Pengaturan(), mainan, true, false, false, {}, false, {}, {}, {}, {}, {}, {}) {} },
        "kabar" to { Tengahkan { PemberitahuanPembaruan(StatusPembaruan.Ada(RILIS), RILIS, {}, {}, {}) } }, "kabar-gagal" to { Tengahkan { PemberitahuanPembaruan(StatusPembaruan.Gagal("Unduhan terputus. Coba lagi."), RILIS, {}, {}, {}) } },
        "yakin" to { LayarYakin(60, 0, 60 * MENIT, {}) {} }, "yakin-lagi" to { LayarYakin(180, 1, 275 * MENIT, {}) {} },
        "atur-kunci" to { LayarPengaturan(Pengaturan(batasMenit = 105, izin = setOf("app0", "app1", "app2", "app3", "app4")), mainan, true, true, true, {}, true, {}, {}, {}, {}, {}, {}, { KotakPembaruan("1.6.1", StatusPembaruan.Terbaru, {}, {}) }, 65 * MENIT, 105 * MENIT) {} }, "aplikasi" to { LayarAplikasi(Pengaturan(izin = setOf("app0", "app1")), mainan, {}) {} },
        "menu" to { LayarBelajar(Tempat(), {}, {}, {}, {}) }, "daftar" to { LayarBelajar(Tempat("surat"), {}, {}, {}, {}) }, "jilid" to { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) },
        "surat" to { LayarBelajar(Tempat("surat", 3), {}, {}, {}, {}) }, "asma" to { LayarBelajar(Tempat("asma", 0), {}, {}, {}, {}) }, "tajwid" to { LayarBelajar(Tempat("tajwid", 4), {}, {}, {}, {}) },
        "beranda" to { LayarBeranda(42 * MENIT, 60 * MENIT, mainan, {}, {}, {}) }, "selesai" to { LayarSelesai(75) {} }, "habis" to { LayarHabis({}, {}) }, "pintu" to { LayarPintu {} },
    )

    @Test fun semuaLayarMuat() {
        var n by mutableIntStateOf(0); val salah = mutableListOf<String>()
        r.mainClock.autoAdvance = false
        r.setContent { SesuaiLayar { key(n) { layar[n].second() } } }
        layar.forEachIndexed { i, (l, _) ->
            r.runOnUiThread { n = i; androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }
            repeat(3) { r.mainClock.advanceTimeBy(500); r.waitForIdle() }
            r.onRoot().captureRoboImage("build/gambar/ukuran/$l/$nama.png")
            val akar = r.onRoot().fetchSemanticsNode().boundsInRoot; val dp = r.activity.resources.displayMetrics.density
            r.onAllNodes(SemanticsMatcher("semua") { true }, useUnmergedTree = true).fetchSemanticsNodes().forEach { s ->
                val kiri = s.positionInRoot.x; val kanan = kiri + s.size.width; val teks = s.config.getOrNull(SemanticsProperties.Text)?.joinToString() ?: s.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                if (teks != null && (kiri < -1 || kanan > akar.width + 1)) salah += "$l: '$teks' keluar dari sisi layar"
                if (s.config.contains(SemanticsActions.OnClick) && teks != null && (s.size.width < 44 * dp || s.size.height < 44 * dp)) salah += "$l: tombol '$teks' ${(s.size.width / dp).toInt()}x${(s.size.height / dp).toInt()} dp"
                // Layar yang tidak bisa digulir harus memuat semuanya.
                if (teks != null && l in setOf("pembuka", "selesai") && (s.positionInRoot.y < -1 || s.positionInRoot.y + s.size.height > akar.height + 1)) salah += "$l: '$teks' keluar dari atas atau bawah layar"
                if (teks in UTAMA && (s.boundsInRoot.height < s.size.height - 1 || s.positionInRoot.y + s.size.height > akar.height + 1)) salah += "$l: '$teks' harus digulir dulu"
                if (teks != null && s.config.contains(SemanticsProperties.Text)) {
                    val h = mutableListOf<TextLayoutResult>(); s.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(h)
                    h.firstOrNull()?.let { t ->
                        val isi = t.layoutInput.text.text
                        if (t.didOverflowWidth || (0 until t.lineCount).any { t.isLineEllipsized(it) }) salah += "$l: '$isi' terpotong"
                        (0 until t.lineCount - 1).forEach { b -> val a = t.getLineEnd(b); if (a in 1 until isi.length && isi[a - 1].isLetter() && isi[a].isLetter()) salah += "$l: kata terbelah di '${isi.take(40)}'" }
                    }
                }
            }
        }
        java.io.File("build/gambar/ukuran/$nama.txt").writeText(salah.distinct().joinToString("\n")); assertTrue("$nama:\n" + salah.distinct().joinToString("\n"), salah.isEmpty())
    }
}

private val RILIS = Rilis("1.7.0", "Pemberitahuan pembaruan di tengah layar. Pengaturan lebih rapi dan mudah, dan aplikasi anak punya halaman sendiri dengan pencarian. Layar tetap tertutup saat Home atau Recent diusap. Tulisan lebih rapi saat huruf HP dibesarkan.", "", 2_973_742)
@androidx.compose.runtime.Composable
private fun Tengahkan(isi: @androidx.compose.runtime.Composable () -> Unit) = androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF5B6B78)).padding(20.dp), androidx.compose.ui.Alignment.Center) { isi() }
