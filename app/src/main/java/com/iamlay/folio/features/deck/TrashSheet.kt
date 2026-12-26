package com.iamlay.folio.features.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.theme.folioPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashSheet(
    trashedCards: List<FolioCard>,
    onRestore: (FolioCard) -> Unit,
    onPermanentDelete: (FolioCard) -> Unit,
    onEmptyTrash: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    var showEmptyConfirm by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<FolioCard?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.sheetBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (trashedCards.isNotEmpty()) {
                    Text(
                        text = L10n.tr("清空"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accentDestructive,
                        modifier = Modifier.clickable { showEmptyConfirm = true }.padding(4.dp)
                    )
                } else {
                    Spacer(Modifier.width(40.dp))
                }

                Text(L10n.tr("废纸篓"), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)

                Text(
                    text = L10n.tr("完成"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accentBlue,
                    modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                )
            }

            if (trashedCards.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(L10n.tr("废纸篓是空的"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = L10n.tr("删除的卡片会在这里保留 30 天，期间随时可以恢复。"),
                        fontSize = 13.sp,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trashedCards, key = { it.id }) { card ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surface)
                                .border(0.8.dp, palette.border, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(card.theme.gradientColors)),
                                contentAlignment = Alignment.Center
                            ) {
                                val icon = when (card.category) {
                                    CardCategory.GIFT_CARD -> Icons.Filled.CardGiftcard
                                    CardCategory.TRAIN_TICKET -> Icons.Filled.Train
                                    CardCategory.MOVIE_TICKET -> Icons.Filled.ConfirmationNumber
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (card.theme.isLightSurface) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(card.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = L10n.fmt("%s · 剩余 %d 天", card.subtitle, card.daysUntilPermanentDeletion),
                                    fontSize = 12.sp,
                                    color = palette.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Text(
                                text = L10n.tr("恢复"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentBlue,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.accentBlue.copy(alpha = 0.16f))
                                    .clickable { HapticManager.success(); onRestore(card) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )

                            Icon(
                                imageVector = Icons.Filled.DeleteForever,
                                contentDescription = L10n.tr("彻底删除"),
                                tint = palette.accentDestructive,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable { pendingDelete = card }
                            )
                        }
                    }

                    item {
                        Text(
                            text = L10n.tr("卡片在废纸篓保留 30 天后将自动彻底清除。"),
                            fontSize = 12.sp,
                            color = palette.tertiaryText,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(L10n.fmt("彻底删除「%s」？", card.title)) },
            text = { Text(L10n.tr("彻底删除后将无法恢复。")) },
            confirmButton = {
                TextButton(onClick = {
                    HapticManager.stampImpact()
                    onPermanentDelete(card)
                    pendingDelete = null
                }) {
                    Text(L10n.tr("彻底删除"), color = palette.accentDestructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(L10n.tr("取消"))
                }
            }
        )
    }

    if (showEmptyConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirm = false },
            title = { Text(L10n.fmt("清空废纸篓中的所有 %d 张卡片？", trashedCards.size)) },
            text = { Text(L10n.tr("清空后所有已删除卡片将无法恢复。")) },
            confirmButton = {
                TextButton(onClick = {
                    HapticManager.stampImpact()
                    onEmptyTrash()
                    showEmptyConfirm = false
                }) {
                    Text(L10n.tr("全部彻底删除"), color = palette.accentDestructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirm = false }) {
                    Text(L10n.tr("取消"))
                }
            }
        )
    }
}
