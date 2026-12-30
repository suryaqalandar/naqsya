package com.suryaqalandar.naqsya

import android.content.Context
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
 * Khusus HP yang layar utamanya tidak diganti (Xiaomi). Menutup layar HP seketika begitu anak menekan Home, sampai Naqsya tampil lagi,
 * sehingga tidak ada celah untuk mengetuk apa pun di antaranya.
 */
class Tirai(private val c: Context, private val ketuk: () -> Unit) {
    private val h = Handler(Looper.getMainLooper())
    private val wm = c.getSystemService(WindowManager::class.java)
    private val lepas = Runnable { copot() }
    /** Naqsya tidak kunjung tampil: tirai menyerah dan beristirahat, supaya HP tidak pernah tertutup terus. */
    private val menyerah = Runnable { copot(); istirahatSampai = SystemClock.elapsedRealtime() + ISTIRAHAT }
    private var istirahatSampai = 0L
    private var terpasang = false
    val tampil get() = terpasang

    private val isi: View by lazy {
        FrameLayout(c).apply {
            setBackgroundColor(W.Langit.toArgb()); setOnClickListener { ketuk() }
            val sisi = (170 * resources.displayMetrics.density).toInt()
            addView(ImageView(c).apply { setImageResource(R.drawable.ahmad_wajah) }, FrameLayout.LayoutParams(sisi, sisi, Gravity.CENTER))
        }
    }

    fun tutup() {
        h.removeCallbacks(lepas)
        if (terpasang || SystemClock.elapsedRealtime() < istirahatSampai || !Settings.canDrawOverlays(c)) return
        val p = LayoutParams(MATCH_PARENT, MATCH_PARENT, LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.OPAQUE)
        p.windowAnimations = 0
        p.layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= 30) LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS else LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        try { wm.addView(isi, p); terpasang = true; h.postDelayed(menyerah, PALING_LAMA) } catch (e: RuntimeException) { Log.w("Naqsya", "Tirai tidak bisa dipasang", e) }
    }

    /** [nanti] memberi waktu layar di baliknya selesai digambar, supaya tidak berkedip. */
    fun buka(nanti: Long = 0) { if (terpasang) { h.removeCallbacks(lepas); if (nanti > 0) h.postDelayed(lepas, nanti) else copot() } }

    /** Layar baru dinyalakan: mulai dari awal, tidak menunggu istirahatnya selesai. */
    fun segar() { copot(); istirahatSampai = 0 }

    private fun copot() {
        h.removeCallbacks(lepas); h.removeCallbacks(menyerah); if (!terpasang) return
        terpasang = false
        try { wm.removeViewImmediate(isi) } catch (e: RuntimeException) { Log.w("Naqsya", "Tirai sudah terlepas", e) }
    }

    companion object { const val PALING_LAMA = 6000L; const val ISTIRAHAT = 5000L }
}
