package com.pacebeats.offlinebpm.data.model

/**
 * Audio features extracted from analysis
 */
data class AudioFeatures(
    val bpm: Float,
    val energy: Float,
    val tempo: String, // "slow", "moderate", "fast"
    val confidence: Float,
    val key: String? = null, // Musical key from Essentia (e.g., "C", "G#")
    val scale: String? = null // Scale from Essentia (e.g., "major", "minor")
)
