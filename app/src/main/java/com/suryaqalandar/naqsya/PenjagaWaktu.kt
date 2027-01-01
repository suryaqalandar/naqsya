package com.suryaqalandar.naqsya

import android.app.KeyguardManager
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
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.widget.Toast

/** Menghitung waktu hanya saat anak memakai aplikasi lain, layar menyala, dan tidak sedang menelepon. */
class PenjagaWaktu : Service() {
    private val h = Handler(Looper.getMainLooper())
    private var terakhir = 0L
    private val kunci by lazy { Kunci(this) }
    private var depan: String? = null
    private var ditanyaSampai = 0L
    private var iklanPada = -10_000L
    private var dicegatPada = -10_000L
    private val detak = object : Runnable {
        // Keluarnya anak harus cepat ketahuan; di dalam Naqsya sendiri tidak perlu.
        override fun run() { periksa(); h.postDelayed(this, if (Naqsya.diDepan) 500 else if (diumumkan) 200 else 100) }
    }
    val tirai by lazy { Tirai(this, { if (Naqsya.modeAnak && !Naqsya.diDepan) { Naqsya.tertahan = true; Naqsya.dilewati -= setOf("MUNCUL", "TERTAHAN") } }) { kembali() } }

    /** HP ini memang mengumumkan tombol Home. Kalau tidak pernah, layar depannya diperiksa dua kali lebih sering. */
    private var diumumkan = false
    /** Android mengumumkan tombol Home dan daftar aplikasi terakhir saat ditekan, sebelum layar HP sempat tampil. */
    private val tombolHome = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val sebab = i.getStringExtra("reason")?.lowercase() ?: return
            if ("home" in sebab || "recent" in sebab || "gesture" in sebab) { diumumkan = true; ditinggal() }
        }
    }

    /** Anak meninggalkan Naqsya atau permainannya: tirai dulu, lalu Naqsya dimunculkan, diulang sampai benar-benar tampil. */
    fun ditinggal() = paksaKembali()

    /** Naqsya baru saja tidak di depan. Bila sesaat kemudian belum kembali, anak memang pergi: langsung dimunculkan lagi, tanpa menunggu pemeriksaan berkala. */
    fun mungkinDitinggal() { h.removeCallbacks(pastikan); h.postDelayed(pastikan, 120) }
    private val pastikan = Runnable {
        if (Naqsya.modeAnak && !Naqsya.diDepan && !Naqsya.sedangMain && Naqsya.jedaSampai == 0L && getSystemService(PowerManager::class.java).isInteractive) ditinggal()
    }

    /** Tirainya hanya muncul bila izinnya ada; memunculkan Naqsya tetap dicoba berulang. */
    private fun paksaKembali() {
        if (!Naqsya.modeAnak || SystemClock.elapsedRealtime() < Naqsya.jedaSampai || sedangMenelepon()) return
        tirai.tutup(); Naqsya.sedangMain = false
        h.removeCallbacks(ulangi); percobaan = 0; h.post(ulangi)
    }

    /**
     * Layar mati lalu dinyalakan lagi setelah waktunya habis: yang tampil harus layar istirahat, bukan permainan yang tadi.
     * Naqsya sudah ditaruh di depan sejak layar mati, dipastikan lagi saat menyala dan saat kunci layarnya dibuka.
     */
    private val layarHp = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            memaksaSejak = 0
            if (Naqsya.modeAnak) Naqsya.segarkanHari()
            if (!Naqsya.modeAnak || Naqsya.bolehMain || Naqsya.diDepan) return
            when (i.action) {
                Intent.ACTION_USER_PRESENT -> { tirai.segar(); paksaKembali() }
                Intent.ACTION_SCREEN_ON -> if (getSystemService(KeyguardManager::class.java).isKeyguardLocked) coba() else { tirai.segar(); paksaKembali() }
                Intent.ACTION_SCREEN_OFF -> coba()
            }
        }
        private fun coba() { if (SystemClock.elapsedRealtime() >= Naqsya.jedaSampai && !sedangMenelepon()) kembali() }
    }
    private var percobaan = 0
    private val ulangi = object : Runnable {
        override fun run() {
            if (!Naqsya.modeAnak || SystemClock.elapsedRealtime() < Naqsya.jedaSampai || sedangMenelepon()) { tirai.buka(); return }
            if (percobaan == 0 || !Naqsya.diDepan) kembali()
            // Baru dianggap sudah kembali setelah lebih dari setengah detik: tepat sesudah Home ditekan, Naqsya masih tampak di depan.
            else if (percobaan >= 4) { tirai.buka(150); return }
            if (++percobaan < JEDA_ULANG.size) h.postDelayed(this, JEDA_ULANG[percobaan])
        }
    }

    private fun sedangMenelepon() = getSystemService(AudioManager::class.java).mode.let { it == AudioManager.MODE_IN_CALL || it == AudioManager.MODE_RINGTONE }

    override fun onCreate() {
        super.onCreate(); hidup = this; Suara.siapkan(this)
        val saring = IntentFilter(@Suppress("DEPRECATION") Intent.ACTION_CLOSE_SYSTEM_DIALOGS)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(tombolHome, saring, RECEIVER_EXPORTED) else registerReceiver(tombolHome, saring)
        val layar = IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT) }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(layarHp, layar, RECEIVER_NOT_EXPORTED) else registerReceiver(layarHp, layar)
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("waktu", "Penghitung waktu", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel("habis", "Waktu habis", NotificationManager.IMPORTANCE_HIGH))
        val keluar = PendingIntent.getActivity(this, 1, Intent(this, MainActivity::class.java).putExtra(MainActivity.KELUAR, true), PendingIntent.FLAG_IMMUTABLE)
        val n = pembuat("waktu", "Naqsya menjaga waktu bermain").addAction(Notification.Action.Builder(null, "Keluar (orang tua)", keluar).build()).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
        if (Naqsya.modeAnak) tirai.siapkan()
        terakhir = SystemClock.elapsedRealtime()
        h.removeCallbacks(detak); h.post(detak)
        return START_STICKY
    }

    private fun periksa() {
        val kini = SystemClock.elapsedRealtime()
        val lama = kini - terakhir
        terakhir = kini
        Naqsya.segarkanHari()
        val menelepon = sedangMenelepon()
        if (!Naqsya.modeAnak || !getSystemService(PowerManager::class.java).isInteractive) { tirai.buka(); memaksaSejak = 0; return }
        if (menelepon) tirai.buka()
        val lihat = kunci.lihatAplikasi
        if (lihat) perbaruiDepan()
        val bermain = !Naqsya.diDepan && (if (lihat) depan in Naqsya.atur.izin else Naqsya.sedangMain)
        if (bermain && !menelepon) {
            if (Naqsya.bolehMain) hitung(lama)
            // Hari berganti saat bermain: jatahnya masih utuh, anak hanya perlu mengaji dulu. Bila izin lihat ada, [cegat] yang mengembalikan.
            else if (!lihat) { Naqsya.sedangMain = false; kembali() }
        }
        if (bermain) jagaIklan(kini)
        if (lihat) cegat(kini, menelepon) else jagaTanpaIzin(kini, menelepon)
        if (lihat) matikanBilaMemaksa(kini, menelepon) else memaksaSejak = 0
    }

    /** Tanpa izin akses penggunaan pun, selama anak belum boleh bermain hanya Naqsya yang boleh tampil. */
    private fun jagaTanpaIzin(kini: Long, menelepon: Boolean) {
        if (Naqsya.bolehMain || Naqsya.diDepan || menelepon || kini < Naqsya.jedaSampai || kini - dicegatPada < 1500) return
        dicegatPada = kini; paksaKembali()
    }

    /** Pertahanan terakhir: permainan tetap di depan padahal waktunya habis, berarti HP menolak memunculkan Naqsya. Layarnya dimatikan lagi. */
    private fun matikanBilaMemaksa(kini: Long, menelepon: Boolean) {
        val memaksa = !Naqsya.bolehMain && !Naqsya.diDepan && !menelepon && kini >= Naqsya.jedaSampai && depan in Naqsya.atur.izin
        if (!memaksa) { memaksaSejak = 0; return }
        if (memaksaSejak == 0L) memaksaSejak = kini
        if (kini - memaksaSejak >= 8000 && kunci.matikanLayarBoleh) { memaksaSejak = 0; kunci.matikanLayar() }
    }
    private var memaksaSejak = 0L

    /** Memasang lagi penolak iklan bila terputus, misalnya setelah HP dinyalakan ulang. */
    private fun jagaIklan(kini: Long) {
        if (SaringIklan.aktif || !Naqsya.atur.tolakIklan || kini - iklanPada < MENIT || !SaringIklan.siap(this)) return
        iklanPada = kini; SaringIklan.atur(this, true)
    }

    private fun hitung(lama: Long) {
        val sebelum = Naqsya.sisa
        Naqsya.simpanHari(Naqsya.hari.pakai(lama))
        val sesudah = Naqsya.sisa
        if (Naqsya.atur.ingatkan) peringatan(sebelum, sesudah)?.let {
            if (it == 5) Suara.main("waktu")  // sekali saja, supaya tidak terasa seperti alarm
            Toast.makeText(this, "Tinggal $it menit lagi, ya", Toast.LENGTH_LONG).show()
        }
        if (!Naqsya.bolehMain) habis()
    }

    /** Aplikasi yang terakhir tampil di layar, dari catatan pemakaian Android. */
    private fun perbaruiDepan() {
        val kini = System.currentTimeMillis()
        // Jam HP bisa mundur (zona waktu, penyesuaian otomatis); mulai lagi supaya catatannya tetap terbaca.
        val dari = if (ditanyaSampai == 0L || ditanyaSampai > kini) kini - 10 * MENIT else ditanyaSampai - 2000
        val e = getSystemService(UsageStatsManager::class.java).queryEvents(dari, kini) ?: return
        val x = UsageEvents.Event()
        while (e.hasNextEvent()) { e.getNextEvent(x); if (x.eventType == UsageEvents.Event.ACTIVITY_RESUMED) depan = x.packageName }
        ditanyaSampai = kini
    }

    /** Mengembalikan anak ke Naqsya bila ia keluar atau membuka aplikasi yang tidak diizinkan. */
    private fun cegat(kini: Long, menelepon: Boolean) {
        if (Naqsya.diDepan || kini < Naqsya.jedaSampai || kini - dicegatPada < 600) return
        val telepon = if (menelepon) kunci.paketTelepon else emptySet()
        if (!harusDicegat(depan, packageName, Naqsya.atur.izin, Naqsya.bolehMain, telepon)) return
        dicegatPada = kini
        tirai.tutup()
        kembali(Naqsya.bolehMain && Naqsya.sedangMain && depan !in layarUtama)
    }

    /** Ke sini berarti anak menekan Home atau Recent, bukan dibawa iklan atau tautan ke aplikasi lain. */
    private val layarUtama by lazy {
        packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0).map { it.activityInfo.packageName }.toSet() - "com.android.settings" + "com.android.systemui"
    }

    /** Izin tampil di atas aplikasi lain membuat Naqsya boleh muncul sendiri dari latar belakang. */
    private fun kembali(pintu: Boolean = false) = startActivity(
        Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION).putExtra(MainActivity.PINTU, pintu))

    /** Layar sedang dijadwalkan mati karena waktu baru saja habis. Sesudah itu tombol di layar istirahat tidak menjadwalkannya lagi. */
    private var akanMati = false
    private val matikanNanti = Runnable { akanMati = false; if (Naqsya.modeAnak && !Naqsya.bolehMain && kunci.matikanLayarBoleh) kunci.matikanLayar() }
    /** Orang tua sedang memasukkan PIN: ditunda. Nol berarti batal, karena PIN-nya sudah benar. */
    fun tundaMatikan(lama: Long) {
        h.removeCallbacks(matikanNanti)
        if (lama <= 0) akanMati = false else if (akanMati) h.postDelayed(matikanNanti, lama)
    }

    /** Orang tua memilih cukup untuk hari ini: layarnya ikut beristirahat. */
    fun istirahat() { akanMati = true; tundaMatikan(2500) }

    private fun habis() {
        paksaKembali()
        // Beri waktu membaca pesannya, lalu layar mati. Hanya sekali: setelah dinyalakan lagi, layar istirahat tetap bisa dipakai untuk mengaji.
        akanMati = true; tundaMatikan(4000)
        getSystemService(NotificationManager::class.java).notify(HABIS, pesan("habis", "Waktu bermain habis. Ketuk untuk kembali."))
    }

    private fun pesan(saluran: String, isi: String): Notification = pembuat(saluran, isi).build()
    private fun pembuat(saluran: String, isi: String) = Notification.Builder(this, saluran)
        .setSmallIcon(R.drawable.ikon_kecil).setContentTitle("Naqsya").setContentText(isi)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))

    /** Tugasnya diusap dari daftar aplikasi: penjaga tetap ada dan Naqsya dimunculkan lagi. */
    override fun onTaskRemoved(i: Intent?) { super.onTaskRemoved(i); if (Naqsya.modeAnak) ditinggal() }

    override fun onDestroy() {
        hidup = null; h.removeCallbacksAndMessages(null); tirai.buang(); unregisterReceiver(tombolHome); unregisterReceiver(layarHp); super.onDestroy()
    }

    companion object {
        const val HABIS = 2
        private val JEDA_ULANG = longArrayOf(0, 100, 150, 150, 200, 200, 200, 300, 500, 900, 800)  // rapat di awal, supaya jedanya sesingkat mungkin
        /** Penjaga yang sedang berjalan, atau null. */
        var hidup: PenjagaWaktu? = null; private set
        const val DIBUKA = 3
        /** Setelah orang tua keluar: satu ketukan untuk mengunci lagi sebelum HP dikembalikan kepada anak. */
        fun kabarDibuka(c: Context) {
            val nm = c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel("dibuka", "Naqsya sedang ditutup", NotificationManager.IMPORTANCE_LOW))
            val i = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(MainActivity.KUNCI, true)
            nm.notify(DIBUKA, Notification.Builder(c, "dibuka").setSmallIcon(R.drawable.ikon_kecil).setContentTitle("Naqsya sedang ditutup")
                .setContentText("Ketuk untuk mengunci lagi untuk anak").setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 2, i, PendingIntent.FLAG_IMMUTABLE)).build())
        }
        /** Bila Android menolak, tidak apa-apa: penjaga dijalankan lagi begitu Naqsya dibuka. */
        fun jalankan(c: Context) {
            try { c.startForegroundService(Intent(c, PenjagaWaktu::class.java)) } catch (e: IllegalStateException) { Log.w("Naqsya", "Penjaga belum bisa dimulai", e) }
        }
        fun hentikan(c: Context) { c.stopService(Intent(c, PenjagaWaktu::class.java)) }
    }
}

/** Setelah HP dinyalakan ulang atau Naqsya diperbarui, penjaga langsung bekerja lagi. */
class SaatMenyala : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Pembaruan.bersihkan(c)
            // Versi lama mengunci dengan mengganti layar utama. Tanpa izin yang baru HP tidak terkunci, jadi orang tua diberi tahu.
            if (Naqsya.modeAnak && !Kunci(c).terkunci) { Naqsya.ubahModeAnak(false); PenjagaWaktu.kabarDibuka(c) }
        }
        if (i.action in listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED) && Naqsya.modeAnak) PenjagaWaktu.jalankan(c)
    }
}
