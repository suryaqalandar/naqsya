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
    @Test fun kataKeliruDiulangBesok() {
        Naqsya.pindahBacaan(2, 10); val h = Naqsya.bacaan
        Naqsya.tandai(h.latihan[0]); Naqsya.tandai(h.latihan[1]); Naqsya.tandai(h.latihan[1]); Naqsya.muat(app)
        assertFalse(Naqsya.perluDiulang); Naqsya.setujuiBacaan()
        assertEquals(11, Naqsya.halaman); assertEquals(listOf(h.latihan[0]), Naqsya.ulang); assertTrue(Naqsya.tanda.isEmpty())
        Naqsya.setujuiBacaan(false); assertEquals("belum dibaca, jadi tetap diulang", 1, Naqsya.ulang.size)
        Naqsya.bacaan.latihan.take(5).forEach(Naqsya::tandai); assertTrue(Naqsya.perluDiulang)
        Naqsya.setujuiBacaan(); assertEquals(11, Naqsya.halaman); assertEquals(5, Naqsya.ulang.size)
        Naqsya.setujuiBacaan(); assertEquals(12, Naqsya.halaman); assertTrue(Naqsya.ulang.isEmpty())
    }
    @Test fun tiapJilidDitutupUjian() = Materi.jilid.forEachIndexed { i, x -> assertEquals("EBTA Jilid ${i + 1}", x.last().judul) }
    @Test fun enamJilidUrutSampaiTamat() {
        assertEquals(6, Materi.jilid.size)
        var h = Materi.halaman(1, 1); val dilalui = mutableListOf(h)
        repeat(Materi.jilid.sumOf { it.size } - 1) { h = Materi.sesudah(h); dilalui += h }
        assertEquals(Materi.jilid.flatten(), dilalui); assertEquals("Surat Al-Fatihah", Materi.sesudah(h).judul)
        val sebelum = mutableSetOf<String>()
        Materi.jilid[0].forEach { x -> sebelum += x.baru.map { it.first }; assertTrue(sebelum.containsAll(x.latihan)) }
        assertEquals(28, sebelum.size)
    }
    @Test fun sisaBukuDihapusDanHalamanTetap() {
        val sisa = java.io.File(app.filesDir, "buku/1/05.webp").apply { parentFile!!.mkdirs(); writeText("x") }
        p.edit().putBoolean("pakaiBuku", true).putInt("jilid", 1).putInt("halaman", 9).putInt("jilidBawaan", 4).putInt("halamanBawaan", 2).commit()
        Naqsya.muat(app); assertFalse(sisa.exists()); assertEquals(4 to 2, Naqsya.jilid to Naqsya.halaman)
    }
    @Test fun pelajaranLainTidakMemajukanJilid() {
        Naqsya.pindahBacaan(2, 3); Naqsya.setujuiBacaan(false)
        assertEquals(2 to 3, Naqsya.jilid to Naqsya.halaman); assertEquals(Bacaan.DISETUJUI, Naqsya.hari.bacaan)
        Naqsya.ingatButir("doa", 4); Naqsya.muat(app); assertEquals(4, Naqsya.terakhir["doa"])
    }
    @Test fun pelajaranLengkap() {
        assertEquals(listOf("jilid", "surat", "doa", "shalat", "asma"), Materi.pelajaran.map { it.id })
        val p = Materi.pelajaran.associateBy { it.id }
        assertEquals(23, p["surat"]!!.isi.size); assertEquals(99, p["asma"]!!.isi.sumOf { it.baris.size })
        // Jumlah ayat Al-Fatihah, lalu An-Nas mundur sampai Ad-Dhuha; basmalah selain Al-Fatihah tidak bernomor.
        val ayat = listOf(7, 6, 5, 4, 5, 3, 6, 3, 7, 4, 5, 9, 3, 8, 11, 11, 8, 8, 5, 19, 8, 8, 11)
        assertEquals(ayat, p["surat"]!!.isi.map { s -> s.baris.count { "\uFD3F" in it.arab } })
        Materi.pelajaran.drop(1).forEach { x -> assertTrue(x.isi.all { b -> b.sumber.isNotBlank() && b.baris.all { it.arab.isNotBlank() && (x.id == "surat" || it.arti.isNotBlank()) } }) }
        assertTrue(Materi.pelajaran.all { it.ulama.arab.isNotBlank() && it.ulama.sumber.isNotBlank() })
    }
    @Test fun yaDanWawuMatiSelaluBersukun() {
        val semua = Materi.jilid.flatten().flatMap { it.latihan + it.baru.map { b -> b.first } } + Materi.pelajaran.flatMap { it.isi }.flatMap { it.baris }.map { it.arab }
        // Ya mati hanya boleh tanpa sukun bila sesudahnya hamzah wasal, karena di situ tidak dibaca panjang.
        semua.forEach { t -> t.split(" ").zip(t.split(" ").drop(1) + "").forEach { (w, lanjut) ->
            if (Regex("\u0650\u064A(?![\u064B-\u0652\u0670])").containsMatchIn(w)) assertTrue("$t: $w", lanjut.startsWith("\u0627")) } }
        assertTrue(semua.none { Regex("\u0644\u0651\u064E\u0647[\u064E-\u0650\u0656\u0657]").containsMatchIn(it.replace("\u0644\u0651\u064E\u0647\u064E\u0628", "")) })
        assertTrue("lafaz Allah berfathah tegak", semua.any { "\u0644\u0651\u0670\u0647\u064F" in it })
        assertTrue(Materi.jilid.flatten().all { it.petunjuk.isNotBlank() })
    }
    @Test fun tanpaLatin() {
        assertTrue(Materi.jilid.flatten().flatMap { it.baru }.all { it.second.isEmpty() || it.second.startsWith("bila ") || it.second.endsWith(" berhenti") || it.second.endsWith(" lanjut") })
        assertFalse(app.assets.open("pelajaran.json").bufferedReader().use { it.readText() }.contains("latin"))
    }
    @Test fun gameTanpaInternetAplikasiLainDisaring() {
        val pm = org.robolectric.Shadows.shadowOf(app.packageManager)
        fun pasang(n: String, k: Int) = pm.installPackage(android.content.pm.PackageInfo().apply { packageName = n; applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = n; category = k } })
        pasang("game", android.content.pm.ApplicationInfo.CATEGORY_GAME); pasang("murattal", android.content.pm.ApplicationInfo.CATEGORY_AUDIO)
        p.edit().putStringSet("izin", setOf("game", "murattal")).commit(); Naqsya.muat(app)
        assertEquals(Jalur.TUTUP, jalurUntuk("game", Naqsya.atur)); assertEquals(Jalur.SARING, jalurUntuk("murattal", Naqsya.atur)); assertNull(jalurUntuk("lain", Naqsya.atur))
        Naqsya.izinkan("game", false); Naqsya.izinkan("game", true); Naqsya.muat(app); assertEquals(setOf("murattal"), Naqsya.atur.internet)
        assertNull(jalurUntuk("game", Naqsya.atur.copy(tolakIklan = false)))
    }
    @Test fun pertanyaanDnsLangsungDitolak() {
        val dns = byteArrayOf(0x12, 0x34, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0, 1, 97, 0, 0, 1, 0, 1)
        val b = byteArrayOf(0x45, 0, 0, 47, 0, 1, 0, 0, 64, 17, 9, 9, 10, 111, 0, 1, 10, 111, 0, 2, 0x30, 0x39, 0, 53, 0, 27, 7, 7) + dns
        val r = tolakDns(b, b.size)!!
        assertArrayEquals(byteArrayOf(10, 111, 0, 2, 10, 111, 0, 1, 0, 53, 0x30, 0x39), r.copyOfRange(12, 24)); assertEquals(0x1234, r[28] * 256 + r[29])
        assertEquals(0x81, r[30].toInt() and 0xFF); assertEquals(3, r[31].toInt() and 0xF); assertEquals(b.size, r.size)
        b[23] = 80; assertNull(tolakDns(b, b.size)); assertNull(tolakDns(ByteArray(10), 10))
    }
    @Test fun limaKaliSalahPinHarusMenunggu() {
        Naqsya.simpanPin("4821"); repeat(5) { assertFalse(Naqsya.periksaPin("0000")) }
        assertTrue(Naqsya.tungguPin() > 0); assertFalse("PIN benar pun ditolak selama menunggu", Naqsya.periksaPin("4821"))
    }
}
