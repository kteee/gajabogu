package com.kteee.triply.feature.trip.presentation.detail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.kteee.triply.feature.trip.domain.model.ScheduleItem
import com.kteee.triply.feature.trip.domain.model.Trip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

internal object SchedulePdfGenerator {

    private const val PG_W = 595
    private const val PG_H = 842
    private const val MH = 48f
    private const val MV = 52f

    private const val TIMELINE_X = MH + 12f
    private const val CONTENT_X  = MH + 30f
    private const val DOT_R      = 4f
    private const val DAY_DOT_R  = 6f

    suspend fun generate(
        context: Context,
        trip: Trip,
        days: List<DayInfo>,
        allSchedules: Map<Int, List<ScheduleItem>>,
    ): File = withContext(Dispatchers.IO) {
        val pTitle  = mkPaint(21f, "#1C1C1E", bold = true)
        val pDates  = mkPaint(12f, "#888888")
        val pDay    = mkPaint(14f, "#3CC8A1", bold = true)
        val pItem   = mkPaint(13f, "#1C1C1E", bold = true)
        val pPlace  = mkPaint(11f, "#888888")
        val pNote   = mkPaint(11f, "#AAAAAA")
        val pTime   = mkPaint(11f, "#3CC8A1")

        val pDivider = Paint().apply {
            color = android.graphics.Color.parseColor("#EEEEEE")
            strokeWidth = 1f
        }
        val pTimelineLine = Paint().apply {
            color = android.graphics.Color.parseColor("#E0E0E0")
            strokeWidth = 1.5f
        }
        val pDayDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#3CC8A1")
            style = Paint.Style.FILL
        }
        val pItemDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#CCCCCC")
            style = Paint.Style.FILL
        }
        val pLocDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#3CC8A1")
            style = Paint.Style.FILL
        }
        val pImgCorner = Paint(Paint.ANTI_ALIAS_FLAG)

        val doc = PdfDocument()
        var pageNum = 1
        var pg = doc.startPage(PdfDocument.PageInfo.Builder(PG_W, PG_H, pageNum).create())
        var cv: Canvas = pg.canvas
        var y = MV

        fun newPage() {
            doc.finishPage(pg)
            pageNum++
            pg = doc.startPage(PdfDocument.PageInfo.Builder(PG_W, PG_H, pageNum).create())
            cv = pg.canvas
            y = MV
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PG_H - MV) newPage()
        }

        fun drawText(x: Float, p: Paint, text: String) {
            val avail = PG_W.toFloat() - x - MH
            val display = if (p.measureText(text) > avail) {
                var s = text
                while (s.isNotEmpty() && p.measureText("$s…") > avail) s = s.dropLast(1)
                "$s…"
            } else text
            cv.drawText(display, x, y + p.textSize, p)
        }

        fun drawBitmapFit(bitmap: Bitmap) {
            val maxW = PG_W - CONTENT_X - MH
            val maxH = 200f
            val scale = minOf(maxW / bitmap.width, maxH / bitmap.height, 1f)
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            ensureSpace(drawH + 12f)
            cv.drawBitmap(bitmap, null, RectF(CONTENT_X, y, CONTENT_X + drawW, y + drawH), pImgCorner)
            y += drawH + 12f
        }

        // ── 헤더 ──────────────────────────────────────────
        ensureSpace(pTitle.textSize + pDates.textSize + 40f)
        drawText(MH, pTitle, trip.name)
        y += pTitle.textSize + 10f
        drawText(MH, pDates, "${trip.startDate}  ~  ${trip.endDate}")
        y += pDates.textSize + 16f
        cv.drawLine(MH, y, PG_W - MH, y, pDivider)
        y += 28f

        // ── 일별 일정 ────────────────────────────────────
        days.forEachIndexed { dayIdx, dayInfo ->
            val items = allSchedules[dayIdx] ?: emptyList()

            ensureSpace(pDay.textSize + 24f)
            val dayDotCy = y + pDay.textSize / 2f + 1f
            cv.drawCircle(TIMELINE_X, dayDotCy, DAY_DOT_R, pDayDot)
            drawText(CONTENT_X, pDay, "Day ${dayIdx + 1}   ${dayInfo.label}")
            y += pDay.textSize + 14f

            if (items.isEmpty()) {
                cv.drawLine(TIMELINE_X, y, TIMELINE_X, y + pPlace.textSize + 12f, pTimelineLine)
                ensureSpace(pPlace.textSize + 12f)
                drawText(CONTENT_X, pPlace, "일정 없음")
                y += pPlace.textSize + 18f
            } else {
                items.forEachIndexed { itemIdx, item ->
                    // 사진 미리 로드 (IO 스레드에서 실행 중)
                    val bitmap: Bitmap? = item.photoUrl?.let { url ->
                        runCatching { BitmapFactory.decodeStream(URL(url).openStream()) }.getOrNull()
                    }

                    val photoH = if (bitmap != null) {
                        val maxW = PG_W - CONTENT_X - MH
                        val maxH = 200f
                        val scale = minOf(maxW / bitmap.width, maxH / bitmap.height, 1f)
                        bitmap.height * scale + 12f
                    } else 0f

                    val timeH  = if (item.startTime != null) pTime.textSize + 8f else 0f
                    val placeH = if (item.placeName != null) pPlace.textSize + 7f else 0f
                    val noteH  = if (item.content   != null) pNote.textSize  + 7f else 0f
                    val blockH = timeH + pItem.textSize + 10f + placeH + noteH + photoH + 14f

                    ensureSpace(blockH + 4f)
                    val blockTopY = y

                    if (itemIdx < items.lastIndex) {
                        cv.drawLine(TIMELINE_X, blockTopY + DOT_R, TIMELINE_X, blockTopY + blockH + 14f, pTimelineLine)
                    }
                    cv.drawCircle(TIMELINE_X, blockTopY + DOT_R + 2f, DOT_R, pItemDot)

                    if (item.startTime != null) {
                        val t = if (item.endTime != null) "${item.startTime} - ${item.endTime}" else item.startTime
                        drawText(CONTENT_X, pTime, t)
                        y += pTime.textSize + 8f
                    }

                    drawText(CONTENT_X, pItem, item.title)
                    y += pItem.textSize + 10f

                    if (item.placeName != null) {
                        val dotY = y + pPlace.textSize / 2f + 1f
                        cv.drawCircle(CONTENT_X + 1f, dotY, 3f, pLocDot)
                        drawText(CONTENT_X + 10f, pPlace, item.placeName)
                        y += pPlace.textSize + 7f
                    }

                    if (item.content != null) {
                        drawText(CONTENT_X, pNote, item.content)
                        y += pNote.textSize + 7f
                    }

                    if (bitmap != null) {
                        drawBitmapFit(bitmap)
                    }

                    y += 14f
                }
            }

            if (dayIdx < days.lastIndex) {
                ensureSpace(20f)
                cv.drawLine(MH, y, PG_W - MH, y, pDivider)
                y += 26f
            }
        }

        doc.finishPage(pg)
        val file = File(context.cacheDir, "triply_schedule.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        file
    }

    private fun mkPaint(size: Float, hex: String, bold: Boolean = false) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            color = android.graphics.Color.parseColor(hex)
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
}
