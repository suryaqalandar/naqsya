package com.suryaqalandar.naqsya

import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.IOException
import java.net.Socket

/** Penyaring iklan: paketnya benar, jalurnya berpindah sendiri, dan jawabannya sampai. */
class DnsTest {
    private fun tanya(nama: String, no: Int = 7, jenis: Int = 1) = byteArrayOf((no shr 8).toByte(), no.toByte(), 1, 0, 0, 1, 0, 0, 0, 0, 0, 0) + nama.split('.').fold(ByteArray(0)) { a, x -> a + x.length.toByte() + x.toByteArray() } + byteArrayOf(0, 0, jenis.toByte(), 0, 1)
    private fun jawab(q: ByteArray, umur: Int = 60) = q.copyOf().also { it[2] = 0x81.toByte(); it[3] = 0x80.toByte(); it[7] = 1 } + byteArrayOf(0xC0.toByte(), 12, 0, 1, 0, 1, 0, 0, (umur shr 8).toByte(), umur.toByte(), 0, 4, 1, 2, 3, 4)
    private fun paket(q: ByteArray, port: Int = 53) = byteArrayOf(0x45, 0, 0, (28 + q.size).toByte(), 0, 0, 0, 0, 64, 17, 0, 0, 10, 111, 0, 1, 10, 111, 0, 2, 0x30, 0x39, 0, port.toByte(), 0, (8 + q.size).toByte(), 0, 0) + q

    @Test fun paketDibacaDanDibungkusKembali() {
        val q = tanya("Main.Contoh.com"); val p = paket(q); val t = Dns.baca(p + ByteArray(50), p.size)!!
        assertArrayEquals(q, t.isi); assertEquals(0x3039, t.port); assertEquals("main.contoh.com", Dns.nama(q)); assertEquals("main.contoh.com/1", Dns.kunci(q))
        val b = Dns.bungkus(t, jawab(q)); assertArrayEquals(byteArrayOf(10, 111, 0, 2, 10, 111, 0, 1), b.copyOfRange(12, 20)); assertEquals(0x3039, (b[22].toInt() and 255 shl 8) or (b[23].toInt() and 255))
        var s = 0; for (i in 0 until 20 step 2) s += (b[i].toInt() and 255 shl 8) or (b[i + 1].toInt() and 255); while (s > 0xFFFF) s = (s and 0xFFFF) + (s shr 16); assertEquals("jumlah periksa", 0xFFFF, s)
        assertNull("bukan port 53", Dns.baca(paket(q, 80), p.size)); assertNull(Dns.baca(ByteArray(40) { 0x60 }, 40)); for (n in 0 until p.size) Dns.baca(p, n); assertNull(Dns.nama(ByteArray(30)))
    }
    @Test fun iklanDitolakLangsungYangLainTidak() {
        listOf("googleads.g.doubleclick.net", "config.unityads.unity3d.com", "ms.applovin.com", "an.facebook.com").forEach { assertTrue(it, Dns.iklan(it)) }
        listOf("www.google.com", "config.uca.cloud.unity3d.com", "graph.facebook.com", "notdoubleclick.net", "com", "").forEach { assertFalse(it, Dns.iklan(it)) }
        val d = Dns.tolak(tanya("ms.applovin.com", 513), 3)!!; assertEquals(513, Dns.nomor(d)); assertEquals(3, d[3].toInt() and 15); assertTrue(d[2].toInt() and 0x80 != 0)
    }
    @Test fun jawabanDiingatSelamaBerlaku() {
        var t = 0L; val i = IngatanDns { t }; val q = tanya("a.b"); i.simpan(q, jawab(q, 100)); val d = i.ambil(tanya("A.b", 99))!!; assertEquals(99, Dns.nomor(d))
        assertNull("jenis lain", i.ambil(tanya("a.b", 1, 28))); t = 101_000; assertNull(i.ambil(q)); i.simpan(q, Dns.tolak(q, 2)!!); assertNull("gagal tidak diingat", i.ambil(q))
    }
    private inner class Palsu(val j: Jalur, val mati: () -> Boolean) : Sambungan { override fun tanya(q: ByteArray) = if (mati()) throw IOException() else jawab(q); override fun close() {} }
    @Test fun jalurYangDihalangiDiganti() {
        val a = PenanyaDns.SEMUA; var waktu = 0L; var halangi = setOf(a[0]); val dibuka = mutableListOf<Jalur>(); var putus = false; var polos = 0
        val p = PenanyaDns(a, { dibuka += it; if (it in halangi) throw IOException(); Palsu(it) { putus } }, { polos++; jawab(it) }, { waktu })
        p.tanya(tanya("a.b")); assertEquals(listOf(a[0], a[1]), dibuka); assertFalse(p.terhalang); p.tanya(tanya("c.d")); assertEquals("sambungan dipakai lagi", 2, dibuka.size)
        // Sambungannya diputus: dibuat baru lewat jalur yang terakhir berhasil, bukan dari awal.
        putus = true; halangi = a.toSet(); p.tanya(tanya("e.f")); assertEquals(1, polos); assertTrue(p.terhalang); val n = dibuka.size; p.tanya(tanya("g.h")); assertEquals("tidak menunggu lagi", n, dibuka.size); assertEquals(2, polos)
        putus = false; halangi = emptySet(); waktu += PenanyaDns.JEDA_POLOS; p.tanya(tanya("i.j")); assertEquals(a[1], dibuka.last()); assertFalse("aman lagi", p.terhalang); assertEquals(2, polos)
    }
    /** AdGuard dihalangi sama sekali: nama situs tetap terjawab oleh DNS jaringannya. */
    @Test fun dnsJaringanMenjadiCadangan() {
        java.net.DatagramSocket(0, java.net.InetAddress.getLoopbackAddress()).use { s ->
            kotlin.concurrent.thread { val p = java.net.DatagramPacket(ByteArray(512), 512); s.receive(p); val d = jawab(p.data.copyOf(p.length)); s.send(java.net.DatagramPacket(d, d.size, p.socketAddress)) }
            val q = tanya("a.b"); assertArrayEquals(jawab(q), PenanyaDns.tanyaPolos(q, listOf(java.net.InetAddress.getLoopbackAddress()), s.localPort))
        }
    }
    @Test fun jawabanWebDibaca() {
        fun b(s: String) = SambunganAman.bacaWeb(s.byteInputStream()).decodeToString()
        assertEquals("halo", b("HTTP/1.1 200 OK\r\nContent-Length: 4\r\n\r\nhaloSISA")); assertEquals("halo", b("HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n2\r\nha\r\n2\r\nlo\r\n0\r\n\r\n"))
        listOf("HTTP/1.1 403 X\r\nContent-Length: 1\r\n\r\nx", "HTTP/1.1 200 OK\r\n\r\n", "HTTP/1.1 200 OK\r\nContent-Length: 9\r\n\r\nx", "").forEach { s -> try { b(s); fail(s) } catch (e: IOException) { } }
    }
    /** Ke AdGuard sungguhan. Dijalankan hanya bila diminta: ADGUARD=proksi:port. */
    @Test fun adguardSungguhan() {
        val proksi = System.getenv("ADGUARD"); assumeTrue(!proksi.isNullOrEmpty()); val (h, p) = proksi!!.split(':')
        val s = SambunganAman(PenanyaDns.SEMUA[0]) { j -> Socket(h, p.toInt()).apply { getOutputStream().write("CONNECT ${PenanyaDns.NAMA}:${j.port} HTTP/1.1\r\nHost: ${PenanyaDns.NAMA}\r\n\r\n".toByteArray()); val b = StringBuilder(); while (!b.endsWith("\r\n\r\n")) b.append(getInputStream().read().toChar()); check(" 200" in b.lines()[0]) { b } } }
        fun ip(n: String) = s.tanya(tanya(n)).let { d -> if (d[7].toInt() == 0) "kosong" else d.takeLast(4).joinToString(".") { (it.toInt() and 255).toString() } }
        listOf("googleads.g.doubleclick.net", "config.unityads.unity3d.com", "startup.mobile.yandex.net").forEach { assertEquals(it, "0.0.0.0", ip(it)) }; assertNotEquals("0.0.0.0", ip("www.google.com")); println("AdGuard sungguhan: cocok"); s.close()
    }
}
