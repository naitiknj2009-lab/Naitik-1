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

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(12, 18, 32))
        }

        fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                gravity = Gravity.CENTER
                setPadding(8, 10, 8, 10)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

        fun button(value: String, action: () -> Unit) =
            Button(this).apply {
                text = value
                setOnClickListener { action() }
            }

        root.addView(label("NJ KINGDOM AI", 27f, Color.WHITE, true))
        root.addView(label("VERSION 0.9.0 • DATASET ANNOTATION", 12f, Color.rgb(80, 210, 160), true))
        root.addView(label(
            "Capture the screen, read visible game text offline, and inspect visual changes.",
            14f, Color.LTGRAY
        ))

        policyStatus = label("Policy: not imported", 14f, Color.WHITE)
        root.addView(policyStatus)
        root.addView(button("IMPORT POLICY JSON") { choosePolicyFile() })

        root.addView(label("AUTOMATION CONTROL", 17f, Color.WHITE, true))
        accessibilityStatus = label("Accessibility bridge not connected", 14f, Color.rgb(255, 210, 120))
        root.addView(accessibilityStatus)
        root.addView(button("ENABLE ACCESSIBILITY BRIDGE") { openAccessibilitySettings() })
        root.addView(button("EMERGENCY STOP / DISARM") {
            ActionBridge.disarm("Emergency stop • gesture bridge disarmed")
            accessibilityStatus.text = ActionBridge.lastStatus
        })
        root.addView(label(
            "The gesture bridge is a control foundation only. Automatic game decisions are not connected yet; it will not play or tap the game in this build.",
            12f, Color.LTGRAY
        ))

        root.addView(label("SCREEN OBSERVATION", 17f, Color.WHITE, true))
        status = label("Screen capture stopped", 14f, Color.rgb(255, 210, 120))
        root.addView(status)
        root.addView(button("START SCREEN CAPTURE") { requestScreenCapture() })
        root.addView(button("STOP SCREEN CAPTURE") { stopScreenCapture() })

        preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.rgb(25, 34, 52))
            contentDescription = "Latest user-authorized screen capture preview"
        }
        root.addView(preview, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 520
        ))

        root.addView(label("VISUAL ANALYSIS", 17f, Color.WHITE, true))
        root.addView(label("Automatic OCR runs every five seconds. Repeated HUD candidates are compared across consecutive samples; unstable readings remain unconfirmed.", 12f, Color.LTGRAY))
        root.addView(button("READ GAME TEXT NOW (OFFLINE OCR)") { readGameText() })
        root.addView(button("LABEL GAME OBJECTS IN LATEST FRAME") { openAnnotation() })
        root.addView(button("ANALYZE LATEST FRAME") { analyzeLatestFrame() })
        root.addView(button("COMPARE LAST TWO FRAMES") { compareRecentFrames() })
        root.addView(button("TRACK LAST TEN FRAMES") { trackRecentFrames() })
        analysisResult = label("No analysis run yet.", 13f, Color.WHITE)
        analysisResult.gravity = Gravity.START
        root.addView(analysisResult)

        root.addView(label(
            "Privacy: frames are analysed locally. Colour regions are only candidates, not confirmed game objects. " +
                "Temporal consistency does not prove a reading is correct. This version does not tap or control the game.",
            12f, Color.LTGRAY
        ))

        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        refreshPolicyStatus()
    }

    private fun openAnnotation() {\n        val frame = File(cacheDir, ScreenCaptureService.FRAME_FILE)\n        if (!frame.exists()) {\n            analysisResult.text = "No captured frame is available. Start screen capture and wait for a frame."\n            return\n        }\n        startActivity(Intent(this, AnnotationActivity::class.java).putExtra(AnnotationActivity.EXTRA_FRAME_PATH, frame.absolutePath))\n    }\n\n    private fun choosePolicyFile() {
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
            require(json.optString("format") == "nj-kingdom-policy-v1") {
                "This is not an NJ Kingdom simulator policy file."
            }
            require(json.optJSONObject("q_table") != null) { "The policy has no Q-table." }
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
                "Policy loaded • ${json.optInt("episodes")} training episodes • simulator only"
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
