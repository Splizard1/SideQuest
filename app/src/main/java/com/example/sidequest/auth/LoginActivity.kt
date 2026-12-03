package com.example.sidequest.auth

import com.example.sidequest.R
import com.example.sidequest.explore.MainActivity

import android.os.Bundle
import android.content.Intent
import android.util.Patterns
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import com.example.sidequest.accessibility.SideQuestActivity
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth

/** Displays the XML login form, oginViewModel handles the Firebase requests. */
class LoginActivity : SideQuestActivity() {
    private lateinit var model: LoginViewModel
    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        // ViewModelProvider reuses the same model if the Activity is recreated on rotation.
        model = ViewModelProvider(this)[LoginViewModel::class.java]
        // Connect the Kotlin variables to the views defined in activity_login.xml.
        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        val loginButton = findViewById<MaterialButton>(R.id.loginButton)
        val registerButton = findViewById<MaterialButton>(R.id.registerButton)
        val message = findViewById<TextView>(R.id.authMessage)

        loginButton.setOnClickListener { submit(register = false) }
        registerButton.setOnClickListener { submit(register = true) }
        // The keyboard's Done action works like pressing Login.
        passwordInput.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) {
                submit(register = false)
                true
            } else false
        }

        // LiveData notifies this screen when the model changes its loading, success or error state.
        // Passing this Activity makes observation follow its lifecycle automatically.
        model.state.observe(this) { state ->
            // Stop duplicate requests and edits while Firebase is processing the current request.
            loginButton.isEnabled = !state.loading
            registerButton.isEnabled = !state.loading
            emailInput.isEnabled = !state.loading
            passwordInput.isEnabled = !state.loading
            findViewById<View>(R.id.authProgress).visibility =
                if (state.loading) View.VISIBLE else View.GONE
            // Here, an error takes priority over the progress/help text.
            message.setText(state.error ?: if (state.loading) R.string.auth_working else R.string.auth_help)
            message.setTextColor(com.google.android.material.color.MaterialColors.getColor(
                message, if (state.error != null) androidx.appcompat.R.attr.colorError
                else com.google.android.material.R.attr.colorOnSurfaceVariant))
            // Firebase also signs in a user immediately after successful registration.
            if (state.authenticated) openExplore()
        }
    }

    override fun onStart() {
        super.onStart()
        // Firebase remembers the local session between launches
        if (FirebaseAuth.getInstance().currentUser != null) openExplore()
    }

    private fun submit(register: Boolean) {
        // This also blocks repeated submissions from the keyboard while a request is running.
        if (model.state.value?.loading == true) return
        // Remove accidental spaces around the email. orEmpty() handles a null text value.
        val email = emailInput.text?.toString()?.trim().orEmpty()
        // Passwords must never be trimmed or persisted
        val password = passwordInput.text?.toString().orEmpty()
        val emailLayout = findViewById<TextInputLayout>(R.id.emailInputLayout)
        val passwordLayout = findViewById<TextInputLayout>(R.id.passwordInputLayout)
        // TextInputLayout displays validation errors underneath its input field.
        // Clear the previous errors before checking the latest input.
        emailLayout.error = null
        passwordLayout.error = null

        // Check the email's format locally
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.error = getString(R.string.auth_invalid_email)
            emailInput.requestFocus()
            return
        }
        // Registration needs at least six characters, rules enforced by firebase
        if (password.isEmpty() || (register && password.length < 6)) {
            passwordLayout.error = getString(
                if (register) R.string.auth_password_length else R.string.auth_password_required)
            passwordInput.requestFocus()
            return
        }
        // Only send the request once both fields pass the local checks.
        model.authenticate(email, password, register)
    }

    private fun openExplore() {
        // A session check and a completed request can both try to navigate so avoid opening twice.
        if (isFinishing) return
        passwordInput.text?.clear()
        startActivity(Intent(this, MainActivity::class.java).apply {
            // Replace the navigation history so Back cannot return to the login form.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}
