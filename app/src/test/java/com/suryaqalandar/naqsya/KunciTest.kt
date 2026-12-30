package com.suryaqalandar.naqsya

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class)
class KunciTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val p get() = app.getSharedPreferences("naqsya", Context.MODE_PRIVATE)

    @Before fun siapkan() { p.edit().clear().commit(); Naqsya.muat(app); Naqsya.ubahModeAnak(true) }

    @Test fun layarUtamaHanyaSelamaDikunci() {
        val k = Kunci(app)
        assertFalse(k.layarUtama); k.tawarkanRumah(true); assertTrue(k.layarUtama); k.tawarkanRumah(false); assertFalse(k.layarUtama)
    }
    @Test fun tidakMemintaMikrofonTeleponAtauInternet() {
        val izin = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions!!.toList()
        listOf("RECORD_AUDIO", "CALL_PHONE", "INTERNET", "SYSTEM_ALERT_WINDOW").forEach { assertFalse(it, "android.permission.$it" in izin) }
    }
    @Test fun dataVersiLamaTetapTerbaca() {
        p.edit().putString("bacaan", "MENUNGGU").putString("tanggal", LocalDate.now().toString()).putInt("halaman", 4).putString("ayah", "0812").commit()
        Naqsya.muat(app); assertEquals(Bacaan.BELUM, Naqsya.hari.bacaan); assertEquals(1 to 4, Naqsya.jilid to Naqsya.halaman)
    }
    @Test fun keadaanTetapSetelahDinyalakanUlang() {
        Naqsya.setujuiBacaan(); Naqsya.simpanHari(Naqsya.hari.pakai(4 * MENIT)); Naqsya.simpanPin("4821")
        val sebelum = Naqsya.hari; Naqsya.muat(app)
        assertEquals(sebelum, Naqsya.hari); assertEquals(2, Naqsya.halaman); assertTrue(Naqsya.modeAnak); assertTrue(Naqsya.periksaPin("4821"))
    }
    @Test fun jilidDanHalamanBebasDipilih() {
        Naqsya.pindahBacaan(5, 9); assertEquals(5 to 9, Naqsya.jilid to Naqsya.halaman)
        Naqsya.setujuiBacaan(); assertEquals(5 to 10, Naqsya.jilid to Naqsya.halaman)
        Naqsya.pindahBacaan(2, 99); assertEquals(Materi.jilid[1].size, Naqsya.halaman)
    }
    @Test fun enamJilidUrutSampaiTamat() {
        assertEquals(6, Materi.jilid.size)
        var h = Materi.halaman(1, 1); val dilalui = mutableListOf(h)
        repeat(Materi.jilid.sumOf { it.size } - 1) { h = Materi.sesudah(h); dilalui += h }
        assertEquals(Materi.jilid.flatten(), dilalui); assertEquals("Surat Al-Fatihah", Materi.sesudah(h).judul)
        val sebelum = mutableSetOf<String>()
        Materi.jilid[0].forEach { x -> sebelum += x.baru.map { it.first }; assertTrue(sebelum.containsAll(x.latihan)) }
        assertEquals(28, sebelum.size)
    }
    @Test fun bukuDariZipMenggantikanBawaan() {
        val b = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(b).use { z -> listOf("1/05.webp", "1/06.webp", "3/03.webp", "../jahat.webp", "2/x.webp", "7/01.webp").forEach { z.putNextEntry(java.util.zip.ZipEntry(it)); z.write(1); z.closeEntry() } }
        try {
            assertEquals(3, Naqsya.pasangBuku(b.toByteArray().inputStream())); assertTrue(Materi.dariBuku)
            assertEquals(listOf(2, 0, 1, 0, 0, 0), Materi.jilid.map { it.size })
            Naqsya.pindahBacaan(1, 1); assertEquals(5, Naqsya.bacaan.cetak); Naqsya.setujuiBacaan(); assertEquals(6, Naqsya.bacaan.cetak)
            Naqsya.setujuiBacaan(); assertEquals(3 to 3, Naqsya.bacaan.jilid to Naqsya.bacaan.cetak); Naqsya.setujuiBacaan(); assertEquals(3, Naqsya.jilid)
            assertEquals(0, Naqsya.pasangBuku("bukan zip".byteInputStream())); assertTrue(Materi.dariBuku)
            Naqsya.pilihSumber(false); assertFalse(Materi.dariBuku); assertTrue(Materi.adaBuku); Naqsya.pindahBacaan(4, 2)
            Naqsya.pilihSumber(true); assertEquals("buku ingat halamannya sendiri", 3 to 3, Naqsya.bacaan.jilid to Naqsya.bacaan.cetak)
            Naqsya.pilihSumber(false); Naqsya.muat(app); assertEquals(4 to 2, Naqsya.jilid to Naqsya.halaman)
        } finally { java.io.File(app.filesDir, "buku").deleteRecursively(); Materi.muat(app) }
        assertFalse(Materi.dariBuku)
    }
    @Test fun yaDanWawuMatiSelaluBersukun() {
        val semua = Materi.jilid.flatten().flatMap { it.latihan + it.baru.map { b -> b.first } }
        // Ya mati hanya boleh tanpa sukun bila sesudahnya hamzah wasal, karena di situ tidak dibaca panjang.
        semua.forEach { t -> t.split(" ").zip(t.split(" ").drop(1) + "").forEach { (w, lanjut) ->
            if (Regex("\u0650\u064A(?![\u064B-\u0652\u0670])").containsMatchIn(w)) assertTrue("$t: $w", lanjut.startsWith("\u0627")) } }
        assertTrue(semua.none { Regex("\u0644\u0651\u064E\u0647[\u0656\u0657]").containsMatchIn(it) })
        assertTrue(Materi.jilid.flatten().all { it.petunjuk.isNotBlank() })
    }
    @Test fun limaKaliSalahPinHarusMenunggu() {
        Naqsya.simpanPin("4821"); repeat(5) { assertFalse(Naqsya.periksaPin("0000")) }
        assertTrue(Naqsya.tungguPin() > 0); assertFalse("PIN benar pun ditolak selama menunggu", Naqsya.periksaPin("4821"))
    }
}
