package com.iamlay.folio.features.deck

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.motion.FolioMotion
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.theme.FolioThemePalette
import java.util.UUID

data class BatchUndoSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val message: String,
    val previousCards: List<FolioCard>,
    val wasDeletion: Boolean
)

enum class DeckSmartSelectRule {
    UNSTAMPED, ACTIVE, USED, EXPIRED
}

@Composable
fun DeckSelectionCheckBadge(
    isSelected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1.0f,
        animationSpec = FolioMotion.deckSpring(),
        label = "checkScale"
    )
    Box(
        modifier = modifier
            .scale(scale)
            .size(24.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(if (isSelected) accentColor else Color.Black.copy(alpha = 0.42f))
            .border(1.8.dp, Color.White.copy(alpha = if (isSelected) 0.96f else 0.78f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
fun DeckSmartSelectBar(
    items: List<FolioCard>,
    supportsStamp: Boolean,
    palette: FolioThemePalette,
    onSelectRule: (DeckSmartSelectRule) -> Unit
) {
    val unstampedCount = items.count { card ->
        when (val p = card.payload) {
            is CardPayload.TrainTicket -> !p.value.hasPostmark
            is CardPayload.MovieTicket -> !p.value.hasWatchedStamp
            is CardPayload.GiftCard -> false
        }
    }
    val activeCount = items.count { it.status == CardStatus.ACTIVE }
    val usedCount = items.count { it.status == CardStatus.USED }
    val expiredCount = items.count { it.status == CardStatus.EXPIRED }

    Column(modifier = Modifier.fillMaxWidth().background(palette.canvasTop.copy(alpha = 0.92f))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(L10n.tr("快选"), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.tertiaryText)
            if (supportsStamp && unstampedCount > 0) {
                SmartSelectPill(L10n.fmt("未盖印章 (%d)", unstampedCount), palette) { onSelectRule(DeckSmartSelectRule.UNSTAMPED) }
            }
            if (activeCount > 0) {
                SmartSelectPill(L10n.fmt("待使用 (%d)", activeCount), palette) { onSelectRule(DeckSmartSelectRule.ACTIVE) }
            }
            if (usedCount > 0) {
                SmartSelectPill(L10n.fmt("已使用 (%d)", usedCount), palette) { onSelectRule(DeckSmartSelectRule.USED) }
            }
            if (expiredCount > 0) {
                SmartSelectPill(L10n.fmt("已过期 (%d)", expiredCount), palette) { onSelectRule(DeckSmartSelectRule.EXPIRED) }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = palette.border.copy(alpha = 0.45f))
    }
}

@Composable
private fun SmartSelectPill(title: String, palette: FolioThemePalette, onClick: () -> Unit) {
    Text(
        text = title,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.primaryText.copy(alpha = 0.88f),
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.surfaceStrong)
            .border(0.7.dp, palette.border, CircleShape)
            .clickable { HapticManager.cardTap(); onClick() }
            .padding(horizontal = 11.dp, vertical = 5.5.dp)
    )
}

@Composable
fun DeckBatchActionDock(
    selectedCards: List<FolioCard>,
    palette: FolioThemePalette,
    onBatchStamp: (Boolean) -> Unit,
    onBatchStatus: (CardStatus) -> Unit,
    onBatchToggleMovieStubTear: (Boolean) -> Unit,
    onBatchDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDisabled = selectedCards.isEmpty()
    val stampable = selectedCards.filter { it.category == CardCategory.TRAIN_TICKET || it.category == CardCategory.MOVIE_TICKET }
    val supportsStamp = stampable.isNotEmpty()
    val allStamped = supportsStamp && stampable.all { c ->
        when (val p = c.payload) {
            is CardPayload.TrainTicket -> p.value.hasPostmark
            is CardPayload.MovieTicket -> p.value.hasWatchedStamp
            is CardPayload.GiftCard -> false
        }
    }
    val selectedMovies = selectedCards.filter { it.category == CardCategory.MOVIE_TICKET }
    val allMoviesTorn = selectedMovies.isNotEmpty() && selectedMovies.all { c ->
        (c.payload as? CardPayload.MovieTicket)?.value?.isStubTorn == true
    }

    var menuExpanded by remember { mutableStateOf(false) }
    val dockShape = RoundedCornerShape(22.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .shadow(16.dp, dockShape, ambientColor = palette.pocketShadow)
            .clip(dockShape)
            .background(palette.chromePillFill)
            .border(0.9.dp, palette.chromePillBorder, dockShape)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (supportsStamp) {
            val shouldAdd = !allStamped
            DockActionButton(
                icon = if (shouldAdd) Icons.Filled.Verified else Icons.Outlined.Verified,
                title = if (shouldAdd) L10n.tr("加盖印章") else L10n.tr("移除印章"),
                tint = if (shouldAdd) palette.accentCrimson else palette.secondaryText,
                fill = if (shouldAdd) palette.accentCrimson.copy(alpha = if (palette.isLight) 0.12f else 0.18f) else palette.surfaceStrong,
                enabled = !isDisabled,
                modifier = Modifier.weight(1f),
                onClick = { onBatchStamp(shouldAdd) }
            )
        }

        DockActionButton(
            icon = Icons.Filled.CheckCircle,
            title = L10n.tr("已使用"),
            tint = palette.accentMint,
            fill = palette.accentMint.copy(alpha = if (palette.isLight) 0.12f else 0.16f),
            enabled = !isDisabled,
            modifier = Modifier.weight(1f),
            onClick = { onBatchStatus(CardStatus.USED) }
        )

        DockActionButton(
            icon = Icons.Filled.Schedule,
            title = L10n.tr("已过期"),
            tint = palette.accentGold,
            fill = palette.accentGold.copy(alpha = if (palette.isLight) 0.14f else 0.16f),
            enabled = !isDisabled,
            modifier = Modifier.weight(1f),
            onClick = { onBatchStatus(CardStatus.EXPIRED) }
        )

        Box {
            Column(
                modifier = Modifier
                    .width(54.dp)
                    .height(50.dp)
                    .alpha(if (isDisabled) 0.36f else 1f)
                    .clip(RoundedCornerShape(15.dp))
                    .background(palette.surfaceStrong)
                    .clickable(enabled = !isDisabled) { menuExpanded = true },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.MoreHoriz, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                Text(L10n.tr("更多"), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
            }

            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text(L10n.tr("恢复为待使用")) },
                    leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                    onClick = { menuExpanded = false; onBatchStatus(CardStatus.ACTIVE) }
                )
                DropdownMenuItem(
                    text = { Text(L10n.tr("统一设为已归档")) },
                    leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                    onClick = { menuExpanded = false; onBatchStatus(CardStatus.ARCHIVED) }
                )
                if (supportsStamp) {
                    DropdownMenuItem(
                        text = { Text(L10n.tr("统一移除印章")) },
                        leadingIcon = { Icon(Icons.Outlined.Verified, contentDescription = null) },
                        onClick = { menuExpanded = false; onBatchStamp(false) }
                    )
                }
                if (selectedMovies.isNotEmpty()) {
                    val shouldTear = !allMoviesTorn
                    DropdownMenuItem(
                        text = { Text(if (shouldTear) L10n.tr("统一撕离电影票副券") else L10n.tr("统一复原电影票副券")) },
                        leadingIcon = { Icon(Icons.Filled.ContentCut, contentDescription = null) },
                        onClick = { menuExpanded = false; onBatchToggleMovieStubTear(shouldTear) }
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(L10n.fmt("批量移入废纸篓 (%d)", selectedCards.size), color = palette.accentDestructive) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = palette.accentDestructive) },
                    onClick = { menuExpanded = false; onBatchDelete() }
                )
            }
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    title: String,
    tint: Color,
    fill: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(50.dp)
            .alpha(if (enabled) 1f else 0.36f)
            .clip(RoundedCornerShape(15.dp))
            .background(fill)
            .clickable(enabled = enabled) { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(title, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
