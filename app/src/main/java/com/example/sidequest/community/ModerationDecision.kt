package com.example.sidequest.community

/** Only pending quests can receive a decision. Event contents are not edited here. */
object ModerationDecision {
    enum class Problem { ALREADY_REVIEWED, START_PASSED, REASON }
    fun problem(status: String, startMillis: Long, approve: Boolean, reason: String, now: Long): Problem? = when {
        status != "pending" -> Problem.ALREADY_REVIEWED
        approve && startMillis <= now -> Problem.START_PASSED
        !approve && reason.trim().length !in 3..500 -> Problem.REASON
        else -> null
    }
}
