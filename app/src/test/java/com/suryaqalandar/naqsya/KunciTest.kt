package com.suryaqalandar.naqsya

import android.app.Application
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class)
class KunciTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val dpm = app.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(app, KunciAdmin::class.java)
    private val kunci = Kunci(app)

    @Before fun siapkan() {
        app.getSharedPreferences("naqsya", Context.MODE_PRIVATE).edit().clear().commit()
        Naqsya.muat(app); shadowOf(dpm).setDeviceOwner(admin)
        Naqsya.simpanAtur(Pengaturan(izin = setOf("game.a", Kunci.PLAY))); Naqsya.ubahModeAnak(true)
    }
    private fun daftar() = dpm.getLockTaskPackages(admin).toSet()

    @Test fun gameTertutupSampaiBacaanDisetujuiDanSaatWaktuHabis() {
        kunci.pasang(); assertEquals(setOf(app.packageName), daftar())
        Naqsya.kirimBacaan(); kunci.segarkanDaftar(); assertFalse("game.a" in daftar())
        Naqsya.setujuiBacaan(); kunci.segarkanDaftar(); assertEquals(setOf(app.packageName, "game.a"), daftar())
        Naqsya.simpanHari(Naqsya.hari.copy(terpakai = Naqsya.batas)); kunci.segarkanDaftar(); assertEquals(setOf(app.packageName), daftar())
        Naqsya.tambahWaktu(15); kunci.segarkanDaftar(); assertTrue("game.a" in daftar())
    }
    @Test fun playStoreTidakPernahMasukDaftar() {
        kunci.pasang(); Naqsya.setujuiBacaan(); kunci.segarkanDaftar(); assertFalse(Kunci.PLAY in daftar())
    }
    @Test fun tautanPlayStoreJatuhKePintuTerkunci() {
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=x"))
        assertTrue(app.packageManager.queryIntentActivities(i, PackageManager.MATCH_DEFAULT_ONLY).isEmpty())
        kunci.pasang()
        assertEquals(PintuTerkunciActivity::class.java.name, app.packageManager.queryIntentActivities(i, PackageManager.MATCH_DEFAULT_ONLY).single().activityInfo.name)
    }
    @Test fun keadaanTetapSetelahDinyalakanUlang() {
        Naqsya.setujuiBacaan(); Naqsya.simpanHari(Naqsya.hari.pakai(4 * MENIT)); Naqsya.simpanPin("4821")
        val sebelum = Naqsya.hari; Naqsya.muat(app)
        assertEquals(sebelum, Naqsya.hari); assertEquals(LocalDate.now().toString(), Naqsya.hari.tanggal)
        assertEquals(2, Naqsya.halaman); assertTrue(Naqsya.modeAnak); assertTrue(Naqsya.periksaPin("4821"))
    }
    @Test fun enamJilidUrutSampaiTamat() {
        assertEquals(6, Materi.jilid.size)
        var h = Materi.halaman(1, 1); val dilalui = mutableListOf(h)
        repeat(Materi.jilid.sumOf { it.size } - 1) { h = Materi.sesudah(h); dilalui += h }
        assertEquals(Materi.jilid.flatten(), dilalui); assertEquals("Surat Al-Fatihah", Materi.sesudah(h).judul)
        Materi.jilid.flatten().forEach { x -> assertTrue("${x.jilid}/${x.nomor}", x.latihan.size >= 4 && x.latihan.none { it.isBlank() }) }
        val sebelum = mutableSetOf<String>()
        Materi.jilid[0].forEach { x -> sebelum += x.baru.map { it.first }; assertTrue(sebelum.containsAll(x.latihan)) }
        assertEquals(28, sebelum.size)
    }
    @Test fun limaKaliSalahPinHarusMenunggu() {
        Naqsya.simpanPin("4821"); repeat(5) { assertFalse(Naqsya.periksaPin("0000")) }
        assertTrue(Naqsya.tungguPin() > 0); assertFalse("PIN benar pun ditolak selama menunggu", Naqsya.periksaPin("4821"))
    }
}
