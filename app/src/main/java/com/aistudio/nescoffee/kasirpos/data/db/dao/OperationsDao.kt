package com.aistudio.nescoffee.kasirpos.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashLedgerEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.CashierSessionEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.DailyCloseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.ExpenseEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.PromoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OperationsDao {
    @Query("SELECT * FROM cash_ledger ORDER BY createdAt DESC")
    fun observeCashLedger(): Flow<List<CashLedgerEntity>>
    @Query("SELECT * FROM cash_ledger WHERE createdAt >= :startMillis AND createdAt <= :endMillis ORDER BY createdAt DESC")
    fun observeCashLedgerInRange(startMillis: Long, endMillis: Long): Flow<List<CashLedgerEntity>>
    @Query("SELECT * FROM cash_ledger ORDER BY createdAt DESC")
    suspend fun getAllCashLedger(): List<CashLedgerEntity>
    @Query("SELECT * FROM cash_ledger WHERE id = :id LIMIT 1")
    suspend fun getCashLedgerById(id: Long): CashLedgerEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashLedger(entry: CashLedgerEntity): Long
    @Query("DELETE FROM cash_ledger WHERE id = :id")
    suspend fun deleteCashLedgerById(id: Long)
    @Query("SELECT * FROM cash_ledger WHERE dayKey = :dayKey AND type = :type LIMIT 1")
    suspend fun getCashLedgerByDayAndType(dayKey: String, type: String): CashLedgerEntity?
    @Query("DELETE FROM cash_ledger WHERE dayKey = :dayKey AND type = :type")
    suspend fun deleteCashLedgerByDayAndType(dayKey: String, type: String)
    @Query("SELECT * FROM cash_ledger WHERE relatedPayrollId = :payrollId LIMIT 1")
    suspend fun getCashLedgerByPayrollId(payrollId: Long): CashLedgerEntity?
    @Query("DELETE FROM cash_ledger WHERE relatedPayrollId = :payrollId")
    suspend fun deleteCashLedgerByPayrollId(payrollId: Long)

    @Query("SELECT * FROM cashier_sessions ORDER BY dayKey DESC")
    fun observeCashierSessions(): Flow<List<CashierSessionEntity>>
    @Query("SELECT * FROM cashier_sessions WHERE dayKey = :dayKey LIMIT 1")
    fun observeCashierSessionForDay(dayKey: String): Flow<CashierSessionEntity?>
    @Query("SELECT * FROM cashier_sessions WHERE dayKey = :dayKey LIMIT 1")
    suspend fun getCashierSessionForDay(dayKey: String): CashierSessionEntity?
    @Query("SELECT * FROM cashier_sessions ORDER BY dayKey DESC")
    suspend fun getAllCashierSessions(): List<CashierSessionEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashierSession(session: CashierSessionEntity): Long
    @Query("DELETE FROM cashier_sessions")
    suspend fun clearCashierSessions()

    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    fun observeExpenses(): Flow<List<ExpenseEntity>>
    @Query("SELECT * FROM expenses WHERE createdAt >= :startMillis AND createdAt <= :endMillis ORDER BY createdAt DESC")
    fun observeExpensesInRange(startMillis: Long, endMillis: Long): Flow<List<ExpenseEntity>>
    @Query("SELECT * FROM expenses ORDER BY createdAt DESC")
    suspend fun getAllExpenses(): List<ExpenseEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity): Long
    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: Long)

    @Query("SELECT * FROM daily_closes ORDER BY closedAt DESC")
    fun observeDailyCloses(): Flow<List<DailyCloseEntity>>
    @Query("SELECT * FROM daily_closes WHERE dayKey = :dayKey LIMIT 1")
    suspend fun getDailyCloseForDay(dayKey: String): DailyCloseEntity?
    @Query("SELECT * FROM daily_closes ORDER BY closedAt DESC")
    suspend fun getAllDailyCloses(): List<DailyCloseEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyClose(dailyClose: DailyCloseEntity): Long

    @Query("SELECT * FROM promos ORDER BY isActive DESC, createdAt DESC")
    fun observePromos(): Flow<List<PromoEntity>>
    @Query("SELECT * FROM promos WHERE isActive = 1 ORDER BY createdAt DESC")
    fun observeActivePromos(): Flow<List<PromoEntity>>
    @Query("SELECT * FROM promos ORDER BY createdAt DESC")
    suspend fun getAllPromos(): List<PromoEntity>
    @Query("SELECT * FROM promos WHERE buyPromoGroupId = :groupId OR freePromoGroupId = :groupId")
    suspend fun getPromosReferencingGroup(groupId: Long): List<PromoEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPromo(promo: PromoEntity): Long
    @Update
    suspend fun updatePromo(promo: PromoEntity)
    @Query("DELETE FROM promos WHERE id = :id")
    suspend fun deletePromoById(id: Long)

    @Query("DELETE FROM cash_ledger")
    suspend fun clearCashLedger()
    @Query("DELETE FROM expenses")
    suspend fun clearExpenses()
    @Query("DELETE FROM daily_closes")
    suspend fun clearDailyCloses()
    @Query("DELETE FROM promos")
    suspend fun clearPromos()
}
