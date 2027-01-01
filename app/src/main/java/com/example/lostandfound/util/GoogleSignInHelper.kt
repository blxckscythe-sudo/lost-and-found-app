/**
 * Header: Credential Manager based Google Sign-In. Replaces the deprecated
 * GoogleSignInClient / GoogleSignInOptions API: shows the system account picker via
 * Credential Manager and returns a Google ID token for Firebase Auth
 * (see FirebaseAuthRepository.signInWithGoogleIdToken).
 */

package com.example.lostandfound.util

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * Runs the Credential Manager Google sign-in flow and returns the Google ID token.
 *
 * @param serverClientId the OAuth web client ID (`R.string.default_web_client_id`)
 * @throws GetCredentialException if the user cancels (`GetCredentialCancellationException`
 *   subclass) or no credential is available — callers should treat cancellation as a
 *   silent no-op and surface other failures via `errorMessage`.
 * @throws IllegalStateException if the returned credential is not a Google ID token.
 */
suspend fun getGoogleIdToken(context: Context, serverClientId: String): String {
    val credentialManager = CredentialManager.create(context)

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(serverClientId)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    val result = credentialManager.getCredential(context, request)
    val credential = result.credential

    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        return GoogleIdTokenCredential.createFrom(credential.data).idToken
    }

    error("Unexpected credential type: ${credential.type}")
}
