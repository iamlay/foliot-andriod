package com.iamlay.folio.features.cardtypes.movieticket

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.South
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.MovieTicketPayload
import com.iamlay.folio.core.motion.FolioMotion
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.motion.ThermalPrinterAudioEngine
import com.iamlay.folio.core.storage.FolioPreferences
import com.iamlay.folio.core.theme.FolioThemePalette
import com.iamlay.folio.core.theme.folioPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class MovieRecordItem(
    val id: String,
    val card: FolioCard,
    val payload: MovieTicketPayload
)

private enum class PrinterPhase {
    WARMUP, PRINTING, STAMPING, READY_TO_TEAR, COLLECTING, ARCHIVED
}

@Composable
fun MovieTicketPrinterOverlay(
    items: List<MovieRecordItem>,
    movieCount: Int,
    existingMovieCards: List<FolioCard> = emptyList(),
    onComplete: () -> Unit
) {
    if (items.isEmpty()) return
    val palette = folioPalette()
    val isLight = palette.isLight
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var currentIndex by remember { mutableIntStateOf(0) }
    val tuckedQueueCards = remember { mutableStateListOf<FolioCard>() }
    var isReplaying by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(PrinterPhase.WARMUP) }
    var printStartNanos by remember { mutableLongStateOf(0L) }
    var frameNowNanos by remember { mutableLongStateOf(0L) }
    var lastTriggeredStep by remember { mutableIntStateOf(-1) }

    val cutterFlash = remember { Animatable(-0.25f) }
    var dragDistancePx by remember { mutableFloatStateOf(0f) }
    var hasTornTopEdge by remember { mutableStateOf(false) }
    var stampRevealed by remember { mutableStateOf(false) }
    var showTearBridge by remember { mutableStateOf(false) }
    var isTuckedBehindLip by remember { mutableStateOf(false) }
    var pocketBounce by remember { mutableStateOf(false) }
    var displayedCount by remember { mutableIntStateOf(maxOf(0, movieCount - items.size)) }
    var buttonPressed by remember { mutableStateOf(false) }
    var isSoundEnabled by remember { mutableStateOf(FolioPreferences.isPrinterSoundEnabled) }
    var visible by remember { mutableStateOf(false) }

    val tearLiftAnim = remember { Animatable(0f) }
    val tuckProgressAnim = remember { Animatable(0f) }
    val stampScaleAnim = remember { Animatable(2.0f) }
    val stampOpacityAnim = remember { Animatable(0f) }

    var sequenceJob by remember { mutableStateOf<Job?>(null) }

    val warmupSec = 0.30
    val feedSec = 1.64
    val totalSteps = 10
    val marqueeSegments = 14
    val tearThresholdPx = with(density) { 64.dp.toPx() }

    val activeItem = items[currentIndex.coerceIn(0, items.lastIndex)]
    val card = activeItem.card
    val payload = activeItem.payload
    val hasNextInQueue = currentIndex + 1 < items.size

    val backgroundPocketCards = remember(currentIndex, tuckedQueueCards.size, existingMovieCards) {
        val pendingIds = items.drop(currentIndex).map { it.id }.toSet()
        val combined = tuckedQueueCards.reversed() + existingMovieCards.filter { it.id !in pendingIds }
        combined.distinctBy { it.id }.take(2)
    }

    val overlayAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(220),
        label = "printerAlpha"
    )
    val machineOffsetY by animateDpAsState(
        targetValue = if (visible) 0.dp else (-44).dp,
        animationSpec = FolioMotion.deckSpring(),
        label = "machineSlide"
    )
    val pocketScale by animateFloatAsState(
        targetValue = if (pocketBounce) 1.045f else 1.0f,
        animationSpec = FolioMotion.deckSpring(),
        label = "pocketBounce"
    )

    fun resetPerTicketState() {
        hasTornTopEdge = false
        stampRevealed = false
        showTearBridge = false
        dragDistancePx = 0f
        isTuckedBehindLip = false
        pocketBounce = false
        scope.launch {
            tearLiftAnim.snapTo(0f)
            tuckProgressAnim.snapTo(0f)
            stampScaleAnim.snapTo(2.0f)
            stampOpacityAnim.snapTo(0f)
        }
    }

    fun runPrintSequence() {
        sequenceJob?.cancel()
        sequenceJob = scope.launch {
            // Phase 1: Warm-up
            printStartNanos = System.nanoTime()
            frameNowNanos = printStartNanos
            phase = PrinterPhase.WARMUP
            HapticManager.printerWarmup()
            delay((warmupSec * 1000).toLong())
            if (!isActive) return@launch

            // Phase 2: Stepper-motor thermal feed
            printStartNanos = System.nanoTime()
            frameNowNanos = printStartNanos
            lastTriggeredStep = -1
            phase = PrinterPhase.PRINTING
            delay((feedSec * 1000).toLong() + 40L)
            if (!isActive) return@launch

            // Phase 3: Cutter glint + crimson commemorative seal slam
            phase = PrinterPhase.STAMPING
            cutterFlash.snapTo(-0.25f)
            launch { cutterFlash.animateTo(1.15f, tween(260)) }
            ThermalPrinterAudioEngine.playCutterSnap()
            HapticManager.printerCutter()

            delay(150L)
            if (!isActive) return@launch

            stampRevealed = true
            stampScaleAnim.snapTo(2.0f)
            stampOpacityAnim.snapTo(0f)
            HapticManager.stampImpact()
            ThermalPrinterAudioEngine.playStampThud()
            launch { stampScaleAnim.animateTo(1.0f, spring(dampingRatio = 0.62f, stiffness = 520f)) }
            launch { stampOpacityAnim.animateTo(0.90f, tween(220)) }

            delay(250L)
            if (!isActive) return@launch

            // Phase 4: Reveal tear bridge & ready
            showTearBridge = true
            phase = PrinterPhase.READY_TO_TEAR
        }
    }

    fun skipToReadyToTear() {
        sequenceJob?.cancel()
        stampRevealed = true
        scope.launch {
            stampScaleAnim.snapTo(1.0f)
            stampOpacityAnim.snapTo(0.90f)
        }
        showTearBridge = true
        phase = PrinterPhase.READY_TO_TEAR
    }

    fun performTearAndCollect() {
        if (phase != PrinterPhase.READY_TO_TEAR) return
        sequenceJob?.cancel()

        phase = PrinterPhase.COLLECTING
        showTearBridge = false
        hasTornTopEdge = true
        dragDistancePx = 0f

        HapticManager.printerTear()
        ThermalPrinterAudioEngine.playPaperTear()

        sequenceJob = scope.launch {
            tearLiftAnim.animateTo(18f, spring(dampingRatio = 0.78f, stiffness = 620f))
            delay(80L)
            if (!isActive) return@launch

            isTuckedBehindLip = true
            ThermalPrinterAudioEngine.playPocketTuck()
            launch { tearLiftAnim.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 260f)) }
            tuckProgressAnim.animateTo(1.0f, spring(dampingRatio = 0.84f, stiffness = 240f))

            if (!isReplaying) {
                displayedCount = minOf(maxOf(1, movieCount), displayedCount + 1)
            }
            pocketBounce = true
            HapticManager.success()

            delay(180L)
            if (!isActive) return@launch
            pocketBounce = false

            if (hasNextInQueue) {
                if (tuckedQueueCards.none { it.id == card.id }) {
                    tuckedQueueCards.add(card)
                }
                delay(220L)
                if (!isActive) return@launch
                currentIndex += 1
                resetPerTicketState()
                runPrintSequence()
            } else {
                displayedCount = maxOf(1, movieCount)
                phase = PrinterPhase.ARCHIVED
            }
        }
    }

    fun replayCeremony() {
        sequenceJob?.cancel()
        isReplaying = true
        currentIndex = 0
        tuckedQueueCards.clear()
        resetPerTicketState()
        runPrintSequence()
    }

    fun finishImmediately() {
        sequenceJob?.cancel()
        HapticManager.cardTap()
        visible = false
        scope.launch {
            delay(180L)
            onComplete()
        }
    }

    fun handleHardwareButtonTap() {
        ThermalPrinterAudioEngine.playButtonClick()
        HapticManager.cardTap()
        buttonPressed = true
        scope.launch {
            delay(90L)
            buttonPressed = false
        }
        when (phase) {
            PrinterPhase.WARMUP, PrinterPhase.PRINTING, PrinterPhase.STAMPING -> skipToReadyToTear()
            PrinterPhase.READY_TO_TEAR -> performTearAndCollect()
            PrinterPhase.ARCHIVED -> replayCeremony()
            PrinterPhase.COLLECTING -> Unit
        }
    }

    // Drive smooth 60/120fps animation ticker during warmup & printing
    LaunchedEffect(phase) {
        if (phase == PrinterPhase.WARMUP || phase == PrinterPhase.PRINTING) {
            while (isActive && (phase == PrinterPhase.WARMUP || phase == PrinterPhase.PRINTING)) {
                withFrameNanos { now ->
                    frameNowNanos = now
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        ThermalPrinterAudioEngine.prepareIfNeeded()
        visible = true
        runPrintSequence()
    }

    DisposableEffect(Unit) {
        onDispose { sequenceJob?.cancel() }
    }

    // Compute stepper motor kinematics
    val elapsedSec = maxOf(0.0, (frameNowNanos - printStartNanos) / 1_000_000_000.0)
    val feedProgress: Float
    val lcdFillRatio: Float
    val stepIndex: Int
    val jitterXDp: Float
    val curlAngle: Float

    when (phase) {
        PrinterPhase.WARMUP -> {
            feedProgress = 0f
            lcdFillRatio = min(0.14, (elapsedSec / warmupSec) * 0.14).toFloat()
            stepIndex = -1
            jitterXDp = 0f
            curlAngle = 8f
        }
        PrinterPhase.PRINTING -> {
            val rawU = min(1.0, elapsedSec / feedSec)
            lcdFillRatio = (0.14 + rawU * 0.86).toFloat()
            val scaled = rawU * totalSteps
            val idx = min(totalSteps - 1, floor(scaled).toInt())
            val frac = scaled - idx
            val localEase = if (frac < 0.66) sin((frac / 0.66) * (PI / 2.0)) else 1.0
            val stepped = min(1.0, (idx + localEase) / totalSteps)
            feedProgress = stepped.toFloat()
            stepIndex = idx
            jitterXDp = if (frac < 0.62 && rawU < 1.0) (sin(elapsedSec * 92.0) * 0.55).toFloat() else 0f
            curlAngle = ((1.0 - stepped) * 8.0).toFloat()
        }
        else -> {
            feedProgress = 1f
            lcdFillRatio = 1f
            stepIndex = totalSteps
            jitterXDp = 0f
            curlAngle = 0f
        }
    }

    LaunchedEffect(stepIndex, phase) {
        if (phase == PrinterPhase.PRINTING && stepIndex > lastTriggeredStep && stepIndex < totalSteps) {
            lastTriggeredStep = stepIndex
            HapticManager.printerStep(if (stepIndex % 2 == 0) 0.34f else 0.26f)
            ThermalPrinterAudioEngine.playStep(stepIndex)
        }
    }

    val resistedDragDp = with(density) {
        val raw = if (dragDistancePx <= 0f) 0f
        else if (dragDistancePx < tearThresholdPx) dragDistancePx * 0.54f
        else tearThresholdPx * 0.54f + (dragDistancePx - tearThresholdPx) * 0.82f
        raw.toDp()
    }
    val pullRatio = (dragDistancePx / tearThresholdPx).coerceIn(0f, 1f)
    val dragTiltDeg = pullRatio * 2.4f

    val displayPayload = remember(payload, stampRevealed) {
        if (payload.hasWatchedStamp && !stampRevealed) payload.copy(hasWatchedStamp = false) else payload
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(overlayAlpha)
            .background(Brush.verticalGradient(listOf(palette.canvasTop, palette.canvasBottom)))
    ) {
        // Subtle cinema projection bloom
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accentGold.copy(alpha = if (isLight) 0.08f else 0.11f),
                        palette.accentBlue.copy(alpha = if (isLight) 0.03f else 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.34f),
                    radius = 340.dp.toPx()
                ),
                center = Offset(size.width * 0.5f, size.height * 0.34f),
                radius = 340.dp.toPx()
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            val stageWidth = maxWidth
            val stageHeight = maxHeight
            val ticketWidth = minOf(stageWidth - 44.dp, 346.dp)
            val ticketHeight = ticketWidth / 1.586f

            val topNavHeight = 52.dp
            val machineTopY = topNavHeight + 12.dp
            val machineHeight = 148.dp
            val slotLineY = machineTopY + machineHeight - 13.dp
            val pocketWidth = minOf(stageWidth - 72.dp, 290.dp)
            val pocketHeight = 114.dp
            val pocketTopY = maxOf(slotLineY + ticketHeight + 30.dp, stageHeight - 180.dp)
            val pocketCenterY = pocketTopY + pocketHeight / 2f

            // MARK: - Top Navigation Bar (zIndex 20)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .zIndex(20f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.chromePillFill)
                        .border(0.8.dp, palette.chromePillBorder, CircleShape)
                        .clickable { finishImmediately() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, contentDescription = L10n.tr("关闭出票机"), tint = palette.primaryText, modifier = Modifier.size(17.dp))
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surface)
                        .border(0.8.dp, palette.border, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.ConfirmationNumber, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(14.dp))
                    Text(L10n.tr("电影出票机"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                    if (items.size > 1) {
                        Text(
                            text = "${minOf(currentIndex + 1, items.size)}/${items.size}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = palette.accentGold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.accentGold.copy(alpha = if (isLight) 0.14f else 0.18f))
                                .padding(horizontal = 6.5.dp, vertical = 2.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.chromePillFill)
                        .border(0.8.dp, palette.chromePillBorder, CircleShape)
                        .clickable {
                            isSoundEnabled = !isSoundEnabled
                            FolioPreferences.isPrinterSoundEnabled = isSoundEnabled
                            HapticManager.cardTap()
                            if (isSoundEnabled) {
                                ThermalPrinterAudioEngine.prepareIfNeeded()
                                ThermalPrinterAudioEngine.playButtonClick()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSoundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = null,
                        tint = if (isSoundEnabled) palette.primaryText else palette.tertiaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // MARK: - Archived Caption (zIndex 1)
            AnimatedVisibility(
                visible = phase == PrinterPhase.ARCHIVED,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = slotLineY + 48.dp)
                    .zIndex(1f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 28.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = palette.accentMint, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (items.size > 1) L10n.fmt("共 %d 张电影票已全部收好", items.size) else L10n.tr("这张电影票已收好"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                    }
                    Text(
                        text = L10n.tr("可再次点击「打印」重温出票，票夹只保留一份"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // MARK: - Folder Pocket BACK Layer (zIndex 2)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = pocketTopY)
                    .scale(pocketScale)
                    .zIndex(2f)
            ) {
                FoliotFolderPocketBack(
                    width = pocketWidth,
                    height = pocketHeight,
                    backgroundCards = backgroundPocketCards,
                    palette = palette
                )
            }

            // MARK: - Emerging / Tearing / Tucking Ticket Layer (zIndex 8 before tuck, 3 behind lip!)
            val currentBridgeHeight = if (showTearBridge) 26.dp else 0.dp
            val hangingTopY = slotLineY + currentBridgeHeight + resistedDragDp
            val hiddenTopY = slotLineY - ticketHeight - 10.dp
            val feedTopY = hiddenTopY + (hangingTopY - hiddenTopY) * feedProgress

            val tuckProgress = tuckProgressAnim.value
            val tearLift = tearLiftAnim.value.dp
            val targetTopY = pocketCenterY - pocketHeight * 0.26f - ticketHeight / 2f
            val activeTopY = if (phase == PrinterPhase.COLLECTING || phase == PrinterPhase.ARCHIVED) {
                feedTopY + tearLift + (targetTopY - feedTopY) * tuckProgress
            } else {
                feedTopY
            }
            val activeScale = if (phase == PrinterPhase.COLLECTING || phase == PrinterPhase.ARCHIVED) {
                1f - 0.44f * tuckProgress
            } else 1f
            val activeRotation = if (phase == PrinterPhase.COLLECTING || phase == PrinterPhase.ARCHIVED) {
                (-2.2 * sin(tuckProgress * PI)).toFloat()
            } else dragTiltDeg

            val clipBelowSlot = phase != PrinterPhase.COLLECTING && phase != PrinterPhase.ARCHIVED

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(if (isTuckedBehindLip) 3f else 8f)
                    .padding(top = if (clipBelowSlot) slotLineY else 0.dp)
                    .clipToBounds()
            ) {
                val localOffsetShift = if (clipBelowSlot) slotLineY else 0.dp

                // 35mm Film-Motif Perforated Tear Bridge
                if (showTearBridge && phase == PrinterPhase.READY_TO_TEAR) {
                    CinemaFilmTearBridge(
                        width = ticketWidth - 8.dp,
                        isDarkPaper = !card.theme.isLightSurface,
                        paperColor = card.theme.gradientColors.firstOrNull() ?: Color.White,
                        pullRatio = pullRatio,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (slotLineY - localOffsetShift) + resistedDragDp * 0.45f)
                    )
                }

                // Emerging Movie Ticket + Commemorative Seal
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = jitterXDp.dp, y = activeTopY - localOffsetShift)
                        .width(ticketWidth)
                        .height(ticketHeight)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            rotationX = curlAngle
                            rotationZ = activeRotation
                            scaleX = activeScale
                            scaleY = activeScale
                            cameraDistance = 12f * density.density
                        }
                        .pointerInput(phase) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (phase == PrinterPhase.READY_TO_TEAR) {
                                        dragDistancePx = 0f
                                    }
                                },
                                onDragCancel = {
                                    dragDistancePx = 0f
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    if (phase == PrinterPhase.READY_TO_TEAR) {
                                        dragDistancePx = (dragDistancePx + dragAmount).coerceAtLeast(0f)
                                        if (dragDistancePx >= tearThresholdPx) {
                                            performTearAndCollect()
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    MovieTicketFrontView(
                        card = card,
                        payload = displayPayload,
                        isCompact = false,
                        hasTornTopEdge = hasTornTopEdge
                    )

                    if (stampRevealed && !payload.hasWatchedStamp) {
                        FoliotCinemaStampSeal(
                            dateText = payload.formattedStampDate,
                            isDarkPaper = !card.theme.isLightSurface,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(x = ticketWidth * 0.14f, y = -ticketHeight * 0.20f)
                                .rotate(-13f)
                                .scale(stampScaleAnim.value)
                                .alpha(stampOpacityAnim.value)
                        )
                    }
                }

                // Recessed slot cast shadow
                if (phase == PrinterPhase.PRINTING || phase == PrinterPhase.STAMPING || phase == PrinterPhase.READY_TO_TEAR) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = slotLineY - localOffsetShift)
                            .width(ticketWidth)
                            .height(15.dp)
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)))
                    )
                }
            }

            // MARK: - Folder Pocket FRONT Lip Layer (zIndex 6 -> Ticket tucks behind!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = pocketTopY)
                    .scale(pocketScale)
                    .clickable {
                        if (phase == PrinterPhase.ARCHIVED) finishImmediately()
                        else if (phase == PrinterPhase.READY_TO_TEAR) performTearAndCollect()
                    }
                    .zIndex(6f)
            ) {
                FoliotFolderPocketFrontLip(
                    width = pocketWidth,
                    height = pocketHeight,
                    displayedCount = displayedCount,
                    palette = palette
                )
            }

            // MARK: - Cinema Kiosk Printer Head (zIndex 10)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = machineTopY + machineOffsetY)
                    .zIndex(10f)
            ) {
                FoliotCinemaDispenserHead(
                    phase = phase,
                    payload = payload,
                    marqueeProgress = lcdFillRatio,
                    marqueeSegments = marqueeSegments,
                    cutterFlashProgress = cutterFlash.value,
                    buttonPressed = buttonPressed,
                    palette = palette,
                    onHardwareButtonTap = { handleHardwareButtonTap() }
                )
            }

            // MARK: - Bottom Guidance / Done CTA (zIndex 12)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp, start = 16.dp, end = 16.dp)
                    .zIndex(12f)
            ) {
                if (phase == PrinterPhase.READY_TO_TEAR) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.South, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(13.dp))
                        Text(
                            text = if (hasNextInQueue) {
                                L10n.fmt("下拉撕票或点「收票」，随后继续打印第 %d/%d 张", currentIndex + 2, items.size)
                            } else {
                                L10n.tr("向下拖拽撕取票根，或轻按右侧「收票」键")
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (phase == PrinterPhase.ARCHIVED) {
                    Box(
                        modifier = Modifier
                            .shadow(10.dp, CircleShape, ambientColor = palette.pocketShadow)
                            .clip(CircleShape)
                            .background(palette.primaryButtonBg)
                            .clickable { finishImmediately() }
                            .padding(horizontal = 24.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = L10n.tr("完成并返回票夹"),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryButtonFg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoliotCinemaDispenserHead(
    phase: PrinterPhase,
    payload: MovieTicketPayload,
    marqueeProgress: Float,
    marqueeSegments: Int,
    cutterFlashProgress: Float,
    buttonPressed: Boolean,
    palette: FolioThemePalette,
    onHardwareButtonTap: () -> Unit
) {
    val isLight = palette.isLight
    val chassisTop = if (isLight) Color(0.978f, 0.969f, 0.945f) else Color(0.141f, 0.192f, 0.231f)
    val chassisBottom = if (isLight) Color(0.925f, 0.902f, 0.855f) else Color(0.082f, 0.114f, 0.145f)
    val chassisRimTop = if (isLight) Color.White.copy(alpha = 0.92f) else Color(0.855f, 0.914f, 0.824f, 0.24f)
    val chassisRimBottom = if (isLight) Color(0.125f, 0.184f, 0.224f, 0.14f) else Color.Black.copy(alpha = 0.50f)

    val oledBgTop = Color(0.075f, 0.098f, 0.125f)
    val oledBgBottom = Color(0.047f, 0.063f, 0.082f)
    val oledAmber = Color(0.965f, 0.808f, 0.494f)
    val oledIvory = Color(0.945f, 0.960f, 0.975f)

    val isReadyAccent = phase == PrinterPhase.READY_TO_TEAR
    val keyTop = if (isReadyAccent) Color(0.965f, 0.824f, 0.545f) else (if (isLight) Color(0.169f, 0.239f, 0.286f) else Color(0.212f, 0.286f, 0.341f))
    val keyBottom = if (isReadyAccent) Color(0.855f, 0.659f, 0.333f) else (if (isLight) Color(0.106f, 0.157f, 0.192f) else Color(0.133f, 0.184f, 0.224f))
    val keyDepth = if (isReadyAccent) Color(0.620f, 0.455f, 0.188f) else Color(0.043f, 0.067f, 0.086f)
    val keyFg = if (isReadyAccent) Color(0.118f, 0.110f, 0.086f) else Color(0.965f, 0.973f, 0.980f)

    val statusText = when (phase) {
        PrinterPhase.WARMUP -> L10n.tr("预热中")
        PrinterPhase.PRINTING -> L10n.tr("出纸中")
        PrinterPhase.STAMPING -> L10n.tr("盖章中")
        PrinterPhase.READY_TO_TEAR -> L10n.tr("可收票")
        PrinterPhase.COLLECTING -> L10n.tr("收票中")
        PrinterPhase.ARCHIVED -> L10n.tr("就绪")
    }
    val ledColor = when (phase) {
        PrinterPhase.READY_TO_TEAR, PrinterPhase.ARCHIVED -> palette.accentMint
        else -> palette.accentGold
    }
    val btnIcon = when (phase) {
        PrinterPhase.READY_TO_TEAR -> Icons.Filled.Download
        PrinterPhase.ARCHIVED -> Icons.Filled.Print
        else -> Icons.Filled.MoreHoriz
    }
    val btnLabel = when (phase) {
        PrinterPhase.WARMUP, PrinterPhase.PRINTING, PrinterPhase.STAMPING -> L10n.tr("跳过")
        PrinterPhase.READY_TO_TEAR -> L10n.tr("收票")
        PrinterPhase.COLLECTING -> L10n.tr("收票中")
        PrinterPhase.ARCHIVED -> L10n.tr("打印")
    }

    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = palette.pocketShadow)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(chassisTop, chassisBottom)))
            .border(1.dp, Brush.verticalGradient(listOf(chassisRimTop, chassisRimBottom)), shape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Row 1: Brand + grille + LED
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("FOLIOT", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.1.sp, color = palette.primaryText)
                Text(
                    text = "CINEMA",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.0.sp,
                    color = palette.accentGold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accentGold.copy(alpha = if (isLight) 0.14f else 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.5.dp)) {
                    repeat(5) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.5.dp)) {
                            Box(Modifier.size(2.2.dp).clip(CircleShape).background(palette.tertiaryText.copy(alpha = 0.65f)))
                            Box(Modifier.size(2.2.dp).clip(CircleShape).background(palette.tertiaryText.copy(alpha = 0.65f)))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(statusText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
                    Box(contentAlignment = Alignment.Center) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(ledColor.copy(alpha = 0.28f)))
                        Box(Modifier.size(8.5.dp).clip(CircleShape).background(ledColor))
                    }
                }
            }
        }

        // Row 2: OLED Display + Keycap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.verticalGradient(listOf(oledBgTop, oledBgBottom)))
                    .border(0.9.dp, Color.White.copy(alpha = if (isLight) 0.14f else 0.10f), RoundedCornerShape(13.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(payload.formattedStampDate, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = oledAmber)
                    Text("·", color = oledIvory.copy(alpha = 0.4f))
                    Text(payload.formattedTime, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = oledIvory)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = payload.primaryFormatBadge,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = oledAmber.copy(alpha = 0.92f),
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(oledAmber.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }

                if (phase == PrinterPhase.WARMUP || phase == PrinterPhase.PRINTING) {
                    val litCount = (marqueeProgress * marqueeSegments).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (idx in 0 until marqueeSegments) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(if (idx < litCount) oledAmber else oledIvory.copy(alpha = 0.14f))
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = payload.movieTitle,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = oledIvory.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = payload.seatLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = oledAmber.copy(alpha = 0.90f),
                            maxLines = 1
                        )
                    }
                }
            }

            // Tactile Metallic / Gold Action Key
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .height(58.dp)
                    .clickable(enabled = phase != PrinterPhase.COLLECTING) { onHardwareButtonTap() }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(55.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(keyDepth)
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = if (buttonPressed) 2.dp else 0.dp)
                        .fillMaxWidth()
                        .height(55.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.verticalGradient(listOf(keyTop, keyBottom)))
                        .border(0.9.dp, Color.White.copy(alpha = if (isReadyAccent) 0.45f else 0.18f), RoundedCornerShape(13.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(btnIcon, contentDescription = null, tint = keyFg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(btnLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = keyFg)
                }
            }
        }

        // Row 3: Recessed Thermal Paper Slot + Silver Cutter Glint
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.5.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0.025f, 0.035f, 0.045f), Color(0.11f, 0.14f, 0.17f))))
                .border(0.8.dp, palette.border, CircleShape)
        ) {
            if (phase == PrinterPhase.STAMPING) {
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * cutterFlashProgress)
                        .width(48.dp)
                        .height(10.5.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.88f), Color.Transparent)))
                )
            }
        }
    }
}

@Composable
private fun CinemaFilmTearBridge(
    width: Dp,
    isDarkPaper: Boolean,
    paperColor: Color,
    pullRatio: Float,
    modifier: Modifier = Modifier
) {
    val ink = if (isDarkPaper) Color.White else Color.Black
    Box(
        modifier = modifier
            .width(width)
            .height(26.dp + (6f * pullRatio).dp)
            .background(paperColor.copy(alpha = 0.96f)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.size(4.5.dp, 3.5.dp).clip(RoundedCornerShape(1.dp)).background(ink.copy(alpha = 0.24f)))
                Box(Modifier.size(4.5.dp, 3.5.dp).clip(RoundedCornerShape(1.dp)).background(ink.copy(alpha = 0.24f)))
            }
            Canvas(Modifier.weight(1f).height(1.dp)) {
                drawLine(
                    color = ink.copy(alpha = 0.28f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 0.9.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()))
                )
            }
            Text(
                text = if (pullRatio > 0.35f) L10n.tr("继续下拉撕离票根") else L10n.tr("向下撕取电影票根"),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink.copy(alpha = 0.56f),
                maxLines = 1
            )
            Canvas(Modifier.weight(1f).height(1.dp)) {
                drawLine(
                    color = ink.copy(alpha = 0.28f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 0.9.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()))
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.size(4.5.dp, 3.5.dp).clip(RoundedCornerShape(1.dp)).background(ink.copy(alpha = 0.24f)))
                Box(Modifier.size(4.5.dp, 3.5.dp).clip(RoundedCornerShape(1.dp)).background(ink.copy(alpha = 0.24f)))
            }
        }
    }
}

@Composable
private fun FoliotCinemaStampSeal(dateText: String, isDarkPaper: Boolean, modifier: Modifier = Modifier) {
    val stampColor = if (isDarkPaper) Color(0.95f, 0.78f, 0.46f) else Color(0.72f, 0.22f, 0.24f)
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (isDarkPaper) Color.Black.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(56.dp).border(1.9.dp, stampColor.copy(alpha = 0.84f), CircleShape))
        Box(Modifier.size(48.dp).border(0.85.dp, stampColor.copy(alpha = 0.56f), CircleShape))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("观影留念", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = stampColor, lineHeight = 8.sp)
            Text("ADMIT ONE", fontSize = 6.5.sp, fontWeight = FontWeight.Black, color = stampColor, lineHeight = 8.sp)
            Text(dateText, fontSize = 6.2.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = stampColor, lineHeight = 7.5.sp)
        }
    }
}

@Composable
private fun FoliotFolderPocketBack(
    width: Dp,
    height: Dp,
    backgroundCards: List<FolioCard>,
    palette: FolioThemePalette
) {
    val shape = RoundedCornerShape(22.dp)
    Box(modifier = Modifier.width(width).height(height), contentAlignment = Alignment.TopCenter) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(12.dp, shape, ambientColor = palette.pocketShadow)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(palette.pocketShellTop, palette.pocketShellBottom)))
                .border(0.9.dp, palette.pocketBorder, shape)
        )

        if (backgroundCards.isEmpty()) {
            MiniPocketStub("FOLIOT", "CINEMA", Color(0.96f, 0.94f, 0.89f), Modifier.width(width * 0.48f).height(64.dp).offset(x = -width * 0.18f, y = (-16).dp).rotate(-7.5f))
            MiniPocketStub("ADMIT ONE", "ARCHIVE", Color(0.97f, 0.89f, 0.86f), Modifier.width(width * 0.48f).height(64.dp).offset(x = width * 0.18f, y = (-12).dp).rotate(7.0f))
        } else {
            backgroundCards.forEachIndexed { idx, existingCard ->
                val p = (existingCard.payload as? CardPayload.MovieTicket)?.value
                if (p != null) {
                    MovieTicketFrontView(
                        card = existingCard,
                        payload = p,
                        isCompact = true,
                        modifier = Modifier
                            .width(width * 0.54f)
                            .offset(x = if (idx == 0) -width * 0.19f else width * 0.19f, y = if (idx == 0) (-22).dp else (-16).dp)
                            .rotate(if (idx == 0) -7.5f else 7.5f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPocketStub(title: String, subtitle: String, tint: Color, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .shadow(3.dp, shape)
            .clip(shape)
            .background(tint)
            .border(0.7.dp, Color.Black.copy(alpha = 0.08f), shape)
            .padding(8.dp)
    ) {
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = Color(0.14f, 0.16f, 0.18f))
        Text(subtitle, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = Color(0.14f, 0.16f, 0.18f, 0.55f))
    }
}

@Composable
private fun FoliotFolderPocketFrontLip(
    width: Dp,
    height: Dp,
    displayedCount: Int,
    palette: FolioThemePalette
) {
    val lipHeight = height * 0.80f
    val lipShape = foliotPocketFrontLipShape(cornerRadius = 22.dp, dipDepth = 10.dp)
    val innerShape = foliotPocketFrontLipShape(cornerRadius = 17.dp, dipDepth = 8.dp)

    Box(
        modifier = Modifier
            .width(width)
            .height(height),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(lipHeight)
                .clip(lipShape)
                .background(Brush.verticalGradient(listOf(palette.pocketLipTop, palette.pocketLipBottom)))
                .border(0.95.dp, palette.pocketLipHairline, lipShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
                    .border(0.65.dp, palette.pocketBorder.copy(alpha = 0.65f), innerShape)
            )
            Row(
                modifier = Modifier.offset(y = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.ConfirmationNumber, contentDescription = null, tint = palette.accentCrimson, modifier = Modifier.size(15.dp))
                Text(L10n.tr("我的电影票夹"), fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                Text(
                    text = "$displayedCount",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = palette.secondaryText,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceStrong)
                        .border(0.6.dp, palette.border, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun foliotPocketFrontLipShape(cornerRadius: Dp, dipDepth: Dp): Shape {
    val density = LocalDensity.current
    val cr = with(density) { cornerRadius.toPx() }
    val dip = with(density) { dipDepth.toPx() }
    val s11 = with(density) { 11.dp.toPx() }
    val s16 = with(density) { 16.dp.toPx() }

    return GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        moveTo(0f, s11)
        quadraticTo(0f, 0f, s16, 0f)
        quadraticTo(w / 2f, dip * 2f, w - s16, 0f)
        quadraticTo(w, 0f, w, s11)
        lineTo(w, h - cr)
        arcTo(Rect(w - 2 * cr, h - 2 * cr, w, h), 0f, 90f, false)
        lineTo(cr, h)
        arcTo(Rect(0f, h - 2 * cr, 2 * cr, h), 90f, 90f, false)
        close()
    }
}
