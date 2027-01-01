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
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings
import org.robolectric.shadows.ShadowUsageStatsManager.EventBuilder
import java.time.Duration

/** Layar utama bawaan tidak pernah diganti, tetapi anak tetap dikembalikan. Berlaku sama di semua HP. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class)
class KembaliTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val k = Kunci(app)

    @Before fun siapkan() {
        app.getSharedPreferences("naqsya", Context.MODE_PRIVATE).edit().clear().commit(); Naqsya.muat(app)
        Naqsya.selesaiSiap(); Naqsya.simpanAtur(Pengaturan(izin = setOf("game.a"))); Naqsya.diDepan = false; Naqsya.jedaSampai = 0
    }
    private fun izinkan(ya: Boolean) {
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, if (ya) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_IGNORED)
        ShadowSettings.setCanDrawOverlays(ya)
    }

    @Test fun kunciBergantungIzinBukanLayarUtama() {
        izinkan(false); assertFalse(k.terkunci); izinkan(true); assertTrue(k.terkunci)
        ShadowSettings.setCanDrawOverlays(false); assertFalse(k.terkunci)
    }
    /** Diperbarui dari versi yang mengganti layar utama: tanpa izin baru, orang tua diberi tahu dan HP tidak mengaku terkunci. */
    @Test fun diperbaruiDariVersiLama() {
        val nm = shadowOf(app.getSystemService(android.app.NotificationManager::class.java)); val baru = Intent(Intent.ACTION_MY_PACKAGE_REPLACED)
        izinkan(true); Naqsya.ubahModeAnak(true); SaatMenyala().onReceive(app, baru); assertTrue(Naqsya.modeAnak); assertNull(nm.getNotification(PenjagaWaktu.DIBUKA))
        ShadowSettings.setCanDrawOverlays(false); SaatMenyala().onReceive(app, baru); assertFalse(Naqsya.modeAnak); assertNotNull(nm.getNotification(PenjagaWaktu.DIBUKA))
    }
    /** HP yang menahan Naqsya tampil dari latar belakang ketahuan sendiri, tanpa daftar merek. */
    @Test fun hpYangMenahanKetahuan() {
        val p = penjaga(); Naqsya.dilewati = setOf("TERTAHAN", "BATERAI"); lewat(50); umumkan("homekey"); lewat(Tirai.PALING_LAMA + 100); assertTrue(Naqsya.tertahan); assertEquals(setOf("BATERAI"), Naqsya.dilewati)
        p.tirai.segar(); p.tirai.tutup(); ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use { assertFalse("sudah bisa kembali", Naqsya.tertahan) }
    }
    @Test fun izinDicabutDitampilkanApaAdanya() {
        izinkan(false); Naqsya.ubahModeAnak(true)
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use { assertFalse(Naqsya.modeAnak) }
    }
    @Test fun anakDikembalikanDariPeluncurBawaan() {
        izinkan(true); Naqsya.ubahModeAnak(true); Naqsya.setujuiBacaan()
        Robolectric.buildService(PenjagaWaktu::class.java).create().startCommand(0, 1)
        shadowOf(app.getSystemService(UsageStatsManager::class.java)).addEvent(
            EventBuilder.buildEvent().setPackage("peluncur").setTimeStamp(System.currentTimeMillis() - 100).setEventType(UsageEvents.Event.ACTIVITY_RESUMED).build())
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
    /** Anak menekan Home terus-menerus dari layar Naqsya: yang terlihat tetap layar itu, Ahmad tidak pernah muncul. */
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) fun homeBeruntunTetapPotretLayar() {
        val p = penjaga()
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use {
            lewat(1000); org.junit.Assert.assertNotNull("potret disiapkan saat layar diam", Potret.siap)
            repeat(14) { n ->
                umumkan("homekey"); lewat(20); assertTrue("tertutup $n", p.tirai.tampil); assertFalse("Ahmad muncul di tekanan $n", p.tirai.ahmadTampak)
                Naqsya.diDepan = false; lewat(200); Naqsya.diDepan = true; p.tirai.buka(150); lewat(380); assertFalse("Ahmad muncul sesudah $n", p.tirai.ahmadTampak)
            }
            lewat(3000); assertFalse("terbuka lagi setelah berhenti", p.tirai.tampil)
        }
    }
    @Test fun tiraiTidakPernahTertinggal() {
        val p = penjaga(); Naqsya.jedaSampai = 0; umumkan("recentapps"); lewat(1); assertTrue(p.tirai.tampil)
        // Peluncur terus di depan karena Android menolak Naqsya: tirai tetap harus menyerah.
        shadowOf(app.getSystemService(UsageStatsManager::class.java)).addEvent(
            EventBuilder.buildEvent().setPackage("peluncur").setTimeStamp(System.currentTimeMillis() - 100).setEventType(UsageEvents.Event.ACTIVITY_RESUMED).build())
        lewat(Tirai.PALING_LAMA + 100); assertFalse(p.tirai.tampil); lewat(Tirai.ISTIRAHAT - 1000); assertFalse("masih istirahat", p.tirai.tampil)
        Naqsya.diDepan = true; lewat(3000); p.tirai.buka()
        umumkan("homekey"); lewat(1); assertTrue(p.tirai.tampil); Naqsya.ubahModeAnak(false); lewat(600); assertFalse("orang tua keluar", p.tirai.tampil)
    }
    /** Anak menekan Home terus-menerus: tirai tidak boleh menyerah lalu beristirahat selama Naqsya tetap berhasil kembali. */
    @Test fun homeDitekanBerulangTidakMembukaCelah() {
        val p = penjaga(); lewat(50)
        repeat(60) { Naqsya.diDepan = false; umumkan("homekey"); lewat(1); assertTrue("tekanan ke-${it + 1}", p.tirai.tampil); lewat(120); Naqsya.diDepan = true; p.tirai.bangun(); p.tirai.buka(150); lewat(if (it % 3 == 0) 200 else 60) }
        lewat(2000); assertFalse(p.tirai.tampil)
    }
    /** Sudah menyerah sekali, lalu Naqsya kembali: tekanan berikutnya langsung ditutup lagi, tanpa menunggu. */
    @Test fun sesudahKembaliTiraiLangsungSiap() {
        val p = penjaga(); umumkan("homekey"); lewat(Tirai.PALING_LAMA + 100); assertFalse(p.tirai.tampil)
        Naqsya.diDepan = true; p.tirai.bangun(); lewat(100); umumkan("homekey"); lewat(1); assertTrue(p.tirai.tampil)
    }
    @Test fun tidakMenggangguSaatTidakDikunciTeleponAtauSetelan() {
        val p = penjaga(); lewat(50); habiskan()
        umumkan("globalactions"); lewat(1); assertFalse(p.tirai.tampil)
        Naqsya.jedaSampai = android.os.SystemClock.elapsedRealtime() + MENIT; umumkan("homekey"); lewat(1); assertFalse("orang tua di setelan", p.tirai.tampil); Naqsya.jedaSampai = 0
        app.getSystemService(android.media.AudioManager::class.java).mode = android.media.AudioManager.MODE_RINGTONE; umumkan("homekey"); lewat(1); assertFalse("ada telepon", p.tirai.tampil)
        app.getSystemService(android.media.AudioManager::class.java).mode = android.media.AudioManager.MODE_NORMAL
        Naqsya.ubahModeAnak(false); umumkan("homekey"); lewat(1); assertFalse(p.tirai.tampil); assertEquals(0, habiskan())
    }
    /** Usapan Home yang dibatalkan: Naqsya tidak pernah pergi, jadi tirainya harus segera dibuka lagi. */
    @Test fun usapanHomeYangBatalTidakMeninggalkanTirai() {
        val p = penjaga(); Naqsya.diDepan = true; lewat(50); umumkan("homekey"); lewat(1); assertTrue(p.tirai.tampil); lewat(900); assertFalse(p.tirai.tampil)
    }
    /** Rekaman HP: di awal usapan Naqsya sempat dilanjutkan lagi, lalu layar HP tampil 0,4-0,7 detik. Tirai harus tetap menutup sampai Naqsya kembali. */
    @Test fun usapanTidakMembukaTiraiSebelumNaqsyaBenarKembali() {
        val p = penjaga(); Naqsya.diDepan = true; lewat(50); umumkan("fs_gesture"); lewat(5)
        p.tirai.buka(150) // onResume karena Naqsya dimunculkan saat masih di depan
        repeat(12) { lewat(50); assertTrue("masih diusap, ${it * 50} ms", p.tirai.tampil) }
        Naqsya.diDepan = false; p.mungkinDitinggal(); habiskan(); lewat(130)
        assertTrue(p.tirai.tampil); assertTrue("langsung dimunculkan lagi", habiskan() >= 1)
        repeat(20) { lewat(50); assertTrue(p.tirai.tampil) }
        Naqsya.diDepan = true; p.tirai.buka(150); lewat(1000); assertFalse(p.tirai.tampil)
    }
    /** Jari ditahan lama di tengah usapan: layar sudah tidak dipegang Naqsya, jadi tirai menunggu, tetapi tidak selamanya. */
    @Test fun usapanDitahanTetapTertutup() {
        val p = penjaga(); Naqsya.diDepan = true; lewat(50); Naqsya.terfokus = false
        try { umumkan("recentapps"); lewat(1500); assertTrue(p.tirai.tampil); lewat(1500); assertFalse(p.tirai.tampil) } finally { Naqsya.terfokus = true }
    }
    /** Pergi tanpa pengumuman apa pun dari Android: tetap langsung ditutup. Membuka permainan atau setelan tidak. */
    @Test fun pergiTanpaPengumumanLangsungDitutup() {
        val p = penjaga(); lewat(50); Naqsya.diDepan = false; Naqsya.jedaSampai = 0
        Naqsya.sedangMain = true; p.mungkinDitinggal(); lewat(130); assertFalse(p.tirai.tampil); Naqsya.sedangMain = false
        p.mungkinDitinggal(); lewat(130); assertTrue(p.tirai.tampil)
    }
}
