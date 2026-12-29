package com.aistudio.nescoffee.kasirpos.domain

import androidx.compose.runtime.Immutable
import com.aistudio.nescoffee.kasirpos.data.db.entity.DailyCloseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollScheme
import com.aistudio.nescoffee.kasirpos.data.settings.AppSettings
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Immutable
data class PriceImpactUi(
    val menuItemId: Long,
    val menuName: String,
    val oldHpp: Long,
    val newHpp: Long
) {
    val hppDelta: Long get() = newHpp - oldHpp
}

object StockAndHppCalculator {
    fun calculateMarginPercent(price: Long, hpp: Long): Int {
        if (price <= 0L) return 0
        val profit = price - hpp
        return ((profit.toDouble() / price.toDouble()) * 100.0).roundToInt()
    }

    fun calculateWeightedAverageCost(
        currentStock: Double,
        currentAvgCost: Double,
        addedQty: Double,
        purchaseTotal: Long
    ): Double {
        val safeStock = currentStock.coerceAtLeast(0.0)
        val totalQty = safeStock + addedQty.coerceAtLeast(0.0)
        if (totalQty <= 0.0) return currentAvgCost
        return if (purchaseTotal > 0L) {
            (safeStock * currentAvgCost + purchaseTotal.toDouble()) / totalQty
        } else {
            currentAvgCost
        }
    }
}

@Immutable
enum class UnitPriceMode(val label: String) {
    PACKAGE_TOTAL("Total Paket / Belanja"),
    PER_UNIT("Harga per Satuan")
}

@Immutable
data class UnitPriceConversion(
    val normalizedUnit: String,
    val multiplierToBase: Double,
    val note: String
)

@Immutable
data class UnitPriceCalcResult(
    val totalQtyInBaseUnit: Double,
    val totalPrice: Long,
    val costPerBaseUnit: Double,
    val formulaPreview: String,
    val isValid: Boolean,
    val errorMessage: String? = null
)

object UnitPriceCalculator {
    val quickUnits = listOf("Bungkus", "Bal", "Dus/Karton", "Kg", "Gram", "Liter", "ml", "Lusin", "Pcs/Lainnya")

    fun resolveConversion(purchaseUnit: String, stockUnit: String): UnitPriceConversion {
        val from = purchaseUnit.trim().lowercase()
        val to = stockUnit.trim().lowercase()
        return when {
            (from == "kg" || from == "kilogram") && (to == "gram" || to == "g") ->
                UnitPriceConversion("gram", 1000.0, "1 kg = 1.000 gram")
            (from == "liter" || from == "l") && (to == "ml" || to == "mililiter") ->
                UnitPriceConversion("ml", 1000.0, "1 liter = 1.000 ml")
            from == "lusin" && (to == "pcs" || to == "buah" || to == "pcs/lainnya") ->
                UnitPriceConversion(stockUnit.ifBlank { "pcs" }, 12.0, "1 lusin = 12 pcs")
            else -> UnitPriceConversion(stockUnit.ifBlank { purchaseUnit }, 1.0, "")
        }
    }

    fun calculate(
        mode: UnitPriceMode,
        packageCount: Double,
        contentPerPackage: Double,
        enteredPrice: Long,
        purchaseUnit: String,
        stockUnit: String
    ): UnitPriceCalcResult {
        if (packageCount <= 0.0) {
            return UnitPriceCalcResult(0.0, 0L, 0.0, "", false, "Jumlah beli harus lebih dari 0.")
        }
        val effectiveContent = if (contentPerPackage > 0.0) contentPerPackage else 1.0
        if (enteredPrice < 0L) {
            return UnitPriceCalcResult(0.0, 0L, 0.0, "", false, "Harga tidak boleh negatif.")
        }
        val conv = resolveConversion(purchaseUnit, stockUnit)
        val totalBaseQty = packageCount * effectiveContent * conv.multiplierToBase
        if (totalBaseQty <= 0.0) {
            return UnitPriceCalcResult(0.0, 0L, 0.0, "", false, "Total isi satuan tidak valid.")
        }
        val totalPrice = when (mode) {
            UnitPriceMode.PACKAGE_TOTAL -> enteredPrice
            UnitPriceMode.PER_UNIT -> (enteredPrice.toDouble() * packageCount).toLong()
        }
        val costPerUnit = totalPrice.toDouble() / totalBaseQty
        val baseLabel = stockUnit.ifBlank { "unit" }
        val preview = buildString {
            append("${Formatters.formatQty(packageCount)} × ${Formatters.formatQty(effectiveContent)}")
            if (conv.multiplierToBase != 1.0) append(" × ${Formatters.formatQty(conv.multiplierToBase)}")
            append(" = ${Formatters.formatQty(totalBaseQty)} $baseLabel")
            append(" • ${Formatters.formatRupiah(costPerUnit.toLong())}/$baseLabel")
        }
        return UnitPriceCalcResult(
            totalQtyInBaseUnit = totalBaseQty,
            totalPrice = totalPrice,
            costPerBaseUnit = costPerUnit,
            formulaPreview = preview,
            isValid = true
        )
    }
}

@Immutable
enum class PayrollRoundingMode(val id: String, val label: String) {
    TANPA("TANPA", "Tanpa"),
    KE_ATAS("KE_ATAS", "Ke Atas"),
    TERDEKAT("TERDEKAT", "Terdekat"),
    KE_BAWAH("KE_BAWAH", "Ke Bawah");

    companion object {
        val STEPS: List<Long> = listOf(100L, 500L, 1_000L, 5_000L, 10_000L)

        fun fromId(raw: String?): PayrollRoundingMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: KE_ATAS
    }
}

@Immutable
data class DailyProfitEntry(
    val dayKey: String,
    val revenue: Long = 0L,
    val hpp: Long = 0L,
    val grossProfit: Long = 0L,
    val orderCount: Int = 0
)

enum class PayrollLedgerSyncAction {
    NONE,
    CREATE,
    UPDATE,
    DELETE
}

@Immutable
data class PayrollComputation(
    val revenueBase: Long = 0L,
    val profitBase: Long = 0L,
    val basePay: Long = 0L,
    val commissionPay: Long = 0L,
    val bonusPay: Long = 0L,
    val manualBonusPay: Long = 0L,
    val subtotalBeforeDeduction: Long = 0L,
    val kasbonDeduction: Long = 0L,
    val netBeforeRounding: Long = 0L,
    val roundingDelta: Long = 0L,
    val totalPay: Long = 0L,
    val totalDaysInPeriod: Int = 0,
    val checkedDaysCount: Int = 0,
    val roundingMode: String = PayrollRoundingMode.TANPA.id,
    val roundingStep: Long = 0L
)

object PayrollCalculator {
    private val DAY_KEY_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

    fun isValidDayKey(raw: String?): Boolean = !raw.isNullOrBlank() && DAY_KEY_REGEX.matches(raw.trim())

    fun defaultCheckedDayKeys(
        allDayKeys: List<String>,
        startWorkDate: String?,
        todayKey: String = Formatters.dayKey()
    ): Set<String> {
        val cleanStart = startWorkDate?.trim()?.takeIf { isValidDayKey(it) }
        return allDayKeys.filter { dk ->
            val notFuture = dk <= todayKey
            val afterStart = cleanStart == null || dk >= cleanStart
            notFuture && afterStart
        }.toSet()
    }

    fun applyRounding(
        amount: Long,
        mode: PayrollRoundingMode,
        step: Long
    ): Pair<Long, Long> {
        val safeAmount = amount.coerceAtLeast(0L)
        if (safeAmount == 0L || mode == PayrollRoundingMode.TANPA || step <= 0L) {
            return safeAmount to 0L
        }
        val rounded = when (mode) {
            PayrollRoundingMode.TANPA -> safeAmount
            PayrollRoundingMode.KE_ATAS -> {
                val rem = safeAmount % step
                if (rem == 0L) safeAmount else safeAmount + (step - rem)
            }
            PayrollRoundingMode.KE_BAWAH -> {
                safeAmount - (safeAmount % step)
            }
            PayrollRoundingMode.TERDEKAT -> {
                val rem = safeAmount % step
                if (rem * 2L >= step) safeAmount + (step - rem) else safeAmount - rem
            }
        }.coerceAtLeast(0L)
        return rounded to (rounded - safeAmount)
    }

    fun calculate(
        employee: EmployeeEntity,
        revenueBase: Long,
        profitBase: Long
    ): PayrollComputation {
        val safeRevenue = revenueBase.coerceAtLeast(0L)
        val safeProfit = profitBase.coerceAtLeast(0L)
        val scheme = PayrollScheme.normalize(employee.scheme)
        val basePay = when (scheme) {
            PayrollScheme.TETAP, PayrollScheme.KOMBINASI -> employee.baseSalary.coerceAtLeast(0L)
            else -> 0L
        }
        // Seluruh persentase komisi dihitung murni dari Laba Kotor (Omzet - HPP)
        val commissionPay = when (scheme) {
            PayrollScheme.PERSEN_LABA, PayrollScheme.KOMBINASI ->
                ((safeProfit.toDouble() * employee.percentRate.coerceAtLeast(0.0)) / 100.0).roundToLong()
            else -> 0L
        }
        val bonusPay = if (employee.bonusTargetRevenue > 0L && safeRevenue >= employee.bonusTargetRevenue) {
            employee.bonusAmount.coerceAtLeast(0L)
        } else {
            0L
        }
        val total = basePay + commissionPay + bonusPay
        return PayrollComputation(
            revenueBase = safeRevenue,
            profitBase = safeProfit,
            basePay = basePay,
            commissionPay = commissionPay,
            bonusPay = bonusPay,
            subtotalBeforeDeduction = total,
            netBeforeRounding = total,
            totalPay = total
        )
    }

    fun calculateDetailed(
        employee: EmployeeEntity,
        dailyEntries: List<DailyProfitEntry>,
        checkedDayKeys: Set<String>,
        manualBonusAmount: Long = 0L,
        kasbonDeduction: Long = 0L,
        roundingMode: PayrollRoundingMode = PayrollRoundingMode.KE_ATAS,
        roundingStep: Long = 1_000L
    ): PayrollComputation {
        val totalDays = dailyEntries.size.coerceAtLeast(0)
        val checkedDays = dailyEntries.filter { it.dayKey in checkedDayKeys }
        val checkedCount = checkedDays.size

        val safeRevenue = checkedDays.sumOf { it.revenue.coerceAtLeast(0L) }
        val safeProfit = checkedDays.sumOf { it.grossProfit.coerceAtLeast(0L) }
        val scheme = PayrollScheme.normalize(employee.scheme)

        val proratedBase = when (scheme) {
            PayrollScheme.TETAP, PayrollScheme.KOMBINASI -> {
                if (totalDays <= 0 || checkedCount <= 0) 0L
                else ((employee.baseSalary.coerceAtLeast(0L).toDouble() * checkedCount.toDouble()) / totalDays.toDouble())
                    .roundToLong()
                    .coerceAtLeast(0L)
            }
            else -> 0L
        }

        val commissionPay = when (scheme) {
            PayrollScheme.PERSEN_LABA, PayrollScheme.KOMBINASI ->
                ((safeProfit.toDouble() * employee.percentRate.coerceAtLeast(0.0)) / 100.0)
                    .roundToLong()
                    .coerceAtLeast(0L)
            else -> 0L
        }

        val targetBonusPay = if (employee.bonusTargetRevenue > 0L && safeRevenue >= employee.bonusTargetRevenue) {
            employee.bonusAmount.coerceAtLeast(0L)
        } else {
            0L
        }
        val safeManualBonus = manualBonusAmount.coerceAtLeast(0L)
        val safeKasbon = kasbonDeduction.coerceAtLeast(0L)
        val subtotal = proratedBase + commissionPay + targetBonusPay + safeManualBonus
        val netBeforeRounding = (subtotal - safeKasbon).coerceAtLeast(0L)
        val effectiveStep = if (roundingMode == PayrollRoundingMode.TANPA) 0L else roundingStep.coerceAtLeast(0L)
        val (roundedTotal, delta) = applyRounding(netBeforeRounding, roundingMode, effectiveStep)

        return PayrollComputation(
            revenueBase = safeRevenue,
            profitBase = safeProfit,
            basePay = proratedBase,
            commissionPay = commissionPay,
            bonusPay = targetBonusPay,
            manualBonusPay = safeManualBonus,
            subtotalBeforeDeduction = subtotal,
            kasbonDeduction = safeKasbon,
            netBeforeRounding = netBeforeRounding,
            roundingDelta = delta,
            totalPay = roundedTotal,
            totalDaysInPeriod = totalDays,
            checkedDaysCount = checkedCount,
            roundingMode = roundingMode.id,
            roundingStep = effectiveStep
        )
    }

    /**
     * Aturan anti-refund fiktif untuk sinkronisasi payroll_records <-> cash_ledger:
     * - Bila entri cash_ledger terkait ADA: CREATE tidak pernah terjadi; UPDATE jika masih DIBAYAR & >0; DELETE jika berubah ke DITAHAN/DIBATALKAN atau 0.
     * - Bila entri cash_ledger terkait TIDAK ADA (riwayat legacy sebelum v2.0.5):
     *   - Jangan pernah menghapus/membuat refund fiktif saat edit/batalkan/hapus riwayat DIBAYAR lama.
     *   - Hanya CREATE entri KELUAR baru bila transisi nyata dari non-DIBAYAR (DITAHAN/DIBATALKAN) menjadi DIBAYAR dengan nominal > 0.
     */
    fun resolveLedgerSyncAction(
        oldStatusRaw: String?,
        newStatusRaw: String,
        newTotalPay: Long,
        hasLinkedLedger: Boolean
    ): PayrollLedgerSyncAction {
        val oldPaid = oldStatusRaw != null && com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollStatus.isPaid(oldStatusRaw)
        val newPaid = com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollStatus.isPaid(newStatusRaw)
        val positivePay = newTotalPay > 0L

        return if (hasLinkedLedger) {
            if (newPaid && positivePay) PayrollLedgerSyncAction.UPDATE else PayrollLedgerSyncAction.DELETE
        } else {
            if (!oldPaid && newPaid && positivePay) PayrollLedgerSyncAction.CREATE else PayrollLedgerSyncAction.NONE
        }
    }
}

object WhatsAppRecapFormatter {
    fun formatDailyCloseRecap(
        settings: AppSettings,
        close: DailyCloseEntity
    ): String = buildString {
        val setorKas = close.actualCash - close.openingCash
        appendLine("*REKAP TUTUP KASIR - ${settings.storeName.ifBlank { "Nescaffee Kasir" }}*")
        appendLine("Tanggal: ${close.dayKey}")
        appendLine("----------------------------")
        appendLine("Modal Laci     : ${Formatters.formatRupiah(close.openingCash)}")
        appendLine("Tunai (inc split): ${Formatters.formatRupiah(close.cashRevenue)}")
        appendLine("QRIS (inc split) : ${Formatters.formatRupiah(close.qrisRevenue)}")
        appendLine("Total Omzet    : ${Formatters.formatRupiah(close.cashRevenue + close.qrisRevenue)}")
        appendLine("Total Cup      : ${close.totalCups} cup")
        appendLine("Pengeluaran    : ${Formatters.formatRupiah(close.totalExpenses)}")
        appendLine("HPP Estimasi   : ${Formatters.formatRupiah(close.totalHpp)}")
        appendLine("Est. Laba Bersih: ${Formatters.formatRupiah(close.estimatedNetProfit)}")
        appendLine("----------------------------")
        appendLine("Kas Seharusnya : ${Formatters.formatRupiah(close.expectedCash)}")
        appendLine("Kas Fisik      : ${Formatters.formatRupiah(close.actualCash)}")
        val diffLabel = when {
            close.cashDifference > 0L -> "+${Formatters.formatRupiah(close.cashDifference)} (Lebih)"
            close.cashDifference < 0L -> "-${Formatters.formatRupiah(-close.cashDifference)} (Kurang)"
            else -> "Pas (Rp 0)"
        }
        appendLine("Selisih        : $diffLabel")
        appendLine("Setoran Kas    : ${Formatters.formatRupiah(setorKas)}")
        appendLine("Setoran QRIS   : ${Formatters.formatRupiah(close.qrisRevenue)}")
        if (close.note.isNotBlank()) appendLine("Catatan        : ${close.note}")
    }.trim()
}

@Immutable
data class EffectiveRecipeResult(
    val ingredientUsages: Map<Long, Double>,
    val ingredientHpp: Long,
    val optionCostDelta: Long,
    val totalHpp: Long
)

@Immutable
data class VariantHppRowUi(
    val label: String,
    val price: Long,
    val hpp: Long,
    val marginPercent: Int
)

object EffectiveRecipeCalculator {
    fun resolveDefaultSelectionMap(
        groups: List<com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity>,
        options: List<com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity>
    ): Map<Long, Set<Long>> {
        val optionsByGroup = options.groupBy { it.groupId }
        val result = linkedMapOf<Long, Set<Long>>()
        groups.sortedWith(compareBy({ it.sortOrder }, { it.id })).forEach { grp ->
            val grpOpts = optionsByGroup[grp.id].orEmpty()
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            if (grpOpts.isEmpty()) return@forEach
            val maxSel = grp.maxSelect.coerceAtLeast(1)
            val defaults = grpOpts.filter { it.isDefault }.take(maxSel)
            val chosen = if (defaults.isNotEmpty()) {
                defaults
            } else if (grp.isRequired) {
                listOf(grpOpts.first())
            } else {
                emptyList()
            }
            if (chosen.isNotEmpty()) {
                result[grp.id] = chosen.map { it.id }.toSet()
            }
        }
        return result
    }

    fun defaultOptionsForMenu(
        groups: List<com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity>,
        options: List<com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity>
    ): List<com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity> {
        val selection = resolveDefaultSelectionMap(groups, options)
        val selectedIds = selection.values.flatten().toSet()
        val groupsById = groups.associateBy { it.id }
        return options
            .filter { it.id in selectedIds }
            .sortedWith(
                compareBy(
                    { groupsById[it.groupId]?.sortOrder ?: Int.MAX_VALUE },
                    { it.sortOrder },
                    { it.id }
                )
            )
    }

    fun resolveUnitHpp(
        menuCostEstimate: Long,
        defaultRecipeItems: List<com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity>,
        excludedDefaultRecipeIds: Set<Long>,
        menuRecipes: List<com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity>,
        selectedOptions: List<com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity>,
        variantGroupsById: Map<Long, com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity>,
        ingredientsById: Map<Long, com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity>,
        isPromoFree: Boolean = false
    ): Long {
        if (isPromoFree) return 0L
        val hasActiveDefault = defaultRecipeItems.any {
            it.isActive && it.id !in excludedDefaultRecipeIds && it.quantity > 0.0
        }
        val hasBaseRecipe = menuRecipes.any { it.variantOptionId == null }
        val selectedIds = selectedOptions.map { it.id }.toSet()
        val hasSelectedVariantRecipe = menuRecipes.any {
            it.variantOptionId != null && it.variantOptionId in selectedIds
        }
        val hasSelectedLegacyOrCostDelta = selectedOptions.any {
            (it.ingredientId != null && it.ingredientQtyDelta != 0.0) || it.costDelta != 0L
        }
        return if (hasActiveDefault || hasBaseRecipe || hasSelectedVariantRecipe || hasSelectedLegacyOrCostDelta) {
            calculate(
                defaultRecipeItems = defaultRecipeItems,
                excludedDefaultRecipeIds = excludedDefaultRecipeIds,
                menuRecipes = menuRecipes,
                selectedOptions = selectedOptions,
                variantGroupsById = variantGroupsById,
                ingredientsById = ingredientsById
            ).totalHpp
        } else {
            menuCostEstimate.coerceAtLeast(0L)
        }
    }

    fun calculate(
        defaultRecipeItems: List<com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity>,
        excludedDefaultRecipeIds: Set<Long>,
        menuRecipes: List<com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity>,
        selectedOptions: List<com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity>,
        variantGroupsById: Map<Long, com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity>,
        ingredientsById: Map<Long, com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity>
    ): EffectiveRecipeResult {
        val usages = linkedMapOf<Long, Double>()

        // Layer 1: Default Cup aktif yang tidak dikecualikan untuk menu ini
        defaultRecipeItems
            .asSequence()
            .filter { it.isActive && it.id !in excludedDefaultRecipeIds && it.quantity > 0.0 }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
            .forEach { def ->
                usages[def.ingredientId] = def.quantity
            }

        // Layer 2: Resep dasar menu (variantOptionId == null)
        menuRecipes
            .asSequence()
            .filter { it.variantOptionId == null }
            .sortedBy { it.id }
            .forEach { rec ->
                applyRecipeRow(usages, rec.ingredientId, rec.quantity, rec.overrideMode)
            }

        // Layer 3: Akumulasi seluruh opsi varian terpilih lintas semua grup
        // (urut deterministik: variant_groups.sortOrder -> variant_options.sortOrder -> menu_recipe_items.id)
        val sortedOptions = selectedOptions
            .distinctBy { it.id }
            .sortedWith(
                compareBy(
                    { variantGroupsById[it.groupId]?.sortOrder ?: Int.MAX_VALUE },
                    { it.sortOrder },
                    { it.id }
                )
            )
        val recipesByOption = menuRecipes
            .filter { it.variantOptionId != null }
            .groupBy { it.variantOptionId!! }
        sortedOptions.forEach { opt ->
            val optRecipes = recipesByOption[opt.id].orEmpty().sortedBy { it.id }
            if (optRecipes.isNotEmpty()) {
                // Opsi sudah punya baris menu_recipe_items: abaikan field legacy agar tidak double-count
                optRecipes.forEach { rec ->
                    applyRecipeRow(usages, rec.ingredientId, rec.quantity, rec.overrideMode)
                }
            } else if (opt.ingredientId != null && opt.ingredientQtyDelta != 0.0) {
                // Fallback legacy konsisten hanya jika opsi belum memiliki baris menu_recipe_items
                val nextQty = (usages[opt.ingredientId] ?: 0.0) + opt.ingredientQtyDelta
                if (nextQty <= 0.0) {
                    usages.remove(opt.ingredientId)
                } else {
                    usages[opt.ingredientId] = nextQty
                }
            }
        }

        // Hapus bahan dengan takaran <= 0.0 (misalnya override No Sugar / Nano Sugar / Tanpa Es = 0)
        val cleanUsages = usages.filterValues { it > 0.0 }

        // Akumulasi HPP presisi Double lalu bulatkan ke Long (Rp bulat)
        val ingredientHppDouble = cleanUsages.entries.sumOf { (ingId, qty) ->
            val ing = ingredientsById[ingId] ?: return@sumOf 0.0
            val perUnit = if (ing.avgCostPerUnit > 0.0) ing.avgCostPerUnit else ing.unitCost.toDouble()
            qty.coerceAtLeast(0.0) * perUnit.coerceAtLeast(0.0)
        }
        val ingredientHpp = ingredientHppDouble.roundToLong().coerceAtLeast(0L)
        val optionCostDelta = sortedOptions.sumOf { it.costDelta }
        val totalHpp = (ingredientHpp + optionCostDelta).coerceAtLeast(0L)

        return EffectiveRecipeResult(
            ingredientUsages = cleanUsages,
            ingredientHpp = ingredientHpp,
            optionCostDelta = optionCostDelta,
            totalHpp = totalHpp
        )
    }

    private fun applyRecipeRow(
        target: MutableMap<Long, Double>,
        ingredientId: Long,
        quantity: Double,
        rawMode: String
    ) {
        val mode = com.aistudio.nescoffee.kasirpos.data.db.entity.RecipeOverrideMode.normalize(rawMode)
        if (mode == com.aistudio.nescoffee.kasirpos.data.db.entity.RecipeOverrideMode.ADD) {
            if (quantity > 0.0) {
                target[ingredientId] = (target[ingredientId] ?: 0.0) + quantity
            }
        } else {
            if (quantity <= 0.0) {
                target.remove(ingredientId)
            } else {
                target[ingredientId] = quantity
            }
        }
    }
}

object CashBalanceCalculator {
    fun signedAmount(entry: com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity): Long =
        if (entry.type == com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.KELUAR) -entry.amount else entry.amount

    fun balanceForSource(
        entries: List<com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity>,
        source: String
    ): Long {
        val norm = com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource.normalize(source)
        return entries
            .asSequence()
            .filter { com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource.normalize(it.source) == norm }
            .fold(0L) { acc, e -> acc + signedAmount(e) }
    }

    fun isLockedAutoEntry(entry: com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity): Boolean =
        entry.type == com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.TUTUP_KASIR_KAS ||
            entry.type == com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.TUTUP_KASIR_QRIS ||
            entry.relatedOrderId != null ||
            entry.relatedPayrollId != null

    fun isPayrollEntry(entry: com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity): Boolean =
        entry.relatedPayrollId != null

    fun typeLabel(type: String): String = when (type) {
        com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.MODAL -> "Modal"
        com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.MASUK -> "Kas Masuk"
        com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.KELUAR -> "Kas Keluar"
        com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.PENYESUAIAN -> "Penyesuaian"
        com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.KOREKSI_SALDO -> "Koreksi Saldo"
        com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.TUTUP_KASIR_KAS -> "Setoran Kas"
        com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType.TUTUP_KASIR_QRIS -> "Setoran QRIS"
        else -> type
    }
}

@Immutable
data class ChartPointUi(
    val key: String,
    val label: String,
    val fullLabel: String,
    val cashRevenue: Long = 0L,
    val qrisRevenue: Long = 0L,
    val totalRevenue: Long = 0L,
    val hpp: Long = 0L,
    val expenses: Long = 0L,
    val grossProfit: Long = 0L,
    val netProfit: Long = 0L,
    val cups: Int = 0,
    val orders: Int = 0
)

@Immutable
data class ReportChartData(
    val isHourly: Boolean = false,
    val points: List<ChartPointUi> = emptyList(),
    val avgRevenue: Long = 0L,
    val avgGrossProfit: Long = 0L,
    val avgCups: Double = 0.0,
    val peakIndex: Int = -1,
    val lowestIndex: Int = -1,
    val revenueDeltaPct: Double? = null,
    val grossProfitDeltaPct: Double? = null,
    val cupsDeltaPct: Double? = null
)

object ReportChartAggregator {
    fun build(
        isHourly: Boolean,
        startMillis: Long,
        endMillis: Long,
        orders: List<com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity>,
        expenses: List<com.aistudio.nescoffee.kasirpos.data.db.entity.ExpenseEntity>,
        previousOrders: List<com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): ReportChartData {
        val validOrders = orders.filter { it.status != com.aistudio.nescoffee.kasirpos.data.db.entity.OrderStatus.DIBATALKAN }
        val prevValid = previousOrders.filter { it.status != com.aistudio.nescoffee.kasirpos.data.db.entity.OrderStatus.DIBATALKAN }

        val points: List<ChartPointUi> = if (isHourly) {
            val allHours = orders.map { Formatters.hourOfDay(it.createdAt) }
            val startHour = minOf(7, allHours.minOrNull() ?: 7).coerceIn(0, 23)
            val endHour = maxOf(22, allHours.maxOrNull() ?: 22).coerceIn(startHour, 23)
            val ordersByHour = validOrders.groupBy { Formatters.hourOfDay(it.createdAt) }
            val expByHour = expenses.groupBy { Formatters.hourOfDay(it.createdAt) }
            (startHour..endHour).map { hr ->
                val hOrders = ordersByHour[hr].orEmpty()
                val hExp = expByHour[hr].orEmpty().sumOf { it.amount }
                val cash = hOrders.sumOf { it.cashPaidAmount }
                val qris = hOrders.sumOf { it.qrisPaidAmount }
                val total = cash + qris
                val hpp = hOrders.sumOf { it.hppTotal }
                val gross = total - hpp
                val net = gross - hExp
                val hrStr = hr.toString().padStart(2, '0')
                ChartPointUi(
                    key = hrStr,
                    label = hrStr,
                    fullLabel = "Jam $hrStr:00 – $hrStr:59",
                    cashRevenue = cash,
                    qrisRevenue = qris,
                    totalRevenue = total,
                    hpp = hpp,
                    expenses = hExp,
                    grossProfit = gross,
                    netProfit = net,
                    cups = hOrders.sumOf { it.cupCount },
                    orders = hOrders.size
                )
            }
        } else {
            val dayKeys = Formatters.enumerateDayKeys(startMillis, endMillis)
            val ordersByDay = validOrders.groupBy { it.dayKey }
            val expByDay = expenses.groupBy { it.dayKey }
            dayKeys.map { dk ->
                val dOrders = ordersByDay[dk].orEmpty()
                val dExp = expByDay[dk].orEmpty().sumOf { it.amount }
                val cash = dOrders.sumOf { it.cashPaidAmount }
                val qris = dOrders.sumOf { it.qrisPaidAmount }
                val total = cash + qris
                val hpp = dOrders.sumOf { it.hppTotal }
                val gross = total - hpp
                val net = gross - dExp
                val shortLbl = dk.takeLast(2)
                ChartPointUi(
                    key = dk,
                    label = shortLbl,
                    fullLabel = dk,
                    cashRevenue = cash,
                    qrisRevenue = qris,
                    totalRevenue = total,
                    hpp = hpp,
                    expenses = dExp,
                    grossProfit = gross,
                    netProfit = net,
                    cups = dOrders.sumOf { it.cupCount },
                    orders = dOrders.size
                )
            }
        }

        val currentBucketCount = if (isHourly) {
            val nowDay = Formatters.dayKey(nowMillis)
            val rangeDay = Formatters.dayKey(startMillis)
            if (nowDay == rangeDay) {
                val nowHour = Formatters.hourOfDay(nowMillis)
                points.count { (it.key.toIntOrNull() ?: 24) <= nowHour }.coerceAtLeast(1)
            } else {
                points.size.coerceAtLeast(1)
            }
        } else {
            val todayKey = Formatters.dayKey(nowMillis)
            points.count { it.key <= todayKey }.coerceAtLeast(1)
        }

        val totalRev = validOrders.sumOf { it.cashPaidAmount + it.qrisPaidAmount }
        val totalGross = totalRev - validOrders.sumOf { it.hppTotal }
        val totalCups = validOrders.sumOf { it.cupCount }

        val prevRev = prevValid.sumOf { it.cashPaidAmount + it.qrisPaidAmount }
        val prevGross = prevRev - prevValid.sumOf { it.hppTotal }
        val prevCups = prevValid.sumOf { it.cupCount }

        val nonZeroIdx = points.indices.filter { points[it].totalRevenue > 0L }
        val peakIdx = nonZeroIdx.maxByOrNull { points[it].totalRevenue } ?: -1
        val lowIdx = nonZeroIdx.minByOrNull { points[it].totalRevenue } ?: -1

        return ReportChartData(
            isHourly = isHourly,
            points = points,
            avgRevenue = if (totalRev > 0L) totalRev / currentBucketCount else 0L,
            avgGrossProfit = if (totalGross != 0L) totalGross / currentBucketCount else 0L,
            avgCups = if (totalCups > 0) totalCups.toDouble() / currentBucketCount else 0.0,
            peakIndex = peakIdx,
            lowestIndex = lowIdx,
            revenueDeltaPct = pctDelta(totalRev.toDouble(), prevRev.toDouble()),
            grossProfitDeltaPct = pctDelta(totalGross.toDouble(), prevGross.toDouble()),
            cupsDeltaPct = pctDelta(totalCups.toDouble(), prevCups.toDouble())
        )
    }

    private fun pctDelta(current: Double, previous: Double): Double? {
        if (previous <= 0.0) return null
        return ((current - previous) / previous) * 100.0
    }
}
