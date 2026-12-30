package com.suryaqalandar.naqsya

import android.app.Activity
import android.app.ActivityManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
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
            daftar += listOf("com.android.server.telecom", "com.android.phone")
            c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let { daftar += it }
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
    fun lepas(a: Activity) { buka(a); coba("lepas") { dpm.clearDeviceOwnerApp(c.packageName) } }

    fun matikanLayar() { if (pengelola) coba("layar") { dpm.lockNow() } }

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
