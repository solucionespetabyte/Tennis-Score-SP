package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.deleteFirebaseAccountWithCleanup
import com.example.auth.reauthenticateAndDeleteFirebaseAccount
import com.example.auth.signOut
import com.example.data.local.TennisDatabase
import com.example.data.local.TennisRepository
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.CourtSurface
import com.example.data.model.LightColorTheme
import com.example.data.preferences.AppPreferencesStore
import com.example.ui.components.BottomTab
import com.example.ui.components.TennisBottomBar
import com.example.ui.screens.AddEditMatchScreen
import com.example.ui.screens.CreateEditOpponentScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MatchDetailScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.OpponentProfileScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.RecentlyDeletedScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LocalTennisColors
import com.example.ui.viewmodel.TennisViewModel
import com.example.ui.viewmodel.UiBannerMessage
import com.example.ui.viewmodel.UiState
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

private const val ROUTE_MAIN_TABS = "main_tabs"
private val MAIN_PAGER_TABS = listOf(
    BottomTab.HOME,
    BottomTab.MATCHES,
    BottomTab.PLAYERS,
    BottomTab.STATS,
)
private const val ROUTE_CREATE_OPPONENT = "opponent_form?opponentId={opponentId}"
private const val ROUTE_OPPONENT_PROFILE = "opponent_profile/{opponentId}"
private const val ROUTE_ADD_EDIT_MATCH = "match_form?matchId={matchId}"
private const val ROUTE_MATCH_DETAIL = "match_detail/{matchId}"
private const val ROUTE_PROFILE_SETTINGS = "profile_settings"
private const val ROUTE_RECENTLY_DELETED = "recently_deleted"

@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val cm = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    var online by remember {
        mutableStateOf(
            cm?.getNetworkCapabilities(cm.activeNetwork)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        )
    }
    DisposableEffect(cm) {
        if (cm == null) return@DisposableEffect onDispose {}
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = true }
            override fun onLost(network: Network) { online = false }
        }
        try {
            cm.registerDefaultNetworkCallback(callback)
        } catch (_: Exception) {}
        onDispose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {}
        }
    }
    return online
}

@Composable
fun TennisAppAuthenticatedRoot(
    firebaseUser: FirebaseUser,
    prefsStore: AppPreferencesStore,
    currentTheme: AppTheme,
    currentLightColorTheme: LightColorTheme,
    currentLanguage: AppLanguage,
    currentDefaultSurface: CourtSurface,
    onPrepareAuthTransition: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val currentUserId = firebaseUser.uid
    val viewModel: TennisViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = TennisDatabase.getInstance(app).tennisDao()
                TennisViewModel(
                    repository = TennisRepository(dao),
                    prefsStore = prefsStore,
                    currentUserId = currentUserId,
                )
            }
        },
    )

    LaunchedEffect(currentUserId) {
        viewModel.syncUserOnLogin(firebaseUser)
    }

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val opponentsState by viewModel.opponentsState.collectAsStateWithLifecycle()
    val deletedOpponents by viewModel.deletedOpponentsState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val deletedMatches by viewModel.deletedMatchesState.collectAsStateWithLifecycle()
    val analytics by viewModel.analyticsState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val profile = (userProfileState as? UiState.Success)?.data
    val opponents = (opponentsState as? UiState.Success)?.data ?: emptyList()
    val matches = (matchesState as? UiState.Success)?.data ?: emptyList()
    val userNationality = profile?.nationality
    val playerNationalities = remember(opponents, deletedOpponents) {
        (deletedOpponents + opponents).associate { it.id to it.nationality }
    }

    val displayName = profile?.name?.takeIf { it.isNotBlank() }
        ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
        ?: "Tennis Player"
    val avatarUrl = profile?.avatarUrl ?: firebaseUser.photoUrl?.toString()
    val email = profile?.email?.takeIf { it.isNotBlank() } ?: firebaseUser.email.orEmpty()

    // Seed theme/language from stored profile only if not yet overridden, and sync OS per-app language changes to Room
    LaunchedEffect(profile?.userId) {
        val loaded = profile ?: return@LaunchedEffect
        if (loaded.themeEnum != currentTheme && currentTheme == AppTheme.SYSTEM) {
            prefsStore.setTheme(loaded.themeEnum)
        }
        if (AppCompatDelegate.getApplicationLocales().isEmpty &&
            currentLanguage == AppLanguage.SYSTEM &&
            loaded.languageEnum != AppLanguage.SYSTEM
        ) {
            prefsStore.setLanguage(loaded.languageEnum)
        }
    }

    LaunchedEffect(currentLanguage, profile?.userId) {
        if (profile != null) {
            viewModel.syncLanguageToProfile(currentLanguage, profile)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { MAIN_PAGER_TABS.size })
    var isMatchesSelectionMode by remember { mutableStateOf(false) }

    val showChromeNav = currentRoute == ROUTE_MAIN_TABS
    val activeTab = MAIN_PAGER_TABS.getOrElse(pagerState.currentPage) { BottomTab.HOME }
    val activeTabRoute = activeTab.route

    val isOnline = rememberIsOnline()
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { banner ->
            val message = when (banner) {
                is UiBannerMessage.Resource -> context.getString(banner.resId)
                is UiBannerMessage.Text -> banner.text
            }
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusBanner()
        }
    }

    val navigateToTab: (BottomTab) -> Unit = { tab ->
        if (tab == BottomTab.ADD_MATCH) {
            navController.navigate("match_form")
        } else {
            val targetPage = MAIN_PAGER_TABS.indexOf(tab).coerceAtLeast(0)
            if (currentRoute != ROUTE_MAIN_TABS) {
                navController.popBackStack(ROUTE_MAIN_TABS, inclusive = false)
            }
            scope.launch {
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val tennisColors = LocalTennisColors.current

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail && showChromeNav) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    header = {
                        FloatingActionButton(
                            onClick = { navigateToTab(BottomTab.ADD_MATCH) },
                            containerColor = tennisColors.tennisGreen,
                            contentColor = tennisColors.onTennisGreen,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.nav_add_match))
                        }
                    },
                ) {
                    NavigationRailItem(
                        selected = activeTab == BottomTab.HOME,
                        onClick = { navigateToTab(BottomTab.HOME) },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_home),
                                fontWeight = if (activeTab == BottomTab.HOME) FontWeight.Bold else FontWeight.SemiBold,
                            )
                        },
                    )
                    NavigationRailItem(
                        selected = activeTab == BottomTab.MATCHES,
                        onClick = { navigateToTab(BottomTab.MATCHES) },
                        icon = { Icon(Icons.Rounded.SportsTennis, contentDescription = null) },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_matches),
                                fontWeight = if (activeTab == BottomTab.MATCHES) FontWeight.Bold else FontWeight.SemiBold,
                            )
                        },
                    )
                    NavigationRailItem(
                        selected = activeTab == BottomTab.PLAYERS,
                        onClick = { navigateToTab(BottomTab.PLAYERS) },
                        icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_players),
                                fontWeight = if (activeTab == BottomTab.PLAYERS) FontWeight.Bold else FontWeight.SemiBold,
                            )
                        },
                    )
                    NavigationRailItem(
                        selected = activeTab == BottomTab.STATS,
                        onClick = { navigateToTab(BottomTab.STATS) },
                        icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                        label = {
                            Text(
                                text = stringResource(R.string.nav_stats),
                                fontWeight = if (activeTab == BottomTab.STATS) FontWeight.Bold else FontWeight.SemiBold,
                            )
                        },
                    )
                }
            }

            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavRail && showChromeNav) {
                        TennisBottomBar(
                            currentRoute = activeTabRoute,
                            onNavigate = navigateToTab,
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.background,
            ) { innerPadding ->
                val contentInsets = if (useNavRail && showChromeNav) {
                    WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Bottom)
                } else {
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                }
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_MAIN_TABS,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .windowInsetsPadding(contentInsets),
                ) {
                    composable(ROUTE_MAIN_TABS) {
                        val isSelectionLocked = activeTab == BottomTab.MATCHES && isMatchesSelectionMode
                        BackHandler(enabled = pagerState.currentPage != 0 && !isSelectionLocked) {
                            scope.launch { pagerState.animateScrollToPage(0) }
                        }
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = !isSelectionLocked,
                            beyondViewportPageCount = 1,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            when (MAIN_PAGER_TABS[page]) {
                                BottomTab.HOME -> HomeScreen(
                                    userName = displayName,
                                    userNationality = userNationality,
                                    avatarUrl = avatarUrl,
                                    isOnline = isOnline,
                                    summary = analytics.summary,
                                    matchesState = matchesState,
                                    opponentsState = opponentsState,
                                    playerNationalities = playerNationalities,
                                    onAvatarClick = { navController.navigate(ROUTE_PROFILE_SETTINGS) },
                                    onAddMatchClick = { navController.navigate("match_form") },
                                    onMatchClick = { matchId -> navController.navigate("match_detail/$matchId") },
                                    onOpponentClick = { oppId -> navController.navigate("opponent_profile/$oppId") },
                                    onViewAllMatches = { navigateToTab(BottomTab.MATCHES) },
                                    onViewAllPlayers = { navigateToTab(BottomTab.PLAYERS) },
                                )
                                BottomTab.MATCHES -> MatchesScreen(
                                    matchesState = matchesState,
                                    userDisplayName = displayName,
                                    userNationality = userNationality,
                                    playerNationalities = playerNationalities,
                                    onMatchClick = { matchId -> navController.navigate("match_detail/$matchId") },
                                    onSetArchived = { matchId, archived -> viewModel.setMatchArchived(matchId, archived) },
                                    onSetMatchesArchived = { matchIds, archived -> viewModel.setMatchesArchived(matchIds, archived) },
                                    onDeleteMatch = { matchId -> viewModel.deleteMatch(matchId) },
                                    onDeleteMatches = { matchIds -> viewModel.deleteMatches(matchIds) },
                                    onStatusMessage = { msg -> viewModel.showStatusMessage(msg) },
                                    onSelectionModeChanged = { isMatchesSelectionMode = it },
                                )
                                BottomTab.PLAYERS -> PlayersScreen(
                                    opponentsState = opponentsState,
                                    matchesState = matchesState,
                                    onCreateOpponentClick = { navController.navigate("opponent_form") },
                                    onOpponentClick = { oppId -> navController.navigate("opponent_profile/$oppId") },
                                )
                                BottomTab.STATS -> StatsScreen(
                                    analytics = analytics,
                                    onOpponentClick = { oppId -> navController.navigate("opponent_profile/$oppId") },
                                    matches = matches,
                                    opponents = opponents,
                                )
                                BottomTab.ADD_MATCH -> Unit
                            }
                        }
                    }

                    composable(
                        route = ROUTE_CREATE_OPPONENT,
                        arguments = listOf(navArgument("opponentId") { type = NavType.StringType; nullable = true }),
                    ) { entry ->
                        val oppId = entry.arguments?.getString("opponentId")
                        val existing = opponents.find { it.id == oppId }
                        CreateEditOpponentScreen(
                            existingOpponent = existing,
                            onBack = { navController.popBackStack() },
                            onSave = { first, last, club, nationality, notes ->
                                if (existing == null) {
                                    viewModel.createOpponent(first, last, club, nationality, notes)
                                } else {
                                    viewModel.updateOpponent(existing.id, first, last, club, nationality, notes)
                                }
                            },
                        )
                    }

                    composable(
                        route = ROUTE_OPPONENT_PROFILE,
                        arguments = listOf(navArgument("opponentId") { type = NavType.StringType }),
                    ) { entry ->
                        val oppId = entry.arguments?.getString("opponentId").orEmpty()
                        val opp = opponents.find { it.id == oppId }
                        OpponentProfileScreen(
                            opponent = opp,
                            allMatches = matches,
                            userDisplayName = displayName,
                            userNationality = userNationality,
                            playerNationalities = playerNationalities,
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate("opponent_form?opponentId=$oppId") },
                            onMatchClick = { matchId -> navController.navigate("match_detail/$matchId") },
                            onDelete = { viewModel.deleteOpponent(oppId) },
                        )
                    }

                    composable(
                        route = ROUTE_ADD_EDIT_MATCH,
                        arguments = listOf(navArgument("matchId") { type = NavType.StringType; nullable = true }),
                    ) { entry ->
                        val matchId = entry.arguments?.getString("matchId")
                        val existing = matches.find { it.id == matchId }
                        AddEditMatchScreen(
                            existingMatch = existing,
                            defaultSurface = currentDefaultSurface,
                            opponents = opponents,
                            userDisplayName = displayName,
                            onBack = { navController.popBackStack() },
                            onCreateOpponentInline = { first, last, club, nationality, notes ->
                                viewModel.createOpponent(first, last, club, nationality, notes)
                            },
                            onSaveMatch = { oppId, oppName, oppClub, teamId, teamName, opp2Id, opp2Name, format, surface, dateMillis, duration, location, result, decidedByTieBreak, sets, notes, rating ->
                                if (existing == null) {
                                    viewModel.createMatch(
                                        oppId, oppName, oppClub, teamId, teamName, opp2Id, opp2Name,
                                        format, surface, dateMillis, duration, location, result, decidedByTieBreak, sets, notes, rating,
                                    )
                                } else {
                                    viewModel.updateMatch(
                                        existing.id, oppId, oppName, oppClub, teamId, teamName, opp2Id, opp2Name,
                                        format, surface, dateMillis, duration, location, result, decidedByTieBreak, sets, notes, rating,
                                    )
                                }
                            },
                        )
                    }

                    composable(
                        route = ROUTE_MATCH_DETAIL,
                        arguments = listOf(navArgument("matchId") { type = NavType.StringType }),
                    ) { entry ->
                        val matchId = entry.arguments?.getString("matchId").orEmpty()
                        val match = matches.find { it.id == matchId }
                        MatchDetailScreen(
                            match = match,
                            userDisplayName = displayName,
                            userNationality = userNationality,
                            playerNationalities = playerNationalities,
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate("match_form?matchId=$matchId") },
                            onDelete = { viewModel.deleteMatch(matchId) },
                            onStatusMessage = { msg -> viewModel.showStatusMessage(msg) },
                        )
                    }

                    composable(ROUTE_PROFILE_SETTINGS) {
                        ProfileSettingsScreen(
                            profile = profile,
                            fallbackName = displayName,
                            fallbackEmail = email,
                            avatarUrl = avatarUrl,
                            currentTheme = currentTheme,
                            currentLightColorTheme = currentLightColorTheme,
                            currentLanguage = currentLanguage,
                            currentDefaultSurface = currentDefaultSurface,
                            recentlyDeletedCount = deletedMatches.size + deletedOpponents.size,
                            onBack = { navController.popBackStack() },
                            onOpenRecentlyDeleted = { navController.navigate(ROUTE_RECENTLY_DELETED) },
                            onSave = { name, age, hand, nationality, language, theme, lightColorTheme, defaultSurface ->
                                val result = viewModel.updateProfileAndSettings(
                                    name = name,
                                    age = age,
                                    dominantHand = hand,
                                    nationality = nationality,
                                    language = language,
                                    theme = theme,
                                    lightColorTheme = lightColorTheme,
                                    defaultSurface = defaultSurface,
                                )
                                if (result.isSuccess) {
                                    viewModel.showStatusMessage(context.getString(R.string.profile_save_success))
                                }
                            },
                            onSignOut = {
                                onPrepareAuthTransition()
                                signOut(credentialManager, scope, onSignOutComplete = onSignedOut)
                            },
                            onDeleteAccountAndData = {
                                deleteFirebaseAccountWithCleanup(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onPrepareAuthTransition = onPrepareAuthTransition,
                                    onCaptureRollback = { uid -> viewModel.captureLocalRollback(uid) },
                                    onDeleteLocalData = { uid -> viewModel.deleteLocalUserDataForUid(uid) },
                                )
                            },
                            onReauthenticateAndDeleteAccount = {
                                reauthenticateAndDeleteFirebaseAccount(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onPrepareAuthTransition = onPrepareAuthTransition,
                                    onCaptureRollback = { uid -> viewModel.captureLocalRollback(uid) },
                                    onDeleteLocalData = { uid -> viewModel.deleteLocalUserDataForUid(uid) },
                                )
                            },
                            onExportBackupJson = { viewModel.exportBackupJson(currentDefaultSurface) },
                            onParseBackupJson = { raw -> viewModel.parseBackupJson(raw) },
                            onImportBackupPayload = { payload -> viewModel.importBackupPayload(payload) },
                            onStatusMessage = { msg -> viewModel.showStatusMessage(msg) },
                        )
                    }

                    composable(ROUTE_RECENTLY_DELETED) {
                        RecentlyDeletedScreen(
                            deletedMatches = deletedMatches,
                            deletedOpponents = deletedOpponents,
                            userDisplayName = displayName,
                            userNationality = userNationality,
                            playerNationalities = playerNationalities,
                            onBack = { navController.popBackStack() },
                            onRestoreMatch = { matchId -> viewModel.restoreMatch(matchId) },
                            onDeleteMatchForever = { matchId -> viewModel.deleteMatchPermanently(matchId) },
                            onRestoreOpponent = { oppId -> viewModel.restoreOpponent(oppId) },
                            onDeleteOpponentForever = { oppId -> viewModel.deleteOpponentPermanently(oppId) },
                        )
                    }
                }
            }
        }
    }
}
