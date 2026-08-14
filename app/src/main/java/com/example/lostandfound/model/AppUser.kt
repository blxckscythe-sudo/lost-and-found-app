package com.example.lostandfound.model

/** App-facing view of the signed-in Firebase user. */
data class AppUser(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String?,
    /** True for a guest session created via [com.example.lostandfound.data.AuthRepository.signInAnonymously] —
     *  has a valid uid (so it can report items) but no real identity until it's linked to a
     *  permanent account. */
    val isAnonymous: Boolean = false
)
