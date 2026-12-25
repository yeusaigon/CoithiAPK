package vn.personal.coithi.data

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Pure-Kotlin OOXML (.xlsx) reader & writer compatible with the Web app's Excel format
 * (STT, Môn Thi, Ngày Thi, Từ Tiết, Đến Tiết, Ghi Chú) without needing multi-MB Apache POI.
 */
object XlsxHelper {

    fun writeSchedulesToXlsx(schedules: List<ScheduleItem>, outputStream: OutputStream) {
        val rowsXml = StringBuilder()
        val headers = listOf("STT", "Môn Thi", "Ngày Thi", "Từ Tiết", "Đến Tiết", "Ghi Chú")
        rowsXml.append(buildRowXml(1, headers.map { CellValue.Text(it) }))

        schedules.forEachIndexed { index, s ->
            val values = listOf(
                CellValue.Number((index + 1).toString()),
                CellValue.Text(s.subject),
                CellValue.Text(ScheduleCalculator.formatShortDate(s.examDateMillis)),
                CellValue.Number(s.startPeriod.toString()),
                CellValue.Number(s.endPeriod.toString()),
                CellValue.Text(s.note)
            )
            rowsXml.append(buildRowXml(index + 2, values))
        }

        val sheetXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <sheetData>
                $rowsXml
              </sheetData>
            </worksheet>
        """.trimIndent()

        val contentTypes = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
              <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
            </Types>
        """.trimIndent()

        val rels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
            </Relationships>
        """.trimIndent()

        val workbook = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
              <sheets>
                <sheet name="LichCoiThi" sheetId="1" r:id="rId1"/>
              </sheets>
            </workbook>
        """.trimIndent()

        val workbookRels = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
            </Relationships>
        """.trimIndent()

        ZipOutputStream(outputStream).use { zip ->
            writeZipText(zip, "[Content_Types].xml", contentTypes)
            writeZipText(zip, "_rels/.rels", rels)
            writeZipText(zip, "xl/workbook.xml", workbook)
            writeZipText(zip, "xl/_rels/workbook.xml.rels", workbookRels)
            writeZipText(zip, "xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    private sealed class CellValue {
        data class Text(val text: String) : CellValue()
        data class Number(val value: String) : CellValue()
    }

    private fun buildRowXml(rowNum: Int, cells: List<CellValue>): String {
        val sb = StringBuilder()
        sb.append("<row r=\"").append(rowNum).append("\">")
        cells.forEachIndexed { colIdx, cell ->
            val ref = "${colLetter(colIdx)}$rowNum"
            when (cell) {
                is CellValue.Text -> {
                    sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(escapeXml(cell.text))
                        .append("</t></is></c>")
                }
                is CellValue.Number -> {
                    sb.append("<c r=\"").append(ref).append("\"><v>")
                        .append(escapeXml(cell.value))
                        .append("</v></c>")
                }
            }
        }
        sb.append("</row>")
        return sb.toString()
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            sb.insert(0, ('A' + (n % 26)))
            n = (n / 26) - 1
        }
        return sb.toString()
    }

    private fun writeZipText(zip: ZipOutputStream, entryName: String, content: String) {
        zip.putNextEntry(ZipEntry(entryName))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeXml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    fun parseSchedulesFromXlsx(inputStream: InputStream): List<ScheduleItem> {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zip.readBytes()
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val sheetBytes = entries["xl/worksheets/sheet1.xml"]
            ?: entries.entries.firstOrNull { it.key.startsWith("xl/worksheets/sheet") && it.key.endsWith(".xml") }?.value
            ?: throw IllegalArgumentException("Không tìm thấy sheet dữ liệu trong file Excel.")

        val rows = parseWorksheetRows(sheetBytes, sharedStrings)
        return parseRowsToSchedules(rows)
    }

    internal fun parseRowsToSchedules(rows: List<List<String>>): List<ScheduleItem> {
        if (rows.isEmpty()) return emptyList()
        var headerIdx = -1
        var normalizedHeaders = emptyList<String>()

        for (i in rows.indices) {
            val line = ScheduleCalculator.normalizeVietnamese(rows[i].joinToString(" "))
            if (line.contains("mon") && line.contains("ngay")) {
                headerIdx = i
                normalizedHeaders = rows[i].map { ScheduleCalculator.normalizeVietnamese(it) }
                break
            }
        }

        if (headerIdx == -1) {
            throw IllegalArgumentException("Không tìm thấy hàng tiêu đề (cần cột Môn, Ngày, Từ tiết, Đến tiết).")
        }

        val idxSub = normalizedHeaders.indexOfFirst { it.contains("mon") }
        val idxDate = normalizedHeaders.indexOfFirst { it.contains("ngay") }
        val idxStart = normalizedHeaders.indexOfFirst { it.contains("tu") || it.contains("bat dau") }
        val idxEnd = normalizedHeaders.indexOfFirst { it.contains("den") || it.contains("ket thuc") }
        val idxNote = normalizedHeaders.indexOfFirst { it.contains("ghi chu") || it.contains("phong") }

        if (idxSub < 0 || idxDate < 0 || idxStart < 0 || idxEnd < 0) {
            throw IllegalArgumentException("Thiếu cột bắt buộc (Môn, Ngày, Từ tiết, Đến tiết).")
        }

        val requiredMaxIdx = maxOf(idxSub, idxDate, idxStart, idxEnd)
        val results = mutableListOf<ScheduleItem>()

        for (i in (headerIdx + 1) until rows.size) {
            val row = rows[i]
            if (row.size <= requiredMaxIdx) continue
            val subj = row[idxSub].trim()
            val dateRaw = row[idxDate].trim()
            if (subj.isEmpty() || dateRaw.isEmpty()) continue

            val dateMillis = parseExcelDateCell(dateRaw) ?: continue
            val startP = row[idxStart].toDoubleOrNull()?.toInt()?.coerceIn(1, 16) ?: 1
            val endP = row[idxEnd].toDoubleOrNull()?.toInt()?.coerceIn(startP, 16) ?: startP
            val note = if (idxNote in row.indices) row[idxNote].trim() else ""

            results.add(
                ScheduleItem(
                    id = UUID.randomUUID().toString(),
                    subject = subj,
                    examDateMillis = dateMillis,
                    startPeriod = startP,
                    endPeriod = endP,
                    note = note,
                    type = ExamType.STANDARD,
                    isPriority = false
                )
            )
        }
        return results
    }

    internal fun parseExcelDateCell(raw: String): Long? {
        val serial = raw.toDoubleOrNull()
        if (serial != null && serial > 20_000.0) {
            val utcMillis = ((serial - 25569.0) * 86_400_000.0).toLong()
            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcMillis
            }
            return Calendar.getInstance().apply {
                set(
                    utcCal.get(Calendar.YEAR),
                    utcCal.get(Calendar.MONTH),
                    utcCal.get(Calendar.DAY_OF_MONTH),
                    0, 0, 0
                )
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        Regex("""(\d{4})[/-](\d{1,2})[/-](\d{1,2})""").find(raw.trim())?.let { iso ->
            val y = iso.groupValues[1].toIntOrNull() ?: return null
            val m = iso.groupValues[2].toIntOrNull() ?: return null
            val d = iso.groupValues[3].toIntOrNull() ?: return null
            if (m in 1..12 && d in 1..31) {
                return Calendar.getInstance().apply {
                    set(y, m - 1, d, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
        }
        val match = Regex("""(\d{1,2})[/-](\d{1,2})[/-](\d{4})""").find(raw) ?: return null
        val d = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        val y = match.groupValues[3].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Calendar.getInstance().apply {
            set(y, m - 1, d, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(ByteArrayInputStream(xmlBytes))
        val siNodes = doc.getElementsByTagName("si")
        val list = ArrayList<String>(siNodes.length)
        for (i in 0 until siNodes.length) {
            val siEl = siNodes.item(i) as? Element ?: continue
            val tNodes = siEl.getElementsByTagName("t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent.orEmpty())
            }
            list.add(sb.toString())
        }
        return list
    }

    private fun parseWorksheetRows(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(ByteArrayInputStream(xmlBytes))
        val rowNodes = doc.getElementsByTagName("row")
        val rows = ArrayList<List<String>>(rowNodes.length)

        for (i in 0 until rowNodes.length) {
            val rowEl = rowNodes.item(i) as? Element ?: continue
            val rowValues = mutableListOf<String>()
            val cellNodes = rowEl.getElementsByTagName("c")
            for (j in 0 until cellNodes.length) {
                val cellEl = cellNodes.item(j) as? Element ?: continue
                val type = cellEl.getAttribute("t")
                val ref = cellEl.getAttribute("r")
                val colIdx = if (ref.isNotBlank()) cellRefToColIndex(ref) else rowValues.size

                val value = when (type) {
                    "inlineStr" -> {
                        val tNodes = cellEl.getElementsByTagName("t")
                        buildString {
                            for (k in 0 until tNodes.length) {
                                append(tNodes.item(k).textContent.orEmpty())
                            }
                        }
                    }
                    "s" -> {
                        val vText = cellEl.getElementsByTagName("v").item(0)?.textContent.orEmpty()
                        val idx = vText.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else vText
                    }
                    else -> {
                        cellEl.getElementsByTagName("v").item(0)?.textContent.orEmpty()
                    }
                }

                while (rowValues.size < colIdx) rowValues.add("")
                if (colIdx == rowValues.size) {
                    rowValues.add(value)
                } else if (colIdx in rowValues.indices) {
                    rowValues[colIdx] = value
                }
            }
            rows.add(rowValues)
        }
        return rows
    }

    private fun cellRefToColIndex(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') {
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }
}
