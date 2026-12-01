package com.example.sidequest.progress

data class AttendedEvent(val id: String, val category: String)
enum class AchievementKind { FIRST_LOGIN, FIRST_ADVENTURE, SEASONED_ADVENTURER, VARIETY_EXPLORER }
data class AchievementProgress(val kind: AchievementKind, val current: Int, val target: Int) {
    val unlocked: Boolean get() = current >= target
    val displayedProgress: Int get() = current.coerceAtMost(target)
}


object Achievements {
    // Firebase's authenticated session establishes login
    fun login(hasAuthenticatedSession: Boolean) = AchievementProgress(
        AchievementKind.FIRST_LOGIN, if (hasAuthenticatedSession) 1 else 0, 1)

    fun calculate(records: List<AttendedEvent>): List<AchievementProgress> {
        val distinct = records.filter { it.id.isNotBlank() }.distinctBy { it.id }
        val mainCategories = setOf("Music", "Sports", "Arts & Theatre", "Film", "Miscellaneous",
            "Food & Drink", "Outdoors", "Community")
        val categories = distinct.map { it.category.trim().let { category ->
            if (category == "Comedy") "Arts & Theatre" else category
        } }.filter { it in mainCategories }.toSet()
        return listOf(
            AchievementProgress(AchievementKind.FIRST_ADVENTURE, distinct.size, 1),
            AchievementProgress(AchievementKind.SEASONED_ADVENTURER, distinct.size, 5),
            AchievementProgress(AchievementKind.VARIETY_EXPLORER, categories.size, 3))
    }
}
