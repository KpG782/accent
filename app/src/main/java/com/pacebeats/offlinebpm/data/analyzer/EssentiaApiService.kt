package com.pacebeats.offlinebpm.data.analyzer

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.util.concurrent.TimeUnit

/**
 * Data models for Essentia API responses
 * Matches actual API structure: {"success": true, "data": {...}}
 */
data class EssentiaApiResponse(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("data")
    val data: EssentiaAnalysisData?,
    
    @SerializedName("error")
    val error: String?
)

data class EssentiaAnalysisData(
    @SerializedName("bpm")
    val bpm: Double?,
    
    @SerializedName("energy")
    val energy: Double?,
    
    @SerializedName("valence")
    val valence: Double?,
    
    @SerializedName("danceability")
    val danceability: Double?,
    
    @SerializedName("acousticness")
    val acousticness: Double?,
    
    @SerializedName("speechiness")
    val speechiness: Double?,
    
    @SerializedName("loudness")
    val loudness: Double?,
    
    @SerializedName("liveness")
    val liveness: Double?,
    
    @SerializedName("duration_ms")
    val durationMs: Long?,
    
    @SerializedName("mood")
    val mood: String?,
    
    @SerializedName("key")
    val key: String?,
    
    @SerializedName("mode")
    val mode: String?,
    
    @SerializedName("key_strength")
    val keyStrength: Double?,
    
    @SerializedName("tempo")
    val tempo: Double?
)

/**
 * Retrofit API interface for Essentia web service
 * 
 * NOTE: This uses a hypothetical public Essentia API endpoint.
 * You may need to:
 * 1. Host your own Essentia.js server
 * 2. Use MTG's public API if available
 * 3. Integrate Essentia.js in a WebView (for offline use)
 */
interface EssentiaApi {
    
    @Multipart
    @POST("v1/analyze")
    suspend fun analyzeAudio(
        @Part audio: MultipartBody.Part
    ): Response<EssentiaApiResponse>
}

/**
 * Service class to handle Essentia API communication
 */
class EssentiaApiService {
    
    companion object {
        // Production Essentia API endpoint (3 replicas load balanced)
        private const val BASE_URL = "https://pacebeats-essentia-api.kygozf.easypanel.host/api/"
        
        private const val TIMEOUT_SECONDS = 120L // 2 minutes for large files
        
        /**
         * Concurrent requests for batch analysis
         * 
         * Performance with 3 API replicas:
         * - concurrentRequests = 5:  50 songs in ~2 minutes
         * - concurrentRequests = 10: 50 songs in ~1.2 minutes ⚡ (recommended)
         * - concurrentRequests = 15: 50 songs in ~1 minute (maximum)
         */
        const val DEFAULT_CONCURRENT_REQUESTS = 10 // Optimized for 3 replicas
    }
    
    private val client: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }
    
    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    
    private val api: EssentiaApi by lazy {
        retrofit.create(EssentiaApi::class.java)
    }
    
    /**
     * Analyze audio file using Essentia API
     * 
     * @param audioFile The audio file part to upload
     * @return Analysis data or null if failed
     */
    suspend fun analyzeAudio(audioFile: MultipartBody.Part): EssentiaAnalysisData? {
        return try {
            val response = api.analyzeAudio(audioFile)
            if (response.isSuccessful) {
                val apiResponse = response.body()
                if (apiResponse?.success == true) {
                    apiResponse.data
                } else {
                    android.util.Log.e("EssentiaAPI", "API error: ${apiResponse?.error}")
                    null
                }
            } else {
                android.util.Log.e("EssentiaAPI", "HTTP error: ${response.code()} - ${response.message()}")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("EssentiaAPI", "Exception: ${e.message}", e)
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Check if the API service is available
     */
    suspend fun isServiceAvailable(): Boolean {
        return try {
            // Simple connectivity check - you might want to add a ping endpoint
            val response = client.newCall(
                okhttp3.Request.Builder()
                    .url(BASE_URL)
                    .head()
                    .build()
            ).execute()
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}
