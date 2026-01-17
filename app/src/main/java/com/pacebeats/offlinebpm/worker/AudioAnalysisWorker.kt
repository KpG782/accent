package com.pacebeats.offlinebpm.worker

import android.content.Context
import androidx.work.*
import com.pacebeats.offlinebpm.data.analyzer.AudioAnalyzer
import com.pacebeats.offlinebpm.data.database.AppDatabase
import com.pacebeats.offlinebpm.data.database.AudioFeaturesEntity
import com.pacebeats.offlinebpm.data.repository.MusicRepository
import com.pacebeats.offlinebpm.data.scanner.LocalMusicScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * WorkManager worker for background audio analysis
 */
class AudioAnalysisWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val database = AppDatabase.getInstance(applicationContext)
            val scanner = LocalMusicScanner(applicationContext)
            val analyzer = AudioAnalyzer(applicationContext)
            val repository = MusicRepository(scanner, analyzer, database.audioFeaturesDao())
            
            // Get all local tracks
            val tracks = repository.scanLocalMusic()
            var analyzed = 0
            var failed = 0
            
            tracks.forEachIndexed { index, track ->
                // Check if already analyzed
                if (!repository.isTrackAnalyzed(track.id)) {
                    try {
                        // Analyze track
                        val result = repository.analyzeAndSaveTrack(track)
                        
                        if (result.isSuccess) {
                            analyzed++
                        } else {
                            failed++
                        }
                        
                        // Update progress
                        setProgress(workDataOf(
                            KEY_ANALYZED to analyzed,
                            KEY_FAILED to failed,
                            KEY_TOTAL to tracks.size,
                            KEY_CURRENT_INDEX to index,
                            KEY_CURRENT_TRACK to track.title
                        ))
                    } catch (e: Exception) {
                        failed++
                    }
                }
            }
            
            // Return success with final counts
            Result.success(workDataOf(
                KEY_ANALYZED to analyzed,
                KEY_FAILED to failed,
                KEY_TOTAL to tracks.size
            ))
            
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(workDataOf(
                KEY_ERROR to (e.message ?: "Unknown error")
            ))
        }
    }
    
    companion object {
        const val KEY_ANALYZED = "analyzed"
        const val KEY_FAILED = "failed"
        const val KEY_TOTAL = "total"
        const val KEY_CURRENT_INDEX = "current_index"
        const val KEY_CURRENT_TRACK = "current_track"
        const val KEY_ERROR = "error"
        const val WORK_NAME = "audio_analysis_work"
        
        /**
         * Schedule audio analysis to run in the background
         */
        fun scheduleAnalysis(context: Context, requireCharging: Boolean = true) {
            val constraints = Constraints.Builder()
                .setRequiresCharging(requireCharging)
                .setRequiresBatteryNotLow(true)
                .build()
            
            val analysisRequest = OneTimeWorkRequestBuilder<AudioAnalysisWorker>()
                .setConstraints(constraints)
                .addTag(WORK_NAME)
                .build()
            
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    WORK_NAME,
                    ExistingWorkPolicy.KEEP,
                    analysisRequest
                )
        }
        
        /**
         * Cancel scheduled analysis
         */
        fun cancelAnalysis(context: Context) {
            WorkManager.getInstance(context)
                .cancelUniqueWork(WORK_NAME)
        }
        
        /**
         * Get analysis work info
         */
        fun getWorkInfo(context: Context) = 
            WorkManager.getInstance(context)
                .getWorkInfosForUniqueWorkLiveData(WORK_NAME)
    }
}
