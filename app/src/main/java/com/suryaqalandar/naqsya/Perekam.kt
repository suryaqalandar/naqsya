package com.suryaqalandar.naqsya

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import java.io.File

/** Rekaman hanya disimpan di HP ini dan ditimpa oleh rekaman berikutnya. */
class Perekam(private val c: Context) {
    private val berkas = File(c.filesDir, "bacaan.m4a")
    private var rekam: MediaRecorder? = null
    private var putar: MediaPlayer? = null
    private var mulaiPada = 0L

    val ada get() = berkas.length() > 0

    fun mulai(): Boolean = try {
        hentikanPutar()
        @Suppress("DEPRECATION")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else MediaRecorder()
        rekam = r
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioEncodingBitRate(64_000); r.setAudioSamplingRate(44_100)
        r.setMaxDuration(10 * 60 * 1000)
        r.setOutputFile(berkas.path); r.prepare(); r.start()
        mulaiPada = SystemClock.elapsedRealtime(); true
    } catch (e: Exception) { rekam?.release(); rekam = null; false }

    /** Mengembalikan lama rekaman dalam detik; 0 bila gagal. */
    fun selesai(): Int {
        val r = rekam ?: return 0
        rekam = null
        return try { r.stop(); ((SystemClock.elapsedRealtime() - mulaiPada) / 1000).toInt() }
        catch (e: RuntimeException) { berkas.delete(); 0 } finally { r.release() }
    }

    fun putar(saatSelesai: () -> Unit): Boolean = try {
        hentikanPutar()
        putar = MediaPlayer().apply {
            setDataSource(berkas.path); setOnCompletionListener { saatSelesai() }; prepare(); start()
        }
        true
    } catch (e: Exception) { false }

    fun hentikanPutar() { putar?.release(); putar = null }
    fun lepas() { selesai(); hentikanPutar() }
}
