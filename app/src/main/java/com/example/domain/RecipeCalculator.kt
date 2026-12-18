package com.example.domain

import com.example.model.AfterTreatmentProcess
import com.example.model.AuxiliaryRow
import com.example.model.ComponentRecipe
import com.example.model.DyeRow
import com.example.model.RecipeTask
import com.example.model.StockConcentrationMode
import com.example.model.VolumeUnit
import com.example.model.WeightUnit
import kotlin.math.abs

enum class IssueSeverity { ERROR, WARNING }

data class ValidationIssue(
    val field: String,
    val message: String,
    val severity: IssueSeverity = IssueSeverity.ERROR,
)

data class CalculatedDyeRow(
    val row: DyeRow,
    val dyeMassGrams: Double,
    val solutionVolumeMl: Double,
    val estimatedCost: Double,
    val formulaBreakdown: String,
    val error: String? = null,
)

data class CalculatedAuxiliaryRow(
    val row: AuxiliaryRow,
    val chemicalMassGrams: Double,
    val solutionVolumeMl: Double,
    val formulaBreakdown: String,
    val error: String? = null,
)

data class CalculatedAfterTreatment(
    val process: AfterTreatmentProcess,
    val fabricWeightGrams: Double,
    val totalLiquorMl: Double,
    val chemicals: List<CalculatedAuxiliaryRow>,
    val totalChemicalSolutionMl: Double,
    val totalSolidMassGrams: Double,
    val estimatedMakeUpWaterMl: Double,
    val containsDirectSolidAddition: Boolean,
    val issues: List<ValidationIssue>,
)

data class CalculatedComponentRecipe(
    val component: ComponentRecipe,
    val componentWeightGrams: Double,
    val totalLiquorMl: Double,
    val dyes: List<CalculatedDyeRow>,
    val auxiliaries: List<CalculatedAuxiliaryRow>,
    val totalDyeMassGrams: Double,
    val totalDyeSolutionMl: Double,
    val totalAuxiliaryMassGrams: Double,
    val totalAuxiliarySolutionMl: Double,
    val totalDirectSolidMassGrams: Double,
    val totalChemicalSolutionMl: Double,
    val estimatedMakeUpWaterMl: Double,
    val totalEstimatedDyeCost: Double,
    val containsDirectSolidAddition: Boolean,
    val afterTreatments: List<CalculatedAfterTreatment>,
    val issues: List<ValidationIssue>,
)

data class CalculatedTaskSummary(
    val totalFabricWeightGrams: Double,
    val blendPercentSum: Double,
    val blendPercentValid: Boolean,
    val components: List<CalculatedComponentRecipe>,
    val issues: List<ValidationIssue>,
) {
    val hasErrors: Boolean
        get() = issues.any { it.severity == IssueSeverity.ERROR } ||
            components.any { c ->
                c.issues.any { it.severity == IssueSeverity.ERROR } ||
                    c.afterTreatments.any { at -> at.issues.any { it.severity == IssueSeverity.ERROR } }
            }
}

object RecipeCalculator {

    // --- Unit Conversion ---

    fun weightFromUnitToGrams(value: Double, unit: WeightUnit): Double =
        value * unit.gramsPerUnit

    fun gramsToUnit(grams: Double, unit: WeightUnit): Double =
        grams / unit.gramsPerUnit

    fun mlToVolumeUnit(ml: Double, unit: VolumeUnit): Double =
        ml / unit.mlPerUnit

    fun formatValue(value: Double, decimals: Int = 2): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        return String.format(java.util.Locale.US, "%.${decimals}f", value)
    }

    fun formatWeight(grams: Double, unit: WeightUnit): String {
        val converted = gramsToUnit(grams, unit)
        val decimals = when (unit) {
            WeightUnit.KILOGRAMS -> 4
            WeightUnit.GRAMS -> 2
            WeightUnit.MILLIGRAMS -> 1
        }
        return "${formatValue(converted, decimals)} ${unit.symbol}"
    }

    fun formatVolume(ml: Double, unit: VolumeUnit): String {
        val converted = mlToVolumeUnit(ml, unit)
        val decimals = if (unit == VolumeUnit.LITERS) 3 else 2
        return "${formatValue(converted, decimals)} ${unit.symbol}"
    }

    // --- Core Dyeing Formulas ---

    /**
     * Component Weight (g) = Total Fabric Weight (g) × Blend % / 100
     */
    fun calculateComponentWeightGrams(
        totalFabricWeightGrams: Double,
        blendPercentage: Double,
        isBlended: Boolean,
    ): Double {
        if (totalFabricWeightGrams < 0.0) return 0.0
        if (!isBlended) return totalFabricWeightGrams
        if (blendPercentage < 0.0) return 0.0
        return totalFabricWeightGrams * blendPercentage / 100.0
    }

    /**
     * Total Liquor Volume (mL) = Fabric Component Weight (g) × Liquor Ratio (L)
     */
    fun calculateTotalLiquorMl(fabricWeightGrams: Double, liquorRatio: Double): Double {
        if (fabricWeightGrams <= 0.0 || liquorRatio <= 0.0) return 0.0
        return fabricWeightGrams * liquorRatio
    }

    /**
     * Dye Mass (g) = Fabric Weight (g) × Dye % / 100
     *
     * Stock Solution Volume (mL):
     * - % w/v (g per 100 mL): Dye Mass (g) × 100 / Stock % = (Weight × Dye %) / Stock %
     * - g/L   (g per 1000 mL): Dye Mass (g) × 1000 / Stock (g/L)
     */
    fun calculateDyeRow(
        row: DyeRow,
        fabricWeightGrams: Double,
        stockMode: StockConcentrationMode,
    ): CalculatedDyeRow {
        val error = when {
            fabricWeightGrams <= 0.0 -> "Fabric weight must be greater than 0 g."
            row.dyePercent < 0.0 -> "Dye percentage cannot be negative."
            row.dyePercent > 100.0 -> "Dye percentage exceeds 100%."
            row.stockPercent <= 0.0 -> "Stock concentration must be greater than 0."
            else -> null
        }

        if (error != null) {
            return CalculatedDyeRow(
                row = row,
                dyeMassGrams = 0.0,
                solutionVolumeMl = 0.0,
                estimatedCost = 0.0,
                formulaBreakdown = error,
                error = error,
            )
        }

        val dyeMassGrams = fabricWeightGrams * row.dyePercent / 100.0
        val solutionVolumeMl = when (stockMode) {
            StockConcentrationMode.PERCENT_WV -> (dyeMassGrams * 100.0) / row.stockPercent
            StockConcentrationMode.G_PER_L -> (dyeMassGrams * 1000.0) / row.stockPercent
        }
        val estimatedCost = if (row.unitPricePerKg > 0.0) {
            (dyeMassGrams / 1000.0) * row.unitPricePerKg
        } else {
            0.0
        }

        val breakdown = when (stockMode) {
            StockConcentrationMode.PERCENT_WV ->
                "Mass = ${formatValue(fabricWeightGrams)}g × ${formatValue(row.dyePercent)}% / 100 = ${formatValue(dyeMassGrams, 4)}g; " +
                    "Vol = (${formatValue(dyeMassGrams, 4)}g × 100) / ${formatValue(row.stockPercent)}% w/v = ${formatValue(solutionVolumeMl)} mL"
            StockConcentrationMode.G_PER_L ->
                "Mass = ${formatValue(fabricWeightGrams)}g × ${formatValue(row.dyePercent)}% / 100 = ${formatValue(dyeMassGrams, 4)}g; " +
                    "Vol = (${formatValue(dyeMassGrams, 4)}g × 1000) / ${formatValue(row.stockPercent)} g/L = ${formatValue(solutionVolumeMl)} mL"
        }

        return CalculatedDyeRow(
            row = row,
            dyeMassGrams = dyeMassGrams,
            solutionVolumeMl = solutionVolumeMl,
            estimatedCost = estimatedCost,
            formulaBreakdown = breakdown,
            error = null,
        )
    }

    /**
     * Chemical Mass (g) = (Total Liquor (mL) / 1000) × Dosage (g/L)
     *
     * If added via liquid stock solution:
     * - % w/v (g per 100 mL): Solution Volume (mL) = Chemical Mass (g) × 100 / Stock %
     * - g/L   (g per 1000 mL): Solution Volume (mL) = Chemical Mass (g) × 1000 / Stock (g/L)
     *
     * If added directly as a weighed solid (solidDirectAddition == true):
     * - Liquid stock volume is 0.0 mL (never add grams directly to milliliters!).
     */
    fun calculateAuxiliaryRow(
        row: AuxiliaryRow,
        totalLiquorMl: Double,
        stockMode: StockConcentrationMode,
    ): CalculatedAuxiliaryRow {
        val error = when {
            totalLiquorMl <= 0.0 -> "Total liquor must be greater than 0 mL."
            row.dosageGpl < 0.0 -> "Chemical dosage cannot be negative."
            !row.solidDirectAddition && row.stockPercent <= 0.0 -> "Stock concentration must be greater than 0."
            else -> null
        }

        if (error != null) {
            return CalculatedAuxiliaryRow(
                row = row,
                chemicalMassGrams = 0.0,
                solutionVolumeMl = 0.0,
                formulaBreakdown = error,
                error = error,
            )
        }

        val totalLiquorLiters = totalLiquorMl / 1000.0
        val chemicalMassGrams = totalLiquorLiters * row.dosageGpl

        if (row.solidDirectAddition) {
            val breakdown =
                "Direct Solid: Mass = (${formatValue(totalLiquorMl)} mL / 1000) × ${formatValue(row.dosageGpl)} g/L = " +
                    "${formatValue(chemicalMassGrams, 3)} g (solid weighed directly; 0 mL stock liquid added)"
            return CalculatedAuxiliaryRow(
                row = row,
                chemicalMassGrams = chemicalMassGrams,
                solutionVolumeMl = 0.0,
                formulaBreakdown = breakdown,
                error = null,
            )
        }

        val solutionVolumeMl = when (stockMode) {
            StockConcentrationMode.PERCENT_WV -> (chemicalMassGrams * 100.0) / row.stockPercent
            StockConcentrationMode.G_PER_L -> (chemicalMassGrams * 1000.0) / row.stockPercent
        }

        val breakdown = when (stockMode) {
            StockConcentrationMode.PERCENT_WV ->
                "Mass = ${formatValue(totalLiquorLiters, 3)}L × ${formatValue(row.dosageGpl)} g/L = ${formatValue(chemicalMassGrams, 4)}g; " +
                    "Vol = (${formatValue(chemicalMassGrams, 4)}g × 100) / ${formatValue(row.stockPercent)}% w/v = ${formatValue(solutionVolumeMl)} mL"
            StockConcentrationMode.G_PER_L ->
                "Mass = ${formatValue(totalLiquorLiters, 3)}L × ${formatValue(row.dosageGpl)} g/L = ${formatValue(chemicalMassGrams, 4)}g; " +
                    "Vol = (${formatValue(chemicalMassGrams, 4)}g × 1000) / ${formatValue(row.stockPercent)} g/L = ${formatValue(solutionVolumeMl)} mL"
        }

        return CalculatedAuxiliaryRow(
            row = row,
            chemicalMassGrams = chemicalMassGrams,
            solutionVolumeMl = solutionVolumeMl,
            formulaBreakdown = breakdown,
            error = null,
        )
    }

    fun calculateAfterTreatment(
        process: AfterTreatmentProcess,
        fabricWeightGrams: Double,
        stockMode: StockConcentrationMode,
    ): CalculatedAfterTreatment {
        val issues = mutableListOf<ValidationIssue>()
        if (fabricWeightGrams <= 0.0) {
            issues += ValidationIssue("fabricWeight", "Fabric weight must be positive.", IssueSeverity.ERROR)
        }
        if (process.liquorRatio <= 0.0) {
            issues += ValidationIssue("liquorRatio", "${process.processType.displayName}: Liquor ratio must be > 0.", IssueSeverity.ERROR)
        }

        val totalLiquorMl = calculateTotalLiquorMl(fabricWeightGrams, process.liquorRatio)
        val calculatedChemicals = process.chemicals.map { chem ->
            calculateAuxiliaryRow(chem, totalLiquorMl, stockMode)
        }
        calculatedChemicals.forEach { calc ->
            if (calc.error != null) {
                issues += ValidationIssue(calc.row.name.ifBlank { "Chemical" }, calc.error, IssueSeverity.ERROR)
            }
        }

        val totalChemSolutionMl = calculatedChemicals.sumOf { it.solutionVolumeMl }
        val totalSolidMassGrams = calculatedChemicals
            .filter { it.row.solidDirectAddition }
            .sumOf { it.chemicalMassGrams }
        val containsSolid = calculatedChemicals.any { it.row.solidDirectAddition && it.chemicalMassGrams > 0.0 }
        val estimatedWater = totalLiquorMl - totalChemSolutionMl + process.manualWaterAdjustmentMl

        if (totalLiquorMl > 0.0 && estimatedWater < 0.0) {
            issues += ValidationIssue(
                "water",
                "${process.processType.displayName}: Added liquid stock (${formatValue(totalChemSolutionMl)} mL) exceeds total liquor (${formatValue(totalLiquorMl)} mL). Increase stock concentration or liquor ratio.",
                IssueSeverity.WARNING
            )
        }

        return CalculatedAfterTreatment(
            process = process,
            fabricWeightGrams = fabricWeightGrams,
            totalLiquorMl = totalLiquorMl,
            chemicals = calculatedChemicals,
            totalChemicalSolutionMl = totalChemSolutionMl,
            totalSolidMassGrams = totalSolidMassGrams,
            estimatedMakeUpWaterMl = estimatedWater,
            containsDirectSolidAddition = containsSolid,
            issues = issues,
        )
    }

    fun calculateComponent(
        component: ComponentRecipe,
        totalFabricWeightGrams: Double,
        isBlended: Boolean,
    ): CalculatedComponentRecipe {
        val issues = mutableListOf<ValidationIssue>()
        if (totalFabricWeightGrams <= 0.0) {
            issues += ValidationIssue("totalFabricWeight", "Enter a fabric sample weight greater than 0 g.", IssueSeverity.ERROR)
        }
        if (isBlended && (component.blendPercentage <= 0.0 || component.blendPercentage > 100.0)) {
            issues += ValidationIssue("blendPercentage", "${component.fiberName}: Blend percentage must be between 0 and 100%.", IssueSeverity.ERROR)
        }
        if (component.liquorRatio <= 0.0) {
            issues += ValidationIssue("liquorRatio", "${component.fiberName}: Liquor ratio must be greater than 0.", IssueSeverity.ERROR)
        }

        val componentWeightGrams = calculateComponentWeightGrams(
            totalFabricWeightGrams = totalFabricWeightGrams,
            blendPercentage = component.blendPercentage,
            isBlended = isBlended,
        )
        val totalLiquorMl = calculateTotalLiquorMl(componentWeightGrams, component.liquorRatio)

        val calculatedDyes = component.dyes.map { dye ->
            calculateDyeRow(dye, componentWeightGrams, component.stockConcentrationMode)
        }
        calculatedDyes.forEach { calc ->
            if (calc.error != null) {
                issues += ValidationIssue(calc.row.name.ifBlank { "Dye" }, calc.error, IssueSeverity.ERROR)
            }
        }

        val calculatedAuxiliaries = component.auxiliaries.map { aux ->
            calculateAuxiliaryRow(aux, totalLiquorMl, component.stockConcentrationMode)
        }
        calculatedAuxiliaries.forEach { calc ->
            if (calc.error != null) {
                issues += ValidationIssue(calc.row.name.ifBlank { "Auxiliary" }, calc.error, IssueSeverity.ERROR)
            }
        }

        val totalDyeMassGrams = calculatedDyes.sumOf { it.dyeMassGrams }
        val totalDyeSolutionMl = calculatedDyes.sumOf { it.solutionVolumeMl }
        val totalAuxMassGrams = calculatedAuxiliaries.sumOf { it.chemicalMassGrams }
        val totalAuxSolutionMl = calculatedAuxiliaries.sumOf { it.solutionVolumeMl }
        val totalDirectSolidMassGrams = calculatedAuxiliaries
            .filter { it.row.solidDirectAddition }
            .sumOf { it.chemicalMassGrams }
        val containsDirectSolid = calculatedAuxiliaries.any { it.row.solidDirectAddition && it.chemicalMassGrams > 0.0 }
        val totalChemicalSolutionMl = totalDyeSolutionMl + totalAuxSolutionMl
        val estimatedMakeUpWaterMl = totalLiquorMl - totalChemicalSolutionMl + component.manualWaterAdjustmentMl
        val totalCost = calculatedDyes.sumOf { it.estimatedCost }

        if (totalLiquorMl > 0.0 && estimatedMakeUpWaterMl < 0.0) {
            issues += ValidationIssue(
                "makeUpWater",
                "${component.fiberName}: Total added liquid solution (${formatValue(totalChemicalSolutionMl)} mL) exceeds total liquor (${formatValue(totalLiquorMl)} mL). Use higher stock concentration or solid salt addition.",
                IssueSeverity.WARNING
            )
        }

        if (containsDirectSolid) {
            issues += ValidationIssue(
                "solidDisplacement",
                "${component.fiberName}: Direct solid addition (${formatValue(totalDirectSolidMassGrams, 2)} g) detected. Solid grams are NOT subtracted from mL; water volume is an estimate—adjust if displacement is significant.",
                IssueSeverity.WARNING
            )
        }

        val calculatedAfterTreatments = component.afterTreatments.map { at ->
            calculateAfterTreatment(at, componentWeightGrams, component.stockConcentrationMode)
        }

        return CalculatedComponentRecipe(
            component = component,
            componentWeightGrams = componentWeightGrams,
            totalLiquorMl = totalLiquorMl,
            dyes = calculatedDyes,
            auxiliaries = calculatedAuxiliaries,
            totalDyeMassGrams = totalDyeMassGrams,
            totalDyeSolutionMl = totalDyeSolutionMl,
            totalAuxiliaryMassGrams = totalAuxMassGrams,
            totalAuxiliarySolutionMl = totalAuxSolutionMl,
            totalDirectSolidMassGrams = totalDirectSolidMassGrams,
            totalChemicalSolutionMl = totalChemicalSolutionMl,
            estimatedMakeUpWaterMl = estimatedMakeUpWaterMl,
            totalEstimatedDyeCost = totalCost,
            containsDirectSolidAddition = containsDirectSolid,
            afterTreatments = calculatedAfterTreatments,
            issues = issues,
        )
    }

    fun calculateTask(task: RecipeTask): CalculatedTaskSummary {
        val issues = mutableListOf<ValidationIssue>()
        if (task.totalFabricWeightGrams <= 0.0) {
            issues += ValidationIssue("fabricWeight", "Fabric sample weight must be greater than 0 g.", IssueSeverity.ERROR)
        }
        val blendSum = if (task.blended) {
            task.components.sumOf { it.blendPercentage }
        } else {
            100.0
        }
        val blendValid = !task.blended || abs(blendSum - 100.0) <= 0.01
        if (task.blended && !blendValid) {
            issues += ValidationIssue(
                "blendTotal",
                "Blend percentages total ${formatValue(blendSum)}% — they must equal exactly 100.0%.",
                IssueSeverity.ERROR
            )
        }

        val calculatedComponents = task.components.map { comp ->
            calculateComponent(
                component = comp,
                totalFabricWeightGrams = task.totalFabricWeightGrams,
                isBlended = task.blended,
            )
        }

        return CalculatedTaskSummary(
            totalFabricWeightGrams = task.totalFabricWeightGrams,
            blendPercentSum = blendSum,
            blendPercentValid = blendValid,
            components = calculatedComponents,
            issues = issues,
        )
    }
}
