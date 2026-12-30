package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CoreLedgerDao {
    // Shop Profile
    @Query("SELECT * FROM shop_profiles WHERE ownerUid = :uid LIMIT 1")
    fun observeShopProfile(uid: String): Flow<ShopProfileEntity?>

    @Query("SELECT * FROM shop_profiles WHERE ownerUid = :uid LIMIT 1")
    suspend fun getShopProfile(uid: String): ShopProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShopProfile(profile: ShopProfileEntity)

    // Customers
    @Query("SELECT * FROM customers WHERE ownerUid = :uid AND archived = 0 ORDER BY name ASC")
    fun observeCustomers(uid: String): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE ownerUid = :uid ORDER BY name ASC")
    suspend fun getAllCustomers(uid: String): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id AND ownerUid = :uid LIMIT 1")
    suspend fun getCustomerById(uid: String, id: String): CustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomer(customer: CustomerEntity)

    // Suppliers
    @Query("SELECT * FROM suppliers WHERE ownerUid = :uid AND archived = 0 ORDER BY name ASC")
    fun observeSuppliers(uid: String): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers WHERE ownerUid = :uid ORDER BY name ASC")
    suspend fun getAllSuppliers(uid: String): List<SupplierEntity>

    @Query("SELECT * FROM suppliers WHERE id = :id AND ownerUid = :uid LIMIT 1")
    suspend fun getSupplierById(uid: String, id: String): SupplierEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplier(supplier: SupplierEntity)

    // Products & Variants
    @Query("SELECT * FROM products WHERE ownerUid = :uid AND archived = 0 ORDER BY name ASC")
    fun observeProducts(uid: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE ownerUid = :uid ORDER BY name ASC")
    suspend fun getAllProducts(uid: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id AND ownerUid = :uid LIMIT 1")
    suspend fun getProductById(uid: String, id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("SELECT * FROM product_variants WHERE ownerUid = :uid ORDER BY size ASC, color ASC")
    fun observeAllVariants(uid: String): Flow<List<ProductVariantEntity>>

    @Query("SELECT * FROM product_variants WHERE productId = :productId AND ownerUid = :uid ORDER BY size ASC, color ASC")
    suspend fun getVariantsForProduct(uid: String, productId: String): List<ProductVariantEntity>

    @Query("SELECT * FROM product_variants WHERE id = :id AND ownerUid = :uid LIMIT 1")
    suspend fun getVariantById(uid: String, id: String): ProductVariantEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVariant(variant: ProductVariantEntity)

    @Query("DELETE FROM product_variants WHERE id = :id AND ownerUid = :uid")
    suspend fun deleteVariant(uid: String, id: String)

    // Stock Movements
    @Query("SELECT * FROM stock_movements WHERE ownerUid = :uid ORDER BY movementDate DESC")
    fun observeStockMovements(uid: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE ownerUid = :uid ORDER BY movementDate DESC")
    suspend fun getAllStockMovements(uid: String): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(movement: StockMovementEntity)

    // Expense Categories
    @Query("SELECT * FROM expense_categories WHERE ownerUid = :uid ORDER BY isCustom ASC, name ASC")
    fun observeExpenseCategories(uid: String): Flow<List<ExpenseCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExpenseCategory(category: ExpenseCategoryEntity)
}

@Dao
interface TransactionDao {
    // Sales
    @Query("SELECT * FROM sales WHERE ownerUid = :uid ORDER BY saleDate DESC, createdAt DESC")
    fun observeSales(uid: String): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sales WHERE ownerUid = :uid ORDER BY saleDate DESC, createdAt DESC")
    suspend fun getAllSales(uid: String): List<SaleEntity>

    @Query("SELECT * FROM sales WHERE id = :id AND ownerUid = :uid LIMIT 1")
    suspend fun getSaleById(uid: String, id: String): SaleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSale(sale: SaleEntity)

    @Query("SELECT * FROM sale_items WHERE ownerUid = :uid")
    fun observeAllSaleItems(uid: String): Flow<List<SaleItemEntity>>

    @Query("SELECT * FROM sale_items WHERE ownerUid = :uid AND saleId = :saleId")
    suspend fun getSaleItems(uid: String, saleId: String): List<SaleItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaleItems(items: List<SaleItemEntity>)

    // Purchases
    @Query("SELECT * FROM purchases WHERE ownerUid = :uid ORDER BY purchaseDate DESC, createdAt DESC")
    fun observePurchases(uid: String): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases WHERE ownerUid = :uid ORDER BY purchaseDate DESC, createdAt DESC")
    suspend fun getAllPurchases(uid: String): List<PurchaseEntity>

    @Query("SELECT * FROM purchases WHERE id = :id AND ownerUid = :uid LIMIT 1")
    suspend fun getPurchaseById(uid: String, id: String): PurchaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPurchase(purchase: PurchaseEntity)

    @Query("SELECT * FROM purchase_items WHERE ownerUid = :uid")
    fun observeAllPurchaseItems(uid: String): Flow<List<PurchaseItemEntity>>

    @Query("SELECT * FROM purchase_items WHERE ownerUid = :uid AND purchaseId = :purchaseId")
    suspend fun getPurchaseItems(uid: String, purchaseId: String): List<PurchaseItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchaseItems(items: List<PurchaseItemEntity>)

    // Customer Payments
    @Query("SELECT * FROM customer_payments WHERE ownerUid = :uid ORDER BY paymentDate DESC")
    fun observeCustomerPayments(uid: String): Flow<List<CustomerPaymentEntity>>

    @Query("SELECT * FROM customer_payments WHERE ownerUid = :uid ORDER BY paymentDate DESC")
    suspend fun getAllCustomerPayments(uid: String): List<CustomerPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomerPayment(payment: CustomerPaymentEntity)

    // Supplier Payments
    @Query("SELECT * FROM supplier_payments WHERE ownerUid = :uid ORDER BY paymentDate DESC")
    fun observeSupplierPayments(uid: String): Flow<List<SupplierPaymentEntity>>

    @Query("SELECT * FROM supplier_payments WHERE ownerUid = :uid ORDER BY paymentDate DESC")
    suspend fun getAllSupplierPayments(uid: String): List<SupplierPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplierPayment(payment: SupplierPaymentEntity)

    // Expenses
    @Query("SELECT * FROM expenses WHERE ownerUid = :uid ORDER BY expenseDate DESC")
    fun observeExpenses(uid: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE ownerUid = :uid ORDER BY expenseDate DESC")
    suspend fun getAllExpenses(uid: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id AND ownerUid = :uid LIMIT 1")
    suspend fun getExpenseById(uid: String, id: String): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: ExpenseEntity)

    // Additional Income
    @Query("SELECT * FROM additional_incomes WHERE ownerUid = :uid ORDER BY incomeDate DESC")
    fun observeAdditionalIncomes(uid: String): Flow<List<AdditionalIncomeEntity>>

    @Query("SELECT * FROM additional_incomes WHERE ownerUid = :uid ORDER BY incomeDate DESC")
    suspend fun getAllAdditionalIncomes(uid: String): List<AdditionalIncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdditionalIncome(income: AdditionalIncomeEntity)

    // Daily Closings
    @Query("SELECT * FROM daily_closings WHERE ownerUid = :uid ORDER BY closingDate DESC")
    fun observeDailyClosings(uid: String): Flow<List<DailyClosingEntity>>

    @Query("SELECT * FROM daily_closings WHERE ownerUid = :uid ORDER BY closingDate DESC")
    suspend fun getAllDailyClosings(uid: String): List<DailyClosingEntity>

    @Query("SELECT * FROM daily_closings WHERE ownerUid = :uid AND dayKey = :dayKey LIMIT 1")
    suspend fun getDailyClosingByDay(uid: String, dayKey: String): DailyClosingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyClosing(closing: DailyClosingEntity)

    // Ledger & Audit
    @Query("SELECT * FROM ledger_entries WHERE ownerUid = :uid ORDER BY entryDate DESC, createdAt DESC")
    fun observeLedgerEntries(uid: String): Flow<List<LedgerEntryEntity>>

    @Query("SELECT * FROM ledger_entries WHERE ownerUid = :uid ORDER BY entryDate DESC, createdAt DESC")
    suspend fun getAllLedgerEntries(uid: String): List<LedgerEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLedgerEntries(entries: List<LedgerEntryEntity>)

    @Query("SELECT * FROM audit_logs WHERE ownerUid = :uid ORDER BY timestamp DESC")
    fun observeAuditLogs(uid: String): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    // Sync Queue
    @Query("SELECT * FROM sync_queue WHERE ownerUid = :uid AND status != 'SYNCED' ORDER BY updatedAt ASC")
    suspend fun getPendingSyncItems(uid: String): List<SyncQueueEntity>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE ownerUid = :uid AND status = 'PENDING'")
    fun observePendingSyncCount(uid: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE ownerUid = :uid AND status = 'FAILED'")
    fun observeFailedSyncCount(uid: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncItem(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = :status, retryCount = :retryCount, lastError = :lastError, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSyncItemStatus(id: String, status: String, retryCount: Int, lastError: String, updatedAt: Long)

    @Query("SELECT COUNT(*) FROM sales WHERE ownerUid = :uid")
    suspend fun countSales(uid: String): Int

    @Query("SELECT COUNT(*) FROM purchases WHERE ownerUid = :uid")
    suspend fun countPurchases(uid: String): Int
}
