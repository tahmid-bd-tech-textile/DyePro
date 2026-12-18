package com.example

import com.example.domain.RecipeCalculator
import com.example.domain.TextileDatabase
import com.example.export.ReportExporter
import com.example.model.AfterTreatmentProcess
import com.example.model.AfterTreatmentType
import com.example.model.AuxiliaryRow
import com.example.model.ComponentRecipe
import com.example.model.DyeRow
import com.example.model.RecipeTask
import com.example.model.StockConcentrationMode
import com.example.model.UserProfile
import com.example.model.VolumeUnit
import com.example.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class RecipeCalculatorTest {

    @Test
    fun test01_regularCottonFabricReactiveRecipe() {
        val task = RecipeTask(
            taskNumber = 1,
            taskName = "Task 01 - Cotton Reactive Red",
            fiberId = "cotton",
            fiberName = "Cotton",
            fiberCategory = "NATURAL",
            blended = false,
            shadeName = "Red",
            shadeHex = "#C82333",
            selectedDyeClass = "Reactive Dyes",
            totalFabricWeightGrams = 10.0,
            components = listOf(
                ComponentRecipe(
                    fiberName = "Cotton",
                    blendPercentage = 100.0,
                    recommendedDyeClass = "Reactive Dyes",
                    liquorRatio = 10.0,
                    stockConcentrationMode = StockConcentrationMode.PERCENT_WV,
                    dyes = listOf(
                        DyeRow(name = "Remazol Brilliant Red 3BS", dyeClass = "Reactive Dyes", dyePercent = 2.0, stockPercent = 1.0)
                    ),
                    auxiliaries = listOf(
                        AuxiliaryRow(name = "Wetting Agent", dosageGpl = 1.0, stockPercent = 5.0),
                        AuxiliaryRow(name = "Sequestering Agent", dosageGpl = 1.0, stockPercent = 5.0),
                        AuxiliaryRow(name = "Soda Ash", dosageGpl = 10.0, stockPercent = 10.0),
                    ),
                )
            )
        )

        val summary = RecipeCalculator.calculateTask(task)
        assertFalse(summary.hasErrors)
        val cotton = summary.components.single()

        // Weight = 10g, M:L = 1:10 -> Total Liquor = 100 mL
        assertEquals(10.0, cotton.componentWeightGrams, 0.001)
        assertEquals(100.0, cotton.totalLiquorMl, 0.001)

        // Dye: 10g * 2% / 100 = 0.20g; Vol = 0.20 * 100 / 1% = 20.0 mL
        assertEquals(0.20, cotton.totalDyeMassGrams, 0.0001)
        assertEquals(20.0, cotton.totalDyeSolutionMl, 0.001)

        // Auxiliaries in 0.1 L:
        // Wetting: 0.1 * 1 = 0.1g -> 0.1*100/5 = 2.0 mL
        // Seq: 0.1 * 1 = 0.1g -> 2.0 mL
        // Soda Ash: 0.1 * 10 = 1.0g -> 1.0*100/10 = 10.0 mL
        // Total Aux = 14.0 mL
        assertEquals(14.0, cotton.totalAuxiliarySolutionMl, 0.001)

        // Total Chemical = 34.0 mL; Required Water = 100 - 34 = 66.0 mL
        assertEquals(34.0, cotton.totalChemicalSolutionMl, 0.001)
        assertEquals(66.0, cotton.estimatedMakeUpWaterMl, 0.001)
    }

    @Test
    fun test02_polyesterDisperseAndReductionClearing() {
        val polyDyes = TextileDatabase.recommendDyesForComponent("Polyester", listOf("Navy"), "Navy")
        assertTrue(polyDyes.isNotEmpty())
        assertTrue(polyDyes.all { it.dyeClass == "Disperse Dyes" })

        val task = RecipeTask(
            taskNumber = 2,
            taskName = "Task 02 - Polyester Disperse Navy",
            fiberId = "polyester",
            fiberName = "Polyester",
            fiberCategory = "SYNTHETIC",
            blended = false,
            shadeName = "Navy",
            selectedDyeClass = "Disperse Dyes",
            totalFabricWeightGrams = 10.0,
            components = listOf(
                ComponentRecipe(
                    fiberName = "Polyester",
                    blendPercentage = 100.0,
                    recommendedDyeClass = "Disperse Dyes",
                    liquorRatio = 10.0,
                    dyes = listOf(DyeRow(name = "Terasil Navy XF", dyeClass = "Disperse Dyes", dyePercent = 3.0, stockPercent = 1.0)),
                    auxiliaries = listOf(
                        AuxiliaryRow(name = "Dispersing Agent", dosageGpl = 1.5, stockPercent = 5.0),
                        AuxiliaryRow(name = "Acetic Acid", dosageGpl = 1.0, stockPercent = 5.0),
                    ),
                    afterTreatments = listOf(
                        AfterTreatmentProcess(
                            processType = AfterTreatmentType.REDUCTION,
                            liquorRatio = 10.0,
                            chemicals = listOf(
                                AuxiliaryRow(name = "Sodium Hydrosulphite", dosageGpl = 2.0, stockPercent = 5.0),
                                AuxiliaryRow(name = "Sodium Hydroxide", dosageGpl = 2.0, stockPercent = 5.0),
                            )
                        )
                    )
                )
            )
        )

        val summary = RecipeCalculator.calculateTask(task)
        assertFalse(summary.hasErrors)
        val pet = summary.components.single()
        assertEquals(30.0, pet.totalDyeSolutionMl, 0.001) // 10 * 3 / 1
        assertEquals(5.0, pet.totalAuxiliarySolutionMl, 0.001) // 3.0 + 2.0 mL
        assertEquals(65.0, pet.estimatedMakeUpWaterMl, 0.001) // 100 - 35

        val reduction = pet.afterTreatments.single()
        assertEquals(100.0, reduction.totalLiquorMl, 0.001)
        assertEquals(8.0, reduction.totalChemicalSolutionMl, 0.001) // 4.0 + 4.0 mL
        assertEquals(92.0, reduction.estimatedMakeUpWaterMl, 0.001)
    }

    @Test
    fun test03_polyesterCottonBlendIndependentStages() {
        val task = RecipeTask(
            taskNumber = 3,
            taskName = "Task 03 - PC 65/35 Blend",
            fiberId = "pc_blend",
            fiberName = "Polyester / Cotton (PC)",
            fiberCategory = "BLENDED",
            blended = true,
            totalFabricWeightGrams = 10.0,
            components = listOf(
                ComponentRecipe(
                    fiberName = "Polyester",
                    blendPercentage = 65.0,
                    recommendedDyeClass = "Disperse Dyes",
                    liquorRatio = 10.0,
                    dyes = listOf(DyeRow(name = "Dianix Red E-FB", dyeClass = "Disperse Dyes", dyePercent = 2.0, stockPercent = 1.0)),
                    auxiliaries = listOf(AuxiliaryRow(name = "Dispersing Agent", dosageGpl = 2.0, stockPercent = 5.0)),
                ),
                ComponentRecipe(
                    fiberName = "Cotton",
                    blendPercentage = 35.0,
                    recommendedDyeClass = "Reactive Dyes",
                    liquorRatio = 12.0,
                    dyes = listOf(DyeRow(name = "Remazol Brilliant Red 3BS", dyeClass = "Reactive Dyes", dyePercent = 2.0, stockPercent = 1.0)),
                    auxiliaries = listOf(AuxiliaryRow(name = "Wetting Agent", dosageGpl = 1.0, stockPercent = 5.0)),
                )
            )
        )

        val summary = RecipeCalculator.calculateTask(task)
        assertTrue(summary.blendPercentValid)
        assertEquals(100.0, summary.blendPercentSum, 0.001)
        assertEquals(2, summary.components.size)

        // Stage 1: Polyester = 6.5g, M:L = 1:10 -> Liquor = 65 mL
        val pet = summary.components[0]
        assertEquals(6.5, pet.componentWeightGrams, 0.001)
        assertEquals(65.0, pet.totalLiquorMl, 0.001)
        assertEquals(13.0, pet.totalDyeSolutionMl, 0.001) // 6.5 * 2 / 1
        assertEquals(2.6, pet.totalAuxiliarySolutionMl, 0.001) // (0.065 * 2) * 100 / 5
        assertEquals(49.4, pet.estimatedMakeUpWaterMl, 0.001) // 65 - 15.6

        // Stage 2: Cotton = 3.5g, M:L = 1:12 -> Liquor = 42 mL (completely independent!)
        val cotton = summary.components[1]
        assertEquals(3.5, cotton.componentWeightGrams, 0.001)
        assertEquals(42.0, cotton.totalLiquorMl, 0.001)
        assertEquals(7.0, cotton.totalDyeSolutionMl, 0.001) // 3.5 * 2 / 1
        assertEquals(0.84, cotton.totalAuxiliarySolutionMl, 0.001) // (0.042 * 1) * 100 / 5
        assertEquals(34.16, cotton.estimatedMakeUpWaterMl, 0.001) // 42 - 7.84

        // Validate invalid blend sum detection (e.g., 60 + 35 = 95%)
        val invalidBlend = task.copy(
            components = task.components.mapIndexed { idx, c -> if (idx == 0) c.copy(blendPercentage = 60.0) else c }
        )
        val invalidSummary = RecipeCalculator.calculateTask(invalidBlend)
        assertFalse(invalidSummary.blendPercentValid)
        assertTrue(invalidSummary.hasErrors)
    }

    @Test
    fun test04_multipleIndependentAfterTreatmentProcesses() {
        val task = RecipeTask(
            taskNumber = 4,
            taskName = "Task 04 - Multi After-Treatment",
            fiberName = "Cotton",
            blended = false,
            totalFabricWeightGrams = 10.0,
            components = listOf(
                ComponentRecipe(
                    fiberName = "Cotton",
                    blendPercentage = 100.0,
                    liquorRatio = 10.0,
                    afterTreatments = listOf(
                        AfterTreatmentProcess(
                            processType = AfterTreatmentType.REDUCTION,
                            liquorRatio = 10.0,
                            chemicals = listOf(
                                AuxiliaryRow(name = "Sodium Hydrosulphite", dosageGpl = 2.0, stockPercent = 5.0),
                                AuxiliaryRow(name = "Sodium Hydroxide", dosageGpl = 1.5, stockPercent = 5.0),
                            )
                        ),
                        AfterTreatmentProcess(
                            processType = AfterTreatmentType.NEUTRALIZATION,
                            liquorRatio = 12.0,
                            chemicals = listOf(
                                AuxiliaryRow(name = "Acetic Acid", dosageGpl = 1.0, stockPercent = 5.0),
                            )
                        ),
                        AfterTreatmentProcess(
                            processType = AfterTreatmentType.SOAPING,
                            liquorRatio = 15.0,
                            chemicals = listOf(
                                AuxiliaryRow(name = "Soaping Agent", dosageGpl = 2.0, stockPercent = 5.0),
                                AuxiliaryRow(name = "Non-ionic Detergent", dosageGpl = 1.0, stockPercent = 5.0),
                            )
                        ),
                    )
                )
            )
        )

        val summary = RecipeCalculator.calculateTask(task)
        val processes = summary.components.single().afterTreatments
        assertEquals(3, processes.size)

        // Reduction: 100 mL total, 4.0 + 3.0 = 7.0 mL -> 93.0 mL water
        assertEquals(100.0, processes[0].totalLiquorMl, 0.001)
        assertEquals(7.0, processes[0].totalChemicalSolutionMl, 0.001)
        assertEquals(93.0, processes[0].estimatedMakeUpWaterMl, 0.001)

        // Neutralization: 120 mL total, 0.12*1*100/5 = 2.4 mL -> 117.6 mL water
        assertEquals(120.0, processes[1].totalLiquorMl, 0.001)
        assertEquals(2.4, processes[1].totalChemicalSolutionMl, 0.001)
        assertEquals(117.6, processes[1].estimatedMakeUpWaterMl, 0.001)

        // Soaping: 150 mL total, (0.15*2*100/5)=6.0 + (0.15*1*100/5)=3.0 = 9.0 mL -> 141.0 mL water
        assertEquals(150.0, processes[2].totalLiquorMl, 0.001)
        assertEquals(9.0, processes[2].totalChemicalSolutionMl, 0.001)
        assertEquals(141.0, processes[2].estimatedMakeUpWaterMl, 0.001)
    }

    @Test
    fun test05_stockModesSolidAdditionUnitConversionsAndValidation() {
        // Direct solid addition must NEVER subtract grams from mL
        val solidSalt = AuxiliaryRow(name = "Glauber's Salt", dosageGpl = 50.0, stockPercent = 5.0, solidDirectAddition = true)
        val calcSolid = RecipeCalculator.calculateAuxiliaryRow(solidSalt, totalLiquorMl = 100.0, StockConcentrationMode.PERCENT_WV)
        assertEquals(5.0, calcSolid.chemicalMassGrams, 0.001) // 0.1 L * 50 g/L = 5g
        assertEquals(0.0, calcSolid.solutionVolumeMl, 0.001) // 0 mL added liquid!

        // g/L stock concentration mode: 10g fabric, 2% dye = 0.2g; 10 g/L stock -> 0.2 * 1000 / 10 = 20 mL
        val dyeGl = RecipeCalculator.calculateDyeRow(
            row = DyeRow(name = "Test Dye", dyePercent = 2.0, stockPercent = 10.0),
            fabricWeightGrams = 10.0,
            stockMode = StockConcentrationMode.G_PER_L,
        )
        assertEquals(20.0, dyeGl.solutionVolumeMl, 0.001)

        // Zero stock concentration rejected cleanly
        val zeroStock = RecipeCalculator.calculateDyeRow(
            row = DyeRow(name = "Zero", dyePercent = 1.0, stockPercent = 0.0),
            fabricWeightGrams = 10.0,
            stockMode = StockConcentrationMode.PERCENT_WV,
        )
        assertNotNull(zeroStock.error)

        // Unit conversion consistency
        assertEquals(2500.0, RecipeCalculator.weightFromUnitToGrams(2.5, WeightUnit.KILOGRAMS), 0.001)
        assertEquals(0.5, RecipeCalculator.mlToVolumeUnit(500.0, VolumeUnit.LITERS), 0.001)
    }

    @Test
    fun test06_docxAndXlsxOoxmlGenerationValidArchives() {
        val task = RecipeTask(
            taskNumber = 6,
            taskName = "PC Blend Export Test",
            fiberId = "pc_blend",
            fiberName = "Polyester / Cotton (PC)",
            fiberCategory = "BLENDED",
            blended = true,
            shadeName = "Red + Yellow",
            shadeHex = "#DF4E1B",
            selectedDyeClass = "Disperse Dyes + Reactive Dyes",
            totalFabricWeightGrams = 10.0,
            components = listOf(
                ComponentRecipe(
                    fiberName = "Polyester",
                    blendPercentage = 65.0,
                    recommendedDyeClass = "Disperse Dyes",
                    liquorRatio = 10.0,
                    dyes = listOf(DyeRow(name = "Dianix Red E-FB", dyeClass = "Disperse Dyes", dyePercent = 2.0, stockPercent = 1.0)),
                    auxiliaries = listOf(AuxiliaryRow(name = "Dispersing Agent", dosageGpl = 1.5, stockPercent = 5.0)),
                    afterTreatments = listOf(
                        AfterTreatmentProcess(
                            processType = AfterTreatmentType.REDUCTION,
                            liquorRatio = 10.0,
                            chemicals = listOf(AuxiliaryRow(name = "Sodium Hydrosulphite", dosageGpl = 2.0, stockPercent = 5.0))
                        )
                    )
                ),
                ComponentRecipe(
                    fiberName = "Cotton",
                    blendPercentage = 35.0,
                    recommendedDyeClass = "Reactive Dyes",
                    liquorRatio = 10.0,
                    dyes = listOf(DyeRow(name = "Remazol Brilliant Red 3BS", dyeClass = "Reactive Dyes", dyePercent = 2.0, stockPercent = 1.0)),
                    auxiliaries = listOf(AuxiliaryRow(name = "Soda Ash", dosageGpl = 10.0, stockPercent = 10.0)),
                )
            )
        )
        val summary = RecipeCalculator.calculateTask(task)
        val profile = UserProfile(fullName = "Tasnim Rahman", institution = "BUTEX", departmentCode = "WPE", studentId = "2021-1-4-018")

        // Verify DOCX archive entries & XML contents
        val docxBytes = ReportExporter.generateDocxBytes(task, summary, profile)
        assertTrue(docxBytes.size > 500)
        val docxEntries = readZipEntries(docxBytes)
        assertTrue(docxEntries.containsKey("[Content_Types].xml"))
        assertTrue(docxEntries.containsKey("word/document.xml"))
        val wordXml = docxEntries["word/document.xml"]!!
        assertTrue(wordXml.contains("DyePro"))
        assertTrue(wordXml.contains("Polyester"))
        assertTrue(wordXml.contains("Cotton"))
        assertTrue(wordXml.contains("Reduction Clearing"))

        // Verify XLSX archive entries & multi-sheet separation
        val xlsxBytes = ReportExporter.generateXlsxBytes(task, summary, profile)
        assertTrue(xlsxBytes.size > 500)
        val xlsxEntries = readZipEntries(xlsxBytes)
        assertTrue(xlsxEntries.containsKey("xl/workbook.xml"))
        assertTrue(xlsxEntries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(xlsxEntries.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(xlsxEntries.containsKey("xl/worksheets/sheet3.xml"))
        val wbXml = xlsxEntries["xl/workbook.xml"]!!
        assertTrue(wbXml.contains("Summary"))
        assertTrue(wbXml.contains("Polyester"))
        assertTrue(wbXml.contains("Cotton"))
    }

    @Test
    fun test07_reorderedDyesAndAuxiliariesPreserveOrderInSummaryAndDocx() {
        val originalDyes = listOf(
            DyeRow(name = "Alpha Yellow", dyeClass = "Reactive Dyes", dyePercent = 1.0, stockPercent = 1.0),
            DyeRow(name = "Beta Red", dyeClass = "Reactive Dyes", dyePercent = 1.5, stockPercent = 1.0),
            DyeRow(name = "Gamma Blue", dyeClass = "Reactive Dyes", dyePercent = 0.5, stockPercent = 1.0),
        )
        val reorderedDyes = listOf(originalDyes[2], originalDyes[0], originalDyes[1])

        val originalAux = listOf(
            AuxiliaryRow(name = "Wetting Agent", dosageGpl = 1.0, stockPercent = 5.0),
            AuxiliaryRow(name = "Glauber's Salt", dosageGpl = 40.0, stockPercent = 20.0),
            AuxiliaryRow(name = "Soda Ash", dosageGpl = 10.0, stockPercent = 10.0),
        )
        val reorderedAux = listOf(originalAux[1], originalAux[2], originalAux[0])

        val task = RecipeTask(
            taskNumber = 7,
            taskName = "Reorder Verification",
            fiberName = "Cotton",
            totalFabricWeightGrams = 10.0,
            components = listOf(
                ComponentRecipe(
                    fiberName = "Cotton",
                    blendPercentage = 100.0,
                    recommendedDyeClass = "Reactive Dyes",
                    liquorRatio = 10.0,
                    dyes = reorderedDyes,
                    auxiliaries = reorderedAux,
                )
            )
        )

        val summary = RecipeCalculator.calculateTask(task)
        val comp = summary.components.single()
        assertEquals(listOf("Gamma Blue", "Alpha Yellow", "Beta Red"), comp.dyes.map { it.row.name })
        assertEquals(listOf("Glauber's Salt", "Soda Ash", "Wetting Agent"), comp.auxiliaries.map { it.row.name })

        val wordXml = readZipEntries(ReportExporter.generateDocxBytes(task, summary, UserProfile(fullName = "Nadia")))["word/document.xml"]!!
        assertTrue(wordXml.indexOf("Gamma Blue") < wordXml.indexOf("Alpha Yellow"))
        assertTrue(wordXml.indexOf("Alpha Yellow") < wordXml.indexOf("Beta Red"))
        assertTrue(wordXml.indexOf("Glauber") < wordXml.indexOf("Soda Ash"))
        assertTrue(wordXml.indexOf("Soda Ash") < wordXml.indexOf("Wetting Agent"))
    }

    private fun readZipEntries(bytes: ByteArray): Map<String, String> {
        val result = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                result[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return result
    }
}
