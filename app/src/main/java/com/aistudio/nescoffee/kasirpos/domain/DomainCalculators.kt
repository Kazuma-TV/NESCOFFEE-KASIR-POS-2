package com.aistudio.nescoffee.kasirpos.domain

import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PaymentMethod
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoType
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlin.math.ceil
import kotlin.math.roundToLong

data class CartLineForPromo(
    val menuItemId: Long?,
    val categoryId: Long?,
    val unitPrice: Long,
    val quantity: Int,
    val isPromoFree: Boolean = false
)

data class PromoFreeEntitlement(
    val promoId: Long,
    val promoName: String,
    val freeGroupId: Long,
    val earnedFreeQty: Int
)

data class PromoResult(
    val promo: PromoEntity?,
    val discountAmount: Long,
    val label: String,
    val entitlements: List<PromoFreeEntitlement> = emptyList()
)

object PromoEngine {
    fun evaluateBestPromo(
        lines: List<CartLineForPromo>,
        promos: List<PromoEntity>,
        menuPromoGroups: Map<Long, Set<Long>> = emptyMap()
    ): PromoResult {
        if (lines.isEmpty() || promos.isEmpty()) {
            return PromoResult(null, 0L, "")
        }
        val paidLines = lines.filterNot { it.isPromoFree }
        val subtotal = paidLines.sumOf { it.unitPrice * it.quantity }
        var bestPromo: PromoEntity? = null
        var bestDiscount = 0L
        val entitlements = mutableListOf<PromoFreeEntitlement>()

        promos.filter { it.isActive }.forEach { promo ->
            if (promo.type == PromoType.BUY_X_GET_Y && promo.buyPromoGroupId != null && promo.freePromoGroupId != null) {
                if (promo.minSpend <= 0L || subtotal >= promo.minSpend) {
                    val buyQty = promo.buyQty
                    val freeQty = promo.freeQty
                    if (buyQty > 0 && freeQty > 0) {
                        val qualifiedQty = paidLines.filter { line ->
                            val mId = line.menuItemId ?: return@filter false
                            menuPromoGroups[mId]?.contains(promo.buyPromoGroupId) == true
                        }.sumOf { it.quantity }
                        val earned = (qualifiedQty / buyQty) * freeQty
                        if (earned > 0) {
                            entitlements.add(
                                PromoFreeEntitlement(
                                    promoId = promo.id,
                                    promoName = promo.name,
                                    freeGroupId = promo.freePromoGroupId,
                                    earnedFreeQty = earned
                                )
                            )
                        }
                    }
                }
            } else {
                val discount = calculateDiscount(paidLines, subtotal, promo)
                if (discount > bestDiscount) {
                    bestDiscount = discount
                    bestPromo = promo
                }
            }
        }
        return if (bestPromo != null && bestDiscount > 0L) {
            PromoResult(
                promo = bestPromo,
                discountAmount = bestDiscount.coerceAtMost(subtotal),
                label = bestPromo.name,
                entitlements = entitlements
            )
        } else {
            PromoResult(
                promo = null,
                discountAmount = 0L,
                label = "",
                entitlements = entitlements
            )
        }
    }

    fun calculateDiscount(
        lines: List<CartLineForPromo>,
        subtotal: Long,
        promo: PromoEntity
    ): Long {
        val paidLines = lines.filterNot { it.isPromoFree }
        if (!promo.isActive || subtotal <= 0L) return 0L
        if (promo.minSpend > 0L && subtotal < promo.minSpend) return 0L
        if (promo.type == PromoType.BUY_X_GET_Y && promo.buyPromoGroupId != null && promo.freePromoGroupId != null) {
            return 0L
        }

        val eligibleLines = paidLines.filter { line ->
            val menuMatch = promo.targetMenuItemId == null || promo.targetMenuItemId == line.menuItemId
            val catMatch = promo.targetCategoryId == null || promo.targetCategoryId == line.categoryId
            menuMatch && catMatch
        }
        if (eligibleLines.isEmpty()) return 0L
        val eligibleSubtotal = eligibleLines.sumOf { it.unitPrice * it.quantity }

        val raw = when (promo.type) {
            PromoType.PERSEN -> {
                val pct = promo.value.coerceIn(0L, 100L)
                (eligibleSubtotal * pct) / 100L
            }
            PromoType.NOMINAL -> promo.value.coerceAtLeast(0L).coerceAtMost(eligibleSubtotal)
            PromoType.BUY_X_GET_Y -> {
                val buy = promo.buyQty
                val free = promo.freeQty
                if (buy <= 0 || free <= 0) {
                    0L
                } else {
                    val expandedPrices = eligibleLines.flatMap { l ->
                        List(l.quantity) { l.unitPrice }
                    }.sorted()
                    val groupSize = buy + free
                    val freeCount = (expandedPrices.size / groupSize) * free
                    expandedPrices.take(freeCount).sum()
                }
            }
            else -> 0L
        }
        val capped = if (promo.maxDiscount > 0L) raw.coerceAtMost(promo.maxDiscount) else raw
        return capped.coerceAtMost(subtotal)
    }
}

sealed interface CalcEvalResult {
    data class Success(val value: Double, val roundedRupiah: Long) : CalcEvalResult
    data class Error(val message: String) : CalcEvalResult
}

/**
 * Evaluator aritmatika murni Kotlin (+, -, ×, ÷, .) tanpa WebView atau ScriptEngine.
 */
object SafeArithmeticCalculator {
    fun evaluate(expression: String): CalcEvalResult {
        val cleaned = expression
            .replace("×", "*")
            .replace("x", "*")
            .replace("X", "*")
            .replace("÷", "/")
            .replace(",", ".")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return CalcEvalResult.Success(0.0, 0L)

        return try {
            val parser = Parser(cleaned)
            val result = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return CalcEvalResult.Error("Ekspresi belum lengkap")
            }
            if (result.isNaN() || result.isInfinite()) {
                return CalcEvalResult.Error("Hasil tidak terdefinisi")
            }
            CalcEvalResult.Success(result, result.roundToLong())
        } catch (e: ArithmeticException) {
            CalcEvalResult.Error(e.message ?: "Pembagian tidak valid")
        } catch (e: IllegalArgumentException) {
            CalcEvalResult.Error(e.message ?: "Periksa kembali ekspresi")
        }
    }

    private class Parser(private val cleaned: String) {
        private var idx = 0

        fun isAtEnd(): Boolean = idx == cleaned.length

        private fun peek(): Char? = if (idx < cleaned.length) cleaned[idx] else null

        private fun parseNumber(): Double {
            val start = idx
            var dotSeen = false
            while (idx < cleaned.length) {
                val c = cleaned[idx]
                when {
                    c.isDigit() -> idx++
                    c == '.' && !dotSeen -> {
                        dotSeen = true
                        idx++
                    }
                    else -> break
                }
            }
            if (start == idx) throw IllegalArgumentException("Angka tidak valid")
            val token = cleaned.substring(start, idx)
            return token.toDoubleOrNull() ?: throw IllegalArgumentException("Format angka salah")
        }

        private fun parseFactor(): Double = when (peek()) {
            '+' -> {
                idx++
                parseFactor()
            }
            '-' -> {
                idx++
                -parseFactor()
            }
            '(' -> {
                idx++
                val v = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Kurung tutup kurang")
                idx++
                v
            }
            else -> parseNumber()
        }

        private fun parseTerm(): Double {
            var left = parseFactor()
            while (true) {
                when (peek()) {
                    '*' -> {
                        idx++
                        left *= parseFactor()
                    }
                    '/' -> {
                        idx++
                        val right = parseFactor()
                        if (right == 0.0) throw ArithmeticException("Tidak bisa dibagi nol")
                        left /= right
                    }
                    else -> return left
                }
            }
        }

        fun parseExpression(): Double {
            var left = parseTerm()
            while (true) {
                when (peek()) {
                    '+' -> {
                        idx++
                        left += parseTerm()
                    }
                    '-' -> {
                        idx++
                        left -= parseTerm()
                    }
                    else -> return left
                }
            }
        }
    }
}

/**
 * Konverter QRIS statis -> dinamis berstandar EMVCo dengan validasi CRC16-CCITT (0x1021).
 */
object QrisPayloadProcessor {
    fun crc16Ccitt(data: String): String {
        var crc = 0xFFFF
        val bytes = data.toByteArray(Charsets.UTF_8)
        for (b in bytes) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc.toString(16).uppercase().padStart(4, '0')
    }

    fun isValidQris(payload: String): Boolean {
        val clean = payload.trim()
        if (clean.length < 24 || !clean.startsWith("000201")) return false
        val crcTagIdx = clean.lastIndexOf("6304")
        if (crcTagIdx < 0 || crcTagIdx + 8 != clean.length) return false
        val body = clean.substring(0, crcTagIdx + 4)
        val expected = clean.substring(crcTagIdx + 4).uppercase()
        return crc16Ccitt(body) == expected
    }

    fun toDynamicQris(staticPayload: String, amount: Long): String? {
        val clean = staticPayload.trim()
        if (clean.isBlank() || amount <= 0L) return null
        if (!clean.startsWith("000201")) return null

        val withoutCrc = clean.lastIndexOf("6304").let { idx ->
            if (idx >= 0) clean.substring(0, idx) else clean
        }

        val tags = parseTlv(withoutCrc) ?: return null
        val filtered = tags.filterNot { it.first == "54" || it.first == "63" }.toMutableList()

        // Set Point of Initiation Method (tag 01) ke "12" (dinamis)
        val poiIdx = filtered.indexOfFirst { it.first == "01" }
        if (poiIdx >= 0) {
            filtered[poiIdx] = "01" to "12"
        }

        // Pastikan tag 53 (IDR = 360) ada sebelum menyisipkan tag 54
        val amountStr = amount.toString()
        val insertAfter = filtered.indexOfFirst { it.first == "53" }.let { if (it >= 0) it + 1 else filtered.size }
        filtered.add(insertAfter, "54" to amountStr)

        val rebuilt = buildString {
            filtered.forEach { (tag, value) ->
                append(tag)
                append(value.length.toString().padStart(2, '0'))
                append(value)
            }
            append("6304")
        }
        return rebuilt + crc16Ccitt(rebuilt)
    }

    fun extractMerchantName(payload: String): String? {
        val clean = payload.trim()
        if (clean.isBlank() || !clean.startsWith("000201")) return null
        val withoutCrc = clean.lastIndexOf("6304").let { idx ->
            if (idx >= 0) clean.substring(0, idx) else clean
        }
        val tags = parseTlv(withoutCrc) ?: return null
        return tags.firstOrNull { it.first == "59" }?.second?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun parseTlv(input: String): List<Pair<String, String>>? {
        val result = mutableListOf<Pair<String, String>>()
        var i = 0
        while (i + 4 <= input.length) {
            val tag = input.substring(i, i + 2)
            val len = input.substring(i + 2, i + 4).toIntOrNull() ?: return null
            val start = i + 4
            val end = start + len
            if (end > input.length) return null
            result.add(tag to input.substring(start, end))
            i = end
        }
        return if (i == input.length) result else null
    }
}

object QuickCashChipsCalculator {
    fun suggest(total: Long): List<Long> {
        if (total <= 0L) return emptyList()
        val candidates = linkedSetOf(total)
        val steps = listOf(5_000L, 10_000L, 20_000L, 50_000L, 100_000L)
        steps.forEach { step ->
            val rounded = ceil(total.toDouble() / step.toDouble()).toLong() * step
            if (rounded > total) candidates.add(rounded)
        }
        listOf(10_000L, 20_000L, 50_000L, 100_000L).forEach { note ->
            if (note > total) candidates.add(note)
        }
        return candidates.sorted().take(4)
    }
}

object ReceiptFormatter {
    fun formatPlainText(
        settings: AppSettings,
        order: OrderEntity,
        items: List<OrderItemEntity>
    ): String = buildString {
        appendLine(settings.storeName.ifBlank { "Nescaffee Kasir" })
        if (settings.storeAddress.isNotBlank()) appendLine(settings.storeAddress)
        if (settings.storePhone.isNotBlank()) appendLine(settings.storePhone)
        appendLine("----------------------------")
        appendLine("Antrean : #${order.queueNumber}")
        appendLine("Tanggal : ${Formatters.formatDateTime(order.createdAt)}")
        if (order.customerName.isNotBlank()) appendLine("Pemesan : ${order.customerName}")
        appendLine("Metode  : ${order.paymentMethod}")
        appendLine("----------------------------")
        items.forEach { item ->
            val freeTag = if (item.isPromoFree) " (Gratis Promo)" else ""
            appendLine("${item.quantity}x ${item.itemName}$freeTag")
            if (item.variantSummary.isNotBlank()) appendLine("   (${item.variantSummary})")
            if (item.note.isNotBlank()) appendLine("   Catatan: ${item.note}")
            appendLine("   ${if (item.isPromoFree) "Rp 0" else Formatters.formatRupiah(item.lineTotal)}")
        }
        appendLine("----------------------------")
        appendLine("Subtotal : ${Formatters.formatRupiah(order.subtotal)}")
        if (order.discountAmount > 0L) {
            appendLine("Diskon   : -${Formatters.formatRupiah(order.discountAmount)}")
        }
        appendLine("TOTAL    : ${Formatters.formatRupiah(order.total)}")
        when (order.paymentMethod) {
            PaymentMethod.SPLIT -> {
                appendLine("Tunai    : ${Formatters.formatRupiah(order.cashPaidAmount)}")
                appendLine("QRIS     : ${Formatters.formatRupiah(order.qrisPaidAmount)}")
                if (order.changeAmount > 0L) {
                    appendLine("Kembali  : ${Formatters.formatRupiah(order.changeAmount)}")
                }
            }
            PaymentMethod.QRIS -> {
                appendLine("Bayar    : ${Formatters.formatRupiah(order.qrisPaidAmount.takeIf { it > 0L } ?: order.total)} (QRIS)")
            }
            else -> {
                if (order.paidAmount > 0L) {
                    appendLine("Bayar    : ${Formatters.formatRupiah(order.paidAmount)}")
                    appendLine("Kembali  : ${Formatters.formatRupiah(order.changeAmount)}")
                }
            }
        }
        appendLine("----------------------------")
        if (settings.receiptFooter.isNotBlank()) appendLine(settings.receiptFooter)
    }.trim()
}
