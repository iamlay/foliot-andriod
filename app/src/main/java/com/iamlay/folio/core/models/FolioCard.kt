package com.iamlay.folio.core.models

import android.icu.text.Transliterator
import android.os.Build
import androidx.compose.ui.graphics.Color
import com.iamlay.folio.core.localization.L10n
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.floor
import kotlin.math.max

@Serializable
enum class CardCategory(val rawValue: String) {
    @SerialName("giftCard")
    GIFT_CARD("giftCard"),
    @SerialName("trainTicket")
    TRAIN_TICKET("trainTicket"),
    @SerialName("movieTicket")
    MOVIE_TICKET("movieTicket");

    val displayName: String
        get() = when (this) {
            GIFT_CARD -> L10n.tr("礼品卡")
            TRAIN_TICKET -> L10n.tr("火车票")
            MOVIE_TICKET -> L10n.tr("电影票")
        }

    companion object {
        fun fromRaw(raw: String?): CardCategory? = entries.firstOrNull { it.rawValue == raw }
    }
}

@Serializable
enum class CardStatus(val rawValue: String) {
    @SerialName("active")
    ACTIVE("active"),
    @SerialName("used")
    USED("used"),
    @SerialName("expired")
    EXPIRED("expired"),
    @SerialName("archived")
    ARCHIVED("archived");

    val displayName: String
        get() = when (this) {
            ACTIVE -> L10n.tr("待使用")
            USED -> L10n.tr("已使用")
            EXPIRED -> L10n.tr("已过期")
            ARCHIVED -> L10n.tr("已归档")
        }

    val stampText: String
        get() = when (this) {
            ACTIVE -> "ACTIVE"
            USED -> "REDEEMED"
            EXPIRED -> "EXPIRED"
            ARCHIVED -> "ARCHIVED"
        }

    companion object {
        fun fromRaw(raw: String?): CardStatus? = entries.firstOrNull { it.rawValue == raw }
    }
}

@Serializable
enum class CardTheme(val rawValue: String) {
    @SerialName("graphiteGlass") GRAPHITE_GLASS("graphiteGlass"),
    @SerialName("auroraMist") AURORA_MIST("auroraMist"),
    @SerialName("solarRose") SOLAR_ROSE("solarRose"),
    @SerialName("midnightTitanium") MIDNIGHT_TITANIUM("midnightTitanium"),
    @SerialName("bordeauxVelvet") BORDEAUX_VELVET("bordeauxVelvet"),
    @SerialName("titianLeather") TITIAN_LEATHER("titianLeather"),
    @SerialName("capriRailway") CAPRI_RAILWAY("capriRailway"),
    @SerialName("ebonySage") EBONY_SAGE("ebonySage"),
    @SerialName("railwayBlue") RAILWAY_BLUE("railwayBlue"),
    @SerialName("railwaySunset") RAILWAY_SUNSET("railwaySunset"),
    @SerialName("cinemaThermal") CINEMA_THERMAL("cinemaThermal"),
    @SerialName("cinemaBoxOfficePink") CINEMA_BOX_OFFICE_PINK("cinemaBoxOfficePink"),
    @SerialName("cinemaAmber") CINEMA_AMBER("cinemaAmber"),
    @SerialName("cinemaIMAX") CINEMA_IMAX("cinemaIMAX"),
    @SerialName("cinemaFestival") CINEMA_FESTIVAL("cinemaFestival");

    val displayName: String
        get() = when (this) {
            GRAPHITE_GLASS -> L10n.tr("石墨暗影")
            AURORA_MIST -> L10n.tr("极光雾蓝")
            SOLAR_ROSE -> L10n.tr("玫瑰暗金")
            MIDNIGHT_TITANIUM -> L10n.tr("午夜钛灰")
            BORDEAUX_VELVET -> L10n.tr("波尔多丝绒")
            TITIAN_LEATHER -> L10n.tr("提香植鞣革")
            CAPRI_RAILWAY -> L10n.tr("卡布里深蓝")
            EBONY_SAGE -> L10n.tr("黑橡艾青")
            RAILWAY_BLUE -> L10n.tr("经典蓝票")
            RAILWAY_SUNSET -> L10n.tr("晚霞粉票")
            CINEMA_THERMAL -> L10n.tr("标准热敏白")
            CINEMA_BOX_OFFICE_PINK -> L10n.tr("影院粉纸")
            CINEMA_AMBER -> L10n.tr("复古胶片黄")
            CINEMA_IMAX -> L10n.tr("IMAX 激光蓝")
            CINEMA_FESTIVAL -> L10n.tr("首映红丝绒")
        }

    val gradientColors: List<Color>
        get() = when (this) {
            GRAPHITE_GLASS -> listOf(
                Color(0.16f, 0.18f, 0.22f),
                Color(0.08f, 0.09f, 0.12f)
            )
            AURORA_MIST -> listOf(
                Color(0.18f, 0.42f, 0.68f),
                Color(0.28f, 0.20f, 0.56f),
                Color(0.09f, 0.12f, 0.22f)
            )
            SOLAR_ROSE -> listOf(
                Color(0.78f, 0.34f, 0.46f),
                Color(0.42f, 0.20f, 0.44f),
                Color(0.16f, 0.12f, 0.22f)
            )
            MIDNIGHT_TITANIUM -> listOf(
                Color(0.24f, 0.26f, 0.30f),
                Color(0.12f, 0.13f, 0.16f),
                Color(0.06f, 0.07f, 0.09f)
            )
            BORDEAUX_VELVET -> listOf(
                Color(0.420f, 0.055f, 0.114f),
                Color(0.290f, 0.004f, 0.039f),
                Color(0.141f, 0.012f, 0.027f)
            )
            TITIAN_LEATHER -> listOf(
                Color(0.690f, 0.357f, 0.141f),
                Color(0.486f, 0.239f, 0.086f),
                Color(0.235f, 0.114f, 0.043f)
            )
            CAPRI_RAILWAY -> listOf(
                Color(0.051f, 0.404f, 0.675f),
                Color(0.004f, 0.337f, 0.592f),
                Color(0.027f, 0.161f, 0.278f)
            )
            EBONY_SAGE -> listOf(
                Color(0.196f, 0.286f, 0.341f),
                Color(0.125f, 0.184f, 0.224f),
                Color(0.075f, 0.110f, 0.133f)
            )
            RAILWAY_BLUE -> listOf(
                Color(0.66f, 0.82f, 0.94f),
                Color(0.78f, 0.89f, 0.97f),
                Color(0.58f, 0.76f, 0.90f)
            )
            RAILWAY_SUNSET -> listOf(
                Color(0.95f, 0.80f, 0.76f),
                Color(0.96f, 0.88f, 0.84f),
                Color(0.89f, 0.72f, 0.68f)
            )
            CINEMA_THERMAL -> listOf(
                Color(0.980f, 0.973f, 0.949f),
                Color(0.953f, 0.937f, 0.898f),
                Color(0.922f, 0.902f, 0.851f)
            )
            CINEMA_BOX_OFFICE_PINK -> listOf(
                Color(0.988f, 0.922f, 0.902f),
                Color(0.965f, 0.855f, 0.824f),
                Color(0.929f, 0.788f, 0.749f)
            )
            CINEMA_AMBER -> listOf(
                Color(0.961f, 0.902f, 0.765f),
                Color(0.929f, 0.843f, 0.651f),
                Color(0.886f, 0.773f, 0.533f)
            )
            CINEMA_IMAX -> listOf(
                Color(0.090f, 0.188f, 0.329f),
                Color(0.063f, 0.125f, 0.227f),
                Color(0.035f, 0.071f, 0.133f)
            )
            CINEMA_FESTIVAL -> listOf(
                Color(0.361f, 0.086f, 0.125f),
                Color(0.239f, 0.051f, 0.082f),
                Color(0.141f, 0.027f, 0.047f)
            )
        }

    val foregroundTint: Color
        get() = when (this) {
            BORDEAUX_VELVET -> Color(0.988f, 0.937f, 0.910f)
            TITIAN_LEATHER -> Color(0.949f, 0.925f, 0.871f)
            CAPRI_RAILWAY -> Color(0.965f, 0.894f, 0.784f)
            EBONY_SAGE -> Color(0.855f, 0.914f, 0.824f)
            CINEMA_IMAX -> Color(0.918f, 0.957f, 1.0f)
            CINEMA_FESTIVAL -> Color(0.973f, 0.902f, 0.761f)
            else -> Color.White
        }

    val isLightSurface: Boolean
        get() = when (this) {
            RAILWAY_BLUE, RAILWAY_SUNSET, CINEMA_THERMAL, CINEMA_BOX_OFFICE_PINK, CINEMA_AMBER -> true
            else -> false
        }

    companion object {
        fun fromRaw(raw: String?): CardTheme? = entries.firstOrNull { it.rawValue == raw }

        fun defaultFor(category: CardCategory): CardTheme = when (category) {
            CardCategory.GIFT_CARD -> AURORA_MIST
            CardCategory.TRAIN_TICKET -> RAILWAY_BLUE
            CardCategory.MOVIE_TICKET -> CINEMA_THERMAL
        }

        val giftThemes = listOf(
            AURORA_MIST, SOLAR_ROSE, GRAPHITE_GLASS, MIDNIGHT_TITANIUM,
            BORDEAUX_VELVET, TITIAN_LEATHER, CAPRI_RAILWAY, EBONY_SAGE
        )
        val ticketThemes = listOf(RAILWAY_BLUE, RAILWAY_SUNSET)
        val movieThemes = listOf(
            CINEMA_THERMAL, CINEMA_BOX_OFFICE_PINK, CINEMA_AMBER, CINEMA_IMAX, CINEMA_FESTIVAL
        )
    }
}

data class GiftCardCurrencyOption(
    val code: String,
    val symbol: String,
    val name: String,
    val defaultRegion: String
) {
    val displayLabel: String get() = "$code ($symbol) · $name"

    companion object {
        val all: List<GiftCardCurrencyOption> = listOf(
            GiftCardCurrencyOption("CNY", "¥", "人民币", "中国大陆"),
            GiftCardCurrencyOption("USD", "$", "美元", "United States"),
            GiftCardCurrencyOption("JPY", "¥", "日元", "Japan"),
            GiftCardCurrencyOption("HKD", "HK$", "港币", "中国香港"),
            GiftCardCurrencyOption("TWD", "NT$", "新台币", "中国台湾"),
            GiftCardCurrencyOption("GBP", "£", "英镑", "United Kingdom"),
            GiftCardCurrencyOption("EUR", "€", "欧元", "Europe"),
            GiftCardCurrencyOption("CAD", "CA$", "加元", "Canada"),
            GiftCardCurrencyOption("AUD", "A$", "澳元", "Australia"),
            GiftCardCurrencyOption("SGD", "S$", "新加坡元", "Singapore"),
            GiftCardCurrencyOption("KRW", "₩", "韩元", "South Korea"),
            GiftCardCurrencyOption("TRY", "₺", "土耳其里拉", "Türkiye"),
            GiftCardCurrencyOption("INR", "₹", "印度卢比", "India"),
            GiftCardCurrencyOption("MYR", "RM", "马来西亚林吉特", "Malaysia"),
            GiftCardCurrencyOption("THB", "฿", "泰铢", "Thailand")
        )

        fun symbol(code: String): String {
            val upper = code.uppercase(Locale.ROOT)
            return all.firstOrNull { it.code == upper }?.symbol ?: "$upper "
        }

        fun defaultCurrency(region: String): String? =
            all.firstOrNull { it.defaultRegion == region }?.code
    }
}

fun formatPlainNumber(value: Double): String {
    val bd = BigDecimal.valueOf(value).stripTrailingZeros()
    val plain = bd.toPlainString()
    return if (plain == "-0") "0" else plain
}

@Serializable
data class GiftCardPayload(
    val brandName: String,
    val amount: Double,
    val remainingAmount: Double,
    val currencyCode: String,
    val regionLabel: String,
    val redeemCode: String,
    val purchaseChannel: String,
    val purchaseDateEpochMillis: Long
) {
    val formattedAmount: String
        get() = "${GiftCardCurrencyOption.symbol(currencyCode)}${formatPlainNumber(amount)}"

    val formattedRemaining: String
        get() = "${GiftCardCurrencyOption.symbol(currencyCode)}${formatPlainNumber(remainingAmount)}"

    val maskedCode: String
        get() {
            val suffix = redeemCode.takeLast(4)
            return "•••• •••• •••• $suffix"
        }
}

@Serializable
data class TrainTicketPayload(
    val passengerName: String,
    val trainNumber: String,
    val departureStation: String,
    val departureCode: String,
    val arrivalStation: String,
    val arrivalCode: String,
    val departureTimeEpochMillis: Long,
    val arrivalTimeEpochMillis: Long,
    val carriage: String,
    val seatNumber: String,
    val seatClass: String,
    val gate: String,
    val price: Double,
    val orderNumber: String,
    val hasPostmark: Boolean = false
) {
    val formattedPrice: String
        get() = "¥${formatPlainNumber(price)}"

    val formattedTicketPrice: String
        get() = String.format(Locale.US, "￥%.2f元", price)

    val maskedPassenger: String
        get() = passengerName.firstOrNull()?.let { "$it**" } ?: ""

    val formattedDate: String
        get() = TicketDateFormatters.trainDate(departureTimeEpochMillis)

    val formattedTime: String
        get() = TicketDateFormatters.time(departureTimeEpochMillis)

    val formattedPostmarkDate: String
        get() = TicketDateFormatters.postmarkDate(departureTimeEpochMillis)

    val formattedTicketDateTime: String
        get() = TicketDateFormatters.ticketDateTime(departureTimeEpochMillis)
}

@Serializable
data class MovieTicketPayload(
    val movieTitle: String,
    val originalTitle: String = "",
    val cinemaName: String,
    val hallName: String,
    val seatLabel: String,
    val showtimeEpochMillis: Long,
    val formatLabel: String,
    val price: Double,
    val currencyCode: String = "CNY",
    val channel: String = "",
    val ticketCode: String = "",
    val hasWatchedStamp: Boolean = false,
    val isStubTorn: Boolean = false,
    val rating: Int = 0
) {
    val formattedPrice: String
        get() {
            val symbol = GiftCardCurrencyOption.symbol(currencyCode)
            return if (price == floor(price)) {
                "$symbol${price.toInt()}"
            } else {
                String.format(Locale.US, "%s%.2f", symbol, price)
            }
        }

    val formattedTicketPrice: String
        get() {
            val symbol = GiftCardCurrencyOption.symbol(currencyCode)
            return String.format(Locale.US, "%s%.2f", symbol, price)
        }

    val formattedDate: String
        get() = TicketDateFormatters.movieDate(showtimeEpochMillis)

    val formattedTime: String
        get() = TicketDateFormatters.time(showtimeEpochMillis)

    val formattedStampDate: String
        get() = TicketDateFormatters.postmarkDate(showtimeEpochMillis)

    val formattedMonthHeader: String
        get() = TicketDateFormatters.monthHeader(showtimeEpochMillis)

    val primaryFormatBadge: String
        get() {
            val first = formatLabel.split("·").firstOrNull()?.trim().orEmpty()
            return first.ifEmpty { "2D" }
        }

    val displaySerial: String
        get() {
            val cleaned = ticketCode.replace(" ", "").replace("-", "").uppercase(Locale.ROOT)
            return if (cleaned.length >= 6) {
                cleaned.take(7)
            } else {
                "F${TicketDateFormatters.serialDate(showtimeEpochMillis)}"
            }
        }
}

@Serializable
sealed class CardPayload {
    @Serializable
    @SerialName("giftCard")
    data class GiftCard(val value: GiftCardPayload) : CardPayload()

    @Serializable
    @SerialName("trainTicket")
    data class TrainTicket(val value: TrainTicketPayload) : CardPayload()

    @Serializable
    @SerialName("movieTicket")
    data class MovieTicket(val value: MovieTicketPayload) : CardPayload()
}

@Serializable
data class FolioCard(
    val id: String = UUID.randomUUID().toString(),
    val category: CardCategory,
    val title: String,
    val subtitle: String,
    val status: CardStatus,
    val theme: CardTheme,
    val issuedDateEpochMillis: Long,
    val redeemedDateEpochMillis: Long? = null,
    val isFavorite: Boolean = false,
    val notes: String = "",
    val payload: CardPayload,
    val deletedAtEpochMillis: Long? = null
) {
    val isSensitive: Boolean get() = category == CardCategory.GIFT_CARD

    val daysUntilPermanentDeletion: Int
        get() {
            val deleted = deletedAtEpochMillis ?: return 30
            val elapsedDays = ((System.currentTimeMillis() - deleted) / 86_400_000L).toInt()
            return max(0, 30 - elapsedDays)
        }
}

object TicketDateFormatters {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val trainDateFmt = DateTimeFormatter.ofPattern("yyyy年MM月dd日", Locale.CHINA)
    private val movieDateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val postmarkFmt = DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.US)
    private val ticketDateTimeFmt = DateTimeFormatter.ofPattern("yyyy年 MM月dd日 HH:mm", Locale.CHINA)
    private val serialDateFmt = DateTimeFormatter.ofPattern("yyMMdd", Locale.US)
    private val monthHeaderFmt = DateTimeFormatter.ofPattern("yyyy年MM月", Locale.CHINA)
    private val shortDateFmt = DateTimeFormatter.ofPattern("MM月dd日 HH:mm", Locale.CHINA)
    private val shortAbbrevFmt = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)
    private val backupFileFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
    private val backupDisplayFmt = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm", Locale.US)

    private fun zoned(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone)

    fun trainDate(millis: Long): String = zoned(millis).format(trainDateFmt)
    fun movieDate(millis: Long): String = zoned(millis).format(movieDateFmt)
    fun time(millis: Long): String = zoned(millis).format(timeFmt)
    fun postmarkDate(millis: Long): String = zoned(millis).format(postmarkFmt)
    fun ticketDateTime(millis: Long): String = "${zoned(millis).format(ticketDateTimeFmt)}开"
    fun serialDate(millis: Long): String = zoned(millis).format(serialDateFmt)
    fun monthHeader(millis: Long): String = zoned(millis).format(monthHeaderFmt)
    fun shortDate(millis: Long): String = zoned(millis).format(shortDateFmt)
    fun shortAbbrev(millis: Long): String = zoned(millis).format(shortAbbrevFmt)
    fun backupFileDate(millis: Long): String = zoned(millis).format(backupFileFmt)
    fun backupDisplay(millis: Long): String = zoned(millis).format(backupDisplayFmt)
    fun yearOf(millis: Long): Int = zoned(millis).year
}

object StationPinyinCache {
    private val cache = ConcurrentHashMap<String, String>()

    private val transliterator: Transliterator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { Transliterator.getInstance("Han-Latin; Latin-ASCII") }.getOrNull()
        } else {
            null
        }
    }

    private val commonStations = mapOf(
        "上海虹桥" to "ShangHaiHongQiao",
        "北京南" to "BeiJingNan",
        "北京西" to "BeiJingXi",
        "北京丰台" to "BeiJingFengTai",
        "北京朝阳" to "BeiJingChaoYang",
        "北京" to "BeiJing",
        "上海" to "ShangHai",
        "上海南" to "ShangHaiNan",
        "杭州东" to "HangZhouDong",
        "杭州" to "HangZhou",
        "南京南" to "NanJingNan",
        "南京" to "NanJing",
        "苏州" to "SuZhou",
        "苏州北" to "SuZhouBei",
        "广州南" to "GuangZhouNan",
        "深圳北" to "ShenZhenBei",
        "成都东" to "ChengDuDong",
        "重庆北" to "ChongQingBei",
        "武汉" to "WuHan",
        "汉口" to "HanKou",
        "西安北" to "XiAnBei",
        "郑州东" to "ZhengZhouDong",
        "长沙南" to "ChangShaNan",
        "天津" to "TianJin",
        "天津西" to "TianJinXi",
        "青岛" to "QingDao",
        "青岛北" to "QingDaoBei",
        "济南西" to "JiNanXi",
        "合肥南" to "HeFeiNan",
        "厦门北" to "XiaMenBei",
        "福州" to "FuZhou",
        "昆明南" to "KunMingNan",
        "大理" to "DaLi",
        "哈尔滨" to "HaErBin",
        "大连" to "DaLian",
        "沈阳北" to "ShenYangBei",
        "阳谷" to "YangGu",
        "聊城" to "LiaoCheng"
    )

    fun camelPinyin(chinese: String): String {
        if (chinese.isBlank()) return ""
        cache[chinese]?.let { return it }

        val known = commonStations[chinese]
        if (known != null) {
            cache[chinese] = known
            return known
        }

        val raw = transliterator?.transliterate(chinese) ?: chinese
        val parts = raw
            .replace("'", " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val result = parts.joinToString("") { part ->
            val clean = part.filter { it.isLetterOrDigit() }
            if (clean.isEmpty()) "" else clean.first().uppercaseChar() + clean.drop(1).lowercase(Locale.ROOT)
        }.ifEmpty { chinese }

        if (cache.size > 256) cache.clear()
        cache[chinese] = result
        return result
    }
}
