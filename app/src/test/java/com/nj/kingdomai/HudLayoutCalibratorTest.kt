package com.nj.kingdomai

import org.junit.Assert.assertTrue
import org.junit.Test

class HudLayoutCalibratorTest {
    private fun line(text: String, left: Int, top: Int, right: Int, bottom: Int) =
        GameTextAnalyzer.TextLine(text, left, top, right, bottom)

    @Test fun matchesReferenceControlsAndRoundIndicator() {
        val report = HudLayoutCalibrator.calibrate(listOf(
            line("NEXT", 6, 26, 13, 27), line("WAVE", 6, 27, 13, 28),
            line("ROUND 5", 75, 92, 87, 93), line("X3", 80, 94, 83, 96)
        ))
        assertTrue(report.contains("next_wave_next: matched"))
        assertTrue(report.contains("next_wave_wave: matched"))
        assertTrue(report.contains("round_indicator: matched"))
        assertTrue(report.contains("speed_control: matched"))
    }

    @Test fun acceptsRoundLabelOcrConfusionWithoutInventingWaveNumber() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("ROUNDO", 75, 92, 88, 93)))
        assertTrue(report.contains("round_label_only: matched"))
        assertTrue(!report.contains("round_indicator: matched"))
    }

    @Test fun recognisesAllThreeSpeedControls() {
        listOf("X1", "X2", "X3").forEach { speed ->
            val report = HudLayoutCalibrator.calibrate(listOf(line(speed, 80, 94, 83, 96)))
            assertTrue(report.contains("speed_control: matched"))
        }
    }

    @Test fun matchesIAsPossibleOneOnlyAtSpeedAnchorAndFlagsAmbiguity() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("XI", 80, 97, 83, 98)))
        assertTrue(report.contains("speed_control: matched"))
        assertTrue(report.contains("ambiguous OCR reading"))
    }

    @Test fun reportUsesRealLineBreaks() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("NEXT", 8, 23, 13, 24)))
        assertTrue(report.contains("baseline):\n- next_wave_next"))
        assertTrue(!report.contains("\\n- next_wave_next"))
    }

    @Test fun leavesUnknownNumbersUnclassified() {
        val report = HudLayoutCalibrator.calibrate(listOf(
            line("SO0", 65, 6, 73, 7), line("20", 91, 6, 95, 7),
            line("1000 5050SoD)", 6, 93, 55, 96)
        ))
        assertTrue(report.contains("3 text line(s) retained as unclassified"))
        assertTrue(report.contains("not mapped to coins, lives, score, or tower costs"))
    }

    @Test fun doesNotMatchKnownTextAtAnUncalibratedPosition() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("ROUND 5", 10, 40, 22, 41)))
        assertTrue(report.contains("No known text anchors matched"))
    }
}
