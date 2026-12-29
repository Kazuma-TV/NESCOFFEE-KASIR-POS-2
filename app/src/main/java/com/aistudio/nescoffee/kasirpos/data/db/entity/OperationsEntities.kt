package com.aistudio.nescoffee.kasirpos.data.db.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object CashLedgerType {
    const val MODAL = "MODAL"
    const val MASUK = "MASUK"
    const val KELUAR = "KELUAR"
    const val PENYESUAIAN = "PENYESUAIAN"
    const val KOREKSI_SALDO = "KOREKSI_SALDO"
    const val TUTUP_KASIR_KAS = "TUTUP_KASIR_KAS"
    const val TUTUP_KASIR_QRIS = "TUTUP_KASIR_QRIS"
}

object FundSource {
    const val KAS = "KAS"
    const val QRIS = "QRIS"

    fun normalize(raw: String?): String = when (raw?.trim()?.uppercase()) {
        "QRIS", "REKENING_QRIS" -> QRIS
        else -> KAS
    }

    fun label(source: String): String = when (normalize(source)) {
        QRIS -> "Uang QRIS"
        else -> "Uang Kas"
    }
}

object PromoType {
    const val BUY_X_GET_Y = "BUY_X_GET_Y"
    const val PERSEN = "PERSEN"
    const val NOMINAL = "NOMINAL"
}

@Immutable
@Entity(
    tableName = "cashier_sessions",
    indices = [Index(value = ["dayKey"], unique = true)]
)
data class CashierSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayKey: String,
    val openingCash: Long,
    val openedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Immutable
@Entity(
    tableName = "cash_ledger",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["dayKey"]),
        Index(value = ["type"]),
        Index(value = ["relatedPayrollId"])
    ]
)
data class CashLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayKey: String,
    val type: String,
    val source: String = FundSource.KAS,
    val amount: Long,
    val note: String = "",
    val relatedOrderId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val relatedPayrollId: Long? = null
)

@Immutable
@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["dayKey"]),
        Index(value = ["category"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayKey: String,
    val category: String,
    val title: String,
    val source: String = FundSource.KAS,
    val amount: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(
    tableName = "daily_closes",
    indices = [
        Index(value = ["dayKey"], unique = true),
        Index(value = ["closedAt"])
    ]
)
data class DailyCloseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dayKey: String,
    val openedAt: Long,
    val closedAt: Long,
    val openingCash: Long,
    val cashRevenue: Long,
    val qrisRevenue: Long,
    val totalCups: Int,
    val totalExpenses: Long,
    val expectedCash: Long,
    val actualCash: Long,
    val cashDifference: Long,
    val totalHpp: Long,
    val estimatedNetProfit: Long,
    val note: String = "",
    val postedCashDelta: Long = 0L,
    val postedQrisDelta: Long = 0L,
    val orderCountAtClose: Int = 0
)

@Immutable
@Entity(
    tableName = "promos",
    indices = [
        Index(value = ["isActive"]),
        Index(value = ["createdAt"])
    ]
)
data class PromoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: String,
    val value: Long,
    val buyQty: Int = 0,
    val freeQty: Int = 0,
    val minSpend: Long = 0L,
    val maxDiscount: Long = 0L,
    val targetCategoryId: Long? = null,
    val targetMenuItemId: Long? = null,
    val buyPromoGroupId: Long? = null,
    val freePromoGroupId: Long? = null,
    val isActive: Boolean = true,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
