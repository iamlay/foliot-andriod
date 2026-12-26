package com.iamlay.folio.features.deck

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterListOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.GiftCardCurrencyOption
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.models.formatPlainNumber
import com.iamlay.folio.core.motion.FolioMotion
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.print.PrintableTicketItem
import com.iamlay.folio.core.storage.PendingSharedImport
import com.iamlay.folio.core.theme.AppAppearance
import com.iamlay.folio.core.theme.FolioAppearanceManager
import com.iamlay.folio.core.theme.FolioThemePalette
import com.iamlay.folio.core.theme.folioPalette
import com.iamlay.folio.features.cardtypes.CardFrontRouterView
import com.iamlay.folio.features.cardtypes.movieticket.MovieRecordItem
import com.iamlay.folio.features.cardtypes.movieticket.MovieTicketPrinterOverlay
import com.iamlay.folio.features.editor.CardEditorSheet
import com.iamlay.folio.features.footprint.RailwayFootprintSheet
import com.iamlay.folio.features.moviewall.MovieStubWallSheet
import com.iamlay.folio.features.settings.SettingsSheet
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DeckView(
    cards: List<FolioCard>,
    trashedCards: List<FolioCard>,
    incomingSharedImport: PendingSharedImport?,
    onClearSharedImport: () -> Unit,
    requestedCategory: CardCategory?,
    onClearRequestedCategory: () -> Unit,
    onCreateCard: (FolioCard) -> Unit,
    onUpdateCard: (FolioCard) -> Unit,
    onMoveToTrash: (FolioCard) -> Unit,
    onRestoreCard: (FolioCard) -> Unit,
    onPermanentDeleteCard: (FolioCard) -> Unit,
    onEmptyTrash: () -> Unit,
    onSyncCloudNow: suspend () -> Result<com.iamlay.folio.core.storage.CloudSyncResult>,
    onRestoreBackupUri: suspend (android.net.Uri) -> Result<com.iamlay.folio.core.storage.FolioRestoreReport>,
    onReplayOnboarding: () -> Unit
) {
    val palette = folioPalette()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var activeFolder by remember { mutableStateOf<CardCategory?>(null) }
    var isSearchVisible by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var isExpandedDeck by remember { mutableStateOf(false) }
    var folderDragOffsetPx by remember { mutableFloatStateOf(0f) }

    var createInitialCategory by remember { mutableStateOf<CardCategory?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showFootprintSheet by remember { mutableStateOf(false) }
    var showMovieWallSheet by remember { mutableStateOf(false) }
    var printingMovieQueue by remember { mutableStateOf<List<MovieRecordItem>>(emptyList()) }
    var showTrashSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var pendingDeleteCard by remember { mutableStateOf<FolioCard?>(null) }
    var lastDeletedCard by remember { mutableStateOf<FolioCard?>(null) }
    var undoJob by remember { mutableStateOf<Job?>(null) }

    // Multi-Select & Batch Actions
    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedCardIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var batchUndoSnapshot by remember { mutableStateOf<BatchUndoSnapshot?>(null) }
    var batchUndoJob by remember { mutableStateOf<Job?>(null) }

    // Train & Movie Filter/Sort
    var trainSortField by remember { mutableStateOf(FolderSortField.DATE) }
    var trainSortOrder by remember { mutableStateOf(FolderSortOrder.DESCENDING) }
    var trainFilter by remember { mutableStateOf(TrainFolderFilterState()) }
    var trainStatsExpanded by remember { mutableStateOf(false) }
    var showTrainFilterSheet by remember { mutableStateOf(false) }

    var movieSortField by remember { mutableStateOf(FolderSortField.DATE) }
    var movieSortOrder by remember { mutableStateOf(FolderSortOrder.DESCENDING) }
    var movieFilter by remember { mutableStateOf(MovieFolderFilterState()) }
    var movieStatsExpanded by remember { mutableStateOf(false) }
    var showMovieFilterSheet by remember { mutableStateOf(false) }

    var contextMenuCard by remember { mutableStateOf<FolioCard?>(null) }

    LaunchedEffect(requestedCategory) {
        if (requestedCategory != null) {
            isSearchVisible = false
            searchText = ""
            activeFolder = requestedCategory
            folderDragOffsetPx = 0f
            onClearRequestedCategory()
        }
    }

    // Handle Android hardware Back button cleanly
    BackHandler(enabled = selectedCardId != null || printingMovieQueue.isNotEmpty() || isMultiSelectMode || activeFolder != null || isSearchVisible) {
        when {
            printingMovieQueue.isNotEmpty() -> printingMovieQueue = emptyList()
            selectedCardId != null -> selectedCardId = null
            isMultiSelectMode -> { isMultiSelectMode = false; selectedCardIds = emptySet() }
            activeFolder != null -> { activeFolder = null; folderDragOffsetPx = 0f }
            isSearchVisible -> { isSearchVisible = false; searchText = "" }
        }
    }

    // Derived Data
    val trimmedQuery = searchText.trim().lowercase(Locale.ROOT)
    val isShowingSearch = isSearchVisible && trimmedQuery.isNotEmpty()

    val searchResultCards = remember(cards, trimmedQuery) {
        if (trimmedQuery.isEmpty()) emptyList()
        else cards.filter { c ->
            c.title.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                c.subtitle.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                c.notes.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                c.category.displayName.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                when (val p = c.payload) {
                    is CardPayload.GiftCard -> p.value.brandName.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.regionLabel.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.currencyCode.lowercase(Locale.ROOT).contains(trimmedQuery)
                    is CardPayload.TrainTicket -> p.value.trainNumber.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.departureStation.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.arrivalStation.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.passengerName.lowercase(Locale.ROOT).contains(trimmedQuery)
                    is CardPayload.MovieTicket -> p.value.movieTitle.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.originalTitle.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.cinemaName.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.hallName.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.seatLabel.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.formatLabel.lowercase(Locale.ROOT).contains(trimmedQuery) ||
                        p.value.channel.lowercase(Locale.ROOT).contains(trimmedQuery)
                }
        }
    }

    fun eventEpoch(card: FolioCard): Long = when (val p = card.payload) {
        is CardPayload.TrainTicket -> p.value.departureTimeEpochMillis
        is CardPayload.MovieTicket -> p.value.showtimeEpochMillis
        is CardPayload.GiftCard -> card.issuedDateEpochMillis
    }

    val upcomingCards = remember(cards) {
        val scheduled = cards.filter {
            (it.category == CardCategory.TRAIN_TICKET || it.category == CardCategory.MOVIE_TICKET) && it.status == CardStatus.ACTIVE
        }.sortedBy { eventEpoch(it) }
        val gifts = cards.filter { it.category == CardCategory.GIFT_CARD && it.status == CardStatus.ACTIVE }
            .sortedByDescending { it.isFavorite }
        scheduled + gifts
    }

    fun cardsIn(cat: CardCategory) = cards.filter { it.category == cat }

    fun displayedCardsIn(cat: CardCategory): List<FolioCard> {
        val raw = cardsIn(cat)
        return when (cat) {
            CardCategory.GIFT_CARD -> raw
            CardCategory.TRAIN_TICKET -> trainFilter.apply(raw, trainSortField, trainSortOrder)
            CardCategory.MOVIE_TICKET -> movieFilter.apply(raw, movieSortField, movieSortOrder)
        }
    }

    val activeMultiSelectScope = when {
        activeFolder != null -> displayedCardsIn(activeFolder!!)
        isShowingSearch -> searchResultCards
        else -> cards
    }
    val selectedBatchCards = activeMultiSelectScope.filter { it.id in selectedCardIds }

    val activeGiftSummary = remember(cards) {
        val totals = mutableMapOf<String, Double>()
        cards.filter { it.status == CardStatus.ACTIVE }.forEach { c ->
            val p = (c.payload as? CardPayload.GiftCard)?.value ?: return@forEach
            val code = p.currencyCode.uppercase(Locale.ROOT)
            totals[code] = (totals[code] ?: 0.0) + p.remainingAmount
        }
        if (totals.isEmpty()) "¥0"
        else {
            val order = GiftCardCurrencyOption.all.map { it.code }
            val keys = totals.keys.sortedBy { k -> order.indexOf(k).let { if (it < 0) Int.MAX_VALUE else it } }
            val parts = keys.take(2).map { code -> "${GiftCardCurrencyOption.symbol(code)}${formatPlainNumber(totals[code] ?: 0.0)}" }
            val joined = parts.joinToString(" · ")
            if (keys.size > 2) "$joined…" else joined
        }
    }

    val activeGiftSummaryTitle = remember(cards) {
        val currencies = cards.filter { it.status == CardStatus.ACTIVE }
            .mapNotNull { (it.payload as? CardPayload.GiftCard)?.value?.currencyCode?.uppercase(Locale.ROOT) }
            .toSet()
        if (currencies.size <= 1 && currencies.isNotEmpty()) L10n.fmt("待用礼品卡 (%s)", currencies.first())
        else L10n.fmt("待用礼品卡 (%d种币种)", currencies.size)
    }

    val activeTicketCount = cards.count { it.category == CardCategory.TRAIN_TICKET && it.status == CardStatus.ACTIVE }
    val activeMovieCount = cards.count { it.category == CardCategory.MOVIE_TICKET && it.status == CardStatus.ACTIVE }
    val totalMovieCount = cards.count { it.category == CardCategory.MOVIE_TICKET }
    val railwayStationCount = remember(cards) {
        buildSet {
            cards.forEach { c ->
                val p = (c.payload as? CardPayload.TrainTicket)?.value ?: return@forEach
                if (p.departureStation.isNotBlank()) add(p.departureStation.trim())
                if (p.arrivalStation.isNotBlank()) add(p.arrivalStation.trim())
            }
        }.size
    }

    fun folderSummaryLine(cat: CardCategory): String = when (cat) {
        CardCategory.GIFT_CARD -> L10n.fmt("待用 %s", activeGiftSummary)
        CardCategory.TRAIN_TICKET -> if (activeTicketCount > 0) L10n.fmt("待出行 %d · 足迹馆", activeTicketCount)
        else L10n.fmt("%d 站足迹 · 邮戳墙", railwayStationCount)
        CardCategory.MOVIE_TICKET -> if (activeMovieCount > 0) L10n.fmt("待观影 %d · 票根墙", activeMovieCount)
        else L10n.fmt("%d 部影片 · 票根墙", totalMovieCount)
    }

    fun triggerPrinterForMovies(newCards: List<FolioCard>) {
        val queue = newCards.mapNotNull { c ->
            val p = (c.payload as? CardPayload.MovieTicket)?.value ?: return@mapNotNull null
            MovieRecordItem(c.id, c, p)
        }
        if (queue.isEmpty()) return
        scope.launch {
            delay(280L)
            printingMovieQueue = queue
        }
    }

    fun moveCardToTrashWithUndo(card: FolioCard) {
        HapticManager.stampImpact()
        undoJob?.cancel()
        onMoveToTrash(card)
        lastDeletedCard = card
        undoJob = scope.launch {
            delay(4000L)
            lastDeletedCard = null
        }
    }

    fun presentBatchUndo(snapshot: BatchUndoSnapshot) {
        batchUndoJob?.cancel()
        undoJob?.cancel()
        lastDeletedCard = null
        batchUndoSnapshot = snapshot
        batchUndoJob = scope.launch {
            delay(5000L)
            batchUndoSnapshot = null
        }
    }

    fun exitMultiSelect() {
        isMultiSelectMode = false
        selectedCardIds = emptySet()
    }

    fun applySmartSelect(rule: DeckSmartSelectRule, items: List<FolioCard>) {
        val matched = when (rule) {
            DeckSmartSelectRule.UNSTAMPED -> items.filter { c ->
                when (val p = c.payload) {
                    is CardPayload.TrainTicket -> !p.value.hasPostmark
                    is CardPayload.MovieTicket -> !p.value.hasWatchedStamp
                    is CardPayload.GiftCard -> false
                }
            }
            DeckSmartSelectRule.ACTIVE -> items.filter { it.status == CardStatus.ACTIVE }
            DeckSmartSelectRule.USED -> items.filter { it.status == CardStatus.USED }
            DeckSmartSelectRule.EXPIRED -> items.filter { it.status == CardStatus.EXPIRED }
        }
        selectedCardIds = matched.map { it.id }.toSet()
    }

    fun performBatchStamp(addStamp: Boolean) {
        val targets = selectedBatchCards.filter { it.category == CardCategory.TRAIN_TICKET || it.category == CardCategory.MOVIE_TICKET }
        if (targets.isEmpty()) return
        val prev = targets
        val msg = if (addStamp) L10n.fmt("已为 %d 张票据统一加盖印章", targets.size) else L10n.fmt("已移除 %d 张票据的印章", targets.size)
        exitMultiSelect()
        if (addStamp) {
            scope.launch {
                targets.forEachIndexed { idx, item ->
                    if (idx > 0) delay(70L)
                    HapticManager.stampImpact()
                    val updated = when (val p = item.payload) {
                        is CardPayload.TrainTicket -> item.copy(payload = CardPayload.TrainTicket(p.value.copy(hasPostmark = true)))
                        is CardPayload.MovieTicket -> item.copy(payload = CardPayload.MovieTicket(p.value.copy(hasWatchedStamp = true)))
                        is CardPayload.GiftCard -> item
                    }
                    onUpdateCard(updated)
                }
            }
        } else {
            HapticManager.cardTap()
            targets.forEach { item ->
                val updated = when (val p = item.payload) {
                    is CardPayload.TrainTicket -> item.copy(payload = CardPayload.TrainTicket(p.value.copy(hasPostmark = false)))
                    is CardPayload.MovieTicket -> item.copy(payload = CardPayload.MovieTicket(p.value.copy(hasWatchedStamp = false)))
                    is CardPayload.GiftCard -> item
                }
                onUpdateCard(updated)
            }
        }
        presentBatchUndo(BatchUndoSnapshot(message = msg, previousCards = prev, wasDeletion = false))
    }

    fun performBatchStatus(targetStatus: CardStatus) {
        val targets = selectedBatchCards
        if (targets.isEmpty()) return
        val prev = targets
        HapticManager.stampImpact()
        targets.forEach { item ->
            var updated = item.copy(status = targetStatus)
            if (targetStatus == CardStatus.USED) {
                updated = updated.copy(redeemedDateEpochMillis = updated.redeemedDateEpochMillis ?: System.currentTimeMillis())
                if (updated.payload is CardPayload.GiftCard) {
                    updated = updated.copy(payload = CardPayload.GiftCard((updated.payload as CardPayload.GiftCard).value.copy(remainingAmount = 0.0)))
                }
            } else if (targetStatus == CardStatus.ACTIVE) {
                updated = updated.copy(redeemedDateEpochMillis = null)
            }
            onUpdateCard(updated)
        }
        exitMultiSelect()
        presentBatchUndo(
            BatchUndoSnapshot(
                message = L10n.fmt("已将 %d 张卡片设为「%s」", targets.size, targetStatus.displayName),
                previousCards = prev,
                wasDeletion = false
            )
        )
    }

    fun performBatchMovieStubTear(tear: Boolean) {
        val targets = selectedBatchCards.filter { it.category == CardCategory.MOVIE_TICKET }
        if (targets.isEmpty()) return
        val prev = targets
        HapticManager.printerTear()
        targets.forEach { item ->
            val p = (item.payload as? CardPayload.MovieTicket)?.value ?: return@forEach
            onUpdateCard(item.copy(payload = CardPayload.MovieTicket(p.copy(isStubTorn = tear))))
        }
        exitMultiSelect()
        val msg = if (tear) L10n.fmt("已为 %d 张电影票撕离副券", targets.size) else L10n.fmt("已复原 %d 张电影票副券", targets.size)
        presentBatchUndo(BatchUndoSnapshot(message = msg, previousCards = prev, wasDeletion = false))
    }

    fun performBatchDelete() {
        val targets = selectedBatchCards
        if (targets.isEmpty()) return
        val prev = targets
        HapticManager.stampImpact()
        targets.forEach { onMoveToTrash(it) }
        exitMultiSelect()
        presentBatchUndo(
            BatchUndoSnapshot(
                message = L10n.fmt("已将 %d 张卡片移入废纸篓", targets.size),
                previousCards = prev,
                wasDeletion = true
            )
        )
    }

    val walletBg = Brush.verticalGradient(listOf(palette.canvasTop, palette.canvasBottom))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(walletBg)
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val cardWidthDp = (maxWidth - 40.dp).coerceAtLeast(240.dp)
        val cardHeightDp = cardWidthDp / 1.586f
        val exposedStepDp = maxOf(60.dp, cardHeightDp - maxOf(108.dp, cardHeightDp - 84.dp))

        val isFolderOpen = activeFolder != null
        val dragProgress = if (isFolderOpen && containerWidthPx > 0f) (folderDragOffsetPx / containerWidthPx).coerceIn(0f, 1f) else 0f
        val homeScale by animateFloatAsState(
            targetValue = if (isFolderOpen) (0.94f + 0.06f * dragProgress) else 1.0f,
            animationSpec = FolioMotion.folderNavSpring(),
            label = "homeScale"
        )

        // MARK: - Base Layer: Home Overview
        Column(
            modifier = Modifier
                .fillMaxSize()
                .scale(homeScale)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = if (isMultiSelectMode) 128.dp else 96.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            if (isSearchVisible) {
                HomeInlineSearchBar(
                    searchText = searchText,
                    onSearchTextChange = { searchText = it },
                    palette = palette,
                    onClear = { searchText = ""; exitMultiSelect() },
                    onCancel = { isSearchVisible = false; searchText = ""; exitMultiSelect() }
                )
            } else {
                SlimHomeHeader(
                    cardCount = cards.size,
                    trashedCount = trashedCards.size,
                    palette = palette,
                    onSearchClick = { HapticManager.cardTap(); isSearchVisible = true },
                    onFootprintClick = { HapticManager.cardTap(); showFootprintSheet = true },
                    onMovieWallClick = { HapticManager.cardTap(); showMovieWallSheet = true },
                    onSettingsClick = { HapticManager.cardTap(); showSettingsSheet = true },
                    onTrashClick = { HapticManager.cardTap(); showTrashSheet = true },
                    onAddClick = { HapticManager.cardTap(); createInitialCategory = null; showCreateSheet = true }
                )
            }

            if (isShowingSearch) {
                SearchResultsSection(
                    items = searchResultCards,
                    isMultiSelectMode = isMultiSelectMode,
                    selectedCardIds = selectedCardIds,
                    selectedBatchCount = selectedBatchCards.size,
                    isExpandedDeck = isExpandedDeck,
                    cardHeight = cardHeightDp,
                    exposedStep = exposedStepDp,
                    palette = palette,
                    onEnterMultiSelect = { isMultiSelectMode = true },
                    onExitMultiSelect = { exitMultiSelect() },
                    onToggleSelectAll = { allSel ->
                        selectedCardIds = if (allSel) emptySet() else searchResultCards.map { it.id }.toSet()
                    },
                    onSmartSelect = { rule -> applySmartSelect(rule, searchResultCards) },
                    onToggleExpand = { isExpandedDeck = !isExpandedDeck },
                    onCardTap = { c ->
                        if (isMultiSelectMode) {
                            HapticManager.cardTap()
                            selectedCardIds = if (c.id in selectedCardIds) selectedCardIds - c.id else selectedCardIds + c.id
                        } else {
                            HapticManager.cardTap()
                            selectedCardId = c.id
                        }
                    },
                    onCardLongPress = { c -> HapticManager.cardTap(); contextMenuCard = c }
                )
            } else if (cards.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Layers, contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(42.dp))
                    Text(L10n.tr("卡册还是空的"), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText.copy(alpha = 0.88f))
                    Text(L10n.tr("点击右上角 + 添加你的第一张礼品卡、火车票或电影票"), fontSize = 13.sp, color = palette.secondaryText)
                }
            } else {
                if (upcomingCards.isNotEmpty()) {
                    UpcomingCarouselSection(
                        items = upcomingCards,
                        palette = palette,
                        onSelectCard = { c -> HapticManager.cardTap(); selectedCardId = c.id },
                        onLongPressCard = { c -> HapticManager.cardTap(); contextMenuCard = c }
                    )
                }

                // 2-Col Tactile Folder Grid
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(L10n.tr("我的票夹"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
                        Text(L10n.tr("轻点进入查看"), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = palette.tertiaryText)
                    }

                    val cats = CardCategory.entries
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        FolioFolderPocketCard(
                            category = cats[0],
                            cards = cardsIn(cats[0]),
                            palette = palette,
                            summaryText = folderSummaryLine(cats[0]),
                            modifier = Modifier.weight(1f),
                            onClick = { HapticManager.cardTap(); activeFolder = cats[0]; folderDragOffsetPx = 0f }
                        )
                        FolioFolderPocketCard(
                            category = cats[1],
                            cards = cardsIn(cats[1]),
                            palette = palette,
                            summaryText = folderSummaryLine(cats[1]),
                            modifier = Modifier.weight(1f),
                            onClick = { HapticManager.cardTap(); activeFolder = cats[1]; folderDragOffsetPx = 0f }
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        FolioFolderPocketCard(
                            category = cats[2],
                            cards = cardsIn(cats[2]),
                            palette = palette,
                            summaryText = folderSummaryLine(cats[2]),
                            modifier = Modifier.weight(1f),
                            onClick = { HapticManager.cardTap(); activeFolder = cats[2]; folderDragOffsetPx = 0f }
                        )
                        Spacer(Modifier.weight(1f))
                    }

                    // Extensible future-folders affordance
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, palette.dashedBorder, RoundedCornerShape(18.dp))
                            .clickable { HapticManager.cardTap(); createInitialCategory = null; showCreateSheet = true }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = L10n.tr("快速收纳新票卡 · 预留演出票 / 登机牌等扩展票夹位"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // MARK: - Pushed Folder Detail Layer with Edge-Swipe Back
        AnimatedVisibility(
            visible = activeFolder != null,
            enter = slideInHorizontally(animationSpec = FolioMotion.folderNavSpring()) { it },
            exit = slideOutHorizontally(animationSpec = FolioMotion.folderNavSpring()) { it },
            modifier = Modifier.fillMaxSize().zIndex(2f)
        ) {
            val folder = activeFolder ?: return@AnimatedVisibility
            val rawItems = cardsIn(folder)
            val items = displayedCardsIn(folder)
            val isFiltered = (folder == CardCategory.TRAIN_TICKET && trainFilter.isActive) ||
                (folder == CardCategory.MOVIE_TICKET && movieFilter.isActive)
            val popThresholdPx = with(density) { 88.dp.toPx() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(folderDragOffsetPx.roundToInt(), 0) }
                    .background(walletBg)
            ) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    // Pinned Folder Nav Bar
                    if (isMultiSelectMode) {
                        val allSelected = items.isNotEmpty() && items.all { it.id in selectedCardIds }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.canvasTop.copy(alpha = 0.95f))
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (allSelected) L10n.tr("取消全选") else L10n.tr("全选"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primaryText,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.surface)
                                    .border(0.8.dp, palette.border, CircleShape)
                                    .clickable {
                                        HapticManager.cardTap()
                                        selectedCardIds = if (allSelected) emptySet() else items.map { it.id }.toSet()
                                    }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                            Text(
                                text = if (selectedBatchCards.isEmpty()) L10n.fmt("选择%s", folder.displayName) else L10n.fmt("已选 %d 张", selectedBatchCards.size),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText
                            )
                            Text(
                                text = L10n.tr("完成"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryButtonFg,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.primaryButtonBg)
                                    .clickable { HapticManager.cardTap(); exitMultiSelect() }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.border.copy(alpha = 0.45f))
                        DeckSmartSelectBar(
                            items = items,
                            supportsStamp = folder != CardCategory.GIFT_CARD,
                            palette = palette,
                            onSelectRule = { applySmartSelect(it, items) }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.canvasTop.copy(alpha = 0.94f))
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.surface)
                                    .border(0.8.dp, palette.border, CircleShape)
                                    .clickable { HapticManager.cardTap(); exitMultiSelect(); activeFolder = null; folderDragOffsetPx = 0f }
                                    .padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                                Text(L10n.tr("票夹"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(categoryIcon(folder), contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(15.dp))
                                Text(folder.displayName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                                Text(
                                    text = if (isFiltered) "${items.size}/${rawItems.size}" else "${rawItems.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.secondaryText
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (items.isNotEmpty()) {
                                    CircleIconButton(Icons.Filled.Checklist, palette) {
                                        HapticManager.cardTap()
                                        isMultiSelectMode = true
                                        selectedCardIds = emptySet()
                                    }
                                }
                                CircleIconButton(if (isExpandedDeck) Icons.Filled.Layers else Icons.Filled.GridView, palette) {
                                    HapticManager.cardTap()
                                    isExpandedDeck = !isExpandedDeck
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.primaryButtonBg)
                                        .clickable {
                                            HapticManager.cardTap()
                                            createInitialCategory = folder
                                            showCreateSheet = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = palette.primaryButtonFg, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = palette.border.copy(alpha = 0.45f))
                    }

                    // Folder Scroll Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp)
                            .padding(top = 12.dp, bottom = if (isMultiSelectMode) 128.dp else 100.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!isMultiSelectMode) {
                            when (folder) {
                                CardCategory.GIFT_CARD -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(palette.surface)
                                            .border(0.8.dp, palette.border, RoundedCornerShape(20.dp))
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(14.dp))
                                                Text(activeGiftSummaryTitle, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.secondaryText)
                                            }
                                            Text(activeGiftSummary, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                                        }
                                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(L10n.fmt("%d 张", rawItems.size), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.primaryText.copy(alpha = 0.88f))
                                            Text(if (isExpandedDeck) L10n.tr("展开视图") else L10n.tr("安全叠放"), fontSize = 11.sp, color = palette.tertiaryText)
                                        }
                                    }
                                }
                                CardCategory.TRAIN_TICKET -> {
                                    TrainFolderStatsCard(
                                        stats = TrainFolderLiveStats.build(items),
                                        isFiltered = trainFilter.isActive,
                                        isExpanded = trainStatsExpanded,
                                        onToggleExpanded = { trainStatsExpanded = !trainStatsExpanded },
                                        palette = palette,
                                        onOpenFootprint = { showFootprintSheet = true }
                                    )
                                    if (rawItems.isNotEmpty()) {
                                        val trainYears = rawItems.mapNotNull {
                                            (it.payload as? CardPayload.TrainTicket)?.value?.let { p -> TicketDateFormatters.yearOf(p.departureTimeEpochMillis) }
                                        }.distinct().sortedDescending()
                                        FolderSortFilterToolbar(
                                            sortField = trainSortField,
                                            sortOrder = trainSortOrder,
                                            activeFilterCount = trainFilter.activeCount,
                                            accentColor = palette.accentBlue,
                                            palette = palette,
                                            onToggleSortOrder = { trainSortOrder = trainSortOrder.toggled() },
                                            onSwitchSortField = { trainSortField = if (trainSortField == FolderSortField.DATE) FolderSortField.PRICE else FolderSortField.DATE },
                                            onOpenFilterSheet = { showTrainFilterSheet = true }
                                        ) {
                                            trainYears.take(2).forEach { y ->
                                                QuickFilterPill(L10n.fmt("%d年", y), trainFilter.year == y, palette) {
                                                    trainFilter = trainFilter.copy(year = if (trainFilter.year == y) null else y)
                                                }
                                            }
                                            QuickFilterPill(L10n.tr("高铁"), trainFilter.trainType == TrainTypeFilterOption.HIGH_SPEED, palette) {
                                                trainFilter = trainFilter.copy(trainType = if (trainFilter.trainType == TrainTypeFilterOption.HIGH_SPEED) null else TrainTypeFilterOption.HIGH_SPEED)
                                            }
                                            QuickFilterPill(L10n.tr("待出行"), trainFilter.status == CardStatus.ACTIVE, palette) {
                                                trainFilter = trainFilter.copy(status = if (trainFilter.status == CardStatus.ACTIVE) null else CardStatus.ACTIVE)
                                            }
                                            QuickFilterPill(L10n.tr("未盖戳"), trainFilter.stamp == StampFilterOption.UNSTAMPED, palette) {
                                                trainFilter = trainFilter.copy(stamp = if (trainFilter.stamp == StampFilterOption.UNSTAMPED) null else StampFilterOption.UNSTAMPED)
                                            }
                                        }
                                        val chips = buildList {
                                            trainFilter.year?.let { add(ActiveFilterChipItem("ty-$it", L10n.fmt("%d年", it)) { trainFilter = trainFilter.copy(year = null) }) }
                                            trainFilter.status?.let { add(ActiveFilterChipItem("ts-$it", it.displayName) { trainFilter = trainFilter.copy(status = null) }) }
                                            trainFilter.trainType?.let { add(ActiveFilterChipItem("tt-$it", it.displayName) { trainFilter = trainFilter.copy(trainType = null) }) }
                                            trainFilter.seatClass?.let { add(ActiveFilterChipItem("tsc-$it", it) { trainFilter = trainFilter.copy(seatClass = null) }) }
                                            trainFilter.stamp?.let { add(ActiveFilterChipItem("tst-$it", it.displayName) { trainFilter = trainFilter.copy(stamp = null) }) }
                                            trainFilter.station?.let { add(ActiveFilterChipItem("tsta-$it", it) { trainFilter = trainFilter.copy(station = null) }) }
                                        }
                                        if (chips.isNotEmpty()) {
                                            ActiveFilterChipsStrip(chips, palette.accentBlue, palette) { trainFilter = TrainFolderFilterState() }
                                        }
                                    }
                                }
                                CardCategory.MOVIE_TICKET -> {
                                    MovieFolderStatsCard(
                                        stats = MovieFolderLiveStats.build(items),
                                        isFiltered = movieFilter.isActive,
                                        isExpanded = movieStatsExpanded,
                                        onToggleExpanded = { movieStatsExpanded = !movieStatsExpanded },
                                        palette = palette,
                                        onOpenMovieWall = { showMovieWallSheet = true }
                                    )
                                    if (rawItems.isNotEmpty()) {
                                        val movieYears = rawItems.mapNotNull {
                                            (it.payload as? CardPayload.MovieTicket)?.value?.let { p -> TicketDateFormatters.yearOf(p.showtimeEpochMillis) }
                                        }.distinct().sortedDescending()
                                        FolderSortFilterToolbar(
                                            sortField = movieSortField,
                                            sortOrder = movieSortOrder,
                                            activeFilterCount = movieFilter.activeCount,
                                            accentColor = palette.accentCrimson,
                                            palette = palette,
                                            onToggleSortOrder = { movieSortOrder = movieSortOrder.toggled() },
                                            onSwitchSortField = { movieSortField = if (movieSortField == FolderSortField.DATE) FolderSortField.PRICE else FolderSortField.DATE },
                                            onOpenFilterSheet = { showMovieFilterSheet = true }
                                        ) {
                                            movieYears.take(2).forEach { y ->
                                                QuickFilterPill(L10n.fmt("%d年", y), movieFilter.year == y, palette) {
                                                    movieFilter = movieFilter.copy(year = if (movieFilter.year == y) null else y)
                                                }
                                            }
                                            QuickFilterPill("IMAX", movieFilter.format == MovieFormatFilterOption.IMAX, palette) {
                                                movieFilter = movieFilter.copy(format = if (movieFilter.format == MovieFormatFilterOption.IMAX) null else MovieFormatFilterOption.IMAX)
                                            }
                                            QuickFilterPill(L10n.tr("待观影"), movieFilter.status == CardStatus.ACTIVE, palette) {
                                                movieFilter = movieFilter.copy(status = if (movieFilter.status == CardStatus.ACTIVE) null else CardStatus.ACTIVE)
                                            }
                                            QuickFilterPill(L10n.tr("未盖戳"), movieFilter.stamp == StampFilterOption.UNSTAMPED, palette) {
                                                movieFilter = movieFilter.copy(stamp = if (movieFilter.stamp == StampFilterOption.UNSTAMPED) null else StampFilterOption.UNSTAMPED)
                                            }
                                        }
                                        val chips = buildList {
                                            movieFilter.year?.let { add(ActiveFilterChipItem("my-$it", L10n.fmt("%d年", it)) { movieFilter = movieFilter.copy(year = null) }) }
                                            movieFilter.status?.let { add(ActiveFilterChipItem("ms-$it", it.displayName) { movieFilter = movieFilter.copy(status = null) }) }
                                            movieFilter.format?.let { add(ActiveFilterChipItem("mf-$it", it.displayName) { movieFilter = movieFilter.copy(format = null) }) }
                                            movieFilter.stamp?.let { add(ActiveFilterChipItem("mst-$it", it.displayName) { movieFilter = movieFilter.copy(stamp = null) }) }
                                            if (movieFilter.stubTornOnly) add(ActiveFilterChipItem("mstub", L10n.tr("已撕副券")) { movieFilter = movieFilter.copy(stubTornOnly = false) })
                                            movieFilter.rating?.let { add(ActiveFilterChipItem("mr-$it", it.displayName) { movieFilter = movieFilter.copy(rating = null) }) }
                                            movieFilter.cinema?.let { add(ActiveFilterChipItem("mc-$it", it) { movieFilter = movieFilter.copy(cinema = null) }) }
                                        }
                                        if (chips.isNotEmpty()) {
                                            ActiveFilterChipsStrip(chips, palette.accentCrimson, palette) { movieFilter = MovieFolderFilterState() }
                                        }
                                    }
                                }
                            }
                        }

                        if (rawItems.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 60.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(categoryIcon(folder), contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(40.dp))
                                Text(L10n.fmt("「%s」票夹还是空的", folder.displayName), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText.copy(alpha = 0.88f))
                                Text(L10n.fmt("点击右上角 + 添加你的第一张%s", folder.displayName), fontSize = 13.sp, color = palette.secondaryText)
                            }
                        } else if (items.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 52.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.FilterListOff, contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(38.dp))
                                Text(L10n.fmt("没有符合当前筛选条件的%s", folder.displayName), fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText.copy(alpha = 0.88f))
                                Text(
                                    text = L10n.tr("清空筛选条件"),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primaryText,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.surfaceStrong)
                                        .border(0.8.dp, palette.border, CircleShape)
                                        .clickable {
                                            HapticManager.cardTap()
                                            if (folder == CardCategory.TRAIN_TICKET) trainFilter = TrainFolderFilterState()
                                            if (folder == CardCategory.MOVIE_TICKET) movieFilter = MovieFolderFilterState()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                )
                            }
                        } else {
                            CardStackList(
                                items = items,
                                isExpandedDeck = isExpandedDeck,
                                isMultiSelectMode = isMultiSelectMode,
                                selectedCardIds = selectedCardIds,
                                cardHeight = cardHeightDp,
                                exposedStep = exposedStepDp,
                                palette = palette,
                                onCardTap = { c ->
                                    if (isMultiSelectMode) {
                                        HapticManager.cardTap()
                                        selectedCardIds = if (c.id in selectedCardIds) selectedCardIds - c.id else selectedCardIds + c.id
                                    } else {
                                        HapticManager.cardTap()
                                        selectedCardId = c.id
                                    }
                                },
                                onCardLongPress = { c -> HapticManager.cardTap(); contextMenuCard = c }
                            )
                        }
                    }
                }

                // Left-edge swipe back gesture strip
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(24.dp)
                        .fillMaxHeight()
                        .pointerInput(selectedCardId) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (folderDragOffsetPx > popThresholdPx) {
                                        HapticManager.cardTap()
                                        exitMultiSelect()
                                        activeFolder = null
                                    }
                                    folderDragOffsetPx = 0f
                                },
                                onDragCancel = { folderDragOffsetPx = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    if (selectedCardId == null) {
                                        folderDragOffsetPx = (folderDragOffsetPx + dragAmount).coerceAtLeast(0f)
                                    }
                                }
                            )
                        }
                )
            }
        }

        // MARK: - Hero Card Detail Overlay (zIndex 10)
        val detailCard = selectedCardId?.let { id -> cards.firstOrNull { it.id == id } }
        if (detailCard != null) {
            val allPrintable = cards.filter {
                it.category == detailCard.category &&
                    (it.category == CardCategory.TRAIN_TICKET || it.category == CardCategory.MOVIE_TICKET)
            }.map { PrintableTicketItem(it.id, it) }

            Box(modifier = Modifier.fillMaxSize().zIndex(10f)) {
                CardDetailOverlay(
                    card = detailCard,
                    allTickets = allPrintable,
                    onUpdate = onUpdateCard,
                    onDelete = { deleted ->
                        moveCardToTrashWithUndo(deleted)
                        selectedCardId = null
                    },
                    onReplayMoviePrint = { movieCard, payload ->
                        printingMovieQueue = listOf(MovieRecordItem(movieCard.id, movieCard, payload))
                    },
                    onDismiss = { selectedCardId = null }
                )
            }
        }

        // MARK: - Thermal Printer Ceremony Overlay (zIndex 15)
        if (printingMovieQueue.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxSize().zIndex(15f)) {
                MovieTicketPrinterOverlay(
                    items = printingMovieQueue,
                    movieCount = maxOf(printingMovieQueue.size, totalMovieCount),
                    existingMovieCards = cardsIn(CardCategory.MOVIE_TICKET),
                    onComplete = { printingMovieQueue = emptyList() }
                )
            }
        }

        // MARK: - Floating Batch Action Dock (zIndex 18)
        AnimatedVisibility(
            visible = isMultiSelectMode && selectedCardId == null && printingMovieQueue.isEmpty(),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .zIndex(18f)
        ) {
            DeckBatchActionDock(
                selectedCards = selectedBatchCards,
                palette = palette,
                onBatchStamp = { performBatchStamp(it) },
                onBatchStatus = { performBatchStatus(it) },
                onBatchToggleMovieStubTear = { performBatchMovieStubTear(it) },
                onBatchDelete = { performBatchDelete() }
            )
        }

        // MARK: - Bottom Undo Toasts (zIndex 20)
        val activeBatchUndo = batchUndoSnapshot
        val activeSingleUndo = lastDeletedCard
        if (activeBatchUndo != null) {
            UndoToastBar(
                message = activeBatchUndo.message,
                isDeletion = activeBatchUndo.wasDeletion,
                palette = palette,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().zIndex(20f),
                onUndo = {
                    batchUndoJob?.cancel()
                    HapticManager.success()
                    if (activeBatchUndo.wasDeletion) {
                        activeBatchUndo.previousCards.forEach { onRestoreCard(it) }
                    } else {
                        activeBatchUndo.previousCards.forEach { onUpdateCard(it) }
                    }
                    batchUndoSnapshot = null
                }
            )
        } else if (activeSingleUndo != null) {
            UndoToastBar(
                message = L10n.fmt("已移入废纸篓（%s）", activeSingleUndo.title),
                isDeletion = true,
                palette = palette,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().zIndex(20f),
                onUndo = {
                    undoJob?.cancel()
                    HapticManager.success()
                    onRestoreCard(activeSingleUndo)
                    lastDeletedCard = null
                }
            )
        }
    }

    // MARK: - Modal Sheets & Dialogs
    if (showCreateSheet) {
        CardEditorSheet(
            initialCategory = createInitialCategory,
            onSave = { newCard ->
                onCreateCard(newCard)
                triggerPrinterForMovies(listOf(newCard))
            },
            onBatchSave = { newCards ->
                newCards.reversed().forEach { onCreateCard(it) }
                triggerPrinterForMovies(newCards)
            },
            onDismiss = { showCreateSheet = false }
        )
    }

    if (incomingSharedImport != null) {
        CardEditorSheet(
            initialImport = incomingSharedImport,
            onSave = { newCard ->
                onCreateCard(newCard)
                triggerPrinterForMovies(listOf(newCard))
            },
            onBatchSave = { newCards ->
                newCards.reversed().forEach { onCreateCard(it) }
                triggerPrinterForMovies(newCards)
            },
            onDismiss = { onClearSharedImport() }
        )
    }

    if (showFootprintSheet) {
        RailwayFootprintSheet(
            cards = cards,
            onUpdateCard = onUpdateCard,
            onDismiss = { showFootprintSheet = false }
        )
    }

    if (showMovieWallSheet) {
        MovieStubWallSheet(
            cards = cards,
            onUpdateCard = onUpdateCard,
            onReplayPrint = { movieCard, payload ->
                printingMovieQueue = listOf(MovieRecordItem(movieCard.id, movieCard, payload))
            },
            onDismiss = { showMovieWallSheet = false }
        )
    }

    if (showTrainFilterSheet) {
        TrainTicketFilterSheet(
            filter = trainFilter,
            onFilterChange = { trainFilter = it },
            allTrainCards = cardsIn(CardCategory.TRAIN_TICKET),
            matchedCount = displayedCardsIn(CardCategory.TRAIN_TICKET).size,
            onDismiss = { showTrainFilterSheet = false }
        )
    }

    if (showMovieFilterSheet) {
        MovieTicketFilterSheet(
            filter = movieFilter,
            onFilterChange = { movieFilter = it },
            allMovieCards = cardsIn(CardCategory.MOVIE_TICKET),
            matchedCount = displayedCardsIn(CardCategory.MOVIE_TICKET).size,
            onDismiss = { showMovieFilterSheet = false }
        )
    }

    if (showTrashSheet) {
        TrashSheet(
            trashedCards = trashedCards,
            onRestore = onRestoreCard,
            onPermanentDelete = onPermanentDeleteCard,
            onEmptyTrash = onEmptyTrash,
            onDismiss = { showTrashSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            allCards = cards + trashedCards,
            activeCount = cards.size,
            trashedCount = trashedCards.size,
            onSyncCloudNow = onSyncCloudNow,
            onRestoreBackupUri = onRestoreBackupUri,
            onReplayOnboarding = onReplayOnboarding,
            onDismiss = { showSettingsSheet = false }
        )
    }

    // Long-Press Card Quick Action Dialog
    contextMenuCard?.let { c ->
        AlertDialog(
            onDismissRequest = { contextMenuCard = null },
            title = { Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { contextMenuCard = null; selectedCardId = c.id }) {
                        Text(L10n.tr("查看详情"))
                    }
                    TextButton(onClick = {
                        contextMenuCard = null
                        isMultiSelectMode = true
                        selectedCardIds = selectedCardIds + c.id
                    }) {
                        Text(L10n.tr("多选卡片"))
                    }
                    TextButton(onClick = {
                        contextMenuCard = null
                        HapticManager.stampImpact()
                        val updated = if (c.status == CardStatus.USED) {
                            c.copy(status = CardStatus.ACTIVE, redeemedDateEpochMillis = null)
                        } else {
                            c.copy(status = CardStatus.USED, redeemedDateEpochMillis = System.currentTimeMillis())
                        }
                        onUpdateCard(updated)
                    }) {
                        Text(if (c.status == CardStatus.USED) L10n.tr("恢复为待使用") else L10n.tr("标记为已使用"))
                    }
                    TextButton(onClick = {
                        contextMenuCard = null
                        pendingDeleteCard = c
                    }) {
                        Text(L10n.tr("删除卡片"), color = palette.accentDestructive)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { contextMenuCard = null }) { Text(L10n.tr("取消")) }
            }
        )
    }

    pendingDeleteCard?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCard = null },
            title = { Text(L10n.fmt("将「%s」移入废纸篓？", card.title)) },
            text = { Text(L10n.tr("卡片将在废纸篓保留 30 天，期间随时可以恢复。")) },
            confirmButton = {
                TextButton(onClick = {
                    moveCardToTrashWithUndo(card)
                    pendingDeleteCard = null
                }) {
                    Text(L10n.tr("移入废纸篓"), color = palette.accentDestructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCard = null }) { Text(L10n.tr("取消")) }
            }
        )
    }
}

private fun categoryIcon(cat: CardCategory): ImageVector = when (cat) {
    CardCategory.GIFT_CARD -> Icons.Filled.CardGiftcard
    CardCategory.TRAIN_TICKET -> Icons.Filled.Train
    CardCategory.MOVIE_TICKET -> Icons.Filled.ConfirmationNumber
}

@Composable
private fun CircleIconButton(icon: ImageVector, palette: FolioThemePalette, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(palette.surface)
            .border(0.8.dp, palette.border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = palette.primaryText.copy(alpha = 0.90f), modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun SlimHomeHeader(
    cardCount: Int,
    trashedCount: Int,
    palette: FolioThemePalette,
    onSearchClick: () -> Unit,
    onFootprintClick: () -> Unit,
    onMovieWallClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onTrashClick: () -> Unit,
    onAddClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().height(60.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Foliot", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
            Text(
                text = L10n.fmt("%d 张藏品 · %d 个票夹", cardCount, CardCategory.entries.size),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.secondaryText
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.surface)
                    .border(0.8.dp, palette.border, CircleShape)
                    .clickable(onClick = onSearchClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Search, contentDescription = L10n.tr("搜索票卡"), tint = palette.primaryText.copy(alpha = 0.90f), modifier = Modifier.size(18.dp))
            }

            Box {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.surface)
                        .border(0.8.dp, palette.border, CircleShape)
                        .clickable { HapticManager.cardTap(); menuExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.MoreHoriz, contentDescription = L10n.tr("更多功能"), tint = palette.primaryText.copy(alpha = 0.90f), modifier = Modifier.size(18.dp))
                }
                if (trashedCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-1).dp, y = 1.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color.Red.copy(alpha = 0.92f))
                    )
                }

                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(L10n.tr("铁路足迹")) },
                        leadingIcon = { Icon(Icons.Filled.Verified, contentDescription = null) },
                        onClick = { menuExpanded = false; onFootprintClick() }
                    )
                    DropdownMenuItem(
                        text = { Text(L10n.tr("观影票根墙")) },
                        leadingIcon = { Icon(Icons.Filled.Movie, contentDescription = null) },
                        onClick = { menuExpanded = false; onMovieWallClick() }
                    )
                    HorizontalDivider()
                    AppAppearance.entries.forEach { mode ->
                        val selected = FolioAppearanceManager.selectedAppearance == mode
                        val icon = when (mode) {
                            AppAppearance.SYSTEM -> Icons.Filled.Contrast
                            AppAppearance.DARK -> Icons.Filled.DarkMode
                            AppAppearance.LIGHT -> Icons.Filled.LightMode
                        }
                        DropdownMenuItem(
                            text = { Text(mode.displayName) },
                            leadingIcon = { Icon(if (selected) Icons.Filled.Check else icon, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                HapticManager.cardTap()
                                FolioAppearanceManager.updateAppearance(mode)
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(L10n.tr("设置")) },
                        leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        onClick = { menuExpanded = false; onSettingsClick() }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(if (trashedCount == 0) L10n.tr("废纸篓") else L10n.fmt("废纸篓（%d）", trashedCount))
                        },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                        onClick = { menuExpanded = false; onTrashClick() }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.primaryButtonBg)
                    .clickable(onClick = onAddClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Add, contentDescription = L10n.tr("添加新卡片"), tint = palette.primaryButtonFg, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun HomeInlineSearchBar(
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    palette: FolioThemePalette,
    onClear: () -> Unit,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(60.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(15.dp))
                .background(palette.surface)
                .border(0.8.dp, palette.border, RoundedCornerShape(15.dp))
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(16.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (searchText.isEmpty()) {
                    Text(
                        text = L10n.tr("搜索影片、影院、品牌、车站、车次或备注…"),
                        fontSize = 14.sp,
                        color = palette.tertiaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = searchText,
                    onValueChange = onSearchTextChange,
                    singleLine = true,
                    textStyle = TextStyle(color = palette.primaryText, fontSize = 14.5.sp),
                    cursorBrush = SolidColor(palette.accentBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (searchText.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = palette.tertiaryText,
                    modifier = Modifier.size(16.dp).clickable { onClear() }
                )
            }
        }
        Text(
            text = L10n.tr("取消"),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.primaryText.copy(alpha = 0.88f),
            modifier = Modifier.clickable { HapticManager.cardTap(); onCancel() }.padding(horizontal = 4.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UpcomingCarouselSection(
    items: List<FolioCard>,
    palette: FolioThemePalette,
    onSelectCard: (FolioCard) -> Unit,
    onLongPressCard: (FolioCard) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val scope = rememberCoroutineScope()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(L10n.tr("待使用 · 即将到来"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
            if (items.size > 1) {
                if (items.size <= 6) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        items.indices.forEach { idx ->
                            val isCurrent = pagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .width(if (isCurrent) 16.dp else 6.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) palette.primaryText else palette.tertiaryText.copy(alpha = 0.65f))
                                    .clickable {
                                        HapticManager.cardTap()
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${items.size}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.secondaryText,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.surface)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val card = items[page]
            CardFrontRouterView(
                card = card,
                isCompact = false,
                modifier = Modifier
                    .combinedClickable(
                        onClick = { onSelectCard(card) },
                        onLongClick = { onLongPressCard(card) }
                    )
            )
        }
    }
}

@Composable
private fun FolioFolderPocketCard(
    category: CardCategory,
    cards: List<FolioCard>,
    palette: FolioThemePalette,
    summaryText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val previewCards = cards.take(3)
    val shape = RoundedCornerShape(22.dp)

    Column(
        modifier = modifier
            .shadow(8.dp, shape, ambientColor = palette.pocketShadow)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(palette.pocketShellTop, palette.pocketShellBottom)))
            .border(0.8.dp, palette.pocketBorder, shape)
            .clickable(onClick = onClick)
    ) {
        // Card Peek Window
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clipToBounds(),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (previewCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .height(52.dp)
                        .border(1.dp, palette.dashedBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(categoryIcon(category), contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(20.dp))
                }
            } else {
                previewCards.reversed().forEachIndexed { idx, card ->
                    val depth = previewCards.size - 1 - idx
                    val rot = when (depth) {
                        0 -> 0f
                        1 -> -2.4f
                        else -> 2.2f
                    }
                    MiniFolderPeekCard(
                        card = card,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = (10 + depth * 5).dp)
                            .offset(y = (12 - depth * 12).dp)
                            .rotate(rot)
                    )
                }
            }
        }

        // Pocket Lip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(palette.pocketLipTop, palette.pocketLipBottom)))
        ) {
            Box(Modifier.fillMaxWidth().height(0.8.dp).background(palette.pocketLipHairline))
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(categoryIcon(category), contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(13.dp))
                        Text(category.displayName, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = palette.primaryText, maxLines = 1)
                    }
                    Text("${cards.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                }
                Text(summaryText, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = palette.secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun MiniFolderPeekCard(card: FolioCard, modifier: Modifier = Modifier) {
    val isLight = card.theme.isLightSurface
    val primaryColor = if (isLight) Color(0.13f, 0.16f, 0.20f) else card.theme.foregroundTint
    val shape = RoundedCornerShape(11.dp)

    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(Brush.linearGradient(card.theme.gradientColors))
            .border(0.7.dp, if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.20f), shape)
            .padding(horizontal = 9.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when (val p = card.payload) {
                is CardPayload.GiftCard -> {
                    Text(p.value.brandName, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = primaryColor.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(if (card.status == CardStatus.USED) p.value.formattedAmount else p.value.formattedRemaining, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1)
                }
                is CardPayload.TrainTicket -> {
                    Text("${p.value.departureStation} → ${p.value.arrivalStation}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(p.value.trainNumber, fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = Color(0.72f, 0.24f, 0.28f), maxLines = 1)
                }
                is CardPayload.MovieTicket -> {
                    Text(p.value.movieTitle, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(p.value.primaryFormatBadge, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = if (isLight) Color(0.73f, 0.17f, 0.16f) else primaryColor.copy(alpha = 0.9f), maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CardStackList(
    items: List<FolioCard>,
    isExpandedDeck: Boolean,
    isMultiSelectMode: Boolean,
    selectedCardIds: Set<String>,
    cardHeight: Dp,
    exposedStep: Dp,
    palette: FolioThemePalette,
    onCardTap: (FolioCard) -> Unit,
    onCardLongPress: (FolioCard) -> Unit
) {
    val hasAnySelection = isMultiSelectMode && selectedCardIds.isNotEmpty()

    if (isExpandedDeck) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
            items.forEach { card ->
                val isSelected = isMultiSelectMode && card.id in selectedCardIds
                StackCardItem(
                    card = card,
                    isCompact = false,
                    isMultiSelectMode = isMultiSelectMode,
                    isSelected = isSelected,
                    dimmed = hasAnySelection && !isSelected,
                    cardHeight = cardHeight,
                    palette = palette,
                    onTap = { onCardTap(card) },
                    onLongPress = { onCardLongPress(card) }
                )
            }
        }
    } else {
        // Safe overlapping Wallet-style stack with deterministic height
        val totalHeight = if (items.isEmpty()) 0.dp else exposedStep * (items.size - 1) + cardHeight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight + 8.dp)
                .padding(top = 4.dp)
        ) {
            items.forEachIndexed { idx, card ->
                val isSelected = isMultiSelectMode && card.id in selectedCardIds
                val isLast = idx == items.lastIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = exposedStep * idx)
                        .zIndex(idx.toFloat())
                ) {
                    StackCardItem(
                        card = card,
                        isCompact = !isLast,
                        isMultiSelectMode = isMultiSelectMode,
                        isSelected = isSelected,
                        dimmed = hasAnySelection && !isSelected,
                        cardHeight = cardHeight,
                        palette = palette,
                        onTap = { onCardTap(card) },
                        onLongPress = { onCardLongPress(card) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StackCardItem(
    card: FolioCard,
    isCompact: Boolean,
    isMultiSelectMode: Boolean,
    isSelected: Boolean,
    dimmed: Boolean,
    cardHeight: Dp,
    palette: FolioThemePalette,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.015f else 1.0f,
        animationSpec = FolioMotion.deckSpring(),
        label = "multiSelectScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .scale(scale)
            .alpha(if (dimmed) 0.70f else 1.0f)
            .combinedClickable(onClick = onTap, onLongClick = onLongPress)
    ) {
        CardFrontRouterView(
            card = card,
            isCompact = isCompact,
            modifier = Modifier.fillMaxSize()
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(2.2.dp, palette.accentBlue, RoundedCornerShape(16.dp))
            )
        }
        if (isMultiSelectMode) {
            DeckSelectionCheckBadge(
                isSelected = isSelected,
                accentColor = palette.accentBlue,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
            )
        }
    }
}

@Composable
private fun SearchResultsSection(
    items: List<FolioCard>,
    isMultiSelectMode: Boolean,
    selectedCardIds: Set<String>,
    selectedBatchCount: Int,
    isExpandedDeck: Boolean,
    cardHeight: Dp,
    exposedStep: Dp,
    palette: FolioThemePalette,
    onEnterMultiSelect: () -> Unit,
    onExitMultiSelect: () -> Unit,
    onToggleSelectAll: (Boolean) -> Unit,
    onSmartSelect: (DeckSmartSelectRule) -> Unit,
    onToggleExpand: () -> Unit,
    onCardTap: (FolioCard) -> Unit,
    onCardLongPress: (FolioCard) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (isMultiSelectMode) {
            val allSel = items.isNotEmpty() && items.all { it.id in selectedCardIds }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (allSel) L10n.tr("取消全选") else L10n.tr("全选"),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primaryText,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surface)
                        .border(0.8.dp, palette.border, CircleShape)
                        .clickable { HapticManager.cardTap(); onToggleSelectAll(allSel) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
                Text(
                    text = if (selectedBatchCount == 0) L10n.fmt("搜索结果 · %d 张", items.size) else L10n.fmt("已选 %d 张", selectedBatchCount),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
                Text(
                    text = L10n.tr("完成"),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryButtonFg,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.primaryButtonBg)
                        .clickable { HapticManager.cardTap(); onExitMultiSelect() }
                        .padding(horizontal = 13.dp, vertical = 6.dp)
                )
            }
            if (items.isNotEmpty()) {
                DeckSmartSelectBar(items, items.any { it.category != CardCategory.GIFT_CARD }, palette, onSmartSelect)
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(L10n.fmt("搜索结果 · %d 张", items.size), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (items.isNotEmpty()) {
                        Text(
                            text = L10n.tr("选择"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText.copy(alpha = 0.86f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.surface)
                                .border(0.8.dp, palette.border, CircleShape)
                                .clickable { HapticManager.cardTap(); onEnterMultiSelect() }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                    if (items.size > 1) {
                        Text(
                            text = if (isExpandedDeck) L10n.tr("安全叠放") else L10n.tr("展开全部"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText.copy(alpha = 0.86f),
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.surfaceStrong)
                                .clickable { HapticManager.cardTap(); onToggleExpand() }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        if (items.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(36.dp))
                Text(L10n.tr("没有找到匹配的票卡"), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText.copy(alpha = 0.88f))
                Text(L10n.tr("试试搜索品牌名、车站名、车次号或卡片备注"), fontSize = 12.5.sp, color = palette.secondaryText)
            }
        } else {
            CardStackList(items, isExpandedDeck, isMultiSelectMode, selectedCardIds, cardHeight, exposedStep, palette, onCardTap, onCardLongPress)
        }
    }
}

@Composable
private fun UndoToastBar(
    message: String,
    isDeletion: Boolean,
    palette: FolioThemePalette,
    modifier: Modifier = Modifier,
    onUndo: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 22.dp)
            .shadow(14.dp, CircleShape, ambientColor = palette.pocketShadow)
            .clip(CircleShape)
            .background(palette.chromePillFill)
            .border(0.8.dp, palette.chromePillBorder, CircleShape)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (isDeletion) Icons.Filled.Delete else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isDeletion) palette.secondaryText else palette.accentMint,
                modifier = Modifier.size(16.dp)
            )
            Text(message, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = L10n.tr("撤销"),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accentBlue,
            modifier = Modifier.clickable(onClick = onUndo).padding(4.dp)
        )
    }
}
