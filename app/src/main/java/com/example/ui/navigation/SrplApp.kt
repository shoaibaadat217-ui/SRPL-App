package com.example.ui.navigation

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AuctionMode
import com.example.ui.screens.AuctionCaptainScreen
import com.example.ui.screens.AuctionControlScreen
import com.example.ui.screens.AuctionHubScreen
import com.example.ui.screens.AuctionLiveScreen
import com.example.ui.screens.FixturesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeagueInfoScreen
import com.example.ui.screens.TeamsScreen
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.AuctionViewModel
import com.example.ui.viewmodel.TournamentViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.serialization.Serializable

@Serializable
sealed interface SrplRoute {
    @Serializable data object Home : SrplRoute
    @Serializable data object Teams : SrplRoute
    @Serializable data object Fixtures : SrplRoute
    @Serializable data object Auction : SrplRoute
    @Serializable data object Info : SrplRoute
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
    NavDestinationItem(SrplRoute.Auction, "Auction", Icons.Filled.Gavel, Icons.Outlined.Gavel, "nav_auction"),
    NavDestinationItem(SrplRoute.Info, "Info", Icons.Filled.Info, Icons.Outlined.Info, "nav_info")
)

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun SrplApp(
    tournamentViewModel: TournamentViewModel = viewModel(),
    auctionViewModel: AuctionViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val windowSizeClass = if (activity != null) calculateWindowSizeClass(activity) else null
    val useNavRail = windowSizeClass?.widthSizeClass != null &&
        windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact

    val tournamentState by tournamentViewModel.uiState.collectAsStateWithLifecycle()
    val auctionState by auctionViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        auctionViewModel.toastEvents.collectLatest { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isInProjectorScreen =
        currentDestination?.hasRoute<SrplRoute.Auction>() == true &&
            auctionState.mode == AuctionMode.SCREEN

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
            if (!useNavRail && !isInProjectorScreen) {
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
            if (useNavRail && !isInProjectorScreen) {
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
                        onNavigateToAuction = { navigateTopLevel(SrplRoute.Auction) },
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
                        contentPadding = innerPadding
                    )
                }
                composable<SrplRoute.Auction> {
                    when (auctionState.mode) {
                        AuctionMode.HUB -> AuctionHubScreen(
                            uiState = auctionState,
                            onSelectMode = auctionViewModel::setMode,
                            contentPadding = innerPadding
                        )
                        AuctionMode.CONTROL -> AuctionControlScreen(
                            uiState = auctionState,
                            viewModel = auctionViewModel,
                            repository = auctionViewModel.repository,
                            onBackToHub = { auctionViewModel.setMode(AuctionMode.HUB) },
                            onOpenScreen = { auctionViewModel.setMode(AuctionMode.SCREEN) },
                            contentPadding = innerPadding
                        )
                        AuctionMode.SCREEN -> AuctionLiveScreen(
                            uiState = auctionState,
                            repository = auctionViewModel.repository,
                            onBack = {
                                auctionViewModel.setMode(
                                    if (auctionState.isAuthenticated) AuctionMode.CONTROL else AuctionMode.HUB
                                )
                            }
                        )
                        AuctionMode.CAPTAIN -> AuctionCaptainScreen(
                            uiState = auctionState,
                            repository = auctionViewModel.repository,
                            onSelectTeam = auctionViewModel::selectCaptainTeam,
                            onBack = { auctionViewModel.setMode(AuctionMode.HUB) },
                            contentPadding = innerPadding
                        )
                    }
                }
                composable<SrplRoute.Info> {
                    LeagueInfoScreen(contentPadding = innerPadding)
                }
            }
        }
    }
}
