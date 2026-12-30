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
    @Test fun limaKaliSalahPinHarusMenunggu() {
        Naqsya.simpanPin("4821"); repeat(5) { assertFalse(Naqsya.periksaPin("0000")) }
        assertTrue(Naqsya.tungguPin() > 0); assertFalse("PIN benar pun ditolak selama menunggu", Naqsya.periksaPin("4821"))
    }
}
