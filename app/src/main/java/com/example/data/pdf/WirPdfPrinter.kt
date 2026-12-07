package com.example.data.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.domain.AppCredits
import com.example.domain.SoilTestRecord
import com.example.domain.StationUtils
import com.example.domain.WirRecord
import java.io.FileOutputStream
import java.security.MessageDigest

enum class PrintPaperSize(val arName: String, val widthPt: Int, val heightPt: Int, val androidMediaSize: PrintAttributes.MediaSize) {
    A4("A4 قياسي", 595, 842, PrintAttributes.MediaSize.ISO_A4),
    LETTER("Letter أمريكي", 612, 792, PrintAttributes.MediaSize.NA_LETTER),
}

data class DirectPrintOptions(
    val paperSize: PrintPaperSize = PrintPaperSize.A4,
    val landscape: Boolean = false,
    val copies: Int = 1,
    val narrowMargins: Boolean = false,
)

object WirPdfPrinter {

    fun computeVerificationHash(wir: WirRecord): String {
        val payload = "${wir.id}|${wir.reqNo}|${wir.roadCode}|${wir.layerCode.code}|${wir.fromStationM}|${wir.toStationM}|${wir.overallOutcome.code}|${wir.version}"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(16).uppercase()
    }

    fun printExecutiveReport(
        context: Context,
        title: String,
        asOf: String,
        rows: List<com.example.domain.ExecutiveCompanyRow>,
        options: DirectPrintOptions = DirectPrintOptions(),
    ) {
        val lines = rows.map { r ->
            "${r.company} (${r.totalLengthKm} كم): فرمة ${r.formPct}% | أولى ${r.g1Pct}% | ثانية ${r.g2Pct}% | إجمالي ${r.overallWeightedPct}%"
        }
        printExecutiveSummarySheet(
            context = context,
            title = title,
            asOf = asOf,
            lines = lines,
            options = options,
        )
    }

    fun printExecutiveSummarySheet(
        context: Context,
        title: String,
        asOf: String,
        lines: List<String>,
        options: DirectPrintOptions = DirectPrintOptions(),
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "AlRif_Executive_Report"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                val doc = PdfDocument()
                try {
                    val pw = if (options.landscape) options.paperSize.heightPt else options.paperSize.widthPt
                    val ph = if (options.landscape) options.paperSize.widthPt else options.paperSize.heightPt
                    val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, 1).create())
                    val canvas = page.canvas
                    val m = if (options.narrowMargins) 18f else 30f
                    val border = Paint().apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 1.2f }
                    val titleP = Paint().apply { color = Color.BLACK; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
                    val bodyP = Paint().apply { color = Color.DKGRAY; textSize = 10.5f; textAlign = Paint.Align.RIGHT }
                    val footerP = Paint().apply { color = Color.GRAY; textSize = 8.5f; textAlign = Paint.Align.CENTER }

                    canvas.drawRect(m, m, pw - m, ph - m, border)
                    canvas.drawText(title, pw / 2f, m + 28f, titleP)
                    canvas.drawText("حتى تاريخ: $asOf | عدد النسخ المطلوب: ${options.copies}", pw - m - 10f, m + 50f, bodyP)
                    var y = m + 76f
                    for (line in lines.take(28)) {
                        canvas.drawText(line, pw - m - 10f, y, bodyP)
                        y += 20f
                    }
                    canvas.drawText(AppCredits.FOOTER_AR, pw / 2f, ph - m - 10f, footerP)
                    doc.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        val media = if (options.landscape) options.paperSize.androidMediaSize.asLandscape() else options.paperSize.androidMediaSize.asPortrait()
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(media)
                .setMinMargins(if (options.narrowMargins) PrintAttributes.Margins.NO_MARGINS else PrintAttributes.Margins(350, 350, 350, 350))
                .build(),
        )
    }

    fun printWirSheet(
        context: Context,
        wir: WirRecord,
        relatedTests: List<SoilTestRecord>,
        options: DirectPrintOptions = DirectPrintOptions(),
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "WIR_${wir.reqNo}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                val doc = PdfDocument()
                try {
                    val pw = if (options.landscape) options.paperSize.heightPt else options.paperSize.widthPt
                    val ph = if (options.landscape) options.paperSize.widthPt else options.paperSize.heightPt
                    val pageInfo = PdfDocument.PageInfo.Builder(pw, ph, 1).create()
                    val page = doc.startPage(pageInfo)
                    drawWirPage(page.canvas, wir, relatedTests)
                    doc.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                }
            }
        }
        val media = if (options.landscape) options.paperSize.androidMediaSize.asLandscape() else options.paperSize.androidMediaSize.asPortrait()
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder()
                .setMediaSize(media)
                .build(),
        )
    }

    private fun drawWirPage(
        canvas: Canvas,
        wir: WirRecord,
        tests: List<SoilTestRecord>,
    ) {
        val w = 595f
        val margin = 28f
        val borderPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val fillHeaderPaint = Paint().apply {
            color = Color.parseColor("#E8EEF5")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = Color.parseColor("#0B1220")
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val rightPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            textAlign = Paint.Align.RIGHT
        }
        val boldRightPaint = Paint(rightPaint).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
        val leftPaint = Paint(rightPaint).apply {
            textAlign = Paint.Align.LEFT
        }
        val smallCenterPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }

        // Outer Frame
        canvas.drawRect(margin, margin, w - margin, 814f, borderPaint)

        // Header Band
        canvas.drawRect(margin, margin, w - margin, 98f, fillHeaderPaint)
        canvas.drawRect(margin, margin, w - margin, 98f, borderPaint)
        canvas.drawText(AppCredits.CONSULTANT_NAME_AR, w - margin - 10f, 50f, boldRightPaint)
        canvas.drawText(AppCredits.CLIENT_NAME_AR, margin + 10f, 50f, leftPaint)
        canvas.drawText("طلب فحص واستلام أعمال (WIR)", w / 2f, 72f, titlePaint)
        canvas.drawText("مشروع شبكة مدقات غرب غرب المنيا — مزرعتك في مصر", w / 2f, 90f, smallCenterPaint)

        // Metadata Grid
        var y = 120f
        val rows = listOf(
            "رقم الطلب (Req. No): ${wir.reqNo}" to "المحاولة: ${wir.attemptNo}",
            "شركة التنفيذ: ${wir.companyId}" to "المحور / الطريق: ${wir.roadCode}",
            "الطبقة: ${wir.layerCode.arName}" to "الجانب: ${wir.element.arName}",
            "نطاق المحطات: ${StationUtils.formatStationRange(wir.fromStationM, wir.toStationM)}" to
                "السمك: ${wir.layerDepthM} م | العرض: ${wir.widthM} م",
            "الحالة: ${wir.status.arName}" to "النتيجة النهائية: ${wir.overallOutcome.arName}",
        )
        for ((rText, lText) in rows) {
            canvas.drawRect(margin, y - 16f, w - margin, y + 6f, borderPaint)
            canvas.drawText(rText, w - margin - 8f, y, rightPaint)
            canvas.drawText(lText, margin + 8f, y, leftPaint)
            y += 24f
        }

        // Description
        y += 8f
        canvas.drawText("وصف الأعمال المطلوب فحصها:", w - margin - 8f, y, boldRightPaint)
        y += 16f
        canvas.drawText(wir.inspectionDescription.ifBlank { "فحص وتسليم أعمال ${wir.layerCode.arName}" }, w - margin - 8f, y, rightPaint)
        y += 22f

        // Segments Evaluation Table
        canvas.drawText("تقييم القطاعات والقرار الفني (A / B / C / D):", w - margin - 8f, y, boldRightPaint)
        y += 10f
        val segs = wir.segments
        if (segs.isEmpty()) {
            canvas.drawRect(margin, y, w - margin, y + 22f, borderPaint)
            canvas.drawText("لم يتم تقسيم أو اعتماد القطاعات بعد (قيد المراجعة)", w - margin - 8f, y + 15f, rightPaint)
            y += 30f
        } else {
            for (seg in segs) {
                canvas.drawRect(margin, y, w - margin, y + 22f, borderPaint)
                val label = "${StationUtils.formatStationRange(seg.fromM, seg.toM)}  —  التقييم: ${seg.grade.arName} ${if (seg.comment.isNotBlank()) "| ${seg.comment}" else ""}"
                canvas.drawText(label, w - margin - 8f, y + 15f, rightPaint)
                y += 22f
            }
            y += 10f
        }

        // Soil Tests Summary
        canvas.drawText("ملخص اختبارات الدمك الحقلية المرتبطة (Sand Cone):", w - margin - 8f, y, boldRightPaint)
        y += 10f
        if (tests.isEmpty()) {
            canvas.drawRect(margin, y, w - margin, y + 22f, borderPaint)
            canvas.drawText("لا توجد اختبارات دمك مسجلة لهذا الطلب", w - margin - 8f, y + 15f, rightPaint)
            y += 30f
        } else {
            for (t in tests.take(5)) {
                canvas.drawRect(margin, y, w - margin, y + 22f, borderPaint)
                val statusAr = if (t.passed) "ناجح" else "راسب"
                val line = "${t.testNo} | محطة ${StationUtils.formatStation(t.stationM)} | دمك ${t.compactionPct}% (المطلوب ${t.requiredPct}%) | $statusAr"
                canvas.drawText(line, w - margin - 8f, y + 15f, rightPaint)
                y += 22f
            }
            y += 10f
        }

        // Comments
        if (wir.surveyComments.isNotBlank() || wir.consultantComments.isNotBlank()) {
            canvas.drawText("ملاحظات المساحة والاستشاري:", w - margin - 8f, y, boldRightPaint)
            y += 16f
            if (wir.surveyComments.isNotBlank()) {
                canvas.drawText("المساحة: ${wir.surveyComments}", w - margin - 8f, y, rightPaint)
                y += 16f
            }
            if (wir.consultantComments.isNotBlank()) {
                canvas.drawText("الاستشاري: ${wir.consultantComments}", w - margin - 8f, y, rightPaint)
                y += 16f
            }
        }

        // Signatures block near bottom
        val sigY = 670f
        val colW = (w - 2 * margin) / 3f
        val sigTitles = listOf("مهندس المالك", "الاستشاري / المساحة", "مدير جودة المقاول")
        for (idx in 0..2) {
            val left = margin + idx * colW
            canvas.drawRect(left, sigY, left + colW, sigY + 62f, borderPaint)
            canvas.drawText(sigTitles[idx], left + colW / 2f, sigY + 18f, smallCenterPaint)
            val signer = when (idx) {
                2 -> wir.qcName
                1 -> wir.qaName
                else -> ""
            }
            if (signer.isNotBlank()) {
                canvas.drawText(signer, left + colW / 2f, sigY + 46f, smallCenterPaint)
            }
        }

        // QR Verification Matrix + Hash
        val hash = computeVerificationHash(wir)
        drawVerificationMatrix(canvas, margin + 8f, 742f, 50f, hash)
        canvas.drawText("رمز التحقق الرقمي (QR Hash): $hash", w - margin - 8f, 762f, boldRightPaint)
        canvas.drawText("Token: ${wir.qrToken.ifBlank { "WIR-$hash" }}", w - margin - 8f, 778f, rightPaint)

        // Mandatory Unremovable Credit Footer
        canvas.drawText(AppCredits.FOOTER_AR, w / 2f, 804f, smallCenterPaint)
    }

    private fun drawVerificationMatrix(canvas: Canvas, x: Float, y: Float, size: Float, seed: String) {
        val grid = 9
        val cell = size / grid
        val black = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
        val bytes = seed.toByteArray()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val isFinder = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                val bit = if (isFinder) {
                    (r == 0 || r == 2 || r == grid - 1 || r == grid - 3 || c == 0 || c == 2 || c == grid - 1 || c == grid - 3) || (r == 1 && c == 1)
                } else {
                    val b = bytes[(r * grid + c) % bytes.size].toInt()
                    ((b shr ((r + c) % 5)) and 1) == 1
                }
                if (bit) {
                    canvas.drawRect(x + c * cell, y + r * cell, x + (c + 1) * cell, y + (r + 1) * cell, black)
                }
            }
        }
    }
}
