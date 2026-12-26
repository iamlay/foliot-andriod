package com.iamlay.folio.core.models

object SampleData {
    fun cards(nowMillis: Long = System.currentTimeMillis()): List<FolioCard> {
        val day = 86_400_000L
        val hour = 3_600_000L
        return listOf(
            FolioCard(
                id = "11111111-1111-1111-1111-111111111111",
                category = CardCategory.GIFT_CARD,
                title = "Apple Gift Card",
                subtitle = "国区 · App Store & iCloud+",
                status = CardStatus.ACTIVE,
                theme = CardTheme.AURORA_MIST,
                issuedDateEpochMillis = nowMillis - day * 6,
                redeemedDateEpochMillis = null,
                isFavorite = true,
                notes = "双十一活动购入，用于续费云服务与购买独立 App。",
                payload = CardPayload.GiftCard(
                    GiftCardPayload(
                        brandName = "Apple",
                        amount = 500.0,
                        remainingAmount = 500.0,
                        currencyCode = "CNY",
                        regionLabel = "中国大陆",
                        redeemCode = "X4K9-PL2M-7Q8R-DEMO",
                        purchaseChannel = "天猫官方旗舰店",
                        purchaseDateEpochMillis = nowMillis - day * 6
                    )
                )
            ),
            FolioCard(
                id = "22222222-2222-2222-2222-222222222222",
                category = CardCategory.TRAIN_TICKET,
                title = "上海虹桥 → 北京南",
                subtitle = "G12 · 复兴号智能动车组",
                status = CardStatus.ACTIVE,
                theme = CardTheme.RAILWAY_BLUE,
                issuedDateEpochMillis = nowMillis + day * 2,
                redeemedDateEpochMillis = null,
                isFavorite = true,
                notes = "周末出差，靠窗席位。",
                payload = CardPayload.TrainTicket(
                    TrainTicketPayload(
                        passengerName = "林远航",
                        trainNumber = "G12",
                        departureStation = "上海虹桥",
                        departureCode = "SHA",
                        arrivalStation = "北京南",
                        arrivalCode = "BJP",
                        departureTimeEpochMillis = nowMillis + day * 2 + hour * 3,
                        arrivalTimeEpochMillis = nowMillis + day * 2 + (hour * 7.5).toLong(),
                        carriage = "05车",
                        seatNumber = "08F号",
                        seatClass = "一等座",
                        gate = "12A",
                        price = 1060.0,
                        orderNumber = "E829401293",
                        hasPostmark = false
                    )
                )
            ),
            FolioCard(
                id = "33333333-3333-3333-3333-333333333333",
                category = CardCategory.GIFT_CARD,
                title = "Google Play Gift Card",
                subtitle = "美区 · 备用余额",
                status = CardStatus.ACTIVE,
                theme = CardTheme.SOLAR_ROSE,
                issuedDateEpochMillis = nowMillis - day * 18,
                redeemedDateEpochMillis = null,
                isFavorite = false,
                notes = "购买效率与工具软件预留。",
                payload = CardPayload.GiftCard(
                    GiftCardPayload(
                        brandName = "Google Play",
                        amount = 50.0,
                        remainingAmount = 22.5,
                        currencyCode = "USD",
                        regionLabel = "United States",
                        redeemCode = "M9B3-TY7W-4C1N-DEMO",
                        purchaseChannel = "Google Store",
                        purchaseDateEpochMillis = nowMillis - day * 18
                    )
                )
            ),
            FolioCard(
                id = "44444444-4444-4444-4444-444444444444",
                category = CardCategory.TRAIN_TICKET,
                title = "杭州东 → 南京南",
                subtitle = "G7564 · 春日短途纪念",
                status = CardStatus.USED,
                theme = CardTheme.RAILWAY_SUNSET,
                issuedDateEpochMillis = nowMillis - day * 34,
                redeemedDateEpochMillis = nowMillis - day * 34,
                isFavorite = false,
                notes = "和朋友去梧桐大道散步。",
                payload = CardPayload.TrainTicket(
                    TrainTicketPayload(
                        passengerName = "林远航",
                        trainNumber = "G7564",
                        departureStation = "杭州东",
                        departureCode = "HGH",
                        arrivalStation = "南京南",
                        arrivalCode = "NKG",
                        departureTimeEpochMillis = nowMillis - day * 34,
                        arrivalTimeEpochMillis = nowMillis - day * 34 + (hour * 1.4).toLong(),
                        carriage = "03车",
                        seatNumber = "06A号",
                        seatClass = "二等座",
                        gate = "8B",
                        price = 117.5,
                        orderNumber = "E710293844",
                        hasPostmark = true
                    )
                )
            ),
            FolioCard(
                id = "55555555-5555-5555-5555-555555555555",
                category = CardCategory.GIFT_CARD,
                title = "Apple Gift Card",
                subtitle = "日区 · 已核销存档",
                status = CardStatus.USED,
                theme = CardTheme.MIDNIGHT_TITANIUM,
                issuedDateEpochMillis = nowMillis - day * 75,
                redeemedDateEpochMillis = nowMillis - day * 60,
                isFavorite = false,
                notes = "已兑换至日区账户。",
                payload = CardPayload.GiftCard(
                    GiftCardPayload(
                        brandName = "Apple",
                        amount = 3000.0,
                        remainingAmount = 0.0,
                        currencyCode = "JPY",
                        regionLabel = "Japan",
                        redeemCode = "J2P8-KZ5D-9H3V-DEMO",
                        purchaseChannel = "Convenience Store",
                        purchaseDateEpochMillis = nowMillis - day * 75
                    )
                )
            ),
            FolioCard(
                id = "66666666-6666-6666-6666-666666666666",
                category = CardCategory.MOVIE_TICKET,
                title = "沙丘2",
                subtitle = "北京万达影城 · CBD店 · IMAX 2D",
                status = CardStatus.ACTIVE,
                theme = CardTheme.CINEMA_THERMAL,
                issuedDateEpochMillis = nowMillis + hour * 8,
                redeemedDateEpochMillis = null,
                isFavorite = true,
                notes = "激光 IMAX 画幅与汉斯季默配乐震撼人心。",
                payload = CardPayload.MovieTicket(
                    MovieTicketPayload(
                        movieTitle = "沙丘2",
                        originalTitle = "DUNE: PART TWO",
                        cinemaName = "北京万达影城 · CBD店",
                        hallName = "3号激光IMAX厅",
                        seatLabel = "07排 12座",
                        showtimeEpochMillis = nowMillis + hour * 8,
                        formatLabel = "IMAX 2D · 英语原版",
                        price = 68.0,
                        currencyCode = "CNY",
                        channel = "淘票票",
                        ticketCode = "8492 3019 5521",
                        hasWatchedStamp = false,
                        isStubTorn = false,
                        rating = 5
                    )
                )
            ),
            FolioCard(
                id = "77777777-7777-7777-7777-777777777777",
                category = CardCategory.MOVIE_TICKET,
                title = "千与千寻",
                subtitle = "中国电影资料馆 · 艺术影院 · 修复版",
                status = CardStatus.USED,
                theme = CardTheme.CINEMA_BOX_OFFICE_PINK,
                issuedDateEpochMillis = nowMillis - day * 21,
                redeemedDateEpochMillis = nowMillis - day * 21,
                isFavorite = true,
                notes = "周末下午的经典重映，走出影院正好遇见北京秋日日落。",
                payload = CardPayload.MovieTicket(
                    MovieTicketPayload(
                        movieTitle = "千与千寻",
                        originalTitle = "SPIRITED AWAY",
                        cinemaName = "中国电影资料馆 · 艺术影院",
                        hallName = "1号学术报告厅",
                        seatLabel = "05排 16座",
                        showtimeEpochMillis = nowMillis - day * 21,
                        formatLabel = "2D 修复版 · 日语",
                        price = 50.0,
                        currencyCode = "CNY",
                        channel = "淘票票",
                        ticketCode = "1049 2201 7741",
                        hasWatchedStamp = true,
                        isStubTorn = true,
                        rating = 5
                    )
                )
            )
        )
    }
}
