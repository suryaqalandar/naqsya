package com.suryaqalandar.naqsya

import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log

/** Mencegah pencopotan langsung dari ikon, dan mematikan layar saat waktu habis. */
class KunciAdmin : DeviceAdminReceiver()

/**
 * Penguncian lewat dua hal: [PenjagaWaktu] mengembalikan anak begitu ia menekan Home atau membuka aplikasi yang tidak
 * diizinkan, dan [Tirai] menutup layar sampai Naqsya tampil lagi. Layar utama bawaan HP tidak pernah diganti, di merek apa pun.
 */
class Kunci(private val c: Context) {
    private val dpm = c.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(c, KunciAdmin::class.java)

    /** Syarat supaya HP benar-benar terkunci sudah lengkap. */
    val terkunci: Boolean get() = lihatAplikasi && tampilDiAtas && munculDariBelakang != false
    val tampilDiAtas: Boolean get() = Settings.canDrawOverlays(c)
    val bebasBaterai: Boolean get() = c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)

    /** Sebagian HP punya halaman izin sendiri untuk dua hal di bawah; yang lain tidak memerlukannya. */
    val punyaIzinTambahan: Boolean get() = try { c.packageManager.getPackageInfo(PENGELOLA, 0); true } catch (e: PackageManager.NameNotFoundException) { false }
    /** Null bila HP tidak punya izin ini atau tidak mau memberi tahu. */
    val munculDariBelakang: Boolean? get() = if (punyaIzinTambahan) izinTambahan(10021) else null
    val mulaiOtomatis: Boolean? get() = if (punyaIzinTambahan) izinTambahan(10008) else null

    private fun izinTambahan(nomor: Int): Boolean? = try {
        AppOpsManager::class.java.getMethod("checkOpNoThrow", Int::class.java, Int::class.java, String::class.java)
            .invoke(c.getSystemService(AppOpsManager::class.java), nomor, Process.myUid(), c.packageName) == AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) { null }

    /** Selama dikunci, Naqsya tidak muncul di daftar aplikasi terakhir, sehingga tidak bisa diusap sampai tertutup. */
    fun sembunyiDariTerakhir(ya: Boolean) = c.getSystemService(android.app.ActivityManager::class.java).appTasks.forEach { it.setExcludeFromRecents(ya) }

    val lihatAplikasi: Boolean get() = c.getSystemService(AppOpsManager::class.java).let { a ->
        @Suppress("DEPRECATION")
        val m = if (Build.VERSION.SDK_INT >= 29) a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        else a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        m == AppOpsManager.MODE_ALLOWED
    }

    val matikanLayarBoleh: Boolean get() = dpm.isAdminActive(admin)

    /** HP punya PIN, pola, atau sandi sendiri, sehingga lupa PIN Naqsya cukup dibuka dengan itu. */
    val hpBerkunci: Boolean get() = c.getSystemService(KeyguardManager::class.java).isDeviceSecure

    @Suppress("DEPRECATION")
    fun niatBukaKunciHp(): Intent? = c.getSystemService(KeyguardManager::class.java)
        .createConfirmDeviceCredentialIntent("Lupa PIN Naqsya", "Buka dengan kunci layar HP ini, lalu buat PIN baru.")

    fun lepasMatikanLayar() { if (matikanLayarBoleh) dpm.removeActiveAdmin(admin) }

    /** Pertanyaan resmi Android "Copot pemasangan Naqsya?". */
    fun niatCopot(): Intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${c.packageName}"))

    fun niatMatikanLayar(): Intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
        .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Supaya Naqsya tidak bisa dicopot tanpa PIN orang tua, dan layar bisa dimatikan saat waktu bermain habis.")

    /** Panggilan masuk tetap boleh tampil. */
    val paketTelepon: Set<String> get() = setOfNotNull(
        "com.android.server.telecom", "com.android.phone", "com.samsung.android.incallui", "com.android.incallui",
        c.getSystemService(TelecomManager::class.java)?.defaultDialerPackage,
    )

    fun matikanLayar() {
        if (matikanLayarBoleh) try { dpm.lockNow() } catch (e: SecurityException) { Log.w("Naqsya", "Layar tidak bisa dimatikan", e) }
    }

    companion object {
        private const val PENGELOLA = "com.miui.securitycenter"
        const val PLAY = "com.android.vending"
        fun niatRumah(): Intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        fun setelanTampil(p: String) = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$p"))
        fun setelanMuncul(p: String) = Intent("miui.intent.action.APP_PERM_EDITOR")
            .setClassName(PENGELOLA, "com.miui.permcenter.permissions.PermissionsEditorActivity").putExtra("extra_pkgname", p)
        val setelanOtomatis get() = Intent().setClassName(PENGELOLA, "com.miui.permcenter.autostart.AutoStartManagementActivity")
        @android.annotation.SuppressLint("BatteryLife")
        fun setelanBaterai(p: String) = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$p"))
    }
}
