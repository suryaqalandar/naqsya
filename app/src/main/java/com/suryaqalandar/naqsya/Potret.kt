package com.suryaqalandar.naqsya

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.PixelCopy
import android.view.View
import android.view.ViewTreeObserver
import android.view.Window

/**
 * Potret layar Naqsya untuk [Tirai]. Diambil sekali setiap layarnya selesai berubah dan diam,
 * supaya saat Home ditekan gambarnya sudah siap dan tidak ada jeda. Hanya di memori, dibuang saat Naqsya tidak tampil.
 */
object Potret {
    private val h = Handler(Looper.getMainLooper())
    private var jendela: Window? = null
    private var dasar: View? = null
    private var gambar: Bitmap? = null
    /** Bertambah setiap layar digambar; potret yang nomornya sama berarti masih persis seperti layarnya. */
    private var gambarKe = 0
    private var potretKe = -1
    private val pemantau = ViewTreeObserver.OnDrawListener { gambarKe++; h.removeCallbacks(siapkan); h.postDelayed(siapkan, DIAM) }
    private val siapkan: Runnable = Runnable { if (Naqsya.modeAnak && PenjagaWaktu.hidup?.tirai?.tampil != true) ambil { } }

    /** Letak sudut kiri atas jendelanya di layar HP. */
    val letak = IntArray(2)
    /** Potret yang masih persis seperti layar saat ini, atau null. */
    val siap: Bitmap? get() = gambar?.takeIf { potretKe == gambarKe }

    fun pantau(w: Window) {
        if (jendela === w) return
        lepas(); jendela = w; dasar = w.decorView.also { it.viewTreeObserver.addOnDrawListener(pemantau) }
        h.postDelayed(siapkan, DIAM)
    }

    fun lepas() {
        h.removeCallbacks(siapkan)
        dasar?.viewTreeObserver?.takeIf { it.isAlive }?.removeOnDrawListener(pemantau)
        jendela = null; dasar = null; gambar = null; potretKe = -1
    }

    /** Menyalin layar saat ini. Hasilnya null bila tidak bisa. */
    fun ambil(selesai: (Bitmap?) -> Unit) {
        val w = jendela; val d = dasar
        if (w == null || d == null || d.width <= 0 || d.height <= 0) { selesai(null); return }
        val ke = gambarKe
        try {
            val b = Bitmap.createBitmap(d.width, d.height, Bitmap.Config.ARGB_8888); d.getLocationOnScreen(letak)
            PixelCopy.request(w, b, { hasil ->
                val jadi = b.takeIf { hasil == PixelCopy.SUCCESS }
                if (jadi != null && jendela === w) { gambar = jadi; potretKe = ke }
                selesai(jadi)
            }, h)
        } catch (e: RuntimeException) { Log.w("Naqsya", "Layar tidak bisa dipotret", e); selesai(null) }
    }

    private const val DIAM = 300L
}
