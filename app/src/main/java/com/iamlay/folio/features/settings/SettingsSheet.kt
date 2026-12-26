package com.iamlay.folio.features.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iamlay.folio.BuildConfig
import com.iamlay.folio.core.localization.AppLanguage
import com.iamlay.folio.core.localization.FolioLanguageManager
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.motion.ThermalPrinterAudioEngine
import com.iamlay.folio.core.storage.CloudSyncResult
import com.iamlay.folio.core.storage.FolioBackupService
import com.iamlay.folio.core.storage.FolioCloudSyncManager
import com.iamlay.folio.core.storage.FolioPreferences
import com.iamlay.folio.core.storage.FolioRestoreReport
import com.iamlay.folio.core.store.FolioStoreManager
import com.iamlay.folio.core.store.ProFeatureTrigger
import com.iamlay.folio.core.theme.AppAppearance
import com.iamlay.folio.core.theme.FolioAppearanceManager
import com.iamlay.folio.core.theme.FolioThemePalette
import com.iamlay.folio.core.theme.folioPalette
import com.iamlay.folio.features.pro.FolioProPaywallSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsSheet(
    allCards: List<FolioCard>,
    activeCount: Int,
    trashedCount: Int,
    onSyncCloudNow: suspend () -> Result<CloudSyncResult>,
    onRestoreBackupUri: suspend (Uri) -> Result<FolioRestoreReport>,
    onReplayOnboarding: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPaywall by remember { mutableStateOf(false) }
    var paywallTrigger by remember { mutableStateOf(ProFeatureTrigger.GENERAL) }
    var showPrivacySheet by remember { mutableStateOf(false) }

    var cloudSyncEnabled by remember { mutableStateOf(FolioPreferences.isCloudSyncEnabled) }
    var cloudFolderName by remember { mutableStateOf(FolioPreferences.cloudFolderName) }
    var lastCloudSyncMillis by remember { mutableStateOf(FolioPreferences.lastCloudSyncEpochMillis) }
    var isSyncingCloud by remember { mutableStateOf(false) }
    var cloudFeedback by remember { mutableStateOf<String?>(null) }

    var lastBackupMillis by remember { mutableStateOf(FolioPreferences.lastBackupEpochMillis) }
    var backupFeedback by remember { mutableStateOf<String?>(null) }

    var printerSoundEnabled by remember { mutableStateOf(FolioPreferences.isPrinterSoundEnabled) }

    // Android Storage Access Framework (SAF) folder picker for private cloud drive sync
    val cloudFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val name = FolioCloudSyncManager.bindCloudFolder(context, treeUri)
            cloudFolderName = name
            if (FolioStoreManager.isProUnlocked) {
                FolioPreferences.isCloudSyncEnabled = true
                cloudSyncEnabled = true
                scope.launch {
                    isSyncingCloud = true
                    val res = onSyncCloudNow()
                    isSyncingCloud = false
                    lastCloudSyncMillis = FolioPreferences.lastCloudSyncEpochMillis
                    cloudFeedback = res.fold(
                        onSuccess = { HapticManager.success(); it.summaryText },
                        onFailure = { it.message ?: L10n.tr("云盘同步失败") }
                    )
                }
            } else {
                cloudFeedback = L10n.fmt("已绑定云盘目录「%s」，升级 Pro 后即可开启自动同步", name)
            }
        }
    }

    // Export local JSON backup via Android SAF
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { FolioBackupService.writeToUri(context, uri, allCards) }
                }
                result.fold(
                    onSuccess = {
                        HapticManager.success()
                        val now = System.currentTimeMillis()
                        FolioPreferences.lastBackupEpochMillis = now
                        lastBackupMillis = now
                        backupFeedback = L10n.fmt("已导出 %d 张卡片到本地 JSON 备份文件。", allCards.size)
                    },
                    onFailure = { e ->
                        backupFeedback = e.message ?: L10n.tr("导出备份失败")
                    }
                )
            }
        }
    }

    // Restore local JSON backup (supports both Android & iOS Foliot JSON)
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = onRestoreBackupUri(uri)
                backupFeedback = res.fold(
                    onSuccess = { HapticManager.success(); it.summaryText },
                    onFailure = { it.message ?: L10n.tr("恢复失败") }
                )
            }
        }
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
                Text(
                    L10n.tr("设置与数据安全"),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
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

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Foliot Pro Section (Google Play Billing)
                SettingsSection(title = "Foliot Pro", palette = palette) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.horizontalGradient(
                                    if (FolioStoreManager.isProUnlocked) {
                                        listOf(palette.accentMint.copy(alpha = 0.16f), palette.accentBlue.copy(alpha = 0.12f))
                                    } else {
                                        listOf(Color(0xFFFAD161).copy(alpha = 0.18f), Color(0xFFEB9A2E).copy(alpha = 0.10f))
                                    }
                                )
                            )
                            .border(
                                1.dp,
                                if (FolioStoreManager.isProUnlocked) palette.accentMint.copy(alpha = 0.35f)
                                else Color(0xFFFAD161).copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                HapticManager.cardTap()
                                paywallTrigger = ProFeatureTrigger.GENERAL
                                showPaywall = true
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = if (FolioStoreManager.isProUnlocked) palette.accentMint else Color(0xFFFAD161),
                                modifier = Modifier.size(28.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    if (FolioStoreManager.isProUnlocked) L10n.tr("Foliot Pro 已永久解锁")
                                    else L10n.fmt("升级 Foliot Pro · %s 买断", FolioStoreManager.effectivePriceText),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primaryText
                                )
                                Text(
                                    if (FolioStoreManager.isProUnlocked) L10n.tr("感谢支持！全部 A4 拼版、云盘同步与海报主题已解锁")
                                    else L10n.tr("A4 省纸拼版打印 · 私有云盘同步 · 全套海报主题"),
                                    fontSize = 11.5.sp,
                                    color = palette.secondaryText
                                )
                            }
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = palette.tertiaryText)
                    }

                    SettingsActionRow(
                        icon = Icons.Filled.Redeem,
                        iconTint = palette.accentGold,
                        title = L10n.tr("Google Play 兑换码"),
                        subtitle = L10n.tr("前往 Play 商店兑换 Pro 促销码"),
                        palette = palette,
                        onClick = {
                            HapticManager.cardTap()
                            FolioStoreManager.openPlayRedeemCode(context)
                        }
                    )

                    if (BuildConfig.DEBUG) {
                        HorizontalDivider(color = palette.border)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("DEBUG · 模拟 Pro 解锁状态", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.accentGold)
                                Text("仅调试包可见，用于本地验证 Pro 功能", fontSize = 11.sp, color = palette.tertiaryText)
                            }
                            Switch(
                                checked = FolioStoreManager.debugProOverride,
                                onCheckedChange = {
                                    HapticManager.cardTap()
                                    FolioStoreManager.debugProOverride = it
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = palette.accentGold)
                            )
                        }
                    }
                }

                // 2. Android Private Cloud Sync Section (Auto Backup + SAF Cloud Folder Sync)
                SettingsSection(title = L10n.tr("云端备份与私有云盘同步"), palette = palette) {
                    // Android Auto Backup status pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accentMint.copy(alpha = 0.10f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = palette.accentMint, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                L10n.tr("Android 系统自动备份已开启"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primaryText
                            )
                            Text(
                                L10n.tr("通过 Google 账号加密自动备份卡册数据库，换机一键恢复"),
                                fontSize = 11.sp,
                                color = palette.secondaryText
                            )
                        }
                    }

                    HorizontalDivider(color = palette.border)

                    // Pro Private Cloud Folder Sync toggle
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
                            Icon(
                                if (cloudSyncEnabled && cloudFolderName != null) Icons.Filled.CloudSync else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = if (cloudSyncEnabled && cloudFolderName != null) palette.accentBlue else palette.tertiaryText,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(L10n.tr("私有云盘目录自动同步"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                                    if (!FolioStoreManager.isProUnlocked) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFFFAD161), modifier = Modifier.size(13.dp))
                                    }
                                }
                                Text(
                                    cloudFolderName?.let { L10n.fmt("已绑定目录：%s", it) }
                                        ?: L10n.tr("支持 Google Drive、OneDrive、Nextcloud 或本地云盘目录"),
                                    fontSize = 11.5.sp,
                                    color = palette.secondaryText
                                )
                            }
                        }
                        Switch(
                            checked = cloudSyncEnabled,
                            onCheckedChange = { checked ->
                                HapticManager.cardTap()
                                if (checked && !FolioStoreManager.isProUnlocked) {
                                    paywallTrigger = ProFeatureTrigger.CLOUD_SYNC
                                    showPaywall = true
                                } else if (checked && cloudFolderName == null) {
                                    cloudFolderPicker.launch(null)
                                } else {
                                    FolioPreferences.isCloudSyncEnabled = checked
                                    cloudSyncEnabled = checked
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = palette.accentBlue)
                        )
                    }

                    SettingsActionRow(
                        icon = Icons.Filled.FolderOpen,
                        iconTint = palette.accentBlue,
                        title = if (cloudFolderName == null) L10n.tr("选择云盘同步目录") else L10n.tr("更换云盘同步目录"),
                        subtitle = L10n.tr("使用系统存储访问框架持久授权，零第三方中转"),
                        palette = palette,
                        onClick = {
                            HapticManager.cardTap()
                            if (!FolioStoreManager.isProUnlocked) {
                                paywallTrigger = ProFeatureTrigger.CLOUD_SYNC
                                showPaywall = true
                            } else {
                                cloudFolderPicker.launch(null)
                            }
                        }
                    )

                    if (cloudFolderName != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.accentBlue)
                                    .clickable(enabled = !isSyncingCloud) {
                                        HapticManager.cardTap()
                                        if (!FolioStoreManager.isProUnlocked) {
                                            paywallTrigger = ProFeatureTrigger.CLOUD_SYNC
                                            showPaywall = true
                                            return@clickable
                                        }
                                        scope.launch {
                                            isSyncingCloud = true
                                            val res = onSyncCloudNow()
                                            isSyncingCloud = false
                                            lastCloudSyncMillis = FolioPreferences.lastCloudSyncEpochMillis
                                            cloudFeedback = res.fold(
                                                onSuccess = { HapticManager.success(); it.summaryText },
                                                onFailure = { it.message ?: L10n.tr("同步失败") }
                                            )
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isSyncingCloud) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(L10n.tr("立即双向同步"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.surfaceStrong)
                                    .clickable {
                                        HapticManager.cardTap()
                                        FolioCloudSyncManager.unbindCloudFolder()
                                        cloudFolderName = null
                                        cloudSyncEnabled = false
                                        cloudFeedback = L10n.tr("已解除云盘目录绑定")
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.LinkOff, contentDescription = null, tint = palette.secondaryText, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(L10n.tr("解绑"), fontSize = 12.5.sp, color = palette.secondaryText)
                            }
                        }
                    }

                    lastCloudSyncMillis?.let { ts ->
                        Text(
                            L10n.fmt("上次云同步：%s", TicketDateFormatters.backupDisplay(ts)),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.tertiaryText
                        )
                    }
                    cloudFeedback?.let { msg ->
                        Text(msg, fontSize = 12.sp, color = palette.accentBlue)
                    }
                }

                // 3. Local JSON Backup & Restore (iOS <-> Android cross-compatible)
                SettingsSection(title = L10n.tr("本地 JSON 备份与跨平台恢复"), palette = palette) {
                    Text(
                        L10n.fmt("当前本地共 %d 张活跃卡片，%d 张在废纸篓。支持直接导入 iOS 与 Android 版 Foliot 导出的 JSON 备份。", activeCount, trashedCount),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = palette.secondaryText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceStrong)
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .clickable {
                                    HapticManager.cardTap()
                                    createBackupLauncher.launch(FolioBackupService.defaultBackupFilename())
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.tr("导出 JSON"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceStrong)
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .clickable {
                                    HapticManager.cardTap()
                                    openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(L10n.tr("导入恢复"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                        }
                    }
                    lastBackupMillis?.let { ts ->
                        Text(
                            L10n.fmt("上次本地导出：%s", TicketDateFormatters.backupDisplay(ts)),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.tertiaryText
                        )
                    }
                    backupFeedback?.let { msg ->
                        Text(msg, fontSize = 12.sp, color = palette.accentMint)
                    }
                }

                // 4. Appearance, Language & Sound
                SettingsSection(title = L10n.tr("外观、语言与交互音效"), palette = palette) {
                    // Appearance Picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = palette.accentGold, modifier = Modifier.size(17.dp))
                            Text(L10n.tr("主题外观"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceStrong)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppAppearance.entries.forEach { app ->
                                val selected = FolioAppearanceManager.selectedAppearance == app
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) palette.selectedPillBg else Color.Transparent)
                                        .clickable {
                                            HapticManager.cardTap()
                                            FolioAppearanceManager.updateAppearance(app)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        app.displayName,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) palette.selectedPillFg else palette.secondaryText
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border)

                    // Language Picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = palette.accentBlue, modifier = Modifier.size(17.dp))
                            Text(L10n.tr("界面语言"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surfaceStrong)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = FolioLanguageManager.selectedLanguage == lang
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) palette.selectedPillBg else Color.Transparent)
                                        .clickable {
                                            HapticManager.cardTap()
                                            FolioLanguageManager.updateLanguage(lang)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        lang.displayName,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) palette.selectedPillFg else palette.secondaryText
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border)

                    // Thermal Printer Sound toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = palette.accentCrimson, modifier = Modifier.size(18.dp))
                            Column {
                                Text(L10n.tr("电影票热敏出票音效"), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                                Text(L10n.tr("轻柔拟真步进走纸与切刀声，遵循系统静音开关"), fontSize = 11.sp, color = palette.tertiaryText)
                            }
                        }
                        Switch(
                            checked = printerSoundEnabled,
                            onCheckedChange = { enabled ->
                                printerSoundEnabled = enabled
                                FolioPreferences.isPrinterSoundEnabled = enabled
                                if (enabled) {
                                    ThermalPrinterAudioEngine.prepareIfNeeded()
                                    ThermalPrinterAudioEngine.playStep(0)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = palette.accentCrimson)
                        )
                    }
                }

                // 5. Privacy & About
                SettingsSection(title = L10n.tr("隐私与关于 Foliot"), palette = palette) {
                    SettingsActionRow(
                        icon = Icons.Filled.PrivacyTip,
                        iconTint = palette.accentMint,
                        title = L10n.tr("隐私说明与本地架构"),
                        subtitle = L10n.tr("零账号、离线 ML Kit 识别、系统生物识别加密"),
                        palette = palette,
                        onClick = { HapticManager.cardTap(); showPrivacySheet = true }
                    )
                    HorizontalDivider(color = palette.border)
                    SettingsActionRow(
                        icon = Icons.Filled.Replay,
                        iconTint = palette.accentBlue,
                        title = L10n.tr("重新查看功能引导"),
                        subtitle = L10n.tr("再次体验 Foliot 交互式功能实验室"),
                        palette = palette,
                        onClick = {
                            HapticManager.cardTap()
                            onDismiss()
                            onReplayOnboarding()
                        }
                    )
                    HorizontalDivider(color = palette.border)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(L10n.tr("当前版本"), fontSize = 13.sp, color = palette.secondaryText)
                        Text(
                            "Foliot Android v${BuildConfig.VERSION_NAME}",
                            fontSize = 12.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.tertiaryText
                        )
                    }
                }
            }
        }
    }

    if (showPaywall) {
        FolioProPaywallSheet(
            trigger = paywallTrigger,
            onDismiss = { showPaywall = false }
        )
    }

    if (showPrivacySheet) {
        PrivacyAndTermsDialog(
            palette = palette,
            onDismiss = { showPrivacySheet = false }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    palette: FolioThemePalette,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.secondaryText,
            modifier = Modifier.padding(start = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    palette: FolioThemePalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            Column {
                Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                Text(subtitle, fontSize = 11.5.sp, color = palette.tertiaryText)
            }
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = palette.tertiaryText, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun PrivacyAndTermsDialog(
    palette: FolioThemePalette,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.sheetBackground)
                .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(L10n.tr("Foliot 隐私承诺"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
            Text(
                L10n.tr(
                    "• 零账号零服务器：Foliot 不要求注册账号，不收集任何个人身份信息或广告追踪数据。\n" +
                        "• 纯端侧离线 OCR：所有车票、电影票与礼品卡截图均使用 Google ML Kit 在本机离线解析，图片不会上传至任何服务器。\n" +
                        "• 生物识别保险箱：礼品卡兑换码默认隐藏，需通过 Android 系统指纹/面容或锁屏密码认证后方可查看。\n" +
                        "• 私有云盘同步：开启同步后仅读写您通过系统存储访问框架亲手授权的 Google Drive 或本地云盘目录。\n" +
                        "• 内购与买断：Foliot Pro 购买由 Google Play 结算系统独立处理，支持随时恢复购买。"
                ),
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                color = palette.secondaryText
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.selectedPillBg)
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(L10n.tr("我知道了"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.selectedPillFg)
            }
        }
    }
}
