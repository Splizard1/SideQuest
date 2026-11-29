package com.example.sidequest.progress

import org.junit.Assert.*
import org.junit.Test

class AdventurerProgressTest {
    @Test fun startsAtLevelOneWithNoXp() {
        val result = AdventurerProgress(0)
        assertEquals(0L, result.totalXp)
        assertEquals(1L, result.level)
        assertEquals(0, result.levelXp)
        assertEquals(300, result.xpToNextLevel)
    }
    @Test fun eachRecordedEventAddsOneHundredXp() {
        val result = AdventurerProgress(2)
        assertEquals(200L, result.totalXp)
        assertEquals(1L, result.level)
        assertEquals(200, result.levelXp)
        assertEquals(100, result.xpToNextLevel)
    }
    @Test fun levelBoundaryResetsProgressTowardsTheNextLevel() {
        val result = AdventurerProgress(3)
        assertEquals(300L, result.totalXp)
        assertEquals(2L, result.level)
        assertEquals(0, result.levelXp)
        assertEquals(400, result.xpToNextLevel)
        assertEquals(2L, AdventurerProgress(6).level)
        assertEquals(3L, AdventurerProgress(7).level)
    }
    @Test fun duplicateAndBlankIdsCannotAwardExtraXp() {
        val result = AdventurerProgress.fromEventIds(listOf("one", "one", "two", "", " "))
        assertEquals(2, result.attendedEvents)
        assertEquals(200L, result.totalXp)
    }
    @Test fun totalsUseLongArithmetic() {
        assertEquals(214748364700L, AdventurerProgress(Int.MAX_VALUE).totalXp)
        assertEquals(20L, AdventurerProgress(Int.MAX_VALUE).level)
    }
    @Test fun everyThresholdRaisesTheLevelAndIncreasesTheCost() {
        for (level in 2..AdventurerProgress.MAX_LEVEL) {
            val threshold = AdventurerProgress.thresholdForLevel(level)
            assertEquals((level - 1).toLong(), AdventurerProgress((threshold / 100 - 1).toInt()).level)
            val result = AdventurerProgress((threshold / 100).toInt())
            assertEquals(level.toLong(), result.level)
            assertEquals(0, result.levelXp)
            if (level < 20) assertEquals(300 + (level - 1) * 100, result.levelRequirement)
        }
    }
    @Test fun levelTwentyIsCappedWhileLifetimeXpKeepsGrowing() {
        assertEquals(22_800L, AdventurerProgress.thresholdForLevel(20))
        for (count in listOf(228, 229, 1000)) {
            val result = AdventurerProgress(count)
            assertTrue(result.isMaxLevel)
            assertEquals(20L, result.level)
            assertEquals(0, result.xpToNextLevel)
            assertEquals(0, result.levelRequirement)
            assertEquals(count * 100L, result.totalXp)
        }
    }
    @Test(expected = IllegalArgumentException::class)
    fun negativeAttendanceIsRejected() { AdventurerProgress(-1) }
}
