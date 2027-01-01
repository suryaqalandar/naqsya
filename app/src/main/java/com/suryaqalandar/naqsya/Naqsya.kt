package com.suryaqalandar.naqsya

import android.app.Application
import android.content.Context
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
    val tolakIklan: Boolean = true,
    val suara: Boolean = true,
)

val UKURAN = listOf(1f, 1.25f, 1.55f, 1.9f, 2.3f, 2.8f, 3.4f)
const val UKURAN_AWAL = 1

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
    /** Nomor butir yang terakhir dibuka di tiap pelajaran; -1 bila belum pernah. */
    var terakhir by mutableStateOf(emptyMap<String, Int>()); private set
    /** Pelajaran yang terakhir dibuka, untuk kartu Lanjutkan. */
    var pelajaranAkhir by mutableStateOf<String?>(null); private set
    /** Tanggal-tanggal anak mengaji dan disetujui, untuk bintang sepekan. */
    var hariNgaji by mutableStateOf(emptySet<String>()); private set
    val bacaan get() = Materi.halaman(jilid, halaman)
    /** Tingkat ukuran tulisan Arab, 0 sampai [UKURAN].lastIndex; tiap pelajaran punya ukurannya sendiri. */
    private var ukuranTiap by mutableStateOf(emptyMap<String, Int>())
    fun ukuran(id: String) = ukuranTiap[id] ?: UKURAN_AWAL

    /** Benar sejak anak membuka aplikasi lain sampai kembali ke Naqsya. */
    @Volatile var sedangMain = false
    /** Benar selama layar Naqsya sendiri yang tampil. */
    @Volatile var diDepan = false
    /** Salah bila di depan Naqsya ada layar lain, misalnya daftar aplikasi terakhir yang sedang diusap. */
    @Volatile var terfokus = true
    /** Sampai kapan (elapsedRealtime) penjaga berhenti mencegat, saat orang tua membuka setelan dari Naqsya. */
    @Volatile var jedaSampai = 0L

    val batas get() = atur.batasMenit * MENIT
    val sisa get() = hari.sisa(batas)
    /** Jatah yang sedang dipakai, dan yang akan didapat bila mengaji lagi. */
    val jatahKini get() = jatah(batas, hari.isiUlang)
    val jatahBerikut get() = jatahMenit(atur.batasMenit, hari.isiUlang + 1)
    val bolehMain get() = modeAnak && sisa > 0 && (!atur.wajibMengaji || hari.bacaan == Bacaan.DISETUJUI)

    /** Benar bila belajar kali ini membuka waktu bermain: yang pertama hari ini, atau setelah waktunya habis. */
    val perluDisetujui get() = sisa <= 0 || (atur.wajibMengaji && hari.bacaan != Bacaan.DISETUJUI)

    fun muat(c: Context) {
        app = c.applicationContext
        siap = p.getBoolean("siap", false)
        modeAnak = p.getBoolean("modeAnak", false)
        Materi.muat(app)
        java.io.File(app.filesDir, "buku").deleteRecursively()  // sisa fitur buku versi 0.4-0.5
        Materi.halaman(p.getInt("jilidBawaan", p.getInt("jilid", 1)), p.getInt("halamanBawaan", p.getInt("halaman", 1))).let { jilid = it.jilid; halaman = it.nomor }
        // Sebelum 1.4 ukurannya satu untuk semua; yang sudah dipilih diteruskan ke jilid.
        ukuranTiap = Materi.pelajaran.associate { it.id to p.getInt("ukuran-${it.id}", if (it.id == Materi.JILID) p.getInt("ukuran", UKURAN_AWAL) else UKURAN_AWAL).coerceIn(UKURAN.indices) }
        terakhir = Materi.pelajaran.associate { it.id to p.getInt("terakhir-${it.id}", -1) }
        atur = Pengaturan(
            p.getInt("batas", 60), p.getBoolean("wajib", true), p.getBoolean("ingat", true),
            p.getStringSet("izin", emptySet())!!.toSet(), p.getBoolean("tolakIklan", true), p.getBoolean("suara", true),
        )
        hari = Hari(
            p.getString("tanggal", "")!!, p.getLong("terpakai", 0), p.getLong("tambahan", 0),
            if (p.getString("bacaan", "") == Bacaan.DISETUJUI.name) Bacaan.DISETUJUI else Bacaan.BELUM,
            p.getInt("isiUlang", if (p.getLong("tambahan", 0) > 0) 1 else 0),
        )
        // Sebelum 0.17 pelajaran terakhir belum dicatat; yang sudah maju di jilid ditawari melanjutkan jilid.
        pelajaranAkhir = p.getString("pelajaranAkhir", null) ?: Materi.JILID.takeIf { jilid to halaman != 1 to 1 }
        hariNgaji = p.getStringSet("hariNgaji", emptySet())!!.toSet()
        segarkanHari()
        if (hari.bacaan == Bacaan.DISETUJUI) catatNgaji()
    }

    fun segarkanHari() { val b = hari.untuk(LocalDate.now().toString()); if (b != hari) simpanHari(b) }

    fun simpanHari(h: Hari) {
        hari = h
        p.edit().putString("tanggal", h.tanggal).putLong("terpakai", h.terpakai)
            .putLong("tambahan", h.tambahan).putString("bacaan", h.bacaan.name).putInt("isiUlang", h.isiUlang).apply()
    }

    fun simpanAtur(a: Pengaturan) {
        atur = a
        p.edit().putInt("batas", a.batasMenit).putBoolean("wajib", a.wajibMengaji).putBoolean("ingat", a.ingatkan)
            .putStringSet("izin", a.izin)
            .putBoolean("tolakIklan", a.tolakIklan).putBoolean("suara", a.suara)
            .remove("internet").remove("tanda").remove("ulang").remove("matikanLayar").apply()
    }

    fun ubahModeAnak(aktif: Boolean) { modeAnak = aktif; p.edit().putBoolean("modeAnak", aktif).apply() }
    /** Langkah pemasangan yang dilewati orang tua: tidak ditanyakan lagi setiap kali mengunci, tetapi tetap bisa dinyalakan di Pengaturan. */
    var dilewati: Set<String>
        get() = p.getStringSet("dilewati", null)?.toSet() ?: buildSet {  // versi lama mencatatnya sebagai "sudah pernah ditanya"
            if (p.getBoolean("izinDitanya", false)) addAll(listOf("BATERAI", "MULAI", "MUNCUL")); if (p.getBoolean("adminDitanya", false)) add("COPOT")
        }
        set(v) { p.edit().putStringSet("dilewati", v).apply() }
    /** Penjaga pernah gagal memunculkan Naqsya: HP ini menahannya, dan orang tua perlu diberi tahu saat mengunci lagi. */
    var tertahan get() = p.getBoolean("tertahan", false); set(v) { if (v != tertahan) p.edit().putBoolean("tertahan", v).apply() }
    fun selesaiSiap() { siap = true; p.edit().putBoolean("siap", true).apply() }

    /** Orang tua mendampingi lalu menyetujui. Halaman jilid hanya maju bila tadi memang membaca jilid. */
    fun setujuiBacaan(dariJilid: Boolean = true) {
        if (dariJilid) Materi.sesudah(bacaan).let { pindahBacaan(it.jilid, it.nomor) }
        simpanHari(hari.setujui(batas)); catatNgaji()
    }

    /** Cukup dua bulan terakhir yang disimpan. */
    private fun catatNgaji() {
        hariNgaji = (hariNgaji + hari.tanggal).sorted().takeLast(60).toSet()
        p.edit().putStringSet("hariNgaji", hariNgaji).apply()
    }

    fun ubahUkuran(id: String, n: Int) { ukuranTiap = ukuranTiap + (id to n.coerceIn(UKURAN.indices)); p.edit().putInt("ukuran-$id", ukuran(id)).apply() }

    fun ingatPelajaran(id: String) { pelajaranAkhir = id; p.edit().putString("pelajaranAkhir", id).apply() }

    fun pindahBacaan(j: Int, n: Int) {
        Materi.halaman(j, n).let { jilid = it.jilid; halaman = it.nomor }
        p.edit().putInt("jilidBawaan", jilid).putInt("halamanBawaan", halaman).apply()
        ingatPelajaran(Materi.JILID)
    }

    fun ingatButir(id: String, n: Int) { terakhir = terakhir + (id to n); p.edit().putInt("terakhir-$id", n).apply(); ingatPelajaran(id) }

    // PIN
    fun simpanPin(pin: String) {
        val g = Sandi.garam()
        p.edit().putString("garam", g).putString("pin", Sandi.acak(pin, g)).commit()
    }

    val adaPemulihan get() = p.contains("pulih")

    fun buatPemulihan(): String {
        val kode = Sandi.kodePemulihan(); val g = Sandi.garam()
        p.edit().putString("garamPulih", g).putString("pulih", Sandi.acak(kode, g)).commit()
        return kode
    }

    fun periksaPin(pin: String) = periksa(pin, "garam", "pin")
    fun periksaPemulihan(kode: String) = periksa(kode, "garamPulih", "pulih")

    /** Salah berapa kali pun tidak mengunci apa pun: anak sering menebak, dan orang tua harus tetap bisa masuk saat itu juga. */
    private fun periksa(isi: String, kunciGaram: String, kunciSandi: String) =
        Sandi.cocok(isi, p.getString(kunciGaram, "")!!.ifEmpty { "-" }, p.getString(kunciSandi, "")!!)
}
