package com.nj.kingdomai

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight, offline colour-region candidate detector.
 *
 * It deliberately reports candidates, not semantic labels: a green region is
 * not guaranteed to be a placement tile and a warm region is not guaranteed
 * to be an enemy. Geometry and HUD recognition need game-specific validation.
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
        val regions: List<Region>
    ) {
        fun asText(): String {
            val out = StringBuilder()
            out.append("Frame: ${imageWidth}×${imageHeight}\n")
            out.append("Colour candidates (not confirmed objects):\n")
            out.append("• Green regions: ${greenCandidates}\n")
            out.append("• Red/orange regions: ${warmCandidates}\n")
            out.append("• Blue/purple regions: ${blueCandidates}\n")
            if (regions.isEmpty()) {
                out.append("No sufficiently large colour regions found.")
            } else {
                out.append("Largest candidate regions (screen percentages):\n")
                regions.take(9).forEachIndexed { index, region ->
                    out.append(
                        "${index + 1}. ${region.category}: " +
                            "x ${region.leftPercent}–${region.rightPercent}%, " +
                            "y ${region.topPercent}–${region.bottomPercent}% " +
                            "(${region.sampledCells} samples)\n"
                    )
                }
            }
            out.append("\nThese are colour heuristics only. Do not use them to trigger game actions.")
            return out.toString()
        }
    }

    private enum class Kind { GREEN, WARM, BLUE }

    fun analyze(source: Bitmap): Report {
        val step = max(3, max(source.width, source.height) / 180)
        val gridWidth = (source.width + step - 1) / step
        val gridHeight = (source.height + step - 1) / step
        val kinds = Array(gridWidth * gridHeight) { -1 }
        val hsv = FloatArray(3)

        for (gy in 0 until gridHeight) {
            val y = min(source.height - 1, gy * step + step / 2)
            for (gx in 0 until gridWidth) {
                val x = min(source.width - 1, gx * step + step / 2)
                val pixel = source.getPixel(x, y)
                if (Color.alpha(pixel) < 180) continue
                Color.colorToHSV(pixel, hsv)
                val saturation = hsv[1]
                val value = hsv[2]
                if (saturation < 0.38f || value < 0.22f) continue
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

        val visited = BooleanArray(kinds.size)
        val found = mutableListOf<Region>()
        val counts = IntArray(3)
        val queue = java.util.ArrayDeque<Int>()
        val minCells = max(2, (gridWidth * gridHeight) / 12000)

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

                val neighbors = intArrayOf(
                    if (x > 0) current - 1 else -1,
                    if (x + 1 < gridWidth) current + 1 else -1,
                    if (y > 0) current - gridWidth else -1,
                    if (y + 1 < gridHeight) current + gridWidth else -1
                )
                for (next in neighbors) {
                    if (next >= 0 && !visited[next] && kinds[next] == kindId) {
                        visited[next] = true
                        queue.add(next)
                    }
                }
            }

            if (cells >= minCells && cells < (gridWidth * gridHeight) / 3) {
                counts[kindId]++
                val left = min(source.width, minX * step)
                val top = min(source.height, minY * step)
                val right = min(source.width, (maxX + 1) * step)
                val bottom = min(source.height, (maxY + 1) * step)
                val category = when (kindId) {
                    0 -> "Green"
                    1 -> "Red/orange"
                    else -> "Blue/purple"
                }
                found.add(
                    Region(
                        category,
                        left * 100 / source.width,
                        top * 100 / source.height,
                        right * 100 / source.width,
                        bottom * 100 / source.height,
                        cells
                    )
                )
            }
        }

        return Report(
            source.width,
            source.height,
            step,
            counts[0],
            counts[1],
            counts[2],
            found.sortedByDescending { it.sampledCells }
        )
    }
}
