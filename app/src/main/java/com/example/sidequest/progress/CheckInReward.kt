package com.example.sidequest.progress

/** A presentation summary for a newly created attendance record, not an extra XP award. */
data class CheckInReward(
    val progress: AdventurerProgress? = null,
    val levelReached: Long? = null,
    val achievements: List<AchievementKind> = emptyList()
) {
    companion object {
        fun calculate(eventId: String, records: List<AttendedEvent>, created: Boolean): CheckInReward? {
            if (!created) return null
            val after = records.filter { it.id.isNotBlank() }.distinctBy { it.id }
            if (after.none { it.id == eventId }) return CheckInReward()
            val before = after.filterNot { it.id == eventId }
            val oldProgress = AdventurerProgress(before.size)
            val newProgress = AdventurerProgress(after.size)
            val previousUnlocks = Achievements.calculate(before).filter { it.unlocked }.map { it.kind }.toSet()
            val newUnlocks = Achievements.calculate(after).filter { it.unlocked && it.kind !in previousUnlocks }
            return CheckInReward(newProgress,
                newProgress.level.takeIf { it > oldProgress.level }, newUnlocks.map { it.kind })
        }
    }
}
