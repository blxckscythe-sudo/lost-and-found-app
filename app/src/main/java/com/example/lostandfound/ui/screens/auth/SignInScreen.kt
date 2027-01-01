/**
 * Header: Renders the top-level Sign In screen, reached from Start or a registration-required prompt.
 * Offers Email sign-in (via EmailAuthScreen) and inline Google sign-in, and shows the optional phone-number prompt after a fresh Google sign-in.
 * Backed by SignInViewModel, which upgrades an existing guest session in place rather than starting a separate account.
 */

package com.example.lostandfound.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.lostandfound.R
import com.example.lostandfound.ui.components.AppLogo
import com.example.lostandfound.ui.components.PhoneNumberPromptDialog
import com.example.lostandfound.util.PhonePromptPreference
import com.example.lostandfound.util.getGoogleIdToken
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import kotlinx.coroutines.launch

/**
 * Full sign-in/registration screen, reached from the Start screen's "Sign In / Register" entry
 * (or from a registration-required prompt while browsing as a guest). Offers Email sign-in
 * (goes to [EmailAuthScreen]) and Google sign-in (handled inline via Credential
 * Manager — see [getGoogleIdToken]). If the current session is a guest (anonymous)
 * one, [SignInViewModel] upgrades it in place via account linking instead of starting a new,
 * separate account — see [SignInViewModel.signInWithGoogle].
 */
@Composable
fun SignInScreen(
    onSignedIn: () -> Unit,
    onEmailAuthClick: () -> Unit,
    viewModel: SignInViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val webClientId = stringResource(R.string.default_web_client_id)
    val coroutineScope = rememberCoroutineScope()

    fun launchGoogleSignIn() {
        coroutineScope.launch {
            try {
                val idToken = getGoogleIdToken(context, webClientId)
                viewModel.signInWithGoogle(idToken, context) {
                    // Navigate only if no one-time phone prompt is pending — the dialog below
                    // handles navigating onward once it's resolved.
                    if (viewModel.pendingPhonePromptUid == null) onSignedIn()
                }
            } catch (e: GetCredentialCancellationException) {
                // User cancelled the account picker — leave the screen as-is.
            } catch (e: GetCredentialException) {
                viewModel.onGoogleSignInFailed(e.message)
            } catch (e: Exception) {
                viewModel.onGoogleSignInFailed(e.message)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppLogo(modifier = Modifier.padding(bottom = 24.dp))

        Text(text = "Lost & Found", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Sign in to report and track lost or found items.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 32.dp)
        )

        Button(onClick = onEmailAuthClick, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Sign in with Email", modifier = Modifier.padding(start = 10.dp))
        }

        // Google's Sign-In branding guidelines call for a light button: white background,
        // light grey border, dark grey text, with the standard multicolor "G" mark on the left.
        OutlinedButton(
            onClick = { launchGoogleSignIn() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            enabled = !viewModel.isLoading,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = Color(0xFF1F1F1F)
            ),
            border = BorderStroke(1.dp, Color(0xFFDADCE0))
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_google_logo),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = Color.Unspecified
            )
            Text("Sign in with Google", modifier = Modifier.padding(start = 10.dp))
        }

        if (viewModel.isLoading) {
            CircularProgressIndicator(modifier = Modifier.padding(top = 24.dp))
        }

        viewModel.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }

    viewModel.pendingPhonePromptUid?.let { uid ->
        PhoneNumberPromptDialog(
            onSave = { phone ->
                viewModel.savePhoneFromPrompt(phone)
                PhonePromptPreference.markPrompted(context, uid)
                onSignedIn()
            },
            onSkip = {
                viewModel.dismissPhonePrompt()
                PhonePromptPreference.markPrompted(context, uid)
                onSignedIn()
            }
        )
    }
}
