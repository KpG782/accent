package com.pacebeats.offlinebpm.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for storing analyzed audio features from Essentia API
 */
@Entity(tableName = "audio_features")
data class AudioFeaturesEntity(
    @PrimaryKey val trackId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val path: String,
    val folderPath: String, // Parent folder path for organization
    val albumArtUri: String?,
    val duration: Long,
    
    // Core PaceBeats features from Essentia API
    val bpm: Double,
    val energy: Double,
    val valence: Double,
    val danceability: Double,
    val acousticness: Double,
    val speechiness: Double,
    val loudness: Double,
    val liveness: Double,
    val tempo: Double,
    
    // Musical features
    val mood: String, // sad/happy/chill/hype/focus/angry
    val key: String, // C, G#, etc.
    val mode: String, // major/minor
    val keyStrength: Double?,
    
    // Analysis metadata
    val confidence: Float,
    val analyzedAt: Long = System.currentTimeMillis(),
    val analysisSource: String = "essentia", // "essentia" or "local"
    val analysisVersion: Int = 2 // Increment when re-analyzing
)
