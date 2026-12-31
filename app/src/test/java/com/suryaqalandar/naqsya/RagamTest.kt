package com.suryaqalandar.naqsya

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pelajaran umum. Tampilan dan permainannya diuji oleh alat/ragam/uji_tampilan.py dan uji_main.py. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RagamTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val isi = app.assets.open("ragam.html").bufferedReader().use { it.readText() }

    @Test fun halamanLengkapTanpaInternet() {
        listOf("naqsyaBuka", "naqsyaMundur", "naqsyaLebar", "HP.baca", "HP.simpan", "HP.tutup", "HP.getar").forEach { assertTrue(it, it in isi) }
        assertEquals("hanya nama ruang SVG", setOf("http://www.w3.org/2000/svg"), Regex("https?://[^\\s\"'`)]+").findAll(isi).map { it.value }.toSet())
        assertFalse("masih ada bagian yang belum terisi", "%%" in isi)
    }
    /** Batas akidah: nama Allah tidak menjadi soal, pilihan jawaban, atau nama gambar. */
    @Test fun namaAllahTidakDijadikanSoal() {
        val naskah = isi.substringAfter("/* Kerangka semua pelajaran umum").replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        assertFalse(Regex("\\bAllah\\b|اللّٰه|اللَّه|malaikat|Malaikat").containsMatchIn(naskah))
    }
    /** Setiap petak di menu belajar harus dikenal halamannya. */
    @Test fun semuaPetakAdaPelajarannya() {
        val dikenal = isi.substringAfter("const PELAJARAN = {").substringBefore("}").split(',').map { it.trim() }.toSet()
        assertEquals(dikenal, KELOMPOK_UMUM.flatMap { it.second }.map { it.id }.toSet() + "pendamping")
    }
    @Test fun catatanDisimpan() {
        val j = JembatanRagam(app, {}) {}
        assertEquals("", j.baca()); j.simpan("{\"tk\":{}}"); assertEquals("{\"tk\":{}}", j.baca()); j.simpan("x".repeat(60_000)); assertEquals("{\"tk\":{}}", j.baca())
    }
}
