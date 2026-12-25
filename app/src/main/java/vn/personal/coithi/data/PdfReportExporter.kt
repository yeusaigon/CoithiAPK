package vn.personal.coithi.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

object PdfReportExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f

    fun exportIncomePdf(
        context: Context,
        userName: String,
        userEmail: String,
        periodLabel: String,
        showDates: Boolean,
        summary: IncomeSummary
    ): File {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(outDir, "BaoCaoThuNhap_Coithi.pdf")
        val doc = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#002147")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#374151")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B7280")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A73E8")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            strokeWidth = 1f
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#F3F4F6")
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN + 16f

        // Header
        canvas.drawText("BÁO CÁO THU NHẬP COI THI", MARGIN, y, titlePaint)
        canvas.drawText("PHIẾU KÊ KHAI", PAGE_WIDTH - MARGIN - 85f, y, boldPaint)
        y += 18f
        canvas.drawText("Sổ Tay Coi Thi • Ngày xuất: ${ScheduleCalculator.formatShortDate(System.currentTimeMillis())}", MARGIN, y, mutedPaint)
        y += 12f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 22f

        // Info row
        canvas.drawText("Người thực hiện: $userName", MARGIN, y, boldPaint)
        canvas.drawText("Giai đoạn: $periodLabel", PAGE_WIDTH - MARGIN - 160f, y, boldPaint)
        if (userEmail.isNotBlank()) {
            y += 15f
            canvas.drawText(userEmail, MARGIN, y, mutedPaint)
        }
        y += 22f

        fun drawTableHeader(startY: Float): Float {
            canvas.drawRect(MARGIN, startY - 14f, PAGE_WIDTH - MARGIN, startY + 8f, headerBgPaint)
            canvas.drawText("STT", MARGIN + 4f, startY, boldPaint)
            canvas.drawText("Môn thi", MARGIN + 34f, startY, boldPaint)
            canvas.drawText("SL", PAGE_WIDTH - MARGIN - 175f, startY, boldPaint)
            canvas.drawText("Đơn giá", PAGE_WIDTH - MARGIN - 125f, startY, boldPaint)
            canvas.drawText("Thành tiền", PAGE_WIDTH - MARGIN - 62f, startY, boldPaint)
            canvas.drawLine(MARGIN, startY + 8f, PAGE_WIDTH - MARGIN, startY + 8f, linePaint)
            return startY + 24f
        }

        y = drawTableHeader(y)

        summary.breakdown.forEachIndexed { idx, item ->
            val dateLine = if (showDates && item.dates.isNotEmpty()) item.dates.joinToString(", ") else null
            val rowHeight = if (dateLine != null) 34f else 22f
            if (y + rowHeight > PAGE_HEIGHT - 120f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN + 16f
                y = drawTableHeader(y)
            }

            canvas.drawText("${idx + 1}", MARGIN + 6f, y, mutedPaint)
            val subjDisplay = if (item.subject.length > 34) item.subject.take(33) + "…" else item.subject
            canvas.drawText(subjDisplay, MARGIN + 34f, y, boldPaint)
            canvas.drawText("${item.quantity} ${item.unitLabel}", PAGE_WIDTH - MARGIN - 180f, y, bodyPaint)
            canvas.drawText(ScheduleCalculator.formatVnd(item.rate), PAGE_WIDTH - MARGIN - 125f, y, bodyPaint)
            canvas.drawText(ScheduleCalculator.formatVnd(item.total), PAGE_WIDTH - MARGIN - 62f, y, boldPaint)

            if (dateLine != null) {
                y += 13f
                val datesDisplay = if (dateLine.length > 52) dateLine.take(51) + "…" else dateLine
                canvas.drawText("Ngày: $datesDisplay", MARGIN + 34f, y, mutedPaint)
            }
            y += 10f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 16f
        }

        if (y > PAGE_HEIGHT - 130f) {
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN + 24f
        }

        y += 12f
        val summaryX = PAGE_WIDTH - MARGIN - 220f
        canvas.drawText("Tổng thu nhập:", summaryX, y, bodyPaint)
        canvas.drawText("${ScheduleCalculator.formatVnd(summary.grossIncome)} ₫", PAGE_WIDTH - MARGIN - 85f, y, boldPaint)
        y += 18f
        canvas.drawText("Thuế tạm thu (${summary.taxRate}%):", summaryX, y, bodyPaint)
        canvas.drawText("- ${ScheduleCalculator.formatVnd(summary.taxAmount)} ₫", PAGE_WIDTH - MARGIN - 85f, y, bodyPaint)
        y += 10f
        canvas.drawLine(summaryX, y, PAGE_WIDTH - MARGIN, y, linePaint)
        y += 20f
        canvas.drawText("THỰC LĨNH:", summaryX, y, boldPaint)
        canvas.drawText("${ScheduleCalculator.formatVnd(summary.netIncome)} ₫", PAGE_WIDTH - MARGIN - 95f, y, accentPaint)

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
