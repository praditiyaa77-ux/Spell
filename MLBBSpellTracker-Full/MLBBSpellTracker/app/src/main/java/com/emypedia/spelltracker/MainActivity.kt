package com.emypedia.spelltracker

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import android.media.projection.MediaProjectionManager
import android.graphics.Color

class MainActivity : Activity() {
    private val captureRequest = 4102
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 36, 28, 24); setBackgroundColor(Color.rgb(16,17,26)) }
        fun label(text: String, size: Float, color: Int = Color.WHITE) = TextView(this).apply { this.text=text; textSize=size; setTextColor(color); setPadding(0,10,0,10) }
        root.addView(label("MLBB SPELL TRACKER", 24f))
        root.addView(label("Floating cooldown tracker • 12 Battle Spells", 14f, Color.LTGRAY))
        root.addView(label("Pilih mode cooldown default", 16f))
        val mode = Spinner(this)
        val modes = listOf("Standard", "Pull Yourself Together")
        mode.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, modes)
        root.addView(mode)
        root.addView(label("Pengurangan talent (%)", 14f, Color.LTGRAY))
        val percent = EditText(this).apply { setText("15"); inputType=2; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY); hint="15" }
        root.addView(percent)
        root.addView(label("Mode talent diterapkan ke spell yang dipilih di overlay. Nilai dasar cooldown perlu disesuaikan jika ada perubahan patch MLBB.", 13f, Color.LTGRAY))
        val start = Button(this).apply { text="AKTIFKAN FLOATING OVERLAY" }
        root.addView(start)
        val detect = Button(this).apply { text="AKTIFKAN DETEKSI OTOMATIS (BETA)" }
        root.addView(detect)
        val stop = Button(this).apply { text="MATIKAN OVERLAY & DETEKSI" }
        root.addView(stop)
        root.addView(label("Cara pakai: buka overlay di atas MLBB, pilih spell yang terlihat dipakai lawan, lalu timer dimulai. Maksimal 5 timer aktif bersamaan.", 14f, Color.LTGRAY))
        setContentView(root)
        start.setOnClickListener {
            val p = percent.text.toString().toIntOrNull()?.coerceIn(0,80) ?: 15
            getSharedPreferences("settings", MODE_PRIVATE).edit().putBoolean("talent", mode.selectedItemPosition == 1).putInt("reduction", p).apply()
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else {
                startForegroundService(Intent(this, OverlayService::class.java))
                Toast.makeText(this, "Overlay aktif. Buka Mobile Legends.", Toast.LENGTH_SHORT).show()
            }
        }
        detect.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                Toast.makeText(this, "Izinkan overlay, lalu tekan deteksi otomatis lagi.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            startActivityForResult(manager.createScreenCaptureIntent(), captureRequest)
        }
        stop.setOnClickListener {
            stopService(Intent(this, ScreenCaptureService::class.java))
            stopService(Intent(this, OverlayService::class.java))
        }
    }

    @Deprecated("Uses the platform screen-capture consent flow")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, OverlayService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
            val capture = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra("resultCode", resultCode)
                putExtra("projectionData", data)
            }
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(capture) else startService(capture)
            Toast.makeText(this, "Deteksi beta aktif. Cocokkan template spell terlebih dahulu.", Toast.LENGTH_LONG).show()
        } else if (requestCode == captureRequest) {
            Toast.makeText(this, "Izin screen capture tidak diberikan.", Toast.LENGTH_SHORT).show()
        }
    }
}
