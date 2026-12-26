package com.iamlay.folio.features.footprint

import androidx.compose.ui.graphics.Color
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.models.TrainTicketPayload
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

data class TrainTripRecord(
    val id: String,
    val card: FolioCard,
    val payload: TrainTicketPayload
) {
    val year: Int get() = TicketDateFormatters.yearOf(payload.departureTimeEpochMillis)

    val yearMonthKey: String
        get() = Instant.ofEpochMilli(payload.departureTimeEpochMillis)
            .atZone(ZoneId.systemDefault())
            .format(yearMonthFmt)

    val departureCity: String get() = RailwayCityNormalizer.cityName(payload.departureStation)
    val arrivalCity: String get() = RailwayCityNormalizer.cityName(payload.arrivalStation)

    val trainTypeLabel: String
        get() = when (payload.trainNumber.uppercase(Locale.ROOT).firstOrNull()) {
            'G' -> L10n.tr("高铁")
            'D', 'C' -> L10n.tr("动车/城际")
            'Z' -> L10n.tr("直达")
            'T' -> L10n.tr("特快")
            'K' -> L10n.tr("快速")
            null -> L10n.tr("其他")
            else -> L10n.tr("普速/其他")
        }

    companion object {
        private val yearMonthFmt = DateTimeFormatter.ofPattern("yyyy年 M月", Locale.CHINA)
    }
}

enum class PostmarkInkStyle {
    VERMILION,
    PRUSSIAN_BLUE,
    PINE_INK,
    OCHRE_GOLD;

    val color: Color
        get() = when (this) {
            VERMILION -> Color(0.78f, 0.25f, 0.26f)
            PRUSSIAN_BLUE -> Color(0.20f, 0.44f, 0.68f)
            PINE_INK -> Color(0.22f, 0.52f, 0.44f)
            OCHRE_GOLD -> Color(0.76f, 0.54f, 0.22f)
        }

    companion object {
        fun deterministic(text: String): PostmarkInkStyle {
            var hash = 0
            for (ch in text) {
                hash = hash * 31 + ch.code
            }
            val all = entries
            return all[abs(hash) % all.size]
        }
    }
}

data class PostmarkStampItem(
    val id: String,
    val station: String,
    val city: String,
    val latestDateText: String,
    val visitCount: Int,
    val latestTrip: TrainTripRecord,
    val inkStyle: PostmarkInkStyle,
    val tiltDegrees: Float
)

data class CityVisitSummary(
    val id: String,
    val city: String,
    val visitCount: Int,
    val stations: List<String>
)

data class TrainTypeSummary(
    val id: String,
    val label: String,
    val count: Int,
    val ratio: Double
)

data class MonthlyTripGroup(
    val id: String,
    val title: String,
    val trips: List<TrainTripRecord>
)

data class RailwayFootprintStats(
    val selectedYear: Int?,
    val availableYears: List<Int>,
    val trips: List<TrainTripRecord>,
    val postmarks: List<PostmarkStampItem>,
    val unstampedTrips: List<TrainTripRecord>,
    val citySummaries: List<CityVisitSummary>,
    val stationCount: Int,
    val totalSpend: Double,
    val trainTypeSummaries: List<TrainTypeSummary>,
    val monthlyGroups: List<MonthlyTripGroup>
) {
    val tripCount: Int get() = trips.size
    val cityCount: Int get() = citySummaries.size
    val postmarkCount: Int get() = postmarks.size

    val formattedTotalSpend: String
        get() = if (totalSpend == floor(totalSpend)) {
            String.format(Locale.US, "¥%.0f", totalSpend)
        } else {
            String.format(Locale.US, "¥%.1f", totalSpend)
        }

    val scopeTitle: String
        get() = if (selectedYear != null) {
            L10n.fmt("%d 年度铁路足迹", selectedYear)
        } else {
            L10n.tr("全部铁路足迹")
        }

    companion object {
        fun build(cards: List<FolioCard>, selectedYear: Int?): RailwayFootprintStats {
            val allTrips = cards.mapNotNull { card ->
                val payload = (card.payload as? CardPayload.TrainTicket)?.value ?: return@mapNotNull null
                TrainTripRecord(id = card.id, card = card, payload = payload)
            }.sortedByDescending { it.payload.departureTimeEpochMillis }

            val years = allTrips.map { it.year }.distinct().sortedDescending()
            val filteredTrips = if (selectedYear != null) {
                allTrips.filter { it.year == selectedYear }
            } else {
                allTrips
            }

            val stationSet = mutableSetOf<String>()
            val cityCounts = mutableMapOf<String, Int>()
            val cityStations = mutableMapOf<String, MutableSet<String>>()

            for (trip in filteredTrips) {
                val depStation = trip.payload.departureStation.trim()
                val arrStation = trip.payload.arrivalStation.trim()
                if (depStation.isNotEmpty()) {
                    stationSet.add(depStation)
                    val depCity = trip.departureCity
                    cityCounts[depCity] = (cityCounts[depCity] ?: 0) + 1
                    cityStations.getOrPut(depCity) { mutableSetOf() }.add(depStation)
                }
                if (arrStation.isNotEmpty()) {
                    stationSet.add(arrStation)
                    val arrCity = trip.arrivalCity
                    cityCounts[arrCity] = (cityCounts[arrCity] ?: 0) + 1
                    cityStations.getOrPut(arrCity) { mutableSetOf() }.add(arrStation)
                }
            }

            val citySummaries = cityCounts.map { (city, count) ->
                CityVisitSummary(
                    id = city,
                    city = city,
                    visitCount = count,
                    stations = (cityStations[city] ?: emptySet()).sorted()
                )
            }.sortedWith(compareByDescending<CityVisitSummary> { it.visitCount }.thenBy { it.city })

            val stampedByStation = mutableMapOf<String, MutableList<TrainTripRecord>>()
            val unstamped = mutableListOf<TrainTripRecord>()

            for (trip in filteredTrips) {
                if (trip.payload.hasPostmark) {
                    val safeKey = trip.payload.arrivalStation.trim().ifEmpty { "纪念站" }
                    stampedByStation.getOrPut(safeKey) { mutableListOf() }.add(trip)
                } else {
                    unstamped.add(trip)
                }
            }

            val postmarks = stampedByStation.mapNotNull { (station, records) ->
                val latest = records.maxByOrNull { it.payload.departureTimeEpochMillis } ?: return@mapNotNull null
                var hash = 0
                for (ch in station) hash = hash * 17 + ch.code
                val tilt = ((abs(hash) % 15) - 7).toFloat()
                PostmarkStampItem(
                    id = station,
                    station = station,
                    city = RailwayCityNormalizer.cityName(station),
                    latestDateText = latest.payload.formattedPostmarkDate,
                    visitCount = records.size,
                    latestTrip = latest,
                    inkStyle = PostmarkInkStyle.deterministic(station),
                    tiltDegrees = tilt
                )
            }.sortedByDescending { it.latestTrip.payload.departureTimeEpochMillis }

            val totalSpend = filteredTrips.sumOf { it.payload.price }

            val typeCounts = mutableMapOf<String, Int>()
            for (trip in filteredTrips) {
                typeCounts[trip.trainTypeLabel] = (typeCounts[trip.trainTypeLabel] ?: 0) + 1
            }
            val denom = maxOf(1, filteredTrips.size).toDouble()
            val trainTypeSummaries = typeCounts.map { (label, count) ->
                TrainTypeSummary(id = label, label = label, count = count, ratio = count / denom)
            }.sortedByDescending { it.count }

            val grouped = linkedMapOf<String, MutableList<TrainTripRecord>>()
            for (trip in filteredTrips) {
                grouped.getOrPut(trip.yearMonthKey) { mutableListOf() }.add(trip)
            }
            val monthlyGroups = grouped.map { (key, list) ->
                MonthlyTripGroup(id = key, title = key, trips = list)
            }

            return RailwayFootprintStats(
                selectedYear = selectedYear,
                availableYears = years,
                trips = filteredTrips,
                postmarks = postmarks,
                unstampedTrips = unstamped,
                citySummaries = citySummaries,
                stationCount = stationSet.size,
                totalSpend = totalSpend,
                trainTypeSummaries = trainTypeSummaries,
                monthlyGroups = monthlyGroups
            )
        }
    }
}

object RailwayCityNormalizer {
    private val compoundSuffixes = listOf(
        "虹桥", "丰台", "朝阳", "大兴", "清河", "松江南", "浦东", "白云", "天河",
        "龙华", "光明城", "坪山", "滨海", "新塘", "机场", "高铁"
    )
    private val directionalSuffixes = listOf("东", "西", "南", "北", "中")

    fun cityName(rawStation: String): String {
        var name = rawStation.trim()
        if (name.endsWith("站") && name.length > 2) {
            name = name.dropLast(1)
        }
        for (suffix in compoundSuffixes) {
            if (name.endsWith(suffix) && name.length > suffix.length + 1) {
                return name.dropLast(suffix.length)
            }
        }
        for (dir in directionalSuffixes) {
            if (name.endsWith(dir) && name.length > 2) {
                val candidate = name.dropLast(dir.length)
                if (candidate.length >= 2) {
                    return candidate
                }
            }
        }
        return name
    }
}
