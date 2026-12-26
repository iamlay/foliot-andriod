package com.iamlay.folio.core.ocr

import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.CardStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

data class ParsedCardDraft(
    var suggestedCategory: CardCategory,
    val detectedFields: MutableList<String> = mutableListOf(),
    var rawText: String,
    var suggestedStatus: CardStatus? = null,

    // Gift card candidates
    var redeemCode: String? = null,
    var amount: Double? = null,
    var currencyCode: String? = null,
    var regionLabel: String? = null,
    var purchaseChannel: String? = null,

    // Train ticket candidates
    var trainNumber: String? = null,
    var departureStation: String? = null,
    var arrivalStation: String? = null,
    var departureTimeEpochMillis: Long? = null,
    var arrivalTimeEpochMillis: Long? = null,
    var carriage: String? = null,
    var seatNumber: String? = null,
    var seatClass: String? = null,
    var gate: String? = null,
    var price: Double? = null,
    var orderNumber: String? = null,
    var passengerName: String? = null,

    // Movie ticket candidates
    var movieTitle: String? = null,
    var originalTitle: String? = null,
    var cinemaName: String? = null,
    var hallName: String? = null,
    var movieSeatLabel: String? = null,
    var showtimeEpochMillis: Long? = null,
    var formatLabel: String? = null,
    var movieChannel: String? = null,
    var ticketCode: String? = null,

    var movieCandidates: List<ParsedCardDraft> = emptyList()
)

object CardTextParser {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun parse(rawText: String, preferredCategory: CardCategory? = null): ParsedCardDraft {
        val normalized = rawText
            .replace("：", ":")
            .replace("，", ",")
            .replace("￥", "¥")
            .replace("　", " ")

        val isLikelyTicket = normalized.contains("车次")
            || normalized.contains("检票")
            || normalized.contains("限乘")
            || normalized.contains("当日当次")
            || normalized.contains("二等座")
            || normalized.contains("一等座")
            || normalized.contains("商务座")
            || normalized.contains("软卧")
            || normalized.contains("硬卧")
            || normalized.contains("硬座")
            || normalized.contains("无座")
            || normalized.contains("新空调")
            || firstMatch(normalized, """([GDCZTKYLVSNP])\s*(\d{1,4})\s*次""") != null
            || firstMatch(normalized, """\d{1,2}\s*车\s*\d{1,3}\s*号""") != null
            || normalized.contains("历时")
            || normalized.contains("经停站")
            || normalized.contains("发车时间")
            || firstMatch(normalized, """([\u4e00-\u9fa5]{2,6})站?\s*(?:→|->|—|至|到|-)\s*([\u4e00-\u9fa5]{2,6})站?""") != null

        val isLikelyMovieTicket = normalized.contains("影城")
            || normalized.contains("影院")
            || normalized.contains("电影院")
            || normalized.contains("淘票票")
            || normalized.contains("猫眼")
            || normalized.contains("大麦")
            || normalized.contains("已放映")
            || normalized.contains("待放映")
            || normalized.contains("取票码")
            || normalized.contains("取票验证")
            || normalized.contains("影厅")
            || normalized.contains("电影票")
            || normalized.contains("影片")
            || normalized.contains("片名")
            || normalized.contains("放映时间")
            || normalized.contains("开场时间")
            || normalized.contains("对号入座")
            || normalized.contains("影票联")
            || normalized.contains("副券")
            || normalized.contains("票类")
            || normalized.contains("IMAX", ignoreCase = true)
            || normalized.contains("CINITY", ignoreCase = true)
            || normalized.contains("杜比影院")
            || normalized.contains("杜比全景声")
            || normalized.contains("CINEMA", ignoreCase = true)
            || firstMatch(normalized, """\d{1,2}\s*排\s*\d{1,2}\s*[座号]""") != null
            || (!normalized.contains("候车厅")
                && firstMatch(normalized, """(?:\d{1,2}|[一二三四五六七八九十两]{1,3})\s*号?[^\n]{0,8}厅""") != null)

        val isLikelyGiftCard = normalized.contains("Gift Card", ignoreCase = true)
            || normalized.contains("礼品卡")
            || normalized.contains("兑换码")
            || normalized.contains("App Store", ignoreCase = true)
            || normalized.contains("Google Play", ignoreCase = true)
            || firstMatch(normalized, """[A-Z0-9]{4}[-\s][A-Z0-9]{4}[-\s][A-Z0-9]{4}[-\s][A-Z0-9]{4}""") != null
            || firstMatch(normalized, """\bX[A-Z0-9]{15}\b""") != null

        val category = when {
            isLikelyMovieTicket && !isLikelyTicket && !isLikelyGiftCard -> CardCategory.MOVIE_TICKET
            isLikelyTicket && !isLikelyGiftCard && !isLikelyMovieTicket -> CardCategory.TRAIN_TICKET
            isLikelyGiftCard && !isLikelyTicket && !isLikelyMovieTicket -> CardCategory.GIFT_CARD
            isLikelyMovieTicket -> CardCategory.MOVIE_TICKET
            isLikelyTicket -> CardCategory.TRAIN_TICKET
            else -> preferredCategory ?: CardCategory.GIFT_CARD
        }

        return when (category) {
            CardCategory.GIFT_CARD -> parseGiftCard(normalized, rawText)
            CardCategory.TRAIN_TICKET -> parseTrainTicket(normalized, rawText)
            CardCategory.MOVIE_TICKET -> parseMovieTicket(normalized, rawText)
        }
    }

    private fun parseGiftCard(text: String, rawText: String): ParsedCardDraft {
        val draft = ParsedCardDraft(suggestedCategory = CardCategory.GIFT_CARD, rawText = rawText)

        // 1. Redeem code
        val grouped = firstMatch(text, """([A-Z0-9]{4}[-\s][A-Z0-9]{4}[-\s][A-Z0-9]{4}[-\s][A-Z0-9]{4})""")
        val appleCode = firstMatch(text, """\b(X[A-Z0-9]{15})\b""", group = 1)
        val compactCode = firstMatch(text, """(?:兑换码|卡号|Code)[: ]*([A-Z0-9]{12,20})""", group = 1)
        when {
            grouped != null -> {
                draft.redeemCode = grouped.replace(" ", "-").uppercase(Locale.ROOT)
                draft.detectedFields.add("兑换码")
            }
            appleCode != null -> {
                draft.redeemCode = formatInFours(appleCode.uppercase(Locale.ROOT))
                draft.detectedFields.add("兑换码")
            }
            compactCode != null -> {
                draft.redeemCode = formatInFours(compactCode.uppercase(Locale.ROOT))
                draft.detectedFields.add("兑换码")
            }
        }

        // 2. Currency & Amount (15 major currencies)
        data class CurrencyRule(val pattern: String, val code: String, val region: String, val label: String)
        val currencyRules = listOf(
            CurrencyRule("""(?:HK\$|HKD)\s*(\d+(?:\.\d{1,2})?)""", "HKD", "中国香港", "面值/港币"),
            CurrencyRule("""(?:NT\$|TWD)\s*(\d+(?:\.\d{1,2})?)""", "TWD", "中国台湾", "面值/新台币"),
            CurrencyRule("""(?:CA\$|CAD)\s*(\d+(?:\.\d{1,2})?)""", "CAD", "Canada", "面值/加元"),
            CurrencyRule("""(?:A\$|AU\$|AUD)\s*(\d+(?:\.\d{1,2})?)""", "AUD", "Australia", "面值/澳元"),
            CurrencyRule("""(?:S\$|SGD)\s*(\d+(?:\.\d{1,2})?)""", "SGD", "Singapore", "面值/新加坡元"),
            CurrencyRule("""(?:£|GBP)\s*(\d+(?:\.\d{1,2})?)""", "GBP", "United Kingdom", "面值/英镑"),
            CurrencyRule("""(?:€|EUR)\s*(\d+(?:\.\d{1,2})?)""", "EUR", "Europe", "面值/欧元"),
            CurrencyRule("""(?:₺|TRY|TL)\s*(\d+(?:\.\d{1,2})?)""", "TRY", "Türkiye", "面值/土耳其里拉"),
            CurrencyRule("""(?:₩|KRW)\s*(\d+(?:,\d{3})*)""", "KRW", "South Korea", "面值/韩元"),
            CurrencyRule("""(?:₹|INR)\s*(\d+(?:\.\d{1,2})?)""", "INR", "India", "面值/印度卢比"),
            CurrencyRule("""(?:RM|MYR)\s*(\d+(?:\.\d{1,2})?)""", "MYR", "Malaysia", "面值/林吉特"),
            CurrencyRule("""(?:฿|THB)\s*(\d+(?:\.\d{1,2})?)""", "THB", "Thailand", "面值/泰铢"),
            CurrencyRule("""(?:USD|\$)\s*(\d+(?:\.\d{1,2})?)""", "USD", "United States", "面值/美元"),
            CurrencyRule("""(?:JPY|円)\s*(\d+(?:,\d{3})*)""", "JPY", "Japan", "面值/日元")
        )

        var matchedCurrency = false
        for (rule in currencyRules) {
            val rawVal = firstMatch(text, rule.pattern, group = 1)
            val dec = rawVal?.replace(",", "")?.toDoubleOrNull()
            if (dec != null) {
                draft.currencyCode = rule.code
                draft.regionLabel = rule.region
                draft.amount = dec
                draft.detectedFields.add(rule.label)
                matchedCurrency = true
                break
            }
        }

        if (!matchedCurrency) {
            val cny = firstMatch(text, """(?:¥|RMB|CNY)\s*(\d+(?:\.\d{1,2})?)""", group = 1)?.toDoubleOrNull()
            val yuan = firstMatch(text, """(\d+(?:\.\d{1,2})?)\s*元""", group = 1)?.toDoubleOrNull()
            if (cny != null) {
                val isJpy = text.contains("日本") || text.contains("円")
                draft.currencyCode = if (isJpy) "JPY" else "CNY"
                draft.regionLabel = if (isJpy) "Japan" else "中国大陆"
                draft.amount = cny
                draft.detectedFields.add("面值")
            } else if (yuan != null) {
                draft.currencyCode = "CNY"
                draft.regionLabel = "中国大陆"
                draft.amount = yuan
                draft.detectedFields.add("面值")
            }
        }

        val knownChannels = listOf("天猫", "京东", "Google Play", "Google Store", "Apple Store", "Apple Online Store", "支付宝", "微信", "App Store")
        knownChannels.firstOrNull { text.contains(it, ignoreCase = true) }?.let { channel ->
            draft.purchaseChannel = channel
            draft.detectedFields.add("购买渠道")
        }

        return draft
    }

    private fun parseTrainTicket(text: String, rawText: String): ParsedCardDraft {
        val draft = ParsedCardDraft(suggestedCategory = CardCategory.TRAIN_TICKET, rawText = rawText)
        val allLines = text.lines().map { it.trim() }

        val adCutoff = allLines.indexOfFirst {
            it.contains("美好旅途") || it.contains("订酒店") || it.contains("更多服务") || it.contains("优惠券")
        }.let { if (it < 0) allLines.size else it }
        val lines = allLines.take(adCutoff)
        val ticketText = lines.joinToString("\n")

        // 1. Train number
        val trainRegex = Regex("""(?<![A-Z0-9])([GDCZTKYLVSNP])\s*(\d{1,4})\s*次?""", RegexOption.IGNORE_CASE)
        val trainMatches = trainRegex.findAll(text).toList()
        val bestTrain = trainMatches.firstOrNull { it.value.contains("次") }
            ?: trainMatches.firstOrNull { it.groupValues[2].length <= 4 }
        if (bestTrain != null) {
            draft.trainNumber = (bestTrain.groupValues[1] + bestTrain.groupValues[2]).uppercase(Locale.ROOT)
            draft.detectedFields.add("车次")
        }

        // 2. Route (Modes A..E)
        val modeA = Regex("""([\u4e00-\u9fa5]{2,6})站?\s*(?:→|->|—|–|至|到|-)\s*([\u4e00-\u9fa5]{2,6})站?""").find(text)
        if (modeA != null) {
            draft.departureStation = cleanStationName(modeA.groupValues[1])
            draft.arrivalStation = cleanStationName(modeA.groupValues[2])
            draft.detectedFields.add("站点")
        } else {
            val route12306 = lines.firstOrNull { it.contains("历时") || it.contains("经停站") }
            val modeB = route12306?.let {
                Regex("""([\u4e00-\u9fa5]{2,6})\s*[〉>》]?\s*.*?(?:历时|经停站).*?([\u4e00-\u9fa5]{2,6})\s*[〉>》]?\s*$""").find(it)
            }
            if (modeB != null) {
                draft.departureStation = cleanStationName(modeB.groupValues[1])
                draft.arrivalStation = cleanStationName(modeB.groupValues[2])
                draft.detectedFields.add("站点")
            } else if (draft.trainNumber != null) {
                val train = draft.trainNumber!!
                val routeRow = lines.firstOrNull { it.replace(" ", "").uppercase(Locale.ROOT).contains(train) }
                if (routeRow != null) {
                    val m = Regex("""(.*?)(?:[GDCZTKYLVSNP]\s*\d{1,4}\s*次?)(.*)""", RegexOption.IGNORE_CASE).find(routeRow)
                    if (m != null) {
                        val left = extractChineseStation(m.groupValues[1])
                        val right = extractChineseStation(m.groupValues[2])
                        if (left != null && right != null) {
                            draft.departureStation = left
                            draft.arrivalStation = right
                            draft.detectedFields.add("站点")
                        }
                    }
                }
            }
        }

        // Mode D: Time + adjacent station pairs
        if (draft.departureStation == null || draft.arrivalStation == null) {
            val pairs = extractTimeStationPairs(lines)
            if (pairs.size >= 2) {
                draft.departureStation = pairs[0].second
                draft.arrivalStation = pairs[1].second
                draft.detectedFields.add("站点")
            }
        }

        // Mode E: Header fallback
        if (draft.departureStation == null || draft.arrivalStation == null) {
            val headerLines = extractTicketHeaderLines(lines)
            val uiChromeWords = setOf(
                "订单详情", "订单号", "复制", "下单时间", "经停站", "发车时间",
                "车票当日当次有效", "限乘当日当次车", "变更到站", "改签", "退票",
                "订酒店", "去预定", "去查看", "退改说明", "立即分享", "成人票", "学生票", "儿童票",
                "星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日", "星期天"
            )
            val foundStations = mutableListOf<String>()
            val hanRegex = Regex("""[\u4e00-\u9fa5]{2,6}""")
            for (line in headerLines) {
                val cleanedLine = line
                    .replace(Regex("""历时\d+小时\d*分?"""), "")
                    .replace(Regex("""历时\d+时?\d*分?"""), "")
                    .replace(Regex("""下单时间.*"""), "")
                    .replace(Regex("""订单号.*"""), "")
                for (m in hanRegex.findAll(cleanedLine)) {
                    val s = cleanStationName(m.value)
                    val isChrome = uiChromeWords.contains(s)
                        || s.contains("订单") || s.contains("时间") || s.contains("经停")
                        || s.contains("历时") || s.contains("复制") || s.contains("星期")
                        || s.contains("车票") || s.contains("酒店")
                    if (s.length >= 2 && !isChrome && !foundStations.contains(s)) {
                        foundStations.add(s)
                    }
                }
            }
            if (foundStations.size >= 2) {
                draft.departureStation = foundStations[0]
                draft.arrivalStation = foundStations[1]
                draft.detectedFields.add("站点")
            }
        }

        // 3. Departure & Arrival Date/Time
        val directDt = parseDepartureDate(text)
        if (directDt != null) {
            draft.departureTimeEpochMillis = directDt
            draft.detectedFields.add("出发时间")
            parseArrivalTime(text, directDt)?.let { draft.arrivalTimeEpochMillis = it }
        } else {
            parseSplitOrderDates(text, lines)?.let { (dep, arr) ->
                draft.departureTimeEpochMillis = dep
                draft.arrivalTimeEpochMillis = arr
                draft.detectedFields.add("出发时间")
            }
        }

        // 4. Carriage & seat
        firstMatch(text, """(\d{1,2})\s*车""", group = 1)?.let { c ->
            draft.carriage = String.format(Locale.US, "%02d车", c.toIntOrNull() ?: 0)
            draft.detectedFields.add("车厢")
        }
        val seatHighSpeed = firstMatch(text, """(\d{1,2})\s*([A-DF])\s*号?""")
        if (seatHighSpeed != null) {
            val cleaned = seatHighSpeed.replace(" ", "").replace("号", "").uppercase(Locale.ROOT)
            draft.seatNumber = "${cleaned}号"
            draft.detectedFields.add("座位")
        } else {
            val seatClassic = firstMatch(text, """车\s*(\d{1,3})\s*号\s*([上中下]铺)?""", group = 1)
            if (seatClassic != null) {
                val berth = firstMatch(text, """车\s*\d{1,3}\s*号\s*([上中下]铺)""", group = 1).orEmpty()
                draft.seatNumber = "${seatClassic}号$berth"
                draft.detectedFields.add("座位")
            }
        }

        // 5. Seat class
        val classes = listOf(
            "新空调软卧", "新空调硬卧", "新空调硬座", "新空调软座",
            "商务座", "特等座", "一等座", "二等座", "动卧", "高级软卧", "软卧", "硬卧", "软座", "硬座", "无座"
        )
        val squashed = text.replace(" ", "")
        classes.firstOrNull { squashed.contains(it) }?.let {
            draft.seatClass = it
            draft.detectedFields.add("席别")
        }

        // 6. Gate
        firstMatch(text, """检票口?\s*[: ]?\s*([A-Z]?\d{1,2}[A-Z]?)""", group = 1)?.let {
            draft.gate = it.uppercase(Locale.ROOT)
            draft.detectedFields.add("检票口")
        }

        // 7. Price
        val p1 = firstMatch(ticketText, """(?:¥|Y|票价[: ]?)\s*(\d+(?:\.\d{1,2})?)""", group = 1)?.toDoubleOrNull()
        val p2 = firstMatch(ticketText, """(?m)^[·•.,\-]\s*(\d+(?:\.\d{1,2})?)\s*$""", group = 1)?.toDoubleOrNull()
        val p3 = firstMatch(ticketText, """(\d+(?:\.\d{1,2})?)\s*元""", group = 1)?.toDoubleOrNull()
        (p1 ?: p2 ?: p3)?.let {
            draft.price = it
            draft.detectedFields.add("票价")
        }

        // 8. Order / Ticket serial
        val longCode = firstMatch(text, """(\d{10,16}[A-Z]\d{5,8})""", group = 1)
        val eOrder = firstMatch(text, """(?<![A-Z0-9])(E\d{8,12})""", group = 1)
        val shortSerial = firstMatch(text, """(?<![A-Z0-9])([A-Z]\d{6})(?!\d)""", group = 1)
        when {
            longCode != null -> { draft.orderNumber = longCode.uppercase(Locale.ROOT); draft.detectedFields.add("票号") }
            eOrder != null -> { draft.orderNumber = eOrder.uppercase(Locale.ROOT); draft.detectedFields.add("订单号") }
            shortSerial != null -> { draft.orderNumber = shortSerial.uppercase(Locale.ROOT); draft.detectedFields.add("票号") }
        }

        // 9. Passenger name
        extractPassengerName(text)?.let {
            draft.passengerName = it
            draft.detectedFields.add("乘车人")
        }

        return draft
    }

    private fun parseMovieTicket(text: String, rawText: String): ParsedCardDraft {
        val allLines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val globalChannel = detectMovieChannel(text)

        val blocks = splitMovieOrderBlocks(allLines)
        if (blocks.size >= 2) {
            val candidates = mutableListOf<ParsedCardDraft>()
            var lastKnownCinema: String? = null

            for (block in blocks) {
                val item = parseSingleMovieBlock(
                    lines = block,
                    rawText = block.joinToString("\n"),
                    fallbackChannel = globalChannel
                )
                if (item.cinemaName != null) {
                    lastKnownCinema = item.cinemaName
                } else if (lastKnownCinema != null) {
                    item.cinemaName = lastKnownCinema
                    if (!item.detectedFields.contains("影院")) {
                        item.detectedFields.add("影院")
                    }
                }
                if (item.movieTitle != null || item.showtimeEpochMillis != null) {
                    candidates.add(item)
                }
            }

            candidates.firstOrNull()?.let { primary ->
                return primary.copy(
                    rawText = rawText,
                    movieCandidates = candidates
                )
            }
        }

        val single = parseSingleMovieBlock(allLines, rawText, globalChannel)
        if (single.movieTitle != null || single.cinemaName != null) {
            single.movieCandidates = listOf(single)
        }
        return single
    }

    private fun splitMovieOrderBlocks(lines: List<String>): List<List<String>> {
        val joined = lines.joinToString("\n")
        val hasDigitalListMarkers = listOf("票根纪念册", "已放映", "待放映", "评价影片", "实付款", "电子纪念票").any { joined.contains(it) }
        val hasPhysicalPaperMarkers = listOf("售票时间", "售票时", "工号", "对号入座", "影票联", "副券").any { joined.contains(it) } ||
            joined.contains("KIOSK", ignoreCase = true)
        if (hasPhysicalPaperMarkers && !hasDigitalListMarkers) {
            return listOf(lines)
        }

        val dateAnchorIndices = lines.indices.filter { idx ->
            val line = lines[idx]
            if (isSaleOrMetaTimeLine(line) || line.startsWith("日期时间:")) return@filter false
            firstMatch(line, """20\d{2}[年\-/.]\d{1,2}[月\-/.]\d{1,2}日?\s*\d{1,2}:\d{2}""") != null
        }

        if (dateAnchorIndices.size < 2) return listOf(lines)

        val cardStarts = mutableListOf<Int>()
        for ((anchorPos, dateIdx) in dateAnchorIndices.withIndex()) {
            val lowerBound = if (anchorPos == 0) 0 else dateAnchorIndices[anchorPos - 1] + 1
            val searchStart = maxOf(lowerBound, dateIdx - 8)
            var startIdx = maxOf(lowerBound, dateIdx - 1)
            var foundCinema = false

            if (dateIdx > searchStart) {
                for (i in (dateIdx - 1) downTo searchStart) {
                    val line = lines[i]
                    if (line.contains("评价影片") || line.contains("实付款") || line.contains("电子纪念票") ||
                        line.contains("票根纪念册") || line == "更多" || line.startsWith("查看") || line.startsWith("去查看")
                    ) {
                        break
                    }
                    if (isCinemaHeaderLine(line)) {
                        startIdx = i
                        foundCinema = true
                        break
                    }
                    if (isMovieBadgeTitleLine(line) || line == "电影票" || line == "已放映" || line == "待放映") {
                        startIdx = i
                    }
                }
            }

            val prev = cardStarts.lastOrNull()
            if (!foundCinema && prev != null && startIdx <= prev) {
                startIdx = maxOf(lowerBound, dateIdx - 1)
            }
            if (prev != null && startIdx <= prev) {
                startIdx = dateIdx
            }
            cardStarts.add(startIdx)
        }

        return cardStarts.indices.mapNotNull { idx ->
            val start = cardStarts[idx]
            val end = if (idx + 1 < cardStarts.size) cardStarts[idx + 1] else lines.size
            if (start < end) lines.subList(start, end) else null
        }
    }

    private fun isCinemaHeaderLine(line: String): Boolean {
        if (line.contains("影院直出") || line.contains("自助取票") || line.contains("更多影院服务")) return false
        return line.contains("影城") || line.contains("影院") || line.contains("电影院") ||
            line.contains("CINEMA", ignoreCase = true)
    }

    private fun isMovieBadgeTitleLine(line: String): Boolean {
        val trimmed = line.trim()
        if (!trimmed.startsWith("电影票")) return false
        val rest = trimmed.removePrefix("电影票").trim()
        return rest.length in 2..34
    }

    private fun parseSingleMovieBlock(
        lines: List<String>,
        rawText: String,
        fallbackChannel: String?
    ): ParsedCardDraft {
        val draft = ParsedCardDraft(suggestedCategory = CardCategory.MOVIE_TICKET, rawText = rawText)

        val adCutoff = lines.indexOfFirst {
            it.contains("爆米花") || it.contains("观影小食") || it.contains("退改签须知") || it.contains("更多影院服务")
        }.let { if (it < 0) lines.size else it }
        val scopeLines = lines.take(adCutoff)
        val scopedText = scopeLines.joinToString("\n")

        if (scopedText.contains("已放映") || scopedText.contains("已观影") || scopedText.contains("已检票")) {
            draft.suggestedStatus = CardStatus.USED
        }

        val extractedTicketCode = extractMovieTicketCode(scopeLines, scopedText)

        // 1. Cinema Name
        val cinemaInfo = extractCinemaInfo(scopeLines)
        val cinemaLineIdx = cinemaInfo?.second
        if (cinemaInfo != null && cinemaInfo.first.isNotEmpty()) {
            draft.cinemaName = cinemaInfo.first
            draft.detectedFields.add("影院")
        }

        // 2. Showtime
        val showtimeLineIdx = scopeLines.indexOfFirst { line ->
            if (isSaleOrMetaTimeLine(line) || line.startsWith("日期时间:")) return@indexOfFirst false
            firstMatch(line, """20\d{2}[年\-/.]\d{1,2}[月\-/.]\d{1,2}日?\s*\d{1,2}:\d{2}""") != null ||
                firstMatch(line, """\d{1,2}月\d{1,2}日\s*\d{1,2}:\d{2}""") != null
        }.takeIf { it >= 0 }

        parseMovieShowtime(scopeLines, extractedTicketCode)?.let { dt ->
            draft.showtimeEpochMillis = dt
            draft.detectedFields.add("放映时间")
        }

        // 3. Movie Title
        val quotedTitle = firstMatch(scopedText, """《([^》\n]{1,36})》""", group = 1)
        val labeledTitle = if (quotedTitle == null) extractLabeledMovieTitle(scopeLines) else null
        val badgeLine = if (quotedTitle == null && labeledTitle == null) {
            scopeLines.firstOrNull { isMovieBadgeTitleLine(it) }
        } else null

        when {
            quotedTitle != null -> {
                draft.movieTitle = cleanMovieTitle(quotedTitle)
                draft.detectedFields.add("片名")
            }
            labeledTitle != null -> {
                draft.movieTitle = labeledTitle
                draft.detectedFields.add("片名")
            }
            badgeLine != null -> {
                val stripped = badgeLine.replace(Regex("""^电影票\s*"""), "").trim()
                val cleaned = cleanMovieTitle(stripped)
                if (cleaned.isNotEmpty()) {
                    draft.movieTitle = cleaned
                    draft.detectedFields.add("片名")
                }
            }
            else -> {
                val anchorCinemaIdx = cinemaLineIdx?.takeIf { idx -> showtimeLineIdx == null || idx < showtimeLineIdx }
                val searchStart = anchorCinemaIdx?.let { it + 1 } ?: 0
                val searchEnd = showtimeLineIdx ?: scopeLines.size
                val candidatePool = if (searchStart < searchEnd) scopeLines.subList(searchStart, searchEnd) else scopeLines

                val skipKeywords = listOf(
                    "订单", "淘票票", "猫眼", "万达电影", "大麦", "纪念册", "电子纪念票", "去查看", "查看",
                    "评价影片", "恭喜你", "影城", "影院", "电影院", "取票", "票价", "实付", "服务费", "手续费",
                    "座位", "座号", "影厅", "开场", "时间", "日期", "售票", "票类", "工号", "KIOSK", "对号入座",
                    "票号", "扫码", "序列号", "网售", "影票联", "副券", "NO.", "退票", "改签", "已放映",
                    "待放映", "更多", "停车", "票根"
                )

                fun isCleanTitleCandidate(line: String): Boolean {
                    val trimmed = line.replace(Regex("""^(?:电影票|热映|点映|重映)\s*"""), "").trim()
                    if (trimmed.length !in 2..34) return false
                    if (trimmed == "电影票" || trimmed == "店)" || trimmed == "店）") return false
                    if (trimmed.contains("|") || trimmed.contains("｜")) return false
                    if (skipKeywords.any { trimmed.contains(it, ignoreCase = true) }) return false
                    if (trimmed.contains("！") || trimmed.contains("!")) return false
                    if (firstMatch(trimmed, """^\d{1,4}[-/.:年]""") != null) return false
                    if (firstMatch(trimmed, """(?:\d{1,2}\s*排|排\s*\d{1,2}\s*[座号])""") != null) return false
                    if (firstMatch(trimmed, """^(?:共\d+张|\d+号厅|[一二三四五六七八九十两]+号厅)""") != null) return false
                    return Regex("""[\u4e00-\u9fa5A-Za-z]""").containsMatchIn(trimmed)
                }

                val matchedCandidate = if (showtimeLineIdx != null) {
                    candidatePool.asReversed().firstOrNull(::isCleanTitleCandidate)
                        ?: scopeLines.firstOrNull(::isCleanTitleCandidate)
                } else {
                    candidatePool.firstOrNull(::isCleanTitleCandidate)
                        ?: scopeLines.firstOrNull(::isCleanTitleCandidate)
                }
                if (matchedCandidate != null) {
                    val stripped = matchedCandidate.replace(Regex("""^(?:电影票|热映|点映|重映)\s*"""), "")
                    draft.movieTitle = cleanMovieTitle(stripped)
                    draft.detectedFields.add("片名")
                }
            }
        }

        // 4. Format & Language Label
        val formatParts = mutableListOf<String>()
        val techTags = listOf(
            """IMAX\s*3D""" to "IMAX 3D",
            """IMAX\s*2D""" to "IMAX 2D",
            """IMAX""" to "IMAX",
            """CINITY\s*3D""" to "CINITY 3D",
            """CINITY""" to "CINITY 2D",
            """杜比视界|Dolby\s*Vision""" to "杜比视界",
            """杜比全景声|Dolby\s*Atmos""" to "杜比全景声",
            """杜比影院|Dolby\s*Cinema""" to "杜比影院",
            """中国巨幕|CGS""" to "CGS中国巨幕",
            """4DX""" to "4DX",
            """ScreenX""" to "ScreenX",
            """4K\s*修复|修复版""" to "2D 修复版",
            """(?<![A-Z0-9])3D(?![A-Z0-9])""" to "3D",
            """(?<![A-Z0-9])2D(?![A-Z0-9])""" to "2D"
        )
        for ((pat, label) in techTags) {
            if (firstMatch(scopedText, pat) != null) {
                formatParts.add(label)
                break
            }
        }
        val langTags = listOf("英语原版", "日语原版", "粤语原版", "原版", "英语", "日语", "粤语", "韩语", "国语")
        langTags.firstOrNull { scopedText.contains(it) }?.let { formatParts.add(it) }
        if (formatParts.isNotEmpty()) {
            draft.formatLabel = formatParts.joinToString(" · ")
            draft.detectedFields.add("制式")
        }

        // 5. Hall Name
        val hallDirect = firstMatch(
            scopedText,
            """((?:(?<![:\d\-])\d{1,2}[ \t]*号?|[一二三四五六七八九十两]{1,3}[ \t]*号?|[A-Z][ \t]*号?)[^\s,，。：:\n(（)）]{0,12}(?:激光|IMAX|CINITY|杜比|全景声|巨幕|VIP|学术报告|特效)?厅)""",
            group = 1
        )
        if (hallDirect != null) {
            draft.hallName = hallDirect.replace(" ", "")
            draft.detectedFields.add("影厅")
        } else {
            extractLabeledHallName(scopeLines)?.let {
                draft.hallName = it
                draft.detectedFields.add("影厅")
            }
        }

        // 6. Seats
        val seats = extractMovieSeats(scopeLines)
        if (seats.isNotEmpty()) {
            draft.movieSeatLabel = seats.joinToString(" / ")
            draft.detectedFields.add("座位")
        } else {
            firstMatch(scopedText, """(?:ROW\s*([A-Z])\s*SEAT\s*(\d{1,2})|SEAT[: ]*([A-Z]\d{1,2}))""")?.let {
                draft.movieSeatLabel = it.uppercase(Locale.ROOT)
                draft.detectedFields.add("座位")
            }
        }

        // 7. Price
        extractMoviePrice(scopeLines, scopedText)?.let {
            draft.price = it
            draft.detectedFields.add("票价")
        }

        // 8. Purchase channel
        (detectMovieChannel(scopedText) ?: fallbackChannel)?.let {
            draft.movieChannel = it
            draft.detectedFields.add("渠道")
        }

        // 9. Ticket code
        if (extractedTicketCode != null) {
            draft.ticketCode = extractedTicketCode
            draft.detectedFields.add("取票码")
        }

        return draft
    }

    private fun detectMovieChannel(text: String): String? {
        val known = listOf(
            "大麦", "淘票票", "猫眼电影", "猫眼", "美团", "万达电影", "抖音", "微信电影",
            "格瓦拉", "时光网", "娱票儿", "微票儿", "CGV", "UME", "英皇", "网络售票", "网售"
        )
        known.firstOrNull { text.contains(it, ignoreCase = true) }?.let { return it }
        if (text.contains("@淘票") || text.contains("淘票")) return "淘票票"
        return null
    }

    private fun isSaleOrMetaTimeLine(line: String): Boolean {
        val markers = listOf("售票时间", "售票时", "出票时间", "打印时间", "下单时间", "购票时间", "付款时间", "支付时间")
        return markers.any { line.contains(it) }
    }

    private fun extractCinemaInfo(lines: List<String>): Pair<String, Int>? {
        data class Candidate(val name: String, val lineIndex: Int, val score: Int)
        val candidates = mutableListOf<Candidate>()

        for ((idx, rawLine) in lines.withIndex()) {
            val isDirect = isCinemaHeaderLine(rawLine)
            val dePiped = rawLine.replace("|", "").replace("｜", "")
            val isStylizedLogo = !isDirect && (rawLine.contains("|") || rawLine.contains("｜")) && isCinemaHeaderLine(dePiped)
            if (!isDirect && !isStylizedLogo) continue

            var combined = if (isDirect) rawLine else dePiped
            if (idx + 1 < lines.size && isDirect && isCinemaBranchContinuation(lines[idx + 1], combined)) {
                combined += lines[idx + 1].trim()
            }

            val cleaned = cleanCinemaName(combined)
            if (cleaned.isEmpty()) continue

            var score = 0
            if (!rawLine.contains("|") && !rawLine.contains("｜")) score += 50
            if (cleaned.endsWith("店") || cleaned.endsWith("店)") || cleaned.endsWith("店）")) score += 35
            if (cleaned.contains("（") || cleaned.contains("(") || cleaned.contains("·")) score += 15
            score += minOf(cleaned.length, 20)
            candidates.add(Candidate(cleaned, idx, score))
        }

        val best = candidates.maxWithOrNull(compareBy<Candidate> { it.score }.thenByDescending { it.lineIndex }) ?: return null
        return best.name to best.lineIndex
    }

    private fun isCinemaBranchContinuation(nextLine: String, after: String): Boolean {
        val trimmed = nextLine.trim()
        if (trimmed.isEmpty() || trimmed.length > 10) return false
        val base = after.trim()
        if (base.endsWith("店") || base.endsWith("店)") || base.endsWith("店）") || base.endsWith(">")) return false
        val forbidden = listOf(
            "对号入座", "票号", "片名", "影片", "影厅", "座号", "座位", "时间", "日期",
            "售票", "票价", "票类", "工号", "已放映", "待放映", "电影票", "元", "排", "座", "厅"
        )
        if (forbidden.any { trimmed.contains(it) }) return false
        if (firstMatch(trimmed, """^\d""") != null) return false
        if (trimmed == "店" || trimmed == "店)" || trimmed == "店）") return true
        return firstMatch(trimmed, """^[\u4e00-\u9fa5A-Za-z0-9·]{1,8}(?:店|广场|中心|城)?[)）]?$""") != null &&
            (trimmed.endsWith("店") || trimmed.endsWith(")") || trimmed.endsWith("）") || base.contains("（") || base.contains("("))
    }

    private fun cleanCinemaName(rawLine: String): String {
        var line = rawLine
            .replace("＞", ">")
            .replace("〉", ">")
            .replace(Regex("""^(?:【[^】]+】|影院[: ]*)"""), "")
            .replace(Regex("""\s*(?:>|已放映|待放映|待观影|已退票|已完成|对号入座|票号|片名|座号|20\d{2}[年\-/.]|\d{1,2}号厅).*$"""), "")
            .trim()

        firstMatch(
            line,
            """([\u4e00-\u9fa5A-Za-z0-9·\s]{2,22}(?:影城|影院|电影院|CINEMA)(?:\s*[(（·\-][^\n)）]{1,18}[)）]?|[\u4e00-\u9fa5A-Za-z0-9]{1,12}店|[\u4e00-\u9fa5]{2,6}(?=$|\s))?)""",
            group = 1
        )?.let { line = it.trim() }
        return line
    }

    private fun extractLabeledMovieTitle(lines: List<String>): String? {
        data class TitleCandidate(val title: String, val score: Int, val order: Int)
        val blockedMetaWords = setOf("详情", "简介", "介绍", "信息", "时长", "类型", "排片", "评分", "放映", "票根", "电影票")
        val patterns = listOf(
            Regex("""(?<![\u4e00-\u9fa5])(?:影片名称|电影名称|影片名|影片|片名)[ \t]*[:：]?[ \t]*([^\n:：][^\n]{0,35})""", RegexOption.IGNORE_CASE),
            Regex("""(?<![\u4e00-\u9fa5])电影(?!票)[ \t]*:[ \t]*([^\n:：][^\n]{0,35})""", RegexOption.IGNORE_CASE)
        )
        val candidates = mutableListOf<TitleCandidate>()
        var orderCounter = 0

        fun addCandidate(raw: String) {
            orderCounter++
            var stripped = raw
                .replace(Regex("""[ \t]+(?:影厅|厅号|时间|日期|座号|座位|票价|票类|售票|工号|票号|片名|影片|电影).*$"""), "")
                .trim { it.isWhitespace() || it in " :：|｜「」『』" }
            stripped = cleanMovieTitle(stripped).trim { it.isWhitespace() || it in " :：|｜" }
            if (stripped.isEmpty() || stripped.length > 34) return
            if (blockedMetaWords.contains(stripped)) return
            if (!Regex("""[\u4e00-\u9fa5A-Za-z0-9]""").containsMatchIn(stripped)) return
            if (firstMatch(stripped, """^\d{1,4}[-/.:年]""") != null) return

            var score = 0
            if (stripped.length >= 2) score += 100
            if (Regex("""[\u4e00-\u9fa5A-Za-z]""").containsMatchIn(stripped)) score += 20
            score += minOf(stripped.length, 16) * 2
            candidates.add(TitleCandidate(stripped, score, orderCounter))
        }

        for ((idx, line) in lines.withIndex()) {
            if (firstMatch(line, """^(?:影片名称|电影名称|影片名|影片|片名)[ \t]*[:：]?$""") != null) {
                if (idx + 1 < lines.size) addCandidate(lines[idx + 1])
                continue
            }
            for (regex in patterns) {
                for (match in regex.findAll(line)) {
                    match.groupValues.getOrNull(1)?.let(::addCandidate)
                }
            }
        }
        return candidates.maxWithOrNull(compareBy<TitleCandidate> { it.score }.thenByDescending { it.order })?.title
    }

    private fun extractLabeledHallName(lines: List<String>): String? {
        val candidates = mutableListOf<String>()
        val regex = Regex("""(?:影厅|厅号)[ \t]*[:：]?[ \t]*([^\s\n(（,，]{2,16})""")
        for (line in lines) {
            for (m in regex.findAll(line)) {
                val value = m.groupValues[1].trim { it in ":：」】" }
                if (value.length >= 2 && Regex("""[\u4e00-\u9fa5A-Za-z0-9]""").containsMatchIn(value)) {
                    candidates.add(value)
                }
            }
        }
        return candidates.firstOrNull { it.contains("厅") } ?: candidates.firstOrNull()
    }

    private fun extractMoviePrice(lines: List<String>, scopedText: String): Double? {
        firstMatch(scopedText, """(?:实付款|实付|票价|总价|合计)[ \t]*[:：]?[ \t]*¥?[ \t]*(\d+(?:\.\d{1,2})?)""", group = 1)
            ?.toDoubleOrNull()?.takeIf { it > 0 }?.let { return it }

        for (idx in 0 until maxOf(0, lines.size - 1)) {
            if (firstMatch(lines[idx], """^(?:实付款|实付|票价|总价|合计)[ \t]*[:：]?$""") != null) {
                firstMatch(lines[idx + 1], """^¥?[ \t]*(\d+(?:\.\d{1,2})?)\s*元?$""", group = 1)
                    ?.toDoubleOrNull()?.takeIf { it > 0 }?.let { return it }
            }
        }

        for (line in lines) {
            if (line.contains("优惠") || line.contains("立减") || line.contains("抵扣")) continue
            firstMatch(line, """(?<!服务费)(?<!手续费)¥\s*(\d+(?:\.\d{1,2})?)""", group = 1)
                ?.toDoubleOrNull()?.takeIf { it > 0 }?.let { return it }
        }

        val cleanAmounts = mutableListOf<Double>()
        val feeAdjacentAmounts = mutableListOf<Double>()
        val yuanRegex = Regex("""(\d+(?:\.\d{1,2})?)\s*元""")
        for ((idx, line) in lines.withIndex()) {
            if (line.contains("优惠") || line.contains("立减") || line.contains("抵扣")) continue
            val prevIsFee = idx > 0 && lines[idx - 1].let {
                it.contains("手续费") || it.contains("手费") || it.contains("服务费") || it.contains("限务")
            }
            val lineHasFee = line.contains("手续费") || line.contains("手费") || line.contains("服务费") || line.contains("限务")
            for (m in yuanRegex.findAll(line)) {
                val dec = m.groupValues[1].toDoubleOrNull() ?: continue
                if (dec <= 0 || dec > 2000) continue
                if (lineHasFee || prevIsFee) feeAdjacentAmounts.add(dec) else cleanAmounts.add(dec)
            }
        }
        return cleanAmounts.firstOrNull() ?: feeAdjacentAmounts.maxOrNull()
    }

    private fun extractMovieTicketCode(lines: List<String>, scopedText: String): String? {
        val candidates = mutableListOf<String>()
        val regex = Regex("""(?:取票条码|取票码|取票验证码|验证码|序列号|电影票号|票号)[ \t]*[:：]?[ \t]*([A-Z0-9][A-Z0-9 \t\-]{5,24})""", RegexOption.IGNORE_CASE)
        for (m in regex.findAll(scopedText)) {
            val cleaned = m.groupValues[1].uppercase(Locale.ROOT).trim().replace(Regex("""[^A-Z0-9 ]"""), "").trim()
            if (cleaned.length >= 6) candidates.add(cleaned)
        }
        candidates.maxByOrNull { it.length }?.let { return it }

        for (line in lines.asReversed()) {
            firstMatch(line, """^(\d{12,20})$""", group = 1)?.let { return it }
        }
        return null
    }

    private fun parseMovieShowtime(scopeLines: List<String>, ticketCode: String?): Long? {
        val nonSaleLines = mutableListOf<String>()
        var skipNextBareTime = false
        for (line in scopeLines) {
            if (isSaleOrMetaTimeLine(line)) {
                skipNextBareTime = true
                continue
            }
            if (skipNextBareTime && firstMatch(line, """^\d{1,2}:\d{1,2}$""") != null) {
                skipNextBareTime = false
                continue
            }
            skipNextBareTime = false
            nonSaleLines.add(line)
        }

        for (line in nonSaleLines) {
            if (line.startsWith("日期时间:") || line.contains("放映时间") || line.contains("开场时间")) {
                parseDepartureDate(line)?.let { return it }
            }
        }

        val nonSaleText = nonSaleLines.joinToString("\n")
        parseDepartureDate(nonSaleText)?.let { return it }

        val showHM = nonSaleLines.firstOrNull {
            it.contains("时间") || it.contains("开场") || it.contains("放映")
        }?.let { firstMatch(it, """(?<!\d)((?:[01]?\d|2[0-3]):[0-5]\d)(?!\d)""", group = 1) }
            ?: firstMatch(nonSaleText, """(?<!\d)((?:[01]?\d|2[0-3]):[0-5]\d)(?!\d)""", group = 1)

        parseMovieSplitDateTime(nonSaleText, showHM)?.let { return it }

        val fullText = scopeLines.joinToString("\n")
        if (showHM != null) {
            parseMovieSplitDateTime(fullText, showHM)?.let { return it }

            val hmParts = showHM.split(":").mapNotNull { it.toIntOrNull() }
            if (hmParts.size == 2) {
                data class OccludedDate(val year: Int, val month: Int, val day: Int, val fromNonSale: Boolean)
                val occluded = mutableListOf<OccludedDate>()
                val occRegex = Regex("""(?<!\d)\d?(\d{2})[-/.](\d{1,2})[-/.](\d{1,2})(?!\d)""")
                for (line in scopeLines) {
                    val isNonSale = !isSaleOrMetaTimeLine(line)
                    for (m in occRegex.findAll(line)) {
                        val yy = m.groupValues[1].toIntOrNull() ?: continue
                        val mm = m.groupValues[2].toIntOrNull() ?: continue
                        val dd = m.groupValues[3].toIntOrNull() ?: continue
                        if (yy in 8..35 && mm in 1..12 && dd in 1..31) {
                            occluded.add(OccludedDate(2000 + yy, mm, dd, isNonSale))
                        }
                    }
                }
                val compactCode = ticketCode?.replace(" ", "")
                val chosen = occluded.firstOrNull { cand ->
                    compactCode != null && compactCode.contains(String.format(Locale.US, "%02d%02d%02d", cand.year % 100, cand.month, cand.day))
                } ?: occluded.firstOrNull { it.fromNonSale } ?: occluded.firstOrNull()

                if (chosen != null) {
                    return toEpochMillis(chosen.year, chosen.month, chosen.day, hmParts[0], hmParts[1])
                }
            }
        }

        return null
    }

    private fun extractMovieSeats(lines: List<String>): List<String> {
        val normalizedLines = lines.toMutableList()
        for (idx in 0 until maxOf(0, normalizedLines.size - 1)) {
            val current = normalizedLines[idx]
            val next = normalizedLines[idx + 1]
            if (firstMatch(current, """\d{1,2}\s*排\s*\d{1,2}$""") != null &&
                (next.startsWith("座") || next.startsWith("号"))
            ) {
                normalizedLines[idx] = current + "座"
                normalizedLines[idx + 1] = next.drop(1)
            } else if (firstMatch(current, """(?<!\d)\d{1,2}$""") != null) {
                val orphan = firstMatch(next, """(?<!\d)排\s*(\d{1,2})\s*[座号]""", group = 1)
                if (orphan != null) {
                    normalizedLines[idx] = "${current}排${orphan}座"
                    normalizedLines[idx + 1] = next.replace(Regex("""(?<!\d)排\s*\d{1,2}\s*[座号]"""), "")
                }
            }
        }

        val joined = normalizedLines.joinToString(" ")
        val seatRegex = Regex("""(\d{1,2})\s*排\s*(\d{1,2})\s*[座号]""")
        val results = mutableListOf<String>()
        for (m in seatRegex.findAll(joined).take(4)) {
            val row = m.groupValues[1].toIntOrNull() ?: continue
            val col = m.groupValues[2].toIntOrNull() ?: continue
            if (row in 1..40 && col in 1..60) {
                val formatted = String.format(Locale.US, "%02d排%02d座", row, col)
                if (!results.contains(formatted)) results.add(formatted)
            }
        }
        return results
    }

    private fun cleanMovieTitle(raw: String): String {
        return raw.trim()
            .replace(
                Regex("""\s*[(\[（【](?:[^)）\]】]*(?:IMAX|CINITY|2D|3D|杜比|原版|国语|英语|日语|粤语|修复)[^)）\]】]*)[)\]）】]""", RegexOption.IGNORE_CASE),
                ""
            )
            .trim()
    }

    private fun parseMovieSplitDateTime(text: String, preferredHM: String?): Long? {
        val today = LocalDate.now(zone)
        var year = today.year
        var month = today.monthValue
        var day = today.dayOfMonth
        var hasDate = false

        val ymd = firstMatch(text, """(20\d{2})[年\-/.](\d{1,2})[月\-/.](\d{1,2})""")
        val md = firstMatch(text, """(\d{1,2})\s*月\s*(\d{1,2})\s*日?""")
        when {
            ymd != null -> {
                val nums = Regex("""\d+""").findAll(ymd).mapNotNull { it.value.toIntOrNull() }.toList()
                if (nums.size == 3 && nums[1] in 1..12 && nums[2] in 1..31) {
                    year = nums[0]; month = nums[1]; day = nums[2]; hasDate = true
                }
            }
            md != null -> {
                val nums = Regex("""\d+""").findAll(md).mapNotNull { it.value.toIntOrNull() }.toList()
                if (nums.size == 2 && nums[0] in 1..12 && nums[1] in 1..31) {
                    month = nums[0]; day = nums[1]; hasDate = true
                }
            }
            text.contains("今天") || text.contains("今日") -> hasDate = true
            text.contains("明天") || text.contains("明日") -> {
                val tmr = today.plusDays(1)
                year = tmr.year; month = tmr.monthValue; day = tmr.dayOfMonth; hasDate = true
            }
        }

        val hm = preferredHM ?: firstMatch(text, """(?<!\d)(\d{1,2}:\d{2})(?!\d)""", group = 1) ?: return null
        val parts = hm.split(":").mapNotNull { it.toIntOrNull() }
        if (parts.size != 2 || parts[0] >= 24 || parts[1] >= 60 || !hasDate) return null
        return toEpochMillis(year, month, day, parts[0], parts[1])
    }

    private fun extractPassengerName(text: String): String? {
        val patterns = listOf(
            Regex("""(?:乘车人|旅客|姓名)\s*[:：]?\s*([\u4e00-\u9fa5]{2,4})"""),
            Regex("""\d{4,10}\*{2,10}\d{2,4}\s*([\u4e00-\u9fa5]{2,4})"""),
            Regex("""([\u4e00-\u9fa5]{2,4})\s*[(（]?(?:成人票|学生票|儿童票|成人|学生)[)）]?""")
        )
        val stopWords = setOf(
            "限乘", "当日", "当次", "车次", "检票", "二等", "一等", "商务", "软卧", "硬卧",
            "硬座", "软座", "无座", "成人", "学生", "儿童", "仅作", "个人", "纪念", "收藏",
            "凭证", "报销", "车票", "车站", "新空", "空调", "动车", "高铁", "开车", "到达",
            "出发", "订单", "票价", "检票口", "乘车人", "旅客", "姓名"
        )
        for (regex in patterns) {
            for (m in regex.findAll(text)) {
                val cand = m.groupValues[1].trim()
                if (cand.length in 2..4 && !stopWords.contains(cand)) return cand
            }
        }

        val lines = text.lines().map { it.trim() }
        for (idx in 0 until maxOf(0, lines.size - 1)) {
            if (lines[idx].contains("乘车人") || lines[idx].contains("旅客") || lines[idx].contains("姓名")) {
                val cand = firstMatch(lines[idx + 1], """^([\u4e00-\u9fa5]{2,4})$""", group = 1)
                if (cand != null && !stopWords.contains(cand)) return cand
            }
        }
        return null
    }

    private fun cleanStationName(raw: String): String =
        raw.replace(" ", "").replace("站", "").replace("售", "").trim()

    private fun extractChineseStation(segment: String): String? {
        val onlyChinese = segment.filter { it.code in 0x4E00..0x9FFF }
        val cleaned = cleanStationName(onlyChinese)
        return cleaned.takeIf { it.length in 2..6 }
    }

    private fun parseDepartureDate(text: String): Long? {
        val currentYear = LocalDate.now(zone).year
        val compact = text.replace(" ", "")

        val fullRegex = Regex("""(20\d{2})[年\-/.](\d{1,2})[月\-/.](\d{1,2})日?(?:[(（]?(?:周|星期)[一二三四五六日天][)）]?)?(\d{1,2}):(\d{2})""")
        fullRegex.find(compact)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return@let
            val mo = m.groupValues[2].toIntOrNull() ?: return@let
            val d = m.groupValues[3].toIntOrNull() ?: return@let
            val h = m.groupValues[4].toIntOrNull() ?: return@let
            val mi = m.groupValues[5].toIntOrNull() ?: return@let
            return toEpochMillis(y, mo, d, h, mi)
        }

        val shortRegex = Regex("""(\d{1,2})月(\d{1,2})日(?:[(（]?(?:周|星期)[一二三四五六日天][)）]?)?(\d{1,2}):(\d{2})""")
        shortRegex.find(compact)?.let { m ->
            val mo = m.groupValues[1].toIntOrNull() ?: return@let
            val d = m.groupValues[2].toIntOrNull() ?: return@let
            val h = m.groupValues[3].toIntOrNull() ?: return@let
            val mi = m.groupValues[4].toIntOrNull() ?: return@let
            return toEpochMillis(currentYear, mo, d, h, mi)
        }
        return null
    }

    private fun parseArrivalTime(text: String, baseMillis: Long): Long? {
        Regex("""历时\s*(\d{1,2})\s*小?时\s*(\d{1,2})\s*分""").find(text)?.let { m ->
            val hours = m.groupValues[1].toIntOrNull() ?: return@let
            val mins = m.groupValues[2].toIntOrNull() ?: return@let
            return baseMillis + (hours * 60L + mins) * 60_000L
        }
        firstMatch(text, """历时\s*(\d{1,3})\s*分""", group = 1)?.toIntOrNull()?.let { mins ->
            return baseMillis + mins * 60_000L
        }
        return null
    }

    private fun extractTimeStationPairs(lines: List<String>): List<Pair<String, String>> {
        val stopIdx = lines.indexOfFirst {
            it.contains("美好旅途") || it.contains("订酒店") || it.contains("更多服务")
        }.let { if (it < 0) lines.size else it }
        val scope = lines.take(stopIdx)
        val badWords = setOf(
            "订单详情", "订单号", "复制", "下单时间", "经停站", "发车时间", "变更到站",
            "改签", "退票", "成人票", "学生票", "儿童票", "长者优惠", "退改说明", "过道",
            "车票当日当次有效", "限乘当日当次车", "已出站"
        )

        val pairs = mutableListOf<Pair<String, String>>()
        for (idx in scope.indices) {
            val line = scope[idx]
            val hm = firstMatch(line, """(?<!\d)(\d{1,2}:\d{2})(?!\d)""", group = 1) ?: continue
            if (idx == 0 && scope.size > 1 && scope[1].contains("订单详情")) continue

            val sameLine = firstMatch(line, """\d{1,2}:\d{2}\s*([\u4e00-\u9fa5]{2,6})\s*[〉>》]?""", group = 1)
            if (sameLine != null) {
                val s = cleanStationName(sameLine)
                if (s.length >= 2 && !badWords.contains(s)) {
                    pairs.add(hm to s)
                    continue
                }
            }
            if (idx + 1 < scope.size) {
                val nextStation = firstMatch(scope[idx + 1], """^([\u4e00-\u9fa5]{2,6})\s*[〉>》]?$""", group = 1)
                if (nextStation != null) {
                    val s = cleanStationName(nextStation)
                    if (s.length >= 2 && !badWords.contains(s)) {
                        pairs.add(hm to s)
                        continue
                    }
                }
            }
        }
        return pairs
    }

    private fun extractTicketHeaderLines(lines: List<String>): List<String> {
        val startIdx = lines.indexOfFirst { it.contains("订单详情") || it.contains("订单号") }.let { if (it < 0) 0 else it }
        val endIdx = (startIdx until lines.size).firstOrNull { idx ->
            val l = lines[idx]
            l.contains("发车时间") || l.contains("变更到站") || l.contains("成人票") || l.contains("学生票")
        } ?: minOf(lines.size, startIdx + 12)
        return if (startIdx < endIdx) lines.subList(startIdx, endIdx) else lines.take(10)
    }

    private fun parseSplitOrderDates(text: String, lines: List<String>): Pair<Long, Long?>? {
        val dateString = firstMatch(text, """发车时间\s*[: ]?\s*(20\d{2}[年\-/.]\d{1,2}[月\-/.]\d{1,2})""", group = 1)
            ?: lines.firstOrNull { !it.contains("下单时间") && !it.contains("活动日期") }
                ?.let { firstMatch(it, """(20\d{2}[年\-/.]\d{1,2}[月\-/.]\d{1,2})""", group = 1) }
            ?: return null

        val nums = Regex("""\d+""").findAll(dateString).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.size != 3) return null

        val timeStationPairs = extractTimeStationPairs(lines)
        val headerLines = extractTicketHeaderLines(lines)
        val headerTimes = if (timeStationPairs.size >= 2) {
            listOf(timeStationPairs[0].first, timeStationPairs[1].first)
        } else {
            val hmRegex = Regex("""(?<!\d)(\d{1,2}:\d{2})(?!\d)""")
            headerLines.flatMap { line -> hmRegex.findAll(line).map { it.groupValues[1] }.toList() }
        }

        var depHour = 0
        var depMin = 0
        var hasDep = false
        headerTimes.firstOrNull()?.let { firstHM ->
            val parts = firstHM.split(":").mapNotNull { it.toIntOrNull() }
            if (parts.size == 2 && parts[0] < 24 && parts[1] < 60) {
                depHour = parts[0]; depMin = parts[1]; hasDep = true
            }
        }
        val depMillis = toEpochMillis(nums[0], nums[1], nums[2], depHour, depMin) ?: return null

        var arrMillis: Long? = null
        if (headerTimes.size >= 2) {
            val parts = headerTimes[1].split(":").mapNotNull { it.toIntOrNull() }
            if (parts.size == 2 && parts[0] < 24 && parts[1] < 60) {
                val cand = toEpochMillis(nums[0], nums[1], nums[2], parts[0], parts[1])
                if (cand != null) {
                    arrMillis = if (cand < depMillis) cand + 86_400_000L else cand
                }
            }
        } else if (hasDep) {
            arrMillis = parseArrivalTime(text, depMillis)
        }

        return depMillis to arrMillis
    }

    private fun toEpochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long? = runCatching {
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()
    }.getOrNull()

    private fun firstMatch(text: String, pattern: String, group: Int = 0): String? {
        val regex = runCatching { Regex(pattern, RegexOption.IGNORE_CASE) }.getOrNull() ?: return null
        val match = regex.find(text) ?: return null
        return match.groupValues.getOrNull(group)
    }

    private fun formatInFours(input: String): String =
        input.chunked(4).joinToString("-")
}
