package com.example.elgatooverlay

import android.content.Intent
import android.graphics.Color
import android.graphics.PorterDuff
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvOverlayStatus: TextView
    private lateinit var tvUsageStatus: TextView
    private lateinit var btnOverlayPermission: Button
    private lateinit var btnUsagePermission: Button
    private lateinit var btnToggleOverlay: Button
    private lateinit var btnTestGift: Button
    private lateinit var ivElGatoPreview: ImageView

    private var isServiceRunning = false
    private var previewHue = 0f
    private val handler = Handler(Looper.getMainLooper())

    private val previewRainbowRunnable = object : Runnable {
        override fun run() {
            previewHue = (previewHue + 5f) % 360f
            val color = Color.HSVToColor(floatArrayOf(previewHue, 1.0f, 1.0f))
            ivElGatoPreview.setColorFilter(color, PorterDuff.Mode.MULTIPLY)
            handler.postDelayed(this, 30L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvOverlayStatus = findViewById(R.id.tvOverlayStatus)
        tvUsageStatus = findViewById(R.id.tvUsageStatus)
        btnOverlayPermission = findViewById(R.id.btnOverlayPermission)
        btnUsagePermission = findViewById(R.id.btnUsagePermission)
        btnToggleOverlay = findViewById(R.id.btnToggleOverlay)
        btnTestGift = findViewById(R.id.btnTestGift)
        ivElGatoPreview = findViewById(R.id.ivElGatoPreview)

        val density = resources.displayMetrics.density
        val previewSizePx = (96 * density).toInt()
        val giftPreview = ElGatoSprite.getGiftBitmap(previewSizePx)
        ivElGatoPreview.setImageBitmap(giftPreview)

        handler.post(previewRainbowRunnable)

        btnOverlayPermission.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        btnUsagePermission.setOnClickListener {
            if (!UsageStatsHelper.hasUsagePermission(this)) {
                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                startActivity(intent)
            }
        }

        btnToggleOverlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Please grant Display Over Apps permission first!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (isServiceRunning) {
                stopOverlayService()
            } else {
                startOverlayService()
            }
        }

        btnTestGift.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Please grant Display Over Apps permission first!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!isServiceRunning) {
                startOverlayService()
            }
            val intent = Intent(this, ElGatoOverlayService::class.java).apply {
                action = ElGatoOverlayService.ACTION_PRESENT_GIFT
            }
            startService(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatuses()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(previewRainbowRunnable)
    }

    private fun updatePermissionStatuses() {
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasUsage = UsageStatsHelper.hasUsagePermission(this)

        if (hasOverlay) {
            tvOverlayStatus.text = "Status: Granted ✓"
            tvOverlayStatus.setTextColor(0xFF4CAF50.toInt())
            btnOverlayPermission.isEnabled = false
            btnOverlayPermission.text = "Granted"
        } else {
            tvOverlayStatus.text = "Status: Not Granted ✗"
            tvOverlayStatus.setTextColor(0xFFF44336.toInt())
            btnOverlayPermission.isEnabled = true
            btnOverlayPermission.text = "Grant"
        }

        if (hasUsage) {
            tvUsageStatus.text = "Status: Granted ✓"
            tvUsageStatus.setTextColor(0xFF4CAF50.toInt())
            btnUsagePermission.isEnabled = false
            btnUsagePermission.text = "Granted"
        } else {
            tvUsageStatus.text = "Status: Not Granted (Default app icon will be used)"
            tvUsageStatus.setTextColor(0xFFFF9800.toInt())
            btnUsagePermission.isEnabled = true
            btnUsagePermission.text = "Grant"
        }
    }

    private fun startOverlayService() {
        val intent = Intent(this, ElGatoOverlayService::class.java).apply {
            action = ElGatoOverlayService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        isServiceRunning = true
        btnToggleOverlay.text = "🛑 Stop El Gato Overlay"
        btnToggleOverlay.setBackgroundColor(0xFFF44336.toInt())
    }

    private fun stopOverlayService() {
        val intent = Intent(this, ElGatoOverlayService::class.java).apply {
            action = ElGatoOverlayService.ACTION_STOP
        }
        startService(intent)
        isServiceRunning = false
        btnToggleOverlay.text = "🐾 Start El Gato Overlay"
        btnToggleOverlay.setBackgroundColor(0xFF4CAF50.toInt())
    }
}
