package com.example.sidequest.community

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import com.example.sidequest.accessibility.SideQuestActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sidequest.R
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import androidx.core.net.toUri

class ModerationActivity : SideQuestActivity() {
    private lateinit var model: ModerationViewModel
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_submissions)
        if (!ModeratorPolicy.isModerator(FirebaseAuth.getInstance().currentUser?.uid)) { finish(); return }
        model = ViewModelProvider(this)[ModerationViewModel::class.java]
        findViewById<MaterialToolbar>(R.id.communityToolbar).apply {
            setTitle(R.string.moderation_title)
            setNavigationOnClickListener { finish() }
        }
        findViewById<TextView>(R.id.submissionsHelp).setText(R.string.moderation_help)
        findViewById<View>(R.id.createCommunityQuest).visibility = View.GONE
        val list = findViewById<RecyclerView>(R.id.submissionsList)
        val adapter = SubmissionAdapter { item ->
            if (model.state.value?.busy != true) showReview(item)
        }
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        findViewById<View>(R.id.retrySubmissions).setOnClickListener { model.retry() }
        model.state.observe(this) { state ->
            adapter.submitList(state.items)
            findViewById<View>(R.id.submissionsProgress).visibility =
                if (state.loading || state.busy) View.VISIBLE else View.GONE
            findViewById<TextView>(R.id.submissionsEmpty).apply {
                visibility = if (!state.loading && state.items.isEmpty() && state.error == null)
                    View.VISIBLE else View.GONE
                setText(if (state.cached) R.string.moderation_no_cache else R.string.moderation_empty)
            }
            val message = state.error ?: when {
                state.busy -> R.string.moderation_working
                state.cached -> R.string.moderation_cached
                else -> null
            }
            findViewById<TextView>(R.id.submissionsMessage).apply {
                visibility = if (message == null) View.GONE else View.VISIBLE
                message?.let { setText(it) }
            }
            findViewById<View>(R.id.retrySubmissions).apply {
                visibility = if (!state.loading && (state.error != null || state.cached)) View.VISIBLE else View.GONE
                isEnabled = !state.busy
            }
            state.notice?.let {
                Snackbar.make(list, it, Snackbar.LENGTH_LONG).show()
                model.consumeNotice()
            }
        }
    }
    private fun showReview(item: SubmissionItem) {
        val content = layoutInflater.inflate(R.layout.dialog_review_quest, null)
        val details = listOf(
            getString(R.string.moderation_creator, item.creatorName.ifBlank { item.creatorId }),
            item.category, submissionDate(item.startMillis),
            item.endMillis?.let { getString(R.string.community_ends, submissionDate(it)) },
            item.venue, item.address, submissionPrice(item.pricePence), item.description)
            .filterNotNull().joinToString("\n\n")
        content.findViewById<TextView>(R.id.moderationDetails).text = details
        content.findViewById<View>(R.id.moderationVenueButton).apply {
            visibility = if (item.latitude == null || item.longitude == null) View.GONE else View.VISIBLE
            setOnClickListener {
                val coordinates = "${item.latitude},${item.longitude}"
                openWeb("geo:$coordinates?q=" + Uri.encode("$coordinates (${item.venue})"))
            }
        }
        content.findViewById<View>(R.id.moderationBookingButton).apply {
            visibility = if (item.bookingUrl == null) View.GONE else View.VISIBLE
            setOnClickListener { item.bookingUrl?.let { openWeb(it) } }
        }
        val canApprove = model.state.value?.cached == false && item.startMillis > System.currentTimeMillis()
        val online = model.state.value?.cached == false
        val dialog = MaterialAlertDialogBuilder(this).setTitle(item.title).setView(content)
            .setPositiveButton(R.string.moderation_approve) { _, _ -> model.decide(item.id, true) }
            .setNegativeButton(R.string.moderation_decline) { _, _ -> showDecline(item) }
            .setNeutralButton(R.string.board_filter_close, null).create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).isEnabled = canApprove
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).isEnabled = online
        }
        if (!canApprove) content.findViewById<TextView>(R.id.moderationReviewHint).apply {
            visibility = View.VISIBLE
            setText(if (!online) R.string.moderation_offline else R.string.moderation_start_passed)
        }
        dialog.show()
    }
    private fun showDecline(item: SubmissionItem) {
        val content = layoutInflater.inflate(R.layout.dialog_decline_quest, null)
        val input = content.findViewById<TextInputEditText>(R.id.declineReason)
        val inputLayout = content.findViewById<TextInputLayout>(R.id.declineReasonLayout)
        val dialog = MaterialAlertDialogBuilder(this).setTitle(R.string.moderation_decline_title)
            .setView(content).setPositiveButton(R.string.moderation_decline, null)
            .setNegativeButton(android.R.string.cancel, null).create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = input.text?.toString()?.trim().orEmpty()
                if (reason.length !in 3..500) inputLayout.error = getString(R.string.moderation_reason_error)
                else { model.decide(item.id, false, reason); dialog.dismiss() }
            }
        }
        dialog.show()
    }
    private fun openWeb(address: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, address.toUri())) }
        catch (_: ActivityNotFoundException) {
            Snackbar.make(findViewById(R.id.submissionsList), R.string.booking_browser_unavailable,
                Snackbar.LENGTH_LONG).show()
        }
    }
    override fun onStart() {
        super.onStart()
        if (!ModeratorPolicy.isModerator(FirebaseAuth.getInstance().currentUser?.uid)) {
            Toast.makeText(this, R.string.moderation_forbidden, Toast.LENGTH_SHORT).show(); finish()
        } else if (::model.isInitialized) model.start()
    }
    override fun onStop() { if (::model.isInitialized) model.stop(); super.onStop() }
}
