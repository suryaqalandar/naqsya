package com.suryaqalandar.naqsya

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Halaman(
    val jilid: Int, val nomor: Int, val judul: String, val baru: List<Pair<String, String>>, val latihan: List<String>, val kolom: Int, val petunjuk: String,
)

/** Satu ayat, satu potong doa, atau satu nama. [label] berisi nomor rukun atau keterangan kapan dibaca. */
data class Baris(val arab: String, val latin: String, val arti: String, val label: String)
data class Butir(val judul: String, val sub: String, val isi: String, val sumber: String, val baris: List<Baris>)
data class Ulama(val arab: String, val arti: String, val sumber: String)
/** Pelajaran di menu belajar. Jilid 1-6 punya layar sendiri, jadi [isi]-nya kosong. */
data class Pelajaran(val id: String, val judul: String, val ket: String, val ulama: Ulama, val isi: List<Butir>)

/** Bahan belajar bawaan: assets/jilid.json dan assets/pelajaran.json, disusun oleh skrip di folder alat. */
object Materi {
    const val JILID = "jilid"
    var jilid: List<List<Halaman>> = emptyList(); private set
    var pelajaran: List<Pelajaran> = emptyList(); private set

    fun muat(c: Context) {
        fun baca(nama: String) = JSONArray(c.assets.open(nama).bufferedReader().use { it.readText() })
        fun <T> JSONArray.tiap(f: (JSONObject) -> T) = (0 until length()).map { f(getJSONObject(it)) }
        val j = baca("jilid.json")
        jilid = (0 until j.length()).map { a ->
            j.getJSONArray(a).tiap { it }.mapIndexed { b, h ->
                val baru = h.getJSONArray("baru"); val lat = h.getJSONArray("latihan")
                Halaman(a + 1, b + 1, h.getString("judul"),
                    (0 until baru.length()).map { baru.getJSONArray(it).let { x -> x.getString(0) to x.getString(1) } },
                    (0 until lat.length()).map { lat.getString(it) }, h.getInt("kolom"), h.getString("petunjuk"))
            }
        }
        pelajaran = baca("pelajaran.json").tiap { p ->
            val u = p.getJSONObject("ulama")
            Pelajaran(p.getString("id"), p.getString("judul"), p.getString("ket"), Ulama(u.getString("arab"), u.getString("arti"), u.getString("sumber")),
                p.getJSONArray("isi").tiap { x ->
                    Butir(x.getString("judul"), x.getString("sub"), x.getString("isi"), x.getString("sumber"), x.getJSONArray("baris").tiap { b ->
                        Baris(b.getString("arab"), b.getString("latin"), b.getString("arti"), b.getString("label"))
                    })
                })
        }
    }

    /** Halaman yang diminta, atau yang terdekat. */
    fun halaman(j: Int, n: Int) = jilid[(j - 1).coerceIn(jilid.indices)].let { it[(n - 1).coerceIn(it.indices)] }

    /** Halaman sesudahnya. Setelah tamat, mengulang surat pendek di akhir Jilid 6. */
    fun sesudah(h: Halaman): Halaman = when {
        h.nomor < jilid[h.jilid - 1].size -> halaman(h.jilid, h.nomor + 1)
        h.jilid < jilid.size -> halaman(h.jilid + 1, 1)
        else -> jilid.last().first { it.judul.startsWith("Surat") }
    }
}
