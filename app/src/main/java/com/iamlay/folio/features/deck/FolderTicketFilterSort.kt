package com.iamlay.folio.features.deck

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.theme.FolioThemePalette
import com.iamlay.folio.core.theme.folioPalette
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

enum class FolderSortField {
    DATE, PRICE;

    val shortLabel: String get() = if (this == DATE) L10n.tr("时间") else L10n.tr("票价")
    val alternateLabel: String get() = if (this == DATE) L10n.tr("切票价") else L10n.tr("切时间")
}

enum class FolderSortOrder {
    DESCENDING, ASCENDING;

    val displayName: String get() = if (this == DESCENDING) L10n.tr("倒序") else L10n.tr("正序")
    fun toggled(): FolderSortOrder = if (this == DESCENDING) ASCENDING else DESCENDING
}

enum class StampFilterOption {
    STAMPED, UNSTAMPED;

    val displayName: String get() = if (this == STAMPED) L10n.tr("已盖印章") else L10n.tr("未盖印章")
}

enum class TrainTypeFilterOption {
    HIGH_SPEED, EMU, REGULAR;

    val displayName: String
        get() = when (this) {
            HIGH_SPEED -> L10n.tr("G 高铁")
            EMU -> L10n.tr("D/C 动车")
            REGULAR -> L10n.tr("Z/T/K 普速")
        }

    companion object {
        fun classify(trainNumber: String): TrainTypeFilterOption =
            when (trainNumber.trim().uppercase(Locale.ROOT).firstOrNull()) {
                'G' -> HIGH_SPEED
                'D', 'C', 'S' -> EMU
                else -> REGULAR
            }
    }
}

enum class MovieFormatFilterOption {
    IMAX, PREMIUM, STANDARD_3D, STANDARD_2D;

    val displayName: String
        get() = when (this) {
            IMAX -> "IMAX"
            PREMIUM -> L10n.tr("CINITY / 杜比")
            STANDARD_3D -> "3D"
            STANDARD_2D -> "2D"
        }

    companion object {
        fun classify(formatLabel: String): MovieFormatFilterOption {
            val upper = formatLabel.uppercase(Locale.ROOT)
            if (upper.contains("IMAX")) return IMAX
            if (upper.contains("CINITY") || formatLabel.contains("杜比") || upper.contains("DOLBY") || upper.contains("4DX") || upper.contains("SCREENX")) {
                return PREMIUM
            }
            if (upper.contains("3D")) return STANDARD_3D
            return STANDARD_2D
        }
    }
}

enum class MovieRatingFilterOption {
    HIGH_RATED, UNRATED;

    val displayName: String get() = if (this == HIGH_RATED) L10n.tr("高分 4-5★") else L10n.tr("未评分")
}

data class TrainFolderFilterState(
    val year: Int? = null,
    val status: CardStatus? = null,
    val trainType: TrainTypeFilterOption? = null,
    val seatClass: String? = null,
    val stamp: StampFilterOption? = null,
    val station: String? = null
) {
    val activeCount: Int
        get() = listOf(year, status, trainType, seatClass, stamp, station).count { it != null }
    val isActive: Boolean get() = activeCount > 0

    fun apply(cards: List<FolioCard>, sortField: FolderSortField, sortOrder: FolderSortOrder): List<FolioCard> {
        val filtered = cards.filter { card ->
            val p = (card.payload as? CardPayload.TrainTicket)?.value ?: return@filter false
            if (year != null && TicketDateFormatters.yearOf(p.departureTimeEpochMillis) != year) return@filter false
            if (status != null && card.status != status) return@filter false
            if (trainType != null && TrainTypeFilterOption.classify(p.trainNumber) != trainType) return@filter false
            if (seatClass != null) {
                if (seatClass == "卧铺") {
                    if (!p.seatClass.contains("卧")) return@filter false
                } else if (p.seatClass != seatClass) {
                    return@filter false
                }
            }
            if (stamp == StampFilterOption.STAMPED && !p.hasPostmark) return@filter false
            if (stamp == StampFilterOption.UNSTAMPED && p.hasPostmark) return@filter false
            if (station != null && p.departureStation != station && p.arrivalStation != station) return@filter false
            true
        }
        return filtered.sortedWith { lhs, rhs ->
            val lp = (lhs.payload as CardPayload.TrainTicket).value
            val rp = (rhs.payload as CardPayload.TrainTicket).value
            when (sortField) {
                FolderSortField.DATE -> {
                    val cmp = lp.departureTimeEpochMillis.compareTo(rp.departureTimeEpochMillis)
                    if (sortOrder == FolderSortOrder.DESCENDING) -cmp else cmp
                }
                FolderSortField.PRICE -> {
                    if (lp.price == rp.price) {
                        rp.departureTimeEpochMillis.compareTo(lp.departureTimeEpochMillis)
                    } else {
                        val cmp = lp.price.compareTo(rp.price)
                        if (sortOrder == FolderSortOrder.DESCENDING) -cmp else cmp
                    }
                }
            }
        }
    }
}

data class MovieFolderFilterState(
    val year: Int? = null,
    val status: CardStatus? = null,
    val format: MovieFormatFilterOption? = null,
    val stamp: StampFilterOption? = null,
    val stubTornOnly: Boolean = false,
    val rating: MovieRatingFilterOption? = null,
    val cinema: String? = null
) {
    val activeCount: Int
        get() = listOf(year, status, format, stamp, rating, cinema).count { it != null } + (if (stubTornOnly) 1 else 0)
    val isActive: Boolean get() = activeCount > 0

    fun apply(cards: List<FolioCard>, sortField: FolderSortField, sortOrder: FolderSortOrder): List<FolioCard> {
        val filtered = cards.filter { card ->
            val p = (card.payload as? CardPayload.MovieTicket)?.value ?: return@filter false
            if (year != null && TicketDateFormatters.yearOf(p.showtimeEpochMillis) != year) return@filter false
            if (status != null && card.status != status) return@filter false
            if (format != null && MovieFormatFilterOption.classify(p.formatLabel) != format) return@filter false
            if (stamp == StampFilterOption.STAMPED && !p.hasWatchedStamp) return@filter false
            if (stamp == StampFilterOption.UNSTAMPED && p.hasWatchedStamp) return@filter false
            if (stubTornOnly && !p.isStubTorn) return@filter false
            if (rating == MovieRatingFilterOption.HIGH_RATED && p.rating < 4) return@filter false
            if (rating == MovieRatingFilterOption.UNRATED && p.rating > 0) return@filter false
            if (cinema != null && p.cinemaName != cinema) return@filter false
            true
        }
        return filtered.sortedWith { lhs, rhs ->
            val lp = (lhs.payload as CardPayload.MovieTicket).value
            val rp = (rhs.payload as CardPayload.MovieTicket).value
            when (sortField) {
                FolderSortField.DATE -> {
                    val cmp = lp.showtimeEpochMillis.compareTo(rp.showtimeEpochMillis)
                    if (sortOrder == FolderSortOrder.DESCENDING) -cmp else cmp
                }
                FolderSortField.PRICE -> {
                    if (lp.price == rp.price) {
                        rp.showtimeEpochMillis.compareTo(lp.showtimeEpochMillis)
                    } else {
                        val cmp = lp.price.compareTo(rp.price)
                        if (sortOrder == FolderSortOrder.DESCENDING) -cmp else cmp
                    }
                }
            }
        }
    }
}

private fun formatYuan(value: Double): String =
    if (value == floor(value)) "¥${value.toInt()}" else String.format(Locale.US, "¥%.1f", value)

data class TrainFolderLiveStats(
    val count: Int,
    val totalSpend: Double,
    val averageSpend: Double,
    val maxSpend: Double,
    val stationCount: Int,
    val stampedCount: Int,
    val highSpeedRatio: Float,
    val emuRatio: Float,
    val regularRatio: Float,
    val topArrivalStation: String?
) {
    val formattedTotalSpend get() = formatYuan(totalSpend)
    val formattedAverageSpend get() = if (count > 0) formatYuan(averageSpend) else "--"
    val formattedMaxSpend get() = if (maxSpend > 0) formatYuan(maxSpend) else "--"

    companion object {
        fun build(cards: List<FolioCard>): TrainFolderLiveStats {
            var total = 0.0
            var maxPrice = 0.0
            val stations = mutableSetOf<String>()
            val arrFreq = mutableMapOf<String, Int>()
            var stamped = 0
            var g = 0; var d = 0; var k = 0

            for (c in cards) {
                val p = (c.payload as? CardPayload.TrainTicket)?.value ?: continue
                total += p.price
                if (p.price > maxPrice) maxPrice = p.price
                if (p.departureStation.isNotBlank()) stations.add(p.departureStation.trim())
                if (p.arrivalStation.isNotBlank()) {
                    val arr = p.arrivalStation.trim()
                    stations.add(arr)
                    arrFreq[arr] = (arrFreq[arr] ?: 0) + 1
                }
                if (p.hasPostmark) stamped++
                when (TrainTypeFilterOption.classify(p.trainNumber)) {
                    TrainTypeFilterOption.HIGH_SPEED -> g++
                    TrainTypeFilterOption.EMU -> d++
                    TrainTypeFilterOption.REGULAR -> k++
                }
            }
            val n = cards.size
            val denom = maxOf(1, n).toFloat()
            return TrainFolderLiveStats(
                count = n,
                totalSpend = total,
                averageSpend = if (n > 0) total / n else 0.0,
                maxSpend = maxPrice,
                stationCount = stations.size,
                stampedCount = stamped,
                highSpeedRatio = g / denom,
                emuRatio = d / denom,
                regularRatio = k / denom,
                topArrivalStation = arrFreq.maxByOrNull { it.value }?.key
            )
        }
    }
}

data class MovieFolderLiveStats(
    val count: Int,
    val totalSpend: Double,
    val averageSpend: Double,
    val maxSpend: Double,
    val cinemaCount: Int,
    val stampedCount: Int,
    val averageRating: Double?,
    val imaxRatio: Float,
    val premiumRatio: Float,
    val standardRatio: Float,
    val topCinema: String?
) {
    val formattedTotalSpend get() = formatYuan(totalSpend)
    val formattedAverageSpend get() = if (count > 0) formatYuan(averageSpend) else "--"
    val formattedAverageRating get() = averageRating?.let { String.format(Locale.US, "★ %.1f", it) } ?: "--"

    companion object {
        fun build(cards: List<FolioCard>): MovieFolderLiveStats {
            var total = 0.0
            var maxPrice = 0.0
            val cinemaFreq = mutableMapOf<String, Int>()
            var stamped = 0
            var ratingSum = 0; var ratedCount = 0
            var imax = 0; var prem = 0; var std = 0

            for (c in cards) {
                val p = (c.payload as? CardPayload.MovieTicket)?.value ?: continue
                total += p.price
                if (p.price > maxPrice) maxPrice = p.price
                if (p.cinemaName.isNotBlank()) {
                    val name = p.cinemaName.trim()
                    cinemaFreq[name] = (cinemaFreq[name] ?: 0) + 1
                }
                if (p.hasWatchedStamp) stamped++
                if (p.rating > 0) { ratingSum += p.rating; ratedCount++ }
                when (MovieFormatFilterOption.classify(p.formatLabel)) {
                    MovieFormatFilterOption.IMAX -> imax++
                    MovieFormatFilterOption.PREMIUM -> prem++
                    MovieFormatFilterOption.STANDARD_3D, MovieFormatFilterOption.STANDARD_2D -> std++
                }
            }
            val n = cards.size
            val denom = maxOf(1, n).toFloat()
            return MovieFolderLiveStats(
                count = n,
                totalSpend = total,
                averageSpend = if (n > 0) total / n else 0.0,
                maxSpend = maxPrice,
                cinemaCount = cinemaFreq.size,
                stampedCount = stamped,
                averageRating = if (ratedCount > 0) ratingSum.toDouble() / ratedCount else null,
                imaxRatio = imax / denom,
                premiumRatio = prem / denom,
                standardRatio = std / denom,
                topCinema = cinemaFreq.maxByOrNull { it.value }?.key
            )
        }
    }
}

@Composable
fun TrainFolderStatsCard(
    stats: TrainFolderLiveStats,
    isFiltered: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    palette: FolioThemePalette,
    onOpenFootprint: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(0.8.dp, palette.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(15.dp))
                Text(
                    text = if (isFiltered) L10n.tr("筛选统计") else L10n.tr("铁路行程统计"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
                if (isFiltered) {
                    Text(
                        text = L10n.tr("实时"),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentBlue,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentBlue.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceStrong)
                        .clickable { HapticManager.cardTap(); onToggleExpanded() }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(if (isExpanded) L10n.tr("收起") else L10n.tr("明细"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
                    Icon(if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(14.dp))
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceStrong)
                        .clickable { HapticManager.cardTap(); onOpenFootprint() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(L10n.tr("足迹馆"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText.copy(alpha = 0.90f))
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = palette.primaryText.copy(alpha = 0.90f), modifier = Modifier.size(14.dp))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FolderStatKpiCell(L10n.tr("车票"), L10n.fmt("%d张", stats.count), palette, Modifier.weight(1f))
            FolderStatKpiCell(L10n.tr("总票面"), stats.formattedTotalSpend, palette, Modifier.weight(1f))
            FolderStatKpiCell(L10n.tr("打卡站"), L10n.fmt("%d站", stats.stationCount), palette, Modifier.weight(1f))
            FolderStatKpiCell(L10n.tr("已盖戳"), "${stats.stampedCount}/${stats.count}", palette, Modifier.weight(1f))
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = palette.border)
                if (stats.count > 0) {
                    val gPct = (stats.highSpeedRatio * 100f).roundToInt()
                    val dPct = (stats.emuRatio * 100f).roundToInt()
                    val kPct = maxOf(0, 100 - gPct - dPct)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(L10n.tr("车型分布"), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.secondaryText)
                            Text(L10n.fmt("高铁 %d%% · 动车 %d%% · 普速 %d%%", gPct, dPct, kPct), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = palette.secondaryText)
                        }
                        SegmentedRatioBar(
                            segments = listOf(
                                stats.highSpeedRatio to palette.accentBlue,
                                stats.emuRatio to palette.accentMint,
                                stats.regularRatio to palette.accentGold
                            ),
                            trackColor = palette.surfaceStrong
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolderStatSubCell(L10n.tr("平均票价"), stats.formattedAverageSpend, palette, Modifier.weight(1f))
                    FolderStatSubCell(L10n.tr("最高单程"), stats.formattedMaxSpend, palette, Modifier.weight(1f))
                    FolderStatSubCell(L10n.tr("常去到达站"), stats.topArrivalStation ?: "--", palette, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MovieFolderStatsCard(
    stats: MovieFolderLiveStats,
    isFiltered: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    palette: FolioThemePalette,
    onOpenMovieWall: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(0.8.dp, palette.border, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Movie, contentDescription = null, tint = palette.accentCrimson, modifier = Modifier.size(15.dp))
                Text(
                    text = if (isFiltered) L10n.tr("筛选统计") else L10n.tr("观影行程统计"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
                if (isFiltered) {
                    Text(
                        text = L10n.tr("实时"),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentCrimson,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.accentCrimson.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceStrong)
                        .clickable { HapticManager.cardTap(); onToggleExpanded() }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(if (isExpanded) L10n.tr("收起") else L10n.tr("明细"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
                    Icon(if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(14.dp))
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceStrong)
                        .clickable { HapticManager.cardTap(); onOpenMovieWall() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(L10n.tr("票根墙"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText.copy(alpha = 0.90f))
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = palette.primaryText.copy(alpha = 0.90f), modifier = Modifier.size(14.dp))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FolderStatKpiCell(L10n.tr("观影"), L10n.fmt("%d场", stats.count), palette, Modifier.weight(1f))
            FolderStatKpiCell(L10n.tr("总票面"), stats.formattedTotalSpend, palette, Modifier.weight(1f))
            FolderStatKpiCell(L10n.tr("影院"), L10n.fmt("%d家", stats.cinemaCount), palette, Modifier.weight(1f))
            FolderStatKpiCell(L10n.tr("已盖戳"), "${stats.stampedCount}/${stats.count}", palette, Modifier.weight(1f))
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = palette.border)
                if (stats.count > 0) {
                    val iPct = (stats.imaxRatio * 100f).roundToInt()
                    val pPct = (stats.premiumRatio * 100f).roundToInt()
                    val sPct = maxOf(0, 100 - iPct - pPct)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(L10n.tr("放映制式分布"), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.secondaryText)
                            Text(L10n.fmt("IMAX %d%% · 特效 %d%% · 常规 %d%%", iPct, pPct, sPct), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = palette.secondaryText)
                        }
                        SegmentedRatioBar(
                            segments = listOf(
                                stats.imaxRatio to palette.accentBlue,
                                stats.premiumRatio to palette.accentCrimson,
                                stats.standardRatio to palette.accentGold
                            ),
                            trackColor = palette.surfaceStrong
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolderStatSubCell(L10n.tr("平均票价"), stats.formattedAverageSpend, palette, Modifier.weight(1f))
                    FolderStatSubCell(L10n.tr("平均评分"), stats.formattedAverageRating, palette, Modifier.weight(1f))
                    FolderStatSubCell(L10n.tr("常去影院"), stats.topCinema ?: "--", palette, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun FolderStatKpiCell(title: String, value: String, palette: FolioThemePalette, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceStrong.copy(alpha = 0.65f))
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = palette.tertiaryText, maxLines = 1)
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FolderStatSubCell(title: String, value: String, palette: FolioThemePalette, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceStrong.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = palette.tertiaryText, maxLines = 1)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.primaryText.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SegmentedRatioBar(segments: List<Pair<Float, Color>>, trackColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(trackColor),
        horizontalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        segments.forEach { (ratio, color) ->
            if (ratio > 0.01f) {
                Box(modifier = Modifier.weight(ratio).height(6.dp).background(color))
            }
        }
    }
}

@Composable
fun FolderSortFilterToolbar(
    sortField: FolderSortField,
    sortOrder: FolderSortOrder,
    activeFilterCount: Int,
    accentColor: Color,
    palette: FolioThemePalette,
    onToggleSortOrder: () -> Unit,
    onSwitchSortField: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    quickPills: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(palette.surfaceStrong)
                .border(0.8.dp, palette.border, CircleShape)
                .clickable { HapticManager.cardTap(); onToggleSortOrder() }
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(sortField.shortLabel, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
            Icon(
                imageVector = if (sortOrder == FolderSortOrder.DESCENDING) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(12.dp)
            )
            Text(sortOrder.displayName, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = accentColor)
        }

        Text(
            text = sortField.alternateLabel,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = palette.secondaryText,
            modifier = Modifier
                .clip(CircleShape)
                .background(palette.surface)
                .border(0.7.dp, palette.border, CircleShape)
                .clickable { HapticManager.cardTap(); onSwitchSortField() }
                .padding(horizontal = 9.dp, vertical = 7.dp)
        )

        Box(Modifier.width(1.dp).height(14.dp).background(palette.border))

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (activeFilterCount > 0) palette.selectedPillBg else palette.surfaceStrong)
                .border(0.8.dp, palette.border, CircleShape)
                .clickable { HapticManager.cardTap(); onOpenFilterSheet() }
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val fg = if (activeFilterCount > 0) palette.selectedPillFg else palette.primaryText
            Icon(Icons.Filled.FilterList, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Text(L10n.tr("筛选"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = fg)
            if (activeFilterCount > 0) {
                Text(
                    text = "$activeFilterCount",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = palette.selectedPillFg,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        quickPills()
    }
}

@Composable
fun QuickFilterPill(
    title: String,
    isSelected: Boolean,
    palette: FolioThemePalette,
    onClick: () -> Unit
) {
    Text(
        text = title,
        fontSize = 11.5.sp,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
        color = if (isSelected) palette.selectedPillFg else palette.primaryText.copy(alpha = 0.84f),
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) palette.selectedPillBg else palette.surface)
            .border(0.7.dp, if (isSelected) Color.Transparent else palette.border, CircleShape)
            .clickable { HapticManager.cardTap(); onClick() }
            .padding(horizontal = 11.dp, vertical = 7.dp)
    )
}

data class ActiveFilterChipItem(
    val id: String,
    val label: String,
    val onRemove: () -> Unit
)

@Composable
fun ActiveFilterChipsStrip(
    chips: List<ActiveFilterChipItem>,
    accentColor: Color,
    palette: FolioThemePalette,
    onClearAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        chips.forEach { chip ->
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .clickable { HapticManager.cardTap(); chip.onRemove() }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(chip.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accentColor)
                Icon(Icons.Filled.Close, contentDescription = null, tint = accentColor.copy(alpha = 0.75f), modifier = Modifier.size(11.dp))
            }
        }
        Text(
            text = L10n.tr("清空筛选"),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = palette.secondaryText,
            modifier = Modifier
                .clickable { HapticManager.cardTap(); onClearAll() }
                .padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TrainTicketFilterSheet(
    filter: TrainFolderFilterState,
    onFilterChange: (TrainFolderFilterState) -> Unit,
    allTrainCards: List<FolioCard>,
    matchedCount: Int,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    val years = allTrainCards.mapNotNull { c ->
        (c.payload as? CardPayload.TrainTicket)?.value?.let { TicketDateFormatters.yearOf(it.departureTimeEpochMillis) }
    }.distinct().sortedDescending()

    val stationFreq = mutableMapOf<String, Int>()
    allTrainCards.forEach { c ->
        val p = (c.payload as? CardPayload.TrainTicket)?.value ?: return@forEach
        if (p.departureStation.isNotBlank()) stationFreq[p.departureStation] = (stationFreq[p.departureStation] ?: 0) + 1
        if (p.arrivalStation.isNotBlank()) stationFreq[p.arrivalStation] = (stationFreq[p.arrivalStation] ?: 0) + 1
    }
    val topStations = stationFreq.entries.sortedByDescending { it.value }.take(10).map { it.key }
    val seatOptions = listOf("商务座", "一等座", "二等座", "卧铺")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.sheetBackground
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(L10n.tr("筛选火车票"), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                Text(
                    text = L10n.tr("完成"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accentBlue,
                    modifier = Modifier.clickable { onDismiss() }.padding(6.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (years.isNotEmpty()) {
                    FilterSection(L10n.tr("出行年份"), palette) {
                        years.forEach { y ->
                            QuickFilterPill(L10n.fmt("%d 年", y), filter.year == y, palette) {
                                onFilterChange(filter.copy(year = if (filter.year == y) null else y))
                            }
                        }
                    }
                }
                FilterSection(L10n.tr("车票状态"), palette) {
                    CardStatus.entries.forEach { st ->
                        QuickFilterPill(st.displayName, filter.status == st, palette) {
                            onFilterChange(filter.copy(status = if (filter.status == st) null else st))
                        }
                    }
                }
                FilterSection(L10n.tr("列车类型"), palette) {
                    TrainTypeFilterOption.entries.forEach { opt ->
                        QuickFilterPill(opt.displayName, filter.trainType == opt, palette) {
                            onFilterChange(filter.copy(trainType = if (filter.trainType == opt) null else opt))
                        }
                    }
                }
                FilterSection(L10n.tr("席别"), palette) {
                    seatOptions.forEach { seat ->
                        QuickFilterPill(L10n.tr(seat), filter.seatClass == seat, palette) {
                            onFilterChange(filter.copy(seatClass = if (filter.seatClass == seat) null else seat))
                        }
                    }
                }
                FilterSection(L10n.tr("纪念邮戳"), palette) {
                    StampFilterOption.entries.forEach { opt ->
                        QuickFilterPill(opt.displayName, filter.stamp == opt, palette) {
                            onFilterChange(filter.copy(stamp = if (filter.stamp == opt) null else opt))
                        }
                    }
                }
                if (topStations.isNotEmpty()) {
                    FilterSection(L10n.tr("热门车站（出发或到达）"), palette) {
                        topStations.forEach { st ->
                            QuickFilterPill(st, filter.station == st, palette) {
                                onFilterChange(filter.copy(station = if (filter.station == st) null else st))
                            }
                        }
                    }
                }
            }

            FilterSheetFooter(
                matchedText = L10n.fmt("查看 %d 张匹配车票", matchedCount),
                canReset = filter.isActive,
                palette = palette,
                onReset = { onFilterChange(TrainFolderFilterState()) },
                onApply = onDismiss
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MovieTicketFilterSheet(
    filter: MovieFolderFilterState,
    onFilterChange: (MovieFolderFilterState) -> Unit,
    allMovieCards: List<FolioCard>,
    matchedCount: Int,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    val years = allMovieCards.mapNotNull { c ->
        (c.payload as? CardPayload.MovieTicket)?.value?.let { TicketDateFormatters.yearOf(it.showtimeEpochMillis) }
    }.distinct().sortedDescending()

    val cinemaFreq = mutableMapOf<String, Int>()
    allMovieCards.forEach { c ->
        val p = (c.payload as? CardPayload.MovieTicket)?.value ?: return@forEach
        if (p.cinemaName.isNotBlank()) cinemaFreq[p.cinemaName.trim()] = (cinemaFreq[p.cinemaName.trim()] ?: 0) + 1
    }
    val topCinemas = cinemaFreq.entries.sortedByDescending { it.value }.take(8).map { it.key }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.sheetBackground
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(L10n.tr("筛选电影票"), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                Text(
                    text = L10n.tr("完成"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accentBlue,
                    modifier = Modifier.clickable { onDismiss() }.padding(6.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (years.isNotEmpty()) {
                    FilterSection(L10n.tr("观影年份"), palette) {
                        years.forEach { y ->
                            QuickFilterPill(L10n.fmt("%d 年", y), filter.year == y, palette) {
                                onFilterChange(filter.copy(year = if (filter.year == y) null else y))
                            }
                        }
                    }
                }
                FilterSection(L10n.tr("影票状态"), palette) {
                    CardStatus.entries.forEach { st ->
                        QuickFilterPill(st.displayName, filter.status == st, palette) {
                            onFilterChange(filter.copy(status = if (filter.status == st) null else st))
                        }
                    }
                }
                FilterSection(L10n.tr("放映制式"), palette) {
                    MovieFormatFilterOption.entries.forEach { opt ->
                        QuickFilterPill(opt.displayName, filter.format == opt, palette) {
                            onFilterChange(filter.copy(format = if (filter.format == opt) null else opt))
                        }
                    }
                }
                FilterSection(L10n.tr("印章与副券"), palette) {
                    StampFilterOption.entries.forEach { opt ->
                        QuickFilterPill(opt.displayName, filter.stamp == opt, palette) {
                            onFilterChange(filter.copy(stamp = if (filter.stamp == opt) null else opt))
                        }
                    }
                    QuickFilterPill(L10n.tr("仅看已撕副券"), filter.stubTornOnly, palette) {
                        onFilterChange(filter.copy(stubTornOnly = !filter.stubTornOnly))
                    }
                }
                FilterSection(L10n.tr("观影评分"), palette) {
                    MovieRatingFilterOption.entries.forEach { opt ->
                        QuickFilterPill(opt.displayName, filter.rating == opt, palette) {
                            onFilterChange(filter.copy(rating = if (filter.rating == opt) null else opt))
                        }
                    }
                }
                if (topCinemas.isNotEmpty()) {
                    FilterSection(L10n.tr("热门影院"), palette) {
                        topCinemas.forEach { cinema ->
                            QuickFilterPill(cinema, filter.cinema == cinema, palette) {
                                onFilterChange(filter.copy(cinema = if (filter.cinema == cinema) null else cinema))
                            }
                        }
                    }
                }
            }

            FilterSheetFooter(
                matchedText = L10n.fmt("查看 %d 张匹配影票", matchedCount),
                canReset = filter.isActive,
                palette = palette,
                onReset = { onFilterChange(MovieFolderFilterState()) },
                onApply = onDismiss
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(title: String, palette: FolioThemePalette, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

@Composable
private fun FilterSheetFooter(
    matchedText: String,
    canReset: Boolean,
    palette: FolioThemePalette,
    onReset: () -> Unit,
    onApply: () -> Unit
) {
    HorizontalDivider(color = palette.border)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.sheetBackground)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceStrong)
                .clickable(enabled = canReset) { HapticManager.cardTap(); onReset() }
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(L10n.tr("重置"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = if (canReset) palette.primaryText else palette.tertiaryText)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.primaryButtonBg)
                .clickable { HapticManager.cardTap(); onApply() }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(matchedText, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.primaryButtonFg)
        }
    }
}
