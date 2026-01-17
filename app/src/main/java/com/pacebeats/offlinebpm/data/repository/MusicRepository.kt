package com.pacebeats.offlinebpm.data.repository

import com.pacebeats.offlinebpm.data.analyzer.AudioAnalyzer
import com.pacebeats.offlinebpm.data.database.AudioFeaturesDao
import com.pacebeats.offlinebpm.data.database.AudioFeaturesEntity
import com.pacebeats.offlinebpm.data.model.LocalTrack
import com.pacebeats.offlinebpm.data.scanner.LocalMusicScanner
import kotlinx.coroutines.flow.Flow

/**
 * Repository for managing music tracks and their audio features
 */
class MusicRepository(
    private val scanner: LocalMusicScanner,
    private val analyzer: AudioAnalyzer,
    private val dao: AudioFeaturesDao
) {
    
    /**
     * Get all analyzed tracks as Flow for reactive UI updates
     */
    fun getAllTracksFlow(): Flow<List<AudioFeaturesEntity>> {
        return dao.getAllTracksFlow()
    }
    
    /**
     * Get all analyzed tracks
     */
    suspend fun getAllTracks(): List<AudioFeaturesEntity> {
        return dao.getAllTracks()
    }
    
    /**
     * Scan local music files
     */
    suspend fun scanLocalMusic(): List<LocalTrack> {
        return scanner.scanLocalMusic()
    }
    
    /**
     * Analyze a single track and save to database
     */
    suspend fun analyzeAndSaveTrack(track: LocalTrack): Result<AudioFeaturesEntity> {
        return try {
            val features = analyzer.analyzeBPM(track.path)
            
            if (features != null) {
                val entity = AudioFeaturesEntity(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    path = track.path,
                    folderPath = java.io.File(track.path).parent ?: "Unknown",
                    albumArtUri = track.albumArtUri?.toString(),
                    duration = track.duration,
                    bpm = features.bpm.toDouble(),
                    energy = features.energy.toDouble(),
                    valence = 0.5, // Default
                    danceability = 0.5, // Default
                    acousticness = 0.5, // Default
                    speechiness = 0.05, // Default
                    loudness = -10.0, // Default
                    liveness = 0.2, // Default
                    tempo = features.bpm.toDouble(),
                    mood = "unknown",
                    key = "C",
                    mode = "major",
                    keyStrength = null,
                    confidence = features.confidence
                )
                
                dao.insertFeatures(entity)
                Result.success(entity)
            } else {
                Result.failure(Exception("Failed to analyze audio"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Check if a track has been analyzed
     */
    suspend fun isTrackAnalyzed(trackId: Long): Boolean {
        return dao.getFeatures(trackId) != null
    }
    
    /**
     * Get tracks in a specific BPM range
     */
    suspend fun getTracksInBPMRange(minBpm: Float, maxBpm: Float): List<AudioFeaturesEntity> {
        return dao.getTracksInBPMRange(minBpm, maxBpm)
    }
    
    /**
     * Get tracks by tempo classification
     */
    suspend fun getTracksByTempo(tempo: String): List<AudioFeaturesEntity> {
        return dao.getTracksByTempo(tempo)
    }
    
    /**
     * Get analyzed tracks count
     */
    suspend fun getAnalyzedTracksCount(): Int {
        return dao.getTracksCount()
    }
    
    /**
     * Delete all analyzed tracks
     */
    suspend fun clearDatabase() {
        dao.deleteAllTracks()
    }
}
