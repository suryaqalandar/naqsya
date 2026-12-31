package com.suryaqalandar.naqsya

import android.app.Application
import androidx.compose.ui.test.*
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class)
class PembaruanTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val asli = Pembaruan.sumber
    @get:org.junit.Rule val r = androidx.compose.ui.test.junit4.createEmptyComposeRule()
    @Volatile private var kode = 200; @Volatile private var isi = ""
    private val server = ServerSocket(0, 8, InetAddress.getLoopbackAddress()).also { s ->
        Pembaruan.sumber = "http://127.0.0.1:${s.localPort}/versi.json"
        thread(isDaemon = true) { try { while (true) s.accept().use { k ->
            val r = k.getInputStream().bufferedReader(); while (!r.readLine().isNullOrEmpty()) { }
            val b = isi.toByteArray(); k.getOutputStream().run { write("HTTP/1.1 $kode X\r\nContent-Length: ${b.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(b); flush() }
        } } catch (e: java.io.IOException) { } }
    }
    @After fun tutup() { server.close(); Pembaruan.sumber = asli }
    private fun rilis(v: String) = """{"versi":"$v","catatan":"Catatan","berkas":"Naqsya-$v.apk","ukuran":25000000}"""
    private fun cek(k: Int, j: String): StatusPembaruan { kode = k; isi = j; runBlocking { Pembaruan.cek(app) }; return Pembaruan.status }

    @Test fun versiDibandingkanSebagaiAngka() {
        assertTrue(lebihBaru("0.18.0", "0.9.5")); assertTrue(lebihBaru("v1.0", "0.18.0")); assertTrue(lebihBaru("0.18.1", "0.18"))
        assertFalse(lebihBaru("0.18.0", "0.18.0")); assertFalse(lebihBaru("0.18", "0.18.0")); assertFalse(lebihBaru("0.17.9", "0.18.0"))
    }
    @Test fun hasilPemeriksaan() {
        val ada = (cek(200, rilis("99.0.0")) as StatusPembaruan.Ada).rilis
        assertEquals("99.0.0", ada.versi); assertEquals(Pembaruan.sumber.replace("versi.json", "Naqsya-99.0.0.apk"), ada.alamat)
        assertEquals(StatusPembaruan.Terbaru, cek(200, rilis(Pembaruan.versi(app)))); assertEquals(StatusPembaruan.Terbaru, cek(200, rilis("0.1.0")))
        assertTrue((cek(404, "") as StatusPembaruan.Gagal).pesan.startsWith("Belum ada"))
        assertTrue((cek(500, "") as StatusPembaruan.Gagal).pesan.startsWith("Tidak bisa")); assertTrue(cek(200, "<html>") is StatusPembaruan.Gagal)
    }
    @Test fun berkasAsingAtauTanpaHttpsDitolak() {
        val f = File(app.cacheDir, "x.apk").apply { writeText("bukan apk") }; assertFalse(Pembaruan.sah(app, f))
        runBlocking { Pembaruan.unduh(app, Rilis("99.0.0", "", "http://contoh/Naqsya.apk", 1)) }
        assertTrue((Pembaruan.status as StatusPembaruan.Gagal).pesan.contains("bukan Naqsya")); assertFalse(File(app.cacheDir, "pembaruan/naqsya.apk").exists())
    }
    @Test fun berkasYangHilangDitawarkanUnduhLagi() {
        assertFalse(Pembaruan.masihAda(app)); assertTrue((Pembaruan.status as StatusPembaruan.Gagal).pesan.contains("unduh lagi"))
        assertTrue("dari versi uji ke rilis", lebihBaru("1.4.0", "1.3.14 uji"))
    }
    private fun otomatis(v: String, kini: Long) { kode = 200; isi = rilis(v); runBlocking { Pembaruan.cekOtomatis(app, kini) } }
    private val jam = 3_600_000L; private val awal = 1_800_000_000_000L
    private fun kosongkan() { app.getSharedPreferences("pembaruan", 0).edit().clear().commit(); Pembaruan.tampil = false; cek(200, rilis("0.1.0")) }

    @Test fun diberitahuSekaliLaluBesokLagi() {
        kosongkan(); otomatis("0.1.0", awal); assertFalse(Pembaruan.tampil)
        otomatis("99.0.0", awal + 60_000); assertFalse("baru saja diperiksa", Pembaruan.tampil)
        otomatis("99.0.0", awal + jam); assertTrue(Pembaruan.tampil); Pembaruan.nanti(app, awal + jam); assertFalse(Pembaruan.tampil)
        otomatis("99.0.0", awal + 3 * jam); assertFalse("ditunda sehari", Pembaruan.tampil); assertTrue("tetap ada di Pengaturan", Pembaruan.status is StatusPembaruan.Ada)
        otomatis("99.0.1", awal + 5 * jam); assertTrue("versi lebih baru lagi", Pembaruan.tampil); Pembaruan.nanti(app, awal + 5 * jam)
        otomatis("99.0.1", awal + 30 * jam); assertTrue("besoknya", Pembaruan.tampil); Pembaruan.nanti(app, awal + 30 * jam)
        otomatis("99.0.1", awal); assertTrue("jam HP dimundurkan", Pembaruan.tampil); kosongkan()
    }
    @Test fun tanpaInternetDiamSaja() {
        kosongkan(); kode = 500; isi = ""; runBlocking { Pembaruan.cekOtomatis(app, awal) }
        assertEquals(StatusPembaruan.Terbaru, Pembaruan.status); assertFalse(Pembaruan.tampil)
        otomatis("99.0.0", awal + 1000); assertTrue("kegagalan tidak menunda pemeriksaan berikutnya", Pembaruan.tampil); kosongkan()
    }
    @Test fun catatanMenjadiButir() = assertEquals(listOf("Versi 1.6.2 lebih rapi", "Dua", "Tiga"), butirCatatan("Versi 1.6.2 lebih rapi. Dua.\nTiga."))

    /** Muncul di layar orang tua, tidak pernah di layar anak. */
    @Test @Config(qualifiers = "w360dp-h800dp-xhdpi") fun hanyaDiLayarOrangTua() {
        kosongkan(); kode = 200; isi = rilis("99.0.0"); Naqsya.muat(app); Naqsya.selesaiSiap()
        fun buka(uji: () -> Unit) = androidx.test.core.app.ActivityScenario.launch<MainActivity>(android.content.Intent(app, MainActivity::class.java).putExtra(MainActivity.PINTU, true)).use { uji() }
        try {
            org.robolectric.Shadows.shadowOf(app.getSystemService(android.app.AppOpsManager::class.java)).setMode(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_ALLOWED)
            org.robolectric.shadows.ShadowSettings.setCanDrawOverlays(true)
            Naqsya.ubahModeAnak(true); Pembaruan.tampil = true; cek(200, rilis("99.0.0"))
            buka { r.waitForIdle(); assertTrue(Naqsya.modeAnak); assertTrue(Pembaruan.tampil); r.onNodeWithText("Ada pembaruan").assertDoesNotExist() }
            kosongkan(); isi = rilis("99.0.0"); Naqsya.ubahModeAnak(false)
            buka {
                r.waitUntil(15_000) { r.onAllNodesWithText("Ada pembaruan").fetchSemanticsNodes().isNotEmpty() }
                r.onNodeWithText("Naqsya 99.0.0 · 25 MB").assertExists(); r.onNodeWithText("Perbarui").assertIsDisplayed()
                val b = r.onNodeWithText("Perbarui").fetchSemanticsNode().boundsInWindow; assertTrue("selebar layar: $b", b.width > 500)
                r.onNodeWithText("Ada pembaruan").fetchSemanticsNode().let { assertTrue("judul satu baris: ${it.boundsInWindow}", it.boundsInWindow.height < 60) }
                r.onNodeWithText("Nanti").performClick(); r.waitForIdle(); r.onNodeWithText("Ada pembaruan").assertDoesNotExist(); r.onNodeWithText("Naqsya sedang ditutup").assertExists()
            }
        } finally { Naqsya.ubahModeAnak(false); kosongkan() }
    }
}
