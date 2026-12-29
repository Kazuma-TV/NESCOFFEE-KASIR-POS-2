package com.aistudio.nescoffee.kasirpos.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.OrderItemEntity
import com.aistudio.nescoffee.kasirpos.data.db.entity.StockMovementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SalesDao {
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAllOrders(): Flow<List<OrderEntity>>
    @Query("SELECT * FROM orders WHERE status = :status ORDER BY createdAt ASC")
    fun observeOrdersByStatus(status: String): Flow<List<OrderEntity>>
    @Query("SELECT * FROM orders WHERE dayKey = :dayKey ORDER BY createdAt DESC")
    fun observeOrdersForDay(dayKey: String): Flow<List<OrderEntity>>
    @Query("SELECT * FROM orders WHERE createdAt >= :startMillis AND createdAt <= :endMillis ORDER BY createdAt DESC")
    fun observeOrdersInRange(startMillis: Long, endMillis: Long): Flow<List<OrderEntity>>
    @Query("SELECT * FROM orders WHERE createdAt >= :startMillis AND createdAt <= :endMillis ORDER BY createdAt DESC")
    suspend fun getOrdersInRange(startMillis: Long, endMillis: Long): List<OrderEntity>
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    suspend fun getAllOrders(): List<OrderEntity>
    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: Long): OrderEntity?
    @Query("SELECT COALESCE(MAX(queueNumber), 0) FROM orders WHERE dayKey = :dayKey")
    suspend fun getMaxQueueNumberForDay(dayKey: String): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity): Long
    @Update
    suspend fun updateOrder(order: OrderEntity)
    @Query("DELETE FROM orders WHERE id = :orderId")
    suspend fun deleteOrderById(orderId: Long)

    @Query("SELECT * FROM order_items ORDER BY orderId DESC, id ASC")
    fun observeAllOrderItems(): Flow<List<OrderItemEntity>>
    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id ASC")
    suspend fun getOrderItemsForOrder(orderId: Long): List<OrderItemEntity>
    @Query("SELECT * FROM order_items")
    suspend fun getAllOrderItems(): List<OrderItemEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)
    @Query("DELETE FROM order_items WHERE orderId = :orderId")
    suspend fun deleteOrderItemsForOrder(orderId: Long)

    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC LIMIT 300")
    fun observeRecentStockMovements(): Flow<List<StockMovementEntity>>
    @Query("SELECT * FROM stock_movements WHERE ingredientId = :ingredientId ORDER BY createdAt DESC")
    fun observeMovementsForIngredient(ingredientId: Long): Flow<List<StockMovementEntity>>
    @Query("SELECT * FROM stock_movements ORDER BY createdAt DESC")
    suspend fun getAllStockMovements(): List<StockMovementEntity>
    @Query("SELECT * FROM stock_movements WHERE relatedOrderId = :orderId ORDER BY id ASC")
    suspend fun getStockMovementsForOrder(orderId: Long): List<StockMovementEntity>
    @Query("UPDATE stock_movements SET relatedOrderId = NULL WHERE relatedOrderId = :orderId")
    suspend fun detachStockMovementsFromOrder(orderId: Long)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovementEntity): Long

    @Query("DELETE FROM orders")
    suspend fun clearOrders()
    @Query("DELETE FROM order_items")
    suspend fun clearOrderItems()
    @Query("DELETE FROM stock_movements")
    suspend fun clearStockMovements()
}
