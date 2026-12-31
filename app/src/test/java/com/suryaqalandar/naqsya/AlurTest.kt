package com.suryaqalandar.naqsya

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Dari pemasangan pertama, mengaji, bermain, waktu habis, sampai keluar, lewat layar yang sebenarnya. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = NaqsyaApp::class, qualifiers = "w360dp-h1600dp-xhdpi")
class AlurTest {
    @get:Rule val r = createEmptyComposeRule()
    init { Pembaruan.sumber = "http://127.0.0.1:1/versi.json" }  // tes tidak bergantung pada internet
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private fun tekan(t: String) { val n = r.onNodeWithText(t); try { n.performScrollTo() } catch (e: AssertionError) { }; n.performClick(); r.waitForIdle() }
    private fun ketuk(uraian: String) { r.onNodeWithContentDescription(uraian).performClick(); r.waitForIdle() }
    private fun pin(p: String) = p.forEach { tekan(it.toString()) }
    private fun ada(t: String) = try { r.onNodeWithText(t).assertExists() } catch (e: AssertionError) { throw AssertionError("tidak ada: $t; yang tampil: " + r.onAllNodes(androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text)).fetchSemanticsNodes().map { it.config[androidx.compose.ui.semantics.SemanticsProperties.Text] }) }
    private fun izinkan() {
        shadowOf(app.getSystemService(android.app.AppOpsManager::class.java)).setMode(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_ALLOWED)
        org.robolectric.shadows.ShadowSettings.setCanDrawOverlays(true)
    }
    private fun admin() = shadowOf(app.getSystemService(android.app.admin.DevicePolicyManager::class.java)).setActiveAdmin(android.content.ComponentName(app, KunciAdmin::class.java))
    private fun gerigi() { r.onNodeWithContentDescription("Menu orang tua").performClick(); r.waitForIdle() }

    @Test fun pasangLaluMengajiLaluBermainLaluKeluar() {
        app.getSharedPreferences("naqsya", Context.MODE_PRIVATE).edit().clear().commit(); Naqsya.muat(app)
        shadowOf(app.getSystemService(android.app.AppOpsManager::class.java))
            .setMode(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_IGNORED)
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use { s ->
            tekan("Mulai"); pin("4821"); ada("Ulangi PIN"); pin("1111"); ada("PIN tadi tidak sama. Buat lagi dari awal."); pin("4821"); pin("4821")
            // Panduan: satu izin per layar. Yang wajib boleh ditunda, tetapi belum bisa mengunci.
            fun kembali() { s.moveToState(androidx.lifecycle.Lifecycle.State.STARTED); s.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED); r.waitForIdle() }
            fun dibuka(a: String) = assertTrue(a, generateSequence { shadowOf(app).nextStartedActivity }.toList().any { it.action == a })
            tekan("Sudah saya tulis"); ada("Langkah 1 dari 5"); ada("Kenali aplikasi yang dibuka"); r.onNodeWithText("Lewati").assertDoesNotExist(); tekan("Nanti saja"); ada("Izin belum lengkap")
            tekan("Kunci untuk anak"); assertFalse(Naqsya.modeAnak); ada("Langkah 1 dari 5")
            r.onNodeWithText("Sakelarnya abu-abu?").assertDoesNotExist(); tekan("Buka sekarang"); dibuka(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS)
            kembali(); ada("Langkah 1 dari 5"); ada("Sakelarnya abu-abu?")
            shadowOf(app.getSystemService(android.app.AppOpsManager::class.java)).setMode(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), app.packageName, android.app.AppOpsManager.MODE_ALLOWED)
            kembali(); ada("Langkah 2 dari 5"); ada("Kembali saat Home ditekan"); r.onNodeWithText("Sakelarnya abu-abu?").assertDoesNotExist(); tekan("Buka sekarang"); dibuka(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            izinkan(); kembali(); ada("Tetap berjalan"); assertFalse(Naqsya.modeAnak); tekan("Lewati"); ada("Hanya Anda yang bisa mencopot"); admin(); kembali(); ada("Tolak iklan"); assertFalse(Naqsya.modeAnak); tekan("Lewati"); assertFalse(Naqsya.atur.tolakIklan)
            assertTrue("semua beres: langsung mengunci", Naqsya.modeAnak); assertEquals(setOf("BATERAI", "IKLAN"), Naqsya.dilewati)
        }

        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use { s ->
            tekan("Assalamu'alaikum!"); ada("Ayo belajar bersama Ahmad!"); r.onNodeWithText("Sudah belajar").assertDoesNotExist()
            tekan("Doa harian"); tekan("Sebelum tidur"); ada("Sudah belajar"); ketuk("Berikutnya"); ada("Bangun tidur")
            s.onActivity { it.onBackPressedDispatcher.onBackPressed() }; r.waitForIdle(); ada("Sebelum makan")
            s.onActivity { it.onBackPressedDispatcher.onBackPressed() }; r.waitForIdle(); ada("Doa harian: Bangun tidur")
            tekan("Jilid 1-6")
            ketuk("Pilih halaman"); ketuk("Jilid 3"); ada("Jilid 3, halaman 1")
            ketuk("Buka halaman 17"); ada("Jilid 3, halaman 17")
            ketuk("Ukuran tulisan"); ketuk("Perbesar tulisan"); ketuk("Perbesar tulisan"); ketuk("Perkecil tulisan"); assertEquals(UKURAN_AWAL + 1, Naqsya.ukuran(Materi.JILID)); Naqsya.muat(app); assertEquals(UKURAN_AWAL + 1, Naqsya.ukuran(Materi.JILID)); repeat(9) { ketuk("Perbesar tulisan") }; assertEquals(UKURAN.lastIndex, Naqsya.ukuran(Materi.JILID))
            tekan("Sudah mengaji"); pin("0000"); ada("PIN salah"); assertFalse(Naqsya.bolehMain)
            pin("4821"); ada("Alhamdulillah!"); tekan("Alhamdulillah!"); ada("menit lagi"); assertTrue(Naqsya.bolehMain); assertEquals(3 to 18, Naqsya.jilid to Naqsya.halaman)
            tekan("Belajar lagi"); tekan("Juz 'Amma"); tekan("Al-Ikhlas"); ketuk("Ukuran tulisan"); ketuk("Perbesar tulisan"); assertEquals(UKURAN_AWAL + 1, Naqsya.ukuran("surat")); assertEquals(UKURAN.lastIndex, Naqsya.ukuran(Materi.JILID)); ketuk("Kembali"); ketuk("Kembali"); ketuk("Kembali"); ada("menit lagi")
            // Pelajaran umum ada di menu yang sama, tidak menyentuh waktu bermain, dan Kembali berujung di menu itu.
            val sisa = Naqsya.sisa; r.onNodeWithText("Menghitung").assertDoesNotExist(); tekan("Belajar lagi"); tekan("Menghitung"); r.onNodeWithText("Mengaji").assertDoesNotExist()
            s.onActivity { it.onBackPressedDispatcher.onBackPressed() }; r.waitForIdle(); ada("Menghitung"); ketuk("Kembali"); ada("menit lagi"); assertEquals(sisa, Naqsya.sisa)

            s.onActivity { it.onBackPressedDispatcher.onBackPressed(); assertFalse("tombol kembali tidak menutup Naqsya", it.isFinishing) }
            Naqsya.simpanHari(Naqsya.hari.copy(terpakai = Naqsya.batas)); r.waitForIdle(); ada("Waktunya istirahat")
            // Mengaji lagi menambah separuh, lalu seperempatnya, sesudah orang tua ditanya.
            repeat(2) { n ->
                tekan("Mengaji lagi"); ada("PIN untuk mengaji lagi"); pin("0000"); ada("PIN salah"); r.onNodeWithText("Jilid 1-6").assertDoesNotExist(); tekan("Batal"); ada("Waktunya istirahat")
                tekan("Mengaji lagi"); pin("4821"); ada("Yakin memberikan HP lagi?"); tekan("Cukup untuk hari ini"); ada("Waktunya istirahat")
                val t = if (n == 0) 30 else 15
                tekan("Mengaji lagi"); pin("4821"); r.onNodeWithText("Jilid 1-6").assertDoesNotExist(); tekan("Tetap berikan $t menit"); ketuk("Kembali"); ada("Waktunya istirahat")
                tekan("Mengaji lagi"); ada("PIN untuk mengaji lagi"); pin("4821"); tekan("Tetap berikan $t menit"); assertFalse(Naqsya.bolehMain)
                tekan("Jilid 1-6")
                // Layar redup di tengah bacaan, juga saat papan PIN persetujuan terbuka: halamannya tetap, tanpa PIN lagi.
                fun redup() { s.moveToState(androidx.lifecycle.Lifecycle.State.CREATED); s.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED); r.waitForIdle() }
                redup(); ada("Sudah mengaji"); tekan("Sudah mengaji"); ada("Persetujuan orang tua"); redup(); ada("Sudah mengaji"); assertEquals(0L, Naqsya.sisa)
                tekan("Sudah mengaji"); pin("0000"); ada("PIN salah"); assertEquals(0L, Naqsya.sisa)
                s.onActivity { it.onBackPressedDispatcher.onBackPressed() }; r.waitForIdle(); tekan("Sudah mengaji"); pin("4821"); tekan("Alhamdulillah!")
                ada("menit lagi"); assertEquals(t * MENIT, Naqsya.sisa); assertTrue(Naqsya.bolehMain); assertEquals(3 to 19 + n, Naqsya.jilid to Naqsya.halaman)
                Naqsya.simpanHari(Naqsya.hari.pakai(0).copy(terpakai = Naqsya.hari.terpakai + Naqsya.batas)); r.waitForIdle(); ada("Waktunya istirahat")
            }
            gerigi(); pin("4821"); ada("1 jam"); ketuk("Kurangi waktu"); ada("55 menit"); ketuk("Tambah waktu"); ada("1 jam"); r.onNodeWithText("Sisa saat ini").assertDoesNotExist()
            tekan("Kembali ke layar anak"); ada("Waktunya istirahat")
            gerigi(); pin("4821"); tekan("Keluar")
            assertFalse(Naqsya.modeAnak)
        }
        // Pemberitahuan "Kunci lagi untuk anak", lalu tombol Keluar yang langsung menutup.
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java).putExtra(MainActivity.KUNCI, true)).use { r.waitForIdle(); assertTrue(Naqsya.modeAnak) }
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use {
            tekan("Assalamu'alaikum!"); tekan("Keluar"); ada("PIN untuk keluar"); repeat(8) { pin("1234") }; assertTrue(Naqsya.modeAnak); pin("4821")
            assertFalse(Naqsya.modeAnak)
        }
        // Pemberitahuan Keluar saat layar pembuka tampil dan jeda setelan sudah lewat: langsung ke PIN.
        Naqsya.ubahModeAnak(true)
        Robolectric.buildActivity(MainActivity::class.java, Intent(app, MainActivity::class.java)).setup().also { c ->
            r.waitForIdle(); ada("Assalamu'alaikum!"); c.pause(); Naqsya.jedaSampai = 1
            c.newIntent(Intent(app, MainActivity::class.java).putExtra(MainActivity.KELUAR, true)).resume(); r.waitForIdle(); ada("PIN untuk keluar")
            pin("4821"); assertFalse(Naqsya.modeAnak); c.pause().stop().destroy()
        }
        // Pengaturan yang tertinggal terbuka tertutup sendiri saat aplikasi ditinggalkan.
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use { s ->
            tekan("Assalamu'alaikum!"); tekan("Pengaturan"); ada("PIN orang tua"); pin("4821"); ada("setiap hari")
            s.moveToState(androidx.lifecycle.Lifecycle.State.CREATED); s.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED); r.waitForIdle(); ada("Naqsya sedang ditutup")
        }
    }

    /** HP orang tua biasanya sudah punya kunci layar: kode pemulihan dilewati, lupa PIN dibuka dengan kunci HP. */
    @Test fun hpBerkunciTanpaKodeLaluDicopot() {
        app.getSharedPreferences("naqsya", Context.MODE_PRIVATE).edit().clear().commit(); Naqsya.muat(app)
        shadowOf(app.getSystemService(android.app.KeyguardManager::class.java)).setIsDeviceSecure(true)
        izinkan()
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use { s ->
            // Yang sudah menyala tidak ditanyakan lagi; pemasangan selesai sebelum mengunci.
            tekan("Mulai"); pin("4821"); pin("4821"); ada("Langkah 1 dari 3"); ada("Tetap berjalan"); assertFalse(Naqsya.adaPemulihan); tekan("Lewati"); ada("Hanya Anda yang bisa mencopot"); tekan("Buka sekarang")
            assertTrue(generateSequence { shadowOf(app).nextStartedActivity }.toList().any { it.action == android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN }); admin()
            s.moveToState(androidx.lifecycle.Lifecycle.State.STARTED); s.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED); r.waitForIdle(); ada("Langkah 3 dari 3"); ada("Tolak iklan"); tekan("Lewati"); ada("Naqsya sudah siap"); tekan("Pilih aplikasi"); ada("Aplikasi anak"); tekan("Selesai"); ada("Pengaturan"); ada("HP belum dikunci")
            tekan("Kunci untuk anak"); assertTrue("langsung mengunci", Naqsya.modeAnak)
        }
        assertTrue(Kunci(app).matikanLayarBoleh)
        generateSequence { shadowOf(app).nextStartedActivity }.toList()
        ActivityScenario.launch<MainActivity>(Intent(app, MainActivity::class.java)).use {
            tekan("Assalamu'alaikum!"); gerigi(); pin("4821"); tekan("Copot Naqsya"); ada("PIN untuk mencopot"); pin("0000"); ada("PIN salah"); assertTrue(Naqsya.modeAnak); pin("4821"); r.waitForIdle()
            shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3))
            assertFalse(Naqsya.modeAnak); assertFalse(Kunci(app).matikanLayarBoleh)
            val i = generateSequence { shadowOf(app).nextStartedActivity }.toList().last { it.action == Intent.ACTION_DELETE }
            assertEquals("package:${app.packageName}", i.dataString)
        }
    }
}
