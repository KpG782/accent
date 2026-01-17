package com.pacebeats.offlinebpm.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pacebeats.offlinebpm.data.analyzer.AudioAnalyzer
import com.pacebeats.offlinebpm.data.database.AppDatabase
import com.pacebeats.offlinebpm.data.database.AudioFeaturesEntity
import com.pacebeats.offlinebpm.data.model.LocalTrack
import com.pacebeats.offlinebpm.data.repository.MusicRepository
import com.pacebeats.offlinebpm.data.scanner.LocalMusicScanner
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for managing music library and analysis
 */
class MusicViewModel(application: Application) : AndroidViewModel(application) {
    
    private val repository: MusicRepository
    
    // State flows for UI
    private val _tracks = MutableStateFlow<List<AudioFeaturesEntity>>(emptyList())
    val tracks: StateFlow<List<AudioFeaturesEntity>> = _tracks.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _analysisProgress = MutableStateFlow(AnalysisProgress())
    val analysisProgress: StateFlow<AnalysisProgress> = _analysisProgress.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _filterMode = MutableStateFlow(FilterMode.ALL)
    val filterMode: StateFlow<FilterMode> = _filterMode.asStateFlow()
    
    init {
        val database = AppDatabase.getInstance(application)
        val scanner = LocalMusicScanner(application)
        val analyzer = AudioAnalyzer(application)
        repository = MusicRepository(scanner, analyzer, database.audioFeaturesDao())
        
        // Observe database changes
        viewModelScope.launch {
            repository.getAllTracksFlow()
                .collect { tracksFromDb ->
                    _tracks.value = tracksFromDb
                }
        }
    }
    
    /**
     * Scan and analyze all local music
     */
    fun scanAndAnalyzeMusic() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                _error.value = null
                
                // Scan local music
                val localTracks = repository.scanLocalMusic()
                
                if (localTracks.isEmpty()) {
                    _error.value = "No music files found on device"
                    _isLoading.value = false
                    return@launch
                }
                
                // Filter out already analyzed tracks
                val tracksToAnalyze = localTracks.filter { track ->
                    !repository.isTrackAnalyzed(track.id)
                }
                
                if (tracksToAnalyze.isEmpty()) {
                    _error.value = "All tracks have been analyzed"
                    _isLoading.value = false
                    return@launch
                }
                
                // Analyze each track
                _analysisProgress.value = AnalysisProgress(
                    current = 0,
                    total = tracksToAnalyze.size,
                    isAnalyzing = true
                )
                
                tracksToAnalyze.forEachIndexed { index, track ->
                    _analysisProgress.value = _analysisProgress.value.copy(
                        current = index,
                        currentTrackName = track.title
                    )
                    
                    repository.analyzeAndSaveTrack(track)
                }
                
                _analysisProgress.value = _analysisProgress.value.copy(
                    current = tracksToAnalyze.size,
                    isAnalyzing = false,
                    isComplete = true
                )
                
            } catch (e: Exception) {
                _error.value = "Error: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Refresh the music library from database
     */
    fun refreshLibrary() {
        viewModelScope.launch {
            try {
                _isLoading.value = true
                val tracks = repository.getAllTracks()
                _tracks.value = tracks
            } catch (e: Exception) {
                _error.value = "Error loading library: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Apply filter to tracks
     */
    fun setFilter(mode: FilterMode) {
        _filterMode.value = mode
        viewModelScope.launch {
            try {
                val filteredTracks = when (mode) {
                    FilterMode.ALL -> repository.getAllTracks()
                    FilterMode.SLOW -> repository.getTracksByTempo("slow")
                    FilterMode.MODERATE -> repository.getTracksByTempo("moderate")
                    FilterMode.FAST -> repository.getTracksByTempo("fast")
                    FilterMode.HIGH_ENERGY -> repository.getAllTracks()
                        .sortedByDescending { it.energy }
                }
                _tracks.value = filteredTracks
            } catch (e: Exception) {
                _error.value = "Error filtering tracks: ${e.message}"
            }
        }
    }
    
    /**
     * Clear error message
     */
    fun clearError() {
        _error.value = null
    }
    
    /**
     * Reset analysis progress state
     */
    fun resetAnalysisProgress() {
        _analysisProgress.value = AnalysisProgress()
    }
    
    /**
     * Get tracks count
     */
    suspend fun getTracksCount(): Int {
        return repository.getAnalyzedTracksCount()
    }
}

/**
 * Progress state for audio analysis
 */
data class AnalysisProgress(
    val current: Int = 0,
    val total: Int = 0,
    val currentTrackName: String = "",
    val isAnalyzing: Boolean = false,
    val isComplete: Boolean = false
) {
    val progressPercentage: Float
        get() = if (total > 0) current.toFloat() / total else 0f
}

/**
 * Filter modes for track listing
 */
enum class FilterMode {
    ALL,
    SLOW,
    MODERATE,
    FAST,
    HIGH_ENERGY
}
