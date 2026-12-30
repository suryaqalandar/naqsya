package com.suryaqalandar.naqsya

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.OsConstants
import android.util.Log

/**
 * Menolak iklan untuk aplikasi pilihan orang tua, hanya selama HP dikunci untuk anak. Yang diganti hanya DNS-nya: nama situs
 * ditanyakan ke AdGuard, dan situs iklan dijawab "tidak ada". Internet tetap mengikuti keadaan HP.
 */
class SaringIklan : VpnService() {
    private var pipa: ParcelFileDescriptor? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.getBooleanExtra(NYALA, false) == true && Naqsya.modeAnak && Naqsya.atur.tolakIklan) pasang() else hentikan()
        return START_NOT_STICKY
    }

    private fun pasang() {
        // Data lain tetap lewat jaringan biasa; 192.0.2.1 hanya alamat contoh yang tidak dipakai siapa pun.
        val b = Builder().setSession("Naqsya tanpa iklan").addAddress("10.111.0.1", 32).addRoute("192.0.2.1", 32)
            .allowFamily(OsConstants.AF_INET).allowFamily(OsConstants.AF_INET6)
        DNS_KELUARGA.forEach(b::addDnsServer)
        if (Build.VERSION.SDK_INT >= 29) b.setMetered(false)
        // Daftar kosong berarti berlaku untuk seluruh HP, jadi jangan dipasang bila tidak ada aplikasi yang cocok.
        if (Naqsya.atur.izin.count { p -> try { b.addAllowedApplication(p); true } catch (e: Exception) { false } } == 0) { hentikan(); return }
        val baru = try { b.establish() } catch (e: Exception) { Log.w("Naqsya", "Penolak iklan gagal dipasang", e); null }
        if (baru == null) { gagal = true; hentikan(); return }
        val lama = pipa; pipa = baru; aktif = true; gagal = false; lama?.close()
    }

    private fun hentikan() { tutup(); stopSelf() }
    private fun tutup() { pipa?.close(); pipa = null; aktif = false }
    override fun onRevoke() { tutup(); super.onRevoke() }
    override fun onDestroy() { tutup(); super.onDestroy() }

    companion object {
        private const val NYALA = "nyala"
        /** AdGuard DNS "Family protection": iklan, pelacak, dan situs dewasa. */
        private val DNS_KELUARGA = listOf("94.140.14.15", "94.140.15.16")
        @Volatile var aktif = false; private set
        /** Pemasangan terakhir ditolak Android; aplikasi tidak perlu menunggu penyaringnya. */
        @Volatile var gagal = false; private set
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
