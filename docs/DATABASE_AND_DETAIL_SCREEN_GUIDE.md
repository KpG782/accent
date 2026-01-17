# Room Database & Song Detail Screen Guide
## Store Analysis Results & Display in New Screen

This guide shows you how to:
1. Set up Room database to cache analysis results locally
2. Navigate to a new screen to show song details
3. Display all 11 audio features in a beautiful detail view

---

## 🎯 Why Use Room Database?

**Benefits:**
- ✅ **Cache API Results**: Analyze once, query forever (no repeated API calls)
- ✅ **Offline Access**: View previously analyzed songs without internet
- ✅ **Fast Queries**: Filter by BPM range, mood, energy instantly
- ✅ **Battery Efficient**: No network calls for cached songs

---

## 📦 Step 1: Add Room Dependencies (2 minutes)

Add to your `app/build.gradle.kts`:

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp") version "1.9.20-1.0.14" // Required for Room
}

dependencies {
    // Your existing dependencies...
    
    // Room Database
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
    
    // Coroutines (for suspend functions)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    
    // ViewModel & LiveData
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.7.0")
}
```

Sync your project.

---

## 🗄️ Step 2: Create Database Entity (5 minutes)

This is your data model that Room will store in SQLite.

**File:** `data/database/AudioFeaturesEntity.kt`

```kotlin
package com.yourapp.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audio_features")
data class AudioFeaturesEntity(
    @PrimaryKey val trackId: Long,        // Song ID from MediaStore
    
    // Basic song info
    val title: String,
    val artist: String,
    val album: String,
    val path: String,                     // File path
    val albumArtUri: String?,             // Album art URI
    val duration: Long,                   // Duration in milliseconds
    
    // === AUDIO ANALYSIS (11 features from Essentia API) ===
    val bpm: Double,                      // Beats per minute (e.g., 135.1)
    val energy: Double,                   // 0.0 to 1.0
    val valence: Double,                  // Positivity (0.0 to 1.0)
    val danceability: Double,             // 0.0 to 1.0
    val acousticness: Double,             // 0.0 to 1.0
    val speechiness: Double,              // 0.0 to 1.0
    val loudness: Double,                 // Decibels (e.g., -10.6)
    val liveness: Double,                 // 0.0 to 1.0
    val tempo: Double,                    // Same as BPM
    val mood: String,                     // "hype", "happy", "focus", etc.
    val key: String,                      // Musical key (e.g., "E")
    val mode: String,                     // "major" or "minor"
    val keyStrength: Double?,             // Key confidence (0.0 to 1.0)
    
    // === METADATA ===
    val confidence: Float,                // Analysis confidence (0.95 for Essentia)
    val analyzedAt: Long,                 // Timestamp when analyzed
    val analysisSource: String,           // "essentia" or "local"
    val analysisVersion: Int = 2          // Schema version
)
```

---

## 🔍 Step 3: Create DAO (Database Queries) (5 minutes)

DAO (Data Access Object) defines how to interact with the database.

**File:** `data/database/AudioFeaturesDao.kt`

```kotlin
package com.yourapp.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioFeaturesDao {
    
    // ===== INSERT / UPDATE =====
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFeatures(features: AudioFeaturesEntity)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(features: List<AudioFeaturesEntity>)
    
    // ===== QUERY SINGLE SONG =====
    
    @Query("SELECT * FROM audio_features WHERE trackId = :trackId")
    suspend fun getFeatures(trackId: Long): AudioFeaturesEntity?
    
    @Query("SELECT * FROM audio_features WHERE trackId = :trackId")
    fun getFeaturesFlow(trackId: Long): Flow<AudioFeaturesEntity?>
    
    // ===== QUERY ALL =====
    
    @Query("SELECT * FROM audio_features ORDER BY analyzedAt DESC")
    fun getAllFeatures(): Flow<List<AudioFeaturesEntity>>
    
    @Query("SELECT * FROM audio_features ORDER BY analyzedAt DESC")
    suspend fun getAllFeaturesOnce(): List<AudioFeaturesEntity>
    
    // ===== FILTER BY BPM (for running playlists) =====
    
    @Query("SELECT * FROM audio_features WHERE bpm BETWEEN :minBpm AND :maxBpm ORDER BY bpm ASC")
    suspend fun getSongsByBpmRange(minBpm: Double, maxBpm: Double): List<AudioFeaturesEntity>
    
    @Query("SELECT * FROM audio_features WHERE bpm BETWEEN :minBpm AND :maxBpm ORDER BY bpm ASC")
    fun getSongsByBpmRangeFlow(minBpm: Double, maxBpm: Double): Flow<List<AudioFeaturesEntity>>
    
    // ===== FILTER BY MOOD =====
    
    @Query("SELECT * FROM audio_features WHERE mood = :mood ORDER BY energy DESC")
    suspend fun getSongsByMood(mood: String): List<AudioFeaturesEntity>
    
    @Query("SELECT * FROM audio_features WHERE LOWER(mood) = LOWER(:mood) ORDER BY energy DESC")
    fun getSongsByMoodFlow(mood: String): Flow<List<AudioFeaturesEntity>>
    
    // ===== FILTER BY ENERGY =====
    
    @Query("SELECT * FROM audio_features WHERE energy >= :minEnergy ORDER BY energy DESC")
    suspend fun getHighEnergySongs(minEnergy: Double = 0.7): List<AudioFeaturesEntity>
    
    // ===== CHECK IF ANALYZED =====
    
    @Query("SELECT COUNT(*) FROM audio_features WHERE trackId = :trackId")
    suspend fun isAnalyzed(trackId: Long): Int
    
    // ===== DELETE =====
    
    @Query("DELETE FROM audio_features WHERE trackId = :trackId")
    suspend fun deleteTrack(trackId: Long)
    
    @Query("DELETE FROM audio_features")
    suspend fun deleteAll()
}
```

---

## 🏗️ Step 4: Create Database Class (3 minutes)

**File:** `data/database/AppDatabase.kt`

```kotlin
package com.yourapp.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AudioFeaturesEntity::class], 
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    
    abstract fun audioFeaturesDao(): AudioFeaturesDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pacebeats_audio_database"
                )
                .fallbackToDestructiveMigration() // ⚠️ For dev - clears DB on schema change
                .build()
                
                INSTANCE = instance
                instance
            }
        }
    }
}
```

---

## 💾 Step 5: Save API Results to Database (5 minutes)

Update your analysis code to save results to Room:

```kotlin
class YourActivity : AppCompatActivity() {
    
    private val database by lazy { AppDatabase.getInstance(applicationContext) }
    private val dao by lazy { database.audioFeaturesDao() }
    
    fun analyzeSong(song: Song) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                showLoading()
                
                // 1. Check if already analyzed
                val existing = withContext(Dispatchers.IO) {
                    dao.getFeatures(song.id)
                }
                
                if (existing != null) {
                    Toast.makeText(this@YourActivity, "Already analyzed!", Toast.LENGTH_SHORT).show()
                    hideLoading()
                    return@launch
                }
                
                // 2. Call Essentia API
                val apiResult = withContext(Dispatchers.IO) {
                    val audioFile = File(song.path)
                    EssentiaApiService.analyzeAudio(audioFile)
                }
                
                if (apiResult == null) {
                    Toast.makeText(this@YourActivity, "❌ Analysis failed", Toast.LENGTH_LONG).show()
                    hideLoading()
                    return@launch
                }
                
                // 3. Save to database
                val entity = AudioFeaturesEntity(
                    trackId = song.id,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    path = song.path,
                    albumArtUri = song.albumArtUri,
                    duration = song.duration,
                    bpm = apiResult.bpm ?: 0.0,
                    energy = apiResult.energy ?: 0.5,
                    valence = apiResult.valence ?: 0.5,
                    danceability = apiResult.danceability ?: 0.5,
                    acousticness = apiResult.acousticness ?: 0.5,
                    speechiness = apiResult.speechiness ?: 0.05,
                    loudness = apiResult.loudness ?: -10.0,
                    liveness = apiResult.liveness ?: 0.2,
                    tempo = apiResult.bpm ?: 0.0,
                    mood = apiResult.mood ?: "unknown",
                    key = apiResult.key ?: "C",
                    mode = apiResult.mode ?: "major",
                    keyStrength = apiResult.keyStrength,
                    confidence = 0.95f,
                    analyzedAt = System.currentTimeMillis(),
                    analysisSource = "essentia",
                    analysisVersion = 2
                )
                
                withContext(Dispatchers.IO) {
                    dao.insertFeatures(entity)
                }
                
                Toast.makeText(this@YourActivity, "✅ Saved!", Toast.LENGTH_SHORT).show()
                hideLoading()
                
            } catch (e: Exception) {
                Toast.makeText(this@YourActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                hideLoading()
            }
        }
    }
}
```

---

## 📱 Step 6: Navigate to Detail Screen (10 minutes)

### 6.1 Add Navigation Dependency (Optional - for Compose)

If using Jetpack Compose:

```kotlin
dependencies {
    implementation("androidx.navigation:navigation-compose:2.7.6")
}
```

### 6.2 Traditional Activity Navigation

**In your song list screen:**

```kotlin
class SongListActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ... your code
        
        // When user clicks a song
        songCard.setOnClickListener {
            // Navigate to detail screen
            val intent = Intent(this, SongDetailActivity::class.java)
            intent.putExtra("TRACK_ID", song.id)
            startActivity(intent)
        }
    }
}
```

### 6.3 Compose Navigation

**Setup navigation:**

```kotlin
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    
    NavHost(navController = navController, startDestination = "song_list") {
        composable("song_list") {
            SongListScreen(
                onSongClick = { trackId ->
                    navController.navigate("song_detail/$trackId")
                }
            )
        }
        
        composable(
            route = "song_detail/{trackId}",
            arguments = listOf(navArgument("trackId") { type = NavType.LongType })
        ) { backStackEntry ->
            val trackId = backStackEntry.arguments?.getLong("trackId") ?: 0
            SongDetailScreen(
                trackId = trackId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
```

---

## 🎨 Step 7: Create Detail Screen (20 minutes)

### 7.1 Traditional Activity Approach

**File:** `SongDetailActivity.kt`

```kotlin
package com.yourapp

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class SongDetailActivity : AppCompatActivity() {
    
    private val database by lazy { AppDatabase.getInstance(applicationContext) }
    private val dao by lazy { database.audioFeaturesDao() }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_song_detail)
        
        // Get track ID from intent
        val trackId = intent.getLongExtra("TRACK_ID", -1)
        if (trackId == -1L) {
            finish()
            return
        }
        
        // Load song data
        loadSongDetails(trackId)
    }
    
    private fun loadSongDetails(trackId: Long) {
        lifecycleScope.launch {
            val song = dao.getFeatures(trackId)
            
            if (song == null) {
                Toast.makeText(this@SongDetailActivity, "Song not found", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            
            // Display all data
            displaySongInfo(song)
        }
    }
    
    private fun displaySongInfo(song: AudioFeaturesEntity) {
        // Header
        findViewById<TextView>(R.id.tvTitle).text = song.title
        findViewById<TextView>(R.id.tvArtist).text = song.artist
        findViewById<TextView>(R.id.tvAlbum).text = song.album
        
        // BPM & Tempo
        findViewById<TextView>(R.id.tvBpm).text = "${song.bpm.toInt()} BPM"
        
        // Musical Key
        findViewById<TextView>(R.id.tvKey).text = "${song.key} ${song.mode}"
        findViewById<TextView>(R.id.tvKeyConfidence).text = 
            "${((song.keyStrength ?: 0.0) * 100).toInt()}% confidence"
        
        // Mood
        findViewById<TextView>(R.id.tvMood).text = song.mood.uppercase()
        
        // Audio characteristics (as progress bars)
        findViewById<ProgressBar>(R.id.pbEnergy).progress = (song.energy * 100).toInt()
        findViewById<TextView>(R.id.tvEnergyValue).text = "${(song.energy * 100).toInt()}%"
        
        findViewById<ProgressBar>(R.id.pbDanceability).progress = (song.danceability * 100).toInt()
        findViewById<TextView>(R.id.tvDanceabilityValue).text = "${(song.danceability * 100).toInt()}%"
        
        findViewById<ProgressBar>(R.id.pbValence).progress = (song.valence * 100).toInt()
        findViewById<TextView>(R.id.tvValenceValue).text = "${(song.valence * 100).toInt()}%"
        
        findViewById<ProgressBar>(R.id.pbAcousticness).progress = (song.acousticness * 100).toInt()
        findViewById<TextView>(R.id.tvAcousticnessValue).text = "${(song.acousticness * 100).toInt()}%"
        
        findViewById<ProgressBar>(R.id.pbSpeechiness).progress = (song.speechiness * 100).toInt()
        findViewById<TextView>(R.id.tvSpeechinessValue).text = "${(song.speechiness * 100).toInt()}%"
        
        findViewById<ProgressBar>(R.id.pbLiveness).progress = (song.liveness * 100).toInt()
        findViewById<TextView>(R.id.tvLivenessValue).text = "${(song.liveness * 100).toInt()}%"
        
        // Technical details
        findViewById<TextView>(R.id.tvLoudness).text = "${String.format("%.1f", song.loudness)} dB"
        findViewById<TextView>(R.id.tvDuration).text = formatDuration(song.duration)
        findViewById<TextView>(R.id.tvConfidence).text = "${(song.confidence * 100).toInt()}%"
        findViewById<TextView>(R.id.tvSource).text = song.analysisSource.uppercase()
    }
    
    private fun formatDuration(ms: Long): String {
        val seconds = (ms / 1000).toInt()
        val minutes = seconds / 60
        val secs = seconds % 60
        return String.format("%d:%02d", minutes, secs)
    }
}
```

**Layout:** `res/layout/activity_song_detail.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:padding="16dp">
    
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical">
        
        <!-- Header Section -->
        <TextView
            android:id="@+id/tvTitle"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Song Title"
            android:textSize="24sp"
            android:textStyle="bold"
            android:layout_marginBottom="4dp" />
        
        <TextView
            android:id="@+id/tvArtist"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Artist Name"
            android:textSize="18sp"
            android:layout_marginBottom="2dp" />
        
        <TextView
            android:id="@+id/tvAlbum"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Album Name"
            android:textSize="16sp"
            android:layout_marginBottom="24dp" />
        
        <!-- Music Theory Section -->
        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Music Theory"
            android:textStyle="bold"
            android:textSize="18sp"
            android:layout_marginBottom="8dp" />
        
        <TextView
            android:id="@+id/tvBpm"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="135 BPM"
            android:textSize="32sp"
            android:textStyle="bold"
            android:layout_marginBottom="8dp" />
        
        <TextView
            android:id="@+id/tvKey"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="E minor"
            android:textSize="20sp"
            android:layout_marginBottom="4dp" />
        
        <TextView
            android:id="@+id/tvKeyConfidence"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="81% confidence"
            android:textSize="14sp"
            android:layout_marginBottom="8dp" />
        
        <TextView
            android:id="@+id/tvMood"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="HYPE"
            android:textSize="18sp"
            android:padding="8dp"
            android:background="#FF6B6B"
            android:textColor="#FFFFFF"
            android:layout_marginBottom="24dp" />
        
        <!-- Audio Characteristics Section -->
        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Audio Characteristics"
            android:textStyle="bold"
            android:textSize="18sp"
            android:layout_marginBottom="16dp" />
        
        <!-- Energy -->
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Energy"
            android:textSize="14sp" />
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:layout_marginBottom="12dp">
            
            <ProgressBar
                android:id="@+id/pbEnergy"
                style="?android:attr/progressBarStyleHorizontal"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:max="100" />
            
            <TextView
                android:id="@+id/tvEnergyValue"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="100%"
                android:layout_marginStart="8dp" />
        </LinearLayout>
        
        <!-- Danceability -->
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Danceability"
            android:textSize="14sp" />
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:layout_marginBottom="12dp">
            
            <ProgressBar
                android:id="@+id/pbDanceability"
                style="?android:attr/progressBarStyleHorizontal"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:max="100" />
            
            <TextView
                android:id="@+id/tvDanceabilityValue"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="80%"
                android:layout_marginStart="8dp" />
        </LinearLayout>
        
        <!-- Valence -->
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Valence (Positivity)"
            android:textSize="14sp" />
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:layout_marginBottom="12dp">
            
            <ProgressBar
                android:id="@+id/pbValence"
                style="?android:attr/progressBarStyleHorizontal"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:max="100" />
            
            <TextView
                android:id="@+id/tvValenceValue"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="36%"
                android:layout_marginStart="8dp" />
        </LinearLayout>
        
        <!-- Acousticness -->
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Acousticness"
            android:textSize="14sp" />
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:layout_marginBottom="12dp">
            
            <ProgressBar
                android:id="@+id/pbAcousticness"
                style="?android:attr/progressBarStyleHorizontal"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:max="100" />
            
            <TextView
                android:id="@+id/tvAcousticnessValue"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="11%"
                android:layout_marginStart="8dp" />
        </LinearLayout>
        
        <!-- Speechiness -->
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Speechiness"
            android:textSize="14sp" />
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:layout_marginBottom="12dp">
            
            <ProgressBar
                android:id="@+id/pbSpeechiness"
                style="?android:attr/progressBarStyleHorizontal"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:max="100" />
            
            <TextView
                android:id="@+id/tvSpeechinessValue"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="10%"
                android:layout_marginStart="8dp" />
        </LinearLayout>
        
        <!-- Liveness -->
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Liveness"
            android:textSize="14sp" />
        
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:layout_marginBottom="24dp">
            
            <ProgressBar
                android:id="@+id/pbLiveness"
                style="?android:attr/progressBarStyleHorizontal"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:max="100" />
            
            <TextView
                android:id="@+id/tvLivenessValue"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="41%"
                android:layout_marginStart="8dp" />
        </LinearLayout>
        
        <!-- Technical Details Section -->
        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Technical Details"
            android:textStyle="bold"
            android:textSize="18sp"
            android:layout_marginBottom="8dp" />
        
        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Loudness" />
        
        <TextView
            android:id="@+id/tvLoudness"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="-10.6 dB"
            android:textSize="16sp"
            android:layout_marginBottom="8dp" />
        
        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Duration" />
        
        <TextView
            android:id="@+id/tvDuration"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="6:12"
            android:textSize="16sp"
            android:layout_marginBottom="8dp" />
        
        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Analysis Confidence" />
        
        <TextView
            android:id="@+id/tvConfidence"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="95%"
            android:textSize="16sp"
            android:layout_marginBottom="8dp" />
        
        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="Source" />
        
        <TextView
            android:id="@+id/tvSource"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="ESSENTIA"
            android:textSize="16sp" />
    </LinearLayout>
</ScrollView>
```

---

### 7.2 Jetpack Compose Approach

**File:** `SongDetailScreen.kt`

```kotlin
package com.yourapp.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongDetailScreen(
    trackId: Long,
    onNavigateBack: () -> Unit,
    viewModel: SongDetailViewModel = viewModel()
) {
    LaunchedEffect(trackId) {
        viewModel.loadSong(trackId)
    }
    
    val song by viewModel.song.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Song Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.padding(16.dp))
            } else {
                song?.let { SongDetailContent(it) }
            }
        }
    }
}

@Composable
fun SongDetailContent(song: AudioFeaturesEntity) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header
        Text(
            text = song.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = song.artist,
            style = MaterialTheme.typography.titleLarge
        )
        
        Text(
            text = song.album,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Music Theory Section
        SectionTitle("Music Theory")
        
        Text(
            text = "${song.bpm.toInt()} BPM",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "${song.key} ${song.mode}",
            style = MaterialTheme.typography.titleLarge
        )
        
        song.keyStrength?.let { strength ->
            Text(
                text = "${(strength * 100).toInt()}% confidence",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        MoodChip(song.mood)
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Audio Characteristics Section
        SectionTitle("Audio Characteristics")
        
        AudioFeatureBar("Energy", song.energy, Color(0xFFE74C3C))
        AudioFeatureBar("Danceability", song.danceability, Color(0xFF00BCD4))
        AudioFeatureBar("Valence", song.valence, Color(0xFFFFEB3B))
        AudioFeatureBar("Acousticness", song.acousticness, Color(0xFF4CAF50))
        AudioFeatureBar("Speechiness", song.speechiness, Color(0xFF9C27B0))
        AudioFeatureBar("Liveness", song.liveness, Color(0xFFFF9800))
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Technical Details Section
        SectionTitle("Technical Details")
        
        DetailRow("Loudness", "${String.format("%.1f", song.loudness)} dB")
        DetailRow("Duration", formatDuration(song.duration))
        DetailRow("Confidence", "${(song.confidence * 100).toInt()}%")
        DetailRow("Source", song.analysisSource.uppercase())
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 12.dp)
    )
}

@Composable
fun MoodChip(mood: String) {
    val (backgroundColor, textColor) = when (mood.lowercase()) {
        "hype" -> Color(0xFFFF6B6B) to Color.White
        "happy" -> Color(0xFFFFE66D) to Color.Black
        "focus" -> Color(0xFF4ECDC4) to Color.White
        "chill" -> Color(0xFF95E1D3) to Color.Black
        "sad" -> Color(0xFF6C5CE7) to Color.White
        "angry" -> Color(0xFFE74C3C) to Color.White
        else -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.onSecondary
    }
    
    Surface(
        color = backgroundColor,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Text(
            text = mood.uppercase(),
            color = textColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun AudioFeatureBar(label: String, value: Double, color: Color) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        LinearProgressIndicator(
            progress = value.toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            color = color,
            trackColor = color.copy(alpha = 0.2f)
        )
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}

fun formatDuration(ms: Long): String {
    val seconds = (ms / 1000).toInt()
    val minutes = seconds / 60
    val secs = seconds % 60
    return String.format("%d:%02d", minutes, secs)
}
```

**ViewModel:** `SongDetailViewModel.kt`

```kotlin
package com.yourapp.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.data.database.AppDatabase
import com.yourapp.data.database.AudioFeaturesEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SongDetailViewModel(application: Application) : AndroidViewModel(application) {
    
    private val dao = AppDatabase.getInstance(application).audioFeaturesDao()
    
    private val _song = MutableStateFlow<AudioFeaturesEntity?>(null)
    val song: StateFlow<AudioFeaturesEntity?> = _song.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    fun loadSong(trackId: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val songData = dao.getFeatures(trackId)
                _song.value = songData
            } finally {
                _isLoading.value = false
            }
        }
    }
}
```

---

## 🎯 Complete Integration Example

Here's how everything works together:

```kotlin
// 1. User clicks "Analyze" button
btnAnalyze.setOnClickListener {
    analyzeSongAndSave(song)
}

// 2. Analyze and save to database
fun analyzeSongAndSave(song: Song) {
    lifecycleScope.launch {
        // Call API
        val result = EssentiaApiService.analyzeAudio(File(song.path))
        
        if (result != null) {
            // Create entity
            val entity = AudioFeaturesEntity(/* ... */)
            
            // Save to Room
            dao.insertFeatures(entity)
            
            Toast.makeText(this, "✅ Saved!", Toast.LENGTH_SHORT).show()
        }
    }
}

// 3. User clicks song card to view details
songCard.setOnClickListener {
    // Navigate to detail screen
    val intent = Intent(this, SongDetailActivity::class.java)
    intent.putExtra("TRACK_ID", song.id)
    startActivity(intent)
}

// 4. Detail screen loads data from Room
lifecycleScope.launch {
    val songData = dao.getFeatures(trackId)
    displaySongInfo(songData)
}
```

---

## 📊 Query Examples

### Get All Analyzed Songs

```kotlin
// Flow (updates automatically)
dao.getAllFeatures().collect { songs ->
    adapter.submitList(songs)
}

// One-time query
val songs = dao.getAllFeaturesOnce()
```

### Filter by BPM Range

```kotlin
// Get songs for running (120-140 BPM)
val runningSongs = dao.getSongsByBpmRange(120.0, 140.0)
```

### Filter by Mood

```kotlin
// Get hype songs
val hypeSongs = dao.getSongsByMood("hype")
```

### Check if Already Analyzed

```kotlin
val isAnalyzed = dao.isAnalyzed(trackId) > 0
if (isAnalyzed) {
    // Skip API call
} else {
    // Call API
}
```

---

## ✅ Summary

You now have:
1. ✅ Room database to cache analysis results
2. ✅ Navigation to detail screen
3. ✅ Beautiful detail view showing all 11 features
4. ✅ Offline access to analyzed songs
5. ✅ Fast queries by BPM, mood, energy

**Files created:**
- `AudioFeaturesEntity.kt` - Data model (17 fields)
- `AudioFeaturesDao.kt` - Database queries
- `AppDatabase.kt` - Room database
- `SongDetailActivity.kt` or `SongDetailScreen.kt` - Detail view
- `SongDetailViewModel.kt` - State management (Compose)

**Total time:** ~45 minutes

---

## 📚 Next Steps

- Add search functionality
- Implement playlist creation
- Add batch analysis with progress tracking
- Export analysis data to CSV/JSON

---

**Questions?** See [API_INTEGRATION_QUICK_GUIDE.md](API_INTEGRATION_QUICK_GUIDE.md) for API basics or [PACEBEATS_INTEGRATION_GUIDE.md](PACEBEATS_INTEGRATION_GUIDE.md) for advanced features!
