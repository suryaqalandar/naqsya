package com.suryaqalandar.naqsya

import android.app.AppOpsManager
import android.app.Application
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Looper
import android.os.Process
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild
import org.robolectric.shadows.ShadowSettings
import org.robolectric.shadows.ShadowUsageStatsManager.EventBuilder
import java.time.Duration

/** Di Xiaomi Naqsya tidak boleh menyentuh layar utama bawaan, tetapi anak tetap dikembalikan. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class)
class XiaomiTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val k = Kunci(app)

    @Before fun siapkan() {
        ShadowBuild.setManufacturer("Xiaomi")
        app.getSharedPreferences("naqsya", Context.MODE_PRIVATE).edit().clear().commit(); Naqsya.muat(app)
        Naqsya.selesaiSiap(); Naqsya.simpanAtur(Pengaturan(izin = setOf("game.a"))); Naqsya.diDepan = false; Naqsya.jedaSampai = 0
    }
    private fun izinkan(ya: Boolean) {
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, if (ya) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_IGNORED)
        ShadowSettings.setCanDrawOverlays(ya)
    }

    @Test fun kunciBergantungIzinBukanLayarUtama() {
        assertFalse(k.pakaiRumah); izinkan(false); assertFalse(k.terkunci); izinkan(true); assertTrue(k.terkunci); assertFalse(k.layarUtama)
        ShadowBuild.setManufacturer("samsung"); assertTrue(k.pakaiRumah); assertFalse(k.terkunci)
    }
    @Test fun versiLamaDilepasDariLayarUtamaDanTetapTerkunci() {
        izinkan(true); k.tawarkanRumah(true); assertTrue(k.layarUtama); Naqsya.ubahModeAnak(true)
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use { assertFalse(k.layarUtama); assertTrue(Naqsya.modeAnak) }
    }
    @Test fun izinDicabutDitampilkanApaAdanya() {
        izinkan(false); Naqsya.ubahModeAnak(true)
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use { assertFalse(Naqsya.modeAnak) }
    }
    @Test fun anakDikembalikanDariPeluncurBawaan() {
        izinkan(true); Naqsya.ubahModeAnak(true); Naqsya.setujuiBacaan()
        Robolectric.buildService(PenjagaWaktu::class.java).create().startCommand(0, 1)
        shadowOf(app.getSystemService(UsageStatsManager::class.java)).addEvent(
            EventBuilder.buildEvent().setPackage("com.miui.home").setTimeStamp(System.currentTimeMillis() - 100).setEventType(UsageEvents.Event.ACTIVITY_RESUMED).build())
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        val i = shadowOf(app).nextStartedActivity
        assertEquals(MainActivity::class.java.name, i.component?.className); assertFalse(i.hasCategory(Intent.CATEGORY_HOME))
    }

    private fun lewat(ms: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    private fun penjaga(): PenjagaWaktu {
        izinkan(true); Naqsya.ubahModeAnak(true); Naqsya.setujuiBacaan()
        return Robolectric.buildService(PenjagaWaktu::class.java).create().startCommand(0, 1).get()
    }
    private fun umumkan(sebab: String) = app.sendBroadcast(@Suppress("DEPRECATION") Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS).putExtra("reason", sebab))
    private fun habiskan() = generateSequence { shadowOf(app).nextStartedActivity }.count()

    @Test fun homeLangsungDitutupTiraiLaluDiulangSampaiKembali() {
        val p = penjaga(); Naqsya.diDepan = true; lewat(50); habiskan()
        umumkan("homekey"); lewat(1); assertTrue("tirai menutup seketika", p.tirai.tampil); assertEquals(1, habiskan())
        Naqsya.diDepan = false; lewat(700); assertTrue(habiskan() >= 2)
        Naqsya.diDepan = true; p.tirai.buka(150); assertTrue(p.tirai.tampil); lewat(200); assertFalse(p.tirai.tampil); lewat(3000); assertEquals("berhenti setelah kembali", 0, habiskan())
    }
    @Test fun tiraiTidakPernahTertinggal() {
        val p = penjaga(); Naqsya.jedaSampai = 0; umumkan("recentapps"); lewat(1); assertTrue(p.tirai.tampil)
        // Peluncur terus di depan karena Android menolak Naqsya: tirai tetap harus menyerah.
        shadowOf(app.getSystemService(UsageStatsManager::class.java)).addEvent(
            EventBuilder.buildEvent().setPackage("com.miui.home").setTimeStamp(System.currentTimeMillis() - 100).setEventType(UsageEvents.Event.ACTIVITY_RESUMED).build())
        lewat(Tirai.PALING_LAMA + 100); assertFalse(p.tirai.tampil); lewat(Tirai.ISTIRAHAT - 1000); assertFalse("masih istirahat", p.tirai.tampil)
        Naqsya.diDepan = true; lewat(3000); p.tirai.buka()
        umumkan("homekey"); lewat(1); assertTrue(p.tirai.tampil); Naqsya.ubahModeAnak(false); lewat(600); assertFalse("orang tua keluar", p.tirai.tampil)
    }
    @Test fun tidakMenggangguSaatTidakDikunciTeleponAtauSetelan() {
        val p = penjaga(); lewat(50); habiskan()
        umumkan("globalactions"); lewat(1); assertFalse(p.tirai.tampil)
        Naqsya.jedaSampai = android.os.SystemClock.elapsedRealtime() + MENIT; umumkan("homekey"); lewat(1); assertFalse("orang tua di setelan", p.tirai.tampil); Naqsya.jedaSampai = 0
        app.getSystemService(android.media.AudioManager::class.java).mode = android.media.AudioManager.MODE_RINGTONE; umumkan("homekey"); lewat(1); assertFalse("ada telepon", p.tirai.tampil)
        app.getSystemService(android.media.AudioManager::class.java).mode = android.media.AudioManager.MODE_NORMAL
        ShadowBuild.setManufacturer("samsung"); umumkan("homekey"); lewat(1); assertFalse(p.tirai.tampil)
        Naqsya.ubahModeAnak(false); ShadowBuild.setManufacturer("Xiaomi"); umumkan("homekey"); lewat(1); assertFalse(p.tirai.tampil); assertEquals(0, habiskan())
    }
    /** Usapan Home yang dibatalkan: Naqsya tidak pernah pergi, jadi tirainya harus segera dibuka lagi. */
    @Test fun usapanHomeYangBatalTidakMeninggalkanTirai() {
        val p = penjaga(); Naqsya.diDepan = true; lewat(50); umumkan("homekey"); lewat(1); assertTrue(p.tirai.tampil); lewat(900); assertFalse(p.tirai.tampil)
    }
    @Test fun merekJugaDikenaliDariNamaDagang() {
        ShadowBuild.setManufacturer("lain"); ShadowBuild.setBrand("POCO"); assertFalse(k.pakaiRumah); ShadowBuild.setBrand("lain"); assertTrue(k.pakaiRumah)
    }
}
