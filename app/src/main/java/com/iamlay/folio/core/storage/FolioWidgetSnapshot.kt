package com.iamlay.folio.core.storage

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.CardTheme
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.GiftCardCurrencyOption
import com.iamlay.folio.core.models.formatPlainNumber
import com.iamlay.folio.widgets.FolioGiftCardWidgetProvider
import com.iamlay.folio.widgets.FolioTrainTicketWidgetProvider
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale

@Serializable
data class WidgetGiftCardBalance(
    val currencyCode: String,
    val symbol: String,
    val formattedTotal: String,
    val cardCount: Int
)

@Serializable
data class WidgetGiftCardItem(
    val id: String,
    val brandName: String,
    val regionLabel: String,
    val formattedRemaining: String,
    val maskedCode: String,
    val themeRawValue: String
)

@Serializable
data class WidgetTrainTicketItem(
    val id: String,
    val trainNumber: String,
    val departureStation: String,
    val arrivalStation: String,
    val departureTimeEpochMillis: Long,
    val seatSummary: String,
    val seatClass: String,
    val formattedPrice: String,
    val orderNumber: String,
    val hasPostmark: Boolean,
    val isSunsetTheme: Boolean,
    val isUpcoming: Boolean
)

@Serializable
data class FolioWidgetSnapshot(
    val updatedAtEpochMillis: Long,
    val activeGiftCardCount: Int,
    val giftCardBalances: List<WidgetGiftCardBalance>,
    val featuredGiftCards: List<WidgetGiftCardItem>,
    val featuredTickets: List<WidgetTrainTicketItem>,
    val totalTicketCount: Int,
    val postmarkCount: Int
) {
    companion object {
        fun placeholder(): FolioWidgetSnapshot {
            val now = System.currentTimeMillis()
            return FolioWidgetSnapshot(
                updatedAtEpochMillis = now,
                activeGiftCardCount = 2,
                giftCardBalances = listOf(
                    WidgetGiftCardBalance("CNY", "¥", "¥500", 1),
                    WidgetGiftCardBalance("USD", "$", "$50", 1)
                ),
                featuredGiftCards = listOf(
                    WidgetGiftCardItem("1", "Apple 礼品卡", "中国大陆", "¥500", "•••• 8F2A", "auroraMist"),
                    WidgetGiftCardItem("2", "Google Play", "United States", "$50", "•••• K93M", "graphiteGlass")
                ),
                featuredTickets = listOf(
                    WidgetTrainTicketItem(
                        id = "1",
                        trainNumber = "G12",
                        departureStation = "上海虹桥",
                        arrivalStation = "北京南",
                        departureTimeEpochMillis = now + 26 * 3_600_000L,
                        seatSummary = "05车06F号",
                        seatClass = "二等座",
                        formattedPrice = "¥662",
                        orderNumber = "E618798262",
                        hasPostmark = true,
                        isSunsetTheme = false,
                        isUpcoming = true
                    )
                ),
                totalTicketCount = 2,
                postmarkCount = 1
            )
        }
    }
}

object FolioWidgetStore {
    private const val FILE_NAME = "widget_snapshot.json"
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun save(context: Context, snapshot: FolioWidgetSnapshot) {
        runCatching {
            val file = File(context.applicationContext.filesDir, FILE_NAME)
            file.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
        }
        notifyWidgets(context)
    }

    fun load(context: Context): FolioWidgetSnapshot? = runCatching {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return null
        json.decodeFromString<FolioWidgetSnapshot>(file.readText(Charsets.UTF_8))
    }.getOrNull()

    private fun notifyWidgets(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val giftIds = manager.getAppWidgetIds(ComponentName(appCtx, FolioGiftCardWidgetProvider::class.java))
            if (giftIds.isNotEmpty()) {
                FolioGiftCardWidgetProvider.updateAll(appCtx, manager, giftIds)
            }
            val trainIds = manager.getAppWidgetIds(ComponentName(appCtx, FolioTrainTicketWidgetProvider::class.java))
            if (trainIds.isNotEmpty()) {
                FolioTrainTicketWidgetProvider.updateAll(appCtx, manager, trainIds)
            }
        }
    }
}

object FolioWidgetSyncBridge {
    fun sync(context: Context, cards: List<FolioCard>) {
        val now = System.currentTimeMillis()
        val totalsByCurrency = mutableMapOf<String, Double>()
        val countsByCurrency = mutableMapOf<String, Int>()
        val activeGiftCards = mutableListOf<WidgetGiftCardItem>()

        for (card in cards) {
            if (card.status != CardStatus.ACTIVE) continue
            val payload = (card.payload as? CardPayload.GiftCard)?.value ?: continue
            val code = payload.currencyCode.uppercase(Locale.ROOT)
            totalsByCurrency[code] = (totalsByCurrency[code] ?: 0.0) + payload.remainingAmount
            countsByCurrency[code] = (countsByCurrency[code] ?: 0) + 1

            val suffix = payload.redeemCode.takeLast(4)
            activeGiftCards.add(
                WidgetGiftCardItem(
                    id = card.id,
                    brandName = payload.brandName,
                    regionLabel = payload.regionLabel,
                    formattedRemaining = payload.formattedRemaining,
                    maskedCode = if (suffix.isEmpty()) "••••" else "•••• $suffix",
                    themeRawValue = card.theme.rawValue
                )
            )
        }

        val orderedCodes = GiftCardCurrencyOption.all.map { it.code }
        val sortedKeys = totalsByCurrency.keys.sortedBy { key ->
            orderedCodes.indexOf(key).let { if (it < 0) Int.MAX_VALUE else it }
        }
        val balanceSnapshots = sortedKeys.map { code ->
            val symbol = GiftCardCurrencyOption.symbol(code)
            val total = totalsByCurrency[code] ?: 0.0
            WidgetGiftCardBalance(
                currencyCode = code,
                symbol = symbol,
                formattedTotal = "$symbol${formatPlainNumber(total)}",
                cardCount = countsByCurrency[code] ?: 0
            )
        }

        val upcomingTickets = mutableListOf<WidgetTrainTicketItem>()
        val pastTickets = mutableListOf<WidgetTrainTicketItem>()
        var postmarkCount = 0

        for (card in cards) {
            val payload = (card.payload as? CardPayload.TrainTicket)?.value ?: continue
            if (payload.hasPostmark) postmarkCount++
            val isUpcoming = payload.departureTimeEpochMillis > now && card.status == CardStatus.ACTIVE
            val item = WidgetTrainTicketItem(
                id = card.id,
                trainNumber = payload.trainNumber,
                departureStation = payload.departureStation,
                arrivalStation = payload.arrivalStation,
                departureTimeEpochMillis = payload.departureTimeEpochMillis,
                seatSummary = "${payload.carriage}${payload.seatNumber}",
                seatClass = payload.seatClass,
                formattedPrice = payload.formattedPrice,
                orderNumber = payload.orderNumber,
                hasPostmark = payload.hasPostmark,
                isSunsetTheme = card.theme == CardTheme.RAILWAY_SUNSET,
                isUpcoming = isUpcoming
            )
            if (isUpcoming) upcomingTickets.add(item) else pastTickets.add(item)
        }

        upcomingTickets.sortBy { it.departureTimeEpochMillis }
        pastTickets.sortByDescending { it.departureTimeEpochMillis }
        val featuredTickets = (upcomingTickets + pastTickets).take(5)

        val snapshot = FolioWidgetSnapshot(
            updatedAtEpochMillis = now,
            activeGiftCardCount = activeGiftCards.size,
            giftCardBalances = balanceSnapshots,
            featuredGiftCards = activeGiftCards.take(3),
            featuredTickets = featuredTickets,
            totalTicketCount = upcomingTickets.size + pastTickets.size,
            postmarkCount = postmarkCount
        )
        FolioWidgetStore.save(context, snapshot)
    }
}
