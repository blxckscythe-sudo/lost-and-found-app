/**
 * Header: Reusable phone number entry — a country-calling-code dropdown plus a digits-only local-number text field.
 * Strips non-digit characters as the user types and offers an optional trailing clear button.
 * Used wherever the app collects a contact phone number: registration, the Google sign-in phone prompt, Add/Edit Item, and Profile.
 */

package com.example.lostandfound.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.lostandfound.util.COUNTRY_CALLING_CODES

/**
 * A country-calling-code dropdown (e.g. "+44") next to a digits-only local-number text field —
 * the two combine (via [com.example.lostandfound.util.formatInternationalPhoneNumber]) into a
 * single formatted international number like "+44 7911 123456" for storage/display. Non-digit
 * characters typed into the local-number field are stripped as they're entered.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneNumberField(
    dialCode: String,
    onDialCodeChange: (String) -> Unit,
    localNumber: String,
    onLocalNumberChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Phone number",
    enabled: Boolean = true,
    showClearButton: Boolean = false
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            OutlinedButton(
                onClick = { menuExpanded = true },
                enabled = enabled,
                modifier = Modifier.widthIn(min = 96.dp)
            ) {
                Text(dialCode)
                Icon(Icons.Default.ArrowDropDown, contentDescription = "Select country code")
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                COUNTRY_CALLING_CODES.forEach { country ->
                    DropdownMenuItem(
                        text = { Text("${country.dialCode}  ${country.countryName}") },
                        onClick = {
                            onDialCodeChange(country.dialCode)
                            menuExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = localNumber,
            onValueChange = { onLocalNumberChange(it.filter(Char::isDigit)) },
            label = { Text(label) },
            trailingIcon = {
                if (showClearButton && localNumber.isNotBlank()) {
                    IconButton(onClick = { onLocalNumberChange("") }, enabled = enabled) {
                        Icon(Icons.Default.Close, contentDescription = "Clear phone number")
                    }
                }
            },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.weight(1f)
        )
    }
}
