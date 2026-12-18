package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.TextileDatabase
import com.example.model.DyeAvailability
import com.example.model.DyeQualityTier
import com.example.model.DyeSuggestion
import com.example.model.RecipeTask
import com.example.ui.components.DecimalNumberField

private enum class DyeSortMode(val label: String) {
    SUITABILITY("Suitability"),
    QUALITY("Fastness / Quality"),
    AVAILABILITY("Availability"),
    PRICE("Manual Price"),
}

@Composable
fun Page03DyeSelectionScreen(
    task: RecipeTask,
    onToggleDye: (componentIndex: Int, dye: DyeSuggestion, manualPricePerKg: Double) -> Unit,
    onUpdateDyePrice: (componentIndex: Int, dyeName: String, pricePerKg: Double) -> Unit,
    onBack: () -> Unit,
    onProceedNext: () -> Unit,
) {
    var activeCompIdx by remember(task.components.size) { mutableIntStateOf(0) }
    val safeCompIdx = activeCompIdx.coerceIn(0, (task.components.size - 1).coerceAtLeast(0))
    val activeComponent = task.components.getOrNull(safeCompIdx)

    var sortMode by remember { mutableStateOf(DyeSortMode.SUITABILITY) }
    var manualPrices by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }

    val suggestions = remember(activeComponent?.fiberName, task.selectedColors, task.shadeName, sortMode, manualPrices) {
        val base = if (activeComponent == null) emptyList()
        else TextileDatabase.recommendDyesForComponent(
            fiberName = activeComponent.fiberName,
            selectedColors = task.selectedColors,
            shadeName = task.shadeName,
        )
        when (sortMode) {
            DyeSortMode.SUITABILITY -> base
            DyeSortMode.QUALITY -> base.sortedBy { it.qualityTier.ordinal }
            DyeSortMode.AVAILABILITY -> base.sortedBy { it.availability.ordinal }
            DyeSortMode.PRICE -> base.sortedBy { manualPrices[it.id] ?: Double.MAX_VALUE }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (task.blended && task.components.size > 1) {
            PrimaryScrollableTabRow(
                selectedTabIndex = safeCompIdx,
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            ) {
                task.components.forEachIndexed { idx, comp ->
                    Tab(
                        selected = idx == safeCompIdx,
                        onClick = { activeCompIdx = idx },
                        text = {
                            Text("Stage ${idx + 1}: ${comp.fiberName} (${comp.blendPercentage.toInt()}%)")
                        },
                        modifier = Modifier.testTag("dye_component_tab_$idx")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Page 03 — Dye Selection & Suggestions",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (activeComponent != null) {
                            "Showing scientifically compatible dye classes for ${activeComponent.fiberName} (${task.shadeName.ifBlank { "Selected Shade" }}). Select one or multiple dyes."
                        } else {
                            "Please select a fabric on Page 01 first."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (task.blended) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Text(
                                text = "Blended Fabric Rule: Select dyes separately for each fiber component tab above. Each fiber receives its own independent dye bath on Page 04.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
            }

            // Sort / Compare bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Compare:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DyeSortMode.entries.forEach { mode ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("dye_sort_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            items(suggestions, key = { it.id }) { dye ->
                val isSelected = activeComponent?.selectedDyeNames?.contains(dye.name) == true ||
                    activeComponent?.dyes?.any { it.name == dye.name } == true
                val existingPrice = activeComponent?.dyes?.firstOrNull { it.name == dye.name }?.unitPricePerKg
                    ?: manualPrices[dye.id] ?: 0.0

                DyeRecommendationCard(
                    dye = dye,
                    isSelected = isSelected,
                    manualPricePerKg = existingPrice,
                    onToggle = {
                        onToggleDye(safeCompIdx, dye, existingPrice)
                    },
                    onPriceChange = { price ->
                        manualPrices = manualPrices + (dye.id to price)
                        onUpdateDyePrice(safeCompIdx, dye.name, price)
                    },
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        Surface(
            shadowElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
                    Text("Back")
                }
                Button(
                    onClick = onProceedNext,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("page03_continue_button")
                ) {
                    Text("Next: Recipe Calc")
                }
            }
        }
    }
}

@Composable
private fun DyeRecommendationCard(
    dye: DyeSuggestion,
    isSelected: Boolean,
    manualPricePerKg: Double,
    onToggle: () -> Unit,
    onPriceChange: (Double) -> Unit,
) {
    Card(
        onClick = onToggle,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dye_card_${dye.id}"),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dye.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${dye.dyeClass}  •  Supplier: ${dye.supplier}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.testTag("dye_checkbox_${dye.id}")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BadgeChip(dye.qualityTier.label, isPrimary = dye.qualityTier == DyeQualityTier.HIGH)
                BadgeChip(dye.availability.label, isPrimary = dye.availability == DyeAvailability.COMMON_LAB)
            }

            Text(
                text = "Method: ${dye.applicationMethod}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = dye.processingInfo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Compatible Shades: ${dye.compatibleShades.joinToString(", ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Ref: ${dye.sourceReference} (Updated ${dye.lastUpdated})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DecimalNumberField(
                    value = manualPricePerKg,
                    onValueChange = onPriceChange,
                    label = "Manual Rate (per kg)",
                    suffix = "/kg",
                    modifier = Modifier.width(190.dp),
                    testTagName = "dye_price_${dye.id}",
                )
                Text(
                    text = dye.priceNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BadgeChip(label: String, isPrimary: Boolean) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isPrimary) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isPrimary) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
