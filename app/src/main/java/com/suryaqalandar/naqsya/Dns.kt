package com.suryaqalandar.naqsya

import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/** Membaca dan menyusun paket DNS. Tidak bergantung pada Android, supaya bisa diuji sendiri. */
object Dns {
    /** Satu pertanyaan DNS yang datang lewat terowongan: paket IPv4/UDP menuju port 53. */
    class Paket(val asal: ByteArray, val tujuan: ByteArray, val port: Int, val isi: ByteArray)

    private fun ByteArray.u16(i: Int) = (this[i].toInt() and 255 shl 8) or (this[i + 1].toInt() and 255)
    private fun ByteArray.taruh16(i: Int, n: Int) { this[i] = (n shr 8).toByte(); this[i + 1] = n.toByte() }

    /** Null bila bukan pertanyaan DNS lewat UDP. */
    fun baca(p: ByteArray, n: Int): Paket? {
        if (n < 28 || p[0].toInt() and 0xF0 != 0x40 || p[9].toInt() != 17) return null
        val kepala = (p[0].toInt() and 15) * 4
        if (kepala < 20 || n < kepala + 8 + 12 || p.u16(kepala + 2) != 53) return null
        val akhir = kepala + p.u16(kepala + 4); if (akhir > n || akhir < kepala + 20) return null
        return Paket(p.copyOfRange(12, 16), p.copyOfRange(16, 20), p.u16(kepala), p.copyOfRange(kepala + 8, akhir))
    }

    /** Jawaban dibungkus lagi menjadi paket IPv4/UDP menuju aplikasi yang bertanya. */
    fun bungkus(p: Paket, jawaban: ByteArray): ByteArray {
        val h = ByteArray(28 + jawaban.size)
        h[0] = 0x45; h.taruh16(2, h.size); h[6] = 0x40; h[8] = 64; h[9] = 17
        p.tujuan.copyInto(h, 12); p.asal.copyInto(h, 16)
        var s = 0; for (i in 0 until 20 step 2) s += h.u16(i); while (s > 0xFFFF) s = (s and 0xFFFF) + (s shr 16); h.taruh16(10, s.inv() and 0xFFFF)
        h.taruh16(20, 53); h.taruh16(22, p.port); h.taruh16(24, 8 + jawaban.size)
        jawaban.copyInto(h, 28); return h
    }

    /** Akhir bagian pertanyaan (nama, jenis, kelas), atau null bila bentuknya tidak biasa. */
    private fun akhirTanya(q: ByteArray): Int? {
        if (q.size < 17 || q.u16(4) != 1) return null
        var i = 12; while (i < q.size && q[i].toInt() != 0) { val l = q[i].toInt() and 255; if (l > 63) return null; i += l + 1 }
        return (i + 5).takeIf { it <= q.size }
    }
    fun nama(q: ByteArray): String? {
        akhirTanya(q) ?: return null
        val b = StringBuilder(); var i = 12
        while (q[i].toInt() != 0) { val l = q[i].toInt(); if (b.isNotEmpty()) b.append('.'); b.append(String(q, i + 1, l, Charsets.ISO_8859_1)); i += l + 1 }
        return b.toString().lowercase()
    }
    /** Nama dan jenis pertanyaannya; dua pertanyaan yang sama punya kunci yang sama. */
    fun kunci(q: ByteArray): String? = akhirTanya(q)?.let { nama(q) + "/" + q.u16(it - 4) }
    fun nomor(d: ByteArray) = d.u16(0)
    fun denganNomor(d: ByteArray, n: Int) = d.copyOf().also { it.taruh16(0, n) }

    /** [kode] 3: nama itu tidak ada. 2: sedang tidak bisa dijawab. */
    fun tolak(q: ByteArray, kode: Int): ByteArray? {
        val akhir = akhirTanya(q) ?: return null
        return q.copyOf(akhir).also { it[2] = (0x80 or (q[2].toInt() and 1)).toByte(); it[3] = (0x80 or kode).toByte(); for (i in 6 until 12) it[i] = 0 }
    }

    /** Lama jawaban ini boleh diingat, dalam detik. */
    fun umur(d: ByteArray): Int = try {
        var i = akhirTanya(d)!!; var u = Int.MAX_VALUE
        repeat(d.u16(6)) {
            while (true) { val l = d[i].toInt() and 255; if (l == 0) { i++; break }; if (l >= 192) { i += 2; break }; i += l + 1 }
            u = minOf(u, (d.u16(i + 4) shl 16) or d.u16(i + 6)); i += 10 + d.u16(i + 8)
        }
        if (d[3].toInt() and 15 > 3 || d[3].toInt() and 15 in 1..2) 0 else if (u == Int.MAX_VALUE) 30 else u.coerceIn(30, 3600)
    } catch (e: RuntimeException) { 0 }

    /**
     * Jaringan iklan yang paling sering dipakai game, ditolak langsung di HP. Cadangan untuk saat AdGuard tidak bisa dihubungi
     * secara aman; selebihnya AdGuard punya daftar yang jauh lebih lengkap.
     */
    private val IKLAN = setOf(
        "doubleclick.net", "googlesyndication.com", "admob.com", "unityads.unity3d.com", "applovin.com", "applvn.com", "supersonicads.com", "ironsrc.mobi", "ironsrc.com", "iads.unity3d.com",
        "vungle.com", "liftoff.io", "mintegral.com", "mintegral.net", "rayjump.com", "pangle.io", "pangle-ads.com", "pangolin-sdk-toutiao.com", "pangolin16.sgsnssdk.com", "inmobi.com", "inmobicdn.net",
        "chartboost.com", "adcolony.com", "mopub.com", "an.facebook.com", "inner-active.mobi", "fyber.com", "tapjoy.com", "tapjoyads.com", "startappservice.com", "startapp.com", "smaato.net", "bidmachine.io", "moloco.com",
        "adsrvr.org", "rubiconproject.com", "pubmatic.com", "taboola.com", "outbrain.com", "popads.net", "propellerads.com", "criteo.com",
    )
    fun iklan(nama: String): Boolean { var n = nama; while (true) { if (n in IKLAN) return true; n = n.substringAfter('.', ""); if ('.' !in n) return false } }
}

/** Jawaban yang masih berlaku tidak ditanyakan ulang, supaya permainan tetap cepat. */
class IngatanDns(private val kini: () -> Long = { System.nanoTime() / 1_000_000 }) {
    private class Isi(val jawaban: ByteArray, val sampai: Long)
    private val m = object : LinkedHashMap<String, Isi>(64, .75f, true) { override fun removeEldestEntry(e: MutableMap.MutableEntry<String, Isi>) = size > 800 }
    @Synchronized fun ambil(q: ByteArray): ByteArray? { val k = Dns.kunci(q) ?: return null; val x = m[k] ?: return null; if (x.sampai < kini()) { m.remove(k); return null }; return Dns.denganNomor(x.jawaban, Dns.nomor(q)) }
    @Synchronized fun simpan(q: ByteArray, d: ByteArray) { val u = Dns.umur(d); val k = Dns.kunci(q); if (u > 0 && k != null) m[k] = Isi(d, kini() + u * 1000L) }
}

/** Satu sambungan yang bisa dipakai untuk beberapa pertanyaan bergantian. */
interface Sambungan : Closeable { fun tanya(q: ByteArray): ByteArray }

/** Cara menghubungi AdGuard. [web]: lewat HTTPS (port 443), yang tampak seperti lalu lintas situs biasa. */
data class Jalur(val alamat: String, val web: Boolean) { val port get() = if (web) 443 else 853 }

/**
 * Bertanya kepada AdGuard "Family protection" (iklan, pelacak, dan situs dewasa) lewat sambungan terenkripsi, seperti DNS pribadi di Android.
 * DNS biasa di port 53 dibelokkan oleh banyak penyedia internet ke server mereka sendiri, sehingga saringannya tidak pernah dipakai.
 */
class PenanyaDns(
    private val jalur: List<Jalur> = SEMUA,
    private val buka: (Jalur) -> Sambungan = { SambunganAman(it) },
    private val polos: (ByteArray) -> ByteArray = { tanyaPolos(it) },
    private val kini: () -> Long = { System.nanoTime() / 1_000_000 },
) : Closeable {
    private val nganggur = ArrayDeque<Sambungan>()
    @Volatile private var pilihan = 0
    @Volatile private var polosSampai = Long.MIN_VALUE
    @Volatile private var tutup = false
    /** Benar bila terakhir kali semua jalur aman gagal dan terpaksa memakai DNS biasa. */
    @Volatile var terhalang = false; private set

    private fun pinjam() = synchronized(nganggur) { nganggur.removeLastOrNull() }
    private fun kembalikan(s: Sambungan) { val simpan = synchronized(nganggur) { (!tutup && nganggur.size < 6).also { if (it) nganggur.addLast(s) } }; if (!simpan) s.tutupDiam() }
    private fun pakai(s: Sambungan, q: ByteArray): ByteArray = try { s.tanya(q).also { kembalikan(s) } } catch (e: Exception) { s.tutupDiam(); throw e }

    fun tanya(q: ByteArray): ByteArray {
        // Sambungan lama mungkin sudah diputus server atau jaringannya berganti; dicoba satu per satu, lalu dibuat yang baru.
        while (true) { val s = pinjam() ?: break; try { return pakai(s, q).also { terhalang = false } } catch (e: Exception) { } }
        if (kini() >= polosSampai) {
            val mulai = pilihan
            for (i in jalur.indices) {
                val n = (mulai + i) % jalur.size
                try { return pakai(buka(jalur[n]), q).also { pilihan = n; terhalang = false } } catch (e: Exception) { }
            }
            // Sebentar saja: begitu jaringannya membaik, jalur aman dipakai lagi.
            polosSampai = kini() + JEDA_POLOS
        }
        return polos(q).also { terhalang = true }
    }
    override fun close() { tutup = true; synchronized(nganggur) { nganggur.forEach { it.tutupDiam() }; nganggur.clear() } }

    companion object {
        const val NAMA = "family.adguard-dns.com"
        const val JEDA_POLOS = 4000L
        val SEMUA = listOf(Jalur("94.140.14.15", true), Jalur("94.140.14.15", false), Jalur("94.140.15.16", true), Jalur("94.140.15.16", false))
        private fun Closeable.tutupDiam() = try { close() } catch (e: Exception) { }

        /**
         * Pilihan terakhir supaya internet tetap jalan: AdGuard tanpa enkripsi, lalu DNS milik jaringannya sendiri ([cadangan]).
         * Di sini iklan mungkin lolos; yang ada di daftar [Dns.iklan] tetap ditolak.
         */
        fun tanyaPolos(q: ByteArray, cadangan: List<InetAddress> = emptyList(), pintu: Int = 53): ByteArray {
            var gagal: Exception = IOException("tidak ada server")
            for (a in listOf(InetAddress.getByName(SEMUA[0].alamat)) + cadangan.take(2)) try {
                return DatagramSocket().use { s ->
                    s.soTimeout = 1200; s.connect(InetSocketAddress(a, pintu)); s.send(DatagramPacket(q, q.size))
                    val p = DatagramPacket(ByteArray(4096), 4096); do { s.receive(p) } while (p.length < 12 || Dns.nomor(p.data) != Dns.nomor(q)); p.data.copyOf(p.length)
                }
            } catch (e: Exception) { gagal = e }
            throw gagal
        }
    }
}

/** Alamat IP-nya dipakai langsung, sehingga tidak perlu bertanya DNS dulu; sertifikatnya tetap diperiksa terhadap namanya. */
class SambunganAman(private val j: Jalur, soket: (Jalur) -> Socket = ::hubungi) : Sambungan {
    private val s: SSLSocket
    private val masuk: InputStream
    init {
        val dasar = soket(j)
        try {
            s = (SSLSocketFactory.getDefault() as SSLSocketFactory).createSocket(dasar, PenanyaDns.NAMA, j.port, true) as SSLSocket
            s.soTimeout = 4000; s.startHandshake()
            if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(PenanyaDns.NAMA, s.session) && !namaCocok(s)) throw IOException("sertifikat bukan milik AdGuard")
            masuk = s.inputStream.buffered()
        } catch (e: Exception) { dasar.close(); throw e }
    }
    override fun tanya(q: ByteArray): ByteArray {
        val kirim = if (j.web) ("POST /dns-query HTTP/1.1\r\nHost: ${PenanyaDns.NAMA}\r\nContent-Type: application/dns-message\r\nAccept: application/dns-message\r\nContent-Length: ${q.size}\r\n\r\n").toByteArray() + q
        else byteArrayOf((q.size shr 8).toByte(), q.size.toByte()) + q
        s.outputStream.run { write(kirim); flush() }
        val d = if (j.web) bacaWeb(masuk) else DataInputStream(masuk).let { i -> ByteArray(i.readUnsignedShort()).also(i::readFully) }
        if (d.size < 12 || Dns.nomor(d) != Dns.nomor(q)) throw IOException("jawaban tidak cocok")
        return d
    }
    override fun close() = s.close()

    companion object {
        private fun hubungi(j: Jalur) = Socket().apply { try { tcpNoDelay = true; connect(InetSocketAddress(InetAddress.getByName(j.alamat), j.port), 2500) } catch (e: Exception) { close(); throw e } }
        /** Di luar Android pemeriksa bawaannya selalu menolak; nama di sertifikat dicocokkan sendiri. */
        private fun namaCocok(s: SSLSocket) = (s.session.peerCertificates[0] as java.security.cert.X509Certificate).subjectAlternativeNames.orEmpty().any {
            val n = it[1].toString(); n == PenanyaDns.NAMA || n.startsWith("*.") && PenanyaDns.NAMA.substringAfter('.') == n.drop(2)
        }
        private fun baris(i: InputStream): String { val b = StringBuilder(); while (true) { val c = i.read(); if (c < 0) throw EOFException(); if (c == 10) return b.toString().trimEnd('\r'); b.append(c.toChar()); if (b.length > 8000) throw IOException("kepala terlalu panjang") } }
        fun bacaWeb(i: InputStream): ByteArray {
            val status = baris(i).split(' ').getOrNull(1); var panjang = -1; var potongan = false
            while (true) { val b = baris(i); if (b.isEmpty()) break; val n = b.substringBefore(':').lowercase(); val v = b.substringAfter(':').trim(); if (n == "content-length") panjang = v.toInt(); if (n == "transfer-encoding" && "chunked" in v.lowercase()) potongan = true }
            val d = DataInputStream(i); val o = ByteArrayOutputStream()
            fun ambil(n: Int) { if (n < 0 || o.size() + n > 65535) throw IOException("jawaban terlalu besar"); o.write(ByteArray(n).also(d::readFully)) }
            if (potongan) while (true) { val n = baris(i).substringBefore(';').trim().toInt(16); if (n == 0) { while (baris(i).isNotEmpty()) { }; break }; ambil(n); baris(i) } else ambil(panjang)
            if (status != "200") throw IOException("HTTP $status"); return o.toByteArray()
        }
    }
}
