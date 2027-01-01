package com.nj.kingdomai

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.File
import java.io.FileOutputStream

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastSavedAt = 0L
    @Volatile private var lastOcrStartedAt = 0L
    @Volatile private var ocrRunning = false
    private val hudStateTracker = HudStateTracker()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopCapture()
            stopSelf()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val permissionData = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_DATA)
        }
        if (resultCode != Activity.RESULT_OK || permissionData == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        clearFrameHistory()
        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, permissionData)
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            val width = metrics.widthPixels.coerceAtLeast(1)
            val height = metrics.heightPixels.coerceAtLeast(1)
            val density = metrics.densityDpi

            imageReader = ImageReader.newInstance(width, height, android.graphics.PixelFormat.RGBA_8888, 2)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    stopCapture()
                    stopSelf()
                }
            }, mainHandler)

            virtualDisplay = projection?.createVirtualDisplay(
                "NJKingdomAIScreen",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                mainHandler
            )

            imageReader?.setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                saveFrame(image)
            }, mainHandler)

            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean("active", true)
                .apply()
        } catch (error: Exception) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean("active", false)
                .putString("error", error.message ?: "Capture could not start")
                .apply()
            stopCapture()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun saveFrame(image: Image) {
        try {
            val now = System.currentTimeMillis()
            if (now - lastSavedAt < 900L) return
            val plane = image.planes[0]
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width
            val paddedWidth = image.width + rowPadding / pixelStride
            val padded = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
            padded.copyPixelsFromBuffer(plane.buffer)
            val frame = Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
            val target = File(cacheDir, FRAME_FILE)
            val previous = File(cacheDir, PREVIOUS_FRAME_FILE)
            for (index in 10 downTo 3) {
                val source = if (index == 3) previous else File(cacheDir, historyFile(index - 1))
                val destination = File(cacheDir, historyFile(index))
                if (source.exists() && source.length() > 0L) {
                    source.copyTo(destination, overwrite = true)
                }
            }
            if (target.exists() && target.length() > 0L) target.copyTo(previous, overwrite = true)
            FileOutputStream(target).use { frame.compress(Bitmap.CompressFormat.JPEG, 72, it) }
            padded.recycle()
            frame.recycle()
            lastSavedAt = now
            if (now - lastOcrStartedAt >= OCR_INTERVAL_MS && !ocrRunning) {
                lastOcrStartedAt = now
                runAutomaticOcr(target)
            }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putLong("captured_at", now)
                .putInt("frame_width", image.width)
                .putInt("frame_height", image.height)
                .apply()
        } catch (_: Exception) {
            // A dropped preview frame is non-fatal; the next frame can replace it.
        } finally {
            image.close()
        }
    }


    /**
     * Periodically reads the latest captured frame while the capture service is active.
     * OCR output is stored locally as evidence only; it never dispatches gestures.
     */
    private fun runAutomaticOcr(frameFile: File) {
        ocrRunning = true
        Thread {
            val bitmap = try {
                BitmapFactory.decodeFile(frameFile.absolutePath)
                    ?: throw IllegalStateException("Captured frame could not be decoded")
            } catch (error: Exception) {
                ocrRunning = false
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString("last_ocr_report", "Automatic OCR unavailable: ${error.message ?: "decode failed"}")
                    .putLong("last_ocr_at", System.currentTimeMillis())
                    .apply()
                return@Thread
            }
            try {
                GameTextAnalyzer.recognize(
                    bitmap,
                    onSuccess = { report ->
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .putString("last_ocr_report", report.asText() + "\\n\\n" + hudStateTracker.observe(report))
                            .putLong("last_ocr_at", System.currentTimeMillis())
                            .apply()
                        if (!bitmap.isRecycled) bitmap.recycle()
                        ocrRunning = false
                    },
                    onFailure = { error ->
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                            .putString("last_ocr_report", "Automatic OCR failed: ${error.message ?: "unknown error"}")
                            .putLong("last_ocr_at", System.currentTimeMillis())
                            .apply()
                        if (!bitmap.isRecycled) bitmap.recycle()
                        ocrRunning = false
                    }
                )
            } catch (error: Exception) {
                if (!bitmap.isRecycled) bitmap.recycle()
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString("last_ocr_report", "Automatic OCR failed: ${error.message ?: "unknown error"}")
                    .putLong("last_ocr_at", System.currentTimeMillis())
                    .apply()
                ocrRunning = false
            }
        }.start()
    }

    private fun clearFrameHistory() {
        File(cacheDir, FRAME_FILE).delete()
        File(cacheDir, PREVIOUS_FRAME_FILE).delete()
        for (index in 3..10) File(cacheDir, historyFile(index)).delete()
    }

    private fun buildNotification(): Notification {
        val channelId = "nj_screen_capture"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId, "NJ Kingdom AI screen capture", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val stopIntent = Intent(this, ScreenCaptureService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this, 91, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("NJ Kingdom AI is capturing")
            .setContentText("Screen observation is active. Tap Stop to end capture.")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Stop", stopPending).build())
            .build()
    }

    private fun stopCapture() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("active", false).apply()
        imageReader?.setOnImageAvailableListener(null, null)
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        projection?.stop()
        projection = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }

    companion object {
        const val PREFS = "nj_capture_state"
        const val FRAME_FILE = "latest_capture.jpg"
        const val PREVIOUS_FRAME_FILE = "previous_capture.jpg"
        fun historyFile(index: Int) = "capture_history_${index}.jpg"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "permission_data"
        const val ACTION_STOP = "com.nj.kingdomai.STOP_CAPTURE"
        private const val NOTIFICATION_ID = 301
        private const val OCR_INTERVAL_MS = 5000L
    }
}
