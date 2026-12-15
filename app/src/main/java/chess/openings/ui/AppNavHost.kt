package chess.openings.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import chess.openings.ui.account.SignInScreen
import chess.openings.ui.account.SignUpScreen
import chess.openings.ui.list.OpeningListScreen
import chess.openings.ui.practice.PracticeScreen
import chess.openings.ui.profile.ProfileScreen
import chess.openings.ui.study.StudyScreen

private const val STUDY_LINK_PREFIX = "openingtrainer://study/"

fun studyDeepLink(openingId: String): String = STUDY_LINK_PREFIX + openingId

private object Routes {
    const val LIST = "list"
    const val STUDY = "study/{$OPENING_ID_ARGUMENT}"
    const val PRACTICE = "practice/{$OPENING_ID_ARGUMENT}"
    const val PROFILE = "profile"
    const val SIGN_IN = "sign-in"
    const val SIGN_UP = "sign-up"

    fun study(openingId: String) = "study/$openingId"

    fun practice(openingId: String) = "practice/$openingId"
}

private enum class TopLevelDestination(val route: String, val label: String, val icon: ImageVector) {
    OPENINGS(Routes.LIST, "Openings", Icons.AutoMirrored.Filled.List),
    PROFILE(Routes.PROFILE, "Profile", Icons.Filled.Person),
}

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    val currentEntry by navController.currentBackStackEntryAsState()
    val selected = TopLevelDestination.entries.find { it.route == currentEntry?.destination?.route }
    val bottomInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)

    Column {
        NavHost(
            navController = navController,
            startDestination = Routes.LIST,
            modifier = Modifier.weight(1f).then(if (selected == null) Modifier else Modifier.consumeWindowInsets(bottomInsets)),
        ) {
            openingScreens(navController)
            accountScreens(navController)
        }
        selected?.let { BottomBar(selected = it, onSelect = navController::switchTo) }
    }
}

private fun NavGraphBuilder.openingScreens(navController: NavHostController) {
    composable(Routes.LIST) {
        OpeningListScreen(onOpeningClick = { navController.navigate(Routes.study(it)) })
    }
    composable(
        route = Routes.STUDY,
        deepLinks = listOf(navDeepLink { uriPattern = studyDeepLink("{$OPENING_ID_ARGUMENT}") }),
    ) {
        StudyScreen(
            onBack = { navController.popBackStack() },
            onPractice = { navController.navigate(Routes.practice(it)) },
            onSignIn = { navController.navigate(Routes.SIGN_IN) },
        )
    }
    composable(Routes.PRACTICE) {
        PracticeScreen(
            onBack = { navController.popBackStack() },
            onBackToList = { navController.popBackStack(Routes.LIST, inclusive = false) },
        )
    }
}

private fun NavGraphBuilder.accountScreens(navController: NavHostController) {
    composable(Routes.PROFILE) {
        ProfileScreen(
            onSignInClick = { navController.navigate(Routes.SIGN_IN) },
            onSignUpClick = { navController.navigate(Routes.SIGN_UP) },
        )
    }
    composable(Routes.SIGN_IN) {
        SignInScreen(
            onBack = { navController.popBackStack() },
            onSignedIn = { navController.popBackStack() },
            onSignUpClick = { navController.replaceAccountForm(Routes.SIGN_UP) },
        )
    }
    composable(Routes.SIGN_UP) {
        SignUpScreen(
            onBack = { navController.popBackStack() },
            onSignedIn = { navController.popBackStack() },
            onSignInClick = { navController.replaceAccountForm(Routes.SIGN_IN) },
        )
    }
}

@Composable
private fun BottomBar(selected: TopLevelDestination, onSelect: (TopLevelDestination) -> Unit) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(destination.label) },
            )
        }
    }
}

private fun NavHostController.switchTo(destination: TopLevelDestination) = navigate(destination.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

private fun NavHostController.replaceAccountForm(route: String) = navigate(route) {
    currentDestination?.let { popUpTo(it.id) { inclusive = true } }
}
