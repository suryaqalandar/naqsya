package com.suryaqalandar.naqsya

import android.content.Context
import org.json.JSONArray

data class Halaman(
    val jilid: Int, val nomor: Int, val judul: String, val baru: List<Pair<String, String>>, val latihan: List<String>, val kolom: Int,
)

/**
 * Jilid 1-6 dari assets/jilid.json, disusun oleh alat/susun_jilid.py. Susunannya buatan sendiri, bukan
 * salinan buku Iqro'; kata Jilid 2-6 diambil dari teks Al-Qur'an. Daftar periksa: PERIKSA_JILID.md.
 */
object Materi {
    var jilid: List<List<Halaman>> = emptyList(); private set

    fun muat(c: Context) {
        if (jilid.isNotEmpty()) return
        val j = JSONArray(c.assets.open("jilid.json").bufferedReader().use { it.readText() })
        jilid = (0 until j.length()).map { a ->
            val hal = j.getJSONArray(a)
            (0 until hal.length()).map { b ->
                val h = hal.getJSONObject(b); val baru = h.getJSONArray("baru"); val lat = h.getJSONArray("latihan")
                Halaman(a + 1, b + 1, h.getString("judul"),
                    (0 until baru.length()).map { baru.getJSONArray(it).let { x -> x.getString(0) to x.getString(1) } },
                    (0 until lat.length()).map { lat.getString(it) }, h.getInt("kolom"))
            }
        }
    }

    fun halaman(j: Int, n: Int): Halaman = jilid[(j - 1).coerceIn(jilid.indices)].let { it[(n - 1).coerceIn(it.indices)] }

    /** Halaman sesudahnya; setelah tamat Jilid 6, anak mengulang surat-surat pendek. */
    fun sesudah(h: Halaman): Halaman = when {
        h.nomor < jilid[h.jilid - 1].size -> halaman(h.jilid, h.nomor + 1)
        h.jilid < jilid.size -> halaman(h.jilid + 1, 1)
        else -> jilid.last().first { it.judul.startsWith("Surat") }
    }
}
