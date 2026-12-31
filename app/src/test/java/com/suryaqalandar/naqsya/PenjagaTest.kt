package com.suryaqalandar.naqsya

import android.app.AppOpsManager
import android.app.Application
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Looper
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowUsageStatsManager.EventBuilder
import java.time.Duration

/** Penguncian tanpa reset HP: penjaga sungguhan dijalankan dengan catatan pemakaian buatan. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class)
class PenjagaTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before fun siapkan() {
        app.getSharedPreferences("naqsya", Context.MODE_PRIVATE).edit().clear().commit(); Naqsya.muat(app)
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, AppOpsManager.MODE_ALLOWED)
        Naqsya.simpanAtur(Pengaturan(izin = setOf("game.a"))); Naqsya.ubahModeAnak(true); Naqsya.setujuiBacaan()
        Naqsya.diDepan = false; Naqsya.sedangMain = false; Naqsya.jedaSampai = 0
        Robolectric.buildService(PenjagaWaktu::class.java).create().startCommand(0, 1)
    }
    // Jam uji berjalan nyata sedangkan detak penjaga semu, jadi kejadian dicatat sedikit lebih awal.
    private fun tampil(paket: String) = shadowOf(app.getSystemService(UsageStatsManager::class.java)).addEvent(
        EventBuilder.buildEvent().setPackage(paket).setTimeStamp(System.currentTimeMillis() - 100).setEventType(UsageEvents.Event.ACTIVITY_RESUMED).build())
    private fun tunggu(detik: Long) = repeat((detik * 2).toInt()) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500)) }
    private fun dibuka() = shadowOf(app).nextStartedActivity

    @Test fun keluarKeLayarUtamaDikembalikan() {
        tampil("peluncur"); tunggu(1); val i = dibuka(); assertEquals(MainActivity::class.java.name, i.component?.className); assertFalse(i.hasCategory(android.content.Intent.CATEGORY_HOME))
    }
    /** Iklan bisa membuka toko, aplikasi belanja, atau browser; perlakuannya sama untuk semua. */
    @Test fun aplikasiApaPunYangDibukaPermainanMenampilkanPintuTerkunci() {
        listOf("com.android.vending", "com.shopee.id", "com.android.chrome", "apa.saja").forEach {
            Naqsya.sedangMain = true; tampil("game.a"); tunggu(2); generateSequence { dibuka() }.count()
            tampil(it); tunggu(1); assertTrue(it, dibuka().getBooleanExtra(MainActivity.PINTU, false)); generateSequence { dibuka() }.count()
        }
    }
    /** Anak sendiri yang menekan Home saat bermain: kembali tanpa pintu terkunci. */
    @Test fun homeSaatBermainTanpaPintuTerkunci() {
        shadowOf(app.packageManager).addResolveInfoForIntent(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_HOME),
            android.content.pm.ResolveInfo().apply { activityInfo = android.content.pm.ActivityInfo().apply { packageName = "peluncur"; name = "Utama"; applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = "peluncur" } } })
        Naqsya.sedangMain = true; tampil("game.a"); tunggu(2); assertNull(dibuka()); tampil("peluncur"); tunggu(1); assertFalse(dibuka().getBooleanExtra(MainActivity.PINTU, true))
    }
    @Test fun gameBolehDanWaktunyaBerjalanLaluHabis() {
        tampil("game.a"); tunggu(120); assertNull(dibuka())
        assertEquals(120.0, Naqsya.hari.terpakai / 1000.0, 2.0)
        Naqsya.simpanHari(Naqsya.hari.copy(terpakai = Naqsya.batas - 1000)); tunggu(3)
        assertFalse(Naqsya.bolehMain); assertNotNull(dibuka())
    }
    @Test fun waktuTidakBerjalanDiNaqsyaDanTidakMencegatSaatDitutup() {
        Naqsya.diDepan = true; tunggu(60); assertEquals(0, Naqsya.hari.terpakai); assertNull(dibuka())
        Naqsya.diDepan = false; Naqsya.ubahModeAnak(false); tampil("peluncur"); tunggu(5); assertNull(dibuka())
    }
    /** Lewat tengah malam: diajak mengaji lagi, tanpa kabar "waktu habis". */
    @Test fun hariBergantiSaatBermain() {
        val nm = shadowOf(app.getSystemService(android.app.NotificationManager::class.java))
        fun besok() = Naqsya.simpanHari(Hari(java.time.LocalDate.now().toString()))
        tampil("game.a"); tunggu(5); besok(); tunggu(2)
        assertNotNull(dibuka()); assertNull(nm.getNotification(PenjagaWaktu.HABIS)); assertEquals(Naqsya.batas, Naqsya.sisa)
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, AppOpsManager.MODE_IGNORED)
        while (dibuka() != null) { }
        Naqsya.sedangMain = true; tunggu(2)
        assertNotNull("tanpa izin lihat pun anak dikembalikan", dibuka()); assertNull(nm.getNotification(PenjagaWaktu.HABIS))
    }

    private fun habiskan() = generateSequence { dibuka() }.count()
    private fun habiskanWaktu() { tampil("game.a"); tunggu(1); Naqsya.simpanHari(Naqsya.hari.copy(terpakai = Naqsya.batas - 400)); tunggu(1); assertFalse(Naqsya.bolehMain) }
    private fun siarkan(a: String) { app.sendBroadcast(android.content.Intent(a)); shadowOf(Looper.getMainLooper()).idle() }

    /** Laporan pengguna: layar mati karena waktu habis, dinyalakan lagi, permainannya malah berlanjut. */
    @Test fun layarDinyalakanLagiSetelahHabisTidakMeneruskanPermainan() {
        habiskanWaktu(); assertTrue("dicoba berkali-kali, tidak sekali saja", habiskan() >= 1); tunggu(4); assertTrue(habiskan() >= 2)
        siarkan(android.content.Intent.ACTION_SCREEN_OFF); assertEquals(1, habiskan())
        tampil("game.a"); siarkan(android.content.Intent.ACTION_SCREEN_ON); siarkan(android.content.Intent.ACTION_USER_PRESENT); assertTrue(habiskan() >= 1)
        repeat(5) { tunggu(3); assertTrue("terus dicoba selama permainan masih di depan", habiskan() >= 1) }
        Naqsya.diDepan = true; tunggu(1); habiskan(); tunggu(10); assertEquals("berhenti begitu Naqsya tampil", 0, habiskan())
        siarkan(android.content.Intent.ACTION_SCREEN_OFF); siarkan(android.content.Intent.ACTION_USER_PRESENT); assertEquals(0, habiskan())
    }
    @Test fun tanpaIzinPunTetapDijagaSetelahHabis() {
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName, AppOpsManager.MODE_IGNORED)
        Naqsya.sedangMain = true; Naqsya.simpanHari(Naqsya.hari.copy(terpakai = Naqsya.batas - 400)); tunggu(1); assertFalse(Naqsya.bolehMain); habiskan()
        repeat(4) { tunggu(4); assertTrue(habiskan() >= 1) }
        siarkan(android.content.Intent.ACTION_USER_PRESENT); assertTrue(habiskan() >= 1)
        Naqsya.jedaSampai = android.os.SystemClock.elapsedRealtime() + MENIT; tunggu(1); habiskan(); tunggu(5); assertEquals("orang tua di setelan", 0, habiskan())
    }
    @Test fun masihAdaWaktuTidakDigangguSaatLayarMenyala() {
        tampil("game.a"); tunggu(1); habiskan()
        siarkan(android.content.Intent.ACTION_SCREEN_OFF); siarkan(android.content.Intent.ACTION_SCREEN_ON); siarkan(android.content.Intent.ACTION_USER_PRESENT); tunggu(3); assertEquals(0, habiskan())
    }

    /** Layar mati lama, lalu dinyalakan: hitungan "permainan memaksa" harus mulai dari nol, tidak langsung mematikan layar lagi. */
    @Test fun layarTidakLangsungMatiLagiSaatDinyalakan() {
        val p = PenjagaWaktu.hidup!!; fun sejak() = org.robolectric.util.ReflectionHelpers.getField<Long>(p, "memaksaSejak")
        habiskanWaktu(); tampil("game.a"); tunggu(2); assertTrue(sejak() > 0)
        val daya = shadowOf(app.getSystemService(android.os.PowerManager::class.java))
        daya.turnScreenOn(false); tunggu(60); assertEquals(0L, sejak()); daya.turnScreenOn(true); tunggu(1); assertTrue(android.os.SystemClock.elapsedRealtime() - sejak() < 2000)
    }

    /** Tombol di layar istirahat menunda matinya layar, tetapi tidak pernah menjadwalkan yang baru. */
    @Test fun layarMatiHanyaSekaliSesudahHabis() {
        val p = PenjagaWaktu.hidup!!
        fun akanMati() = org.robolectric.util.ReflectionHelpers.getField<Boolean>(p, "akanMati")
        habiskanWaktu(); Naqsya.diDepan = true; assertTrue(akanMati())
        p.tundaMatikan(MENIT); tunggu(10); assertTrue("ditunda selama PIN dimasukkan", akanMati()); tunggu(55); assertFalse("tanpa PIN, tetap mati", akanMati())
        p.tundaMatikan(MENIT); assertFalse("sudah lama habis: menekan tombol lalu Batal tidak mematikan layar", akanMati())
        org.robolectric.util.ReflectionHelpers.callInstanceMethod<Unit>(p, "habis"); assertTrue(akanMati()); p.tundaMatikan(0); assertFalse("PIN benar", akanMati())
    }
}
