package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

enum class FiberCategory(val displayTitle: String, val subtitle: String) {
    NATURAL("Natural Fibers", "Plant cellulosic & animal protein fibers"),
    SYNTHETIC("Synthetic Fibers", "Petrochemical melt/dry/wet-spun polymers"),
    BLENDED("Blended Fabrics", "Multi-component industrial fiber blends"),
    REGENERATED("Regenerated Fibers", "Man-made cellulosic & cellulose-ester fibers (distinct from petroleum synthetics)"),
}

data class BlendComponentSpec(
    val fiberName: String,
    val defaultPercent: Double,
    val defaultDyeClass: String,
    val defaultLiquorRatio: Double = 10.0,
)

data class FiberOption(
    val id: String,
    val name: String,
    val category: FiberCategory,
    val shortDescription: String,
    val chemicalNature: String,
    val iconKey: String,
    val defaultComponents: List<BlendComponentSpec>,
)

enum class ShadeMode(val label: String) {
    SOLID("Solid Shade"),
    COMBINED("Combined Shade"),
    CUSTOM("Custom Shade"),
}

data class ShadeSwatch(
    val name: String,
    val hex: String,
    val family: String,
)

data class CombinedShadePreset(
    val name: String,
    val components: List<String>,
    val previewHex: String,
    val note: String,
)

enum class DyeQualityTier(val label: String) {
    HIGH("High Fastness"),
    STANDARD("Standard Lab"),
    ECONOMY("Economy"),
}

enum class DyeAvailability(val label: String) {
    COMMON_LAB("Common Lab Stock"),
    COMMERCIAL("Commercial Bulk"),
    SPECIALTY("Specialty Order"),
}

data class DyeSuggestion(
    val id: String,
    val name: String,
    val dyeClass: String,
    val suitableFibers: List<String>,
    val compatibleShades: List<String>,
    val applicationMethod: String,
    val processingInfo: String,
    val supplier: String,
    val qualityTier: DyeQualityTier,
    val availability: DyeAvailability,
    val priceNote: String,
    val sourceReference: String,
    val lastUpdated: String,
    val recommendedAfterTreatments: List<AfterTreatmentType>,
)

enum class StockConcentrationMode(val code: String, val label: String, val unitSuffix: String) {
    PERCENT_WV("PERCENT_WV", "% w/v (g / 100 mL)", "% w/v"),
    G_PER_L("G_PER_L", "g/L (g / 1000 mL)", "g/L");

    companion object {
        fun fromCode(code: String): StockConcentrationMode =
            entries.firstOrNull { it.code == code } ?: PERCENT_WV
    }
}

enum class WeightUnit(val symbol: String, val gramsPerUnit: Double) {
    GRAMS("g", 1.0),
    KILOGRAMS("kg", 1000.0),
    MILLIGRAMS("mg", 0.001);

    companion object {
        fun fromSymbol(symbol: String): WeightUnit =
            entries.firstOrNull { it.symbol == symbol } ?: GRAMS
    }
}

enum class VolumeUnit(val symbol: String, val mlPerUnit: Double) {
    MILLILITERS("mL", 1.0),
    LITERS("L", 1000.0);

    companion object {
        fun fromSymbol(symbol: String): VolumeUnit =
            entries.firstOrNull { it.symbol == symbol } ?: MILLILITERS
    }
}

enum class AfterTreatmentType(
    val code: String,
    val displayName: String,
    val description: String,
    val typicalUse: String,
) {
    REDUCTION(
        code = "REDUCTION",
        displayName = "Reduction Clearing",
        description = "Removes unfixed surface disperse dye from polyester or reduces vat dye.",
        typicalUse = "Essential for dark/medium Disperse dyed Polyester; Vat dye reduction."
    ),
    OXIDATION(
        code = "OXIDATION",
        displayName = "Oxidation",
        description = "Converts leuco vat or sulphur dyes back into insoluble pigment inside the fiber.",
        typicalUse = "Required for Vat dyes and Sulphur dyes on cellulosic fibers."
    ),
    NEUTRALIZATION(
        code = "NEUTRALIZATION",
        displayName = "Neutralization",
        description = "Adjusts fabric pH to neutral (6.5–7.0) after alkaline dyeing or reduction clearing.",
        typicalUse = "Recommended after Reactive, Vat, Sulphur dyeing, or alkaline Reduction."
    ),
    SOAPING(
        code = "SOAPING",
        displayName = "Soaping / Wash-Off",
        description = "Boils off hydrolyzed or unfixed surface dyes to achieve wash & rub fastness.",
        typicalUse = "Standard for Reactive, Vat, and Sulphur dyed cellulosic fabrics."
    );

    companion object {
        fun fromCode(code: String): AfterTreatmentType? =
            entries.firstOrNull { it.code == code }
    }
}

data class AuxiliarySuggestion(
    val name: String,
    val functionNote: String,
    val defaultStockPercent: Double = 5.0,
    val typicalDosageHint: String = "Editable (g/L)",
)

data class DyeRow(
    val rowId: String = UUID.randomUUID().toString().take(8),
    val name: String = "",
    val dyeClass: String = "",
    val dyePercent: Double = 1.0,
    val stockPercent: Double = 1.0,
    val unitPricePerKg: Double = 0.0,
    val supplier: String = "",
)

data class AuxiliaryRow(
    val rowId: String = UUID.randomUUID().toString().take(8),
    val name: String = "",
    val dosageGpl: Double = 1.0,
    val stockPercent: Double = 5.0,
    val solidDirectAddition: Boolean = false,
)

data class AfterTreatmentProcess(
    val processType: AfterTreatmentType = AfterTreatmentType.NEUTRALIZATION,
    val liquorRatio: Double = 10.0,
    val manualWaterAdjustmentMl: Double = 0.0,
    val chemicals: List<AuxiliaryRow> = emptyList(),
)

data class ComponentRecipe(
    val componentId: String = UUID.randomUUID().toString().take(8),
    val fiberName: String = "Cotton",
    val blendPercentage: Double = 100.0,
    val recommendedDyeClass: String = "Reactive Dyes",
    val liquorRatio: Double = 10.0,
    val stockConcentrationMode: StockConcentrationMode = StockConcentrationMode.PERCENT_WV,
    val manualWaterAdjustmentMl: Double = 0.0,
    val selectedDyeNames: List<String> = emptyList(),
    val dyes: List<DyeRow> = emptyList(),
    val auxiliaries: List<AuxiliaryRow> = emptyList(),
    val afterTreatments: List<AfterTreatmentProcess> = emptyList(),
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val institution: String = "",
    val departmentCode: String = "",
    val studentId: String = "",
    val batch: String = "",
    val rollNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class RecipeTask(
    val id: String = "",
    val userId: String = "",
    val taskNumber: Int = 1,
    val taskName: String = "Task 01",
    val currentStep: Int = 0,
    val fiberId: String = "",
    val fiberName: String = "",
    val fiberCategory: String = "",
    val blended: Boolean = false,
    val shadeMode: ShadeMode = ShadeMode.SOLID,
    val shadeName: String = "",
    val shadeHex: String = "#006A4E",
    val selectedColors: List<String> = emptyList(),
    val selectedDyeClass: String = "",
    val totalFabricWeightGrams: Double = 10.0,
    val weightDisplayUnit: WeightUnit = WeightUnit.GRAMS,
    val volumeDisplayUnit: VolumeUnit = VolumeUnit.MILLILITERS,
    val components: List<ComponentRecipe> = emptyList(),
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
