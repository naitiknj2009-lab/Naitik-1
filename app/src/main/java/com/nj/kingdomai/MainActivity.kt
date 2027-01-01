package com.nj.kingdomai

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.io.File

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var accessibilityStatus: TextView
    private lateinit var policyStatus: TextView
    private lateinit var analysisResult: TextView
    private lateinit var preview: ImageView
    private val handler = Handler(Looper.getMainLooper())
    private var lastPreviewTimestamp = 0L
    private var lastDisplayedOcrTimestamp = 0L

    private val refresh = object : Runnable {
        override fun run() {
            val prefs = getSharedPreferences(ScreenCaptureService.PREFS, MODE_PRIVATE)
            val active = prefs.getBoolean("active", false)
            val capturedAt = prefs.getLong("captured_at", 0L)
            status.text = if (active) {
                if (capturedAt > 0L) "Capture active • latest frame received" else "Capture active • waiting for first frame"
            } else {
                "Screen capture stopped"
            }
            accessibilityStatus.text = if (ActionBridge.isConnected()) {
                ActionBridge.lastStatus
            } else {
                "Accessibility bridge disconnected • enable it in Android Settings"
            }
            val capturePrefs = getSharedPreferences(ScreenCaptureService.PREFS, MODE_PRIVATE)
            val ocrAt = capturePrefs.getLong("last_ocr_at", 0L)
            if (ocrAt > lastDisplayedOcrTimestamp) {
                analysisResult.text = capturePrefs.getString("last_ocr_report", "Automatic OCR is waiting for a frame.")
                lastDisplayedOcrTimestamp = ocrAt
            }
            if (capturedAt > lastPreviewTimestamp) {
                val file = File(cacheDir, ScreenCaptureService.FRAME_FILE)
                if (file.exists()) {
                    val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                    preview.setImageBitmap(BitmapFactory.decodeFile(file.absolutePath, options))
                    lastPreviewTimestamp = capturedAt
                }
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
            setBackgroundColor(Color.rgb(9, 14, 27))
        }

        fun heading(value: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(5), 0, dp(5))
            }

        fun action(parent: LinearLayout, value: String, primary: Boolean = false, onClick: () -> Unit) {
            val control = Button(this).apply {
                text = value
                isAllCaps = false
                textSize = 14f
                setTextColor(Color.WHITE)
                background = rounded(if (primary) Color.rgb(39, 112, 225) else Color.rgb(35, 48, 70), 14)
                setPadding(dp(12), dp(5), dp(12), dp(5))
                minHeight = dp(48)
                setOnClickListener { onClick() }
            }
            parent.addView(control, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(7) })
        }

        fun panel(title: String, subtitle: String): LinearLayout {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(13), dp(16), dp(16))
                background = rounded(Color.rgb(20, 29, 47), 20)
            }
            card.addView(heading(title, 17f, Color.WHITE, true))
            if (subtitle.isNotBlank()) card.addView(heading(subtitle, 12f, Color.rgb(166, 181, 204)))
            page.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) })
            return card
        }

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = rounded(Color.rgb(23, 61, 111), 24)
        }
        hero.addView(heading("NJ KINGDOM AI", 25f, Color.WHITE, true))
        hero.addView(heading("GAME OBSERVATION • OFFLINE INTELLIGENCE", 10f, Color.rgb(190, 219, 255), true))
        hero.addView(heading("Capture. Recognise. Learn. Stay in control.", 14f, Color.WHITE))
        hero.addView(heading("VERSION 0.10.0  •  PPO POLICY IMPORT FOUNDATION", 11f, Color.rgb(190, 219, 255), true))
        page.addView(hero)

        val policyCard = panel("Policy & learning", "Import the locally trained simulator policy.")
        policyStatus = heading("Policy: not imported", 13f, Color.rgb(194, 208, 228))
        policyCard.addView(policyStatus)
        action(policyCard, "Import policy JSON") { choosePolicyFile() }

        val captureCard = panel("Screen observation", "Your screen is analysed on this device after permission is granted.")
        status = heading("Screen capture stopped", 13f, Color.rgb(255, 205, 125))
        captureCard.addView(status)
        action(captureCard, "Start screen capture", true) { requestScreenCapture() }
        action(captureCard, "Stop screen capture") { stopScreenCapture() }
        preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.rgb(11, 18, 31))
            contentDescription = "Latest user-authorized screen capture preview"
        }
        captureCard.addView(preview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(250)
        ).apply { topMargin = dp(12) })

        val analysisCard = panel("Visual intelligence", "Offline OCR for upper coins/lives, bottom tower prices, speed controls and frame tracking.")
        analysisResult = heading("No analysis run yet.", 12f, Color.rgb(218, 228, 242))
        analysisResult.gravity = Gravity.START
        analysisResult.setPadding(0, dp(10), 0, dp(10))
        action(analysisCard, "Read game text now", true) { readGameText() }
        action(analysisCard, "Label objects in latest frame") { openAnnotation() }
        action(analysisCard, "Analyse latest frame") { analyzeLatestFrame() }
        action(analysisCard, "Compare last two frames") { compareRecentFrames() }
        action(analysisCard, "Track last ten frames") { trackRecentFrames() }
        analysisCard.addView(analysisResult)

        val controlCard = panel("Safety controls", "PPO inference is separate from live control. Automatic game actions remain disabled until real-game perception is validated.")
        accessibilityStatus = heading("Accessibility bridge disconnected", 13f, Color.rgb(255, 205, 125))
        controlCard.addView(accessibilityStatus)
        action(controlCard, "Enable accessibility bridge") { openAccessibilitySettings() }
        action(controlCard, "Emergency stop / disarm") {
            ActionBridge.disarm("Emergency stop • gesture bridge disarmed")
            accessibilityStatus.text = ActionBridge.lastStatus
        }

        val privacy = heading(
            """PRIVACY & LIMITATIONS
Frames are analysed locally. OCR and visual matches are evidence, not verified game state. This version does not autonomously play or tap the game.""",
            11f, Color.rgb(137, 153, 178)
        )
        privacy.setPadding(dp(4), dp(15), dp(4), dp(8))
        page.addView(privacy)

        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(page)
            setBackgroundColor(Color.rgb(9, 14, 27))
        })
        refreshPolicyStatus()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Int) =
        android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
        }

    private fun openAnnotation() {
        val frame = File(cacheDir, ScreenCaptureService.FRAME_FILE)
        if (!frame.exists()) {
            analysisResult.text = "No captured frame is available. Start screen capture and wait for a frame."
            return
        }
        startActivity(Intent(this, AnnotationActivity::class.java).putExtra(AnnotationActivity.EXTRA_FRAME_PATH, frame.absolutePath))
    }

    private fun choosePolicyFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, REQUEST_POLICY)
    }

    @Deprecated("Uses the platform document picker result callback for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_POLICY && resultCode == RESULT_OK) {
            data?.data?.let { importPolicy(it) }
        }
        if (requestCode == REQUEST_CAPTURE && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(ScreenCaptureService.EXTRA_DATA, data)
            }
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
        }
    }

    private fun importPolicy(uri: Uri) {
        try {
            val jsonText = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("Could not read the selected file")
            val json = JSONObject(jsonText)
            when (json.optString("format")) {
                "nj-kingdom-policy-v1" -> require(json.optJSONObject("q_table") != null) {
                    "The Q-learning policy has no Q-table."
                }
                "nj-kingdom-ppo-v1" -> PpoPolicy.fromJson(json)
                else -> throw IllegalArgumentException("Unsupported NJ Kingdom policy format.")
            }
            val evaluation = json.optJSONObject("evaluation")
            require(evaluation != null && evaluation.optInt("episodes", 0) > 0) {
                "The policy evaluation details are missing."
            }
            File(filesDir, POLICY_FILE).writeText(jsonText)
            refreshPolicyStatus()
        } catch (error: Exception) {
            policyStatus.text = "Policy import failed: ${error.message ?: "invalid file"}"
        }
    }

    private fun refreshPolicyStatus() {
        val file = File(filesDir, POLICY_FILE)
        policyStatus.text = if (file.exists()) {
            try {
                val json = JSONObject(file.readText())
                if (json.optString("format") == "nj-kingdom-ppo-v1") {
                    "PPO actor imported • ${json.optInt("episodes_trained")} training steps • simulator only • live control disabled"
                } else {
                    "Q-learning policy loaded • ${json.optInt("episodes")} training episodes • simulator only"
                }
            } catch (_: Exception) {
                "Policy file exists but could not be read"
            }
        } else {
            "Policy: not imported"
        }
    }

    private fun readGameText() {
        val frame = File(cacheDir, ScreenCaptureService.FRAME_FILE)
        if (!frame.exists()) {
            analysisResult.text = "No captured frame is available. Start screen capture and wait for a frame."
            return
        }
        analysisResult.text = "Reading visible text with the bundled on-device OCR model…"
        Thread {
            val bitmap = try {
                BitmapFactory.decodeFile(frame.absolutePath)
                    ?: throw IllegalStateException("Captured image could not be decoded")
            } catch (error: Exception) {
                runOnUiThread { analysisResult.text = "OCR could not start: ${error.message ?: "unknown error"}" }
                return@Thread
            }
            runOnUiThread {
                try {
                    GameTextAnalyzer.recognize(
                        bitmap,
                        onSuccess = { report ->
                            analysisResult.text = report.asText()
                            if (!bitmap.isRecycled) bitmap.recycle()
                        },
                        onFailure = { error ->
                            analysisResult.text = "On-device OCR failed: ${error.message ?: "unknown error"}"
                            if (!bitmap.isRecycled) bitmap.recycle()
                        }
                    )
                } catch (error: Exception) {
                    analysisResult.text = "OCR could not run: ${error.message ?: "unknown error"}"
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
            }
        }.start()
    }

    private fun analyzeLatestFrame() {
        val frame = File(cacheDir, ScreenCaptureService.FRAME_FILE)
        if (!frame.exists()) {
            analysisResult.text = "No captured frame is available. Start screen capture and wait for a frame."
            return
        }
        analysisResult.text = "Analysing frame locally…"
        Thread {
            val resultText = try {
                val bitmap = BitmapFactory.decodeFile(frame.absolutePath)
                    ?: throw IllegalStateException("Captured image could not be decoded")
                try {
                    ScreenAnalyzer.analyze(bitmap).asText()
                } finally {
                    bitmap.recycle()
                }
            } catch (error: Exception) {
                "Analysis failed: ${error.message ?: "unknown error"}"
            }
            runOnUiThread { analysisResult.text = resultText }
        }.start()
    }

    private fun compareRecentFrames() {
        val previousFile = File(cacheDir, ScreenCaptureService.PREVIOUS_FRAME_FILE)
        val currentFile = File(cacheDir, ScreenCaptureService.FRAME_FILE)
        if (!previousFile.exists() || !currentFile.exists()) {
            analysisResult.text = "Two captured frames are needed. Keep screen capture running for at least two capture intervals, then try again."
            return
        }
        analysisResult.text = "Comparing consecutive frames locally…"
        Thread {
            val resultText = try {
                val previous = BitmapFactory.decodeFile(previousFile.absolutePath)
                    ?: throw IllegalStateException("Previous frame could not be decoded")
                val current = BitmapFactory.decodeFile(currentFile.absolutePath)
                    ?: throw IllegalStateException("Latest frame could not be decoded")
                try {
                    MotionAnalyzer.compare(previous, current).asText()
                } finally {
                    previous.recycle()
                    current.recycle()
                }
            } catch (error: Exception) {
                "Frame comparison failed: ${error.message ?: "unknown error"}"
            }
            runOnUiThread { analysisResult.text = resultText }
        }.start()
    }

    private fun trackRecentFrames() {
        val files = listOf(
            File(cacheDir, ScreenCaptureService.historyFile(10)),
            File(cacheDir, ScreenCaptureService.historyFile(9)),
            File(cacheDir, ScreenCaptureService.historyFile(8)),
            File(cacheDir, ScreenCaptureService.historyFile(7)),
            File(cacheDir, ScreenCaptureService.historyFile(6)),
            File(cacheDir, ScreenCaptureService.historyFile(5)),
            File(cacheDir, ScreenCaptureService.historyFile(4)),
            File(cacheDir, ScreenCaptureService.historyFile(3)),
            File(cacheDir, ScreenCaptureService.PREVIOUS_FRAME_FILE),
            File(cacheDir, ScreenCaptureService.FRAME_FILE)
        )
        if (files.any { !it.exists() || it.length() == 0L }) {
            analysisResult.text = "Ten frames are not ready yet. Keep screen capture running for at least ten capture intervals, then try again."
            return
        }
        analysisResult.text = "Tracking changed-region patterns across ten frames locally…"
        Thread {
            val bitmaps = mutableListOf<android.graphics.Bitmap>()
            val resultText = try {
                val options = BitmapFactory.Options().apply { inSampleSize = 4 }
                files.forEach { file ->
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
                        ?: throw IllegalStateException("A stored frame could not be decoded")
                    bitmaps.add(bitmap)
                }
                MotionAnalyzer.compareSequence(bitmaps).asText()
            } catch (error: Exception) {
                "Multi-frame tracking failed: ${error.message ?: "unknown error"}"
            } finally {
                bitmaps.forEach { if (!it.isRecycled) it.recycle() }
            }
            runOnUiThread { analysisResult.text = resultText }
        }.start()
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE)
    }

    private fun stopScreenCapture() {
        stopService(Intent(this, ScreenCaptureService::class.java))
        status.text = "Stopping screen capture…"
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacks(refresh)
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_POLICY = 301
        private const val REQUEST_CAPTURE = 302
        private const val POLICY_FILE = "nj_kingdom_policy.json"
    }
}
