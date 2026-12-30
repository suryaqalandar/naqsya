package com.suryaqalandar.naqsya

import android.app.Application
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
}
