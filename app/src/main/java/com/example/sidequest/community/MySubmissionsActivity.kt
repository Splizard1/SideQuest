package com.example.sidequest.community

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.example.sidequest.accessibility.SideQuestActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.sidequest.R
import com.example.sidequest.auth.LoginActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import java.text.NumberFormat
import java.util.Locale

fun submissionStatus(status: String): Int = when (status) {
    "approved" -> R.string.community_approved
    "rejected" -> R.string.community_rejected
    "cancelled" -> R.string.event_status_cancelled
    else -> R.string.community_pending
}
fun submissionPrice(pence: Long): String = if (pence == 0L) "Free entry"
    else NumberFormat.getCurrencyInstance(Locale.UK).format(pence / 100.0)

class MySubmissionsActivity : SideQuestActivity() {
    private lateinit var model: MySubmissionsViewModel
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_submissions)
        model = ViewModelProvider(this)[MySubmissionsViewModel::class.java]
        findViewById<MaterialToolbar>(R.id.communityToolbar).setNavigationOnClickListener { finish() }
        findViewById<View>(R.id.createCommunityQuest).setOnClickListener {
            startActivity(Intent(this, CreateQuestActivity::class.java))
        }
        val list = findViewById<RecyclerView>(R.id.submissionsList)
        val adapter = SubmissionAdapter { item ->
            if (model.state.value?.cancelling == true) return@SubmissionAdapter
            val details = listOf(getString(submissionStatus(item.status)), item.category,
                submissionDate(item.startMillis), item.endMillis?.let { getString(R.string.community_ends, submissionDate(it)) },
                item.venue, item.address, submissionPrice(item.pricePence), item.description,
                item.rejectionReason?.let { getString(R.string.moderation_declined_reason, it) },
                item.cancellationReason?.let { getString(R.string.community_cancelled_reason, it) })
                .filterNotNull().joinToString("\n\n")
            val preview = MaterialAlertDialogBuilder(this).setTitle(item.title).setMessage(details)
                .setPositiveButton(android.R.string.ok, null)
            if (CommunityCancellation.canCancel(item.status)) {
                preview.setNeutralButton(R.string.community_cancel_action) { _, _ -> confirmCancellation(item) }
            }
            preview.show()
        }
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        findViewById<View>(R.id.retrySubmissions).setOnClickListener { model.retry() }
        model.state.observe(this) { state ->
            adapter.submitList(state.items)
            findViewById<View>(R.id.submissionsProgress).visibility =
                if (state.cancelling || (state.loading && state.items.isEmpty())) View.VISIBLE else View.GONE
            findViewById<TextView>(R.id.submissionsEmpty).apply {
                visibility = if (!state.loading && state.items.isEmpty() &&
                    (state.message == null || state.cached)) View.VISIBLE else View.GONE
                setText(if (state.cached) R.string.community_no_cache else R.string.community_empty)
            }
            findViewById<TextView>(R.id.submissionsMessage).apply {
                visibility = if (state.message == null) View.GONE else View.VISIBLE
                state.message?.let { setText(it) }
            }
            findViewById<View>(R.id.retrySubmissions).apply {
                visibility = if (!state.loading && state.retry) View.VISIBLE else View.GONE
                isEnabled = !state.cancelling
            }
            state.notice?.let {
                Snackbar.make(list, it, Snackbar.LENGTH_LONG).show()
                model.consumeNotice()
            }
        }
        showReceipt()
    }
    private fun confirmCancellation(item: SubmissionItem) {
        val content = layoutInflater.inflate(R.layout.dialog_decline_quest, null)
        val input = content.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.declineReason)
        val inputLayout = content.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.declineReasonLayout)
        inputLayout.hint = getString(R.string.community_cancel_reason_hint)
        inputLayout.helperText = getString(R.string.community_cancel_reason_help)
        val dialog = MaterialAlertDialogBuilder(this).setTitle(R.string.community_cancel_confirm)
            .setView(content).setPositiveButton(R.string.community_cancel_action, null)
            .setNegativeButton(R.string.community_keep_quest, null).create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val reason = input.text?.toString().orEmpty()
                if (!CommunityCancellation.validReason(reason)) inputLayout.error = getString(R.string.community_cancel_reason_error)
                else { model.cancelQuest(item.id, reason); dialog.dismiss() }
            }
        }
        dialog.show()
    }

    private fun showReceipt() {
        if (intent.getBooleanExtra("submission_received", false)) {
            intent.removeExtra("submission_received")
            Snackbar.make(findViewById(R.id.submissionsList),
                if (intent.getBooleanExtra("existing_submission", false)) R.string.community_already_received
                else R.string.community_received, Snackbar.LENGTH_LONG).show()
        }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); showReceipt() }
    override fun onStart() {
        super.onStart()
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }); finish()
        } else model.start()
    }
    override fun onStop() { model.stop(); super.onStop() }
}

internal class SubmissionAdapter(private val click: (SubmissionItem) -> Unit) :
    ListAdapter<SubmissionItem, SubmissionAdapter.Holder>(object : DiffUtil.ItemCallback<SubmissionItem>() {
        override fun areItemsTheSame(old: SubmissionItem, new: SubmissionItem) = old.id == new.id
        override fun areContentsTheSame(old: SubmissionItem, new: SubmissionItem) = old == new
    }) {
    init { stateRestorationPolicy = StateRestorationPolicy.PREVENT_WHEN_EMPTY }
    class Holder(view: View) : RecyclerView.ViewHolder(view)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_submission, parent, false))
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        holder.itemView.findViewById<TextView>(R.id.submissionTitle).text = item.title
        holder.itemView.findViewById<TextView>(R.id.submissionSummary).text =
            listOf(item.category, submissionDate(item.startMillis), item.venue).joinToString("\n")
        holder.itemView.findViewById<Chip>(R.id.submissionStatus).setText(submissionStatus(item.status))
        holder.itemView.setOnClickListener { click(item) }
    }
}
