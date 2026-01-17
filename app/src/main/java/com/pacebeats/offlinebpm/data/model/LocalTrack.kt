package com.pacebeats.offlinebpm.data.model

import android.net.Uri

/**
 * Represents a local music track from MediaStore
 */
data class LocalTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long, // milliseconds
    val path: String,
    val albumArtUri: Uri?,
    val dateAdded: Long
)
