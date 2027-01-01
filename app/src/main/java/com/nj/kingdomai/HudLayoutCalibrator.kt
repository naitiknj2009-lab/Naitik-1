package com.nj.kingdomai

/** Reference-screen UI anchors only; matches never verify game state or authorize actions. */
object HudLayoutCalibrator {
    data class Anchor(val id: String, val expectedText: Regex, val centerX: Int, val centerY: Int, val toleranceX: Int, val toleranceY: Int)
    data class Match(val id: String, val text: String, val centerX: Int, val centerY: Int)
    data class NumericMatch(val id: String, val value: Int, val text: String, val centerX: Int, val centerY: Int)

    private val anchors = listOf(
        Anchor("next_wave_next", Regex("^NEXT$"), 9, 26, 6, 4),
        Anchor("next_wave_wave", Regex("^WAVE$"), 9, 27, 6, 4),
        Anchor("round_indicator", Regex("^ROUND\\s+\\d+$"), 81, 92, 9, 4),
        Anchor("round_label_only", Regex("^ROUND[O0]?$"), 81, 92, 9, 4),
        Anchor("speed_control", Regex("^X[123I]$"), 81, 97, 8, 4)
    )

    fun calibrate(lines: List<GameTextAnalyzer.TextLine>): String {
        val matches = mutableListOf<Match>()
        val used = mutableSetOf<Int>()
        anchors.forEach { anchor ->
            val candidate = lines.withIndex()
                .filter { (index, line) -> index !in used && anchor.expectedText.matches(normalize(line.text)) && near(line, anchor) }
                .minByOrNull { (_, line) -> distanceScore(line, anchor) }
            if (candidate != null) {
                used.add(candidate.index)
                val line = candidate.value
                matches.add(Match(anchor.id, line.text, centerX(line), centerY(line)))
            }
        }

        val numericMatches = mutableListOf<NumericMatch>()
        lines.forEachIndexed { index, line ->
            val token = line.text.trim()
            val value = token.toIntOrNull() ?: return@forEachIndexed
            if (index in used || value !in 0..99999) return@forEachIndexed
            val x = centerX(line)
            val y = centerY(line)
            when {
                isUpperCoinPosition(line) -> {
                    used.add(index)
                    numericMatches.add(NumericMatch("upper_coin_balance_candidate", value, token, x, y))
                }
                isUpperLivesPosition(line) -> {
                    used.add(index)
                    numericMatches.add(NumericMatch("upper_lives_candidate", value, token, x, y))
                }
                isBottomTowerBarPosition(line) && value in TOWER_PRICES -> {
                    used.add(index)
                    numericMatches.add(NumericMatch("tower_price_candidate", value, token, x, y))
                }
            }
        }

        val unclassifiedNumeric = lines.filterIndexed { index, line ->
            index !in used && Regex("\\d").containsMatchIn(line.text)
        }
        return buildString {
            append("Kingdom Fight reference-layout calibration (720×1604 baseline):\\n")
            if (matches.isEmpty()) append("- No known text anchors matched. Layout may differ; do not infer controls.\\n")
            else matches.forEach { match ->
                append("- ").append(match.id).append(": matched \\"").append(match.text)
                    .append("\\" near x ").append(match.centerX).append("%, y ").append(match.centerY).append("%\\n")
            }
            if (numericMatches.isEmpty()) append("- No numeric HUD/tower candidates matched calibrated positions.\\n")
            else numericMatches.forEach { match ->
                append("- ").append(match.id).append(": ").append(match.value)
                    .append(" at x ").append(match.centerX).append("%, y ").append(match.centerY).append("%")
                if (match.id == "upper_coin_balance_candidate" && match.value == 500) append(" (matches the reported starting balance)")
                append("\\n")
            }
            if (numericMatches.none { it.id == "tower_price_candidate" }) {
                append("- No exact tower price token (100, 150, 250, 500) was isolated in the bottom tower bar.\\n")
            }
            append("- Unclassified numeric OCR: ")
            if (unclassifiedNumeric.isEmpty()) append("none.\\n")
            else append(unclassifiedNumeric.joinToString("; ") { it.text }).append(". Kept unclassified; merged strings are not split by guesswork.\\n")
            if (matches.any { it.id == "speed_control" && normalize(it.text) == "XI" }) {
                append("- Speed OCR note: \\"XI\\" matched the X1 position but remains ambiguous, not a verified speed setting.\\n")
            }
            append("Position rules: upper numeric HUD = coins/lives; bottom tower bar = tower prices; X1/X2/X3 = speed controls. ")
            append("A value of 500 is distinguished by position. These are OCR candidates, not verified game state; no actions are triggered.")
        }
    }

    private fun normalize(text: String) = text.uppercase().replace(Regex("[^A-Z0-9 ]"), " ").trim().replace(Regex("\\s+"), " ")
    private fun centerX(line: GameTextAnalyzer.TextLine) = (line.leftPercent + line.rightPercent) / 2
    private fun centerY(line: GameTextAnalyzer.TextLine) = (line.topPercent + line.bottomPercent) / 2
    private fun near(line: GameTextAnalyzer.TextLine, anchor: Anchor): Boolean =
        kotlin.math.abs(centerX(line) - anchor.centerX) <= anchor.toleranceX &&
            kotlin.math.abs(centerY(line) - anchor.centerY) <= anchor.toleranceY
    private fun distanceScore(line: GameTextAnalyzer.TextLine, anchor: Anchor): Int =
        kotlin.math.abs(centerX(line) - anchor.centerX) + kotlin.math.abs(centerY(line) - anchor.centerY)

    private fun isUpperCoinPosition(line: GameTextAnalyzer.TextLine) =
        line.topPercent <= 5 && kotlin.math.abs(centerX(line) - 69) <= 11
    private fun isUpperLivesPosition(line: GameTextAnalyzer.TextLine) =
        line.topPercent <= 5 && kotlin.math.abs(centerX(line) - 94) <= 7
    private fun isBottomTowerBarPosition(line: GameTextAnalyzer.TextLine) =
        line.topPercent >= 90 && centerX(line) <= 75

    private val TOWER_PRICES = setOf(100, 150, 250, 500)
}
