package com.iamlay.folio.core.storage

import android.app.backup.BackupManager
import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.CardTheme
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.SampleData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap

private val storageJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Entity(tableName = "folio_cards")
data class FolioCardEntity(
    @PrimaryKey val id: String,
    val categoryRaw: String,
    val title: String,
    val subtitle: String,
    val statusRaw: String,
    val themeRaw: String,
    val issuedDateEpochMillis: Long,
    val redeemedDateEpochMillis: Long?,
    val isFavorite: Boolean,
    val notes: String,
    val payloadJson: String,
    val deletedAtEpochMillis: Long?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
) {
    fun toDomain(): FolioCard? {
        val category = CardCategory.fromRaw(categoryRaw) ?: return null
        val status = CardStatus.fromRaw(statusRaw) ?: return null
        val theme = CardTheme.fromRaw(themeRaw) ?: return null
        val payload = PayloadDecodeCache.decode(payloadJson) ?: return null

        return FolioCard(
            id = id,
            category = category,
            title = title,
            subtitle = subtitle,
            status = status,
            theme = theme,
            issuedDateEpochMillis = issuedDateEpochMillis,
            redeemedDateEpochMillis = redeemedDateEpochMillis,
            isFavorite = isFavorite,
            notes = notes,
            payload = payload,
            deletedAtEpochMillis = deletedAtEpochMillis
        )
    }

    companion object {
        fun fromDomain(
            card: FolioCard,
            createdAt: Long = System.currentTimeMillis(),
            updatedAt: Long = System.currentTimeMillis()
        ): FolioCardEntity {
            val encoded = storageJson.encodeToString(CardPayload.serializer(), card.payload)
            PayloadDecodeCache.store(encoded, card.payload)
            return FolioCardEntity(
                id = card.id,
                categoryRaw = card.category.rawValue,
                title = card.title,
                subtitle = card.subtitle,
                statusRaw = card.status.rawValue,
                themeRaw = card.theme.rawValue,
                issuedDateEpochMillis = card.issuedDateEpochMillis,
                redeemedDateEpochMillis = card.redeemedDateEpochMillis,
                isFavorite = card.isFavorite,
                notes = card.notes,
                payloadJson = encoded,
                deletedAtEpochMillis = card.deletedAtEpochMillis,
                createdAtEpochMillis = createdAt,
                updatedAtEpochMillis = updatedAt
            )
        }
    }
}

private object PayloadDecodeCache {
    private val cache = ConcurrentHashMap<String, CardPayload>()

    fun decode(json: String): CardPayload? {
        cache[json]?.let { return it }
        val decoded = runCatching {
            storageJson.decodeFromString(CardPayload.serializer(), json)
        }.getOrNull() ?: return null
        store(json, decoded)
        return decoded
    }

    fun store(json: String, payload: CardPayload) {
        if (cache.size > 256) cache.clear()
        cache[json] = payload
    }
}

@Dao
interface FolioCardDao {
    @Query("SELECT * FROM folio_cards ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<FolioCardEntity>>

    @Query("SELECT * FROM folio_cards ORDER BY createdAtEpochMillis DESC")
    suspend fun getAll(): List<FolioCardEntity>

    @Query("SELECT * FROM folio_cards WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FolioCardEntity?

    @Query("SELECT COUNT(*) FROM folio_cards")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FolioCardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<FolioCardEntity>)

    @Query("DELETE FROM folio_cards WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM folio_cards WHERE deletedAtEpochMillis IS NOT NULL")
    suspend fun deleteAllTrashed()

    @Query("DELETE FROM folio_cards WHERE deletedAtEpochMillis IS NOT NULL AND deletedAtEpochMillis <= :cutoffMillis")
    suspend fun purgeExpiredTrash(cutoffMillis: Long)
}

@Database(entities = [FolioCardEntity::class], version = 1, exportSchema = false)
abstract class FolioDatabase : RoomDatabase() {
    abstract fun cardDao(): FolioCardDao

    companion object {
        @Volatile
        private var INSTANCE: FolioDatabase? = null

        fun getInstance(context: Context): FolioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FolioDatabase::class.java,
                    "folio_cards.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}

class FolioCardRepository(
    private val context: Context,
    private val dao: FolioCardDao
) {
    companion object {
        const val TRASH_RETENTION_DAYS = 30
    }

    val allEntities: Flow<List<FolioCardEntity>> = dao.observeAll()

    val activeCards: Flow<List<FolioCard>> = allEntities.map { list ->
        list.filter { it.deletedAtEpochMillis == null }
            .mapNotNull { it.toDomain() }
            .distinctBy { it.id }
    }

    val trashedCards: Flow<List<FolioCard>> = allEntities.map { list ->
        list.filter { it.deletedAtEpochMillis != null }
            .sortedByDescending { it.deletedAtEpochMillis ?: Long.MIN_VALUE }
            .mapNotNull { it.toDomain() }
            .distinctBy { it.id }
    }

    suspend fun initializeStore() = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - TRASH_RETENTION_DAYS * 86_400_000L
        dao.purgeExpiredTrash(cutoff)

        if (!FolioPreferences.hasSeededSampleData) {
            if (dao.count() == 0) {
                val now = System.currentTimeMillis()
                val sampleEntities = SampleData.cards(now).mapIndexed { index, card ->
                    FolioCardEntity.fromDomain(
                        card = card,
                        createdAt = now - index * 1000L,
                        updatedAt = now
                    )
                }
                dao.upsertAll(sampleEntities)
            }
            FolioPreferences.hasSeededSampleData = true
        }
        syncWidgetsNow()
    }

    suspend fun getAllCards(): List<FolioCard> = withContext(Dispatchers.IO) {
        dao.getAll().mapNotNull { it.toDomain() }.distinctBy { it.id }
    }

    suspend fun createCard(card: FolioCard) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.upsert(FolioCardEntity.fromDomain(card, createdAt = now, updatedAt = now))
        onDataMutated()
    }

    suspend fun updateCard(card: FolioCard) = withContext(Dispatchers.IO) {
        val existing = dao.getById(card.id)
        val createdAt = existing?.createdAtEpochMillis ?: System.currentTimeMillis()
        dao.upsert(FolioCardEntity.fromDomain(card, createdAt = createdAt, updatedAt = System.currentTimeMillis()))
        onDataMutated()
    }

    suspend fun moveToTrash(card: FolioCard) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = dao.getById(card.id)
        val updated = card.copy(deletedAtEpochMillis = now)
        dao.upsert(
            FolioCardEntity.fromDomain(
                card = updated,
                createdAt = existing?.createdAtEpochMillis ?: now,
                updatedAt = now
            )
        )
        onDataMutated()
    }

    suspend fun restoreCard(card: FolioCard) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = dao.getById(card.id)
        val restored = card.copy(deletedAtEpochMillis = null)
        dao.upsert(
            FolioCardEntity.fromDomain(
                card = restored,
                createdAt = existing?.createdAtEpochMillis ?: now,
                updatedAt = now
            )
        )
        onDataMutated()
    }

    suspend fun permanentDelete(card: FolioCard) = withContext(Dispatchers.IO) {
        dao.deleteById(card.id)
        onDataMutated()
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        dao.deleteAllTrashed()
        onDataMutated()
    }

    suspend fun mergeCards(incomingCards: List<FolioCard>): FolioRestoreReport = withContext(Dispatchers.IO) {
        val existingMap = dao.getAll().associateBy { it.id }
        var inserted = 0
        var updated = 0
        val now = System.currentTimeMillis()

        val entitiesToSave = incomingCards.map { card ->
            val existing = existingMap[card.id]
            if (existing != null) {
                updated++
                FolioCardEntity.fromDomain(card, createdAt = existing.createdAtEpochMillis, updatedAt = now)
            } else {
                inserted++
                FolioCardEntity.fromDomain(card, createdAt = now, updatedAt = now)
            }
        }
        if (entitiesToSave.isNotEmpty()) {
            dao.upsertAll(entitiesToSave)
            onDataMutated()
        }
        FolioRestoreReport(
            insertedCount = inserted,
            updatedCount = updated,
            totalInArchive = incomingCards.size
        )
    }

    suspend fun syncWidgetsNow() = withContext(Dispatchers.IO) {
        val active = dao.getAll()
            .filter { it.deletedAtEpochMillis == null }
            .mapNotNull { it.toDomain() }
            .distinctBy { it.id }
        FolioWidgetSyncBridge.sync(context, active)
    }

    private suspend fun onDataMutated() {
        syncWidgetsNow()
        runCatching { BackupManager(context).dataChanged() }
        FolioCloudSyncManager.scheduleBackgroundSyncIfEnabled(context)
    }
}
