/**
 * Header: Firebase Auth-backed implementation of AuthRepository, covering email/password, Google, and anonymous guest sign-in.
 * Handles in-place guest-to-permanent-account upgrade via link-or-fallback, reauthentication, and display-name/password updates.
 * No email verification step — accounts are usable immediately after sign-up — and is the sole gateway to FirebaseAuth for the app.
 */

package com.example.lostandfound.data

import com.example.lostandfound.model.AppUser
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await

internal fun FirebaseUser.toAppUser() = AppUser(
    uid = uid,
    displayName = displayName ?: "",
    email = email ?: "",
    photoUrl = photoUrl?.toString(),
    isAnonymous = isAnonymous
)

/** Firebase Auth-backed [AuthRepository]. */
class FirebaseAuthRepository : AuthRepository {

    private val auth = FirebaseAuth.getInstance()

    private val _currentUser = MutableStateFlow(auth.currentUser?.toAppUser())
    override val currentUser: StateFlow<AppUser?> = _currentUser

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _currentUser.value = firebaseAuth.currentUser?.toAppUser()
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AppUser> = runCatching {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        result.user!!.toAppUser()
    }

    override suspend fun signUpWithEmail(email: String, password: String): Result<AppUser> = runCatching {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        result.user!!.toAppUser()
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AppUser> = runCatching {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).await()
        result.user!!.toAppUser()
    }

    override fun signOut() {
        auth.signOut()
    }

    override fun isPasswordAccount(): Boolean =
        auth.currentUser?.providerData.orEmpty().any { it.providerId == EmailAuthProvider.PROVIDER_ID }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        val credential = EmailAuthProvider.getCredential(user.email.orEmpty(), password)
        user.reauthenticate(credential).await()
    }

    override suspend fun reauthenticateWithGoogleIdToken(idToken: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        user.reauthenticate(credential).await()
    }

    override suspend fun updatePassword(newPassword: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        user.updatePassword(newPassword).await()
    }

    override suspend fun updateAuthDisplayName(displayName: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(displayName).build()).await()
        _currentUser.value = auth.currentUser?.toAppUser()
    }

    override suspend fun deleteCurrentUser(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        user.delete().await()
    }

    override suspend fun signInAnonymously(): Result<AppUser> {
        auth.currentUser?.let { return Result.success(it.toAppUser()) }
        return runCatching { auth.signInAnonymously().await().user!!.toAppUser() }
    }

    override suspend fun linkCurrentAnonymousUserWithEmail(email: String, password: String): Result<AppUser> =
        linkOrFallback(
            credential = EmailAuthProvider.getCredential(email, password),
            fallbackSignIn = { auth.signInWithEmailAndPassword(email, password).await() }
        )

    override suspend fun linkCurrentAnonymousUserWithGoogleIdToken(idToken: String): Result<AppUser> =
        linkOrFallback(
            credential = GoogleAuthProvider.getCredential(idToken, null),
            fallbackSignIn = { auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await() }
        )

    /** Links [credential] to the current (anonymous) session, preserving its uid. If that
     *  credential already belongs to a different account, Firebase throws
     *  [FirebaseAuthUserCollisionException] — recover by signing in with it directly instead
     *  (the documented Firebase recovery pattern), abandoning the anonymous session. */
    private suspend fun linkOrFallback(
        credential: AuthCredential,
        fallbackSignIn: suspend () -> AuthResult
    ): Result<AppUser> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        user.linkWithCredential(credential).await().user!!.toAppUser()
    }.recoverCatching { e ->
        if (e is FirebaseAuthUserCollisionException) fallbackSignIn().user!!.toAppUser() else throw e
    }
}
