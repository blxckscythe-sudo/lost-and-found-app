/**
 * Header: Renders the "Report a Problem" screen — a free-text field and submit button for filing a bug/feedback report.
 * Shows a simple confirmation message in place of the form once submission succeeds.
 * Backed by ReportProblemViewModel; reachable from Settings > Support & About.
 */

package com.example.lostandfound.ui.screens.reportproblem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lostandfound.ui.theme.brandedTopAppBarColors

/** Simple free-text problem report, saved to the "problem_reports" Firestore collection. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportProblemScreen(
    onBack: () -> Unit,
    viewModel: ReportProblemViewModel = viewModel()
) {
    var message by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = brandedTopAppBarColors(),
                title = { Text("Report a Problem") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (viewModel.isSubmitted) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Thanks — your report has been sent.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Describe the problem you ran into — a bug, confusing behavior, or anything else.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("What happened?") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !viewModel.isSubmitting
                )
                Button(
                    onClick = { viewModel.submit(message) },
                    enabled = !viewModel.isSubmitting && message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Submit")
                }
                viewModel.submitError?.let {
                    Text(text = it, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
