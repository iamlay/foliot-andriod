package com.iamlay.folio.features.cardtypes.movieticket

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.models.CardTheme
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.MovieTicketPayload
import com.iamlay.folio.core.motion.FolioMotion
import com.iamlay.folio.core.motion.MotionSpecularSheenOverlay

private data class MovieTicketPaperStyle(
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val badgeBg: Color,
    val badgeBorder: Color,
    val divider: Color,
    val bandBg: Color,
    val border: Color,
    val isDark: Boolean,
    val hasPreprintedTopRibbon: Boolean
) {
    companion object {
        fun resolve(theme: CardTheme): MovieTicketPaperStyle = when (theme) {
            CardTheme.CINEMA_THERMAL -> MovieTicketPaperStyle(
                ink = Color(0.10f, 0.11f, 0.13f),
                muted = Color(0.10f, 0.11f, 0.13f, 0.56f),
                accent = Color(0.73f, 0.17f, 0.16f),
                badgeBg = Color.Black.copy(alpha = 0.065f),
                badgeBorder = Color.Black.copy(alpha = 0.22f),
                divider = Color.Black.copy(alpha = 0.22f),
                bandBg = Color.Black.copy(alpha = 0.06f),
                border = Color.Black.copy(alpha = 0.11f),
                isDark = false,
                hasPreprintedTopRibbon = true
            )
            CardTheme.CINEMA_BOX_OFFICE_PINK -> MovieTicketPaperStyle(
                ink = Color(0.15f, 0.11f, 0.12f),
                muted = Color(0.22f, 0.13f, 0.14f, 0.62f),
                accent = Color(0.76f, 0.16f, 0.21f),
                badgeBg = Color(0.76f, 0.16f, 0.21f, 0.10f),
                badgeBorder = Color(0.76f, 0.16f, 0.21f, 0.32f),
                divider = Color(0.45f, 0.16f, 0.18f, 0.24f),
                bandBg = Color(0.76f, 0.16f, 0.21f, 0.09f),
                border = Color(0.50f, 0.18f, 0.20f, 0.16f),
                isDark = false,
                hasPreprintedTopRibbon = true
            )
            CardTheme.CINEMA_AMBER -> MovieTicketPaperStyle(
                ink = Color(0.18f, 0.12f, 0.07f),
                muted = Color(0.18f, 0.12f, 0.07f, 0.60f),
                accent = Color(0.64f, 0.16f, 0.12f),
                badgeBg = Color(0.64f, 0.16f, 0.12f, 0.10f),
                badgeBorder = Color(0.64f, 0.16f, 0.12f, 0.34f),
                divider = Color(0.24f, 0.16f, 0.09f, 0.26f),
                bandBg = Color(0.64f, 0.16f, 0.12f, 0.09f),
                border = Color(0.24f, 0.16f, 0.09f, 0.16f),
                isDark = false,
                hasPreprintedTopRibbon = false
            )
            CardTheme.CINEMA_IMAX -> MovieTicketPaperStyle(
                ink = Color(0.92f, 0.96f, 1.0f),
                muted = Color(0.84f, 0.92f, 1.0f, 0.64f),
                accent = Color(0.36f, 0.76f, 1.0f),
                badgeBg = Color(0.36f, 0.76f, 1.0f, 0.16f),
                badgeBorder = Color(0.36f, 0.76f, 1.0f, 0.46f),
                divider = Color.White.copy(alpha = 0.22f),
                bandBg = Color(0.36f, 0.76f, 1.0f, 0.14f),
                border = Color(0.58f, 0.82f, 1.0f, 0.24f),
                isDark = true,
                hasPreprintedTopRibbon = false
            )
            CardTheme.CINEMA_FESTIVAL -> MovieTicketPaperStyle(
                ink = Color(0.97f, 0.90f, 0.76f),
                muted = Color(0.97f, 0.90f, 0.76f, 0.64f),
                accent = Color(0.94f, 0.78f, 0.45f),
                badgeBg = Color(0.94f, 0.78f, 0.45f, 0.15f),
                badgeBorder = Color(0.94f, 0.78f, 0.45f, 0.45f),
                divider = Color(0.97f, 0.90f, 0.76f, 0.22f),
                bandBg = Color(0.94f, 0.78f, 0.45f, 0.13f),
                border = Color(0.94f, 0.78f, 0.45f, 0.24f),
                isDark = true,
                hasPreprintedTopRibbon = false
            )
            else -> resolve(CardTheme.CINEMA_THERMAL)
        }
    }
}

@Composable
fun MovieTicketFrontView(
    card: FolioCard,
    payload: MovieTicketPayload,
    modifier: Modifier = Modifier,
    tiltX: Double = 0.0,
    tiltY: Double = 0.0,
    useMotion: Boolean = false,
    isCompact: Boolean = false,
    hasTornTopEdge: Boolean = false
) {
    val palette = MovieTicketPaperStyle.resolve(card.theme)
    val showStubDetached = payload.isStubTorn && !isCompact
    val stubDetachProgress by animateFloatAsState(
        targetValue = if (showStubDetached) 1f else 0f,
        animationSpec = FolioMotion.stampSpring(),
        label = "stubDetach"
    )

    val mainShape = movieTicketMainShape(cornerRadius = 14.dp, notchRadius = 6.dp, hasTornTopEdge = hasTornTopEdge)
    val stubShape = movieTicketStubShape(cornerRadius = 14.dp, notchRadius = 6.dp, hasTornTopEdge = hasTornTopEdge)

    val formattedDate = payload.formattedDate
    val formattedTime = payload.formattedTime
    val displaySerial = payload.displaySerial

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .shadow(
                elevation = if (isCompact) 6.dp else 10.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.34f else 0.20f)
            )
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // MARK: - Main Ticket Body (73%)
            Box(
                modifier = Modifier
                    .weight(0.73f)
                    .fillMaxHeight()
                    .clip(mainShape)
                    .background(Brush.linearGradient(card.theme.gradientColors))
                    .border(0.7.dp, palette.border, mainShape)
            ) {
                ThermalPaperTexture(isDark = palette.isDark, showMicroStripes = !isCompact)

                if (palette.hasPreprintedTopRibbon) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(if (hasTornTopEdge) 7.dp else 4.dp)
                            .background(palette.accent.copy(alpha = if (palette.isDark) 0.35f else 0.16f))
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 13.dp,
                            end = 11.dp,
                            top = if (hasTornTopEdge) 13.dp else (if (isCompact) 9.dp else 11.dp),
                            bottom = if (isCompact) 8.dp else 10.dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Row 1: Cinema Header + Serial
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            MovieCircledMark("影", palette.accent)
                            Text(
                                text = payload.cinemaName,
                                fontSize = if (isCompact) 9.5.sp else 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "NO.$displaySerial",
                                fontSize = if (isCompact) 8.sp else 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = palette.accent,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.height(if (isCompact) 4.dp else 5.dp))
                        HorizontalDashedDivider(color = palette.divider)
                    }

                    // Row 2: Movie Title & Format Pill
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = payload.movieTitle,
                                fontSize = if (isCompact) 17.sp else 18.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = payload.primaryFormatBadge,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = if (palette.isDark) palette.accent else palette.ink,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.badgeBg)
                                    .border(0.7.dp, palette.badgeBorder, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        if (isCompact) {
                            Text(
                                text = "$formattedDate $formattedTime · ${payload.hallName}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (payload.originalTitle.isNotEmpty()) {
                            Text(
                                text = "${payload.originalTitle.uppercase()} · ${payload.formatLabel}",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = FontFamily.Monospace,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (payload.formatLabel.isNotEmpty()) {
                            Text(
                                text = payload.formatLabel,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Row 3: Logistics Grid
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.7.dp)
                                .background(palette.divider)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = if (isCompact) 4.dp else 6.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text("HALL 影厅", fontSize = 6.8.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = palette.muted)
                                Text(
                                    text = payload.hallName,
                                    fontSize = if (isCompact) 10.sp else 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text("SEAT 座位", fontSize = 6.8.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = palette.muted)
                                Text(
                                    text = payload.seatLabel,
                                    fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (palette.isDark) palette.accent else palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text("TIME", fontSize = 6.8.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, color = palette.muted)
                                Text(
                                    text = formattedTime,
                                    fontSize = if (isCompact) 11.sp else 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.ink,
                                    maxLines = 1
                                )
                            }
                        }
                        HorizontalDashedDivider(color = palette.divider)
                    }

                    // Row 4: Date, Channel, Price
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = formattedDate,
                                fontSize = 8.8.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                color = palette.ink.copy(alpha = 0.88f)
                            )
                            if (payload.channel.isNotEmpty()) {
                                Text(
                                    text = payload.channel,
                                    fontSize = 7.8.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.muted,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.5.dp))
                                        .background(palette.bandBg)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = payload.formattedTicketPrice,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = palette.ink
                            )
                            MovieCircledMark("网", palette.muted)
                        }
                    }
                }

                if (payload.hasWatchedStamp) {
                    MovieWatchedStampView(
                        dateText = payload.formattedStampDate,
                        tint = palette.accent,
                        isDarkPaper = palette.isDark,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                            .offset(y = if (isCompact) 12.dp else 16.dp)
                            .rotate(-14f)
                    )
                }
            }

            // MARK: - Right Tear-Off Stub (27%)
            Box(
                modifier = Modifier
                    .weight(0.27f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0f, 0f)
                        rotationZ = 5.2f * stubDetachProgress
                        translationX = (7.dp.toPx()) * stubDetachProgress
                        translationY = (5.dp.toPx()) * stubDetachProgress
                        alpha = 1f - 0.16f * stubDetachProgress
                    }
                    .clip(stubShape)
                    .background(Brush.linearGradient(card.theme.gradientColors))
                    .border(0.7.dp, palette.border, stubShape)
            ) {
                ThermalPaperTexture(isDark = palette.isDark, showMicroStripes = !isCompact)

                if (palette.hasPreprintedTopRibbon) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(if (hasTornTopEdge) 7.dp else 4.dp)
                            .background(palette.accent.copy(alpha = if (palette.isDark) 0.35f else 0.16f))
                    )
                }

                // Vertical perforation seam
                Canvas(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(1.2.dp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                ) {
                    drawLine(
                        color = palette.divider,
                        start = Offset(size.width / 2f, 0f),
                        end = Offset(size.width / 2f, size.height),
                        strokeWidth = 1.1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.2.dp.toPx(), 2.8.dp.toPx()))
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 7.dp,
                            end = 6.dp,
                            top = if (hasTornTopEdge) 13.dp else 10.dp,
                            bottom = 9.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "副券 STUB",
                            fontSize = 6.8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = palette.muted,
                            maxLines = 1
                        )
                        Text(
                            text = payload.seatLabel,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Vertical thermal barcode
                    VerticalThermalBarcode(
                        seed = payload.ticketCode.ifEmpty { payload.movieTitle + formattedDate },
                        color = palette.ink,
                        modifier = Modifier
                            .width(20.dp)
                            .height(if (isCompact) 52.dp else 66.dp)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formattedTime,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = palette.ink,
                            maxLines = 1
                        )
                        Text(
                            text = if (payload.isStubTorn) "✓ 已检票" else "检票留存",
                            fontSize = 7.2.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (payload.isStubTorn) palette.accent else palette.muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (useMotion || tiltX != 0.0 || tiltY != 0.0 || !isCompact) {
            MotionSpecularSheenOverlay(
                useMotion = useMotion,
                fallbackTiltX = tiltX,
                fallbackTiltY = tiltY,
                cornerRadius = 14.dp,
                intensity = if (palette.isDark) 0.22f else 0.14f,
                drawBorder = false
            )
        }
    }
}

@Composable
private fun ThermalPaperTexture(isDark: Boolean, showMicroStripes: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.32f),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (isDark) 0.14f else 0.04f)
                    )
                )
            )
    )
    if (showMicroStripes) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 4.dp.toPx()
            val lineColor = if (isDark) Color.White.copy(alpha = 0.018f) else Color.Black.copy(alpha = 0.016f)
            var y = 2.dp.toPx()
            while (y < size.height) {
                drawRect(color = lineColor, topLeft = Offset(0f, y), size = Size(size.width, 0.6.dp.toPx()))
                y += step
            }
        }
    }
}

@Composable
private fun HorizontalDashedDivider(color: Color) {
    Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 0.75.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx()))
        )
    }
}

@Composable
private fun MovieCircledMark(character: String, color: Color) {
    Box(
        modifier = Modifier
            .size(13.5.dp)
            .border(0.9.dp, color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = character,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            lineHeight = 8.sp
        )
    }
}

@Composable
private fun VerticalThermalBarcode(seed: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        var hash = 2_166_136_261u
        for (ch in seed) {
            hash = (hash xor ch.code.toUInt()) * 16_777_619u
        }
        var y = 0f
        var index = 0u
        val barColor = color.copy(alpha = 0.86f)
        while (y < size.height && index < 42u) {
            hash = (hash xor (index + 19u)) * 2_246_822_519u
            val barH = ((hash % 3u).toFloat() + 1f) * 1.35.dp.toPx()
            val gap = (((hash shr 3) % 2u).toFloat() + 1f) * 1.25.dp.toPx()
            if (y + barH <= size.height) {
                drawRect(color = barColor, topLeft = Offset(0f, y), size = Size(size.width, barH))
            }
            y += barH + gap
            index++
        }
    }
}

@Composable
fun MovieWatchedStampView(
    dateText: String,
    tint: Color,
    isDarkPaper: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (isDarkPaper) Color.Black.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.26f)),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(56.dp).border(1.9.dp, tint.copy(alpha = 0.85f), CircleShape))
        Box(modifier = Modifier.size(48.dp).border(0.85.dp, tint.copy(alpha = 0.55f), CircleShape))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("已观影纪念", fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = tint.copy(alpha = 0.9f), lineHeight = 7.5.sp)
            Text("WATCHED", fontSize = 8.sp, fontWeight = FontWeight.Black, color = tint.copy(alpha = 0.9f), lineHeight = 9.5.sp)
            Text(dateText, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = tint.copy(alpha = 0.9f), lineHeight = 7.5.sp)
        }
    }
}

@Composable
private fun movieTicketMainShape(cornerRadius: Dp, notchRadius: Dp, hasTornTopEdge: Boolean): Shape {
    val density = LocalDensity.current
    val cr = with(density) { cornerRadius.toPx() }
    val nr = with(density) { notchRadius.toPx() }
    val toothW = with(density) { 7.dp.toPx() }
    val toothH = with(density) { 3.2.dp.toPx() }

    return GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        if (hasTornTopEdge) {
            moveTo(0f, toothH)
            var x = 0f
            while (x < w - nr) {
                val peakX = minOf(x + toothW * 0.5f, w - nr)
                val nextX = minOf(x + toothW, w - nr)
                lineTo(peakX, 0f)
                lineTo(nextX, toothH)
                x += toothW
            }
        } else {
            moveTo(cr, 0f)
            lineTo(w - nr, 0f)
        }
        arcTo(Rect(w - nr, -nr, w + nr, nr), 180f, -90f, false)
        lineTo(w, h - nr)
        arcTo(Rect(w - nr, h - nr, w + nr, h + nr), -90f, -90f, false)
        lineTo(cr, h)
        arcTo(Rect(0f, h - 2 * cr, 2 * cr, h), 90f, 90f, false)
        if (hasTornTopEdge) {
            lineTo(0f, toothH)
        } else {
            lineTo(0f, cr)
            arcTo(Rect(0f, 0f, 2 * cr, 2 * cr), 180f, 90f, false)
        }
        close()
    }
}

@Composable
private fun movieTicketStubShape(cornerRadius: Dp, notchRadius: Dp, hasTornTopEdge: Boolean): Shape {
    val density = LocalDensity.current
    val cr = with(density) { cornerRadius.toPx() }
    val nr = with(density) { notchRadius.toPx() }
    val toothW = with(density) { 7.dp.toPx() }
    val toothH = with(density) { 3.2.dp.toPx() }

    return GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        moveTo(0f, nr)
        arcTo(Rect(-nr, -nr, nr, nr), 90f, -90f, false)
        if (hasTornTopEdge) {
            var x = nr
            lineTo(x, toothH)
            while (x < w) {
                val peakX = minOf(x + toothW * 0.5f, w)
                val nextX = minOf(x + toothW, w)
                lineTo(peakX, 0f)
                lineTo(nextX, toothH)
                x += toothW
            }
        } else {
            lineTo(w - cr, 0f)
            arcTo(Rect(w - 2 * cr, 0f, w, 2 * cr), -90f, 90f, false)
        }
        lineTo(w, h - cr)
        arcTo(Rect(w - 2 * cr, h - 2 * cr, w, h), 0f, 90f, false)
        lineTo(nr, h)
        arcTo(Rect(-nr, h - nr, nr, h + nr), 0f, -90f, false)
        close()
    }
}
