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
    private const val MARGIN = 40f

    private fun formattedDate(): String =
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())

    fun suggestedFileName(task: RecipeTask, extension: String): String {
        val safeName = task.taskName
            .replace(Regex("[^a-zA-Z0-9_\\-]+"), "_")
            .trim('_')
            .ifBlank { "DyePro_Recipe" }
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
        val chooser = Intent.createChooser(shareIntent, "Share DyePro Recipe Report").apply {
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
        val jobName = "DyePro - ${task.taskName}"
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
    // 1. CLEAN MINIMAL A4 PDF GENERATOR (595 x 842 pt)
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

        val sagePrimary = Color.parseColor("#2B7A66")
        val darkText = Color.parseColor("#1F2D29")
        val mutedText = Color.parseColor("#5B6E68")
        val softHeaderBg = Color.parseColor("#EDF6F2")
        val zebraBg = Color.parseColor("#F8FBFA")
        val borderLight = Color.parseColor("#D6E2DD")

        val accentRulePaint = Paint().apply { color = sagePrimary; style = Paint.Style.FILL }
        val tableHeaderBgPaint = Paint().apply { color = softHeaderBg; style = Paint.Style.FILL }
        val zebraRowPaint = Paint().apply { color = zebraBg; style = Paint.Style.FILL }
        val borderPaint = Paint().apply { color = borderLight; style = Paint.Style.STROKE; strokeWidth = 0.75f }

        val brandTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sagePrimary
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val brandSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 9.5f
        }
        val rightTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sagePrimary
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = darkText
            textSize = 9f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedText
            textSize = 8f
        }

        fun drawFooter(c: Canvas, pNum: Int) {
            c.drawLine(MARGIN, A4_HEIGHT_PT - 34f, A4_WIDTH_PT - MARGIN, A4_HEIGHT_PT - 34f, borderPaint)
            c.drawText(
                "DyePro  •  Textile Dyeing Recipe Report  •  ${formattedDate()}",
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
            if (y + neededHeight > A4_HEIGHT_PT - 50f) {
                drawFooter(canvas, pageNum)
                document.finishPage(page)
                pageNum += 1
                pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageNum).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN
            }
        }

        fun drawSectionHeading(title: String) {
            ensureSpace(24f)
            canvas.drawText(title, MARGIN, y + 13f, sectionTitlePaint)
            y += 20f
        }

        fun drawSubHeading(title: String) {
            ensureSpace(18f)
            canvas.drawText(title, MARGIN, y + 11f, subHeadingPaint)
            y += 16f
        }

        fun drawTable(headers: List<String>, colWidths: List<Float>, rows: List<List<String>>) {
            ensureSpace(42f)
            val rowHeight = 20f
            val rightEdge = A4_WIDTH_PT - MARGIN

            // Soft minimal header bar
            canvas.drawRect(MARGIN, y, rightEdge, y + rowHeight, tableHeaderBgPaint)
            canvas.drawLine(MARGIN, y, rightEdge, y, borderPaint)
            canvas.drawLine(MARGIN, y + rowHeight, rightEdge, y + rowHeight, borderPaint)
            var x = MARGIN
            headers.forEachIndexed { idx, h ->
                canvas.drawText(h.take(28), x + 6f, y + 13.5f, tableHeaderTextPaint)
                x += colWidths[idx]
            }
            y += rowHeight

            if (rows.isEmpty()) {
                ensureSpace(rowHeight)
                canvas.drawLine(MARGIN, y + rowHeight, rightEdge, y + rowHeight, borderPaint)
                canvas.drawText("No entries recorded.", MARGIN + 6f, y + 13.5f, mutedPaint)
                y += rowHeight + 10f
                return
            }

            rows.forEachIndexed { rIdx, row ->
                ensureSpace(rowHeight + 2f)
                if (rIdx % 2 == 1) {
                    canvas.drawRect(MARGIN, y, rightEdge, y + rowHeight, zebraRowPaint)
                }
                canvas.drawLine(MARGIN, y + rowHeight, rightEdge, y + rowHeight, borderPaint)
                var rx = MARGIN
                row.forEachIndexed { cIdx, cell ->
                    val maxChars = (colWidths[cIdx] / 4.9f).toInt().coerceAtLeast(8)
                    val display = if (cell.length > maxChars) cell.take(maxChars - 1) + "…" else cell
                    canvas.drawText(display, rx + 6f, y + 13.5f, bodyPaint)
                    rx += colWidths[cIdx]
                }
                y += rowHeight
            }
            y += 12f
        }

        // --- Minimal DyePro Top Header ---
        canvas.drawText("DyePro", MARGIN, y + 20f, brandTitlePaint)
        canvas.drawText("Textile Dyeing Recipe Report", MARGIN, y + 34f, brandSubPaint)

        val rightTitle = task.taskName
        val rightDate = formattedDate()
        canvas.drawText(
            rightTitle,
            A4_WIDTH_PT - MARGIN - rightTitlePaint.measureText(rightTitle),
            y + 16f,
            rightTitlePaint
        )
        canvas.drawText(
            rightDate,
            A4_WIDTH_PT - MARGIN - brandSubPaint.measureText(rightDate),
            y + 32f,
            brandSubPaint
        )
        y += 44f
        canvas.drawRect(MARGIN, y, A4_WIDTH_PT - MARGIN, y + 1.5f, accentRulePaint)
        y += 18f

        // --- Fabric & Basic Information Table ---
        drawSectionHeading("Fabric Details")
        val preparedBy = profile?.fullName?.trim().orEmpty().ifBlank { "—" }
        val metaRows = listOf(
            listOf("Prepared By", preparedBy, "Fabric Type", task.fiberName.ifBlank { "—" }),
            listOf("Category", task.fiberCategory.ifBlank { "—" }, "Sample Weight", RecipeCalculator.formatWeight(task.totalFabricWeightGrams, task.weightDisplayUnit)),
            listOf("Shade", "${task.shadeName.ifBlank { "—" }} (${task.shadeHex})", "Dye Class", task.selectedDyeClass.ifBlank { "—" }),
        )
        drawTable(
            headers = listOf("Parameter", "Value", "Parameter", "Value"),
            colWidths = listOf(90f, 167f, 90f, 168f),
            rows = metaRows
        )

        // --- Independent Component Recipe Sections ---
        summary.components.forEachIndexed { idx, calc ->
            val heading = if (task.blended) {
                "Stage ${idx + 1}: ${calc.component.fiberName} (${RecipeCalculator.formatValue(calc.component.blendPercentage, 1)}%)"
            } else {
                "${calc.component.fiberName} Dyeing Recipe"
            }
            drawSectionHeading(heading)

            drawTable(
                headers = listOf("Component Weight", "Liquor Ratio (M:L)", "Total Liquor", "Stock Mode"),
                colWidths = listOf(128f, 128f, 129f, 130f),
                rows = listOf(
                    listOf(
                        RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit),
                        "1:${RecipeCalculator.formatValue(calc.component.liquorRatio, 1)}",
                        RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit),
                        calc.component.stockConcentrationMode.unitSuffix,
                    )
                )
            )

            // Dyes Table (preserves drag-and-drop order)
            drawSubHeading("Dyes")
            drawTable(
                headers = listOf("Dye Name", "Shade %", "Stock (${calc.component.stockConcentrationMode.unitSuffix})", "Mass (g)", "Quantity"),
                colWidths = listOf(195f, 70f, 85f, 75f, 90f),
                rows = calc.dyes.map { d ->
                    listOf(
                        d.row.name.ifBlank { "Unnamed Dye" },
                        "${RecipeCalculator.formatValue(d.row.dyePercent)}%",
                        RecipeCalculator.formatValue(d.row.stockPercent),
                        RecipeCalculator.formatValue(d.dyeMassGrams, 4),
                        RecipeCalculator.formatVolume(d.solutionVolumeMl, task.volumeDisplayUnit),
                    )
                }
            )

            // Auxiliary Chemicals Table (preserves drag-and-drop order)
            drawSubHeading("Auxiliary Chemicals")
            drawTable(
                headers = listOf("Chemical", "Dosage (g/L)", "Stock / Mode", "Mass (g)", "Quantity"),
                colWidths = listOf(195f, 75f, 90f, 70f, 85f),
                rows = calc.auxiliaries.map { a ->
                    listOf(
                        a.row.name.ifBlank { "Chemical" },
                        RecipeCalculator.formatValue(a.row.dosageGpl),
                        if (a.row.solidDirectAddition) "Direct Solid" else "${RecipeCalculator.formatValue(a.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                        RecipeCalculator.formatValue(a.chemicalMassGrams, 4),
                        if (a.row.solidDirectAddition) "${RecipeCalculator.formatValue(a.chemicalMassGrams, 3)} g"
                        else RecipeCalculator.formatVolume(a.solutionVolumeMl, task.volumeDisplayUnit),
                    )
                }
            )

            // Bath Summary Table
            drawSubHeading("Water & Bath Summary")
            val summaryRows = buildList {
                add(listOf("Total Dye Solution", RecipeCalculator.formatVolume(calc.totalDyeSolutionMl, task.volumeDisplayUnit)))
                add(listOf("Total Auxiliary Solution", RecipeCalculator.formatVolume(calc.totalAuxiliarySolutionMl, task.volumeDisplayUnit)))
                if (calc.totalDirectSolidMassGrams > 0.0) {
                    add(listOf("Direct Solid Mass", "${RecipeCalculator.formatValue(calc.totalDirectSolidMassGrams, 3)} g"))
                }
                add(
                    listOf(
                        if (calc.containsDirectSolidAddition) "Estimated Make-Up Water" else "Required Make-Up Water",
                        RecipeCalculator.formatVolume(calc.estimatedMakeUpWaterMl, task.volumeDisplayUnit)
                    )
                )
                add(listOf("Total Bath Liquor", RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)))
            }
            drawTable(
                headers = listOf("Item", "Quantity"),
                colWidths = listOf(330f, 185f),
                rows = summaryRows
            )

            // Independent After-Treatment Sections
            calc.afterTreatments.forEach { at ->
                drawSectionHeading("After-Treatment: ${at.process.processType.displayName} (${calc.component.fiberName})")
                drawSubHeading(
                    "M:L 1:${RecipeCalculator.formatValue(at.process.liquorRatio, 1)}  •  Total Liquor: ${RecipeCalculator.formatVolume(at.totalLiquorMl, task.volumeDisplayUnit)}  •  Make-Up Water: ${RecipeCalculator.formatVolume(at.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}"
                )
                drawTable(
                    headers = listOf("Chemical", "Dosage (g/L)", "Stock / Mode", "Mass (g)", "Quantity"),
                    colWidths = listOf(195f, 75f, 90f, 70f, 85f),
                    rows = at.chemicals.map { c ->
                        listOf(
                            c.row.name.ifBlank { "Chemical" },
                            RecipeCalculator.formatValue(c.row.dosageGpl),
                            if (c.row.solidDirectAddition) "Direct Solid" else "${RecipeCalculator.formatValue(c.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                            RecipeCalculator.formatValue(c.chemicalMassGrams, 4),
                            if (c.row.solidDirectAddition) "${RecipeCalculator.formatValue(c.chemicalMassGrams, 3)} g"
                            else RecipeCalculator.formatVolume(c.solutionVolumeMl, task.volumeDisplayUnit),
                        )
                    }
                )
            }
        }

        if (task.notes.isNotBlank()) {
            drawSectionHeading("Notes")
            ensureSpace(28f)
            canvas.drawText(task.notes.take(120), MARGIN, y + 12f, bodyPaint)
            y += 22f
        }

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
        lines += "DyePro - Textile Dyeing Recipe Report"
        lines += "Recipe: ${task.taskName} | Date: ${formattedDate()}"
        val userName = profile?.fullName?.trim().orEmpty()
        if (userName.isNotEmpty()) {
            lines += "Prepared By: $userName"
        }
        lines += "Fabric: ${task.fiberName} (${task.fiberCategory}) | Sample Weight: ${RecipeCalculator.formatWeight(task.totalFabricWeightGrams, task.weightDisplayUnit)}"
        lines += "Shade: ${task.shadeName} (${task.shadeHex}) | Dye Class: ${task.selectedDyeClass}"
        lines += "--------------------------------------------------------------------------"
        summary.components.forEachIndexed { idx, calc ->
            lines += "Stage ${idx + 1}: ${calc.component.fiberName} (${RecipeCalculator.formatValue(calc.component.blendPercentage, 1)}%) | Wt: ${RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit)} | M:L 1:${RecipeCalculator.formatValue(calc.component.liquorRatio, 1)} | Total Liquor: ${RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)}"
            calc.dyes.forEach { d ->
                lines += "  Dye: ${d.row.name} | ${RecipeCalculator.formatValue(d.row.dyePercent)}% | Mass: ${RecipeCalculator.formatValue(d.dyeMassGrams, 4)} g | Qty: ${RecipeCalculator.formatVolume(d.solutionVolumeMl, task.volumeDisplayUnit)}"
            }
            calc.auxiliaries.forEach { a ->
                lines += "  Chemical: ${a.row.name} | ${RecipeCalculator.formatValue(a.row.dosageGpl)} g/L | Mass: ${RecipeCalculator.formatValue(a.chemicalMassGrams, 4)} g | Qty: ${RecipeCalculator.formatVolume(a.solutionVolumeMl, task.volumeDisplayUnit)}"
            }
            lines += "  Summary: Dye ${RecipeCalculator.formatVolume(calc.totalDyeSolutionMl, task.volumeDisplayUnit)} | Aux ${RecipeCalculator.formatVolume(calc.totalAuxiliarySolutionMl, task.volumeDisplayUnit)} | Water ${RecipeCalculator.formatVolume(calc.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}"
            calc.afterTreatments.forEach { at ->
                lines += "  After-Treatment: ${at.process.processType.displayName} | M:L 1:${RecipeCalculator.formatValue(at.process.liquorRatio, 1)} | Liquor ${RecipeCalculator.formatVolume(at.totalLiquorMl, task.volumeDisplayUnit)} | Water ${RecipeCalculator.formatVolume(at.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}"
                at.chemicals.forEach { c ->
                    lines += "    - ${c.row.name}: ${RecipeCalculator.formatValue(c.row.dosageGpl)} g/L -> ${RecipeCalculator.formatValue(c.chemicalMassGrams, 4)} g / ${RecipeCalculator.formatVolume(c.solutionVolumeMl, task.volumeDisplayUnit)}"
                }
            }
        }
        fun pdfEscape(s: String): String = s
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .replace(Regex("[^\\x20-\\x7E]"), " ")

        val contentStream = buildString {
            append("BT\n/F1 10 Tf\n40 802 Td\n14 TL\n")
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
    // 2. MICROSOFT WORD (.docx) OOXML GENERATOR (Clean minimal tables)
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
            zip.putXml(
                "word/_rels/document.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"/>"""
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

        fun addParagraph(text: String, bold: Boolean = false, sizeHalfPt: Int = 20, colorHex: String = "1F2D29") {
            val boldXml = if (bold) "<w:b/>" else ""
            sb.append(
                """<w:p><w:r><w:rPr>$boldXml<w:color w:val="$colorHex"/><w:sz w:val="$sizeHalfPt"/></w:rPr><w:t xml:space="preserve">${xmlEscape(text)}</w:t></w:r></w:p>"""
            )
        }

        fun addTable(headers: List<String>, rows: List<List<String>>) {
            sb.append(
                """<w:tbl><w:tblPr><w:tblW w:w="10000" w:type="dxa"/><w:tblBorders>
<w:top w:val="single" w:sz="4" w:color="D6E2DD"/><w:left w:val="none"/>
<w:bottom w:val="single" w:sz="4" w:color="D6E2DD"/><w:right w:val="none"/>
<w:insideH w:val="single" w:sz="4" w:color="E5EEEA"/><w:insideV w:val="none"/>
</w:tblBorders></w:tblPr>"""
            )
            sb.append("<w:tr>")
            headers.forEach { h ->
                sb.append(
                    """<w:tc><w:tcPr><w:shd w:val="clear" w:fill="EDF6F2"/></w:tcPr><w:p><w:r><w:rPr><w:b/><w:color w:val="1F2D29"/><w:sz w:val="18"/></w:rPr><w:t>${xmlEscape(h)}</w:t></w:r></w:p></w:tc>"""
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

        addParagraph("DyePro", bold = true, sizeHalfPt = 36, colorHex = "2B7A66")
        addParagraph(
            "Textile Dyeing Recipe Report  •  ${task.taskName}  •  ${formattedDate()}",
            bold = false,
            sizeHalfPt = 19,
            colorHex = "5B6E68"
        )
        addParagraph("Fabric Details", bold = true, sizeHalfPt = 24, colorHex = "2B7A66")
        val infoRows = buildList {
            val name = profile?.fullName?.trim().orEmpty()
            if (name.isNotEmpty()) add(listOf("Prepared By", name))
            val email = profile?.email?.trim().orEmpty()
            if (email.isNotEmpty()) add(listOf("Email", email))
            add(listOf("Fabric Type", task.fiberName.ifBlank { "—" }))
            add(listOf("Category", task.fiberCategory.ifBlank { "—" }))
            add(listOf("Sample Weight", RecipeCalculator.formatWeight(task.totalFabricWeightGrams, task.weightDisplayUnit)))
            add(listOf("Shade", "${task.shadeName.ifBlank { "—" }} (${task.shadeHex})"))
            add(listOf("Dye Class", task.selectedDyeClass.ifBlank { "—" }))
        }
        addTable(headers = listOf("Parameter", "Details"), rows = infoRows)

        summary.components.forEachIndexed { idx, calc ->
            addParagraph(
                "${calc.component.fiberName} (${RecipeCalculator.formatValue(calc.component.blendPercentage, 1)}%) — Weight: ${RecipeCalculator.formatWeight(calc.componentWeightGrams, task.weightDisplayUnit)} | M:L 1:${RecipeCalculator.formatValue(calc.component.liquorRatio, 1)} | Total Liquor: ${RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)}",
                bold = true,
                sizeHalfPt = 22,
                colorHex = "2B7A66"
            )
            addParagraph("Dyes", bold = true, sizeHalfPt = 20)
            addTable(
                headers = listOf("Dye Name", "Shade %", "Stock (${calc.component.stockConcentrationMode.unitSuffix})", "Mass (g)", "Quantity"),
                rows = calc.dyes.map { d ->
                    listOf(
                        d.row.name.ifBlank { "Unnamed Dye" },
                        "${RecipeCalculator.formatValue(d.row.dyePercent)}%",
                        RecipeCalculator.formatValue(d.row.stockPercent),
                        RecipeCalculator.formatValue(d.dyeMassGrams, 4),
                        RecipeCalculator.formatVolume(d.solutionVolumeMl, task.volumeDisplayUnit),
                    )
                }
            )
            addParagraph("Auxiliary Chemicals", bold = true, sizeHalfPt = 20)
            addTable(
                headers = listOf("Chemical", "Dosage (g/L)", "Stock / Mode", "Mass (g)", "Quantity"),
                rows = calc.auxiliaries.map { a ->
                    listOf(
                        a.row.name.ifBlank { "Chemical" },
                        RecipeCalculator.formatValue(a.row.dosageGpl),
                        if (a.row.solidDirectAddition) "Direct Solid" else "${RecipeCalculator.formatValue(a.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                        RecipeCalculator.formatValue(a.chemicalMassGrams, 4),
                        if (a.row.solidDirectAddition) "${RecipeCalculator.formatValue(a.chemicalMassGrams, 3)} g"
                        else RecipeCalculator.formatVolume(a.solutionVolumeMl, task.volumeDisplayUnit),
                    )
                }
            )
            addParagraph("Water & Bath Summary", bold = true, sizeHalfPt = 20)
            addTable(
                headers = listOf("Item", "Quantity"),
                rows = listOf(
                    listOf("Total Dye Solution", RecipeCalculator.formatVolume(calc.totalDyeSolutionMl, task.volumeDisplayUnit)),
                    listOf("Total Auxiliary Solution", RecipeCalculator.formatVolume(calc.totalAuxiliarySolutionMl, task.volumeDisplayUnit)),
                    listOf("Direct Solid Mass", "${RecipeCalculator.formatValue(calc.totalDirectSolidMassGrams, 3)} g"),
                    listOf("Estimated Make-Up Water", RecipeCalculator.formatVolume(calc.estimatedMakeUpWaterMl, task.volumeDisplayUnit)),
                    listOf("Total Bath Liquor", RecipeCalculator.formatVolume(calc.totalLiquorMl, task.volumeDisplayUnit)),
                )
            )

            calc.afterTreatments.forEach { at ->
                addParagraph(
                    "After-Treatment (${calc.component.fiberName}): ${at.process.processType.displayName} — M:L 1:${RecipeCalculator.formatValue(at.process.liquorRatio, 1)} | Total Liquor: ${RecipeCalculator.formatVolume(at.totalLiquorMl, task.volumeDisplayUnit)} | Water: ${RecipeCalculator.formatVolume(at.estimatedMakeUpWaterMl, task.volumeDisplayUnit)}",
                    bold = true,
                    sizeHalfPt = 20,
                    colorHex = "53786E"
                )
                addTable(
                    headers = listOf("Chemical", "Dosage (g/L)", "Stock / Mode", "Mass (g)", "Quantity"),
                    rows = at.chemicals.map { c ->
                        listOf(
                            c.row.name.ifBlank { "Chemical" },
                            RecipeCalculator.formatValue(c.row.dosageGpl),
                            if (c.row.solidDirectAddition) "Direct Solid" else "${RecipeCalculator.formatValue(c.row.stockPercent)} ${calc.component.stockConcentrationMode.unitSuffix}",
                            RecipeCalculator.formatValue(c.chemicalMassGrams, 4),
                            if (c.row.solidDirectAddition) "${RecipeCalculator.formatValue(c.chemicalMassGrams, 3)} g"
                            else RecipeCalculator.formatVolume(c.solutionVolumeMl, task.volumeDisplayUnit),
                        )
                    }
                )
            }
        }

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

        val overviewRows = mutableListOf<List<Any>>(
            listOf("DyePro — Textile Dyeing Recipe Report"),
            listOf("Recipe Name", task.taskName, "Date", formattedDate()),
            listOf("Prepared By", profile?.fullName?.trim().orEmpty().ifBlank { "—" }, "Email", profile?.email?.trim().orEmpty().ifBlank { "—" }),
            listOf("Fabric Type", task.fiberName, "Category", task.fiberCategory),
            listOf("Sample Weight (g)", task.totalFabricWeightGrams, "Shade", "${task.shadeName} (${task.shadeHex})"),
            listOf("Dye Class", task.selectedDyeClass, "Blended", if (task.blended) "Yes" else "No"),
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
    <font><b/><sz val="11"/><color rgb="FF1F2D29"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEDF6F2"/></patternFill></fill>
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
        rows += listOf("DYES")
        rows += listOf("Dye Name", "Dye Class", "Dye %", "Stock (${calc.component.stockConcentrationMode.unitSuffix})", "Dye Mass (g)", "Quantity (mL)")
        calc.dyes.forEach { d ->
            rows += listOf(d.row.name, d.row.dyeClass, d.row.dyePercent, d.row.stockPercent, d.dyeMassGrams, d.solutionVolumeMl)
        }
        rows.add(emptyList())
        rows += listOf("AUXILIARY CHEMICALS")
        rows += listOf("Chemical Name", "Dosage (g/L)", "Mode", "Stock Conc.", "Mass (g)", "Quantity (mL)")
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
        rows += listOf("WATER & BATH SUMMARY")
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
            rows += listOf("Chemical Name", "Dosage (g/L)", "Mode", "Stock Conc.", "Mass (g)", "Quantity (mL)")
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
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A' + (i % 26)))
            i = (i / 26) - 1
        }
        return sb.toString()
    }

    private fun ZipOutputStream.putXml(entryName: String, xml: String) {
        putNextEntry(ZipEntry(entryName))
        write(xml.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun xmlEscape(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
