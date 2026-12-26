package com.iamlay.folio.features.cardtypes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.features.cardtypes.giftcard.GiftCardFrontView
import com.iamlay.folio.features.cardtypes.movieticket.MovieTicketFrontView
import com.iamlay.folio.features.cardtypes.trainticket.TrainTicketFrontView

@Composable
fun CardFrontRouterView(
    card: FolioCard,
    modifier: Modifier = Modifier,
    tiltX: Double = 0.0,
    tiltY: Double = 0.0,
    useMotion: Boolean = false,
    isCompact: Boolean = false
) {
    when (val payload = card.payload) {
        is CardPayload.GiftCard -> GiftCardFrontView(
            card = card,
            payload = payload.value,
            modifier = modifier,
            tiltX = tiltX,
            tiltY = tiltY,
            useMotion = useMotion,
            isCompact = isCompact
        )
        is CardPayload.TrainTicket -> TrainTicketFrontView(
            card = card,
            payload = payload.value,
            modifier = modifier,
            tiltX = tiltX,
            tiltY = tiltY,
            useMotion = useMotion,
            isCompact = isCompact
        )
        is CardPayload.MovieTicket -> MovieTicketFrontView(
            card = card,
            payload = payload.value,
            modifier = modifier,
            tiltX = tiltX,
            tiltY = tiltY,
            useMotion = useMotion,
            isCompact = isCompact
        )
    }
}
