package com.iamlay.folio.features.pro

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.store.FolioStoreManager
import com.iamlay.folio.core.store.ProFeatureTrigger
import com.iamlay.folio.core.theme.folioPalette

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun FolioProPaywallSheet(
    trigger: ProFeatureTrigger = ProFeatureTrigger.GENERAL,
    onDismiss: () -> Unit
) {
    val palette = folioPalette()
    val context = LocalContext.current
    val activity = context.findActivity()

    LaunchedEffect(Unit) {
        FolioStoreManager.connectIfNeeded {
            FolioStoreManager.loadProducts()
            FolioStoreManager.refreshEntitlements()
        }
    }

    val goldStart = Color(0xFFFAD161)
    val goldEnd = Color(0xFFEB9A2E)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A1C24),
                            Color(0xFF101218),
                            Color(0xFF0A0B0F)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFAD161).copy(alpha = 0.14f))
                            .border(1.dp, Color(0xFFFAD161).copy(alpha = 0.30f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = goldStart, modifier = Modifier.size(15.dp))
                        Text("Foliot Pro", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = goldStart)
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable { HapticManager.cardTap(); onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = L10n.tr("关闭"), tint = Color.White.copy(alpha = 0.80f), modifier = Modifier.size(18.dp))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(10.dp))

                    // Hero Golden Crown Emblem
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.linearGradient(listOf(goldStart, goldEnd)))
                            .border(1.5.dp, Color.White.copy(alpha = 0.38f), RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFF211604),
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = trigger.headline,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = trigger.subtitle,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = Color.White.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )

                    Spacer(Modifier.height(24.dp))

                    // 4 Pro Perks
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProPerkRow(
                            icon = Icons.Filled.GridView,
                            iconTint = Color(0xFF5FA8F5),
                            title = L10n.tr("A4 省纸多张拼版打印"),
                            description = L10n.tr("最多 8 张 86×54mm 纪念票据自动排版入单页 A4，附带精准裁切线与角标，批量导出打印。"),
                            isHighlighted = trigger == ProFeatureTrigger.A4_IMPOSITION
                        )
                        ProPerkRow(
                            icon = Icons.Filled.CloudSync,
                            iconTint = Color(0xFF4ECDC4),
                            title = L10n.tr("私有云盘多设备自动同步"),
                            description = L10n.tr("绑定您的 Google 云端硬盘或任意系统云盘文件夹，自动合并同步全部卡片，零第三方服务器。"),
                            isHighlighted = trigger == ProFeatureTrigger.CLOUD_SYNC
                        )
                        ProPerkRow(
                            icon = Icons.Filled.Palette,
                            iconTint = Color(0xFFF6A56B),
                            title = L10n.tr("全套高级足迹海报主题与长图"),
                            description = L10n.tr("解锁复古手账纸、经典铁路蓝、波尔多典藏、提香手账、黑橡艾青，及 8 张票根收藏长图。"),
                            isHighlighted = trigger == ProFeatureTrigger.POSTER_THEMES
                        )
                        ProPerkRow(
                            icon = Icons.Filled.ConfirmationNumber,
                            iconTint = goldStart,
                            title = L10n.tr("一次买断，持续更新"),
                            description = L10n.tr("无订阅、无续费陷阱；未来新增的典藏主题与票据打印能力将免费包含在 Pro 权益中。"),
                            isHighlighted = trigger == ProFeatureTrigger.GENERAL
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // Status / Error banners
                    FolioStoreManager.statusMessage?.let { msg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF2FA872).copy(alpha = 0.16f))
                                .border(1.dp, Color(0xFF2FA872).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF5DE3A5), modifier = Modifier.size(16.dp))
                            Text(msg, fontSize = 12.5.sp, color = Color(0xFFCFFCE5))
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    FolioStoreManager.errorMessage?.let { err ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE55353).copy(alpha = 0.16f))
                                .border(1.dp, Color(0xFFE55353).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(err, fontSize = 12.5.sp, color = Color(0xFFFFCCCC))
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    // Purchase or Unlocked CTA
                    if (FolioStoreManager.isProUnlocked) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF2FA872).copy(alpha = 0.18f))
                                .border(1.dp, Color(0xFF5DE3A5).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(vertical = 16.dp, horizontal = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF5DE3A5), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                L10n.tr("你已拥有 Foliot Pro 永久权益"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.horizontalGradient(listOf(goldStart, goldEnd)))
                                .clickable(enabled = !FolioStoreManager.isPurchasing) {
                                    HapticManager.cardTap()
                                    if (activity != null) {
                                        FolioStoreManager.purchasePro(activity)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (FolioStoreManager.isPurchasing) {
                                CircularProgressIndicator(
                                    color = Color(0xFF211604),
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color(0xFF211604), modifier = Modifier.size(18.dp))
                                    Text(
                                        L10n.fmt("立即解锁 Pro · %s 永久买断", FolioStoreManager.effectivePriceText),
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF211604)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Restore & Redeem row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !FolioStoreManager.isRestoring) {
                                    HapticManager.cardTap()
                                    FolioStoreManager.restorePurchases()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (FolioStoreManager.isRestoring) {
                                CircularProgressIndicator(color = Color.White.copy(alpha = 0.7f), strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(15.dp))
                            }
                            Text(L10n.tr("恢复购买"), fontSize = 13.sp, color = Color.White.copy(alpha = 0.78f))
                        }

                        Box(modifier = Modifier.width(1.dp).height(14.dp).background(Color.White.copy(alpha = 0.18f)))

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    HapticManager.cardTap()
                                    FolioStoreManager.openPlayRedeemCode(context)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.Redeem, contentDescription = null, tint = goldStart.copy(alpha = 0.85f), modifier = Modifier.size(15.dp))
                            Text(L10n.tr("输入兑换码"), fontSize = 13.sp, color = Color.White.copy(alpha = 0.78f))
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(14.dp))

                    // Legal links & note
                    Text(
                        text = L10n.tr("通过 Google Play 一次性买断，与你的 Google 账号绑定，更换 Android 设备可随时点击「恢复购买」。"),
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = Color.White.copy(alpha = 0.44f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegalLinkText(L10n.tr("隐私政策"), "https://folio.iamlay.com/privacy", context)
                        Text("·", color = Color.White.copy(alpha = 0.30f), fontSize = 11.sp)
                        LegalLinkText(L10n.tr("使用条款"), "https://folio.iamlay.com/terms", context)
                        Text("·", color = Color.White.copy(alpha = 0.30f), fontSize = 11.sp)
                        LegalLinkText(L10n.tr("技术支持"), "https://folio.iamlay.com/support", context)
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun ProPerkRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    isHighlighted: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isHighlighted) Color(0xFFFAD161).copy(alpha = 0.11f)
                else Color.White.copy(alpha = 0.055f)
            )
            .border(
                width = if (isHighlighted) 1.2.dp else 1.dp,
                color = if (isHighlighted) Color(0xFFFAD161).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                if (isHighlighted) {
                    Text(
                        text = L10n.tr("当前触发"),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF211604),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFAD161))
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    )
                }
            }
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = Color.White.copy(alpha = 0.64f)
            )
        }
    }
}

@Composable
private fun LegalLinkText(label: String, url: String, context: Context) {
    Text(
        text = label,
        fontSize = 11.5.sp,
        color = Color.White.copy(alpha = 0.56f),
        modifier = Modifier.clickable {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
    )
}
