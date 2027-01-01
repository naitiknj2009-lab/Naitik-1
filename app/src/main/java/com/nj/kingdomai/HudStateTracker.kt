package com.nj.kingdomai

/**
 * Temporal consistency filter for OCR HUD candidates.
 *
 * A value is only called a stable candidate after the same label/value has
 * appeared in three consecutive automatic OCR samples at a nearby screen
 * position. This is not ground-truth verification and never authorizes input.
 */
class HudStateTracker(
    private val requiredConsecutive: Int = 3,
    private val maxPositionDriftPercent: Int = 6
) {
    private data class Reading(
        val value: Int,
        val centerX: Int,
        val centerY: Int
    )

    private val history = mutableMapOf<String, MutableList<Reading?>>()
    private val labels = listOf("coins", "lives", "wave", "score")

    init {
        require(requiredConsecutive >= 2)
        require(maxPositionDriftPercent >= 0)
    }

    @Synchronized
    fun observe(report: GameTextAnalyzer.Report): String {
        val output = StringBuilder()
        output.append("Temporal HUD consistency (requires ")
            .append(requiredConsecutive)
            .append(" consecutive OCR samples):\n")

        labels.forEach { label ->
            val candidate = report.candidates.firstOrNull { it.label == label }
            val reading = candidate?.let {
                Reading(
                    it.value,
                    (it.leftPercent + it.rightPercent) / 2,
                    (it.topPercent + it.bottomPercent) / 2
                )
            }
            val samples = history.getOrPut(label) { mutableListOf() }
            samples.add(reading)
            while (samples.size > requiredConsecutive) samples.removeAt(0)

            val complete = samples.size == requiredConsecutive && samples.all { it != null }
            val readings = samples.filterNotNull()
            val sameValue = readings.map { it.value }.distinct().size == 1
            val stablePosition = if (readings.isEmpty()) {
                false
            } else {
                val anchor = readings.first()
                readings.all {
                    kotlin.math.abs(it.centerX - anchor.centerX) <= maxPositionDriftPercent &&
                        kotlin.math.abs(it.centerY - anchor.centerY) <= maxPositionDriftPercent
                }
            }

            if (complete && sameValue && stablePosition) {
                output.append("- ").append(label).append(": stable candidate ")
                    .append(readings.last().value)
                    .append(" (").append(requiredConsecutive)
                    .append("/").append(requiredConsecutive)
                    .append(" same value near the same HUD position)\n")
            } else {
                val matchingRun = trailingMatchingRun(samples)
                output.append("- ").append(label).append(": not stable • ")
                    .append(matchingRun).append("/").append(requiredConsecutive)
                    .append(" consecutive matching samples\n")
            }
        }

        output.append("These are repeated OCR candidates, not verified game state. ")
            .append("A stable reading can still be consistently wrong; no actions are triggered.")
        return output.toString()
    }

    private fun trailingMatchingRun(samples: List<Reading?>): Int {
        if (samples.isEmpty()) return 0
        val last = samples.last() ?: return 0
        var count = 0
        for (reading in samples.asReversed()) {
            if (reading == null || reading.value != last.value ||
                kotlin.math.abs(reading.centerX - last.centerX) > maxPositionDriftPercent ||
                kotlin.math.abs(reading.centerY - last.centerY) > maxPositionDriftPercent
            ) break
            count++
        }
        return count
    }
}
