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
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Layar tambahan di atas layar anak. DASAR berarti layar ditentukan oleh keadaan. */
enum class Tujuan { DASAR, PIN, PULIH, SETUJU, ATUR, PIN_BARU, KODE, IZIN, SIAP, SELESAI, MENGAJI, BUKA_NGAJI, PINTU, COPOT, KELUAR, APLIKASI, YAKIN, RAGAM }

class MainActivity : ComponentActivity() {
    private val kunci by lazy { Kunci(this) }
    /** Layar pembuka, hanya saat Naqsya baru dibuka; tidak tampil bila anak dikembalikan dari aplikasi lain. */
    private var pembuka by mutableStateOf(false)
    private var tujuan by mutableStateOf(Tujuan.DASAR)
    private var semua by mutableStateOf<List<Mainan>>(emptyList())
    private var lihat by mutableStateOf(false)
    private var layar by mutableStateOf(false)
    /** Langkah pemasangan yang masih perlu, ditetapkan saat panduan dibuka supaya nomornya tidak berubah-ubah. */
    private var panduan by mutableStateOf<List<Langkah>>(emptyList())
    private var posisi by mutableIntStateOf(0)
    /** Setelan langkah ini sudah pernah dibuka. */
    private var dicoba by mutableStateOf(false)
    /** Android sudah mengizinkan Naqsya memasang penolak iklan. */
    private var iklan by mutableStateOf(false)
    private var kode by mutableStateOf("")
    private var mainanTerakhir: Mainan? = null
    /** Daftar izin dibuka karena orang tua hendak mengunci, bukan dari pemasangan atau Pengaturan. */
    private var laluKunci by mutableStateOf(false)
    /** Orang tua mengetuk pemberitahuan "Kunci lagi untuk anak". */
    private var kunciNanti = false
    /** Bertambah setiap Naqsya tampil lagi. */
    private var kembali by mutableIntStateOf(0)
    /** Menunggu orang tua menyalakan izin di Setelan; berhenti begitu Naqsya tampil lagi. */
    private var tungguIzin: Job? = null
    /** Pelajaran yang sedang dibuka, tetap diingat saat orang tua memasukkan PIN. */
    private var tempat by mutableStateOf(Tempat())

    private val izin = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val kunciHp = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        Naqsya.jedaSampai = 0
        if (it.resultCode == RESULT_OK) { PenjagaWaktu.hidup?.tundaMatikan(0); tujuan = Tujuan.PIN_BARU }
    }
    private val izinAdmin = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { Naqsya.jedaSampai = 0; layar = kunci.matikanLayarBoleh }
    private val izinIklan = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        Naqsya.jedaSampai = 0; iklan = SaringIklan.siap(this)
        if (iklan) Naqsya.simpanAtur(Naqsya.atur.copy(tolakIklan = true))
        else if (tujuan != Tujuan.IZIN) { Naqsya.simpanAtur(Naqsya.atur.copy(tolakIklan = false)); kabar("Iklan belum ditolak. Bisa dinyalakan lagi di Pengaturan.") }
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
            SesuaiLayar { if (pembuka) LayarPembuka { pembuka = false } else { Isi(); Pemberitahuan() } }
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

    /** Terakhir kali layar disentuh, dibulatkan supaya layar tidak digambar ulang di setiap sentuhan. */
    private var sentuhan by mutableLongStateOf(0)
    override fun onUserInteraction() { super.onUserInteraction(); SystemClock.elapsedRealtime().let { if (it - sentuhan > 3000) sentuhan = it } }

    /** Anak mengeja pelan tanpa menyentuh layar: layar ditahan menyala, lalu mengikuti setelan HP lagi bila lama ditinggal. */
    @Composable
    private fun TetapMenyala() {
        val v = LocalView.current
        LaunchedEffect(sentuhan) { v.keepScreenOn = true; delay(5 * MENIT); v.keepScreenOn = false }
        DisposableEffect(v) { onDispose { v.keepScreenOn = false } }
    }

    override fun onPause() { super.onPause(); Naqsya.diDepan = false; if (!isChangingConfigurations) PenjagaWaktu.hidup?.mungkinDitinggal() }

    override fun onWindowFocusChanged(ada: Boolean) { super.onWindowFocusChanged(ada); Naqsya.terfokus = ada }

    override fun onResume() {
        super.onResume(); kembali++
        if (Naqsya.siap && Naqsya.jedaSampai in 1 until SystemClock.elapsedRealtime() && tujuan != Tujuan.IZIN) tujuan = Tujuan.DASAR
        Naqsya.sedangMain = false; Naqsya.diDepan = true; Naqsya.jedaSampai = 0
        PenjagaWaktu.hidup?.tirai?.let { if (it.tampil) Naqsya.tertahan = false; it.bangun(); it.buka(150) }
        lihat = kunci.terkunci; layar = kunci.matikanLayarBoleh; iklan = SaringIklan.siap(this)
        tungguIzin?.cancel(); tungguIzin = null
        Naqsya.segarkanHari()
        muatAplikasi()
        getSystemService(NotificationManager::class.java).cancel(PenjagaWaktu.HABIS)
        if (Naqsya.modeAnak) {
            // Izinnya diubah dari luar: tampilkan apa adanya bahwa HP belum terkunci.
            if (kunci.terkunci) { PenjagaWaktu.jalankan(this); kunci.sembunyiDariTerakhir(true) }
            else { lepas(); kabar("Belum terkunci. Tekan Kunci untuk anak, lalu lengkapi izinnya.") }
        }
        if (tujuan == Tujuan.IZIN) majuPanduan()
        if (kunciNanti) { kunciNanti = false; kunciUntukAnak() }
    }

    override fun onStop() {
        super.onStop()
        // Pengaturan tidak boleh tertinggal terbuka saat layar mati atau berpindah aplikasi.
        // Mengaji yang sudah dibuka orang tua tetap terbuka: isinya hanya bacaan, dan persetujuannya tetap meminta PIN.
        if (Naqsya.siap && Naqsya.jedaSampai == 0L) tujuan = when (tujuan) { Tujuan.MENGAJI, Tujuan.RAGAM -> tujuan; Tujuan.SETUJU -> dariSetuju(); else -> Tujuan.DASAR }
    }

    private fun mundur() {
        tujuan = when (tujuan) {
            Tujuan.PULIH -> Tujuan.PIN
            Tujuan.IZIN -> if (laluKunci) Tujuan.DASAR else Tujuan.ATUR
            Tujuan.SIAP -> Tujuan.ATUR
            Tujuan.COPOT, Tujuan.APLIKASI -> Tujuan.ATUR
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
            // Toko aplikasi mana pun tidak ditawarkan: dari sana anak bisa memasang aplikasi sendiri.
            val toko = packageManager.queryIntentActivities(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")), 0).map { it.activityInfo.packageName }.toSet() - browser
            if (Naqsya.atur.izin.any { it in toko }) withContext(Dispatchers.Main) { Naqsya.simpanAtur(Naqsya.atur.copy(izin = Naqsya.atur.izin - toko)) }
            packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .filter { it.activityInfo.packageName != packageName && it.activityInfo.packageName !in toko }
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
                if (Naqsya.periksaPin(it)) { sesudahPin(); null } else "PIN salah"
            }
            Tujuan.KELUAR -> LayarPin("PIN untuk keluar", ket = "Khusus Ayah dan Ibu. HP langsung kembali ke layar biasa.", lupa = ::lupaPin, batal = dasar) {
                if (Naqsya.periksaPin(it)) { keluar(); null } else "PIN salah"
            }
            Tujuan.COPOT -> LayarPin("PIN untuk mencopot", ket = "Naqsya, PIN, dan catatan belajarnya dihapus dari HP ini. Aplikasi lain tidak berubah.", batal = ::mundur) {
                if (Naqsya.periksaPin(it)) { copot(); null } else "PIN salah"
            }
            Tujuan.SETUJU -> LayarPin("Persetujuan orang tua", ket = "Ayah atau Ibu mendampingi belajarnya, lalu memasukkan PIN." + if (Naqsya.sisa <= 0) " Waktu bermain bertambah ${lamaTeks(Naqsya.jatahBerikut)}." else "", batal = ::mundur) {
                if (Naqsya.periksaPin(it)) { Naqsya.setujuiBacaan(tempat.id == Materi.JILID); tempat = Tempat(); tujuan = Tujuan.SELESAI; null } else "PIN salah"
            }
            Tujuan.SELESAI -> {
                LaunchedEffect(Unit) { delay(3000); if (tujuan == Tujuan.SELESAI) dasar() }
                LayarSelesai((Naqsya.jatahKini / MENIT).toInt(), Naqsya.hari.isiUlang > 0, dasar)
            }
            Tujuan.BUKA_NGAJI -> LayarPin("PIN untuk mengaji lagi", ket = "Ayah atau Ibu yang membuka, lalu mendampingi belajarnya.", lupa = ::lupaPin, batal = dasar) {
                if (Naqsya.periksaPin(it)) { PenjagaWaktu.hidup?.tundaMatikan(MENIT); tujuan = Tujuan.YAKIN; null } else "PIN salah"
            }
            Tujuan.YAKIN -> LayarYakin(a.batasMenit, Naqsya.hari.isiUlang, Naqsya.hari.terpakai, { PenjagaWaktu.hidup?.istirahat(); dasar() }) { PenjagaWaktu.hidup?.tundaMatikan(0); mengaji() }
            Tujuan.PULIH -> LayarPin("Kode pemulihan", 8, "Masukkan 8 angka yang Anda tulis saat memasang Naqsya.", batal = ::mundur) {
                if (Naqsya.periksaPemulihan(it)) { PenjagaWaktu.hidup?.tundaMatikan(0); tujuan = Tujuan.PIN_BARU; null } else "Kode salah"
            }
            Tujuan.PIN_BARU -> PinBaru()
            Tujuan.KODE -> LayarKode(kode, ::sesudahPin)
            Tujuan.IZIN -> panduan.getOrNull(posisi)?.let { l -> LayarPanduan(posisi + 1, panduan.size, l, dicoba, { bukaLangkah(l) }, { setelan(infoAplikasi) }) { if (l.wajib && nyala(l) == false) mundur() else lewati(l) } }
            Tujuan.SIAP -> LayarSiap {
                if (Build.VERSION.SDK_INT >= 33) izin.launch(Manifest.permission.POST_NOTIFICATIONS)
                tujuan = Tujuan.APLIKASI
            }
            Tujuan.ATUR -> LayarPengaturan(
                a, semua, Naqsya.modeAnak, lihat, layar,
                { if (it.izin != a.izin) SaringIklan.atur(this, false); Naqsya.simpanAtur(it) },
                iklan, { if (it && !iklan) mintaIklan() else { SaringIklan.atur(this, false); Naqsya.simpanAtur(a.copy(tolakIklan = it)) } },
                { mulaiPanduan(false) }, { tujuan = Tujuan.PIN_BARU }, ::keluar, { tujuan = Tujuan.COPOT },
                { if (it) setelan(kunci.niatMatikanLayar()) else { kunci.lepasMatikanLayar(); layar = false } },
                { KotakPembaruan(remember { Pembaruan.versi(this) }, Pembaruan.status, { lifecycleScope.launch { Pembaruan.cek(this@MainActivity) } }, { Pembaruan.tampil = true }) },
                Naqsya.sisa, Naqsya.jatahKini, a.wajibMengaji && Naqsya.hari.bacaan != Bacaan.DISETUJUI, { tujuan = Tujuan.APLIKASI },
            ) { if (Naqsya.modeAnak) dasar() else kunciUntukAnak() }
            Tujuan.APLIKASI -> LayarAplikasi(a, semua, { if (it.izin != a.izin) SaringIklan.atur(this, false); Naqsya.simpanAtur(it) }, ::mundur)
            Tujuan.MENGAJI -> { TetapMenyala(); LayarBelajar(tempat, { tempat = it }, if (Naqsya.perluDisetujui) ({ tujuan = Tujuan.SETUJU }) else null, dasar, orangTua, mintaKeluar, bisaKembali = true) }
            // Hanya selama anak boleh bermain: begitu hari berganti, mengaji dulu lagi.
            Tujuan.RAGAM -> if (Naqsya.bolehMain) { TetapMenyala(); LayarRagam(dasar, orangTua, mintaKeluar) } else LaunchedEffect(Unit) { dasar() }
            Tujuan.PINTU -> LayarPintu(mintaKeluar) {
                dasar()
                // Dalam waktu dekat dibawa keluar lagi: halaman iklannya masih menumpuk di atas permainan, jadi dibersihkan dulu.
                val lagi = SystemClock.elapsedRealtime() - pintuPada < 15_000; pintuPada = SystemClock.elapsedRealtime()
                if (Naqsya.bolehMain) mainanTerakhir?.let { main(it, lagi) }
            }
            Tujuan.DASAR -> when {
                !Naqsya.siap -> LayarSambutan { tujuan = Tujuan.PIN_BARU }
                !Naqsya.modeAnak -> LayarTerbuka(::kunciUntukAnak, orangTua)
                a.wajibMengaji && Naqsya.hari.bacaan != Bacaan.DISETUJUI -> { TetapMenyala(); LayarBelajar(tempat, { tempat = it }, { tujuan = Tujuan.SETUJU }, dasar, orangTua, mintaKeluar) }
                Naqsya.sisa <= 0 -> {
                    // Selama papan PIN terbuka layar tetap menyala semenit; tanpa PIN yang benar, layar tetap mati.
                    fun lewatPin(t: Tujuan) { PenjagaWaktu.hidup?.tundaMatikan(MENIT); tujuan = t }
                    LayarHabis({ lewatPin(Tujuan.BUKA_NGAJI) }, { lewatPin(Tujuan.PIN) }, { lewatPin(Tujuan.KELUAR) })
                }
                else -> LayarBeranda(Naqsya.sisa, Naqsya.jatahKini, semua.filter { it.paket in a.izin }, ::main, mengaji, orangTua, mintaKeluar) { tujuan = Tujuan.RAGAM }
            }
        }
    }

    /** Hanya di layar yang dilihat orang tua: Pengaturan, atau saat HP belum dikunci. Anak tidak pernah melihatnya. */
    @Composable
    private fun Pemberitahuan() {
        val orangTua = Naqsya.siap && (tujuan == Tujuan.ATUR || tujuan == Tujuan.DASAR && !Naqsya.modeAnak)
        if (!orangTua) return
        LaunchedEffect(kembali) { Pembaruan.cekOtomatis(this@MainActivity) }
        val s = Pembaruan.status
        if (Pembaruan.tampil && s != StatusPembaruan.Diam && s != StatusPembaruan.Memeriksa && s != StatusPembaruan.Terbaru) {
            val tutup = { if (s is StatusPembaruan.Mengunduh) Pembaruan.tampil = false else Pembaruan.nanti(this) }
            Tengah(tutup) { PemberitahuanPembaruan(s, Pembaruan.tawaran, ::unduhPembaruan, ::pasangPembaruan, tutup) }
        }
    }

    private fun unduhPembaruan() {
        val r = Pembaruan.tawaran ?: return
        lifecycleScope.launch {
            Pembaruan.unduh(this@MainActivity, r)
            // Pemasangnya dibuka sendiri hanya bila orang tua masih menunggu di sini.
            if (Pembaruan.status is StatusPembaruan.Siap && Pembaruan.tampil && Naqsya.diDepan && (tujuan == Tujuan.ATUR || !Naqsya.modeAnak)) pasangPembaruan()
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

    private var pintuPada = -15_000L
    private fun main(m: Mainan, bersihkan: Boolean = false) {
        val i = packageManager.getLaunchIntentForPackage(m.paket) ?: return
        if (bersihkan) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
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
        PenjagaWaktu.hidup?.tundaMatikan(0)
        if (!kunci.hpBerkunci && !Naqsya.adaPemulihan) { kode = Naqsya.buatPemulihan(); tujuan = Tujuan.KODE; return }
        if (Naqsya.siap) tujuan = Tujuan.ATUR else mulaiPanduan(false)
    }

    private fun lupaPin() {
        val i = if (kunci.hpBerkunci) kunci.niatBukaKunciHp() else null
        if (i == null) { tujuan = Tujuan.PULIH; return }
        Naqsya.jedaSampai = SystemClock.elapsedRealtime() + MENIT
        kunciHp.launch(i)
    }

    private val infoAplikasi get() = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))

    /** Null: HP tidak memberi tahu, atau tidak punya izin ini. */
    private fun nyala(l: Langkah): Boolean? = when (l) {
        Langkah.PENGGUNAAN -> kunci.lihatAplikasi; Langkah.DI_ATAS -> kunci.tampilDiAtas; Langkah.MUNCUL -> kunci.munculDariBelakang; Langkah.TERTAHAN -> null
        Langkah.BATERAI -> kunci.bebasBaterai; Langkah.MULAI -> kunci.mulaiOtomatis; Langkah.COPOT -> kunci.matikanLayarBoleh; Langkah.IKLAN -> SaringIklan.siap(this)
    }

    /** Yang belum menyala dan belum dilewati. Sama di semua HP; langkah tambahan hanya muncul di HP yang memang memilikinya. */
    private fun langkahKurang() = Langkah.entries.filter { l ->
        val ada = when (l) { Langkah.MUNCUL, Langkah.MULAI -> kunci.punyaIzinTambahan; Langkah.TERTAHAN -> Naqsya.tertahan && !kunci.punyaIzinTambahan; Langkah.IKLAN -> Naqsya.atur.tolakIklan; else -> true }
        val n = nyala(l); ada && n != true && (l.wajib && n == false || l.name !in Naqsya.dilewati)
    }

    /** Dari pemasangan, dari Pengaturan, atau karena orang tua hendak mengunci. */
    private fun mulaiPanduan(kunciSesudahnya: Boolean) {
        laluKunci = kunciSesudahnya; panduan = langkahKurang(); posisi = 0; dicoba = false; tujuan = Tujuan.IZIN; majuPanduan()
    }

    /** Dipanggil setiap Naqsya tampil lagi: langkah yang sudah menyala dilewati sendiri. */
    private fun majuPanduan() {
        while (posisi < panduan.size) {
            val l = panduan[posisi]; val n = nyala(l)
            if (n == false || n == null && !dicoba) return
            if (n == null) Naqsya.dilewati += l.name  // tidak bisa diperiksa; dianggap sudah dikerjakan orang tua
            posisi++; dicoba = false
        }
        when { laluKunci && kunci.terkunci -> mulaiKunci(); laluKunci -> tujuan = Tujuan.DASAR; Naqsya.siap -> tujuan = Tujuan.ATUR; else -> tujuan = Tujuan.SIAP }
    }

    private fun lewati(l: Langkah) {
        Naqsya.dilewati += l.name; if (l == Langkah.IKLAN) Naqsya.simpanAtur(Naqsya.atur.copy(tolakIklan = false))
        posisi++; dicoba = false; majuPanduan()
    }

    /** Membuka setelannya, lalu kembali sendiri begitu izinnya menyala. */
    private fun bukaLangkah(l: Langkah) {
        dicoba = true
        when (l) {
            Langkah.IKLAN -> { mintaIklan(); return }
            Langkah.COPOT -> {
                Naqsya.jedaSampai = SystemClock.elapsedRealtime() + 2 * MENIT
                try { izinAdmin.launch(kunci.niatMatikanLayar()) } catch (e: Exception) { Naqsya.jedaSampai = 0; kabar("HP ini tidak mendukung kunci pencopotan"); lewati(l) }
                return
            }
            Langkah.PENGGUNAAN -> setelan(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:$packageName")))
            Langkah.DI_ATAS -> setelan(Kunci.setelanTampil(packageName)); Langkah.MUNCUL -> setelan(Kunci.setelanMuncul(packageName)); Langkah.TERTAHAN -> setelan(infoAplikasi)
            Langkah.BATERAI -> setelan(Kunci.setelanBaterai(packageName)); Langkah.MULAI -> setelan(Kunci.setelanOtomatis)
        }
        tungguIzin?.cancel()
        if (nyala(l) == null) return  // HP tidak memberi tahu keadaannya, jadi tidak ada yang bisa ditunggu
        tungguIzin = lifecycleScope.launch {
            repeat(240) {
                delay(500)
                if (nyala(l) == true) {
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
        val pilihan = listOfNotNull(
            i, Intent(i.action).takeIf { i.action in setOf(Settings.ACTION_USAGE_ACCESS_SETTINGS, Settings.ACTION_MANAGE_OVERLAY_PERMISSION) },
            infoAplikasi.takeIf { i.action !in setOf(Intent.ACTION_VIEW, android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN) },
        )
        if (pilihan.none { p -> try { startActivity(p); true } catch (e: Exception) { false } }) { Naqsya.jedaSampai = 0; kabar("Setelan ini tidak ada di HP ini") }
    }

    private fun kunciUntukAnak() {
        Naqsya.selesaiSiap()
        if (langkahKurang().isEmpty() && kunci.terkunci) mulaiKunci() else mulaiPanduan(true)
    }

    /** Pertanyaan resmi Android "Permintaan sambungan"; cukup disetujui sekali. */
    private fun mintaIklan() {
        val i = android.net.VpnService.prepare(this)
        Naqsya.jedaSampai = SystemClock.elapsedRealtime() + MENIT
        try { if (i != null) { izinIklan.launch(i); return } } catch (e: Exception) { kabar("HP ini tidak mendukung penolak iklan") }
        Naqsya.jedaSampai = 0; iklan = i == null; Naqsya.simpanAtur(Naqsya.atur.copy(tolakIklan = iklan))
        if (tujuan == Tujuan.IZIN) { if (iklan) majuPanduan() else lewati(Langkah.IKLAN) }
    }

    private fun mulaiKunci() {
        Naqsya.ubahModeAnak(true); tujuan = Tujuan.DASAR
        getSystemService(NotificationManager::class.java).cancel(PenjagaWaktu.DIBUKA)
        PenjagaWaktu.jalankan(this)
        kunci.sembunyiDariTerakhir(true)
    }

    /** Jalan keluar: tombol Keluar lalu PIN, atau gerigi, PIN, lalu Keluar. */
    private fun keluar() {
        lepas(); PenjagaWaktu.kabarDibuka(this)
        startActivity(Kunci.niatRumah().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finishAndRemoveTask()
    }

    private fun lepas() {
        Naqsya.ubahModeAnak(false); PenjagaWaktu.hentikan(this); SaringIklan.atur(this, false); tujuan = Tujuan.DASAR
        kunci.sembunyiDariTerakhir(false)
    }

    /** Semua kunci dan izin admin dilepas dulu, sehingga Android tidak menolak pencopotan. */
    private fun copot() {
        lepas(); kunci.lepasMatikanLayar(); Naqsya.dilewati -= "COPOT"
        lifecycleScope.launch {
            repeat(20) { if (kunci.matikanLayarBoleh) delay(100) }
            layar = kunci.matikanLayarBoleh
            try { startActivity(kunci.niatCopot().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { kabar("Tahan ikon Naqsya di layar utama, lalu pilih Copot") }
        }
    }

    private fun kabar(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    companion object { const val PINTU = "pintu"; const val KELUAR = "keluar"; const val KUNCI = "kunci" }
}
