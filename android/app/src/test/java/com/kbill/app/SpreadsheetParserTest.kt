package com.kbill.app

import com.kbill.app.data.KBillImportField
import com.kbill.app.data.KBillPaymentImportField
import com.kbill.app.data.SpreadsheetParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SpreadsheetParserTest {

    private val bix42Headers = listOf(
        "Customer_Id", "Customer_Name", "Billing_Area", "Billing_Number",
        "Mobile_Number", "Current_Balance", "Last_Billed_On", "Last_Payment_Amount",
        "Last_Payment_Time", "Followup_Date", "followup_comments", "Customer_Status",
        "Product_Details", "Extra_Charges", "Customer_Code", "Settop_Box_Number",
        "Card_Number", "STB_NAME", "Membership_Number", "Customer_Billing_Name",
        "Mobile_Number_2", "Address", "Last_Bill_Amount", "Security_Deposit",
        "Remark", "GST_Number", "Billing_Type", "Billing_INTERVAL"
    )

    @Test
    fun colIndexFromRef_handlesSingleAndDoubleLetters() {
        assertEquals(0, SpreadsheetParser.colIndexFromRef("A1"))
        assertEquals(25, SpreadsheetParser.colIndexFromRef("Z10"))
        assertEquals(26, SpreadsheetParser.colIndexFromRef("AA2"))
        assertEquals(27, SpreadsheetParser.colIndexFromRef("AB2"))
        assertEquals(701, SpreadsheetParser.colIndexFromRef("ZZ99"))
    }

    @Test
    fun cleanQuotedValue_stripsLeadingQuotesAndBlanks() {
        assertEquals("103697144", SpreadsheetParser.cleanQuotedValue("'103697144"))
        assertEquals("100352222104659", SpreadsheetParser.cleanQuotedValue("''100352222104659"))
        assertEquals("P101", SpreadsheetParser.cleanQuotedValue("'P101"))
        assertEquals("apsfl", SpreadsheetParser.cleanQuotedValue("  'apsfl  "))
        assertEquals("", SpreadsheetParser.cleanQuotedValue("'"))
        assertEquals("", SpreadsheetParser.cleanQuotedValue("''"))
        assertEquals("", SpreadsheetParser.cleanQuotedValue("   "))
        assertEquals("", SpreadsheetParser.cleanQuotedValue(null))
    }

    @Test
    fun parseProductDetails_parsesMultipleAndSinglePacks() {
        val multi = SpreadsheetParser.parseProductDetails("Cable Bill 350.00 - 1,Cable Bill 250.00 - 1")
        assertEquals(2, multi.size)
        assertEquals("Cable Bill 350.00", multi[0].planName)
        assertEquals(350.0, multi[0].rate ?: -1.0, 0.001)
        assertEquals(1.0, multi[0].qty, 0.001)
        assertEquals("Cable Bill 250.00", multi[1].planName)
        assertEquals(250.0, multi[1].rate ?: -1.0, 0.001)

        val pack350 = SpreadsheetParser.parseProductDetails("350Pack - 1")
        assertEquals(1, pack350.size)
        assertEquals("350Pack", pack350[0].planName)
        assertEquals(350.0, pack350[0].rate ?: -1.0, 0.001)

        val zeroPack = SpreadsheetParser.parseProductDetails("000PACK - 1")
        assertEquals(1, zeroPack.size)
        assertEquals("000PACK", zeroPack[0].planName)
        assertEquals(0.0, zeroPack[0].rate ?: -1.0, 0.001)

        val fallbackPack = SpreadsheetParser.parseProductDetails("HD Bouquet - 2", fallbackRate = 270.0)
        assertEquals(1, fallbackPack.size)
        assertEquals("HD Bouquet", fallbackPack[0].planName)
        assertEquals(270.0, fallbackPack[0].rate ?: -1.0, 0.001)
        assertEquals(2.0, fallbackPack[0].qty, 0.001)

        assertTrue(SpreadsheetParser.parseProductDetails("").isEmpty())
    }

    @Test
    fun autoMapHeaders_mapsAll28Bix42Columns() {
        val mapping = SpreadsheetParser.autoMapHeaders(bix42Headers)
        assertEquals(28, mapping.size)
        assertEquals("Customer_Id", mapping[KBillImportField.CUSTOMER_ID])
        assertEquals("Customer_Name", mapping[KBillImportField.CUSTOMER_NAME])
        assertEquals("Settop_Box_Number", mapping[KBillImportField.STB_NUMBER])
        assertEquals("Customer_Billing_Name", mapping[KBillImportField.CUSTOMER_BILLING_NAME])
        assertEquals("Billing_INTERVAL", mapping[KBillImportField.BILLING_INTERVAL])
    }

    @Test
    fun parseXlsx_readsBix42FormatWithSkippedCellsQuotesAndTeluguUtf8() {
        val sharedStrings = listOf(
            "Duggirala Parimala",                  // 0
            "Main Road",                           // 1
            "Active",                              // 2
            "Cable Bill 350.00 - 1,Cable Bill 250.00 - 1", // 3
            "'103697144",                          // 4
            "'P101",                               // 5
            "'apsfl",                              // 6
            "దుగ్గిరాల పరిమళ",                      // 7 (Telugu script)
            "నెలవారీ బిల్లు చెల్లించాలి",             // 8 (Telugu followup comment)
            "''100352222104659",                   // 9
            "'"                                    // 10
        )

        val sharedStringsXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${sharedStrings.size}" uniqueCount="${sharedStrings.size}">""")
            for (s in sharedStrings) {
                append("<si><t>${escapeXml(s)}</t></si>")
            }
            append("</sst>")
        }

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Customers" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""

        // Row 1: all 28 headers as inlineStr
        val headerCellsXml = bix42Headers.mapIndexed { idx, h ->
            val ref = "${colLetter(idx)}1"
            """<c r="$ref" t="inlineStr"><is><t>${escapeXml(h)}</t></is></c>"""
        }.joinToString("")

        // Row 2: skips empty cells (e.g. D2, G2, H2, I2, J2, N2, O2, S2, etc.)
        val row2Xml = """
            <row r="2">
              <c r="A2" t="n"><v>101</v></c>
              <c r="B2" t="s"><v>0</v></c>
              <c r="C2" t="s"><v>1</v></c>
              <c r="E2" t="n"><v>9848012345</v></c>
              <c r="F2" t="n"><v>-1050</v></c>
              <c r="K2" t="s"><v>8</v></c>
              <c r="L2" t="s"><v>2</v></c>
              <c r="M2" t="s"><v>3</v></c>
              <c r="P2" t="s"><v>4</v></c>
              <c r="Q2" t="s"><v>5</v></c>
              <c r="R2" t="s"><v>6</v></c>
              <c r="T2" t="s"><v>7</v></c>
              <c r="AB2" t="inlineStr"><is><t>Monthly</t></is></c>
            </row>
        """.trimIndent()

        // Row 3: double leading quote STB, quote-only card, blank balance
        val row3Xml = """
            <row r="3">
              <c r="A3" t="n"><v>102</v></c>
              <c r="B3" t="inlineStr"><is><t>Raju</t></is></c>
              <c r="P3" t="s"><v>9</v></c>
              <c r="Q3" t="s"><v>10</v></c>
            </row>
        """.trimIndent()

        val sheet1Xml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
    <row r="1">$headerCellsXml</row>
    $row2Xml
    $row3Xml
  </sheetData>
</worksheet>"""

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun putEntry(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            putEntry("xl/sharedStrings.xml", sharedStringsXml)
            putEntry("xl/workbook.xml", workbookXml)
            putEntry("xl/_rels/workbook.xml.rels", relsXml)
            putEntry("xl/worksheets/sheet1.xml", sheet1Xml)
        }

        val parsed = SpreadsheetParser.parse(ByteArrayInputStream(baos.toByteArray()), "bix42_export.xlsx")
        assertEquals(listOf("Customers"), parsed.sheetNames)
        assertEquals("Customers", parsed.selectedSheet)
        assertEquals(28, parsed.headers.size)
        assertEquals(2, parsed.rows.size)

        val r1 = parsed.rows[0]
        assertEquals("101", r1["Customer_Id"])
        assertEquals("Duggirala Parimala", r1["Customer_Name"])
        assertEquals("Main Road", r1["Billing_Area"])
        assertEquals("", r1["Billing_Number"]) // skipped empty cell D2
        assertEquals("9848012345", r1["Mobile_Number"])
        assertEquals("-1050", r1["Current_Balance"])
        assertEquals("నెలవారీ బిల్లు చెల్లించాలి", r1["followup_comments"])
        assertEquals("Active", r1["Customer_Status"])
        assertEquals("Cable Bill 350.00 - 1,Cable Bill 250.00 - 1", r1["Product_Details"])
        assertEquals("103697144", SpreadsheetParser.cleanQuotedValue(r1["Settop_Box_Number"]))
        assertEquals("P101", SpreadsheetParser.cleanQuotedValue(r1["Card_Number"]))
        assertEquals("apsfl", SpreadsheetParser.cleanQuotedValue(r1["STB_NAME"]))
        assertEquals("దుగ్గిరాల పరిమళ", r1["Customer_Billing_Name"])
        assertEquals("Monthly", r1["Billing_INTERVAL"])

        val r2 = parsed.rows[1]
        assertEquals("102", r2["Customer_Id"])
        assertEquals("Raju", r2["Customer_Name"])
        assertEquals("", r2["Current_Balance"])
        assertEquals("100352222104659", SpreadsheetParser.cleanQuotedValue(r2["Settop_Box_Number"]))
        assertEquals("", SpreadsheetParser.cleanQuotedValue(r2["Card_Number"]))
    }

    @Test
    fun parseCsv_handlesBomQuotesCommasAndTelugu() {
        val csv = "\uFEFFCustomer_Name,Billing_Area,Product_Details,Customer_Billing_Name\r\n" +
            "\"Sita, Ram\",\"Ward 1\",\"Cable Bill 350.00 - 1,Cable Bill 250.00 - 1\",\"సీతారాం\"\r\n" +
            "\"Ravi \"\"HD\"\"\",Ward 2,350Pack - 1,Ravi\n"

        val parsed = SpreadsheetParser.parse(ByteArrayInputStream(csv.toByteArray(Charsets.UTF_8)), "customers.csv")
        assertEquals(listOf("CSV"), parsed.sheetNames)
        assertEquals(4, parsed.headers.size)
        assertEquals(2, parsed.rows.size)
        assertEquals("Sita, Ram", parsed.rows[0]["Customer_Name"])
        assertEquals("Cable Bill 350.00 - 1,Cable Bill 250.00 - 1", parsed.rows[0]["Product_Details"])
        assertEquals("సీతారాం", parsed.rows[0]["Customer_Billing_Name"])
        assertEquals("Ravi \"HD\"", parsed.rows[1]["Customer_Name"])
    }

    @Test
    fun parseXlsx_handlesCaseInsensitivePathsRelativeRelsScientificAndDates() {
        val sharedStringsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="2" uniqueCount="2">
  <si><t>Customer_Name</t></si>
  <si><t>Mobile_Number</t></si>
</sst>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
    <xf numFmtId="14" fontId="0" fillId="0" borderId="0"/>
  </cellXfs>
</styleSheet>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Data" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val relsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="./worksheets/sheet1.xml"/>
</Relationships>"""

        val sheet1Xml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
    <row r="1">
      <c r="A1" t="s"><v>0</v></c>
      <c r="B1" t="s"><v>1</v></c>
      <c r="C1" t="inlineStr"><is><t>Last_Billed_On</t></is></c>
    </row>
    <row r="2">
      <c r="A2" t="inlineStr"><is><t>Kiran</t></is></c>
      <c r="B2" t="n"><v>9.848012345E9</v></c>
      <c r="C2" s="1"><v>45658</v></c>
    </row>
  </sheetData>
</worksheet>"""

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun putEntry(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            putEntry("XL/SharedStrings.xml", sharedStringsXml)
            putEntry("xl/Styles.xml", stylesXml)
            putEntry("xl/Workbook.xml", workbookXml)
            putEntry("xl/_rels/workbook.xml.rels", relsXml)
            putEntry("xl/worksheets/sheet1.xml", sheet1Xml)
        }

        val parsed = SpreadsheetParser.parse(ByteArrayInputStream(baos.toByteArray()), "export.xlsx")
        assertEquals(listOf("Data"), parsed.sheetNames)
        assertEquals(1, parsed.rows.size)
        assertEquals("Kiran", parsed.rows[0]["Customer_Name"])
        assertEquals("9848012345", parsed.rows[0]["Mobile_Number"])
        assertEquals("2025-01-01", parsed.rows[0]["Last_Billed_On"])
    }

    @Test
    fun parseCsv_handlesMultilineQuotedFieldsAndTrailingEmptyCell() {
        val csv = "Customer_Name,Address,Remark\n\"Lakshmi\",\"Line 1\nLine 2\","
        val parsed = SpreadsheetParser.parse(ByteArrayInputStream(csv.toByteArray(Charsets.UTF_8)), "multiline.csv")
        assertEquals(1, parsed.rows.size)
        assertEquals("Lakshmi", parsed.rows[0]["Customer_Name"])
        assertEquals("Line 1\nLine 2", parsed.rows[0]["Address"])
        assertEquals("", parsed.rows[0]["Remark"])
    }

    @Test
    fun detectsAndMapsBix42PaymentHistoryHeaders() {
        val headers = listOf(
            "Entry_Date", "Receipt_No", "Customer_NAME", "Billing_Area",
            "Customer_Code", "Address", "Mobile_Number", "Txn_Time",
            "Previous_Balance", "Paid_Amount", "Discount", "Total_Payment",
            "Final_Balance", "Current_Balance", "Payment_Comment", "Payment_Mode",
            "Collected_By", "Settop_Box_Number", "Card_Number", "STB_NAME",
            "Recharged_To_Portal", "Customer_Id"
        )
        assertEquals(true, SpreadsheetParser.isPaymentHistorySheet(headers))
        val mapped = SpreadsheetParser.autoMapPaymentHeaders(headers)
        assertEquals("Receipt_No", mapped[KBillPaymentImportField.RECEIPT_NO])
        assertEquals("Customer_NAME", mapped[KBillPaymentImportField.CUSTOMER_NAME])
        assertEquals("Paid_Amount", mapped[KBillPaymentImportField.PAID_AMOUNT])
        assertEquals("Payment_Mode", mapped[KBillPaymentImportField.PAYMENT_MODE])
        assertEquals("Collected_By", mapped[KBillPaymentImportField.COLLECTED_BY])
        assertEquals("Customer_Id", mapped[KBillPaymentImportField.CUSTOMER_ID])
    }

    private fun colLetter(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
