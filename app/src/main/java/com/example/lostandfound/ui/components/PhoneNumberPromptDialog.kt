/**
 * Header: Dialog composable prompting a newly Google-signed-in user for an optional, unverified phone number.
 * Wraps a PhoneNumberField and combines its dial code + local number into one formatted string before calling onSave.
 * Keeps Google-registered users at parity with email registrants for the item-contact-info convenience feature.
 */

package com.example.lostandfound.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.lostandfound.util.DEFAULT_COUNTRY_CALLING_CODE
import com.example.lostandfound.util.formatInternationalPhoneNumber

/** One-time, optional, unverified phone-number prompt shown after a brand-new Google sign-in
 *  — keeps Google-registered users at parity with email registrants for the item-contact-info
 *  convenience feature, without requiring SMS verification. */
@Composable
fun PhoneNumberPromptDialog(onSave: (String) -> Unit, onSkip: () -> Unit) {
    var dialCode by remember { mutableStateOf(DEFAULT_COUNTRY_CALLING_CODE) }
    var localNumber by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text("Add your phone number?") },
        text = {
            PhoneNumberField(
                dialCode = dialCode,
                onDialCodeChange = { dialCode = it },
                localNumber = localNumber,
                onLocalNumberChange = { localNumber = it },
                label = "Phone number (optional)",
                showClearButton = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { formatInternationalPhoneNumber(dialCode, localNumber)?.let(onSave) },
                enabled = localNumber.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) { Text("Skip") }
        }
    )
}
