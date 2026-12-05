package io.appfactory.subradar.platform

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import io.appfactory.subradar.R
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.model.AnnualExpenseReport
import io.appfactory.subradar.domain.model.FxRateEntry
import java.io.File
import java.time.LocalDate

private data class PdfPaints(val title: Paint, val subtitle: Paint, val header: Paint, val row: Paint)

private data class PdfDrawEnv(
    val context: Context,
    val canvas: Canvas,
    val report: AnnualExpenseReport,
    val rates: Map<String, FxRateEntry>,
    val paints: PdfPaints,
)

/**
 * Generates offline PDF, CSV, and encrypted vault files inside cache/exports/ and shares via FileProvider.
 */
object ExportManager {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842

    fun writeAnnualExpensePdf(context: Context, report: AnnualExpenseReport, rates: Map<String, FxRateEntry>): File {
        val locContext = AppLocaleManager.localizedContext(context)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "subradar-annual-report-${report.reportYear}.pdf")
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            val env = PdfDrawEnv(locContext, page.canvas, report, rates, createPaints())

            var y = drawHeaderAndSummary(env)
            y = drawCategorySection(env, y)
            drawPaymentsSection(env, y)

            document.finishPage(page)
            outFile.outputStream().use { stream -> document.writeTo(stream) }
        } finally {
            document.close()
        }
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

    private fun drawHeaderAndSummary(env: PdfDrawEnv): Float {
        var y = 52f
        env.canvas.drawText(
            env.context.getString(R.string.pdf_report_title, env.report.reportYear),
            40f,
            y,
            env.paints.title,
        )
        y += 22f
        env.canvas.drawText(
            env.context.getString(
                R.string.pdf_generated_line,
                LocalDate.ofEpochDay(env.report.generatedEpochDay).toString(),
                env.report.baseCurrencyCode,
            ),
            40f,
            y,
            env.paints.subtitle,
        )
        y += 28f
        val projected =
            CurrencyNormalizer.formatMoney(
                env.report.projectedAnnualCommitment,
                env.report.baseCurrencyCode,
                env.rates,
            )
        val logged =
            CurrencyNormalizer.formatMoney(
                env.report.loggedAnnualTotal,
                env.report.baseCurrencyCode,
                env.rates,
            )
        env.canvas.drawText(
            env.context.getString(R.string.pdf_projected_commitment, projected),
            40f,
            y,
            env.paints.header,
        )
        y += 18f
        env.canvas.drawText(
            env.context.getString(R.string.pdf_logged_payments, env.report.totalPaymentsLogged, logged),
            40f,
            y,
            env.paints.row,
        )
        return y + 28f
    }

    private fun drawCategorySection(env: PdfDrawEnv, startY: Float): Float {
        var y = startY
        env.canvas.drawText(env.context.getString(R.string.pdf_category_breakdown), 40f, y, env.paints.header)
        y += 18f
        env.report.categoryTotals.take(10).forEach { cat ->
            val annualText =
                CurrencyNormalizer.formatMoney(cat.annualizedBaseSpend, env.report.baseCurrencyCode, env.rates)
            val paidText =
                CurrencyNormalizer.formatMoney(cat.loggedPaymentsBaseTotal, env.report.baseCurrencyCode, env.rates)
            env.canvas.drawText(
                env.context.getString(
                    R.string.pdf_category_row,
                    env.context.getString(cat.category.labelRes),
                    annualText,
                    paidText,
                    cat.paymentCount,
                ),
                40f,
                y,
                env.paints.row,
            )
            y += 16f
        }
        return y + 16f
    }

    private fun drawPaymentsSection(env: PdfDrawEnv, startY: Float) {
        var y = startY
        env.canvas.drawText(env.context.getString(R.string.pdf_recent_payments), 40f, y, env.paints.header)
        y += 18f
        env.report.paymentLogs.take(18).forEach { log ->
            if (y < PAGE_HEIGHT - 48f) {
                val dateStr = LocalDate.ofEpochDay(log.paidEpochDay).toString()
                val baseAmt =
                    CurrencyNormalizer.formatMoney(log.normalizedBaseAmount, env.report.baseCurrencyCode, env.rates)
                env.canvas.drawText("$dateStr · ${log.subscriptionName} · $baseAmt", 40f, y, env.paints.row)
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
