package com.nj.kingdomai

/**
 * Tracks recurring HUD text locations without assuming the numeric value is static.
 * This is temporal evidence, not semantic verification and never authorizes input.
 */
class HudStateTracker(
    private val requiredConsecutive: Int = 3,
    private val maxPositionDriftPercent: Int = 6
) {
    data class HudReading(val value: Int, val centerX: Int, val centerY: Int)

    private val history = mutableMapOf<String, MutableList<HudReading?>>()
    private val labels = listOf("coins", "lives", "wave", "score")

    init {
        require(requiredConsecutive >= 2)
        require(maxPositionDriftPercent >= 0)
    }

    @Synchronized
    fun observe(report: GameTextAnalyzer.Report): String {
        val readings = report.candidates.associate { candidate ->
            candidate.label to HudReading(
                candidate.value,
                (candidate.leftPercent + candidate.rightPercent) / 2,
                (candidate.topPercent + candidate.bottomPercent) / 2
            )
        }
        return observeReadings(readings)
    }

    @Synchronized
    fun observeReadings(readings: Map<String, HudReading>): String {
        val output = StringBuilder()
        output.append("HUD field tracking (requires ")
            .append(requiredConsecutive)
            .append(" consecutive detections near the same position):\n")

        labels.forEach { label ->
            val samples = history.getOrPut(label) { mutableListOf() }
            samples.add(readings[label])
            while (samples.size > requiredConsecutive) samples.removeAt(0)

            val complete = samples.size == requiredConsecutive && samples.all { it != null }
            val present = samples.filterNotNull()
            val positionConsistent = complete && positionsAgree(present)

            if (positionConsistent) {
                val values = present.map { it.value }
                val changed = values.distinct().size > 1
                output.append("- ").append(label).append(": tracked ")
                    .append(present.last().value)
                    .append(" • ").append(requiredConsecutive).append("/")
                    .append(requiredConsecutive).append(" detections • ")
                    .append(if (changed) "value changed across samples" else "value repeated")
                    .append("\n")
            } else {
                val current = readings[label]
                output.append("- ").append(label).append(": ")
                    .append(if (current == null) "not detected" else "candidate ${current.value}")
                    .append(" • position/detection history ")
                    .append(trailingPositionRun(samples)).append("/")
                    .append(requiredConsecutive).append("\n")
            }
        }

        output.append("Tracking confirms repeated text at a similar position, not that OCR is correct or that the field is truly coins/lives/wave/score. No actions are triggered.")
        return output.toString()
    }

    private fun positionsAgree(readings: List<HudReading>): Boolean {
        if (readings.size != requiredConsecutive) return false
        val anchor = readings.first()
        return readings.all {
            kotlin.math.abs(it.centerX - anchor.centerX) <= maxPositionDriftPercent &&
                kotlin.math.abs(it.centerY - anchor.centerY) <= maxPositionDriftPercent
        }
    }

    private fun trailingPositionRun(samples: List<HudReading?>): Int {
        var count = 0
        var anchor: HudReading? = null
        for (reading in samples.asReversed()) {
            if (reading == null) break
            if (anchor != null &&
                (kotlin.math.abs(reading.centerX - anchor.centerX) > maxPositionDriftPercent ||
                    kotlin.math.abs(reading.centerY - anchor.centerY) > maxPositionDriftPercent)
            ) break
            anchor = reading
            count++
        }
        return count
    }
}
