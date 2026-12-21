package com.kbill.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.kbill.app.data.BillingCalculator
import com.kbill.app.data.BusinessProfile
import com.kbill.app.data.Customer
import com.kbill.app.data.PaymentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

object ThermalPrinterHelper {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(context: Context): Result<List<BluetoothDevice>> {
        if (!hasBluetoothPermission(context)) {
            return Result.failure(IllegalStateException("Bluetooth permission required"))
        }
        val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: return Result.failure(IllegalStateException("Bluetooth not supported"))
        val adapter = mgr.adapter ?: return Result.failure(IllegalStateException("Bluetooth adapter unavailable"))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Turn on Bluetooth and pair your thermal printer first"))
        }
        return Result.success(adapter.bondedDevices?.toList().orEmpty().sortedBy { it.name ?: it.address })
    }

    fun buildEscPosReceipt(
        customer: Customer,
        payment: PaymentItem,
        profile: BusinessProfile
    ): ByteArray {
        val out = ByteArrayOutputStream()
        fun cmd(vararg bytes: Int) {
            for (b in bytes) out.write(b)
        }
        fun line(text: String) {
            out.write(text.toByteArray(Charsets.US_ASCII))
            out.write('\n'.code)
        }
        val cur = if (profile.currencySymbol == "₹") "Rs." else profile.currencySymbol

        // ESC @ initialize
        cmd(0x1B, 0x40)
        // Center align + bold
        cmd(0x1B, 0x61, 0x01)
        cmd(0x1B, 0x45, 0x01)
        line(profile.businessName.uppercase())
        cmd(0x1B, 0x45, 0x00)
        if (profile.phone.isNotBlank()) line("Ph: ${profile.phone}")
        if (profile.address.isNotBlank()) line(profile.address.take(32))
        line("--------------------------------")
        line("PAYMENT RECEIPT")
        line("--------------------------------")
        // Left align
        cmd(0x1B, 0x61, 0x00)
        line("Receipt : #${payment.id}")
        line("Date    : ${payment.timestamp.take(16).replace('T', ' ')}")
        line("Customer: ${customer.fullName.take(22)}")
        if (customer.seqNo.isNotBlank()) line("Bill No : #${customer.seqNo}")
        if (customer.area.isNotBlank()) line("Area    : ${customer.area.take(22)}")
        line("--------------------------------")
        line("Paid    : $cur ${BillingCalculator.round2(payment.paidAmount)}")
        if (payment.discount > 0.0) {
            line("Discount: $cur ${BillingCalculator.round2(payment.discount)}")
        }
        line("Total   : $cur ${BillingCalculator.round2(payment.totalSettled)}")
        line("Mode    : ${payment.mode.label}")
        line("Balance : $cur ${BillingCalculator.round2(customer.balanceAmount)}")
        if (payment.comment.isNotBlank()) {
            line("Note    : ${payment.comment.take(22)}")
        }
        line("--------------------------------")
        cmd(0x1B, 0x61, 0x01)
        line(profile.footerNote.ifBlank { "Thank you!" })
        line("")
        line("")
        line("")
        return out.toByteArray()
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        device: BluetoothDevice,
        customer: Customer,
        payment: PaymentItem,
        profile: BusinessProfile
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasBluetoothPermission(context)) {
                throw IllegalStateException("Bluetooth permission required")
            }
            val payload = buildEscPosReceipt(customer, payment, profile)
            device.createRfcommSocketToServiceRecord(SPP_UUID).use { socket ->
                socket.connect()
                socket.outputStream.write(payload)
                socket.outputStream.flush()
            }
        }
    }
}
