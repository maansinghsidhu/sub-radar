package io.appfactory.subradar.platform

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.AnnualExpenseReport
import io.appfactory.subradar.domain.model.FxRateEntry
import java.io.File
import java.time.LocalDate

private data class PdfPaints(val title: Paint, val subtitle: Paint, val header: Paint, val row: Paint)

/**
 * Generates offline PDF, CSV, and encrypted vault files inside cache/exports/ and shares via FileProvider.
 */
object ExportManager {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun writeAnnualExpensePdf(context: Context, report: AnnualExpenseReport, rates: Map<String, FxRateEntry>): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "subradar-annual-report-${report.reportYear}.pdf")
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val paints = createPaints()

        var y = drawHeaderAndSummary(page.canvas, report, rates, paints)
        y = drawCategorySection(page.canvas, y, report, rates, paints)
        drawPaymentsSection(page.canvas, y, report, rates, paints)

        document.finishPage(page)
        outFile.outputStream().use { stream -> document.writeTo(stream) }
        document.close()
        return outFile
    }

    private fun createPaints(): PdfPaints = PdfPaints(
        title =
        Paint().apply {
            color = Color.parseColor("#0D1117")
            textSize = 20f
            isFakeBoldText = true
        },
        subtitle =
        Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        },
        header =
        Paint().apply {
            color = Color.parseColor("#2563EB")
            textSize = 13f
            isFakeBoldText = true
        },
        row =
        Paint().apply {
            color = Color.parseColor("#0D1117")
            textSize = 11f
        },
    )

    private fun drawHeaderAndSummary(
        canvas: Canvas,
        report: AnnualExpenseReport,
        rates: Map<String, FxRateEntry>,
        paints: PdfPaints,
    ): Float {
        var y = 52f
        canvas.drawText("SubRadar Annual Spend Report (${report.reportYear})", 40f, y, paints.title)
        y += 22f
        canvas.drawText(
            "Generated ${LocalDate.ofEpochDay(report.generatedEpochDay)} · Base: ${report.baseCurrencyCode}",
            40f,
            y,
            paints.subtitle,
        )
        y += 28f
        val projected = CurrencyNormalizer.formatMoney(report.projectedAnnualCommitment, report.baseCurrencyCode, rates)
        val logged = CurrencyNormalizer.formatMoney(report.loggedAnnualTotal, report.baseCurrencyCode, rates)
        canvas.drawText("Projected Annual Commitment: $projected", 40f, y, paints.header)
        y += 18f
        canvas.drawText("Logged Payments (${report.totalPaymentsLogged}): $logged", 40f, y, paints.row)
        return y + 28f
    }

    private fun drawCategorySection(
        canvas: Canvas,
        startY: Float,
        report: AnnualExpenseReport,
        rates: Map<String, FxRateEntry>,
        paints: PdfPaints,
    ): Float {
        var y = startY
        canvas.drawText("Category Breakdown", 40f, y, paints.header)
        y += 18f
        report.categoryTotals.take(10).forEach { cat ->
            val annualText = CurrencyNormalizer.formatMoney(cat.annualizedBaseSpend, report.baseCurrencyCode, rates)
            val paidText = CurrencyNormalizer.formatMoney(cat.loggedPaymentsBaseTotal, report.baseCurrencyCode, rates)
            canvas.drawText(
                "${cat.category.label} — Projected $annualText | Logged $paidText (${cat.paymentCount})",
                40f,
                y,
                paints.row,
            )
            y += 16f
        }
        return y + 16f
    }

    private fun drawPaymentsSection(
        canvas: Canvas,
        startY: Float,
        report: AnnualExpenseReport,
        rates: Map<String, FxRateEntry>,
        paints: PdfPaints,
    ) {
        var y = startY
        canvas.drawText("Recent Logged Payments", 40f, y, paints.header)
        y += 18f
        report.paymentLogs.take(18).forEach { log ->
            if (y < PAGE_HEIGHT - 48f) {
                val dateStr = LocalDate.ofEpochDay(log.paidEpochDay).toString()
                val baseAmt = CurrencyNormalizer.formatMoney(log.normalizedBaseAmount, report.baseCurrencyCode, rates)
                canvas.drawText("$dateStr · ${log.subscriptionName} · $baseAmt", 40f, y, paints.row)
                y += 15f
            }
        }
    }

    fun writeTextExport(context: Context, fileName: String, contents: String): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        return File(exportDir, fileName).apply { writeText(contents, Charsets.UTF_8) }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser =
            Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        runCatching { context.startActivity(chooser) }
    }

    fun clearExportsCache(context: Context): Int {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) return 0
        val files = exportDir.listFiles().orEmpty()
        var deleted = 0
        files.forEach { file ->
            if (file.deleteRecursively()) deleted++
        }
        return deleted
    }
}
