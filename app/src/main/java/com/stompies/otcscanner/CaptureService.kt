package com.stompies.otcscanner

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder

class CaptureService : Service() {

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null

    private var frameCount = 0

    private val channelId = "otc_capture"

    override fun onCreate() {
        super.onCreate()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "OTC screen capture",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        val notification = createNotification("Starting screen capture")

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                1,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(1, notification)
        }

        val resultCode = intent?.getIntExtra("resultCode", 0) ?: 0

        val data: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra("data", Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra("data")
        }

        if (data != null && projection == null) {
            startCapture(resultCode, data)
        }

        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: Intent) {

        val manager = getSystemService(
            MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        projection = manager.getMediaProjection(resultCode, data)

        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels
        val density = resources.displayMetrics.densityDpi

        captureThread = HandlerThread("OTC-Capture").apply {
            start()
        }

        val handler = Handler(captureThread!!.looper)

        imageReader = ImageReader.newInstance(
            width,
            height,
            PixelFormat.RGBA_8888,
            2
        )

        imageReader?.setOnImageAvailableListener({ reader ->

            val image = reader.acquireLatestImage()

            if (image != null) {
                try {
                    frameCount++

                    val plane = image.planes[0]
                    val buffer = plane.buffer

                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride

                    val greenPixels = intArrayOf(0)
                    val redPixels = intArrayOf(0)

                    // Initial test region.
                    val startX = (width * 0.04).toInt()
                    val endX = (width * 0.60).toInt()
                    val startY = (height * 0.82).toInt()
                    val endY = (height * 0.92).toInt
                    (val startX = (width * 0.40).toInt()
val endX = (width * 0.72).toInt()
val startY = (height * 0.82).toInt()
val endY = (height * 0.94).toInt()

                    for (y in startY until endY step 3) {
                        for (x in startX until endX step 3) {

                            val index =
                                y * rowStride + x * pixelStride

                            val r = buffer.get(index).toInt() and 0xFF
                            val g = buffer.get(index + 1).toInt() and 0xFF
                            val b = buffer.get(index + 2).toInt() and 0xFF

                            if (g > r * 1.25 &&
                                g > b * 1.1 &&
                                g > 40
                            ) {
                                greenPixels[0]++
                            }

                            if (r > g * 1.25 &&
                                r > b * 1.15 &&
                                r > 40
                            ) {
                                redPixels[0]++
                            }
                        }
                    }

                    if (frameCount % 30 == 0) {
                        updateNotification(
                            "Frames: $frameCount | " +
                            "Green: ${greenPixels[0]} | " +
                            "Red: ${redPixels[0]}"
                        )
                    }

                } finally {
                    image.close()
                }
            }

        }, handler)

        projection?.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    stopCapture()
                    stopSelf()
                }
            },
            handler
        )

        virtualDisplay = projection?.createVirtualDisplay(
            "OTC Scanner Display",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            handler
        )

        updateNotification("Screen capture active")
    }

    private fun createNotification(message: String): Notification {

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("Pocket Option OTC Scanner")
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Pocket Option OTC Scanner")
                .setContentText(message)
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        }
    }

    private fun updateNotification(message: String) {
        val manager = getSystemService(
            NotificationManager::class.java
        )

        manager.notify(1, createNotification(message))
    }

    private fun stopCapture() {

        virtualDisplay?.release()
        virtualDisplay = null

        imageReader?.close()
        imageReader = null

        captureThread?.quitSafely()
        captureThread = null

        projection = null
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
