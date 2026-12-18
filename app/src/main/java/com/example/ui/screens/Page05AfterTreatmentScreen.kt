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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.domain.CalculatedAfterTreatment
import com.example.domain.CalculatedTaskSummary
import com.example.domain.RecipeCalculator
import com.example.domain.TextileDatabase
import com.example.model.AfterTreatmentType
import com.example.model.AuxiliaryRow
import com.example.model.RecipeTask
import com.example.model.StockConcentrationMode
import com.example.model.VolumeUnit
import com.example.ui.components.DecimalNumberField
import com.example.ui.components.FormulaInfoDialog
import com.example.ui.components.LabSectionCard
import com.example.ui.components.ReorderableItemList
import com.example.ui.components.ValidationIssuesCard
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun Page05AfterTreatmentScreen(
    task: RecipeTask,
    summary: CalculatedTaskSummary,
    onToggleProcess: (componentIndex: Int, type: AfterTreatmentType, enable: Boolean) -> Unit,
    onUpdateLiquorRatio: (componentIndex: Int, type: AfterTreatmentType, ratio: Double) -> Unit,
    onUpdateWaterAdjustment: (componentIndex: Int, type: AfterTreatmentType, adjustmentMl: Double) -> Unit,
    onAddChemical: (componentIndex: Int, type: AfterTreatmentType) -> Unit,
    onRemoveChemical: (componentIndex: Int, type: AfterTreatmentType, rowId: String) -> Unit,
    onUpdateChemical: (componentIndex: Int, type: AfterTreatmentType, row: AuxiliaryRow) -> Unit,
    onReorderChemicals: (componentIndex: Int, type: AfterTreatmentType, fromIndex: Int, toIndex: Int) -> Unit,
    onBack: () -> Unit,
    onProceedNext: () -> Unit,
) {
    var activeCompIdx by remember(task.components.size) { mutableIntStateOf(0) }
    val safeCompIdx = activeCompIdx.coerceIn(0, (task.components.size - 1).coerceAtLeast(0))
    val activeCalc = summary.components.getOrNull(safeCompIdx)

    var pendingRemoveType by remember { mutableStateOf<AfterTreatmentType?>(null) }
    var showFormulaDialog by remember { mutableStateOf(false) }

    val recommendedTypes = remember(activeCalc?.component?.recommendedDyeClass) {
        activeCalc?.let {
            TextileDatabase.recommendedAfterTreatmentsForDyeClass(it.component.recommendedDyeClass)
        } ?: emptyList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (task.blended && task.components.size > 1) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
                Column {
                    Text(
                        text = "SEPARATE AFTER-TREATMENTS PER BLEND COMPONENT",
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
                                    Text("${calc.component.fiberName} (${calc.afterTreatments.size} active)")
                                },
                                modifier = Modifier.testTag("after_tx_component_tab_$idx")
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Page 05 — Post-Dyeing & After-Treatment",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Select one or MULTIPLE processes simultaneously. Each checked process generates its own completely independent liquor, chemical, and water calculation section.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (activeCalc != null) {
                // Dye-Class Specific Guidance Banner
                item {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Typical suggestion for ${activeCalc.component.recommendedDyeClass} on ${activeCalc.component.fiberName}: " +
                                    recommendedTypes.joinToString(" + ") { it.displayName } +
                                    ". You may select any combination needed for your lab protocol.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                // Multi-Select Process Cards (Reduction, Oxidation, Neutralization, Soaping)
                item {
                    LabSectionCard(
                        title = "Select After-Treatment Processes (Multi-Select)",
                        subtitle = "Check any combination — sections are never merged.",
                        onFormulaInfoClick = { showFormulaDialog = true },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AfterTreatmentType.entries.forEach { type ->
                                val isChecked = activeCalc.component.afterTreatments.any { it.processType == type }
                                val isRecommended = recommendedTypes.contains(type)
                                Card(
                                    onClick = {
                                        if (isChecked) {
                                            pendingRemoveType = type
                                        } else {
                                            onToggleProcess(safeCompIdx, type, true)
                                        }
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    ),
                                    border = BorderStroke(
                                        if (isChecked) 1.5.dp else 1.dp,
                                        if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("after_tx_select_${type.code.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                if (!checked) pendingRemoveType = type
                                                else onToggleProcess(safeCompIdx, type, true)
                                            },
                                            modifier = Modifier.testTag("after_tx_checkbox_${type.code.lowercase()}")
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = type.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                if (isRecommended) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.primary,
                                                    ) {
                                                        Text(
                                                            text = "Suggested",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = type.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Dynamic Independent Section for EACH Selected Process (Section A, B, C, D)
                val sectionLetters = listOf("A", "B", "C", "D")
                activeCalc.afterTreatments.forEachIndexed { procIdx, calcAt ->
                    val letter = sectionLetters.getOrElse(procIdx) { (procIdx + 1).toString() }
                    item(key = "section_${safeCompIdx}_${calcAt.process.processType.code}") {
                        IndependentAfterTreatmentSection(
                            sectionLetter = letter,
                            calcAt = calcAt,
                            stockMode = activeCalc.component.stockConcentrationMode,
                            volumeUnit = task.volumeDisplayUnit,
                            onUpdateLiquorRatio = { r ->
                                onUpdateLiquorRatio(safeCompIdx, calcAt.process.processType, r)
                            },
                            onUpdateWaterAdj = { adj ->
                                onUpdateWaterAdjustment(safeCompIdx, calcAt.process.processType, adj)
                            },
                            onAddChemical = {
                                onAddChemical(safeCompIdx, calcAt.process.processType)
                            },
                            onRemoveChemical = { rowId ->
                                onRemoveChemical(safeCompIdx, calcAt.process.processType, rowId)
                            },
                            onUpdateChemical = { row ->
                                onUpdateChemical(safeCompIdx, calcAt.process.processType, row)
                            },
                            onReorderChemicals = { from, to ->
                                onReorderChemicals(safeCompIdx, calcAt.process.processType, from, to)
                            },
                            onFormulaInfo = { showFormulaDialog = true },
                        )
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
                    modifier = Modifier.testTag("page05_continue_button")
                ) {
                    Text("Next: Final Report")
                }
            }
        }
    }

    // Confirm removal of an active process section
    pendingRemoveType?.let { type ->
        AlertDialog(
            onDismissRequest = { pendingRemoveType = null },
            title = { Text("Remove ${type.displayName}?") },
            text = {
                Text("Removing ${type.displayName} will discard its independent chemical list and liquor calculation for this component.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onToggleProcess(safeCompIdx, type, false)
                        pendingRemoveType = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_remove_after_tx_button")
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveType = null }) {
                    Text("Keep")
                }
            }
        )
    }

    if (showFormulaDialog) {
        FormulaInfoDialog(
            title = "After-Treatment Recipe Formula",
            formula = "Total Liquor (mL) = Fabric Weight (g) × Process M:L\nChemical Mass (g) = (Total Liquor / 1000) × Dosage (g/L)\nStock Vol (mL) = (Mass × 100) / Stock % w/v\nWater (mL) = Total Liquor − Σ Stock Vol",
            variables = listOf(
                "Fabric Weight" to "Automatically retrieved from the selected fiber component",
                "Process M:L" to "Editable independently for Reduction, Oxidation, Neutralization, and Soaping",
                "Chemical List" to "Each selected process maintains its own isolated chemical list and water balance",
            ),
            example = "10 g Cotton in Soaping (1:10 → 100 mL) with 2 g/L Soaping Agent (5% stock) → Mass = 0.20 g → Vol = 4.00 mL → Water = 96.00 mL.",
            onDismiss = { showFormulaDialog = false }
        )
    }
}

@Composable
private fun IndependentAfterTreatmentSection(
    sectionLetter: String,
    calcAt: CalculatedAfterTreatment,
    stockMode: StockConcentrationMode,
    volumeUnit: VolumeUnit,
    onUpdateLiquorRatio: (Double) -> Unit,
    onUpdateWaterAdj: (Double) -> Unit,
    onAddChemical: () -> Unit,
    onRemoveChemical: (String) -> Unit,
    onUpdateChemical: (AuxiliaryRow) -> Unit,
    onReorderChemicals: (fromIndex: Int, toIndex: Int) -> Unit,
    onFormulaInfo: () -> Unit,
) {
    val processType = calcAt.process.processType
    val processSuggestions = remember(processType) {
        (TextileDatabase.afterTreatmentSuggestionsFor(processType).map { it.name } +
            TextileDatabase.auxiliaries.map { it.name }).distinct()
    }

    LabSectionCard(
        title = "$sectionLetter. ${processType.displayName}",
        subtitle = "Independent bath for ${RecipeCalculator.formatValue(calcAt.fabricWeightGrams)} g fabric • Long-press to reorder chemicals",
        badgeText = "1:${RecipeCalculator.formatValue(calcAt.process.liquorRatio, 1)}",
        onFormulaInfoClick = onFormulaInfo,
        modifier = Modifier.testTag("after_tx_section_${processType.code.lowercase()}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (calcAt.issues.isNotEmpty()) {
                ValidationIssuesCard(issues = calcAt.issues)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DecimalNumberField(
                    value = calcAt.process.liquorRatio,
                    onValueChange = onUpdateLiquorRatio,
                    label = "Process M:L",
                    suffix = "L",
                    isError = calcAt.process.liquorRatio <= 0.0,
                    modifier = Modifier.weight(1f),
                    testTagName = "after_tx_ml_${processType.code.lowercase()}",
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Process Total Liquor",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = RecipeCalculator.formatVolume(calcAt.totalLiquorMl, volumeUnit),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            ReorderableItemList(
                items = calcAt.chemicals,
                keySelector = { it.row.rowId },
                onMove = onReorderChemicals,
                spacing = 12.dp,
            ) { idx, calcChem, isDragging, _ ->
                AuxiliaryCalculationRowCard(
                    index = idx,
                    calcAux = calcChem,
                    stockMode = stockMode,
                    volumeUnit = volumeUnit,
                    suggestions = processSuggestions,
                    isDragging = isDragging,
                    onChange = onUpdateChemical,
                    onRemove = { onRemoveChemical(calcChem.row.rowId) },
                    tagPrefix = "at_${processType.code.lowercase()}",
                )
            }

            OutlinedButton(
                onClick = onAddChemical,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("after_tx_add_chem_${processType.code.lowercase()}")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Add ${processType.displayName} Chemical")
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Independent Process Totals & Water
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Process Chemical Solution:", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = RecipeCalculator.formatVolume(calcAt.totalChemicalSolutionMl, volumeUnit),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.SemiBold),
                )
            }
            if (calcAt.totalSolidMassGrams > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Direct Solid Mass:", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "${RecipeCalculator.formatValue(calcAt.totalSolidMassGrams, 3)} g",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DecimalNumberField(
                    value = calcAt.process.manualWaterAdjustmentMl,
                    onValueChange = onUpdateWaterAdj,
                    label = "Water Adj. (± mL)",
                    suffix = "mL",
                    allowNegative = true,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Make-Up Water",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = RecipeCalculator.formatVolume(calcAt.estimatedMakeUpWaterMl, volumeUnit),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
