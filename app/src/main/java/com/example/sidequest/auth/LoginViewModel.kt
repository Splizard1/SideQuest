package com.example.sidequest.auth

import com.example.sidequest.R

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

// A snapshot of what the login screen should display.
// error contains a string resource ID, or null when there is no error.
data class LoginState(
    val loading: Boolean = false,
    val authenticated: Boolean = false,
    val error: Int? = null
)

/** Keeps an in-flight request across rotation without retaining password or Activity fields. */
class LoginViewModel : ViewModel() {
    // FirebaseAuth provides account creation, sign-in and access to the current session.
    private val auth = FirebaseAuth.getInstance()
    // Only this model can change mutableState. The Activity observes the read-only LiveData.
    private val mutableState = MutableLiveData(LoginState())
    val state: LiveData<LoginState> = mutableState

    fun authenticate(email: String, password: String, register: Boolean) {
        // Ignore another tap while busy, then tell the Activity to show progress.
        if (mutableState.value?.loading == true) return
        mutableState.value = LoginState(loading = true)

        // The network operation finishes asynchronously, without blocking the UI.
        val request = if (register) {
            auth.createUserWithEmailAndPassword(email, password)
        } else {
            auth.signInWithEmailAndPassword(email, password)
        }

        // One completion handler covers both login and registration.
        // This callback belongs to the model, so a screen rotation does not detach it.
        request.addOnCompleteListener { task ->
            mutableState.value = if (task.isSuccessful) {
                LoginState(authenticated = true)
            } else {
                // Map Firebase failures to readable messages stored in strings.xml.
                val exception = task.exception
                val error = when (exception) {
                    is FirebaseNetworkException -> R.string.auth_network_error
                    is FirebaseTooManyRequestsException -> R.string.auth_too_many_requests
                    is FirebaseAuthWeakPasswordException -> R.string.auth_weak_password
                    is FirebaseAuthException -> when (exception.errorCode) {
                        "ERROR_OPERATION_NOT_ALLOWED" -> R.string.auth_provider_disabled
                        "ERROR_INVALID_EMAIL" -> R.string.auth_invalid_email
                        // Keep credential errors general rather than revealing which accounts exist.
                        else -> if (register) R.string.auth_register_failed else R.string.auth_login_failed
                    }
                    else -> R.string.auth_generic_error
                }
                // loading defaults to false, allowing the user to correct the form and retry.
                LoginState(error = error)
            }
        }
    }
}
