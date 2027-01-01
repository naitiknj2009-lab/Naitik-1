package com.nj.kingdomai

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Conservative frame-difference tracker. It reports changed image patches only;
 * motion candidates are not semantic game objects and must never drive actions.
 */
object MotionAnalyzer {
    data class ChangeRegion(
        val leftPercent: Int, val topPercent: Int,
        val rightPercent: Int, val bottomPercent: Int,
        val changedSamples: Int
    )

    data class Report(
        val width: Int, val height: Int,
        val changedSampleCount: Int,
        val regions: List<ChangeRegion>
    ) {
        fun asText(): String {
            val out = StringBuilder()
            out.append("Frame comparison: ${width}×${height}\n")
            out.append("Changed samples: ${changedSampleCount}\n")
            if (regions.isEmpty()) {
                out.append("No coherent changed region detected.\n")
            } else {
                out.append("Largest changed regions (not confirmed moving objects):\n")
                regions.take(10).forEachIndexed { i, r ->
                    out.append("${i + 1}. x ${r.leftPercent}–${r.rightPercent}%, " +
                        "y ${r.topPercent}–${r.bottomPercent}% (${r.changedSamples} samples)\n")
                }
            }
            out.append("\nFrame differences may come from animation, effects, UI changes, or map transitions. " +
                "They do not prove an enemy is moving. No game actions are triggered.")
            return out.toString()
        }
    }

    fun compare(previous: Bitmap, current: Bitmap): Report {
        require(previous.width == current.width && previous.height == current.height) {
            "Frames must have matching dimensions."
        }
        val step = max(3, max(current.width, current.height) / 180)
        val gw = (current.width + step - 1) / step
        val gh = (current.height + step - 1) / step
        val total = gw * gh
        val changed = BooleanArray(total)
        for (gy in 0 until gh) {
            val y = min(current.height - 1, gy * step + step / 2)
            for (gx in 0 until gw) {
                val x = min(current.width - 1, gx * step + step / 2)
                val a = previous.getPixel(x, y)
                val b = current.getPixel(x, y)
                val delta = abs(Color.red(a) - Color.red(b)) +
                    abs(Color.green(a) - Color.green(b)) +
                    abs(Color.blue(a) - Color.blue(b))
                changed[gy * gw + gx] = delta >= 105
            }
        }

        val seen = BooleanArray(total)
        val queue = java.util.ArrayDeque<Int>()
        val found = mutableListOf<ChangeRegion>()
        var changedTotal = 0
        for (start in 0 until total) {
            if (!changed[start]) continue
            changedTotal++
            if (seen[start]) continue
            seen[start] = true
            queue.add(start)
            var minX = gw
            var minY = gh
            var maxX = 0
            var maxY = 0
            var cells = 0
            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val x = idx % gw
                val y = idx / gw
                minX = min(minX, x); minY = min(minY, y)
                maxX = max(maxX, x); maxY = max(maxY, y)
                cells++
                val neighbors = intArrayOf(
                    if (x > 0) idx - 1 else -1,
                    if (x + 1 < gw) idx + 1 else -1,
                    if (y > 0) idx - gw else -1,
                    if (y + 1 < gh) idx + gw else -1
                )
                for (n in neighbors) {
                    if (n >= 0 && changed[n] && !seen[n]) {
                        seen[n] = true
                        queue.add(n)
                    }
                }
            }
            if (cells >= 2 && cells < total / 3) {
                found.add(ChangeRegion(
                    min(current.width, minX * step) * 100 / current.width,
                    min(current.height, minY * step) * 100 / current.height,
                    min(current.width, (maxX + 1) * step) * 100 / current.width,
                    min(current.height, (maxY + 1) * step) * 100 / current.height,
                    cells
                ))
            }
        }
        return Report(current.width, current.height, changedTotal,
            found.sortedByDescending { it.changedSamples })
    }
}
