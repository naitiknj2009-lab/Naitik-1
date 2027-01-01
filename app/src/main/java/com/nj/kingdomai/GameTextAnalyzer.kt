package com.nj.kingdomai

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/**
 * On-device OCR for collecting game-text evidence.
 *
 * A HUD value is only promoted to a labelled candidate when its label and a
 * single numeric token occur on the same OCR line. This is not yet calibrated
 * against Kingdom Fight, so values remain candidates and never trigger actions.
 */
object GameTextAnalyzer {
    data class ValueCandidate(
        val label: String,
        val value: Int,
        val confidence: Float,
        val leftPercent: Int,
        val topPercent: Int,
        val rightPercent: Int,
        val bottomPercent: Int,
        val sourceText: String
    )

    data class TextLine(
        val text: String,
        val leftPercent: Int,
        val topPercent: Int,
        val rightPercent: Int,
        val bottomPercent: Int
    )

    data class Report(
        val width: Int,
        val height: Int,
        val lines: List<TextLine>,
        val candidates: List<ValueCandidate>
    ) {
        fun asText(): String {
            val out = StringBuilder()
            out.append("On-device text recognition • frame ${width}×${height}\n")
            if (lines.isEmpty()) {
                out.append("No readable text found. Try a sharper frame with the game HUD visible.\n")
            } else {
                out.append("Recognised text lines (OCR evidence, not verified game state):\n")
                lines.take(24).forEachIndexed { index, line ->
                    out.append("${index + 1}. [x ${line.leftPercent}–${line.rightPercent}%, y ${line.topPercent}–${line.bottomPercent}%] ${line.text}\n")
                }
            }
            out.append("\nLabelled numeric candidates:\n")
            if (candidates.isEmpty()) {
                out.append("None. No supported label and unambiguous number appeared together on one line.\n")
            } else {
                candidates.forEach { candidate ->
                    out.append("- ${candidate.label}: ${candidate.value} • heuristic label-match score ${(candidate.confidence * 100).toInt()}% • position x ${candidate.leftPercent}–${candidate.rightPercent}%, y ${candidate.topPercent}–${candidate.bottomPercent}% • ${candidate.sourceText}\n")
                }
            }
            out.append("\n\n").append(HudLayoutCalibrator.calibrate(lines)).append("\n")
            out.append("\nOCR is not validated for this game's HUD. Verify every value visually. No actions are triggered.")
            return out.toString()
        }
    }

    fun recognize(
        bitmap: Bitmap,
        onSuccess: (Report) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val input = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(input)
            .addOnSuccessListener { result ->
                try {
                    onSuccess(parse(result, bitmap.width, bitmap.height))
                } finally {
                    recognizer.close()
                }
            }
            .addOnFailureListener { error ->
                recognizer.close()
                onFailure(error)
            }
    }

    private fun parse(result: com.google.mlkit.vision.text.Text, width: Int, height: Int): Report {
        val lines = mutableListOf<TextLine>()
        val candidates = mutableListOf<ValueCandidate>()
        val numberPattern = Regex("\\d{1,5}")
        val labels = listOf(
            "coins" to listOf("coin", "coins", "gold"),
            "lives" to listOf("life", "lives", "heart"),
            "wave" to listOf("wave", "round"),
            "score" to listOf("score")
        )

        result.textBlocks.forEach { block ->
            block.lines.forEach lineLoop@{ line ->
                val bounds = line.boundingBox
                val text = line.text.trim()
                if (text.isEmpty()) return@lineLoop
                val rect = bounds
                val left = rect?.left ?: 0
                val top = rect?.top ?: 0
                val right = rect?.right ?: left
                val bottom = rect?.bottom ?: top
                lines.add(TextLine(
                    text,
                    (left.coerceIn(0, width) * 100 / width),
                    (top.coerceIn(0, height) * 100 / height),
                    (right.coerceIn(0, width) * 100 / width),
                    (bottom.coerceIn(0, height) * 100 / height)
                ))

                val lower = text.lowercase()
                val matches = labels.filter { (_, words) -> words.any { lower.contains(it) } }
                val numbers = numberPattern.findAll(text).mapNotNull { it.value.toIntOrNull() }.toList()
                val hasUnambiguousWaveNumber = !matches.any { it.first == "wave" } ||\n                    Regex("\\\\b(?:wave|round)\\\\s+\\\\d{1,5}\\\\b", RegexOption.IGNORE_CASE).containsMatchIn(text)\n                if (matches.size == 1 && numbers.size == 1 && numbers[0] in 0..99999 && hasUnambiguousWaveNumber) {
                    candidates.add(ValueCandidate(
                        label = matches[0].first,
                        value = numbers[0],
                        confidence = 0.90f, // Heuristic label/number match score, not ML Kit OCR confidence.
                        leftPercent = left.coerceIn(0, width) * 100 / width,
                        topPercent = top.coerceIn(0, height) * 100 / height,
                        rightPercent = right.coerceIn(0, width) * 100 / width,
                        bottomPercent = bottom.coerceIn(0, height) * 100 / height,
                        sourceText = text
                    ))
                }
            }
        }
        return Report(width, height, lines, candidates)
    }
}
