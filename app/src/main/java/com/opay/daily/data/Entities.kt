package com.opay.daily.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val openingDate: String,
    val openingCash: Double,
    val openingMachine: Double,
    val openingCredit: Double,
)

@Entity(
    tableName = "customers",
    indices = [Index(value = ["name"], unique = true)]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: Int?,
    val name: String,
    val openingBalance: Double = 0.0,
    val notes: String = "",
    val active: Boolean = true,
)

@Entity(tableName = "sales", indices = [Index("date")])
data class SaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val customerOrService: String,
    val paymentType: String,
    val cost: Double,
    val salePrice: Double,
    val customerPayment: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "credit_collections",
    indices = [Index("date"), Index("customerId")]
)
data class CreditCollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val customerId: Long,
    val amount: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "balance_movements", indices = [Index("date")])
data class BalanceMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val type: String,
    val amount: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "daily_closes",
    indices = [Index(value = ["date"], unique = true)]
)
data class DailyCloseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val actualCash: Double,
    val actualMachine: Double,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)
