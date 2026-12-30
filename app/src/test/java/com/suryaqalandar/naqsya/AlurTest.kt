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
    private fun tekan(t: String) { r.onNodeWithText(t).performScrollTo().performClick(); r.waitForIdle() }
    private fun pin(p: String) = p.forEach { tekan(it.toString()) }

    @Test fun pasangLaluMengajiLaluBermainLaluHabis() {
        tekan("Mulai"); pin("4821")
        r.onNodeWithText("Ulangi PIN").assertExists(); pin("1111")
        r.onNodeWithText("PIN tadi tidak sama. Buat lagi dari awal.").assertExists()
        pin("4821"); pin("4821")
        tekan("Sudah saya tulis"); r.onNodeWithText("Mode coba").assertExists()
        tekan("Kunci untuk anak")
        r.onNodeWithText("Ayo mengaji bersama Ahmad!").assertExists(); assertFalse(Naqsya.bolehMain)

        r.runOnUiThread { Naqsya.kirimBacaan() }
        tekan("Panggil Ayah atau Ibu"); pin("0000"); r.onNodeWithText("PIN salah").assertExists(); assertFalse(Naqsya.bolehMain)
        pin("4821"); tekan("Setujui bacaan")
        r.onNodeWithText("menit lagi").assertExists(); assertTrue(Naqsya.bolehMain); assertEquals(2, Naqsya.halaman)

        r.runOnUiThread { Naqsya.simpanHari(Naqsya.hari.copy(terpakai = Naqsya.batas)) }
        r.onNodeWithText("Waktunya istirahat").assertExists(); assertFalse(Naqsya.bolehMain)
    }
}
