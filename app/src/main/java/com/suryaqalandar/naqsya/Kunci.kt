package com.suryaqalandar.naqsya

import android.app.Activity
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.os.UserManager
import android.telecom.TelecomManager
import android.util.Log

class KunciAdmin : DeviceAdminReceiver()

/** Semua urusan penguncian HP. Tanpa status pengelola (Device Owner), fungsi di sini tidak berbuat apa-apa. */
class Kunci(private val c: Context) {
    private val dpm = c.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(c, KunciAdmin::class.java)
    private val rumah = ComponentName(c, "${c.packageName}.Rumah")
    private val pintu = ComponentName(c, PintuTerkunciActivity::class.java)

    // Penguncian ringan: tanpa reset HP, memakai izin yang diberikan orang tua di Setelan.
    val lihatAplikasi: Boolean get() = c.getSystemService(AppOpsManager::class.java).let { a ->
        @Suppress("DEPRECATION")
        val m = if (Build.VERSION.SDK_INT >= 29) a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        else a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        m == AppOpsManager.MODE_ALLOWED
    }
    val tampilDiAtas: Boolean get() = Settings.canDrawOverlays(c)
    val matikanLayarBoleh: Boolean get() = dpm.isAdminActive(admin)
    val ringan: Boolean get() = !pengelola && lihatAplikasi && tampilDiAtas

    fun niatMatikanLayar(): Intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Dipakai hanya untuk mematikan layar saat waktu bermain habis.")

    val paketTelepon: Set<String> get() = setOfNotNull(
        "com.android.server.telecom", "com.android.phone", "com.samsung.android.incallui",
        c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage,
    )

    val pengelola: Boolean get() = dpm.isDeviceOwnerApp(c.packageName)

    /** Memasang seluruh penguncian. Aman dipanggil berulang. */
    fun pasang() {
        if (!pengelola) return
        aktifkan(rumah, true); aktifkan(pintu, true)
        coba("rumah") {
            dpm.addPersistentPreferredActivity(admin, IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME); addCategory(Intent.CATEGORY_DEFAULT)
            }, rumah)
        }
        coba("play") { dpm.setApplicationHidden(admin, PLAY, true) }
        LARANGAN.forEach { l -> coba(l) { dpm.addUserRestriction(admin, l) } }
        coba("fitur") {
            var f = DevicePolicyManager.LOCK_TASK_FEATURE_HOME or
                DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS or
                DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO or
                DevicePolicyManager.LOCK_TASK_FEATURE_KEYGUARD
            // Tanpa ini, game masih bisa membuka layar aplikasi lain di dalam tugasnya sendiri.
            if (Build.VERSION.SDK_INT >= 30) f = f or DevicePolicyManager.LOCK_TASK_FEATURE_BLOCK_ACTIVITY_START_IN_TASK
            dpm.setLockTaskFeatures(admin, f)
        }
        segarkanDaftar()
    }

    /** Aplikasi yang dicabut dari daftar langsung ditutup oleh Android. */
    fun segarkanDaftar() {
        if (!pengelola) return
        val daftar = linkedSetOf(c.packageName)
        if (Naqsya.atur.telponAyah.isNotBlank() || Naqsya.atur.telponIbu.isNotBlank()) {
            daftar += paketTelepon
        }
        if (Naqsya.bolehMain) daftar += Naqsya.atur.izin - PLAY
        coba("daftar") { dpm.setLockTaskPackages(admin, daftar.toTypedArray()) }
    }

    fun mulai(a: Activity) {
        if (!pengelola || !Naqsya.modeAnak) return
        val am = c.getSystemService(ActivityManager::class.java)
        if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) coba("mulai") { a.startLockTask() }
    }

    /** Orang tua membuka HP sepenuhnya; dikunci lagi lewat Naqsya. */
    fun buka(a: Activity) {
        if (!pengelola) return
        coba("berhenti") { a.stopLockTask() }
        coba("rumah") { dpm.clearPackagePersistentPreferredActivities(admin, c.packageName) }
        coba("play") { dpm.setApplicationHidden(admin, PLAY, false) }
        LARANGAN.forEach { l -> coba(l) { dpm.clearUserRestriction(admin, l) } }
        aktifkan(rumah, false); aktifkan(pintu, false)
    }

    /** Melepas status pengelola agar Naqsya bisa dihapus tanpa mereset HP. */
    @Suppress("DEPRECATION")
    fun lepas(a: Activity) {
        if (pengelola) { buka(a); coba("lepas") { dpm.clearDeviceOwnerApp(c.packageName) } }
        if (matikanLayarBoleh) coba("admin") { dpm.removeActiveAdmin(admin) }
    }

    fun matikanLayar() { if (pengelola || matikanLayarBoleh) coba("layar") { dpm.lockNow() } }

    private fun aktifkan(k: ComponentName, ya: Boolean) = c.packageManager.setComponentEnabledSetting(
        k, if (ya) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
    )

    private inline fun coba(apa: String, isi: () -> Unit) {
        try { isi() } catch (e: Exception) { Log.w("Naqsya", "Gagal: $apa", e) }
    }

    companion object {
        const val PLAY = "com.android.vending"
        // Reset pabrik sengaja TIDAK dilarang: itu jalan terakhir bila PIN dan kode pemulihan hilang.
        private val LARANGAN = listOf(
            UserManager.DISALLOW_SAFE_BOOT, UserManager.DISALLOW_ADD_USER,
            UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES, UserManager.DISALLOW_CONFIG_DATE_TIME,
        )
    }
}
