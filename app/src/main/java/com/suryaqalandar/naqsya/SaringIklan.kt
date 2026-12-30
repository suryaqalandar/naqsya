package com.suryaqalandar.naqsya

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.Log

/** TUTUP: tanpa internet sama sekali. SARING: internet lewat DNS yang menolak iklan dan situs dewasa. */
enum class Jalur { TUTUP, SARING }

/** Jalur untuk aplikasi yang sedang dipakai anak, atau null bila iklan tidak ditolak. */
fun jalurUntuk(paket: String?, a: Pengaturan): Jalur? = when {
    !a.tolakIklan || paket !in a.izin -> null
    paket in a.internet -> Jalur.SARING
    else -> Jalur.TUTUP
}

/**
 * Jawaban "alamat tidak ada" untuk satu pertanyaan DNS (IPv4, UDP), atau null bila bukan DNS.
 * Dengan jawaban ini aplikasi langsung tahu tidak ada internet, tidak menunggu lama.
 */
fun tolakDns(b: ByteArray, n: Int): ByteArray? {
    fun u(i: Int) = b[i].toInt() and 0xFF
    if (n < 28 || u(0) shr 4 != 4 || u(9) != 17) return null
    val h = (u(0) and 0xF) * 4
    if (h < 20 || n < h + 20 || u(h + 2) shl 8 or u(h + 3) != 53) return null
    val r = b.copyOf(n)
    b.copyInto(r, 12, 16, 20); b.copyInto(r, 16, 12, 16)              // tukar alamat; jumlah periksa IP tidak berubah
    b.copyInto(r, h, h + 2, h + 4); b.copyInto(r, h + 2, h, h + 2)    // tukar porta
    r[h + 6] = 0; r[h + 7] = 0                                        // UDP tanpa jumlah periksa, sah di IPv4
    r[h + 10] = (u(h + 10) or 0x80).toByte(); r[h + 11] = 0x83.toByte()
    return r
}

/** VPN lokal yang hanya berlaku untuk aplikasi pilihan orang tua, dan hanya selama HP dikunci untuk anak. */
class SaringIklan : VpnService() {
    @Volatile private var pipa: ParcelFileDescriptor? = null
    private var dijawab: ParcelFileDescriptor? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val j = i?.getStringExtra(JALUR)?.let(Jalur::valueOf)
        if (j == null || !Naqsya.modeAnak) { tutup(); stopSelf(); return START_NOT_STICKY }
        pasang(j)
        return START_NOT_STICKY
    }

    private fun pasang(j: Jalur) {
        val a = Naqsya.atur
        val b = Builder().setSession("Naqsya tanpa iklan").addAddress("10.111.0.1", 32).setMtu(1500)
        if (j == Jalur.TUTUP) b.addAddress("fd00:6e61::1", 128).addRoute("0.0.0.0", 0).addRoute("::", 0).addDnsServer("10.111.0.2")
        else {
            // Hanya DNS-nya yang diganti; data lain tetap lewat jaringan biasa.
            b.addRoute("192.0.2.1", 32).allowFamily(OsConstants.AF_INET).allowFamily(OsConstants.AF_INET6)
            DNS_KELUARGA.forEach(b::addDnsServer)
        }
        if (android.os.Build.VERSION.SDK_INT >= 29) b.setMetered(false)
        // Daftar kosong berarti berlaku untuk seluruh HP, jadi jangan dipasang bila tidak ada yang cocok.
        if ((a.izin.filter { jalurUntuk(it, a) == j }).count { p -> try { b.addAllowedApplication(p); true } catch (e: Exception) { false } } == 0) return
        val baru = try { b.establish() } catch (e: Exception) { Log.w("Naqsya", "Penolak iklan gagal dipasang", e); null } ?: return
        val lama = pipa; pipa = baru; aktif = j
        lepas(lama)
        if (j == Jalur.TUTUP) { dijawab = baru; Thread({ jawab(baru) }, "tolak-iklan").start() }
    }

    /** Pipa TUTUP ditutup oleh utasnya sendiri, supaya tidak ditutup saat sedang dibaca. */
    private fun lepas(p: ParcelFileDescriptor?) { if (p != null && p !== dijawab) p.close() }

    private fun jawab(p: ParcelFileDescriptor) {
        val b = ByteArray(2048)
        try {
            while (pipa === p) {
                val t = StructPollfd().apply { fd = p.fileDescriptor; events = OsConstants.POLLIN.toShort() }
                if (Os.poll(arrayOf(t), 500) == 0) continue
                val n = Os.read(p.fileDescriptor, b, 0, b.size)
                if (n > 0) tolakDns(b, n)?.let { Os.write(p.fileDescriptor, it, 0, it.size) }
            }
        } catch (e: ErrnoException) { Log.i("Naqsya", "Pipa ditutup") } catch (e: java.io.IOException) { Log.i("Naqsya", "Pipa ditutup") } finally { p.close() }
    }

    private fun tutup() { val p = pipa; pipa = null; aktif = null; lepas(p) }
    override fun onRevoke() { tutup(); super.onRevoke() }
    override fun onDestroy() { tutup(); super.onDestroy() }

    companion object {
        private const val JALUR = "jalur"
        /** AdGuard DNS "Family protection": iklan, pelacak, dan situs dewasa. */
        private val DNS_KELUARGA = listOf("94.140.14.15", "94.140.15.16", "2a10:50c0::bad1:ff", "2a10:50c0::bad2:ff")
        @Volatile var aktif: Jalur? = null; private set

        fun siap(c: Context) = try { prepare(c) == null } catch (e: Exception) { false }
        /** Memasang jalur [j]; null melepasnya. Dipasang ulang juga bila daftar aplikasinya berubah. */
        fun atur(c: Context, j: Jalur?) {
            try { c.startService(Intent(c, SaringIklan::class.java).putExtra(JALUR, j?.name)) }
            catch (e: IllegalStateException) { Log.w("Naqsya", "Penolak iklan belum bisa dimulai", e) }
        }
    }
}
