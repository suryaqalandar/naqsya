package com.suryaqalandar.naqsya

import android.content.Context
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream
import org.json.JSONArray

/** [cetak] adalah nomor yang tertulis di buku; [nomor] urutannya di dalam jilid. [gambar] terisi bila halaman berasal dari buku. */
data class Halaman(
    val jilid: Int, val nomor: Int, val judul: String, val baru: List<Pair<String, String>>, val latihan: List<String>, val kolom: Int,
    val cetak: Int = nomor, val gambar: File? = null, val petunjuk: String = "",
)

/**
 * Bacaan mengaji. Orang tua bisa memasang berkas buku miliknya (zip berisi "jilid/halaman.webp") dan memilih
 * memakai buku itu atau Jilid 1-6 bawaan. Bukunya tersimpan di HP dan tidak ikut di dalam APK maupun repositori.
 * Tanpa buku, dipakai Jilid 1-6 susunan sendiri dari assets/jilid.json (lihat alat/susun_jilid.py).
 */
object Materi {
    const val JUMLAH = 6
    var jilid: List<List<Halaman>> = emptyList(); private set
    var dariBuku = false; private set
    /** Benar bila berkas buku tersimpan di HP, walau sedang tidak dipakai. */
    var adaBuku = false; private set
    private val nama = Regex("([1-6])/(\\d{1,3})\\.webp")

    fun muat(c: Context, pakaiBuku: Boolean = true) {
        val buku = File(c.filesDir, "buku")
        val isi = (1..JUMLAH).map { j ->
            File(buku, "$j").listFiles().orEmpty().filter { it.extension == "webp" }.sortedBy { it.nameWithoutExtension.toInt() }
                .mapIndexed { i, f -> Halaman(j, i + 1, "", emptyList(), emptyList(), 1, f.nameWithoutExtension.toInt(), f) }
        }
        adaBuku = isi.any { it.isNotEmpty() }
        dariBuku = adaBuku && pakaiBuku
        jilid = if (dariBuku) isi else bawaan(c)
    }

    /** Menambahkan halaman dari berkas zip; jilid lain yang sudah ada tetap disimpan. Mengembalikan jumlah halaman. */
    fun pasang(c: Context, masuk: InputStream): Int {
        val sementara = File(c.cacheDir, "buku").apply { deleteRecursively() }
        var n = 0
        ZipInputStream(masuk.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val (j, h) = nama.matchEntire(e.name)?.destructured ?: continue
                if (++n > 400) break
                File(sementara, "$j/${h.toInt()}.webp").apply { parentFile!!.mkdirs() }.outputStream().use { z.copyTo(it) }
            }
        }
        if (n > 0) sementara.copyRecursively(File(c.filesDir, "buku"), overwrite = true)
        sementara.deleteRecursively(); muat(c)
        return n
    }

    private fun bawaan(c: Context): List<List<Halaman>> {
        val j = JSONArray(c.assets.open("jilid.json").bufferedReader().use { it.readText() })
        return (0 until j.length()).map { a ->
            val hal = j.getJSONArray(a)
            (0 until hal.length()).map { b ->
                val h = hal.getJSONObject(b); val baru = h.getJSONArray("baru"); val lat = h.getJSONArray("latihan")
                Halaman(a + 1, b + 1, h.getString("judul"),
                    (0 until baru.length()).map { baru.getJSONArray(it).let { x -> x.getString(0) to x.getString(1) } },
                    (0 until lat.length()).map { lat.getString(it) }, h.getInt("kolom"), petunjuk = h.getString("petunjuk"))
            }
        }
    }

    /** Halaman yang diminta, atau yang terdekat bila jilid itu belum ada. */
    fun halaman(j: Int, n: Int): Halaman {
        val isi = jilid.getOrNull(j - 1)?.takeIf { it.isNotEmpty() } ?: return jilid.first { it.isNotEmpty() }.first()
        return isi[(n - 1).coerceIn(isi.indices)]
    }

    /** Halaman sesudahnya. Setelah tamat: buku tetap di halaman terakhir, susunan sendiri mengulang surat pendek. */
    fun sesudah(h: Halaman): Halaman = when {
        h.nomor < jilid[h.jilid - 1].size -> halaman(h.jilid, h.nomor + 1)
        jilid.drop(h.jilid).any { it.isNotEmpty() } -> jilid.drop(h.jilid).first { it.isNotEmpty() }.first()
        dariBuku -> h
        else -> jilid.last().first { it.judul.startsWith("Surat") }
    }
}
