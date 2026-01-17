package com.pacebeats.offlinebpm.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pacebeats.offlinebpm.ui.screens.FolderBrowserScreen
import com.pacebeats.offlinebpm.ui.screens.FolderSongsScreen
import com.pacebeats.offlinebpm.ui.screen.SongDetailScreen
import com.pacebeats.offlinebpm.ui.viewmodel.FolderBrowserViewModel
import com.pacebeats.offlinebpm.ui.viewmodel.SongDetailViewModel
import com.pacebeats.offlinebpm.ui.viewmodel.ViewModelFactory

/**
 * Main navigation for folder-based music browsing
 */
@Composable
fun FolderMusicNavigation() {
    val context = LocalContext.current
    val factory = remember { ViewModelFactory(context.applicationContext as android.app.Application) }
    
    val viewModel: FolderBrowserViewModel = viewModel(factory = factory)
    val detailViewModel: SongDetailViewModel = viewModel(factory = factory)
    val folders by viewModel.folders.collectAsState()
    val selectedFolderTracks by viewModel.selectedFolderTracks.collectAsState()
    val analyzedTracks by viewModel.analyzedTracks.collectAsState()
    val analyzingTrackId by viewModel.analyzingTrackId.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    
    var currentScreen by remember { mutableStateOf<Screen>(Screen.FolderList) }
    var selectedFolderName by remember { mutableStateOf("") }
    var selectedTrackId by remember { mutableStateOf(0L) }
    
    // Show error snackbar
    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(
                message = it,
                duration = SnackbarDuration.Short
            )
            viewModel.clearError()
        }
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            when (val screen = currentScreen) {
                is Screen.FolderList -> {
                    FolderBrowserScreen(
                        folders = folders,
                        onFolderClick = { folder ->
                            selectedFolderName = folder.name
                            viewModel.selectFolder(folder)
                            currentScreen = Screen.FolderSongs
                        },
                        onRefresh = { viewModel.loadFolders() }
                    )
                }
                
                is Screen.FolderSongs -> {
                    FolderSongsScreen(
                        folderName = selectedFolderName,
                        tracks = selectedFolderTracks,
                        analyzedTracks = analyzedTracks,
                        analyzingTrackId = analyzingTrackId,
                        onBackClick = {
                            currentScreen = Screen.FolderList
                        },
                        onAnalyzeTrack = { track ->
                            viewModel.analyzeSingleTrack(track)
                        },
                        onSongClick = { trackId ->
                            selectedTrackId = trackId
                            currentScreen = Screen.SongDetail
                        }
                    )
                }
                
                is Screen.SongDetail -> {
                    SongDetailScreen(
                        trackId = selectedTrackId,
                        viewModel = detailViewModel,
                        onNavigateBack = {
                            currentScreen = Screen.FolderSongs
                        }
                    )
                }
            }
        }
    }
}

/**
 * Navigation screens
 */
sealed class Screen {
    object FolderList : Screen()
    object FolderSongs : Screen()
    object SongDetail : Screen()
}
