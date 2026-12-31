package com.suryaqalandar.naqsya

import org.junit.Assert.*
import org.junit.Test

class AturanTest {
    private val jam = 60 * MENIT

    @Test fun waktuHabisTepatSatuJam() {
        var h = Hari("2026-12-30")
        repeat(3599) { h = h.pakai(1000) }
        assertEquals(1000, h.sisa(jam)); assertEquals(0, h.pakai(1000).sisa(jam)); assertEquals(0, h.pakai(9000).sisa(jam))
    }
    @Test fun hariBaruMengulangTetapiJamMundurTidak() {
        val h = Hari("2026-12-30", terpakai = jam, bacaan = Bacaan.DISETUJUI)
        assertEquals(Hari("2026-12-31"), h.untuk("2026-12-31"))
        assertEquals(h, h.untuk("2026-12-30")); assertEquals(h, h.untuk("2026-12-29"))
    }
    @Test fun tambahLimaBelasMenitSelaluUtuh() {
        assertEquals(15 * MENIT, Hari("a", terpakai = jam).tambah(15 * MENIT, jam).sisa(jam))
        // batas diperkecil setelah waktu terpakai lebih banyak
        assertEquals(15 * MENIT, Hari("a", terpakai = jam).tambah(15 * MENIT, 30 * MENIT).sisa(30 * MENIT))
        assertEquals(25 * MENIT, Hari("a", terpakai = 50 * MENIT).tambah(15 * MENIT, jam).sisa(jam))
    }
    @Test fun mengajiLagiMengisiHanyaBilaHabis() {
        val awal = Hari("a").setujui(jam); assertEquals(jam, awal.sisa(jam)); assertEquals(Bacaan.DISETUJUI, awal.bacaan)
        assertEquals("belum habis: tidak menumpuk", 50 * MENIT, Hari("a", terpakai = 10 * MENIT).setujui(jam).sisa(jam))
        var h = awal
        for (m in listOf(30, 15, 15, 15)) { h = h.copy(terpakai = h.terpakai + h.sisa(jam) + 400); assertEquals(0, h.sisa(jam)); h = h.setujui(jam); assertEquals(m * MENIT, h.sisa(jam)) }
        assertEquals("besok mulai penuh lagi", jam, h.untuk("b").setujui(jam).sisa(jam))
        fun urut(b: Int) = (0..3).map { jatahMenit(b, it) }
        assertEquals(listOf(60, 30, 15, 15), urut(60)); assertEquals(listOf(120, 60, 30, 30), urut(120)); assertEquals(listOf(5, 5, 5, 5), urut(5)); assertEquals(listOf(10, 5, 5, 5), urut(10))
        for (b in PILIHAN_WAKTU) urut(b).let { u -> assertEquals("tidak pernah naik: $u", u.sortedDescending(), u); assertTrue(u.all { it >= 5 && it % 5 == 0 }) }
    }
    @Test fun peringatanMunculSekali() {
        assertEquals(10, peringatan(10 * MENIT + 500, 10 * MENIT - 500)); assertNull(peringatan(10 * MENIT - 500, 10 * MENIT - 1500))
        assertEquals(5, peringatan(5 * MENIT + 1, 5 * MENIT)); assertNull(peringatan(500, 0))
        assertEquals(1, peringatan(MENIT + 1, MENIT)); assertNull("jatah 5 menit tidak langsung diperingatkan", peringatan(5 * MENIT, 5 * MENIT - 500))
    }
    @Test fun pilihanWaktuMulaiLimaMenit() {
        assertEquals(listOf(5, 10, 15, 20), PILIHAN_WAKTU.take(4)); assertEquals(5, waktuSebelum(5)); assertEquals(5, waktuSebelum(10)); assertEquals(10, waktuSesudah(5))
        assertEquals(75, waktuSesudah(60)); assertEquals(60, waktuSebelum(75)); assertEquals(55, waktuSebelum(60)); assertEquals(240, waktuSesudah(240))
    }
    @Test fun pinTidakDisimpanApaAdanya() {
        val g = Sandi.garam(); val s = Sandi.acak("1234", g)
        assertFalse(s.contains("1234")); assertTrue(Sandi.cocok("1234", g, s)); assertFalse(Sandi.cocok("1235", g, s)); assertFalse(Sandi.cocok("", g, ""))
        assertEquals(8, Sandi.kodePemulihan().length)
    }
    @Test fun yangTidakDiizinkanSelaluDicegat() {
        val izin = setOf("game.a")
        fun c(p: String?, main: Boolean = true, tel: Set<String> = emptySet()) = harusDicegat(p, "kita", izin, main, tel)
        assertTrue(c("peluncur")); assertTrue(c("com.android.settings")); listOf("com.android.vending", "com.shopee.id", "toko.lain").forEach { assertTrue(it, c(it)) }
        assertFalse(c("game.a")); assertTrue(c("game.a", main = false)); assertFalse(c("kita", main = false)); assertFalse(c(null))
        assertTrue(c("telepon")); assertFalse(c("telepon", tel = setOf("telepon")))
    }
    @Test fun aplikasiBerisikoDikenali() {
        val b = setOf("com.android.chrome", "com.mi.globalbrowser")
        assertEquals(Bahaya.VIDEO, bahaya("com.ss.android.ugc.trill", b)); assertEquals(Bahaya.VIDEO, bahaya("com.google.android.youtube", b)); assertEquals(Bahaya.MEDSOS, bahaya("com.instagram.android", b))
        assertEquals(Bahaya.BROWSER, bahaya("com.mi.globalbrowser", b)); assertNull("YouTube Kids aman", bahaya("com.google.android.apps.youtube.kids", b)); assertNull(bahaya("com.mewarnai", b)); assertEquals(Bahaya.BELANJA, bahaya("com.shopee.id", b)); assertEquals("bisa membuka situs walau bukan browser", Bahaya.BROWSER, bahaya("com.google.android.googlequicksearchbox", b))
        assertEquals(listOf("2,5 MB", "20 MB", "3 MB", "0,1 MB"), listOf(2_458_350L, 19_939_270L, 3_000_000L, 90_000L).map(::ukuranTeks))
    }
}
