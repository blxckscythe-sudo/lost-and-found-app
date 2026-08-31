/**
 * Header: Renders the first screen a signed-out visitor sees.
 * Offers to report an item (silently starts a guest session via StartViewModel), browse listings, or sign in/register.
 * The app's entry point in NavGraph when there's no current session; guests are later gated into real registration by RegistrationRequiredDialog.
 */

package com.example.lostandfound.ui.screens.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lostandfound.ui.components.AppLogo

/**
 * First screen a signed-out visitor sees. Browsing and reporting an item both work without a
 * full account — reporting silently starts a guest (anonymous) session via [StartViewModel];
 * only actions like My Reports/My Claims or submitting a claim later prompt for real
 * registration (see [com.example.lostandfound.ui.components.RegistrationRequiredDialog]).
 */
@Composable
fun StartScreen(
    onReportItemClick: () -> Unit,
    onBrowseClick: () -> Unit,
    onSignInClick: () -> Unit,
    viewModel: StartViewModel = viewModel()
) {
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
            text = "Report a lost or found item, or browse what's already been reported.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 32.dp)
        )

        Button(
            onClick = { viewModel.startGuestReport(onReady = onReportItemClick) },
            enabled = !viewModel.isStartingGuestReport,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (viewModel.isStartingGuestReport) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
            } else {
                Text("Report an Item")
            }
        }

        OutlinedButton(
            onClick = onBrowseClick,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            Text("Browse Listings")
        }

        TextButton(onClick = onSignInClick, modifier = Modifier.padding(top = 16.dp)) {
            Text("Sign In / Register")
        }

        viewModel.errorMessage?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 16.dp))
        }
    }
}
