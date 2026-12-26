package com.iamlay.folio.core.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.store.FolioStoreManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

data class CloudSyncResult(
    val insertedCount: Int,
    val updatedCount: Int,
    val uploadedTotal: Int
) {
    val summaryText: String
        get() = L10n.fmt("同步完成：新增 %d 张，更新 %d 张，已回写云端", insertedCount, updatedCount)
}

/**
 * Android-native private cloud sync replacing Apple CloudKit:
 * 1. Android Auto Backup automatically backs up Room DB + preferences encrypted to the user's Google Account.
 * 2. Private Cloud Folder Sync via Android Storage Access Framework (ACTION_OPEN_DOCUMENT_TREE)
 *    persists read/write access to any user-selected cloud folder (Google Drive, OneDrive, Nextcloud,
 *    or local synced cloud drive) with automatic WorkManager background merging and zero third-party servers.
 */
object FolioCloudSyncManager {
    private const val SYNC_FILE_NAME = "Foliot-CloudSync.json"
    private const val UNIQUE_WORK_NAME = "folio_cloud_sync_work"

    val isCloudSyncConnected: Boolean
        get() = FolioPreferences.isCloudSyncEnabled && !FolioPreferences.cloudTreeUri.isNullOrBlank()

    fun bindCloudFolder(context: Context, treeUri: Uri): String {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        val displayName = doc?.name ?: treeUri.lastPathSegment ?: "Cloud Drive"
        FolioPreferences.cloudTreeUri = treeUri.toString()
        FolioPreferences.cloudFolderName = displayName
        return displayName
    }

    fun unbindCloudFolder() {
        FolioPreferences.cloudTreeUri = null
        FolioPreferences.cloudFolderName = null
        FolioPreferences.isCloudSyncEnabled = false
    }

    fun scheduleBackgroundSyncIfEnabled(context: Context) {
        if (!FolioStoreManager.isProUnlocked) return
        if (!isCloudSyncConnected) return
        val request = OneTimeWorkRequestBuilder<FolioCloudSyncWorker>()
            .setInitialDelay(3, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    suspend fun syncNow(
        context: Context,
        repository: FolioCardRepository
    ): Result<CloudSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val uriStr = FolioPreferences.cloudTreeUri
                ?: throw IllegalStateException(L10n.tr("尚未绑定云盘同步目录，点下方选择 Google Drive 或系统云盘文件夹"))
            val treeUri = Uri.parse(uriStr)
            val rootDir = DocumentFile.fromTreeUri(context, treeUri)
                ?: throw IllegalStateException(L10n.tr("无法访问已绑定的云盘目录，请重新绑定。"))
            if (!rootDir.canRead() || !rootDir.canWrite()) {
                throw IllegalStateException(L10n.tr("云盘目录权限已失效，请重新选择目录授权。"))
            }

            // 1. Pull remote archive if it exists and merge into local Room DB
            var inserted = 0
            var updated = 0
            val existingFile = rootDir.findFile(SYNC_FILE_NAME)
            if (existingFile != null && existingFile.exists()) {
                val remoteRaw = context.contentResolver.openInputStream(existingFile.uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                if (!remoteRaw.isNullOrBlank()) {
                    val remoteCards = FolioBackupService.parseCardsFromJson(remoteRaw)
                    val localMap = repository.getAllCards().associateBy { it.id }
                    val newOrChanged = remoteCards.filter { remote ->
                        val local = localMap[remote.id]
                        local == null || local != remote
                    }
                    if (newOrChanged.isNotEmpty()) {
                        val report = repository.mergeCards(newOrChanged)
                        inserted = report.insertedCount
                        updated = report.updatedCount
                    }
                }
            }

            // 2. Push unified merged deck back to cloud file
            val mergedCards = repository.getAllCards()
            val targetFile = existingFile ?: rootDir.createFile("application/json", SYNC_FILE_NAME)
                ?: throw IllegalStateException(L10n.tr("无法在云盘目录创建同步文件。"))

            FolioBackupService.writeToUri(context, targetFile.uri, mergedCards)
            FolioPreferences.lastCloudSyncEpochMillis = System.currentTimeMillis()

            CloudSyncResult(
                insertedCount = inserted,
                updatedCount = updated,
                uploadedTotal = mergedCards.size
            )
        }
    }
}

class FolioCloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (!FolioCloudSyncManager.isCloudSyncConnected) return Result.success()
        val db = FolioDatabase.getInstance(applicationContext)
        val repo = FolioCardRepository(applicationContext, db.cardDao())
        val syncResult = FolioCloudSyncManager.syncNow(applicationContext, repo)
        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }
}
