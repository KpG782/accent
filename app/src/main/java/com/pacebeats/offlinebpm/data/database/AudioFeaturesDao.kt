package com.pacebeats.offlinebpm.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for audio features
 */
@Dao
interface AudioFeaturesDao {
    
    @Query("SELECT * FROM audio_features ORDER BY title ASC")
    fun getAllTracksFlow(): Flow<List<AudioFeaturesEntity>>
    
    @Query("SELECT * FROM audio_features ORDER BY title ASC")
    suspend fun getAllTracks(): List<AudioFeaturesEntity>
    
    @Query("SELECT DISTINCT folderPath FROM audio_features ORDER BY folderPath ASC")
    suspend fun getAllFolders(): List<String>
    
    @Query("SELECT * FROM audio_features WHERE folderPath = :folderPath ORDER BY title ASC")
    suspend fun getTracksInFolder(folderPath: String): List<AudioFeaturesEntity>
    
    @Query("SELECT * FROM audio_features WHERE folderPath = :folderPath ORDER BY title ASC")
    fun getTracksInFolderFlow(folderPath: String): Flow<List<AudioFeaturesEntity>>
    
    @Query("SELECT * FROM audio_features WHERE trackId = :trackId")
    suspend fun getFeatures(trackId: Long): AudioFeaturesEntity?
    
    @Query("SELECT trackId FROM audio_features")
    suspend fun getAllTrackIds(): List<Long>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeatures(features: AudioFeaturesEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllFeatures(features: List<AudioFeaturesEntity>)
    
    @Query("SELECT * FROM audio_features WHERE bpm BETWEEN :minBpm AND :maxBpm ORDER BY bpm ASC")
    suspend fun getTracksInBPMRange(minBpm: Float, maxBpm: Float): List<AudioFeaturesEntity>
    
    @Query("SELECT * FROM audio_features ORDER BY energy DESC")
    suspend fun getTracksByEnergy(): List<AudioFeaturesEntity>
    
    @Query("SELECT * FROM audio_features WHERE tempo = :tempo ORDER BY title ASC")
    suspend fun getTracksByTempo(tempo: String): List<AudioFeaturesEntity>
    
    @Query("DELETE FROM audio_features WHERE trackId = :trackId")
    suspend fun deleteTrack(trackId: Long)
    
    @Query("DELETE FROM audio_features")
    suspend fun deleteAllTracks()
    
    @Query("SELECT COUNT(*) FROM audio_features")
    suspend fun getTracksCount(): Int
}
