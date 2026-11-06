package com.hackidim.mobilajanda.domain

import java.text.NumberFormat
import java.util.Locale

/** Türkçe para biçimi. İç değer daima kuruş cinsinden Long olarak tutulur. */
object MoneyFormatter {
    private val tr = Locale.forLanguageTag("tr-TR")

    fun formatKurus(kurus: Long, withCurrency: Boolean = false): String {
        val negative = kurus < 0
        val amount = if (negative) -kurus else kurus
        val whole = amount / 100
        val cents = amount % 100
        val number = NumberFormat.getIntegerInstance(tr).apply { isGroupingUsed = true }.format(whole)
        val result = (if (negative) "−" else "") + number + "," + cents.toString().padStart(2, '0')
        return if (withCurrency) "$result ₺" else result
    }

    /** "1.250,50" veya "1250,50" → 125050 kuruş. Eksik/kısmi alanlar null döner. */
    fun parseKurus(input: String): Long? {
        val normalized = input.trim().replace("₺", "").replace("TL", "", ignoreCase = true)
            .replace(" ", "").replace(".", "")
        if (normalized.isEmpty() || normalized == ",") return null
        if (!normalized.matches(Regex("\\d+(,\\d{0,2})?"))) return null
        val pieces = normalized.split(',')
        val whole = pieces[0].toLongOrNull() ?: return null
        val centsText = pieces.getOrNull(1).orEmpty().padEnd(2, '0').ifEmpty { "00" }
        val cents = centsText.toLongOrNull() ?: return null
        return runCatching { Math.addExact(Math.multiplyExact(whole, 100L), cents) }.getOrNull()
    }

    /** EditText/TextWatcher kullanmadan Compose TextField ham değerini temizler. */
    fun sanitizeInput(value: String): String {
        val cleaned = value.replace(".", "").replace(" ", "").filter { it.isDigit() || it == ',' }
        val comma = cleaned.indexOf(',')
        val integer = (if (comma >= 0) cleaned.substring(0, comma) else cleaned).take(12)
        val fraction = if (comma >= 0) cleaned.substring(comma + 1).filter(Char::isDigit).take(2) else ""
        return if (comma >= 0) "$integer,$fraction" else integer
    }

    fun normalizeCategoryName(name: String): String = name.trim().replace(Regex("\\s+"), " ").lowercase(tr)
}