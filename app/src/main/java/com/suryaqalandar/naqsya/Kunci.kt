package com.suryaqalandar.naqsya

import android.app.AppOpsManager
import android.app.KeyguardManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log

/** Mencegah pencopotan langsung dari ikon, dan mematikan layar saat waktu habis. */
class KunciAdmin : DeviceAdminReceiver()

/**
 * Penguncian lewat dua hal: Naqsya menjadi layar utama HP selama dipakai anak, sehingga tombol Home
 * tidak membawa ke mana-mana, dan [PenjagaWaktu] mengembalikan anak dari aplikasi yang tidak diizinkan.
 */
class Kunci(private val c: Context) {
    private val dpm = c.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(c, KunciAdmin::class.java)
    private val rumah = ComponentName(c, "${c.packageName}.Rumah")

    val layarUtama: Boolean get() =
        c.packageManager.resolveActivity(niatRumah(), PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == c.packageName

    val lihatAplikasi: Boolean get() = c.getSystemService(AppOpsManager::class.java).let { a ->
        @Suppress("DEPRECATION")
        val m = if (Build.VERSION.SDK_INT >= 29) a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        else a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.packageName)
        m == AppOpsManager.MODE_ALLOWED
    }

    val matikanLayarBoleh: Boolean get() = dpm.isAdminActive(admin)

    /** Menawarkan Naqsya sebagai layar utama; saat ditutup, layar utama bawaan HP dipakai lagi. */
    fun tawarkanRumah(ya: Boolean) = c.packageManager.setComponentEnabledSetting(
        rumah, if (ya) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.DONT_KILL_APP,
    )

    /** Pertanyaan resmi Android "Jadikan Naqsya layar utama?", atau null bila tidak tersedia. */
    fun niatJadiRumah(): Intent? = if (Build.VERSION.SDK_INT < 29) null else
        c.getSystemService(RoleManager::class.java)?.takeIf { it.isRoleAvailable(RoleManager.ROLE_HOME) }?.createRequestRoleIntent(RoleManager.ROLE_HOME)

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
        const val PLAY = "com.android.vending"
        fun niatRumah(): Intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val setelanRumah get() = Intent(Settings.ACTION_HOME_SETTINGS)
    }
}
