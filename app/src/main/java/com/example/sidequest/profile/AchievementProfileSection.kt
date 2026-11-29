package com.example.sidequest.profile

import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.sidequest.R
import com.example.sidequest.progress.AchievementKind
import com.example.sidequest.progress.AchievementProgress
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.LinearProgressIndicator

/** Reusable badge cards - status text shows the state as well as colour. */
class AchievementProfileSection(private val activity: AppCompatActivity) {
    private val container = activity.findViewById<LinearLayout>(R.id.profileAchievements)
    private val kinds = AchievementKind.entries.toList()
    private val cards = kinds.associateWith { kind ->
        val card = activity.layoutInflater.inflate(R.layout.item_achievement, container, false) as MaterialCardView
        val title = when (kind) {
            AchievementKind.FIRST_LOGIN -> R.string.achievement_login_title
            AchievementKind.FIRST_ADVENTURE -> R.string.achievement_first_title
            AchievementKind.SEASONED_ADVENTURER -> R.string.achievement_seasoned_title
            AchievementKind.VARIETY_EXPLORER -> R.string.achievement_variety_title
        }
        val description = when (kind) {
            AchievementKind.FIRST_LOGIN -> R.string.achievement_login_description
            AchievementKind.FIRST_ADVENTURE -> R.string.achievement_first_description
            AchievementKind.SEASONED_ADVENTURER -> R.string.achievement_seasoned_description
            AchievementKind.VARIETY_EXPLORER -> R.string.achievement_variety_description
        }
        card.findViewById<TextView>(R.id.achievementTitle).setText(title)
        card.findViewById<TextView>(R.id.achievementDescription).setText(description)
        container.addView(card)
        card
    }

    fun render(progress: List<AchievementProgress>?) {
        // Show the login badge even when attendance is unavailable or still loading.
        val login = com.example.sidequest.progress.Achievements.login(
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null)
        activity.findViewById<TextView>(R.id.achievementSummary).text = if (progress == null)
            activity.getString(R.string.achievements_attendance_pending)
            else activity.getString(R.string.achievements_summary,
                progress.count { it.unlocked } + if (login.unlocked) 1 else 0, kinds.size)
        cards.forEach { (kind, card) ->
            val achievement = if (kind == AchievementKind.FIRST_LOGIN) login
                else progress?.firstOrNull { it.kind == kind }
            val unlocked = achievement?.unlocked == true
            fun colour(id: Int) = ContextCompat.getColor(activity, id)
            val text = colour(if (unlocked) R.color.light_cream else R.color.dark_ink)
            val accent = colour(if (unlocked) R.color.antique_gold else R.color.warm_brown)
            card.setCardBackgroundColor(colour(if (unlocked) R.color.forest_green else R.color.parchment))
            card.strokeColor = colour(if (unlocked) R.color.antique_gold else R.color.parchment_border)
            card.strokeWidth = ((if (unlocked) 2 else 1) * activity.resources.displayMetrics.density).toInt()
            card.findViewById<TextView>(R.id.achievementTitle).setTextColor(text)
            card.findViewById<TextView>(R.id.achievementDescription).setTextColor(text)
            card.findViewById<ImageView>(R.id.achievementIcon).setColorFilter(accent)
            card.findViewById<TextView>(R.id.achievementStatus).apply {
                setTextColor(accent)
                this.text = when {
                    achievement == null -> activity.getString(R.string.achievement_unknown)
                    unlocked -> activity.getString(R.string.achievement_unlocked)
                    else -> activity.getString(R.string.achievement_locked_progress,
                        achievement.displayedProgress, achievement.target)
                }
            }
            card.findViewById<LinearProgressIndicator>(R.id.achievementBar).apply {
                visibility = if (achievement == null) View.GONE else View.VISIBLE
                max = achievement?.target ?: 1
                setProgressCompat(achievement?.displayedProgress ?: 0, false)
                setIndicatorColor(accent)
                trackColor = colour(if (unlocked) R.color.sage_green else R.color.parchment_border)
                contentDescription = activity.getString(R.string.achievement_progress_accessibility,
                    achievement?.displayedProgress ?: 0, achievement?.target ?: 1)
            }
        }
    }
}
