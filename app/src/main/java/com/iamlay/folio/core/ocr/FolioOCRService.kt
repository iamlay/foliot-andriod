package com.iamlay.folio.core.ocr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.iamlay.folio.core.localization.L10n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

sealed class FolioOCRException(message: String) : Exception(message) {
    class InvalidImage : FolioOCRException(L10n.tr("无法读取所选图片，请换一张清晰截图重试。"))
    class NoTextFound : FolioOCRException(L10n.tr("未在图片中识别到文字，请尝试更清晰或亮度更高的截图。"))
}

/**
 * 100% offline on-device OCR + Barcode scanner powered by Google ML Kit (Chinese + Latin).
 * Mirrors iOS FolioOCRService:
 * - Tiled overlapping recognition for tall phone screenshots (prevents header/footer downscaling loss)
 * - Barcode detection for cinema/ticket pickup codes
 * - Red-ink suppression recovery pass for physical Chinese paper cinema tickets
 */
object FolioOCRService {
    private val textRecognizer by lazy {
        TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
    }
    private val barcodeScanner by lazy {
        BarcodeScanning.getClient()
    }

    suspend fun recognizeText(imageBytes: ByteArray): String = withContext(Dispatchers.Default) {
        val bitmap = decodeScaledBitmap(imageBytes) ?: throw FolioOCRException.InvalidImage()

        // 1. Barcode detection
        val barcodeLine = runCatching {
            val barcodes = barcodeScanner.process(InputImage.fromBitmap(bitmap, 0)).await()
            val code = barcodes.mapNotNull { it.rawValue?.trim() }.firstOrNull { payload ->
                payload.length in 6..32 && !payload.lowercase(Locale.ROOT).startsWith("http")
            }
            code?.let { "取票条码: $it" }
        }.getOrNull()

        // 2. Tiled ML Kit text recognition
        var recognized = performTiledRecognition(bitmap)

        // 3. Supplemental red-ink suppression pass for physical red-template cinema paper tickets
        val supplemental = recoverPaperTicketSupplementalLines(bitmap, recognized)
        if (supplemental.isNotEmpty()) {
            recognized = "$recognized\n${supplemental.joinToString("\n")}"
        }

        if (barcodeLine != null && !recognized.contains(barcodeLine.removePrefix("取票条码: "))) {
            recognized = "$recognized\n$barcodeLine"
        }

        if (recognized.isBlank()) throw FolioOCRException.NoTextFound()
        recognized
    }

    private fun decodeScaledBitmap(bytes: ByteArray): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        val maxDim = max(opts.outWidth, opts.outHeight)
        var sample = 1
        while (maxDim / sample > 2600) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private suspend fun performTiledRecognition(bitmap: Bitmap): String {
        val w = bitmap.width
        val h = bitmap.height

        if (h.toDouble() > w.toDouble() * 1.45) {
            val topHeight = (h * 0.56).toInt().coerceIn(1, h)
            val bottomStart = (h * 0.44).toInt().coerceIn(0, h - 1)
            val bottomHeight = (h - bottomStart).coerceAtLeast(1)

            val topTile = Bitmap.createBitmap(bitmap, 0, 0, w, topHeight)
            val bottomTile = Bitmap.createBitmap(bitmap, 0, bottomStart, w, bottomHeight)
            val topLines = recognizeSingleTile(topTile)
            val bottomLines = recognizeSingleTile(bottomTile)
            topTile.recycle()
            bottomTile.recycle()

            val merged = mergeTileOverlap(topLines, bottomLines).joinToString("\n").trim()
            if (merged.isNotEmpty()) return merged
        }

        val lines = recognizeSingleTile(bitmap)
        val joined = lines.joinToString("\n").trim()
        if (joined.isEmpty()) throw FolioOCRException.NoTextFound()
        return joined
    }

    private data class NormToken(val box: RectF, val text: String)

    private suspend fun recognizeSingleTile(bitmap: Bitmap): List<String> {
        val tokens = recognizeTokens(bitmap)
        val sorted = tokens.sortedBy { it.box.centerY() }
        val rows = mutableListOf<MutableList<NormToken>>()
        for (item in sorted) {
            val lastRow = rows.lastOrNull()
            val ref = lastRow?.firstOrNull()
            if (lastRow != null && ref != null) {
                val adaptiveThreshold = max(0.006f, min(0.018f, min(item.box.height(), ref.box.height()) * 0.55f))
                if (abs(item.box.centerY() - ref.box.centerY()) <= adaptiveThreshold) {
                    lastRow.add(item)
                    continue
                }
            }
            rows.add(mutableListOf(item))
        }
        return rows.map { row ->
            row.sortedBy { it.box.left }.joinToString(" ") { it.text }
        }
    }

    private suspend fun recognizeTokens(bitmap: Bitmap): List<NormToken> {
        val result = textRecognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
        val w = max(1, bitmap.width).toFloat()
        val h = max(1, bitmap.height).toFloat()
        val tokens = mutableListOf<NormToken>()
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val text = line.text.trim()
                val rect = line.boundingBox
                if (text.isNotEmpty() && rect != null) {
                    tokens.add(
                        NormToken(
                            RectF(rect.left / w, rect.top / h, rect.right / w, rect.bottom / h),
                            text
                        )
                    )
                }
            }
        }
        return tokens
    }

    private fun mergeTileOverlap(topLines: List<String>, bottomLines: List<String>): List<String> {
        if (topLines.isEmpty() || bottomLines.isEmpty()) return topLines + bottomLines
        val maxOverlap = min(8, min(topLines.size, bottomLines.size))
        for (k in maxOverlap downTo 1) {
            if (topLines.takeLast(k) == bottomLines.take(k)) {
                return topLines + bottomLines.drop(k)
            }
        }
        val tailWindow = topLines.takeLast(4).toSet()
        var dropCount = 0
        for (line in bottomLines.take(4)) {
            if (tailWindow.contains(line)) dropCount++ else break
        }
        return topLines + bottomLines.drop(dropCount)
    }

    private suspend fun recoverPaperTicketSupplementalLines(bitmap: Bitmap, primaryText: String): List<String> {
        if (!shouldAttemptPaperTicketRecovery(primaryText)) return emptyList()
        val cleanedBitmap = makeRedInkSuppressedBitmap(bitmap) ?: return emptyList()
        val rawTokens = try {
            recognizeTokens(cleanedBitmap)
        } finally {
            cleanedBitmap.recycle()
        }
        val tokens = filterEdgeSlivers(rawTokens)
        if (tokens.isEmpty()) return emptyList()

        val hints = mutableListOf<String>()
        val normalizedPrimary = primaryText.replace("：", ":").replace("　", " ")

        extractBestShowtimeHint(tokens)?.let { (label, value) ->
            if (!normalizedPrimary.contains(value)) {
                hints.add("$label: $value")
            }
        }

        val joinedCleaned = tokens.joinToString("\n") { it.text }
        if (firstMatch(normalizedPrimary, """\d{1,2}\s*排\s*\d{1,2}\s*[座号]""") == null) {
            firstMatch(joinedCleaned, """\d{1,2}\s*排\s*\d{1,2}\s*[座号]""")?.let { hints.add("座号: $it") }
        }
        if (firstMatch(normalizedPrimary, """(?:\d{1,2}|[一二三四五六七八九十两]{1,3})\s*号?[^\s\n]{0,8}厅""") == null) {
            firstMatch(joinedCleaned, """(?:\d{1,2}|[一二三四五六七八九十两]{1,3})\s*号?[^\s\n]{0,8}厅""")?.let { hints.add("影厅: $it") }
        }
        if (firstMatch(normalizedPrimary, """(?:票号|取票码|取票条码|序列号)[ \t]*[:：]?[ \t]*[A-Z0-9]{6,24}""") == null) {
            firstMatch(joinedCleaned, """(?m)^(\d{12,20})$""", group = 1)?.let { hints.add("票号: $it") }
        }

        return hints
    }

    private fun shouldAttemptPaperTicketRecovery(primaryText: String): Boolean {
        val normalized = primaryText.replace("：", ":").replace("　", " ")
        val digitalOnlyMarkers = listOf(
            "票根纪念册", "评价影片", "电子纪念票", "实付款", "已放映", "待放映",
            "订单详情", "经停站", "历时", "发车时间"
        )
        if (digitalOnlyMarkers.any { normalized.contains(it) }) return false

        val paperTicketCues = listOf(
            "片名", "座号", "票类", "售票时间", "售票时", "出票时间",
            "工号", "KIOSK", "对号入座", "影票联", "副券", "手续费", "服务费", "票号"
        )
        val hasPaperCue = paperTicketCues.any { normalized.contains(it, ignoreCase = true) }
        val hasMovieCue = normalized.contains("影城") || normalized.contains("影院") ||
            normalized.contains("电影院") || normalized.contains("影厅") ||
            firstMatch(normalized, """\d{1,2}\s*排\s*\d{1,2}\s*[座号]""") != null ||
            firstMatch(normalized, """(?:\d{1,2}|[一二三四五六七八九十两]{1,3})\s*号?[^\n]{0,8}厅""") != null

        if (!hasPaperCue && !hasMovieCue) return false

        val nonSaleText = normalized.lines()
            .filterNot { it.contains("售票") || it.contains("出票") || it.contains("打印时间") || it.contains("下单时间") }
            .joinToString("\n")

        val hasCleanFullDateTime = firstMatch(nonSaleText, """20\d{2}[年\-/.]\d{1,2}[月\-/.]\d{1,2}日?\s*\d{1,2}:\d{2}""") != null
        val hasCleanYMD = firstMatch(nonSaleText, """20\d{2}[年\-/.]\d{1,2}[月\-/.]\d{1,2}""") != null
        val hasGarbledDate = firstMatch(normalized, """(?<!\d)(?!20\d{2})\d{1,3}[-/.]\d{2}[-/.]\d{2}(?!\d)""") != null
        return !hasCleanFullDateTime || !hasCleanYMD || hasGarbledDate
    }

    private fun makeRedInkSuppressedBitmap(source: Bitmap): Bitmap? {
        val origW = source.width
        val origH = source.height
        if (origW <= 0 || origH <= 0) return null

        val maxDim = 1800f
        val scale = min(1f, maxDim / max(origW, origH).toFloat())
        val w = max(1, (origW * scale).roundToInt())
        val h = max(1, (origH * scale).roundToInt())

        val scaled = if (w != origW || h != origH) {
            Bitmap.createScaledBitmap(source, w, h, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)

        var redCount = 0
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val redExcess = r - max(g, b)
            val v: Int = if (redExcess >= 24 && r >= 80) {
                redCount++
                min(255, max(235, r + 50))
            } else {
                val lum = (r * 30 + g * 59 + b * 11) / 100
                if (lum < 130) {
                    max(0, (lum - 20) * 255 / 150)
                } else {
                    min(255, 225 + (lum - 130) * 30 / 125)
                }
            }
            pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }

        val redRatio = redCount.toDouble() / (w * h).toDouble()
        if (redRatio < 0.012) {
            scaled.recycle()
            return null
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        scaled.recycle()
        return out
    }

    private fun filterEdgeSlivers(tokens: List<NormToken>): List<NormToken> {
        val centralCount = tokens.count { it.box.left >= 0.12f && it.box.right <= 0.88f }
        if (centralCount < 4) return tokens
        return tokens.filterNot { item ->
            val isRight = item.box.left >= 0.89f && item.box.right >= 0.96f && item.text.length <= 4
            val isLeft = item.box.right <= 0.11f && item.box.left <= 0.04f && item.text.length <= 4
            isRight || isLeft
        }
    }

    private fun extractBestShowtimeHint(tokens: List<NormToken>): Pair<String, String>? {
        data class DateToken(val box: RectF, val y: Int, val m: Int, val d: Int) {
            val formatted get() = String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
        }
        data class TimeToken(val box: RectF, val h: Int, val min: Int) {
            val formatted get() = String.format(Locale.US, "%02d:%02d", h, min)
        }
        data class PairCandidate(val dateStr: String, val timeStr: String, val midY: Float, val epochMillis: Long)

        val zone = ZoneId.systemDefault()
        val dateTokens = mutableListOf<DateToken>()
        val timeTokens = mutableListOf<TimeToken>()
        val pairs = mutableListOf<PairCandidate>()

        for (item in tokens) {
            val norm = item.text.replace("：", ":")
            var foundDate: DateToken? = null
            var foundTime: TimeToken? = null

            firstMatch(norm, """(?<!\d)(20\d{2})[-/.](\d{1,2})[-/.](\d{1,2})(?!\d)""")?.let { ymd ->
                val nums = Regex("""\d+""").findAll(ymd).mapNotNull { it.value.toIntOrNull() }.toList()
                if (nums.size == 3 && nums[1] in 1..12 && nums[2] in 1..31) {
                    foundDate = DateToken(item.box, nums[0], nums[1], nums[2])
                }
            }
            firstMatch(norm, """(?<!\d)([01]?\d|2[0-3]):([0-5]\d)(?!\d)""")?.let { hm ->
                val nums = hm.split(":").mapNotNull { it.toIntOrNull() }
                if (nums.size == 2) {
                    foundTime = TimeToken(item.box, nums[0], nums[1])
                }
            }

            if (foundDate != null && foundTime != null) {
                runCatching {
                    LocalDateTime.of(foundDate!!.y, foundDate!!.m, foundDate!!.d, foundTime!!.h, foundTime!!.min)
                        .atZone(zone).toInstant().toEpochMilli()
                }.getOrNull()?.let { millis ->
                    pairs.add(PairCandidate(foundDate!!.formatted, foundTime!!.formatted, item.box.centerY(), millis))
                }
            } else {
                foundDate?.let { dateTokens.add(it) }
                foundTime?.let { timeTokens.add(it) }
            }
        }

        for (d in dateTokens) {
            var bestTime: Pair<TimeToken, Float>? = null
            for (t in timeTokens) {
                val dx = abs(d.box.centerX() - t.box.centerX())
                val dy = abs(d.box.centerY() - t.box.centerY())
                val horizGap = max(0f, max(d.box.left - t.box.right, t.box.left - d.box.right))
                val isStacked = dx <= 0.18f && dy <= 0.08f
                val isSameRow = dy <= 0.03f && horizGap <= 0.14f
                if (!isStacked && !isSameRow) continue
                val score = dx + dy * 2f
                if (bestTime == null || score < bestTime.second) {
                    bestTime = t to score
                }
            }
            bestTime?.first?.let { matched ->
                runCatching {
                    LocalDateTime.of(d.y, d.m, d.d, matched.h, matched.min)
                        .atZone(zone).toInstant().toEpochMilli()
                }.getOrNull()?.let { millis ->
                    pairs.add(PairCandidate(d.formatted, matched.formatted, (d.box.centerY() + matched.box.centerY()) * 0.5f, millis))
                }
            }
        }

        if (pairs.isNotEmpty()) {
            val minDt = pairs.minOf { it.epochMillis }
            val maxDt = pairs.maxOf { it.epochMillis }
            // In Android image coordinates, top is smaller Y (unlike iOS Vision where top is larger Y)
            val best = if (pairs.size >= 2 && maxDt - minDt <= 60L * 86_400_000L) {
                pairs.sortedWith(compareByDescending<PairCandidate> { it.epochMillis }.thenBy { it.midY }).first()
            } else {
                pairs.minBy { it.midY }
            }
            return "日期时间" to "${best.dateStr} ${best.timeStr}"
        }

        dateTokens.minByOrNull { it.box.centerY() }?.let { topDate ->
            return "日期" to topDate.formatted
        }
        return null
    }

    private fun firstMatch(text: String, pattern: String, group: Int = 0): String? {
        val regex = runCatching { Regex(pattern, RegexOption.IGNORE_CASE) }.getOrNull() ?: return null
        return regex.find(text)?.groupValues?.getOrNull(group)
    }
}
