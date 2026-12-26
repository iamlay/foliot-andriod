package com.iamlay.folio.core.print

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.models.CardPayload
import com.iamlay.folio.core.models.CardTheme
import com.iamlay.folio.core.models.FolioCard
import com.iamlay.folio.core.models.MovieTicketPayload
import com.iamlay.folio.core.models.StationPinyinCache
import com.iamlay.folio.core.models.TrainTicketPayload
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class PrintLayoutMode(val rawValue: String) {
    SINGLE("single"),
    A4_GRID("a4Grid");

    val displayName: String
        get() = when (this) {
            SINGLE -> L10n.tr("单张 1:1")
            A4_GRID -> L10n.tr("A4 拼版 (最多8张/页)")
        }
}

data class PrintableTicketItem(
    val id: String,
    val card: FolioCard
)

object TicketPrintEngine {
    const val PT_PER_MM: Float = 72f / 25.4f
    const val CARD_WIDTH_MM: Float = 86f
    const val CARD_HEIGHT_MM: Float = 54f
    val CARD_WIDTH_PT: Float = CARD_WIDTH_MM * PT_PER_MM
    val CARD_HEIGHT_PT: Float = CARD_HEIGHT_MM * PT_PER_MM

    // Standard ISO A4 in PostScript points (210 x 297 mm)
    val A4_WIDTH_PT: Int = (210f * PT_PER_MM).roundToInt()
    val A4_HEIGHT_PT: Int = (297f * PT_PER_MM).roundToInt()

    /**
     * Generates a real multi-page ISO A4 PDF (single centered or 2x4 imposition grid)
     * at exact 86x54mm physical scale.
     */
    fun generatePDF(
        items: List<PrintableTicketItem>,
        mode: PrintLayoutMode,
        showCutGuides: Boolean
    ): ByteArray {
        val doc = PdfDocument()
        val renderedBitmaps = items.map { renderTicketBitmap(it.card, widthPx = 1290) }

        try {
            when (mode) {
                PrintLayoutMode.SINGLE -> {
                    items.forEachIndexed { index, item ->
                        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, index + 1).create()
                        val page = doc.startPage(pageInfo)
                        val canvas = page.canvas
                        canvas.drawColor(android.graphics.Color.WHITE)

                        drawPageHeader(canvas, "Foliot · 1:1 纪念票据打印（86 × 54 mm）")

                        val x = (A4_WIDTH_PT - CARD_WIDTH_PT) / 2f
                        val y = (A4_HEIGHT_PT - CARD_HEIGHT_PT) / 2f - 20f
                        val target = RectF(x, y, x + CARD_WIDTH_PT, y + CARD_HEIGHT_PT)

                        drawTicketOnPdf(canvas, renderedBitmaps[index], item.card.title, target, showCutGuides)
                        drawPageFooter(canvas, index + 1, items.size)
                        doc.finishPage(page)
                    }
                }
                PrintLayoutMode.A4_GRID -> {
                    val columns = 2
                    val rows = 4
                    val perPage = columns * rows
                    val totalPages = maxOf(1, ceil(items.size.toDouble() / perPage.toDouble()).toInt())

                    val hGap = 12f * PT_PER_MM
                    val vGap = 10f * PT_PER_MM
                    val totalW = columns * CARD_WIDTH_PT + (columns - 1) * hGap
                    val totalH = rows * CARD_HEIGHT_PT + (rows - 1) * vGap
                    val startX = (A4_WIDTH_PT - totalW) / 2f
                    val startY = (A4_HEIGHT_PT - totalH) / 2f

                    for (pageIndex in 0 until totalPages) {
                        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIndex + 1).create()
                        val page = doc.startPage(pageInfo)
                        val canvas = page.canvas
                        canvas.drawColor(android.graphics.Color.WHITE)

                        drawPageHeader(canvas, "Foliot · A4 省纸拼版打印（86 × 54 mm · 每页最多 8 张）")

                        val begin = pageIndex * perPage
                        val end = minOf(begin + perPage, items.size)
                        for (localIdx in 0 until (end - begin)) {
                            val globalIdx = begin + localIdx
                            val col = localIdx % columns
                            val row = localIdx / columns
                            val x = startX + col * (CARD_WIDTH_PT + hGap)
                            val y = startY + row * (CARD_HEIGHT_PT + vGap)
                            val target = RectF(x, y, x + CARD_WIDTH_PT, y + CARD_HEIGHT_PT)
                            drawTicketOnPdf(canvas, renderedBitmaps[globalIdx], items[globalIdx].card.title, target, showCutGuides)
                        }

                        drawPageFooter(canvas, pageIndex + 1, totalPages)
                        doc.finishPage(page)
                    }
                }
            }

            val baos = ByteArrayOutputStream()
            doc.writeTo(baos)
            return baos.toByteArray()
        } finally {
            doc.close()
            renderedBitmaps.forEach { it?.recycle() }
        }
    }

    fun writeTemporaryPDF(context: Context, data: ByteArray, fileName: String): File? = runCatching {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val sanitized = fileName.replace("/", "-").replace("\\", "-")
        val outFile = File(dir, "$sanitized.pdf")
        outFile.writeBytes(data)
        outFile
    }.getOrNull()

    fun sharePdf(context: Context, pdfFile: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun presentSystemPrint(context: Context, pdfData: ByteArray, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { it.write(pdfData) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    fun renderPdfPreviewPages(pdfFile: File, targetWidthPx: Int = 900): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val scale = targetWidthPx.toFloat() / page.width.toFloat()
                            val bmp = Bitmap.createBitmap(
                                targetWidthPx,
                                (page.height * scale).roundToInt(),
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bmp)
                        }
                    }
                }
            }
        }
        return bitmaps
    }

    private fun drawTicketOnPdf(
        canvas: Canvas,
        bitmap: Bitmap?,
        fallbackTitle: String,
        rect: RectF,
        showCutGuides: Boolean
    ) {
        canvas.save()
        if (bitmap != null) {
            val src = Rect(0, 0, bitmap.width, bitmap.height)
            canvas.drawBitmap(bitmap, src, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(235, 235, 235) }
            canvas.drawRoundRect(rect, 8f, 8f, fill)
            val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.DKGRAY
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText(fallbackTitle, rect.left + 12f, rect.centerY(), txt)
        }

        if (showCutGuides) {
            val dashed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = android.graphics.Color.argb(166, 115, 115, 115)
                strokeWidth = 0.6f
                pathEffect = DashPathEffect(floatArrayOf(3.5f, 2.5f), 0f)
            }
            canvas.drawRect(rect, dashed)

            val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = android.graphics.Color.argb(192, 64, 64, 64)
                strokeWidth = 0.75f
            }
            val offset = 2.5f
            val tickLen = 8.0f
            val corners = listOf(
                Triple(rect.left, rect.top, -1f to -1f),
                Triple(rect.right, rect.top, 1f to -1f),
                Triple(rect.left, rect.bottom, -1f to 1f),
                Triple(rect.right, rect.bottom, 1f to 1f)
            )
            for ((cx, cy, dir) in corners) {
                val (dx, dy) = dir
                canvas.drawLine(cx + dx * offset, cy, cx + dx * (offset + tickLen), cy, tickPaint)
                canvas.drawLine(cx, cy + dy * offset, cx, cy + dy * (offset + tickLen), tickPaint)
            }
        }
        canvas.restore()
    }

    private fun drawPageHeader(canvas: Canvas, title: String) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(115, 115, 115)
            textSize = 9f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title, A4_WIDTH_PT / 2f, 30f, paint)
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int, totalPages: Int) {
        val disclaimer = "请使用「实际大小 / 100% 缩放」打印以保证 86×54 mm 比例 · 仅用于个人纪念收藏，不作为乘车及报销凭证"
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(122, 122, 122)
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(disclaimer, A4_WIDTH_PT / 2f, A4_HEIGHT_PT - 24f, paint)

        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("$pageNumber / $totalPages", A4_WIDTH_PT - 28f, A4_HEIGHT_PT - 24f, paint)
    }

    /**
     * High-DPI programmatic Android Canvas ticket renderer (used both for crisp 300-DPI PDF printing
     * and Footprint Poster embedding).
     */
    fun renderTicketBitmap(card: FolioCard, widthPx: Int = 1080): Bitmap? {
        val heightPx = (widthPx * (CARD_HEIGHT_MM / CARD_WIDTH_MM)).roundToInt()
        return when (val payload = card.payload) {
            is CardPayload.TrainTicket -> renderTrainTicketBitmap(card, payload.value, widthPx, heightPx)
            is CardPayload.MovieTicket -> renderMovieTicketBitmap(card, payload.value, widthPx, heightPx)
            is CardPayload.GiftCard -> null
        }
    }

    fun renderTrainTicketBitmap(
        card: FolioCard,
        payload: TrainTicketPayload,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val s = w / 430f

        val cr = 16f * s
        val nr = 6f * s
        val midY = h * 0.44f
        val ticketPath = Path().apply {
            moveTo(cr, 0f)
            lineTo(w - cr, 0f)
            arcTo(RectF(w - 2 * cr, 0f, w, 2 * cr), -90f, 90f)
            lineTo(w, midY - nr)
            arcTo(RectF(w - nr, midY - nr, w + nr, midY + nr), -90f, -180f)
            lineTo(w, h - cr)
            arcTo(RectF(w - 2 * cr, h - 2 * cr, w, h), 0f, 90f)
            lineTo(cr, h)
            arcTo(RectF(0f, h - 2 * cr, 2 * cr, h), 90f, 90f)
            lineTo(0f, midY + nr)
            arcTo(RectF(-nr, midY - nr, nr, midY + nr), 90f, -180f)
            lineTo(0f, cr)
            arcTo(RectF(0f, 0f, 2 * cr, 2 * cr), 180f, 90f)
            close()
        }

        canvas.save()
        canvas.clipPath(ticketPath)

        val colors = card.theme.gradientColors.map { it.toArgb() }.toIntArray()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w, h, colors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val ink = if (card.theme == CardTheme.RAILWAY_SUNSET) android.graphics.Color.rgb(56, 41, 41) else android.graphics.Color.rgb(33, 41, 51)
        val serialRed = android.graphics.Color.argb(225, 184, 61, 71)
        val bandColor = if (card.theme == CardTheme.RAILWAY_SUNSET) android.graphics.Color.argb(108, 189, 143, 138) else android.graphics.Color.argb(108, 107, 158, 189)

        // Bottom decorative micro-band
        val bandTop = h - 38f * s
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bandColor }
        canvas.drawRect(0f, bandTop, w, bandTop + 12f * s, bandPaint)
        val microPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(150, 255, 255, 255)
            textSize = 6f * s
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("FOLIOT • MEMORABILIA • FOLIOT • MEMORABILIA • FOLIOT • MEMORABILIA • FOLIOT", 8f * s, bandTop + 8.5f * s, microPaint)

        val padX = 22f * s
        // Row 1: Serial & Issuing station
        val serialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = serialRed
            textSize = 15f * s
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val displaySerial = payload.orderNumber.trim().ifEmpty { "F000001" }.take(7)
        canvas.drawText(displaySerial, padX, 28f * s, serialPaint)

        val issuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 13f * s
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("${payload.departureStation} 售", w - padX, 28f * s, issuePaint)

        // Row 2: Stations + Pinyin + Train Number
        val stationPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 25f * s
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val pinyinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(190, android.graphics.Color.red(ink), android.graphics.Color.green(ink), android.graphics.Color.blue(ink))
            textSize = 11f * s
            textAlign = Paint.Align.CENTER
        }

        val leftX = padX + 58f * s
        val rightX = w - padX - 58f * s
        canvas.drawText(payload.departureStation, leftX, 68f * s, stationPaint)
        canvas.drawText(StationPinyinCache.camelPinyin(payload.departureStation), leftX, 84f * s, pinyinPaint)

        canvas.drawText(payload.arrivalStation, rightX, 68f * s, stationPaint)
        canvas.drawText(StationPinyinCache.camelPinyin(payload.arrivalStation), rightX, 84f * s, pinyinPaint)

        val trainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 17f * s
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${payload.trainNumber}次", w / 2f, 60f * s, trainPaint)
        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            strokeWidth = 2.2f * s
        }
        canvas.drawLine(w / 2f - 34f * s, 69f * s, w / 2f + 34f * s, 69f * s, arrowPaint)

        // Row 3: Date/time & Carriage/Seat
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 14f * s
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(payload.formattedTicketDateTime, padX, 118f * s, bodyPaint)
        val rightBody = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT; typeface = Typeface.SANS_SERIF }
        canvas.drawText("${payload.carriage}${payload.seatNumber}", w - padX, 118f * s, rightBody)

        // Row 4: Price & Seat Class
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 16f * s
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("${payload.formattedTicketPrice}  网", padX, 144f * s, pricePaint)
        canvas.drawText(payload.seatClass, w - padX, 144f * s, rightBody)

        // Row 5: Validity & Gate
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(200, android.graphics.Color.red(ink), android.graphics.Color.green(ink), android.graphics.Color.blue(ink))
            textSize = 11.5f * s
        }
        canvas.drawText("限乘当日当次车", padX, 166f * s, subPaint)
        if (payload.gate.isNotBlank() && payload.gate != "--") {
            val gatePaint = Paint(subPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText("检票口 ${payload.gate}", w - padX, 166f * s, gatePaint)
        }

        // Row 6: Masked Passenger
        canvas.drawText("${payload.maskedPassenger} · 纪念收藏", padX, bandTop - 10f * s, subPaint)

        // Row 7: Order number & Disclaimer below band
        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 11f * s
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(payload.orderNumber.ifEmpty { "FOLIOT-MEMO-${payload.trainNumber}" }, padX, h - 10f * s, footPaint)
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(160, android.graphics.Color.red(ink), android.graphics.Color.green(ink), android.graphics.Color.blue(ink))
            textSize = 8.5f * s
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("仅作个人纪念 · 非乘车/报销凭证", w - padX, h - 10f * s, discPaint)

        // Postmark stamp
        if (payload.hasPostmark) {
            drawPostmarkCanvas(
                canvas = canvas,
                cx = w * 0.74f,
                cy = h * 0.44f,
                radius = 36f * s,
                station = payload.arrivalStation,
                date = payload.formattedPostmarkDate,
                color = android.graphics.Color.argb(196, 184, 56, 61),
                tiltDegrees = -12f
            )
        }

        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = android.graphics.Color.argb(24, 0, 0, 0)
            strokeWidth = 1f * s
        }
        canvas.drawPath(ticketPath, borderPaint)
        return bmp
    }

    fun renderMovieTicketBitmap(
        card: FolioCard,
        payload: MovieTicketPayload,
        widthPx: Int,
        heightPx: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        val s = w / 430f

        val isDark = !card.theme.isLightSurface
        val ink = if (isDark) card.theme.foregroundTint.toArgb() else android.graphics.Color.rgb(26, 28, 33)
        val muted = android.graphics.Color.argb(150, android.graphics.Color.red(ink), android.graphics.Color.green(ink), android.graphics.Color.blue(ink))
        val accent = when (card.theme) {
            CardTheme.CINEMA_IMAX -> android.graphics.Color.rgb(92, 194, 255)
            CardTheme.CINEMA_FESTIVAL -> android.graphics.Color.rgb(240, 199, 115)
            else -> android.graphics.Color.rgb(186, 43, 41)
        }

        val cr = 14f * s
        val mainW = w * 0.73f
        val rect = RectF(0f, 0f, w, h)
        val clipPath = Path().apply { addRoundRect(rect, cr, cr, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(clipPath)

        val colors = card.theme.gradientColors.map { it.toArgb() }.toIntArray()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w, h, colors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(rect, bgPaint)

        // Top ribbon for light thermal themes
        if (card.theme == CardTheme.CINEMA_THERMAL || card.theme == CardTheme.CINEMA_BOX_OFFICE_PINK) {
            val ribbon = Paint().apply { color = android.graphics.Color.argb(42, android.graphics.Color.red(accent), android.graphics.Color.green(accent), android.graphics.Color.blue(accent)) }
            canvas.drawRect(0f, 0f, w, 5f * s, ribbon)
        }

        // Perforation seam
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = muted
            strokeWidth = 1.2f * s
            pathEffect = DashPathEffect(floatArrayOf(4f * s, 3.5f * s), 0f)
        }
        canvas.drawLine(mainW, 10f * s, mainW, h - 10f * s, dashPaint)

        val pad = 16f * s
        val cinemaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 12f * s
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("影  ${payload.cinemaName}", pad, 28f * s, cinemaPaint)

        val serialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 10.5f * s
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("NO.${payload.displaySerial}", mainW - 12f * s, 28f * s, serialPaint)
        canvas.drawLine(pad, 38f * s, mainW - 12f * s, 38f * s, dashPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 23f * s
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(payload.movieTitle, pad, 76f * s, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 10f * s
            typeface = Typeface.MONOSPACE
        }
        val subLine = if (payload.originalTitle.isNotEmpty()) {
            "${payload.originalTitle.uppercase()} · ${payload.formatLabel}"
        } else {
            payload.formatLabel
        }
        canvas.drawText(subLine, pad, 95f * s, subPaint)

        // Logistics grid
        val gridTop = 148f * s
        val solidLine = Paint().apply { color = muted; strokeWidth = 0.8f * s }
        canvas.drawLine(pad, gridTop, mainW - 12f * s, gridTop, solidLine)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 8f * s; typeface = Typeface.MONOSPACE }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 13.5f * s; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }

        canvas.drawText("HALL 影厅", pad, gridTop + 16f * s, labelPaint)
        canvas.drawText(payload.hallName, pad, gridTop + 34f * s, valPaint)

        canvas.drawText("SEAT 座位", pad + 110f * s, gridTop + 16f * s, labelPaint)
        val seatPaint = Paint(valPaint).apply { color = if (isDark) accent else ink; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        canvas.drawText(payload.seatLabel, pad + 110f * s, gridTop + 34f * s, seatPaint)

        val timeLbl = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        val timeVal = Paint(valPaint).apply { textAlign = Paint.Align.RIGHT; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        canvas.drawText("TIME", mainW - 12f * s, gridTop + 16f * s, timeLbl)
        canvas.drawText(payload.formattedTime, mainW - 12f * s, gridTop + 34f * s, timeVal)

        canvas.drawLine(pad, gridTop + 46f * s, mainW - 12f * s, gridTop + 46f * s, dashPaint)

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 11.5f * s; typeface = Typeface.MONOSPACE }
        canvas.drawText("${payload.formattedDate}  ${payload.channel}", pad, h - 16f * s, footerPaint)
        val priceRight = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        canvas.drawText("${payload.formattedTicketPrice} 网", mainW - 12f * s, h - 16f * s, priceRight)

        // Right Stub
        val stubCx = mainW + (w - mainW) / 2f
        val stubCenter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 8.5f * s; textAlign = Paint.Align.CENTER; typeface = Typeface.MONOSPACE }
        canvas.drawText("副券 STUB", stubCx, 26f * s, stubCenter)
        val stubSeat = Paint(valPaint).apply { textSize = 11f * s; textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        canvas.drawText(payload.seatLabel, stubCx, 44f * s, stubSeat)

        // Vertical barcode bars
        val seed = payload.ticketCode.ifEmpty { payload.movieTitle + payload.formattedDate }
        var hash = 2_166_136_261u
        for (ch in seed) {
            hash = (hash xor ch.code.toUInt()) * 16_777_619u
        }
        val barPaint = Paint().apply { color = ink; alpha = 215 }
        var by = 66f * s
        var idx = 0u
        while (by < h - 56f * s && idx < 42u) {
            hash = (hash xor (idx + 19u)) * 2_246_822_519u
            val bh = ((hash % 3u).toFloat() + 1f) * 1.8f * s
            val gap = (((hash shr 3) % 2u).toFloat() + 1f) * 1.6f * s
            canvas.drawRect(stubCx - 16f * s, by, stubCx + 16f * s, by + bh, barPaint)
            by += bh + gap
            idx++
        }

        canvas.drawText(payload.formattedTime, stubCx, h - 30f * s, stubSeat)
        canvas.drawText(if (payload.isStubTorn) "✓ 已检票" else "检票留存", stubCx, h - 14f * s, stubCenter)

        if (payload.hasWatchedStamp) {
            drawPostmarkCanvas(
                canvas = canvas,
                cx = mainW - 46f * s,
                cy = h * 0.56f,
                radius = 30f * s,
                station = "WATCHED",
                date = payload.formattedStampDate,
                color = accent,
                tiltDegrees = -14f,
                headerText = "已观影纪念"
            )
        }

        canvas.restore()
        return bmp
    }

    fun drawPostmarkCanvas(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        station: String,
        date: String,
        color: Int,
        tiltDegrees: Float,
        headerText: String = "到达纪念"
    ) {
        canvas.save()
        canvas.rotate(tiltDegrees, cx, cy)
        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = color
            strokeWidth = maxOf(2f, radius * 0.055f)
        }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = color
            alpha = 165
            strokeWidth = maxOf(1f, radius * 0.025f)
        }
        canvas.drawCircle(cx, cy, radius, outer)
        canvas.drawCircle(cx, cy, radius * 0.85f, inner)

        val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = radius * 0.21f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val stPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = radius * 0.31f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val dtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = radius * 0.19f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(headerText, cx, cy - radius * 0.28f, hdrPaint)
        canvas.drawText(station.take(7), cx, cy + radius * 0.10f, stPaint)
        canvas.drawText(date, cx, cy + radius * 0.42f, dtPaint)
        canvas.restore()
    }
}
