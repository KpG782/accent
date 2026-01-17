package com.pacebeats.offlinebpm.ui.screen

import androidx.compose.foundation.background
import com.pacebeats.offlinebpm.ui.viewmodel.SongDetailViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pacebeats.offlinebpm.data.database.AudioFeaturesEntity
import java.text.SimpleDateFormat
import java.util.*

/**
 * Detailed view of a single song's audio features
 * Shows all 11 music analysis metrics from Essentia API
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongDetailScreen(
    trackId: Long,
    viewModel: SongDetailViewModel,
    onNavigateBack: () -> Unit
) {
    val song by viewModel.song.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(trackId) {
        viewModel.loadSong(trackId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Song Details") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        song?.let { track ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Album Art & Basic Info
                SongHeaderSection(track)

                // Music Theory Section
                MusicTheorySection(track)

                // Audio Characteristics Section
                AudioCharacteristicsSection(track)

                // Technical Details Section
                TechnicalDetailsSection(track)

                // Metadata Section
                MetadataSection(track)
            }
        } ?: Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun SongHeaderSection(track: AudioFeaturesEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Album Art
            if (track.albumArtUri != null) {
                AsyncImage(
                    model = track.albumArtUri,
                    contentDescription = "Album Art",
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No Album Art",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Title & Artist
            Text(
                text = track.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            if (track.album.isNotEmpty()) {
                Text(
                    text = track.album,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
                )
            }

            // Duration
            Text(
                text = formatDuration(track.duration),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun MusicTheorySection(track: AudioFeaturesEntity) {
    DetailCard(title = "🎼 Music Theory") {
        // BPM
        DetailRow(
            label = "BPM (Tempo)",
            value = "${track.bpm.toInt()}",
            description = "Beats per minute"
        )

        Divider(Modifier.padding(vertical = 8.dp))

        // Key & Mode
        DetailRow(
            label = "Musical Key",
            value = "${track.key} ${track.mode}",
            description = "Key: ${track.key}, Mode: ${track.mode}"
        )

        // Key Strength
        track.keyStrength?.let { strength ->
            LinearProgressIndicator(
                progress = strength.toFloat(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Key Confidence: ${(strength * 100).toInt()}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Divider(Modifier.padding(vertical = 8.dp))

        // Mood
        MoodChip(mood = track.mood)
    }
}

@Composable
private fun AudioCharacteristicsSection(track: AudioFeaturesEntity) {
    DetailCard(title = "🎵 Audio Characteristics") {
        // Energy
        FeatureBar(
            label = "Energy",
            value = track.energy,
            color = Color(0xFFFF6B6B)
        )

        Spacer(Modifier.height(12.dp))

        // Danceability
        FeatureBar(
            label = "Danceability",
            value = track.danceability,
            color = Color(0xFF4ECDC4)
        )

        Spacer(Modifier.height(12.dp))

        // Valence (Positivity)
        FeatureBar(
            label = "Valence (Positivity)",
            value = track.valence,
            color = Color(0xFFFFE66D)
        )

        Spacer(Modifier.height(12.dp))

        // Acousticness
        FeatureBar(
            label = "Acousticness",
            value = track.acousticness,
            color = Color(0xFF95E1D3)
        )

        Spacer(Modifier.height(12.dp))

        // Speechiness
        FeatureBar(
            label = "Speechiness",
            value = track.speechiness,
            color = Color(0xFFAA96DA)
        )

        Spacer(Modifier.height(12.dp))

        // Liveness
        FeatureBar(
            label = "Liveness",
            value = track.liveness,
            color = Color(0xFFFCBF49)
        )
    }
}

@Composable
private fun TechnicalDetailsSection(track: AudioFeaturesEntity) {
    DetailCard(title = "⚙️ Technical Details") {
        DetailRow(
            label = "Loudness",
            value = "${String.format("%.2f", track.loudness)} dB",
            description = "Average loudness in decibels"
        )

        Divider(Modifier.padding(vertical = 8.dp))

        DetailRow(
            label = "Confidence",
            value = "${(track.confidence * 100).toInt()}%",
            description = "Analysis confidence score"
        )

        Divider(Modifier.padding(vertical = 8.dp))

        DetailRow(
            label = "Analysis Source",
            value = track.analysisSource.uppercase(),
            description = if (track.analysisSource == "essentia") "Essentia.js API" else "Local fallback"
        )

        Divider(Modifier.padding(vertical = 8.dp))

        DetailRow(
            label = "Version",
            value = "v${track.analysisVersion}",
            description = "Database schema version"
        )
    }
}

@Composable
private fun MetadataSection(track: AudioFeaturesEntity) {
    DetailCard(title = "📁 Metadata") {
        DetailRow(
            label = "Track ID",
            value = track.trackId.toString(),
            description = "Internal database ID"
        )

        Divider(Modifier.padding(vertical = 8.dp))

        DetailRow(
            label = "File Path",
            value = track.path.substringAfterLast("/"),
            description = track.path
        )

        Divider(Modifier.padding(vertical = 8.dp))

        DetailRow(
            label = "Folder",
            value = track.folderPath.substringAfterLast("/"),
            description = track.folderPath
        )

        Divider(Modifier.padding(vertical = 8.dp))

        DetailRow(
            label = "Analyzed At",
            value = formatTimestamp(track.analyzedAt),
            description = "Date of analysis"
        )
    }
}

@Composable
private fun DetailCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            content()
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    description: String? = null
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
        description?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun FeatureBar(
    label: String,
    value: Double,
    color: Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
        LinearProgressIndicator(
            progress = value.toFloat().coerceIn(0f, 1f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.2f)
        )
    }
}

@Composable
private fun MoodChip(mood: String) {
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
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        Text(
            text = mood.uppercase(),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

private fun formatDuration(durationMs: Long): String {
    val seconds = durationMs / 1000
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return String.format("%d:%02d", minutes, remainingSeconds)
}

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
