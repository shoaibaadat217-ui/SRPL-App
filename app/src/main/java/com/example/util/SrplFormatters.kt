package com.example.util

import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SrplFormatters {
    private val inrFormat: NumberFormat = NumberFormat.getNumberInstance(Locale("en", "IN"))

    fun formatInr(amount: Int): String = "₹${inrFormat.format(amount)}"

    fun formatNumber(amount: Int): String = inrFormat.format(amount)

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return "?"
        return parts.take(2).joinToString("") { it.first().uppercaseChar().toString() }
    }

    fun formatTime(millis: Long): String {
        if (millis <= 0L) return ""
        return SimpleDateFormat("hh:mm:ss a", Locale("en", "IN")).format(Date(millis))
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun stepAt(bid: Int, defaultStep: Int): Int =
        if (bid >= 20_000) 500 else defaultStep.coerceAtLeast(100)
}
