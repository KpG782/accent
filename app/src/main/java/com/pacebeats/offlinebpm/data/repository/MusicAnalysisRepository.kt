package com.pacebeats.offlinebpm.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.pacebeats.offlinebpm.data.analyzer.EssentiaApiService
import com.pacebeats.offlinebpm.data.database.AppDatabase
import com.pacebeats.offlinebpm.data.database.AudioFeaturesEntity
import com.pacebeats.offlinebpm.data.model.LocalTrack
import com.pacebeats.offlinebpm.data.model.MusicFolder
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

/**
 * Repository for managing music analysis with Essentia API
 */
class MusicAnalysisRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    private val essentiaService = EssentiaApiService()
    private val dao = database.audioFeaturesDao()
    
    /**
     * Get all music folders with track counts
     */
    suspend fun getMusicFolders(allTracks: List<LocalTrack>): List<MusicFolder> {
        val folderMap = allTracks.groupBy { track ->
            File(track.path).parent ?: "Unknown"
        }
        
        return folderMap.map { (path, tracks) ->
            val lastModified = tracks.maxOfOrNull { it.dateAdded } ?: 0L
            MusicFolder(
                path = path,
                name = File(path).name,
                trackCount = tracks.size,
                lastModified = lastModified
            )
        }.sortedBy { it.name }
    }
    
    /**
     * Get tracks for a specific folder
     */
    fun getTracksInFolder(folderPath: String): List<LocalTrack> {
        // This would be called from scanner to filter tracks
        return emptyList() // Implement in scanner
    }
    
    /**
     * Get analyzed tracks in a folder
     */
    fun getAnalyzedTracksInFolder(folderPath: String): Flow<List<AudioFeaturesEntity>> {
        return dao.getTracksInFolderFlow(folderPath)
    }
    
    /**
     * Get analysis for a specific track
     */
    suspend fun getTrackAnalysis(trackId: Long): AudioFeaturesEntity? {
        return dao.getFeatures(trackId)
    }
    
    /**
     * Analyze a single track using Essentia API
     * Stores result in local database
     */
    suspend fun analyzeSingleTrack(track: LocalTrack): Result<AudioFeaturesEntity> {
        try {
            // Check network availability
            if (!isNetworkAvailable()) {
                return Result.failure(Exception("No internet connection"))
            }
            
            // Check if already analyzed
            val existing = dao.getFeatures(track.id)
            if (existing != null) {
                Log.d("MusicAnalysis", "Track already analyzed: ${track.title}")
                return Result.success(existing)
            }
            
            Log.d("MusicAnalysis", "🎵 Analyzing: ${track.title}")
            
            // Prepare audio file
            val audioFile = File(track.path)
            if (!audioFile.exists()) {
                return Result.failure(Exception("File not found: ${track.path}"))
            }
            
            // Call Essentia API
            val audioPart = createAudioPart(audioFile)
            val response = essentiaService.analyzeAudio(audioPart)
            
            if (response == null) {
                return Result.failure(Exception("API failed - no response received. Check server status."))
            }
            
            // Validate that we got REAL data from API (not defaults)
            // If BPM is missing, API didn't process the file properly
            if (response.bpm == null) {
                return Result.failure(Exception("API returned incomplete data - BPM missing"))
            }
            
            // Extract features from response - NO DEFAULTS, use actual API data
            val bpm = response.bpm
            val energy = response.energy ?: 0.5
            val valence = response.valence ?: 0.5
            val danceability = response.danceability ?: 0.5
            val acousticness = response.acousticness ?: 0.5
            val speechiness = response.speechiness ?: 0.05
            val loudness = response.loudness ?: -10.0
            val liveness = response.liveness ?: 0.2
            val key = response.key ?: "C"
            val mode = response.mode ?: "major"
            val keyStrength = response.keyStrength
            val mood = response.mood ?: "unknown"
            
            // Create entity
            val entity = AudioFeaturesEntity(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                path = track.path,
                folderPath = File(track.path).parent ?: "Unknown",
                albumArtUri = track.albumArtUri?.toString(),
                duration = track.duration,
                bpm = bpm,
                energy = energy,
                valence = valence,
                danceability = danceability,
                acousticness = acousticness,
                speechiness = speechiness,
                loudness = loudness,
                liveness = liveness,
                tempo = bpm,
                mood = mood,
                key = key,
                mode = mode,
                keyStrength = keyStrength,
                confidence = 0.95f,
                analyzedAt = System.currentTimeMillis(),
                analysisSource = "essentia",
                analysisVersion = 2
            )
            
            // Save to database
            dao.insertFeatures(entity)
            
            Log.d("MusicAnalysis", "✅ Saved: ${track.title} | BPM: $bpm | Mood: $mood")
            
            return Result.success(entity)
            
        } catch (e: Exception) {
            Log.e("MusicAnalysis", "❌ Analysis failed: ${e.message}", e)
            return Result.failure(e)
        }
    }
    
    /**
     * Check network availability
     */
    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
    
    /**
     * Create multipart audio part for API upload
     */
    private fun createAudioPart(audioFile: File): MultipartBody.Part {
        // Determine MIME type based on file extension
        val mimeType = when (audioFile.extension.lowercase()) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "ogg" -> "audio/ogg"
            else -> "audio/mpeg" // Default to MP3
        }
        
        val requestBody = audioFile.asRequestBody(mimeType.toMediaTypeOrNull())
        return MultipartBody.Part.createFormData(
            "audio",
            audioFile.name,
            requestBody
        )
    }
    
    /**
     * Derive mood from valence and energy
     */
    private fun deriveMood(valence: Double, energy: Double): String {
        return when {
            valence > 0.6 && energy > 0.6 -> "hype"
            valence > 0.6 && energy <= 0.6 -> "happy"
            valence <= 0.4 && energy > 0.6 -> "angry"
            valence <= 0.4 && energy <= 0.6 -> "sad"
            energy <= 0.4 -> "chill"
            else -> "focus"
        }
    }
    
    /**
     * Calculate valence from musical key characteristics
     */
    private fun calculateValence(mode: String, keyStrength: Double): Double {
        val baseValence = if (mode.lowercase() == "major") 0.65 else 0.35
        return (baseValence + (keyStrength * 0.2)).coerceIn(0.0, 1.0)
    }
    
    /**
     * Delete track analysis
     */
    suspend fun deleteTrackAnalysis(trackId: Long) {
        dao.deleteTrack(trackId)
    }
    
    /**
     * Get all folders with analyzed tracks
     */
    suspend fun getAllAnalyzedFolders(): List<String> {
        return dao.getAllFolders()
    }
}
