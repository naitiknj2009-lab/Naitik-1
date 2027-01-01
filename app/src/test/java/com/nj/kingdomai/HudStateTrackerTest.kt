package com.nj.kingdomai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HudStateTrackerTest {
    private fun reading(value: Int, x: Int = 20, y: Int = 8) =
        HudStateTracker.HudReading(value, x, y)

    @Test
    fun tracksFieldWhenValueChangesAtSameHudPosition() {
        val tracker = HudStateTracker()
        tracker.observeReadings(mapOf("coins" to reading(500)))
        tracker.observeReadings(mapOf("coins" to reading(400)))
        val report = tracker.observeReadings(mapOf("coins" to reading(420)))
        assertTrue(report.contains("coins: tracked 420"))
        assertTrue(report.contains("value changed across samples"))
    }

    @Test
    fun missingDetectionBreaksConsecutiveHistory() {
        val tracker = HudStateTracker()
        tracker.observeReadings(mapOf("coins" to reading(500)))
        tracker.observeReadings(emptyMap())
        val report = tracker.observeReadings(mapOf("coins" to reading(500)))
        assertFalse(report.contains("coins: tracked"))
    }

    @Test
    fun largePositionDriftPreventsTracking() {
        val tracker = HudStateTracker()
        tracker.observeReadings(mapOf("coins" to reading(500, 10, 10)))
        tracker.observeReadings(mapOf("coins" to reading(500, 30, 10)))
        val report = tracker.observeReadings(mapOf("coins" to reading(500, 50, 10)))
        assertFalse(report.contains("coins: tracked"))
    }

    @Test
    fun allHudFieldsStartUntracked() {
        val report = HudStateTracker().observeReadings(emptyMap())
        assertTrue(report.contains("coins: not detected"))
        assertTrue(report.contains("lives: not detected"))
        assertTrue(report.contains("wave: not detected"))
        assertTrue(report.contains("score: not detected"))
    }
}
