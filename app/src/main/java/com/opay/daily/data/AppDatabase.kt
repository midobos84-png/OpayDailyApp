package com.opay.daily.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AppSettingsEntity::class,
        CustomerEntity::class,
        SaleEntity::class,
        CreditCollectionEntity::class,
        BalanceMovementEntity::class,
        DailyCloseEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "opay_daily.db"
            ).addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    seed(db)
                }
            }).build().also { instance = it }
        }

        private fun seed(db: SupportSQLiteDatabase) {
            db.execSQL(
                "INSERT INTO app_settings(id, openingDate, openingCash, openingMachine, openingCredit) " +
                    "VALUES(1, '2026-06-20', 314.0, 1350.8, 280.0)"
            )

            db.execSQL(
                "INSERT INTO customers(id, code, name, openingBalance, notes, active) " +
                    "VALUES(1, 1, 'زيكا', 0.0, '', 1)"
            )
            db.execSQL(
                "INSERT INTO customers(id, code, name, openingBalance, notes, active) " +
                    "VALUES(2, 2, 'زكريا', 105.0, '', 1)"
            )
            db.execSQL(
                "INSERT INTO customers(id, code, name, openingBalance, notes, active) " +
                    "VALUES(3, 3, 'رصيد سابق غير موزع', 175.0, 'يمكن استبداله باسم العميل الصحيح', 1)"
            )

            db.execSQL("INSERT INTO sales(date, customerOrService, paymentType, cost, salePrice, customerPayment, notes, createdAt) VALUES('2026-06-20','كارت','نقدي',100,100,0,'',1)")
            db.execSQL("INSERT INTO sales(date, customerOrService, paymentType, cost, salePrice, customerPayment, notes, createdAt) VALUES('2026-06-20','كارت','نقدي',19,20,0,'',2)")
            db.execSQL("INSERT INTO sales(date, customerOrService, paymentType, cost, salePrice, customerPayment, notes, createdAt) VALUES('2026-06-20','كارت','نقدي',30,30,0,'',3)")
            db.execSQL("INSERT INTO sales(date, customerOrService, paymentType, cost, salePrice, customerPayment, notes, createdAt) VALUES('2026-06-21','كارت','نقدي',22.5,25,0,'',4)")

            db.execSQL("INSERT INTO credit_collections(date, customerId, amount, notes, createdAt) VALUES('2026-06-20',2,35,'',1)")

            db.execSQL("INSERT INTO balance_movements(date, type, amount, notes, createdAt) VALUES('2026-06-20','عمولة',1.66,'',1)")
            db.execSQL("INSERT INTO balance_movements(date, type, amount, notes, createdAt) VALUES('2026-06-21','صيانة',6.0,'',2)")
            db.execSQL("INSERT INTO balance_movements(date, type, amount, notes, createdAt) VALUES('2026-06-21','عمولة',0.73,'',3)")
        }
    }
}
