package com.pacebeats.offlinebpm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pacebeats.offlinebpm.data.database.AudioFeaturesEntity
import com.pacebeats.offlinebpm.ui.theme.FastTempo
import com.pacebeats.offlinebpm.ui.theme.ModerateTempo
import com.pacebeats.offlinebpm.ui.theme.SlowTempo
import com.pacebeats.offlinebpm.ui.viewmodel.FilterMode
import kotlin.math.roundToInt

/**
 * Main screen displaying music library with audio features
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLibraryScreen(
    tracks: List<AudioFeaturesEntity>,
    isLoading: Boolean,
    filterMode: FilterMode,
    onScanClick: () -> Unit,
    onFilterChange: (FilterMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterMenu by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Offline BPM Analyzer") },
                actions = {
                    // Filter button
                    IconButton(onClick = { showFilterMenu = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filter")
                    }
                    
                    DropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Tracks") },
                            onClick = {
                                onFilterChange(FilterMode.ALL)
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Slow Tempo") },
                            onClick = {
                                onFilterChange(FilterMode.SLOW)
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Moderate Tempo") },
                            onClick = {
                                onFilterChange(FilterMode.MODERATE)
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Fast Tempo") },
                            onClick = {
                                onFilterChange(FilterMode.FAST)
                                showFilterMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("High Energy") },
                            onClick = {
                                onFilterChange(FilterMode.HIGH_ENERGY)
                                showFilterMenu = false
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onScanClick,
                icon = { Icon(Icons.Default.Search, contentDescription = "Scan") },
                text = { Text("Scan & Analyze") }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                tracks.isEmpty() -> {
                    EmptyState(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Stats header
                        item {
                            StatsCard(tracks = tracks)
                        }
                        
                        // Track items
                        items(tracks, key = { it.trackId }) { track ->
                            TrackItem(track = track)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsCard(tracks: List<AudioFeaturesEntity>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Library Stats",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatItem(
                    label = "Total Tracks",
                    value = tracks.size.toString()
                )
                
                StatItem(
                    label = "Avg BPM",
                    value = if (tracks.isNotEmpty()) {
                        tracks.map { it.bpm }.average().roundToInt().toString()
                    } else "0"
                )
                
                StatItem(
                    label = "Avg Energy",
                    value = if (tracks.isNotEmpty()) {
                        "${(tracks.map { it.energy }.average() * 100).roundToInt()}%"
                    } else "0%"
                )
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun TrackItem(track: AudioFeaturesEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Album art
            AsyncImage(
                model = track.albumArtUri,
                contentDescription = "Album art",
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = ContentScale.Crop
            )
            
            // Track info
            Column(
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.CenterVertically)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Audio features chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // BPM chip
                    FeatureChip(
                        text = "${track.bpm.roundToInt()} BPM",
                        color = getTempoColor(getTempoCategory(track.bpm))
                    )
                    
                    // Energy chip
                    FeatureChip(
                        text = "Energy ${(track.energy * 100).roundToInt()}%",
                        color = MaterialTheme.colorScheme.secondary
                    )
                    
                    // Mood label  
                    Text(
                        text = track.mood.replaceFirstChar { it.uppercaseChar() },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun FeatureChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.2f)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun getTempoColor(tempo: String): Color {
    return when (tempo.lowercase()) {
        "slow" -> SlowTempo
        "moderate" -> ModerateTempo
        "fast" -> FastTempo
        else -> MaterialTheme.colorScheme.primary
    }
}

fun getTempoCategory(bpm: Double): String {
    return when {
        bpm < 90 -> "slow"
        bpm < 130 -> "moderate"
        else -> "fast"
    }
}

@Composable
fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "No Music Analyzed Yet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "Tap 'Scan & Analyze' to start analyzing your local music library",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
