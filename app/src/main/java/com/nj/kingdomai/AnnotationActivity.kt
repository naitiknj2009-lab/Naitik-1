package com.nj.kingdomai

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class AnnotationActivity : Activity() {
    private lateinit var canvas: AnnotationCanvas
    private lateinit var countLabel: TextView
    private lateinit var labelSpinner: Spinner
    private lateinit var bitmap: Bitmap
    private val labels = listOf(
        "enemy", "tower", "path_tile", "placement_tile", "tower_button",
        "hud_coins", "hud_lives", "hud_wave", "play_button",
        "next_wave_button", "upgrade_button", "other"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra(EXTRA_FRAME_PATH)
        if (path.isNullOrBlank() || !File(path).exists()) {
            finish()
            return
        }
        bitmap = BitmapFactory.decodeFile(path) ?: run { finish(); return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            setBackgroundColor(Color.rgb(12, 18, 32))
        }
        root.addView(TextView(this).apply {
            text = "LABEL GAME OBJECTS"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(4, 8, 4, 8)
        })
        root.addView(TextView(this).apply {
            text = "Choose an object class, then drag a rectangle around each matching object. Add multiple boxes before saving. Labels remain on this device."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(4, 4, 4, 8)
        })
        labelSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@AnnotationActivity, android.R.layout.simple_spinner_dropdown_item, labels)
        }
        root.addView(labelSpinner)
        canvas = AnnotationCanvas(this, bitmap) { labels[labelSpinner.selectedItemPosition] }
        root.addView(canvas, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        countLabel = TextView(this).apply {
            text = "Boxes: 0"
            setTextColor(Color.WHITE)
            setPadding(4, 8, 4, 8)
        }
        root.addView(countLabel)
        root.addView(Button(this).apply {
            text = "UNDO LAST BOX"
            setOnClickListener { canvas.undo(); updateCount() }
        })
        root.addView(Button(this).apply {
            text = "CLEAR ALL BOXES"
            setOnClickListener { canvas.clear(); updateCount() }
        })
        root.addView(Button(this).apply {
            text = "SAVE LABELLED SAMPLE"
            setOnClickListener { saveSample() }
        })
        root.addView(Button(this).apply {
            text = "EXPORT DATASET ZIP"
            setOnClickListener { exportDataset() }
        })
        setContentView(ScrollView(this).apply { addView(root) })
        updateCount()
    }

    private fun updateCount() {
        countLabel.text = "Boxes: ${canvas.boxes.size} • draw boxes around visible objects"
    }

    private fun saveSample() {
        if (canvas.boxes.isEmpty()) {
            Toast.makeText(this, "Draw at least one object box first.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val directory = File(filesDir, "labelled_dataset").apply { mkdirs() }
            val id = "frame_${System.currentTimeMillis()}"
            val imageFile = File(directory, "$id.jpg")
            val annotationFile = File(directory, "$id.json")
            imageFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            val boxArray = JSONArray()
            canvas.boxes.forEach { box ->
                boxArray.put(JSONObject().apply {
                    put("label", box.label)
                    put("left", box.left)
                    put("top", box.top)
                    put("right", box.right)
                    put("bottom", box.bottom)
                })
            }
            annotationFile.writeText(JSONObject().apply {
                put("format", "nj-kingdom-annotations-v1")
                put("image", imageFile.name)
                put("image_width", bitmap.width)
                put("image_height", bitmap.height)
                put("boxes", boxArray)
            }.toString(2))
            Toast.makeText(this, "Saved locally: ${canvas.boxes.size} labelled boxes", Toast.LENGTH_LONG).show()
            canvas.clear()
            updateCount()
        } catch (error: Exception) {
            Toast.makeText(this, "Save failed: ${error.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun exportDataset() {
        val directory = File(filesDir, "labelled_dataset")
        val files = directory.listFiles()?.filter { it.isFile && (it.extension == "jpg" || it.extension == "json") }.orEmpty()
        if (files.isEmpty()) {
            Toast.makeText(this, "No labelled samples to export yet.", Toast.LENGTH_SHORT).show()
            return
        }
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
            putExtra(Intent.EXTRA_TITLE, "NJ-Kingdom-labelled-dataset.zip")
        }, REQUEST_EXPORT)
    }

    @Deprecated("Uses document picker for Android 10 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_EXPORT && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                val directory = File(filesDir, "labelled_dataset")
                val files = directory.listFiles()?.filter { it.isFile && (it.extension == "jpg" || it.extension == "json") }.orEmpty()
                contentResolver.openOutputStream(uri)?.use { output ->
                    ZipOutputStream(output).use { zip ->
                        files.forEach { file ->
                            zip.putNextEntry(ZipEntry(file.name))
                            FileInputStream(file).use { input -> input.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                } ?: throw IllegalStateException("Could not open selected destination")
                Toast.makeText(this, "Dataset ZIP exported: ${files.size} files", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(this, "Export failed: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroy() {
        if (::bitmap.isInitialized && !bitmap.isRecycled) bitmap.recycle()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FRAME_PATH = "nj_frame_path"
        private const val REQUEST_EXPORT = 804
    }
}

private data class NormalizedBox(
    val label: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

private class AnnotationCanvas(
    context: android.content.Context,
    private val bitmap: Bitmap,
    private val selectedLabel: () -> String
) : View(context) {
    val boxes = mutableListOf<NormalizedBox>()
    private val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 190, 60)
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 30f
        style = Paint.Style.FILL
    }
    private var startX = 0f
    private var startY = 0f
    private var currentX = 0f
    private var currentY = 0f
    private var drawing = false
    private var scale = 1f
    private var offsetX = 0f
    private var offsetY = 0f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        scale = minOf(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height).coerceAtLeast(0.001f)
        offsetX = (width - bitmap.width * scale) / 2f
        offsetY = (height - bitmap.height * scale) / 2f
        canvas.drawColor(Color.rgb(22, 30, 46))
        canvas.drawBitmap(bitmap, null, RectF(offsetX, offsetY, offsetX + bitmap.width * scale, offsetY + bitmap.height * scale), imagePaint)
        boxes.forEach { box ->
            val rect = toViewRect(box.left, box.top, box.right, box.bottom)
            canvas.drawRect(rect, boxPaint)
            canvas.drawText(box.label, rect.left, (rect.top - 8f).coerceAtLeast(28f), textPaint)
        }
        if (drawing) {
            canvas.drawRect(
                minOf(startX, currentX), minOf(startY, currentY),
                maxOf(startX, currentX), maxOf(startY, currentY), boxPaint
            )
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x; startY = event.y
                currentX = event.x; currentY = event.y
                drawing = true
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                currentX = event.x; currentY = event.y
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                currentX = event.x; currentY = event.y
                drawing = false
                val left = ((minOf(startX, currentX) - offsetX) / scale).coerceIn(0f, bitmap.width.toFloat())
                val right = ((maxOf(startX, currentX) - offsetX) / scale).coerceIn(0f, bitmap.width.toFloat())
                val top = ((minOf(startY, currentY) - offsetY) / scale).coerceIn(0f, bitmap.height.toFloat())
                val bottom = ((maxOf(startY, currentY) - offsetY) / scale).coerceIn(0f, bitmap.height.toFloat())
                if (right - left >= bitmap.width * 0.01f && bottom - top >= bitmap.height * 0.01f &&
                    maxOf(startX, currentX) >= offsetX && minOf(startX, currentX) <= offsetX + bitmap.width * scale &&
                    maxOf(startY, currentY) >= offsetY && minOf(startY, currentY) <= offsetY + bitmap.height * scale
                ) {
                    boxes.add(NormalizedBox(
                        selectedLabel(),
                        left / bitmap.width, top / bitmap.height,
                        right / bitmap.width, bottom / bitmap.height
                    ))
                }
                invalidate()
                return true
            }
        }
        return true
    }

    fun undo() { if (boxes.isNotEmpty()) boxes.removeAt(boxes.lastIndex); invalidate() }
    fun clear() { boxes.clear(); invalidate() }

    private fun toViewRect(left: Float, top: Float, right: Float, bottom: Float) =
        RectF(
            offsetX + left * bitmap.width * scale,
            offsetY + top * bitmap.height * scale,
            offsetX + right * bitmap.width * scale,
            offsetY + bottom * bitmap.height * scale
        )
}
