package com.suryaqalandar.naqsya

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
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
enum class Tujuan { DASAR, PIN, PULIH, MENU, ATUR, PIN_BARU, KODE, MENGAJI }

class MainActivity : ComponentActivity() {
    private val kunci by lazy { Kunci(this) }
    private val perekam by lazy { Perekam(this) }
    private var tujuan by mutableStateOf(Tujuan.DASAR)
    private var tahap by mutableStateOf(Tahap.SIAP)
    private var pesan by mutableStateOf<String?>(null)
    private var semua by mutableStateOf<List<Mainan>>(emptyList())
    private var pengelola by mutableStateOf(false)
    private var kode by mutableStateOf("")
    private var mintaIzin = false

    private val izin = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { mintaIzin = false }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge()
        setContent {
            BackHandler { mundur() }
            Isi()
        }
    }

    override fun onResume() {
        super.onResume()
        Naqsya.sedangMain = false
        Naqsya.segarkanHari()
        pengelola = kunci.pengelola
        muatAplikasi()
        if (Naqsya.modeAnak) { kunci.pasang(); kunci.mulai(this); PenjagaWaktu.jalankan(this) }
    }

    override fun onStop() {
        super.onStop()
        // Menu orang tua tidak boleh tertinggal terbuka saat layar mati atau berpindah aplikasi.
        if (Naqsya.siap && Naqsya.modeAnak && !mintaIzin) tujuan = Tujuan.DASAR
        if (tahap == Tahap.MEREKAM) { perekam.selesai(); tahap = Tahap.SIAP }
        perekam.hentikanPutar()
    }

    override fun onDestroy() { perekam.lepas(); super.onDestroy() }

    private fun mundur() {
        tujuan = when (tujuan) {
            Tujuan.PULIH -> Tujuan.PIN
            Tujuan.ATUR -> if (Naqsya.siap) Tujuan.MENU else Tujuan.ATUR
            Tujuan.PIN_BARU -> if (Naqsya.siap) Tujuan.ATUR else Tujuan.DASAR
            Tujuan.KODE -> Tujuan.KODE
            else -> Tujuan.DASAR
        }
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
        val a = Naqsya.atur
        when (tujuan) {
            Tujuan.PIN -> LayarPin("PIN orang tua", tunggu = Naqsya::tungguPin, lupa = { tujuan = Tujuan.PULIH }, batal = ::mundur) {
                if (Naqsya.periksaPin(it)) { tujuan = Tujuan.MENU; null } else "PIN salah"
            }
            Tujuan.PULIH -> LayarPin("Kode pemulihan", 8, "Masukkan 8 angka yang Anda tulis saat memasang Naqsya.", Naqsya::tungguPin, batal = ::mundur) {
                if (Naqsya.periksaPemulihan(it)) { tujuan = Tujuan.PIN_BARU; null } else "Kode salah"
            }
            Tujuan.PIN_BARU -> PinBaru()
            Tujuan.KODE -> LayarKode(kode) {
                if (!Naqsya.siap) mintaSemuaIzin()
                tujuan = Tujuan.ATUR
            }
            Tujuan.MENU -> LayarMenu(
                Naqsya.hari.bacaan == Bacaan.MENUNGGU, Naqsya.halaman, perekam.ada,
                !a.wajibMengaji || Naqsya.hari.bacaan == Bacaan.DISETUJUI,
                putar = { if (!perekam.putar {}) kabar("Rekaman tidak bisa diputar") },
                setuju = { perekam.hentikanPutar(); Naqsya.setujuiBacaan(); tahap = Tahap.SIAP; kunci.segarkanDaftar(); tujuan = Tujuan.DASAR },
                ulang = { perekam.hentikanPutar(); Naqsya.ulangBacaan(); tahap = Tahap.SIAP; tujuan = Tujuan.DASAR },
                tambah = { Naqsya.tambahWaktu(15); kunci.segarkanDaftar(); tujuan = Tujuan.DASAR },
                atur = { tujuan = Tujuan.ATUR }, tutup = { tujuan = Tujuan.DASAR },
            )
            Tujuan.ATUR -> LayarPengaturan(a, semua, pengelola, Naqsya::simpanAtur, { tujuan = Tujuan.PIN_BARU }, ::bukaHp, ::lepas, ::kunciUntukAnak)
            Tujuan.MENGAJI -> LayarMengaji(Naqsya.halaman) { tujuan = Tujuan.DASAR }
            Tujuan.DASAR -> when {
                !Naqsya.siap -> LayarSambutan { tujuan = Tujuan.PIN_BARU }
                !Naqsya.modeAnak -> LayarTerbuka(::kunciUntukAnak)
                a.wajibMengaji && Naqsya.hari.bacaan != Bacaan.DISETUJUI -> LayarBaca(
                    Jilid1.halaman[Naqsya.halaman - 1], if (Naqsya.hari.bacaan == Bacaan.MENUNGGU) Tahap.SELESAI else tahap, pesan,
                    rekam = ::rekam, henti = ::henti, panggil = orangTua,
                    ulang = { Naqsya.ulangBacaan(); tahap = Tahap.SIAP }, orangTua = orangTua,
                )
                Naqsya.sisa <= 0 -> LayarHabis(a.telponAyah.isNotBlank(), a.telponIbu.isNotBlank(), { tujuan = Tujuan.MENGAJI }, ::telepon, orangTua)
                else -> LayarBeranda(
                    Naqsya.sisa, Naqsya.batas, semua.filter { it.paket in a.izin }, a.telponAyah.isNotBlank(), a.telponIbu.isNotBlank(),
                    ::main, { tujuan = Tujuan.MENGAJI }, ::telepon, orangTua,
                )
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

    private fun mintaSemuaIzin() {
        mintaIzin = true
        izin.launch(buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) add(Manifest.permission.CALL_PHONE)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray())
    }

    private fun rekam() {
        if (perekam.mulai()) { pesan = null; tahap = Tahap.MEREKAM }
        else pesan = "Mikrofon belum diizinkan. Panggil Ayah atau Ibu, ya."
    }

    private fun henti() {
        if (perekam.selesai() >= 5) { Naqsya.kirimBacaan(); tahap = Tahap.SELESAI }
        else { tahap = Tahap.SIAP; pesan = "Terlalu sebentar. Baca semua barisnya, ya." }
    }

    private fun main(m: Mainan) {
        val i = packageManager.getLaunchIntentForPackage(m.paket) ?: return
        kunci.segarkanDaftar()
        try { startActivity(i); Naqsya.sedangMain = true } catch (e: Exception) { kabar("${m.nama} tidak bisa dibuka") }
    }

    private fun telepon(ayah: Boolean) {
        val n = if (ayah) Naqsya.atur.telponAyah else Naqsya.atur.telponIbu
        try { startActivity(Intent(Intent.ACTION_CALL, Uri.fromParts("tel", n, null))) }
        catch (e: Exception) { kabar("Belum bisa menelepon dari HP ini") }
    }

    private fun kunciUntukAnak() {
        Naqsya.selesaiSiap(); Naqsya.ubahModeAnak(true); tujuan = Tujuan.DASAR
        kunci.pasang(); kunci.mulai(this); PenjagaWaktu.jalankan(this)
    }

    private fun bukaHp() {
        if (!Naqsya.siap) { kabar("Selesaikan dulu dengan menekan Kunci untuk anak"); return }
        Naqsya.ubahModeAnak(false); kunci.buka(this); PenjagaWaktu.hentikan(this); tujuan = Tujuan.DASAR
        if (pengelola) startActivity(Intent(Settings.ACTION_SETTINGS))
    }

    private fun lepas() { Naqsya.ubahModeAnak(false); kunci.lepas(this); pengelola = kunci.pengelola; PenjagaWaktu.hentikan(this); tujuan = Tujuan.DASAR }

    private fun kabar(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()
}
