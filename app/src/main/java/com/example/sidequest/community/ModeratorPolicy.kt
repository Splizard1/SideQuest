package com.example.sidequest.community

/** Pin the moderator to the Firebase account UID.
 * The same UID must be set in the Firestore rules. */
object ModeratorPolicy {
    const val MODERATOR_UID = "ZCBI5lpU1INBHiKvxOZS4URUOzB3"
    fun isModerator(uid: String?) = matchesUid(uid, MODERATOR_UID)
    internal fun matchesUid(uid: String?, configuredUid: String) =
        configuredUid.isNotBlank() && uid != null && uid == configuredUid
}
