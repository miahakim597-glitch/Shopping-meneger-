package com.example.utils

enum class VoiceTransactionType {
    SALE,
    COLLECTION,
    PURCHASE,
    EXPENSE,
}

data class ParsedVoiceTransaction(
    val rawText: String,
    val type: VoiceTransactionType,
    val amount: Double,
    val quantity: Double,
    val partyOrItemName: String,
    val description: String,
)

object VoiceAccountingParser {

    private val bengaliDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9',
    )

    fun normalizeDigits(input: String): String {
        return buildString(input.length) {
            input.forEach { ch -> append(bengaliDigits[ch] ?: ch) }
        }
    }

    fun parse(spokenText: String): ParsedVoiceTransaction {
        val normalized = normalizeDigits(spokenText.trim())
        val lower = normalized.lowercase()

        val numbers = Regex("""\d+(\.\d+)?""").findAll(normalized)
            .mapNotNull { it.value.toDoubleOrNull() }
            .toList()

        val type = when {
            lower.contains("পরিশোধ") || lower.contains("দিয়েছে") || lower.contains("দিয়েছে") ||
                lower.contains("জমা") || lower.contains("আদায়") || lower.contains("আদায়") ||
                lower.contains("paid") || lower.contains("collect") -> VoiceTransactionType.COLLECTION

            lower.contains("কিনেছি") || lower.contains("ক্রয়") || lower.contains("ক্রয়") ||
                lower.contains("কিনা") || lower.contains("bought") || lower.contains("purchase") -> VoiceTransactionType.PURCHASE

            lower.contains("খরচ") || lower.contains("ভাড়া") || lower.contains("ভাড়া") ||
                lower.contains("বিল") || lower.contains("expense") -> VoiceTransactionType.EXPENSE

            else -> VoiceTransactionType.SALE
        }

        val qtyMatch = Regex("""(\d+(?:\.\d+)?)\s*(পিস|কেজি|লিটার|ব্যাগ|pcs|kg|unit)""", RegexOption.IGNORE_CASE)
            .find(normalized)
        val quantity = qtyMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 1.0

        val amountMatch = Regex("""(\d+(?:\.\d+)?)\s*(টাকা|taka|tk|৳)""", RegexOption.IGNORE_CASE)
            .find(normalized)
        val amount = amountMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()
            ?: numbers.lastOrNull()
            ?: 0.0

        val stopWords = setOf(
            "আজ", "আজকে", "টাকা", "টাকার", "বিক্রি", "বিক্রয়", "হয়েছে", "হয়েছে", "পরিশোধ", "করেছে",
            "দিয়েছে", "দিয়েছে", "পিস", "পণ্য", "কিনেছি", "ক্রয়", "খরচ", "today", "sale", "sold",
            "paid", "purchase", "bought", "expense", "taka", "tk", "pcs"
        )
        val candidateName = normalized.split(Regex("""[\s,।.]+"""))
            .filter { token ->
                token.isNotBlank() &&
                    !token.all { it.isDigit() || it == '.' } &&
                    token.lowercase() !in stopWords
            }
            .joinToString(" ")
            .trim()

        return ParsedVoiceTransaction(
            rawText = spokenText,
            type = type,
            amount = amount,
            quantity = quantity,
            partyOrItemName = candidateName,
            description = spokenText.trim(),
        )
    }
}
