package com.nj.kingdomai

import org.junit.Assert.assertTrue
import org.junit.Test

class HudLayoutCalibratorTest {
    private fun line(text: String, left: Int, top: Int, right: Int, bottom: Int) =
        GameTextAnalyzer.TextLine(text, left, top, right, bottom)

    @Test
    fun matchesReferenceControlsAndRoundIndicator() {
        val report = HudLayoutCalibrator.calibrate(
            listOf(
                line("NEXT", 6, 26, 13, 27),
                line("WAVE", 6, 27, 13, 28),
                line("ROUND 5", 75, 92, 87, 93),
                line("X3", 80, 94, 83, 96)
            )
        )
        assertTrue(report.contains("next_wave_next: matched"))
        assertTrue(report.contains("next_wave_wave: matched"))
        assertTrue(report.contains("round_indicator: matched"))
        assertTrue(report.contains("speed_x3: matched"))
    }

    @Test
    fun leavesTopAndBottomNumbersUnclassified() {
        val report = HudLayoutCalibrator.calibrate(
            listOf(
                line("870", 24, 6, 35, 7),
                line("790", 66, 6, 73, 7),
                line("20", 91, 6, 95, 7),
                line("1000", 6, 94, 15, 96),
                line("1500", 20, 94, 29, 96),
                line("250", 34, 94, 43, 96),
                line("5000", 48, 95, 57, 96)
            )
        )
        assertTrue(report.contains("7 text line(s) retained as unclassified"))
        assertTrue(report.contains("not mapped to coins, lives, score, or tower costs"))
    }

    @Test
    fun doesNotMatchKnownTextAtAnUncalibratedPosition() {
        val report = HudLayoutCalibrator.calibrate(
            listOf(line("ROUND 5", 10, 40, 22, 41))
        )
        assertTrue(report.contains("No known text anchors matched"))
    }
}
