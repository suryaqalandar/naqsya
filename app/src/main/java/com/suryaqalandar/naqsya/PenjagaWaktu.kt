package com.suryaqalandar.naqsya

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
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
    private val detak = object : Runnable {
        override fun run() { periksa(); h.postDelayed(this, 1000) }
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
        if (!Naqsya.modeAnak || !Naqsya.sedangMain || menelepon ||
            !getSystemService(PowerManager::class.java).isInteractive) return
        val sebelum = Naqsya.sisa
        if (sebelum > 0) Naqsya.simpanHari(Naqsya.hari.pakai(lama))
        val sesudah = Naqsya.sisa
        if (Naqsya.atur.ingatkan) peringatan(sebelum, sesudah)?.let {
            Toast.makeText(this, "Tinggal $it menit lagi, ya", Toast.LENGTH_LONG).show()
        }
        if (!Naqsya.bolehMain) habis()
    }

    private fun habis() {
        Naqsya.sedangMain = false
        val kunci = Kunci(this)
        kunci.segarkanDaftar()
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        if (kunci.pengelola) h.postDelayed({ if (!Naqsya.bolehMain) kunci.matikanLayar() }, 4000)
        else getSystemService(NotificationManager::class.java)
            .notify(2, pesan("habis", "Waktu bermain habis. Ketuk untuk kembali."))
    }

    private fun pesan(saluran: String, isi: String): Notification = Notification.Builder(this, saluran)
        .setSmallIcon(R.drawable.ikon).setContentTitle("Naqsya").setContentText(isi)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        .build()

    override fun onDestroy() { h.removeCallbacks(detak); super.onDestroy() }

    companion object {
        fun jalankan(c: Context) { c.startForegroundService(Intent(c, PenjagaWaktu::class.java)) }
        fun hentikan(c: Context) { c.stopService(Intent(c, PenjagaWaktu::class.java)) }
    }
}
