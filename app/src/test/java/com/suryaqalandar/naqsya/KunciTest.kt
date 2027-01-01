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

    /** Di HP merek apa pun Naqsya tidak pernah bisa dipilih sebagai layar utama. */
    @Test fun tidakPernahMenjadiLayarUtama() =
        assertTrue(app.packageManager.queryIntentActivities(Kunci.niatRumah().setPackage(app.packageName), PackageManager.MATCH_DISABLED_COMPONENTS).isEmpty())
    @Test fun tidakMenyebutMerekHp() {
        val merek = Regex("xiaomi|redmi|poco|hyperos|miui", RegexOption.IGNORE_CASE)
        listOf("src/main/java", "../README.md").flatMap { java.io.File(it).walk().filter { f -> f.isFile } }.also { assertTrue(it.size > 10) }
            .forEach { f -> f.readLines().filterNot { "com.miui" in it || "miui.intent" in it }.forEach { assertFalse("${f.name}: $it", merek.containsMatchIn(it)) } }
    }
    @Test fun tidakMemintaMikrofonAtauTelepon() {
        val izin = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions!!.toList()
        listOf("RECORD_AUDIO", "CALL_PHONE").forEach { assertFalse(it, "android.permission.$it" in izin) }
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
        assertEquals(listOf("jilid", "surat", "pilihan", "tajwid", "doa", "dzikir", "shalat", "aqidah", "hadits", "asma"), Materi.pelajaran.map { it.id })
        val p = Materi.pelajaran.associateBy { it.id }
        assertEquals(38, p["surat"]!!.isi.size); assertEquals(99, p["asma"]!!.isi.sumOf { it.baris.size })
        // Jumlah ayat Al-Fatihah, lalu An-Nas mundur sampai An-Naba'; basmalah selain Al-Fatihah tidak bernomor.
        val ayat = listOf(7, 6, 5, 4, 5, 3, 6, 3, 7, 4, 5, 9, 3, 8, 11, 11, 8, 8, 5, 19, 8, 8, 11, 21, 15, 20, 30, 26, 19, 17, 22, 25, 36, 19, 29, 42, 46, 40)
        assertEquals(listOf(1, 2, 83, 30, 96), p["pilihan"]!!.isi.map { s -> s.baris.count { "\uFD3F" in it.arab } })
        assertEquals(ayat, p["surat"]!!.isi.map { s -> s.baris.count { "\uFD3F" in it.arab } })
        Materi.pelajaran.drop(1).forEach { x -> assertTrue(x.isi.all { b -> b.sumber.isNotBlank() && b.baris.all { it.arab.isNotBlank() && (x.id in listOf("surat", "pilihan", "tajwid") || it.arti.isNotBlank()) } }) }
        assertTrue(Materi.pelajaran.all { it.ulama.arab.isNotBlank() && it.ulama.sumber.isNotBlank() })
    }
    @Test fun yaDanWawuMatiSelaluBersukun() {
        val semua = Materi.jilid.flatten().flatMap { it.latihan + it.baru.map { b -> b.first } } + Materi.pelajaran.flatMap { it.isi }.flatMap { it.baris }.map { it.arab }
        // Ya mati hanya boleh tanpa sukun bila sesudahnya hamzah wasal, karena di situ tidak dibaca panjang.
        semua.forEach { t -> t.split(" ").zip(t.split(" ").drop(1) + "").forEach { (w, lanjut) ->
            if (Regex("\u0650\u064A(?![\u064B-\u0652\u0670])").containsMatchIn(w)) assertTrue("$t: $w", lanjut.startsWith("\u0627")) } }
        assertTrue(semua.none { Regex("\u0644\u0650?\u0644\u0651\u064E\u0647[\u064E-\u0650\u0656\u0657]").containsMatchIn(it.replace("\u0644\u0651\u064E\u0647\u064E\u0628", "")) })
        assertTrue("lafaz Allah berfathah tegak", semua.any { "\u0644\u0651\u0670\u0647\u064F" in it })
        assertTrue(Materi.jilid.flatten().all { it.petunjuk.isNotBlank() })
    }
    /** Layar tebal hanya untuk mad lazim, layar tipis hanya untuk mad wajib dan jaiz, dan tidak ada yang terlewat di surat. */
    @Test fun tandaLayarSesuaiHukumnya() {
        fun urut(t: String) = t.replace(Regex("([\u064B-\u0650])\u0651"), "\u0651$1")
        val surat = Materi.pelajaran.filter { it.id in listOf("surat", "pilihan") }.flatMap { it.isi }.flatMap { it.baris }.map { it.arab }
        val semua = Materi.jilid.flatten().flatMap { it.latihan + it.baru.map { b -> b.first } } + Materi.pelajaran.flatMap { it.isi }.flatMap { it.baris }.map { it.arab }
        val hamzah = "[\u0621\u0623\u0624\u0625\u0626]"
        semua.forEach { t ->
            assertFalse(t, 'آ' in t)
            Regex("\u06E4(.{0,6})").findAll(t).forEach { assertTrue("$t", Regex("^$hamzah|^[\u0627\u0649]?[ \u00A0]+([\u06D6-\u06DB][ \u00A0]+)?($hamzah|\u0627\u0670)").containsMatchIn(it.groupValues[1])) }
            Regex("\u0627\u0653(..)").findAll(t).forEach { assertEquals(t, '\u0651', it.groupValues[1][1]) }
        }
        surat.forEach { t -> assertFalse(t, Regex("\u064E\u0627(?=$hamzah)|\u0650\u064A\u0652(?=$hamzah)|\u064F\u0648\u0652(?=$hamzah)|\u0670(?=$hamzah)").containsMatchIn(t)) }
        val gabung = surat.joinToString(" "); listOf("الضَّا\u0653لِّيْنَ", "تَحَا\u0653ضُّوْنَ", "جَا\u06E4ءَ", "إِنَّا\u06E4 أَعْطَيْنَاكَ", "لَا\u06E4 أَعْبُدُ", "وَمَا\u06E4 أَدْرَاكَ").forEach { assertTrue(it, urut(it) in gabung) }
        // Tanda baru muncul di jilid setelah diajarkan.
        val awal = Materi.jilid.take(4).flatten().flatMap { it.latihan }; assertTrue(awal.none { '\u06E4' in it || '\u0653' in it })
    }
    /** Tanda layar adalah tanda tajwid: hanya di bacaan Al-Qur'an, tidak di doa, dzikir, niat, hadits, dan kutipan kitab. */
    @Test fun tandaLayarHanyaUntukAlQuran() {
        val layar = Regex("[\u06E4\u0653]")
        Materi.pelajaran.forEach { p ->
            assertFalse(p.id, layar.containsMatchIn(p.ulama.arab))
            if (p.id !in listOf("surat", "pilihan", "tajwid")) p.isi.filter { !it.sumber.startsWith("QS ") }.flatMap { it.baris }
                .forEach { if (it.label != "Melihat yang indah") assertFalse(it.arab, layar.containsMatchIn(it.arab)) }
        }
        assertEquals(7, Materi.pelajaran.first { it.id == "doa" }.isi.count { b -> b.sumber.startsWith("QS ") && b.baris.any { layar.containsMatchIn(it.arab) } })
    }
    /** Alif pada "ana" dibaca pendek saat disambung, jadi selalu berbulatan kecil. */
    @Test fun anaBertandaPendek() {
        val semua = Materi.pelajaran.flatMap { it.isi }.flatMap { it.baris }.map { it.arab }
        assertTrue("ya berharakat harus bertitik", semua.none { Regex("\u0649[\u064B-\u0652]").containsMatchIn(it) })
        assertEquals(7, semua.sumOf { Regex("\u06E0").findAll(it).count() })
        semua.forEach { assertFalse(it, Regex("(^|[ \u00A0])([\u0648\u0641]\u064E)?\u0623\u064E\u0646\u064E\u0627[ \u00A0]").containsMatchIn(it)) }
    }
    /** Satu bunyi satu tanda: sebelum ya tanpa titik cukup fathah tegak, kecuali dibaca pendek karena bertemu hamzah wasal. */
    @Test fun alifMaqshurahSatuTanda() {
        val semua = Materi.jilid.flatten().flatMap { it.latihan + it.baru.map { b -> b.first } } + Materi.pelajaran.flatMap { it.isi }.flatMap { it.baris }.map { it.arab }
        semua.forEach { t ->
            assertFalse(t, Regex("\u0649\u0670|\u064E\u0670").containsMatchIn(t))
            Regex("\u064E\u0649(?=[ \u00A0]|$)(.{0,4})").findAll(t).forEach { assertTrue(t, Regex("^[ \u00A0]+([\u06D6-\u06DB][ \u00A0]+)?\u0627[\u0621-\u064A]").containsMatchIn(it.groupValues[1])) }
        }
        val gabung = semua.joinToString(" "); listOf("أَغْنٰى عَنْهُ", "عَلٰى صِرَاطٍ", "ي\u0670س\u0653", "ط\u0670ه\u0670").forEach { assertTrue(it, it in gabung) }
    }
    /** Tanda waqaf menempel pada kata sebelumnya, tidak pernah jatuh ke awal baris berikutnya. */
    @Test fun tandaWaqafTidakTerpisah() = (Materi.jilid.flatten().flatMap { it.latihan } + Materi.pelajaran.flatMap { it.isi }.flatMap { it.baris }.map { it.arab })
        .forEach { assertFalse(it, Regex(" [\u06D6-\u06DC]").containsMatchIn(it)) }
    /** Tanwin yang bertemu hamzah wasal selalu bernun kecil, dan nun kecil tidak muncul di tempat lain. */
    @Test fun nunKecilSetelahTanwin() {
        val semua = Materi.pelajaran.flatMap { it.isi }.flatMap { it.baris }.map { it.arab }
        semua.forEach { t ->
            assertFalse(t, Regex("[\u064B-\u064D][\u0627\u0649]?[ \u00A0]+\u0627[\u0621-\u064A]").containsMatchIn(t))
            assertEquals(t, t.count { it == '\u08D9' }, Regex("[\u064B-\u064D][\u0627\u0649]?[ \u00A0]+\u0627\u08D9").findAll(t).count())
        }
        assertEquals(2, semua.first { "وَابْعَثْهُ" in it }.count { it == '\u08D9' })
    }
    /** Bacaan yang diminta orang tua, dibandingkan tanpa harakat. */
    @Test fun doaVersiLengkap() {
        fun polos(t: String) = t.replace(Regex("[\u064B-\u0670\u06D6-\u06ED\u08D9،]"), "").replace(Regex(" +"), " ")
        fun isi(p: String, j: String) = polos(Materi.pelajaran.first { it.id == p }.isi.first { it.judul == j }.baris.joinToString(" ") { it.arab })
        assertEquals("اللهم لك صمت وبك امنت وعلى رزقك أفطرت برحمتك يا أرحم الراحمين", isi("doa", "Berbuka puasa"))
        assertTrue("الوسيلة والفضيلة والشرف والدرجة العالية الرفيعة وابعثه مقاما محمودا الذي" in isi("doa", "Sesudah adzan"))
        assertEquals("رب زدني علما وارزقني فهما واجعلني من عبادك الصالحين", isi("doa", "Minta tambahan ilmu"))
        assertEquals("اللهم أنت السلام ومنك السلام وإليك يعود السلام فحينا ربنا بالسلام وأدخلنا الجنة دار السلام تباركت ربنا وتعاليت يا ذا الجلال والإكرام", isi("dzikir", "Memohon keselamatan"))
        assertTrue(isi("shalat", "Sesudah wudhu").endsWith("واجعلني من المتطهرين واجعلني من عبادك الصالحين"))
        assertTrue(Materi.pelajaran.first { it.id == "shalat" }.isi.any { b -> b.baris.any { "إني وجهت وجهي للذي" in polos(it.arab) } })
    }
    @Test fun tanpaLatin() {
        assertTrue(Materi.jilid.flatten().flatMap { it.baru }.all { it.second.isEmpty() || it.second.startsWith("bila ") || it.second.endsWith(" berhenti") || it.second.endsWith(" lanjut") })
        assertFalse(app.assets.open("pelajaran.json").bufferedReader().use { it.readText() }.contains("latin"))
    }
    @Test fun ukuranTulisanTerpisahTiapPelajaran() {
        app.getSharedPreferences("naqsya", Context.MODE_PRIVATE).edit().putInt("ukuran", 5).commit(); Naqsya.muat(app)
        assertEquals("pilihan lama diteruskan ke jilid saja", 5, Naqsya.ukuran(Materi.JILID)); assertEquals(UKURAN_AWAL, Naqsya.ukuran("doa"))
        Naqsya.ubahUkuran("doa", 3); Naqsya.muat(app); assertEquals(listOf(5, 3, UKURAN_AWAL), listOf(Materi.JILID, "doa", "surat").map(Naqsya::ukuran))
        Naqsya.ubahUkuran(Materi.JILID, 0); assertEquals(3, Naqsya.ukuran("doa"))
    }
    @Test fun pilihanTolakIklanTersimpan() {
        assertTrue(Naqsya.atur.tolakIklan); Naqsya.simpanAtur(Naqsya.atur.copy(tolakIklan = false)); Naqsya.muat(app); assertFalse(Naqsya.atur.tolakIklan)
    }
    @Test fun lanjutkanMengingatPelajaranTerakhir() {
        assertNull(Naqsya.pelajaranAkhir); Naqsya.ingatButir("doa", 4); Naqsya.muat(app); assertEquals("doa", Naqsya.pelajaranAkhir)
        Naqsya.pindahBacaan(2, 3); assertEquals("jilid", Naqsya.pelajaranAkhir)
        p.edit().remove("pelajaranAkhir").commit(); Naqsya.muat(app); assertEquals("versi lama yang sudah maju", "jilid", Naqsya.pelajaranAkhir)
    }
    @Test fun satuBintangTiapHariMengaji() {
        assertTrue(Naqsya.hariNgaji.isEmpty()); Naqsya.setujuiBacaan(); Naqsya.setujuiBacaan(false); Naqsya.muat(app)
        assertEquals(setOf(LocalDate.now().toString()), Naqsya.hariNgaji)
        val rabu = LocalDate.of(2026, 12, 30); val x = pekan(rabu, setOf("2026-12-27", "2026-12-28", "2026-12-30", "2027-01-03"))
        assertEquals("Ahad pekan lalu tidak ikut", listOf(true, false, true, false, false, false, true), x.map { it.mengaji }); assertEquals(2, x.indexOfFirst { it.hariIni })
    }
    @Test fun salahPinBerkaliKaliTidakMengunci() {
        Naqsya.simpanPin("4821"); repeat(30) { assertFalse(Naqsya.periksaPin("0000")) }
        assertTrue(Naqsya.periksaPin("4821"))
    }
}
