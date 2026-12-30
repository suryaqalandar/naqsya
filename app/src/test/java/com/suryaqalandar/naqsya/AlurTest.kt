package com.suryaqalandar.naqsya

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Dari pemasangan pertama sampai anak boleh bermain, lalu waktu habis, lewat layar yang sebenarnya. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class, qualifiers = "w360dp-h1600dp-xhdpi")
class AlurTest {
    @get:Rule val r = createAndroidComposeRule<MainActivity>()
    private fun tekan(t: String) { val n = r.onNodeWithText(t); try { n.performScrollTo() } catch (e: AssertionError) { }; n.performClick(); r.waitForIdle() }
    private fun pin(p: String) = p.forEach { tekan(it.toString()) }

    @Test fun pasangLaluMengajiLaluBermainLaluHabis() {
        tekan("Mulai"); pin("4821")
        r.onNodeWithText("Ulangi PIN").assertExists(); pin("1111")
        r.onNodeWithText("PIN tadi tidak sama. Buat lagi dari awal.").assertExists()
        pin("4821"); pin("4821")
        tekan("Sudah saya tulis"); r.onNodeWithText("Aktifkan penguncian").assertExists(); tekan("Nanti saja"); r.onNodeWithText("HP belum terkunci").assertExists()
        tekan("Kunci untuk anak")
        r.onNodeWithText("Ayo mengaji bersama Ahmad!").assertExists(); assertFalse(Naqsya.bolehMain)

        r.runOnUiThread { Naqsya.kirimBacaan() }
        tekan("Panggil Ayah atau Ibu"); pin("0000"); r.onNodeWithText("PIN salah").assertExists(); assertFalse(Naqsya.bolehMain)
        pin("4821"); tekan("Setujui bacaan")
        r.onNodeWithText("menit lagi").assertExists(); assertTrue(Naqsya.bolehMain); assertEquals(2, Naqsya.halaman)

        // Orang tua bisa masuk menu kapan saja, tanpa menunggu waktu habis.
        r.onNodeWithContentDescription("Menu orang tua").performClick(); pin("4821")
        r.onNodeWithText("Tutup Naqsya").assertExists(); tekan("Kembali ke layar anak")

        r.runOnUiThread { Naqsya.simpanHari(Naqsya.hari.copy(terpakai = Naqsya.batas)) }
        r.onNodeWithText("Waktunya istirahat").assertExists(); assertFalse(Naqsya.bolehMain)

        r.onNodeWithContentDescription("Menu orang tua").performClick(); pin("4821"); tekan("Tutup Naqsya")
        assertFalse(Naqsya.modeAnak); assertTrue(r.activity.isFinishing)
    }
}
