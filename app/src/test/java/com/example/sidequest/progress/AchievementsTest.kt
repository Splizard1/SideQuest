package com.example.sidequest.progress

import org.junit.Assert.*
import org.junit.Test

class AchievementsTest {
    @Test fun communityCategoriesCountAndComedyIsNotAnExtraArtsCategory() {
        val community = Achievements.calculate(listOf(AttendedEvent("a", "Food & Drink"),
            AttendedEvent("b", "Outdoors"), AttendedEvent("c", "Community")))
        assertTrue(community.single { it.kind == AchievementKind.VARIETY_EXPLORER }.unlocked)
        val arts = Achievements.calculate(listOf(AttendedEvent("a", "Comedy"),
            AttendedEvent("b", "Arts & Theatre")))
        assertEquals(1, arts.single { it.kind == AchievementKind.VARIETY_EXPLORER }.current)
    }
    @Test fun loginAchievementNeedsAnAuthenticatedSessionWithoutAttendance() {
        assertFalse(Achievements.login(false).unlocked)
        assertTrue(Achievements.login(true).unlocked)
        assertEquals(AchievementKind.FIRST_LOGIN, Achievements.login(true).kind)
        assertEquals(1, Achievements.login(true).displayedProgress)
        assertTrue(Achievements.calculate(emptyList()).none { it.unlocked })
        assertEquals(0L, AdventurerProgress(0).totalXp)
    }
    @Test fun emptyAttendanceHasThreeLockedMilestones() {
        val results = Achievements.calculate(emptyList())
        assertEquals(3, results.size)
        assertTrue(results.none { it.unlocked })
        assertTrue(results.all { it.current == 0 })
    }

    @Test fun firstAndFifthDistinctCheckInsUnlockAtTheirThresholds() {
        val first = Achievements.calculate(listOf(AttendedEvent("one", "Music")))
        assertTrue(first.single { it.kind == AchievementKind.FIRST_ADVENTURE }.unlocked)
        assertFalse(first.single { it.kind == AchievementKind.SEASONED_ADVENTURER }.unlocked)
        for (count in listOf(4, 5, 8)) {
            val result = Achievements.calculate((1..count).map { AttendedEvent("event$it", "Music") })
                .single { it.kind == AchievementKind.SEASONED_ADVENTURER }
            assertEquals(count >= 5, result.unlocked)
            assertEquals(minOf(count, 5), result.displayedProgress)
        }
    }

    @Test fun duplicateAndBlankEventIdsCannotInflateMilestones() {
        val result = Achievements.calculate(listOf(
            AttendedEvent("one", "Music"), AttendedEvent("one", "Sports"),
            AttendedEvent("", "Film"), AttendedEvent(" ", "Miscellaneous")))
        assertEquals(1, result.single { it.kind == AchievementKind.SEASONED_ADVENTURER }.current)
        assertEquals(1, result.single { it.kind == AchievementKind.VARIETY_EXPLORER }.current)
    }

    @Test fun varietyCountsMainCategoriesRatherThanGenresOrUnknownFallbacks() {
        val two = Achievements.calculate(listOf(
            AttendedEvent("a", "Music"), AttendedEvent("b", "Music"),
            AttendedEvent("c", "Arts & Theatre"), AttendedEvent("d", "Comedy"),
            AttendedEvent("e", "Other"), AttendedEvent("f", "Undefined")))
            .single { it.kind == AchievementKind.VARIETY_EXPLORER }
        assertEquals(2, two.current)
        assertFalse(two.unlocked)
        val three = Achievements.calculate(listOf(AttendedEvent("a", "Music"),
            AttendedEvent("b", "Arts & Theatre"), AttendedEvent("c", "Sports")))
            .single { it.kind == AchievementKind.VARIETY_EXPLORER }
        assertTrue(three.unlocked)
    }
}
