package com.aistudio.nescoffee.kasirpos.data.db.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object OrderStatus {
    const val DIPROSES = "DIPROSES"
    const val SELESAI = "SELESAI"
    const val DIBATALKAN = "DIBATALKAN"
}

object PaymentMethod {
    const val TUNAI = "TUNAI"
    const val QRIS = "QRIS"
    const val SPLIT = "SPLIT"
}

object StockMovementType {
    const val PENJUALAN = "PENJUALAN"
    const val RESTOK = "RESTOK"
    const val PENYESUAIAN = "PENYESUAIAN"
    const val KOREKSI = "KOREKSI"
    const val PEMBATALAN = "PEMBATALAN"
}

@Immutable
@Entity(
    tableName = "orders",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["status"]),
        Index(value = ["dayKey"]),
        Index(value = ["dayKey", "queueNumber"])
    ]
)
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val queueNumber: Int,
    val dayKey: String,
    val status: String = OrderStatus.DIPROSES,
    val paymentMethod: String = PaymentMethod.TUNAI,
    val subtotal: Long,
    val discountAmount: Long = 0L,
    val promoId: Long? = null,
    val promoName: String? = null,
    val total: Long,
    val paidAmount: Long = 0L,
    val changeAmount: Long = 0L,
    val cashPaidAmount: Long = 0L,
    val qrisPaidAmount: Long = 0L,
    val hppTotal: Long = 0L,
    val cupCount: Int = 0,
    val customerName: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Immutable
@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["orderId"]),
        Index(value = ["menuItemId"])
    ]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderId: Long,
    val menuItemId: Long?,
    val itemName: String,
    val variantSummary: String = "",
    val unitPrice: Long,
    val unitHpp: Long = 0L,
    val quantity: Int,
    val lineTotal: Long,
    val lineHpp: Long = 0L,
    val note: String = "",
    val variantOptionIdsCsv: String = "",
    val isPromoFree: Boolean = false
)

@Immutable
@Entity(
    tableName = "stock_movements",
    indices = [
        Index(value = ["ingredientId"]),
        Index(value = ["createdAt"]),
        Index(value = ["type"])
    ]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ingredientId: Long,
    val ingredientName: String,
    val type: String,
    val deltaQty: Double,
    val stockAfter: Double,
    val purchaseTotal: Long = 0L,
    val unitCostAfter: Double = 0.0,
    val relatedOrderId: Long? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
