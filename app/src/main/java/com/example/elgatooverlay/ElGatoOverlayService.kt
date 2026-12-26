package com.example.elgatooverlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat

class ElGatoOverlayService : Service() {

    companion object {
        const val CHANNEL_ID = "el_gato_overlay_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.elgatooverlay.ACTION_START"
        const val ACTION_STOP = "com.example.elgatooverlay.ACTION_STOP"
        const val ACTION_PRESENT_GIFT = "com.example.elgatooverlay.ACTION_PRESENT_GIFT"

        const val FIVE_MINUTES_MS = 300_000L // 5 minutes
        const val TEN_SECONDS_MS = 10_000L  // 10 seconds
        const val FRAME_DELAY_MS = 30L     // ~33 FPS
    }

    private var windowManager: WindowManager? = null
    private var overlayView: ElGatoOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val handler = Handler(Looper.getMainLooper())

    private var screenWidth = 1080
    private var screenHeight = 1920
    private var catSpriteSizePx = 150
    private var currentX = 0
    private var currentY = 0
    private var dragStartX = 0
    private var dragStartY = 0
    private var isBeingDragged = false

    private var direction = 1 // 1 for right, -1 for left
    private var speed = 4     // pixels per frame

    private var isWalking = false
    private var isPresentingGift = false
    private var animTickCount = 0
    private var currentWalkFrame = 0
    private var currentHue = 0f // Rainbow RGB hue cycle

    private lateinit var walkRightFrames: List<Bitmap>
    private lateinit var walkLeftFrames: List<Bitmap>
    private lateinit var giftFrame: Bitmap

    private val animRunnable = object : Runnable {
        override fun run() {
            currentHue = (currentHue + 5f) % 360f

            val isOverlayActive = overlayView?.isAnyOverlayVisible() == true

            if (isOverlayActive) {
                val frameBitmap = if (isPresentingGift) giftFrame else (if (direction > 0) walkRightFrames[currentWalkFrame] else walkLeftFrames[currentWalkFrame])
                overlayView?.updateCatBitmap(frameBitmap, currentHue)
            } else if (isBeingDragged) {
                val frameBitmap = if (direction > 0) walkRightFrames[currentWalkFrame] else walkLeftFrames[currentWalkFrame]
                overlayView?.updateCatBitmap(frameBitmap, currentHue)
            } else if (isWalking) {
                stepMovement()
            }

            if (isWalking || isOverlayActive || isBeingDragged) {
                handler.postDelayed(this, FRAME_DELAY_MS)
            }
        }
    }

    private val giftTimerRunnable = Runnable {
        presentGift()
    }

    private val autoDismissGiftRunnable = Runnable {
        dismissGift()
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val metrics = resources.displayMetrics
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        catSpriteSizePx = (56 * metrics.density).toInt()

        walkRightFrames = ElGatoSprite.getWalkRightBitmaps(catSpriteSizePx)
        walkLeftFrames = ElGatoSprite.getWalkLeftBitmaps(catSpriteSizePx)
        giftFrame = ElGatoSprite.getGiftBitmap(catSpriteSizePx)

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())

        setupOverlayView()
        startRoaming()
        scheduleNextGiftTimer()
    }

    private fun setupOverlayView() {
        overlayView = ElGatoOverlayView(
            context = this,
            onCatClick = {
                presentGift()
            },
            onClose = {
                dismissGift()
            },
            onAppClick = { appInfo ->
                appInfo.launchIntent?.let { intent ->
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                }
                dismissGift()
            },
            onDragStart = {
                isBeingDragged = true
                dragStartX = currentX
                dragStartY = currentY
            },
            onDragMove = { dx, dy ->
                val maxX = (screenWidth - catSpriteSizePx).coerceAtLeast(0)
                val maxY = (screenHeight - catSpriteSizePx).coerceAtLeast(0)
                currentX = (dragStartX + dx).coerceIn(0, maxX)
                currentY = (dragStartY + dy).coerceIn(0, maxY)

                layoutParams?.x = currentX
                layoutParams?.y = currentY

                try {
                    windowManager?.updateViewLayout(overlayView, layoutParams)
                } catch (_: Exception) {
                }
            },
            onDragEnd = {
                isBeingDragged = false
                if (overlayView?.isAnyOverlayVisible() != true) {
                    stopRoaming()
                    startRoaming()
                }
            }
        )

        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = currentX
            y = currentY
        }

        windowManager?.addView(overlayView, layoutParams)
    }

    private fun startRoaming() {
        if (!isWalking) {
            isWalking = true
            handler.removeCallbacks(animRunnable)
            handler.post(animRunnable)
        }
    }

    private fun stopRoaming() {
        isWalking = false
        handler.removeCallbacks(animRunnable)
    }

    private fun stepMovement() {
        currentX += direction * speed

        val maxX = (screenWidth - catSpriteSizePx).coerceAtLeast(0)

        if (currentX >= maxX) {
            currentX = maxX
            direction = -1
        } else if (currentX <= 0) {
            currentX = 0
            direction = 1
        }

        animTickCount++
        if ((animTickCount % 10) == 0) {
            currentWalkFrame = (currentWalkFrame + 1) % 2
        }

        val frameBitmap = if (direction > 0) {
            walkRightFrames[currentWalkFrame]
        } else {
            walkLeftFrames[currentWalkFrame]
        }

        overlayView?.updateCatBitmap(frameBitmap, currentHue)

        layoutParams?.x = currentX
        layoutParams?.y = currentY

        try {
            windowManager?.updateViewLayout(overlayView, layoutParams)
        } catch (_: Exception) {
        }
    }

    fun presentGift() {
        if (isPresentingGift) return
        stopRoaming()
        isPresentingGift = true

        handler.removeCallbacks(autoDismissGiftRunnable)

        val recentApp = UsageStatsHelper.getMostRecentApp(this)
        if (recentApp != null) {
            overlayView?.updateCatBitmap(giftFrame, currentHue)
            overlayView?.showGift(recentApp)

            try {
                windowManager?.updateViewLayout(overlayView, layoutParams)
            } catch (_: Exception) {
            }

            handler.removeCallbacks(animRunnable)
            handler.post(animRunnable)

            handler.postDelayed(autoDismissGiftRunnable, TEN_SECONDS_MS)
        } else {
            isPresentingGift = false
            startRoaming()
        }
    }

    fun dismissGift() {
        isPresentingGift = false

        handler.removeCallbacks(autoDismissGiftRunnable)
        overlayView?.hideAllOverlays()

        // Restart the 5-minute timer loop
        scheduleNextGiftTimer()

        // Resume walking animation loop
        stopRoaming()
        startRoaming()
    }

    private fun scheduleNextGiftTimer() {
        handler.removeCallbacks(giftTimerRunnable)
        handler.postDelayed(giftTimerRunnable, FIVE_MINUTES_MS)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PRESENT_GIFT -> {
                presentGift()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRoaming()
        handler.removeCallbacks(giftTimerRunnable)
        handler.removeCallbacks(autoDismissGiftRunnable)

        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "El Gato Overlay Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps El Gato roaming on top of your screen!"
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val openMainIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openMainIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("El Gato is Roaming 🐾")
            .setContentText("Walking on your top bar & presenting recent app gifts!")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
