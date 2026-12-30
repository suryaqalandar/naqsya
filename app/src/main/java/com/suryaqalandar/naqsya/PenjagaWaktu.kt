package com.suryaqalandar.naqsya

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.widget.Toast

/** Menghitung waktu hanya saat anak memakai aplikasi lain, layar menyala, dan tidak sedang menelepon. */
class PenjagaWaktu : Service() {
    private val h = Handler(Looper.getMainLooper())
    private var terakhir = 0L
    private val kunci by lazy { Kunci(this) }
    private var depan: String? = null
    private var ditanyaSampai = 0L
    private var dicegatPada = -10_000L
    private val detak = object : Runnable {
        override fun run() { periksa(); h.postDelayed(this, 500) }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("waktu", "Penghitung waktu", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel("habis", "Waktu habis", NotificationManager.IMPORTANCE_HIGH))
        val n = pesan("waktu", "Naqsya menjaga waktu bermain")
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
        terakhir = SystemClock.elapsedRealtime()
        h.removeCallbacks(detak); h.post(detak)
        return START_STICKY
    }

    private fun periksa() {
        val kini = SystemClock.elapsedRealtime()
        val lama = kini - terakhir
        terakhir = kini
        Naqsya.segarkanHari()
        val menelepon = getSystemService(AudioManager::class.java).mode.let {
            it == AudioManager.MODE_IN_CALL || it == AudioManager.MODE_RINGTONE
        }
        if (!Naqsya.modeAnak || !getSystemService(PowerManager::class.java).isInteractive) return
        val ringan = kunci.ringan
        if (ringan) perbaruiDepan()
        val bermain = !Naqsya.diDepan && (if (ringan) depan in Naqsya.atur.izin else Naqsya.sedangMain)
        if (bermain && !menelepon) hitung(lama)
        if (ringan) cegat(kini, menelepon)
    }

    private fun hitung(lama: Long) {
        val sebelum = Naqsya.sisa
        if (sebelum > 0) Naqsya.simpanHari(Naqsya.hari.pakai(lama))
        val sesudah = Naqsya.sisa
        if (Naqsya.atur.ingatkan) peringatan(sebelum, sesudah)?.let {
            Toast.makeText(this, "Tinggal $it menit lagi, ya", Toast.LENGTH_LONG).show()
        }
        if (!Naqsya.bolehMain) habis()
    }

    /** Aplikasi yang terakhir tampil di layar, dari catatan pemakaian Android. */
    private fun perbaruiDepan() {
        val kini = System.currentTimeMillis()
        val dari = if (ditanyaSampai == 0L) kini - 10 * MENIT else ditanyaSampai - 2000
        val e = getSystemService(UsageStatsManager::class.java).queryEvents(dari, kini) ?: return
        val x = UsageEvents.Event()
        while (e.hasNextEvent()) { e.getNextEvent(x); if (x.eventType == UsageEvents.Event.ACTIVITY_RESUMED) depan = x.packageName }
        ditanyaSampai = kini
    }

    /** Mengembalikan anak ke Naqsya bila ia keluar atau membuka aplikasi yang tidak diizinkan. */
    private fun cegat(kini: Long, menelepon: Boolean) {
        if (Naqsya.diDepan) { Tirai.tutup(); return }
        if (kini < Naqsya.jedaSampai) return
        val telepon = if (menelepon || kini < Naqsya.teleponSampai) kunci.paketTelepon else emptySet()
        if (!harusDicegat(depan, packageName, Naqsya.atur.izin, Naqsya.bolehMain, telepon)) { Tirai.tutup(); return }
        if (kini - dicegatPada < 1500) return
        dicegatPada = kini
        val niat = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(MainActivity.PINTU, depan == Kunci.PLAY && Naqsya.bolehMain)
        Tirai.tampil(this, niat)
        startActivity(niat)
    }

    private fun habis() {
        Naqsya.sedangMain = false
        kunci.segarkanDaftar()
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        if (kunci.pengelola || kunci.matikanLayarBoleh) h.postDelayed({ if (!Naqsya.bolehMain) kunci.matikanLayar() }, 4000)
        else getSystemService(NotificationManager::class.java)
            .notify(2, pesan("habis", "Waktu bermain habis. Ketuk untuk kembali."))
    }

    private fun pesan(saluran: String, isi: String): Notification = Notification.Builder(this, saluran)
        .setSmallIcon(R.drawable.ikon).setContentTitle("Naqsya").setContentText(isi)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        .build()

    override fun onDestroy() { h.removeCallbacks(detak); Tirai.tutup(); super.onDestroy() }

    companion object {
        fun jalankan(c: Context) { c.startForegroundService(Intent(c, PenjagaWaktu::class.java)) }
        fun hentikan(c: Context) { c.stopService(Intent(c, PenjagaWaktu::class.java)) }
    }
}

/** Setelah HP dinyalakan ulang, penjaga langsung bekerja lagi. */
class SaatMenyala : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED && Naqsya.modeAnak) PenjagaWaktu.jalankan(c)
    }
}
