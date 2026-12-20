package com.example.ui.navigation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.data.repository.LiveMatchRepository
import com.example.data.repository.SrplRepository
import com.example.ui.auth.findActivity
import com.example.ui.components.ManageScorersDialog
import com.example.ui.screens.FixturesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LeagueInfoScreen
import com.example.ui.screens.MatchCenterScreen
import com.example.ui.screens.TeamsScreen
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.TournamentViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable
sealed interface SrplRoute {
    @Serializable data object Home : SrplRoute
    @Serializable data object Teams : SrplRoute
    @Serializable data object Fixtures : SrplRoute
    @Serializable data object Leaderboard : SrplRoute
    @Serializable data object Info : SrplRoute
    @Serializable data class MatchCenter(val matchIndex: Int) : SrplRoute
}

private data class NavDestinationItem(
    val route: SrplRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    NavDestinationItem(SrplRoute.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestinationItem(SrplRoute.Teams, "Teams", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_teams"),
    NavDestinationItem(SrplRoute.Fixtures, "Fixtures", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_fixtures"),
    NavDestinationItem(SrplRoute.Leaderboard, "Leaders", Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard, "nav_leaderboard"),
    NavDestinationItem(SrplRoute.Info, "Info", Icons.Filled.Info, Icons.Outlined.Info, "nav_info")
)

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun SrplApp(
    currentUserId: String,
    currentUserName: String,
    currentUserEmail: String,
    onSignOut: () -> Unit
) {
    val tournamentViewModel: TournamentViewModel = viewModel(
        key = "srpl_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TournamentViewModel(
                    repository = SrplRepository(app.applicationContext),
                    liveMatchRepository = LiveMatchRepository(db),
                    currentUserId = currentUserId,
                    currentUserName = currentUserName,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val context = LocalContext.current
    val activity = context.findActivity()
    val windowSizeClass = if (activity != null) calculateWindowSizeClass(activity) else null
    val useNavRail = windowSizeClass?.widthSizeClass != null &&
        windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    val tournamentState by tournamentViewModel.uiState.collectAsStateWithLifecycle()
    var showManageScorersDialog by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isFullScreenSubPage = currentDestination?.hasRoute<SrplRoute.MatchCenter>() == true

    val ext = LocalSrplColors.current

    fun navigateTopLevel(route: SrplRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!useNavRail && !isFullScreenSubPage) {
                NavigationBar(
                    containerColor = ext.bgDeep,
                    contentColor = ext.lavender
                ) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hasRoute(dest.route::class) == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = ext.gold,
                                indicatorColor = ext.gold,
                                unselectedIconColor = ext.lavender,
                                unselectedTextColor = ext.lavender
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && !isFullScreenSubPage) {
                NavigationRail(
                    containerColor = ext.bgDeep,
                    contentColor = ext.lavender
                ) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hasRoute(dest.route::class) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = ext.gold,
                                indicatorColor = ext.gold,
                                unselectedIconColor = ext.lavender,
                                unselectedTextColor = ext.lavender
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = SrplRoute.Home,
                modifier = Modifier.weight(1f)
            ) {
                composable<SrplRoute.Home> {
                    HomeScreen(
                        uiState = tournamentState,
                        onNavigateToFixtures = { navigateTopLevel(SrplRoute.Fixtures) },
                        onSignOut = onSignOut,
                        contentPadding = innerPadding
                    )
                }

                composable<SrplRoute.Teams> {
                    TeamsScreen(
                        uiState = tournamentState,
                        onSelectStoryLanguage = tournamentViewModel::setStoryLanguage,
                        contentPadding = innerPadding
                    )
                }

                composable<SrplRoute.Fixtures> {
                    FixturesScreen(
                        uiState = tournamentState,
                        onRefresh = tournamentViewModel::refreshNow,
                        onOpenMatchCenter = { idx ->
                            navController.navigate(SrplRoute.MatchCenter(idx))
                        },
                        onOpenManageScorers = if (tournamentState.isPrimaryOwner) {
                            {
                                tournamentViewModel.clearScorerStatus()
                                showManageScorersDialog = true
                            }
                        } else {
                            null
                        },
                        onSignOut = onSignOut,
                        contentPadding = innerPadding
                    )
                }

                composable<SrplRoute.Leaderboard> {
                    LeaderboardScreen(
                        uiState = tournamentState,
                        contentPadding = innerPadding
                    )
                }

                composable<SrplRoute.Info> {
                    LeagueInfoScreen(contentPadding = innerPadding)
                }

                composable<SrplRoute.MatchCenter> { entry ->
                    val args = entry.toRoute<SrplRoute.MatchCenter>()
                    MatchCenterScreen(
                        matchIndex = args.matchIndex,
                        uiState = tournamentState,
                        viewModel = tournamentViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    if (showManageScorersDialog && tournamentState.isPrimaryOwner) {
        ManageScorersDialog(
            scorerEmails = tournamentState.scorerEmails,
            statusMessage = tournamentState.scorerStatusMessage,
            statusIsError = tournamentState.scorerStatusIsError,
            isUpdating = tournamentState.isUpdatingScorers,
            onAddScorer = tournamentViewModel::addScorerEmail,
            onRemoveScorer = tournamentViewModel::removeScorerEmail,
            onClearStatus = tournamentViewModel::clearScorerStatus,
            onDismiss = {
                tournamentViewModel.clearScorerStatus()
                showManageScorersDialog = false
            }
        )
    }
}
