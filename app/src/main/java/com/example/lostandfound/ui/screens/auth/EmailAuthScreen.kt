/**
 * Header: Renders the Email/password sign-in and registration screen, toggled by a single mode switch.
 * Shows first/last name and a split country-code + local-number phone field only during registration.
 * Backed by EmailAuthViewModel; on success navigates onward via the onSignedIn callback wired from NavGraph.
 */

package com.example.lostandfound.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lostandfound.ui.components.PhoneNumberField
import com.example.lostandfound.ui.theme.brandedTopAppBarColors

/** Email/password sign-in and registration, toggled by a single mode switch. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailAuthScreen(
    onSignedIn: () -> Unit,
    onBack: () -> Unit,
    viewModel: EmailAuthViewModel = viewModel()
) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = brandedTopAppBarColors(),
                title = { Text(if (viewModel.isRegisterMode) "Create Account" else "Sign In") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (viewModel.isRegisterMode) {
                OutlinedTextField(
                    value = viewModel.firstName,
                    onValueChange = viewModel::onFirstNameChange,
                    label = { Text("First name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = viewModel.lastName,
                    onValueChange = viewModel::onLastNameChange,
                    label = { Text("Last name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = viewModel.email,
                onValueChange = viewModel::onEmailChange,
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = viewModel.password,
                onValueChange = viewModel::onPasswordChange,
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )

            if (viewModel.isRegisterMode) {
                PhoneNumberField(
                    dialCode = viewModel.phoneCountryCode,
                    onDialCodeChange = viewModel::onPhoneCountryCodeChange,
                    localNumber = viewModel.phoneLocalNumber,
                    onLocalNumberChange = viewModel::onPhoneLocalNumberChange,
                    label = "Phone number (optional)",
                    showClearButton = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = { viewModel.submit(onSuccess = onSignedIn) },
                enabled = !viewModel.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (viewModel.isRegisterMode) "Create Account" else "Sign In")
            }

            TextButton(onClick = viewModel::toggleMode, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (viewModel.isRegisterMode) {
                        "Already have an account? Sign in"
                    } else {
                        "Don't have an account? Register"
                    }
                )
            }

            if (viewModel.isLoading) {
                CircularProgressIndicator(modifier = Modifier.padding(top = 8.dp))
            }

            viewModel.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
