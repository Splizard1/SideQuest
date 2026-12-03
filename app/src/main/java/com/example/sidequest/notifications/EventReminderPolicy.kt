package com.example.sidequest.notifications

/** Zero means off; -1 follows Profile. The global switch always takes priority. */
object EventReminderPolicy {
    const val DEFAULT = -1
    const val OFF = 0
    val choices = listOf(DEFAULT, 15, 30, 60, 120, 1440, OFF)

    fun effectiveMinutes(enabled: Boolean, defaultMinutes: Int, choice: Int): Int? = when {
        !enabled || choice == OFF -> null
        choice > 0 && choice in choices -> choice
        else -> defaultMinutes
    }
}
