package com.suryaqalandar.naqsya

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Layar tambahan di atas layar anak. DASAR berarti layar ditentukan oleh keadaan. */
enum class Tujuan { DASAR, PIN, PULIH, SETUJU, ATUR, PIN_BARU, KODE, IZIN, MENGAJI, PINTU }

class MainActivity : ComponentActivity() {
    private val kunci by lazy { Kunci(this) }
    private var tujuan by mutableStateOf(Tujuan.DASAR)
    private var semua by mutableStateOf<List<Mainan>>(emptyList())
    private var lihat by mutableStateOf(false)
    private var layar by mutableStateOf(false)
    private var kode by mutableStateOf("")
    private var mainanTerakhir: Mainan? = null
    /** Benar selama orang tua memilih Naqsya di Setelan layar utama. */
    private var menungguRumah = false
    private var buku by mutableStateOf("")
    private var sumber by mutableStateOf<Boolean?>(null)

    private val izin = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val pilihBuku = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) lifecycleScope.launch {
            val n = withContext(Dispatchers.IO) { try { contentResolver.openInputStream(u)?.use(Naqsya::pasangBuku) ?: 0 } catch (e: java.io.IOException) { 0 } }
            if (n > 0) { Naqsya.pindahBacaan(1, 1); keteranganBuku(); kabar("Buku terpasang: $n halaman") }
            else kabar("Berkas ini bukan buku untuk Naqsya")
        }
    }
    private val jadiRumah = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (kunci.layarUtama) mulaiKunci() else bukaSetelanRumah()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge()
        if (b == null) bacaNiat(intent)
        setContent {
            BackHandler { mundur() }
            Isi()
        }
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); bacaNiat(i) }

    private fun bacaNiat(i: Intent) { if (i.getBooleanExtra(PINTU, false) && Naqsya.modeAnak) tujuan = Tujuan.PINTU }

    override fun onPause() { super.onPause(); Naqsya.diDepan = false }

    override fun onResume() {
        super.onResume()
        Naqsya.sedangMain = false; Naqsya.diDepan = true; Naqsya.jedaSampai = 0
        lihat = kunci.lihatAplikasi; layar = kunci.matikanLayarBoleh
        Naqsya.segarkanHari(); keteranganBuku()
        muatAplikasi()
        getSystemService(NotificationManager::class.java).cancel(PenjagaWaktu.HABIS)
        if (menungguRumah) {
            menungguRumah = false
            if (kunci.layarUtama) { mulaiKunci(); return }
            kunci.tawarkanRumah(false); kabar("Belum terkunci. Pilih Naqsya sebagai layar utama.")
        }
        if (Naqsya.modeAnak) {
            // Layar utama diganti dari luar: tampilkan apa adanya bahwa HP belum terkunci.
            if (kunci.layarUtama) PenjagaWaktu.jalankan(this) else Naqsya.ubahModeAnak(false)
        }
    }

    override fun onStop() {
        super.onStop()
        // Pengaturan tidak boleh tertinggal terbuka saat layar mati atau berpindah aplikasi.
        if (Naqsya.modeAnak && Naqsya.jedaSampai == 0L) tujuan = Tujuan.DASAR
    }

    private fun mundur() {
        tujuan = when (tujuan) {
            Tujuan.PULIH -> Tujuan.PIN
            Tujuan.IZIN -> Tujuan.ATUR
            Tujuan.KODE -> Tujuan.KODE
            Tujuan.PIN_BARU -> if (Naqsya.siap) Tujuan.ATUR else Tujuan.DASAR
            Tujuan.ATUR -> if (Naqsya.siap) Tujuan.DASAR else Tujuan.ATUR
            else -> Tujuan.DASAR
        }
    }

    private fun keteranganBuku() {
        sumber = if (Materi.adaBuku) Materi.dariBuku else null
        buku = if (!Materi.dariBuku) "Memakai Jilid 1-6 bawaan Naqsya, lengkap dengan petunjuk untuk pendamping."
        else "Buku terpasang: " + Materi.jilid.filter { it.isNotEmpty() }.joinToString("; ") { "Jilid ${it[0].jilid} hal. ${it.first().cetak}-${it.last().cetak}" } + "."
    }

    private fun muatAplikasi() = lifecycleScope.launch {
        semua = withContext(Dispatchers.IO) {
            packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .filter { it.activityInfo.packageName !in setOf(packageName, Kunci.PLAY) }
                .distinctBy { it.activityInfo.packageName }
                .map { Mainan(it.activityInfo.packageName, it.loadLabel(packageManager).toString(), it.loadIcon(packageManager).gambar()) }
                .sortedBy { it.nama.lowercase() }
        }
    }

    @Composable
    private fun Isi() {
        val orangTua = { tujuan = Tujuan.PIN }
        val dasar = { tujuan = Tujuan.DASAR }
        val a = Naqsya.atur
        when (tujuan) {
            Tujuan.PIN -> LayarPin("PIN orang tua", tunggu = Naqsya::tungguPin, lupa = { tujuan = Tujuan.PULIH }, batal = ::mundur) {
                if (Naqsya.periksaPin(it)) { tujuan = Tujuan.ATUR; null } else "PIN salah"
            }
            Tujuan.SETUJU -> LayarPin("Persetujuan orang tua", ket = "Ayah atau Ibu mendampingi bacaannya, lalu memasukkan PIN.", tunggu = Naqsya::tungguPin, batal = dasar) {
                if (Naqsya.periksaPin(it)) { Naqsya.setujuiBacaan(); dasar(); null } else "PIN salah"
            }
            Tujuan.PULIH -> LayarPin("Kode pemulihan", 8, "Masukkan 8 angka yang Anda tulis saat memasang Naqsya.", Naqsya::tungguPin, batal = ::mundur) {
                if (Naqsya.periksaPemulihan(it)) { tujuan = Tujuan.PIN_BARU; null } else "Kode salah"
            }
            Tujuan.PIN_BARU -> PinBaru()
            Tujuan.KODE -> LayarKode(kode) {
                if (!Naqsya.siap && Build.VERSION.SDK_INT >= 33) izin.launch(Manifest.permission.POST_NOTIFICATIONS)
                tujuan = if (Naqsya.siap) Tujuan.ATUR else Tujuan.IZIN
            }
            Tujuan.IZIN -> LayarIzin(
                lihat, layar, { setelan(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }, { setelan(kunci.niatMatikanLayar()) },
                { setelan(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) },
            ) { tujuan = Tujuan.ATUR }
            Tujuan.ATUR -> LayarPengaturan(
                a, semua, Naqsya.modeAnak, lihat, Naqsya.modeAnak && (!a.wajibMengaji || Naqsya.hari.bacaan == Bacaan.DISETUJUI),
                buku, sumber, { Naqsya.pilihSumber(it); keteranganBuku() }, { Naqsya.jedaSampai = SystemClock.elapsedRealtime() + 5 * MENIT; pilihBuku.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }, Naqsya::simpanAtur,
                { Naqsya.tambahWaktu(15); dasar() }, { tujuan = Tujuan.IZIN }, { tujuan = Tujuan.PIN_BARU }, ::keluar,
            ) { if (Naqsya.modeAnak) dasar() else kunciUntukAnak() }
            Tujuan.MENGAJI -> LayarMengaji(Naqsya.bacaan, Naqsya::pindahBacaan, null, dasar, orangTua)
            Tujuan.PINTU -> LayarPintu { dasar(); if (Naqsya.bolehMain) mainanTerakhir?.let(::main) }
            Tujuan.DASAR -> when {
                !Naqsya.siap -> LayarSambutan { tujuan = Tujuan.PIN_BARU }
                !Naqsya.modeAnak -> LayarTerbuka(::kunciUntukAnak, orangTua)
                a.wajibMengaji && Naqsya.hari.bacaan != Bacaan.DISETUJUI -> LayarMengaji(Naqsya.bacaan, Naqsya::pindahBacaan, { tujuan = Tujuan.SETUJU }, dasar, orangTua)
                Naqsya.sisa <= 0 -> LayarHabis({ tujuan = Tujuan.MENGAJI }, orangTua)
                else -> LayarBeranda(Naqsya.sisa, Naqsya.batas, semua.filter { it.paket in a.izin }, ::main, { tujuan = Tujuan.MENGAJI }, orangTua)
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
                Naqsya.simpanPin(it); kode = Naqsya.buatPemulihan(); tujuan = Tujuan.KODE
            } else { beda = true; pertama = null }
            null
        }
    }

    private fun main(m: Mainan) {
        val i = packageManager.getLaunchIntentForPackage(m.paket) ?: return
        mainanTerakhir = m
        try { startActivity(i); Naqsya.sedangMain = true } catch (e: Exception) { kabar("${m.nama} tidak bisa dibuka") }
    }

    private fun setelan(i: Intent) {
        Naqsya.jedaSampai = SystemClock.elapsedRealtime() + 5 * MENIT
        try { startActivity(i) } catch (e: Exception) { Naqsya.jedaSampai = 0; kabar("Setelan ini tidak ada di HP ini") }
    }

    /** Terkunci hanya bila Naqsya menjadi layar utama; tanpa itu tombol Home masih bisa dipakai keluar. */
    private fun kunciUntukAnak() {
        Naqsya.selesaiSiap()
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
        PenjagaWaktu.jalankan(this)
        // Pindah ke tugas layar utama, sehingga menekan Home tidak mengubah apa pun.
        startActivity(Kunci.niatRumah().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        if (intent?.hasCategory(Intent.CATEGORY_HOME) != true) finishAndRemoveTask()
    }

    /** Satu-satunya jalan keluar: gerigi, PIN, lalu Keluar dari Naqsya. */
    private fun keluar() {
        Naqsya.ubahModeAnak(false); PenjagaWaktu.hentikan(this); tujuan = Tujuan.DASAR
        kunci.tawarkanRumah(false)
        startActivity(Kunci.niatRumah().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finishAndRemoveTask()
    }

    private fun kabar(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    companion object { const val PINTU = "pintu" }
}
