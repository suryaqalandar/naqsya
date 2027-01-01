package com.suryaqalandar.naqsya

import android.content.Context
import android.media.AudioManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Kapan Naqsya berbunyi dan kapan harus hening. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class, qualifiers = "w360dp-h1600dp-xhdpi")
class SuaraTest {
    @get:Rule val r = createAndroidComposeRule<ComponentActivity>()
    private val c = ApplicationProvider.getApplicationContext<Context>()
    private val audio = c.getSystemService(AudioManager::class.java)

    @Before fun siapkan() {
        c.getSharedPreferences("naqsya", Context.MODE_PRIVATE).edit().clear().commit(); Naqsya.muat(c)
        Suara.siapkan(c); Suara.terakhir = null; audio.ringerMode = AudioManager.RINGER_MODE_NORMAL
    }

    @Test fun mengikutiVolumeMediaDanBisaDimatikan() {
        // Mode senyap dan getar tidak menghalangi; kerasnya diatur volume media.
        listOf(AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_VIBRATE).forEach { audio.ringerMode = it; Suara.terakhir = null; Suara.main("benar"); assertEquals("benar", Suara.terakhir) }; Suara.terakhir = null
        audio.mode = AudioManager.MODE_IN_CALL; Suara.main("benar"); assertNull("sedang menelepon", Suara.terakhir); audio.mode = AudioManager.MODE_NORMAL
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0); assertTrue(Suara.volumeNol(c)); audio.setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0); assertFalse(Suara.volumeNol(c))
        audio.ringerMode = AudioManager.RINGER_MODE_NORMAL; Naqsya.simpanAtur(Naqsya.atur.copy(suara = false)); Naqsya.muat(c); assertFalse(Naqsya.atur.suara)
        Suara.main("benar"); assertNull("dimatikan orang tua", Suara.terakhir); Suara.main("tidak ada"); assertNull(Suara.terakhir)
    }
    @Test fun semuaNamaDariPelajaranAda() {
        val isi = c.assets.open("ragam.html").bufferedReader().use { it.readText() }
        val nama = Regex("""bunyi\('([a-z]+)'\)""").findAll(isi).map { it.groupValues[1] }.toSet() + (0..9).map { "hitung$it" }
        assertTrue(nama.toString(), nama.containsAll(listOf("ketuk", "benar", "belum", "kertas", "gores")))
        nama.forEach { Suara.terakhir = null; Suara.main(it); assertEquals(it, Suara.terakhir) }
    }
    @Test fun layarAnakBerbunyi() {
        r.setContent { LayarBeranda(42 * MENIT, 60 * MENIT, emptyList(), {}, {}, {}) }
        r.onNodeWithText("Belajar lagi").performClick(); assertEquals("ketuk", Suara.terakhir)
    }
    @Test fun saatMengajiHening() {
        var t by mutableStateOf(Tempat()); r.setContent { LayarBelajar(t, { t = it }, {}, {}, {}) }
        r.onNodeWithText("Doa harian").performClick(); assertEquals("menu boleh berbunyi", "ketuk", Suara.terakhir); Suara.terakhir = null
        r.onNodeWithText("Sebelum makan").performClick(); r.onNodeWithContentDescription("Berikutnya").performClick(); r.waitForIdle(); assertNull("bacaan hening", Suara.terakhir)
    }
    @Test fun layarOrangTuaHening() {
        r.setContent { LayarYakin(60, 1, 0, {}) {} }; r.onAllNodes(hasClickAction()).onFirst().performClick(); assertNull(Suara.terakhir)
    }
    @Test fun bintangBerbunyiSaatSampai() {
        Naqsya.setujuiBacaan(); r.mainClock.autoAdvance = false
        r.setContent { LayarSelesai(60) {} }; r.mainClock.advanceTimeBy(600); assertNull(Suara.terakhir); r.mainClock.advanceTimeBy(1200); assertEquals("bintang", Suara.terakhir)
    }
}
