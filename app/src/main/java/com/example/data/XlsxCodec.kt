package com.example.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pembaca dan penulis file Excel (.xlsx / OOXML) & CSV murni tanpa dependensi berat.
 * Menghasilkan workbook .xlsx yang 100% kompatibel dengan Microsoft Excel, Google Sheets,
 * dan LibreOffice Calc, serta mampu mengimpor data siswa & kunci jawaban langsung dari .xlsx atau .csv.
 */
object XlsxCodec {

    /**
     * Membaca tabel (daftar baris berisi daftar sel string) dari stream .xlsx atau .csv secara otomatis.
     */
    fun readSpreadsheet(inputStream: InputStream, fileNameHint: String = ""): List<List<String>> {
        val bytes = inputStream.readBytes()
        if (bytes.isEmpty()) return emptyList()
        // Deteksi header ZIP ("PK\u0003\u0004") untuk format .xlsx
        val isZip = bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() && bytes[3] == 0x04.toByte()

        return if (isZip || fileNameHint.endsWith(".xlsx", ignoreCase = true)) {
            readXlsxBytes(bytes)
        } else {
            readCsvBytes(bytes)
        }
    }

    private fun readCsvBytes(bytes: ByteArray): List<List<String>> {
        val text = String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val delimiter = if (lines.first().count { it == ';' } > lines.first().count { it == ',' }) ';' else ','
        return lines.map { line -> parseCsvLine(line, delimiter) }
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    cells.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        cells.add(sb.toString().trim())
        return cells
    }

    private fun readXlsxBytes(bytes: ByteArray): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var sheetBytes: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase()
                if (name == "xl/sharedstrings.xml") {
                    sharedStringsBytes = readEntryBytes(zis)
                } else if (sheetBytes == null && name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml")) {
                    sheetBytes = readEntryBytes(zis)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sheetData = sheetBytes ?: return emptyList()
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        return parseWorksheet(sheetData, sharedStrings)
    }

    private fun readEntryBytes(zis: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (true) {
            val n = zis.read(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var event = parser.eventType
        var inSi = false
        val sb = StringBuilder()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        inSi = true
                        sb.clear()
                    } else if (inSi && parser.name == "t") {
                        sb.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        result.add(sb.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseWorksheet(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var event = parser.eventType
        var currentRow = mutableListOf<Pair<Int, String>>()
        var currentCellType = ""
        var currentColIndex = 0
        var inCell = false

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = mutableListOf()
                        "c" -> {
                            inCell = true
                            currentCellType = parser.getAttributeValue(null, "t") ?: ""
                            val ref = parser.getAttributeValue(null, "r") ?: ""
                            currentColIndex = parseColumnIndex(ref, currentRow.size)
                        }
                        "v" -> if (inCell) {
                            val raw = parser.nextText()
                            val value = if (currentCellType == "s") {
                                raw.toIntOrNull()?.let { idx -> sharedStrings.getOrNull(idx) } ?: raw
                            } else {
                                raw
                            }
                            currentRow.add(currentColIndex to value.trim())
                        }
                        "t" -> if (inCell && currentCellType == "inlineStr") {
                            currentRow.add(currentColIndex to parser.nextText().trim())
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "c" -> inCell = false
                        "row" -> if (currentRow.isNotEmpty()) {
                            val maxCol = currentRow.maxOf { it.first }
                            val dense = MutableList(maxCol + 1) { "" }
                            currentRow.forEach { (col, text) -> dense[col] = text }
                            rows.add(dense)
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseColumnIndex(cellRef: String, fallback: Int): Int {
        val letters = cellRef.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return fallback
        var col = 0
        for (ch in letters) {
            col = col * 26 + (ch - 'A' + 1)
        }
        return (col - 1).coerceAtLeast(0)
    }

    /**
     * Menulis workbook Excel (.xlsx) asli dengan satu atau lebih sheet.
     */
    fun writeXlsx(sheets: List<Pair<String, List<List<String>>>>, outputStream: OutputStream) {
        val safeSheets = sheets.ifEmpty { listOf("Data" to emptyList()) }
        ZipOutputStream(outputStream).use { zos ->
            // 1. [Content_Types].xml
            val sheetOverrides = safeSheets.indices.joinToString("") { idx ->
                """<Override PartName="/xl/worksheets/sheet${idx + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            putZipText(
                zos, "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
$sheetOverrides
</Types>"""
            )

            // 2. _rels/.rels
            putZipText(
                zos, "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )

            // 3. xl/workbook.xml
            val sheetsXml = safeSheets.mapIndexed { idx, (name, _) ->
                val cleanName = escapeXml(name.take(31).replace(Regex("[\\\\/?*\\[\\]:]"), " "))
                """<sheet name="$cleanName" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
            }.joinToString("")
            putZipText(
                zos, "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets>$sheetsXml</sheets>
</workbook>"""
            )

            // 4. xl/_rels/workbook.xml.rels
            val wbRels = safeSheets.indices.joinToString("") { idx ->
                """<Relationship Id="rId${idx + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${idx + 1}.xml"/>"""
            }
            putZipText(
                zos, "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$wbRels</Relationships>"""
            )

            // 5. Worksheets
            safeSheets.forEachIndexed { idx, (_, rows) ->
                val sb = StringBuilder()
                sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
                sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
                rows.forEachIndexed { rIdx, row ->
                    val rNum = rIdx + 1
                    sb.append("""<row r="$rNum">""")
                    row.forEachIndexed { cIdx, cellVal ->
                        val colRef = columnRef(cIdx) + rNum
                        val num = cellVal.toDoubleOrNull()
                        if (num != null && !cellVal.startsWith("0") || cellVal == "0") {
                            sb.append("""<c r="$colRef"><v>$cellVal</v></c>""")
                        } else {
                            sb.append("""<c r="$colRef" t="inlineStr"><is><t>${escapeXml(cellVal)}</t></is></c>""")
                        }
                    }
                    sb.append("</row>")
                }
                sb.append("</sheetData></worksheet>")
                putZipText(zos, "xl/worksheets/sheet${idx + 1}.xml", sb.toString())
            }
        }
    }

    fun writeCsv(rows: List<List<String>>, outputStream: OutputStream) {
        outputStream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) // UTF-8 BOM untuk Excel
        val content = rows.joinToString("\r\n") { row ->
            row.joinToString(",") { cell ->
                val escaped = cell.replace("\"", "\"\"")
                if (escaped.contains(',') || escaped.contains('"') || escaped.contains('\n')) {
                    "\"$escaped\""
                } else {
                    escaped
                }
            }
        }
        outputStream.write(content.toByteArray(Charsets.UTF_8))
    }

    private fun putZipText(zos: ZipOutputStream, entryName: String, content: String) {
        zos.putNextEntry(ZipEntry(entryName))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun columnRef(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
