package com.example.utils

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.core.Constants
import com.example.core.Formatters
import com.example.data.local.SaleEntity
import com.example.data.local.SaleItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

data class PairedPrinter(
    val name: String,
    val address: String,
)

object ThermalPrinterHelper {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothEnabled(context: Context): Boolean {
        val manager = context.getSystemService(BluetoothManager::class.java)
        return manager?.adapter?.isEnabled == true
    }

    @SuppressLint("MissingPermission")
    fun listPairedPrinters(context: Context): List<PairedPrinter> {
        if (!hasBluetoothPermission(context)) return emptyList()
        val adapter: BluetoothAdapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?: return emptyList()
        return try {
            adapter.bondedDevices
                ?.map { dev: BluetoothDevice ->
                    PairedPrinter(
                        name = dev.name ?: "Bluetooth Printer",
                        address = dev.address ?: "",
                    )
                }
                ?.filter { it.address.isNotBlank() }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    fun buildReceiptText(
        sale: SaleEntity?,
        items: List<SaleItemEntity>,
        branchName: String,
        footer: String,
        bkashNumber: String,
        nagadNumber: String,
        paperWidthMm: Int,
        isTestPrint: Boolean = false,
    ): String {
        val cols = if (paperWidthMm == 80) 44 else 32
        val line = "-".repeat(cols)
        val doubleLine = "=".repeat(cols)
        return buildString {
            appendLine(center(Constants.OFFICIAL_APP_NAME, cols))
            if (branchName.isNotBlank()) appendLine(center(branchName, cols))
            appendLine(doubleLine)
            if (isTestPrint || sale == null) {
                appendLine(center("TEST PRINT RECEIPT", cols))
                appendLine("Paper: ${paperWidthMm}mm Thermal ESC/POS")
                appendLine("Date: ${Formatters.dateTime(System.currentTimeMillis(), "en")}")
                appendLine(line)
                appendLine("Printer connection verified!")
                appendLine("Bangla/English shop ready.")
                appendLine(doubleLine)
            } else {
                appendLine("Invoice: ${sale.invoiceNo}")
                appendLine("Date: ${Formatters.dateTime(sale.date, "en")}")
                appendLine("Customer: ${sale.customerName}")
                appendLine("Method: ${sale.paymentMethod}")
                appendLine(line)
                appendLine(pairLine("ITEM x QTY", "TOTAL", cols))
                appendLine(line)
                items.forEach { item ->
                    val qtyLabel = "${item.productName.take(cols - 12)} x${Formatters.number(item.quantity)}"
                    appendLine(pairLine(qtyLabel, formatMoneyPlain(item.totalPrice), cols))
                }
                appendLine(line)
                appendLine(pairLine("Subtotal", formatMoneyPlain(sale.subtotal), cols))
                if (sale.discount > 0.0) {
                    appendLine(pairLine("Discount", "-${formatMoneyPlain(sale.discount)}", cols))
                }
                if (sale.taxAmount > 0.0) {
                    appendLine(pairLine("Tax (${sale.taxRate}%)", formatMoneyPlain(sale.taxAmount), cols))
                }
                appendLine(doubleLine)
                appendLine(pairLine("TOTAL", "Tk ${formatMoneyPlain(sale.totalAmount)}", cols))
                appendLine(pairLine("PAID", "Tk ${formatMoneyPlain(sale.paidAmount)}", cols))
                if (sale.dueAmount > 0.0) {
                    appendLine(pairLine("DUE", "Tk ${formatMoneyPlain(sale.dueAmount)}", cols))
                }
                appendLine(line)
            }
            if (bkashNumber.isNotBlank()) appendLine("bKash: $bkashNumber")
            if (nagadNumber.isNotBlank()) appendLine("Nagad: $nagadNumber")
            appendLine(footer.take(cols * 2))
            appendLine()
            appendLine()
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun sendEscPosText(
        context: Context,
        macAddress: String,
        receiptText: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (macAddress.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("No Bluetooth printer selected"))
        }
        if (!hasBluetoothPermission(context)) {
            return@withContext Result.failure(SecurityException("Bluetooth permission required"))
        }
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth unavailable on device"))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Please turn on Bluetooth first"))
        }
        var socket: BluetoothSocket? = null
        try {
            val device = adapter.getRemoteDevice(macAddress)
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            if (adapter.isDiscovering) adapter.cancelDiscovery()
            socket.connect()
            val out = socket.outputStream
            // ESC @ (init printer)
            out.write(byteArrayOf(0x1B, 0x40))
            // Center-align header not forced globally; write UTF-8 / ASCII text
            out.write(receiptText.toByteArray(Charsets.UTF_8))
            // Feed 3 lines & partial cut (GS V 1)
            out.write(byteArrayOf(0x0A, 0x0A, 0x0A, 0x1D, 0x56, 0x42, 0x00))
            out.flush()
            Result.success(Unit)
        } catch (e: IOException) {
            Result.failure(IOException("Failed to print to printer: ${e.localizedMessage ?: "connection error"}"))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun center(text: String, width: Int): String {
        val clean = text.take(width)
        val pad = ((width - clean.length) / 2).coerceAtLeast(0)
        return " ".repeat(pad) + clean
    }

    private fun pairLine(left: String, right: String, width: Int): String {
        val gap = (width - left.length - right.length).coerceAtLeast(1)
        return if (left.length + right.length >= width) {
            "${left.take((width - right.length - 1).coerceAtLeast(1))} $right"
        } else {
            left + " ".repeat(gap) + right
        }
    }

    private fun formatMoneyPlain(amount: Double): String {
        return String.format(java.util.Locale.US, "%.2f", amount)
    }
}
