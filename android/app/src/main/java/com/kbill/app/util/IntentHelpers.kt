package com.kbill.app.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.kbill.app.data.AppSettings
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.BusinessProfile
import com.kbill.app.data.Customer
import com.kbill.app.data.CustomerDetail
import com.kbill.app.data.PaymentItem
import java.io.File
import java.io.FileOutputStream

object IntentHelpers {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, clean))
        Toast.makeText(context, "$label copied: $clean", Toast.LENGTH_SHORT).show()
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.trim()
        if (clean.isEmpty()) {
            Toast.makeText(context, "No phone number available", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(clean)}"))
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open dialer", Toast.LENGTH_SHORT).show()
        }
    }

    fun openGoogleMaps(context: Context, address: String, area: String) {
        val query = listOf(address.trim(), area.trim()).filter { it.isNotEmpty() }.joinToString(", ")
        if (query.isEmpty()) {
            Toast.makeText(context, "No address or area to navigate", Toast.LENGTH_SHORT).show()
            return
        }
        val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}")).apply {
            setPackage("com.google.android.apps.maps")
        }
        try {
            context.startActivity(geoIntent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(query)}")
            )
            try {
                context.startActivity(webIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open Maps", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openWhatsApp(context: Context, phone: String, message: String) {
        val digits = phone.replace(Regex("[^\\d]"), "")
        if (digits.isEmpty()) {
            Toast.makeText(context, "No phone number for WhatsApp", Toast.LENGTH_SHORT).show()
            return
        }
        val normalized = if (digits.length == 10) "91$digits" else digits
        val uri = Uri.parse("https://wa.me/$normalized?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareText(context, "Send Bill Reminder", message)
        }
    }

    fun shareText(context: Context, title: String, message: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, message)
        }
        try {
            context.startActivity(Intent.createChooser(intent, title))
        } catch (_: Exception) {
            Toast.makeText(context, "No app available to share", Toast.LENGTH_SHORT).show()
        }
    }

    private fun wrapLine(text: String, maxChars: Int = 42): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val result = mutableListOf<String>()
        var remaining = text
        while (remaining.length > maxChars) {
            val splitAt = remaining.lastIndexOf(' ', maxChars).let { if (it <= 0) maxChars else it }
            result.add(remaining.substring(0, splitAt).trimEnd())
            remaining = remaining.substring(splitAt).trimStart()
        }
        if (remaining.isNotEmpty()) result.add(remaining)
        return result
    }

    fun sharePdfDocument(context: Context, fileBaseName: String, title: String, lines: List<String>) {
        try {
            val wrappedLines = lines.flatMap { wrapLine(it) }
            val lineHeight = 20
            val pageHeight = maxOf(420, 80 + wrappedLines.size * lineHeight)
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(340, pageHeight, 1).create()
            val page = doc.startPage(pageInfo)

            val titlePaint = Paint().apply {
                color = Color.BLACK
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 11.5f
                typeface = Typeface.MONOSPACE
            }

            var y = 34f
            page.canvas.drawText(title.take(34), 18f, y, titlePaint)
            y += 22f
            for (line in wrappedLines) {
                page.canvas.drawText(line, 18f, y, bodyPaint)
                y += lineHeight.toFloat()
            }
            doc.finishPage(page)

            val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val safeName = fileBaseName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "kbill_doc" }
            val pdfFile = File(dir, "$safeName.pdf")
            FileOutputStream(pdfFile).use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share PDF").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to share PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildDueMessage(
        customer: Customer,
        profile: BusinessProfile,
        settings: AppSettings
    ): String {
        val sym = profile.currencySymbol
        val dueStr = String.format(java.util.Locale.US, "%.2f", customer.balanceAmount)
        return settings.reminderTemplate
            .replace("{name}", customer.fullName)
            .replace("{currency}", sym)
            .replace("{due}", dueStr)
            .replace("{business}", profile.businessName)
    }

    fun buildBillText(detail: CustomerDetail, profile: BusinessProfile): String {
        val c = detail.customer
        val sym = profile.currencySymbol
        val sb = StringBuilder()
        sb.appendLine(profile.businessName)
        if (profile.phone.isNotBlank()) sb.appendLine("Ph: ${profile.phone}")
        sb.appendLine("------------------------------")
        sb.appendLine("Customer: ${c.fullName}")
        if (c.area.isNotBlank()) sb.appendLine("Area: ${c.area}")
        if (c.stbNumbers.isNotBlank()) sb.appendLine("STB: ${c.stbNumbers}")
        if (c.vcNumbers.isNotBlank()) sb.appendLine("VC: ${c.vcNumbers}")
        sb.appendLine("------------------------------")
        val activeSubs = detail.subscriptions.filter { it.active }
        if (activeSubs.isNotEmpty()) {
            sb.appendLine("Active Plans:")
            for (sub in activeSubs) {
                sb.appendLine("- ${sub.planName}: ${BillingCalculator.formatCurrency(sub.monthlyTotal, sym)}")
            }
        }
        if (c.lastBillDate.isNotBlank()) {
            sb.appendLine("Last Bill (${c.lastBillDate}): ${BillingCalculator.formatCurrency(c.lastBillAmount, sym)}")
        }
        sb.appendLine("Current Due: ${BillingCalculator.formatCurrency(c.balanceAmount, sym)}")
        if (profile.upiId.isNotBlank()) sb.appendLine("UPI ID: ${profile.upiId}")
        if (profile.footerNote.isNotBlank()) sb.appendLine(profile.footerNote)
        return sb.toString().trim()
    }

    fun buildPaymentReceiptLines(
        customer: Customer,
        payment: PaymentItem,
        profile: BusinessProfile
    ): List<String> {
        val sym = profile.currencySymbol
        val lines = mutableListOf<String>()
        if (profile.phone.isNotBlank()) lines.add("Ph: ${profile.phone}")
        if (profile.address.isNotBlank()) lines.add(profile.address)
        lines.add("--------------------------------")
        lines.add("RECEIPT #${payment.id}")
        lines.add("Date: ${payment.timestamp.take(16).replace('T', ' ')}")
        lines.add("Customer: ${customer.fullName}")
        if (customer.mobile.isNotBlank()) lines.add("Mobile: ${customer.mobile}")
        if (customer.area.isNotBlank()) lines.add("Area: ${customer.area}")
        lines.add("--------------------------------")
        lines.add("Paid Amount : ${BillingCalculator.formatCurrency(payment.paidAmount, sym)}")
        if (payment.discount > 0.0) {
            lines.add("Discount    : ${BillingCalculator.formatCurrency(payment.discount, sym)}")
        }
        lines.add("Total Credit: ${BillingCalculator.formatCurrency(payment.totalSettled, sym)}")
        lines.add("Mode        : ${payment.mode.label}")
        if (payment.comment.isNotBlank()) lines.add("Note        : ${payment.comment}")
        lines.add("Current Due : ${BillingCalculator.formatCurrency(customer.balanceAmount, sym)}")
        lines.add("--------------------------------")
        if (profile.footerNote.isNotBlank()) lines.add(profile.footerNote)
        return lines
    }
}
