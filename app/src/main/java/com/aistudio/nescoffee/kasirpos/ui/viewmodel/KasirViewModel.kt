package com.aistudio.nescoffee.kasirpos.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashierSessionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CategoryEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DailyCloseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DefaultRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.IngredientEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuDefaultRecipeExclusionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuPromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.MenuRecipeItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderStatus
import com.aistudio.nescoffee.kasirpos.data.db.entity.PaymentMethod
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoType
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import com.aistudio.nescoffee.kasirpos.data.repository.PosRepository
import com.aistudio.nescoffee.kasirpos.domain.CartLineForPromo
import com.aistudio.nescoffee.kasirpos.domain.EffectiveRecipeCalculator
import com.aistudio.nescoffee.kasirpos.domain.PromoEngine
import com.aistudio.nescoffee.kasirpos.ui.model.CartItemUi
import com.aistudio.nescoffee.kasirpos.ui.model.CartSummaryUi
import com.aistudio.nescoffee.kasirpos.ui.model.CompletedOrderReceiptUi
import com.aistudio.nescoffee.kasirpos.ui.model.EditingOrderState
import com.aistudio.nescoffee.kasirpos.ui.model.OrderWithItemsUi
import com.aistudio.nescoffee.kasirpos.ui.model.PromoFreeEntitlementUi
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class KasirViewModel(
    private val repository: PosRepository
) : ViewModel() {

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val menuItems: StateFlow<List<MenuItemEntity>> = repository.activeMenuItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val variantGroups: StateFlow<List<VariantGroupEntity>> = repository.allVariantGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val variantOptions: StateFlow<List<VariantOptionEntity>> = repository.allVariantOptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val promoGroups: StateFlow<List<PromoGroupEntity>> = repository.promoGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val menuPromoGroups: StateFlow<List<MenuPromoGroupEntity>> = repository.allMenuPromoGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activePromos: StateFlow<List<PromoEntity>> = repository.activePromos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ingredients: StateFlow<List<IngredientEntity>> = repository.ingredients
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recipeItems: StateFlow<List<MenuRecipeItemEntity>> = repository.allRecipeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val defaultRecipeItems: StateFlow<List<DefaultRecipeItemEntity>> = repository.defaultRecipeItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val menuDefaultRecipeExclusions: StateFlow<List<MenuDefaultRecipeExclusionEntity>> = repository.allMenuDefaultRecipeExclusions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dailyCloses: StateFlow<List<DailyCloseEntity>> = repository.dailyCloses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todaySession: StateFlow<CashierSessionEntity?> = repository
        .observeCashierSessionForDay(Formatters.dayKey())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _editingOrderState = MutableStateFlow<EditingOrderState?>(null)
    val editingOrderState: StateFlow<EditingOrderState?> = _editingOrderState.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<Long?>(null)
    val selectedCategoryId: StateFlow<Long?> = _selectedCategoryId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItemUi>>(emptyList())

    private val _customerName = MutableStateFlow("")
    val customerName: StateFlow<String> = _customerName.asStateFlow()

    private val _orderNote = MutableStateFlow("")
    val orderNote: StateFlow<String> = _orderNote.asStateFlow()

    private val _lastReceipt = MutableStateFlow<CompletedOrderReceiptUi?>(null)
    val lastReceipt: StateFlow<CompletedOrderReceiptUi?> = _lastReceipt.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _noticeMessage = MutableStateFlow<String?>(null)
    val noticeMessage: StateFlow<String?> = _noticeMessage.asStateFlow()

    private val _lastUndoOrder = MutableStateFlow<Pair<Long, String>?>(null)
    val lastUndoOrder: StateFlow<Pair<Long, String>?> = _lastUndoOrder.asStateFlow()

    val filteredMenus: StateFlow<List<MenuItemEntity>> = combine(
        menuItems,
        _selectedCategoryId,
        _searchQuery
    ) { items, catId, query ->
        val trimmed = query.trim().lowercase()
        items.filter { item ->
            val catOk = catId == null || item.categoryId == catId
            val searchOk = trimmed.isEmpty() ||
                item.name.lowercase().contains(trimmed) ||
                item.description.lowercase().contains(trimmed)
            catOk && searchOk
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private data class RecipeContextSnapshot(
        val menusById: Map<Long, MenuItemEntity>,
        val defaults: List<DefaultRecipeItemEntity>,
        val exclusionsByMenu: Map<Long, Set<Long>>,
        val recipesByMenu: Map<Long, List<MenuRecipeItemEntity>>,
        val groupsById: Map<Long, VariantGroupEntity>,
        val optionsById: Map<Long, VariantOptionEntity>,
        val ingredientsById: Map<Long, IngredientEntity>
    )

    private val recipeContext: StateFlow<RecipeContextSnapshot> = combine(
        combine(menuItems, defaultRecipeItems, menuDefaultRecipeExclusions, recipeItems) { menus, defs, excls, recs ->
            Pair(menus to defs, excls to recs)
        },
        combine(variantGroups, variantOptions, ingredients) { groups, opts, ings ->
            Triple(groups, opts, ings)
        }
    ) { (menusAndDefs, exclsAndRecs), (groups, opts, ings) ->
        RecipeContextSnapshot(
            menusById = menusAndDefs.first.associateBy { it.id },
            defaults = menusAndDefs.second,
            exclusionsByMenu = exclsAndRecs.first
                .groupBy({ it.menuItemId }, { it.defaultRecipeItemId })
                .mapValues { it.value.toSet() },
            recipesByMenu = exclsAndRecs.second.groupBy { it.menuItemId },
            groupsById = groups.associateBy { it.id },
            optionsById = opts.associateBy { it.id },
            ingredientsById = ings.associateBy { it.id }
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            RecipeContextSnapshot(
                menusById = emptyMap(),
                defaults = emptyList(),
                exclusionsByMenu = emptyMap(),
                recipesByMenu = emptyList<MenuRecipeItemEntity>().groupBy { it.menuItemId },
                groupsById = emptyMap(),
                optionsById = emptyMap(),
                ingredientsById = emptyMap()
            )
        )

    val cartSummary: StateFlow<CartSummaryUi> = combine(
        _cartItems,
        activePromos,
        menuPromoGroups,
        recipeContext
    ) { rawItems, promos, crossRefs, rCtx ->
        val items = rawItems.map { ci ->
            if (ci.isPromoFree) {
                if (ci.unitHpp == 0L) ci else ci.copy(unitHpp = 0L)
            } else if (ci.menuItemId > 0L) {
                val selectedOpts = ci.variantOptionIdsCsv
                    .split(',')
                    .mapNotNull { it.trim().toLongOrNull() }
                    .mapNotNull { rCtx.optionsById[it] }
                val freshHpp = EffectiveRecipeCalculator.resolveUnitHpp(
                    menuCostEstimate = rCtx.menusById[ci.menuItemId]?.costEstimate ?: ci.unitHpp,
                    defaultRecipeItems = rCtx.defaults,
                    excludedDefaultRecipeIds = rCtx.exclusionsByMenu[ci.menuItemId].orEmpty(),
                    menuRecipes = rCtx.recipesByMenu[ci.menuItemId].orEmpty(),
                    selectedOptions = selectedOpts,
                    variantGroupsById = rCtx.groupsById,
                    ingredientsById = rCtx.ingredientsById,
                    isPromoFree = false
                )
                if (freshHpp == ci.unitHpp) ci else ci.copy(unitHpp = freshHpp)
            } else {
                ci
            }
        }
        val groupMap = crossRefs.groupBy({ it.menuItemId }, { it.promoGroupId })
            .mapValues { it.value.toSet() }
        val paidItems = items.filterNot { it.isPromoFree }
        val subtotal = paidItems.sumOf { it.lineTotal }
        val promoResult = PromoEngine.evaluateBestPromo(
            lines = items.map {
                CartLineForPromo(
                    menuItemId = it.menuItemId,
                    categoryId = it.categoryId,
                    unitPrice = it.unitPrice,
                    quantity = it.quantity,
                    isPromoFree = it.isPromoFree
                )
            },
            promos = promos,
            menuPromoGroups = groupMap
        )
        val entitlementsUi = promoResult.entitlements.map { ent ->
            val used = items.filter { it.isPromoFree && it.promoId == ent.promoId }.sumOf { it.quantity }
            PromoFreeEntitlementUi(
                promoId = ent.promoId,
                promoName = ent.promoName,
                freeGroupId = ent.freeGroupId,
                earnedQty = ent.earnedFreeQty,
                usedQty = used
            )
        }
        CartSummaryUi(
            items = items,
            subtotal = subtotal,
            discountAmount = promoResult.discountAmount,
            promoId = promoResult.promo?.id,
            promoName = promoResult.label,
            total = (subtotal - promoResult.discountAmount).coerceAtLeast(0L),
            totalCups = items.sumOf { it.quantity },
            totalHpp = paidItems.sumOf { it.lineHpp },
            freeItemEntitlements = entitlementsUi
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CartSummaryUi())

    val ordersWithItems: StateFlow<List<OrderWithItemsUi>> = combine(
        repository.allOrders,
        repository.allOrderItems
    ) { orders, items ->
        val grouped = items.groupBy { it.orderId }
        orders.map { order -> OrderWithItemsUi(order, grouped[order.id].orEmpty()) }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun selectCategory(categoryId: Long?) { _selectedCategoryId.value = categoryId }
    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun updateCustomerName(name: String) { _customerName.value = name }
    fun updateOrderNote(note: String) { _orderNote.value = note }
    fun clearError() { _errorMessage.value = null }
    fun clearNotice() { _noticeMessage.value = null }
    fun dismissReceipt() { _lastReceipt.value = null }
    fun clearUndo() { _lastUndoOrder.value = null }

    fun saveCashierSession(openingCash: Long, note: String = "") {
        val dayKey = Formatters.dayKey()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.saveCashierSession(dayKey, openingCash, note)
                _noticeMessage.value = "Modal laci hari ini tersimpan."
            }.onFailure { err ->
                _errorMessage.value = "Gagal menyimpan modal laci: ${err.message ?: "kesalahan sistem"}"
            }
        }
    }

    fun computeUnitHppFor(
        menuId: Long,
        selectedOptions: List<VariantOptionEntity>,
        isPromoFree: Boolean = false
    ): Long {
        val rCtx = recipeContext.value
        val menuCost = rCtx.menusById[menuId]?.costEstimate
            ?: menuItems.value.firstOrNull { it.id == menuId }?.costEstimate
            ?: 0L
        return EffectiveRecipeCalculator.resolveUnitHpp(
            menuCostEstimate = menuCost,
            defaultRecipeItems = rCtx.defaults.ifEmpty { defaultRecipeItems.value },
            excludedDefaultRecipeIds = rCtx.exclusionsByMenu[menuId]
                ?: menuDefaultRecipeExclusions.value
                    .filter { it.menuItemId == menuId }
                    .map { it.defaultRecipeItemId }
                    .toSet(),
            menuRecipes = rCtx.recipesByMenu[menuId]
                ?: recipeItems.value.filter { it.menuItemId == menuId },
            selectedOptions = selectedOptions,
            variantGroupsById = rCtx.groupsById.ifEmpty { variantGroups.value.associateBy { it.id } },
            ingredientsById = rCtx.ingredientsById.ifEmpty { ingredients.value.associateBy { it.id } },
            isPromoFree = isPromoFree
        )
    }

    fun startEditingOrder(orderWithItems: OrderWithItemsUi) {
        val order = orderWithItems.order
        val isClosed = dailyCloses.value.any { it.dayKey == order.dayKey }
        _editingOrderState.value = EditingOrderState(originalOrder = order, isDayClosed = isClosed)
        _customerName.value = order.customerName
        _orderNote.value = order.note
        _cartItems.value = orderWithItems.items.mapIndexed { idx, item ->
            val key = if (item.isPromoFree) {
                "${item.menuItemId ?: 0}:${item.variantOptionIdsCsv}:edit_free_${idx}"
            } else {
                "${item.menuItemId ?: 0}:${item.variantOptionIdsCsv}:${item.note}:paid"
            }
            CartItemUi(
                cartKey = key,
                menuItemId = item.menuItemId ?: 0L,
                categoryId = menuItems.value.firstOrNull { it.id == item.menuItemId }?.categoryId,
                name = item.itemName,
                variantSummary = item.variantSummary,
                variantOptionIdsCsv = item.variantOptionIdsCsv,
                unitPrice = item.unitPrice,
                unitHpp = item.unitHpp,
                quantity = item.quantity,
                note = item.note,
                isPromoFree = item.isPromoFree,
                promoId = if (item.isPromoFree) order.promoId else null
            )
        }
        _noticeMessage.value = "Mengedit pesanan #${order.queueNumber}."
    }

    fun cancelEditingOrder() {
        _editingOrderState.value = null
        clearCart()
    }

    fun addToCart(
        menu: MenuItemEntity,
        selectedOptions: List<VariantOptionEntity> = emptyList(),
        note: String = ""
    ) {
        val optionIds = selectedOptions.map { it.id }.sorted()
        val csv = optionIds.joinToString(",")
        val cleanNote = note.trim()
        val key = "${menu.id}:$csv:$cleanNote:paid"
        val unitPrice = (menu.price + selectedOptions.sumOf { it.priceDelta }).coerceAtLeast(0L)
        val unitHpp = computeUnitHppFor(menu.id, selectedOptions)
        val variantSummary = selectedOptions.joinToString(", ") { it.name }

        val current = _cartItems.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.cartKey == key }
        if (existingIdx >= 0) {
            val prev = current[existingIdx]
            current[existingIdx] = prev.copy(
                quantity = prev.quantity + 1,
                unitPrice = unitPrice,
                unitHpp = unitHpp,
                variantSummary = variantSummary
            )
        } else {
            current.add(
                CartItemUi(
                    cartKey = key,
                    menuItemId = menu.id,
                    categoryId = menu.categoryId,
                    name = menu.name,
                    variantSummary = variantSummary,
                    variantOptionIdsCsv = csv,
                    unitPrice = unitPrice,
                    unitHpp = unitHpp,
                    quantity = 1,
                    note = cleanNote,
                    isPromoFree = false,
                    promoId = null
                )
            )
        }
        _cartItems.value = trimExcessPromoFreeItems(current)
    }

    fun addPromoFreeItem(
        promoId: Long,
        menu: MenuItemEntity,
        standardOptions: List<VariantOptionEntity> = emptyList()
    ) {
        val currentEnt = cartSummary.value.freeItemEntitlements.firstOrNull { it.promoId == promoId }
        if (currentEnt == null || currentEnt.remainingQty <= 0) {
            _errorMessage.value = "Kuota item gratis promo ini sudah habis."
            return
        }
        val filteredOptions = standardOptions.filter { it.priceDelta == 0L }
        val optionIds = filteredOptions.map { it.id }.sorted()
        val csv = optionIds.joinToString(",")
        val variantSummary = filteredOptions.joinToString(", ") { it.name }
        val key = "${menu.id}:$csv:promo_$promoId:free"

        val current = _cartItems.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.cartKey == key }
        if (existingIdx >= 0) {
            val prev = current[existingIdx]
            current[existingIdx] = prev.copy(quantity = prev.quantity + 1)
        } else {
            current.add(
                CartItemUi(
                    cartKey = key,
                    menuItemId = menu.id,
                    categoryId = menu.categoryId,
                    name = menu.name,
                    variantSummary = variantSummary,
                    variantOptionIdsCsv = csv,
                    unitPrice = 0L,
                    unitHpp = 0L,
                    quantity = 1,
                    note = "",
                    isPromoFree = true,
                    promoId = promoId
                )
            )
        }
        _cartItems.value = current
    }

    fun incrementCartItem(cartKey: String) {
        val target = _cartItems.value.firstOrNull { it.cartKey == cartKey } ?: return
        if (target.isPromoFree) {
            val ent = cartSummary.value.freeItemEntitlements.firstOrNull { it.promoId == target.promoId }
            if (ent == null || ent.remainingQty <= 0) {
                _errorMessage.value = "Kuota item gratis promo sudah maksimal."
                return
            }
        }
        val updated = _cartItems.value.map {
            if (it.cartKey == cartKey) it.copy(quantity = it.quantity + 1) else it
        }
        _cartItems.value = trimExcessPromoFreeItems(updated)
    }

    fun decrementCartItem(cartKey: String) {
        val updated = _cartItems.value.mapNotNull {
            if (it.cartKey != cartKey) it
            else if (it.quantity <= 1) null
            else it.copy(quantity = it.quantity - 1)
        }
        _cartItems.value = trimExcessPromoFreeItems(updated)
    }

    private fun trimExcessPromoFreeItems(items: List<CartItemUi>): List<CartItemUi> {
        val hasFree = items.any { it.isPromoFree }
        if (!hasFree) return items
        val groupMap = menuPromoGroups.value.groupBy({ it.menuItemId }, { it.promoGroupId })
            .mapValues { it.value.toSet() }
        val result = PromoEngine.evaluateBestPromo(
            lines = items.map {
                CartLineForPromo(it.menuItemId, it.categoryId, it.unitPrice, it.quantity, it.isPromoFree)
            },
            promos = activePromos.value.filter { it.type == PromoType.BUY_X_GET_Y },
            menuPromoGroups = groupMap
        )
        val allowedByPromo = result.entitlements.associate { it.promoId to it.earnedFreeQty }.toMutableMap()
        var trimmedCount = 0
        val out = mutableListOf<CartItemUi>()
        for (item in items) {
            if (!item.isPromoFree) {
                out.add(item)
            } else {
                val pId = item.promoId ?: continue
                val remaining = allowedByPromo[pId] ?: 0
                when {
                    remaining <= 0 -> trimmedCount += item.quantity
                    item.quantity <= remaining -> {
                        allowedByPromo[pId] = remaining - item.quantity
                        out.add(item)
                    }
                    else -> {
                        trimmedCount += (item.quantity - remaining)
                        allowedByPromo[pId] = 0
                        out.add(item.copy(quantity = remaining))
                    }
                }
            }
        }
        if (trimmedCount > 0) {
            _noticeMessage.value = "$trimmedCount item gratis promo disesuaikan karena jumlah beli berkurang."
        }
        return out
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _customerName.value = ""
        _orderNote.value = ""
    }

    fun checkout(
        paymentMethod: String,
        paidAmount: Long,
        deductStock: Boolean,
        cashSplitAmount: Long = 0L,
        qrisSplitAmount: Long = 0L,
        cashTenderedAmount: Long = 0L,
        onCompleted: () -> Unit
    ) {
        val summary = cartSummary.value
        if (summary.items.isEmpty()) {
            _errorMessage.value = "Keranjang masih kosong. Pilih menu terlebih dahulu."
            return
        }
        val finalCashPaid: Long
        val finalQrisPaid: Long
        val actualPaidTotal: Long
        val change: Long

        when (paymentMethod) {
            PaymentMethod.QRIS -> {
                finalCashPaid = 0L
                finalQrisPaid = summary.total
                actualPaidTotal = summary.total
                change = 0L
            }
            PaymentMethod.SPLIT -> {
                if (cashSplitAmount <= 0L || qrisSplitAmount <= 0L) {
                    _errorMessage.value = "Nominal Tunai dan QRIS pada Split wajib lebih dari Rp 0."
                    return
                }
                if (cashSplitAmount + qrisSplitAmount != summary.total) {
                    _errorMessage.value = "Jumlah Tunai + QRIS harus sama dengan total tagihan."
                    return
                }
                val tendered = if (cashTenderedAmount > 0L) cashTenderedAmount else cashSplitAmount
                if (tendered < cashSplitAmount) {
                    _errorMessage.value = "Uang tunai yang diterima kurang dari porsi Tunai."
                    return
                }
                finalCashPaid = cashSplitAmount
                finalQrisPaid = qrisSplitAmount
                actualPaidTotal = tendered + qrisSplitAmount
                change = (tendered - cashSplitAmount).coerceAtLeast(0L)
            }
            else -> {
                if (paidAmount < summary.total) {
                    _errorMessage.value = "Nominal bayar kurang dari total tagihan."
                    return
                }
                finalCashPaid = summary.total
                finalQrisPaid = 0L
                actualPaidTotal = paidAmount
                change = (paidAmount - summary.total).coerceAtLeast(0L)
            }
        }
        val editState = _editingOrderState.value
        val dayKey = editState?.originalOrder?.dayKey ?: Formatters.dayKey()

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val orderItems = summary.items.map {
                    OrderItemEntity(
                        orderId = editState?.originalOrder?.id ?: 0L,
                        menuItemId = it.menuItemId.takeIf { id -> id > 0L },
                        itemName = it.name,
                        variantSummary = it.variantSummary,
                        unitPrice = it.unitPrice,
                        unitHpp = it.unitHpp,
                        quantity = it.quantity,
                        lineTotal = it.lineTotal,
                        lineHpp = it.lineHpp,
                        note = it.note,
                        variantOptionIdsCsv = it.variantOptionIdsCsv,
                        isPromoFree = it.isPromoFree
                    )
                }
                if (editState != null) {
                    val updatedOrder = editState.originalOrder.copy(
                        paymentMethod = paymentMethod,
                        subtotal = summary.subtotal,
                        discountAmount = summary.discountAmount,
                        promoId = summary.promoId,
                        promoName = summary.promoName.ifBlank { null },
                        total = summary.total,
                        paidAmount = actualPaidTotal,
                        changeAmount = change,
                        cashPaidAmount = finalCashPaid,
                        qrisPaidAmount = finalQrisPaid,
                        hppTotal = summary.totalHpp,
                        cupCount = summary.totalCups,
                        customerName = _customerName.value.trim(),
                        note = _orderNote.value.trim()
                    )
                    val savedOrder = repository.updatePaidOrExistingOrder(
                        orderId = editState.originalOrder.id,
                        updatedOrder = updatedOrder,
                        updatedItems = orderItems,
                        deductStock = deductStock
                    )
                    val savedItems = repository.getOrderItemsForOrder(savedOrder.id)
                    _editingOrderState.value = null
                    _lastReceipt.value = CompletedOrderReceiptUi(savedOrder, savedItems)
                    _noticeMessage.value = if (editState.isDayClosed) {
                        "Perubahan pesanan #${savedOrder.queueNumber} tersimpan. Perbarui Tutup Kasir hari ${savedOrder.dayKey}."
                    } else {
                        "Perubahan pesanan #${savedOrder.queueNumber} tersimpan."
                    }
                    clearCart()
                    onCompleted()
                } else {
                    val order = OrderEntity(
                        queueNumber = 0,
                        dayKey = dayKey,
                        status = OrderStatus.DIPROSES,
                        paymentMethod = paymentMethod,
                        subtotal = summary.subtotal,
                        discountAmount = summary.discountAmount,
                        promoId = summary.promoId,
                        promoName = summary.promoName.ifBlank { null },
                        total = summary.total,
                        paidAmount = actualPaidTotal,
                        changeAmount = change,
                        cashPaidAmount = finalCashPaid,
                        qrisPaidAmount = finalQrisPaid,
                        hppTotal = summary.totalHpp,
                        cupCount = summary.totalCups,
                        customerName = _customerName.value.trim(),
                        note = _orderNote.value.trim()
                    )
                    val newId = repository.createOrder(order, orderItems, deductStock = deductStock)
                    val savedOrder = repository.getOrderById(newId) ?: order.copy(id = newId, queueNumber = 1)
                    val savedItems = repository.getOrderItemsForOrder(newId)
                    _lastReceipt.value = CompletedOrderReceiptUi(savedOrder, savedItems)
                    clearCart()
                    onCompleted()
                }
            }.onFailure { err ->
                _errorMessage.value = "Gagal menyimpan pesanan: ${err.message ?: "kesalahan sistem"}"
            }
        }
    }

    fun cancelOrderWithReason(orderId: Long, reason: String, extraNote: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.cancelOrderWithReason(orderId, reason, extraNote)
                _noticeMessage.value = "Pesanan dibatalkan & stok bersih dipulihkan."
            }.onFailure { err ->
                _errorMessage.value = "Gagal membatalkan pesanan: ${err.message ?: "kesalahan sistem"}"
            }
        }
    }

    fun deleteOrderPermanently(orderId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.deleteOrderPermanently(orderId)
                _noticeMessage.value = "Pesanan dihapus permanen & stok bersih dipulihkan."
            }.onFailure { err ->
                _errorMessage.value = "Gagal menghapus pesanan: ${err.message ?: "kesalahan sistem"}"
            }
        }
    }

    fun updateOrderStatus(order: OrderEntity, newStatus: String) {
        val previous = order.status
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.updateOrderStatus(order.id, newStatus)
                _lastUndoOrder.value = order.id to previous
            }.onFailure { err ->
                _errorMessage.value = "Gagal memperbarui status: ${err.message ?: "kesalahan sistem"}"
            }
        }
    }

    fun undoLastOrderStatus() {
        val pair = _lastUndoOrder.value ?: return
        _lastUndoOrder.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                repository.updateOrderStatus(pair.first, pair.second, restoreStockOnCancel = false)
            }.onFailure { err ->
                _errorMessage.value = "Gagal mengembalikan status: ${err.message ?: "kesalahan sistem"}"
            }
        }
    }

    class Factory(private val repository: PosRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KasirViewModel(repository) as T
        }
    }
}
