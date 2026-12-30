package com.example.di

import android.app.Application
import android.content.Context
import com.example.data.local.SmartDokanDatabase
import com.example.data.prefs.AppPreferences
import com.example.data.remote.FirestoreSyncService
import com.example.data.remote.SyncWorker
import com.example.data.repository.DokanRepository
import com.example.export.ExportManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: SmartDokanDatabase = SmartDokanDatabase.getInstance(appContext)
    val preferences: AppPreferences = AppPreferences(appContext)
    val syncService: FirestoreSyncService = FirestoreSyncService(appContext)
    val repository: DokanRepository = DokanRepository(database, syncService, preferences)
    val exportManager: ExportManager = ExportManager(appContext)
}

class SmartDokanApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SyncWorker.schedulePeriodic(this)
    }
}
