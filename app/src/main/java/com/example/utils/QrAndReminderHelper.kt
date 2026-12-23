package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.Formatters
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder

object QrAndReminderHelper {

    fun buildPaymentQrPayload(
        provider: String,
        walletNumber: String,
        merchantLabel: String,
        amount: Double? = null,
        reference: String = "",
    ): String {
        val amtPart = if (amount != null && amount > 0.0) {
            "|AMT:${String.format(java.util.Locale.US, "%.2f", amount)}"
        } else ""
        val refPart = if (reference.isNotBlank()) "|REF:$reference" else ""
        return "BD-MFS:$provider|NO:${walletNumber.trim()}|MERCHANT:${merchantLabel.trim()}$amtPart$refPart"
    }

    fun generateQrBitmap(content: String, sizePx: Int = 560): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val matrix = MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) Color.rgb(13, 37, 76) else Color.WHITE)
                }
            }
            bmp
        } catch (_: Exception) {
            null
        }
    }

    fun sharePaymentQrCard(
        context: Context,
        provider: String,
        walletNumber: String,
        merchantLabel: String,
        amount: Double?,
    ): Result<Unit> {
        return try {
            val payload = buildPaymentQrPayload(provider, walletNumber, merchantLabel, amount)
            val qr = generateQrBitmap(payload, 520)
                ?: return Result.failure(IllegalStateException("Could not generate QR bitmap"))
            val card = Bitmap.createBitmap(640, 820, Bitmap.Config.ARGB_8888)
            val c = Canvas(card)
            c.drawColor(Color.WHITE)

            val headerPaint = Paint().apply {
                color = when (provider.uppercase()) {
                    "BKASH" -> Color.rgb(226, 19, 110)
                    "NAGAD" -> Color.rgb(241, 101, 34)
                    else -> Color.rgb(140, 52, 148)
                }
            }
            c.drawRect(0f, 0f, 640f, 115f, headerPaint)
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 36f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }
            c.drawText("$provider PAY", 320f, 55f, titlePaint)
            titlePaint.textSize = 22f
            titlePaint.isFakeBoldText = false
            c.drawText(merchantLabel.take(30), 320f, 92f, titlePaint)

            c.drawBitmap(qr, 60f, 145f, null)

            val infoPaint = Paint().apply {
                color = Color.rgb(13, 37, 76)
                textSize = 30f
                isFakeBoldText = true
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
            }
            c.drawText(walletNumber, 320f, 715f, infoPaint)
            if (amount != null && amount > 0.0) {
                infoPaint.color = Color.rgb(200, 16, 46)
                infoPaint.textSize = 28f
                c.drawText("Amount: ${Formatters.currency(amount)}", 320f, 765f, infoPaint)
            }

            val dir = File(context.cacheDir, "shares").apply { mkdirs() }
            val file = File(dir, "payment_qr_${provider.lowercase()}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { card.compress(Bitmap.CompressFormat.PNG, 100, it) }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$merchantLabel • $provider: $walletNumber")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share $provider QR"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun formatReminderMessage(
        template: String,
        customerName: String,
        dueAmount: Double,
        dueDateMillis: Long? = null,
        langCode: String = "bn",
    ): String {
        val dateStr = if (dueDateMillis != null) Formatters.dateShort(dueDateMillis, langCode) else ""
        return template
            .replace("{name}", customerName)
            .replace("{amount}", Formatters.currency(dueAmount))
            .replace("{date}", dateStr)
    }

    private fun sanitizeBdPhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return when {
            digits.startsWith("880") -> digits
            digits.startsWith("01") && digits.length == 11 -> "88$digits"
            else -> digits
        }
    }

    fun sanitizeSmsNumber(phone: String): String {
        val trimmed = phone.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isBlank()) return ""
        return if (hasPlus) "+$digits" else digits
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
        } catch (_: Exception) {
            // Ignore clipboard errors gracefully
        }
    }

    fun openWhatsAppReminder(context: Context, phone: String, message: String): Result<Unit> {
        return try {
            val encoded = URLEncoder.encode(message, "UTF-8")
            val sanitized = sanitizeBdPhone(phone)
            if (sanitized.isBlank()) {
                return Result.failure(IllegalArgumentException("Valid mobile number required"))
            }
            val url = "https://wa.me/$sanitized?text=$encoded"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openSmsReminder(context: Context, phone: String, message: String): Result<Unit> {
        val number = sanitizeSmsNumber(phone)
        if (number.isBlank()) {
            return Result.failure(IllegalArgumentException("Valid mobile number required"))
        }
        return try {
            val uri = Uri.parse("smsto:$number")
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                putExtra("sms_body", message)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                Result.success(Unit)
            } else {
                copyToClipboard(context, "Due Reminder SMS", message)
                Result.failure(IllegalStateException("No SMS app found on this device. Message copied to clipboard."))
            }
        } catch (e: Exception) {
            copyToClipboard(context, "Due Reminder SMS", message)
            Result.failure(e)
        }
    }
}
