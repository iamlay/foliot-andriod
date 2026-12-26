package com.iamlay.folio.features.footprint

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.store.FolioStoreManager
import com.iamlay.folio.core.store.ProFeatureTrigger
import com.iamlay.folio.core.theme.FolioThemePalette
import com.iamlay.folio.core.theme.folioPalette
import com.iamlay.folio.features.cardtypes.trainticket.TrainTicketFrontView
import com.iamlay.folio.features.pro.FolioProPaywallSheet
import kotlinx.coroutines.launch

@Composable
fun RailwayFootprintSheet(
    cards: List<FolioCard>,
    onUpdateCard: (FolioCard) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var activeTab by remember { mutableIntStateOf(0) } // 0: 邮戳墙, 1: 行程时间轴, 2: 城市足迹
    var inspectedStamp by remember { mutableStateOf<PostmarkStampItem?>(null) }
    var inspectedTrip by remember { mutableStateOf<TrainTripRecord?>(null) }
    var showPosterSheet by remember { mutableStateOf(false) }

    val stats = remember(cards, selectedYear) {
        RailwayFootprintStats.build(cards, selectedYear)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.sheetBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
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
                            L10n.tr("铁路足迹与邮戳墙"),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Text(
                            stats.scopeTitle,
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

                // Year filter strip
                if (stats.availableYears.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        YearPill(
                            label = L10n.tr("全部年份"),
                            selected = selectedYear == null,
                            palette = palette,
                            onClick = { HapticManager.cardTap(); selectedYear = null }
                        )
                        stats.availableYears.forEach { yr ->
                            YearPill(
                                label = L10n.fmt("%d年", yr),
                                selected = selectedYear == yr,
                                palette = palette,
                                onClick = { HapticManager.cardTap(); selectedYear = yr }
                            )
                        }
                    }
                }

                // 2x2 KPI metrics grid
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FootprintKpiTile(
                            title = L10n.tr("行程次数"),
                            value = "${stats.tripCount}",
                            subtitle = L10n.tr("张车票记录"),
                            accent = palette.accentBlue,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        FootprintKpiTile(
                            title = L10n.tr("抵达城市"),
                            value = "${stats.cityCount}",
                            subtitle = L10n.fmt("涵盖 %d 座车站", stats.stationCount),
                            accent = palette.accentMint,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FootprintKpiTile(
                            title = L10n.tr("纪念邮戳"),
                            value = "${stats.postmarkCount}",
                            subtitle = if (stats.unstampedTrips.isEmpty()) L10n.tr("已全部盖戳") else L10n.fmt("尚有 %d 张未盖戳", stats.unstampedTrips.size),
                            accent = palette.accentCrimson,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        FootprintKpiTile(
                            title = L10n.tr("累计票款"),
                            value = stats.formattedTotalSpend,
                            subtitle = L10n.tr("铁路出行支出"),
                            accent = palette.accentGold,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 3-tab segmented control
                val tabs = listOf(
                    L10n.tr("纪念邮戳墙"),
                    L10n.tr("行程时间轴"),
                    L10n.tr("城市足迹")
                )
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
                    tabs.forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) palette.accentBlue else Color.Transparent)
                                .clickable { HapticManager.cardTap(); activeTab = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else palette.secondaryText
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Tab Content
                AnimatedContent(
                    targetState = activeTab,
                    modifier = Modifier.weight(1f),
                    label = "footprintTab"
                ) { tab ->
                    when (tab) {
                        0 -> PostmarkWallTab(
                            stats = stats,
                            palette = palette,
                            onBatchStampAll = {
                                HapticManager.stampImpact()
                                stats.unstampedTrips.forEach { trip ->
                                    val updated = trip.card.copy(
                                        payload = CardPayload.TrainTicket(trip.payload.copy(hasPostmark = true))
                                    )
                                    onUpdateCard(updated)
                                }
                            },
                            onInspectStamp = { HapticManager.cardTap(); inspectedStamp = it }
                        )
                        1 -> TripTimelineTab(
                            stats = stats,
                            palette = palette,
                            onInspectTrip = { HapticManager.cardTap(); inspectedTrip = it }
                        )
                        else -> CityRankingTab(
                            stats = stats,
                            palette = palette
                        )
                    }
                }
            }

            // Floating Bottom Poster CTA
            if (stats.trips.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accentBlue, Color(0xFF3E6FD8))
                            )
                        )
                        .clickable { HapticManager.cardTap(); showPosterSheet = true },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        L10n.tr("生成足迹收藏海报"),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }

    // Postmark Detail Dialog
    inspectedStamp?.let { stamp ->
        PostmarkDetailModal(
            stamp = stamp,
            palette = palette,
            onDismiss = { inspectedStamp = null }
        )
    }

    // Trip Quick Preview Dialog
    inspectedTrip?.let { trip ->
        TripQuickPreviewModal(
            trip = trip,
            palette = palette,
            onTogglePostmark = {
                HapticManager.stampImpact()
                val next = trip.payload.copy(hasPostmark = !trip.payload.hasPostmark)
                val updatedCard = trip.card.copy(payload = CardPayload.TrainTicket(next))
                onUpdateCard(updatedCard)
                inspectedTrip = trip.copy(card = updatedCard, payload = next)
            },
            onDismiss = { inspectedTrip = null }
        )
    }

    // Poster Generator Sheet
    if (showPosterSheet) {
        FootprintPosterPreviewSheet(
            stats = stats,
            onDismiss = { showPosterSheet = false }
        )
    }
}

@Composable
private fun YearPill(
    label: String,
    selected: Boolean,
    palette: FolioThemePalette,
    onClick: () -> Unit
) {
    Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) Color.White else palette.secondaryText,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) palette.accentBlue else palette.surface)
            .border(1.dp, if (selected) palette.accentBlue else palette.border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.dp)
    )
}

@Composable
private fun FootprintKpiTile(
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
private fun PostmarkWallTab(
    stats: RailwayFootprintStats,
    palette: FolioThemePalette,
    onBatchStampAll: () -> Unit,
    onInspectStamp: (PostmarkStampItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        if (stats.unstampedTrips.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentCrimson.copy(alpha = 0.12f))
                    .border(1.dp, palette.accentCrimson.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    L10n.fmt("有 %d 张车票尚未盖到达纪念邮戳", stats.unstampedTrips.size),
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
                        .clickable(onClick = onBatchStampAll)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        if (stats.postmarks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(38.dp))
                    Text(L10n.tr("还没有收集到到达邮戳"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
                    Text(L10n.tr("在火车票详情页或上方点击「一键补盖」即可盖章"), fontSize = 12.sp, color = palette.tertiaryText)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(top = 4.dp, bottom = 86.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(stats.postmarks, key = { it.id }) { stamp ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                            .clickable { onInspectStamp(stamp) }
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PostmarkBadgeView(
                            station = stamp.station,
                            dateText = stamp.latestDateText,
                            inkColor = stamp.inkStyle.color,
                            tiltDegrees = stamp.tiltDegrees,
                            size = 76.dp
                        )
                        Text(
                            stamp.city,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            L10n.fmt("到访 %d 次", stamp.visitCount),
                            fontSize = 10.5.sp,
                            color = palette.tertiaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PostmarkBadgeView(
    station: String,
    dateText: String,
    inkColor: Color,
    tiltDegrees: Float = -6f,
    size: Dp = 80.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .rotate(tiltDegrees),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                color = inkColor.copy(alpha = 0.08f),
                radius = r - 2f,
                center = center
            )
            drawCircle(
                color = inkColor,
                radius = r - 3f,
                center = center,
                style = Stroke(width = 2.6f)
            )
            drawCircle(
                color = inkColor.copy(alpha = 0.72f),
                radius = r - 8.5f,
                center = center,
                style = Stroke(
                    width = 1.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f)
                )
            )
            drawLine(
                color = inkColor.copy(alpha = 0.55f),
                start = Offset(center.x - r * 0.65f, center.y - r * 0.25f),
                end = Offset(center.x + r * 0.65f, center.y - r * 0.25f),
                strokeWidth = 1f
            )
            drawLine(
                color = inkColor.copy(alpha = 0.55f),
                start = Offset(center.x - r * 0.65f, center.y + r * 0.25f),
                end = Offset(center.x + r * 0.65f, center.y + r * 0.25f),
                strokeWidth = 1f
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "ARRIVED",
                fontSize = (size.value * 0.09f).sp,
                fontWeight = FontWeight.Bold,
                color = inkColor.copy(alpha = 0.78f),
                letterSpacing = 0.8.sp
            )
            Text(
                text = station.take(5),
                fontSize = (size.value * 0.165f).sp,
                fontWeight = FontWeight.Black,
                color = inkColor,
                maxLines = 1
            )
            Text(
                text = dateText,
                fontSize = (size.value * 0.105f).sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = inkColor.copy(alpha = 0.86f)
            )
        }
    }
}

@Composable
private fun TripTimelineTab(
    stats: RailwayFootprintStats,
    palette: FolioThemePalette,
    onInspectTrip: (TrainTripRecord) -> Unit
) {
    if (stats.monthlyGroups.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(L10n.tr("暂无铁路行程记录"), fontSize = 14.sp, color = palette.secondaryText)
        }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        stats.monthlyGroups.forEach { group ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(group.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                    Text(L10n.fmt("%d 程", group.trips.size), fontSize = 12.sp, color = palette.tertiaryText)
                }
                group.trips.forEach { trip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                            .clickable { onInspectTrip(trip) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    trip.payload.trainNumber.ifBlank { "--" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.accentBlue
                                )
                                Text(
                                    "${trip.payload.departureStation} → ${trip.payload.arrivalStation}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primaryText
                                )
                            }
                            Text(
                                "${trip.payload.formattedDate} · ${trip.payload.seatClass} · ${trip.payload.carriage}${trip.payload.seatNumber}",
                                fontSize = 11.5.sp,
                                color = palette.secondaryText
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                trip.payload.formattedPrice,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = palette.primaryText
                            )
                            if (trip.payload.hasPostmark) {
                                Text(
                                    L10n.tr("已盖戳"),
                                    fontSize = 10.sp,
                                    color = palette.accentCrimson,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CityRankingTab(
    stats: RailwayFootprintStats,
    palette: FolioThemePalette
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Train Type Distribution
        if (stats.trainTypeSummaries.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(L10n.tr("车型分布"), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                stats.trainTypeSummaries.forEach { summary ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(summary.label, fontSize = 12.5.sp, color = palette.primaryText)
                            Text(
                                "${summary.count} (${(summary.ratio * 100).toInt()}%)",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.secondaryText
                            )
                        }
                        LinearProgressIndicator(
                            progress = { summary.ratio.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = palette.accentBlue,
                            trackColor = palette.surfaceStrong
                        )
                    }
                }
            }
        }

        // City Ranking
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.LocationCity, contentDescription = null, tint = palette.accentMint, modifier = Modifier.size(16.dp))
                Text(L10n.tr("城市到访排行"), fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
            }
            if (stats.citySummaries.isEmpty()) {
                Text(L10n.tr("暂无城市统计数据"), fontSize = 13.sp, color = palette.secondaryText)
            } else {
                stats.citySummaries.forEachIndexed { idx, city ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                "#${idx + 1}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (idx < 3) palette.accentGold else palette.tertiaryText,
                                modifier = Modifier.width(26.dp)
                            )
                            Column {
                                Text(city.city, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                                Text(
                                    city.stations.joinToString(" · "),
                                    fontSize = 11.sp,
                                    color = palette.tertiaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            L10n.fmt("%d 次", city.visitCount),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentMint
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostmarkDetailModal(
    stamp: PostmarkStampItem,
    palette: FolioThemePalette,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(palette.sheetBackground)
                .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PostmarkBadgeView(
                station = stamp.station,
                dateText = stamp.latestDateText,
                inkColor = stamp.inkStyle.color,
                tiltDegrees = stamp.tiltDegrees,
                size = 128.dp
            )
            Text(stamp.station, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
            Text(
                L10n.fmt("%s · 累计抵达 %d 次 · 最近日期 %s", stamp.city, stamp.visitCount, stamp.latestDateText),
                fontSize = 12.5.sp,
                color = palette.secondaryText,
                textAlign = TextAlign.Center
            )
            Text(
                "${stamp.latestTrip.payload.trainNumber} · ${stamp.latestTrip.payload.departureStation} → ${stamp.latestTrip.payload.arrivalStation}",
                fontSize = 12.5.sp,
                color = palette.accentBlue,
                fontWeight = FontWeight.SemiBold
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfaceStrong)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(L10n.tr("关闭"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
            }
        }
    }
}

@Composable
private fun TripQuickPreviewModal(
    trip: TrainTripRecord,
    palette: FolioThemePalette,
    onTogglePostmark: () -> Unit,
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
            TrainTicketFrontView(
                card = trip.card,
                payload = trip.payload,
                modifier = Modifier.fillMaxWidth().aspectRatio(1.586f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.accentCrimson.copy(alpha = 0.16f))
                        .border(1.dp, palette.accentCrimson.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onTogglePostmark)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (trip.payload.hasPostmark) L10n.tr("取消到达邮戳") else L10n.tr("盖到达纪念邮戳"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentCrimson
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(0.6f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceStrong)
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(L10n.tr("完成"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                }
            }
        }
    }
}

@Composable
fun FootprintPosterPreviewSheet(
    stats: RailwayFootprintStats,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedLayout by remember { mutableStateOf(FootprintPosterLayout.SUMMARY_POSTER) }
    var selectedTheme by remember { mutableStateOf(FootprintPosterTheme.DARK_GALLERY) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var saveFeedback by remember { mutableStateOf<String?>(null) }
    var showPaywall by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { renderedBitmap?.recycle() }
    }

    LaunchedEffect(selectedLayout, selectedTheme, stats) {
        isRendering = true
        val old = renderedBitmap
        val bmp = FootprintPosterEngine.renderBitmap(stats, selectedTheme, selectedLayout)
        renderedBitmap = bmp
        old?.recycle()
        isRendering = false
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
                Text(L10n.tr("足迹收藏海报工坊"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.surface)
                        .border(1.dp, palette.border, CircleShape)
                        .clickable { HapticManager.cardTap(); onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp))
                }
            }

            // Layout selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FootprintPosterLayout.entries.forEach { layout ->
                    val isSelected = selectedLayout == layout
                    val needsPro = layout == FootprintPosterLayout.TICKET_STRIP && !FolioStoreManager.isProUnlocked
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isSelected) palette.accentBlue else Color.Transparent)
                            .clickable {
                                HapticManager.cardTap()
                                if (needsPro) showPaywall = true else selectedLayout = layout
                            }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (needsPro) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFFFAD161), modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            layout.displayName,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else palette.primaryText
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 6 Themes selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FootprintPosterTheme.entries.forEach { theme ->
                    val isSelected = selectedTheme == theme
                    val needsPro = theme != FootprintPosterTheme.DARK_GALLERY && !FolioStoreManager.isProUnlocked
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) palette.accentBlue else palette.surface)
                            .border(1.dp, if (isSelected) palette.accentBlue else palette.border, CircleShape)
                            .clickable {
                                HapticManager.cardTap()
                                if (needsPro) showPaywall = true else selectedTheme = theme
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(theme.backgroundColors))
                                .border(0.8.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                        )
                        Text(
                            theme.displayName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) Color.White else palette.primaryText
                        )
                        if (needsPro) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFFFAD161), modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Poster preview
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = renderedBitmap
                if (isRendering || bmp == null) {
                    CircularProgressIndicator(color = palette.accentBlue)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Footprint Poster",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            saveFeedback?.let { msg ->
                Text(
                    msg,
                    fontSize = 12.sp,
                    color = palette.accentMint,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
            }

            // Bottom Save & Share bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .border(0.5.dp, palette.border)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceStrong)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .clickable(enabled = renderedBitmap != null) {
                            val bmp = renderedBitmap ?: return@clickable
                            scope.launch {
                                val res = FootprintPosterEngine.saveToGallery(context, bmp)
                                if (res.isSuccess) {
                                    HapticManager.success()
                                    saveFeedback = L10n.tr("已保存高清海报到系统相册（Pictures/Foliot）")
                                } else {
                                    saveFeedback = res.exceptionOrNull()?.message ?: L10n.tr("保存失败")
                                }
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.tr("存到相册"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accentBlue)
                        .clickable(enabled = renderedBitmap != null) {
                            HapticManager.cardTap()
                            renderedBitmap?.let { bmp ->
                                FootprintPosterEngine.sharePoster(context, bmp, L10n.tr("我的 Foliot 铁路足迹海报"))
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.IosShare, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.tr("分享海报"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }

    if (showPaywall) {
        FolioProPaywallSheet(
            trigger = ProFeatureTrigger.POSTER_THEMES,
            onDismiss = { showPaywall = false }
        )
    }
}
