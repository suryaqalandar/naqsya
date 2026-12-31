package com.suryaqalandar.naqsya

import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.math.roundToInt

const val MENIT = 60_000L

enum class Bacaan { BELUM, DISETUJUI }

/** Catatan pemakaian satu hari. Murni hitungan, tanpa Android, supaya mudah diuji. */
data class Hari(
    val tanggal: String,
    val terpakai: Long = 0,
    val tambahan: Long = 0,
    val bacaan: Bacaan = Bacaan.BELUM,
    /** Sudah berapa kali hari ini waktunya diisi lagi sesudah habis. */
    val isiUlang: Int = 0,
) {
    /** Hari baru hanya bila tanggal maju; memundurkan jam tidak memberi waktu baru. */
    fun untuk(hariIni: String) = if (hariIni > tanggal) Hari(hariIni) else this

    fun sisa(batas: Long) = (batas + tambahan - terpakai).coerceAtLeast(0)

    fun pakai(lama: Long) = copy(terpakai = terpakai + lama.coerceIn(0, 5 * MENIT))

    /** Mengaji lagi setelah waktu habis menambah waktu, tetapi makin lama makin sedikit. */
    fun setujui(batas: Long) = (if (sisa(batas) <= 0) tambah(jatah(batas, isiUlang + 1), batas).copy(isiUlang = isiUlang + 1) else this).copy(bacaan = Bacaan.DISETUJUI)

    /** Tambahan dihitung dari sekarang, juga bila batas sudah terlewat. */
    fun tambah(lama: Long, batas: Long): Hari {
        val lewat = (terpakai - batas - tambahan).coerceAtLeast(0)
        return copy(tambahan = tambahan + lewat + lama)
    }
}

/** Jatah ke-0 hari ini penuh, tambahan pertama separuhnya, dan seterusnya seperempatnya; dibulatkan ke 5 menit, paling sedikit 5 menit. 1 jam, 30 menit, 15 menit, 15 menit. */
fun jatahMenit(batas: Int, ke: Int): Int = if (ke <= 0) batas else ((batas / (if (ke == 1) 2.0 else 4.0) / 5).roundToInt() * 5).coerceIn(5, batas.coerceAtLeast(5))
fun jatah(batas: Long, ke: Int): Long = jatahMenit((batas / MENIT).toInt(), ke) * MENIT

/** Pilihan jatah bermain: tiap 5 menit sampai 1 jam, lalu tiap 15 menit sampai 4 jam. */
val PILIHAN_WAKTU: List<Int> = (5..60 step 5) + (75..240 step 15)
fun waktuSebelum(menit: Int) = PILIHAN_WAKTU.lastOrNull { it < menit } ?: PILIHAN_WAKTU.first()
fun waktuSesudah(menit: Int) = PILIHAN_WAKTU.firstOrNull { it > menit } ?: PILIHAN_WAKTU.last()

/** Peringatan yang baru saja terlewati, dalam menit, atau null. */
fun peringatan(sebelum: Long, sesudah: Long): Int? =
    listOf(1, 5, 10).firstOrNull { sebelum > it * MENIT && sesudah <= it * MENIT && sesudah > 0 }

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
    in izin -> !bolehMain
    else -> true
}

/** Aplikasi yang isinya tidak bisa disaring Naqsya, beserta alasan dan pengganti yang lebih aman untuk orang tua. */
enum class Bahaya(val alasan: String, val saran: String, val singkat: String = "Isinya tidak bisa disaring") {
    VIDEO("Videonya terus berganti dan bisa diunggah siapa saja. Ucapan, tulisan, komentar, dan iklan di dalamnya tidak bisa disaring Naqsya.",
        "YouTube Kids dengan setelan Hanya konten yang disetujui, atau video yang sudah Anda unduh sendiri."),
    MEDSOS("Orang yang tidak dikenal bisa mengirim pesan dan komentar. Kata-kata, gambar, dan iklan di dalamnya tidak bisa disaring Naqsya.",
        "Tidak perlu diizinkan. Kalau ada yang ingin dilihat, buka bersama di HP Anda."),
    BROWSER("Dari aplikasi ini, anak bisa membuka hampir semua situs. Penyaring hanya menolak sebagian situs dewasa dan iklan.",
        "Tidak perlu diizinkan. Buka bersama anak saat memang diperlukan."),
    BELANJA("Anak bisa memesan atau membayar tanpa sengaja. Iklan di dalam permainan juga bisa langsung membukanya.",
        "Tidak perlu diizinkan. Buka sendiri saat HP sedang Anda pegang.", "Anak bisa memesan atau membayar"),
}

private val VIDEO = setOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go", "com.tiktok.lite.go", "com.google.android.youtube", "com.kwai.bulldog", "com.kwai.video")
private val MEDSOS = setOf("com.instagram.android", "com.instagram.lite", "com.instagram.barcelona", "com.facebook.katana", "com.facebook.lite", "com.twitter.android", "com.twitter.android.lite", "com.snapchat.android")

private val BELANJA = setOf(
    "com.shopee.id", "com.tokopedia.tkpd", "com.lazada.android", "com.bukalapak.android", "blibli.mobile.commerce", "com.alibaba.aliexpresshd", "com.einnovation.temu", "com.zzkko",
    "com.gojek.app", "com.grabtaxi.passenger", "ovo.id", "id.dana",
)

/** Aplikasi pencari yang bisa membuka situs dan umpan berita, tetapi tidak mengaku sebagai browser. */
private val PENCARI = setOf("com.google.android.googlequicksearchbox", "com.google.android.apps.searchlite")

/** [browser]: aplikasi yang mengaku bisa membuka situs mana pun. */
fun bahaya(paket: String, browser: Set<String>): Bahaya? = when (paket) { in VIDEO -> Bahaya.VIDEO; in MEDSOS -> Bahaya.MEDSOS; in BELANJA -> Bahaya.BELANJA; in browser, in PENCARI -> Bahaya.BROWSER; else -> null }

/** Ukuran unduhan untuk dibaca orang tua: 2,5 MB, tetapi 20 MB tanpa koma. */
fun ukuranTeks(bita: Long): String {
    val p = (bita + 50_000) / 100_000
    return (if (p >= 100) "${(p + 5) / 10}" else if (p % 10 == 0L) "${p / 10}" else "${p / 10},${p % 10}") + " MB"
}
