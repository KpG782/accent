package com.pacebeats.offlinebpm

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.pacebeats.offlinebpm.ui.FolderMusicNavigation
import com.pacebeats.offlinebpm.ui.screens.PermissionScreen
import com.pacebeats.offlinebpm.ui.theme.OfflineBPMTheme

class MainActivity : ComponentActivity() {
    
    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            OfflineBPMTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Permission handling
                    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        listOf(Manifest.permission.READ_MEDIA_AUDIO)
                    } else {
                        listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                    }
                    
                    val permissionsState = rememberMultiplePermissionsState(permissions)
                    
                    LaunchedEffect(Unit) {
                        if (!permissionsState.allPermissionsGranted) {
                            permissionsState.launchMultiplePermissionRequest()
                        }
                    }
                    
                    if (permissionsState.allPermissionsGranted) {
                        FolderMusicNavigation()
                    } else {
                        PermissionScreen(
                            onRequestPermission = {
                                permissionsState.launchMultiplePermissionRequest()
                            }
                        )
                    }
                }
            }
        }
    }
}
