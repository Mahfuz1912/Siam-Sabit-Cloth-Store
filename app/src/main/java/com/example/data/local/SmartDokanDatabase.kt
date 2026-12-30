package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ShopProfileEntity::class,
        CustomerEntity::class,
        SupplierEntity::class,
        ProductEntity::class,
        ProductVariantEntity::class,
        SaleEntity::class,
        SaleItemEntity::class,
        PurchaseEntity::class,
        PurchaseItemEntity::class,
        CustomerPaymentEntity::class,
        SupplierPaymentEntity::class,
        ExpenseEntity::class,
        AdditionalIncomeEntity::class,
        StockMovementEntity::class,
        DailyClosingEntity::class,
        LedgerEntryEntity::class,
        AuditLogEntity::class,
        SyncQueueEntity::class,
        ExpenseCategoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmartDokanDatabase : RoomDatabase() {
    abstract fun coreLedgerDao(): CoreLedgerDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: SmartDokanDatabase? = null

        fun getInstance(context: Context): SmartDokanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartDokanDatabase::class.java,
                    "smart_dokan.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
