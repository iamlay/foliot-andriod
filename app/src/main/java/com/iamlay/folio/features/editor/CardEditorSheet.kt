package com.iamlay.folio.features.editor

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.CardTheme
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.GiftCardCurrencyOption
import com.iamlay.folio.core.models.GiftCardPayload
import com.iamlay.folio.core.models.MovieTicketPayload
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.models.TrainTicketPayload
import com.iamlay.folio.core.models.formatPlainNumber
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.ocr.CardTextParser
import com.iamlay.folio.core.ocr.FolioOCRService
import com.iamlay.folio.core.ocr.ParsedCardDraft
import com.iamlay.folio.core.storage.PendingSharedImport
import com.iamlay.folio.core.theme.FolioThemePalette
import com.iamlay.folio.core.theme.folioPalette
import com.iamlay.folio.features.cardtypes.CardFrontRouterView
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardEditorSheet(
    existingCard: FolioCard? = null,
    initialCategory: CardCategory? = null,
    initialImport: PendingSharedImport? = null,
    onSave: (FolioCard) -> Unit,
    onBatchSave: ((List<FolioCard>) -> Unit)? = null,
    onDelete: ((FolioCard) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val startCategory = existingCard?.category ?: initialCategory ?: CardCategory.GIFT_CARD
    var category by remember { mutableStateOf(startCategory) }
    var status by remember { mutableStateOf(existingCard?.status ?: CardStatus.ACTIVE) }
    var theme by remember { mutableStateOf(existingCard?.theme ?: CardTheme.defaultFor(startCategory)) }
    var isFavorite by remember { mutableStateOf(existingCard?.isFavorite ?: false) }
    var notes by remember { mutableStateOf(existingCard?.notes ?: "") }

    // Gift card fields
    val initGift = (existingCard?.payload as? CardPayload.GiftCard)?.value
    var brandName by remember { mutableStateOf(initGift?.brandName ?: "Apple") }
    var regionLabel by remember { mutableStateOf(initGift?.regionLabel ?: "中国大陆") }
    var currencyCode by remember { mutableStateOf(initGift?.currencyCode ?: "CNY") }
    var amountText by remember { mutableStateOf(initGift?.let { formatPlainNumber(it.amount) } ?: "500") }
    var remainingText by remember { mutableStateOf(initGift?.let { formatPlainNumber(it.remainingAmount) } ?: "500") }
    var redeemCode by remember { mutableStateOf(initGift?.redeemCode ?: "") }
    var purchaseChannel by remember { mutableStateOf(initGift?.purchaseChannel ?: "") }
    var purchaseDateMillis by remember { mutableLongStateOf(initGift?.purchaseDateEpochMillis ?: System.currentTimeMillis()) }
    var revealRedeemCode by remember { mutableStateOf(false) }

    // Train ticket fields
    val initTrain = (existingCard?.payload as? CardPayload.TrainTicket)?.value
    val now = remember { System.currentTimeMillis() }
    var passengerName by remember { mutableStateOf(initTrain?.passengerName ?: "") }
    var trainNumber by remember { mutableStateOf(initTrain?.trainNumber ?: "G") }
    var departureStation by remember { mutableStateOf(initTrain?.departureStation ?: "") }
    var departureCode by remember { mutableStateOf(initTrain?.departureCode ?: "") }
    var arrivalStation by remember { mutableStateOf(initTrain?.arrivalStation ?: "") }
    var arrivalCode by remember { mutableStateOf(initTrain?.arrivalCode ?: "") }
    var departureTimeMillis by remember { mutableLongStateOf(initTrain?.departureTimeEpochMillis ?: (now + 24 * 3_600_000L)) }
    var arrivalTimeMillis by remember { mutableLongStateOf(initTrain?.arrivalTimeEpochMillis ?: (now + 28 * 3_600_000L)) }
    var carriage by remember { mutableStateOf(initTrain?.carriage ?: "") }
    var seatNumber by remember { mutableStateOf(initTrain?.seatNumber ?: "") }
    var seatClass by remember { mutableStateOf(initTrain?.seatClass ?: "二等座") }
    var gate by remember { mutableStateOf(initTrain?.gate ?: "") }
    var priceText by remember { mutableStateOf(initTrain?.let { formatPlainNumber(it.price) } ?: "") }
    var orderNumber by remember { mutableStateOf(initTrain?.orderNumber ?: "") }
    var hasPostmark by remember { mutableStateOf(initTrain?.hasPostmark ?: false) }

    // Movie ticket fields
    val initMovie = (existingCard?.payload as? CardPayload.MovieTicket)?.value
    var movieTitle by remember { mutableStateOf(initMovie?.movieTitle ?: "") }
    var movieOriginalTitle by remember { mutableStateOf(initMovie?.originalTitle ?: "") }
    var cinemaName by remember { mutableStateOf(initMovie?.cinemaName ?: "") }
    var hallName by remember { mutableStateOf(initMovie?.hallName ?: "") }
    var movieSeatLabel by remember { mutableStateOf(initMovie?.seatLabel ?: "") }
    var movieShowtimeMillis by remember { mutableLongStateOf(initMovie?.showtimeEpochMillis ?: (now + 3 * 3_600_000L)) }
    var movieFormatLabel by remember { mutableStateOf(initMovie?.formatLabel ?: "IMAX 2D · 原版") }
    var moviePriceText by remember { mutableStateOf(initMovie?.let { formatPlainNumber(it.price) } ?: "") }
    var movieChannel by remember { mutableStateOf(initMovie?.channel ?: "淘票票") }
    var movieTicketCode by remember { mutableStateOf(initMovie?.ticketCode ?: "") }
    var movieHasWatchedStamp by remember { mutableStateOf(initMovie?.hasWatchedStamp ?: false) }
    var movieIsStubTorn by remember { mutableStateOf(initMovie?.isStubTorn ?: false) }
    var movieRating by remember { mutableIntStateOf(initMovie?.rating ?: 0) }

    // OCR state
    var isRecognizing by remember { mutableStateOf(false) }
    var ocrStatusMessage by remember { mutableStateOf<String?>(null) }
    var ocrIsError by remember { mutableStateOf(false) }
    var lastRawOCRText by remember { mutableStateOf("") }
    var showRawOCRText by remember { mutableStateOf(false) }
    var detectedMovieCandidates by remember { mutableStateOf<List<ParsedCardDraft>>(emptyList()) }
    var selectedMovieCandidateIdx by remember { mutableIntStateOf(0) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val seatClassOptions = listOf("二等座", "一等座", "商务座", "软卧", "硬卧", "硬座", "无座", "新空调软卧", "新空调硬卧", "新空调硬座", "动卧")
    val movieFormatQuickOptions = listOf("IMAX 2D · 原版", "CINITY 2D", "杜比影院", "3D 国语", "2D 修复版", "4DX")

    val activeThemes = when (category) {
        CardCategory.GIFT_CARD -> CardTheme.giftThemes
        CardCategory.TRAIN_TICKET -> CardTheme.ticketThemes
        CardCategory.MOVIE_TICKET -> CardTheme.movieThemes
    }

    fun applyMovieDraft(draft: ParsedCardDraft) {
        movieTitle = draft.movieTitle.orEmpty()
        movieOriginalTitle = draft.originalTitle.orEmpty()
        cinemaName = draft.cinemaName.orEmpty()
        hallName = draft.hallName.orEmpty()
        movieSeatLabel = draft.movieSeatLabel.orEmpty()
        draft.showtimeEpochMillis?.let { movieShowtimeMillis = it }
        movieFormatLabel = draft.formatLabel ?: "2D"
        moviePriceText = draft.price?.let { formatPlainNumber(it) } ?: ""
        draft.movieChannel?.let { movieChannel = it }
        movieTicketCode = draft.ticketCode.orEmpty()
        draft.suggestedStatus?.let { status = it }
    }

    fun applyParsedText(rawText: String) {
        lastRawOCRText = rawText
        val draft = CardTextParser.parse(rawText, preferredCategory = category)

        if (existingCard == null && category != draft.suggestedCategory) {
            category = draft.suggestedCategory
            theme = CardTheme.defaultFor(draft.suggestedCategory)
        }

        when (draft.suggestedCategory) {
            CardCategory.GIFT_CARD -> {
                draft.redeemCode?.let { redeemCode = it; revealRedeemCode = true }
                draft.amount?.let { val v = formatPlainNumber(it); amountText = v; remainingText = v }
                draft.currencyCode?.let { currencyCode = it }
                draft.regionLabel?.let { regionLabel = it }
                draft.purchaseChannel?.let { purchaseChannel = it }
            }
            CardCategory.TRAIN_TICKET -> {
                draft.trainNumber?.let { trainNumber = it }
                draft.departureStation?.let { departureStation = it }
                draft.arrivalStation?.let { arrivalStation = it }
                draft.departureTimeEpochMillis?.let { dt ->
                    departureTimeMillis = dt
                    arrivalTimeMillis = draft.arrivalTimeEpochMillis ?: (dt + 3 * 3_600_000L)
                }
                draft.carriage?.let { carriage = it }
                draft.seatNumber?.let { seatNumber = it }
                draft.seatClass?.let { seatClass = it }
                draft.gate?.let { gate = it }
                draft.price?.let { priceText = formatPlainNumber(it) }
                draft.orderNumber?.let { orderNumber = it }
                draft.passengerName?.let { passengerName = it }
            }
            CardCategory.MOVIE_TICKET -> {
                if (draft.movieCandidates.size > 1) {
                    detectedMovieCandidates = draft.movieCandidates
                    selectedMovieCandidateIdx = 0
                    applyMovieDraft(draft.movieCandidates[0])
                } else {
                    detectedMovieCandidates = emptyList()
                    selectedMovieCandidateIdx = 0
                    applyMovieDraft(draft)
                }
            }
        }

        if (draft.detectedFields.isEmpty()) {
            ocrIsError = true
            ocrStatusMessage = L10n.tr("已读取文字，但未匹配到关键字段，可点「查看原文」手动核对。")
        } else {
            ocrIsError = false
            ocrStatusMessage = if (draft.movieCandidates.size > 1) {
                L10n.fmt("已识别 %d 张电影票（当前：%s）", draft.movieCandidates.size, draft.movieTitle ?: "第1张")
            } else {
                "${L10n.tr("已自动填入：")}${draft.detectedFields.joinToString("、")}"
            }
            HapticManager.success()
        }
    }

    fun recognizeImageBytes(bytes: ByteArray) {
        scope.launch {
            isRecognizing = true
            ocrStatusMessage = null
            ocrIsError = false
            try {
                val text = FolioOCRService.recognizeText(bytes)
                applyParsedText(text)
            } catch (e: Exception) {
                ocrIsError = true
                ocrStatusMessage = e.message ?: L10n.tr("未在图片中识别到文字，请尝试更清晰或亮度更高的截图。")
            } finally {
                isRecognizing = false
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            if (bytes != null) recognizeImageBytes(bytes)
            else {
                ocrIsError = true
                ocrStatusMessage = L10n.tr("无法读取所选图片，请换一张清晰截图重试。")
            }
        }
    }

    LaunchedEffect(initialImport?.id) {
        if (initialImport != null) {
            if (initialImport.imageBytes != null) {
                recognizeImageBytes(initialImport.imageBytes)
            } else if (!initialImport.text.isNullOrBlank()) {
                applyParsedText(initialImport.text)
            }
        }
    }

    fun buildCard(id: String): FolioCard = when (category) {
        CardCategory.GIFT_CARD -> {
            val amount = amountText.trim().toDoubleOrNull() ?: 0.0
            val remaining = if (remainingText.isBlank()) amount else (remainingText.trim().toDoubleOrNull() ?: 0.0)
            val brand = brandName.trim().ifEmpty { "Apple" }
            val code = redeemCode.trim()
            val channel = purchaseChannel.trim()
            FolioCard(
                id = id,
                category = CardCategory.GIFT_CARD,
                title = "$brand Gift Card",
                subtitle = "$regionLabel · ${channel.ifEmpty { "礼品卡" }}",
                status = status,
                theme = theme,
                issuedDateEpochMillis = purchaseDateMillis,
                redeemedDateEpochMillis = if (status == CardStatus.USED) (existingCard?.redeemedDateEpochMillis ?: System.currentTimeMillis()) else null,
                isFavorite = isFavorite,
                notes = notes.trim(),
                payload = CardPayload.GiftCard(
                    GiftCardPayload(
                        brandName = brand,
                        amount = amount,
                        remainingAmount = if (status == CardStatus.USED) 0.0 else remaining,
                        currencyCode = currencyCode,
                        regionLabel = regionLabel,
                        redeemCode = code.ifEmpty { "XXXX-XXXX-XXXX-XXXX" },
                        purchaseChannel = channel.ifEmpty { "未填写渠道" },
                        purchaseDateEpochMillis = purchaseDateMillis
                    )
                )
            )
        }
        CardCategory.TRAIN_TICKET -> {
            val dep = departureStation.trim().ifEmpty { "出发站" }
            val arr = arrivalStation.trim().ifEmpty { "到达站" }
            val train = trainNumber.trim().ifEmpty { "G--" }.uppercase(Locale.ROOT)
            FolioCard(
                id = id,
                category = CardCategory.TRAIN_TICKET,
                title = "$dep → $arr",
                subtitle = "$train · $seatClass",
                status = status,
                theme = theme,
                issuedDateEpochMillis = departureTimeMillis,
                redeemedDateEpochMillis = if (status == CardStatus.USED) (existingCard?.redeemedDateEpochMillis ?: System.currentTimeMillis()) else null,
                isFavorite = isFavorite,
                notes = notes.trim(),
                payload = CardPayload.TrainTicket(
                    TrainTicketPayload(
                        passengerName = passengerName.trim().ifEmpty { "旅客" },
                        trainNumber = train,
                        departureStation = dep,
                        departureCode = departureCode.trim().uppercase(Locale.ROOT),
                        arrivalStation = arr,
                        arrivalCode = arrivalCode.trim().uppercase(Locale.ROOT),
                        departureTimeEpochMillis = departureTimeMillis,
                        arrivalTimeEpochMillis = arrivalTimeMillis,
                        carriage = carriage.trim().ifEmpty { "--车" },
                        seatNumber = seatNumber.trim().ifEmpty { "--号" },
                        seatClass = seatClass,
                        gate = gate.trim().ifEmpty { "--" }.uppercase(Locale.ROOT),
                        price = priceText.trim().toDoubleOrNull() ?: 0.0,
                        orderNumber = orderNumber.trim().uppercase(Locale.ROOT),
                        hasPostmark = hasPostmark
                    )
                )
            )
        }
        CardCategory.MOVIE_TICKET -> {
            val finalTitle = movieTitle.trim().ifEmpty { "未命名影片" }
            val finalCinema = cinemaName.trim().ifEmpty { "影院名称" }
            val finalFmt = movieFormatLabel.trim().ifEmpty { "2D" }
            val payload = MovieTicketPayload(
                movieTitle = finalTitle,
                originalTitle = movieOriginalTitle.trim(),
                cinemaName = finalCinema,
                hallName = hallName.trim().ifEmpty { "1号厅" },
                seatLabel = movieSeatLabel.trim().ifEmpty { "--排 --座" },
                showtimeEpochMillis = movieShowtimeMillis,
                formatLabel = finalFmt,
                price = moviePriceText.trim().toDoubleOrNull() ?: 0.0,
                currencyCode = "CNY",
                channel = movieChannel.trim(),
                ticketCode = movieTicketCode.trim().uppercase(Locale.ROOT),
                hasWatchedStamp = movieHasWatchedStamp,
                isStubTorn = movieIsStubTorn,
                rating = movieRating
            )
            FolioCard(
                id = id,
                category = CardCategory.MOVIE_TICKET,
                title = finalTitle,
                subtitle = "$finalCinema · ${payload.primaryFormatBadge}",
                status = status,
                theme = theme,
                issuedDateEpochMillis = movieShowtimeMillis,
                redeemedDateEpochMillis = if (status == CardStatus.USED) (existingCard?.redeemedDateEpochMillis ?: System.currentTimeMillis()) else null,
                isFavorite = isFavorite,
                notes = notes.trim(),
                payload = CardPayload.MovieTicket(payload)
            )
        }
    }

    val previewCard = buildCard(existingCard?.id ?: "preview")
    val canSave = when (category) {
        CardCategory.GIFT_CARD -> brandName.isNotBlank() && (amountText.trim().toDoubleOrNull() ?: 0.0) > 0 && redeemCode.isNotBlank()
        CardCategory.TRAIN_TICKET -> trainNumber.isNotBlank() && departureStation.isNotBlank() && arrivalStation.isNotBlank()
        CardCategory.MOVIE_TICKET -> movieTitle.isNotBlank() && cinemaName.isNotBlank()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.sheetBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
        ) {
            // Top Nav Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = L10n.tr("取消"),
                    fontSize = 15.sp,
                    color = palette.secondaryText,
                    modifier = Modifier.clickable { onDismiss() }.padding(6.dp)
                )
                Text(
                    text = if (existingCard == null) L10n.tr("添加卡片") else L10n.tr("编辑卡片"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
                Text(
                    text = if (existingCard == null && category == CardCategory.MOVIE_TICKET) L10n.tr("打印出票") else L10n.tr("保存"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (canSave) palette.accentBlue else palette.tertiaryText,
                    modifier = Modifier
                        .clickable(enabled = canSave) {
                            HapticManager.success()
                            onSave(buildCard(existingCard?.id ?: UUID.randomUUID().toString()))
                            onDismiss()
                        }
                        .padding(6.dp)
                )
            }

            HorizontalDivider(color = palette.border)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Card Preview
                CardFrontRouterView(card = previewCard, isCompact = false)

                // Smart Offline OCR Section
                EditorCardSection(
                    title = L10n.tr("端侧离线智能识别（ML Kit）"),
                    footer = L10n.tr("图片与文字均在设备本地识别，不会上传至任何服务器。"),
                    palette = palette
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accentBlue.copy(alpha = 0.16f))
                                .clickable(enabled = !isRecognizing) {
                                    HapticManager.cardTap()
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isRecognizing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accentBlue)
                            } else {
                                Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isRecognizing) L10n.tr("识别中…") else L10n.tr("相册截图 OCR"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentBlue
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceStrong)
                                .clickable(enabled = !isRecognizing) {
                                    HapticManager.cardTap()
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                                    if (clipText.isNullOrEmpty()) {
                                        ocrIsError = true
                                        ocrStatusMessage = L10n.tr("剪贴板为空，请先复制礼品卡、12306 行程或猫眼/淘票票取票文本。")
                                    } else {
                                        applyParsedText(clipText)
                                    }
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.tr("粘贴文本解析"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                        }
                    }

                    if (ocrStatusMessage != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val tint = if (ocrIsError) Color(1.0f, 0.62f, 0.22f) else palette.accentMint
                            Icon(if (ocrIsError) Icons.Filled.Warning else Icons.Filled.AutoAwesome, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                            Text(ocrStatusMessage!!, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tint, modifier = Modifier.weight(1f))
                            if (lastRawOCRText.isNotEmpty()) {
                                Text(
                                    text = if (showRawOCRText) L10n.tr("隐藏原文") else L10n.tr("查看原文"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accentBlue,
                                    modifier = Modifier.clickable { showRawOCRText = !showRawOCRText }
                                )
                            }
                        }
                    }

                    if (detectedMovieCandidates.size > 1 && category == CardCategory.MOVIE_TICKET) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(L10n.fmt("检测到 %d 张电影票，点选切换", detectedMovieCandidates.size), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.secondaryText)
                                if (existingCard == null && onBatchSave != null) {
                                    Text(
                                        text = L10n.fmt("全部导入 %d 张", detectedMovieCandidates.size),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(palette.accentBlue)
                                            .clickable {
                                                val cycle = CardTheme.movieThemes
                                                val startIdx = cycle.indexOf(theme).coerceAtLeast(0)
                                                val built = detectedMovieCandidates.mapIndexed { idx, d ->
                                                    val t = d.movieTitle?.trim().orEmpty().ifEmpty { "未命名影片" }
                                                    val c = d.cinemaName?.trim().orEmpty().ifEmpty { "影院名称" }
                                                    val h = d.hallName?.trim().orEmpty().ifEmpty { "1号厅" }
                                                    val s = d.movieSeatLabel?.trim().orEmpty().ifEmpty { "--排 --座" }
                                                    val f = d.formatLabel?.trim().orEmpty().ifEmpty { "2D" }
                                                    val st = d.showtimeEpochMillis ?: System.currentTimeMillis()
                                                    val cs = d.suggestedStatus ?: status
                                                    val p = MovieTicketPayload(
                                                        movieTitle = t,
                                                        originalTitle = d.originalTitle.orEmpty(),
                                                        cinemaName = c,
                                                        hallName = h,
                                                        seatLabel = s,
                                                        showtimeEpochMillis = st,
                                                        formatLabel = f,
                                                        price = d.price ?: 0.0,
                                                        currencyCode = "CNY",
                                                        channel = d.movieChannel ?: movieChannel,
                                                        ticketCode = d.ticketCode.orEmpty(),
                                                        hasWatchedStamp = cs == CardStatus.USED,
                                                        isStubTorn = false,
                                                        rating = 0
                                                    )
                                                    FolioCard(
                                                        id = UUID.randomUUID().toString(),
                                                        category = CardCategory.MOVIE_TICKET,
                                                        title = t,
                                                        subtitle = "$c · ${p.primaryFormatBadge}",
                                                        status = cs,
                                                        theme = cycle[(startIdx + idx) % cycle.size],
                                                        issuedDateEpochMillis = st,
                                                        redeemedDateEpochMillis = if (cs == CardStatus.USED) st else null,
                                                        payload = CardPayload.MovieTicket(p)
                                                    )
                                                }
                                                HapticManager.success()
                                                onBatchSave(built)
                                                onDismiss()
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                detectedMovieCandidates.forEachIndexed { idx, cand ->
                                    val sel = idx == selectedMovieCandidateIdx
                                    Text(
                                        text = cand.movieTitle ?: L10n.fmt("影片 %d", idx + 1),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (sel) Color.White else palette.primaryText,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (sel) palette.accentBlue else palette.surfaceStrong)
                                            .clickable {
                                                HapticManager.cardTap()
                                                selectedMovieCandidateIdx = idx
                                                applyMovieDraft(cand)
                                            }
                                            .padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showRawOCRText && lastRawOCRText.isNotEmpty()) {
                        Text(
                            text = lastRawOCRText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.secondaryText,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                // Category, Theme Swatches & Status
                EditorCardSection(title = L10n.tr("卡片类型与外观"), palette = palette) {
                    if (existingCard == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceStrong)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CardCategory.entries.forEach { cat ->
                                val sel = category == cat
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) palette.selectedPillBg else Color.Transparent)
                                        .clickable {
                                            HapticManager.cardTap()
                                            category = cat
                                            theme = CardTheme.defaultFor(cat)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat.displayName,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (sel) palette.selectedPillFg else palette.secondaryText
                                    )
                                }
                            }
                        }
                    }

                    // Theme Swatches
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(L10n.tr("卡面主题"), fontSize = 13.sp, color = palette.secondaryText)
                        Text(theme.displayName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = palette.primaryText)
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        activeThemes.forEach { item ->
                            val isSelected = theme == item
                            Box(
                                modifier = Modifier
                                    .scale(if (isSelected) 1.12f else 1.0f)
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(item.gradientColors))
                                    .border(
                                        width = if (isSelected) 2.4.dp else 0.9.dp,
                                        color = if (isSelected) palette.primaryText else palette.border,
                                        shape = CircleShape
                                    )
                                    .clickable { HapticManager.cardTap(); theme = item },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!item.isLightSurface && item.foregroundTint != Color.White) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(item.foregroundTint))
                                }
                            }
                        }
                    }

                    // Status Pills
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CardStatus.entries.forEach { st ->
                            val sel = status == st
                            Text(
                                text = st.displayName,
                                fontSize = 12.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) palette.selectedPillFg else palette.secondaryText,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (sel) palette.selectedPillBg else palette.surfaceStrong)
                                    .clickable { HapticManager.cardTap(); status = st }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(L10n.tr("标星收藏"), fontSize = 14.sp, color = palette.primaryText)
                        Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                    }
                }

                // Category-Specific Fields
                when (category) {
                    CardCategory.GIFT_CARD -> {
                        EditorCardSection(title = L10n.tr("礼品卡信息"), palette = palette) {
                            EditorTextField(brandName, { brandName = it }, L10n.tr("品牌（如 Apple / Google Play）"), palette)
                            EditorDropdownRow(
                                label = L10n.tr("地区"),
                                value = regionLabel,
                                options = GiftCardCurrencyOption.all.map { it.defaultRegion },
                                palette = palette
                            ) { newReg ->
                                regionLabel = newReg
                                GiftCardCurrencyOption.defaultCurrency(newReg)?.let { currencyCode = it }
                            }
                            EditorDropdownRow(
                                label = L10n.tr("币种"),
                                value = GiftCardCurrencyOption.all.firstOrNull { it.code == currencyCode }?.displayLabel ?: currencyCode,
                                options = GiftCardCurrencyOption.all.map { it.displayLabel },
                                palette = palette
                            ) { sel ->
                                GiftCardCurrencyOption.all.firstOrNull { it.displayLabel == sel }?.let { currencyCode = it.code }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                EditorTextField(amountText, { amountText = it }, L10n.tr("面值"), palette, KeyboardType.Decimal, Modifier.weight(1f))
                                EditorTextField(remainingText, { remainingText = it }, L10n.tr("剩余余额"), palette, KeyboardType.Decimal, Modifier.weight(1f))
                            }
                        }

                        EditorCardSection(
                            title = L10n.tr("兑换码与来源"),
                            footer = L10n.tr("兑换码仅存储在您的设备本地。"),
                            palette = palette
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = redeemCode,
                                    onValueChange = { redeemCode = it.uppercase(Locale.ROOT) },
                                    label = { Text(L10n.tr("卡号 / 兑换码（必填）"), fontSize = 12.sp) },
                                    singleLine = true,
                                    visualTransformation = if (revealRedeemCode) VisualTransformation.None else PasswordVisualTransformation(),
                                    colors = editorFieldColors(palette),
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (revealRedeemCode) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = null,
                                    tint = palette.secondaryText,
                                    modifier = Modifier.size(24.dp).clickable { revealRedeemCode = !revealRedeemCode }
                                )
                            }
                            EditorTextField(purchaseChannel, { purchaseChannel = it }, L10n.tr("购买渠道（如天猫官方店）"), palette)
                            EditorDateRow(L10n.tr("购买日期"), purchaseDateMillis, includeTime = false, palette = palette) { purchaseDateMillis = it }
                        }
                    }

                    CardCategory.TRAIN_TICKET -> {
                        EditorCardSection(title = L10n.tr("车次与站点"), palette = palette) {
                            EditorTextField(trainNumber, { trainNumber = it.uppercase(Locale.ROOT) }, L10n.tr("车次（如 G12）"), palette)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorTextField(departureStation, { departureStation = it }, L10n.tr("出发站（如 上海虹桥）"), palette, modifier = Modifier.weight(1.7f))
                                EditorTextField(departureCode, { departureCode = it.uppercase(Locale.ROOT) }, "SHA", palette, modifier = Modifier.weight(0.8f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorTextField(arrivalStation, { arrivalStation = it }, L10n.tr("到达站（如 北京南）"), palette, modifier = Modifier.weight(1.7f))
                                EditorTextField(arrivalCode, { arrivalCode = it.uppercase(Locale.ROOT) }, "BJP", palette, modifier = Modifier.weight(0.8f))
                            }
                            EditorDateRow(L10n.tr("出发时间"), departureTimeMillis, includeTime = true, palette = palette) { departureTimeMillis = it }
                            EditorDateRow(L10n.tr("到达时间"), arrivalTimeMillis, includeTime = true, palette = palette) { arrivalTimeMillis = it }
                        }

                        EditorCardSection(title = L10n.tr("席位与票务"), palette = palette) {
                            EditorTextField(passengerName, { passengerName = it }, L10n.tr("乘车人（显示时默认脱敏）"), palette)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorTextField(carriage, { carriage = it }, L10n.tr("车厢（如 05车）"), palette, modifier = Modifier.weight(1f))
                                EditorTextField(seatNumber, { seatNumber = it }, L10n.tr("座位（如 08F号）"), palette, modifier = Modifier.weight(1f))
                            }
                            EditorDropdownRow(L10n.tr("席别"), seatClass, seatClassOptions, palette) { seatClass = it }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorTextField(gate, { gate = it.uppercase(Locale.ROOT) }, L10n.tr("检票口（如 12A）"), palette, modifier = Modifier.weight(1f))
                                EditorTextField(priceText, { priceText = it }, L10n.tr("票价"), palette, KeyboardType.Decimal, Modifier.weight(1f))
                            }
                            EditorTextField(orderNumber, { orderNumber = it.uppercase(Locale.ROOT) }, L10n.tr("订单号（选填）"), palette)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(L10n.tr("加盖到达纪念邮戳"), fontSize = 14.sp, color = palette.primaryText)
                                Switch(checked = hasPostmark, onCheckedChange = { hasPostmark = it })
                            }
                        }
                    }

                    CardCategory.MOVIE_TICKET -> {
                        EditorCardSection(title = L10n.tr("影片与影院"), palette = palette) {
                            EditorTextField(movieTitle, { movieTitle = it }, L10n.tr("影片名称（如 沙丘2）"), palette)
                            EditorTextField(movieOriginalTitle, { movieOriginalTitle = it.uppercase(Locale.ROOT) }, L10n.tr("外文副标题（选填，如 DUNE: PART TWO）"), palette)
                            EditorTextField(cinemaName, { cinemaName = it }, L10n.tr("影院名称（如 北京万达影城 · CBD店）"), palette)
                            EditorTextField(movieFormatLabel, { movieFormatLabel = it }, L10n.tr("制式与语言（如 IMAX 2D · 原版）"), palette)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                movieFormatQuickOptions.forEach { opt ->
                                    val sel = movieFormatLabel == opt
                                    Text(
                                        text = opt,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (sel) palette.accentBlue else palette.primaryText,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (sel) palette.accentBlue.copy(alpha = 0.20f) else palette.surfaceStrong)
                                            .clickable { HapticManager.cardTap(); movieFormatLabel = opt }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            EditorDateRow(L10n.tr("放映时间"), movieShowtimeMillis, includeTime = true, palette = palette) { movieShowtimeMillis = it }
                        }

                        EditorCardSection(title = L10n.tr("影厅、座位与票务"), palette = palette) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorTextField(hallName, { hallName = it }, L10n.tr("影厅（如 3号激光IMAX厅）"), palette, modifier = Modifier.weight(1f))
                                EditorTextField(movieSeatLabel, { movieSeatLabel = it }, L10n.tr("座位（如 07排 12座）"), palette, modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorTextField(movieChannel, { movieChannel = it }, L10n.tr("购票渠道（淘票票 / 猫眼）"), palette, modifier = Modifier.weight(1.2f))
                                EditorTextField(moviePriceText, { moviePriceText = it }, L10n.tr("票价"), palette, KeyboardType.Decimal, Modifier.weight(0.8f))
                            }
                            EditorTextField(movieTicketCode, { movieTicketCode = it.uppercase(Locale.ROOT) }, L10n.tr("取票码 / 票号（选填，用于生成条码）"), palette)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(L10n.tr("观影星级"), fontSize = 14.sp, color = palette.primaryText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    for (s in 1..5) {
                                        Icon(
                                            imageVector = if (s <= movieRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = null,
                                            tint = if (s <= movieRating) palette.accentGold else palette.tertiaryText,
                                            modifier = Modifier.size(22.dp).clickable {
                                                HapticManager.cardTap()
                                                movieRating = if (movieRating == s) 0 else s
                                            }
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(L10n.tr("加盖观影纪念印章"), fontSize = 14.sp, color = palette.primaryText)
                                Switch(checked = movieHasWatchedStamp, onCheckedChange = { movieHasWatchedStamp = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(L10n.tr("副券已检票撕离效果"), fontSize = 14.sp, color = palette.primaryText)
                                Switch(checked = movieIsStubTorn, onCheckedChange = { movieIsStubTorn = it })
                            }
                        }
                    }
                }

                // Notes
                EditorCardSection(title = L10n.tr("备注"), palette = palette) {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text(L10n.tr("补充说明、用途或旅行记忆..."), fontSize = 13.sp) },
                        minLines = 2,
                        maxLines = 5,
                        colors = editorFieldColors(palette),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Delete in edit mode
                if (existingCard != null && onDelete != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.accentDestructive.copy(alpha = 0.14f))
                            .clickable { showDeleteConfirm = true }
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = palette.accentDestructive, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L10n.tr("删除这张卡片"), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = palette.accentDestructive)
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteConfirm && existingCard != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(L10n.fmt("将「%s」移入废纸篓？", existingCard.title)) },
            text = { Text(L10n.tr("卡片将在废纸篓保留 30 天，期间随时可以恢复。")) },
            confirmButton = {
                TextButton(onClick = {
                    HapticManager.stampImpact()
                    showDeleteConfirm = false
                    onDelete?.invoke(existingCard)
                    onDismiss()
                }) {
                    Text(L10n.tr("移入废纸篓"), color = palette.accentDestructive)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(L10n.tr("取消")) }
            }
        )
    }
}

@Composable
private fun EditorCardSection(
    title: String,
    footer: String? = null,
    palette: FolioThemePalette,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.secondaryText,
            modifier = Modifier.padding(start = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface)
                .border(0.8.dp, palette.border, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
        if (footer != null) {
            Text(
                text = footer,
                fontSize = 11.sp,
                color = palette.tertiaryText,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun EditorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    palette: FolioThemePalette,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = editorFieldColors(palette),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun editorFieldColors(palette: FolioThemePalette) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = palette.primaryText,
    unfocusedTextColor = palette.primaryText,
    focusedBorderColor = palette.accentBlue,
    unfocusedBorderColor = palette.border,
    focusedLabelColor = palette.accentBlue,
    unfocusedLabelColor = palette.secondaryText,
    cursorColor = palette.accentBlue
)

@Composable
private fun EditorDropdownRow(
    label: String,
    value: String,
    options: List<String>,
    palette: FolioThemePalette,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.surfaceStrong)
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, fontSize = 13.sp, color = palette.secondaryText)
            Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = { expanded = false; onSelect(opt) }
                )
            }
        }
    }
}

@Composable
private fun EditorDateRow(
    label: String,
    epochMillis: Long,
    includeTime: Boolean,
    palette: FolioThemePalette,
    onDateSelected: (Long) -> Unit
) {
    val context = LocalContext.current
    val formatted = if (includeTime) {
        "${TicketDateFormatters.movieDate(epochMillis)} ${TicketDateFormatters.time(epochMillis)}"
    } else {
        TicketDateFormatters.movieDate(epochMillis)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceStrong)
            .clickable {
                val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
                DatePickerDialog(
                    context,
                    { _, year, month, dayOfMonth ->
                        if (includeTime) {
                            TimePickerDialog(
                                context,
                                { _, hourOfDay, minute ->
                                    val dt = LocalDateTime.of(year, month + 1, dayOfMonth, hourOfDay, minute)
                                    onDateSelected(dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                true
                            ).show()
                        } else {
                            val dt = LocalDateTime.of(year, month + 1, dayOfMonth, 12, 0)
                            onDateSelected(dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                        }
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = palette.secondaryText)
        Text(formatted, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = palette.accentBlue)
    }
}
