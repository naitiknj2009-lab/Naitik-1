package com.nj.kingdomai

/**
 * Resolution-independent calibration for the first user-confirmed Kingdom Fight
 * reference frame (720x1604). These are UI-text anchors, not proof of game state.
 *
 * Numeric HUD regions are deliberately left unlabelled until their meanings are
 * independently confirmed from the game UI.
 */
object HudLayoutCalibrator {
    data class Anchor(
        val id: String,
        val expectedText: Regex,
        val centerX: Int,
        val centerY: Int,
        val toleranceX: Int,
        val toleranceY: Int
    )

    data class Match(val id: String, val text: String, val centerX: Int, val centerY: Int)

    private val anchors = listOf(
        Anchor("next_wave_next", Regex("^NEXT$"), 9, 26, 6, 3),
        Anchor("next_wave_wave", Regex("^WAVE$"), 9, 27, 6, 3),
        Anchor("round_indicator", Regex("^ROUND\\s*\\d+$"), 81, 92, 9, 3),
        Anchor("speed_x3", Regex("^X3$"), 81, 95, 7, 3)
    )

    fun calibrate(lines: List<GameTextAnalyzer.TextLine>): String {
        val matches = mutableListOf<Match>()
        val used = mutableSetOf<Int>()

        anchors.forEach { anchor ->
            val candidate = lines.withIndex()
                .filter { (index, line) ->
                    index !in used &&
                        anchor.expectedText.matches(normalize(line.text)) &&
                        near(line, anchor)
                }
                .minByOrNull { (_, line) -> distanceScore(line, anchor) }

            if (candidate != null) {
                used.add(candidate.index)
                val line = candidate.value
                matches.add(
                    Match(
                        anchor.id,
                        line.text,
                        (line.leftPercent + line.rightPercent) / 2,
                        (line.topPercent + line.bottomPercent) / 2
                    )
                )
            }
        }

        val numericUnclassified = lines.filterIndexed { index, line ->
            index !in used &&
                Regex("\\d").containsMatchIn(line.text) &&
                (inTopNumericZone(line) || inBottomNumericZone(line))
        }

        return buildString {
            append("Kingdom Fight reference-layout calibration (720×1604 baseline):\\n")
            if (matches.isEmpty()) {
                append("- No known text anchors matched. Layout may differ; do not infer controls.\\n")
            } else {
                matches.forEach { match ->
                    append("- ").append(match.id).append(": matched \"")
                        .append(match.text).append("\" near x ")
                        .append(match.centerX).append("%, y ")
                        .append(match.centerY).append("%\\n")
                }
            }
            append("- Unlabelled numeric regions: ")
            if (numericUnclassified.isEmpty()) {
                append("none detected in the calibrated top/bottom zones.\\n")
            } else {
                append(numericUnclassified.size).append(" text line(s) retained as unclassified: ")
                append(numericUnclassified.joinToString("; ") { it.text })
                append(".\\n")
            }
            append("Top and bottom numeric zones are deliberately not mapped to coins, lives, score, or tower costs. ")
            append("Anchor matches describe interface text only; they do not verify game state or authorize actions.")
        }
    }

    private fun normalize(text: String): String =
        text.uppercase().replace(Regex("[^A-Z0-9 ]"), " ").trim().replace(Regex("\\s+"), " ")

    private fun near(line: GameTextAnalyzer.TextLine, anchor: Anchor): Boolean {
        val x = (line.leftPercent + line.rightPercent) / 2
        val y = (line.topPercent + line.bottomPercent) / 2
        return kotlin.math.abs(x - anchor.centerX) <= anchor.toleranceX &&
            kotlin.math.abs(y - anchor.centerY) <= anchor.toleranceY
    }

    private fun distanceScore(line: GameTextAnalyzer.TextLine, anchor: Anchor): Int {
        val x = (line.leftPercent + line.rightPercent) / 2
        val y = (line.topPercent + line.bottomPercent) / 2
        return kotlin.math.abs(x - anchor.centerX) + kotlin.math.abs(y - anchor.centerY)
    }

    private fun inTopNumericZone(line: GameTextAnalyzer.TextLine): Boolean =
        line.topPercent in 2..11 && line.leftPercent >= 18

    private fun inBottomNumericZone(line: GameTextAnalyzer.TextLine): Boolean =
        line.topPercent >= 89 && line.rightPercent <= 62
}
