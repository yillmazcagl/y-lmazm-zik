package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.performSignOut
import com.example.data.MusicFirestoreRepository
import com.example.firebase.configureAppCheck
import com.example.model.PlayerVisualMode
import com.example.model.UserAudioProfile
import com.example.ui.components.FullPlayerOverlay
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.YouTubeEmbeddedPlayer
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CoverStudioScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryBlendScreen
import com.example.ui.screens.SearchDiscoveryScreen
import com.example.ui.screens.SettingsEqualizerScreen
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.YilmazMusicTheme
import com.example.viewmodel.CloudState
import com.example.viewmodel.CoverStudioViewModel
import com.example.viewmodel.LibraryViewModel
import com.example.viewmodel.PlayerViewModel
import com.example.viewmodel.RepeatMode
import com.example.viewmodel.SearchAiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

const val ROUTE_HOME = "home"
const val ROUTE_SEARCH = "search"
const val ROUTE_LIBRARY = "library"
const val ROUTE_STUDIO = "studio"
const val ROUTE_SETTINGS = "settings"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val AppDestinations = listOf(
    NavDestination(ROUTE_HOME, "Ana Sayfa", Icons.Rounded.Home, Icons.Outlined.Home),
    NavDestination(ROUTE_SEARCH, "Keşfet", Icons.Rounded.Search, Icons.Outlined.Search),
    NavDestination(ROUTE_LIBRARY, "Kitaplık", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavDestination(ROUTE_STUDIO, "AI Stüdyo", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavDestination(ROUTE_SETTINGS, "Ayarlar", Icons.Rounded.Tune, Icons.Outlined.Tune)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            YilmazMusicTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRootGate()
                }
            }
        }
    }
}

@Composable
private fun AppRootGate() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedMusicApp(currentUser = user)
        }
    }
}

@Composable
private fun AuthenticatedMusicApp(currentUser: FirebaseUser) {
    val context = LocalContext.current
    val uid = currentUser.uid
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val repository = remember(uid) { MusicFirestoreRepository(context.applicationContext) }
    val libraryViewModel: LibraryViewModel = viewModel(
        key = "library_$uid",
        factory = LibraryViewModel.provideFactory(repository)
    )
    val playerViewModel: PlayerViewModel = viewModel(key = "player_$uid")
    val searchAiViewModel: SearchAiViewModel = viewModel(key = "search_$uid")
    val coverStudioViewModel: CoverStudioViewModel = viewModel(key = "studio_$uid")

    val playerState by playerViewModel.uiState.collectAsStateWithLifecycle()
    val searchState by searchAiViewModel.uiState.collectAsStateWithLifecycle()
    val studioState by coverStudioViewModel.uiState.collectAsStateWithLifecycle()
    val profileState by libraryViewModel.profileState.collectAsStateWithLifecycle()
    val likedState by libraryViewModel.likedTracksState.collectAsStateWithLifecycle()
    val playlistsState by libraryViewModel.playlistsState.collectAsStateWithLifecycle()
    val blendsState by libraryViewModel.blendsState.collectAsStateWithLifecycle()
    val statusBanner by libraryViewModel.statusBanner.collectAsStateWithLifecycle()

    val profile = (profileState as? CloudState.Success)?.data ?: UserAudioProfile(
        displayName = currentUser.displayName ?: "Müzik Sever"
    )
    val likedTracks = (likedState as? CloudState.Success)?.data.orEmpty()
    val playlists = (playlistsState as? CloudState.Success)?.data.orEmpty()
    val blends = (blendsState as? CloudState.Success)?.data.orEmpty()

    LaunchedEffect(profile.autoVideoMode) {
        playerViewModel.applyAutoVideoDefault(profile.autoVideoMode)
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            libraryViewModel.clearBanner()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME
    var libraryInitialSubTab by remember { mutableIntStateOf(0) }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Single mounted YouTube WebView that seamlessly moves between hidden audio mode and visible 16:9 video mode!
    val sharedYouTubePlayer = remember {
        movableContentOf {
            YouTubeEmbeddedPlayer(
                track = playerState.currentTrack,
                isPlaying = playerState.isPlaying,
                reloadNonce = playerState.playerReloadNonce,
                modifier = Modifier.fillMaxSize(),
                onPlaybackStateChanged = { playing ->
                    playerViewModel.setPlayingFromWebView(playing)
                },
                onProgressUpdated = { elapsed, duration ->
                    playerViewModel.updatePlaybackProgress(elapsed, duration)
                },
                onTrackEnded = {
                    if (playerState.repeatMode == RepeatMode.ONE) {
                        playerViewModel.playTrack(playerState.currentTrack, playerState.queue, playerState.isPlayerExpanded)
                    } else {
                        playerViewModel.skipNext()
                    }
                }
            )
        }
    }

    val isCurrentTrackLiked = remember(playerState.currentTrack, likedTracks) {
        val cur = playerState.currentTrack
        likedTracks.any { (cur.videoId.isNotBlank() && it.videoId == cur.videoId) || it.title == cur.title }
    }

    val showVisibleVideoInFullPlayer =
        playerState.isPlayerExpanded && playerState.visualMode == PlayerVisualMode.YOUTUBE_VIDEO

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        val useNavRail = maxWidth >= 720.dp

        // Keep YouTube player mounted invisibly when in Audio/Canvas/Collapsed mode so audio never restarts
        if (!showVisibleVideoInFullPlayer) {
            Box(
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0f)
            ) {
                sharedYouTubePlayer()
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = ObsidianBlack,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    Column(modifier = Modifier.background(ObsidianBlack)) {
                        MiniPlayerBar(
                            playerState = playerState,
                            isLiked = isCurrentTrackLiked,
                            onExpand = { playerViewModel.setExpanded(true) },
                            onTogglePlayPause = { playerViewModel.togglePlayPause() },
                            onToggleVideoMode = { playerViewModel.toggleMiniVideoIcon() },
                            onToggleLike = { libraryViewModel.toggleLike(playerState.currentTrack) }
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonGreen,
                                        selectedTextColor = NeonGreen,
                                        indicatorColor = NeonGreen.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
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
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        AppDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonGreen,
                                    selectedTextColor = NeonGreen,
                                    indicatorColor = NeonGreen.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                displayName = profile.displayName,
                                currentTrack = playerState.currentTrack,
                                likedTracks = likedTracks,
                                blendCount = blends.size,
                                onPlayTrack = { track, queue, expand ->
                                    playerViewModel.playTrack(track, queue, expand)
                                },
                                onPlayTrackVideo = { track, queue ->
                                    playerViewModel.setVisualMode(PlayerVisualMode.YOUTUBE_VIDEO)
                                    playerViewModel.playTrack(track, queue, openFullPlayer = true)
                                },
                                onToggleLike = { libraryViewModel.toggleLike(it) },
                                onSearchArtistOnYouTube = { artistQuery ->
                                    searchAiViewModel.searchYouTube(artistQuery)
                                    navigateTo(ROUTE_SEARCH)
                                },
                                onOpenBlendTab = {
                                    libraryInitialSubTab = 1
                                    navigateTo(ROUTE_LIBRARY)
                                },
                                onOpenStudioTab = { navigateTo(ROUTE_STUDIO) },
                                onOpenSettingsTab = { navigateTo(ROUTE_SETTINGS) }
                            )
                        }

                        composable(ROUTE_SEARCH) {
                            SearchDiscoveryScreen(
                                state = searchState,
                                currentTrack = playerState.currentTrack,
                                likedTracks = likedTracks,
                                onQueryChange = { searchAiViewModel.updateQuery(it) },
                                onSearchYouTube = { searchAiViewModel.searchYouTube(it) },
                                onAiQueryChange = { searchAiViewModel.updateAiQuery(it) },
                                onDiscoverWithAi = { searchAiViewModel.discoverWithGoogleSearch(it) },
                                onPlayTrack = { track, queue, expand ->
                                    playerViewModel.playTrack(track, queue, expand)
                                },
                                onPlayTrackVideo = { track, queue ->
                                    playerViewModel.setVisualMode(PlayerVisualMode.YOUTUBE_VIDEO)
                                    playerViewModel.playTrack(track, queue, openFullPlayer = true)
                                },
                                onToggleLike = { libraryViewModel.toggleLike(it) }
                            )
                        }

                        composable(ROUTE_LIBRARY) {
                            LibraryBlendScreen(
                                currentUid = uid,
                                initialTab = libraryInitialSubTab,
                                likedState = likedState,
                                playlistsState = playlistsState,
                                blendsState = blendsState,
                                onCreatePlaylist = { name, desc -> libraryViewModel.createPlaylist(name, desc) },
                                onDeletePlaylist = { libraryViewModel.deletePlaylist(it) },
                                onCreateBlend = { libraryViewModel.createBlend(it) },
                                onJoinBlend = { libraryViewModel.joinBlend(it) },
                                onDeleteBlend = { libraryViewModel.deleteBlend(it) },
                                onPlayTracks = { tracks ->
                                    if (tracks.isNotEmpty()) {
                                        playerViewModel.playTrack(tracks.first(), tracks, openFullPlayer = true)
                                    }
                                },
                                onCopyNotice = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )
                        }

                        composable(ROUTE_STUDIO) {
                            CoverStudioScreen(
                                state = studioState,
                                playlists = playlists,
                                onPromptChange = { coverStudioViewModel.updatePrompt(it) },
                                onSelectResolution = { coverStudioViewModel.selectResolution(it) },
                                onSelectAspectRatio = { coverStudioViewModel.selectAspectRatio(it) },
                                onGenerate = { coverStudioViewModel.generateCover() },
                                onSaveToPlaylist = { plId, newName, bmp, ratio, res ->
                                    libraryViewModel.saveAiCoverToPlaylist(plId, newName, bmp, ratio, res)
                                },
                                onApplyAsCanvas = { bmp ->
                                    playerViewModel.setCustomCanvasBitmap(bmp)
                                    playerViewModel.setExpanded(true)
                                }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsEqualizerScreen(
                                profile = profile,
                                userEmail = currentUser.email,
                                onSaveSettings = { eqPreset, eqBands, bass, virt, cf, norm, gapless, quality, autoVid ->
                                    libraryViewModel.saveAudioSettings(
                                        eqPreset = eqPreset,
                                        eqBands = eqBands,
                                        bassBoost = bass,
                                        virtualizer = virt,
                                        crossfadeSeconds = cf,
                                        normalizeVolume = norm,
                                        gaplessPlayback = gapless,
                                        audioQuality = quality,
                                        autoVideoMode = autoVid
                                    )
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Ses & Ekolayzır ayarların kaydedildi.")
                                    }
                                },
                                onSignOut = {
                                    performSignOut(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }
                    }

                    if (useNavRail) {
                        MiniPlayerBar(
                            playerState = playerState,
                            isLiked = isCurrentTrackLiked,
                            onExpand = { playerViewModel.setExpanded(true) },
                            onTogglePlayPause = { playerViewModel.togglePlayPause() },
                            onToggleVideoMode = { playerViewModel.toggleMiniVideoIcon() },
                            onToggleLike = { libraryViewModel.toggleLike(playerState.currentTrack) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                        )
                    }
                }
            }
        }

        // Full-Screen Spotify-style Player Sheet Overlay
        AnimatedVisibility(
            visible = playerState.isPlayerExpanded,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            FullPlayerOverlay(
                playerState = playerState,
                eqPresetLabel = profile.eqPreset,
                isLiked = isCurrentTrackLiked,
                playlists = playlists,
                videoPlayerSlot = {
                    if (showVisibleVideoInFullPlayer) {
                        sharedYouTubePlayer()
                    }
                },
                onCollapse = { playerViewModel.setExpanded(false) },
                onTogglePlayPause = { playerViewModel.togglePlayPause() },
                onSkipNext = { playerViewModel.skipNext() },
                onSkipPrevious = { playerViewModel.skipPrevious() },
                onToggleShuffle = { playerViewModel.toggleShuffle() },
                onCycleRepeat = { playerViewModel.cycleRepeatMode() },
                onToggleVideoIcon = { playerViewModel.toggleMiniVideoIcon() },
                onSelectVisualMode = { playerViewModel.setVisualMode(it) },
                onToggleLike = { libraryViewModel.toggleLike(playerState.currentTrack) },
                onAddToPlaylist = { pl, tr -> libraryViewModel.addTrackToPlaylist(pl, tr) },
                onSetSleepTimer = { playerViewModel.setSleepTimer(it) },
                onOpenEqualizer = { navigateTo(ROUTE_SETTINGS) }
            )
        }
    }
}
