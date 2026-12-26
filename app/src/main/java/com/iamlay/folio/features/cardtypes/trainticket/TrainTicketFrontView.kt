package com.iamlay.folio.features.cardtypes.trainticket

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.models.CardTheme
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.StationPinyinCache
import com.iamlay.folio.core.models.TrainTicketPayload
import com.iamlay.folio.core.motion.MotionSpecularSheenOverlay
import com.iamlay.folio.features.cardtypes.giftcard.StatusPillView

@Composable
fun TrainTicketFrontView(
    card: FolioCard,
    payload: TrainTicketPayload,
    modifier: Modifier = Modifier,
    tiltX: Double = 0.0,
    tiltY: Double = 0.0,
    useMotion: Boolean = false,
    isCompact: Boolean = false
) {
    val isSunset = card.theme == CardTheme.RAILWAY_SUNSET
    val inkColor = if (isSunset) Color(0.22f, 0.16f, 0.16f) else Color(0.13f, 0.16f, 0.20f)
    val serialRed = Color(0.72f, 0.24f, 0.28f, 0.88f)
    val bandTint = if (isSunset) Color(0.74f, 0.56f, 0.54f, 0.42f) else Color(0.42f, 0.62f, 0.74f, 0.42f)

    val displaySerial = payload.orderNumber.trim().ifEmpty { "F000001" }.take(7)
    val depPinyin = StationPinyinCache.camelPinyin(payload.departureStation)
    val arrPinyin = StationPinyinCache.camelPinyin(payload.arrivalStation)

    val ticketShape = notchedTicketShape(cornerRadius = 16.dp, notchRadius = 6.dp, notchYRatio = 0.44f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = Color.Black.copy(alpha = 0.24f))
            .clip(ticketShape)
            .background(Brush.linearGradient(card.theme.gradientColors))
            .border(0.7.dp, Color.Black.copy(alpha = 0.08f), ticketShape)
    ) {
        // Soft paper highlight sweep
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent, Color.Black.copy(alpha = 0.04f))
                    )
                )
        )

        // Bottom decorative micro-band
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
                .fillMaxWidth()
                .height(11.dp)
                .background(bandTint),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "FOLIOT • MEMORABILIA • FOLIOT • MEMORABILIA • FOLIOT • MEMORABILIA • FOLIOT",
                fontSize = 5.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                color = Color.White.copy(alpha = 0.58f),
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }

        // Ticket Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = if (isCompact) 10.dp else 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Row 1: Serial & Issuing station
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = displaySerial,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    color = serialRed
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = payload.departureStation,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkColor.copy(alpha = 0.88f)
                    )
                    CircledCharMark(character = "售", color = inkColor.copy(alpha = 0.75f))
                }
            }

            // Row 2: Stations + Pinyin + Train Number & Tapered Arrow
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = payload.departureStation,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = depPinyin,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkColor.copy(alpha = 0.76f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                ) {
                    Text(
                        text = "${payload.trainNumber}次",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkColor,
                        maxLines = 1
                    )
                    TaperedTicketArrow(
                        color = inkColor.copy(alpha = 0.82f),
                        modifier = Modifier.width(56.dp).height(6.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = payload.arrivalStation,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = arrPinyin,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkColor.copy(alpha = 0.76f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isCompact) {
                Spacer(Modifier.height(10.dp))
            }

            // Rows 3, 4, 5: Date/Seat, Price/Class, Validity/Gate
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = payload.formattedTicketDateTime,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        color = inkColor,
                        maxLines = 1
                    )
                    Text(
                        text = "${payload.carriage}${payload.seatNumber}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkColor,
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = payload.formattedTicketPrice,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = FontFamily.Monospace,
                            color = inkColor
                        )
                        CircledCharMark(character = "网", color = inkColor.copy(alpha = 0.78f))
                    }
                    Text(
                        text = payload.seatClass,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = inkColor
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "限乘当日当次车",
                        fontSize = 10.sp,
                        color = inkColor.copy(alpha = 0.84f)
                    )
                    if (payload.gate.isNotBlank() && payload.gate != "--") {
                        Text(
                            text = "检票口 ${payload.gate}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = inkColor.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            // Row 6: Passenger + Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${payload.maskedPassenger} · 纪念收藏",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = inkColor.copy(alpha = 0.84f)
                )
                StatusPillView(
                    status = card.status,
                    isLightSurface = true,
                    modifier = Modifier.scale(0.84f)
                )
            }

            // Row 7: Order number & disclaimer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = payload.orderNumber.ifEmpty { "FOLIOT-MEMO-${payload.trainNumber}" },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = inkColor.copy(alpha = 0.84f),
                    maxLines = 1
                )
                Text(
                    text = "仅作个人纪念 · 非乘车/报销凭证",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = inkColor.copy(alpha = 0.62f),
                    maxLines = 1
                )
            }
        }

        // Station Postmark Stamp
        if (payload.hasPostmark) {
            StationPostmarkView(
                station = payload.arrivalStation,
                date = payload.formattedPostmarkDate,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 90.dp, y = if (isCompact) 8.dp else (-12).dp)
                    .rotate(-12f)
            )
        }

        // Subtle specular sheen
        MotionSpecularSheenOverlay(
            useMotion = useMotion,
            fallbackTiltX = tiltX,
            fallbackTiltY = tiltY,
            cornerRadius = 16.dp,
            intensity = 0.16f,
            drawBorder = false
        )
    }
}

@Composable
fun notchedTicketShape(cornerRadius: Dp = 16.dp, notchRadius: Dp = 6.dp, notchYRatio: Float = 0.44f): Shape {
    val density = LocalDensity.current
    val cr = with(density) { cornerRadius.toPx() }
    val nr = with(density) { notchRadius.toPx() }
    return GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        val midY = h * notchYRatio

        moveTo(cr, 0f)
        lineTo(w - cr, 0f)
        arcTo(Rect(w - 2 * cr, 0f, w, 2 * cr), -90f, 90f, false)

        lineTo(w, midY - nr)
        arcTo(Rect(w - nr, midY - nr, w + nr, midY + nr), -90f, -180f, false)

        lineTo(w, h - cr)
        arcTo(Rect(w - 2 * cr, h - 2 * cr, w, h), 0f, 90f, false)

        lineTo(cr, h)
        arcTo(Rect(0f, h - 2 * cr, 2 * cr, h), 90f, 90f, false)

        lineTo(0f, midY + nr)
        arcTo(Rect(-nr, midY - nr, nr, midY + nr), 90f, -180f, false)

        lineTo(0f, cr)
        arcTo(Rect(0f, 0f, 2 * cr, 2 * cr), 180f, 90f, false)
        close()
    }
}

@Composable
private fun TaperedTicketArrow(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val path = Path().apply {
            moveTo(0f, midY)
            lineTo(size.width - 14.dp.toPx(), midY - size.height * 0.48f)
            lineTo(size.width, midY)
            lineTo(size.width - 14.dp.toPx(), midY + size.height * 0.18f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
private fun CircledCharMark(character: String, color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .border(0.9.dp, color, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = character,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            lineHeight = 9.sp
        )
    }
}

@Composable
fun StationPostmarkView(
    station: String,
    date: String,
    modifier: Modifier = Modifier
) {
    val stampColor = Color(0.72f, 0.22f, 0.24f, 0.76f)
    Box(
        modifier = modifier.size(66.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .border(2.dp, stampColor, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(56.dp)
                .border(0.9.dp, stampColor.copy(alpha = 0.65f), CircleShape)
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 5.dp)
        ) {
            Text(
                text = "到达纪念",
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                color = stampColor,
                lineHeight = 8.sp
            )
            Text(
                text = station,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = stampColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 12.sp
            )
            Text(
                text = date,
                fontSize = 7.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                color = stampColor,
                lineHeight = 8.sp
            )
        }
    }
}
