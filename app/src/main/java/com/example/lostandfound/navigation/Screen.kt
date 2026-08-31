/**
 * Header: Sealed class enumerating every navigable route in the app.
 * Routes that carry arguments (item id, conversation id) expose a createRoute helper to build the concrete path.
 * The single source of truth for route strings, consumed by NavGraph's NavHost and by every screen's navigation callbacks.
 */

package com.example.lostandfound.navigation

/** Central definition of every navigable route, kept in one place as the app grows. */
sealed class Screen(val route: String) {
    data object Start : Screen("start")
    data object SignIn : Screen("sign_in")
    data object EmailAuth : Screen("email_auth")
    data object Home : Screen("home")
    data object Profile : Screen("profile")
    data object MyReports : Screen("my_reports")
    data object MyClaims : Screen("my_claims")
    data object AddItem : Screen("add_item")
    data object ItemDetail : Screen("item_detail/{itemId}") {
        fun createRoute(itemId: String) = "item_detail/$itemId"
    }
    data object EditItem : Screen("edit_item/{itemId}") {
        fun createRoute(itemId: String) = "edit_item/$itemId"
    }
    data object Messages : Screen("messages")
    data object Conversation : Screen("conversation/{conversationId}") {
        fun createRoute(conversationId: String) = "conversation/$conversationId"
    }
    data object BlockedUsers : Screen("blocked_users")
    data object Settings : Screen("settings")
    data object HelpFaq : Screen("help_faq")
    data object TermsOfService : Screen("terms_of_service")
    data object PrivacyPolicy : Screen("privacy_policy")
    data object CommunityGuidelines : Screen("community_guidelines")
    data object ReportProblem : Screen("report_problem")
}
