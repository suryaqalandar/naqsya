package com.suryaqalandar.naqsya

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate

class NaqsyaApp : Application() {
    override fun onCreate() { super.onCreate(); Naqsya.muat(this) }
}

data class Pengaturan(
    val batasMenit: Int = 60,
    val wajibMengaji: Boolean = true,
    val ingatkan: Boolean = true,
    val izin: Set<String> = emptySet(),
    val telponAyah: String = "",
    val telponIbu: String = "",
)

/** Satu-satunya tempat keadaan aplikasi. Semua layar membaca dari sini. */
object Naqsya {
    private lateinit var app: Context
    private val p get() = app.getSharedPreferences("naqsya", Context.MODE_PRIVATE)

    var siap by mutableStateOf(false); private set
    var modeAnak by mutableStateOf(false); private set
    var atur by mutableStateOf(Pengaturan()); private set
    var hari by mutableStateOf(Hari("")); private set
    var jilid by mutableStateOf(1); private set
    var halaman by mutableStateOf(1); private set
    val bacaan get() = Materi.halaman(jilid, halaman)

    /** Benar sejak anak membuka aplikasi lain sampai kembali ke Naqsya. */
    @Volatile var sedangMain = false
    /** Benar selama layar Naqsya sendiri yang tampil. */
    @Volatile var diDepan = false
    /** Sampai kapan (elapsedRealtime) penjaga berhenti mencegat, saat orang tua membuka setelan dari Naqsya. */
    @Volatile var jedaSampai = 0L
    /** Sampai kapan layar telepon boleh tampil setelah tombol telepon ditekan. */
    @Volatile var teleponSampai = 0L

    val batas get() = atur.batasMenit * MENIT
    val sisa get() = hari.sisa(batas)
    val bolehMain get() = modeAnak && sisa > 0 && (!atur.wajibMengaji || hari.bacaan == Bacaan.DISETUJUI)

    fun muat(c: Context) {
        app = c.applicationContext
        siap = p.getBoolean("siap", false)
        modeAnak = p.getBoolean("modeAnak", false)
        Materi.muat(app)
        Materi.halaman(p.getInt("jilid", 1), p.getInt("halaman", 1)).let { jilid = it.jilid; halaman = it.nomor }
        atur = Pengaturan(
            p.getInt("batas", 60), p.getBoolean("wajib", true), p.getBoolean("ingat", true),
            p.getStringSet("izin", emptySet())!!.toSet(), p.getString("ayah", "")!!, p.getString("ibu", "")!!,
        )
        hari = Hari(
            p.getString("tanggal", "")!!, p.getLong("terpakai", 0), p.getLong("tambahan", 0),
            Bacaan.valueOf(p.getString("bacaan", Bacaan.BELUM.name)!!),
        )
        segarkanHari()
    }

    fun segarkanHari() { val b = hari.untuk(LocalDate.now().toString()); if (b != hari) simpanHari(b) }

    fun simpanHari(h: Hari) {
        hari = h
        p.edit().putString("tanggal", h.tanggal).putLong("terpakai", h.terpakai)
            .putLong("tambahan", h.tambahan).putString("bacaan", h.bacaan.name).apply()
    }

    fun simpanAtur(a: Pengaturan) {
        atur = a
        p.edit().putInt("batas", a.batasMenit).putBoolean("wajib", a.wajibMengaji).putBoolean("ingat", a.ingatkan)
            .putStringSet("izin", a.izin).putString("ayah", a.telponAyah).putString("ibu", a.telponIbu).apply()
    }

    fun ubahModeAnak(aktif: Boolean) { modeAnak = aktif; p.edit().putBoolean("modeAnak", aktif).apply() }
    fun selesaiSiap() { siap = true; p.edit().putBoolean("siap", true).apply() }

    fun setujuiBacaan() {
        Materi.sesudah(bacaan).let { pindahBacaan(it.jilid, it.nomor) }
        simpanHari(hari.copy(bacaan = Bacaan.DISETUJUI))
    }

    fun pindahBacaan(j: Int, n: Int) {
        Materi.halaman(j, n).let { jilid = it.jilid; halaman = it.nomor }
        p.edit().putInt("jilid", jilid).putInt("halaman", halaman).apply()
    }

    fun ulangBacaan() = simpanHari(hari.copy(bacaan = Bacaan.BELUM))
    fun kirimBacaan() = simpanHari(hari.copy(bacaan = Bacaan.MENUNGGU))
    fun tambahWaktu(menit: Int) = simpanHari(hari.tambah(menit * MENIT, batas))

    // PIN
    fun simpanPin(pin: String) {
        val g = Sandi.garam()
        p.edit().putString("garam", g).putString("pin", Sandi.acak(pin, g)).putInt("salah", 0).commit()
    }

    fun buatPemulihan(): String {
        val kode = Sandi.kodePemulihan(); val g = Sandi.garam()
        p.edit().putString("garamPulih", g).putString("pulih", Sandi.acak(kode, g)).commit()
        return kode
    }

    /** Sisa waktu tunggu akibat salah PIN, dalam milidetik. */
    fun tungguPin(): Long {
        val sejak = p.getLong("salahPada", 0); val jeda = Sandi.tunggu(p.getInt("salah", 0))
        val kini = SystemClock.elapsedRealtime()
        // Setelah HP dinyalakan ulang jam ini mulai dari nol; anggap tunggu penuh sejak menyala.
        return if (jeda == 0L) 0 else if (kini < sejak) (jeda - kini).coerceAtLeast(0) else (sejak + jeda - kini).coerceAtLeast(0)
    }

    fun periksaPin(pin: String) = periksa(pin, "garam", "pin")
    fun periksaPemulihan(kode: String) = periksa(kode, "garamPulih", "pulih")

    private fun periksa(isi: String, kunciGaram: String, kunciSandi: String): Boolean {
        if (tungguPin() > 0) return false
        val benar = Sandi.cocok(isi, p.getString(kunciGaram, "")!!.ifEmpty { "-" }, p.getString(kunciSandi, "")!!)
        val e = p.edit()
        if (benar) e.putInt("salah", 0)
        else e.putInt("salah", p.getInt("salah", 0) + 1).putLong("salahPada", SystemClock.elapsedRealtime())
        e.commit()
        return benar
    }
}
