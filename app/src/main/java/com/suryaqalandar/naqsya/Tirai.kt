package com.suryaqalandar.naqsya

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.compose.ui.graphics.toArgb

/**
 * Menutup layar HP seketika begitu anak menekan Home, sampai Naqsya tampil lagi,
 * sehingga tidak ada celah untuk mengetuk apa pun di antaranya.
 * Dari layar Naqsya sendiri yang ditampilkan adalah potret layar itu, sehingga Home seolah tidak berbuat apa-apa.
 * Wajah Ahmad hanya tampil bila anak keluar dari permainan, atau bila layarnya tidak bisa dipotret.
 */
class Tirai(private val c: Context, private val gagal: () -> Unit = {}, private val ketuk: () -> Unit) {
    private val h = Handler(Looper.getMainLooper())
    private val wm = c.getSystemService(WindowManager::class.java)
    /**
     * Saat jari mulai mengusap, Naqsya masih dianggap di depan dan sempat dilanjutkan lagi, padahal layar HP baru akan tampil.
     * Karena itu tirai baru dibuka bila Naqsya benar-benar sudah tampil dan memegang layarnya.
     */
    private val lepas = object : Runnable {
        override fun run() {
            if (!Naqsya.diDepan) { sudahKembali = false; return }
            if (!Naqsya.terfokus && SystemClock.elapsedRealtime() - ditutupPada < PALING_RAGU) h.postDelayed(this, 50) else copot()
        }
    }
    private var ditutupPada = 0L
    /** Naqsya tidak kunjung tampil: tirai menyerah dan beristirahat, supaya HP tidak pernah tertutup terus. */
    private val menyerah = Runnable { copot(); istirahatSampai = SystemClock.elapsedRealtime() + ISTIRAHAT; gagal() }
    private var istirahatSampai = 0L
    /** Jendelanya sudah dititipkan ke Android, tetapi belum tentu terlihat. */
    private var terpasang = false
    /** Naqsya sudah tampil sejak tirai ini ditutup; tinggal menunggu dibuka. */
    private var sudahKembali = false
    var tampil = false; private set

    private val ahmad: View by lazy {
        FrameLayout(c).apply {
            setBackgroundColor(W.Langit.toArgb())
            val sisi = (170 * resources.displayMetrics.density).toInt()
            addView(ImageView(c).apply { setImageResource(R.drawable.ahmad_wajah) }, FrameLayout.LayoutParams(sisi, sisi, Gravity.CENTER))
        }
    }
    private val potret by lazy { ImageView(c).apply { scaleType = ImageView.ScaleType.FIT_XY } }
    private val isi by lazy {
        FrameLayout(c).apply {
            setOnClickListener { ketuk() }
            addView(potret); addView(ahmad, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
    }
    private val tampilkanAhmad = Runnable { terakhir?.let { pasang(it) } ?: run { ahmad.visibility = View.VISIBLE } }
    val ahmadTampak get() = tampil && ahmad.visibility == View.VISIBLE
    /** Potret yang baru saja dipakai, disimpan sebentar: Home yang ditekan beruntun tidak sempat dipotret ulang. */
    private var terakhir: Bitmap? = null
    private val lupakan = Runnable { terakhir = null }
    /** Bertambah setiap tirai ditutup, supaya potret yang terlambat selesai tidak dipakai. */
    private var giliran = 0

    /** Menampilkan layar Naqsya sendiri di tirai. Bila potretnya belum siap, diambil saat itu juga; ketukan sudah tertahan sejak sebelum jadi. */
    private fun potret() {
        h.removeCallbacks(tampilkanAhmad)
        h.removeCallbacks(lupakan); if (Naqsya.sedangMain) terakhir = null
        if (Naqsya.sedangMain) { tampilkanAhmad.run(); return }
        val siap = Potret.siap; if (siap != null) { pasang(siap); return }
        ahmad.visibility = View.GONE; h.postDelayed(tampilkanAhmad, TUNGGU_POTRET)
        val n = ++giliran
        Potret.ambil { if (n == giliran && tampil) { if (it != null) pasang(it) else tampilkanAhmad.run() } }
    }
    private fun pasang(b: Bitmap) {
        h.removeCallbacks(tampilkanAhmad); ahmad.visibility = View.GONE; terakhir = b
        potret.layoutParams = FrameLayout.LayoutParams(b.width, b.height, Gravity.TOP or Gravity.LEFT).apply { leftMargin = Potret.letak[0]; topMargin = Potret.letak[1] }
        potret.setImageBitmap(b)  // tetap dipakai sampai tirai dibuka, berapa kali pun Home ditekan
    }

    /** Dipasang lebih dulu tanpa terlihat, supaya saat dibutuhkan tinggal ditampilkan. Selama tersembunyi tidak menghalangi apa pun. */
    fun siapkan() {
        if (terpasang || !Settings.canDrawOverlays(c)) return
        val p = LayoutParams(MATCH_PARENT, MATCH_PARENT, LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT)
        p.windowAnimations = 0
        // Sampai ke tepi paling bawah, termasuk di balik tombol navigasi.
        if (Build.VERSION.SDK_INT >= 30) p.fitInsetsTypes = 0
        p.layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS else LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        isi.visibility = View.GONE
        try { wm.addView(isi, p); terpasang = true } catch (e: RuntimeException) { Log.w("Naqsya", "Tirai tidak bisa dipasang", e) }
    }

    fun tutup() {
        h.removeCallbacks(lepas); ditutupPada = SystemClock.elapsedRealtime()
        if (tampil) {
            // Home ditekan berulang-ulang: Naqsya sempat kembali, jadi hitungan menyerahnya mulai lagi dan tidak ada celah.
            if (sudahKembali) { sudahKembali = false; h.removeCallbacks(menyerah); h.postDelayed(menyerah, PALING_LAMA) }
            return
        }
        if (SystemClock.elapsedRealtime() < istirahatSampai || !Settings.canDrawOverlays(c)) return
        siapkan(); if (!terpasang) return
        tampil = true; sudahKembali = false; potret(); isi.visibility = View.VISIBLE
        h.postDelayed(menyerah, PALING_LAMA)
    }

    /** [nanti] memberi waktu layar di baliknya selesai digambar, supaya tidak berkedip. */
    fun buka(nanti: Long = 0) {
        // Pembukaannya sudah dijadwalkan: panggilan berikutnya tidak boleh mengundurkannya.
        if (!tampil || nanti > 0 && sudahKembali) return
        h.removeCallbacks(lepas); sudahKembali = nanti > 0
        if (nanti > 0) h.postDelayed(lepas, maxOf(nanti, ditutupPada + PALING_CEPAT - SystemClock.elapsedRealtime())) else copot()
    }

    /** Mulai dari awal, tidak menunggu istirahatnya selesai: layar baru dinyalakan, atau Naqsya sudah tampil lagi. */
    fun segar() { copot(); istirahatSampai = 0 }
    fun bangun() { istirahatSampai = 0 }

    private fun copot() {
        h.removeCallbacks(lepas); h.removeCallbacks(menyerah); h.removeCallbacks(tampilkanAhmad); tampil = false; sudahKembali = false; giliran++
        if (terpasang) { isi.visibility = View.GONE; potret.setImageDrawable(null) }
        h.removeCallbacks(lupakan); h.postDelayed(lupakan, INGAT)
    }

    /** Penjaga berhenti: jendelanya diambil kembali. */
    fun buang() {
        copot(); if (!terpasang) return
        terpasang = false
        try { wm.removeViewImmediate(isi) } catch (e: RuntimeException) { Log.w("Naqsya", "Tirai sudah terlepas", e) }
    }

    companion object { const val PALING_LAMA = 6000L; const val PALING_CEPAT = 750L; const val PALING_RAGU = 2500L; const val ISTIRAHAT = 5000L
        const val TUNGGU_POTRET = 250L; const val INGAT = 3000L }
}
