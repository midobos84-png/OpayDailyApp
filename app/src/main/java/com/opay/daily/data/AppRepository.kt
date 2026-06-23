package com.opay.daily.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

private data class BaseSnapshot(
    val settings: AppSettingsEntity?,
    val customers: List<CustomerEntity>,
    val sales: List<SaleEntity>,
    val collections: List<CreditCollectionEntity>,
    val movements: List<BalanceMovementEntity>,
)

data class AppSnapshot(
    val settings: AppSettingsEntity?,
    val customers: List<CustomerEntity>,
    val sales: List<SaleEntity>,
    val collections: List<CreditCollectionEntity>,
    val movements: List<BalanceMovementEntity>,
    val closes: List<DailyCloseEntity>,
)

class AppRepository(private val dao: AppDao) {
    val snapshot: Flow<AppSnapshot> = combine(
        dao.observeSettings(),
        dao.observeCustomers(),
        dao.observeSales(),
        dao.observeCollections(),
        dao.observeMovements(),
    ) { settings, customers, sales, collections, movements ->
        BaseSnapshot(settings, customers, sales, collections, movements)
    }.combine(dao.observeDailyCloses()) { base, closes ->
        AppSnapshot(
            settings = base.settings,
            customers = base.customers,
            sales = base.sales,
            collections = base.collections,
            movements = base.movements,
            closes = closes,
        )
    }

    suspend fun saveSettings(settings: AppSettingsEntity) = dao.saveSettings(settings)
    suspend fun addCustomer(customer: CustomerEntity) = dao.insertCustomer(customer)
    suspend fun deleteCustomer(customer: CustomerEntity) = dao.deleteCustomer(customer)
    suspend fun addSale(sale: SaleEntity) = dao.insertSale(sale)
    suspend fun deleteSale(sale: SaleEntity) = dao.deleteSale(sale)
    suspend fun addCollection(collection: CreditCollectionEntity) = dao.insertCollection(collection)
    suspend fun deleteCollection(collection: CreditCollectionEntity) = dao.deleteCollection(collection)
    suspend fun addMovement(movement: BalanceMovementEntity) = dao.insertMovement(movement)
    suspend fun deleteMovement(movement: BalanceMovementEntity) = dao.deleteMovement(movement)
    suspend fun saveClose(close: DailyCloseEntity) = dao.saveDailyClose(close)
    suspend fun deleteClose(close: DailyCloseEntity) = dao.deleteDailyClose(close)
}
