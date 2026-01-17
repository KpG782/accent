package com.pacebeats.offlinebpm.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pacebeats.offlinebpm.data.database.AppDatabase
import com.pacebeats.offlinebpm.data.database.AudioFeaturesEntity
import com.pacebeats.offlinebpm.data.model.LocalTrack
import com.pacebeats.offlinebpm.data.model.MusicFolder
import com.pacebeats.offlinebpm.data.repository.MusicAnalysisRepository
import com.pacebeats.offlinebpm.data.scanner.LocalMusicScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel for folder-based music browsing and analysis
 */
class FolderBrowserViewModel(application: Application) : AndroidViewModel(application) {
    
    private val database = AppDatabase.getInstance(application)
    private val repository = MusicAnalysisRepository(application, database)
    private val musicScanner = LocalMusicScanner(application)
    
    private val _folders = MutableStateFlow<List<MusicFolder>>(emptyList())
    val folders: StateFlow<List<MusicFolder>> = _folders.asStateFlow()
    
    private val _selectedFolderTracks = MutableStateFlow<List<LocalTrack>>(emptyList())
    val selectedFolderTracks: StateFlow<List<LocalTrack>> = _selectedFolderTracks.asStateFlow()
    
    private val _analyzedTracks = MutableStateFlow<Map<Long, AudioFeaturesEntity>>(emptyMap())
    val analyzedTracks: StateFlow<Map<Long, AudioFeaturesEntity>> = _analyzedTracks.asStateFlow()
    
    private val _analyzingTrackId = MutableStateFlow<Long?>(null)
    val analyzingTrackId: StateFlow<Long?> = _analyzingTrackId.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private var allTracks: List<LocalTrack> = emptyList()
    
    init {
        loadFolders()
    }
    
    /**
     * Load all music folders from device
     */
    fun loadFolders() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Scan all tracks
                allTracks = musicScanner.scanLocalMusic()
                
                // Group by folder
                val folders = repository.getMusicFolders(allTracks)
                _folders.value = folders
                
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load folders: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Select a folder and load its tracks
     */
    fun selectFolder(folder: MusicFolder) {
        viewModelScope.launch {
            try {
                // Filter tracks for this folder
                val folderTracks = allTracks.filter { track ->
                    File(track.path).parent == folder.path
                }
                _selectedFolderTracks.value = folderTracks
                
                // Load analyzed tracks for this folder
                loadAnalyzedTracksForFolder(folder.path)
                
            } catch (e: Exception) {
                _errorMessage.value = "Failed to load folder tracks: ${e.message}"
            }
        }
    }
    
    /**
     * Load analyzed tracks from database for a specific folder
     */
    private suspend fun loadAnalyzedTracksForFolder(folderPath: String) {
        try {
            val analyzed = database.audioFeaturesDao().getTracksInFolder(folderPath)
            _analyzedTracks.value = analyzed.associateBy { it.trackId }
        } catch (e: Exception) {
            // Continue without analyzed data
        }
    }
    
    /**
     * Analyze a single track using Essentia API
     */
    fun analyzeSingleTrack(track: LocalTrack) {
        viewModelScope.launch {
            _analyzingTrackId.value = track.id
            
            try {
                val result = repository.analyzeSingleTrack(track)
                
                result.onSuccess { analysis ->
                    // Update analyzed tracks map
                    _analyzedTracks.value = _analyzedTracks.value + (track.id to analysis)
                    _errorMessage.value = null
                }
                
                result.onFailure { error ->
                    _errorMessage.value = when {
                        error.message?.contains("internet") == true || 
                        error.message?.contains("network") == true -> 
                            "❌ No internet connection"
                        
                        error.message?.contains("502") == true ||
                        error.message?.contains("API failed") == true ||
                        error.message?.contains("no response") == true ->
                            "🔴 Server down or overloaded. Try again later."
                        
                        error.message?.contains("incomplete data") == true ->
                            "⚠️ API returned invalid data. Server may be having issues."
                        
                        error.message?.contains("File not found") == true ->
                            "📁 Audio file not found"
                        
                        error.message?.contains("timeout") == true ->
                            "⏱️ Request timeout. File too large or server busy."
                        
                        else ->
                            "❌ Analysis failed: ${error.message}"
                    }
                }
                
            } finally {
                _analyzingTrackId.value = null
            }
        }
    }
    
    /**
     * Clear error message
     */
    fun clearError() {
        _errorMessage.value = null
    }
    
    /**
     * Get total analyzed count across all folders
     */
    suspend fun getTotalAnalyzedCount(): Int {
        return database.audioFeaturesDao().getTracksCount()
    }
}
