package com.suryaqalandar.naqsya

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Layar tambahan di atas layar anak. DASAR berarti layar ditentukan oleh keadaan. */
enum class Tujuan { DASAR, PIN, PULIH, SETUJU, ATUR, PIN_BARU, KODE, IZIN, MENGAJI, BUKA_NGAJI, IZIN_XIAOMI, PINTU, COPOT, KELUAR }

class MainActivity : ComponentActivity() {
    private val kunci by lazy { Kunci(this) }
    /** Layar pembuka, hanya saat Naqsya baru dibuka; tidak tampil bila anak dikembalikan dari Play Store. */
    private var pembuka by mutableStateOf(false)
    private var tujuan by mutableStateOf(Tujuan.DASAR)
    private var semua by mutableStateOf<List<Mainan>>(emptyList())
    private var lihat by mutableStateOf(false)
    private var layar by mutableStateOf(false)
    private var syarat by mutableStateOf<List<Syarat>>(emptyList())
    /** Android sudah mengizinkan Naqsya memasang penolak iklan. */
    private var iklan by mutableStateOf(false)
    private var kode by mutableStateOf("")
    private var mainanTerakhir: Mainan? = null
    /** Benar selama orang tua memilih Naqsya di Setelan layar utama. */
    private var menungguRumah = false
    /** Orang tua mengetuk pemberitahuan "Kunci lagi untuk anak". */
    private var kunciNanti = false
    /** Menunggu orang tua menyalakan izin di Setelan; berhenti begitu Naqsya tampil lagi. */
    private var tungguIzin: Job? = null
    /** Pelajaran yang sedang dibuka, tetap diingat saat orang tua memasukkan PIN. */
    private var tempat by mutableStateOf(Tempat())

    private val izin = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val kunciHp = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        Naqsya.jedaSampai = 0
        if (it.resultCode == RESULT_OK) tujuan = Tujuan.PIN_BARU
    }
    /** Orang tua sudah pernah membuka setelan izin tetapi belum menyala: baru tampilkan bantuannya. */
    private var dicoba by mutableStateOf(false)
    private val izinAdmin = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        layar = kunci.matikanLayarBoleh
        if (!layar) kabar("Naqsya masih bisa dicopot tanpa PIN. Bisa diubah di Pengaturan.")
        kunciUntukAnak()
    }
    private var kunciSesudahIklan = false
    private val izinIklan = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        Naqsya.jedaSampai = 0
        iklan = SaringIklan.siap(this)
        Naqsya.simpanAtur(Naqsya.atur.copy(tolakIklan = iklan))
        if (!iklan) kabar("Iklan belum ditolak. Bisa dinyalakan lagi di Pengaturan.")
        if (kunciSesudahIklan) { kunciSesudahIklan = false; jadikanRumah() }
    }
    private val jadiRumah = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (kunci.layarUtama) mulaiKunci() else bukaSetelanRumah()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge()
        if (b == null) {
            bacaNiat(intent)
            pembuka = Naqsya.siap && tujuan == Tujuan.DASAR && !kunciNanti && !intent.hasExtra(PINTU)
            if (pembuka) lifecycleScope.launch { delay(2800); pembuka = false }
        }
        setContent {
            BackHandler { if (pembuka) pembuka = false else mundur() }
            if (pembuka) LayarPembuka { pembuka = false } else Isi()
        }
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); bacaNiat(i) }

    private fun bacaNiat(i: Intent) {
        val t = when { !Naqsya.modeAnak -> null; i.getBooleanExtra(KELUAR, false) -> Tujuan.KELUAR; i.getBooleanExtra(PINTU, false) -> Tujuan.PINTU; else -> null }
        // onResume berjalan sesudah ini; jeda yang sudah lewat tidak boleh menimpa tujuan yang baru diminta.
        if (t != null) { tujuan = t; pembuka = false; Naqsya.jedaSampai = 0 }
        if (i.getBooleanExtra(KUNCI, false) && Naqsya.siap && !Naqsya.modeAnak) kunciNanti = true
    }

    /** Dipanggil Android saat Home ditekan dari Naqsya, tidak saat layar mati. Membuka permainan atau setelan bukan meninggalkan. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Naqsya.modeAnak && !Naqsya.sedangMain && Naqsya.jedaSampai == 0L) PenjagaWaktu.hidup?.ditinggal()
    }

    override fun onPause() { super.onPause(); Naqsya.diDepan = false }

    override fun onResume() {
        super.onResume()
        if (Naqsya.siap && Naqsya.jedaSampai in 1 until SystemClock.elapsedRealtime() && tujuan != Tujuan.IZIN_XIAOMI) tujuan = Tujuan.DASAR
        Naqsya.sedangMain = false; Naqsya.diDepan = true; Naqsya.jedaSampai = 0
        PenjagaWaktu.hidup?.tirai?.buka(150)
        if (!kunci.pakaiRumah) { kunci.tawarkanRumah(false); syarat = syaratXiaomi() }
        lihat = kunci.lihatAplikasi; layar = kunci.matikanLayarBoleh; iklan = SaringIklan.siap(this)
        tungguIzin?.cancel(); tungguIzin = null
        if (tujuan == Tujuan.IZIN && lihat) tujuan = Tujuan.ATUR
        Naqsya.segarkanHari()
        muatAplikasi()
        getSystemService(NotificationManager::class.java).cancel(PenjagaWaktu.HABIS)
        if (menungguRumah) {
            menungguRumah = false
            if (kunci.layarUtama) { mulaiKunci(); return }
            kunci.tawarkanRumah(false); kabar("Belum terkunci. Pilih Naqsya sebagai layar utama.")
        }
        if (Naqsya.modeAnak) {
            // Layar utama atau izinnya diubah dari luar: tampilkan apa adanya bahwa HP belum terkunci.
            if (kunci.terkunci) { PenjagaWaktu.jalankan(this); if (!kunci.pakaiRumah) kunci.sembunyiDariTerakhir(true) } else Naqsya.ubahModeAnak(false)
        }
        if (kunciNanti) { kunciNanti = false; kunciUntukAnak() }
    }

    override fun onStop() {
        super.onStop()
        // Pengaturan tidak boleh tertinggal terbuka saat layar mati atau berpindah aplikasi.
        if (Naqsya.siap && Naqsya.jedaSampai == 0L) tujuan = Tujuan.DASAR
    }

    private fun mundur() {
        tujuan = when (tujuan) {
            Tujuan.PULIH -> Tujuan.PIN
            Tujuan.IZIN, Tujuan.COPOT -> Tujuan.ATUR
            Tujuan.KODE -> Tujuan.KODE
            Tujuan.PIN_BARU -> if (Naqsya.siap) Tujuan.ATUR else Tujuan.DASAR
            Tujuan.ATUR -> if (Naqsya.siap) Tujuan.DASAR else Tujuan.ATUR
            Tujuan.SETUJU -> dariSetuju()
            else -> Tujuan.DASAR
        }
    }

    /** Batal memasukkan PIN kembali ke bacaan yang tadi, bukan ke layar istirahat. */
    private fun dariSetuju() = if (Naqsya.sisa <= 0) Tujuan.MENGAJI else Tujuan.DASAR

    private fun muatAplikasi() = lifecycleScope.launch {
        semua = withContext(Dispatchers.IO) {
            val browser = packageManager.queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse("http://contoh.id")).addCategory(Intent.CATEGORY_BROWSABLE), PackageManager.MATCH_ALL).map { it.activityInfo.packageName }.toSet()
            packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .filter { it.activityInfo.packageName !in setOf(packageName, Kunci.PLAY) }
                .distinctBy { it.activityInfo.packageName }
                .map { Mainan(it.activityInfo.packageName, it.loadLabel(packageManager).toString(), it.loadIcon(packageManager).gambar(), bahaya(it.activityInfo.packageName, browser)) }
                .sortedWith(compareBy({ it.paket !in Naqsya.atur.izin }, { it.nama.lowercase() }))
        }
    }

    @Composable
    private fun Isi() {
        val orangTua = { tujuan = Tujuan.PIN }
        val dasar = { tujuan = Tujuan.DASAR }
        val mintaKeluar = { tujuan = Tujuan.KELUAR }
        val mengaji = { tempat = Tempat(); tujuan = Tujuan.MENGAJI }
        val a = Naqsya.atur
        when (tujuan) {
            Tujuan.PIN -> LayarPin("PIN orang tua", lupa = ::lupaPin, batal = ::mundur) {
                if (Naqsya.periksaPin(it)) { PenjagaWaktu.hidup?.tundaMatikan(0); sesudahPin(); null } else "PIN salah"
            }
            Tujuan.KELUAR -> LayarPin("PIN untuk keluar", ket = "Khusus Ayah dan Ibu. HP langsung kembali ke layar biasa.", lupa = ::lupaPin, batal = dasar) {
                if (Naqsya.periksaPin(it)) { keluar(); null } else "PIN salah"
            }
            Tujuan.COPOT -> LayarPin("PIN untuk mencopot", ket = "Naqsya akan dihapus dari HP ini.", batal = ::mundur) {
                if (Naqsya.periksaPin(it)) { copot(); null } else "PIN salah"
            }
            Tujuan.SETUJU -> LayarPin("Persetujuan orang tua", ket = "Ayah atau Ibu mendampingi belajarnya, lalu memasukkan PIN." + if (Naqsya.sisa <= 0) " Waktu bermain terisi lagi ${lamaTeks(a.batasMenit)}." else "", batal = ::mundur) {
                if (Naqsya.periksaPin(it)) { Naqsya.setujuiBacaan(tempat.id == Materi.JILID); tempat = Tempat(); dasar(); null } else "PIN salah"
            }
            Tujuan.BUKA_NGAJI -> LayarPin("PIN untuk mengaji lagi", ket = "Ayah atau Ibu yang membuka, lalu mendampingi belajarnya.", lupa = ::lupaPin, batal = dasar) {
                if (Naqsya.periksaPin(it)) { PenjagaWaktu.hidup?.tundaMatikan(0); mengaji(); null } else "PIN salah"
            }
            Tujuan.PULIH -> LayarPin("Kode pemulihan", 8, "Masukkan 8 angka yang Anda tulis saat memasang Naqsya.", batal = ::mundur) {
                if (Naqsya.periksaPemulihan(it)) { tujuan = Tujuan.PIN_BARU; null } else "Kode salah"
            }
            Tujuan.PIN_BARU -> PinBaru()
            Tujuan.KODE -> LayarKode(kode, ::sesudahPin)
            Tujuan.IZIN -> LayarIzin(
                dicoba, ::mintaLihat,
                { setelan(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) },
            ) { tujuan = Tujuan.ATUR }
            Tujuan.IZIN_XIAOMI -> LayarIzinXiaomi(
                syarat, { setelan(it) }, { setelan(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }, dasar,
            ) { if (kunci.terkunci) mulaiKunci() }
            Tujuan.ATUR -> LayarPengaturan(
                a, semua, Naqsya.modeAnak, lihat, layar,
                { if (it.izin != a.izin) SaringIklan.atur(this, false); Naqsya.simpanAtur(it) },
                iklan, { if (it && !iklan) mintaIklan(false) else { SaringIklan.atur(this, false); Naqsya.simpanAtur(a.copy(tolakIklan = it)) } },
                { tujuan = Tujuan.IZIN }, { tujuan = Tujuan.PIN_BARU }, ::keluar, { tujuan = Tujuan.COPOT },
                { if (it) setelan(kunci.niatMatikanLayar()) else { kunci.lepasMatikanLayar(); layar = false } },
                { KotakPembaruan(remember { Pembaruan.versi(this) }, Pembaruan.status, { lifecycleScope.launch { Pembaruan.cek(this@MainActivity) } }, { r -> lifecycleScope.launch { Pembaruan.unduh(this@MainActivity, r) } }, ::pasangPembaruan) },
            ) { if (Naqsya.modeAnak) dasar() else kunciUntukAnak() }
            Tujuan.MENGAJI -> LayarBelajar(tempat, { tempat = it }, if (Naqsya.perluDisetujui) ({ tujuan = Tujuan.SETUJU }) else null, dasar, orangTua, mintaKeluar, bisaKembali = true)
            Tujuan.PINTU -> LayarPintu(mintaKeluar) { dasar(); if (Naqsya.bolehMain) mainanTerakhir?.let(::main) }
            Tujuan.DASAR -> when {
                !Naqsya.siap -> LayarSambutan { tujuan = Tujuan.PIN_BARU }
                !Naqsya.modeAnak -> LayarTerbuka(::kunciUntukAnak, orangTua)
                a.wajibMengaji && Naqsya.hari.bacaan != Bacaan.DISETUJUI -> LayarBelajar(tempat, { tempat = it }, { tujuan = Tujuan.SETUJU }, dasar, orangTua, mintaKeluar)
                Naqsya.sisa <= 0 -> {
                    // Selama papan PIN terbuka layar tetap menyala semenit; tanpa PIN yang benar, layar tetap mati.
                    fun lewatPin(t: Tujuan) { PenjagaWaktu.hidup?.tundaMatikan(MENIT); tujuan = t }
                    LayarHabis({ lewatPin(Tujuan.BUKA_NGAJI) }, { lewatPin(Tujuan.PIN) }, { lewatPin(Tujuan.KELUAR) })
                }
                else -> LayarBeranda(Naqsya.sisa, Naqsya.batas, semua.filter { it.paket in a.izin }, ::main, mengaji, orangTua, mintaKeluar)
            }
        }
    }

    @Composable
    private fun PinBaru() {
        var pertama by remember { mutableStateOf<String?>(null) }
        var beda by remember { mutableStateOf(false) }
        if (pertama == null) LayarPin("Buat PIN orang tua", ket = if (beda) "PIN tadi tidak sama. Buat lagi dari awal." else "4 angka yang tidak diketahui anak.", batal = ::mundur) { pertama = it; null }
        else LayarPin("Ulangi PIN", batal = { pertama = null }) {
            if (it == pertama) {
                Naqsya.simpanPin(it); sesudahPin()
            } else { beda = true; pertama = null }
            null
        }
    }

    private fun main(m: Mainan) {
        val i = packageManager.getLaunchIntentForPackage(m.paket) ?: return
        mainanTerakhir = m
        lifecycleScope.launch {
            if (Naqsya.atur.tolakIklan && SaringIklan.siap(this@MainActivity)) {
                SaringIklan.atur(this@MainActivity, true)
                repeat(30) { if (!SaringIklan.aktif && !SaringIklan.gagal) delay(50) }  // aplikasi baru dibuka setelah penyaringnya siap
            }
            try { Naqsya.sedangMain = true; startActivity(i) } catch (e: Exception) { Naqsya.sedangMain = false; kabar("${m.nama} tidak bisa dibuka") }
        }
    }

    /** Kode pemulihan hanya perlu bila HP tidak punya kunci layar. Yang lain langsung ke langkah berikutnya. */
    private fun sesudahPin() {
        if (!kunci.hpBerkunci && !Naqsya.adaPemulihan) { kode = Naqsya.buatPemulihan(); tujuan = Tujuan.KODE; return }
        if (!Naqsya.siap && Build.VERSION.SDK_INT >= 33) izin.launch(Manifest.permission.POST_NOTIFICATIONS)
        tujuan = if (Naqsya.siap || kunci.lihatAplikasi) Tujuan.ATUR else Tujuan.IZIN
    }

    private fun lupaPin() {
        val i = if (kunci.hpBerkunci) kunci.niatBukaKunciHp() else null
        if (i == null) { tujuan = Tujuan.PULIH; return }
        Naqsya.jedaSampai = SystemClock.elapsedRealtime() + MENIT
        kunciHp.launch(i)
    }

    /** Membuka langsung sakelar Naqsya bila HP mendukung, lalu kembali sendiri begitu izinnya menyala. */
    private fun mintaLihat() {
        dicoba = true
        Naqsya.jedaSampai = SystemClock.elapsedRealtime() + 2 * MENIT
        val umum = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
        try { startActivity(Intent(umum).setData(Uri.parse("package:$packageName"))) } catch (e: Exception) { setelan(umum) }
        tungguIzin?.cancel()
        tungguIzin = lifecycleScope.launch {
            repeat(240) {
                delay(500)
                if (kunci.lihatAplikasi) {
                    if (!Naqsya.diDepan) startActivity(Intent(this@MainActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
                    return@launch
                }
            }
        }
    }

    /** Android bertanya sekali apakah Naqsya boleh memasang aplikasi, lalu bertanya lagi untuk pembaruannya. */
    private fun pasangPembaruan() {
        if (Pembaruan.masihAda(this)) setelan(if (Pembaruan.bolehMemasang(this)) Pembaruan.niatPasang(this) else Pembaruan.niatIzin(this))
    }

    private fun setelan(i: Intent) {
        Naqsya.jedaSampai = SystemClock.elapsedRealtime() + 2 * MENIT
        // Sebagian HP tidak punya halaman setelan yang diminta; dibuka yang terdekat, terakhir Info aplikasi.
        val pilihan = listOfNotNull(i, Intent(i.action).takeIf { i.action == Settings.ACTION_USAGE_ACCESS_SETTINGS }, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")).takeIf { i.action != Intent.ACTION_VIEW })
        if (pilihan.none { p -> try { startActivity(p); true } catch (e: Exception) { false } }) { Naqsya.jedaSampai = 0; kabar("Setelan ini tidak ada di HP ini") }
    }

    /** Terkunci hanya bila Naqsya menjadi layar utama; tanpa itu tombol Home masih bisa dipakai keluar. */
    private fun kunciUntukAnak() {
        Naqsya.selesaiSiap()
        if (!kunci.matikanLayarBoleh && !Naqsya.adminDitanya) {
            Naqsya.adminDitanya = true
            try { izinAdmin.launch(kunci.niatMatikanLayar()); return } catch (e: Exception) { kabar("HP ini tidak mendukung kunci pencopotan") }
        }
        if (Naqsya.atur.tolakIklan && Naqsya.atur.izin.isNotEmpty() && !SaringIklan.siap(this)) mintaIklan(true) else jadikanRumah()
    }

    /** Pertanyaan resmi Android "Permintaan sambungan"; cukup disetujui sekali. */
    private fun mintaIklan(laluKunci: Boolean) {
        val i = android.net.VpnService.prepare(this)
        kunciSesudahIklan = laluKunci
        Naqsya.jedaSampai = SystemClock.elapsedRealtime() + MENIT
        try { if (i != null) { izinIklan.launch(i); return } } catch (e: Exception) { kabar("HP ini tidak mendukung penolak iklan") }
        Naqsya.jedaSampai = 0; kunciSesudahIklan = false; iklan = i == null
        Naqsya.simpanAtur(Naqsya.atur.copy(tolakIklan = iklan))
        if (laluKunci) jadikanRumah()
    }

    private fun syaratXiaomi() = listOf(
        Syarat("Akses penggunaan", "Supaya Naqsya tahu aplikasi apa yang sedang dibuka.", kunci.lihatAplikasi, true, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:$packageName"))),
        Syarat("Tampil di atas aplikasi lain", "Pilih Naqsya, lalu nyalakan.", kunci.tampilDiAtas, true, Kunci.setelanTampil(packageName)),
        Syarat("Buka jendela baru dari latar belakang", "Cari tulisan ini di daftar izin, lalu pilih Selalu izinkan.", kunci.munculDariBelakang, true, Kunci.setelanMuncul(packageName)),
        Syarat("Mulai otomatis", "Supaya tetap terkunci setelah HP dinyalakan ulang.", kunci.mulaiOtomatis, false, Kunci.setelanOtomatis),
    )

    private fun jadikanRumah() {
        if (!kunci.pakaiRumah) {
            syarat = syaratXiaomi()
            if (kunci.terkunci && Naqsya.xiaomiDitanya) mulaiKunci() else tujuan = Tujuan.IZIN_XIAOMI
            return
        }
        kunci.tawarkanRumah(true)
        val i = kunci.niatJadiRumah()
        if (kunci.layarUtama) mulaiKunci() else if (i != null) jadiRumah.launch(i) else bukaSetelanRumah()
    }

    private fun bukaSetelanRumah() {
        menungguRumah = true
        kabar("Pilih Naqsya sebagai layar utama, lalu tekan kembali")
        try { startActivity(Kunci.setelanRumah) } catch (e: Exception) { menungguRumah = false; kunci.tawarkanRumah(false) }
    }

    private fun mulaiKunci() {
        Naqsya.ubahModeAnak(true); tujuan = Tujuan.DASAR
        getSystemService(NotificationManager::class.java).cancel(PenjagaWaktu.DIBUKA)
        PenjagaWaktu.jalankan(this)
        if (!kunci.pakaiRumah) { Naqsya.xiaomiDitanya = true; kunci.sembunyiDariTerakhir(true); return }
        // Pindah ke tugas layar utama, sehingga menekan Home tidak mengubah apa pun.
        startActivity(Kunci.niatRumah().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        if (intent?.hasCategory(Intent.CATEGORY_HOME) != true) finishAndRemoveTask()
    }

    /** Jalan keluar: tombol Keluar lalu PIN, atau gerigi, PIN, lalu Keluar dari Naqsya. */
    private fun keluar() {
        lepas(); PenjagaWaktu.kabarDibuka(this)
        startActivity(Kunci.niatRumah().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finishAndRemoveTask()
    }

    private fun lepas() {
        Naqsya.ubahModeAnak(false); PenjagaWaktu.hentikan(this); SaringIklan.atur(this, false); tujuan = Tujuan.DASAR
        kunci.tawarkanRumah(false); if (!kunci.pakaiRumah) kunci.sembunyiDariTerakhir(false)
    }

    /** Semua kunci dan izin admin dilepas dulu, sehingga Android tidak menolak pencopotan. */
    private fun copot() {
        lepas(); kunci.lepasMatikanLayar(); Naqsya.adminDitanya = false
        lifecycleScope.launch {
            repeat(20) { if (kunci.matikanLayarBoleh) delay(100) }
            layar = kunci.matikanLayarBoleh
            try { startActivity(kunci.niatCopot().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { kabar("Tahan ikon Naqsya di layar utama, lalu pilih Copot") }
        }
    }

    private fun kabar(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    companion object { const val PINTU = "pintu"; const val KELUAR = "keluar"; const val KUNCI = "kunci" }
}
