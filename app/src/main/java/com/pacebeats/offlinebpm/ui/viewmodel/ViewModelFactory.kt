package com.pacebeats.offlinebpm.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.pacebeats.offlinebpm.data.database.AppDatabase
import com.pacebeats.offlinebpm.data.repository.MusicAnalysisRepository

/**
 * Factory to create ViewModels with dependencies
 */
class ViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val database = AppDatabase.getInstance(application)
        val repository = MusicAnalysisRepository(application, database)
        
        return when {
            modelClass.isAssignableFrom(FolderBrowserViewModel::class.java) -> {
                FolderBrowserViewModel(application) as T
            }
            modelClass.isAssignableFrom(SongDetailViewModel::class.java) -> {
                SongDetailViewModel(repository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
