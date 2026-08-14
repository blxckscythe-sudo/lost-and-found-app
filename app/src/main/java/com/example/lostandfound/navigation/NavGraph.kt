package com.example.lostandfound.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.lostandfound.data.AuthRepositoryProvider
import com.example.lostandfound.ui.screens.additem.AddItemScreen
import com.example.lostandfound.ui.screens.auth.EmailAuthScreen
import com.example.lostandfound.ui.screens.auth.SignInScreen
import com.example.lostandfound.ui.screens.blockedusers.BlockedUsersScreen
import com.example.lostandfound.ui.screens.detail.ItemDetailScreen
import com.example.lostandfound.ui.screens.home.HomeScreen
import com.example.lostandfound.ui.screens.myclaims.MyClaimsScreen
import com.example.lostandfound.ui.screens.myreports.MyReportsScreen
import com.example.lostandfound.ui.screens.profile.ProfileScreen
import com.example.lostandfound.ui.screens.reportproblem.ReportProblemScreen
import com.example.lostandfound.ui.screens.settings.SettingsScreen
import com.example.lostandfound.ui.screens.staticinfo.CommunityGuidelinesScreen
import com.example.lostandfound.ui.screens.staticinfo.HelpFaqScreen
import com.example.lostandfound.ui.screens.staticinfo.PrivacyPolicyScreen
import com.example.lostandfound.ui.screens.staticinfo.TermsOfServiceScreen
import com.example.lostandfound.ui.screens.start.StartScreen

/** App-wide nav host. Screens are added here as new phases introduce them. */
@Composable
fun LostAndFoundNavGraph(navController: NavHostController = rememberNavController()) {
    val currentUser by AuthRepositoryProvider.repository.currentUser.collectAsStateWithLifecycle()
    // A guest (anonymous) session is still a non-null currentUser, so returning guests skip
    // Start and land straight on Home, same as any other signed-in session.
    val startDestination = if (currentUser != null) Screen.Home.route else Screen.Start.route

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.Start.route) {
            StartScreen(
                onReportItemClick = { navController.navigate(Screen.AddItem.route) },
                onBrowseClick = { navController.navigate(Screen.Home.route) },
                onSignInClick = { navController.navigate(Screen.SignIn.route) }
            )
        }
        composable(Screen.SignIn.route) {
            SignInScreen(
                onSignedIn = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = true }
                    }
                },
                onEmailAuthClick = { navController.navigate(Screen.EmailAuth.route) }
            )
        }
        composable(Screen.EmailAuth.route) {
            EmailAuthScreen(
                onSignedIn = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(navController.graph.startDestinationId) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Home.route) {
            HomeScreen(
                onAddItemClick = { navController.navigate(Screen.AddItem.route) },
                onItemClick = { itemId ->
                    navController.navigate(Screen.ItemDetail.createRoute(itemId))
                },
                onProfileClick = { navController.navigate(Screen.Profile.route) },
                onSettingsClick = { navController.navigate(Screen.Settings.route) },
                onMyReportsClick = { navController.navigate(Screen.MyReports.route) },
                onMyClaimsClick = { navController.navigate(Screen.MyClaims.route) },
                onBlockedUsersClick = { navController.navigate(Screen.BlockedUsers.route) },
                onHelpClick = { navController.navigate(Screen.HelpFaq.route) },
                onRegisterRequiredNavigate = { navController.navigate(Screen.SignIn.route) },
                onSignedOut = {
                    navController.navigate(Screen.Start.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.MyReports.route) {
            MyReportsScreen(
                onBack = { navController.popBackStack() },
                onItemClick = { itemId ->
                    navController.navigate(Screen.ItemDetail.createRoute(itemId))
                }
            )
        }
        composable(Screen.MyClaims.route) {
            MyClaimsScreen(
                onBack = { navController.popBackStack() },
                onItemClick = { itemId ->
                    navController.navigate(Screen.ItemDetail.createRoute(itemId))
                }
            )
        }
        composable(Screen.Profile.route) {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onSignOut = {
                    navController.navigate(Screen.Start.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.BlockedUsers.route) {
            BlockedUsersScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onBlockedUsersClick = { navController.navigate(Screen.BlockedUsers.route) },
                onHelpClick = { navController.navigate(Screen.HelpFaq.route) },
                onReportProblemClick = { navController.navigate(Screen.ReportProblem.route) },
                onTermsClick = { navController.navigate(Screen.TermsOfService.route) },
                onPrivacyPolicyClick = { navController.navigate(Screen.PrivacyPolicy.route) },
                onCommunityGuidelinesClick = { navController.navigate(Screen.CommunityGuidelines.route) },
                onSignedOut = {
                    navController.navigate(Screen.Start.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.AddItem.route) {
            AddItemScreen(
                onItemSaved = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Screen.ItemDetail.route) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            ItemDetailScreen(
                itemId = itemId,
                onBack = { navController.popBackStack() },
                onEditClick = { editItemId ->
                    navController.navigate(Screen.EditItem.createRoute(editItemId))
                },
                onRegisterRequiredNavigate = { navController.navigate(Screen.SignIn.route) }
            )
        }
        composable(Screen.EditItem.route) { backStackEntry ->
            val itemId = backStackEntry.arguments?.getString("itemId").orEmpty()
            AddItemScreen(
                existingItemId = itemId,
                onItemSaved = { navController.popBackStack() },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(Screen.HelpFaq.route) {
            HelpFaqScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.TermsOfService.route) {
            TermsOfServiceScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.PrivacyPolicy.route) {
            PrivacyPolicyScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.CommunityGuidelines.route) {
            CommunityGuidelinesScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.ReportProblem.route) {
            ReportProblemScreen(onBack = { navController.popBackStack() })
        }
    }
}
