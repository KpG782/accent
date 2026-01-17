package com.pacebeats.offlinebpm.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pacebeats.offlinebpm.data.database.AudioFeaturesEntity
import com.pacebeats.offlinebpm.data.repository.MusicAnalysisRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for Song Detail Screen
 * Loads and displays detailed audio features for a single track
 */
class SongDetailViewModel(
    private val repository: MusicAnalysisRepository
) : ViewModel() {

    private val _song = MutableStateFlow<AudioFeaturesEntity?>(null)
    val song: StateFlow<AudioFeaturesEntity?> = _song.asStateFlow()

    /**
     * Load song details from Room database by track ID
     */
    fun loadSong(trackId: Long) {
        viewModelScope.launch {
            val songData = repository.getTrackAnalysis(trackId)
            _song.value = songData
        }
    }
}
