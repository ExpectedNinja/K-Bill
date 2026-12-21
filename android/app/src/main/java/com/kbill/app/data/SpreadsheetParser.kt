package com.kbill.app.data

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipInputStream

data class ParsedSheet(
    val sheetNames: List<String>,
    val selectedSheet: String,
    val headers: List<String>,
    val rows: List<Map<String, String>>
)

data class ParsedProductItem(
    val planName: String,
    val rate: Double?,
    val qty: Double
)

enum class KBillImportField(val label: String, val aliases: List<String>) {
    CUSTOMER_ID("Customer ID", listOf("customer_id", "customer id", "cust_id", "external_id", "id")),
    CUSTOMER_NAME("Customer Name *", listOf("customer_name", "customer name", "full_name", "name", "subscriber_name", "subscriber")),
    BILLING_AREA("Billing Area", listOf("billing_area", "billing area", "area", "locality", "zone", "route")),
    BILLING_NUMBER("Billing / Seq No", listOf("billing_number", "billing number", "seq_no", "seq", "bill_no", "serial")),
    MOBILE_NUMBER("Mobile Number", listOf("mobile_number", "mobile number", "mobile1", "mobile", "phone", "phone1", "contact")),
    CURRENT_BALANCE("Current Balance", listOf("current_balance", "current balance", "balance", "balance_amount", "due", "opening_balance")),
    LAST_BILLED_ON("Last Billed On", listOf("last_billed_on", "last billed on", "last_bill_date", "bill_date")),
    LAST_PAYMENT_AMOUNT("Last Payment Amount", listOf("last_payment_amount", "last payment amount", "last_paid")),
    LAST_PAYMENT_TIME("Last Payment Time", listOf("last_payment_time", "last payment time", "last_payment_timestamp", "last_payment_date")),
    FOLLOWUP_DATE("Followup Date", listOf("followup_date", "followup date", "follow_up_date")),
    FOLLOWUP_COMMENTS("Followup Comments", listOf("followup_comments", "followup comments", "follow_up_comments", "followup_notes")),
    CUSTOMER_STATUS("Customer Status", listOf("customer_status", "customer status", "status", "active")),
    PRODUCT_DETAILS("Product Details / Plans", listOf("product_details", "product details", "plans", "plan", "package", "packages", "subscription")),
    EXTRA_CHARGES("Extra Charges", listOf("extra_charges", "extra charges", "delivery_charge")),
    CUSTOMER_CODE("Customer Code", listOf("customer_code", "customer code", "code")),
    STB_NUMBER("STB Number", listOf("settop_box_number", "settop box number", "stb_number", "stb_no", "stb", "box_no")),
    CARD_NUMBER("Card / VC Number", listOf("card_number", "card number", "card_no", "vc_number", "vc_no", "smartcard")),
    STB_NAME("STB Model / Name", listOf("stb_name", "stb name", "box_model", "stb_model")),
    MEMBERSHIP_NUMBER("Membership Number", listOf("membership_number", "membership number", "membership_no")),
    CUSTOMER_BILLING_NAME("Billing Name", listOf("customer_billing_name", "customer billing name", "bill_name", "billing_name")),
    MOBILE_NUMBER_2("Mobile Number 2", listOf("mobile_number_2", "mobile number 2", "mobile2", "phone2", "alt_phone")),
    ADDRESS("Address", listOf("address", "billing_address", "delivery_address")),
    LAST_BILL_AMOUNT("Last Bill Amount", listOf("last_bill_amount", "last bill amount", "bill_amount")),
    SECURITY_DEPOSIT("Security Deposit", listOf("security_deposit", "security deposit", "deposit")),
    REMARK("Remark", listOf("remark", "remarks", "note", "notes")),
    GST_NUMBER("GST Number", listOf("gst_number", "gst number", "gst_no", "gstin")),
    BILLING_TYPE("Billing Type", listOf("billing_type", "billing type", "bill_type")),
    BILLING_INTERVAL("Billing Interval", listOf("billing_interval", "billing interval", "bill_frequency"))
}

enum class KBillPaymentImportField(val label: String, val aliases: List<String>) {
    RECEIPT_NO("Receipt No", listOf("receipt_no", "receipt no", "receipt_number", "receipt")),
    ENTRY_DATE("Entry Date", listOf("entry_date", "entry date", "date")),
    TXN_TIME("Txn Time", listOf("txn_time", "txn time", "payment_time", "paid_at", "timestamp")),
    CUSTOMER_ID("Customer ID", listOf("customer_id", "customer id", "cust_id", "external_id")),
    CUSTOMER_NAME("Customer Name *", listOf("customer_name", "customer name", "full_name", "name")),
    BILLING_AREA("Billing Area", listOf("billing_area", "billing area", "area")),
    MOBILE_NUMBER("Mobile Number", listOf("mobile_number", "mobile number", "mobile", "phone")),
    ADDRESS("Address", listOf("address")),
    PAID_AMOUNT("Paid Amount *", listOf("paid_amount", "paid amount", "amount_paid", "paid")),
    DISCOUNT("Discount", listOf("discount")),
    TOTAL_PAYMENT("Total Payment", listOf("total_payment", "total payment", "payment_amount", "total")),
    PAYMENT_MODE("Payment Mode", listOf("payment_mode", "payment mode", "mode")),
    COLLECTED_BY("Collected By", listOf("collected_by", "collected by", "agent", "source_name")),
    PAYMENT_COMMENT("Payment Comment", listOf("payment_comment", "payment comment", "comment", "remark", "notes")),
    CURRENT_BALANCE("Current Balance", listOf("current_balance", "current balance", "final_balance", "balance"))
}

object SpreadsheetParser {

    private val PRODUCT_QTY_REGEX = Regex("""^(.*?)\s*-\s*(\d+(?:\.\d+)?)\s*$""")
    private val NUMBER_IN_NAME_REGEX = Regex("""(\d+(?:\.\d+)?)""")
    private val BUILTIN_DATE_FMT_IDS = setOf(14, 15, 16, 17, 18, 19, 20, 21, 22, 45, 46, 47)

    fun parse(inputStream: InputStream, fileName: String?, sheetName: String? = null): ParsedSheet {
        val lower = fileName?.lowercase(Locale.US).orEmpty()
        return if (lower.endsWith(".csv")) {
            parseCsv(inputStream)
        } else {
            val bytes = inputStream.readBytes()
            // Quick magic-byte check: ZIP starts with 'P','K' (0x50, 0x4B)
            if (bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                parseXlsx(ByteArrayInputStream(bytes), sheetName)
            } else if (lower.endsWith(".xlsx")) {
                parseXlsx(ByteArrayInputStream(bytes), sheetName)
            } else {
                parseCsv(ByteArrayInputStream(bytes))
            }
        }
    }

    fun parseXlsx(inputStream: InputStream, sheetName: String? = null): ParsedSheet {
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val norm = entry.name.replace('\\', '/').trimStart('/').lowercase(Locale.US)
                    if (norm.startsWith("xl/")) {
                        entries[norm] = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedstrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val dateStyleIndices = entries["xl/styles.xml"]?.let { parseDateStyleIndices(it) } ?: emptySet()

        val rels = entries["xl/_rels/workbook.xml.rels"]?.let { parseWorkbookRels(it) } ?: emptyMap()
        val workbookSheets = entries["xl/workbook.xml"]?.let { parseWorkbookSheets(it, rels) } ?: emptyList()

        val sheetTargets: List<Pair<String, String>> = if (workbookSheets.isNotEmpty()) {
            workbookSheets.filter { entries.containsKey(it.second.lowercase(Locale.US)) }
        } else {
            entries.keys
                .filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }
                .sortedWith(compareBy({ extractTrailingInt(it) }, { it }))
                .map { path ->
                    val name = path.substringAfterLast('/').substringBeforeLast('.')
                    name to path
                }
        }

        if (sheetTargets.isEmpty()) {
            throw IllegalArgumentException("No worksheets found in .xlsx file")
        }

        val chosen = if (!sheetName.isNullOrBlank()) {
            sheetTargets.firstOrNull { it.first.equals(sheetName, ignoreCase = true) } ?: sheetTargets.first()
        } else {
            sheetTargets.first()
        }

        val sheetBytes = entries[chosen.second.lowercase(Locale.US)]
            ?: throw IllegalArgumentException("Worksheet '${chosen.first}' data missing")

        val rawRows = parseWorksheet(sheetBytes, sharedStrings, dateStyleIndices)
        val (headers, mappedRows) = buildTableFromRows(rawRows)

        return ParsedSheet(
            sheetNames = sheetTargets.map { it.first },
            selectedSheet = chosen.first,
            headers = headers,
            rows = mappedRows
        )
    }

    fun parseCsv(inputStream: InputStream): ParsedSheet {
        val text = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            .removePrefix("\uFEFF")

        val rawRows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    cell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                    }
                    '\r' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) {
                            rawRows.add(currentRow)
                        }
                        currentRow = mutableListOf()
                        if (i + 1 < text.length && text[i + 1] == '\n') {
                            i++
                        }
                    }
                    '\n' -> {
                        currentRow.add(cell.toString())
                        cell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) {
                            rawRows.add(currentRow)
                        }
                        currentRow = mutableListOf()
                    }
                    else -> cell.append(ch)
                }
            }
            i++
        }

        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString())
            if (currentRow.any { it.isNotBlank() }) {
                rawRows.add(currentRow)
            }
        }

        val (headers, mappedRows) = buildTableFromRows(rawRows)
        return ParsedSheet(
            sheetNames = listOf("CSV"),
            selectedSheet = "CSV",
            headers = headers,
            rows = mappedRows
        )
    }

    fun cleanQuotedValue(raw: String?): String {
        if (raw == null) return ""
        val trimmed = raw.trim()
        val unquoted = trimmed.trimStart('\'').trim()
        return if (unquoted.isBlank()) "" else unquoted
    }

    fun parseProductDetails(raw: String?, fallbackRate: Double? = null): List<ParsedProductItem> {
        val cleaned = cleanQuotedValue(raw)
        if (cleaned.isBlank()) return emptyList()

        val tokens = cleaned.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        val items = mutableListOf<ParsedProductItem>()
        for (token in tokens) {
            val match = PRODUCT_QTY_REGEX.matchEntire(token)
            val planName: String
            val qty: Double
            if (match != null) {
                planName = match.groupValues[1].trim()
                qty = match.groupValues[2].toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
            } else {
                planName = token
                qty = 1.0
            }
            if (planName.isBlank()) continue

            val numberMatches = NUMBER_IN_NAME_REGEX.findAll(planName).toList()
            val extractedRate = numberMatches.lastOrNull()?.groupValues?.get(1)?.toDoubleOrNull()
            val finalRate = extractedRate ?: if (tokens.size == 1) fallbackRate else null

            items.add(ParsedProductItem(planName = planName, rate = finalRate, qty = qty))
        }
        return items
    }

    fun autoMapHeaders(headers: List<String>): Map<KBillImportField, String> {
        val result = linkedMapOf<KBillImportField, String>()
        val normalizedToHeader = linkedMapOf<String, String>()
        for (h in headers) {
            val norm = normalizeHeader(h)
            if (norm.isNotEmpty() && !normalizedToHeader.containsKey(norm)) {
                normalizedToHeader[norm] = h
            }
        }
        for (field in KBillImportField.entries) {
            for (alias in field.aliases) {
                val matched = normalizedToHeader[normalizeHeader(alias)]
                if (matched != null) {
                    result[field] = matched
                    break
                }
            }
        }
        return result
    }

    fun isPaymentHistorySheet(headers: List<String>): Boolean {
        val norms = headers.map { normalizeHeader(it) }.toSet()
        val hasReceiptOrTxn = "receipt_no" in norms || "txn_time" in norms
        val hasPaidAmt = "paid_amount" in norms || "total_payment" in norms
        return hasReceiptOrTxn && hasPaidAmt
    }

    fun autoMapPaymentHeaders(headers: List<String>): Map<KBillPaymentImportField, String> {
        val result = linkedMapOf<KBillPaymentImportField, String>()
        val normalizedToHeader = linkedMapOf<String, String>()
        for (h in headers) {
            val norm = normalizeHeader(h)
            if (norm.isNotEmpty() && !normalizedToHeader.containsKey(norm)) {
                normalizedToHeader[norm] = h
            }
        }
        for (field in KBillPaymentImportField.entries) {
            for (alias in field.aliases) {
                val matched = normalizedToHeader[normalizeHeader(alias)]
                if (matched != null) {
                    result[field] = matched
                    break
                }
            }
        }
        return result
    }

    fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun normalizeHeader(header: String): String {
        return header.trim().lowercase(Locale.US).replace(Regex("[\\s\\-]+"), "_")
    }

    private fun buildTableFromRows(rawRows: List<List<String>>): Pair<List<String>, List<Map<String, String>>> {
        val firstNonEmptyIdx = rawRows.indexOfFirst { row -> row.any { it.isNotBlank() } }
        if (firstNonEmptyIdx < 0) return emptyList<String>() to emptyList()

        val rawHeaders = rawRows[firstNonEmptyIdx]
        val usedNames = HashMap<String, Int>()
        val headers = rawHeaders.mapIndexed { idx, h ->
            val base = h.trim().ifBlank { "Column_${idx + 1}" }
            val count = usedNames[base] ?: 0
            usedNames[base] = count + 1
            if (count == 0) base else "$base (${count + 1})"
        }

        val mappedRows = mutableListOf<Map<String, String>>()
        for (rIdx in (firstNonEmptyIdx + 1) until rawRows.size) {
            val row = rawRows[rIdx]
            if (row.none { it.isNotBlank() }) continue
            val map = LinkedHashMap<String, String>(headers.size)
            for (cIdx in headers.indices) {
                map[headers[cIdx]] = row.getOrElse(cIdx) { "" }.trim()
            }
            mappedRows.add(map)
        }
        return headers to mappedRows
    }

    private fun newXmlParser(bytes: ByteArray): XmlPullParser {
        val parser = try {
            XmlPullParserFactory.newInstance().apply {
                isNamespaceAware = false
            }.newPullParser()
        } catch (_: RuntimeException) {
            // Fallback for JVM unit tests where android.jar stubs XmlPullParserFactory
            Class.forName("org.kxml2.io.KXmlParser")
                .getDeclaredConstructor()
                .newInstance() as XmlPullParser
        }
        parser.setInput(InputStreamReader(ByteArrayInputStream(bytes), Charsets.UTF_8))
        return parser
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = newXmlParser(bytes)
        var event = parser.eventType
        var inSi = false
        var inPhonetic = false
        var inText = false
        val current = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localName(parser.name)) {
                        "si" -> {
                            inSi = true
                            current.setLength(0)
                        }
                        "rPh" -> if (inSi) inPhonetic = true
                        "t" -> if (inSi && !inPhonetic) inText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inText && !inPhonetic) {
                        current.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localName(parser.name)) {
                        "t" -> inText = false
                        "rPh" -> inPhonetic = false
                        "si" -> {
                            list.add(current.toString())
                            inSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorkbookRels(bytes: ByteArray): Map<String, String> {
        val map = HashMap<String, String>()
        val parser = newXmlParser(bytes)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localName(parser.name) == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    var t = target.replace('\\', '/').trimStart('/')
                    while (t.startsWith("./")) t = t.removePrefix("./")
                    while (t.startsWith("../")) t = t.removePrefix("../")
                    val normTarget = when {
                        t.startsWith("xl/", ignoreCase = true) -> t.lowercase(Locale.US)
                        else -> "xl/$t".lowercase(Locale.US)
                    }
                    map[id] = normTarget
                }
            }
            event = parser.next()
        }
        return map
    }

    private fun parseWorkbookSheets(bytes: ByteArray, rels: Map<String, String>): List<Pair<String, String>> {
        val sheets = mutableListOf<Pair<String, String>>()
        val parser = newXmlParser(bytes)
        var event = parser.eventType
        var fallbackIndex = 1
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && localName(parser.name) == "sheet") {
                val name = parser.getAttributeValue(null, "name") ?: "Sheet$fallbackIndex"
                var rId: String? = null
                for (i in 0 until parser.attributeCount) {
                    if (localName(parser.getAttributeName(i)) == "id") {
                        rId = parser.getAttributeValue(i)
                        break
                    }
                }
                val target = rels[rId] ?: "xl/worksheets/sheet$fallbackIndex.xml"
                sheets.add(name to target)
                fallbackIndex++
            }
            event = parser.next()
        }
        return sheets
    }

    private fun parseDateStyleIndices(bytes: ByteArray): Set<Int> {
        val customDateFmtIds = HashSet<Int>()
        val cellXfNumFmts = mutableListOf<Int>()
        val parser = newXmlParser(bytes)
        var event = parser.eventType
        var inCellXfs = false

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localName(parser.name)) {
                        "numFmt" -> {
                            val id = parser.getAttributeValue(null, "numFmtId")?.toIntOrNull()
                            val code = parser.getAttributeValue(null, "formatCode")?.lowercase(Locale.US).orEmpty()
                            if (id != null && isDateFormatCode(code)) {
                                customDateFmtIds.add(id)
                            }
                        }
                        "cellXfs" -> inCellXfs = true
                        "xf" -> if (inCellXfs) {
                            val fmtId = parser.getAttributeValue(null, "numFmtId")?.toIntOrNull() ?: 0
                            cellXfNumFmts.add(fmtId)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (localName(parser.name) == "cellXfs") inCellXfs = false
                }
            }
            event = parser.next()
        }

        val result = HashSet<Int>()
        cellXfNumFmts.forEachIndexed { idx, fmtId ->
            if (fmtId in BUILTIN_DATE_FMT_IDS || fmtId in customDateFmtIds) {
                result.add(idx)
            }
        }
        return result
    }

    private fun isDateFormatCode(code: String): Boolean {
        val stripped = code.replace(Regex("\"[^\"]*\"|\\[[^\\]]*\\]"), "")
        return stripped.contains('y') || stripped.contains('d') || (stripped.contains('m') && !stripped.contains('#') && !stripped.contains('0'))
    }

    private fun parseWorksheet(
        bytes: ByteArray,
        sharedStrings: List<String>,
        dateStyleIndices: Set<Int>
    ): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = newXmlParser(bytes)
        var event = parser.eventType

        var currentRowMap: MutableMap<Int, String>? = null
        var maxColInRow = -1
        var nextColFallback = 0

        var inCell = false
        var cellColIdx = 0
        var cellType = ""
        var cellStyleIdx: Int? = null
        var inValue = false
        var inInlineStr = false
        var inInlineText = false
        val cellText = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (localName(parser.name)) {
                        "row" -> {
                            currentRowMap = HashMap()
                            maxColInRow = -1
                            nextColFallback = 0
                        }
                        "c" -> {
                            inCell = true
                            val ref = parser.getAttributeValue(null, "r")
                            cellColIdx = if (!ref.isNullOrBlank()) colIndexFromRef(ref) else nextColFallback
                            nextColFallback = cellColIdx + 1
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            cellStyleIdx = parser.getAttributeValue(null, "s")?.toIntOrNull()
                            cellText.setLength(0)
                        }
                        "v" -> if (inCell) {
                            inValue = true
                            cellText.setLength(0)
                        }
                        "is" -> if (inCell) {
                            inInlineStr = true
                            cellText.setLength(0)
                        }
                        "t" -> if (inCell && inInlineStr) {
                            inInlineText = true
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inValue || (inInlineStr && inInlineText)) {
                        cellText.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (localName(parser.name)) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "is" -> inInlineStr = false
                        "c" -> {
                            if (inCell) {
                                val raw = cellText.toString()
                                val resolved = resolveCellValue(raw, cellType, cellStyleIdx, sharedStrings, dateStyleIndices)
                                currentRowMap?.let { map ->
                                    map[cellColIdx] = resolved
                                    if (cellColIdx > maxColInRow) maxColInRow = cellColIdx
                                }
                                inCell = false
                            }
                        }
                        "row" -> {
                            val map = currentRowMap
                            if (map != null && maxColInRow >= 0) {
                                val list = MutableList(maxColInRow + 1) { idx -> map[idx] ?: "" }
                                if (list.any { it.isNotBlank() }) {
                                    rows.add(list)
                                }
                            }
                            currentRowMap = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun resolveCellValue(
        raw: String,
        type: String,
        styleIdx: Int?,
        sharedStrings: List<String>,
        dateStyleIndices: Set<Int>
    ): String {
        return when (type) {
            "s" -> {
                val idx = raw.trim().toIntOrNull()
                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
            }
            "inlineStr", "str", "e" -> raw
            "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
            else -> {
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) return ""
                if (styleIdx != null && styleIdx in dateStyleIndices) {
                    val serial = trimmed.toDoubleOrNull()
                    if (serial != null && serial in 1.0..2958465.0) {
                        return formatExcelSerialDate(serial)
                    }
                }
                formatNumericString(trimmed)
            }
        }
    }

    private fun formatNumericString(raw: String): String {
        return try {
            val bd = BigDecimal(raw).stripTrailingZeros()
            if (bd.compareTo(BigDecimal.ZERO) == 0) "0" else bd.toPlainString()
        } catch (_: Exception) {
            raw
        }
    }

    private fun formatExcelSerialDate(serial: Double): String {
        val days = serial.toLong()
        val frac = serial - days
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            clear()
            set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
            add(Calendar.DAY_OF_MONTH, days.toInt())
        }
        return if (frac > 0.0001) {
            val totalSeconds = kotlin.math.round(frac * 86400.0).toInt()
            cal.add(Calendar.SECOND, totalSeconds)
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(cal.time)
        } else {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(cal.time)
        }
    }

    internal fun colIndexFromRef(ref: String): Int {
        var acc = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                acc = acc * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                acc = acc * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (acc - 1).coerceAtLeast(0)
    }

    private fun localName(name: String?): String {
        if (name == null) return ""
        val idx = name.indexOf(':')
        return if (idx >= 0) name.substring(idx + 1) else name
    }

    private fun extractTrailingInt(path: String): Int {
        val digits = path.substringAfterLast('/').filter { it.isDigit() }
        return digits.toIntOrNull() ?: Int.MAX_VALUE
    }
}
