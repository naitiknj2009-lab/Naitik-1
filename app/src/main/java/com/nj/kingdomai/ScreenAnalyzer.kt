package com.nj.kingdomai

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight offline colour segmentation.
 *
 * Connected regions are split into compact candidates and broad regions.
 * Neither group is assigned a semantic game-object label: broad regions may
 * be board art, path, UI, or a real large object and need visual validation.
 */
object ScreenAnalyzer {
    data class Region(
        val category: String,
        val leftPercent: Int,
        val topPercent: Int,
        val rightPercent: Int,
        val bottomPercent: Int,
        val sampledCells: Int
    )

    data class Report(
        val imageWidth: Int,
        val imageHeight: Int,
        val sampleStep: Int,
        val greenCandidates: Int,
        val warmCandidates: Int,
        val blueCandidates: Int,
        val broadRegionCount: Int,
        val regions: List<Region>,
        val broadRegions: List<Region>
    ) {
        fun asText(): String {
            val out = StringBuilder()
            out.append("Frame: ${imageWidth}×${imageHeight}\n")
            out.append("Compact colour candidates (not confirmed objects):\n")
            out.append("• Green regions: ${greenCandidates}\n")
            out.append("• Red/orange regions: ${warmCandidates}\n")
            out.append("• Blue/purple regions: ${blueCandidates}\n")
            out.append("Broad/background-like regions separated: ${broadRegionCount}\n")
            if (regions.isEmpty()) {
                out.append("No compact colour regions found.\n")
            } else {
                out.append("Largest compact regions (screen percentages):\n")
                regions.take(12).forEachIndexed { index, region ->
                    out.append(
                        "${index + 1}. ${region.category}: " +
                            "x ${region.leftPercent}–${region.rightPercent}%, " +
                            "y ${region.topPercent}–${region.bottomPercent}% " +
                            "(${region.sampledCells} samples)\n"
                    )
                }
            }
            if (broadRegions.isNotEmpty()) {
                out.append("Largest broad regions (excluded from compact counts):\n")
                broadRegions.take(5).forEachIndexed { index, region ->
                    out.append(
                        "${index + 1}. ${region.category}: " +
                            "x ${region.leftPercent}–${region.rightPercent}%, " +
                            "y ${region.topPercent}–${region.bottomPercent}% " +
                            "(${region.sampledCells} samples)\n"
                    )
                }
            }
            out.append("\nBroad regions are not necessarily backgrounds; long paths and large objects can also appear here.")
            out.append("\nColour heuristics only. Do not use detections to trigger game actions.")
            return out.toString()
        }
    }

    // Versioned refinement: preserve broad regions separately from compact candidates.
    // Thresholds are intentionally conservative and require validation on more maps.
    private enum class Kind { GREEN, WARM, BLUE }

    fun analyze(source: Bitmap): Report {
        val step = max(3, max(source.width, source.height) / 180)
        val gridWidth = (source.width + step - 1) / step
        val gridHeight = (source.height + step - 1) / step
        val totalCells = gridWidth * gridHeight
        val kinds = Array(totalCells) { -1 }
        val hsv = FloatArray(3)

        for (gy in 0 until gridHeight) {
            val y = min(source.height - 1, gy * step + step / 2)
            for (gx in 0 until gridWidth) {
                val x = min(source.width - 1, gx * step + step / 2)
                val pixel = source.getPixel(x, y)
                if (Color.alpha(pixel) < 180) continue
                Color.colorToHSV(pixel, hsv)
                if (hsv[1] < 0.38f || hsv[2] < 0.22f) continue
                val hue = hsv[0]
                val kind = when {
                    hue in 70f..160f -> Kind.GREEN
                    hue <= 42f || hue >= 345f -> Kind.WARM
                    hue in 185f..285f -> Kind.BLUE
                    else -> null
                }
                kinds[gy * gridWidth + gx] = when (kind) {
                    Kind.GREEN -> 0
                    Kind.WARM -> 1
                    Kind.BLUE -> 2
                    null -> -1
                }
            }
        }

        val visited = BooleanArray(totalCells)
        val compact = mutableListOf<Region>()
        val broad = mutableListOf<Region>()
        val counts = IntArray(3)
        val queue = java.util.ArrayDeque<Int>()
        val minCells = max(2, totalCells / 12000)
        val broadAreaLimit = max(18, totalCells / 40)

        for (start in kinds.indices) {
            val kindId = kinds[start]
            if (kindId < 0 || visited[start]) continue
            visited[start] = true
            queue.add(start)
            var minX = gridWidth
            var minY = gridHeight
            var maxX = 0
            var maxY = 0
            var cells = 0

            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                val x = current % gridWidth
                val y = current / gridWidth
                minX = min(minX, x)
                minY = min(minY, y)
                maxX = max(maxX, x)
                maxY = max(maxY, y)
                cells++

                if (x > 0) enqueue(current - 1, kindId, kinds, visited, queue)
                if (x + 1 < gridWidth) enqueue(current + 1, kindId, kinds, visited, queue)
                if (y > 0) enqueue(current - gridWidth, kindId, kinds, visited, queue)
                if (y + 1 < gridHeight) enqueue(current + gridWidth, kindId, kinds, visited, queue)
            }

            if (cells < minCells || cells >= totalCells / 3) continue

            val region = Region(
                category = when (kindId) {
                    0 -> "Green"
                    1 -> "Red/orange"
                    else -> "Blue/purple"
                },
                leftPercent = min(source.width, minX * step) * 100 / source.width,
                topPercent = min(source.height, minY * step) * 100 / source.height,
                rightPercent = min(source.width, (maxX + 1) * step) * 100 / source.width,
                bottomPercent = min(source.height, (maxY + 1) * step) * 100 / source.height,
                sampledCells = cells
            )

            val boxWidth = maxX - minX + 1
            val boxHeight = maxY - minY + 1
            val spansMostOfScreen = boxWidth >= gridWidth * 0.65f || boxHeight >= gridHeight * 0.18f
            if (cells >= broadAreaLimit || spansMostOfScreen) {
                broad.add(region)
            } else {
                counts[kindId]++
                compact.add(region)
            }
        }

        return Report(
            imageWidth = source.width,
            imageHeight = source.height,
            sampleStep = step,
            greenCandidates = counts[0],
            warmCandidates = counts[1],
            blueCandidates = counts[2],
            broadRegionCount = broad.size,
            regions = compact.sortedByDescending { it.sampledCells },
            broadRegions = broad.sortedByDescending { it.sampledCells }
        )
    }

    private fun enqueue(
        index: Int,
        kindId: Int,
        kinds: Array<Int>,
        visited: BooleanArray,
        queue: java.util.ArrayDeque<Int>
    ) {
        if (!visited[index] && kinds[index] == kindId) {
            visited[index] = true
            queue.add(index)
        }
    }
}
