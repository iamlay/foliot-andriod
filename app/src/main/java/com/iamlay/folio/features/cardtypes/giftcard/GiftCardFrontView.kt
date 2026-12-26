package com.iamlay.folio.features.cardtypes.giftcard

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.GiftCardPayload
import com.iamlay.folio.core.motion.MotionAmbientOrb
import com.iamlay.folio.core.motion.MotionSpecularSheenOverlay

@Composable
fun GiftCardFrontView(
    card: FolioCard,
    payload: GiftCardPayload,
    modifier: Modifier = Modifier,
    tiltX: Double = 0.0,
    tiltY: Double = 0.0,
    useMotion: Boolean = false,
    isCompact: Boolean = false
) {
    val ink = card.theme.foregroundTint
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.586f)
            .shadow(elevation = 10.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.35f))
            .clip(shape)
            .background(Brush.linearGradient(card.theme.gradientColors))
    ) {
        // Soft ambient glass orb
        MotionAmbientOrb(useMotion = false, fallbackTiltX = tiltX, fallbackTiltY = tiltY)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = if (isCompact) 16.dp else 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (isCompact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(ink.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = null,
                                tint = ink.copy(alpha = 0.95f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = payload.brandName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = payload.regionLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ink.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ink.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Gift Card · ${card.status.displayName}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = ink.copy(alpha = 0.66f),
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    Text(
                        text = if (card.status == CardStatus.USED) payload.formattedAmount else payload.formattedRemaining,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        maxLines = 1
                    )
                }
            } else {
                // Full Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = null,
                            tint = ink.copy(alpha = 0.95f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = payload.brandName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ink
                        )
                    }

                    Text(
                        text = payload.regionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = ink.copy(alpha = 0.90f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ink.copy(alpha = 0.16f))
                            .border(0.6.dp, ink.copy(alpha = 0.18f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Full Balance
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (card.status == CardStatus.USED) payload.formattedAmount else payload.formattedRemaining,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        maxLines = 1
                    )
                    if (card.status == CardStatus.ACTIVE && payload.remainingAmount != payload.amount) {
                        Text(
                            text = "${L10n.tr("面值")} ${payload.formattedAmount}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = ink.copy(alpha = 0.72f),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
            }

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Gift Card",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ink.copy(alpha = 0.72f)
                    )
                    Text(
                        text = payload.maskedCode,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = ink.copy(alpha = 0.92f)
                    )
                }

                StatusPillView(status = card.status, isLightSurface = false)
            }
        }

        // Redeemed Stamp Overlay
        if (card.status == CardStatus.USED) {
            RedeemedStampBadge(
                text = L10n.tr("已使用"),
                subtext = "REDEEMED",
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = 68.dp, y = 10.dp)
                    .rotate(-14f)
            )
        }

        // Specular metallic sheen
        MotionSpecularSheenOverlay(
            useMotion = useMotion,
            fallbackTiltX = tiltX,
            fallbackTiltY = tiltY,
            cornerRadius = 24.dp,
            intensity = 0.28f
        )
    }
}

@Composable
fun StatusPillView(
    status: CardStatus,
    isLightSurface: Boolean,
    modifier: Modifier = Modifier
) {
    val dotColor = when (status) {
        CardStatus.ACTIVE -> Color(0.25f, 0.86f, 0.48f)
        CardStatus.USED -> Color(0.65f, 0.68f, 0.74f)
        CardStatus.EXPIRED -> Color(0.96f, 0.42f, 0.36f)
        CardStatus.ARCHIVED -> Color(0.56f, 0.60f, 0.68f)
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (isLightSurface) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.28f))
            .border(
                BorderStroke(
                    0.8.dp,
                    if (isLightSurface) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.18f)
                ),
                CircleShape
            )
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = status.displayName,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isLightSurface) Color.Black.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.92f)
        )
    }
}

@Composable
fun RedeemedStampBadge(
    text: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    val color = Color(0.98f, 0.92f, 0.92f)
    Column(
        modifier = modifier
            .border(1.8.dp, color.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color.copy(alpha = 0.88f)
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = subtext,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.6.sp,
            color = color.copy(alpha = 0.88f)
        )
    }
}
