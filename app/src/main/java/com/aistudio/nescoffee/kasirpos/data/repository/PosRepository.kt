package com.aistudio.nescoffee.kasirpos.data.repository

import androidx.room.withTransaction
import com.aistudio.nescoffee.kasirpos.data.db.NescaffeeDatabase
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerType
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
import com.aistudio.nescoffee.kasirpos.data.db.entity.RecipeOverrideMode
import com.aistudio.nescoffee.kasirpos.data.db.entity.StockMovementEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.StockMovementType
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantGroupEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VariantOptionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoiceClipEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.VoicePackEntity
import com.aistudio.nescoffee.kasirpos.domain.CashBalanceCalculator
import com.aistudio.nescoffee.kasirpos.domain.EffectiveRecipeCalculator
import com.aistudio.nescoffee.kasirpos.domain.PayrollCalculator
import com.aistudio.nescoffee.kasirpos.domain.PayrollLedgerSyncAction
import com.aistudio.nescoffee.kasirpos.ui.model.MenuRecipeDraft
import com.aistudio.nescoffee.kasirpos.ui.model.MenuVariantGroupDraft
import com.aistudio.nescoffee.kasirpos.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

class InsufficientBalanceException(
    val source: String,
    val currentBalance: Long,
    val requiredAmount: Long
) : IllegalStateException(
    "Saldo ${FundSource.label(source)} kurang (${Formatters.formatRupiah(currentBalance)} < ${Formatters.formatRupiah(requiredAmount)})."
)

class PosRepository(private val db: NescaffeeDatabase) {
    private val catalogDao = db.catalogDao()
    private val salesDao = db.salesDao()
    private val operationsDao = db.operationsDao()
    private val payrollDao = db.payrollDao()
    private val voicePackDao = db.voicePackDao()

    val categories: Flow<List<CategoryEntity>> = catalogDao.observeCategories().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allMenuItems: Flow<List<MenuItemEntity>> = catalogDao.observeAllMenuItems().distinctUntilChanged().flowOn(Dispatchers.Default)
    val activeMenuItems: Flow<List<MenuItemEntity>> = catalogDao.observeActiveMenuItems().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allVariantGroups: Flow<List<VariantGroupEntity>> = catalogDao.observeAllVariantGroups().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allVariantOptions: Flow<List<VariantOptionEntity>> = catalogDao.observeAllVariantOptions().distinctUntilChanged().flowOn(Dispatchers.Default)
    val ingredients: Flow<List<IngredientEntity>> = catalogDao.observeIngredients().distinctUntilChanged().flowOn(Dispatchers.Default)
    val lowStockCount: Flow<Int> = catalogDao.observeLowStockCount().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allRecipeItems: Flow<List<MenuRecipeItemEntity>> = catalogDao.observeAllRecipeItems().distinctUntilChanged().flowOn(Dispatchers.Default)
    val defaultRecipeItems: Flow<List<DefaultRecipeItemEntity>> = catalogDao.observeDefaultRecipeItems().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allMenuDefaultRecipeExclusions: Flow<List<MenuDefaultRecipeExclusionEntity>> = catalogDao.observeAllMenuDefaultRecipeExclusions().distinctUntilChanged().flowOn(Dispatchers.Default)
    val promoGroups: Flow<List<PromoGroupEntity>> = catalogDao.observePromoGroups().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allMenuPromoGroups: Flow<List<MenuPromoGroupEntity>> = catalogDao.observeAllMenuPromoGroups().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allOrders: Flow<List<OrderEntity>> = salesDao.observeAllOrders().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allOrderItems: Flow<List<OrderItemEntity>> = salesDao.observeAllOrderItems().distinctUntilChanged().flowOn(Dispatchers.Default)
    val recentStockMovements: Flow<List<StockMovementEntity>> = salesDao.observeRecentStockMovements().distinctUntilChanged().flowOn(Dispatchers.Default)
    val cashLedger: Flow<List<CashLedgerEntity>> = operationsDao.observeCashLedger().distinctUntilChanged().flowOn(Dispatchers.Default)
    val cashierSessions: Flow<List<CashierSessionEntity>> = operationsDao.observeCashierSessions().distinctUntilChanged().flowOn(Dispatchers.Default)
    val expenses: Flow<List<ExpenseEntity>> = operationsDao.observeExpenses().distinctUntilChanged().flowOn(Dispatchers.Default)
    val dailyCloses: Flow<List<DailyCloseEntity>> = operationsDao.observeDailyCloses().distinctUntilChanged().flowOn(Dispatchers.Default)
    val promos: Flow<List<PromoEntity>> = operationsDao.observePromos().distinctUntilChanged().flowOn(Dispatchers.Default)
    val activePromos: Flow<List<PromoEntity>> = operationsDao.observeActivePromos().distinctUntilChanged().flowOn(Dispatchers.Default)
    val employees: Flow<List<EmployeeEntity>> = payrollDao.observeEmployees().distinctUntilChanged().flowOn(Dispatchers.Default)
    val allPayrollRecords: Flow<List<PayrollRecordEntity>> = payrollDao.observeAllPayrollRecords().distinctUntilChanged().flowOn(Dispatchers.Default)
    val voicePacks: Flow<List<VoicePackEntity>> = voicePackDao.observeVoicePacks().distinctUntilChanged().flowOn(Dispatchers.Default)

    fun observeCashierSessionForDay(dayKey: String): Flow<CashierSessionEntity?> =
        operationsDao.observeCashierSessionForDay(dayKey).distinctUntilChanged().flowOn(Dispatchers.Default)

    fun observeOrdersInRange(startMillis: Long, endMillis: Long): Flow<List<OrderEntity>> =
        salesDao.observeOrdersInRange(startMillis, endMillis).distinctUntilChanged().flowOn(Dispatchers.Default)

    fun observeExpensesInRange(startMillis: Long, endMillis: Long): Flow<List<ExpenseEntity>> =
        operationsDao.observeExpensesInRange(startMillis, endMillis).distinctUntilChanged().flowOn(Dispatchers.Default)

    fun observeEmployeeById(id: Long): Flow<EmployeeEntity?> =
        payrollDao.observeEmployeeById(id).distinctUntilChanged().flowOn(Dispatchers.Default)

    fun observePayrollForEmployee(employeeId: Long): Flow<List<PayrollRecordEntity>> =
        payrollDao.observePayrollForEmployee(employeeId).distinctUntilChanged().flowOn(Dispatchers.Default)

    fun observeMovementsForIngredient(ingredientId: Long): Flow<List<StockMovementEntity>> =
        salesDao.observeMovementsForIngredient(ingredientId).distinctUntilChanged().flowOn(Dispatchers.Default)

    fun observeClipsForPack(packId: String): Flow<List<VoiceClipEntity>> =
        voicePackDao.observeClipsForPack(packId).distinctUntilChanged().flowOn(Dispatchers.Default)

    suspend fun saveCategory(category: CategoryEntity): Long = catalogDao.upsertCategory(category)
    suspend fun deleteCategory(category: CategoryEntity) = catalogDao.deleteCategory(category)
    suspend fun saveMenuItem(item: MenuItemEntity): Long = catalogDao.upsertMenuItem(item.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteMenuItem(id: Long) = catalogDao.deleteMenuItemById(id)
    suspend fun saveVariantGroup(group: VariantGroupEntity): Long = catalogDao.upsertVariantGroup(group)
    suspend fun deleteVariantGroup(id: Long) = catalogDao.deleteVariantGroupById(id)
    suspend fun saveVariantOption(option: VariantOptionEntity): Long = catalogDao.upsertVariantOption(option)
    suspend fun deleteVariantOption(id: Long) = catalogDao.deleteVariantOptionById(id)
    suspend fun saveIngredient(ingredient: IngredientEntity): Long = catalogDao.upsertIngredient(ingredient.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteIngredient(id: Long) = catalogDao.deleteIngredientById(id)

    suspend fun savePromoGroup(group: PromoGroupEntity): Long = db.withTransaction {
        val clean = group.name.trim()
        require(clean.isNotBlank()) { "Nama grup promo wajib diisi." }
        val existing = catalogDao.getPromoGroupByNameIgnoreCase(clean)
        if (existing != null && existing.id != group.id) {
            error("Nama grup promo \"$clean\" sudah digunakan.")
        }
        catalogDao.upsertPromoGroup(group.copy(name = clean))
    }

    suspend fun renamePromoGroup(id: Long, newName: String) = db.withTransaction {
        val clean = newName.trim()
        require(clean.isNotBlank()) { "Nama grup promo wajib diisi." }
        val existing = catalogDao.getPromoGroupByNameIgnoreCase(clean)
        if (existing != null && existing.id != id) {
            error("Nama grup promo \"$clean\" sudah digunakan.")
        }
        catalogDao.updatePromoGroupName(id, clean)
    }

    suspend fun deletePromoGroupSafely(id: Long): Int = db.withTransaction {
        val affectedPromos = operationsDao.getPromosReferencingGroup(id)
        affectedPromos.forEach { promo ->
            operationsDao.updatePromo(
                promo.copy(
                    buyPromoGroupId = if (promo.buyPromoGroupId == id) null else promo.buyPromoGroupId,
                    freePromoGroupId = if (promo.freePromoGroupId == id) null else promo.freePromoGroupId,
                    isActive = false
                )
            )
        }
        catalogDao.deleteMenuPromoGroupsByGroupId(id)
        catalogDao.deletePromoGroupById(id)
        affectedPromos.size
    }

    suspend fun deletePromoGroup(id: Long) {
        deletePromoGroupSafely(id)
    }

    suspend fun archiveIngredient(id: Long) {
        db.withTransaction {
            val current = catalogDao.getIngredientById(id) ?: return@withTransaction
            catalogDao.updateIngredient(current.copy(isActive = false, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun saveDefaultRecipeItem(ingredientId: Long, quantity: Double, isActive: Boolean = true, id: Long = 0L): Long =
        db.withTransaction {
            require(quantity > 0.0) { "Takaran Default Cup harus lebih dari 0." }
            val existing = catalogDao.getDefaultRecipeItemByIngredient(ingredientId)
            val savedId = catalogDao.upsertDefaultRecipeItem(
                DefaultRecipeItemEntity(
                    id = if (id > 0L) id else existing?.id ?: 0L,
                    ingredientId = ingredientId,
                    quantity = quantity,
                    isActive = isActive,
                    sortOrder = existing?.sortOrder ?: catalogDao.getAllDefaultRecipeItems().size,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
            )
            recalculateAllMenuCostEstimates()
            savedId
        }

    suspend fun toggleDefaultRecipeItemActive(item: DefaultRecipeItemEntity, active: Boolean) =
        db.withTransaction {
            catalogDao.upsertDefaultRecipeItem(item.copy(isActive = active))
            recalculateAllMenuCostEstimates()
        }

    suspend fun deleteDefaultRecipeItem(id: Long) = db.withTransaction {
        catalogDao.deleteExclusionsForDefaultRecipeItem(id)
        catalogDao.deleteDefaultRecipeItemById(id)
        recalculateAllMenuCostEstimates()
    }

    suspend fun deleteIngredientSafely(id: Long, detachFromRecipes: Boolean) {
        db.withTransaction {
            val defaultRef = catalogDao.getDefaultRecipeItemByIngredient(id)
            if (defaultRef != null) {
                if (detachFromRecipes) {
                    catalogDao.deleteExclusionsForDefaultRecipeItem(defaultRef.id)
                    catalogDao.deleteDefaultRecipeItemById(defaultRef.id)
                } else {
                    error("Bahan masih digunakan di Resep Default Cup. Lepas dari Default Cup atau pilih arsipkan.")
                }
            }
            val affectedMenus = catalogDao.getAllRecipeItems()
                .filter { it.ingredientId == id }
                .map { it.menuItemId }
                .distinct()
            if (detachFromRecipes) {
                catalogDao.deleteRecipesForIngredient(id)
                catalogDao.detachIngredientFromVariantOptions(id)
            }
            catalogDao.deleteIngredientById(id)
            if (defaultRef != null) {
                recalculateAllMenuCostEstimates()
            } else {
                affectedMenus.forEach { recalculateMenuCostEstimate(it) }
            }
        }
    }

    suspend fun saveMenuComplete(
        item: MenuItemEntity,
        promoGroupIds: List<Long>,
        variantGroups: List<MenuVariantGroupDraft>,
        recipes: List<MenuRecipeDraft>,
        excludedDefaultRecipeIds: List<Long> = emptyList()
    ): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val menuId = catalogDao.upsertMenuItem(item.copy(updatedAt = now))

        catalogDao.deleteMenuPromoGroupsForMenu(menuId)
        promoGroupIds.distinct().forEach { gid ->
            catalogDao.insertMenuPromoGroup(MenuPromoGroupEntity(menuItemId = menuId, promoGroupId = gid))
        }

        // Hapus grup varian & resep lama lalu simpan ulang secara atomik agar relasi tetap bersih
        catalogDao.deleteRecipesForMenu(menuId)
        catalogDao.deleteVariantGroupsForMenu(menuId)

        val localToSavedOptionId = mutableMapOf<String, Long>()
        val existingToSavedOptionId = mutableMapOf<Long, Long>()

        variantGroups.forEachIndexed { gIdx, gDraft ->
            val groupName = gDraft.name.trim()
            if (groupName.isEmpty()) return@forEachIndexed
            val savedGroupId = catalogDao.upsertVariantGroup(
                VariantGroupEntity(
                    id = 0L,
                    menuItemId = menuId,
                    name = groupName,
                    isRequired = gDraft.isRequired,
                    maxSelect = gDraft.maxSelect.coerceAtLeast(1),
                    sortOrder = gIdx
                )
            )
            gDraft.options.forEachIndexed { oIdx, oDraft ->
                val optName = oDraft.name.trim()
                if (optName.isEmpty()) return@forEachIndexed
                val savedOptId = catalogDao.upsertVariantOption(
                    VariantOptionEntity(
                        id = 0L,
                        groupId = savedGroupId,
                        name = optName,
                        priceDelta = oDraft.priceDelta,
                        costDelta = oDraft.costDelta,
                        ingredientId = oDraft.ingredientId,
                        ingredientQtyDelta = oDraft.ingredientQtyDelta,
                        isDefault = oDraft.isDefault,
                        sortOrder = oIdx
                    )
                )
                localToSavedOptionId[oDraft.localId] = savedOptId
                if (oDraft.existingId > 0L) {
                    existingToSavedOptionId[oDraft.existingId] = savedOptId
                }
            }
        }

        val seenKeys = mutableSetOf<Triple<Long, Long, Long?>>()
        recipes.forEach { rDraft ->
            val mode = RecipeOverrideMode.normalize(rDraft.overrideMode)
            if (rDraft.quantity < 0.0) return@forEach
            if (mode == RecipeOverrideMode.ADD && rDraft.quantity <= 0.0) return@forEach
            val resolvedOptionId = when {
                !rDraft.variantOptionLocalId.isNullOrBlank() -> localToSavedOptionId[rDraft.variantOptionLocalId]
                rDraft.existingVariantOptionId != null -> existingToSavedOptionId[rDraft.existingVariantOptionId]
                else -> null
            }
            val key = Triple(menuId, rDraft.ingredientId, resolvedOptionId)
            if (seenKeys.add(key)) {
                catalogDao.upsertRecipeItem(
                    MenuRecipeItemEntity(
                        id = 0L,
                        menuItemId = menuId,
                        ingredientId = rDraft.ingredientId,
                        variantOptionId = resolvedOptionId,
                        quantity = rDraft.quantity,
                        overrideMode = mode
                    )
                )
            }
        }
        catalogDao.deleteDefaultRecipeExclusionsForMenu(menuId)
        val validDefaultIds = catalogDao.getAllDefaultRecipeItems().map { it.id }.toSet()
        excludedDefaultRecipeIds.distinct().filter { it in validDefaultIds }.forEach { defId ->
            catalogDao.insertMenuDefaultRecipeExclusion(
                MenuDefaultRecipeExclusionEntity(menuItemId = menuId, defaultRecipeItemId = defId)
            )
        }
        recalculateMenuCostEstimate(menuId)
        menuId
    }

    suspend fun replaceRecipesForMenu(menuItemId: Long, recipes: List<MenuRecipeItemEntity>) {
        db.withTransaction {
            catalogDao.deleteRecipesForMenu(menuItemId)
            recipes.forEach { catalogDao.upsertRecipeItem(it.copy(menuItemId = menuItemId)) }
            recalculateMenuCostEstimate(menuItemId)
        }
    }

    suspend fun computeUnitHppFor(
        menuId: Long,
        selectedOptions: List<VariantOptionEntity>,
        isPromoFree: Boolean = false
    ): Long {
        if (isPromoFree) return 0L
        val item = catalogDao.getMenuItemById(menuId)
        val defaults = catalogDao.getAllDefaultRecipeItems()
        val excluded = catalogDao.getExcludedDefaultRecipeIdsForMenu(menuId).toSet()
        val recipes = catalogDao.getRecipesForMenu(menuId)
        val groups = catalogDao.getAllVariantGroups().associateBy { it.id }
        val ingredientsById = catalogDao.getAllIngredients().associateBy { it.id }
        return EffectiveRecipeCalculator.resolveUnitHpp(
            menuCostEstimate = item?.costEstimate ?: 0L,
            defaultRecipeItems = defaults,
            excludedDefaultRecipeIds = excluded,
            menuRecipes = recipes,
            selectedOptions = selectedOptions,
            variantGroupsById = groups,
            ingredientsById = ingredientsById,
            isPromoFree = false
        )
    }

    suspend fun recalculateAllMenuCostEstimates() {
        val menus = catalogDao.getAllMenuItems()
        val defaults = catalogDao.getAllDefaultRecipeItems()
        val allExclusions = catalogDao.getAllMenuDefaultRecipeExclusions()
            .groupBy({ it.menuItemId }, { it.defaultRecipeItemId })
            .mapValues { it.value.toSet() }
        val allRecipes = catalogDao.getAllRecipeItems().groupBy { it.menuItemId }
        val allGroupsList = catalogDao.getAllVariantGroups()
        val groupsByMenu = allGroupsList.groupBy { it.menuItemId }
        val allGroups = allGroupsList.associateBy { it.id }
        val optionsByGroup = catalogDao.getAllVariantOptions().groupBy { it.groupId }
        val ingredientsById = catalogDao.getAllIngredients().associateBy { it.id }
        val now = System.currentTimeMillis()
        menus.forEach { item ->
            val menuGroups = groupsByMenu[item.id].orEmpty()
            val menuOptions = menuGroups.flatMap { grp -> optionsByGroup[grp.id].orEmpty() }
            val defaultOpts = EffectiveRecipeCalculator.defaultOptionsForMenu(menuGroups, menuOptions)
            val calc = EffectiveRecipeCalculator.calculate(
                defaultRecipeItems = defaults,
                excludedDefaultRecipeIds = allExclusions[item.id].orEmpty(),
                menuRecipes = allRecipes[item.id].orEmpty(),
                selectedOptions = defaultOpts,
                variantGroupsById = allGroups,
                ingredientsById = ingredientsById
            )
            if (item.costEstimate != calc.totalHpp) {
                catalogDao.updateMenuItem(item.copy(costEstimate = calc.totalHpp, updatedAt = now))
            }
        }
    }

    suspend fun recalculateMenuCostEstimate(menuItemId: Long) {
        val item = catalogDao.getMenuItemById(menuItemId) ?: return
        val defaults = catalogDao.getAllDefaultRecipeItems()
        val excluded = catalogDao.getExcludedDefaultRecipeIdsForMenu(menuItemId).toSet()
        val recipes = catalogDao.getRecipesForMenu(menuItemId)
        val menuGroups = catalogDao.getAllVariantGroups().filter { it.menuItemId == menuItemId }
        val groupsById = menuGroups.associateBy { it.id }
        val menuGroupIds = groupsById.keys
        val menuOptions = catalogDao.getAllVariantOptions().filter { it.groupId in menuGroupIds }
        val defaultOpts = EffectiveRecipeCalculator.defaultOptionsForMenu(menuGroups, menuOptions)
        val ingredientsById = catalogDao.getAllIngredients().associateBy { it.id }
        val calc = EffectiveRecipeCalculator.calculate(
            defaultRecipeItems = defaults,
            excludedDefaultRecipeIds = excluded,
            menuRecipes = recipes,
            selectedOptions = defaultOpts,
            variantGroupsById = groupsById,
            ingredientsById = ingredientsById
        )
        catalogDao.updateMenuItem(item.copy(costEstimate = calc.totalHpp, updatedAt = System.currentTimeMillis()))
    }

    suspend fun restockIngredient(
        ingredientId: Long,
        addedQty: Double,
        purchaseTotal: Long,
        note: String,
        recordAsExpense: Boolean,
        dayKey: String,
        fundSource: String = FundSource.KAS
    ): IngredientEntity? = db.withTransaction {
        val current = catalogDao.getIngredientById(ingredientId) ?: return@withTransaction null
        val newStock = current.currentStock + addedQty
        val existingVal = current.currentStock.coerceAtLeast(0.0) *
            (if (current.avgCostPerUnit > 0.0) current.avgCostPerUnit else current.unitCost.toDouble())
        val newAvg = if (newStock > 0.0 && purchaseTotal > 0L) (existingVal + purchaseTotal.toDouble()) / newStock else current.avgCostPerUnit
        val newLastPrice = if (addedQty > 0.0 && purchaseTotal > 0L) (purchaseTotal.toDouble() / addedQty).toLong() else current.lastPurchasePrice
        val updated = current.copy(
            currentStock = newStock,
            unitCost = newAvg.toLong().coerceAtLeast(current.unitCost),
            avgCostPerUnit = newAvg,
            lastPurchasePrice = newLastPrice,
            updatedAt = System.currentTimeMillis()
        )
        catalogDao.updateIngredient(updated)
        salesDao.insertStockMovement(
            StockMovementEntity(
                ingredientId = updated.id,
                ingredientName = updated.name,
                type = StockMovementType.RESTOK,
                deltaQty = addedQty,
                stockAfter = newStock,
                purchaseTotal = purchaseTotal,
                unitCostAfter = newAvg,
                note = note
            )
        )
        if (recordAsExpense && purchaseTotal > 0L) {
            operationsDao.upsertExpense(
                ExpenseEntity(
                    dayKey = dayKey,
                    category = "Bahan Baku",
                    title = "Restok ${updated.name}",
                    source = FundSource.normalize(fundSource),
                    amount = purchaseTotal,
                    note = note
                )
            )
        }
        val isDefaultCupIng = catalogDao.getDefaultRecipeItemByIngredient(ingredientId) != null
        if (isDefaultCupIng) {
            recalculateAllMenuCostEstimates()
        } else {
            val allRecipes = catalogDao.getAllRecipeItems()
            val groupsById = catalogDao.getAllVariantGroups().associateBy { it.id }
            val legacyMenus = catalogDao.getAllVariantOptions()
                .filter { it.ingredientId == ingredientId }
                .mapNotNull { groupsById[it.groupId]?.menuItemId }
            (allRecipes.filter { it.ingredientId == ingredientId }.map { it.menuItemId } + legacyMenus)
                .distinct()
                .forEach { recalculateMenuCostEstimate(it) }
        }
        updated
    }

    suspend fun adjustStock(
        ingredientId: Long,
        newStock: Double,
        note: String,
        movementType: String = StockMovementType.KOREKSI
    ) {
        db.withTransaction {
            val current = catalogDao.getIngredientById(ingredientId) ?: return@withTransaction
            val delta = newStock - current.currentStock
            catalogDao.updateIngredient(current.copy(currentStock = newStock, updatedAt = System.currentTimeMillis()))
            salesDao.insertStockMovement(
                StockMovementEntity(
                    ingredientId = current.id,
                    ingredientName = current.name,
                    type = movementType,
                    deltaQty = delta,
                    stockAfter = newStock,
                    note = note
                )
            )
        }
    }

    suspend fun updateIngredientWithCorrection(
        updated: IngredientEntity,
        correctionNote: String = "Koreksi stok via edit bahan"
    ) = db.withTransaction {
        val current = catalogDao.getIngredientById(updated.id)
        val now = System.currentTimeMillis()
        val finalAvg = if (updated.avgCostPerUnit > 0.0) updated.avgCostPerUnit else updated.unitCost.toDouble()
        val toSave = updated.copy(avgCostPerUnit = finalAvg, updatedAt = now)
        catalogDao.upsertIngredient(toSave)
        if (current != null && current.currentStock != updated.currentStock) {
            val delta = updated.currentStock - current.currentStock
            salesDao.insertStockMovement(
                StockMovementEntity(
                    ingredientId = current.id,
                    ingredientName = updated.name,
                    type = StockMovementType.KOREKSI,
                    deltaQty = delta,
                    stockAfter = updated.currentStock,
                    note = correctionNote
                )
            )
        }
        val isDefaultCupIng = catalogDao.getDefaultRecipeItemByIngredient(updated.id) != null
        if (isDefaultCupIng) {
            recalculateAllMenuCostEstimates()
        } else {
            val groupsById = catalogDao.getAllVariantGroups().associateBy { it.id }
            val legacyMenus = catalogDao.getAllVariantOptions()
                .filter { it.ingredientId == updated.id }
                .mapNotNull { groupsById[it.groupId]?.menuItemId }
            val affected = (catalogDao.getAllRecipeItems()
                .filter { it.ingredientId == updated.id }
                .map { it.menuItemId } + legacyMenus)
                .distinct()
            affected.forEach { recalculateMenuCostEstimate(it) }
        }
    }

    private suspend fun resolveOrderItemsWithFreshHpp(
        orderId: Long,
        items: List<OrderItemEntity>,
        resetId: Boolean = false
    ): List<OrderItemEntity> {
        val menusById = catalogDao.getAllMenuItems().associateBy { it.id }
        val defaults = catalogDao.getAllDefaultRecipeItems()
        val exclusionsByMenu = catalogDao.getAllMenuDefaultRecipeExclusions()
            .groupBy({ it.menuItemId }, { it.defaultRecipeItemId })
            .mapValues { it.value.toSet() }
        val recipesByMenu = catalogDao.getAllRecipeItems().groupBy { it.menuItemId }
        val allGroups = catalogDao.getAllVariantGroups().associateBy { it.id }
        val allOptions = catalogDao.getAllVariantOptions().associateBy { it.id }
        val ingredientsById = catalogDao.getAllIngredients().associateBy { it.id }

        return items.map { item ->
            val baseItem = if (resetId) item.copy(id = 0L, orderId = orderId) else item.copy(orderId = orderId)
            if (baseItem.isPromoFree) {
                baseItem.copy(unitPrice = 0L, unitHpp = 0L, lineTotal = 0L, lineHpp = 0L)
            } else {
                val menuId = baseItem.menuItemId
                if (menuId == null) {
                    val safeHpp = baseItem.unitHpp.coerceAtLeast(0L)
                    baseItem.copy(unitHpp = safeHpp, lineHpp = safeHpp * baseItem.quantity)
                } else {
                    val selectedOpts = baseItem.variantOptionIdsCsv
                        .split(',')
                        .mapNotNull { it.trim().toLongOrNull() }
                        .mapNotNull { allOptions[it] }
                    val freshUnitHpp = EffectiveRecipeCalculator.resolveUnitHpp(
                        menuCostEstimate = menusById[menuId]?.costEstimate ?: baseItem.unitHpp,
                        defaultRecipeItems = defaults,
                        excludedDefaultRecipeIds = exclusionsByMenu[menuId].orEmpty(),
                        menuRecipes = recipesByMenu[menuId].orEmpty(),
                        selectedOptions = selectedOpts,
                        variantGroupsById = allGroups,
                        ingredientsById = ingredientsById,
                        isPromoFree = false
                    )
                    baseItem.copy(unitHpp = freshUnitHpp, lineHpp = freshUnitHpp * baseItem.quantity)
                }
            }
        }
    }

    suspend fun createOrder(order: OrderEntity, items: List<OrderItemEntity>, deductStock: Boolean = true): Long = db.withTransaction {
        val nextQueue = salesDao.getMaxQueueNumberForDay(order.dayKey) + 1
        val assignedQueue = if (order.queueNumber > 0) order.queueNumber else nextQueue
        val preliminaryOrderId = salesDao.insertOrder(
            order.copy(
                queueNumber = assignedQueue,
                hppTotal = 0L,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
        val savedItems = resolveOrderItemsWithFreshHpp(preliminaryOrderId, items, resetId = false)
        val nonFreeHpp = savedItems.filterNot { it.isPromoFree }.sumOf { it.lineHpp }
        salesDao.updateOrder(
            order.copy(
                id = preliminaryOrderId,
                queueNumber = assignedQueue,
                hppTotal = nonFreeHpp,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
        salesDao.insertOrderItems(savedItems)

        if (deductStock) {
            deductOrderStock(preliminaryOrderId, assignedQueue, savedItems)
        }
        // Penjualan tidak lagi auto-posting ke cash_ledger; saldo Uang Kas & Uang QRIS diperbarui idempoten saat Tutup Kasir.
        preliminaryOrderId
    }

    private suspend fun deductOrderStock(
        orderId: Long,
        queueNumber: Int,
        savedItems: List<OrderItemEntity>,
        notePrefix: String = "Order"
    ) {
        val now = System.currentTimeMillis()
        val defaults = catalogDao.getAllDefaultRecipeItems()
        val exclusionsByMenu = catalogDao.getAllMenuDefaultRecipeExclusions()
            .groupBy({ it.menuItemId }, { it.defaultRecipeItemId })
            .mapValues { it.value.toSet() }
        val recipesByMenu = catalogDao.getAllRecipeItems().groupBy { it.menuItemId }
        val allGroups = catalogDao.getAllVariantGroups().associateBy { it.id }
        val allOptions = catalogDao.getAllVariantOptions().associateBy { it.id }
        val ingredientMap = catalogDao.getAllIngredients().associateBy { it.id }.toMutableMap()

        savedItems.forEach { item ->
            val menuId = item.menuItemId ?: return@forEach
            val selectedOpts = item.variantOptionIdsCsv
                .split(',')
                .mapNotNull { it.trim().toLongOrNull() }
                .mapNotNull { allOptions[it] }
            val effective = EffectiveRecipeCalculator.calculate(
                defaultRecipeItems = defaults,
                excludedDefaultRecipeIds = exclusionsByMenu[menuId].orEmpty(),
                menuRecipes = recipesByMenu[menuId].orEmpty(),
                selectedOptions = selectedOpts,
                variantGroupsById = allGroups,
                ingredientsById = ingredientMap
            )
            val noteTag = if (item.isPromoFree) "$notePrefix #$queueNumber (Gratis Promo)" else "$notePrefix #$queueNumber"
            effective.ingredientUsages.forEach { (ingId, perCupQty) ->
                val ing = ingredientMap[ingId] ?: return@forEach
                val used = perCupQty * item.quantity
                if (used <= 0.0) return@forEach
                val updated = ing.copy(currentStock = ing.currentStock - used, updatedAt = now)
                ingredientMap[ing.id] = updated
                catalogDao.updateIngredient(updated)
                salesDao.insertStockMovement(
                    StockMovementEntity(
                        ingredientId = ing.id,
                        ingredientName = ing.name,
                        type = StockMovementType.PENJUALAN,
                        deltaQty = -used,
                        stockAfter = updated.currentStock,
                        relatedOrderId = orderId,
                        note = noteTag
                    )
                )
            }
        }
    }

    private suspend fun restoreOrderStockFromNetMovements(
        orderId: Long,
        reasonNote: String,
        now: Long = System.currentTimeMillis()
    ) {
        val movements = salesDao.getStockMovementsForOrder(orderId)
        val netByIngredient = movements
            .groupBy { it.ingredientId }
            .mapValues { (_, list) -> list.sumOf { it.deltaQty } }
        netByIngredient.forEach { (ingId, netDelta) ->
            // netDelta negatif berarti stok bersih masih terpotong oleh pesanan ini
            if (netDelta < -0.0001) {
                val ing = catalogDao.getIngredientById(ingId) ?: return@forEach
                val restored = -netDelta
                val nextStock = ing.currentStock + restored
                catalogDao.updateIngredient(ing.copy(currentStock = nextStock, updatedAt = now))
                salesDao.insertStockMovement(
                    StockMovementEntity(
                        ingredientId = ing.id,
                        ingredientName = ing.name,
                        type = StockMovementType.PEMBATALAN,
                        deltaQty = restored,
                        stockAfter = nextStock,
                        relatedOrderId = orderId,
                        note = reasonNote
                    )
                )
            }
        }
    }

    suspend fun updatePaidOrExistingOrder(
        orderId: Long,
        updatedOrder: OrderEntity,
        updatedItems: List<OrderItemEntity>,
        deductStock: Boolean = true
    ): OrderEntity = db.withTransaction {
        val existing = salesDao.getOrderById(orderId) ?: error("Pesanan tidak ditemukan.")
        val now = System.currentTimeMillis()
        val savedItems = resolveOrderItemsWithFreshHpp(existing.id, updatedItems, resetId = true)
        val nonFreeHpp = savedItems.filterNot { it.isPromoFree }.sumOf { it.lineHpp }
        val toSave = updatedOrder.copy(
            id = existing.id,
            queueNumber = existing.queueNumber,
            dayKey = existing.dayKey,
            status = existing.status,
            createdAt = existing.createdAt,
            completedAt = existing.completedAt,
            hppTotal = nonFreeHpp,
            updatedAt = now
        )
        salesDao.updateOrder(toSave)
        salesDao.deleteOrderItemsForOrder(existing.id)
        salesDao.insertOrderItems(savedItems)

        if (existing.status != OrderStatus.DIBATALKAN) {
            restoreOrderStockFromNetMovements(existing.id, "Revisi Order #${existing.queueNumber}", now)
            if (deductStock) {
                deductOrderStock(existing.id, existing.queueNumber, savedItems, notePrefix = "Edit Order")
            }
        }
        toSave
    }

    suspend fun cancelOrderWithReason(orderId: Long, reason: String, extraNote: String = "") = db.withTransaction {
        val order = salesDao.getOrderById(orderId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        val cleanReason = listOf(reason.trim(), extraNote.trim()).filter { it.isNotBlank() }.joinToString(" - ")
        val appendedNote = if (cleanReason.isBlank()) order.note else buildString {
            if (order.note.isNotBlank()) append(order.note).append(" | ")
            append("Dibatalkan: ").append(cleanReason)
        }
        salesDao.updateOrder(order.copy(status = OrderStatus.DIBATALKAN, note = appendedNote, updatedAt = now))
        if (order.status != OrderStatus.DIBATALKAN) {
            restoreOrderStockFromNetMovements(orderId, "Batal Order #${order.queueNumber}", now)
        }
    }

    suspend fun deleteOrderPermanently(orderId: Long) = db.withTransaction {
        val order = salesDao.getOrderById(orderId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        if (order.status != OrderStatus.DIBATALKAN) {
            restoreOrderStockFromNetMovements(orderId, "Hapus Permanen Order #${order.queueNumber}", now)
        }
        salesDao.detachStockMovementsFromOrder(orderId)
        salesDao.deleteOrderItemsForOrder(orderId)
        salesDao.deleteOrderById(orderId)
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: String, restoreStockOnCancel: Boolean = true) {
        db.withTransaction {
            val order = salesDao.getOrderById(orderId) ?: return@withTransaction
            val now = System.currentTimeMillis()
            salesDao.updateOrder(
                order.copy(status = newStatus, updatedAt = now, completedAt = if (newStatus == OrderStatus.SELESAI) now else order.completedAt)
            )
            if (newStatus == OrderStatus.DIBATALKAN && order.status != OrderStatus.DIBATALKAN && restoreStockOnCancel) {
                restoreOrderStockFromNetMovements(orderId, "Batal Order #${order.queueNumber}", now)
            }
        }
    }

    suspend fun saveCashierSession(dayKey: String, openingCash: Long, note: String = ""): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val existing = operationsDao.getCashierSessionForDay(dayKey)
        operationsDao.upsertCashierSession(
            CashierSessionEntity(
                id = existing?.id ?: 0L,
                dayKey = dayKey,
                openingCash = openingCash.coerceAtLeast(0L),
                openedAt = existing?.openedAt ?: now,
                updatedAt = now,
                note = note.trim()
            )
        )
    }

    suspend fun getCashierSessionForDay(dayKey: String): CashierSessionEntity? =
        operationsDao.getCashierSessionForDay(dayKey)

    suspend fun saveDailyCloseIdempotent(dailyClose: DailyCloseEntity): DailyCloseEntity = db.withTransaction {
        val existing = operationsDao.getDailyCloseForDay(dailyClose.dayKey)
        val setorKas = dailyClose.actualCash - dailyClose.openingCash
        val setorQris = dailyClose.qrisRevenue.coerceAtLeast(0L)
        val savedClose = dailyClose.copy(
            id = existing?.id ?: dailyClose.id,
            postedCashDelta = setorKas,
            postedQrisDelta = setorQris
        )
        val id = operationsDao.upsertDailyClose(savedClose)

        val existingKasLedger = operationsDao.getCashLedgerByDayAndType(dailyClose.dayKey, CashLedgerType.TUTUP_KASIR_KAS)
        if (setorKas != 0L) {
            operationsDao.upsertCashLedger(
                CashLedgerEntity(
                    id = existingKasLedger?.id ?: 0L,
                    dayKey = dailyClose.dayKey,
                    type = CashLedgerType.TUTUP_KASIR_KAS,
                    source = FundSource.KAS,
                    amount = setorKas,
                    note = "Setoran tutup kasir ${dailyClose.dayKey}" + if (setorKas < 0L) " (Kurang dari modal laci)" else ""
                )
            )
        } else if (existingKasLedger != null) {
            operationsDao.deleteCashLedgerByDayAndType(dailyClose.dayKey, CashLedgerType.TUTUP_KASIR_KAS)
        }

        val existingQrisLedger = operationsDao.getCashLedgerByDayAndType(dailyClose.dayKey, CashLedgerType.TUTUP_KASIR_QRIS)
        if (setorQris != 0L) {
            operationsDao.upsertCashLedger(
                CashLedgerEntity(
                    id = existingQrisLedger?.id ?: 0L,
                    dayKey = dailyClose.dayKey,
                    type = CashLedgerType.TUTUP_KASIR_QRIS,
                    source = FundSource.QRIS,
                    amount = setorQris,
                    note = "Setoran QRIS tutup kasir ${dailyClose.dayKey}"
                )
            )
        } else if (existingQrisLedger != null) {
            operationsDao.deleteCashLedgerByDayAndType(dailyClose.dayKey, CashLedgerType.TUTUP_KASIR_QRIS)
        }
        savedClose.copy(id = id)
    }

    suspend fun getOrderItemsForOrder(orderId: Long): List<OrderItemEntity> = salesDao.getOrderItemsForOrder(orderId)
    suspend fun getOrderById(orderId: Long): OrderEntity? = salesDao.getOrderById(orderId)
    suspend fun saveCashLedger(entry: CashLedgerEntity): Long =
        operationsDao.upsertCashLedger(entry.copy(source = FundSource.normalize(entry.source)))
    suspend fun deleteCashLedger(id: Long) = operationsDao.deleteCashLedgerById(id)

    suspend fun saveBalanceCorrection(source: String, actualBalance: Long, note: String): Long = db.withTransaction {
        val normSource = FundSource.normalize(source)
        val systemBalance = CashBalanceCalculator.balanceForSource(operationsDao.getAllCashLedger(), normSource)
        val delta = actualBalance - systemBalance
        require(delta != 0L) { "Saldo aktual sudah sama dengan saldo sistem." }
        val cleanNote = buildString {
            append("Koreksi ").append(FundSource.label(normSource))
            append(" (${Formatters.formatRupiah(systemBalance)} → ${Formatters.formatRupiah(actualBalance)})")
            if (note.isNotBlank()) append(": ").append(note.trim())
        }
        operationsDao.upsertCashLedger(
            CashLedgerEntity(
                dayKey = Formatters.dayKey(),
                type = CashLedgerType.KOREKSI_SALDO,
                source = normSource,
                amount = delta,
                note = cleanNote
            )
        )
    }

    suspend fun updateManualCashLedger(id: Long, type: String, source: String, amount: Long, note: String) = db.withTransaction {
        val existing = operationsDao.getCashLedgerById(id) ?: error("Entri mutasi tidak ditemukan.")
        if (CashBalanceCalculator.isLockedAutoEntry(existing)) {
            error("Entri otomatis dari Tutup Kasir/pesanan tidak bisa diubah langsung.")
        }
        val finalAmount = if (existing.type == CashLedgerType.KOREKSI_SALDO) amount else amount.coerceAtLeast(1L)
        operationsDao.upsertCashLedger(
            existing.copy(
                type = if (existing.type == CashLedgerType.KOREKSI_SALDO) CashLedgerType.KOREKSI_SALDO else type,
                source = FundSource.normalize(source),
                amount = finalAmount,
                note = note.trim()
            )
        )
    }

    suspend fun deleteManualCashLedger(id: Long) = db.withTransaction {
        val existing = operationsDao.getCashLedgerById(id) ?: return@withTransaction
        if (CashBalanceCalculator.isLockedAutoEntry(existing)) {
            error("Entri otomatis dari Tutup Kasir/pesanan tidak bisa dihapus langsung.")
        }
        operationsDao.deleteCashLedgerById(id)
    }
    suspend fun saveExpense(expense: ExpenseEntity): Long =
        operationsDao.upsertExpense(expense.copy(source = FundSource.normalize(expense.source)))
    suspend fun deleteExpense(id: Long) = operationsDao.deleteExpenseById(id)
    suspend fun saveDailyClose(dailyClose: DailyCloseEntity): Long = saveDailyCloseIdempotent(dailyClose).id
    suspend fun getDailyCloseForDay(dayKey: String): DailyCloseEntity? = operationsDao.getDailyCloseForDay(dayKey)
    suspend fun savePromo(promo: PromoEntity): Long = operationsDao.upsertPromo(promo)
    suspend fun updatePromo(promo: PromoEntity) = operationsDao.updatePromo(promo)
    suspend fun deletePromo(id: Long) = operationsDao.deletePromoById(id)
    suspend fun saveEmployee(employee: EmployeeEntity): Long = payrollDao.upsertEmployee(employee)
    suspend fun updateEmployee(employee: EmployeeEntity) = payrollDao.updateEmployee(employee)
    suspend fun setEmployeeActive(id: Long, isActive: Boolean) = db.withTransaction {
        val current = payrollDao.getEmployeeById(id) ?: return@withTransaction
        payrollDao.updateEmployee(current.copy(isActive = isActive))
    }
    suspend fun deleteEmployee(id: Long) = payrollDao.deleteEmployeeById(id)

    suspend fun getPayrollRecordById(id: Long): PayrollRecordEntity? = payrollDao.getPayrollRecordById(id)
    suspend fun getCashLedgerByPayrollId(payrollId: Long): CashLedgerEntity? = operationsDao.getCashLedgerByPayrollId(payrollId)

    suspend fun savePayrollRecord(record: PayrollRecordEntity): Long =
        payrollDao.upsertPayrollRecord(record.copy(fundSource = FundSource.normalize(record.fundSource), status = PayrollStatus.normalize(record.status)))

    suspend fun savePayrollWithLedger(
        record: PayrollRecordEntity,
        allowNegativeBalance: Boolean
    ): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val normSource = FundSource.normalize(record.fundSource)
        val normStatus = PayrollStatus.normalize(record.status)
        val isPaid = PayrollStatus.isPaid(normStatus)
        val netPay = record.totalPay.coerceAtLeast(0L)

        if (isPaid && netPay > 0L && !allowNegativeBalance) {
            val balance = CashBalanceCalculator.balanceForSource(operationsDao.getAllCashLedger(), normSource)
            if (balance < netPay) {
                throw InsufficientBalanceException(normSource, balance, netPay)
            }
        }

        val toSave = record.copy(
            id = 0L,
            fundSource = normSource,
            status = normStatus,
            totalPay = netPay,
            paidAt = if (isPaid) now else null,
            createdAt = now,
            updatedAt = now
        )
        val savedId = payrollDao.upsertPayrollRecord(toSave)
        if (isPaid && netPay > 0L) {
            operationsDao.upsertCashLedger(
                CashLedgerEntity(
                    dayKey = Formatters.dayKey(now),
                    type = CashLedgerType.KELUAR,
                    source = normSource,
                    amount = netPay,
                    note = "Gaji ${toSave.employeeName} (${toSave.periodLabel})",
                    relatedPayrollId = savedId,
                    createdAt = now
                )
            )
        }
        savedId
    }

    suspend fun payHeldPayroll(
        recordId: Long,
        fundSource: String,
        allowNegativeBalance: Boolean
    ) = db.withTransaction {
        val existing = payrollDao.getPayrollRecordById(recordId) ?: error("Riwayat gaji tidak ditemukan.")
        val linked = operationsDao.getCashLedgerByPayrollId(existing.id)
        val now = System.currentTimeMillis()
        val normSource = FundSource.normalize(fundSource)
        val netPay = existing.totalPay.coerceAtLeast(0L)

        if (netPay > 0L && !allowNegativeBalance) {
            val currentLedger = operationsDao.getAllCashLedger()
            val balance = CashBalanceCalculator.balanceForSource(currentLedger, normSource)
            val alreadyDeducted = if (linked != null && FundSource.normalize(linked.source) == normSource) linked.amount else 0L
            if (balance + alreadyDeducted < netPay) {
                throw InsufficientBalanceException(normSource, balance + alreadyDeducted, netPay)
            }
        }

        val updated = existing.copy(
            status = PayrollStatus.DIBAYAR,
            fundSource = normSource,
            paidAt = now,
            updatedAt = now
        )
        payrollDao.updatePayrollRecord(updated)

        val action = PayrollCalculator.resolveLedgerSyncAction(
            oldStatusRaw = existing.status,
            newStatusRaw = PayrollStatus.DIBAYAR,
            newTotalPay = netPay,
            hasLinkedLedger = linked != null
        )
        applyPayrollLedgerAction(action, linked, updated, now)
    }

    suspend fun updatePayrollWithLedger(
        updatedRecord: PayrollRecordEntity,
        allowNegativeBalance: Boolean
    ) = db.withTransaction {
        val existing = payrollDao.getPayrollRecordById(updatedRecord.id) ?: error("Riwayat gaji tidak ditemukan.")
        val linked = operationsDao.getCashLedgerByPayrollId(existing.id)
        val now = System.currentTimeMillis()
        val normSource = FundSource.normalize(updatedRecord.fundSource)
        val normStatus = PayrollStatus.normalize(updatedRecord.status)
        val netPay = updatedRecord.totalPay.coerceAtLeast(0L)

        val action = PayrollCalculator.resolveLedgerSyncAction(
            oldStatusRaw = existing.status,
            newStatusRaw = normStatus,
            newTotalPay = netPay,
            hasLinkedLedger = linked != null
        )

        if ((action == PayrollLedgerSyncAction.CREATE || action == PayrollLedgerSyncAction.UPDATE) && !allowNegativeBalance) {
            val balance = CashBalanceCalculator.balanceForSource(operationsDao.getAllCashLedger(), normSource)
            val creditBack = if (linked != null && FundSource.normalize(linked.source) == normSource) linked.amount else 0L
            val effectiveBalance = balance + creditBack
            if (effectiveBalance < netPay) {
                throw InsufficientBalanceException(normSource, effectiveBalance, netPay)
            }
        }

        val finalRecord = updatedRecord.copy(
            id = existing.id,
            createdAt = existing.createdAt,
            fundSource = normSource,
            status = normStatus,
            totalPay = netPay,
            paidAt = if (PayrollStatus.isPaid(normStatus)) (existing.paidAt ?: now) else null,
            updatedAt = now
        )
        payrollDao.updatePayrollRecord(finalRecord)
        applyPayrollLedgerAction(action, linked, finalRecord, now)
    }

    suspend fun cancelPayrollRecord(recordId: Long): Boolean = db.withTransaction {
        val existing = payrollDao.getPayrollRecordById(recordId) ?: return@withTransaction false
        val linked = operationsDao.getCashLedgerByPayrollId(existing.id)
        val now = System.currentTimeMillis()
        payrollDao.updatePayrollRecord(
            existing.copy(status = PayrollStatus.DIBATALKAN, updatedAt = now)
        )
        // Anti-refund fiktif: hapus entri kas hanya jika benar-benar tertaut relatedPayrollId
        if (linked != null) {
            operationsDao.deleteCashLedgerByPayrollId(existing.id)
            true
        } else {
            false
        }
    }

    suspend fun deletePayrollRecordSafely(recordId: Long): Boolean = db.withTransaction {
        val existing = payrollDao.getPayrollRecordById(recordId) ?: return@withTransaction false
        val linked = operationsDao.getCashLedgerByPayrollId(existing.id)
        if (linked != null) {
            operationsDao.deleteCashLedgerByPayrollId(existing.id)
        }
        payrollDao.deletePayrollRecordById(existing.id)
        linked != null
    }

    private suspend fun applyPayrollLedgerAction(
        action: PayrollLedgerSyncAction,
        linked: CashLedgerEntity?,
        record: PayrollRecordEntity,
        now: Long
    ) {
        when (action) {
            PayrollLedgerSyncAction.NONE -> Unit
            PayrollLedgerSyncAction.DELETE -> operationsDao.deleteCashLedgerByPayrollId(record.id)
            PayrollLedgerSyncAction.CREATE -> operationsDao.upsertCashLedger(
                CashLedgerEntity(
                    dayKey = Formatters.dayKey(now),
                    type = CashLedgerType.KELUAR,
                    source = FundSource.normalize(record.fundSource),
                    amount = record.totalPay,
                    note = "Gaji ${record.employeeName} (${record.periodLabel})",
                    relatedPayrollId = record.id,
                    createdAt = now
                )
            )
            PayrollLedgerSyncAction.UPDATE -> if (linked != null) {
                operationsDao.upsertCashLedger(
                    linked.copy(
                        source = FundSource.normalize(record.fundSource),
                        amount = record.totalPay,
                        note = "Gaji ${record.employeeName} (${record.periodLabel})"
                    )
                )
            }
        }
    }

    suspend fun deletePayrollRecord(id: Long) {
        deletePayrollRecordSafely(id)
    }
    suspend fun getAllVoicePacks(): List<VoicePackEntity> = voicePackDao.getAllVoicePacks()
    suspend fun saveVoicePack(pack: VoicePackEntity) = voicePackDao.upsertVoicePack(pack)
    suspend fun setActiveVoicePack(packId: String) = voicePackDao.setActiveVoicePack(packId)
    suspend fun getClipsForPack(packId: String): List<VoiceClipEntity> = voicePackDao.getClipsForPack(packId)
    suspend fun saveVoiceClip(clip: VoiceClipEntity): Long = voicePackDao.upsertClip(clip)
    suspend fun deleteVoiceClip(packId: String, tokenKey: String) = voicePackDao.deleteClip(packId, tokenKey)
    fun database(): NescaffeeDatabase = db

    suspend fun resetAllData() {
        db.withTransaction {
            salesDao.clearOrderItems(); salesDao.clearOrders(); salesDao.clearStockMovements()
            catalogDao.clearMenuPromoGroups(); catalogDao.clearPromoGroups()
            catalogDao.clearMenuDefaultRecipeExclusions(); catalogDao.clearDefaultRecipeItems()
            catalogDao.clearRecipeItems(); catalogDao.clearVariantOptions(); catalogDao.clearVariantGroups()
            catalogDao.clearMenuItems(); catalogDao.clearCategories(); catalogDao.clearIngredients()
            operationsDao.clearCashLedger(); operationsDao.clearCashierSessions()
            operationsDao.clearExpenses(); operationsDao.clearDailyCloses(); operationsDao.clearPromos()
            payrollDao.clearPayrollRecords(); payrollDao.clearEmployees()
        }
    }
}
