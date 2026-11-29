package com.example.sidequest.progress

/** Attendance records are the source of truth*/
data class AdventurerProgress(val attendedEvents: Int) {
    init { require(attendedEvents >= 0) }
    val totalXp: Long get() = attendedEvents.toLong() * XP_PER_EVENT
    val level: Long get() = (1..MAX_LEVEL).last { totalXp >= thresholdForLevel(it) }.toLong()
    val isMaxLevel: Boolean get() = level == MAX_LEVEL.toLong()
    val levelRequirement: Int get() = if (isMaxLevel) 0 else FIRST_LEVEL_COST + (level.toInt() - 1) * COST_INCREASE
    val levelXp: Int get() = if (isMaxLevel) 0 else (totalXp - thresholdForLevel(level.toInt())).toInt()
    val xpToNextLevel: Int get() = levelRequirement - levelXp
    companion object {
        const val XP_PER_EVENT = 100
        const val MAX_LEVEL = 20
        const val FIRST_LEVEL_COST = 300
        const val COST_INCREASE = 100

        /** Total XP required to enter a level: 0, 300, 700, 1200, ... */
        fun thresholdForLevel(level: Int): Long {
            require(level in 1..MAX_LEVEL)
            val steps = (level - 1).toLong()
            return steps * FIRST_LEVEL_COST + COST_INCREASE * steps * (steps - 1) / 2
        }
        fun fromEventIds(ids: Collection<String>) = AdventurerProgress(
            ids.filter { it.isNotBlank() }.distinct().size)
    }
}
