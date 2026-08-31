/**
 * Header: Groups the static text screens reached from Settings > Support & About.
 * Covers Help/FAQ, Terms of Service, Privacy Policy, and Community Guidelines, each just its own copy inside a shared shell.
 * The shared StaticInfoScreen composable owns the TopAppBar/scroll boilerplate so no screen duplicates it.
 */

package com.example.lostandfound.ui.screens.staticinfo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.lostandfound.ui.theme.brandedTopAppBarColors

/** Shared shell for every static text screen under Support & About — one place for the
 *  TopAppBar/scroll boilerplate so each screen below is just its own copy. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaticInfoScreen(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                colors = brandedTopAppBarColors(),
                title = { Text(title) },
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
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/** Frequently asked questions about reporting, claiming, editing, and blocking. */
@Composable
fun HelpFaqScreen(onBack: () -> Unit) {
    StaticInfoScreen(title = "Help / FAQ", onBack = onBack) {
        FaqItem(
            "How do I report a lost or found item?",
            "Tap the + button on Home, fill in the details, and save. You can attach up to 5 photos."
        )
        FaqItem(
            "How do claims work?",
            "If you think an item is yours (or that you found something matching a report), open it and tap " +
                "\"I found this\" / \"This is mine\" to send the reporter a message. They can approve or decline it."
        )
        FaqItem(
            "How do I edit or delete my report?",
            "Open the item from My Reports or Home, tap the ⋮ menu in the top bar, and choose Edit or Delete."
        )
        FaqItem(
            "How do I block someone?",
            "Open one of their items, tap the ⋮ menu, and choose Block User. You can manage blocked users " +
                "anytime from Settings > Privacy & Security."
        )
        FaqItem(
            "Is my data safe?",
            "Your reports and profile are stored securely in Firebase. You can download a copy of your data " +
                "or delete your account entirely from Settings > Privacy & Security."
        )
    }
}

@Composable
private fun FaqItem(question: String, answer: String) {
    Column {
        Text(text = question, style = MaterialTheme.typography.titleSmall)
        Text(
            text = answer,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Placeholder Terms of Service text — see [DraftNotice]. */
@Composable
fun TermsOfServiceScreen(onBack: () -> Unit) {
    StaticInfoScreen(title = "Terms of Service", onBack = onBack) {
        DraftNotice()
        Text(
            "By using Lost & Found, you agree to use the app honestly — reports should be accurate, " +
                "claims should be genuine, and you're responsible for the content you post."
        )
        Text(
            "We may remove content or suspend accounts that violate these terms or our Community Guidelines."
        )
        Text(
            "The app is provided \"as is\" without warranty of any kind. We're not responsible for the " +
                "outcome of any exchange arranged between users."
        )
    }
}

/** Placeholder Privacy Policy text — see [DraftNotice]. */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    StaticInfoScreen(title = "Privacy Policy", onBack = onBack) {
        DraftNotice()
        Text(
            "We store the information you provide — your profile (name, email, photo), the items you " +
                "report, and the claims you submit — in Firebase, to operate the app."
        )
        Text(
            "Your display name is shown on your reports unless you turn on \"Private\" profile visibility " +
                "in Settings, in which case new or edited reports show \"Anonymous reporter\" instead."
        )
        Text(
            "You can download a copy of your data or permanently delete your account at any time from " +
                "Settings > Privacy & Security."
        )
    }
}

@Composable
private fun DraftNotice() {
    Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Draft — placeholder text, not reviewed by legal counsel. Replace before real-world use.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}

/** House rules for using the app, shown from Settings > Support & About. */
@Composable
fun CommunityGuidelinesScreen(onBack: () -> Unit) {
    StaticInfoScreen(title = "Community Guidelines", onBack = onBack) {
        Text("A few basics that keep Lost & Found useful for everyone:", style = MaterialTheme.typography.bodyMedium)
        GuidelineBullet("Be respectful. Treat other users the way you'd want to be treated.")
        GuidelineBullet("No spam or scams. Don't post fake reports or try to defraud claimants.")
        GuidelineBullet("Report accurately. Give real details so items can actually be reunited with their owners.")
        GuidelineBullet("Respect others' privacy. Only share contact info you're comfortable sharing.")
        GuidelineBullet("Report, don't retaliate. Use the Report/Block tools instead of arguing with a bad actor.")
        HorizontalDivider()
        Text(
            "Violating these guidelines may result in content removal or account suspension.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GuidelineBullet(text: String) {
    Text(text = "•  $text", style = MaterialTheme.typography.bodyMedium)
}
