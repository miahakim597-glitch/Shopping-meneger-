package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.R
import com.example.core.Constants
import com.example.core.Formatters
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerTransactionEntity
import com.example.data.local.PurchaseEntity
import com.example.data.local.PurchaseItemEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SaleItemEntity
import com.example.data.local.SupplierEntity
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfAndCsvGenerator {

    fun generateSaleInvoicePdf(
        context: Context,
        sale: SaleEntity,
        items: List<SaleItemEntity>,
        customer: CustomerEntity?,
        footerNote: String,
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, "invoice_${sale.invoiceNo}.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c: Canvas = page.canvas

        val navyPaint = Paint().apply { color = Color.rgb(13, 37, 76); isAntiAlias = true }
        val redPaint = Paint().apply { color = Color.rgb(200, 16, 46); isAntiAlias = true }
        val textPaint = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 11f; isAntiAlias = true }
        val boldPaint = Paint().apply {
            color = Color.rgb(15, 23, 42); textSize = 11.5f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
        }
        val whiteBold = Paint().apply {
            color = Color.WHITE; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true
        }
        val mutedPaint = Paint().apply { color = Color.rgb(100, 116, 139); textSize = 10f; isAntiAlias = true }
        val linePaint = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 1f }

        // Header banner
        c.drawRect(0f, 0f, 595f, 92f, navyPaint)
        c.drawRect(0f, 92f, 595f, 96f, redPaint)

        val logoRaw = BitmapFactory.decodeResource(context.resources, R.drawable.hakim_logo)
        if (logoRaw != null) {
            val scaled = Bitmap.createScaledBitmap(logoRaw, 64, 64, true)
            c.drawBitmap(scaled, 28f, 14f, null)
        }
        c.drawText(Constants.OFFICIAL_APP_NAME, 108f, 40f, whiteBold)
        c.drawText("Official Sales Invoice", 108f, 60f, Paint().apply {
            color = Color.rgb(226, 232, 240); textSize = 11f; isAntiAlias = true
        })

        val invTitlePaint = Paint().apply {
            color = Color.WHITE; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.RIGHT; isAntiAlias = true
        }
        c.drawText("Invoice: ${sale.invoiceNo}", 565f, 40f, invTitlePaint)
        c.drawText(Formatters.dateTime(sale.date, "en"), 565f, 60f, Paint().apply {
            color = Color.rgb(226, 232, 240); textSize = 10f; textAlign = Paint.Align.RIGHT; isAntiAlias = true
        })

        // Customer details box
        var y = 118f
        c.drawRoundRect(RectF(28f, y, 567f, y + 62f), 8f, 8f, Paint().apply {
            color = Color.rgb(248, 250, 252)
        })
        c.drawText("Customer: ${sale.customerName}", 40f, y + 20f, boldPaint)
        if (customer != null && customer.phone.isNotBlank()) {
            c.drawText("Phone: ${customer.phone}", 40f, y + 38f, textPaint)
            if (customer.address.isNotBlank()) {
                c.drawText("Address: ${customer.address.take(55)}", 40f, y + 54f, mutedPaint)
            }
        }
        c.drawText("Payment: ${sale.paymentMethod}", 410f, y + 20f, boldPaint)

        y += 84f
        // Table header
        c.drawRect(28f, y, 567f, y + 26f, navyPaint)
        val thPaint = Paint().apply { color = Color.WHITE; textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        c.drawText("#", 38f, y + 17f, thPaint)
        c.drawText("Product", 64f, y + 17f, thPaint)
        c.drawText("Qty", 320f, y + 17f, thPaint)
        c.drawText("Price", 390f, y + 17f, thPaint)
        c.drawText("Total", 490f, y + 17f, thPaint)
        y += 30f

        items.forEachIndexed { idx, item ->
            if (y > 720f) return@forEachIndexed
            c.drawText("${idx + 1}", 38f, y + 14f, textPaint)
            c.drawText(item.productName.take(36), 64f, y + 14f, textPaint)
            c.drawText(Formatters.number(item.quantity), 320f, y + 14f, textPaint)
            c.drawText(Formatters.currency(item.unitPrice), 390f, y + 14f, textPaint)
            c.drawText(Formatters.currency(item.totalPrice), 490f, y + 14f, boldPaint)
            y += 22f
            c.drawLine(28f, y, 567f, y, linePaint)
            y += 4f
        }

        // Totals section
        y += 16f
        fun drawTotalRow(label: String, value: String, highlight: Boolean = false) {
            val p = if (highlight) boldPaint else textPaint
            c.drawText(label, 360f, y, p)
            c.drawText(value, 560f, y, Paint(p).apply { textAlign = Paint.Align.RIGHT })
            y += 18f
        }
        drawTotalRow("Subtotal:", Formatters.currency(sale.subtotal))
        if (sale.discount > 0.0) drawTotalRow("Discount:", "- ${Formatters.currency(sale.discount)}")
        if (sale.taxAmount > 0.0) drawTotalRow("Tax (${Formatters.number(sale.taxRate)}%):", Formatters.currency(sale.taxAmount))
        c.drawLine(355f, y - 6f, 567f, y - 6f, linePaint)
        y += 6f
        drawTotalRow("Grand Total:", Formatters.currency(sale.totalAmount), highlight = true)
        drawTotalRow("Paid Amount:", Formatters.currency(sale.paidAmount))
        drawTotalRow("Remaining Due:", Formatters.currency(sale.dueAmount), highlight = sale.dueAmount > 0.0)

        // Footer
        c.drawLine(28f, 785f, 567f, 785f, linePaint)
        c.drawText(footerNote.take(90), 297f, 804f, Paint(mutedPaint).apply { textAlign = Paint.Align.CENTER })
        c.drawText("Generated by ${Constants.OFFICIAL_APP_NAME}", 297f, 820f, Paint(mutedPaint).apply {
            textAlign = Paint.Align.CENTER; textSize = 9f
        })

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateCustomerStatementPdf(
        context: Context,
        customer: CustomerEntity,
        transactions: List<CustomerTransactionEntity>,
    ): File {
        val rows = transactions.map {
            listOf(
                Formatters.dateShort(it.date, "en"),
                it.type,
                Formatters.currency(it.amount),
                Formatters.currency(it.balanceAfter),
                it.note.take(28),
            )
        }
        return generateTabularPdf(
            context = context,
            fileName = "customer_statement_${customer.id}.pdf",
            title = "Customer Statement: ${customer.name}",
            subtitle = "Phone: ${customer.phone} | Remaining Due: ${Formatters.currency(customer.remainingBalance)}",
            headers = listOf("Date", "Type", "Amount", "Balance", "Note"),
            rows = rows,
        )
    }

    fun generateSupplierStatementPdf(
        context: Context,
        supplier: SupplierEntity,
        purchases: List<PurchaseEntity>,
    ): File {
        val rows = purchases.filter { it.supplierId == supplier.id }.map {
            listOf(
                Formatters.dateShort(it.date, "en"),
                it.invoiceNo,
                Formatters.currency(it.totalAmount),
                Formatters.currency(it.paidAmount),
                Formatters.currency(it.remainingDue),
            )
        }
        return generateTabularPdf(
            context = context,
            fileName = "supplier_statement_${supplier.id}.pdf",
            title = "Supplier Statement: ${supplier.name}",
            subtitle = "Phone: ${supplier.phone} | Total Due: ${Formatters.currency(supplier.remainingDue)}",
            headers = listOf("Date", "Invoice", "Total", "Paid", "Due"),
            rows = rows,
        )
    }

    fun generateTabularPdf(
        context: Context,
        fileName: String,
        title: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, fileName)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val navy = Paint().apply { color = Color.rgb(13, 37, 76); isAntiAlias = true }
        val red = Paint().apply { color = Color.rgb(200, 16, 46); isAntiAlias = true }
        val textPaint = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 9.5f; isAntiAlias = true }
        val whiteBold = Paint().apply { color = Color.WHITE; textSize = 14f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val muted = Paint().apply { color = Color.rgb(100, 116, 139); textSize = 9.5f; isAntiAlias = true }

        c.drawRect(0f, 0f, 595f, 76f, navy)
        c.drawRect(0f, 76f, 595f, 80f, red)
        c.drawText(Constants.OFFICIAL_APP_NAME, 28f, 32f, whiteBold)
        c.drawText(title, 28f, 56f, Paint().apply { color = Color.rgb(226, 232, 240); textSize = 11f; isAntiAlias = true })

        c.drawText(subtitle, 28f, 102f, muted)

        var y = 122f
        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = 539f / colCount
        c.drawRect(28f, y, 567f, y + 22f, navy)
        val th = Paint().apply { color = Color.WHITE; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        headers.forEachIndexed { idx, h ->
            c.drawText(h.take(18), 32f + idx * colWidth, y + 15f, th)
        }
        y += 28f
        val linePaint = Paint().apply { color = Color.rgb(226, 232, 240); strokeWidth = 0.8f }
        rows.take(32).forEach { row ->
            row.forEachIndexed { idx, cell ->
                c.drawText(cell.take(20), 32f + idx * colWidth, y + 12f, textPaint)
            }
            y += 18f
            c.drawLine(28f, y, 567f, y, linePaint)
            y += 4f
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generateCsvFile(
        context: Context,
        fileName: String,
        headers: List<String>,
        rows: List<List<String>>,
    ): File {
        val dir = File(context.cacheDir, "csv").apply { mkdirs() }
        val file = File(dir, fileName)
        val sb = StringBuilder()
        sb.appendLine(headers.joinToString(",") { escapeCsv(it) })
        rows.forEach { r -> sb.appendLine(r.joinToString(",") { escapeCsv(it) }) }
        file.writeText(sb.toString(), Charsets.UTF_8)
        return file
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdfFile(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: android.os.Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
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
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
