package com.suryaqalandar.naqsya

import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

const val MENIT = 60_000L

enum class Bacaan { BELUM, DISETUJUI }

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

    /** Mengembalikan tambahan, atau memendekkan waktu hari ini. Sisa waktu tidak pernah kurang dari nol. */
    fun kurangi(lama: Long, batas: Long) = copy(tambahan = tambahan - lama.coerceAtMost(sisa(batas)))

    /** Mengaji lagi setelah waktu habis memberi satu jatah penuh lagi, sehari boleh berkali-kali. */
    fun setujui(batas: Long) = (if (sisa(batas) <= 0) tambah(batas, batas) else this).copy(bacaan = Bacaan.DISETUJUI)

    /** Tambahan dihitung dari sekarang, juga bila batas sudah terlewat. */
    fun tambah(lama: Long, batas: Long): Hari {
        val lewat = (terpakai - batas - tambahan).coerceAtLeast(0)
        return copy(tambahan = tambahan + lewat + lama)
    }
}

/** Peringatan yang baru saja terlewati, dalam menit, atau null. */
fun peringatan(sebelum: Long, sesudah: Long): Int? =
    listOf(5, 10).firstOrNull { sebelum > it * MENIT && sesudah <= it * MENIT && sesudah > 0 }

/** Satu hari dalam pekan ini, dari Senin sampai Ahad. */
data class HariPekan(val nama: String, val mengaji: Boolean, val hariIni: Boolean)

fun pekan(hariIni: LocalDate, ngaji: Set<String>): List<HariPekan> {
    val senin = hariIni.minusDays(hariIni.dayOfWeek.value - 1L)
    return listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Ahd").mapIndexed { i, n ->
        senin.plusDays(i.toLong()).let { HariPekan(n, it.toString() in ngaji, it == hariIni) }
    }
}

object Sandi {
    fun garam(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.hex()

    fun acak(pin: String, garam: String): String =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), garam.toByteArray(), 60_000, 256)).encoded.hex()

    fun cocok(pin: String, garam: String, simpanan: String) =
        simpanan.isNotEmpty() && MessageDigest.isEqual(acak(pin, garam).toByteArray(), simpanan.toByteArray())

    fun kodePemulihan(): String = SecureRandom().let { r -> (1..8).joinToString("") { r.nextInt(10).toString() } }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}

/** Benar bila [paket] yang sedang tampil harus ditutup dan anak dikembalikan ke Naqsya. */
fun harusDicegat(paket: String?, kita: String, izin: Set<String>, bolehMain: Boolean, telepon: Set<String>): Boolean = when (paket) {
    null, kita, "android" -> false
    in telepon -> false
    Kunci.PLAY -> true
    in izin -> !bolehMain
    else -> true
}
