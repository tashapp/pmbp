package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PalmMetricDao {

    @Query("SELECT * FROM beverages ORDER BY sortOrder ASC, id ASC")
    fun observeBeverages(): Flow<List<BeverageEntity>>

    @Query("SELECT COUNT(*) FROM beverages")
    suspend fun getBeverageCount(): Int

    @Query("SELECT * FROM beverages ORDER BY sortOrder ASC, id ASC")
    suspend fun getBeveragesOnce(): List<BeverageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeverages(items: List<BeverageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBeverage(item: BeverageEntity): Long

    @Update
    suspend fun updateBeverage(item: BeverageEntity)

    @Query("UPDATE beverages SET qty = :qty WHERE id = :id")
    suspend fun updateBeverageQty(id: Long, qty: Double)

    @Query("UPDATE beverages SET qty = 0.0")
    suspend fun resetAllQuantities()

    @Query("DELETE FROM beverages WHERE id = :id")
    suspend fun deleteBeverageById(id: Long)

    @Query("SELECT * FROM production_logs ORDER BY savedAtMillis DESC")
    fun observeProductionLogs(): Flow<List<ProductionLogEntity>>

    @Query("SELECT * FROM production_logs ORDER BY savedAtMillis DESC LIMIT 1")
    suspend fun getLatestProductionLog(): ProductionLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProductionLog(log: ProductionLogEntity): Long

    @Query("DELETE FROM production_logs WHERE id = :id")
    suspend fun deleteProductionLogById(id: Long)

    @Query("DELETE FROM production_logs")
    suspend fun clearAllProductionLogs()
}
