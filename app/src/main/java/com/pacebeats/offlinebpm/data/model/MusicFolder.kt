package com.pacebeats.offlinebpm.data.model

import android.net.Uri

/**
 * Represents a folder containing audio files
 */
data class MusicFolder(
    val path: String,
    val name: String,
    val trackCount: Int,
    val lastModified: Long
)

/**
 * Extended track model with analysis status
 */
data class TrackWithAnalysis(
    val track: LocalTrack,
    val analysis: TrackAnalysis?
)

/**
 * Analysis results stored in local database
 */
data class TrackAnalysis(
    val trackId: Long,
    val bpm: Double,
    val energy: Double,
    val valence: Double,
    val danceability: Double,
    val acousticness: Double,
    val speechiness: Double,
    val loudness: Double,
    val liveness: Double,
    val mood: String,
    val key: String,
    val mode: String,
    val tempo: Double,
    val confidence: Float,
    val analyzedAt: Long,
    val isAnalyzing: Boolean = false
)
