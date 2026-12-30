package com.suryaqalandar.naqsya

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.random.Random

const val MENIT = 60_000L

enum class Bacaan { BELUM, MENUNGGU, DISETUJUI }

/** Catatan pemakaian satu hari. Murni hitungan, tanpa Android, supaya mudah diuji. */
data class Hari(
    val tanggal: String,
    val terpakai: Long = 0,
    val tambahan: Long = 0,
    val bacaan: Bacaan = Bacaan.BELUM,
) {
    /** Hari baru hanya bila tanggal maju; memundurkan jam tidak memberi waktu baru. */
    fun untuk(hariIni: String) = if (hariIni > tanggal) Hari(hariIni) else this

    fun sisa(batas: Long) = (batas + tambahan - terpakai).coerceAtLeast(0)

    fun pakai(lama: Long) = copy(terpakai = terpakai + lama.coerceIn(0, 5 * MENIT))

    /** Tambahan dihitung dari sekarang, juga bila batas sudah terlewat. */
    fun tambah(lama: Long, batas: Long): Hari {
        val lewat = (terpakai - batas - tambahan).coerceAtLeast(0)
        return copy(tambahan = tambahan + lewat + lama)
    }
}

/** Peringatan yang baru saja terlewati, dalam menit, atau null. */
fun peringatan(sebelum: Long, sesudah: Long): Int? =
    listOf(5, 10).firstOrNull { sebelum > it * MENIT && sesudah <= it * MENIT && sesudah > 0 }

object Sandi {
    fun garam(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.hex()

    fun acak(pin: String, garam: String): String =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), garam.toByteArray(), 60_000, 256)).encoded.hex()

    fun cocok(pin: String, garam: String, simpanan: String) =
        simpanan.isNotEmpty() && MessageDigest.isEqual(acak(pin, garam).toByteArray(), simpanan.toByteArray())

    fun kodePemulihan(): String = SecureRandom().let { r -> (1..8).joinToString("") { r.nextInt(10).toString() } }

    /** Lama tunggu setelah salah berkali-kali: 5 salah 1 menit, lalu berlipat, paling lama 1 jam. */
    fun tunggu(salah: Int): Long = if (salah < 5) 0 else (MENIT shl (salah - 5).coerceAtMost(6)).coerceAtMost(60 * MENIT)

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}

data class Huruf(val teks: String, val nama: String)
data class Halaman(val nomor: Int, val baru: List<Huruf>, val latihan: List<String>)

/**
 * Jilid 1: huruf berharakat fathah, dua huruf baru tiap halaman, lalu halaman ulangan.
 * Susunan ini buatan sendiri, bukan salinan buku Iqro'. Perlu diperiksa pengajar sebelum dipakai.
 */
object Jilid1 {
    private val huruf = listOf(
        "ا" to "a", "ب" to "ba", "ت" to "ta", "ث" to "tsa", "ج" to "ja", "ح" to "ḥa", "خ" to "kha",
        "د" to "da", "ذ" to "dza", "ر" to "ra", "ز" to "za", "س" to "sa", "ش" to "sya", "ص" to "ṣa",
        "ض" to "ḍa", "ط" to "ṭa", "ظ" to "ẓa", "ع" to "'a", "غ" to "gha", "ف" to "fa", "ق" to "qa",
        "ك" to "ka", "ل" to "la", "م" to "ma", "ن" to "na", "و" to "wa", "ه" to "ha", "ي" to "ya",
    ).map { Huruf(it.first + "\u064E", it.second) }

    val halaman: List<Halaman> = buildList {
        huruf.chunked(2).forEachIndexed { i, baru ->
            val dikenal = huruf.take((i + 1) * 2)
            val dekat = dikenal.takeLast(6)
            add(Halaman(size + 1, baru, susun(size + 1, baru + dekat)))
            if ((i + 1) % 4 == 0 || i == 13) add(Halaman(size + 1, emptyList(), susun(size + 1, dikenal)))
        }
    }

    private fun susun(benih: Int, kumpulan: List<Huruf>): List<String> {
        val r = Random(benih * 7919)
        val hasil = mutableListOf<String>()
        while (hasil.size < 12) {
            val calon = kumpulan[r.nextInt(kumpulan.size)].teks
            if (hasil.lastOrNull() == calon || (hasil.size >= 3 && hasil[hasil.size - 3] == calon && kumpulan.distinct().size > 2)) continue
            hasil += calon
        }
        return hasil
    }
}
