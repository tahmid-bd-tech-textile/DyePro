package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.RecipeCalculator
import com.example.export.ReportExporter
import com.example.model.AfterTreatmentProcess
import com.example.model.AfterTreatmentType
import com.example.model.AuxiliaryRow
import com.example.model.ComponentRecipe
import com.example.model.DyeRow
import com.example.model.RecipeTask
import com.example.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReportExporterRobolectricTest {

    @Test
    fun appNameMatchesDyePro() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("DyePro", context.getString(R.string.app_name))
    }

    @Test
    fun generateA4PdfProducesValidPdfDocumentBytes() {
        val task = RecipeTask(
            taskNumber = 1,
            taskName = "Cotton Reactive Lab Test",
            fiberId = "cotton",
            fiberName = "Cotton",
            fiberCategory = "NATURAL",
            blended = false,
            shadeName = "Emerald Green",
            shadeHex = "#006A4E",
            selectedDyeClass = "Reactive Dyes",
            totalFabricWeightGrams = 10.0,
            components = listOf(
                ComponentRecipe(
                    fiberName = "Cotton",
                    blendPercentage = 100.0,
                    recommendedDyeClass = "Reactive Dyes",
                    liquorRatio = 10.0,
                    dyes = listOf(DyeRow(name = "Remazol Turquoise Blue G 133%", dyeClass = "Reactive Dyes", dyePercent = 2.0, stockPercent = 1.0)),
                    auxiliaries = listOf(AuxiliaryRow(name = "Glauber's Salt", dosageGpl = 40.0, stockPercent = 20.0)),
                    afterTreatments = listOf(
                        AfterTreatmentProcess(
                            processType = AfterTreatmentType.NEUTRALIZATION,
                            liquorRatio = 10.0,
                            chemicals = listOf(AuxiliaryRow(name = "Acetic Acid", dosageGpl = 1.0, stockPercent = 5.0))
                        ),
                        AfterTreatmentProcess(
                            processType = AfterTreatmentType.SOAPING,
                            liquorRatio = 10.0,
                            chemicals = listOf(AuxiliaryRow(name = "Soaping Agent", dosageGpl = 2.0, stockPercent = 5.0))
                        )
                    )
                )
            )
        )
        val summary = RecipeCalculator.calculateTask(task)
        val profile = UserProfile(fullName = "Ariful Islam", institution = "BUTEX", departmentCode = "WPE", studentId = "2021-1-4-042")

        val pdfBytes = ReportExporter.generatePdfBytes(task, summary, profile)
        assertTrue("PDF should contain content", pdfBytes.size > 1000)
        val header = pdfBytes.copyOfRange(0, 4).toString(Charsets.US_ASCII)
        assertEquals("%PDF", header)
    }
}
