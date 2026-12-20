package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.data.repository.CustomTournamentRepository
import com.example.ui.auth.findActivity
import com.example.ui.components.CreateTournamentDialog
import com.example.ui.components.QuickMatchDialog
import com.example.ui.screens.CustomMatchCenterScreen
import com.example.ui.screens.CustomTournamentScreen
import com.example.ui.screens.GlobalLeadersScreen
import com.example.ui.screens.GlobalLiveScreen
import com.example.ui.screens.MyProfileScreen
import com.example.ui.screens.TournamentsHubScreen
import com.example.ui.theme.LocalSrplColors
import com.example.ui.viewmodel.GlobalTournamentsViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable
sealed interface SrplRoute {
    @Serializable data object Hub : SrplRoute
    @Serializable data object Live : SrplRoute
    @Serializable data object Leaderboard : SrplRoute
    @Serializable data object Profile : SrplRoute
    @Serializable data class CustomTournament(val tournamentId: String) : SrplRoute
    @Serializable data class CustomMatchCenter(val tournamentId: String, val matchId: String) : SrplRoute
}

private data class NavDestinationItem(
    val route: SrplRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    NavDestinationItem(SrplRoute.Hub, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_hub"),
    NavDestinationItem(SrplRoute.Live, "Live", Icons.Filled.SportsCricket, Icons.Outlined.SportsCricket, "nav_live"),
    NavDestinationItem(SrplRoute.Leaderboard, "Leaders", Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard, "nav_leaderboard"),
    NavDestinationItem(SrplRoute.Profile, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SrplApp(
    currentUserId: String,
    currentUserName: String,
    currentUserEmail: String,
    onSignOut: () -> Unit
) {
    val globalViewModel: GlobalTournamentsViewModel = viewModel(
        key = "gkh_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GlobalTournamentsViewModel(
                    repository = CustomTournamentRepository(db),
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

    val globalState by globalViewModel.uiState.collectAsStateWithLifecycle()

    var showCreateSheet by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showQuickDialog by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isFullScreenSubPage =
        currentDestination?.hasRoute<SrplRoute.CustomTournament>() == true ||
            currentDestination?.hasRoute<SrplRoute.CustomMatchCenter>() == true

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
        containerColor = ext.canvas,
        bottomBar = {
            if (!useNavRail && !isFullScreenSubPage) {
                GkhFloatingBottomBar(
                    currentDestination = currentDestination,
                    onNavigate = ::navigateTopLevel,
                    onCenterAddClick = { showCreateSheet = true }
                )
            }
        }
    ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && !isFullScreenSubPage) {
                NavigationRail(
                    containerColor = Color.White,
                    contentColor = ext.inkMuted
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
                                selectedIconColor = ext.indigo,
                                selectedTextColor = ext.indigo,
                                indicatorColor = ext.indigoSoft,
                                unselectedIconColor = ext.inkLight,
                                unselectedTextColor = ext.inkLight
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = SrplRoute.Hub,
                modifier = Modifier.weight(1f)
            ) {
                composable<SrplRoute.Hub> {
                    TournamentsHubScreen(
                        uiState = globalState,
                        contentPadding = innerPadding,
                        onOpenTournament = { tid ->
                            globalViewModel.selectTournament(tid)
                            navController.navigate(SrplRoute.CustomTournament(tid))
                        },
                        onOpenLive = { navigateTopLevel(SrplRoute.Live) },
                        onOpenCreateLeague = { showCreateDialog = true },
                        onOpenQuickMatch = { showQuickDialog = true },
                        onClearStatus = globalViewModel::clearStatus
                    )
                }

                composable<SrplRoute.Live> {
                    GlobalLiveScreen(
                        uiState = globalState,
                        contentPadding = innerPadding,
                        onSelectTournament = globalViewModel::selectTournament,
                        onOpenMatch = { tid, mid ->
                            globalViewModel.selectTournament(tid)
                            navController.navigate(SrplRoute.CustomMatchCenter(tid, mid))
                        },
                        onOpenTournament = { tid ->
                            globalViewModel.selectTournament(tid)
                            navController.navigate(SrplRoute.CustomTournament(tid))
                        },
                        onStartQuickMatchClick = { showQuickDialog = true }
                    )
                }

                composable<SrplRoute.Leaderboard> {
                    GlobalLeadersScreen(
                        uiState = globalState,
                        contentPadding = innerPadding,
                        onSelectTournament = globalViewModel::selectTournament
                    )
                }

                composable<SrplRoute.Profile> {
                    MyProfileScreen(
                        globalState = globalState,
                        onSignOut = onSignOut,
                        onOpenCreateLeague = { showCreateDialog = true },
                        contentPadding = innerPadding
                    )
                }

                composable<SrplRoute.CustomTournament> { entry ->
                    val args = entry.toRoute<SrplRoute.CustomTournament>()
                    LaunchedEffect(args.tournamentId) {
                        globalViewModel.selectTournament(args.tournamentId)
                    }
                    val tournament = globalState.allKnownTournaments.find { it.id == args.tournamentId }
                    if (tournament != null) {
                        CustomTournamentScreen(
                            tournament = tournament,
                            uiState = globalState,
                            viewModel = globalViewModel,
                            onOpenMatch = { mid ->
                                navController.navigate(SrplRoute.CustomMatchCenter(tournament.id, mid))
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                composable<SrplRoute.CustomMatchCenter> { entry ->
                    val args = entry.toRoute<SrplRoute.CustomMatchCenter>()
                    LaunchedEffect(args.tournamentId) {
                        globalViewModel.selectTournament(args.tournamentId)
                    }
                    val tournament = globalState.allKnownTournaments.find { it.id == args.tournamentId }
                    val matchEntry = globalState.activeMatches.find { it.matchId == args.matchId }
                    if (tournament != null && matchEntry != null) {
                        CustomMatchCenterScreen(
                            tournament = tournament,
                            matchEntry = matchEntry,
                            uiState = globalState,
                            viewModel = globalViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Start Something New",
                    style = MaterialTheme.typography.titleLarge,
                    color = ext.inkNavy
                )
                SheetActionRow(
                    title = "Create Tournament",
                    subtitle = "Bulk teams, custom rules, points table & scorer emails",
                    icon = Icons.Default.EmojiEvents,
                    gradient = listOf(ext.coralStart, ext.coralEnd),
                    onClick = {
                        showCreateSheet = false
                        showCreateDialog = true
                    }
                )
                SheetActionRow(
                    title = "Quick Friendly Match",
                    subtitle = "Instant toss & live scoring in 10 seconds",
                    icon = Icons.Default.Bolt,
                    gradient = listOf(ext.indigo, ext.indigoEnd),
                    onClick = {
                        showCreateSheet = false
                        showQuickDialog = true
                    }
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showCreateDialog) {
        CreateTournamentDialog(
            isBusy = globalState.isBusy,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, city, venue, fmt, overs, rules, isPub ->
                showCreateDialog = false
                globalViewModel.createTournament(name, city, venue, fmt, overs, rules, isPub) { createdId ->
                    navController.navigate(SrplRoute.CustomTournament(createdId))
                }
            }
        )
    }

    if (showQuickDialog) {
        QuickMatchDialog(
            isBusy = globalState.isBusy,
            onDismiss = { showQuickDialog = false },
            onStartQuickMatch = { a, b, overs, topNet ->
                showQuickDialog = false
                globalViewModel.startQuickFriendlyMatch(a, b, overs, topNet) { tid, mid ->
                    navController.navigate(SrplRoute.CustomMatchCenter(tid, mid))
                }
            }
        )
    }
}

@Composable
private fun SheetActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit
) {
    val ext = LocalSrplColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ext.cardInner,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(gradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = ext.inkNavy)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.inkMuted)
            }
        }
    }
}

@Composable
private fun GkhFloatingBottomBar(
    currentDestination: androidx.navigation.NavDestination?,
    onNavigate: (SrplRoute) -> Unit,
    onCenterAddClick: () -> Unit
) {
    val ext = LocalSrplColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                val left = topLevelDestinations.take(2)
                val right = topLevelDestinations.drop(2)

                left.forEach { dest ->
                    val selected = currentDestination?.hasRoute(dest.route::class) == true
                    BottomBarIconItem(dest = dest, selected = selected, onClick = { onNavigate(dest.route) })
                }

                Spacer(Modifier.width(60.dp))

                right.forEach { dest ->
                    val selected = currentDestination?.hasRoute(dest.route::class) == true
                    BottomBarIconItem(dest = dest, selected = selected, onClick = { onNavigate(dest.route) })
                }
            }
        }

        // Raised circular center '+' FAB matching the smooth Fitness Diary bottom bar
        Box(
            modifier = Modifier
                .offset(y = (-22).dp)
                .size(58.dp)
                .shadow(14.dp, CircleShape, ambientColor = ext.indigo.copy(alpha = 0.45f), spotColor = ext.indigo.copy(alpha = 0.55f))
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(ext.indigo, ext.indigoEnd)))
                .clickable(onClick = onCenterAddClick)
                .testTag("nav_center_add"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Create league or quick match",
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun BottomBarIconItem(
    dest: NavDestinationItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val ext = LocalSrplColors.current
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(dest.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
            contentDescription = dest.label,
            tint = if (selected) ext.indigo else ext.inkLight,
            modifier = Modifier.size(23.dp)
        )
        Text(
            text = dest.label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ext.indigo else ext.inkLight
        )
    }
}
