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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.EmeraldPrimary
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
                .onSuccess { onNotify("A4 PDF laboratory report saved.") }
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Page 06 — Final A4 Recipe Summary & Export",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Review your complete laboratory recipe sheet and export directly to A4 PDF, Word (.docx), Excel (.xlsx), or Android Print.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (summary.issues.isNotEmpty()) {
                item { ValidationIssuesCard(issues = summary.issues) }
            }

            // Export & Print Action Bar
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Export & Print Laboratory Report",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Button(
                                onClick = { pdfSaver.launch(ReportExporter.suggestedFileName(task, "pdf")) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier.testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF (A4)")
                            }
                            Button(
                                onClick = { docxSaver.launch(ReportExporter.suggestedFileName(task, "docx")) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("export_docx_button")
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Word (.docx)")
                            }
                            Button(
                                onClick = { xlsxSaver.launch(ReportExporter.suggestedFileName(task, "xlsx")) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("export_xlsx_button")
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Excel (.xlsx)")
                            }
                            OutlinedButton(
                                onClick = {
                                    ReportExporter.printA4Report(context, task, summary, profile)
                                        .onFailure { onNotify("Print failed: ${it.localizedMessage}") }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("print_report_button")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Print A4")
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
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("share_report_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share PDF")
                            }
                        }
                    }
                }
            }

            // A4 Printable Sheet Preview Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        // A4 Emerald + Crimson Header
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(EmeraldPrimary)
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "DYELAB — TEXTILE DYEING LABORATORY RECIPE REPORT",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = "Task #${task.taskNumber.toString().padStart(2, '0')}: ${task.taskName}  •  Date: $todayFormatted",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(CrimsonAccent)
                        )

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            // Section A: Fabric & Student Metadata
                            ReportHeading("A. Laboratory Record & Fabric Information")
                            ReportKeyValue("User / Student", profile?.fullName?.ifBlank { "Lab Practitioner" } ?: "Lab Practitioner")
                            val institution = profile?.institution
                            if (!institution.isNullOrBlank()) {
                                ReportKeyValue("Institution", institution)
                            }
                            val academicLine = listOfNotNull(
                                profile?.departmentCode?.takeIf { it.isNotBlank() },
                                profile?.studentId?.takeIf { it.isNotBlank() }?.let { "ID: $it" },
                                profile?.batch?.takeIf { it.isNotBlank() }?.let { "Batch: $it" },
                                profile?.rollNumber?.takeIf { it.isNotBlank() }?.let { "Roll: $it" },
                            ).joinToString(" | ")
                            if (academicLine.isNotBlank()) {
                                ReportKeyValue("Academic Info", academicLine)
                            }
                            ReportKeyValue("Fabric Type", task.fiberName.ifBlank { "Not Selected" })
                            ReportKeyValue("Fiber Category", task.fiberCategory.ifBlank { "—" })
                            ReportKeyValue(
                                "Sample Weight",
                                RecipeCalculator.formatWeight(task.totalFabricWeightGrams, task.weightDisplayUnit)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Selected Shade", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColorOrDefault(task.shadeHex))
                                            .border(0.8.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                    Text(
                                        text = "${task.shadeName.ifBlank { "—" }} (${task.shadeHex})",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                            ReportKeyValue("Primary Dye Class", task.selectedDyeClass.ifBlank { "—" })

                            // Independent Component Reports (never merged for blends!)
                            summary.components.forEachIndexed { idx, compCalc ->
                                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                ComponentReportBlock(
                                    index = idx,
                                    isBlended = task.blended,
                                    task = task,
                                    calc = compCalc,
                                )
                            }
                        }
                    }
                }
            }

            // Lab Notes Editor
            item {
                OutlinedTextField(
                    value = task.notes,
                    onValueChange = onUpdateNotes,
                    label = { Text("Laboratory Notes / Observations (included in PDF report)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("report_notes_input"),
                )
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
                    onClick = onDoneToDashboard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("page06_finish_button")
                ) {
                    Text("Save & Dashboard")
                }
            }
        }
    }
}

@Composable
private fun ComponentReportBlock(
    index: Int,
    isBlended: Boolean,
    task: RecipeTask,
    calc: CalculatedComponentRecipe,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val stageTitle = if (isBlended) {
            "B${index + 1}. Stage ${index + 1} — ${calc.component.fiberName} Dyeing Recipe (${RecipeCalculator.formatValue(calc.component.blendPercentage, 1)}%)"
        } else {
            "B. ${calc.component.fiberName} Dyeing Recipe"
        }
        ReportHeading(stageTitle)

        ReportKeyValue("Component Weight", RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit))
        ReportKeyValue("Liquor Ratio (M:L)", "1:${RecipeCalculator.formatValue(calc.component.liquorRatio, 1)}")
        ReportKeyValue("Total Liquor Volume", RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit))
        ReportKeyValue("Stock Convention", calc.component.stockConcentrationMode.label)

        // C. Dye Table
        Text("C. Dye Details", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        ReportTable(
            headers = listOf("Dye Name", "Dye %", "Stock", "Req. Vol"),
            rows = calc.dyes.map { d ->
                listOf(
                    d.row.name.ifBlank { "Unnamed Dye" },
                    "${RecipeCalculator.formatValue(d.row.dyePercent)}%",
                    "${RecipeCalculator.formatValue(d.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                    RecipeCalculator.formatVolume(d.solutionVolumeMl, task.volumeDisplayUnit),
                )
            }
        )

        // D. Auxiliary Chemicals
        Text("D. Auxiliary Chemicals", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        ReportTable(
            headers = listOf("Chemical", "g/L", "Stock/Mode", "Required"),
            rows = calc.auxiliaries.map { a ->
                listOf(
                    a.row.name.ifBlank { "Chemical" },
                    RecipeCalculator.formatValue(a.row.dosageGpl),
                    if (a.row.solidDirectAddition) "Solid" else "${RecipeCalculator.formatValue(a.row.stockPercent)}%",
                    if (a.row.solidDirectAddition) "${RecipeCalculator.formatValue(a.chemicalMassGrams, 3)} g"
                    else RecipeCalculator.formatVolume(a.solutionVolumeMl, task.volumeDisplayUnit),
                )
            }
        )

        // E. Totals
        Text("E. Bath Totals & Water Balance", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        ReportKeyValue("Total Dye Solution", RecipeCalculator.formatVolume(calc.totalDyeSolutionMl, task.volumeDisplayUnit))
        ReportKeyValue("Total Auxiliary Solution", RecipeCalculator.formatVolume(calc.totalAuxiliarySolutionMl, task.volumeDisplayUnit))
        if (calc.totalDirectSolidMassGrams > 0.0) {
            ReportKeyValue("Direct Solid Mass", "${RecipeCalculator.formatValue(calc.totalDirectSolidMassGrams, 3)} g")
        }
        ReportKeyValue("Total Chemical Solution", RecipeCalculator.formatVolume(calc.totalChemicalSolutionMl, task.volumeDisplayUnit))
        ReportKeyValue(
            if (calc.containsDirectSolidAddition) "Estimated Make-Up Water*" else "Required Make-Up Water",
            RecipeCalculator.formatVolume(calc.estimatedMakeUpWaterMl, task.volumeDisplayUnit),
            highlight = true,
        )

        // F. Independent After-Treatment Reports
        if (calc.afterTreatments.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "F. After-Treatment Recipes (${calc.component.fiberName})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            calc.afterTreatments.forEach { at: CalculatedAfterTreatment ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${at.process.processType.displayName}  •  M:L 1:${RecipeCalculator.formatValue(at.process.liquorRatio, 1)}  •  Total Liquor: ${RecipeCalculator.formatVolume(at.totalLiquorMl, task.volumeDisplayUnit)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        ReportTable(
                            headers = listOf("Chemical", "g/L", "Stock/Mode", "Required"),
                            rows = at.chemicals.map { c ->
                                listOf(
                                    c.row.name.ifBlank { "Chemical" },
                                    RecipeCalculator.formatValue(c.row.dosageGpl),
                                    if (c.row.solidDirectAddition) "Solid" else "${RecipeCalculator.formatValue(c.row.stockPercent)}%",
                                    if (c.row.solidDirectAddition) "${RecipeCalculator.formatValue(c.chemicalMassGrams, 3)} g"
                                    else RecipeCalculator.formatVolume(c.solutionVolumeMl, task.volumeDisplayUnit),
                                )
                            }
                        )
                        ReportKeyValue("Process Chemical Solution", RecipeCalculator.formatVolume(at.totalChemicalSolutionMl, task.volumeDisplayUnit))
                        ReportKeyValue(
                            "Process Make-Up Water",
                            RecipeCalculator.formatVolume(at.estimatedMakeUpWaterMl, task.volumeDisplayUnit),
                            highlight = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportHeading(title: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ReportKeyValue(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
            ),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun ReportTable(
    headers: List<String>,
    rows: List<List<String>>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            headers.forEachIndexed { i, h ->
                Text(
                    text = h,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.weight(if (i == 0) 1.7f else 1f),
                )
            }
        }
        if (rows.isEmpty()) {
            Text(
                text = "No entries recorded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(8.dp),
            )
        } else {
            rows.forEachIndexed { rIdx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (rIdx % 2 == 1) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.surface
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    row.forEachIndexed { cIdx, cell ->
                        Text(
                            text = cell,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (cIdx == 0) MaterialTheme.typography.bodySmall.fontFamily else JetBrainsMonoFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(if (cIdx == 0) 1.7f else 1f),
                        )
                    }
                }
            }
        }
    }
}
