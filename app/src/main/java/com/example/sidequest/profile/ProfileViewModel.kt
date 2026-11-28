package com.example.sidequest.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.sidequest.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

data class ProfileState(val busy: Boolean = false, val message: Int? = null)

/** Store the editable display name on the Firebase Authentication account. */
class ProfileViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val mutableState = MutableLiveData(ProfileState())
    val state: LiveData<ProfileState> = mutableState
    val user get() = auth.currentUser
    private var cleared = false

    fun save(name: String) {
        if (state.value?.busy == true) return
        val account = user ?: return
        if (name.trim().isEmpty() || name.trim().length > 40) {
            mutableState.value = ProfileState(message = R.string.profile_invalid_name)
            return
        }
        mutableState.value = ProfileState(busy = true)
        val changes = UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()
        account.updateProfile(changes).addOnCompleteListener { result ->
            if (cleared || user?.uid != account.uid) return@addOnCompleteListener
            mutableState.value = ProfileState(message = if (result.isSuccessful)
                R.string.profile_saved else R.string.profile_save_failed)
        }
    }

    fun resetPassword() {
        if (state.value?.busy == true) return
        val account = user ?: return
        val email = account.email ?: return
        mutableState.value = ProfileState(busy = true)
        auth.sendPasswordResetEmail(email).addOnCompleteListener { result ->
            if (cleared || user?.uid != account.uid) return@addOnCompleteListener
            mutableState.value = ProfileState(message = if (result.isSuccessful)
                R.string.profile_reset_sent else R.string.profile_reset_failed)
        }
    }

    fun consumeMessage() { mutableState.value = mutableState.value?.copy(message = null) }
    override fun onCleared() { cleared = true; super.onCleared() }
}
