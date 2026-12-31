package com.suryaqalandar.naqsya

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Rilis(val versi: String, val catatan: String, val alamat: String, val ukuran: Long)

sealed interface StatusPembaruan {
    data object Diam : StatusPembaruan
    data object Memeriksa : StatusPembaruan
    data object Terbaru : StatusPembaruan
    data class Ada(val rilis: Rilis) : StatusPembaruan
    data class Mengunduh(val versi: String, val persen: Int) : StatusPembaruan
    data class Siap(val versi: String) : StatusPembaruan
    data class Gagal(val pesan: String) : StatusPembaruan
}

/** "0.18.0" lebih baru daripada "0.9.5": dibandingkan angka demi angka, bukan sebagai tulisan. */
fun lebihBaru(a: String, b: String): Boolean {
    fun angka(v: String) = v.trim().removePrefix("v").split(".").map { x -> x.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }
    val x = angka(a); val y = angka(b)
    return (0 until maxOf(x.size, y.size)).map { (x.getOrElse(it) { 0 }).compareTo(y.getOrElse(it) { 0 }) }.firstOrNull { it != 0 }?.let { it > 0 } ?: false
}

/** Isi versi.json: {"versi": "0.18.0", "catatan": "...", "berkas": "Naqsya-0.18.0.apk", "ukuran": 25000000}. Berkasnya di folder yang sama. */
fun bacaRilis(json: String, sumber: String): Rilis {
    val r = JSONObject(json)
    return Rilis(r.getString("versi"), r.optString("catatan").trim(), sumber.substringBeforeLast('/') + "/" + r.getString("berkas"), r.optLong("ukuran"))
}

/**
 * Pembaruan dari cabang "rilis" di repo ini, yang hanya berisi APK dan versi.json. Diperiksa saat orang tua membuka Naqsya, atau saat ia mengetuk Cek pembaruan; tidak pernah dari layar anak.
 * APK yang diunduh diperiksa dulu: harus Naqsya, lebih baru, dan bertanda tangan sama dengan yang terpasang.
 */
object Pembaruan {
    var sumber = "https://raw.githubusercontent.com/suryaqalandar/naqsya/rilis/versi.json"
    var status by mutableStateOf<StatusPembaruan>(StatusPembaruan.Diam); private set

    /** Pemberitahuan di tengah layar sedang dibuka. */
    var tampil by mutableStateOf(false)
    /** Yang terakhir ditawarkan, untuk mencoba lagi bila unduhannya terputus. */
    var tawaran: Rilis? = null; private set
    private const val JEDA_CEK = 30 * 60_000L; private const val JEDA_NANTI = 24 * 60 * 60_000L
    private fun catatan(c: Context) = c.getSharedPreferences("pembaruan", Context.MODE_PRIVATE)
    /** Jam HP yang dimundurkan tidak boleh membuat pemeriksaan berhenti. */
    private fun baruSaja(pada: Long, jeda: Long, kini: Long) = kini - pada in 0 until jeda

    /** Diam-diam: bila tidak ada internet atau tidak ada yang baru, orang tua tidak melihat apa-apa. Paling sering setiap setengah jam. */
    suspend fun cekOtomatis(c: Context, kini: Long = System.currentTimeMillis()) {
        val p = catatan(c)
        if (status != StatusPembaruan.Diam && status != StatusPembaruan.Terbaru && status !is StatusPembaruan.Gagal && status !is StatusPembaruan.Ada) return
        if (baruSaja(p.getLong("cek", 0), JEDA_CEK, kini)) return
        val r = try { ambil() } catch (e: CancellationException) { throw e } catch (e: Exception) { return } ?: return
        p.edit().putLong("cek", kini).apply()
        if (!lebihBaru(r.versi, versi(c))) return
        tawaran = r; status = StatusPembaruan.Ada(r)
        if (p.getString("nantiVersi", null) != r.versi || !baruSaja(p.getLong("nanti", 0), JEDA_NANTI, kini)) tampil = true
    }

    /** Versi yang sama baru ditawarkan lagi besok; di Pengaturan tetap bisa dipasang kapan saja. */
    fun nanti(c: Context, kini: Long = System.currentTimeMillis()) {
        tampil = false; tawaran?.let { catatan(c).edit().putString("nantiVersi", it.versi).putLong("nanti", kini).apply() }
    }

    private suspend fun ambil(): Rilis? = withContext(Dispatchers.IO) {
        val k = buka(sumber)
        try { if (k.responseCode == 404) null else { sukses(k); bacaRilis(k.inputStream.bufferedReader().use { it.readText() }, sumber) } } finally { k.disconnect() }
    }

    private fun berkas(c: Context) = File(c.cacheDir, "pembaruan/naqsya.apk")
    private fun terpasang(c: Context): PackageInfo = c.packageManager.getPackageInfo(c.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    fun versi(c: Context): String = terpasang(c).versionName.orEmpty()

    suspend fun cek(c: Context) = jalankan("Tidak bisa memeriksa. Pastikan internet menyala, lalu coba lagi.") {
        status = StatusPembaruan.Memeriksa
        val r = ambil()
        status = when {
            r == null -> StatusPembaruan.Gagal("Belum ada pembaruan yang diterbitkan.")
            lebihBaru(r.versi, versi(c)) -> { tawaran = r; tampil = true; StatusPembaruan.Ada(r) }
            else -> StatusPembaruan.Terbaru
        }
    }

    suspend fun unduh(c: Context, r: Rilis) = jalankan("Unduhan terputus. Coba lagi.") {
        status = StatusPembaruan.Mengunduh(r.versi, 0)
        val sah = withContext(Dispatchers.IO) {
            val f = berkas(c); f.parentFile!!.mkdirs(); f.delete()
            if (!r.alamat.startsWith("https://")) return@withContext false
            val k = buka(r.alamat)
            try {
                sukses(k); val pasti = k.contentLengthLong; val total = if (pasti > 0) pasti else r.ukuran
                k.inputStream.use { masuk -> f.outputStream().use { keluar ->
                    val b = ByteArray(64 * 1024); var n = 0L; var persen = 0
                    while (true) {
                        ensureActive(); val x = masuk.read(b); if (x < 0) break
                        keluar.write(b, 0, x); n += x
                        val p = if (total > 0) (n * 100 / total).toInt().coerceAtMost(100) else 0
                        if (p != persen) { persen = p; status = StatusPembaruan.Mengunduh(r.versi, p) }
                    }
                    if (pasti > 0 && n != pasti) throw IOException("berkas tidak lengkap: $n dari $pasti")  // selebihnya dijamin tanda tangan APK
                } }
            } finally { k.disconnect() }
            sah(c, f).also { if (!it) f.delete() }
        }
        status = if (sah) StatusPembaruan.Siap(r.versi) else StatusPembaruan.Gagal("Berkasnya bukan Naqsya yang asli, jadi tidak dipasang.")
    }

    /** Paket sama, versi lebih baru, dan tanda tangan sama. */
    fun sah(c: Context, f: File): Boolean {
        val baru = c.packageManager.getPackageArchiveInfo(f.path, PackageManager.GET_SIGNING_CERTIFICATES) ?: return false
        val lama = terpasang(c)
        fun kunci(p: PackageInfo) = p.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet().orEmpty()
        return baru.packageName == c.packageName && baru.longVersionCode > lama.longVersionCode && kunci(baru).isNotEmpty() && kunci(baru) == kunci(lama)
    }

    /** Berkas unduhan tidak perlu lagi setelah terpasang. */
    fun bersihkan(c: Context) { berkas(c).delete() }

    /** Android boleh mengosongkan cache kapan saja; bila berkasnya hilang, tawarkan mengunduh lagi. */
    fun masihAda(c: Context) = berkas(c).exists().also { if (!it) status = StatusPembaruan.Gagal("Berkas unduhannya sudah tidak ada. Cek dan unduh lagi.") }

    fun bolehMemasang(c: Context) = c.packageManager.canRequestPackageInstalls()
    fun niatIzin(c: Context) = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}"))
    fun niatPasang(c: Context): Intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(FileProvider.getUriForFile(c, "${c.packageName}.berkas", berkas(c)), "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    private fun buka(alamat: String) = (URL(alamat).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000; readTimeout = 30_000; setRequestProperty("User-Agent", "Naqsya")
    }
    private fun sukses(k: HttpURLConnection) { if (k.responseCode !in 200..299) throw IOException("jawaban ${k.responseCode}") }

    private suspend fun jalankan(pesan: String, isi: suspend () -> Unit) = try { isi() } catch (e: CancellationException) { status = StatusPembaruan.Diam; throw e }
    catch (e: Exception) { Log.w("Naqsya", "Pembaruan gagal", e); status = StatusPembaruan.Gagal(pesan) }
}
