package com.suryaqalandar.naqsya

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** Yang bisa diminta halaman pelajaran kepada aplikasi. Dipanggil dari utas lain, jadi perintahnya diteruskan ke utas utama. */
class JembatanRagam(private val simpanan: Context, private val tutup: () -> Unit, private val getar: () -> Unit) {
    private val utama = Handler(Looper.getMainLooper())
    private val p get() = simpanan.getSharedPreferences("ragam", Context.MODE_PRIVATE)
    @JavascriptInterface fun baca(): String = p.getString("catatan", "")!!
    @JavascriptInterface fun simpan(isi: String) { if (isi.length < 50_000) p.edit().putString("catatan", isi).apply() }
    @JavascriptInterface fun tutup() { utama.post(tutup) }
    @JavascriptInterface fun bunyi(nama: String) = Suara.main(nama)
    @JavascriptInterface fun getar() { utama.post(getar) }
}

/** Satu halaman yang dipakai bergantian oleh semua pelajaran umum, supaya pelajaran berikutnya langsung terbuka. */
object Ragam {
    private var halaman: WebView? = null
    var siap by mutableStateOf(false); private set
    var gagal by mutableStateOf(false); private set
    var tutup: () -> Unit = {}

    /** Null bila HP tidak punya komponen WebView, atau komponennya sedang diperbarui. */
    fun ambil(c: Context): WebView? {
        if (gagal || halaman?.context !== c) buang()
        return halaman ?: try { buat(c).also { halaman = it } } catch (e: Throwable) { null }
    }
    fun lepas(c: Context) { if (halaman?.context === c) buang() }
    private fun buang() { halaman?.run { (parent as? ViewGroup)?.removeView(this); destroy() }; halaman = null; siap = false; gagal = false }

    /** Halaman bawaan saja: tanpa internet, tanpa tautan keluar, dan tanpa menu tekan lama yang bisa membuka pencarian. */
    @SuppressLint("SetJavaScriptEnabled")
    private fun buat(c: Context) = WebView(c).apply {
        // Tanpa ukuran yang tegas, WebView menganggap tinggi halamannya mengikuti isi, dan semua susunan layarnya runtuh.
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setBackgroundColor(W.Langit.toArgb()); overScrollMode = View.OVER_SCROLL_NEVER; isVerticalScrollBarEnabled = false
        settings.run {
            javaScriptEnabled = true; blockNetworkLoads = true; allowFileAccess = false; allowContentAccess = false; safeBrowsingEnabled = false
            textZoom = 100; useWideViewPort = true; setSupportZoom(false); setGeolocationEnabled(false)
        }
        setOnLongClickListener { true }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = true
            // Bila mesin halamannya terlalu lama untuk pelajaran ini, fungsinya tidak pernah ada.
            override fun onPageFinished(v: WebView, url: String) = v.evaluateJavascript("typeof naqsyaBuka") { if (it == "\"function\"") siap = true else gagal = true }
            override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean { gagal = true; return true }
        }
        addJavascriptInterface(JembatanRagam(c.applicationContext, { this@Ragam.tutup() }) { performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }, "HP")
        loadUrl("file:///android_asset/ragam.html")
    }
}

/** Satu pelajaran umum, misalnya "hitung". Isinya disusun oleh alat/ragam/susun.py. */
@Composable
fun LayarRagam(id: String, kembali: () -> Unit) {
    val c = LocalContext.current; val k by rememberUpdatedState(kembali)
    val web = remember { Ragam.ambil(c) }; val siap = Ragam.siap
    if (web == null || Ragam.gagal) {
        BackHandler(onBack = kembali)
        Layar(W.Langit, atas = 14.dp, bawah = { Tombol("Kembali", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = kembali) }) {
            Spacer(Modifier.weight(1f)); Tulis("Pelajaran ini belum bisa dibuka", 27, Modifier.fillMaxWidth(), tebal = 600, rata = TextAlign.Center, baris = 1.15)
            Tulis("Ayah atau Ibu, perbarui “Android System WebView” lewat toko aplikasi, lalu coba lagi.", 18, Modifier.fillMaxWidth(), rata = TextAlign.Center); Spacer(Modifier.weight(1f))
        }
        return
    }
    // Di tablet halamannya dibesarkan sebanding dengan layar lain.
    val lebar = Jendela.current.width.value.toInt().takeIf { it < LocalConfiguration.current.screenWidthDp - 1 } ?: 0
    LaunchedEffect(siap, lebar) { if (siap) web.evaluateJavascript("naqsyaLebar($lebar)", null) }
    LaunchedEffect(siap, id) { if (siap) web.evaluateJavascript("naqsyaBuka('$id')", null) }
    BackHandler { if (siap) web.evaluateJavascript("naqsyaMundur()", null) else kembali() }
    DisposableEffect(web) { Ragam.tutup = { k() }; web.onResume(); onDispose { Ragam.tutup = {}; web.onPause() } }
    Box(Modifier.fillMaxSize().background(W.Langit).systemBarsPadding()) {
        IkonBilah(W.Langit); AndroidView({ (web.parent as? ViewGroup)?.removeView(web); web }, Modifier.fillMaxSize())
    }
}
