package com.example.sidequest.attendance

import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.example.sidequest.R
import com.example.sidequest.profile.ProfileActivity
import com.example.sidequest.progress.AchievementKind
import com.example.sidequest.progress.AdventurerProgress
import com.example.sidequest.progress.CheckInReward
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** DialogFragment preserves an open reward across rotation without awarding anything again. */
class CheckInRewardDialog : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val content = layoutInflater.inflate(R.layout.dialog_check_in_reward, null)
        val args = requireArguments()
        val level = args.getLong("level_reached", 0)
        val achievements = args.getStringArrayList("achievements").orEmpty()
        content.findViewById<TextView>(R.id.rewardXp).text = getString(
            R.string.reward_xp, AdventurerProgress.XP_PER_EVENT)
        content.findViewById<TextView>(R.id.rewardLevel).apply {
            visibility = if (level > 0) View.VISIBLE else View.GONE
            text = getString(R.string.reward_level_up, level)
        }
        content.findViewById<TextView>(R.id.rewardAchievements).apply {
            visibility = if (achievements.isEmpty()) View.GONE else View.VISIBLE
            val names = achievements.mapNotNull { value ->
                when (value) {
                    AchievementKind.FIRST_ADVENTURE.name -> getString(R.string.achievement_first_title)
                    AchievementKind.SEASONED_ADVENTURER.name -> getString(R.string.achievement_seasoned_title)
                    AchievementKind.VARIETY_EXPLORER.name -> getString(R.string.achievement_variety_title)
                    else -> null
                }
            }
            text = getString(R.string.reward_achievements, names.joinToString("\n"))
        }
        content.findViewById<TextView>(R.id.rewardSummary).text =
            if (args.containsKey("total_xp")) getString(R.string.reward_progress_summary,
                args.getLong("total_xp"), args.getLong("level"))
            else getString(R.string.reward_summary_pending)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.reward_heading)
            .setView(content)
            .setPositiveButton(R.string.reward_view_profile) { _, _ ->
                startActivity(Intent(requireContext(), ProfileActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                })
            }
            .setNegativeButton(R.string.reward_done, null)
            .create()
        dialog.setOnShowListener {
            // Follow the device's disabled-animations setting.
            val enabled = if (Build.VERSION.SDK_INT >= 26) ValueAnimator.areAnimatorsEnabled()
                else android.provider.Settings.Global.getFloat(requireContext().contentResolver,
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
            if (enabled) content.findViewById<View>(R.id.rewardSeal).apply {
                scaleX = 0.85f
                scaleY = 0.85f
                alpha = 0f
                animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(300).start()
            }
        }
        return dialog
    }
    companion object {
        const val TAG = "check_in_reward"
        fun newInstance(reward: CheckInReward) = CheckInRewardDialog().apply {
            arguments = Bundle().apply {
                reward.levelReached?.let { putLong("level_reached", it) }
                putStringArrayList("achievements", ArrayList(reward.achievements.map { it.name }))
                reward.progress?.let { putLong("total_xp", it.totalXp); putLong("level", it.level) }
            }
        }
    }
}
