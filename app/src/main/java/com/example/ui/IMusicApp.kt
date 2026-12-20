package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.common.FormatUtils
import com.example.core.common.ShareHelper
import com.example.core.navigation.NavRoutes
import com.example.domain.model.Song
import com.example.feature.equalizer.EqualizerScreen
import com.example.feature.home.HomeScreen
import com.example.feature.immersiveaudio.ImmersiveStudioScreen
import com.example.feature.library.LibraryScreen
import com.example.feature.player.NowPlayingScreen
import com.example.feature.playlist.PlaylistScreen
import com.example.feature.profile.ProfileScreen
import com.example.feature.search.SearchScreen
import com.example.feature.secondary.AudioDevicesScreen
import com.example.feature.secondary.DownloadsScreen
import com.example.feature.secondary.InfoDocumentScreen
import com.example.feature.secondary.LyricsScreen
import com.example.feature.secondary.QueueScreen
import com.example.feature.secondary.SleepTimerScreen
import com.example.feature.settings.SettingsScreen
import com.example.feature.splash.SplashScreen
import com.example.ui.components.IMusicBottomNavBar
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.ShareFloatingButton
import com.example.ui.theme.IMusicTheme
import com.example.ui.theme.LocalIMusicExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IMusicApp(viewModel: IMusicViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val songs by viewModel.allSongs.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()
    val capabilities by viewModel.deviceCapabilities.collectAsStateWithLifecycle()
    val stats by viewModel.listeningStats.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasAudioPerm by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val rewardUnlocked by viewModel.rewardUnlockedPresets.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedLibraryTab by remember { mutableIntStateOf(0) }

    // Modal state
    var overflowSong by remember { mutableStateOf<Song?>(null) }
    var infoSong by remember { mutableStateOf<Song?>(null) }
    var deleteSongConfirm by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var addToPlaylistSongIds by remember { mutableStateOf<List<Long>?>(null) }

    // Permission check & launchers
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionStatusChanged(granted)
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[audioPermission] == true
        viewModel.onPermissionStatusChanged(granted)
        if (!granted) {
            viewModel.emitToast("You can still import audio files anytime via + button")
        }
    }

    val safImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.importAudioFile(uri)
        }
    }

    val requestAudioPermissions: () -> Unit = {
        val perms = mutableListOf(audioPermission)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    val shareCurrentOrApp: () -> Unit = {
        val curr = playbackState.currentSong
        if (curr != null) {
            ShareHelper.shareSong(context, curr, audioState.mode.displayName)
        } else {
            ShareHelper.shareApp(context)
        }
    }

    IMusicTheme(
        themePreference = settings.themePreference,
        accentOption = settings.accentOption,
        animationsEnabled = settings.animationsEnabled,
        albumArtBackdrop = settings.albumArtBackdrop
    ) {
        val showBottomNav = currentRoute in setOf(
            NavRoutes.HOME, NavRoutes.LIBRARY, NavRoutes.STUDIO, NavRoutes.PROFILE
        )
        val showMiniPlayer = currentRoute != null &&
            currentRoute != NavRoutes.SPLASH &&
            currentRoute != NavRoutes.NOW_PLAYING &&
            playbackState.currentSong != null &&
            !playbackState.isMiniPlayerDismissed
        val showShareFab = currentRoute in setOf(
            NavRoutes.HOME, NavRoutes.LIBRARY, NavRoutes.STUDIO, NavRoutes.PROFILE
        )

        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = NavRoutes.SPLASH,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(NavRoutes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(NavRoutes.HOME) {
                                popUpTo(NavRoutes.SPLASH) { inclusive = true }
                            }
                            activity?.let { viewModel.adMobManager.showAppOpenIfReady(it) }
                        }
                    )
                }

                composable(NavRoutes.HOME) {
                    HomeScreen(
                        songs = songs,
                        recentlyPlayed = recentlyPlayed,
                        recentlyAdded = recentlyAdded,
                        favorites = favorites,
                        albums = albums,
                        artists = artists,
                        playlists = playlists,
                        activeMode = audioState.mode,
                        hasAudioPermission = hasAudioPerm,
                        onRequestPermission = requestAudioPermissions,
                        onImportAudio = { safImportLauncher.launch(arrayOf("audio/*")) },
                        onSelectMode = viewModel::setAudioMode,
                        onPlaySongList = viewModel::playSongs,
                        onOpenSearch = { navController.navigate(NavRoutes.SEARCH) },
                        onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                        onOpenLibraryTab = { tab ->
                            selectedLibraryTab = tab
                            navController.navigate(NavRoutes.LIBRARY) {
                                popUpTo(NavRoutes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenStudio = {
                            navController.navigate(NavRoutes.STUDIO) {
                                popUpTo(NavRoutes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                        onOpenPlaylist = { id -> navController.navigate(NavRoutes.playlistRoute(id)) },
                        onOpenNowPlaying = { navController.navigate(NavRoutes.NOW_PLAYING) }
                    )
                }

                composable(NavRoutes.LIBRARY) {
                    LibraryScreen(
                        selectedTab = selectedLibraryTab,
                        onSelectTab = { selectedLibraryTab = it },
                        songs = songs,
                        favorites = favorites,
                        recentlyPlayed = recentlyPlayed,
                        recentlyAdded = recentlyAdded,
                        albums = albums,
                        artists = artists,
                        playlists = playlists,
                        folders = folders,
                        genres = genres,
                        playbackState = playbackState,
                        sortOrder = settings.sortOrder,
                        isScanning = isScanning,
                        onChangeSort = { order -> viewModel.updateSettings { it.copy(sortOrder = order) } },
                        onRescan = { viewModel.scanLibrary(silent = false) },
                        onImportAudio = { safImportLauncher.launch(arrayOf("audio/*")) },
                        onOpenSearch = { navController.navigate(NavRoutes.SEARCH) },
                        onPlaySongs = viewModel::playSongs,
                        onSongMore = { overflowSong = it },
                        onOpenPlaylist = { id -> navController.navigate(NavRoutes.playlistRoute(id)) },
                        onCreatePlaylist = { showCreatePlaylist = true },
                        onAddSelectedToPlaylist = { ids -> addToPlaylistSongIds = ids }
                    )
                }

                composable(NavRoutes.STUDIO) {
                    ImmersiveStudioScreen(
                        audioState = audioState,
                        isPlaying = playbackState.isPlaying,
                        capabilities = capabilities,
                        visualizerManager = viewModel.audioEngine.visualizerManager,
                        rewardUnlocked = rewardUnlocked,
                        onSelectMode = viewModel::setAudioMode,
                        onUpdateState = viewModel::updateAudioState,
                        onApplyFourDPreset = viewModel::applyFourDPreset,
                        onSelectTrajectory = viewModel::setTrajectory8D,
                        onOpenDevices = { navController.navigate(NavRoutes.DEVICES) },
                        onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                        onWatchRewardAd = {
                            if (activity != null) {
                                viewModel.adMobManager.showRewarded(
                                    activity = activity,
                                    onRewarded = { viewModel.unlockBonusPresets() },
                                    onUnavailable = { viewModel.unlockBonusPresets() }
                                )
                            } else viewModel.unlockBonusPresets()
                        }
                    )
                }

                composable(NavRoutes.PROFILE) {
                    ProfileScreen(
                        displayName = settings.displayName,
                        stats = stats,
                        rewardUnlocked = rewardUnlocked,
                        onUpdateName = { name -> viewModel.updateSettings { it.copy(displayName = name) } },
                        onOpenPlaylists = {
                            selectedLibraryTab = 3
                            navController.navigate(NavRoutes.LIBRARY) { launchSingleTop = true }
                        },
                        onOpenFavorites = {
                            selectedLibraryTab = 6
                            navController.navigate(NavRoutes.LIBRARY) { launchSingleTop = true }
                        },
                        onOpenDownloads = { navController.navigate(NavRoutes.DOWNLOADS) },
                        onOpenHistory = {
                            selectedLibraryTab = 7
                            navController.navigate(NavRoutes.LIBRARY) { launchSingleTop = true }
                        },
                        onOpenSleepTimer = { navController.navigate(NavRoutes.SLEEP_TIMER) },
                        onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) },
                        onShareApp = { ShareHelper.shareApp(context) },
                        onWatchRewardedInterstitial = {
                            if (activity != null) {
                                viewModel.adMobManager.showRewardedInterstitial(
                                    activity = activity,
                                    onRewarded = { viewModel.unlockBonusPresets() },
                                    onUnavailable = { viewModel.unlockBonusPresets() }
                                )
                            } else viewModel.unlockBonusPresets()
                        }
                    )
                }

                composable(NavRoutes.NOW_PLAYING) {
                    NowPlayingScreen(
                        playbackState = playbackState,
                        activeMode = audioState.mode,
                        visualizerManager = viewModel.audioEngine.visualizerManager,
                        onCollapse = { navController.popBackStack() },
                        onTogglePlay = viewModel.playbackManager::togglePlayPause,
                        onPrevious = viewModel.playbackManager::previous,
                        onNext = viewModel.playbackManager::next,
                        onSeek = viewModel.playbackManager::seekTo,
                        onToggleShuffle = viewModel.playbackManager::toggleShuffle,
                        onCycleRepeat = viewModel.playbackManager::cycleRepeatMode,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onSelectMode = viewModel::setAudioMode,
                        onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                        onOpenStudio = {
                            navController.navigate(NavRoutes.STUDIO) {
                                popUpTo(NavRoutes.HOME) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                        onOpenLyrics = { navController.navigate(NavRoutes.LYRICS) },
                        onOpenQueue = { navController.navigate(NavRoutes.QUEUE) },
                        onOpenDevices = { navController.navigate(NavRoutes.DEVICES) },
                        onOpenSleepTimer = { navController.navigate(NavRoutes.SLEEP_TIMER) },
                        onShare = shareCurrentOrApp
                    )
                }

                composable(
                    route = NavRoutes.PLAYLIST,
                    arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
                ) { entry ->
                    val pid = entry.arguments?.getLong("playlistId") ?: return@composable
                    val plSongs by viewModel.observePlaylistSongs(pid).collectAsStateWithLifecycle(emptyList())
                    val playlist = playlists.find { it.id == pid }
                    PlaylistScreen(
                        playlist = playlist,
                        playlistSongs = plSongs,
                        allSongs = songs,
                        playbackState = playbackState,
                        onBack = { navController.popBackStack() },
                        onPlayAll = { list, shuf -> viewModel.playSongs(list, 0, shuffle = shuf) },
                        onPlayAt = viewModel::playSongs,
                        onAddSong = { sid -> viewModel.addSongToPlaylist(pid, sid) },
                        onRemoveSong = { sid -> viewModel.removeSongFromPlaylist(pid, sid) },
                        onReorder = { ordered -> viewModel.reorderPlaylistSongs(pid, ordered) },
                        onRename = { newName -> viewModel.renamePlaylist(pid, newName) },
                        onDelete = {
                            viewModel.deletePlaylist(pid)
                            navController.popBackStack()
                        },
                        onShare = { if (playlist != null) ShareHelper.sharePlaylist(context, playlist) }
                    )
                }

                composable(NavRoutes.SEARCH) {
                    SearchScreen(
                        songs = songs,
                        albums = albums,
                        artists = artists,
                        playlists = playlists,
                        folders = folders,
                        genres = genres,
                        searchHistory = searchHistory,
                        playbackState = playbackState,
                        onBack = { navController.popBackStack() },
                        onRecordQuery = viewModel::recordSearchQuery,
                        onDeleteHistoryQuery = viewModel::deleteSearchQuery,
                        onClearHistory = viewModel::clearSearchHistory,
                        onPlaySongs = viewModel::playSongs,
                        onAddToQueue = { s ->
                            viewModel.playbackManager.addToQueueEnd(s)
                            viewModel.emitToast("Added \"${s.title}\" to queue")
                        },
                        onOpenPlaylist = { id -> navController.navigate(NavRoutes.playlistRoute(id)) }
                    )
                }

                composable(NavRoutes.EQUALIZER) {
                    EqualizerScreen(
                        audioState = audioState,
                        customPresets = customPresets,
                        onBack = {
                            activity?.let { viewModel.adMobManager.maybeShowInterstitial(it) }
                            navController.popBackStack()
                        },
                        onUpdateState = viewModel::updateAudioState,
                        onApplyPreset = viewModel::applyEqPreset,
                        onApplyCustomPreset = viewModel::applyCustomEqPreset,
                        onSaveCustomPreset = viewModel::saveCustomEqPreset,
                        onDeleteCustomPreset = viewModel::deleteCustomEqPreset,
                        onReset = viewModel::resetAudioDefaults
                    )
                }

                composable(NavRoutes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        playbackSpeed = playbackState.playbackSpeed,
                        onBack = { navController.popBackStack() },
                        onUpdateSettings = viewModel::updateSettings,
                        onChangeSpeed = viewModel.playbackManager::setPlaybackSpeed,
                        onRescan = { viewModel.scanLibrary(silent = false) },
                        onClearHistory = viewModel::clearListeningHistory,
                        onOpenEqualizer = { navController.navigate(NavRoutes.EQUALIZER) },
                        onOpenStudio = { navController.navigate(NavRoutes.STUDIO) },
                        onOpenAbout = { navController.navigate(NavRoutes.ABOUT) },
                        onOpenPrivacy = { navController.navigate(NavRoutes.PRIVACY) }
                    )
                }

                composable(NavRoutes.DOWNLOADS) {
                    DownloadsScreen(
                        songs = songs,
                        playbackState = playbackState,
                        onImportAudio = { safImportLauncher.launch(arrayOf("audio/*")) },
                        onLoadStudioSamples = viewModel::loadDemoStudioTracks,
                        onPlaySongs = viewModel::playSongs,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.QUEUE) {
                    QueueScreen(
                        playbackState = playbackState,
                        onBack = { navController.popBackStack() },
                        onPlayAt = { idx -> viewModel.playSongs(playbackState.queue, idx) },
                        onMoveItem = viewModel.playbackManager::moveQueueItem,
                        onRemoveAt = viewModel.playbackManager::removeFromQueue,
                        onClearQueue = viewModel.playbackManager::clearQueue,
                        onSaveQueueAsPlaylist = viewModel::saveQueueAsPlaylist
                    )
                }

                composable(NavRoutes.LYRICS) {
                    val song = playbackState.currentSong
                    val lyricsEntity by (song?.let { viewModel.observeLyrics(it.id) }
                        ?: kotlinx.coroutines.flow.flowOf(null)).collectAsStateWithLifecycle(null)
                    LyricsScreen(
                        song = song,
                        positionMs = playbackState.positionMs,
                        rawLyrics = lyricsEntity?.content.orEmpty(),
                        onBack = { navController.popBackStack() },
                        onSaveLyrics = viewModel::saveLyrics
                    )
                }

                composable(NavRoutes.SLEEP_TIMER) {
                    SleepTimerScreen(
                        remainingSec = playbackState.sleepTimerRemainingSec,
                        fadeOut = playbackState.sleepTimerFadeOut,
                        onBack = { navController.popBackStack() },
                        onStartTimer = { mins, fade ->
                            viewModel.playbackManager.startSleepTimer(mins, fade)
                            viewModel.emitToast("Sleep timer set for $mins min")
                        },
                        onCancelTimer = {
                            viewModel.playbackManager.cancelSleepTimer()
                            viewModel.emitToast("Sleep timer canceled")
                        }
                    )
                }

                composable(NavRoutes.DEVICES) {
                    AudioDevicesScreen(
                        capabilities = capabilities,
                        onRefresh = { viewModel.audioEngine.deviceManager.refresh() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.ABOUT) {
                    InfoDocumentScreen(
                        title = "About iMusic",
                        sections = listOf(
                            "OneApp: iMusic v1.0.0" to "Premium Android music player crafted by OneApp with real-time 2D Stereo, 3D Spatial, 4D Immersive, and 8D Binaural audio processing powered by AndroidX Media3.",
                            "DSP Audio Engine" to "Custom zero-allocation stereo PCM pipeline with 5/10-band ISO peaking equalizer, low-shelf bass boost, soft-knee clipping guard, fractional ITD/ILD HRTF binaural virtualization, and live spectrum visualization.",
                            "Package & Support" to "Application ID: com.minutetoplay.allInOneApp\nUse the Share button to invite friends to experience spatial audio."
                        ),
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(NavRoutes.PRIVACY) {
                    InfoDocumentScreen(
                        title = "Privacy Policy",
                        sections = listOf(
                            "Local Music Storage" to "All scanned songs, playlists, favorites, listening history, custom EQ presets, and lyrics stay strictly on your device using Android Room and DataStore.",
                            "Permissions" to "READ_MEDIA_AUDIO (or legacy READ_EXTERNAL_STORAGE) is used exclusively to discover local audio files. POST_NOTIFICATIONS displays background playback controls. VIBRATE powers optional 4D bass haptics.",
                            "Advertising" to "This app integrates Google AdMob (App Open, Banner, Interstitial, Native, Rewarded, and Rewarded Interstitial units). Core music playback is never restricted or locked behind ads."
                        ),
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Floating Share Button (positioned gracefully above Mini Player & Bottom Bar)
            if (showShareFab) {
                ShareFloatingButton(
                    onClick = shareCurrentOrApp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 16.dp,
                            bottom = if (showMiniPlayer) 144.dp else 78.dp
                        )
                )
            }

            // Bottom anchored Mini Player + Navigation Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
                AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    MiniPlayerBar(
                        playbackState = playbackState,
                        activeMode = audioState.mode,
                        onExpand = { navController.navigate(NavRoutes.NOW_PLAYING) },
                        onTogglePlay = viewModel.playbackManager::togglePlayPause,
                        onNext = viewModel.playbackManager::next,
                        onClose = viewModel.playbackManager::dismissMiniPlayer
                    )
                }
                if (showBottomNav) {
                    IMusicBottomNavBar(
                        currentRoute = currentRoute,
                        onNavigate = { route ->
                            if (route != currentRoute) {
                                navController.navigate(route) {
                                    popUpTo(NavRoutes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }

        // Song overflow options bottom sheet
        val sheetSong = overflowSong
        if (sheetSong != null) {
            ModalBottomSheet(
                onDismissRequest = { overflowSong = null },
                containerColor = LocalIMusicExtras.current.secondaryBg
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(sheetSong.title, style = MaterialTheme.typography.titleMedium)
                    Text(sheetSong.artist, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    Spacer(Modifier.height(10.dp))
                    SheetActionRow("Play Next", Icons.AutoMirrored.Filled.PlaylistPlay) {
                        viewModel.playbackManager.playNext(sheetSong)
                        viewModel.emitToast("Queued to play next")
                        overflowSong = null
                    }
                    SheetActionRow("Add to Queue", Icons.AutoMirrored.Filled.QueueMusic) {
                        viewModel.playbackManager.addToQueueEnd(sheetSong)
                        viewModel.emitToast("Added to queue")
                        overflowSong = null
                    }
                    SheetActionRow("Add to Playlist", Icons.AutoMirrored.Filled.PlaylistAdd) {
                        addToPlaylistSongIds = listOf(sheetSong.id)
                        overflowSong = null
                    }
                    SheetActionRow(
                        if (sheetSong.isFavorite) "Remove from Favorites" else "Add to Favorites",
                        if (sheetSong.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder
                    ) {
                        viewModel.toggleFavorite(sheetSong.id)
                        overflowSong = null
                    }
                    SheetActionRow("Share Song", Icons.Filled.Share) {
                        ShareHelper.shareSong(context, sheetSong, audioState.mode.displayName)
                        overflowSong = null
                    }
                    SheetActionRow("Song Info", Icons.Filled.Info) {
                        infoSong = sheetSong
                        overflowSong = null
                    }
                    SheetActionRow("Delete from Library", Icons.Filled.Delete, isError = true) {
                        deleteSongConfirm = sheetSong
                        overflowSong = null
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        // Create playlist dialog
        if (showCreatePlaylist) {
            AlertDialog(
                onDismissRequest = { showCreatePlaylist = false },
                title = { Text("New Playlist") },
                text = {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("Playlist Name") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            viewModel.createPlaylist(newPlaylistName)
                            newPlaylistName = ""
                        }
                        showCreatePlaylist = false
                    }) { Text("Create") }
                },
                dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") } }
            )
        }

        // Add to playlist picker
        val idsToAdd = addToPlaylistSongIds
        if (idsToAdd != null) {
            AlertDialog(
                onDismissRequest = { addToPlaylistSongIds = null },
                title = { Text("Add to Playlist") },
                text = {
                    if (playlists.isEmpty()) {
                        Text("Create a playlist first.")
                    } else {
                        LazyColumn(modifier = Modifier.height(220.dp)) {
                            items(playlists) { pl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.addSongsToPlaylist(pl.id, idsToAdd)
                                            addToPlaylistSongIds = null
                                        }
                                        .padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${pl.songCount}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        addToPlaylistSongIds = null
                        showCreatePlaylist = true
                    }) { Text("New Playlist") }
                },
                dismissButton = { TextButton(onClick = { addToPlaylistSongIds = null }) { Text("Cancel") } }
            )
        }

        // Song Info dialog
        val detail = infoSong
        if (detail != null) {
            AlertDialog(
                onDismissRequest = { infoSong = null },
                title = { Text("Song Info") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Title: ${detail.title}")
                        Text("Artist: ${detail.artist}")
                        Text("Album: ${detail.album}")
                        Text("Genre: ${detail.genre}")
                        Text("Duration: ${FormatUtils.formatDuration(detail.durationMs)}")
                        Text("Format: ${detail.mimeType}")
                        Text("Size: ${FormatUtils.formatFileSize(detail.sizeBytes)}")
                        Text("Folder: ${detail.folderName}")
                    }
                },
                confirmButton = { TextButton(onClick = { infoSong = null }) { Text("Close") } }
            )
        }

        // Delete confirmation dialog
        val del = deleteSongConfirm
        if (del != null) {
            AlertDialog(
                onDismissRequest = { deleteSongConfirm = null },
                title = { Text("Remove Song?") },
                text = { Text("Remove \"${del.title}\" from your iMusic library index? Your original file on disk will remain safe.") },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteSong(del.id)
                        deleteSongConfirm = null
                    }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { deleteSongConfirm = null }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    label: String,
    icon: ImageVector,
    isError: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isError) MaterialTheme.colorScheme.error else LocalIMusicExtras.current.accentCyan
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        )
    }
}
