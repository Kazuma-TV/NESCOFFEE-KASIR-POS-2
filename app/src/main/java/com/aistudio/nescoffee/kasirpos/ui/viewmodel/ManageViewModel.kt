package com.aistudio.nescoffee.kasirpos.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashierSessionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CategoryEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DailyCloseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.EmployeeEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.ExpenseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.FundSource
import com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuDefaultRecipeExclusionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuPromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderStatus
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollRecordEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PayrollStatus
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.StockMovementEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.StockMovementType
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import com.aistudio.nescoffee.kasirpos.data.repository.InsufficientBalanceException
import com.aistudio.nescoffee.kasirpos.data.repository.PosRepository
import com.aistudio.nescoffee.kasirpos.domain.DailyProfitEntry
import com.aistudio.nescoffee.kasirpos.domain.PayrollCalculator
import com.aistudio.nescoffee.kasirpos.domain.PayrollComputation
import com.aistudio.nescoffee.kasirpos.domain.PriceImpactUi
import com.aistudio.nescoffee.kasirpos.domain.ReportChartAggregator
import com.aistudio.nescoffee.kasirpos.domain.ReportChartData
import com.aistudio.nescoffee.kasirpos.ui.model.MenuRecipeDraft
import com.aistudio.nescoffee.kasirpos.ui.model.MenuVariantGroupDraft
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ReportPeriod(val label: String) {
    HARI_INI("Hari Ini"),
    TUJUH_HARI("7 Hari"),
    BULAN_INI("Bulan Ini"),
    BULAN_LALU("Bulan Lalu");

    fun range(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> = when (this) {
        HARI_INI -> Formatters.todayRange(nowMillis)
        TUJUH_HARI -> Formatters.lastDaysRange(7, nowMillis)
        BULAN_INI -> Formatters.currentMonthRange(nowMillis)
        BULAN_LALU -> Formatters.previousMonthRange(nowMillis)
    }

    fun previousRange(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val (start, end) = range(nowMillis)
        val span = (end - start + 1L).coerceAtLeast(1L)
        return when (this) {
            BULAN_INI -> Formatters.previousMonthRange(nowMillis)
            BULAN_LALU -> Formatters.previousMonthRange(start - 1L)
            else -> (start - span) to (start - 1L)
        }
    }
}

@Immutable
data class ReportSummaryUi(
    val isLoading: Boolean = true,
    val totalRevenue: Long = 0L,
    val cashRevenue: Long = 0L,
    val qrisRevenue: Long = 0L,
    val totalHpp: Long = 0L,
    val totalExpenses: Long = 0L,
    val grossProfit: Long = 0L,
    val netProfit: Long = 0L,
    val totalCups: Int = 0,
    val totalOrders: Int = 0,
    val dailySeries: List<Pair<String, Long>> = emptyList(),
    val chartData: ReportChartData = ReportChartData()
)

@Immutable
data class PayrollDetailState(
    val isLoading: Boolean = true,
    val employee: EmployeeEntity? = null,
    val computation: PayrollComputation? = null,
    val history: List<PayrollRecordEntity> = emptyList(),
    val periodLabel: String = ReportPeriod.HARI_INI.label,
    val startMillis: Long = 0L,
    val endMillis: Long = 0L
)

class ManageViewModel(
    private val repository: PosRepository
) : ViewModel() {

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val menuItems: StateFlow<List<MenuItemEntity>> = repository.allMenuItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val variantGroups: StateFlow<List<VariantGroupEntity>> = repository.allVariantGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val variantOptions: StateFlow<List<VariantOptionEntity>> = repository.allVariantOptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val promoGroups: StateFlow<List<PromoGroupEntity>> = repository.promoGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val menuPromoGroups: StateFlow<List<MenuPromoGroupEntity>> = repository.allMenuPromoGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ingredients: StateFlow<List<IngredientEntity>> = repository.ingredients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recipeItems: StateFlow<List<MenuRecipeItemEntity>> = repository.allRecipeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val defaultRecipeItems: StateFlow<List<DefaultRecipeItemEntity>> = repository.defaultRecipeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val menuDefaultRecipeExclusions: StateFlow<List<MenuDefaultRecipeExclusionEntity>> = repository.allMenuDefaultRecipeExclusions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stockMovements: StateFlow<List<StockMovementEntity>> = repository.recentStockMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cashLedger: StateFlow<List<CashLedgerEntity>> = repository.cashLedger
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cashierSessions: StateFlow<List<CashierSessionEntity>> = repository.cashierSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repository.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val promos: StateFlow<List<PromoEntity>> = repository.promos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val employees: StateFlow<List<EmployeeEntity>> = repository.employees
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allPayrollRecords: StateFlow<List<PayrollRecordEntity>> = repository.allPayrollRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dailyCloses: StateFlow<List<DailyCloseEntity>> = repository.dailyCloses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allOrders: StateFlow<List<OrderEntity>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allOrderItems: StateFlow<List<OrderItemEntity>> = repository.allOrderItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _priceImpacts = MutableStateFlow<List<PriceImpactUi>>(emptyList())
    val priceImpacts: StateFlow<List<PriceImpactUi>> = _priceImpacts.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun clearActionMessage() { _actionMessage.value = null }
    fun clearPriceImpacts() { _priceImpacts.value = emptyList() }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeReport(periodFlow: StateFlow<ReportPeriod>): Flow<ReportSummaryUi> =
        periodFlow.flatMapLatest { period ->
            val now = System.currentTimeMillis()
            val (start, end) = period.range(now)
            val (prevStart, prevEnd) = period.previousRange(now)
            combine(
                repository.observeOrdersInRange(start, end),
                repository.observeExpensesInRange(start, end),
                repository.observeOrdersInRange(prevStart, prevEnd)
            ) { orders, exps, prevOrders ->
                val valid = orders.filter { it.status != OrderStatus.DIBATALKAN }
                val cashRev = valid.sumOf { it.cashPaidAmount }
                val qrisRev = valid.sumOf { it.qrisPaidAmount }
                val totalRev = cashRev + qrisRev
                val hpp = valid.sumOf { it.hppTotal }
                val expTotal = exps.sumOf { it.amount }
                val gross = totalRev - hpp
                val net = gross - expTotal
                val byDay = valid
                    .groupBy { it.dayKey.takeLast(5) }
                    .entries
                    .sortedBy { it.key }
                    .map { it.key to it.value.sumOf { o -> o.total } }
                val chartData = ReportChartAggregator.build(
                    isHourly = period == ReportPeriod.HARI_INI,
                    startMillis = start,
                    endMillis = end,
                    orders = orders,
                    expenses = exps,
                    previousOrders = prevOrders,
                    nowMillis = now
                )
                ReportSummaryUi(
                    isLoading = false,
                    totalRevenue = totalRev,
                    cashRevenue = cashRev,
                    qrisRevenue = qrisRev,
                    totalHpp = hpp,
                    totalExpenses = expTotal,
                    grossProfit = gross,
                    netProfit = net,
                    totalCups = valid.sumOf { it.cupCount },
                    totalOrders = valid.size,
                    dailySeries = byDay,
                    chartData = chartData
                )
            }
        }.distinctUntilChanged().flowOn(Dispatchers.Default)

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observePayrollDetail(
        employeeId: Long,
        periodFlow: StateFlow<ReportPeriod>
    ): Flow<PayrollDetailState> = periodFlow.flatMapLatest { period ->
        val (start, end) = period.range()
        combine(
            repository.observeEmployeeById(employeeId),
            repository.observeOrdersInRange(start, end),
            repository.observePayrollForEmployee(employeeId)
        ) { emp, orders, history ->
            if (emp == null) {
                PayrollDetailState(
                    isLoading = false,
                    employee = null,
                    computation = null,
                    history = history,
                    periodLabel = period.label,
                    startMillis = start,
                    endMillis = end
                )
            } else {
                val validOrders = orders.filter { it.status != OrderStatus.DIBATALKAN }
                val revenue = validOrders.sumOf { it.total }
                val hpp = validOrders.sumOf { it.hppTotal }
                // Dasar persen gaji = Laba Kotor (Omzet - HPP), tidak dikurangi pengeluaran operasional
                val grossProfit = (revenue - hpp).coerceAtLeast(0L)
                val comp = PayrollCalculator.calculate(emp, revenue, grossProfit)
                PayrollDetailState(
                    isLoading = false,
                    employee = emp,
                    computation = comp,
                    history = history,
                    periodLabel = period.label,
                    startMillis = start,
                    endMillis = end
                )
            }
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    fun observeDailyProfitsInRange(startMillis: Long, endMillis: Long): Flow<List<DailyProfitEntry>> =
        repository.observeOrdersInRange(startMillis, endMillis)
            .map { orders ->
                val valid = orders.filter { it.status != OrderStatus.DIBATALKAN }
                val byDay = valid.groupBy { it.dayKey }
                Formatters.enumerateDayKeys(startMillis, endMillis).map { dayKey ->
                    val dayOrders = byDay[dayKey].orEmpty()
                    val rev = dayOrders.sumOf { it.total }
                    val hpp = dayOrders.sumOf { it.hppTotal }
                    DailyProfitEntry(
                        dayKey = dayKey,
                        revenue = rev,
                        hpp = hpp,
                        grossProfit = (rev - hpp).coerceAtLeast(0L)
                    )
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    fun saveCategory(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.saveCategory(CategoryEntity(name = clean)) }
                .onFailure { _actionMessage.value = "Gagal menyimpan kategori: ${it.message}" }
        }
    }

    fun savePromoGroup(
        name: String,
        onSaved: ((Long) -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        val clean = name.trim()
        if (clean.isBlank()) {
            onError?.invoke("Nama grup promo wajib diisi.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.savePromoGroup(PromoGroupEntity(name = clean))
            }.onSuccess { id ->
                withContext(Dispatchers.Main) { onSaved?.invoke(id) }
            }.onFailure { err ->
                val msg = err.message ?: "Gagal menyimpan grup promo."
                _actionMessage.value = msg
                withContext(Dispatchers.Main) { onError?.invoke(msg) }
            }
        }
    }

    fun renamePromoGroup(
        id: Long,
        newName: String,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        val clean = newName.trim()
        if (clean.isBlank()) {
            onError?.invoke("Nama grup promo wajib diisi.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.renamePromoGroup(id, clean)
            }.onSuccess {
                _actionMessage.value = "Nama grup promo diperbarui."
                withContext(Dispatchers.Main) { onSuccess?.invoke() }
            }.onFailure { err ->
                val msg = err.message ?: "Gagal mengganti nama grup promo."
                _actionMessage.value = msg
                withContext(Dispatchers.Main) { onError?.invoke(msg) }
            }
        }
    }

    fun deletePromoGroupSafely(id: Long, onDeleted: ((Int) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.deletePromoGroupSafely(id)
            }.onSuccess { affectedCount ->
                _actionMessage.value = if (affectedCount > 0) {
                    "Grup dihapus. $affectedCount promo Beli X Gratis Y dinonaktifkan."
                } else {
                    "Grup promo dihapus."
                }
                withContext(Dispatchers.Main) { onDeleted?.invoke(affectedCount) }
            }.onFailure { err ->
                _actionMessage.value = "Gagal menghapus grup promo: ${err.message}"
            }
        }
    }

    fun deletePromoGroup(id: Long) {
        deletePromoGroupSafely(id)
    }

    fun saveDefaultRecipeItem(ingredientId: Long, quantity: Double, isActive: Boolean = true, id: Long = 0L) {
        if (quantity <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveDefaultRecipeItem(ingredientId, quantity, isActive, id)
                _actionMessage.value = "Default Cup diperbarui & HPP semua menu disinkronkan."
            }.onFailure { _actionMessage.value = "Gagal menyimpan Default Cup: ${it.message}" }
        }
    }

    fun toggleDefaultRecipeItem(item: DefaultRecipeItemEntity, active: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.toggleDefaultRecipeItemActive(item, active) }
                .onFailure { _actionMessage.value = "Gagal mengubah status Default Cup: ${it.message}" }
        }
    }

    fun deleteDefaultRecipeItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.deleteDefaultRecipeItem(id)
                _actionMessage.value = "Item Default Cup dihapus & HPP menu diperbarui."
            }.onFailure { _actionMessage.value = "Gagal menghapus Default Cup: ${it.message}" }
        }
    }

    fun saveMenuComplete(
        item: MenuItemEntity,
        promoGroupIds: List<Long>,
        variantGroups: List<MenuVariantGroupDraft>,
        recipes: List<MenuRecipeDraft>,
        excludedDefaultRecipeIds: List<Long> = emptyList(),
        onSaved: (() -> Unit)? = null
    ) {
        val clean = item.name.trim()
        if (clean.isBlank() || item.price <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveMenuComplete(
                    item = item.copy(name = clean),
                    promoGroupIds = promoGroupIds,
                    variantGroups = variantGroups,
                    recipes = recipes,
                    excludedDefaultRecipeIds = excludedDefaultRecipeIds
                )
                onSaved?.invoke()
            }.onFailure { _actionMessage.value = "Gagal menyimpan menu: ${it.message}" }
        }
    }

    fun deleteMenuItem(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.deleteMenuItem(id) }
                .onFailure { _actionMessage.value = "Gagal menghapus menu: ${it.message}" }
        }
    }

    fun saveRecipeItems(menuItemId: Long, list: List<MenuRecipeItemEntity>) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.replaceRecipesForMenu(menuItemId, list) }
                .onFailure { _actionMessage.value = "Gagal menyimpan resep: ${it.message}" }
        }
    }

    fun saveIngredient(
        name: String,
        unit: String,
        currentStock: Double,
        minStock: Double,
        unitCost: Long
    ) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveIngredient(
                    IngredientEntity(
                        name = clean,
                        unit = unit.trim().ifBlank { "gram" },
                        currentStock = currentStock,
                        minStock = minStock,
                        unitCost = unitCost,
                        avgCostPerUnit = unitCost.toDouble(),
                        lastPurchasePrice = unitCost
                    )
                )
            }.onFailure { _actionMessage.value = "Gagal menyimpan bahan: ${it.message}" }
        }
    }

    fun updateIngredientWithCorrection(updated: IngredientEntity, note: String = "Koreksi stok via edit bahan") {
        if (updated.name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.updateIngredientWithCorrection(updated.copy(name = updated.name.trim()), note)
            }.onFailure { _actionMessage.value = "Gagal memperbarui bahan: ${it.message}" }
        }
    }

    fun adjustIngredientStockDelta(ingredient: IngredientEntity, delta: Double, note: String) {
        if (delta == 0.0) return
        val next = (ingredient.currentStock + delta).coerceAtLeast(0.0)
        val type = if (delta > 0.0) StockMovementType.RESTOK else StockMovementType.KOREKSI
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.adjustStock(ingredient.id, next, note, movementType = type)
            }.onFailure { _actionMessage.value = "Gagal menyesuaikan stok: ${it.message}" }
        }
    }

    fun deleteOrArchiveIngredient(ingredientId: Long, archiveOnly: Boolean, detachFromRecipes: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                if (archiveOnly) {
                    repository.archiveIngredient(ingredientId)
                    _actionMessage.value = "Bahan diarsipkan. Riwayat dan resep tetap aman."
                } else {
                    repository.deleteIngredientSafely(ingredientId, detachFromRecipes)
                    _actionMessage.value = "Bahan dihapus."
                }
            }.onFailure { _actionMessage.value = "Gagal memproses bahan: ${it.message}" }
        }
    }

    fun restockIngredient(
        ingredient: IngredientEntity,
        addedQty: Double,
        purchaseTotal: Long,
        note: String,
        recordAsExpense: Boolean,
        fundSource: String = FundSource.KAS
    ) {
        if (addedQty <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val beforeMenus = menuItems.value.associateBy { it.id }
                val isDefaultCupIng = defaultRecipeItems.value.any { it.ingredientId == ingredient.id && it.isActive }
                val affectedIds = if (isDefaultCupIng) {
                    menuItems.value.map { it.id }
                } else {
                    recipeItems.value
                        .filter { it.ingredientId == ingredient.id }
                        .map { it.menuItemId }
                        .distinct()
                }
                repository.restockIngredient(
                    ingredientId = ingredient.id,
                    addedQty = addedQty,
                    purchaseTotal = purchaseTotal,
                    note = note,
                    recordAsExpense = recordAsExpense,
                    dayKey = Formatters.dayKey(),
                    fundSource = fundSource
                )
                val impacts = affectedIds.mapNotNull { mId ->
                    val oldMenu = beforeMenus[mId] ?: return@mapNotNull null
                    val fresh = repository.database().catalogDao().getMenuItemById(mId) ?: return@mapNotNull null
                    if (fresh.costEstimate != oldMenu.costEstimate) {
                        PriceImpactUi(mId, fresh.name, oldMenu.costEstimate, fresh.costEstimate)
                    } else {
                        null
                    }
                }
                if (impacts.isNotEmpty()) {
                    _priceImpacts.value = impacts
                }
            }.onFailure { _actionMessage.value = "Gagal menyimpan restok: ${it.message}" }
        }
    }

    fun saveCashierSession(dayKey: String, openingCash: Long, note: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveCashierSession(dayKey, openingCash, note)
                _actionMessage.value = "Modal laci berhasil diperbarui."
            }.onFailure { _actionMessage.value = "Gagal menyimpan modal laci: ${it.message}" }
        }
    }

    fun saveCashLedger(type: String, source: String, amount: Long, note: String) {
        if (amount <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveCashLedger(
                    CashLedgerEntity(
                        dayKey = Formatters.dayKey(),
                        type = type,
                        source = FundSource.normalize(source),
                        amount = amount,
                        note = note.trim()
                    )
                )
            }.onFailure { _actionMessage.value = "Gagal mencatat kas: ${it.message}" }
        }
    }

    fun saveBalanceCorrection(source: String, actualBalance: Long, note: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveBalanceCorrection(source, actualBalance, note)
                _actionMessage.value = "Koreksi saldo ${FundSource.label(source)} tersimpan."
                onSaved()
            }.onFailure { _actionMessage.value = it.message ?: "Gagal menyimpan koreksi saldo." }
        }
    }

    fun updateManualCashLedger(id: Long, type: String, source: String, amount: Long, note: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.updateManualCashLedger(id, type, source, amount, note)
                _actionMessage.value = "Mutasi kas diperbarui."
                onSaved()
            }.onFailure { _actionMessage.value = it.message ?: "Gagal memperbarui mutasi." }
        }
    }

    fun deleteManualCashLedger(id: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.deleteManualCashLedger(id)
                _actionMessage.value = "Mutasi kas dihapus."
                onDeleted()
            }.onFailure { _actionMessage.value = it.message ?: "Gagal menghapus mutasi." }
        }
    }

    fun saveExpense(category: String, title: String, amount: Long, source: String, note: String) {
        if (title.isBlank() || amount <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveExpense(
                    ExpenseEntity(
                        dayKey = Formatters.dayKey(),
                        category = category.trim().ifBlank { "Operasional" },
                        title = title.trim(),
                        source = FundSource.normalize(source),
                        amount = amount,
                        note = note.trim()
                    )
                )
            }.onFailure { _actionMessage.value = "Gagal menyimpan pengeluaran: ${it.message}" }
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.deleteExpense(id) }
                .onFailure { _actionMessage.value = "Gagal menghapus pengeluaran: ${it.message}" }
        }
    }

    fun savePromo(promo: PromoEntity) {
        if (promo.name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.savePromo(promo) }
                .onFailure { _actionMessage.value = "Gagal menyimpan promo: ${it.message}" }
        }
    }

    fun togglePromo(promo: PromoEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.updatePromo(promo.copy(isActive = !promo.isActive)) }
                .onFailure { _actionMessage.value = "Gagal memperbarui promo: ${it.message}" }
        }
    }

    fun deletePromo(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.deletePromo(id) }
                .onFailure { _actionMessage.value = "Gagal menghapus promo: ${it.message}" }
        }
    }

    fun saveEmployee(employee: EmployeeEntity) {
        if (employee.name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.saveEmployee(employee) }
                .onFailure { _actionMessage.value = "Gagal menyimpan karyawan: ${it.message}" }
        }
    }

    fun updateEmployee(employee: EmployeeEntity, onSaved: (() -> Unit)? = null) {
        if (employee.name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.updateEmployee(employee.copy(name = employee.name.trim())) }
                .onSuccess {
                    _actionMessage.value = "Data karyawan diperbarui."
                    withContext(Dispatchers.Main) { onSaved?.invoke() }
                }
                .onFailure { _actionMessage.value = "Gagal memperbarui karyawan: ${it.message}" }
        }
    }

    fun setEmployeeActive(employeeId: Long, isActive: Boolean, onDone: (() -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.setEmployeeActive(employeeId, isActive) }
                .onSuccess {
                    _actionMessage.value = if (isActive) "Karyawan diaktifkan kembali." else "Karyawan diarsipkan."
                    withContext(Dispatchers.Main) { onDone?.invoke() }
                }
                .onFailure { _actionMessage.value = "Gagal mengubah status karyawan: ${it.message}" }
        }
    }

    fun findEmployeeIdForPayroll(payrollId: Long, onResult: (Long?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val empId = runCatching { repository.getPayrollRecordById(payrollId)?.employeeId }.getOrNull()
            withContext(Dispatchers.Main) { onResult(empId) }
        }
    }

    fun checkHasLinkedLedger(payrollId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val exists = runCatching { repository.getCashLedgerByPayrollId(payrollId) != null }.getOrDefault(false)
            withContext(Dispatchers.Main) { onResult(exists) }
        }
    }

    fun savePayrollWithLedger(
        record: PayrollRecordEntity,
        allowNegativeBalance: Boolean,
        onSuccess: ((Long) -> Unit)? = null,
        onInsufficientBalance: ((InsufficientBalanceException) -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.savePayrollWithLedger(record, allowNegativeBalance)
            }.onSuccess { savedId ->
                _actionMessage.value = if (PayrollStatus.isPaid(record.status)) {
                    "Pembayaran gaji ${record.employeeName} tersimpan."
                } else {
                    "Gaji ${record.employeeName} disimpan (Ditahan)."
                }
                withContext(Dispatchers.Main) { onSuccess?.invoke(savedId) }
            }.onFailure { err ->
                if (err is InsufficientBalanceException) {
                    withContext(Dispatchers.Main) { onInsufficientBalance?.invoke(err) }
                } else {
                    val msg = err.message ?: "Gagal menyimpan riwayat gaji."
                    _actionMessage.value = msg
                    withContext(Dispatchers.Main) { onError?.invoke(msg) }
                }
            }
        }
    }

    fun payHeldPayroll(
        recordId: Long,
        fundSource: String,
        allowNegativeBalance: Boolean,
        onSuccess: (() -> Unit)? = null,
        onInsufficientBalance: ((InsufficientBalanceException) -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.payHeldPayroll(recordId, fundSource, allowNegativeBalance)
            }.onSuccess {
                _actionMessage.value = "Gaji dibayar dari ${FundSource.label(fundSource)}."
                withContext(Dispatchers.Main) { onSuccess?.invoke() }
            }.onFailure { err ->
                if (err is InsufficientBalanceException) {
                    withContext(Dispatchers.Main) { onInsufficientBalance?.invoke(err) }
                } else {
                    val msg = err.message ?: "Gagal membayar gaji."
                    _actionMessage.value = msg
                    withContext(Dispatchers.Main) { onError?.invoke(msg) }
                }
            }
        }
    }

    fun updatePayrollWithLedger(
        record: PayrollRecordEntity,
        allowNegativeBalance: Boolean,
        onSuccess: (() -> Unit)? = null,
        onInsufficientBalance: ((InsufficientBalanceException) -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.updatePayrollWithLedger(record, allowNegativeBalance)
            }.onSuccess {
                _actionMessage.value = "Riwayat gaji diperbarui."
                withContext(Dispatchers.Main) { onSuccess?.invoke() }
            }.onFailure { err ->
                if (err is InsufficientBalanceException) {
                    withContext(Dispatchers.Main) { onInsufficientBalance?.invoke(err) }
                } else {
                    val msg = err.message ?: "Gagal memperbarui riwayat gaji."
                    _actionMessage.value = msg
                    withContext(Dispatchers.Main) { onError?.invoke(msg) }
                }
            }
        }
    }

    fun cancelPayrollRecord(
        recordId: Long,
        onSuccess: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.cancelPayrollRecord(recordId) }
                .onSuccess { refunded ->
                    _actionMessage.value = if (refunded) {
                        "Gaji dibatalkan & saldo kas dikembalikan."
                    } else {
                        "Gaji dibatalkan (tidak ada entri kas tertaut)."
                    }
                    withContext(Dispatchers.Main) { onSuccess?.invoke(refunded) }
                }
                .onFailure { _actionMessage.value = "Gagal membatalkan gaji: ${it.message}" }
        }
    }

    fun deletePayrollRecordSafely(
        recordId: Long,
        onSuccess: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.deletePayrollRecordSafely(recordId) }
                .onSuccess { refunded ->
                    _actionMessage.value = if (refunded) {
                        "Riwayat gaji dihapus & entri kas tertaut dihapus."
                    } else {
                        "Riwayat gaji dihapus."
                    }
                    withContext(Dispatchers.Main) { onSuccess?.invoke(refunded) }
                }
                .onFailure { _actionMessage.value = "Gagal menghapus riwayat gaji: ${it.message}" }
        }
    }

    fun savePayrollPayment(
        emp: EmployeeEntity,
        state: PayrollDetailState,
        kasbon: Long,
        fundSource: String = FundSource.KAS
    ) {
        val comp = state.computation ?: return
        val netPay = (comp.totalPay - kasbon.coerceAtLeast(0L)).coerceAtLeast(0L)
        savePayrollWithLedger(
            record = PayrollRecordEntity(
                employeeId = emp.id,
                employeeName = emp.name,
                periodLabel = state.periodLabel,
                startMillis = state.startMillis,
                endMillis = state.endMillis,
                revenueBase = comp.revenueBase,
                profitBase = comp.profitBase,
                basePay = comp.basePay,
                commissionPay = comp.commissionPay,
                bonusPay = comp.bonusPay,
                kasbonDeduction = kasbon.coerceAtLeast(0L),
                totalPay = netPay,
                fundSource = FundSource.normalize(fundSource),
                status = PayrollStatus.DIBAYAR
            ),
            allowNegativeBalance = true
        )
    }

    fun saveDailyCloseIdempotent(entry: DailyCloseEntity, onSaved: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveDailyCloseIdempotent(entry)
                onSaved()
            }.onFailure { _actionMessage.value = "Gagal menyimpan tutup kasir: ${it.message}" }
        }
    }

    class Factory(private val repository: PosRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ManageViewModel(repository) as T
        }
    }
}
