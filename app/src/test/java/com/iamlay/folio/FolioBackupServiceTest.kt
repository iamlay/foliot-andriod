package com.iamlay.folio

import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardStatus
import com.iamlay.folio.core.models.CardTheme
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.GiftCardPayload
import com.iamlay.folio.core.models.SampleData
import com.iamlay.folio.core.storage.FolioBackupService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FolioBackupServiceTest {

    @Test
    fun roundTripAndroidArchive_preservesAllSampleCards() {
        val samples = SampleData.cards(1_735_000_000_000L)
        val json = FolioBackupService.encodeArchive(samples)
        val restored = FolioBackupService.parseCardsFromJson(json)

        assertEquals(samples.size, restored.size)
        for (i in samples.indices) {
            assertEquals(samples[i].id, restored[i].id)
            assertEquals(samples[i].category, restored[i].category)
            assertEquals(samples[i].title, restored[i].title)
            assertEquals(samples[i].status, restored[i].status)
            assertEquals(samples[i].theme, restored[i].theme)
            assertEquals(samples[i].payload, restored[i].payload)
        }
    }

    @Test
    fun parseIosSwiftCodableJson_importsCrossPlatformBackup() {
        val iosJson = """
            {
              "schemaVersion": 1,
              "appVersion": "1.2.0",
              "exportedAt": "2026-12-20T10:00:00Z",
              "cards": [
                {
                  "id": "11111111-1111-1111-1111-111111111111",
                  "category": "giftCard",
                  "title": "Apple Gift Card",
                  "subtitle": "中国大陆",
                  "status": "active",
                  "theme": "auroraMist",
                  "createdAt": "2026-12-01T08:00:00Z",
                  "notes": "iOS 迁移测试",
                  "payload": {
                    "giftCard": {
                      "_0": {
                        "brandName": "Apple",
                        "regionLabel": "中国大陆",
                        "currencyCode": "CNY",
                        "initialAmount": 500,
                        "remainingAmount": 320.5,
                        "redeemCode": "X9A4K72MQ8P1F0L3",
                        "purchaseChannel": "京东自营"
                      }
                    }
                  }
                },
                {
                  "id": "22222222-2222-2222-2222-222222222222",
                  "category": "trainTicket",
                  "title": "上海虹桥 → 北京南",
                  "subtitle": "G12",
                  "status": "used",
                  "theme": "blueMagnetic",
                  "createdAt": "2026-12-02T08:00:00Z",
                  "notes": "",
                  "payload": {
                    "trainTicket": {
                      "_0": {
                        "trainNumber": "G12",
                        "departureStation": "上海虹桥",
                        "arrivalStation": "北京南",
                        "departureTime": "2026-12-05T09:00:00Z",
                        "carriage": "04",
                        "seatNumber": "06F",
                        "seatClass": "二等座",
                        "gate": "12A",
                        "price": 662,
                        "orderNumber": "E618798262",
                        "passengerName": "张三",
                        "hasPostmark": true
                      }
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val imported = FolioBackupService.parseCardsFromJson(iosJson)
        assertEquals(2, imported.size)

        val gift = imported[0]
        assertEquals(CardCategory.GIFT_CARD, gift.category)
        assertEquals(CardTheme.AURORA_MIST, gift.theme)
        val giftPayload = (gift.payload as CardPayload.GiftCard).value
        assertEquals(320.5, giftPayload.remainingAmount, 0.01)
        assertEquals("X9A4K72MQ8P1F0L3", giftPayload.redeemCode)

        val train = imported[1]
        assertEquals(CardCategory.TRAIN_TICKET, train.category)
        assertEquals(CardStatus.USED, train.status)
        val trainPayload = (train.payload as CardPayload.TrainTicket).value
        assertEquals("G12", trainPayload.trainNumber)
        assertEquals("上海虹桥", trainPayload.departureStation)
        assertEquals("北京南", trainPayload.arrivalStation)
        assertTrue(trainPayload.hasPostmark)
    }
}
