package io.appfactory.subradar.domain

import android.content.Context
import android.graphics.pdf.PdfDocument
import androidx.test.core.app.ApplicationProvider
import io.appfactory.subradar.domain.engine.AnnualReportInput
import io.appfactory.subradar.domain.engine.BackupReportFormatter
import io.appfactory.subradar.domain.engine.CurrencyNormalizer
import io.appfactory.subradar.domain.engine.RecurrenceEngine
import io.appfactory.subradar.domain.engine.VaultCryptoEngine
import io.appfactory.subradar.domain.engine.VaultDecryptionException
import io.appfactory.subradar.domain.model.BillingCycle
import io.appfactory.subradar.domain.model.SubscriptionCategory
import io.appfactory.subradar.domain.model.SubscriptionRecord
import io.appfactory.subradar.domain.model.SubscriptionStatus
import io.appfactory.subradar.platform.ExportManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.io.OutputStream
import java.time.LocalDate

@Implements(PdfDocument::class)
class ShadowPdfDocumentStub {
    private val pages = mutableListOf<PdfDocument.Page>()

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        val ctor =
            PdfDocument.Page::class.java.getDeclaredConstructor(
                android.graphics.Canvas::class.java,
                PdfDocument.PageInfo::class.java,
            )
        ctor.isAccessible = true
        return ctor.newInstance(android.graphics.Canvas(), pageInfo).also { pages.add(it) }
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page) {
        checkNotNull(page.info)
    }

    @Implementation
    fun writeTo(out: OutputStream) {
        out.write("%PDF-1.4\n%SubRadar Test PDF (${pages.size} page)\n".toByteArray(Charsets.UTF_8))
    }

    @Implementation
    fun close() = Unit
}

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowPdfDocumentStub::class])
class EdgeCasesAndPdfExportTest {
    @Test
    fun recurrenceBoundaryCases_handleLeapDaysZeroCustomDaysAndInactiveStatuses() {
        val leapAnchor = LocalDate.of(2024, 2, 29)
        val nonLeapRenewal =
            RecurrenceEngine.nextOccurrence(
                anchor = leapAnchor,
                cycle = BillingCycle.YEARLY,
                referenceDate = LocalDate.of(2025, 3, 1),
            )
        val nextLeapRenewal =
            RecurrenceEngine.nextOccurrence(
                anchor = leapAnchor,
                cycle = BillingCycle.YEARLY,
                referenceDate = LocalDate.of(2027, 3, 1),
            )
        assertEquals(LocalDate.of(2026, 2, 28), nonLeapRenewal)
        assertEquals(LocalDate.of(2028, 2, 29), nextLeapRenewal)

        val cancelledSub =
            SubscriptionRecord(
                id = "c1",
                name = "Cancelled",
                category = SubscriptionCategory.GAMING,
                amount = 10.0,
                currencyCode = "USD",
                billingCycle = BillingCycle.CUSTOM_DAYS,
                customIntervalDays = 0,
                anchorEpochDay = leapAnchor.toEpochDay(),
                nextRenewalEpochDay = leapAnchor.toEpochDay(),
                status = SubscriptionStatus.CANCELLED,
            )
        assertTrue(
            RecurrenceEngine.occurrencesBetween(
                cancelledSub,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 2, 1),
            ).isEmpty(),
        )
        assertEquals(0.0, RecurrenceEngine.roundCurrency(Double.POSITIVE_INFINITY), 0.0)
        assertEquals(0.0, RecurrenceEngine.roundCurrency(Double.NaN), 0.0)
    }

    @Test
    fun currencyAndVaultErrors_handleUnknownCodesShortPasswordsAndCorruptJson() {
        val rates = CurrencyNormalizer.defaultRateMap()
        assertEquals(50.0, CurrencyNormalizer.convert(50.0, "XYZ", "XYZ", rates), 0.01)
        val updatedUnits = CurrencyNormalizer.computeUnitsPerUsdFromBaseQuote("EUR", "USD", 0.9, rates)
        assertEquals(0.9, updatedUnits, 0.01)

        assertThrows(VaultDecryptionException::class.java) {
            VaultCryptoEngine.decrypt("{corrupt", "password123")
        }
        assertThrows(VaultDecryptionException::class.java) {
            VaultCryptoEngine.decrypt("{}", "   ")
        }
    }

    @Test
    fun annualPdfExport_writesValidFileIntoCacheExportsDirectory() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val today = LocalDate.of(2026, 7, 1)
        val sub =
            SubscriptionRecord(
                id = "p1",
                name = "GitHub Copilot",
                category = SubscriptionCategory.PRODUCTIVITY,
                amount = 10.0,
                currencyCode = "USD",
                billingCycle = BillingCycle.MONTHLY,
                anchorEpochDay = today.toEpochDay(),
                nextRenewalEpochDay = today.toEpochDay(),
            )
        val report =
            BackupReportFormatter.buildAnnualExpenseReport(
                AnnualReportInput(2026, listOf(sub), emptyList(), "USD", CurrencyNormalizer.defaultRateMap(), today),
            )
        val pdfFile = ExportManager.writeAnnualExpensePdf(context, report, CurrencyNormalizer.defaultRateMap())
        assertTrue(pdfFile.exists())
        assertTrue(pdfFile.readText(Charsets.UTF_8).startsWith("%PDF-1.4"))
    }
}
