package com.example.core

import java.security.MessageDigest

/**
 * Input validation, injection defense, payment validation, and cryptographic helpers.
 */
object SecurityValidator {

    private val SQL_INJECTION_PATTERNS = listOf(
        Regex("(?i).*(\\bunion\\b.*\\bselect\\b|\\bdrop\\s+table\\b|\\bdelete\\s+from\\b|\\binsert\\s+into\\b).*"),
        Regex("(?i).*(--|;|/\\*|\\*/|xp_cmdshell).*"),
        Regex(".*(\\{\\s*\\\$[a-zA-Z]+\\s*:).*") // NoSQL operator injection guard like {"$gt": ...}
    )

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE_REGEX = Regex("^(\\+?237)?\\s*6[0-9\\s]{7,11}$|^[0-9+\\-\\s]{8,18}$")
    private val CNI_REGEX = Regex("^[A-Za-z0-9\\-/]{6,25}$")
    private val RCCM_REGEX = Regex("^RC/[A-Za-z]{2,6}/[0-9]{4}/[A-Za-z]/[0-9]{2,8}$|^[A-Za-z0-9/\\-]{6,35}$", RegexOption.IGNORE_CASE)
    private val NIU_REGEX = Regex("^[MP][0-9]{10,16}[A-Za-z0-9]$|^[A-Za-z0-9\\-]{6,25}$", RegexOption.IGNORE_CASE)

    fun sanitizePlainText(input: String, maxLen: Int = 500): String {
        return input
            .replace("\u0000", "")
            .replace("<script", "", ignoreCase = true)
            .replace("</script>", "", ignoreCase = true)
            .trim()
            .take(maxLen)
    }

    fun hasSuspiciousInjection(input: String): Boolean {
        return SQL_INJECTION_PATTERNS.any { it.matches(input.trim()) }
    }

    fun isValidEmail(email: String): Boolean {
        val clean = email.trim()
        return clean.length in 5..160 && !hasSuspiciousInjection(clean) && EMAIL_REGEX.matches(clean)
    }

    fun isValidPhone(phone: String): Boolean {
        val clean = phone.trim()
        return clean.length in 8..24 && !hasSuspiciousInjection(clean) && PHONE_REGEX.matches(clean)
    }

    fun isValidCni(cni: String): Boolean {
        val clean = cni.trim()
        return clean.length in 6..25 && !hasSuspiciousInjection(clean) && CNI_REGEX.matches(clean)
    }

    fun isValidRccm(rccm: String): Boolean {
        val clean = rccm.trim()
        return clean.length in 6..40 && !hasSuspiciousInjection(clean) && RCCM_REGEX.matches(clean)
    }

    fun isValidNiu(niu: String): Boolean {
        val clean = niu.trim()
        return clean.length in 6..30 && !hasSuspiciousInjection(clean) && NIU_REGEX.matches(clean)
    }

    fun normalizeIdKey(raw: String): String {
        return raw.trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(100)
            .ifBlank { "ID_${System.currentTimeMillis()}" }
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    fun isValidLuhnCard(cardNumber: String): Boolean {
        val digits = cardNumber.filter { it.isDigit() }
        if (digits.length !in 13..19) return false
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }

    fun isValidCardExpiry(expiry: String): Boolean {
        val match = Regex("^(0[1-9]|1[0-2])/([0-9]{2})$").matchEntire(expiry.trim()) ?: return false
        val month = match.groupValues[1].toInt()
        val year = 2000 + match.groupValues[2].toInt()
        return year >= 2025 && month in 1..12
    }

    fun isValidMtnMomo(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }.removePrefix("237")
        return digits.length == 9 && (
            digits.startsWith("67") ||
                digits.startsWith("68") ||
                digits.startsWith("650") ||
                digits.startsWith("651") ||
                digits.startsWith("652") ||
                digits.startsWith("653") ||
                digits.startsWith("654")
            )
    }

    fun isValidOrangeMoney(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }.removePrefix("237")
        return digits.length == 9 && (
            digits.startsWith("69") ||
                digits.startsWith("655") ||
                digits.startsWith("656") ||
                digits.startsWith("657") ||
                digits.startsWith("658") ||
                digits.startsWith("659")
            )
    }

    fun maskPaymentAccount(method: String, raw: String): String {
        val digits = raw.filter { it.isDigit() }
        val tail = if (digits.length >= 4) digits.takeLast(4) else "0000"
        return when (method) {
            "CARD" -> "CARD •••• $tail"
            "MTN_MOMO" -> "MTN MoMo +237 •••• $tail"
            "ORANGE_MONEY" -> "Orange Money +237 •••• $tail"
            else -> "•••• $tail"
        }
    }
}
