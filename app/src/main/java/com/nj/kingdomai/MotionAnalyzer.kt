package com.nj.kingdomai

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Conservative visual-change analysis. Regions are image differences, never semantic game objects.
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
            if (regions.isEmpty()) out.append("No coherent changed region detected.\n")
            else {
                out.append("Largest changed regions (not confirmed moving objects):\n")
                regions.take(10).forEachIndexed { i, r ->
                    out.append("${i + 1}. x ${r.leftPercent}–${r.rightPercent}%, y ${r.topPercent}–${r.bottomPercent}% (${r.changedSamples} samples)\n")
                }
            }
            out.append("\nDifferences may come from animation, effects, UI changes, or map transitions. No game actions are triggered.")
            return out.toString()
        }
    }

    data class Track(
        val first: ChangeRegion,
        val last: ChangeRegion,
        val observations: Int,
        val comparisons: Int,
        val area: String
    ) {
        fun asText(index: Int): String {
            val startX = (first.leftPercent + first.rightPercent) / 2
            val startY = (first.topPercent + first.bottomPercent) / 2
            val endX = (last.leftPercent + last.rightPercent) / 2
            val endY = (last.topPercent + last.bottomPercent) / 2
            val dx = endX - startX
            val dy = endY - startY
            val direction = if (dx == 0 && dy == 0) "approximately stationary" else {
                val horizontal = when { dx > 2 -> "right"; dx < -2 -> "left"; else -> "" }
                val vertical = when { dy > 2 -> "down"; dy < -2 -> "up"; else -> "" }
                listOf(vertical, horizontal).filter { it.isNotEmpty() }.joinToString("-")
            }
            val consistency = when {
                observations >= 7 -> "high consistency"
                observations >= 5 -> "medium consistency"
                else -> "low consistency"
            }
            return "$index. [$area] $consistency • matched ${observations}/${comparisons} comparisons • " +
                "centre ${startX}%,${startY}% → ${endX}%,${endY}% • $direction"
        }
    }

    data class SequenceReport(
        val frameCount: Int,
        val tracks: List<Track>,
        val totalChangedSamples: Int,
        val filteredRegionCount: Int,
        val boardCandidateCount: Int,
        val interfaceCandidateCount: Int
    ) {
        fun asText(): String {
            val out = StringBuilder()
            out.append("Multi-frame observation: $frameCount frames / ${frameCount - 1} comparisons\n")
            out.append("Changed samples summed across comparisons: $totalChangedSamples\n")
            out.append("Broad/noisy regions filtered: $filteredRegionCount\n")
            out.append("Compact board-area candidates: $boardCandidateCount • bottom-interface candidates: $interfaceCandidateCount\n")
            if (tracks.isEmpty()) {
                out.append("ABSTAIN: no pattern persisted for at least 3 comparisons.\n")
            } else {
                out.append("Persistent change patterns (not identified objects):\n")
                tracks.take(10).forEachIndexed { index, track ->
                    out.append(track.asText(index + 1)).append('\n')
                }
            }
            out.append("\nFiltering is heuristic: broad patches and top HUD-like regions are excluded; bottom-interface patterns are reported separately. " +
                "Consistency is repeatability of image patches, not enemy confidence. Direction is approximate. No game actions are triggered.")
            return out.toString()
        }
    }

    fun compareSequence(frames: List<Bitmap>): SequenceReport {
        require(frames.size == 10) { "Exactly ten consecutive frames are required." }
        require(frames.all { it.width == frames[0].width && it.height == frames[0].height }) {
            "All ten frames must have matching dimensions."
        }
        val pairReports = (0 until frames.lastIndex).map { compare(frames[it], frames[it + 1]) }
        data class MutableTrack(
            val first: ChangeRegion,
            var last: ChangeRegion,
            var observations: Int,
            var lastPair: Int,
            val area: String
        )
        val tracks = mutableListOf<MutableTrack>()
        var totalChanged = 0
        var filteredCount = 0
        var boardCount = 0
        var interfaceCount = 0

        pairReports.forEachIndexed { pairIndex, report ->
            totalChanged += report.changedSampleCount
            val candidates = report.regions.filter { region ->
                val width = region.rightPercent - region.leftPercent
                val height = region.bottomPercent - region.topPercent
                val cy = (region.topPercent + region.bottomPercent) / 2
                val acceptable = region.changedSamples >= 2 && width <= 35 && height <= 12 && cy >= 10
                if (!acceptable) filteredCount++
                acceptable
            }
            candidates.forEach { region ->
                val cx = (region.leftPercent + region.rightPercent) / 2f
                val cy = (region.topPercent + region.bottomPercent) / 2f
                val area = if (cy >= 85f) "bottom-interface" else "board-area"
                if (area == "bottom-interface") interfaceCount++ else boardCount++
                var bestIndex = -1
                var bestDistance = Float.MAX_VALUE
                tracks.forEachIndexed { index, track ->
                    if (track.lastPair != pairIndex - 1 || track.area != area) return@forEachIndexed
                    val tx = (track.last.leftPercent + track.last.rightPercent) / 2f
                    val ty = (track.last.topPercent + track.last.bottomPercent) / 2f
                    val distance = kotlin.math.sqrt((cx - tx) * (cx - tx) + (cy - ty) * (cy - ty))
                    if (distance < bestDistance && distance <= 10f) {
                        bestDistance = distance
                        bestIndex = index
                    }
                }
                if (bestIndex >= 0) {
                    val track = tracks[bestIndex]
                    track.last = region
                    track.observations++
                    track.lastPair = pairIndex
                } else {
                    tracks.add(MutableTrack(region, region, 1, pairIndex, area))
                }
            }
        }

        val stableTracks = tracks.filter { it.observations >= 3 }
            .sortedWith(compareByDescending<MutableTrack> { it.observations }
                .thenByDescending { it.last.changedSamples })
            .map { Track(it.first, it.last, it.observations, pairReports.size, it.area) }
        return SequenceReport(
            frames.size, stableTracks, totalChanged, filteredCount, boardCount, interfaceCount
        )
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
