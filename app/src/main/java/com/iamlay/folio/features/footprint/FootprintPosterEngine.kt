package com.iamlay.folio.features.footprint

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.print.TicketPrintEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

enum class FootprintPosterTheme(val rawValue: String) {
    DARK_GALLERY("darkGallery"),
    VINTAGE_PAPER("vintagePaper"),
    RAILWAY_BLUE("railwayBlue"),
    BORDEAUX_ARCHIVE("bordeauxArchive"),
    TITIAN_CRAFT("titianCraft"),
    EBONY_SAGE("ebonySage");

    val displayName: String
        get() = when (this) {
            DARK_GALLERY -> L10n.tr("暗夜美术馆")
            VINTAGE_PAPER -> L10n.tr("复古手账纸")
            RAILWAY_BLUE -> L10n.tr("经典铁路蓝")
            BORDEAUX_ARCHIVE -> L10n.tr("波尔多典藏")
            TITIAN_CRAFT -> L10n.tr("提香手账")
            EBONY_SAGE -> L10n.tr("黑橡艾青")
        }

    val backgroundColors: List<Color>
        get() = when (this) {
            DARK_GALLERY -> listOf(Color(0.08f, 0.09f, 0.13f), Color(0.04f, 0.05f, 0.07f))
            VINTAGE_PAPER -> listOf(Color(0.96f, 0.94f, 0.89f), Color(0.91f, 0.88f, 0.82f))
            RAILWAY_BLUE -> listOf(Color(0.004f, 0.337f, 0.592f), Color(0.035f, 0.165f, 0.305f))
            BORDEAUX_ARCHIVE -> listOf(Color(0.290f, 0.004f, 0.039f), Color(0.145f, 0.012f, 0.027f))
            TITIAN_CRAFT -> listOf(Color(0.949f, 0.925f, 0.871f), Color(0.910f, 0.871f, 0.796f))
            EBONY_SAGE -> listOf(Color(0.125f, 0.184f, 0.224f), Color(0.071f, 0.106f, 0.133f))
        }

    val isLight: Boolean get() = this == VINTAGE_PAPER || this == TITIAN_CRAFT

    val primaryText: Color
        get() = when (this) {
            VINTAGE_PAPER -> Color(0.15f, 0.16f, 0.20f)
            TITIAN_CRAFT -> Color(0.125f, 0.184f, 0.224f)
            BORDEAUX_ARCHIVE -> Color(0.988f, 0.937f, 0.910f)
            RAILWAY_BLUE -> Color(0.976f, 0.945f, 0.894f)
            EBONY_SAGE -> Color(0.949f, 0.969f, 0.945f)
            DARK_GALLERY -> Color.White
        }

    val secondaryText: Color
        get() = when (this) {
            VINTAGE_PAPER -> Color(0.38f, 0.40f, 0.45f)
            TITIAN_CRAFT -> Color(0.125f, 0.184f, 0.224f, 0.64f)
            BORDEAUX_ARCHIVE -> Color(0.988f, 0.937f, 0.910f, 0.68f)
            RAILWAY_BLUE -> Color(0.965f, 0.894f, 0.784f, 0.76f)
            EBONY_SAGE -> Color(0.855f, 0.914f, 0.824f, 0.68f)
            DARK_GALLERY -> Color(1f, 1f, 1f, 0.62f)
        }

    val cardSurface: Color get() = if (isLight) Color(1f, 1f, 1f, 0.70f) else Color(1f, 1f, 1f, 0.08f)
    val cardBorder: Color get() = if (isLight) Color(0.125f, 0.184f, 0.224f, 0.10f) else Color(1f, 1f, 1f, 0.14f)

    val accentColor: Color
        get() = when (this) {
            DARK_GALLERY -> Color(0.48f, 0.78f, 1.0f)
            VINTAGE_PAPER -> Color(0.74f, 0.25f, 0.26f)
            RAILWAY_BLUE -> Color(0.965f, 0.894f, 0.784f)
            BORDEAUX_ARCHIVE -> Color(0.988f, 0.937f, 0.910f)
            TITIAN_CRAFT -> Color(0.690f, 0.357f, 0.141f)
            EBONY_SAGE -> Color(0.855f, 0.914f, 0.824f)
        }
}

enum class FootprintPosterLayout(val rawValue: String) {
    SUMMARY_POSTER("summaryPoster"),
    TICKET_STRIP("ticketStrip");

    val displayName: String
        get() = when (this) {
            SUMMARY_POSTER -> L10n.tr("年度收藏海报")
            TICKET_STRIP -> L10n.tr("票根收藏长图")
        }
}

object FootprintPosterEngine {
    suspend fun renderBitmap(
        stats: RailwayFootprintStats,
        theme: FootprintPosterTheme,
        layout: FootprintPosterLayout
    ): Bitmap = withContext(Dispatchers.Default) {
        val scale = 3f
        val widthPx = (390 * scale).roundToInt()
        val pad = 24f * scale
        val contentW = widthPx - pad * 2

        val displayedTrips = when (layout) {
            FootprintPosterLayout.SUMMARY_POSTER -> stats.trips.take(3)
            FootprintPosterLayout.TICKET_STRIP -> stats.trips.take(8)
        }
        val ticketH = contentW / 1.586f
        val cityRows = if (stats.citySummaries.isEmpty()) 0 else ((minOf(8, stats.citySummaries.size) + 3) / 4)

        var totalHeight = pad * 2 +
            96f * scale + // header
            72f * scale + // 4-metric strip
            (if (cityRows > 0) (36f + cityRows * 34f) * scale else 0f) +
            (if (displayedTrips.isNotEmpty()) 36f * scale + displayedTrips.size * (ticketH + 14f * scale) else 0f) +
            (if (stats.postmarks.isNotEmpty()) 128f * scale else 0f) +
            56f * scale // footer

        val heightPx = totalHeight.roundToInt()
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Background gradient
        val bgColors = theme.backgroundColors.map { it.toArgb() }.toIntArray()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), bgColors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), bgPaint)

        val primaryArgb = theme.primaryText.toArgb()
        val secondaryArgb = theme.secondaryText.toArgb()
        val accentArgb = theme.accentColor.toArgb()
        val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.cardSurface.toArgb() }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = theme.cardBorder.toArgb()
            strokeWidth = 0.8f * scale
        }

        var y = pad

        // Header
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb; textSize = 10f * scale; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.16f
        }
        canvas.drawText("FOLIOT ARCHIVE", pad, y + 12f * scale, tagPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb; textSize = 25f * scale; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(stats.scopeTitle, pad, y + 44f * scale, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondaryArgb; textSize = 12f * scale }
        canvas.drawText(L10n.tr("每一张蓝色票根，都是一段抵达的坐标"), pad, y + 66f * scale, subPaint)

        val tripsTag = Paint(tagPaint).apply { textAlign = Paint.Align.RIGHT; color = secondaryArgb }
        canvas.drawText("${stats.tripCount} TRIPS", widthPx - pad, y + 40f * scale, tripsTag)
        y += 88f * scale

        // 4-Metric Strip
        val metrics = listOf(
            L10n.tr("收藏车票") to "${stats.tripCount}",
            L10n.tr("打卡城市") to "${stats.cityCount}",
            L10n.tr("纪念邮戳") to "${stats.postmarkCount}",
            L10n.tr("累计票面") to stats.formattedTotalSpend
        )
        val gap = 10f * scale
        val cellW = (contentW - gap * 3) / 4f
        val cellH = 58f * scale
        val mLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondaryArgb; textSize = 10f * scale }
        val mValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryArgb; textSize = 16.5f * scale; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        metrics.forEachIndexed { idx, (label, value) ->
            val left = pad + idx * (cellW + gap)
            val rect = RectF(left, y, left + cellW, y + cellH)
            canvas.drawRoundRect(rect, 14f * scale, 14f * scale, surfacePaint)
            canvas.drawRoundRect(rect, 14f * scale, 14f * scale, borderPaint)
            canvas.drawText(label, left + 10f * scale, y + 20f * scale, mLabelPaint)
            canvas.drawText(value, left + 10f * scale, y + 44f * scale, mValPaint)
        }
        y += cellH + 18f * scale

        // Cities
        if (stats.citySummaries.isNotEmpty()) {
            canvas.drawText(L10n.tr("足迹城市"), pad, y + 12f * scale, mLabelPaint)
            y += 22f * scale
            val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryArgb; textSize = 11f * scale; typeface = Typeface.DEFAULT_BOLD
            }
            var cx = pad
            var cy = y
            val chipH = 26f * scale
            for (city in stats.citySummaries.take(8)) {
                val label = "${city.city} ×${city.visitCount}"
                val cw = chipPaint.measureText(label) + 20f * scale
                if (cx + cw > widthPx - pad && cx > pad) {
                    cx = pad
                    cy += chipH + 8f * scale
                }
                val r = RectF(cx, cy, cx + cw, cy + chipH)
                canvas.drawRoundRect(r, chipH / 2f, chipH / 2f, surfacePaint)
                canvas.drawRoundRect(r, chipH / 2f, chipH / 2f, borderPaint)
                canvas.drawText(label, cx + 10f * scale, cy + 17.5f * scale, chipPaint)
                cx += cw + 8f * scale
            }
            y = cy + chipH + 18f * scale
        }

        // Tickets showcase
        if (displayedTrips.isNotEmpty()) {
            val sectionTitle = if (layout == FootprintPosterLayout.SUMMARY_POSTER) {
                L10n.tr("精选票根")
            } else {
                L10n.fmt("票根陈列（共 %d 张）", stats.tripCount)
            }
            canvas.drawText(sectionTitle, pad, y + 12f * scale, mLabelPaint)
            y += 22f * scale

            for (trip in displayedTrips) {
                val tBmp = TicketPrintEngine.renderTrainTicketBitmap(
                    card = trip.card,
                    payload = trip.payload,
                    widthPx = contentW.roundToInt(),
                    heightPx = ticketH.roundToInt()
                )
                canvas.drawBitmap(tBmp, Rect(0, 0, tBmp.width, tBmp.height), RectF(pad, y, pad + contentW, y + ticketH), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                tBmp.recycle()
                y += ticketH + 12f * scale
            }
            y += 8f * scale
        }

        // Postmarks row
        if (stats.postmarks.isNotEmpty()) {
            val boxH = 110f * scale
            val box = RectF(pad, y, widthPx - pad, y + boxH)
            canvas.drawRoundRect(box, 16f * scale, 16f * scale, surfacePaint)
            canvas.drawRoundRect(box, 16f * scale, 16f * scale, borderPaint)
            canvas.drawText(L10n.tr("已收集到达纪念邮戳"), pad + 14f * scale, y + 22f * scale, mLabelPaint)

            val stamps = stats.postmarks.take(4)
            stamps.forEachIndexed { idx, stamp ->
                val sx = pad + 48f * scale + idx * 80f * scale
                val sy = y + 66f * scale
                TicketPrintEngine.drawPostmarkCanvas(
                    canvas = canvas,
                    cx = sx,
                    cy = sy,
                    radius = 30f * scale,
                    station = stamp.station,
                    date = stamp.latestDateText,
                    color = stamp.inkStyle.color.toArgb(),
                    tiltDegrees = stamp.tiltDegrees
                )
            }
            y += boxH + 18f * scale
        }

        // Footer
        val f1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryArgb; textSize = 11f * scale; typeface = Typeface.DEFAULT_BOLD }
        val f2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondaryArgb; textSize = 9.5f * scale }
        val fDate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = secondaryArgb; textSize = 10f * scale; typeface = Typeface.MONOSPACE; textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Foliot · 电子票卡与数字藏品夹", pad, y + 14f * scale, f1)
        canvas.drawText("仅作个人纪念 · 非乘车/报销凭证", pad, y + 30f * scale, f2)
        canvas.drawText(TicketDateFormatters.postmarkDate(System.currentTimeMillis()), widthPx - pad, y + 22f * scale, fDate)

        bmp
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "Foliot-Footprint-${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Foliot")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("无法创建相册图片条目")

            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IllegalStateException("海报图片编码失败，请重试。")
                }
            } ?: throw IllegalStateException("无法写入系统相册")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        }
    }

    fun sharePoster(context: Context, bitmap: Bitmap, title: String) {
        runCatching {
            val dir = File(context.cacheDir, "posters").apply { mkdirs() }
            val outFile = File(dir, "Foliot-Poster-${System.currentTimeMillis()}.png")
            outFile.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }
    }
}
