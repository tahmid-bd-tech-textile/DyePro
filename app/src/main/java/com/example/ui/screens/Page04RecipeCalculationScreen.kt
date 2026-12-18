package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CalculatedAuxiliaryRow
import com.example.domain.CalculatedDyeRow
import com.example.domain.CalculatedTaskSummary
import com.example.domain.RecipeCalculator
import com.example.domain.TextileDatabase
import com.example.model.AuxiliaryRow
import com.example.model.DyeRow
import com.example.model.RecipeTask
import com.example.model.StockConcentrationMode
import com.example.model.VolumeUnit
import com.example.model.WeightUnit
import com.example.ui.components.AutocompleteInputField
import com.example.ui.components.DecimalNumberField
import com.example.ui.components.FormulaInfoDialog
import com.example.ui.components.LabSectionCard
import com.example.ui.components.ReorderableItemList
import com.example.ui.components.ValidationIssuesCard
import com.example.ui.theme.JetBrainsMonoFamily

private enum class FormulaTopic { LIQUOR, DYE, AUXILIARY, WATER }

@Composable
fun Page04RecipeCalculationScreen(
    task: RecipeTask,
    summary: CalculatedTaskSummary,
    onUpdateTotalWeight: (Double) -> Unit,
    onChangeWeightUnit: (WeightUnit) -> Unit,
    onChangeVolumeUnit: (VolumeUnit) -> Unit,
    onUpdateBlendPercent: (componentIndex: Int, percent: Double) -> Unit,
    onAddBlendComponent: (fiberName: String, dyeClass: String) -> Unit,
    onRemoveBlendComponent: (componentIndex: Int) -> Unit,
    onUpdateLiquorRatio: (componentIndex: Int, ratio: Double) -> Unit,
    onUpdateStockMode: (componentIndex: Int, mode: StockConcentrationMode) -> Unit,
    onUpdateWaterAdjustment: (componentIndex: Int, adjustmentMl: Double) -> Unit,
    onAddDyeRow: (componentIndex: Int) -> Unit,
    onRemoveDyeRow: (componentIndex: Int, rowId: String) -> Unit,
    onUpdateDyeRow: (componentIndex: Int, row: DyeRow) -> Unit,
    onReorderDyes: (componentIndex: Int, fromIndex: Int, toIndex: Int) -> Unit,
    onAddAuxiliaryRow: (componentIndex: Int) -> Unit,
    onRemoveAuxiliaryRow: (componentIndex: Int, rowId: String) -> Unit,
    onUpdateAuxiliaryRow: (componentIndex: Int, row: AuxiliaryRow) -> Unit,
    onReorderAuxiliaries: (componentIndex: Int, fromIndex: Int, toIndex: Int) -> Unit,
    onResetComponent: (componentIndex: Int) -> Unit,
    onBack: () -> Unit,
    onProceedNext: () -> Unit,
) {
    var activeCompIdx by remember(task.components.size) { mutableIntStateOf(0) }
    val safeCompIdx = activeCompIdx.coerceIn(0, (task.components.size - 1).coerceAtLeast(0))
    val activeCalc = summary.components.getOrNull(safeCompIdx)

    var activeFormulaTopic by remember { mutableStateOf<FormulaTopic?>(null) }
    var showAddBlendDialog by remember { mutableStateOf(false) }

    val dyeSuggestionsList = remember(activeCalc?.component?.fiberName) {
        val fiberName = activeCalc?.component?.fiberName.orEmpty()
        TextileDatabase.recommendDyesForComponent(fiberName, task.selectedColors, task.shadeName)
            .map { it.name }
    }
    val auxSuggestionsList = remember { TextileDatabase.auxiliaries.map { it.name } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Independent Blended Fabric Workspace Switcher
        if (task.blended && task.components.size > 1) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
                Column {
                    Text(
                        text = "INDEPENDENT BLEND WORKSPACES — SEPARATE DYEING STAGES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp),
                    )
                    PrimaryScrollableTabRow(selectedTabIndex = safeCompIdx, edgePadding = 16.dp) {
                        summary.components.forEachIndexed { idx, calc ->
                            Tab(
                                selected = idx == safeCompIdx,
                                onClick = { activeCompIdx = idx },
                                text = {
                                    Text(
                                        "Workspace 0${idx + 1}: ${calc.component.fiberName} (${RecipeCalculator.formatValue(calc.componentWeightGrams)}g)"
                                    )
                                },
                                modifier = Modifier.testTag("recipe_workspace_tab_$idx")
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Recipe Calculation",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "All values recalculate live. Long-press and drag any dye or chemical to reorder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (summary.issues.isNotEmpty()) {
                item { ValidationIssuesCard(issues = summary.issues) }
            }

            // =================================================================
            // SECTION 01 — Fabric Weight, Blend Composition & Liquor Ratio
            // =================================================================
            item {
                LabSectionCard(
                    title = "SECTION 01 — Fabric Weight & Liquor",
                    subtitle = "Enter sample weight, verify blend split, and configure liquor ratio (M:L).",
                    onFormulaInfoClick = { activeFormulaTopic = FormulaTopic.LIQUOR },
                ) {
                    val displayedWeight = RecipeCalculator.gramsToUnit(
                        task.totalFabricWeightGrams,
                        task.weightDisplayUnit
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DecimalNumberField(
                            value = displayedWeight,
                            onValueChange = onUpdateTotalWeight,
                            label = "Fabric Sample Weight",
                            suffix = task.weightDisplayUnit.symbol,
                            isError = task.totalFabricWeightGrams <= 0.0,
                            modifier = Modifier.weight(1f),
                            testTagName = "fabric_weight_input",
                        )
                        // Unit switcher
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            WeightUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = task.weightDisplayUnit == unit,
                                    onClick = { onChangeWeightUnit(unit) },
                                    label = { Text(unit.symbol) },
                                    modifier = Modifier.testTag("weight_unit_${unit.symbol}")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Volume Display Unit Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Volume Display Unit:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VolumeUnit.entries.forEach { vu ->
                                FilterChip(
                                    selected = task.volumeDisplayUnit == vu,
                                    onClick = { onChangeVolumeUnit(vu) },
                                    label = { Text(vu.symbol) },
                                    modifier = Modifier.testTag("volume_unit_${vu.symbol}")
                                )
                            }
                        }
                    }

                    // Blend Composition Panel (shown automatically for blended fabrics)
                    if (task.blended) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Blend Composition (Must Equal 100%)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Total: ${RecipeCalculator.formatValue(summary.blendPercentSum, 1)}% " +
                                        if (summary.blendPercentValid) "✓ Valid" else "⚠ Must be 100%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = if (summary.blendPercentValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                            }
                            if (task.components.size < 6) {
                                TextButton(
                                    onClick = { showAddBlendDialog = true },
                                    modifier = Modifier.testTag("add_blend_component_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Fiber")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        summary.components.forEachIndexed { idx, calc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = calc.component.fiberName,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "Weight: ${RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                DecimalNumberField(
                                    value = calc.component.blendPercentage,
                                    onValueChange = { onUpdateBlendPercent(idx, it) },
                                    label = "Blend %",
                                    suffix = "%",
                                    isError = !summary.blendPercentValid,
                                    modifier = Modifier.width(120.dp),
                                    testTagName = "blend_percent_input_$idx",
                                )
                                if (task.components.size > 2) {
                                    IconButton(onClick = { onRemoveBlendComponent(idx) }) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove ${calc.component.fiberName}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Active Component Liquor Ratio & Stock Mode
                    if (activeCalc != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (task.blended) "Stage ${safeCompIdx + 1}: ${activeCalc.component.fiberName} Bath Parameters"
                            else "${activeCalc.component.fiberName} Bath Parameters",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DecimalNumberField(
                                value = activeCalc.component.liquorRatio,
                                onValueChange = { onUpdateLiquorRatio(safeCompIdx, it) },
                                label = "Liquor Ratio (1:L)",
                                suffix = "L",
                                isError = activeCalc.component.liquorRatio <= 0.0,
                                modifier = Modifier.weight(1f),
                                testTagName = "liquor_ratio_input",
                            )
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Total Liquor Volume",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = RecipeCalculator.formatVolume(activeCalc.totalLiquorMl, task.volumeDisplayUnit),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Stock Concentration Convention:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StockConcentrationMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = activeCalc.component.stockConcentrationMode == mode,
                                    onClick = { onUpdateStockMode(safeCompIdx, mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("stock_mode_${mode.code.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            if (activeCalc != null) {
                if (activeCalc.issues.isNotEmpty()) {
                    item { ValidationIssuesCard(issues = activeCalc.issues) }
                }

                // =================================================================
                // SECTION 02 — Dye Amount Calculation (Long-Press Reorderable)
                // =================================================================
                item {
                    LabSectionCard(
                        title = "Dyes",
                        subtitle = "Fabric weight ${RecipeCalculator.formatValue(activeCalc.componentWeightGrams)} g • Long-press to drag and reorder",
                        badgeText = activeCalc.component.recommendedDyeClass,
                        onFormulaInfoClick = { activeFormulaTopic = FormulaTopic.DYE },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ReorderableItemList(
                                items = activeCalc.dyes,
                                keySelector = { it.row.rowId },
                                onMove = { from, to -> onReorderDyes(safeCompIdx, from, to) },
                                spacing = 12.dp,
                            ) { idx, calcDye, isDragging, _ ->
                                DyeCalculationRowCard(
                                    index = idx,
                                    calcDye = calcDye,
                                    stockMode = activeCalc.component.stockConcentrationMode,
                                    volumeUnit = task.volumeDisplayUnit,
                                    suggestions = dyeSuggestionsList,
                                    isDragging = isDragging,
                                    onChange = { updated -> onUpdateDyeRow(safeCompIdx, updated) },
                                    onRemove = { onRemoveDyeRow(safeCompIdx, calcDye.row.rowId) },
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = { onAddDyeRow(safeCompIdx) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("add_dye_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Dye")
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Total Dye Solution",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = RecipeCalculator.formatVolume(activeCalc.totalDyeSolutionMl, task.volumeDisplayUnit),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                // =================================================================
                // SECTION 03 — Auxiliary Chemical Calculation (Long-Press Reorderable)
                // =================================================================
                item {
                    LabSectionCard(
                        title = "Auxiliary Chemicals",
                        subtitle = "Total liquor ${RecipeCalculator.formatValue(activeCalc.totalLiquorMl)} mL • Long-press to drag and reorder",
                        onFormulaInfoClick = { activeFormulaTopic = FormulaTopic.AUXILIARY },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ReorderableItemList(
                                items = activeCalc.auxiliaries,
                                keySelector = { it.row.rowId },
                                onMove = { from, to -> onReorderAuxiliaries(safeCompIdx, from, to) },
                                spacing = 12.dp,
                            ) { idx, calcAux, isDragging, _ ->
                                AuxiliaryCalculationRowCard(
                                    index = idx,
                                    calcAux = calcAux,
                                    stockMode = activeCalc.component.stockConcentrationMode,
                                    volumeUnit = task.volumeDisplayUnit,
                                    suggestions = auxSuggestionsList,
                                    isDragging = isDragging,
                                    onChange = { updated -> onUpdateAuxiliaryRow(safeCompIdx, updated) },
                                    onRemove = { onRemoveAuxiliaryRow(safeCompIdx, calcAux.row.rowId) },
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = { onAddAuxiliaryRow(safeCompIdx) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("add_auxiliary_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Chemical")
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Total Aux Solution",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = RecipeCalculator.formatVolume(activeCalc.totalAuxiliarySolutionMl, task.volumeDisplayUnit),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                // =================================================================
                // SECTION 04 — Total Chemical & Required Make-Up Water
                // =================================================================
                item {
                    LabSectionCard(
                        title = "SECTION 04 — Water & Bath Balance",
                        subtitle = "Distinguishes solid mass (g) from liquid stock volumes (mL).",
                        badgeText = activeCalc.component.fiberName,
                        onFormulaInfoClick = { activeFormulaTopic = FormulaTopic.WATER },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricSummaryRow("Total Dye Solution", RecipeCalculator.formatVolume(activeCalc.totalDyeSolutionMl, task.volumeDisplayUnit))
                            MetricSummaryRow("Total Auxiliary Solution", RecipeCalculator.formatVolume(activeCalc.totalAuxiliarySolutionMl, task.volumeDisplayUnit))
                            if (activeCalc.totalDirectSolidMassGrams > 0.0) {
                                MetricSummaryRow(
                                    "Direct Solid Chemicals (Weighed)",
                                    "${RecipeCalculator.formatValue(activeCalc.totalDirectSolidMassGrams, 3)} g (not subtracted from mL)"
                                )
                            }
                            MetricSummaryRow(
                                "Total Added Liquid Solution",
                                RecipeCalculator.formatVolume(activeCalc.totalChemicalSolutionMl, task.volumeDisplayUnit),
                                emphasized = true,
                            )
                            MetricSummaryRow(
                                "Total Bath Liquor Volume",
                                RecipeCalculator.formatVolume(activeCalc.totalLiquorMl, task.volumeDisplayUnit),
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (activeCalc.estimatedMakeUpWaterMl < 0.0) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (activeCalc.containsDirectSolidAddition) "Estimated Make-Up Water*" else "Required Make-Up Water",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        Text(
                                            text = "Total Liquor − Added Liquid Stock + Adj.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                        )
                                    }
                                    Text(
                                        text = RecipeCalculator.formatVolume(activeCalc.estimatedMakeUpWaterMl, task.volumeDisplayUnit),
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = if (activeCalc.estimatedMakeUpWaterMl < 0.0) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DecimalNumberField(
                                    value = activeCalc.component.manualWaterAdjustmentMl,
                                    onValueChange = { onUpdateWaterAdjustment(safeCompIdx, it) },
                                    label = "Water Adjustment (± mL)",
                                    suffix = "mL",
                                    allowNegative = true,
                                    modifier = Modifier.weight(1f),
                                    testTagName = "water_adjustment_input",
                                )
                                TextButton(
                                    onClick = { onResetComponent(safeCompIdx) },
                                    modifier = Modifier.testTag("reset_component_defaults_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset Bath")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) {
                    Text("Back")
                }
                Button(
                    onClick = onProceedNext,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("page04_continue_button")
                ) {
                    Text("Next: After-Treatment")
                }
            }
        }
    }

    // Formula Transparency Dialog
    activeFormulaTopic?.let { topic ->
        when (topic) {
            FormulaTopic.LIQUOR -> FormulaInfoDialog(
                title = "Fabric Weight & Total Liquor",
                formula = "Component Weight (g) = Total Weight × Blend % / 100\nTotal Liquor (mL) = Component Weight (g) × M:L",
                variables = listOf(
                    "Total Weight" to "Sample fabric mass in grams (g)",
                    "Blend %" to "Component fiber percentage (sum must = 100%)",
                    "M:L" to "Material-to-Liquor ratio (e.g., 1:10 → L = 10)",
                ),
                example = "For 10 g PC (65/35) at 1:10 → Polyester = 6.5 g (65 mL liquor), Cotton = 3.5 g (35 mL liquor) in separate stages.",
                onDismiss = { activeFormulaTopic = null }
            )
            FormulaTopic.DYE -> FormulaInfoDialog(
                title = "Dye Stock Solution Calculation",
                formula = "Dye Mass (g) = Weight (g) × Dye % / 100\n% w/v Stock: Vol (mL) = (Dye Mass × 100) / Stock %\ng/L Stock:   Vol (mL) = (Dye Mass × 1000) / Stock (g/L)",
                variables = listOf(
                    "Dye %" to "Shade depth on weight of fiber (% o.w.f.)",
                    "Stock % w/v" to "Grams of dye per 100 mL stock solution (default 1%)",
                    "Stock g/L" to "Grams of dye per 1000 mL stock solution",
                ),
                example = "10 g fabric × 2% dye with 1% w/v stock → Mass = 0.20 g → Vol = (0.20 × 100) / 1 = 20.00 mL.",
                onDismiss = { activeFormulaTopic = null }
            )
            FormulaTopic.AUXILIARY -> FormulaInfoDialog(
                title = "Auxiliary Chemical Calculation",
                formula = "Mass (g) = (Total Liquor (mL) / 1000) × Dosage (g/L)\n% w/v Stock: Vol (mL) = (Mass × 100) / Stock %\nDirect Solid: Weigh Mass (g) directly (0 mL liquid)",
                variables = listOf(
                    "Total Liquor" to "Bath volume in mL converted to Liters (÷ 1000)",
                    "Dosage (g/L)" to "Grams of chemical per liter of dye bath",
                    "Stock %" to "Stock solution strength in g/100 mL (default 5%)",
                ),
                example = "100 mL bath × 1 g/L Wetting Agent with 5% stock → Mass = 0.10 g → Vol = (0.10 × 100) / 5 = 2.00 mL.",
                onDismiss = { activeFormulaTopic = null }
            )
            FormulaTopic.WATER -> FormulaInfoDialog(
                title = "Required Make-Up Water Balance",
                formula = "Total Liquid Stock (mL) = Σ Dye Vol + Σ Liquid Aux Vol\nEst. Make-Up Water (mL) = Total Liquor − Total Liquid Stock + Adj.",
                variables = listOf(
                    "Liquid Stock" to "Only liquid stock solution volumes (mL) are subtracted",
                    "Direct Solids" to "Weighed solids (g) are NEVER added directly to mL",
                    "Manual Adj." to "Optional displacement adjustment when high solid salt is added",
                ),
                example = "100 mL total liquor − (20 mL dye + 14 mL liquid aux) = 66.00 mL make-up water.",
                onDismiss = { activeFormulaTopic = null }
            )
        }
    }

    if (showAddBlendDialog) {
        var newFiberName by remember { mutableStateOf("") }
        var newDyeClass by remember { mutableStateOf("Reactive Dyes") }
        AlertDialog(
            onDismissRequest = { showAddBlendDialog = false },
            title = { Text("Add Blend Fiber Component") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newFiberName,
                        onValueChange = { newFiberName = it },
                        label = { Text("Fiber Name (e.g., Elastane, Viscose)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newDyeClass,
                        onValueChange = { newDyeClass = it },
                        label = { Text("Dye Class (e.g., Acid Dyes, Disperse Dyes)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddBlendComponent(newFiberName, newDyeClass)
                        showAddBlendDialog = false
                    },
                    enabled = newFiberName.trim().isNotEmpty(),
                ) {
                    Text("Add Component")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBlendDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DyeCalculationRowCard(
    index: Int,
    calcDye: CalculatedDyeRow,
    stockMode: StockConcentrationMode,
    volumeUnit: VolumeUnit,
    suggestions: List<String>,
    isDragging: Boolean = false,
    onChange: (DyeRow) -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            if (isDragging) 1.5.dp else 1.dp,
            when {
                calcDye.error != null -> MaterialTheme.colorScheme.error
                isDragging -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dye_row_card_$index"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = "Long-press and drag to reorder dye ${index + 1}",
                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp),
                )
                AutocompleteInputField(
                    value = calcDye.row.name,
                    onValueChange = { onChange(calcDye.row.copy(name = it)) },
                    label = "Dye ${index + 1}",
                    placeholder = "Type or pick dye…",
                    suggestions = suggestions,
                    modifier = Modifier.weight(1f),
                    testTagName = "dye_name_input_$index",
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_dye_button_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove dye ${index + 1}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DecimalNumberField(
                    value = calcDye.row.dyePercent,
                    onValueChange = { onChange(calcDye.row.copy(dyePercent = it)) },
                    label = "Dye %",
                    suffix = "%",
                    isError = calcDye.row.dyePercent < 0.0 || calcDye.row.dyePercent > 100.0,
                    modifier = Modifier.weight(1f),
                    testTagName = "dye_percent_input_$index",
                )
                DecimalNumberField(
                    value = calcDye.row.stockPercent,
                    onValueChange = { onChange(calcDye.row.copy(stockPercent = it)) },
                    label = "Stock",
                    suffix = stockMode.unitSuffix,
                    isError = calcDye.row.stockPercent <= 0.0,
                    modifier = Modifier.weight(1f),
                    testTagName = "dye_stock_input_$index",
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
                        Text(
                            text = "Amount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = if (calcDye.error != null) "Err"
                            else RecipeCalculator.formatVolume(calcDye.solutionVolumeMl, volumeUnit),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Text(
                text = calcDye.formulaBreakdown,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = if (calcDye.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AuxiliaryCalculationRowCard(
    index: Int,
    calcAux: CalculatedAuxiliaryRow,
    stockMode: StockConcentrationMode,
    volumeUnit: VolumeUnit,
    suggestions: List<String>,
    isDragging: Boolean = false,
    onChange: (AuxiliaryRow) -> Unit,
    onRemove: () -> Unit,
    tagPrefix: String = "aux",
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isDragging) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            if (isDragging) 1.5.dp else 1.dp,
            when {
                calcAux.error != null -> MaterialTheme.colorScheme.error
                isDragging -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${tagPrefix}_row_card_$index"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = "Long-press and drag to reorder chemical ${index + 1}",
                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp),
                )
                AutocompleteInputField(
                    value = calcAux.row.name,
                    onValueChange = { selected ->
                        val matched = TextileDatabase.auxiliaries.firstOrNull { it.name.equals(selected, ignoreCase = true) }
                        onChange(
                            calcAux.row.copy(
                                name = selected,
                                stockPercent = matched?.defaultStockPercent ?: calcAux.row.stockPercent
                            )
                        )
                    },
                    label = "Chemical ${index + 1}",
                    placeholder = "Type chemical name…",
                    suggestions = suggestions,
                    modifier = Modifier.weight(1f),
                    testTagName = "${tagPrefix}_name_input_$index",
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("${tagPrefix}_remove_button_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove chemical ${index + 1}",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DecimalNumberField(
                    value = calcAux.row.dosageGpl,
                    onValueChange = { onChange(calcAux.row.copy(dosageGpl = it)) },
                    label = "Dosage",
                    suffix = "g/L",
                    isError = calcAux.row.dosageGpl < 0.0,
                    modifier = Modifier.weight(1f),
                    testTagName = "${tagPrefix}_dosage_input_$index",
                )
                if (!calcAux.row.solidDirectAddition) {
                    DecimalNumberField(
                        value = calcAux.row.stockPercent,
                        onValueChange = { onChange(calcAux.row.copy(stockPercent = it)) },
                        label = "Stock",
                        suffix = stockMode.unitSuffix,
                        isError = calcAux.row.stockPercent <= 0.0,
                        modifier = Modifier.weight(1f),
                        testTagName = "${tagPrefix}_stock_input_$index",
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = if (calcAux.row.solidDirectAddition) "Weigh Solid" else "Amount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = when {
                                calcAux.error != null -> "Err"
                                calcAux.row.solidDirectAddition -> "${RecipeCalculator.formatValue(calcAux.chemicalMassGrams, 3)} g"
                                else -> RecipeCalculator.formatVolume(calcAux.solutionVolumeMl, volumeUnit)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = calcAux.row.solidDirectAddition,
                        onCheckedChange = { onChange(calcAux.row.copy(solidDirectAddition = it)) },
                        modifier = Modifier.testTag("${tagPrefix}_solid_checkbox_$index")
                    )
                    Text(
                        text = "Direct solid addition (g only, 0 mL stock)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = calcAux.formulaBreakdown,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = if (calcAux.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MetricSummaryRow(
    label: String,
    value: String,
    emphasized: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = (if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
                .copy(fontFamily = JetBrainsMonoFamily, fontWeight = if (emphasized) FontWeight.Bold else FontWeight.Medium),
            color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
