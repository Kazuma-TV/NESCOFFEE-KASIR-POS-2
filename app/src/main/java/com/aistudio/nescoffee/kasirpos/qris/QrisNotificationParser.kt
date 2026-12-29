package com.aistudio.nescoffee.kasirpos.qris

import androidx.compose.runtime.Immutable

@Immutable
data class ParsedQrisPayment(
    val amount: Long,
    val sourceApp: String,
    val rawText: String
)

/**
 * Parser notifikasi pembayaran QRIS/e-wallet/m-banking Indonesia murni offline.
 */
object QrisNotificationParser {
    private val KNOWN_PACKAGES = mapOf(
        "com.gojek.gopaymerchant" to "GoPay Merchant",
        "com.gojek.app" to "GoPay",
        "ovo.id" to "OVO",
        "id.dana" to "DANA",
        "com.shopee.id" to "ShopeePay",
        "com.shopee.merchant" to "ShopeePay Merchant",
        "com.telkom.mwallet" to "LinkAja",
        "com.bca" to "BCA",
        "com.bca.mybca.omni.android" to "myBCA",
        "id.co.bri.brimo" to "BRImo",
        "src.com.bni" to "BNI",
        "id.bmri.livin" to "Livin' Mandiri",
        "id.co.bankbsi.superapp" to "BSI Mobile",
        "id.co.seabank.android" to "SeaBank",
        "com.jago.digitalBanking" to "Bank Jago",
        "com.kudo.android" to "Qris Merchant"
    )

    private val PAYMENT_KEYWORDS = listOf(
        "qris", "menerima", "diterima", "masuk", "pembayaran", "berhasil",
        "transfer masuk", "dana masuk", "credited", "received", "settled", "bayar"
    )

    private val NEGATIVE_KEYWORDS = listOf(
        "gagal", "dibatalkan", "kadaluarsa", "menunggu pembayaran", "tagihan jatuh tempo",
        "otp", "kode verifikasi", "promo", "cashback hingga", "voucher"
    )

    private val RUPIAH_REGEX = Regex(
        """(?i)(?:rp\.?\s*|idr\s*)([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{3,})(?:[.,]00)?"""
    )

    fun parse(
        packageName: String,
        title: String,
        text: String,
        customRegex: String = ""
    ): ParsedQrisPayment? {
        val combined = "$title $text".trim()
        if (combined.isBlank()) return null

        val lower = combined.lowercase()
        val isKnown = packageName in KNOWN_PACKAGES
        if (!isKnown && PAYMENT_KEYWORDS.none { lower.contains(it) }) return null
        if (NEGATIVE_KEYWORDS.any { lower.contains(it) }) return null
        if (PAYMENT_KEYWORDS.none { lower.contains(it) }) return null

        val amount = extractAmount(combined, customRegex) ?: return null
        if (amount < 100L || amount > 100_000_000L) return null

        val appLabel = KNOWN_PACKAGES[packageName] ?: if (lower.contains("qris")) "QRIS" else packageName.substringAfterLast('.')
        return ParsedQrisPayment(
            amount = amount,
            sourceApp = appLabel,
            rawText = combined
        )
    }

    fun extractAmount(text: String, customRegex: String = ""): Long? {
        if (customRegex.isNotBlank()) {
            val customMatch = runCatching { Regex(customRegex).find(text) }.getOrNull()
            val group = customMatch?.groupValues?.getOrNull(1) ?: customMatch?.value
            val customVal = group?.let { normalizeDigits(it) }
            if (customVal != null && customVal > 0L) return customVal
        }
        val match = RUPIAH_REGEX.find(text) ?: return null
        return normalizeDigits(match.groupValues[1])
    }

    private fun normalizeDigits(raw: String): Long? {
        val digits = raw.replace(Regex("[^0-9]"), "")
        return digits.toLongOrNull()
    }
}
