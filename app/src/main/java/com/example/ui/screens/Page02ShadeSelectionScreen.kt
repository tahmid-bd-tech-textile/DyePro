package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.TextileDatabase
import com.example.model.RecipeTask
import com.example.model.ShadeMode
import com.example.ui.components.LabSectionCard
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Page02ShadeSelectionScreen(
    task: RecipeTask,
    onSelectSolid: (name: String, hex: String) -> Unit,
    onSelectCombinedPreset: (name: String, colors: List<String>, hex: String) -> Unit,
    onToggleCombinedColor: (colorName: String, swatchHex: String) -> Unit,
    onSetCustomShade: (name: String, hex: String) -> Unit,
    onBack: () -> Unit,
    onProceedNext: () -> Unit,
) {
    var activeTab by remember(task.shadeMode) { mutableStateOf(task.shadeMode) }
    var searchQuery by remember { mutableStateOf("") }
    var customName by remember(task.shadeName) { mutableStateOf(task.shadeName) }
    var customHex by remember(task.shadeHex) { mutableStateOf(task.shadeHex) }

    val previewColor = parseHexColorOrDefault(task.shadeHex)

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Page 02 — Color & Shade Selection",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Pick a standard solid textile shade, build a multi-dye combined shade, or enter a custom shade with HEX code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Active Shade Preview Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(previewColor)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.shadeName.ifBlank { "No Shade Selected" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${task.shadeMode.label}  •  HEX: ${task.shadeHex.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (task.selectedColors.size > 1) {
                                Text(
                                    text = "Components: ${task.selectedColors.joinToString(" + ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // Mode Switcher
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ShadeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = activeTab == mode,
                            onClick = { activeTab = mode },
                            shape = SegmentedButtonDefaults.itemShape(idx, ShadeMode.entries.size),
                            modifier = Modifier.testTag("shade_tab_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = when (mode) {
                                    ShadeMode.SOLID -> "Solid"
                                    ShadeMode.COMBINED -> "Combined"
                                    ShadeMode.CUSTOM -> "Custom"
                                }
                            )
                        }
                    }
                }
            }

            // Search bar for shades
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search shade name (e.g., Navy, Maroon, Turquoise…)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().testTag("shade_search_input"),
                )
            }

            when (activeTab) {
                ShadeMode.SOLID -> {
                    item {
                        val swatches = remember(searchQuery) {
                            TextileDatabase.solidShades.filter {
                                searchQuery.isBlank() || it.name.contains(searchQuery.trim(), ignoreCase = true)
                            }
                        }
                        LabSectionCard(
                            title = "Solid Textile Shades",
                            subtitle = "Tap any swatch to select your target solid color.",
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                swatches.forEach { swatch ->
                                    val isSelected = task.shadeMode == ShadeMode.SOLID &&
                                        task.shadeName.equals(swatch.name, ignoreCase = true)
                                    val swatchColor = parseHexColorOrDefault(swatch.hex)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(
                                            if (isSelected) 2.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectSolid(swatch.name, swatch.hex) }
                                            .testTag("swatch_${swatch.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchColor)
                                                    .border(1.dp, Color.Black.copy(alpha = 0.25f), CircleShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = if (swatch.name == "White" || swatch.name == "Yellow" || swatch.name == "Beige") Color.Black else Color.White,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = swatch.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ShadeMode.COMBINED -> {
                    item {
                        LabSectionCard(
                            title = "Build Multi-Color Combined Shade",
                            subtitle = "Select 2 or more component colors (e.g., Red + Yellow, Blue + Black).",
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextileDatabase.solidShades.take(14).forEach { swatch ->
                                    val selected = task.selectedColors.contains(swatch.name)
                                    val c = parseHexColorOrDefault(swatch.hex)
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleCombinedColor(swatch.name, swatch.hex) },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                                    .border(0.8.dp, Color.Black.copy(alpha = 0.3f), CircleShape)
                                            )
                                        },
                                        label = { Text(swatch.name) },
                                        modifier = Modifier.testTag("combined_chip_${swatch.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val presets = remember(searchQuery) {
                            TextileDatabase.combinedShadePresets.filter {
                                searchQuery.isBlank() || it.name.contains(searchQuery.trim(), ignoreCase = true)
                            }
                        }
                        LabSectionCard(
                            title = "Common Laboratory Shade Combinations",
                            subtitle = "Tap a preset combination to apply immediately.",
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                presets.forEach { preset ->
                                    val c = parseHexColorOrDefault(preset.previewHex)
                                    val isSelected = task.shadeName == preset.name
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            if (isSelected) 2.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onSelectCombinedPreset(preset.name, preset.components, preset.previewHex)
                                            }
                                            .testTag("combined_preset_${preset.components.joinToString("_").lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(c)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = preset.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = preset.note,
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
                }

                ShadeMode.CUSTOM -> {
                    item {
                        LabSectionCard(
                            title = "Create Custom Laboratory Shade",
                            subtitle = "Enter a Pantone/custom shade name and HEX color code.",
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = customName,
                                    onValueChange = {
                                        customName = it
                                        onSetCustomShade(it, customHex)
                                    },
                                    label = { Text("Custom Shade Name") },
                                    placeholder = { Text("e.g., Bangladesh Bottle Green / Pantone 18-1664") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("custom_shade_name_input"),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    OutlinedTextField(
                                        value = customHex,
                                        onValueChange = {
                                            customHex = it
                                            onSetCustomShade(customName, it)
                                        },
                                        label = { Text("HEX Color Code") },
                                        placeholder = { Text("#006A4E") },
                                        leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        modifier = Modifier.weight(1f).testTag("custom_shade_hex_input"),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(parseHexColorOrDefault(customHex))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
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
                    enabled = task.shadeName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("page02_continue_button")
                ) {
                    Text("Next: Dyes")
                }
            }
        }
    }
}
