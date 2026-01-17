# Local Music Audio Analysis System

## Overview
This document outlines the implementation strategy for accessing local music files on Android devices and analyzing their audio features (BPM, tempo, energy, key, etc.) for the Pacebeats application.

---

## 1. Local Music File Access

### 1.1 Android Storage Permissions
```kotlin
// Add to AndroidManifest.xml
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" /> <!-- Android 13+ -->
```

### 1.2 MediaStore Query Implementation

```kotlin
// LocalMusicScanner.kt
class LocalMusicScanner(private val context: Context) {
    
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
    
    suspend fun scanLocalMusic(): List<LocalTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<LocalTrack>()
        
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED
        )
        
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val dateColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val albumId = cursor.getLong(albumIdColumn)
                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId
                )
                
                tracks.add(
                    LocalTrack(
                        id = id,
                        title = cursor.getString(titleColumn),
                        artist = cursor.getString(artistColumn),
                        album = cursor.getString(albumColumn),
                        duration = cursor.getLong(durationColumn),
                        path = cursor.getString(dataColumn),
                        albumArtUri = albumArtUri,
                        dateAdded = cursor.getLong(dateColumn)
                    )
                )
            }
        }
        
        tracks
    }
}
```

---

## 2. Audio Feature Analysis

### 2.1 Approach Options

#### Option A: FFmpeg + Custom Analysis (Recommended)
**Pros:**
- Full control over analysis
- Works offline
- No external API dependencies
- Free and open source

**Cons:**
- Requires native library integration
- More complex implementation
- Processing time per track

#### Option B: TarsosDSP Library (Pure Java/Kotlin)
**Pros:**
- Pure Java/Kotlin implementation
- No native dependencies
- Good BPM detection
- Real-time audio processing

**Cons:**
- Limited to basic features
- Slower than native code

#### Option C: Essentia Android (Recommended for Advanced Features)
**Pros:**
- Professional audio analysis library
- Extracts comprehensive features (BPM, key, energy, danceability, etc.)
- Used by music information retrieval researchers
- Pre-trained models available

**Cons:**
- Requires native library integration
- Larger app size

---

## 3. Implementation: TarsosDSP (Quick Start)

### 3.1 Add Dependencies
```gradle
// build.gradle (module level)
dependencies {
    implementation 'be.tarsos.dsp:core:2.5'
    implementation 'be.tarsos.dsp:jvm:2.5'
}
```

### 3.2 BPM Detection Implementation

```kotlin
// AudioAnalyzer.kt
import be.tarsos.dsp.AudioDispatcher
import be.tarsos.dsp.io.android.AudioDispatcherFactory
import be.tarsos.dsp.beatroot.BeatRootOnsetEventHandler
import be.tarsos.dsp.onsets.ComplexOnsetDetector
import be.tarsos.dsp.onsets.OnsetHandler
import kotlin.math.roundToInt

class AudioAnalyzer(private val context: Context) {
    
    data class AudioFeatures(
        val bpm: Float,
        val energy: Float,
        val tempo: String, // "slow", "moderate", "fast"
        val confidence: Float
    )
    
    suspend fun analyzeBPM(trackPath: String): AudioFeatures? = withContext(Dispatchers.IO) {
        try {
            val bpmValues = mutableListOf<Double>()
            val audioFile = File(trackPath)
            
            if (!audioFile.exists()) return@withContext null
            
            // Create audio dispatcher
            val dispatcher = AudioDispatcherFactory.fromFile(
                audioFile,
                2048,
                1024
            )
            
            // BPM detection using onset detection
            val onsets = mutableListOf<Double>()
            val onsetHandler = OnsetHandler { time, _ ->
                onsets.add(time)
            }
            
            val onsetDetector = ComplexOnsetDetector(2048)
            onsetDetector.setHandler(onsetHandler)
            
            dispatcher.addAudioProcessor(onsetDetector)
            dispatcher.run()
            
            // Calculate BPM from onset intervals
            val bpm = calculateBPMFromOnsets(onsets)
            val energy = calculateEnergy(trackPath)
            
            AudioFeatures(
                bpm = bpm,
                energy = energy,
                tempo = classifyTempo(bpm),
                confidence = 0.85f // You can calculate actual confidence
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    private fun calculateBPMFromOnsets(onsets: List<Double>): Float {
        if (onsets.size < 2) return 120f // Default BPM
        
        val intervals = mutableListOf<Double>()
        for (i in 1 until onsets.size) {
            intervals.add(onsets[i] - onsets[i - 1])
        }
        
        // Find most common interval (peak in histogram)
        val avgInterval = intervals.average()
        val bpm = (60.0 / avgInterval).toFloat()
        
        // Clamp to reasonable range
        return bpm.coerceIn(60f, 200f)
    }
    
    private fun calculateEnergy(trackPath: String): Float {
        // Analyze RMS energy of the track
        // Return normalized value 0.0 - 1.0
        return 0.7f // Placeholder
    }
    
    private fun classifyTempo(bpm: Float): String {
        return when {
            bpm < 100 -> "slow"
            bpm < 140 -> "moderate"
            else -> "fast"
        }
    }
}
```

---

## 4. Implementation: Essentia (Advanced Features)

### 4.1 Setup Essentia for Android

```gradle
// build.gradle (module level)
android {
    // ...
    splits {
        abi {
            enable true
            reset()
            include 'armeabi-v7a', 'arm64-v8a', 'x86', 'x86_64'
        }
    }
}

dependencies {
    implementation files('libs/essentia-android.aar')
}
```

### 4.2 Comprehensive Audio Analysis

```kotlin
// EssentiaAnalyzer.kt
class EssentiaAnalyzer {
    
    data class ComprehensiveAudioFeatures(
        val bpm: Float,
        val key: String, // "C", "C#", "D", etc.
        val scale: String, // "major" or "minor"
        val energy: Float, // 0.0 - 1.0
        val danceability: Float, // 0.0 - 1.0
        val acousticness: Float, // 0.0 - 1.0
        val valence: Float, // 0.0 - 1.0 (happiness)
        val loudness: Float, // dB
        val duration: Float, // seconds
        val timeSignature: Int // 3, 4, 5, etc.
    )
    
    external fun analyzeAudio(audioPath: String): FloatArray
    
    suspend fun extractFeatures(trackPath: String): ComprehensiveAudioFeatures? = 
        withContext(Dispatchers.IO) {
            try {
                val features = analyzeAudio(trackPath)
                
                ComprehensiveAudioFeatures(
                    bpm = features[0],
                    key = convertToKey(features[1].toInt()),
                    scale = if (features[2] > 0.5) "major" else "minor",
                    energy = features[3],
                    danceability = features[4],
                    acousticness = features[5],
                    valence = features[6],
                    loudness = features[7],
                    duration = features[8],
                    timeSignature = features[9].toInt()
                )
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    
    private fun convertToKey(keyIndex: Int): String {
        val keys = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        return keys[keyIndex % 12]
    }
    
    companion object {
        init {
            System.loadLibrary("essentia")
        }
    }
}
```

---

## 5. Database Storage

### 5.1 Room Database Schema

```kotlin
// AudioFeaturesEntity.kt
@Entity(tableName = "audio_features")
data class AudioFeaturesEntity(
    @PrimaryKey val trackId: Long,
    val title: String,
    val artist: String,
    val bpm: Float,
    val energy: Float,
    val key: String?,
    val scale: String?,
    val danceability: Float?,
    val valence: Float?,
    val duration: Long,
    val analyzedAt: Long = System.currentTimeMillis(),
    val analysisVersion: Int = 1 // For future re-analysis
)

@Dao
interface AudioFeaturesDao {
    @Query("SELECT * FROM audio_features WHERE trackId = :trackId")
    suspend fun getFeatures(trackId: Long): AudioFeaturesEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeatures(features: AudioFeaturesEntity)
    
    @Query("SELECT * FROM audio_features WHERE bpm BETWEEN :minBpm AND :maxBpm")
    suspend fun getTracksInBPMRange(minBpm: Float, maxBpm: Float): List<AudioFeaturesEntity>
    
    @Query("SELECT * FROM audio_features ORDER BY energy DESC")
    suspend fun getTracksByEnergy(): List<AudioFeaturesEntity>
}
```

---

## 6. Background Processing Strategy

### 6.1 WorkManager Implementation

```kotlin
// AudioAnalysisWorker.kt
class AudioAnalysisWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        val scanner = LocalMusicScanner(applicationContext)
        val analyzer = AudioAnalyzer(applicationContext)
        val dao = AppDatabase.getInstance(applicationContext).audioFeaturesDao()
        
        try {
            // Get all local tracks
            val tracks = scanner.scanLocalMusic()
            var analyzed = 0
            
            tracks.forEach { track ->
                // Check if already analyzed
                val existing = dao.getFeatures(track.id)
                if (existing == null) {
                    // Analyze track
                    val features = analyzer.analyzeBPM(track.path)
                    
                    features?.let {
                        dao.insertFeatures(
                            AudioFeaturesEntity(
                                trackId = track.id,
                                title = track.title,
                                artist = track.artist,
                                bpm = it.bpm,
                                energy = it.energy,
                                key = null,
                                scale = null,
                                danceability = null,
                                valence = null,
                                duration = track.duration
                            )
                        )
                        analyzed++
                    }
                    
                    // Update progress
                    setProgress(workDataOf(
                        "analyzed" to analyzed,
                        "total" to tracks.size
                    ))
                }
            }
            
            return Result.success()
        } catch (e: Exception) {
            return Result.retry()
        }
    }
}

// Schedule analysis
fun scheduleAudioAnalysis(context: Context) {
    val constraints = Constraints.Builder()
        .setRequiresCharging(true) // Only when charging
        .setRequiresBatteryNotLow(true)
        .build()
    
    val analysisRequest = OneTimeWorkRequestBuilder<AudioAnalysisWorker>()
        .setConstraints(constraints)
        .build()
    
    WorkManager.getInstance(context).enqueue(analysisRequest)
}
```

---

## 7. Integration with Pacebeats

### 7.1 Enhanced Music Selection

```kotlin
// MusicRecommendationEngine.kt
class MusicRecommendationEngine(
    private val audioFeaturesDao: AudioFeaturesDao
) {
    
    suspend fun getTracksForPace(targetPace: Float): List<AudioFeaturesEntity> {
        // Convert pace to steps per minute
        val stepsPerMinute = paceToStepsPerMinute(targetPace)
        
        // Get tracks with matching BPM (±5 BPM tolerance)
        return audioFeaturesDao.getTracksInBPMRange(
            minBpm = stepsPerMinute - 5,
            maxBpm = stepsPerMinute + 5
        )
    }
    
    suspend fun getTracksForMood(mood: String): List<AudioFeaturesEntity> {
        return when (mood) {
            "energetic" -> audioFeaturesDao.getTracksByEnergy()
            "calm" -> audioFeaturesDao.getTracksByEnergy().reversed()
            else -> audioFeaturesDao.getTracksByEnergy()
        }
    }
    
    private fun paceToStepsPerMinute(paceMinPerKm: Float): Float {
        // Average cadence: 160-180 steps/min
        // This is a simplified conversion
        val speedKmPerHour = 60f / paceMinPerKm
        return 170f // You can make this dynamic based on user profile
    }
}
```

### 7.2 Real-time Playback Adjustment

```kotlin
// LocalPlaybackController.kt
class LocalPlaybackController(
    private val mediaPlayer: MediaPlayer,
    private val audioFeaturesDao: AudioFeaturesDao
) {
    
    suspend fun adjustPlaybackForPace(currentPace: Float) {
        val currentTrack = getCurrentTrack() ?: return
        val features = audioFeaturesDao.getFeatures(currentTrack.id) ?: return
        
        val targetSPM = paceToStepsPerMinute(currentPace)
        val playbackSpeed = targetSPM / features.bpm
        
        // Adjust playback speed (0.5x to 2.0x)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            mediaPlayer.playbackParams = mediaPlayer.playbackParams.setSpeed(
                playbackSpeed.coerceIn(0.8f, 1.2f)
            )
        }
    }
}
```

---

## 8. Performance Optimization

### 8.1 Caching Strategy

```kotlin
// AudioFeatureCache.kt
class AudioFeatureCache {
    private val memoryCache = LruCache<Long, AudioFeaturesEntity>(100)
    
    suspend fun getFeatures(trackId: Long, dao: AudioFeaturesDao): AudioFeaturesEntity? {
        // Check memory cache first
        memoryCache.get(trackId)?.let { return it }
        
        // Check database
        val features = dao.getFeatures(trackId)
        features?.let { memoryCache.put(trackId, it) }
        
        return features
    }
}
```

### 8.2 Incremental Analysis

```kotlin
// Analyze only new tracks
class IncrementalAnalyzer(
    private val scanner: LocalMusicScanner,
    private val analyzer: AudioAnalyzer,
    private val dao: AudioFeaturesDao
) {
    
    suspend fun analyzeNewTracks() {
        val allTracks = scanner.scanLocalMusic()
        val analyzedIds = dao.getAllTrackIds()
        
        val newTracks = allTracks.filter { it.id !in analyzedIds }
        
        newTracks.forEach { track ->
            val features = analyzer.analyzeBPM(track.path)
            features?.let {
                dao.insertFeatures(/* save features */)
            }
        }
    }
}
```

---

## 9. User Interface

### 9.1 Analysis Progress Screen

```kotlin
@Composable
fun AudioAnalysisProgressScreen(
    viewModel: AudioAnalysisViewModel
) {
    val progress by viewModel.progress.collectAsState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Analyzing Your Music", style = MaterialTheme.typography.h5)
        
        Spacer(modifier = Modifier.height(24.dp))
        
        LinearProgressIndicator(
            progress = progress.current.toFloat() / progress.total,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text("${progress.current} / ${progress.total} tracks analyzed")
        
        if (progress.isComplete) {
            Button(onClick = { /* Navigate to music library */ }) {
                Text("View Music")
            }
        }
    }
}
```

---

## 10. Implementation Roadmap

### Phase 1: Basic Local Music Access (Week 1)
- [ ] Implement MediaStore scanner
- [ ] Request and handle permissions
- [ ] Display local music library
- [ ] Basic playback functionality

### Phase 2: BPM Detection (Week 2)
- [ ] Integrate TarsosDSP library
- [ ] Implement basic BPM detection
- [ ] Store BPM in database
- [ ] Background processing with WorkManager

### Phase 3: Advanced Features (Week 3-4)
- [ ] Integrate Essentia (optional)
- [ ] Extract energy, key, danceability
- [ ] Implement recommendation engine
- [ ] BPM-based playlist generation

### Phase 4: Integration (Week 5)
- [ ] Connect to running session
- [ ] Real-time pace matching
- [ ] Auto-skip based on pace
- [ ] Performance optimization

---

## 11. Alternative: Hybrid Approach

If full local analysis is too resource-intensive, consider a hybrid approach:

1. **Basic metadata** from MediaStore (instant)
2. **BPM detection** using TarsosDSP (offline, processed in background)
3. **Advanced features** from Spotify API when available (for Spotify tracks)
4. **User feedback** to improve recommendations (machine learning)

```kotlin
data class HybridTrackFeatures(
    val basic: LocalTrack, // From MediaStore
    val bpm: Float?, // From local analysis
    val spotifyFeatures: SpotifyAudioFeatures? // From API if available
)
```

---

## 12. Testing Considerations

### 12.1 Test Files
- Various audio formats (MP3, FLAC, M4A, OGG)
- Different BPM ranges (60-200 BPM)
- Various file qualities (128kbps to lossless)

### 12.2 Performance Metrics
- Analysis time per track (target: < 5 seconds)
- Battery impact (background processing)
- Storage requirements for features database
- Accuracy of BPM detection (±2 BPM acceptable)

---

## 13. Libraries Summary

| Library | Purpose | Offline | Complexity | Recommendation |
|---------|---------|---------|------------|----------------|
| **MediaStore** | File access | ✅ | Low | Required |
| **TarsosDSP** | BPM detection | ✅ | Medium | Recommended |
| **Essentia** | Advanced features | ✅ | High | Optional |
| **ExoPlayer** | Playback | ✅ | Low | Recommended |
| **WorkManager** | Background tasks | ✅ | Low | Required |

---

## Conclusion

This system provides a complete offline solution for:
- Accessing local music files
- Analyzing audio features (BPM, energy, etc.)
- Matching music to running pace
- Creating personalized running playlists

**Recommended Starting Point:** MediaStore + TarsosDSP for MVP, then expand to Essentia if needed.
