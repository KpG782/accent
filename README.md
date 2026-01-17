# Accent - Professional Audio Analysis for Android

A modern Android application that provides professional-grade music analysis with accurate BPM detection, musical key detection, mood classification, and 11 comprehensive audio features for your music library.

---

## 🎯 Overview

Accent analyzes audio files with high accuracy to provide detailed insights into your music. Perfect for:
- 🏃 **Running Apps**: Build pace-matched playlists
- 🎵 **Music Discovery**: Organize library by mood, energy, and key
- 🎧 **DJ Tools**: Harmonic mixing with key detection
- 💪 **Workout Apps**: Filter by energy and BPM ranges

---

## ✨ Features

### Audio Analysis (11 Features)
- **BPM**: Accurate tempo detection (±0.1 BPM precision)
- **Musical Key**: Key detection with confidence (e.g., "E minor - 81%")
- **Mood**: AI-classified moods (hype, happy, focus, chill, sad, angry)
- **Energy**: RMS power analysis (0.0 - 1.0)
- **Danceability**: Rhythmic strength for dancing
- **Valence**: Musical positivity/negativity
- **Acousticness**: Acoustic vs electronic sound detection
- **Speechiness**: Vocal/speech content detection
- **Liveness**: Live performance vs studio detection
- **Loudness**: Professional dB measurement
- **Duration**: Precise track length in milliseconds

### Application Features
- 📂 **Folder-Based Navigation**: Browse music by folder structure
- 🎨 **Material 3 Design**: Modern, beautiful UI with Jetpack Compose
- 💾 **Room Database**: Local caching - analyze once, query forever
- 🔍 **Song Detail View**: Comprehensive view of all 11 audio features
- ⚡ **Concurrent Processing**: 10 parallel requests for batch analysis
- 📊 **Color-Coded UI**: Visual feedback for energy, mood, and tempo
- 🎯 **One-Click Analysis**: Individual "Scan" button per song

---

## 🏗️ Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   Material 3 UI Layer                    │
│  FolderBrowserScreen → FolderSongsScreen → SongDetail   │
└────────────────────────┬────────────────────────────────┘
                         │ ViewModels (MVVM)
┌────────────────────────▼────────────────────────────────┐
│              MusicAnalysisRepository                     │
│  (Business Logic, Network Check, Error Handling)         │
└─────────┬──────────────────────────────┬────────────────┘
          │                              │
          │ Retrofit/OkHttp              │ Room Database
          ▼                              ▼
┌─────────────────────┐      ┌──────────────────────────┐
│  Audio Analysis API │      │   SQLite (17 fields)     │
│  (Backend Server)   │      │   Audio Features Cache   │
└─────────────────────┘      └──────────────────────────┘
```

**Tech Stack:**
- **Language**: Kotlin 100%
- **UI**: Jetpack Compose + Material 3
- **Database**: Room 2.6.1 (17-field schema v2)
- **Networking**: Retrofit 2.9.0 + OkHttp 4.12.0
- **API**: Essentia.js (Node.js server)
- **Architecture**: MVVM + Repository Pattern
- **Async**: Kotlin Coroutines + StateFlow

---

## 📁 Project Structure

```
app/src/main/java/com/accent/app/
├── data/
│   ├── api/
│   │   └── EssentiaApiService.kt          # Retrofit API interface
│   ├── database/
│   │   ├── AppDatabase.kt                 # Room database v2
│   │   ├── AudioFeaturesDao.kt            # SQL queries
│   │   └── AudioFeaturesEntity.kt         # 17-field entity
│   ├── model/
│   │   ├── LocalTrack.kt                  # Song metadata
│   │   └── MusicFolder.kt                 # Folder structure
│   ├── repository/
│   │   └── MusicAnalysisRepository.kt     # Business logic
│   └── scanner/
│       └── LocalMusicScanner.kt           # MediaStore scanner
│
├── ui/
│   ├── navigation/
│   │   └── FolderMusicNavigation.kt       # 3-screen navigation
│   ├── screens/
│   │   ├── FolderBrowserScreen.kt         # Folder list
│   │   ├── FolderSongsScreen.kt           # Song list with scan
│   │   └── SongDetailScreen.kt            # Full 11-feature view
│   ├── theme/
│   │   ├── Color.kt, Theme.kt, Type.kt
│   └── viewmodel/
│       ├── FolderBrowserViewModel.kt
│       ├── SongDetailViewModel.kt
│       └── ViewModelFactory.kt            # DI factory
│
└── MainActivity.kt

docs/                                       # Documentation
├── PACEBEATS_INTEGRATION_GUIDE.md         # Integration guide
├── ESSENTIA_SERVER_GUIDE.md               # Server deployment
├── APP_GUIDE.md                           # App usage guide
├── QUICKSTART.md                          # Quick start
└── ... (all .md files)
```

---

## 🚀 Quick Start

### Prerequisites
- Android SDK 24+ (Android 7.0+)
- Kotlin 1.9+
- Audio analysis API server (see documentation for setup)

### Build & Run

```bash
# Clone repository
git clone <repository-url>
cd OFFLINEBPM

# Build debug APK
./gradlew assembleDebug

# Install on device
./gradlew installDebug

# Or open in Android Studio and run
```

### First Run
1. Grant storage permissions when prompted
2. Navigate to your music folders
3. Tap "Scan" on any song to analyze
4. **First request**: 60-90 seconds (cold start - loading ML models)
5. **Subsequent requests**: 10-15 seconds
6. Tap analyzed songs to view detailed breakdown

---

## 📖 Documentation

| Document | Description |
|----------|-------------|
| [API_INTEGRATION_QUICK_GUIDE.md](docs/API_INTEGRATION_QUICK_GUIDE.md) | Quick API integration guide (15 minutes) |
| [DATABASE_AND_DETAIL_SCREEN_GUIDE.md](docs/DATABASE_AND_DETAIL_SCREEN_GUIDE.md) | Room database and detail screen setup |
| [APP_GUIDE.md](docs/APP_GUIDE.md) | Complete app usage documentation |
| [QUICKSTART.md](docs/QUICKSTART.md) | Quick start guide |
| [FEATURES.md](docs/FEATURES.md) | Detailed feature breakdown |

---

## 🔧 Configuration

### API Endpoint

Update in `ApiService.kt`:

```kotlin
private const val BASE_URL = "https://your-server.com/api/"
```

### Concurrent Requests

Optimize for your server replicas:

```kotlin
const val DEFAULT_CONCURRENT_REQUESTS = 10 // 3 replicas
```

---

## 🎯 Use Cases

### For PaceBeats (Running App)
```kotlin
// GRunning & Workout Apps
```kotlin
// Get songs for 8-minute mile pace (140-160 BPM)
val runningSongs = repository.getSongsByBpmRange(140.0, 160.0)

// High-energy workout playlist
val workoutSongs = repository.getSongsByMood("hype")
    .filter { it.energy > 0.7 }
```

### DJ Applicationxing - find compatible keys
val currentKey = "E"
val currentMode = "minor"
val compatibleSongs = findCompatibleKeys(currentKey, currentMode)
```

---

## 📊 Analysis Accuracy

| Feature | AccFeatures

| Feature | Range | Description |
|---------|-------|-------------|
| BPM | 60-200+ | Beats per minute detection |
| Key/Mode | 12 keys × 2 modes | Musical key with confidence |
| Energy | 0.0 - 1.0 | RMS power analysis |
| Loudness | -60 to 0 dB | Professional dB measurement |
| Mood | 6 categories | AI-derived mood classification |
| Duration | Milliseconds | Precise track length

## 🛠️ Development

### Build Variants
```bash
./gradlew assembleDebug    # Debug build
./gradlew assembleRelease  # Production build
```

### Database Version
Current: **v2** (17 fields)  
Migration: `fallbackToDestructiveMigration()` (dev only)

### API Timeout
Default: **120 seconds** (handles large files + cold starts)

---

## ⚠️ Known Issues

1. **Cold Start Delay**: First API request takes 60-90 seconds while server loads Essentia models into memory. This is normal.
2. **502 Errors**: If server is down, check Easypanel dashboard and restart service.
3. **Large Files**: 10+ MB files may timeoumay take longer while server initializes. This is normal behavior.
2. **Network Errors**: Ensure stable internet connection for API calls
---

## 📝 License

[Add your license here]

---

## 🤝 Contributing

Contributions welcome! See [CONTRIBUTING.md](docs/CONTRIBUTING.md) for guidelines.

---

## 📧 Contact

[Add contact information]

---

## 🙏 Acknowledgments

- **Material Design 3**: Beautiful UI components
- **Jetpack Compose**: Modern Android UI toolkit
- **Room Database**: Efficient local storage

---

**Built with ❤️ for accurate music analysis**

### Build Instructions

1. **Clone/Open the project**:
   ```bash
   cd c:\Users\kpg78\Downloads\OFFLINEBPM
   ```

2. **Open in Android Studio**:
   - File → Open → Select OFFLINEBPM folder
   - Wait for Gradle sync to complete

3. **Build the project**:
   - Build → Make Project (Ctrl+F9)
   - Or run: `./gradlew build`

4. **Run on device/emulator**:
   - Connect Android device with USB debugging enabled
   - Or start an Android emulator (API 24+)
   - Run → Run 'app' (Shift+F10)

## Usage

1. **First Launch**:
   - App requests storage permission
   - Grant permission to access music files

2. **Scan & Analyze**:
   - Tap the "Scan & Analyze" floating action button
   - App scans all music files on device
   - Shows progress screen with track count and current track
   - Analysis takes ~2-5 seconds per track

3. **View Library**:
   - After analysis, view all tracks with their features
   - See statistics: total tracks, average BPM, average energy

4. **Filter Tracks**:
   - Tap filter icon (top right)
   - Choose: All Tracks, Slow Tempo, Moderate Tempo, Fast Tempo, or High Energy

## Permissions

The app requires:
- **READ_MEDIA_AUDIO** (Android 13+): Access audio files
- **READ_EXTERNAL_STORAGE** (Android 12 and below): Access storage

## Audio Analysis Details

### Current Implementation

The app uses **metadata-based BPM estimation** instead of real-time audio signal processing:

**Estimation Method:**
- Extracts genre metadata from audio files
- Applies genre-specific BPM ranges:
  - Dance: 120-135 BPM
  - Rock: 110-140 BPM  
  - Hip Hop: 85-115 BPM
  - Metal: 140-180 BPM
  - Ballad: 60-90 BPM
- Adds realistic variance (±5 BPM)
- Estimates energy based on genre and BPM

**Note:** For production use with precise audio analysis, consider:
1. Manually integrating TarsosDSP JAR
2. Using Essentia library for professional features
3. Implementing your own DSP solution

See [BUILD_FIX_SUMMARY.md](BUILD_FIX_SUMMARY.md) for details on the current implementation.
- Minimum: 60 BPM (slow ballads)
- Maximum: 200 BPM (fast electronic/metal)
- Default: 120 BPM (if detection fails)

### Tempo Classification
- **Slow**: < 100 BPM (ballads, ambient)
- **Moderate**: 100-140 BPM (pop, rock)
- **Fast**: > 140 BPM (electronic, metal)

### Energy Calculation
- Based on onset density (onsets per second)
- Normalized to 0.0 - 1.0 range
- ~10 onsets/second = high energy

### Confidence Score
- Based on beat regularity
- Lower variance = higher confidence
- Range: 0.0 - 1.0

## Future Enhancements

### Planned Features
- [ ] Real-time playback with BPM matching
- [ ] Playlist generation based on target BPM
- [ ] Advanced features (key detection, mood analysis)
- [ ] Integration with Essentia for professional analysis
- [ ] Export analyzed data
- [ ] Search and sort functionality
- [ ] Batch re-analysis for updated algorithm

### Performance Optimizations
- [ ] Parallel processing for multi-core devices
- [ ] Incremental analysis (only new tracks)
- [ ] Caching strategies
- [ ] Sampling (analyze first 30 seconds only)

## Troubleshooting

### No tracks found
- Ensure music files are on device storage
- Check that files are recognized as music (MediaStore.Audio.Media.IS_MUSIC)
- Supported formats: MP3, M4A, FLAC, OGG, WAV

### Analysis fails for some tracks
- Some file formats may not be supported by TarsosDSP
- Corrupted audio files will be skipped
- Very short tracks (< 10 seconds) may have low confidence

### App crashes during analysis
- Ensure sufficient storage space
- Close other apps to free memory
- Try analyzing in smaller batches

## Performance Considerations

- **Analysis Speed**: ~2-5 seconds per track
- **Battery Impact**: Moderate (use WorkManager for background processing)
- **Storage**: ~1KB per analyzed track in database
- **Memory**: ~50MB during active analysis

## Dependencies

```gradle
// Core Android
androidx.core:core-ktx:1.12.0
androidx.lifecycle:lifecycle-runtime-ktx:2.7.0
androidx.activity:activity-compose:1.8.2

// Compose
androidx.compose.ui (BOM 2023.10.01)
androidx.compose.material3

// Room Database
androidx.room:room-runtime:2.6.1
androidx.room:room-ktx:2.6.1

// WorkManager
androidx.work:work-runtime-ktx:2.9.0

// TarsosDSP (Audio Analysis)
be.tarsos.dsp:core:2.5
be.tarsos.dsp:jvm:2.5

// Image Loading
io.coil-kt:coil-compose:2.5.0

// Permissions
com.google.accompanist:accompanist-permissions:0.32.0
```

## License

This project is created for educational purposes based on the Pacebeats specification.

## Credits

- **TarsosDSP**: Audio processing library by the IPEM group at Ghent University
- **Material Design 3**: Design system by Google
- **Jetpack Compose**: Modern UI toolkit by Google

## Contact

For issues or questions, please refer to the spec.md file for implementation details.
