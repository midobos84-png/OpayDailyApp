package com.opay.daily.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: AppSettingsEntity)

    @Query("SELECT * FROM customers WHERE active = 1 ORDER BY code, name")
    fun observeCustomers(): Flow<List<CustomerEntity>>

    @Insert
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query("SELECT * FROM sales ORDER BY date DESC, createdAt DESC, id DESC")
    fun observeSales(): Flow<List<SaleEntity>>

    @Insert
    suspend fun insertSale(sale: SaleEntity): Long

    @Delete
    suspend fun deleteSale(sale: SaleEntity)

    @Query("SELECT * FROM credit_collections ORDER BY date DESC, createdAt DESC, id DESC")
    fun observeCollections(): Flow<List<CreditCollectionEntity>>

    @Insert
    suspend fun insertCollection(collection: CreditCollectionEntity): Long

    @Delete
    suspend fun deleteCollection(collection: CreditCollectionEntity)

    @Query("SELECT * FROM balance_movements ORDER BY date DESC, createdAt DESC, id DESC")
    fun observeMovements(): Flow<List<BalanceMovementEntity>>

    @Insert
    suspend fun insertMovement(movement: BalanceMovementEntity): Long

    @Delete
    suspend fun deleteMovement(movement: BalanceMovementEntity)

    @Query("SELECT * FROM daily_closes ORDER BY date DESC")
    fun observeDailyCloses(): Flow<List<DailyCloseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDailyClose(close: DailyCloseEntity): Long

    @Delete
    suspend fun deleteDailyClose(close: DailyCloseEntity)
}
