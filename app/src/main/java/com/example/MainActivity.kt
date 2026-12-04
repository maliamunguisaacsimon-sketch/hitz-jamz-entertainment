package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.isBootstrapAdmin
import com.example.data.firebase.signOutUser
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.data.repository.HitzJamzRepository
import com.example.media.AudioPlayerManager
import com.example.media.DownloadStatus
import com.example.media.Mp3DownloadManager
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DownloadsLibraryScreen
import com.example.ui.screens.ExploreCategoriesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.TrackDetailScreen
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HitzJamzTheme
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.viewmodel.HitzJamzViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val LIBRARY = "library"
    const val ADMIN = "admin"
    const val TRACK_DETAIL = "track/{trackId}"
    fun trackDetail(trackId: String): String = "track/$trackId"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HitzJamzTheme(darkTheme = true) {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            HitzJamzMainShell(user = user)
        }
    }
}

@Composable
private fun HitzJamzMainShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: HitzJamzViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = HitzJamzRepository(db)
                val player = AudioPlayerManager()
                val downloader = Mp3DownloadManager(app)
                HitzJamzViewModel(
                    repository = repo,
                    audioPlayerManager = player,
                    downloadManager = downloader,
                    currentUserId = user.uid,
                    initialIsAdmin = isBootstrapAdmin(user)
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val tracksState by viewModel.tracksState.collectAsStateWithLifecycle()
    val adsState by viewModel.adsState.collectAsStateWithLifecycle()
    val trafficState by viewModel.trafficState.collectAsStateWithLifecycle()
    val allCommentsState by viewModel.allCommentsState.collectAsStateWithLifecycle()
    val trackCommentsState by viewModel.selectedTrackCommentsState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val destinations = remember(isAdmin) {
        buildList {
            add(NavDestinationItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"))
            add(NavDestinationItem(Routes.EXPLORE, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"))
            add(NavDestinationItem(Routes.LIBRARY, "Library", Icons.Filled.DownloadDone, Icons.Outlined.DownloadDone, "nav_library"))
            if (isAdmin) {
                add(NavDestinationItem(Routes.ADMIN, "Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"))
            }
        }
    }

    val navigateToTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openTrackDetail: (Track) -> Unit = { track ->
        viewModel.openTrack(track)
        navController.navigate(Routes.trackDetail(track.id))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        val isExpandedWidth = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpandedWidth) {
                    Column {
                        if (playbackState.currentTrack != null && currentRoute != Routes.TRACK_DETAIL) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onNext = { viewModel.playNext() },
                                onOpenTrack = openTrackDetail
                            )
                        }
                        NavigationBar(
                            containerColor = CharcoalSurface,
                            contentColor = PureWhite
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTopTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = ObsidianBlack,
                                        selectedTextColor = BrightGold,
                                        indicatorColor = MoltenGold,
                                        unselectedIconColor = MutedSilver,
                                        unselectedTextColor = MutedSilver
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpandedWidth) {
                    NavigationRail(
                        containerColor = CharcoalSurface,
                        contentColor = PureWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBlack,
                                    selectedTextColor = BrightGold,
                                    indicatorColor = MoltenGold,
                                    unselectedIconColor = MutedSilver,
                                    unselectedTextColor = MutedSilver
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                categoriesState = categoriesState,
                                tracksState = tracksState,
                                adsState = adsState,
                                playbackState = playbackState,
                                downloadStates = downloadStates,
                                searchQuery = searchQuery,
                                isAdmin = isAdmin,
                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                onSelectCategoryAndExplore = { catId ->
                                    viewModel.selectCategory(catId)
                                    navigateToTopTab(Routes.EXPLORE)
                                },
                                onOpenTrack = openTrackDetail,
                                onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                                onDownloadTrack = { viewModel.downloadTrack(it) },
                                onAdImpression = { viewModel.recordAdImpression(it) },
                                onAdClick = { viewModel.recordAdClick(it.id) },
                                onOpenAdmin = { navigateToTopTab(Routes.ADMIN) },
                                onSignOut = {
                                    signOutUser(credentialManager, scope)
                                }
                            )
                        }

                        composable(Routes.EXPLORE) {
                            ExploreCategoriesScreen(
                                categoriesState = categoriesState,
                                tracksState = tracksState,
                                adsState = adsState,
                                selectedCategoryId = selectedCategoryId,
                                searchQuery = searchQuery,
                                playbackState = playbackState,
                                downloadStates = downloadStates,
                                onSelectCategory = { viewModel.selectCategory(it) },
                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                onOpenTrack = openTrackDetail,
                                onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                                onDownloadTrack = { viewModel.downloadTrack(it) },
                                onAdImpression = { viewModel.recordAdImpression(it) },
                                onAdClick = { viewModel.recordAdClick(it.id) }
                            )
                        }

                        composable(Routes.LIBRARY) {
                            DownloadsLibraryScreen(
                                tracksState = tracksState,
                                userProfileState = userProfileState,
                                downloadStates = downloadStates,
                                playbackState = playbackState,
                                onOpenTrack = openTrackDetail,
                                onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                                onDownloadTrack = { viewModel.downloadTrack(it) },
                                onRemoveDownload = { viewModel.deleteDownloadedTrack(it) }
                            )
                        }

                        composable(Routes.ADMIN) {
                            AdminDashboardScreen(
                                isAdmin = isAdmin,
                                categoriesState = categoriesState,
                                tracksState = tracksState,
                                adsState = adsState,
                                trafficState = trafficState,
                                commentsState = allCommentsState,
                                onSaveTrack = { tr, done -> viewModel.saveTrack(tr, done) },
                                onDeleteTrack = { viewModel.deleteTrack(it) },
                                onSaveCategory = { id, name, desc, order, done ->
                                    viewModel.saveCategory(id, name, desc, order, done)
                                },
                                onDeleteCategory = { viewModel.deleteCategory(it) },
                                onSaveAd = { ad, done -> viewModel.saveAd(ad, done) },
                                onDeleteAd = { viewModel.deleteAd(it) },
                                onModerateComment = { id, app -> viewModel.moderateComment(id, app) },
                                onDeleteComment = { viewModel.deleteComment(it) },
                                onSeedStarterCatalog = { viewModel.seedStarterCatalog() }
                            )
                        }

                        composable(
                            route = Routes.TRACK_DETAIL,
                            arguments = listOf(navArgument("trackId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val trackId = backStackEntry.arguments?.getString("trackId") ?: ""
                            val allTracks = (tracksState as? UiState.Success)?.data ?: emptyList()
                            val track = allTracks.firstOrNull { it.id == trackId }
                            if (track == null) {
                                LaunchedEffect(trackId) {
                                    navController.popBackStack()
                                }
                            } else {
                                DisposableEffect(track.id) {
                                    viewModel.openTrack(track)
                                    onDispose { }
                                }
                                val related = remember(allTracks, track.id) {
                                    allTracks.filter {
                                        it.id != track.id && (it.categoryId == track.categoryId || it.artistName == track.artistName)
                                    }.ifEmpty {
                                        allTracks.filter { it.id != track.id }
                                    }.take(6)
                                }
                                val favs = (userProfileState as? UiState.Success)?.data?.favoriteTrackIds ?: emptyList()
                                TrackDetailScreen(
                                    track = track,
                                    relatedTracks = related,
                                    commentsState = trackCommentsState,
                                    adsState = adsState,
                                    playbackState = playbackState,
                                    downloadStatus = downloadStates[track.id] ?: DownloadStatus.Idle,
                                    downloadStates = downloadStates,
                                    isFavorite = favs.contains(track.id),
                                    currentUserId = user.uid,
                                    isAdmin = isAdmin,
                                    onBack = { navController.popBackStack() },
                                    onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                                    onTogglePlayPause = { viewModel.togglePlayPause() },
                                    onSeekToFraction = { viewModel.seekToFraction(it) },
                                    onNext = { viewModel.playNext() },
                                    onPrevious = { viewModel.playPrevious() },
                                    onDownloadTrack = { viewModel.downloadTrack(it) },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onPostComment = { tr, txt -> viewModel.postComment(tr, txt) },
                                    onDeleteComment = { viewModel.deleteComment(it) },
                                    onOpenRelatedTrack = openTrackDetail,
                                    onAdImpression = { viewModel.recordAdImpression(it) },
                                    onAdClick = { viewModel.recordAdClick(it.id) }
                                )
                            }
                        }
                    }

                    if (isExpandedWidth && playbackState.currentTrack != null && currentRoute != Routes.TRACK_DETAIL) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onNext = { viewModel.playNext() },
                            onOpenTrack = openTrackDetail,
                            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}
