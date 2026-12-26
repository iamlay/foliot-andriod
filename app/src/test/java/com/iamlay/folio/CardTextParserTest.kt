package com.iamlay.folio

import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.ocr.CardTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTextParserTest {

    @Test
    fun parseGiftCard_appleCnyWith16CharCode() {
        val raw = """
            Apple Gift Card
            中国大陆 App Store 充值卡
            面值 ¥500.00
            兑换码: X9A4K72MQ8P1F0L3
            京东自营官方旗舰店
        """.trimIndent()

        val draft = CardTextParser.parse(raw)
        assertEquals(CardCategory.GIFT_CARD, draft.suggestedCategory)
        assertEquals("X9A4-K72M-Q8P1-F0L3", draft.redeemCode)
        assertEquals(500.0, draft.amount ?: 0.0, 0.01)
        assertEquals("CNY", draft.currencyCode)
    }

    @Test
    fun parseGiftCard_usdAmount() {
        val raw = """
            App Store & iTunes US Gift Card
            $50.00
            Code: ABCD1234EFGH5678
        """.trimIndent()

        val draft = CardTextParser.parse(raw)
        assertEquals(CardCategory.GIFT_CARD, draft.suggestedCategory)
        assertEquals(50.0, draft.amount ?: 0.0, 0.01)
        assertEquals("USD", draft.currencyCode)
        assertEquals("ABCD-1234-EFGH-5678", draft.redeemCode)
    }

    @Test
    fun parseTrainTicket_12306OrderDetail() {
        val raw = """
            订单号 E618798262
            2026年05月01日
            09:00 上海虹桥
            G12 历时4小时28分
            13:28 北京南
            04车06F号 二等座 ¥662.0
            检票口 12A
            乘车人 张三
        """.trimIndent()

        val draft = CardTextParser.parse(raw)
        assertEquals(CardCategory.TRAIN_TICKET, draft.suggestedCategory)
        assertEquals("G12", draft.trainNumber)
        assertEquals("上海虹桥", draft.departureStation)
        assertEquals("北京南", draft.arrivalStation)
        assertEquals("04车", draft.carriage)
        assertEquals("06F号", draft.seatNumber)
        assertEquals("二等座", draft.seatClass)
        assertEquals("12A", draft.gate)
        assertEquals(662.0, draft.price ?: 0.0, 0.01)
        assertEquals("E618798262", draft.orderNumber)
    }

    @Test
    fun parseTrainTicket_arrowRouteAndPaperTicket() {
        val raw = """
            杭州东 → 苏州北
            G7509次
            2026-06-18 14:20开
            07车12A号 一等座
            票价 188.5元
            检票: B6
        """.trimIndent()

        val draft = CardTextParser.parse(raw)
        assertEquals(CardCategory.TRAIN_TICKET, draft.suggestedCategory)
        assertEquals("G7509", draft.trainNumber)
        assertEquals("杭州东", draft.departureStation)
        assertEquals("苏州北", draft.arrivalStation)
        assertEquals("07车", draft.carriage)
        assertEquals("12A号", draft.seatNumber)
        assertEquals("一等座", draft.seatClass)
        assertEquals(188.5, draft.price ?: 0.0, 0.01)
    }

    @Test
    fun parseMovieTicket_singleTicket() {
        val raw = """
            淘票票 电影票
            沙丘2
            万达影城(五角场IMAX店)
            IMAX激光厅 7排8座
            2026-03-14 19:30
            原版 2D IMAX
            实付 ¥88.00
            取票码 84291037
        """.trimIndent()

        val draft = CardTextParser.parse(raw)
        assertEquals(CardCategory.MOVIE_TICKET, draft.suggestedCategory)
        assertTrue(draft.movieTitle?.contains("沙丘2") == true)
        assertTrue(draft.cinemaName?.contains("万达影城") == true)
        assertNotNull(draft.movieSeatLabel)
        assertTrue(draft.movieSeatLabel!!.contains("07排08座"))
        assertEquals(88.0, draft.price ?: 0.0, 0.01)
        assertEquals("84291037", draft.ticketCode)
    }

    @Test
    fun parseMovieTicket_multiOrderListSplitsCandidates() {
        val raw = """
            淘票票 电影票订单
            万达影城(上海松江店) > 已放映
            电影票 热辣滚烫
            2024-02-12 14:15
            5号激光厅 6排7座 6排8座
            实付款 ¥96.00

            CGV影城(白玉兰广场店) > 已放映
            电影票 飞驰人生2
            2024-02-15 20:00
            IMAX厅 8排10座
            实付款 ¥65.00
        """.trimIndent()

        val draft = CardTextParser.parse(raw, preferredCategory = CardCategory.MOVIE_TICKET)
        assertEquals(CardCategory.MOVIE_TICKET, draft.suggestedCategory)
        assertEquals(2, draft.movieCandidates.size)
        assertEquals(CardStatus.USED, draft.movieCandidates[0].suggestedStatus)
        assertEquals(CardStatus.USED, draft.movieCandidates[1].suggestedStatus)
        assertEquals("热辣滚烫", draft.movieCandidates[0].movieTitle)
        assertEquals("飞驰人生2", draft.movieCandidates[1].movieTitle)
        assertEquals("06排07座 / 06排08座", draft.movieCandidates[0].movieSeatLabel)
    }
}
