package com.suryaqalandar.naqsya

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

/** Tampil saat game mencoba membuka Play Store. Menutupnya mengembalikan anak ke game. */
class PintuTerkunciActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); enableEdgeToEdge()
        setContent { LayarPintu { finish() } }
    }
}
