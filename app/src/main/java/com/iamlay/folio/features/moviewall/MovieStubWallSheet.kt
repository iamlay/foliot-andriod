package com.iamlay.folio.features.moviewall

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.MovieTicketPayload
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.theme.FolioThemePalette
import com.iamlay.folio.core.theme.folioPalette
import com.iamlay.folio.features.cardtypes.movieticket.MovieTicketFrontView
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

private data class MovieStubRecord(
    val card: FolioCard,
    val payload: MovieTicketPayload
) {
    val year: Int get() = TicketDateFormatters.yearOf(payload.showtimeEpochMillis)
    val monthKey: String
        get() = Instant.ofEpochMilli(payload.showtimeEpochMillis)
            .atZone(ZoneId.systemDefault())
            .format(monthFmt)

    companion object {
        private val monthFmt = DateTimeFormatter.ofPattern("yyyy年 M月", Locale.CHINA)
    }
}

@Composable
fun MovieStubWallSheet(
    cards: List<FolioCard>,
    onUpdateCard: (FolioCard) -> Unit,
    onReplayPrint: (FolioCard, MovieTicketPayload) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var activeTab by remember { mutableIntStateOf(0) } // 0: 票根墙, 1: 观影时间轴
    var inspectedCardId by remember { mutableStateOf<String?>(null) }

    val allRecords = remember(cards) {
        cards.mapNotNull { c ->
            val p = (c.payload as? CardPayload.MovieTicket)?.value ?: return@mapNotNull null
            MovieStubRecord(c, p)
        }.sortedByDescending { it.payload.showtimeEpochMillis }
    }

    val availableYears = remember(allRecords) {
        allRecords.map { it.year }.distinct().sortedDescending()
    }

    val filtered = remember(allRecords, selectedYear) {
        if (selectedYear == null) allRecords else allRecords.filter { it.year == selectedYear }
    }

    val uniqueMovies = remember(filtered) { filtered.map { it.payload.movieTitle.trim() }.filter { it.isNotEmpty() }.distinct().size }
    val uniqueCinemas = remember(filtered) { filtered.map { it.payload.cinemaName.trim() }.filter { it.isNotEmpty() }.distinct().size }
    val stampedCount = remember(filtered) { filtered.count { it.payload.hasWatchedStamp } }
    val unstamped = remember(filtered) { filtered.filter { !it.payload.hasWatchedStamp } }
    val totalSpend = remember(filtered) { filtered.sumOf { it.payload.price } }
    val formattedSpend = if (totalSpend == floor(totalSpend)) String.format(Locale.US, "¥%.0f", totalSpend) else String.format(Locale.US, "¥%.1f", totalSpend)
    val favoriteCinema = remember(filtered) {
        filtered.map { it.payload.cinemaName.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }.eachCount()
            .maxByOrNull { it.value }?.key
    }
    val favoriteFormat = remember(filtered) {
        filtered.map { it.payload.primaryFormatBadge.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }.eachCount()
            .maxByOrNull { it.value }?.key
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.sheetBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        L10n.tr("光影票根墙"),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    Text(
                        if (selectedYear != null) L10n.fmt("%d 年度观影典藏", selectedYear!!) else L10n.tr("全部电影票根收藏"),
                        fontSize = 12.sp,
                        color = palette.secondaryText
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.surface)
                        .border(1.dp, palette.border, CircleShape)
                        .clickable { HapticManager.cardTap(); onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = L10n.tr("关闭"), tint = palette.primaryText, modifier = Modifier.size(18.dp))
                }
            }

            // Year strip
            if (availableYears.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MovieYearPill(L10n.tr("全部年份"), selectedYear == null, palette) { selectedYear = null }
                    availableYears.forEach { yr ->
                        MovieYearPill(L10n.fmt("%d年", yr), selectedYear == yr, palette) { selectedYear = yr }
                    }
                }
            }

            // 2x2 KPI metrics
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MovieKpiTile(
                        title = L10n.tr("观影场次"),
                        value = "${filtered.size}",
                        subtitle = L10n.fmt("%d 部不同影片", uniqueMovies),
                        accent = palette.accentCrimson,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    MovieKpiTile(
                        title = L10n.tr("打卡影院"),
                        value = "$uniqueCinemas",
                        subtitle = favoriteCinema ?: L10n.tr("影院记录"),
                        accent = palette.accentGold,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MovieKpiTile(
                        title = L10n.tr("纪念票戳"),
                        value = "$stampedCount",
                        subtitle = if (unstamped.isEmpty()) L10n.tr("全部票根已盖戳") else L10n.fmt("尚有 %d 张未盖戳", unstamped.size),
                        accent = palette.accentMint,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    MovieKpiTile(
                        title = L10n.tr("累计票价"),
                        value = formattedSpend,
                        subtitle = favoriteFormat?.let { L10n.fmt("最常看 %s", it) } ?: L10n.tr("电影票支出"),
                        accent = palette.accentBlue,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2-tab switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(L10n.tr("光影票根墙"), L10n.tr("观影时间轴")).forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) palette.accentCrimson else Color.Transparent)
                            .clickable { HapticManager.cardTap(); activeTab = idx }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else palette.secondaryText)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            AnimatedContent(
                targetState = activeTab,
                modifier = Modifier.weight(1f),
                label = "movieWallTab"
            ) { tab ->
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.LocalMovies, contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(40.dp))
                            Text(L10n.tr("还没有收藏电影票根"), fontSize = 15.sp, color = palette.secondaryText)
                        }
                    }
                } else if (tab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (unstamped.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.accentCrimson.copy(alpha = 0.12f))
                                    .border(1.dp, palette.accentCrimson.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    L10n.fmt("有 %d 张电影票根尚未盖观影戳", unstamped.size),
                                    fontSize = 12.5.sp,
                                    color = palette.primaryText,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    L10n.tr("一键补盖"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.accentCrimson)
                                        .clickable {
                                            HapticManager.stampImpact()
                                            unstamped.forEach { rec ->
                                                onUpdateCard(
                                                    rec.card.copy(
                                                        payload = CardPayload.MovieTicket(rec.payload.copy(hasWatchedStamp = true))
                                                    )
                                                )
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        filtered.forEachIndexed { idx, rec ->
                            val organicTilt = (((abs(rec.card.id.hashCode() + idx * 7) % 5) - 2) * 0.7f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .rotate(organicTilt)
                                    .clickable {
                                        HapticManager.cardTap()
                                        inspectedCardId = rec.card.id
                                    }
                            ) {
                                MovieTicketFrontView(
                                    card = rec.card,
                                    payload = rec.payload,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(1.586f)
                                )
                            }
                        }
                    }
                } else {
                    val grouped = filtered.groupBy { it.monthKey }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        grouped.forEach { (month, items) ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(month, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                                    Text(L10n.fmt("%d 场", items.size), fontSize = 12.sp, color = palette.tertiaryText)
                                }
                                items.forEach { rec ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(palette.surface)
                                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                                            .clickable {
                                                HapticManager.cardTap()
                                                inspectedCardId = rec.card.id
                                            }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                rec.payload.movieTitle,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${rec.payload.cinemaName} · ${rec.payload.hallName} · ${rec.payload.seatLabel}",
                                                fontSize = 11.5.sp,
                                                color = palette.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${rec.payload.formattedDate} ${rec.payload.formattedTime}",
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = palette.tertiaryText
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                rec.payload.formattedPrice,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                color = palette.primaryText
                                            )
                                            if (rec.payload.rating > 0) {
                                                Text(
                                                    "★".repeat(rec.payload.rating),
                                                    fontSize = 11.sp,
                                                    color = palette.accentGold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Movie Stub Quick Inspect Dialog
    val inspectedRecord = inspectedCardId?.let { id -> allRecords.firstOrNull { it.card.id == id } }
    if (inspectedRecord != null) {
        MovieStubQuickInspectDialog(
            record = inspectedRecord,
            palette = palette,
            onSetRating = { stars ->
                HapticManager.cardTap()
                val next = inspectedRecord.payload.copy(rating = stars)
                onUpdateCard(inspectedRecord.card.copy(payload = CardPayload.MovieTicket(next)))
            },
            onToggleStamp = {
                HapticManager.stampImpact()
                val next = inspectedRecord.payload.copy(hasWatchedStamp = !inspectedRecord.payload.hasWatchedStamp)
                onUpdateCard(inspectedRecord.card.copy(payload = CardPayload.MovieTicket(next)))
            },
            onToggleStubTear = {
                HapticManager.cardFlip()
                val next = inspectedRecord.payload.copy(isStubTorn = !inspectedRecord.payload.isStubTorn)
                onUpdateCard(inspectedRecord.card.copy(payload = CardPayload.MovieTicket(next)))
            },
            onReplayPrint = {
                inspectedCardId = null
                onDismiss()
                onReplayPrint(inspectedRecord.card, inspectedRecord.payload)
            },
            onDismiss = { inspectedCardId = null }
        )
    }
}

@Composable
private fun MovieYearPill(label: String, selected: Boolean, palette: FolioThemePalette, onClick: () -> Unit) {
    Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) Color.White else palette.secondaryText,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) palette.accentCrimson else palette.surface)
            .border(1.dp, if (selected) palette.accentCrimson else palette.border, CircleShape)
            .clickable { HapticManager.cardTap(); onClick() }
            .padding(horizontal = 13.dp, vertical = 6.dp)
    )
}

@Composable
private fun MovieKpiTile(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    palette: FolioThemePalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, fontSize = 11.5.sp, color = palette.secondaryText)
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = accent, fontFamily = FontFamily.Monospace)
        Text(subtitle, fontSize = 11.sp, color = palette.tertiaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MovieStubQuickInspectDialog(
    record: MovieStubRecord,
    palette: FolioThemePalette,
    onSetRating: (Int) -> Unit,
    onToggleStamp: () -> Unit,
    onToggleStubTear: () -> Unit,
    onReplayPrint: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.sheetBackground)
                .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MovieTicketFrontView(
                card = record.card,
                payload = record.payload,
                modifier = Modifier.fillMaxWidth().aspectRatio(1.586f)
            )

            // 5-Star Rating Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(L10n.tr("个人观影评分"), fontSize = 13.sp, color = palette.secondaryText)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (star in 1..5) {
                        val filled = star <= record.payload.rating
                        Icon(
                            imageVector = if (filled) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = "$star",
                            tint = if (filled) palette.accentGold else palette.tertiaryText,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { onSetRating(if (record.payload.rating == star) 0 else star) }
                        )
                    }
                }
            }

            // Stamp & Tear buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleStamp)
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = palette.accentCrimson, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (record.payload.hasWatchedStamp) L10n.tr("取消票戳") else L10n.tr("盖观影戳"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleStubTear)
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.ContentCut, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (record.payload.isStubTorn) L10n.tr("复原副券") else L10n.tr("撕下副券"),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText
                    )
                }
            }

            // Replay thermal print ceremony + Close
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentCrimson)
                        .clickable(onClick = onReplayPrint)
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(L10n.tr("重温出票仪式"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceStrong)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(L10n.tr("关闭"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                }
            }
        }
    }
}
