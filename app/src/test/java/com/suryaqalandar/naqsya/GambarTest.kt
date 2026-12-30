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
    @Test fun baca() = foto("04-baca") { LayarBaca(Materi.halaman(1, 2), Tahap.SIAP, null, {}, {}, {}, {}, {}) }
    @Test fun bacaSelesai() = foto("05-selesai") { LayarBaca(Materi.halaman(6, 2), Tahap.SELESAI, null, {}, {}, {}, {}, {}) }
    @Test fun bacaSurat() = foto("15-surat") { LayarBaca(Materi.halaman(6, 20), Tahap.MEREKAM, null, {}, {}, {}, {}, {}) }
    @Test fun beranda() = foto("06-beranda") { LayarBeranda(42 * MENIT, 60 * MENIT, mainan, true, true, {}, {}, {}, {}) }
    @Test fun habis() = foto("07-habis") { LayarHabis(true, true, {}, {}, {}) }
    @Test fun mengaji() = foto("08-mengaji") { LayarMengaji(4, 11) {} }
    @Test fun pintu() = foto("09-pintu") { LayarPintu {} }
    @Test fun menu() = foto("10-menu") { LayarMenu(true, "Jilid 1, halaman 2", true, true, {}, {}, {}, {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1500dp-xhdpi") fun atur() = foto("11-atur") { LayarPengaturan(Pengaturan(izin = setOf("Mewarnai")), mainan, false, true, false, Materi.halaman(3, 4), {}, { _, _ -> }, {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w800dp-h1200dp-hdpi") fun tablet() = foto("12-tablet") { LayarBeranda(20 * MENIT, 60 * MENIT, mainan, false, false, {}, {}, {}, {}) }

    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi") fun izin() = foto("13-izin") { LayarIzin(true, false, false, {}, {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi") fun semuaBentuk() = foto("14-bentuk") {
        androidx.compose.foundation.layout.Column { listOf(2 to 1, 3 to 19, 5 to 13, 6 to 3, 6 to 14).forEach { KartuHalaman(Materi.halaman(it.first, it.second)) } }
    }

    @Test fun bulanHarusDiketukLimaKali() {
        var buka = 0
        r.setContent { LayarHabis(false, false, {}, {}) { buka++ } }
        val bulan = r.onNode(SemanticsMatcher("bulan") { n -> n.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }?.label == "Menu orang tua" })
        repeat(4) { bulan.performClick() }; assertEquals(0, buka)
        bulan.performClick(); assertEquals(1, buka)
    }
}
