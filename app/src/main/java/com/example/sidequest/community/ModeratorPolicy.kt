package com.example.sidequest.community

import com.example.sidequest.BuildConfig

/** Pin the moderator to the Firebase account UID.
 * The same UID must be set in the Firestore rules. */
object ModeratorPolicy {
    const val MODERATOR_UID = BuildConfig.MODERATOR_UID
    fun isModerator(uid: String?) = matchesUid(uid, MODERATOR_UID)
    internal fun matchesUid(uid: String?, configuredUid: String) =
        configuredUid.isNotBlank() && uid != null && uid == configuredUid
}
