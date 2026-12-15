package net.filltech.smsforwarder.core

fun normalizePhone(input: String): String? {
    val digits = input.filter { it.isDigit() }
    val normalized = when {
        digits.startsWith("620") -> "62" + digits.drop(3)
        digits.startsWith("0") -> "62" + digits.drop(1)
        else -> digits
    }
    if (!normalized.startsWith("62")) return null
    if (normalized.length !in 10..15) return null
    return normalized
}
