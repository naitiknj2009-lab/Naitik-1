package com.nj.kingdomai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HudLayoutCalibratorTest {
    private fun line(text: String, left: Int, top: Int, right: Int, bottom: Int) =
        GameTextAnalyzer.TextLine(text, left, top, right, bottom)

    @Test fun matchesReferenceControlsAndRoundIndicator() {
        val report = HudLayoutCalibrator.calibrate(listOf(
            line("NEXT", 6, 23, 13, 24), line("WAVE", 6, 24, 13, 25),
            line("ROUND 5", 75, 92, 87, 93), line("X3", 80, 97, 83, 98)
        ))
        assertTrue(report.contains("next_wave_next: matched"))
        assertTrue(report.contains("next_wave_wave: matched"))
        assertTrue(report.contains("round_indicator: matched"))
        assertTrue(report.contains("speed_control: matched"))
    }

    @Test fun upper500IsCoinBalanceNotTowerPrice() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("500", 65, 1, 73, 2)))
        assertTrue(report.contains("upper_coin_balance_candidate: 500"))
        assertFalse(report.contains("tower_price_candidate: 500"))
        assertTrue(report.contains("starting balance"))
    }

    @Test fun upper20IsLivesCandidate() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("20", 91, 1, 96, 2)))
        assertTrue(report.contains("upper_lives_candidate: 20"))
    }

    @Test fun bottom500IsTowerPriceNotCoinBalance() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("500", 65, 97, 73, 98)))
        assertTrue(report.contains("tower_price_candidate: 500"))
        assertFalse(report.contains("upper_coin_balance_candidate"))
    }

    @Test fun recognisesExactTowerPricesInBottomBar() {
        val report = HudLayoutCalibrator.calibrate(listOf(
            line("100", 6, 97, 14, 98), line("150", 22, 97, 29, 98),
            line("250", 32, 97, 40, 98), line("500", 65, 97, 73, 98)
        ))
        assertTrue(report.contains("tower_price_candidate: 100"))
        assertTrue(report.contains("tower_price_candidate: 150"))
        assertTrue(report.contains("tower_price_candidate: 250"))
        assertTrue(report.contains("tower_price_candidate: 500"))
    }

    @Test fun doesNotGuessMergedOrMisreadTowerPrices() {
        val report = HudLayoutCalibrator.calibrate(listOf(
            line("1000", 6, 97, 14, 98), line("1500250", 22, 97, 40, 98)
        ))
        assertFalse(report.contains("tower_price_candidate"))
        assertTrue(report.contains("1000"))
        assertTrue(report.contains("1500250"))
    }

    @Test fun acceptsRoundLabelOcrConfusionWithoutInventingWaveNumber() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("ROUNDO", 75, 92, 88, 93)))
        assertTrue(report.contains("round_label_only: matched"))
        assertFalse(report.contains("round_indicator: matched"))
    }

    @Test fun recognisesAllThreeSpeedControls() {
        listOf("X1", "X2", "X3").forEach { speed ->
            val report = HudLayoutCalibrator.calibrate(listOf(line(speed, 80, 97, 83, 98)))
            assertTrue(report.contains("speed_control: matched"))
        }
    }

    @Test fun matchesIAsPossibleOneOnlyAtSpeedAnchorAndFlagsAmbiguity() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("XI", 80, 97, 83, 98)))
        assertTrue(report.contains("speed_control: matched"))
        assertTrue(report.contains("ambiguous, not a verified speed setting"))
    }

    @Test fun reportUsesRealLineBreaks() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("NEXT", 8, 23, 13, 24)))
        assertTrue(report.contains("baseline):\n- next_wave_next"))
        assertFalse(report.contains("\\n- next_wave_next"))
    }

    @Test fun leavesUnknownNumbersUnclassified() {
        val report = HudLayoutCalibrator.calibrate(listOf(
            line("SO0", 65, 6, 73, 7), line("20", 91, 6, 95, 7),
            line("1000 5050SoD)", 6, 93, 55, 96)
        ))
        assertTrue(report.contains("Unclassified numeric OCR"))
        assertTrue(report.contains("1000 5050SoD)"))
    }

    @Test fun doesNotMatchKnownTextAtAnUncalibratedPosition() {
        val report = HudLayoutCalibrator.calibrate(listOf(line("ROUND 5", 10, 40, 22, 41)))
        assertTrue(report.contains("No known text anchors matched"))
    }
}
