package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.TransactionCategory
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure-Kotlin OOXML (.xlsx) workbook generator with zero external dependencies.
 * Generates two styled sheets with royal-blue headers, frozen top row, formatted currency,
 * and live Excel SUMIF formulas.
 */
object ExcelExporter {

    const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        return "FlujoAzul_Movimientos_$stamp.xlsx"
    }

    fun writeWorkbookToCache(
        context: Context,
        transactions: List<TransactionRecord>,
        currencySymbol: String,
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Clean stale exports older than 1 hour
        exportDir.listFiles()?.forEach { file ->
            if (System.currentTimeMillis() - file.lastModified() > 3_600_000L) {
                file.delete()
            }
        }
        val outFile = File(exportDir, suggestedFileName())
        outFile.outputStream().use { stream ->
            writeXlsx(stream, transactions, currencySymbol)
        }
        return outFile
    }

    fun writeWorkbookToUri(
        context: Context,
        uri: Uri,
        transactions: List<TransactionRecord>,
        currencySymbol: String,
    ) {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("No se pudo abrir el destino seleccionado.")
        stream.use { writeXlsx(it, transactions, currencySymbol) }
    }

    fun createShareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = XLSX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Reporte de movimientos - Flujo Azul")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun writeXlsx(
        output: OutputStream,
        transactions: List<TransactionRecord>,
        currencySymbol: String,
    ) {
        val sorted = transactions.sortedByDescending { it.entryEpochMs }
        val zip = ZipOutputStream(output)

        fun putEntry(name: String, content: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        putEntry("[Content_Types].xml", contentTypesXml())
        putEntry("_rels/.rels", rootRelsXml())
        putEntry("xl/workbook.xml", workbookXml())
        putEntry("xl/_rels/workbook.xml.rels", workbookRelsXml())
        putEntry("xl/styles.xml", stylesXml())
        putEntry("xl/worksheets/sheet1.xml", movementsSheetXml(sorted, currencySymbol))
        putEntry("xl/worksheets/sheet2.xml", summarySheetXml(sorted, currencySymbol))
        zip.finish()
    }

    private fun esc(value: String): String = buildString(value.length + 8) {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t') append(ch) else append(' ')
            }
        }
    }

    private fun strCell(ref: String, value: String, style: Int = 0): String =
        "<c r=\"$ref\" t=\"inlineStr\" s=\"$style\"><is><t xml:space=\"preserve\">${esc(value)}</t></is></c>"

    private fun numCell(ref: String, value: Double, style: Int = 2): String =
        "<c r=\"$ref\" s=\"$style\"><v>${String.format(Locale.US, "%.2f", value)}</v></c>"

    private fun intCell(ref: String, value: Int, style: Int = 0): String =
        "<c r=\"$ref\" s=\"$style\"><v>$value</v></c>"

    private fun formulaCell(ref: String, formula: String, fallback: Double, style: Int = 2): String =
        "<c r=\"$ref\" s=\"$style\"><f>${esc(formula)}</f><v>${String.format(Locale.US, "%.2f", fallback)}</v></c>"

    private fun movementsSheetXml(
        items: List<TransactionRecord>,
        currencySymbol: String,
    ): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<sheetViews><sheetView workbookViewId="0"><pane ySplit="4" topLeftCell="A5" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>""")
        sb.append("""<cols>""")
        sb.append("""<col min="1" max="1" width="14" customWidth="1"/>""") // Fecha
        sb.append("""<col min="2" max="2" width="10" customWidth="1"/>""") // Hora
        sb.append("""<col min="3" max="3" width="13" customWidth="1"/>""") // Tipo
        sb.append("""<col min="4" max="4" width="20" customWidth="1"/>""") // Categoría
        sb.append("""<col min="5" max="5" width="17" customWidth="1"/>""") // Método
        sb.append("""<col min="6" max="6" width="16" customWidth="1"/>""") // Monto
        sb.append("""<col min="7" max="7" width="14" customWidth="1"/>""") // Estado
        sb.append("""<col min="8" max="8" width="34" customWidth="1"/>""") // Nota
        sb.append("""</cols><sheetData>""")

        val generated = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date())
        sb.append("""<row r="1" ht="28" customHeight="1">""")
        sb.append(strCell("A1", "Flujo Azul — Reporte de Movimientos ($currencySymbol)", style = 4))
        sb.append("""</row>""")
        sb.append("""<row r="2" ht="19" customHeight="1">""")
        sb.append(strCell("A2", "Generado el $generated · Total de registros: ${items.size}", style = 5))
        sb.append("""</row>""")
        sb.append("""<row r="3" ht="10" customHeight="1"/>""")

        // Styled Header Row (row 4)
        sb.append("""<row r="4" ht="24" customHeight="1">""")
        val headers = listOf("Fecha", "Hora", "Tipo", "Categoría", "Método de pago", "Monto ($currencySymbol)", "Estado", "Nota")
        val cols = listOf("A", "B", "C", "D", "E", "F", "G", "H")
        headers.forEachIndexed { idx, title ->
            sb.append(strCell("${cols[idx]}4", title, style = 1))
        }
        sb.append("""</row>""")

        var incomeSum = 0.0
        var expenseSum = 0.0
        val startDataRow = 5

        items.forEachIndexed { i, tx ->
            val r = startDataRow + i
            val rowStyle = if (i % 2 == 0) 0 else 6
            val amountStyle = if (tx.parsedType == TransactionType.INCOME) 7 else 8
            val typeStyle = if (tx.parsedType == TransactionType.INCOME) 9 else 10
            val statusLabel = when {
                tx.parsedCategory == TransactionCategory.PAGOS_PENDIENTES && tx.pendingPaid -> "Pagado"
                tx.parsedCategory == TransactionCategory.PAGOS_PENDIENTES -> "Pendiente"
                else -> "Registrado"
            }
            if (tx.parsedType == TransactionType.INCOME) incomeSum += tx.amountDouble else expenseSum += tx.amountDouble

            sb.append("""<row r="$r" ht="20" customHeight="1">""")
            sb.append(strCell("A$r", tx.dateKey, style = rowStyle))
            sb.append(strCell("B$r", tx.timeLabel, style = rowStyle))
            sb.append(strCell("C$r", tx.parsedType.label, style = typeStyle))
            sb.append(strCell("D$r", tx.parsedCategory.label, style = rowStyle))
            sb.append(strCell("E$r", tx.parsedMethod.label, style = rowStyle))
            sb.append(numCell("F$r", tx.amountDouble, style = amountStyle))
            sb.append(strCell("G$r", statusLabel, style = rowStyle))
            sb.append(strCell("H$r", tx.note.ifBlank { "-" }, style = rowStyle))
            sb.append("""</row>""")
        }

        val lastDataRow = if (items.isEmpty()) startDataRow else startDataRow + items.lastIndex
        val summaryStart = lastDataRow + 2

        sb.append("""<row r="$summaryStart" ht="22" customHeight="1">""")
        sb.append(strCell("E$summaryStart", "Total Ingresos", style = 3))
        sb.append(
            formulaCell(
                "F$summaryStart",
                "SUMIF(C$startDataRow:C$lastDataRow,\"Ingreso\",F$startDataRow:F$lastDataRow)",
                incomeSum,
                style = 7
            )
        )
        sb.append("""</row>""")

        val expRow = summaryStart + 1
        sb.append("""<row r="$expRow" ht="22" customHeight="1">""")
        sb.append(strCell("E$expRow", "Total Gastos", style = 3))
        sb.append(
            formulaCell(
                "F$expRow",
                "SUMIF(C$startDataRow:C$lastDataRow,\"Gasto\",F$startDataRow:F$lastDataRow)",
                expenseSum,
                style = 8
            )
        )
        sb.append("""</row>""")

        val balRow = summaryStart + 2
        sb.append("""<row r="$balRow" ht="24" customHeight="1">""")
        sb.append(strCell("E$balRow", "Balance Neto", style = 1))
        sb.append(
            formulaCell(
                "F$balRow",
                "F$summaryStart-F$expRow",
                incomeSum - expenseSum,
                style = 2
            )
        )
        sb.append("""</row>""")

        sb.append("""</sheetData>""")
        if (items.isNotEmpty()) {
            sb.append("""<autoFilter ref="A4:H$lastDataRow"/>""")
        }
        sb.append("""</worksheet>""")
        return sb.toString()
    }

    private fun summarySheetXml(
        items: List<TransactionRecord>,
        currencySymbol: String,
    ): String {
        val totalExpenses = items.filter { it.parsedType == TransactionType.EXPENSE }.sumOf { it.amountDouble }
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("""<cols>""")
        sb.append("""<col min="1" max="1" width="24" customWidth="1"/>""")
        sb.append("""<col min="2" max="2" width="14" customWidth="1"/>""")
        sb.append("""<col min="3" max="3" width="16" customWidth="1"/>""")
        sb.append("""<col min="4" max="4" width="18" customWidth="1"/>""")
        sb.append("""<col min="5" max="5" width="16" customWidth="1"/>""")
        sb.append("""</cols><sheetData>""")

        sb.append("""<row r="1" ht="28" customHeight="1">""")
        sb.append(strCell("A1", "Resumen por Categoría ($currencySymbol)", style = 4))
        sb.append("""</row>""")
        sb.append("""<row r="2" ht="10" customHeight="1"/>""")
        sb.append("""<row r="3" ht="24" customHeight="1">""")
        sb.append(strCell("A3", "Categoría", style = 1))
        sb.append(strCell("B3", "Tipo", style = 1))
        sb.append(strCell("C3", "Movimientos", style = 1))
        sb.append(strCell("D3", "Total ($currencySymbol)", style = 1))
        sb.append(strCell("E3", "% del Gasto", style = 1))
        sb.append("""</row>""")

        var row = 4
        TransactionCategory.entries.forEachIndexed { idx, cat ->
            val catItems = items.filter { it.parsedCategory == cat }
            val sum = catItems.sumOf { it.amountDouble }
            val pct = if (cat.type == TransactionType.EXPENSE && totalExpenses > 0) (sum / totalExpenses) * 100.0 else 0.0
            val baseStyle = if (idx % 2 == 0) 0 else 6
            val amtStyle = if (cat.type == TransactionType.INCOME) 7 else 8

            sb.append("""<row r="$row" ht="20" customHeight="1">""")
            sb.append(strCell("A$row", cat.label, style = baseStyle))
            sb.append(strCell("B$row", cat.type.label, style = baseStyle))
            sb.append(intCell("C$row", catItems.size, style = baseStyle))
            sb.append(numCell("D$row", sum, style = amtStyle))
            sb.append(strCell("E$row", if (cat.type == TransactionType.EXPENSE) String.format(Locale.US, "%.1f%%", pct) else "-", style = baseStyle))
            sb.append("""</row>""")
            row++
        }

        sb.append("""</sheetData></worksheet>""")
        return sb.toString()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Movimientos" sheetId="1" r:id="rId1"/>
    <sheet name="Resumen Categorías" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0.00"/>
  </numFmts>
  <fonts count="6">
    <font><sz val="11"/><color rgb="FF0B1E3D"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF0B1E3D"/><name val="Calibri"/></font>
    <font><b/><sz val="15"/><color rgb="FF0D5EFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF007D59"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFC23035"/><name val="Calibri"/></font>
  </fonts>
  <fills count="5">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0D5EFF"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF0F5FF"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFDCEAFF"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD7E2F1"/></left>
      <right style="thin"><color rgb="FFD7E2F1"/></right>
      <top style="thin"><color rgb="FFD7E2F1"/></top>
      <bottom style="thin"><color rgb="FFD7E2F1"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="11">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="164" fontId="2" fillId="4" borderId="1" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="2" fillId="3" borderId="1" applyFont="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="3" fillId="0" borderId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="0" fillId="3" borderId="1" applyFill="1" applyBorder="1"/>
    <xf numFmtId="164" fontId="4" fillId="0" borderId="1" applyNumberFormat="1" applyFont="1" applyBorder="1"/>
    <xf numFmtId="164" fontId="5" fillId="0" borderId="1" applyNumberFormat="1" applyFont="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="4" fillId="0" borderId="1" applyFont="1" applyBorder="1"/>
    <xf numFmtId="0" fontId="5" fillId="0" borderId="1" applyFont="1" applyBorder="1"/>
  </cellXfs>
</styleSheet>"""
}
