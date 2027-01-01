package com.suryaqalandar.naqsya

import androidx.test.core.app.ApplicationProvider
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Menggambar tiap layar ke build/gambar supaya tampilannya bisa diperiksa. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h760dp-xhdpi")
class GambarTest {
    init { Naqsya.muat(ApplicationProvider.getApplicationContext()) }
    @get:Rule val r = createAndroidComposeRule<ComponentActivity>()
    private fun foto(nama: String, dulu: () -> Unit = {}, isi: @Composable () -> Unit) {
        dulu()
        r.setContent(isi); r.onRoot().captureRoboImage("build/gambar/$nama.png")
    }
    private fun ikon(w: Color) = ImageBitmap(144, 144).also { Canvas(it).drawRect(0f, 0f, 144f, 144f, Paint().apply { color = w }) }
    private val mainan = listOf("Murattal" to W.Tua, "Kisah Nabi" to W.Matahari, "Mewarnai" to W.Putih, "Balap Roket" to W.Biru).map { Mainan(it.first, it.first, ikon(it.second)) }

    @Test fun sambutan() = foto("01-sambutan") { LayarSambutan {} }
    @Test fun pembuka() = foto("00-pembuka") { LayarPembuka {} }
    @Test @Config(qualifiers = "w800dp-h1200dp-hdpi") fun pembukaTablet() = foto("00-pembuka-tablet") { LayarPembuka {} }
    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi") fun pembukaKecil() = foto("00-pembuka-kecil") { LayarPembuka {} }
    @Test fun pin() = foto("02-pin") { LayarPin("PIN orang tua", lupa = {}, batal = {}) { null } }
    @Test fun kode() = foto("03-kode") { LayarKode("48210937") {} }
    @Test @Config(qualifiers = "w360dp-h2300dp-xhdpi") fun menuPenuh() = foto("40-menu", { Naqsya.ingatButir("surat", 2) }) { LayarBelajar(Tempat(), {}, {}, {}, {}) }
    @Test fun tajwid() = foto("41-tajwid") { LayarBelajar(Tempat("tajwid", 4), {}, {}, {}, {}) }
    @Test fun aqidah() = foto("42-aqidah") { LayarBelajar(Tempat("aqidah", 7), {}, {}, {}, {}) }
    @Test fun nabi() = foto("43-nabi") { LayarBelajar(Tempat("aqidah", 6), {}, {}, {}, {}) }
    @Test fun hadits() = foto("44-hadits") { LayarBelajar(Tempat("shalat", 11), {}, {}, {}, {}) }
    @Test fun dzikir() = foto("45-dzikir") { LayarBelajar(Tempat("dzikir", 9), {}, {}, {}, {}) }
    @Test fun yasin() = foto("46-yasin") { LayarBelajar(Tempat("pilihan", 2), {}, {}, {}, {}) }
    @Test fun rukunIslam() = foto("47-rukun") { LayarBelajar(Tempat("aqidah", 17), {}, {}, {}, {}) }
    @Test fun baca() = foto("04-baca", { Naqsya.pindahBacaan(1, 2) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    /** Beberapa bentuk halaman pada tiap ukuran tulisan. */
    private fun besar(u: Int) = foto("50-ukuran-$u", { Naqsya.ubahUkuran(Materi.JILID, u) }) {
        androidx.compose.foundation.layout.Column { (listOf(2 to 9) + Materi.jilid.flatten().filter { it.petunjuk.startsWith("Kanan") }.map { it.jilid to it.nomor }).distinct().forEach { KartuHalaman(Materi.halaman(it.first, it.second)) }; KartuButir(Materi.pelajaran.first { it.id == "asma" }.isi[8]) }
    }
    @Test @Config(qualifiers = "w320dp-h5200dp-mdpi") fun ukuran0() = besar(0)
    @Test @Config(qualifiers = "w320dp-h5200dp-mdpi") fun ukuran1() = besar(1)
    @Test @Config(qualifiers = "w320dp-h5200dp-mdpi") fun ukuran2() = besar(2)
    @Test @Config(qualifiers = "w320dp-h5200dp-mdpi") fun ukuran6() = besar(6)
    @Test fun hurufBesar() = foto("52-huruf-besar", { Naqsya.pindahBacaan(1, 9); Naqsya.ubahUkuran(Materi.JILID, 6) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w200dp-h900dp-mdpi") fun sangatSempit() = foto("53-sempit") {
        androidx.compose.foundation.layout.Column { KartuHalaman(Materi.halaman(1, 14)); KartuHalaman(Materi.halaman(6, 17)) }
    }
    @Test fun asmaDikecilkan() = foto("54-asma-kecil", { Naqsya.ubahUkuran("asma", 0) }) { LayarBelajar(Tempat("asma", 0), {}, null, {}, {}) }
    @Test fun peringatanBelanja() = foto("55-belanja") { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(20.dp)) { PeringatanAplikasi(mainan[0].copy(nama = "Shopee", bahaya = Bahaya.BELANJA), {}) {} } }
    @Test fun peringatanTiktok() = foto("55-peringatan") { androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(20.dp)) { PeringatanAplikasi(mainan[0].copy(nama = "TikTok", bahaya = Bahaya.VIDEO), {}) {} } }
    @Test @Config(qualifiers = "w360dp-h2150dp-xhdpi") fun izinkanAplikasiBerisikoHarusDipastikan() {
        var a by mutableStateOf(Pengaturan()); val m = mainan[0].copy(paket = "tt", nama = "TikTok", bahaya = Bahaya.VIDEO)
        r.setContent { LayarAplikasi(a, listOf(m, mainan[2]), { a = it }) {} }
        fun tekan(t: String) { r.onNodeWithText(t).performClick(); r.waitForIdle() }
        tekan("TikTok"); assertEquals(emptySet<String>(), a.izin); tekan("Jangan izinkan"); assertEquals(emptySet<String>(), a.izin)
        tekan("TikTok"); tekan("Tetap izinkan"); assertEquals(setOf("tt"), a.izin); tekan("Mewarnai"); assertEquals(setOf("tt", "Mewarnai"), a.izin); tekan("TikTok"); assertEquals(setOf("Mewarnai"), a.izin)
    }
    /** Baris tidak berpindah saat dinyalakan, dan pencarian tidak membedakan huruf besar. */
    @Test @Config(qualifiers = "w360dp-h800dp-xhdpi") fun cariDanPilihAplikasi() {
        var a by mutableStateOf(Pengaturan(izin = setOf("app30"))); val banyak = List(200) { mainan[it % 4].copy(paket = "app$it", nama = "Aplikasi $it") }
        r.setContent { LayarAplikasi(a, banyak, { a = it }) {} }
        val y = r.onNodeWithText("Aplikasi 0").fetchSemanticsNode().positionInRoot; r.onNodeWithText("Aplikasi 0").performClick(); r.waitForIdle()
        assertEquals(setOf("app30", "app0"), a.izin); assertEquals(y, r.onNodeWithText("Aplikasi 0").fetchSemanticsNode().positionInRoot); r.onNodeWithText("2").assertExists()
        r.onRoot().captureRoboImage("build/gambar/98-aplikasi.png")
        r.onNodeWithContentDescription("Cari aplikasi").performTextInput("aplikasi 19"); r.waitForIdle(); r.onNodeWithText("Aplikasi 190").assertExists(); r.onNodeWithText("Aplikasi 0").assertDoesNotExist()
        r.onNodeWithText("Aplikasi 190").performClick(); r.waitForIdle(); assertEquals(setOf("app30", "app0", "app190"), a.izin)
        r.onNodeWithContentDescription("Cari aplikasi").performTextInput("zz"); r.waitForIdle(); r.onNodeWithText("Tidak ada aplikasi bernama", substring = true).assertExists()
        r.onNodeWithContentDescription("Hapus pencarian").performClick(); r.waitForIdle(); r.onNodeWithText("Aplikasi 0").assertExists()
    }
    private val lengkap: @androidx.compose.runtime.Composable () -> Unit = { LayarPengaturan(Pengaturan(izin = mainan.map { it.paket }.toSet()), mainan, true, true, true, {}, true, {}, {}, {}, {}, {}, {}, { KotakPembaruan("1.6.1", StatusPembaruan.Diam, {}, {}) }, 42 * MENIT, 60 * MENIT) {} }
    @Test @Config(qualifiers = "w380dp-h845dp-xhdpi") fun aturBaru() = foto("99-atur-baru") { lengkap() }
    @Test @Config(qualifiers = "w380dp-h1250dp-xhdpi") fun aturBaruPenuh() = foto("99-atur-penuh") { lengkap() }
    @Test fun layarTipis() = foto("59-layar-tipis", { Naqsya.pindahBacaan(5, 8) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1500dp-xhdpi") fun layarKafirun() = foto("60-layar-kafirun") { LayarBelajar(Tempat("surat", 6), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1500dp-xhdpi") fun layarBayyinah() = foto("61-layar-bayyinah") { LayarBelajar(Tempat("surat", 17), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun doaLengkap1() = foto("62-adzan") { LayarBelajar(Tempat("doa", 19), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun doaLengkap2() = foto("63-berbuka") { LayarBelajar(Tempat("doa", 20), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun doaLengkap3() = foto("64-ilmu") { LayarBelajar(Tempat("doa", 23), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun doaLengkap4() = foto("65-salam") { LayarBelajar(Tempat("dzikir", 1), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun doaLengkap5() = foto("66-wudhu") { LayarBelajar(Tempat("shalat", 2), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun doaLengkap6() = foto("67-iftitah") { LayarBelajar(Tempat("shalat", 5), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun maqshurahLahab() = foto("68-lahab") { LayarBelajar(Tempat("surat", 4), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun maqshurahAbasa() = foto("69-abasa") { LayarBelajar(Tempat("surat", 35), {}, {}, {}, {}) }
    @Test fun maqshurahJilid() = foto("70-maqshurah", { Naqsya.pindahBacaan(2, 23) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun pembuka2() = foto("71-pembuka", { Naqsya.pindahBacaan(6, 20) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun kasrahJilid0() = foto("72-kasrah", { Naqsya.pindahBacaan(3, 3) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun kasrahJilid1() = foto("73-kasrah", { Naqsya.pindahBacaan(3, 2) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun kasrahNas() = foto("74-nas") { LayarBelajar(Tempat("surat", 1), {}, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h700dp-xhdpi") fun waqafRapi() = foto("75-waqaf") {
        val p = Materi.pelajaran.first { it.id == "pilihan" }.isi
        KartuButir(Butir("", "", "", "", listOf(p.first { it.judul == "Yasin" }.baris[52], p.first { it.judul == "Al-Mulk" }.baris[13])))
    }
    @Test @Config(qualifiers = "w360dp-h1150dp-xhdpi") fun kasrahMim() = foto("76-fatihah", { Naqsya.ubahUkuran("surat", 4) }) { LayarBelajar(Tempat("surat", 0), {}, {}, {}, {}) }
    @Test fun panduan1() = foto("80-panduan-1") { LayarPanduan(1, 5, Langkah.PENGGUNAAN, false, {}, {}, {}) }
    @Test fun panduan3() = foto("80-panduan-3") { LayarPanduan(3, 7, Langkah.MUNCUL, true, {}, {}, {}) }
    @Test fun panduan4() = foto("80-panduan-4") { LayarPanduan(3, 6, Langkah.TERTAHAN, true, {}, {}, {}) }
    @Test fun panduan5() = foto("80-panduan-5") { LayarPanduan(6, 7, Langkah.COPOT, false, {}, {}, {}) }
    @Test @Config(qualifiers = "w320dp-h568dp-xhdpi") fun panduanKecil() = foto("80-panduan-8") { LayarPanduan(5, 7, Langkah.MULAI, false, {}, {}, {}) }
    @Test @Config(qualifiers = "w800dp-h1200dp-hdpi") fun usulTablet() = foto("94-tablet") { SesuaiLayar { LayarBeranda(20 * MENIT, 60 * MENIT, mainan, {}, {}, {}) } }
    @Test @Config(qualifiers = "w800dp-h1200dp-hdpi") fun usulTabletMenu() = foto("95-tablet-menu") { SesuaiLayar { LayarBelajar(Tempat(), {}, {}, {}, {}) } }
    @Test @Config(qualifiers = "w1200dp-h800dp-hdpi") fun usulTabletMiring() = foto("96-tablet-miring") { SesuaiLayar { LayarBeranda(20 * MENIT, 60 * MENIT, mainan, {}, {}, {}) } }
    @Test @Config(qualifiers = "w320dp-h568dp-xhdpi") fun usulMenuKecil() = foto("97-menu-kecil", { Naqsya.ingatButir("surat", 2) }) { LayarBelajar(Tempat(), {}, {}, {}, {}) }
    @Test fun usulAtur() = foto("90-atur") {
        LayarPengaturan(Pengaturan(izin = setOf("app30")), List(40) { mainan[it % 4].copy(paket = "app$it", nama = "Aplikasi $it") }, false, true, false, {}, false, {}, {}, {}, {}, {}, {}) {} }
    @Test fun senja() = foto("97-senja", ::ngajiPekanIni) { LayarBeranda(5 * MENIT, 60 * MENIT, mainan, {}, {}, {}) }
    @Test fun senjaAkhir() = foto("97-senja-akhir", ::ngajiPekanIni) { LayarBeranda(1 * MENIT, 60 * MENIT, mainan, {}, {}, {}) }
    @Test fun sore() = foto("98-sore", ::ngajiPekanIni) { LayarBeranda(12 * MENIT, 60 * MENIT, mainan, {}, {}, {}) }
    @Test fun bintangTerbang() {
        Naqsya.setujuiBacaan(); r.mainClock.autoAdvance = false; r.setContent { LayarSelesai(60) {} }
        listOf(450, 250, 200, 200, 500).forEachIndexed { i, ms -> r.mainClock.advanceTimeBy(ms.toLong()); r.onRoot().captureRoboImage("build/gambar/99-bintang-$i.png") }
    }
    @Test fun usulSelesai() = foto("91-selesai", ::ngajiPekanIni) { LayarSelesai(60) {} }
    @Test fun usulAsma() = foto("92-asma") { LayarBelajar(Tempat("asma", 0), {}, {}, {}, {}) }
    @Test fun usulUkuran() { Naqsya.pindahBacaan(1, 2); r.setContent { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }; r.onNodeWithContentDescription("Ukuran tulisan").performClick(); r.waitForIdle(); r.onRoot().captureRoboImage("build/gambar/93-ukuran.png") }
    @Test fun panduanSiap() = foto("80-panduan-6") { LayarSiap {} }
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi") fun panduanBantuan() = foto("80-panduan-7") { LayarPanduan(1, 5, Langkah.PENGGUNAAN, true, {}, {}, {}) }
    @Test fun layarFatihah() = foto("56-layar-fatihah", { Naqsya.pindahBacaan(6, 21) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test fun layarLatihan() = foto("57-layar-latihan", { Naqsya.pindahBacaan(5, 31) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test fun layarPembuka() = foto("58-layar-pembuka", { Naqsya.pindahBacaan(6, 19) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test fun ujian() = foto("07-ujian", { Naqsya.pindahBacaan(5, 21) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    @Test fun bacaTajwid() = foto("05-tajwid", { Naqsya.pindahBacaan(6, 2) }) { LayarBelajar(Tempat("jilid"), {}, {}, {}, {}) }
    private fun belajar(nama: String, t: Tempat, wajib: Boolean = true) = foto(nama) { LayarBelajar(t, {}, if (wajib) ({}) else null, {}, {}) }
    @Test fun menu() = belajar("16-menu", Tempat())
    @Test fun daftarSurat() = belajar("17-daftar", Tempat("surat"))
    @Test fun surat() = belajar("18-surat", Tempat("surat", 3))
    @Test fun doa() = belajar("19-doa", Tempat("doa", 0))
    @Test fun terbuka() = foto("29-terbuka") { LayarTerbuka({}, {}) }
    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi") fun kecil() = belajar("30-kecil", Tempat())
    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi") fun kecilJilid() = belajar("31-kecil-jilid", Tempat("jilid"))
    @Test @Config(qualifiers = "w800dp-h1200dp-hdpi") fun tabletDoa() = belajar("32-tablet-doa", Tempat("doa", 6))
    @Test fun tidur() = belajar("28-tidur", Tempat("doa", 2))
    @Test fun adzan() = belajar("26-adzan", Tempat("doa", 19))
    @Test fun belajarDulu() = belajar("27-belajar", Tempat("doa", 10))
    @Test fun rukun() = belajar("20-rukun", Tempat("shalat", 1))
    @Test fun asma() = belajar("21-asma", Tempat("asma", 0), false)
    private fun panjang(nama: String, id: String, n: List<Int>) = foto(nama) {
        val p = Materi.pelajaran.first { it.id == id }
        androidx.compose.foundation.layout.Column { n.forEach { KartuButir(p.isi[it]) } }
    }
    @Test @Config(qualifiers = "w360dp-h2900dp-xhdpi") fun suratPanjang() = panjang("22-surat-panjang", "surat", listOf(17, 0, 20))
    @Test @Config(qualifiers = "w360dp-h2900dp-xhdpi") fun shalatPanjang() = panjang("23-shalat-panjang", "shalat", listOf(11, 12))
    @Test @Config(qualifiers = "w360dp-h2900dp-xhdpi") fun dzikirPanjang() = panjang("25-dzikir-panjang", "dzikir", listOf(0, 3, 9))
    @Test @Config(qualifiers = "w360dp-h2900dp-xhdpi") fun shalatLain() = panjang("24-shalat-lain", "shalat", listOf(3, 4, 5))
    @Test @Config(qualifiers = "w360dp-h2900dp-xhdpi") fun asmaPanjang() = panjang("25-asma-panjang", "asma", listOf(8, 9, 10))
    @Test fun pilihHalaman() {
        Naqsya.pindahBacaan(6, 20); r.setContent { LayarBelajar(Tempat("jilid"), {}, null, {}, {}) }
        r.onNode(hasContentDescription("Pilih halaman")).performClick(); r.waitForIdle(); r.onRoot().captureRoboImage("build/gambar/15-pilih.png")
    }
    private fun ngajiPekanIni() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val senin = java.time.LocalDate.now().let { it.minusDays(it.dayOfWeek.value - 1L) }
        app.getSharedPreferences("naqsya", android.content.Context.MODE_PRIVATE).edit().putStringSet("hariNgaji", setOf(senin.toString(), senin.plusDays(1).toString())).commit()
        Naqsya.muat(app); Naqsya.setujuiBacaan(false)
    }
    @Test fun beranda() = foto("06-beranda", ::ngajiPekanIni) { LayarBeranda(42 * MENIT, 60 * MENIT, mainan, {}, {}, {}) }
    @Test fun aplikasiBanyakBisaDigulir() {
        r.setContent { LayarBeranda(42 * MENIT, 60 * MENIT, List(14) { mainan[it % 4].copy(paket = "app$it", nama = "Aplikasi $it") }, {}, {}, {}) }
        r.onNodeWithText("Aplikasi 13").performScrollTo().assertIsDisplayed()
        r.onRoot().captureRoboImage("build/gambar/48-beranda-penuh.png")
    }
    @Test fun habis() = foto("07-habis", ::ngajiPekanIni) { LayarHabis({}, {}) }
    @Test fun pintu() = foto("09-pintu") { LayarPintu {} }
    @Test @Config(qualifiers = "w360dp-h2150dp-xhdpi") fun atur() = foto("11-atur") { LayarPengaturan(Pengaturan(izin = setOf("Mewarnai", "Murattal")), mainan, true, false, false, {}, true, {}, {}, {}, {}, {}, {}, { KotakPembaruan("0.18.0", StatusPembaruan.Ada(Rilis("0.19.0", "Bacaan baru dan perbaikan kecil.", "", 25_199_893)), {}, {}) }) {} }
    @Test @Config(qualifiers = "w360dp-h1850dp-xhdpi") fun aturBanyak() = foto("11-atur-banyak") {
        LayarPengaturan(Pengaturan(izin = setOf("app30")), List(40) { mainan[it % 4].copy(paket = "app$it", nama = "Aplikasi $it") }, false, true, false, {}, false, {}, {}, {}, {}, {}, {}, { KotakPembaruan("0.18.0", StatusPembaruan.Mengunduh("0.19.0", 62), {}, {}) }) {} }
    @Test @Config(qualifiers = "w800dp-h1200dp-hdpi") fun tablet() = foto("12-tablet") { LayarBeranda(20 * MENIT, 60 * MENIT, mainan, {}, {}, {}) }

    @Test @Config(qualifiers = "w360dp-h2600dp-xhdpi") fun semuaBentuk() = foto("14-bentuk") {
        androidx.compose.foundation.layout.Column { listOf(5 to 2, 5 to 16, 5 to 17, 2 to 9, 5 to 2, 6 to 11, 6 to 12, 6 to 13).forEach { KartuHalaman(Materi.halaman(it.first, it.second)) } }
    }

    /** Semua halaman dan pelajaran, untuk diperiksa mata. Dijalankan hanya bila diminta: LEMBAR=1. */
    private fun lembar(nama: String, isi: List<@Composable () -> Unit>, perKolom: Int) {
        org.junit.Assume.assumeTrue(System.getenv("LEMBAR") == "1")
        var ke by mutableStateOf(0); val potong = isi.chunked(perKolom * 5)
        r.setContent {
            androidx.compose.foundation.layout.Row { potong[ke].chunked(perKolom).forEach { k -> androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.width(360.dp).padding(8.dp)) { k.forEach { it() } } } }
        }
        potong.indices.forEach { ke = it; r.waitForIdle(); r.onRoot().captureRoboImage("build/gambar/lembar/$nama-${it + 10}.png") }
    }
    @Test @Config(qualifiers = "w1800dp-h2800dp-mdpi") fun lembarJilid() = lembar("jilid", Materi.jilid.flatten().map { h -> { KartuHalaman(h) } }, 4)
    @Test @Config(qualifiers = "w1800dp-h2800dp-mdpi") fun lembarPelajaran() = lembar("butir", Materi.pelajaran.filter { it.id !in setOf(Materi.JILID, "surat", "pilihan", "asma") }.flatMap { p -> p.isi.map { b -> { Tulis(b.judul + " | " + b.sub, 14); KartuButir(b) } } }, 4)
}
