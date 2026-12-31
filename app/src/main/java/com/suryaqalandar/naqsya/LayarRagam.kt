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
class JembatanRagam(private val simpanan: Context, private val tutup: () -> Unit, private val keluar: () -> Unit, private val atur: () -> Unit, private val getar: () -> Unit) {
    private val utama = Handler(Looper.getMainLooper())
    private val p get() = simpanan.getSharedPreferences("ragam", Context.MODE_PRIVATE)
    @JavascriptInterface fun baca(): String = p.getString("catatan", "")!!
    @JavascriptInterface fun simpan(isi: String) { if (isi.length < 50_000) p.edit().putString("catatan", isi).apply() }
    @JavascriptInterface fun tutup() { utama.post(tutup) }
    @JavascriptInterface fun keluar() { utama.post(keluar) }
    @JavascriptInterface fun atur() { utama.post(atur) }
    @JavascriptInterface fun getar() { utama.post(getar) }
}

/** Halaman bawaan saja: tanpa internet, tanpa tautan keluar, dan tanpa menu tekan lama yang bisa membuka pencarian. */
@SuppressLint("SetJavaScriptEnabled")
private fun buatHalaman(c: Context, jembatan: (WebView) -> JembatanRagam, siap: (WebView) -> Unit, gagal: () -> Unit) = WebView(c).apply {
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
        override fun onPageFinished(v: WebView, url: String) = v.evaluateJavascript("typeof naqsyaMundur") { if (it == "\"function\"") siap(v) else gagal() }
        override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean { gagal(); return true }
    }
    addJavascriptInterface(jembatan(this), "HP")
    loadUrl("file:///android_asset/ragam.html")
}

/** Pelajaran umum: angka, huruf, dan mengenal sekitar. Isinya disusun oleh alat/ragam/susun.py. Tidak menambah dan tidak mengurangi waktu bermain. */
@Composable
fun LayarRagam(kembali: () -> Unit, orangTua: () -> Unit, keluar: () -> Unit) {
    val c = LocalContext.current; val k by rememberUpdatedState(kembali); val o by rememberUpdatedState(orangTua); val x by rememberUpdatedState(keluar)
    var gagal by remember { mutableStateOf(false) }; var siap by remember { mutableStateOf(false) }
    val web = remember {
        try { buatHalaman(c, { v -> JembatanRagam(c.applicationContext, { k() }, { x() }, { o() }) { v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) } }, { siap = true }, { gagal = true }) }
        catch (e: Throwable) { null }  // HP tanpa komponen WebView, atau yang sedang diperbarui
    }
    if (web == null || gagal) {
        Layar(W.Langit, atas = 14.dp, bawah = { Tombol("Kembali", Modifier.fillMaxWidth(), W.Matahari, W.Tua, tekan = kembali) }) {
            Spacer(Modifier.weight(1f)); Tulis("Pelajaran ini belum bisa dibuka", 27, Modifier.fillMaxWidth(), tebal = 600, rata = TextAlign.Center, baris = 1.15)
            Tulis("Ayah atau Ibu, perbarui “Android System WebView” lewat toko aplikasi, lalu coba lagi.", 18, Modifier.fillMaxWidth(), rata = TextAlign.Center); Spacer(Modifier.weight(1f))
        }
        return
    }
    // Di tablet halamannya dibesarkan sebanding dengan layar lain.
    val lebar = Jendela.current.width.value.toInt().takeIf { it < LocalConfiguration.current.screenWidthDp - 1 } ?: 0
    LaunchedEffect(siap, lebar) { if (siap) web.evaluateJavascript("naqsyaLebar($lebar)", null) }
    BackHandler { if (siap) web.evaluateJavascript("naqsyaMundur()", null) else kembali() }
    DisposableEffect(web) { onDispose { web.stopLoading(); web.destroy() } }
    Box(Modifier.fillMaxSize().background(W.Langit).systemBarsPadding()) { IkonBilah(W.Langit); AndroidView({ web }, Modifier.fillMaxSize()) }
}
