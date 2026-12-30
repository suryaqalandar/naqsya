package com.suryaqalandar.naqsya

import androidx.test.core.app.ApplicationProvider
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Menggambar tiap layar ke build/gambar supaya tampilannya bisa diperiksa. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h760dp-xhdpi")
class GambarTest {
    init { Materi.muat(ApplicationProvider.getApplicationContext()) }
    @get:Rule val r = createAndroidComposeRule<ComponentActivity>()
    private fun foto(nama: String, isi: @Composable () -> Unit) {
        r.setContent(isi); r.onRoot().captureRoboImage("build/gambar/$nama.png")
    }
    private fun ikon(w: Color) = ImageBitmap(144, 144).also { Canvas(it).drawRect(0f, 0f, 144f, 144f, Paint().apply { color = w }) }
    private val mainan = listOf("Murattal" to W.Tua, "Kisah Nabi" to W.Matahari, "Mewarnai" to W.Putih, "Balap Roket" to W.Biru).map { Mainan(it.first, it.first, ikon(it.second)) }

    @Test fun sambutan() = foto("01-sambutan") { LayarSambutan {} }
    @Test fun pin() = foto("02-pin") { LayarPin("PIN orang tua", lupa = {}, batal = {}) { null } }
    @Test fun kode() = foto("03-kode") { LayarKode("48210937") {} }
    @Test fun baca() = foto("04-baca") { LayarMengaji(Materi.halaman(1, 2), { _, _ -> }, {}, {}, {}) }
    @Test fun bacaTajwid() = foto("05-tajwid") { LayarMengaji(Materi.halaman(6, 2), { _, _ -> }, {}, {}, {}) }
    /** Hanya berjalan di komputer yang menyimpan berkas bukunya. */
    @Test fun buku() {
        val f = java.io.File("/home/claude/Buku-Iqro-Naqsya.zip"); org.junit.Assume.assumeTrue(f.exists())
        val c = ApplicationProvider.getApplicationContext<Application>()
        try {
            assertEquals(83, Materi.pasang(c, f.inputStream()))
            r.setContent { LayarMengaji(Materi.halaman(2, 14), { _, _ -> }, {}, {}, {}) }
            r.waitUntil(10_000) { r.onAllNodes(hasContentDescription("Jilid 2 halaman 16")).fetchSemanticsNodes().isNotEmpty() }
            r.onRoot().captureRoboImage("build/gambar/16-buku.png")
        } finally { java.io.File(c.filesDir, "buku").deleteRecursively(); Materi.muat(c) }
    }
    @Test fun pilihHalaman() {
        r.setContent { LayarMengaji(Materi.halaman(6, 20), { _, _ -> }, null, {}, {}) }
        r.onNode(hasContentDescription("Pilih halaman")).performClick(); r.waitForIdle(); r.onRoot().captureRoboImage("build/gambar/15-pilih.png")
    }
    @Test fun beranda() = foto("06-beranda") { LayarBeranda(42 * MENIT, 60 * MENIT, mainan, {}, {}, {}) }
    @Test fun habis() = foto("07-habis") { LayarHabis({}, {}) }
    @Test fun pintu() = foto("09-pintu") { LayarPintu {} }
    @Test @Config(qualifiers = "w360dp-h1500dp-xhdpi") fun atur() = foto("11-atur") { LayarPengaturan(Pengaturan(izin = setOf("Mewarnai")), mainan, true, false, true, "Buku terpasang: Jilid 1 hal. 5-36; Jilid 2 hal. 3-32; Jilid 3 hal. 3-23.", true, {}, {}, {}, {}, {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w800dp-h1200dp-hdpi") fun tablet() = foto("12-tablet") { LayarBeranda(20 * MENIT, 60 * MENIT, mainan, {}, {}, {}) }

    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi") fun izin() = foto("13-izin") { LayarIzin(false, false, {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi") fun semuaBentuk() = foto("14-bentuk") {
        androidx.compose.foundation.layout.Column { listOf(1 to 4, 3 to 8, 3 to 20, 3 to 21, 6 to 17).forEach { KartuHalaman(Materi.halaman(it.first, it.second)) } }
    }

    @Test fun bulanHarusDiketukLimaKali() {
        var buka = 0
        r.setContent { LayarHabis({}) { buka++ } }
        val bulan = r.onNode(SemanticsMatcher("bulan") { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }?.label == "Menu orang tua" })
        repeat(4) { bulan.performClick() }; assertEquals(0, buka)
        bulan.performClick(); assertEquals(1, buka)
    }
}
