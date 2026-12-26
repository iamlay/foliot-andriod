package com.iamlay.folio.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.motion.MotionManager
import com.iamlay.folio.features.footprint.PostmarkBadgeView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 1:1 Interactive 4-Page Dark Aurora Onboarding matching iOS OnboardingView.swift:
 * - Page 1: DeckPocketPlayground (draggable/tappable 3-card shuffle stack + pocket squish + gyro tilt)
 * - Page 2: ScannerTransformPlayground (laser scan over 12306 screenshot -> chips -> 3D flip into train ticket)
 * - Page 3: FlipVaultPlayground (3D flippable rose gift card + biometric vault lock + character-by-character reveal)
 * - Page 4: PostmarkStampPlayground (86x54mm ruler cue, warm sunset ticket, floating stamper slam cycling cities)
 */
@Composable
fun OnboardingView(
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()

    val pageAccents = listOf(
        Color(0xFF79C49B),
        Color(0xFF5CA8F6),
        Color(0xFFE87EA1),
        Color(0xFFF3A953)
    )
    val activeAccent by animateColorAsState(
        targetValue = pageAccents[pagerState.currentPage],
        animationSpec = tween(420),
        label = "accentColor"
    )

    val pageTitles = listOf(
        L10n.tr("实体级卡册，装进每一程记忆"),
        L10n.tr("离线 OCR，一秒复刻实体车票"),
        L10n.tr("翻转卡片背面，生物识别保险箱"),
        L10n.tr("盖上到达纪念戳，1:1 实体打印")
    )
    val pageSubtitles = listOf(
        L10n.tr("礼品卡、火车票与电影票分类入袋，支持 3D 陀螺仪流光与拟真阻尼交互。轻点或滑动体验洗牌。"),
        L10n.tr("导入 12306 或淘票票/猫眼截图，端侧 ML Kit 纯离线提取车次、座位、检票口与票号，零数据上传。"),
        L10n.tr("轻点或翻转礼品卡查看背面兑换码；默认隐藏保护，点击指纹/面容锁即可安全解锁并一键复制。"),
        L10n.tr("每一次出行都可盖上专属城市邮戳，并支持 86×54mm 物理 1:1 比例 PDF 排样与热敏出票仪式。")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D14))
    ) {
        // Aurora ambient radial glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeAccent.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.30f),
                    radius = size.minDimension * 0.72f
                ),
                radius = size.minDimension * 0.72f,
                center = Offset(size.width * 0.5f, size.height * 0.30f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: Brand + Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Foliot",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 0.8.sp
                )
                Text(
                    L10n.tr("跳过"),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.62f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { HapticManager.cardTap(); onFinish() }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // 4-Page Interactive Playgrounds Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        when (page) {
                            0 -> DeckPocketPlayground()
                            1 -> ScannerTransformPlayground()
                            2 -> FlipVaultPlayground()
                            else -> PostmarkStampPlayground()
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 18.dp)
                    ) {
                        Text(
                            text = pageTitles[page],
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = pageSubtitles[page],
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = Color.White.copy(alpha = 0.66f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom Morphing Capsule Indicators & Navigation Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0 until 4) {
                        val selected = pagerState.currentPage == i
                        val width by animateDpAsState(if (selected) 28.dp else 8.dp, label = "indW")
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(if (selected) activeAccent else Color.White.copy(alpha = 0.22f))
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable {
                                    HapticManager.cardTap()
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                        }
                    }

                    val isLast = pagerState.currentPage == 3
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(activeAccent)
                            .clickable {
                                HapticManager.cardTap()
                                if (isLast) {
                                    HapticManager.success()
                                    onFinish()
                                } else {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isLast) L10n.tr("进入我的 Foliot 卡册") else L10n.tr("继续体验"),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0A0D14)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            if (isLast) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF0A0D14),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// MARK: - Playground 1: Interactive 3-Card Deck & Matcha Pocket
@Composable
private fun DeckPocketPlayground() {
    var topIndex by remember { mutableIntStateOf(0) }
    var pocketBounce by remember { mutableStateOf(false) }

    val cards = listOf(
        Triple("高铁 · G12", "上海虹桥 → 北京南", listOf(Color(0xFF1F74C9), Color(0xFF0D4485))),
        Triple("IMAX · 沙丘 2", "万达影城 · 7排8座", listOf(Color(0xFF8C1F2B), Color(0xFF420D14))),
        Triple("Apple 礼品卡", "¥500.00", listOf(Color(0xFF3E9C7B), Color(0xFF1A5B47)))
    )

    val pocketScaleY by animateFloatAsState(
        targetValue = if (pocketBounce) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "pocketSquish"
    )

    LaunchedEffect(pocketBounce) {
        if (pocketBounce) {
            delay(160)
            pocketBounce = false
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 280.dp, height = 240.dp)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, dragAmount ->
                        if (dragAmount < -35f || dragAmount > 35f) {
                            HapticManager.cardTap()
                            topIndex = (topIndex + 1) % cards.size
                            pocketBounce = true
                        }
                    }
                }
                .clickable {
                    HapticManager.cardTap()
                    topIndex = (topIndex + 1) % cards.size
                    pocketBounce = true
                },
            contentAlignment = Alignment.Center
        ) {
            for (layer in 2 downTo 0) {
                val cardIdx = (topIndex + layer) % cards.size
                val (title, subtitle, gradient) = cards[cardIdx]
                val yOffset by animateDpAsState((-layer * 18 - 18).dp, spring(dampingRatio = 0.72f), label = "y$layer")
                val scale by animateFloatAsState(1f - layer * 0.06f, spring(dampingRatio = 0.72f), label = "s$layer")
                val rotZ by animateFloatAsState(
                    when (layer) {
                        0 -> 0f
                        1 -> -4f
                        else -> 4.5f
                    },
                    spring(dampingRatio = 0.72f),
                    label = "r$layer"
                )

                Box(
                    modifier = Modifier
                        .size(width = 236.dp, height = 148.dp)
                        .offset(y = yOffset)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            rotationZ = rotZ
                            rotationY = (MotionManager.tiltX.toFloat() * 12f).coerceIn(-8f, 8f)
                            rotationX = (-MotionManager.tiltY.toFloat() * 8f).coerceIn(-6f, 6f)
                            cameraDistance = 12f * density
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(gradient))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(subtitle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.80f), fontFamily = FontFamily.Monospace)
                    }
                }
            }

            // Matcha Pocket Lip
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = 256.dp, height = 74.dp)
                    .graphicsLayer { scaleY = pocketScaleY }
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF9AC28B), Color(0xFF729B64))))
                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 24.dp, bottomEnd = 24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    L10n.tr("轻点卡片叠层体验洗牌"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF142412)
                )
            }
        }
    }
}

// MARK: - Playground 2: Laser OCR Scanner -> 3D Flip into Train Ticket
@Composable
private fun ScannerTransformPlayground() {
    var isScanned by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            isScanned = false
            delay(1800)
            isScanned = true
            delay(2600)
        }
    }

    val infinite = rememberInfiniteTransition(label = "laser")
    val laserPos by infinite.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Reverse),
        label = "laserY"
    )
    val flipDeg by animateFloatAsState(
        targetValue = if (isScanned) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "scanFlip"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 276.dp, height = 176.dp)
                .clickable { HapticManager.cardFlip(); isScanned = !isScanned }
                .graphicsLayer {
                    rotationY = flipDeg
                    cameraDistance = 12f * density
                }
        ) {
            if (flipDeg <= 90f) {
                // 12306 Raw Screenshot Mock + Animated Laser Beam
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF1B2433))
                        .border(1.dp, Color(0xFF5CA8F6).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = Color(0xFF5CA8F6), modifier = Modifier.size(16.dp))
                            Text("12306 订单截图 · ML Kit 离线解析", fontSize = 11.5.sp, color = Color(0xFF5CA8F6), fontWeight = FontWeight.Bold)
                        }
                        Text("订单号 E829401752 · G12", fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = Color.White)
                        Text("上海虹桥 09:00 → 北京南 13:28", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Text("04车 06F号 · 二等座 · 检票口 12A", fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f))
                    }
                    // Laser Line
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val y = size.height * laserPos
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF5CA8F6), Color.Transparent)),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                }
            } else {
                // Reconstructed Blue Train Ticket (mirrored back upright)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF7EC8F5), Color(0xFF3A8DDE))))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("G12", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0A2444), fontFamily = FontFamily.Monospace)
                            Text("检票口 12A", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A2444))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("上海虹桥", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A2444))
                            Icon(Icons.Filled.Train, contentDescription = null, tint = Color(0xFF0A2444))
                            Text("北京南", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A2444))
                        }
                        Text("04车 06F号 · 二等座 · ¥662.0", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A2444).copy(alpha = 0.85f))
                    }
                }
            }
        }

        // Extracted field chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("G12", "04车06F", "检票12A").forEach { chip ->
                Text(
                    chip,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isScanned) Color(0xFF0A0D14) else Color(0xFF5CA8F6),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isScanned) Color(0xFF5CA8F6) else Color(0xFF5CA8F6).copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

// MARK: - Playground 3: 3D Flippable Rose Gift Card & Biometric Vault
@Composable
private fun FlipVaultPlayground() {
    var isFlipped by remember { mutableStateOf(true) }
    var isUnlocked by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    val flipDeg by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "vaultFlip"
    )

    val fullCode = "X9A4-K72M-Q8P1-F0L3"
    var revealedLen by remember { mutableIntStateOf(0) }

    LaunchedEffect(isUnlocked) {
        if (isUnlocked) {
            revealedLen = 0
            for (i in 1..fullCode.length) {
                revealedLen = i
                delay(28)
            }
        } else {
            revealedLen = 0
            copied = false
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 276.dp, height = 176.dp)
                .clickable { HapticManager.cardFlip(); isFlipped = !isFlipped }
                .graphicsLayer {
                    rotationY = flipDeg
                    cameraDistance = 12f * density
                }
        ) {
            if (flipDeg <= 90f) {
                // Front Rose Gift Card
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFE87EA1), Color(0xFF9F355D))))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                        Text("Apple Gift Card", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("¥500.00", fontSize = 26.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, color = Color.White)
                        Text(L10n.tr("轻点翻转至背面保险箱"), fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.75f))
                    }
                }
            } else {
                // Back Magnetic Stripe & Biometric Vault
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF2B1A26), Color(0xFF181018))))
                        .border(1.dp, Color(0xFFE87EA1).copy(alpha = 0.40f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Spacer(Modifier.height(18.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(26.dp).background(Color.Black.copy(alpha = 0.65f)))
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        HapticManager.success()
                                        if (!isUnlocked) {
                                            isUnlocked = true
                                        } else {
                                            copied = true
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isUnlocked) fullCode.take(revealedLen) else "••••-••••-••••-••••",
                                    fontSize = 13.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) Color(0xFFFAD161) else Color.White.copy(alpha = 0.55f)
                                )
                                Icon(
                                    imageVector = when {
                                        copied -> Icons.Filled.Check
                                        isUnlocked -> Icons.Filled.ContentCopy
                                        else -> Icons.Filled.Fingerprint
                                    },
                                    contentDescription = null,
                                    tint = Color(0xFFE87EA1),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(
                                        if (isUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = Color(0xFFE87EA1),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        if (copied) L10n.tr("已复制卡密") else if (isUnlocked) L10n.tr("已解锁，轻点复制") else L10n.tr("轻点指纹解锁卡密"),
                                        fontSize = 11.5.sp,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// MARK: - Playground 4: 86x54mm Ruler + Sunset Ticket + Cycling Postmark Stamper
@Composable
private fun PostmarkStampPlayground() {
    val cities = listOf("杭州东", "大理", "苏州", "青岛")
    var cityIdx by remember { mutableIntStateOf(0) }
    var isStamping by remember { mutableStateOf(false) }

    val stamperOffsetY by animateDpAsState(
        targetValue = if (isStamping) 14.dp else (-24).dp,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "stamperY"
    )
    val ticketScale by animateFloatAsState(
        targetValue = if (isStamping) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "ticketDip"
    )

    LaunchedEffect(isStamping) {
        if (isStamping) {
            delay(220)
            isStamping = false
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 86 x 54 mm physical dimension cue
        Text(
            "←——————  86 × 54 mm (1:1 ISO)  ——————→",
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFFF3A953).copy(alpha = 0.85f)
        )

        Box(
            modifier = Modifier
                .size(width = 276.dp, height = 186.dp)
                .clickable {
                    HapticManager.stampImpact()
                    isStamping = true
                    cityIdx = (cityIdx + 1) % cities.size
                },
            contentAlignment = Alignment.Center
        ) {
            // Warm Sunset Ticket
            Box(
                modifier = Modifier
                    .size(width = 272.dp, height = 172.dp)
                    .scale(ticketScale)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFF6D2A7), Color(0xFFE7A16C))))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Text("G7509 · 复兴号", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF47210D))
                    Text("上海虹桥 → ${cities[cityIdx]}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF331507))
                    Text("86 × 54 mm · 纪念收藏版", fontSize = 11.5.sp, color = Color(0xFF47210D).copy(alpha = 0.72f))
                }

                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    PostmarkBadgeView(
                        station = cities[cityIdx],
                        dateText = "2026.12.25",
                        inkColor = Color(0xFFB52B2B),
                        tiltDegrees = -10f,
                        size = 76.dp
                    )
                }
            }

            // Floating Stamper Tool Badge
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-10).dp, y = stamperOffsetY)
                    .clip(CircleShape)
                    .background(Color(0xFF202F39))
                    .border(1.dp, Color(0xFFF3A953).copy(alpha = 0.7f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFFF3A953), modifier = Modifier.size(14.dp))
                Text(L10n.tr("轻点盖戳"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }

        // Capability Chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Pair(Icons.Filled.Verified, L10n.tr("城市邮戳")),
                Pair(Icons.Filled.Print, L10n.tr("A4 1:1 打印"))
            ).forEach { (icon, text) ->
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = Color(0xFFF3A953), modifier = Modifier.size(13.dp))
                    Text(text, fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
    }
}
