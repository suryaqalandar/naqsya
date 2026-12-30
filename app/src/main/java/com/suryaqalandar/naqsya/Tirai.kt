package com.suryaqalandar.naqsya

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat

/** Penutup layar sesaat di atas aplikasi lain, sampai Naqsya tampil kembali. */
@SuppressLint("StaticFieldLeak")
object Tirai {
    private var v: View? = null

    fun tampil(c: Context, niat: Intent) {
        if (v != null) return
        val app = c.applicationContext
        val huruf = ResourcesCompat.getFont(app, R.font.baloo)
        val isi = LinearLayout(app).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(Color.rgb(31, 111, 168)); setPadding(64, 64, 64, 64)
            addView(TextView(app).apply { text = "Kembali ke Ahmad, yuk"; textSize = 28f; typeface = huruf; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
            addView(Button(app).apply { text = "Kembali"; isAllCaps = false; textSize = 20f; typeface = huruf; setOnClickListener { app.startActivity(niat) } },
                LinearLayout.LayoutParams(-2, -2).apply { topMargin = 48 })
        }
        try {
            app.getSystemService(WindowManager::class.java).addView(isi, WindowManager.LayoutParams(
                -1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.OPAQUE,
            ))
            v = isi
        } catch (e: Exception) { Log.w("Naqsya", "Tirai gagal", e) }
    }

    fun tutup() {
        val x = v ?: return
        v = null
        try { x.context.getSystemService(WindowManager::class.java).removeView(x) } catch (e: Exception) { Log.w("Naqsya", "Tirai", e) }
    }
}
