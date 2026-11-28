package com.example.sidequest

import android.app.Application
import com.example.sidequest.notifications.QuestNotifications

class SideQuestApplication : Application() {
    private lateinit var reminderSync: com.example.sidequest.notifications.QuestReminderSync
    override fun onCreate() {
        super.onCreate()
        QuestNotifications.createChannel(this)
        reminderSync = com.example.sidequest.notifications.QuestReminderSync(this)
        reminderSync.start()
    }
}
