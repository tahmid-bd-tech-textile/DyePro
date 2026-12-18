package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.domain.CalculatedAfterTreatment
import com.example.domain.CalculatedComponentRecipe
import com.example.domain.CalculatedTaskSummary
import com.example.domain.RecipeCalculator
import com.example.model.RecipeTask
import com.example.model.UserProfile
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ReportExporter {

    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = A4_WIDTH_PT - (MARGIN * 2)

    private fun formattedDate(): String =
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())

    fun suggestedFileName(task: RecipeTask, extension: String): String {
        val safeName = task.taskName
            .replace(Regex("[^a-zA-Z0-9_\\-]+"), "_")
            .trim('_')
            .ifBlank { "DyeLab_Recipe" }
        return "${safeName}_Report.$extension"
    }

    fun writeBytesToUri(context: Context, uri: Uri, bytes: ByteArray): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("Unable to open output stream for selected file location.")
    }

    fun shareReportBytes(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Result<Unit> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Laboratory Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun printA4Report(
        context: Context,
        task: RecipeTask,
        summary: CalculatedTaskSummary,
        profile: UserProfile?,
    ): Result<Unit> = runCatching {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: error("Android Print Service is unavailable on this device.")
        val pdfBytes = generatePdfBytes(task, summary, profile)
        val jobName = "DyeLab - ${task.taskName}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(suggestedFileName(task, "pdf"))
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        out.write(pdfBytes)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    // =========================================================================
    // 1. A4 PDF GENERATOR (Android native PdfDocument — 595 x 842 pt)
    // =========================================================================

    fun generatePdfBytes(
        task: RecipeTask,
        summary: CalculatedTaskSummary,
        profile: UserProfile?,
    ): ByteArray {
        return try {
            generateNativeAndroidPdfBytes(task, summary, profile)
        } catch (_: IllegalStateException) {
            generatePureKotlinA4PdfBytes(task, summary, profile)
        } catch (_: UnsatisfiedLinkError) {
            generatePureKotlinA4PdfBytes(task, summary, profile)
        }
    }

    private fun generateNativeAndroidPdfBytes(
        task: RecipeTask,
        summary: CalculatedTaskSummary,
        profile: UserProfile?,
    ): ByteArray {
        val document = PdfDocument()
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas
        var y = MARGIN

        val emerald = Color.parseColor("#006A4E")
        val crimson = Color.parseColor("#C82333")
        val darkText = Color.parseColor("#17221E")
        val mutedText = Color.parseColor("#475752")
        val lightBg = Color.parseColor("#EDF4F1")
        val borderGray = Color.parseColor("#C8D4CF")

        val headerBgPaint = Paint().apply { color = emerald; style = Paint.Style.FILL }
        val crimsonBarPaint = Paint().apply { color = crimson; style = Paint.Style.FILL }
        val sectionBgPaint = Paint().apply { color = lightBg; style = Paint.Style.FILL }
        val borderPaint = Paint().apply { color = borderGray; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val whiteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val whiteSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8EFE6")
            textSize = 9.5f
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = emerald
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 9f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 8f
        }

        fun drawFooter(c: Canvas, pNum: Int) {
            c.drawLine(MARGIN, A4_HEIGHT_PT - 34f, A4_WIDTH_PT - MARGIN, A4_HEIGHT_PT - 34f, borderPaint)
            c.drawText(
                "DyeLab — Textile Dyeing Laboratory Recipe Report | Generated ${formattedDate()}",
                MARGIN,
                A4_HEIGHT_PT - 20f,
                mutedPaint
            )
            val pageLabel = "Page $pNum"
            c.drawText(
                pageLabel,
                A4_WIDTH_PT - MARGIN - mutedPaint.measureText(pageLabel),
                A4_HEIGHT_PT - 20f,
                mutedPaint
            )
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > A4_HEIGHT_PT - 48f) {
                drawFooter(canvas, pageNum)
                document.finishPage(page)
                pageNum += 1
                pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN
            }
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(26f)
            canvas.drawRect(MARGIN, y, A4_WIDTH_PT - MARGIN, y + 20f, sectionBgPaint)
            canvas.drawRect(MARGIN, y, MARGIN + 3.5f, y + 20f, headerBgPaint)
            canvas.drawText(title, MARGIN + 10f, y + 13.5f, sectionTitlePaint)
            y += 26f
        }

        fun drawTable(headers: List<String>, colWidths: List<Float>, rows: List<List<String>>) {
            ensureSpace(34f)
            val rowHeight = 18f
            // Header row
            canvas.drawRect(MARGIN, y, A4_WIDTH_PT - MARGIN, y + rowHeight, headerBgPaint)
            var x = MARGIN
            headers.forEachIndexed { idx, h ->
                canvas.drawText(h.take(28), x + 4f, y + 12.5f, tableHeaderTextPaint)
                x += colWidths[idx]
            }
            y += rowHeight

            if (rows.isEmpty()) {
                ensureSpace(rowHeight)
                canvas.drawRect(MARGIN, y, A4_WIDTH_PT - MARGIN, y + rowHeight, borderPaint)
                canvas.drawText("No entries recorded.", MARGIN + 6f, y + 12.5f, mutedPaint)
                y += rowHeight + 6f
                return
            }

            rows.forEachIndexed { rIdx, row ->
                ensureSpace(rowHeight + 2f)
                if (rIdx % 2 == 1) {
                    canvas.drawRect(MARGIN, y, A4_WIDTH_PT - MARGIN, y + rowHeight, sectionBgPaint)
                }
                canvas.drawRect(MARGIN, y, A4_WIDTH_PT - MARGIN, y + rowHeight, borderPaint)
                var rx = MARGIN
                row.forEachIndexed { cIdx, cell ->
                    val maxChars = (colWidths[cIdx] / 4.8f).toInt().coerceAtLeast(8)
                    val display = if (cell.length > maxChars) cell.take(maxChars - 1) + "…" else cell
                    canvas.drawText(display, rx + 4f, y + 12.5f, bodyPaint)
                    rx += colWidths[cIdx]
                }
                y += rowHeight
            }
            y += 8f
        }

        // --- Report Banner Header ---
        canvas.drawRect(MARGIN, y, A4_WIDTH_PT - MARGIN, y + 54f, headerBgPaint)
        canvas.drawRect(MARGIN, y + 54f, A4_WIDTH_PT - MARGIN, y + 57f, crimsonBarPaint)
        canvas.drawText("DYELAB — TEXTILE DYEING LABORATORY RECIPE REPORT", MARGIN + 12f, y + 23f, whiteTitlePaint)
        canvas.drawText(
            "Task #${task.taskNumber.toString().padStart(2, '0')}: ${task.taskName}   |   Date: ${formattedDate()}",
            MARGIN + 12f,
            y + 41f,
            whiteSubPaint
        )
        y += 68f

        // --- Student & Metadata Grid ---
        val userName = profile?.fullName?.ifBlank { "Lab Practitioner" } ?: "Lab Practitioner"
        val inst = profile?.institution?.ifBlank { "Textile Engineering Laboratory" } ?: "Textile Engineering Laboratory"
        val dept = profile?.departmentCode?.ifBlank { "Wet Process Engineering" } ?: "Wet Process Engineering"
        val idMeta = listOfNotNull(
            profile?.studentId?.takeIf { it.isNotBlank() }?.let { "ID: $it" },
            profile?.batch?.takeIf { it.isNotBlank() }?.let { "Batch: $it" },
            profile?.rollNumber?.takeIf { it.isNotBlank() }?.let { "Roll: $it" },
        ).joinToString("  |  ")

        drawSectionHeader("A. Laboratory Record & Fabric Information")
        val metaRows = listOf(
            listOf("Student / User", userName, "Institution", inst),
            listOf("Department", dept, "Academic Info", idMeta.ifBlank { "—" }),
            listOf("Fabric Type", task.fiberName.ifBlank { "Not Selected" }, "Fiber Category", task.fiberCategory.ifBlank { "—" }),
            listOf("Sample Weight", RecipeCalculator.formatWeight(task.totalFabricWeightGrams, task.weightDisplayUnit), "Selected Shade", "${task.shadeName.ifBlank { "—" }} (${task.shadeHex})"),
            listOf("Primary Dye Class", task.selectedDyeClass.ifBlank { "—" }, "Blend Mode", if (task.blended) "Multi-Component Blend (${task.components.size})" else "Single Fiber (100%)"),
        )
        drawTable(
            headers = listOf("Parameter", "Value", "Parameter", "Value"),
            colWidths = listOf(95f, 166f, 95f, 167f),
            rows = metaRows
        )

        // --- Independent Component Sections ---
        summary.components.forEachIndexed { idx, calc ->
            val stagePrefix = if (task.blended) "Stage ${idx + 1} — " else ""
            drawSectionHeader(
                "B${idx + 1}. ${stagePrefix}${calc.component.fiberName} Dyeing Recipe (${RecipeCalculator.formatValue(calc.component.blendPercentage, 1)}%)"
            )
            ensureSpace(22f)
            val compSummaryLine =
                "Component Weight: ${RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit)}   |   " +
                    "Liquor Ratio (M:L): 1:${RecipeCalculator.formatValue(calc.component.liquorRatio, 1)}   |   " +
                    "Total Liquor: ${RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)}   |   " +
                    "Stock Mode: ${calc.component.stockConcentrationMode.unitSuffix}"
            canvas.drawText(compSummaryLine, MARGIN + 2f, y + 11f, boldBodyPaint)
            y += 20f

            // Dye Table
            drawTable(
                headers = listOf("Dye Name", "Dye Class", "Dye %", "Stock (${calc.component.stockConcentrationMode.unitSuffix})", "Mass (g)", "Req. Vol (mL)"),
                colWidths = listOf(148f, 95f, 55f, 75f, 70f, 80f),
                rows = calc.dyes.map { d ->
                    listOf(
                        d.row.name.ifBlank { "Unnamed Dye" },
                        d.row.dyeClass.ifBlank { calc.component.recommendedDyeClass },
                        "${RecipeCalculator.formatValue(d.row.dyePercent)}%",
                        RecipeCalculator.formatValue(d.row.stockPercent),
                        RecipeCalculator.formatValue(d.dyeMassGrams, 4),
                        RecipeCalculator.formatValue(d.solutionVolumeMl)
                    )
                }
            )

            // Auxiliary Table
            drawTable(
                headers = listOf("Auxiliary Chemical", "Dosage (g/L)", "Stock / Addition", "Mass (g)", "Req. Vol (mL)"),
                colWidths = listOf(180f, 80f, 113f, 70f, 80f),
                rows = calc.auxiliaries.map { a ->
                    listOf(
                        a.row.name.ifBlank { "Unnamed Chemical" },
                        RecipeCalculator.formatValue(a.row.dosageGpl),
                        if (a.row.solidDirectAddition) "Direct Solid" else "${RecipeCalculator.formatValue(a.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                        RecipeCalculator.formatValue(a.chemicalMassGrams, 4),
                        if (a.row.solidDirectAddition) "0.00 (Solid)" else RecipeCalculator.formatValue(a.solutionVolumeMl)
                    )
                }
            )

            // Totals Box
            val waterTotals = mutableListOf(
                listOf("Total Dye Solution", RecipeCalculator.formatVolume(calc.totalDyeSolutionMl, task.volumeDisplayUnit), "Total Dye Mass", "${RecipeCalculator.formatValue(calc.totalDyeMassGrams, 4)} g"),
                listOf("Total Auxiliary Solution", RecipeCalculator.formatVolume(calc.totalAuxiliarySolutionMl, task.volumeDisplayUnit), "Direct Solid Mass", "${RecipeCalculator.formatValue(calc.totalDirectSolidMassGrams, 3)} g"),
                listOf("Total Chemical Solution", RecipeCalculator.formatVolume(calc.totalChemicalSolutionMl, task.volumeDisplayUnit), "Total Liquor Volume", RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)),
                listOf(
                    if (calc.containsDirectSolidAddition) "Est. Make-Up Water*" else "Required Make-Up Water",
                    RecipeCalculator.formatVolume(calc.estimatedMakeUpWaterMl, task.volumeDisplayUnit),
                    "Manual Adjustment",
                    "${RecipeCalculator.formatValue(calc.component.manualWaterAdjustmentMl)} mL"
                ),
            )
            drawTable(
                headers = listOf("Balance Metric", "Volume", "Mass / Reference", "Quantity"),
                colWidths = listOf(140f, 121f, 140f, 122f),
                rows = waterTotals
            )

            // Independent After-Treatments for this component
            calc.afterTreatments.forEach { at ->
                drawSectionHeader("After-Treatment (${calc.component.fiberName}): ${at.process.processType.displayName}")
                ensureSpace(18f)
                canvas.drawText(
                    "Fabric Weight: ${RecipeCalculator.formatWeight(at.fabricWeightGrams, task.weightDisplayUnit)}   |   " +
                        "M:L = 1:${RecipeCalculator.formatValue(at.process.liquorRatio, 1)}   |   " +
                        "Total Liquor: ${RecipeCalculator.formatVolume(at.totalLiquorMl, task.volumeDisplayUnit)}   |   " +
                        "Make-Up Water: ${RecipeCalculator.formatVolume(at.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}",
                    MARGIN + 2f,
                    y + 11f,
                    boldBodyPaint
                )
                y += 18f
                drawTable(
                    headers = listOf("Chemical Name", "Dosage (g/L)", "Stock / Mode", "Mass (g)", "Req. Vol (mL)"),
                    colWidths = listOf(180f, 80f, 113f, 70f, 80f),
                    rows = at.chemicals.map { c ->
                        listOf(
                            c.row.name.ifBlank { "Chemical" },
                            RecipeCalculator.formatValue(c.row.dosageGpl),
                            if (c.row.solidDirectAddition) "Direct Solid" else "${RecipeCalculator.formatValue(c.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                            RecipeCalculator.formatValue(c.chemicalMassGrams, 4),
                            if (c.row.solidDirectAddition) "0.00 (Solid)" else RecipeCalculator.formatValue(c.solutionVolumeMl)
                        )
                    }
                )
            }
        }

        if (task.notes.isNotBlank()) {
            drawSectionHeader("Laboratory Notes")
            ensureSpace(32f)
            canvas.drawText(task.notes.take(120), MARGIN + 4f, y + 12f, bodyPaint)
            y += 22f
        }

        ensureSpace(44f)
        y += 14f
        canvas.drawLine(MARGIN, y, MARGIN + 160f, y, borderPaint)
        canvas.drawLine(A4_WIDTH_PT - MARGIN - 160f, y, A4_WIDTH_PT - MARGIN, y, borderPaint)
        canvas.drawText("Student / Analyst Signature", MARGIN, y + 12f, mutedPaint)
        canvas.drawText("Lab Instructor / Supervisor", A4_WIDTH_PT - MARGIN - 160f, y + 12f, mutedPaint)

        drawFooter(canvas, pageNum)
        document.finishPage(page)

        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }

    private fun generatePureKotlinA4PdfBytes(
        task: RecipeTask,
        summary: CalculatedTaskSummary,
        profile: UserProfile?,
    ): ByteArray {
        val lines = mutableListOf<String>()
        lines += "DYELAB - TEXTILE DYEING LABORATORY RECIPE REPORT"
        lines += "Task #${task.taskNumber.toString().padStart(2, '0')}: ${task.taskName} | Date: ${formattedDate()}"
        lines += "User: ${profile?.fullName?.ifBlank { "Lab Practitioner" } ?: "Lab Practitioner"} | Institution: ${profile?.institution.orEmpty()}"
        lines += "Fabric: ${task.fiberName} (${task.fiberCategory}) | Sample Weight: ${RecipeCalculator.formatWeight(task.totalFabricWeightGrams, task.weightDisplayUnit)}"
        lines += "Shade: ${task.shadeName} (${task.shadeHex}) | Dye Class: ${task.selectedDyeClass}"
        lines += "--------------------------------------------------------------------------"
        summary.components.forEachIndexed { idx, calc ->
            lines += "Stage ${idx + 1}: ${calc.component.fiberName} (${RecipeCalculator.formatValue(calc.component.blendPercentage, 1)}%) | Wt: ${RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit)} | M:L 1:${RecipeCalculator.formatValue(calc.component.liquorRatio, 1)} | Total Liquor: ${RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)}"
            calc.dyes.forEach { d ->
                lines += "  Dye: ${d.row.name} | ${RecipeCalculator.formatValue(d.row.dyePercent)}% | Mass: ${RecipeCalculator.formatValue(d.dyeMassGrams, 4)} g | Sol: ${RecipeCalculator.formatValue(d.solutionVolumeMl)} mL"
            }
            calc.auxiliaries.forEach { a ->
                lines += "  Aux: ${a.row.name} | ${RecipeCalculator.formatValue(a.row.dosageGpl)} g/L | Mass: ${RecipeCalculator.formatValue(a.chemicalMassGrams, 4)} g | Sol: ${RecipeCalculator.formatValue(a.solutionVolumeMl)} mL"
            }
            lines += "  Balance: Dye Sol ${RecipeCalculator.formatVolume(calc.totalDyeSolutionMl, task.volumeDisplayUnit)} | Aux Sol ${RecipeCalculator.formatVolume(calc.totalAuxiliarySolutionMl, task.volumeDisplayUnit)} | Water ${RecipeCalculator.formatVolume(calc.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}"
            calc.afterTreatments.forEach { at ->
                lines += "  After-Treatment: ${at.process.processType.displayName} | M:L 1:${RecipeCalculator.formatValue(at.process.liquorRatio, 1)} | Liquor ${RecipeCalculator.formatVolume(at.totalLiquorMl, task.volumeDisplayUnit)} | Water ${RecipeCalculator.formatVolume(at.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}"
                at.chemicals.forEach { c ->
                    lines += "    - ${c.row.name}: ${RecipeCalculator.formatValue(c.row.dosageGpl)} g/L -> ${RecipeCalculator.formatValue(c.chemicalMassGrams, 4)} g / ${RecipeCalculator.formatValue(c.solutionVolumeMl)} mL"
                }
            }
        }
        fun pdfEscape(s: String): String = s
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .replace(Regex("[^\\x20-\\x7E]"), " ")

        val contentStream = buildString {
            append("BT\n/F1 10 Tf\n36 806 Td\n14 TL\n")
            lines.take(52).forEachIndexed { i, line ->
                if (i == 0) append("(${pdfEscape(line)}) Tj\n")
                else append("T* (${pdfEscape(line)}) Tj\n")
            }
            append("ET\n")
        }
        val streamBytes = contentStream.toByteArray(Charsets.US_ASCII)
        val out = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()
        fun writeAscii(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))
        writeAscii("%PDF-1.4\n")
        offsets += out.size()
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        offsets += out.size()
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")
        offsets += out.size()
        writeAscii("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $A4_WIDTH_PT $A4_HEIGHT_PT] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n")
        offsets += out.size()
        writeAscii("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")
        offsets += out.size()
        writeAscii("5 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n")
        out.write(streamBytes)
        writeAscii("\nendstream\nendobj\n")
        val xrefPos = out.size()
        writeAscii("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { off -> writeAscii(String.format(Locale.US, "%010d 00000 n \n", off)) }
        writeAscii("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefPos\n%%EOF\n")
        return out.toByteArray()
    }

    // =========================================================================
    // 2. MICROSOFT WORD (.docx) OOXML GENERATOR (Zero external dependencies)
    // =========================================================================

    fun generateDocxBytes(
        task: RecipeTask,
        summary: CalculatedTaskSummary,
        profile: UserProfile?,
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            zip.putXml(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""
            )
            zip.putXml(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""
            )
            zip.putXml("word/document.xml", buildWordDocumentXml(task, summary, profile))
        }
        return baos.toByteArray()
    }

    private fun buildWordDocumentXml(
        task: RecipeTask,
        summary: CalculatedTaskSummary,
        profile: UserProfile?,
    ): String {
        val sb = StringBuilder()
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:body>"""
        )

        fun addParagraph(text: String, bold: Boolean = false, sizeHalfPt: Int = 20, colorHex: String = "17221E") {
            val boldXml = if (bold) "<w:b/>" else ""
            sb.append(
                """<w:p><w:r><w:rPr>$boldXml<w:color w:val="$colorHex"/><w:sz w:val="$sizeHalfPt"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
            )
        }

        fun addTable(headers: List<String>, rows: List<List<String>>) {
            sb.append(
                """<w:tbl><w:tblPr><w:tblW w:w="10000" w:type="dxa"/><w:tblBorders>
<w:top w:val="single" w:sz="4" w:color="C5D2CD"/><w:left w:val="single" w:sz="4" w:color="C5D2CD"/>
<w:bottom w:val="single" w:sz="4" w:color="C5D2CD"/><w:right w:val="single" w:sz="4" w:color="C5D2CD"/>
<w:insideH w:val="single" w:sz="4" w:color="D8E2DE"/><w:insideV w:val="single" w:sz="4" w:color="D8E2DE"/>
</w:tblBorders></w:tblPr>"""
            )
            // Header row
            sb.append("<w:tr>")
            headers.forEach { h ->
                sb.append(
                    """<w:tc><w:tcPr><w:shd w:val="clear" w:fill="006A4E"/></w:tcPr><w:p><w:r><w:rPr><w:b/><w:color w:val="FFFFFF"/><w:sz w:val="18"/></w:rPr><w:t>${xmlEscape(h)}</w:t></w:r></w:p></w:tc>"""
                )
            }
            sb.append("</w:tr>")
            rows.forEach { row ->
                sb.append("<w:tr>")
                row.forEach { cell ->
                    sb.append(
                        """<w:tc><w:p><w:r><w:rPr><w:sz w:val="18"/></w:rPr><w:t xml:space="preserve">${xmlEscape(cell)}</w:t></w:r></w:p></w:tc>"""
                    )
                }
                sb.append("</w:tr>")
            }
            sb.append("</w:tbl>")
            addParagraph("", sizeHalfPt = 10)
        }

        addParagraph("DYELAB — TEXTILE DYEING LABORATORY RECIPE REPORT", bold = true, sizeHalfPt = 30, colorHex = "006A4E")
        addParagraph(
            "Task #${task.taskNumber.toString().padStart(2, '0')}: ${task.taskName} | Date: ${formattedDate()}",
            bold = true,
            sizeHalfPt = 20,
            colorHex = "C82333"
        )
        addParagraph("A. Fabric & Student Information", bold = true, sizeHalfPt = 24, colorHex = "006A4E")
        addTable(
            headers = listOf("Field", "Value"),
            rows = listOf(
                listOf("User Name", profile?.fullName?.ifBlank { "Lab Practitioner" } ?: "Lab Practitioner"),
                listOf("Institution", profile?.institution?.ifBlank { "—" } ?: "—"),
                listOf("Department / Student ID / Batch / Roll", listOfNotNull(
                    profile?.departmentCode?.takeIf { it.isNotBlank() },
                    profile?.studentId?.takeIf { it.isNotBlank() }?.let { "ID: $it" },
                    profile?.batch?.takeIf { it.isNotBlank() }?.let { "Batch: $it" },
                    profile?.rollNumber?.takeIf { it.isNotBlank() }?.let { "Roll: $it" },
                ).joinToString(" | ").ifBlank { "—" }),
                listOf("Fabric Type", task.fiberName.ifBlank { "—" }),
                listOf("Fiber Category", task.fiberCategory.ifBlank { "—" }),
                listOf("Total Sample Weight", RecipeCalculator.formatWeight(task.totalFabricWeightGrams, task.weightDisplayUnit)),
                listOf("Selected Shade", "${task.shadeName.ifBlank { "—" }} (${task.shadeHex})"),
                listOf("Primary Dye Class", task.selectedDyeClass.ifBlank { "—" }),
            )
        )

        summary.components.forEachIndexed { idx, calc ->
            addParagraph(
                "Component ${idx + 1}: ${calc.component.fiberName} (${RecipeCalculator.formatValue(calc.component.blendPercentage, 1)}%) — Weight: ${RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit)} | M:L = 1:${RecipeCalculator.formatValue(calc.component.liquorRatio, 1)} | Total Liquor: ${RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)}",
                bold = true,
                sizeHalfPt = 22,
                colorHex = "006A4E"
            )
            addParagraph("Dye Details", bold = true, sizeHalfPt = 20)
            addTable(
                headers = listOf("Dye Name", "Dye %", "Stock (${calc.component.stockConcentrationMode.unitSuffix})", "Mass (g)", "Required Amount (mL)"),
                rows = calc.dyes.map { d ->
                    listOf(
                        d.row.name.ifBlank { "Unnamed Dye" },
                        "${RecipeCalculator.formatValue(d.row.dyePercent)}%",
                        RecipeCalculator.formatValue(d.row.stockPercent),
                        RecipeCalculator.formatValue(d.dyeMassGrams, 4),
                        RecipeCalculator.formatValue(d.solutionVolumeMl)
                    )
                }
            )
            addParagraph("Auxiliary Chemicals", bold = true, sizeHalfPt = 20)
            addTable(
                headers = listOf("Chemical Name", "Dosage (g/L)", "Stock / Mode", "Mass (g)", "Required Amount (mL)"),
                rows = calc.auxiliaries.map { a ->
                    listOf(
                        a.row.name.ifBlank { "Unnamed Chemical" },
                        RecipeCalculator.formatValue(a.row.dosageGpl),
                        if (a.row.solidDirectAddition) "Direct Solid" else "${RecipeCalculator.formatValue(a.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                        RecipeCalculator.formatValue(a.chemicalMassGrams, 4),
                        if (a.row.solidDirectAddition) "0.00 (Solid)" else RecipeCalculator.formatValue(a.solutionVolumeMl)
                    )
                }
            )
            addParagraph("Total Calculation Summary", bold = true, sizeHalfPt = 20)
            addTable(
                headers = listOf("Total Metric", "Value"),
                rows = listOf(
                    listOf("Total Dye Solution", RecipeCalculator.formatVolume(calc.totalDyeSolutionMl, task.volumeDisplayUnit)),
                    listOf("Total Auxiliary Chemical Solution", RecipeCalculator.formatVolume(calc.totalAuxiliarySolutionMl, task.volumeDisplayUnit)),
                    listOf("Total Chemical Solution", RecipeCalculator.formatVolume(calc.totalChemicalSolutionMl, task.volumeDisplayUnit)),
                    listOf("Direct Solid Mass Added", "${RecipeCalculator.formatValue(calc.totalDirectSolidMassGrams, 3)} g"),
                    listOf("Estimated Make-Up Water", RecipeCalculator.formatVolume(calc.estimatedMakeUpWaterMl, task.volumeDisplayUnit)),
                    listOf("Total Liquor Volume", RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)),
                )
            )

            calc.afterTreatments.forEach { at ->
                addParagraph(
                    "After-Treatment (${calc.component.fiberName}): ${at.process.processType.displayName} — M:L 1:${RecipeCalculator.formatValue(at.process.liquorRatio, 1)} | Total Liquor: ${RecipeCalculator.formatVolume(at.totalLiquorMl, task.volumeDisplayUnit)} | Water: ${RecipeCalculator.formatVolume(at.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}",
                    bold = true,
                    sizeHalfPt = 20,
                    colorHex = "2E5E4E"
                )
                addTable(
                    headers = listOf("Chemical Name", "Dosage (g/L)", "Stock / Mode", "Mass (g)", "Required Amount (mL)"),
                    rows = at.chemicals.map { c ->
                        listOf(
                            c.row.name.ifBlank { "Chemical" },
                            RecipeCalculator.formatValue(c.row.dosageGpl),
                            if (c.row.solidDirectAddition) "Direct Solid" else "${RecipeCalculator.formatValue(c.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                            RecipeCalculator.formatValue(c.chemicalMassGrams, 4),
                            if (c.row.solidDirectAddition) "0.00 (Solid)" else RecipeCalculator.formatValue(c.solutionVolumeMl)
                        )
                    }
                )
            }
        }

        // ISO A4 page geometry in twips (210mm x 297mm)
        sb.append(
            """<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080"/></w:sectPr>
</w:body></w:document>"""
        )
        return sb.toString()
    }

    // =========================================================================
    // 3. MICROSOFT EXCEL (.xlsx) OOXML GENERATOR (Multi-sheet per component)
    // =========================================================================

    fun generateXlsxBytes(
        task: RecipeTask,
        summary: CalculatedTaskSummary,
        profile: UserProfile?,
    ): ByteArray {
        val sheets = mutableListOf<Pair<String, List<List<Any>>>>()

        // Sheet 1: Overview
        val overviewRows = mutableListOf<List<Any>>(
            listOf("DyeLab — Textile Dyeing Laboratory Recipe Report"),
            listOf("Task Name", task.taskName, "Task Number", task.taskNumber),
            listOf("Date", formattedDate(), "User", profile?.fullName?.ifBlank { "Lab Practitioner" } ?: "Lab Practitioner"),
            listOf("Institution", profile?.institution.orEmpty(), "Department", profile?.departmentCode.orEmpty()),
            listOf("Student ID", profile?.studentId.orEmpty(), "Batch / Roll", "${profile?.batch.orEmpty()} / ${profile?.rollNumber.orEmpty()}"),
            listOf("Fabric Type", task.fiberName, "Category", task.fiberCategory),
            listOf("Sample Weight (g)", task.totalFabricWeightGrams, "Selected Shade", "${task.shadeName} (${task.shadeHex})"),
            listOf("Primary Dye Class", task.selectedDyeClass, "Blended Fabric", if (task.blended) "Yes" else "No"),
            emptyList(),
            listOf("Component", "Blend %", "Weight (g)", "Liquor Ratio", "Total Liquor (mL)", "Total Dye Vol (mL)", "Total Aux Vol (mL)", "Est. Water (mL)")
        )
        summary.components.forEach { c ->
            overviewRows += listOf(
                c.component.fiberName,
                c.component.blendPercentage,
                c.componentWeightGrams,
                c.component.liquorRatio,
                c.totalLiquorMl,
                c.totalDyeSolutionMl,
                c.totalAuxiliarySolutionMl,
                c.estimatedMakeUpWaterMl
            )
        }
        sheets += "Summary" to overviewRows

        // Independent worksheet per fiber component
        summary.components.forEachIndexed { idx, calc ->
            val rawTitle = "${idx + 1}_${calc.component.fiberName}"
                .replace(Regex("[\\\\/*?:\\[\\]]"), "")
                .take(30)
            sheets += rawTitle to buildComponentSheetRows(calc)
        }

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            val sheetOverrides = sheets.indices.joinToString("\n") { i ->
                """  <Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            zip.putXml(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
$sheetOverrides
</Types>"""
            )
            zip.putXml(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            val wbSheetsXml = sheets.mapIndexed { i, (name, _) ->
                """    <sheet name="${xmlEscape(name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("\n")
            zip.putXml(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$wbSheetsXml
  </sheets>
</workbook>"""
            )
            val wbRelsXml = sheets.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            }
            zip.putXml(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$wbRelsXml
  <Relationship Id="rIdStyle" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""
            )
            zip.putXml(
                "xl/styles.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF006A4E"/></patternFill></fill>
  </fills>
  <borders count="1"><border/></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""
            )

            sheets.forEachIndexed { idx, (_, rows) ->
                zip.putXml("xl/worksheets/sheet${idx + 1}.xml", buildWorksheetXml(rows))
            }
        }
        return baos.toByteArray()
    }

    private fun buildComponentSheetRows(calc: CalculatedComponentRecipe): List<List<Any>> {
        val rows = mutableListOf<List<Any>>()
        rows += listOf("${calc.component.fiberName} Dyeing Recipe (${calc.component.recommendedDyeClass})")
        rows += listOf("Blend %", calc.component.blendPercentage, "Component Weight (g)", calc.componentWeightGrams)
        rows += listOf("Liquor Ratio (1:L)", calc.component.liquorRatio, "Total Liquor (mL)", calc.totalLiquorMl)
        rows.add(emptyList())
        rows += listOf("DYE DETAILS")
        rows += listOf("Dye Name", "Dye Class", "Dye %", "Stock (${calc.component.stockConcentrationMode.unitSuffix})", "Dye Mass (g)", "Required Solution (mL)")
        calc.dyes.forEach { d ->
            rows += listOf(d.row.name, d.row.dyeClass, d.row.dyePercent, d.row.stockPercent, d.dyeMassGrams, d.solutionVolumeMl)
        }
        rows.add(emptyList())
        rows += listOf("AUXILIARY CHEMICALS")
        rows += listOf("Chemical Name", "Dosage (g/L)", "Mode", "Stock Conc.", "Mass (g)", "Required Solution (mL)")
        calc.auxiliaries.forEach { a ->
            rows += listOf(
                a.row.name,
                a.row.dosageGpl,
                if (a.row.solidDirectAddition) "Direct Solid" else "Stock Solution",
                if (a.row.solidDirectAddition) 0.0 else a.row.stockPercent,
                a.chemicalMassGrams,
                a.solutionVolumeMl
            )
        }
        rows.add(emptyList())
        rows += listOf("TOTAL BALANCE")
        rows += listOf("Total Dye Solution (mL)", calc.totalDyeSolutionMl)
        rows += listOf("Total Auxiliary Solution (mL)", calc.totalAuxiliarySolutionMl)
        rows += listOf("Total Chemical Solution (mL)", calc.totalChemicalSolutionMl)
        rows += listOf("Direct Solid Mass (g)", calc.totalDirectSolidMassGrams)
        rows += listOf("Estimated Make-Up Water (mL)", calc.estimatedMakeUpWaterMl)
        rows += listOf("Total Liquor Volume (mL)", calc.totalLiquorMl)

        calc.afterTreatments.forEach { at: CalculatedAfterTreatment ->
            rows.add(emptyList())
            rows += listOf("AFTER-TREATMENT: ${at.process.processType.displayName.uppercase(Locale.US)}")
            rows += listOf("Fabric Weight (g)", at.fabricWeightGrams, "Liquor Ratio", at.process.liquorRatio, "Total Liquor (mL)", at.totalLiquorMl)
            rows += listOf("Chemical Name", "Dosage (g/L)", "Mode", "Stock Conc.", "Mass (g)", "Required Solution (mL)")
            at.chemicals.forEach { c ->
                rows += listOf(
                    c.row.name,
                    c.row.dosageGpl,
                    if (c.row.solidDirectAddition) "Direct Solid" else "Stock Solution",
                    if (c.row.solidDirectAddition) 0.0 else c.row.stockPercent,
                    c.chemicalMassGrams,
                    c.solutionVolumeMl
                )
            }
            rows += listOf("Total Chemical Solution (mL)", at.totalChemicalSolutionMl, "Estimated Make-Up Water (mL)", at.estimatedMakeUpWaterMl)
        }
        return rows
    }

    private fun buildWorksheetXml(rows: List<List<Any>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rowNum = rIdx + 1
            sb.append("""<row r="$rowNum">""")
            row.forEachIndexed { cIdx, cellVal ->
                val ref = "${colLetter(cIdx)}$rowNum"
                val styleAttr = if (rIdx == 0) """ s="1"""" else ""
                when (cellVal) {
                    is Number -> sb.append("""<c r="$ref"$styleAttr><v>$cellVal</v></c>""")
                    else -> sb.append("""<c r="$ref" t="inlineStr"$styleAttr><is><t>${xmlEscape(cellVal.toString())}</t></is></c>""")
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    private fun ZipOutputStream.putXml(entryName: String, content: String) {
        putNextEntry(ZipEntry(entryName))
        write(content.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
