package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CalculatedAfterTreatment
import com.example.domain.CalculatedComponentRecipe
import com.example.domain.CalculatedTaskSummary
import com.example.domain.RecipeCalculator
import com.example.export.ReportExporter
import com.example.model.RecipeTask
import com.example.model.UserProfile
import com.example.ui.components.ValidationIssuesCard
import com.example.ui.components.parseHexColorOrDefault
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Page06ReportSummaryScreen(
    task: RecipeTask,
    summary: CalculatedTaskSummary,
    profile: UserProfile?,
    onUpdateNotes: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    onDoneToDashboard: () -> Unit,
) {
    val context = LocalContext.current

    val pdfSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val bytes = ReportExporter.generatePdfBytes(task, summary, profile)
            ReportExporter.writeBytesToUri(context, uri, bytes)
                .onSuccess { onNotify("A4 PDF recipe report saved.") }
                .onFailure { onNotify("PDF save failed: ${it.localizedMessage}") }
        }
    }

    val docxSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    ) { uri ->
        if (uri != null) {
            val bytes = ReportExporter.generateDocxBytes(task, summary, profile)
            ReportExporter.writeBytesToUri(context, uri, bytes)
                .onSuccess { onNotify("Word (.docx) report saved.") }
                .onFailure { onNotify("Word save failed: ${it.localizedMessage}") }
        }
    }

    val xlsxSaver = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) {
            val bytes = ReportExporter.generateXlsxBytes(task, summary, profile)
            ReportExporter.writeBytesToUri(context, uri, bytes)
                .onSuccess { onNotify("Excel (.xlsx) workbook saved.") }
                .onFailure { onNotify("Excel save failed: ${it.localizedMessage}") }
        }
    }

    val todayFormatted = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Final Recipe Report",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Clean, ready-to-print A4 summary of your DyePro recipe.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (summary.issues.isNotEmpty()) {
                item { ValidationIssuesCard(issues = summary.issues) }
            }

            // Export & Print Action Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Export & Print",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = { pdfSaver.launch(ReportExporter.suggestedFileName(task, "pdf")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF (A4)")
                            }
                            OutlinedButton(
                                onClick = {
                                    ReportExporter.printA4Report(context, task, summary, profile)
                                        .onFailure { onNotify("Print failed: ${it.localizedMessage}") }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("print_report_button")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Print")
                            }
                            OutlinedButton(
                                onClick = { docxSaver.launch(ReportExporter.suggestedFileName(task, "docx")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("export_docx_button")
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Word")
                            }
                            OutlinedButton(
                                onClick = { xlsxSaver.launch(ReportExporter.suggestedFileName(task, "xlsx")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("export_xlsx_button")
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Excel")
                            }
                            OutlinedButton(
                                onClick = {
                                    val bytes = ReportExporter.generatePdfBytes(task, summary, profile)
                                    ReportExporter.shareReportBytes(
                                        context = context,
                                        fileName = ReportExporter.suggestedFileName(task, "pdf"),
                                        mimeType = "application/pdf",
                                        bytes = bytes,
                                    ).onFailure { onNotify("Share failed: ${it.localizedMessage}") }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("share_report_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share")
                            }
                        }
                    }
                }
            }

            // Minimal, Clean A4 Printable Sheet Preview
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        // Clean Minimal DyePro Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "DyePro",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Textile Dyeing Recipe Report",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = task.taskName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = todayFormatted,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider(
                            thickness = 1.5.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        )

                        // Fabric & Basic Details Table
                        MinimalSectionTitle("Fabric Details")
                        val detailsRows = buildList {
                            val name = profile?.fullName?.trim().orEmpty()
                            if (name.isNotEmpty()) {
                                add(listOf("Prepared By", name))
                            }
                            val email = profile?.email?.trim().orEmpty()
                            if (email.isNotEmpty()) {
                                add(listOf("Email", email))
                            }
                            add(listOf("Fabric Type", task.fiberName.ifBlank { "—" }))
                            add(listOf("Category", task.fiberCategory.ifBlank { "—" }))
                            add(
                                listOf(
                                    "Sample Weight",
                                    RecipeCalculator.formatWeight(task.totalFabricWeightGrams, task.weightDisplayUnit)
                                )
                            )
                            add(listOf("Shade", "${task.shadeName.ifBlank { "—" }} (${task.shadeHex})"))
                            add(listOf("Dye Class", task.selectedDyeClass.ifBlank { "—" }))
                        }
                        MinimalReportTable(
                            headers = listOf("Parameter", "Details"),
                            rows = detailsRows,
                            columnWeights = listOf(1.1f, 1.6f),
                        )

                        // Shade preview pill if shade selected
                        if (task.shadeName.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColorOrDefault(task.shadeHex))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                )
                                Text(
                                    text = "Target Shade: ${task.shadeName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Independent Component Recipe Tables
                        summary.components.forEachIndexed { idx, compCalc ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ComponentMinimalReportBlock(
                                index = idx,
                                isBlended = task.blended,
                                task = task,
                                calc = compCalc,
                            )
                        }
                    }
                }
            }

            // Optional Notes
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        OutlinedTextField(
                            value = task.notes,
                            onValueChange = onUpdateNotes,
                            placeholder = { Text("Optional lab notes or observations…") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_notes_input"),
                        )
                    }
                }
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
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onBack, shape = RoundedCornerShape(14.dp)) {
                    Text("Back")
                }
                Button(
                    onClick = onDoneToDashboard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("page06_finish_button")
                ) {
                    Text("Save & Done")
                }
            }
        }
    }
}

@Composable
private fun ComponentMinimalReportBlock(
    index: Int,
    isBlended: Boolean,
    task: RecipeTask,
    calc: CalculatedComponentRecipe,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val stageTitle = if (isBlended) {
            "Stage ${index + 1} — ${calc.component.fiberName} (${RecipeCalculator.formatValue(calc.component.blendPercentage, 1)}%)"
        } else {
            "${calc.component.fiberName} Dyeing Recipe"
        }
        MinimalSectionTitle(stageTitle)

        // Concise bath overview strip
        MinimalReportTable(
            headers = listOf("Weight", "Liquor Ratio", "Total Liquor"),
            rows = listOf(
                listOf(
                    RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit),
                    "1:${RecipeCalculator.formatValue(calc.component.liquorRatio, 1)}",
                    RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit),
                )
            ),
            columnWeights = listOf(1f, 1f, 1f),
        )

        // Dyes Table (preserves drag-and-drop order)
        Text(
            text = "Dyes",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        MinimalReportTable(
            headers = listOf("Dye Name", "Shade %", "Stock", "Quantity"),
            rows = calc.dyes.map { d ->
                listOf(
                    d.row.name.ifBlank { "Unnamed Dye" },
                    "${RecipeCalculator.formatValue(d.row.dyePercent)}%",
                    "${RecipeCalculator.formatValue(d.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                    RecipeCalculator.formatVolume(d.solutionVolumeMl, task.volumeDisplayUnit),
                )
            },
            columnWeights = listOf(1.8f, 0.9f, 1.0f, 1.0f),
        )

        // Auxiliary Chemicals Table (preserves drag-and-drop order)
        Text(
            text = "Auxiliary Chemicals",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        MinimalReportTable(
            headers = listOf("Chemical", "Dosage (g/L)", "Stock", "Quantity"),
            rows = calc.auxiliaries.map { a ->
                listOf(
                    a.row.name.ifBlank { "Chemical" },
                    RecipeCalculator.formatValue(a.row.dosageGpl),
                    if (a.row.solidDirectAddition) "Solid" else "${RecipeCalculator.formatValue(a.row.stockPercent)}%",
                    if (a.row.solidDirectAddition) "${RecipeCalculator.formatValue(a.chemicalMassGrams, 3)} g"
                    else RecipeCalculator.formatVolume(a.solutionVolumeMl, task.volumeDisplayUnit),
                )
            },
            columnWeights = listOf(1.8f, 1.0f, 0.9f, 1.0f),
        )

        // Bath Balance Summary Table
        Text(
            text = "Water & Bath Summary",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val balanceRows = buildList {
            add(listOf("Total Dye Solution", RecipeCalculator.formatVolume(calc.totalDyeSolutionMl, task.volumeDisplayUnit)))
            add(listOf("Total Auxiliary Solution", RecipeCalculator.formatVolume(calc.totalAuxiliarySolutionMl, task.volumeDisplayUnit)))
            if (calc.totalDirectSolidMassGrams > 0.0) {
                add(listOf("Direct Solid Mass", "${RecipeCalculator.formatValue(calc.totalDirectSolidMassGrams, 3)} g"))
            }
            add(
                listOf(
                    if (calc.containsDirectSolidAddition) "Estimated Water" else "Required Water",
                    RecipeCalculator.formatVolume(calc.estimatedMakeUpWaterMl, task.volumeDisplayUnit)
                )
            )
            add(listOf("Total Bath Liquor", RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)))
        }
        MinimalReportTable(
            headers = listOf("Item", "Quantity"),
            rows = balanceRows,
            columnWeights = listOf(1.6f, 1.0f),
            emphasizeLastRow = true,
        )

        // Independent After-Treatment Sections
        if (calc.afterTreatments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "After-Treatment",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            calc.afterTreatments.forEach { at: CalculatedAfterTreatment ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${at.process.processType.displayName}  ·  M:L 1:${RecipeCalculator.formatValue(at.process.liquorRatio, 1)}  ·  Liquor ${RecipeCalculator.formatVolume(at.totalLiquorMl, task.volumeDisplayUnit)}  ·  Water ${RecipeCalculator.formatVolume(at.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MinimalReportTable(
                        headers = listOf("Chemical", "Dosage (g/L)", "Stock", "Quantity"),
                        rows = at.chemicals.map { c ->
                            listOf(
                                c.row.name.ifBlank { "Chemical" },
                                RecipeCalculator.formatValue(c.row.dosageGpl),
                                if (c.row.solidDirectAddition) "Solid" else "${RecipeCalculator.formatValue(c.row.stockPercent)}%",
                                if (c.row.solidDirectAddition) "${RecipeCalculator.formatValue(c.chemicalMassGrams, 3)} g"
                                else RecipeCalculator.formatVolume(c.solutionVolumeMl, task.volumeDisplayUnit),
                            )
                        },
                        columnWeights = listOf(1.8f, 1.0f, 0.9f, 1.0f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun MinimalReportTable(
    headers: List<String>,
    rows: List<List<String>>,
    columnWeights: List<Float>,
    emphasizeLastRow: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
    ) {
        // Soft tinted header row (minimal, easy to read & clean to print)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 9.dp),
        ) {
            headers.forEachIndexed { i, h ->
                Text(
                    text = h,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(columnWeights.getOrElse(i) { 1f }),
                )
            }
        }
        if (rows.isEmpty()) {
            Text(
                text = "No entries recorded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        } else {
            rows.forEachIndexed { rIdx, row ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                val isEmphasized = emphasizeLastRow && rIdx == rows.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isEmphasized) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surface
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    row.forEachIndexed { cIdx, cell ->
                        Text(
                            text = cell,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = if (cIdx == 0) MaterialTheme.typography.bodySmall.fontFamily else JetBrainsMonoFamily,
                                fontWeight = if (isEmphasized) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isEmphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(columnWeights.getOrElse(cIdx) { 1f }),
                        )
                    }
                }
            }
        }
    }
}
