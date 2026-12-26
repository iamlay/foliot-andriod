package com.iamlay.folio.features.deck

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.MovieTicketPayload
import com.iamlay.folio.core.motion.FolioMotion
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.motion.MotionManager
import com.iamlay.folio.core.motion.motionTilt
import com.iamlay.folio.core.print.PrintableTicketItem
import com.iamlay.folio.core.theme.folioPalette
import com.iamlay.folio.features.cardtypes.CardFrontRouterView
import com.iamlay.folio.features.cardtypes.giftcard.GiftCardBackView
import com.iamlay.folio.features.cardtypes.movieticket.MovieTicketBackView
import com.iamlay.folio.features.cardtypes.trainticket.TrainTicketBackView
import com.iamlay.folio.features.editor.CardEditorSheet
import com.iamlay.folio.features.printstudio.TicketPrintPreviewSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CardDetailOverlay(
    card: FolioCard,
    allTickets: List<PrintableTicketItem>,
    onUpdate: (FolioCard) -> Unit,
    onDelete: (FolioCard) -> Unit,
    onReplayMoviePrint: ((FolioCard, MovieTicketPayload) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var isMotionReady by remember { mutableStateOf(false) }
    var isFlipped by remember { mutableStateOf(false) }
    var isUnlocked by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var chromeVisible by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }
    var copyToastMessage by remember { mutableStateOf<String?>(null) }
    var showPrintSheet by remember { mutableStateOf(false) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = FolioMotion.flipSpring(),
        label = "cardFlip"
    )
    val entryScale by animateFloatAsState(
        targetValue = if (chromeVisible && !isDismissing) 1f else 0.92f,
        animationSpec = FolioMotion.heroSpring(),
        label = "heroScale"
    )
    val chromeAlpha by animateFloatAsState(
        targetValue = if (chromeVisible && !isDismissing) 1f else 0f,
        animationSpec = tween(220),
        label = "chromeAlpha"
    )

    DisposableEffect(Unit) {
        var token: String? = null
        val job = scope.launch {
            chromeVisible = true
            delay(300L)
            if (!isDismissing) {
                isMotionReady = true
                token = MotionManager.beginUpdates()
            }
        }
        onDispose {
            job.cancel()
            token?.let { MotionManager.endUpdates(it) }
        }
    }

    fun showToast(msg: String) {
        copyToastMessage = msg
        scope.launch {
            delay(1600L)
            if (copyToastMessage == msg) copyToastMessage = null
        }
    }

    fun triggerDismiss() {
        if (isDismissing) return
        isDismissing = true
        HapticManager.cardTap()
        isUnlocked = false
        chromeVisible = false
        scope.launch {
            delay(180L)
            onDismiss()
        }
    }

    fun flipCard() {
        if (isDismissing) return
        HapticManager.cardFlip()
        isFlipped = !isFlipped
    }

    val dragFade = (1f - minOf(0.75f, abs(dragOffsetPx) / with(density) { 450.dp.toPx() })).coerceIn(0f, 1f)
    val scrimColor = if (palette.isLight) Color.Black.copy(alpha = 0.42f * chromeAlpha * dragFade)
    else Color.Black.copy(alpha = 0.76f * chromeAlpha * dragFade)
    val dismissThresholdPx = with(density) { 120.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scrimColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { triggerDismiss() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 3D Flippable Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset { IntOffset(0, dragOffsetPx.roundToInt()) }
                    .scale(entryScale)
                    .motionTilt(enabled = isMotionReady && !isDismissing)
                    .pointerInput(isDismissing) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragOffsetPx > dismissThresholdPx) {
                                    triggerDismiss()
                                } else {
                                    dragOffsetPx = 0f
                                }
                            },
                            onDragCancel = { dragOffsetPx = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (!isDismissing) {
                                    val next = dragOffsetPx + dragAmount * 0.72f
                                    dragOffsetPx = next.coerceAtLeast(0f)
                                }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { flipCard() }
                    .graphicsLayer {
                        rotationY = flipRotation
                        cameraDistance = 14f * density.density
                    }
            ) {
                if (flipRotation <= 90f) {
                    CardFrontRouterView(
                        card = card,
                        useMotion = isMotionReady && !isFlipped && !isDismissing
                    )
                } else {
                    Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                        when (val p = card.payload) {
                            is CardPayload.GiftCard -> GiftCardBackView(
                                card = card,
                                payload = p.value,
                                isUnlocked = isUnlocked,
                                onUnlockedChange = { isUnlocked = it },
                                onCopy = { showToast(L10n.tr("兑换码已复制")) },
                                onToggleUsed = {
                                    HapticManager.stampImpact()
                                    val updated = if (card.status == CardStatus.USED) {
                                        card.copy(status = CardStatus.ACTIVE, redeemedDateEpochMillis = null)
                                    } else {
                                        card.copy(status = CardStatus.USED, redeemedDateEpochMillis = System.currentTimeMillis())
                                    }
                                    onUpdate(updated)
                                }
                            )
                            is CardPayload.TrainTicket -> TrainTicketBackView(
                                card = card,
                                payload = p.value,
                                onTogglePostmark = {
                                    HapticManager.stampImpact()
                                    val updated = card.copy(
                                        payload = CardPayload.TrainTicket(p.value.copy(hasPostmark = !p.value.hasPostmark))
                                    )
                                    onUpdate(updated)
                                },
                                onPrintPreview = {
                                    HapticManager.cardTap()
                                    showPrintSheet = true
                                }
                            )
                            is CardPayload.MovieTicket -> MovieTicketBackView(
                                card = card,
                                payload = p.value,
                                onToggleStamp = {
                                    HapticManager.stampImpact()
                                    val updated = card.copy(
                                        payload = CardPayload.MovieTicket(p.value.copy(hasWatchedStamp = !p.value.hasWatchedStamp))
                                    )
                                    onUpdate(updated)
                                },
                                onToggleStubTear = {
                                    HapticManager.printerTear()
                                    val updated = card.copy(
                                        payload = CardPayload.MovieTicket(p.value.copy(isStubTorn = !p.value.isStubTorn))
                                    )
                                    onUpdate(updated)
                                },
                                onUpdateRating = { rating ->
                                    val updated = card.copy(
                                        payload = CardPayload.MovieTicket(p.value.copy(rating = rating))
                                    )
                                    onUpdate(updated)
                                },
                                onReplayPrint = {
                                    HapticManager.cardTap()
                                    triggerDismiss()
                                    scope.launch {
                                        delay(240L)
                                        onReplayMoviePrint?.invoke(card, p.value)
                                    }
                                },
                                onPrintPreview = {
                                    HapticManager.cardTap()
                                    showPrintSheet = true
                                },
                                onCopyTicketCode = { showToast(L10n.tr("取票码已复制")) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Controls Pill Row
            Row(
                modifier = Modifier.alpha(chromeAlpha),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.chromePillFill)
                        .border(0.8.dp, palette.chromePillBorder, CircleShape)
                        .clickable { flipCard() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.FlipCameraAndroid, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isFlipped) L10n.tr("查看正面") else L10n.tr("翻转背面"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.chromePillFill)
                        .border(0.8.dp, palette.chromePillBorder, CircleShape)
                        .clickable { HapticManager.cardTap(); showEditSheet = true }
                        .padding(horizontal = 15.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                    Text(L10n.tr("编辑"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.chromePillFill)
                        .border(0.8.dp, palette.chromePillBorder, CircleShape)
                        .clickable { HapticManager.cardTap(); showDeleteConfirm = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = L10n.tr("删除卡片"), tint = palette.accentDestructive, modifier = Modifier.size(18.dp))
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(palette.chromePillFill)
                        .border(0.8.dp, palette.chromePillBorder, CircleShape)
                        .clickable { triggerDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = L10n.tr("关闭"), tint = palette.primaryText, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = if (isFlipped) L10n.tr("轻点卡片翻回正面 · 下拉收起") else L10n.tr("轻点卡片翻转查看敏感信息 / 印章与打印"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.72f * chromeAlpha)
            )
        }

        // Copy toast
        AnimatedVisibility(
            visible = copyToastMessage != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 44.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.chromePillFill)
                    .border(0.8.dp, palette.chromePillBorder, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = palette.accentMint, modifier = Modifier.size(16.dp))
                Text(copyToastMessage.orEmpty(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(L10n.fmt("将「%s」移入废纸篓？", card.title)) },
            text = { Text(L10n.tr("卡片将在废纸篓保留 30 天，期间随时可以恢复。")) },
            confirmButton = {
                TextButton(onClick = {
                    HapticManager.stampImpact()
                    showDeleteConfirm = false
                    onDelete(card)
                }) {
                    Text(L10n.tr("移入废纸篓"), color = palette.accentDestructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(L10n.tr("取消")) }
            }
        )
    }

    if (showEditSheet) {
        CardEditorSheet(
            existingCard = card,
            onSave = { updated ->
                onUpdate(updated)
                showEditSheet = false
            },
            onDelete = { deleted ->
                showEditSheet = false
                onDelete(deleted)
            },
            onDismiss = { showEditSheet = false }
        )
    }

    if (showPrintSheet && (card.category == CardCategory.TRAIN_TICKET || card.category == CardCategory.MOVIE_TICKET)) {
        TicketPrintPreviewSheet(
            currentCard = card,
            allTickets = allTickets,
            onDismiss = { showPrintSheet = false }
        )
    }
}
