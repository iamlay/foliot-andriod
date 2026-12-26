package com.iamlay.folio.core.storage

import android.content.Context
import android.net.Uri
import com.iamlay.folio.BuildConfig
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.CardTheme
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.GiftCardPayload
import com.iamlay.folio.core.models.MovieTicketPayload
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.models.TrainTicketPayload
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.util.UUID

@Serializable
data class FolioBackupArchive(
    val schemaVersion: Int = 1,
    val appVersion: String = BuildConfig.VERSION_NAME,
    val exportedAt: String = Instant.now().toString(),
    val cards: List<FolioCard>
)

data class FolioRestoreReport(
    val insertedCount: Int,
    val updatedCount: Int,
    val totalInArchive: Int
) {
    val summaryText: String
        get() = if (insertedCount == 0 && updatedCount == 0) {
            L10n.fmt("备份中的 %d 张卡片均已在本地存在。", totalInArchive)
        } else {
            L10n.fmt("恢复完成：新增 %d 张，更新 %d 张卡片。", insertedCount, updatedCount)
        }
}

sealed class FolioBackupException(message: String) : Exception(message) {
    class UnreadableFile : FolioBackupException(L10n.tr("无法读取所选备份文件，请检查文件权限后重试。"))
    class InvalidFormat : FolioBackupException(L10n.tr("备份文件格式无效，请选择由 Foliot 导出的 JSON 备份文件。"))
}

object FolioBackupService {
    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun defaultBackupFilename(): String =
        "Foliot-Backup-${TicketDateFormatters.backupFileDate(System.currentTimeMillis())}.json"

    fun encodeArchive(cards: List<FolioCard>): String {
        val archive = FolioBackupArchive(
            schemaVersion = 1,
            appVersion = BuildConfig.VERSION_NAME,
            exportedAt = Instant.now().toString(),
            cards = cards
        )
        return prettyJson.encodeToString(archive)
    }

    fun writeToUri(context: Context, uri: Uri, cards: List<FolioCard>) {
        val jsonString = encodeArchive(cards)
        val out = context.contentResolver.openOutputStream(uri)
            ?: throw FolioBackupException.UnreadableFile()
        out.use { stream ->
            stream.write(jsonString.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
    }

    fun parseCardsFromJson(rawJson: String): List<FolioCard> {
        // 1. Try native Android archive format
        runCatching {
            return prettyJson.decodeFromString<FolioBackupArchive>(rawJson).cards
        }
        // 2. Try plain Android cards array
        runCatching {
            return prettyJson.decodeFromString<List<FolioCard>>(rawJson)
        }
        // 3. Cross-platform fallback: parse iOS Swift Codable FolioBackupArchive JSON!
        runCatching {
            val root = prettyJson.parseToJsonElement(rawJson)
            val cardsArray: JsonArray = when (root) {
                is JsonObject -> root["cards"]?.jsonArray ?: throw FolioBackupException.InvalidFormat()
                is JsonArray -> root
                else -> throw FolioBackupException.InvalidFormat()
            }
            val parsed = cardsArray.mapNotNull { parseIosCompatibleCard(it.jsonObject) }
            if (parsed.isNotEmpty() || cardsArray.isEmpty()) {
                return parsed
            }
        }
        throw FolioBackupException.InvalidFormat()
    }

    suspend fun restoreFromUri(
        context: Context,
        uri: Uri,
        repository: FolioCardRepository
    ): FolioRestoreReport {
        val raw = try {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        } catch (_: Exception) {
            null
        } ?: throw FolioBackupException.UnreadableFile()

        val cards = parseCardsFromJson(raw)
        return repository.mergeCards(cards)
    }

    private fun parseIosCompatibleCard(obj: JsonObject): FolioCard? {
        val id = obj.str("id") ?: UUID.randomUUID().toString()
        val category = CardCategory.fromRaw(obj.str("category")) ?: return null
        val title = obj.str("title") ?: ""
        val subtitle = obj.str("subtitle") ?: ""
        val status = CardStatus.fromRaw(obj.str("status")) ?: CardStatus.ACTIVE
        val theme = CardTheme.fromRaw(obj.str("theme")) ?: CardTheme.defaultFor(category)
        val issuedMillis = obj.epochMillis("issuedDate", "issuedDateEpochMillis") ?: System.currentTimeMillis()
        val redeemedMillis = obj.epochMillis("redeemedDate", "redeemedDateEpochMillis")
        val isFavorite = obj.bool("isFavorite") ?: false
        val notes = obj.str("notes") ?: ""
        val deletedMillis = obj.epochMillis("deletedAt", "deletedAtEpochMillis")

        val payloadObj = obj["payload"]?.jsonObject ?: return null
        val payload = parseIosPayload(payloadObj) ?: return null

        return FolioCard(
            id = id,
            category = category,
            title = title,
            subtitle = subtitle,
            status = status,
            theme = theme,
            issuedDateEpochMillis = issuedMillis,
            redeemedDateEpochMillis = redeemedMillis,
            isFavorite = isFavorite,
            notes = notes,
            payload = payload,
            deletedAtEpochMillis = deletedMillis
        )
    }

    private fun parseIosPayload(payloadObj: JsonObject): CardPayload? {
        // Swift Codable encodes enum associated values as {"giftCard": {"_0": {...}}}
        val giftWrapper = payloadObj["giftCard"]?.jsonObject
        if (giftWrapper != null) {
            val inner = giftWrapper["_0"]?.jsonObject ?: giftWrapper
            return CardPayload.GiftCard(
                GiftCardPayload(
                    brandName = inner.str("brandName") ?: "Apple",
                    amount = inner.dbl("amount") ?: 0.0,
                    remainingAmount = inner.dbl("remainingAmount") ?: 0.0,
                    currencyCode = inner.str("currencyCode") ?: "CNY",
                    regionLabel = inner.str("regionLabel") ?: "中国大陆",
                    redeemCode = inner.str("redeemCode") ?: "",
                    purchaseChannel = inner.str("purchaseChannel") ?: "",
                    purchaseDateEpochMillis = inner.epochMillis("purchaseDate", "purchaseDateEpochMillis") ?: System.currentTimeMillis()
                )
            )
        }
        val trainWrapper = payloadObj["trainTicket"]?.jsonObject
        if (trainWrapper != null) {
            val inner = trainWrapper["_0"]?.jsonObject ?: trainWrapper
            return CardPayload.TrainTicket(
                TrainTicketPayload(
                    passengerName = inner.str("passengerName") ?: "",
                    trainNumber = inner.str("trainNumber") ?: "",
                    departureStation = inner.str("departureStation") ?: "",
                    departureCode = inner.str("departureCode") ?: "",
                    arrivalStation = inner.str("arrivalStation") ?: "",
                    arrivalCode = inner.str("arrivalCode") ?: "",
                    departureTimeEpochMillis = inner.epochMillis("departureTime", "departureTimeEpochMillis") ?: System.currentTimeMillis(),
                    arrivalTimeEpochMillis = inner.epochMillis("arrivalTime", "arrivalTimeEpochMillis") ?: System.currentTimeMillis(),
                    carriage = inner.str("carriage") ?: "",
                    seatNumber = inner.str("seatNumber") ?: "",
                    seatClass = inner.str("seatClass") ?: "二等座",
                    gate = inner.str("gate") ?: "",
                    price = inner.dbl("price") ?: 0.0,
                    orderNumber = inner.str("orderNumber") ?: "",
                    hasPostmark = inner.bool("hasPostmark") ?: false
                )
            )
        }
        val movieWrapper = payloadObj["movieTicket"]?.jsonObject
        if (movieWrapper != null) {
            val inner = movieWrapper["_0"]?.jsonObject ?: movieWrapper
            return CardPayload.MovieTicket(
                MovieTicketPayload(
                    movieTitle = inner.str("movieTitle") ?: "",
                    originalTitle = inner.str("originalTitle") ?: "",
                    cinemaName = inner.str("cinemaName") ?: "",
                    hallName = inner.str("hallName") ?: "",
                    seatLabel = inner.str("seatLabel") ?: "",
                    showtimeEpochMillis = inner.epochMillis("showtime", "showtimeEpochMillis") ?: System.currentTimeMillis(),
                    formatLabel = inner.str("formatLabel") ?: "2D",
                    price = inner.dbl("price") ?: 0.0,
                    currencyCode = inner.str("currencyCode") ?: "CNY",
                    channel = inner.str("channel") ?: "",
                    ticketCode = inner.str("ticketCode") ?: "",
                    hasWatchedStamp = inner.bool("hasWatchedStamp") ?: false,
                    isStubTorn = inner.bool("isStubTorn") ?: false,
                    rating = inner.intVal("rating") ?: 0
                )
            )
        }
        return null
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.dbl(key: String): Double? = (this[key] as? JsonPrimitive)?.doubleOrNull
    private fun JsonObject.intVal(key: String): Int? = (this[key] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.bool(key: String): Boolean? = (this[key] as? JsonPrimitive)?.booleanOrNull
    private fun JsonObject.epochMillis(isoKey: String, millisKey: String): Long? {
        (this[millisKey] as? JsonPrimitive)?.longOrNull?.let { return it }
        val elem: JsonElement = this[isoKey] ?: return null
        val prim = elem as? JsonPrimitive ?: return null
        prim.longOrNull?.let { return it }
        prim.doubleOrNull?.let { appleSeconds ->
            // Swift default JSONEncoder uses seconds since 2001-01-01 if not ISO-8601
            return ((appleSeconds + 978307200.0) * 1000.0).toLong()
        }
        val text = prim.contentOrNull ?: return null
        return runCatching { Instant.parse(text).toEpochMilli() }.getOrNull()
    }
}
