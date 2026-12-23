package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.core.Constants
import com.example.core.Formatters
import com.example.data.local.ProductEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random

object BarcodeUtils {

    fun generateUniqueEan13(): String {
        val base12 = buildString {
            append("890")
            repeat(9) { append(Random.nextInt(0, 10)) }
        }
        var sum = 0
        base12.forEachIndexed { idx, ch ->
            val digit = ch.digitToInt()
            sum += if (idx % 2 == 0) digit else digit * 3
        }
        val checkDigit = (10 - (sum % 10)) % 10
        return base12 + checkDigit
    }

    fun generateBarcodeBitmap(content: String, width: Int = 520, height: Int = 160): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val matrix = MultiFormatWriter().encode(content.trim(), BarcodeFormat.CODE_128, width, height)
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun generateBarcodeLabelPdf(context: Context, products: List<ProductEntity>): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, "barcode_labels_${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c: Canvas = page.canvas

        val titlePaint = Paint().apply { color = Color.rgb(13, 37, 76); textSize = 11f; isFakeBoldText = true; isAntiAlias = true }
        val textPaint = Paint().apply { color = Color.BLACK; textSize = 9.5f; isAntiAlias = true }
        val borderPaint = Paint().apply { color = Color.rgb(203, 213, 225); style = Paint.Style.STROKE; strokeWidth = 1f }

        var col = 0
        var row = 0
        val cardW = 175f
        val cardH = 110f
        products.take(18).forEach { p ->
            val x = 24f + col * (cardW + 11f)
            val y = 24f + row * (cardH + 12f)
            c.drawRect(x, y, x + cardW, y + cardH, borderPaint)
            c.drawText(Constants.OFFICIAL_APP_NAME, x + 8f, y + 14f, Paint(textPaint).apply { textSize = 7.5f })
            c.drawText(p.name.take(22), x + 8f, y + 28f, titlePaint)
            c.drawText(Formatters.currency(p.sellingPrice), x + 8f, y + 42f, Paint(textPaint).apply { isFakeBoldText = true })
            val code = p.barcode.ifBlank { p.code.ifBlank { p.id.take(10) } }
            val bmp = generateBarcodeBitmap(code, 300, 80)
            if (bmp != null) {
                val scaled = Bitmap.createScaledBitmap(bmp, 155, 42, false)
                c.drawBitmap(scaled, x + 10f, y + 48f, null)
            }
            c.drawText(code.take(24), x + 42f, y + 102f, Paint(textPaint).apply { textSize = 8f })

            col++
            if (col >= 3) {
                col = 0
                row++
            }
        }
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }
}
