package com.example.sidequest.community

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import com.example.sidequest.accessibility.SideQuestActivity
import androidx.lifecycle.ViewModelProvider
import com.example.sidequest.R
import com.example.sidequest.auth.LoginActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar
import java.util.TimeZone

class CreateQuestActivity : SideQuestActivity() {
    private lateinit var model: CreateQuestViewModel
    private var navigating = false
    private val locationPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            model.latitude = result.data?.getDoubleExtra("latitude", Double.NaN)
            model.longitude = result.data?.getDoubleExtra("longitude", Double.NaN)
            updateSelections()
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_quest)
        model = ViewModelProvider(this)[CreateQuestViewModel::class.java]
        findViewById<MaterialToolbar>(R.id.communityToolbar).setNavigationOnClickListener { finish() }
        findViewById<MaterialAutoCompleteTextView>(R.id.communityCategory).setAdapter(
            ArrayAdapter(this, android.R.layout.simple_list_item_1, QuestSubmission.CATEGORIES))
        findViewById<MaterialButton>(R.id.communityStart).setOnClickListener { chooseDate(false) }
        findViewById<MaterialButton>(R.id.communityEnd).setOnClickListener { chooseDate(true) }
        findViewById<MaterialButton>(R.id.communityClearEnd).setOnClickListener {
            model.endMillis = null; updateSelections()
        }
        findViewById<MaterialButton>(R.id.communityLocation).setOnClickListener {
            locationPicker.launch(Intent(this, QuestLocationActivity::class.java).apply {
                putExtra("address", text(R.id.communityAddress))
                model.latitude?.let { putExtra("latitude", it) }
                model.longitude?.let { putExtra("longitude", it) }
            })
        }

        val priceLayout = findViewById<TextInputLayout>(R.id.communityPriceLayout)
        val freeEntry = findViewById<MaterialCheckBox>(R.id.communityFree)
        priceLayout.visibility = if (freeEntry.isChecked) View.GONE else View.VISIBLE
        freeEntry.setOnCheckedChangeListener { _, free ->
            priceLayout.visibility = if (free) View.GONE else View.VISIBLE
            if (free) priceLayout.error = null
        }
        findViewById<MaterialButton>(R.id.communitySubmit).setOnClickListener {
            model.submit(QuestSubmission(text(R.id.communityTitle), text(R.id.communityDescription),
                findViewById<MaterialAutoCompleteTextView>(R.id.communityCategory).text.toString(),
                model.startMillis, model.endMillis, text(R.id.communityVenue), text(R.id.communityAddress),
                model.latitude, model.longitude,
                findViewById<MaterialCheckBox>(R.id.communityFree).isChecked,
                text(R.id.communityPrice), text(R.id.communityBooking),
                findViewById<MaterialCheckBox>(R.id.communityConsent).isChecked))
        }
        model.state.observe(this) { state ->
            val ids = listOf(R.id.communityTitle, R.id.communityDescription, R.id.communityCategory,
                R.id.communityStart, R.id.communityEnd, R.id.communityClearEnd, R.id.communityVenue,
                R.id.communityAddress, R.id.communityLocation, R.id.communityFree, R.id.communityPrice,
                R.id.communityBooking, R.id.communityConsent, R.id.communitySubmit)
            ids.forEach { findViewById<View>(it).isEnabled = !state.busy && !state.submitted }
            findViewById<View>(R.id.communityProgress).visibility = if (state.busy) View.VISIBLE else View.GONE
            val error = state.error ?: state.problem?.let { problemText(it) }
            val inputLayouts = listOf(R.id.communityTitleLayout, R.id.communityDescriptionLayout,
                R.id.communityCategoryLayout, R.id.communityVenueLayout, R.id.communityAddressLayout,
                R.id.communityPriceLayout, R.id.communityBookingLayout)
            inputLayouts.forEach { findViewById<TextInputLayout>(it).error = null }
            val invalidInput = when (state.problem) {
                QuestSubmission.Problem.TITLE -> R.id.communityTitleLayout
                QuestSubmission.Problem.DESCRIPTION -> R.id.communityDescriptionLayout
                QuestSubmission.Problem.CATEGORY -> R.id.communityCategoryLayout
                QuestSubmission.Problem.VENUE -> R.id.communityVenueLayout
                QuestSubmission.Problem.ADDRESS -> R.id.communityAddressLayout
                QuestSubmission.Problem.PRICE -> R.id.communityPriceLayout
                QuestSubmission.Problem.URL -> R.id.communityBookingLayout
                else -> null
            }
            if (invalidInput != null && error != null) {
                findViewById<TextInputLayout>(invalidInput).apply {
                    this.error = getString(error)
                    editText?.requestFocus()
                }
            }
            findViewById<TextView>(R.id.communityFeedback).apply {
                visibility = if (error == null) View.GONE else View.VISIBLE
                error?.let { setText(it) }
            }
            if (state.submitted && !navigating) {
                navigating = true
                startActivity(Intent(this, MySubmissionsActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra("submission_received", true)
                    putExtra("existing_submission", state.existingSubmission)
                })
                finish()
            }
        }
        updateSelections()
    }
    private fun text(id: Int) = findViewById<TextInputEditText>(id).text?.toString().orEmpty()
    private fun updateSelections() {
        findViewById<MaterialButton>(R.id.communityStart).text = model.startMillis?.let { submissionDate(it) }
            ?: getString(R.string.community_choose_start)
        findViewById<MaterialButton>(R.id.communityEnd).text = model.endMillis?.let { submissionDate(it) }
            ?: getString(R.string.community_choose_end)
        findViewById<View>(R.id.communityClearEnd).visibility = if (model.endMillis == null) View.GONE else View.VISIBLE
        findViewById<MaterialButton>(R.id.communityLocation).setText(
            if (model.latitude != null && model.longitude != null) R.string.community_location_selected
            else R.string.community_choose_location)
    }
    private fun chooseDate(end: Boolean) {
        val initial = Calendar.getInstance(TimeZone.getTimeZone("Europe/London")).apply {
            timeInMillis = (if (end) model.endMillis ?: model.startMillis else model.startMillis)
                ?: System.currentTimeMillis()
        }
        DatePickerDialog(this, { _, year, month, day ->
            TimePickerDialog(this, { _, hour, minute ->
                val selected = Calendar.getInstance(TimeZone.getTimeZone("Europe/London")).apply {
                    clear(); isLenient = false; set(year, month, day, hour, minute, 0)
                }
                try {
                    val millis = selected.timeInMillis
                    if (end) model.endMillis = millis else model.startMillis = millis
                    updateSelections()
                } catch (_: IllegalArgumentException) {
                    Snackbar.make(findViewById(R.id.communityStart), R.string.community_invalid_local_time,
                        Snackbar.LENGTH_LONG).show()
                }
            }, initial.get(Calendar.HOUR_OF_DAY), initial.get(Calendar.MINUTE), true).show()
        }, initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), initial.get(Calendar.DAY_OF_MONTH)).show()
    }
    private fun problemText(problem: QuestSubmission.Problem) = when (problem) {
        QuestSubmission.Problem.TITLE -> R.string.community_bad_title
        QuestSubmission.Problem.DESCRIPTION -> R.string.community_bad_description
        QuestSubmission.Problem.CATEGORY -> R.string.community_bad_category
        QuestSubmission.Problem.START -> R.string.community_bad_start
        QuestSubmission.Problem.END -> R.string.community_bad_end
        QuestSubmission.Problem.VENUE -> R.string.community_bad_venue
        QuestSubmission.Problem.ADDRESS -> R.string.community_bad_address
        QuestSubmission.Problem.LOCATION -> R.string.community_bad_location
        QuestSubmission.Problem.PRICE -> R.string.community_bad_price
        QuestSubmission.Problem.URL -> R.string.community_bad_url
        QuestSubmission.Problem.CONSENT -> R.string.community_bad_consent
    }
    override fun onStart() {
        super.onStart()
        if (FirebaseAuth.getInstance().currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }); finish()
        }
    }
}
