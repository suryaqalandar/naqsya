package com.suryaqalandar.naqsya

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import android.util.Log
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Menolak iklan di seluruh HP, hanya selama HP dikunci untuk anak. Yang lewat sini hanya pertanyaan DNS: nama situs ditanyakan ke
 * AdGuard lewat jalur terenkripsi ([PenanyaDns]), dan situs iklan dijawab "tidak ada". Data lain tetap lewat jaringan biasa.
 */
class SaringIklan : VpnService() {
    private var pipa: ParcelFileDescriptor? = null
    private var kerja: Kerja? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.getBooleanExtra(NYALA, false) == true && Naqsya.modeAnak && Naqsya.atur.tolakIklan) { if (!aktif) pasang() } else hentikan()
        return START_NOT_STICKY
    }

    private fun pasang() {
        val b = Builder().setSession("Naqsya tanpa iklan").addAddress("10.111.0.1", 32).addDnsServer(DNS_SENDIRI).addRoute(DNS_SENDIRI, 32).setMtu(4096)
            .allowFamily(OsConstants.AF_INET).allowFamily(OsConstants.AF_INET6)
        if (Build.VERSION.SDK_INT >= 29) b.setMetered(false)
        // Seluruh HP disaring, seperti DNS pribadi: sebagian iklan dimuat oleh layanan sistem, bukan oleh permainannya. Naqsya sendiri di luar, supaya sambungannya ke AdGuard tidak berputar.
        val baru = try { b.addDisallowedApplication(packageName).establish() } catch (e: Exception) { Log.w("Naqsya", "Penolak iklan gagal dipasang", e); null }
        if (baru == null) { gagal = true; hentikan(); return }
        pipa = baru; kerja = Kerja(baru, getSystemService(ConnectivityManager::class.java)).also { it.start() }; aktif = true; gagal = false
    }

    /** Membaca pertanyaan satu per satu; tiap pertanyaan dijawab di utasnya sendiri supaya yang lambat tidak menahan yang lain. */
    private class Kerja(pipa: ParcelFileDescriptor, private val jaringan: ConnectivityManager) : Thread("naqsya-dns") {
        private val fd = pipa.fileDescriptor
        private val berhenti = Os.pipe()
        private val regu = ThreadPoolExecutor(12, 12, 20, TimeUnit.SECONDS, LinkedBlockingQueue(300), ThreadPoolExecutor.DiscardOldestPolicy()).apply { allowCoreThreadTimeOut(true) }
        private val penanya = PenanyaDns(polos = { PenanyaDns.tanyaPolos(it, dnsJaringan()) }); private val ingatan = IngatanDns()
        @Volatile private var selesai = false

        override fun run() {
            val isi = ByteArray(4096)
            try {
                while (!selesai) {
                    val p = arrayOf(StructPollfd().also { it.fd = fd; it.events = OsConstants.POLLIN.toShort() }, StructPollfd().also { it.fd = berhenti[0]; it.events = OsConstants.POLLIN.toShort() })
                    try { Os.poll(p, -1) } catch (e: ErrnoException) { if (e.errno == OsConstants.EINTR) continue else throw e }
                    if (selesai || p[1].revents.toInt() != 0) break
                    val n = try { Os.read(fd, isi, 0, isi.size) } catch (e: ErrnoException) { if (e.errno == OsConstants.EAGAIN) continue else throw e }
                    val t = Dns.baca(isi, n) ?: continue
                    regu.execute { jawab(t) }
                }
            } catch (e: Exception) { if (!selesai) Log.w("Naqsya", "Penolak iklan terhenti", e) }
        }
        /** Naqsya di luar terowongannya sendiri, jadi yang terbaca adalah Wi-Fi atau data seluler yang sebenarnya. */
        private fun dnsJaringan() = try { jaringan.getLinkProperties(jaringan.activeNetwork)?.dnsServers.orEmpty().filter { it.hostAddress != DNS_SENDIRI } } catch (e: RuntimeException) { emptyList() }
        private fun jawab(t: Dns.Paket) {
            val q = t.isi; val nama = Dns.nama(q) ?: return
            val d = if (Dns.iklan(nama)) Dns.tolak(q, 3) else ingatan.ambil(q) ?: try { penanya.tanya(q).also { ingatan.simpan(q, it) } } catch (e: Exception) { Dns.tolak(q, 2) }
            terhalang = penanya.terhalang
            if (d != null && !selesai) try { val b = Dns.bungkus(t, d); Os.write(fd, b, 0, b.size) } catch (e: Exception) { }
        }
        /** Pipanya baru boleh ditutup sesudah utas pembacanya selesai. */
        fun tamat() { selesai = true; try { Os.write(berhenti[1], byteArrayOf(1), 0, 1) } catch (e: Exception) { }; join(1000); regu.shutdownNow(); thread { penanya.close() }; berhenti.forEach { try { Os.close(it) } catch (e: Exception) { } } }
    }

    private fun hentikan() { tutup(); stopSelf() }
    private fun tutup() { kerja?.tamat(); kerja = null; pipa?.close(); pipa = null; aktif = false; terhalang = false }
    override fun onRevoke() { tutup(); super.onRevoke() }
    override fun onDestroy() { tutup(); super.onDestroy() }

    companion object {
        private const val NYALA = "nyala"
        /** Alamat di dalam terowongan saja; pertanyaan ke sini dijawab oleh [Kerja]. */
        private const val DNS_SENDIRI = "10.111.0.2"
        @Volatile var aktif = false; private set
        /** Pemasangan terakhir ditolak Android; aplikasi tidak perlu menunggu penyaringnya. */
        @Volatile var gagal = false; private set
        /** Jaringan ini menghalangi semua jalur aman, sehingga sebagian iklan bisa lolos. */
        @Volatile var terhalang = false; private set
        private var diminta = false

        fun siap(c: Context) = try { prepare(c) == null } catch (e: Exception) { false }
        /**
         * Mematikan pun lewat perintah ke layanannya, bukan stopService: selama VPN terpasang Android ikut mengikat layanan ini,
         * jadi stopService tidak melepasnya. Perintah mati dilewati bila memang belum pernah dinyalakan.
         */
        fun atur(c: Context, nyala: Boolean) {
            if (!nyala && !diminta) return
            diminta = nyala
            try { c.startService(Intent(c, SaringIklan::class.java).putExtra(NYALA, nyala)) }
            catch (e: IllegalStateException) { Log.w("Naqsya", "Penolak iklan belum bisa dimulai", e) }
        }
    }
}
