package com.example.sidequest.progress

import org.junit.Assert.*
import org.junit.Test

class CheckInRewardTest {
    @Test fun existingRecordNeverReplaysReward() {
        assertNull(CheckInReward.calculate("one", listOf(AttendedEvent("one", "Music")), created = false))
    }

    @Test fun firstCheckInUnlocksOnlyFirstAdventure() {
        val reward = CheckInReward.calculate("one", listOf(AttendedEvent("one", "Music")), true)!!
        assertEquals(100L, reward.progress!!.totalXp)
        assertNull(reward.levelReached)
        assertEquals(listOf(AchievementKind.FIRST_ADVENTURE), reward.achievements)
    }

    @Test fun thirdCheckInCanLevelUpAndUnlockVarietyTogether() {
        val records = listOf(AttendedEvent("one", "Music"), AttendedEvent("two", "Sports"),
            AttendedEvent("three", "Arts & Theatre"))
        val reward = CheckInReward.calculate("three", records, true)!!
        assertEquals(2L, reward.levelReached)
        assertEquals(listOf(AchievementKind.VARIETY_EXPLORER), reward.achievements)
    }

    @Test fun fifthCheckInUnlocksSeasonedWithoutReplayingFirstAdventure() {
        val records = (1..5).map { AttendedEvent("event$it", "Music") }
        val reward = CheckInReward.calculate("event5", records, true)!!
        assertEquals(listOf(AchievementKind.SEASONED_ADVENTURER), reward.achievements)
        assertNull(reward.levelReached)
        assertEquals(500L, reward.progress!!.totalXp)
    }

    @Test fun missingHistoryShowsNoInventedLevelOrAchievement() {
        val reward = CheckInReward.calculate("one", emptyList(), true)!!
        assertNull(reward.progress)
        assertNull(reward.levelReached)
        assertTrue(reward.achievements.isEmpty())
    }

    @Test fun duplicateIdsAndMaximumLevelAreHandled() {
        val records = (1..229).map { AttendedEvent("event$it", "Music") }
        val reward = CheckInReward.calculate("event229", records + records, true)!!
        assertEquals(22900L, reward.progress!!.totalXp)
        assertEquals(20L, reward.progress.level)
        assertNull(reward.levelReached)
        assertTrue(reward.achievements.isEmpty())
    }
}
