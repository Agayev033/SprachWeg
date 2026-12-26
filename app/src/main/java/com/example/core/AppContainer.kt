package com.example.core

import android.content.Context
import com.example.data.ai.AiTutorRepository
import com.example.data.anki.AnkiCardManager
import com.example.data.backup.LocalBackupManager
import com.example.data.cloud.CloudSyncRepository
import com.example.data.database.SprachWegDatabase
import com.example.data.downloads.AppDownloadManager
import com.example.data.exams.ExamDatabaseManager
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.security.KeystoreSecretVault
import com.example.data.seed.DatabaseSeeder
import com.example.domain.pronunciation.GermanTtsController

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: SprachWegDatabase = SprachWegDatabase.getInstance(appContext)
    val seeder: DatabaseSeeder = DatabaseSeeder(database)
    val prefs: UserPreferencesRepository = UserPreferencesRepository(appContext)
    val secretVault: KeystoreSecretVault = KeystoreSecretVault(appContext)
    val networkMonitor: NetworkMonitor = NetworkMonitor(appContext)
    val downloadManager: AppDownloadManager = AppDownloadManager(appContext, database.downloadDao(), networkMonitor)
    val aiTutor: AiTutorRepository = AiTutorRepository(secretVault, database.downloadDao())
    val backupManager: LocalBackupManager = LocalBackupManager(database)
    val ankiManager: AnkiCardManager = AnkiCardManager(appContext)
    val examDbManager: ExamDatabaseManager = ExamDatabaseManager(appContext)
    val tts: GermanTtsController = GermanTtsController(appContext)
    val cloudSync: CloudSyncRepository by lazy { CloudSyncRepository(appContext) }
    val bookLibrary: com.example.data.books.BookLibraryRepository by lazy { com.example.data.books.BookLibraryRepository(appContext) }

    fun dispose() {
        networkMonitor.unregister()
        tts.release()
    }
}
