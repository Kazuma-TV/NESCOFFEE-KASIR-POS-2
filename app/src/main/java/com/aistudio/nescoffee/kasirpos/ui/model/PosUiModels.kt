package com.aistudio.nescoffee.kasirpos.ui.model

import androidx.compose.runtime.Immutable
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.RecipeOverrideMode

@Immutable
data class CartItemUi(
    val cartKey: String,
    val menuItemId: Long,
    val categoryId: Long?,
    val name: String,
    val variantSummary: String,
    val variantOptionIdsCsv: String,
    val unitPrice: Long,
    val unitHpp: Long,
    val quantity: Int,
    val note: String,
    val isPromoFree: Boolean = false,
    val promoId: Long? = null
) {
    val lineTotal: Long get() = if (isPromoFree) 0L else unitPrice * quantity
    val lineHpp: Long get() = if (isPromoFree) 0L else unitHpp * quantity
}

@Immutable
data class PromoFreeEntitlementUi(
    val promoId: Long,
    val promoName: String,
    val freeGroupId: Long,
    val earnedQty: Int,
    val usedQty: Int
) {
    val remainingQty: Int get() = (earnedQty - usedQty).coerceAtLeast(0)
}

@Immutable
data class CartSummaryUi(
    val items: List<CartItemUi> = emptyList(),
    val subtotal: Long = 0L,
    val discountAmount: Long = 0L,
    val promoId: Long? = null,
    val promoName: String = "",
    val total: Long = 0L,
    val totalCups: Int = 0,
    val totalHpp: Long = 0L,
    val freeItemEntitlements: List<PromoFreeEntitlementUi> = emptyList()
)

@Immutable
data class MenuVariantOptionDraft(
    val localId: String,
    val existingId: Long = 0L,
    val name: String,
    val priceDelta: Long = 0L,
    val costDelta: Long = 0L,
    val ingredientId: Long? = null,
    val ingredientQtyDelta: Double = 0.0,
    val isDefault: Boolean = false
)

@Immutable
data class MenuVariantGroupDraft(
    val localId: String,
    val existingId: Long = 0L,
    val name: String,
    val isRequired: Boolean = false,
    val maxSelect: Int = 1,
    val options: List<MenuVariantOptionDraft> = emptyList()
)

@Immutable
data class MenuRecipeDraft(
    val localId: String,
    val ingredientId: Long,
    val variantOptionLocalId: String? = null,
    val existingVariantOptionId: Long? = null,
    val quantity: Double,
    val overrideMode: String = RecipeOverrideMode.OVERRIDE
)

@Immutable
data class CompletedOrderReceiptUi(
    val order: OrderEntity,
    val items: List<OrderItemEntity>
)

@Immutable
data class OrderWithItemsUi(
    val order: OrderEntity,
    val items: List<OrderItemEntity>
)

@Immutable
data class EditingOrderState(
    val originalOrder: OrderEntity,
    val isDayClosed: Boolean = false
)
