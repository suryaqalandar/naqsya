package com.suryaqalandar.naqsya

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip

/** Bunyi-bunyi pendek Naqsya. Semuanya dibuat dari hitungan oleh alat/buat_bunyi.py, bukan rekaman orang lain. */
@SuppressLint("StaticFieldLeak")  // hanya menyimpan applicationContext
object Suara {
    private val BERKAS = mapOf(
        "ketuk" to R.raw.bunyi_ketuk, "benar" to R.raw.bunyi_benar, "belum" to R.raw.bunyi_belum, "kertas" to R.raw.bunyi_kertas,
        "gores" to R.raw.bunyi_gores, "bintang" to R.raw.bunyi_bintang, "waktu" to R.raw.bunyi_waktu,
        "hitung0" to R.raw.bunyi_hitung0, "hitung1" to R.raw.bunyi_hitung1, "hitung2" to R.raw.bunyi_hitung2, "hitung3" to R.raw.bunyi_hitung3, "hitung4" to R.raw.bunyi_hitung4,
        "hitung5" to R.raw.bunyi_hitung5, "hitung6" to R.raw.bunyi_hitung6, "hitung7" to R.raw.bunyi_hitung7, "hitung8" to R.raw.bunyi_hitung8, "hitung9" to R.raw.bunyi_hitung9,
    )
    private var app: Context? = null
    private var kolam: SoundPool? = null
    private var nomor = emptyMap<String, Int>()
    /** Bunyi terakhir yang diizinkan berbunyi, untuk pengujian. */
    @Volatile var terakhir: String? = null

    /** Dipanggil sekali; bunyinya dimuat lebih dulu supaya tidak terlambat saat dibutuhkan. */
    @Synchronized fun siapkan(c: Context) {
        if (app != null) return
        val a = c.applicationContext; app = a
        val k = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
        kolam = k; nomor = BERKAS.mapValues { k.load(a, it.value, 1) }
    }

    /** Seperti game, kerasnya mengikuti volume media, juga saat HP dalam mode senyap. */
    fun volumeNol(c: Context) = c.getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_MUSIC) == 0
    private fun menelepon(c: Context) = c.getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL

    fun main(nama: String) {
        val a = app ?: return; val n = nomor[nama] ?: return
        if (!Naqsya.atur.suara || menelepon(a)) return
        terakhir = nama; kolam?.play(n, 1f, 1f, 1, 0, 1f)
    }
}

/** Benar di layar anak yang boleh berbunyi. Bacaan (jilid, surat, doa, dzikir) dan layar orang tua selalu hening. */
val Berbunyi = staticCompositionLocalOf { false }

/** Tombol yang mengecil saat ditekan dan memantul kembali. Bunyinya mengikuti [Berbunyi]. Dipasang sebelum latar. */
@Composable
fun Modifier.tekan(bentuk: Shape, bunyi: String = "ketuk", tekan: () -> Unit): Modifier {
    val sumber = remember { MutableInteractionSource() }; val ditekan by sumber.collectIsPressedAsState(); val bunyikan = Berbunyi.current
    val besar by animateFloatAsState(if (ditekan) .95f else 1f, if (ditekan) spring(stiffness = Spring.StiffnessHigh) else spring(.42f, 520f), label = "pantul")
    return graphicsLayer { scaleX = besar; scaleY = besar }.clip(bentuk)
        .clickable(sumber, LocalIndication.current, role = Role.Button) { if (bunyikan) Suara.main(bunyi); tekan() }
}
