package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object SyncStatus {
    const val PENDING = "PENDING"
    const val SYNCED = "SYNCED"
    const val FAILED = "FAILED"
}

object TxStatus {
    const val ACTIVE = "ACTIVE"
    const val RETURNED = "RETURNED"
    const val REVERSED = "REVERSED"
}

object PaymentType {
    const val CASH = "CASH"
    const val CREDIT = "CREDIT"
    const val PARTIAL = "PARTIAL"
    const val ADVANCE = "ADVANCE"
    const val DUE_COLLECTION = "DUE_COLLECTION"
    const val SUPPLIER_PAYMENT = "SUPPLIER_PAYMENT"
}

object StockMovementType {
    const val STOCK_IN = "STOCK_IN"
    const val STOCK_OUT = "STOCK_OUT"
    const val ADJUSTMENT = "ADJUSTMENT"
    const val SALE = "SALE"
    const val PURCHASE = "PURCHASE"
    const val SALE_RETURN = "SALE_RETURN"
    const val PURCHASE_RETURN = "PURCHASE_RETURN"
}

object LedgerAccount {
    const val SALES_REVENUE = "SALES_REVENUE"
    const val SALES_RETURN = "SALES_RETURN"
    const val RECEIVABLE = "RECEIVABLE"
    const val PAYABLE = "PAYABLE"
    const val PURCHASES = "PURCHASES"
    const val PURCHASE_RETURN = "PURCHASE_RETURN"
    const val COGS = "COGS"
    const val EXPENSE = "EXPENSE"
    const val ADDITIONAL_INCOME = "ADDITIONAL_INCOME"
    const val CASH = "CASH"
    const val INVENTORY = "INVENTORY"
    const val OPENING_EQUITY = "OPENING_EQUITY"
}

object DefaultCategories {
    val EXPENSE_CATEGORIES = listOf(
        "দোকান ভাড়া",
        "বিদ্যুৎ বিল",
        "কর্মচারীর বেতন",
        "পরিবহন খরচ",
        "খাবার খরচ",
        "দোকান মেরামত",
        "ইন্টারনেট বিল",
        "অন্যান্য খরচ"
    )

    val INCOME_CATEGORIES = listOf(
        "কমিশন",
        "সার্ভিস আয়",
        "অন্যান্য ব্যবসায়িক আয়"
    )

    val PRODUCT_CATEGORIES = listOf(
        "শাড়ি",
        "থ্রি-পিস",
        "পাঞ্জাবি",
        "শার্ট",
        "টি-শার্ট",
        "প্যান্ট",
        "লুঙ্গি",
        "শিশুদের পোশাক",
        "ওড়না / শাল",
        "অন্যান্য পোশাক"
    )

    val CLOTHING_SIZES = listOf("S", "M", "L", "XL", "XXL", "XXXL", "ফ্রি সাইজ")
    val CLOTHING_COLORS = listOf("সাদা", "কালো", "লাল", "নীল", "সবুজ", "হলুদ", "মেরুন", "গোলাপি", "আকাশি", "সোনালি")
}

// 1. ShopProfileEntity
@Entity(tableName = "shop_profiles")
data class ShopProfileEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val shopName: String,
    val ownerName: String = "",
    val address: String = "",
    val phone: String = "",
    val logoUri: String = "",
    val receiptFooter: String = "আমাদের দোকান থেকে কেনাকাটার জন্য ধন্যবাদ।",
    val openingCashPoisha: Long = 0L,
    val currency: String = "BDT",
    val dateFormat: String = "DD/MM/YYYY",
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 2. CustomerEntity
@Entity(
    tableName = "customers",
    indices = [Index("ownerUid"), Index("name")]
)
data class CustomerEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val phone: String = "",
    val address: String = "",
    val photoUri: String = "",
    /** Positive = customer owes shop (বাকি পাওনা); negative = advance credit */
    val openingBalancePoisha: Long = 0L,
    val notes: String = "",
    val archived: Boolean = false,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 3. SupplierEntity
@Entity(
    tableName = "suppliers",
    indices = [Index("ownerUid"), Index("name")]
)
data class SupplierEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val businessName: String = "",
    val phone: String = "",
    val address: String = "",
    /** Positive = shop owes supplier (দেনা); negative = advance paid */
    val openingPayablePoisha: Long = 0L,
    val notes: String = "",
    val archived: Boolean = false,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 4. ProductEntity
@Entity(
    tableName = "products",
    indices = [Index("ownerUid"), Index("name"), Index("supplierId")]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val code: String = "",
    val category: String = "অন্যান্য পোশাক",
    val purchasePricePoisha: Long = 0L,
    val sellingPricePoisha: Long = 0L,
    val weightedAvgCostPoisha: Long = 0L,
    val unit: String = "পিস",
    val quantity: Int = 0,
    val minStockLevel: Int = 5,
    val supplierId: String? = null,
    val imageUri: String = "",
    val description: String = "",
    val hasVariants: Boolean = false,
    val archived: Boolean = false,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 5. ProductVariantEntity (Size & Color combinations)
@Entity(
    tableName = "product_variants",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId"), Index("ownerUid"), Index("sku")]
)
data class ProductVariantEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val productId: String,
    val size: String,
    val color: String,
    val sku: String = "",
    val purchasePricePoisha: Long = 0L,
    val sellingPricePoisha: Long = 0L,
    val weightedAvgCostPoisha: Long = 0L,
    val quantity: Int = 0,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 6. SaleEntity
@Entity(
    tableName = "sales",
    indices = [Index("ownerUid"), Index("customerId"), Index("saleDate"), Index("invoiceNumber")]
)
data class SaleEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val invoiceNumber: String,
    val customerId: String? = null,
    val customerName: String = "নগদ কাস্টমার",
    val subtotalPoisha: Long,
    val discountPoisha: Long = 0L,
    val totalPoisha: Long,
    val paidPoisha: Long,
    val duePoisha: Long,
    val totalCostPoisha: Long = 0L,
    val paymentType: String = PaymentType.CASH,
    val saleDate: Long = System.currentTimeMillis(),
    val notes: String = "",
    val status: String = TxStatus.ACTIVE,
    val originalSaleId: String? = null,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 7. SaleItemEntity
@Entity(
    tableName = "sale_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleEntity::class,
            parentColumns = ["id"],
            childColumns = ["saleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("saleId"), Index("productId"), Index("ownerUid")]
)
data class SaleItemEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val saleId: String,
    val productId: String? = null,
    val variantId: String? = null,
    val productName: String,
    val variantLabel: String = "",
    val quantity: Int,
    val unitPricePoisha: Long,
    val unitCostPoisha: Long = 0L,
    val lineTotalPoisha: Long,
    val createdAt: Long = System.currentTimeMillis()
)

// 8. PurchaseEntity
@Entity(
    tableName = "purchases",
    indices = [Index("ownerUid"), Index("supplierId"), Index("purchaseDate"), Index("invoiceNumber")]
)
data class PurchaseEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val invoiceNumber: String,
    val supplierId: String? = null,
    val supplierName: String = "সাধারণ সরবরাহকারী",
    val subtotalPoisha: Long,
    val discountPoisha: Long = 0L,
    val totalPoisha: Long,
    val paidPoisha: Long,
    val payablePoisha: Long,
    val purchaseDate: Long = System.currentTimeMillis(),
    val notes: String = "",
    val status: String = TxStatus.ACTIVE,
    val originalPurchaseId: String? = null,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 9. PurchaseItemEntity
@Entity(
    tableName = "purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("purchaseId"), Index("productId"), Index("ownerUid")]
)
data class PurchaseItemEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val purchaseId: String,
    val productId: String? = null,
    val variantId: String? = null,
    val productName: String,
    val variantLabel: String = "",
    val quantity: Int,
    val unitCostPoisha: Long,
    val lineTotalPoisha: Long,
    val createdAt: Long = System.currentTimeMillis()
)

// 10. CustomerPaymentEntity
@Entity(
    tableName = "customer_payments",
    indices = [Index("ownerUid"), Index("customerId"), Index("paymentDate"), Index("saleId")]
)
data class CustomerPaymentEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val customerId: String,
    val customerName: String,
    val saleId: String? = null,
    val amountPoisha: Long,
    val paymentType: String = PaymentType.DUE_COLLECTION,
    val paymentDate: Long = System.currentTimeMillis(),
    val notes: String = "",
    val status: String = TxStatus.ACTIVE,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 11. SupplierPaymentEntity
@Entity(
    tableName = "supplier_payments",
    indices = [Index("ownerUid"), Index("supplierId"), Index("paymentDate"), Index("purchaseId")]
)
data class SupplierPaymentEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val supplierId: String,
    val supplierName: String,
    val purchaseId: String? = null,
    val amountPoisha: Long,
    val paymentType: String = PaymentType.SUPPLIER_PAYMENT,
    val paymentDate: Long = System.currentTimeMillis(),
    val notes: String = "",
    val status: String = TxStatus.ACTIVE,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 12. ExpenseEntity
@Entity(
    tableName = "expenses",
    indices = [Index("ownerUid"), Index("expenseDate"), Index("category")]
)
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val category: String,
    val amountPoisha: Long,
    val description: String = "",
    val receiptUri: String = "",
    val expenseDate: Long = System.currentTimeMillis(),
    val revisionCount: Int = 0,
    val status: String = TxStatus.ACTIVE,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 13. AdditionalIncomeEntity
@Entity(
    tableName = "additional_incomes",
    indices = [Index("ownerUid"), Index("incomeDate")]
)
data class AdditionalIncomeEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val category: String,
    val amountPoisha: Long,
    val description: String = "",
    val notes: String = "",
    val incomeDate: Long = System.currentTimeMillis(),
    val status: String = TxStatus.ACTIVE,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 14. StockMovementEntity
@Entity(
    tableName = "stock_movements",
    indices = [Index("ownerUid"), Index("productId"), Index("movementDate")]
)
data class StockMovementEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val productId: String,
    val variantId: String? = null,
    val productName: String,
    val variantLabel: String = "",
    val movementType: String,
    val quantityDelta: Int,
    val unitCostPoisha: Long = 0L,
    val referenceId: String? = null,
    val reason: String = "",
    val movementDate: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

// 15. DailyClosingEntity
@Entity(
    tableName = "daily_closings",
    indices = [Index("ownerUid"), Index("dayKey", unique = true)]
)
data class DailyClosingEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val dayKey: String,
    val closingDate: Long,
    val openingCashPoisha: Long,
    val totalSalesPoisha: Long,
    val cashSalesPoisha: Long,
    val creditSalesPoisha: Long,
    val duesCollectedPoisha: Long,
    val totalPurchasesPoisha: Long,
    val supplierPaymentsPoisha: Long,
    val totalExpensesPoisha: Long,
    val additionalIncomePoisha: Long,
    val netCashMovementPoisha: Long,
    val expectedCashPoisha: Long,
    val actualCashPoisha: Long,
    val variancePoisha: Long,
    val notes: String = "",
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// 16. LedgerEntryEntity (Immutable double-effect journal entries)
@Entity(
    tableName = "ledger_entries",
    indices = [Index("ownerUid"), Index("referenceId"), Index("account"), Index("entryDate")]
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val entryDate: Long,
    val account: String,
    val debitPoisha: Long = 0L,
    val creditPoisha: Long = 0L,
    val partyId: String? = null,
    val referenceType: String,
    val referenceId: String,
    val description: String,
    val isReversal: Boolean = false,
    val syncStatus: String = SyncStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

// 17. AuditLogEntity
@Entity(
    tableName = "audit_logs",
    indices = [Index("ownerUid"), Index("entityId"), Index("timestamp")]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val entityType: String,
    val entityId: String,
    val action: String,
    val summary: String,
    val beforeAmountPoisha: Long = 0L,
    val afterAmountPoisha: Long = 0L,
    val reason: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val syncStatus: String = SyncStatus.PENDING
)

// 18. SyncQueueEntity
@Entity(
    tableName = "sync_queue",
    indices = [Index("ownerUid"), Index("status"), Index(value = ["ownerUid", "entityType", "entityId"], unique = true)]
)
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val status: String = SyncStatus.PENDING,
    val retryCount: Int = 0,
    val lastError: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

// 19. ExpenseCategoryEntity (Supports custom expense categories seamlessly)
@Entity(
    tableName = "expense_categories",
    indices = [Index("ownerUid"), Index(value = ["ownerUid", "name"], unique = true)]
)
data class ExpenseCategoryEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val isCustom: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
