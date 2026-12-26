package com.iamlay.folio.features.printstudio

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.print.PrintLayoutMode
import com.iamlay.folio.core.print.PrintableTicketItem
import com.iamlay.folio.core.print.TicketPrintEngine
import com.iamlay.folio.core.store.FolioStoreManager
import com.iamlay.folio.core.store.ProFeatureTrigger
import com.iamlay.folio.core.theme.folioPalette
import com.iamlay.folio.features.pro.FolioProPaywallSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TicketPrintPreviewSheet(
    currentCard: FolioCard,
    allTickets: List<PrintableTicketItem>,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    val context = LocalContext.current

    var layoutMode by remember { mutableStateOf(PrintLayoutMode.SINGLE) }
    var showCutGuides by remember { mutableStateOf(true) }
    var includeAllTickets by remember { mutableStateOf(false) }

    var isGenerating by remember { mutableStateOf(true) }
    var pdfData by remember { mutableStateOf<ByteArray?>(null) }
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var previewPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var showPaywall by remember { mutableStateOf(false) }

    val selectedItems = remember(includeAllTickets, currentCard, allTickets) {
        if (includeAllTickets && allTickets.isNotEmpty()) allTickets
        else listOf(PrintableTicketItem(currentCard.id, currentCard))
    }

    val isMovieTicket = currentCard.category == CardCategory.MOVIE_TICKET
    val ticketNoun = if (isMovieTicket) L10n.tr("电影票") else L10n.tr("火车票")

    DisposableEffect(Unit) {
        onDispose {
            previewPages.forEach { it.recycle() }
        }
    }

    LaunchedEffect(layoutMode, showCutGuides, includeAllTickets, currentCard.id) {
        isGenerating = true
        val oldPages = previewPages
        val result = withContext(Dispatchers.Default) {
            val bytes = TicketPrintEngine.generatePDF(
                items = selectedItems,
                mode = layoutMode,
                showCutGuides = showCutGuides
            )
            val fileName = if (includeAllTickets) {
                "Foliot-Tickets-${layoutMode.rawValue}"
            } else {
                "Foliot-${currentCard.title}"
            }
            val file = TicketPrintEngine.writeTemporaryPDF(context, bytes, fileName)
            val pages = if (file != null) {
                TicketPrintEngine.renderPdfPreviewPages(file, targetWidthPx = 900)
            } else {
                emptyList()
            }
            Triple(bytes, file, pages)
        }
        pdfData = result.first
        pdfFile = result.second
        previewPages = result.third
        oldPages.forEach { it.recycle() }
        isGenerating = false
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
                        L10n.tr("1:1 纪念票据打印室"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    Text(
                        L10n.tr("物理实体比例 86 × 54 mm · ISO A4 PDF"),
                        fontSize = 11.5.sp,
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

            // Controls Panel
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Layout mode segmented control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceStrong)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PrintLayoutMode.entries.forEach { mode ->
                        val isSelected = layoutMode == mode
                        val requiresPro = mode == PrintLayoutMode.A4_GRID && !FolioStoreManager.isProUnlocked
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSelected) palette.accentBlue else Color.Transparent)
                                .clickable {
                                    HapticManager.cardTap()
                                    if (requiresPro) {
                                        showPaywall = true
                                    } else {
                                        layoutMode = mode
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (requiresPro) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFFFAD161),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = if (mode == PrintLayoutMode.SINGLE) L10n.tr("单张 1:1") else L10n.tr("A4 拼版"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else palette.primaryText
                            )
                        }
                    }
                }

                // Cut guides switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.ContentCut, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(17.dp))
                        Text(L10n.tr("裁切线与角标"), fontSize = 13.5.sp, color = palette.primaryText)
                    }
                    Switch(
                        checked = showCutGuides,
                        onCheckedChange = { HapticManager.cardTap(); showCutGuides = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = palette.accentBlue)
                    )
                }

                // Include all tickets toggle (if > 1)
                if (allTickets.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Straighten, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(17.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        L10n.fmt("包含全部 %s（%d 张）", ticketNoun, allTickets.size),
                                        fontSize = 13.5.sp,
                                        color = palette.primaryText
                                    )
                                    if (!FolioStoreManager.isProUnlocked) {
                                        Text(
                                            "PRO",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF211604),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFFFAD161))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    L10n.tr("一次排版全部票据，适合批量打印收藏"),
                                    fontSize = 11.sp,
                                    color = palette.tertiaryText
                                )
                            }
                        }
                        Switch(
                            checked = includeAllTickets,
                            onCheckedChange = { checked ->
                                HapticManager.cardTap()
                                if (checked && !FolioStoreManager.isProUnlocked) {
                                    showPaywall = true
                                } else {
                                    includeAllTickets = checked
                                    if (checked) layoutMode = PrintLayoutMode.A4_GRID
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = palette.accentBlue)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Live PDF Preview Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isGenerating) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = palette.accentBlue, strokeWidth = 2.5.dp)
                        Text(L10n.tr("正在生成 1:1 高清 PDF 排样…"), fontSize = 13.sp, color = palette.secondaryText)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        previewPages.forEachIndexed { idx, bmp ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${idx + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(210f / 297f)
                                        .shadow(10.dp, RoundedCornerShape(10.dp))
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White)
                                )
                                Text(
                                    L10n.fmt("第 %d / %d 页 · ISO A4 (210 × 297 mm)", idx + 1, previewPages.size),
                                    fontSize = 11.sp,
                                    color = palette.tertiaryText
                                )
                            }
                        }

                        Text(
                            L10n.tr("提示：打印时请选择「实际大小 / 100% 缩放」，即可精确还原 86 × 54 mm 物理卡尺寸。"),
                            fontSize = 11.5.sp,
                            color = palette.tertiaryText,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .border(0.5.dp, palette.border)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Share / Export PDF
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceStrong)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .clickable(enabled = !isGenerating && pdfFile != null) {
                            HapticManager.cardTap()
                            pdfFile?.let { file ->
                                TicketPrintEngine.sharePdf(context, file, L10n.tr("Foliot 1:1 纪念票据 PDF"))
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.IosShare, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.tr("导出 PDF"), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                }

                // Android System Print
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accentBlue)
                        .clickable(enabled = !isGenerating && pdfData != null) {
                            HapticManager.success()
                            pdfData?.let { bytes ->
                                TicketPrintEngine.presentSystemPrint(
                                    context = context,
                                    pdfData = bytes,
                                    jobName = "Foliot-${currentCard.title}"
                                )
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(L10n.tr("系统打印"), fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }

    if (showPaywall) {
        FolioProPaywallSheet(
            trigger = ProFeatureTrigger.A4_IMPOSITION,
            onDismiss = { showPaywall = false }
        )
    }
}
