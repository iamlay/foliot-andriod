package com.iamlay.folio.core.storage

import android.content.Context
import android.content.SharedPreferences

object FolioPreferences {
    private const val PREF_NAME = "folio_preferences"
    private const val KEY_SEEDED = "folio.hasSeededInitialSampleData.v1"
    private const val KEY_ONBOARDING_COMPLETED = "folio.hasCompletedOnboarding.v1"
    private const val KEY_PRINTER_SOUND = "folio.printerSoundEnabled.v1"
    private const val KEY_CLOUD_SYNC_ENABLED = "folio.cloudSyncEnabled.v1"
    private const val KEY_CLOUD_TREE_URI = "folio.cloudSyncTreeUri.v1"
    private const val KEY_CLOUD_FOLDER_NAME = "folio.cloudSyncFolderName.v1"
    private const val KEY_LAST_BACKUP_MILLIS = "folio.lastBackupDate.v1"
    private const val KEY_LAST_CLOUD_SYNC_MILLIS = "folio.lastCloudSyncDate.v1"
    private const val KEY_PRO_CACHED = "folio.pro.lifetime.cached.v1"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    var hasSeededSampleData: Boolean
        get() = if (::prefs.isInitialized) prefs.getBoolean(KEY_SEEDED, false) else false
        set(value) { if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_SEEDED, value).apply() }

    var hasCompletedOnboarding: Boolean
        get() = if (::prefs.isInitialized) prefs.getBoolean(KEY_ONBOARDING_COMPLETED, false) else false
        set(value) { if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, value).apply() }

    var isPrinterSoundEnabled: Boolean
        get() = if (::prefs.isInitialized) prefs.getBoolean(KEY_PRINTER_SOUND, true) else true
        set(value) { if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_PRINTER_SOUND, value).apply() }

    var isCloudSyncEnabled: Boolean
        get() = if (::prefs.isInitialized) prefs.getBoolean(KEY_CLOUD_SYNC_ENABLED, false) else false
        set(value) { if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_CLOUD_SYNC_ENABLED, value).apply() }

    var cloudTreeUri: String?
        get() = if (::prefs.isInitialized) prefs.getString(KEY_CLOUD_TREE_URI, null) else null
        set(value) { if (::prefs.isInitialized) prefs.edit().putString(KEY_CLOUD_TREE_URI, value).apply() }

    var cloudFolderName: String?
        get() = if (::prefs.isInitialized) prefs.getString(KEY_CLOUD_FOLDER_NAME, null) else null
        set(value) { if (::prefs.isInitialized) prefs.edit().putString(KEY_CLOUD_FOLDER_NAME, value).apply() }

    var lastBackupEpochMillis: Long?
        get() = if (::prefs.isInitialized && prefs.contains(KEY_LAST_BACKUP_MILLIS)) prefs.getLong(KEY_LAST_BACKUP_MILLIS, 0L) else null
        set(value) {
            if (!::prefs.isInitialized) return
            if (value == null) prefs.edit().remove(KEY_LAST_BACKUP_MILLIS).apply()
            else prefs.edit().putLong(KEY_LAST_BACKUP_MILLIS, value).apply()
        }

    var lastCloudSyncEpochMillis: Long?
        get() = if (::prefs.isInitialized && prefs.contains(KEY_LAST_CLOUD_SYNC_MILLIS)) prefs.getLong(KEY_LAST_CLOUD_SYNC_MILLIS, 0L) else null
        set(value) {
            if (!::prefs.isInitialized) return
            if (value == null) prefs.edit().remove(KEY_LAST_CLOUD_SYNC_MILLIS).apply()
            else prefs.edit().putLong(KEY_LAST_CLOUD_SYNC_MILLIS, value).apply()
        }

    var isProCached: Boolean
        get() = if (::prefs.isInitialized) prefs.getBoolean(KEY_PRO_CACHED, false) else false
        set(value) { if (::prefs.isInitialized) prefs.edit().putBoolean(KEY_PRO_CACHED, value).apply() }
}
