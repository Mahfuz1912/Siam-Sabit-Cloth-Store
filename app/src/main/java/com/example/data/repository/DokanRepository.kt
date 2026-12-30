package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import com.example.data.prefs.AppPreferences
import com.example.data.remote.FirestoreSyncService
import com.example.domain.AccountingEngine
import com.example.domain.DokanSnapshot
import com.example.util.BengaliFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class LineItemDraft(
    val id: String = UUID.randomUUID().toString(),
    val productId: String? = null,
    val variantId: String? = null,
    val productName: String,
    val variantLabel: String = "",
    val quantity: Int,
    val unitPricePoisha: Long,
    val unitCostPoisha: Long = 0L
) {
    val lineTotalPoisha: Long get() = quantity.toLong() * unitPricePoisha
}

data class SyncRunResult(
    val pushedCount: Int,
    val failedCount: Int,
    val lastError: String = ""
)

class DokanRepository(
    private val db: SmartDokanDatabase,
    private val syncService: FirestoreSyncService,
    private val prefs: AppPreferences
) {
    private val core = db.coreLedgerDao()
    private val tx = db.transactionDao()

    private fun newId(): String = UUID.randomUUID().toString()

    private suspend fun enqueue(ownerUid: String, entityType: String, entityId: String, operation: String = "UPSERT") {
        tx.upsertSyncItem(
            SyncQueueEntity(
                id = "${entityType}_${entityId}",
                ownerUid = ownerUid,
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                status = SyncStatus.PENDING,
                retryCount = 0,
                lastError = "",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Reactive full snapshot flow combining Room tables safely for real-time accounting recomputation.
     */
    fun observeSnapshot(uid: String): Flow<DokanSnapshot> {
        val groupA = combine(
            core.observeShopProfile(uid),
            core.observeCustomers(uid),
            core.observeSuppliers(uid),
            core.observeProducts(uid),
            core.observeAllVariants(uid)
        ) { shop, customers, suppliers, products, variants ->
            DokanSnapshot(
                shopProfile = shop,
                customers = customers,
                suppliers = suppliers,
                products = products,
                variants = variants
            )
        }

        val groupB = combine(
            tx.observeSales(uid),
            tx.observeAllSaleItems(uid),
            tx.observePurchases(uid),
            tx.observeAllPurchaseItems(uid),
            tx.observeCustomerPayments(uid)
        ) { sales, saleItems, purchases, purchaseItems, custPays ->
            DokanSnapshot(
                sales = sales,
                saleItems = saleItems,
                purchases = purchases,
                purchaseItems = purchaseItems,
                customerPayments = custPays
            )
        }

        val groupC = combine(
            tx.observeSupplierPayments(uid),
            tx.observeExpenses(uid),
            tx.observeAdditionalIncomes(uid),
            core.observeStockMovements(uid),
            tx.observeDailyClosings(uid)
        ) { suppPays, expenses, incomes, stockMoves, closings ->
            DokanSnapshot(
                supplierPayments = suppPays,
                expenses = expenses,
                additionalIncomes = incomes,
                stockMovements = stockMoves,
                dailyClosings = closings
            )
        }

        val groupD = combine(
            tx.observeLedgerEntries(uid),
            tx.observeAuditLogs(uid),
            core.observeExpenseCategories(uid),
            tx.observePendingSyncCount(uid),
            tx.observeFailedSyncCount(uid)
        ) { ledger, audits, cats, pending, failed ->
            DokanSnapshot(
                ledgerEntries = ledger,
                auditLogs = audits,
                expenseCategories = cats,
                pendingSyncCount = pending,
                failedSyncCount = failed
            )
        }

        return combine(groupA, groupB, groupC, groupD) { a, b, c, d ->
            DokanSnapshot(
                shopProfile = a.shopProfile,
                customers = a.customers,
                suppliers = a.suppliers,
                products = a.products,
                variants = a.variants,
                sales = b.sales,
                saleItems = b.saleItems,
                purchases = b.purchases,
                purchaseItems = b.purchaseItems,
                customerPayments = b.customerPayments,
                supplierPayments = c.supplierPayments,
                expenses = c.expenses,
                additionalIncomes = c.additionalIncomes,
                stockMovements = c.stockMovements,
                dailyClosings = c.dailyClosings,
                ledgerEntries = d.ledgerEntries,
                auditLogs = d.auditLogs,
                expenseCategories = d.expenseCategories,
                pendingSyncCount = d.pendingSyncCount,
                failedSyncCount = d.failedSyncCount
            )
        }
    }

    // --- Shop Profile ---
    suspend fun saveShopProfile(
        ownerUid: String,
        shopName: String,
        ownerName: String,
        address: String,
        phone: String,
        logoUri: String,
        receiptFooter: String,
        openingCashPoisha: Long
    ): Result<ShopProfileEntity> = runCatching {
        val now = System.currentTimeMillis()
        val existing = core.getShopProfile(ownerUid)
        val entity = ShopProfileEntity(
            id = existing?.id ?: "profile_$ownerUid",
            ownerUid = ownerUid,
            shopName = shopName.trim(),
            ownerName = ownerName.trim(),
            address = address.trim(),
            phone = phone.trim(),
            logoUri = logoUri,
            receiptFooter = receiptFooter.trim().ifBlank { "আমাদের দোকান থেকে কেনাকাটার জন্য ধন্যবাদ।" },
            openingCashPoisha = maxOf(0L, openingCashPoisha),
            syncStatus = SyncStatus.PENDING,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        db.withTransaction {
            core.upsertShopProfile(entity)
            enqueue(ownerUid, "shopProfiles", entity.id)
        }
        entity
    }

    // --- Customers ---
    suspend fun saveCustomer(
        ownerUid: String,
        existingId: String? = null,
        name: String,
        phone: String,
        address: String,
        photoUri: String,
        openingBalancePoisha: Long,
        notes: String
    ): Result<CustomerEntity> = runCatching {
        val now = System.currentTimeMillis()
        val prev = existingId?.let { core.getCustomerById(ownerUid, it) }
        val entity = CustomerEntity(
            id = prev?.id ?: newId(),
            ownerUid = ownerUid,
            name = name.trim(),
            phone = phone.trim(),
            address = address.trim(),
            photoUri = photoUri,
            openingBalancePoisha = openingBalancePoisha,
            notes = notes.trim(),
            archived = prev?.archived ?: false,
            syncStatus = SyncStatus.PENDING,
            createdAt = prev?.createdAt ?: now,
            updatedAt = now
        )
        db.withTransaction {
            core.upsertCustomer(entity)
            if (prev == null && openingBalancePoisha != 0L) {
                val entry = LedgerEntryEntity(
                    id = newId(),
                    ownerUid = ownerUid,
                    entryDate = now,
                    account = LedgerAccount.RECEIVABLE,
                    debitPoisha = if (openingBalancePoisha > 0L) openingBalancePoisha else 0L,
                    creditPoisha = if (openingBalancePoisha < 0L) -openingBalancePoisha else 0L,
                    partyId = entity.id,
                    referenceType = "OPENING_CUSTOMER",
                    referenceId = entity.id,
                    description = "কাস্টমারের প্রারম্ভিক জের: ${entity.name}"
                )
                tx.insertLedgerEntries(listOf(entry))
                enqueue(ownerUid, "ledgerEntries", entry.id)
            }
            enqueue(ownerUid, "customers", entity.id)
        }
        entity
    }

    suspend fun recordCustomerPayment(
        ownerUid: String,
        customerId: String,
        customerName: String,
        amountPoisha: Long,
        isAdvance: Boolean,
        paymentDate: Long = System.currentTimeMillis(),
        notes: String = "",
        saleId: String? = null
    ): Result<CustomerPaymentEntity> = runCatching {
        require(amountPoisha > 0L) { "টাকার পরিমাণ শূন্যের বেশি হতে হবে।" }
        val now = System.currentTimeMillis()
        val entity = CustomerPaymentEntity(
            id = newId(),
            ownerUid = ownerUid,
            customerId = customerId,
            customerName = customerName,
            saleId = saleId,
            amountPoisha = amountPoisha,
            paymentType = if (isAdvance) PaymentType.ADVANCE else PaymentType.DUE_COLLECTION,
            paymentDate = paymentDate,
            notes = notes.trim(),
            status = TxStatus.ACTIVE,
            syncStatus = SyncStatus.PENDING,
            createdAt = now,
            updatedAt = now
        )
        // Due collection NEVER creates sales revenue! Debit Cash, Credit Receivable.
        val cashEntry = LedgerEntryEntity(
            id = newId(), ownerUid = ownerUid, entryDate = paymentDate,
            account = LedgerAccount.CASH, debitPoisha = amountPoisha,
            partyId = customerId, referenceType = "CUSTOMER_PAYMENT", referenceId = entity.id,
            description = if (isAdvance) "অগ্রিম গ্রহণ · $customerName" else "বাকি আদায় · $customerName"
        )
        val recEntry = LedgerEntryEntity(
            id = newId(), ownerUid = ownerUid, entryDate = paymentDate,
            account = LedgerAccount.RECEIVABLE, creditPoisha = amountPoisha,
            partyId = customerId, referenceType = "CUSTOMER_PAYMENT", referenceId = entity.id,
            description = if (isAdvance) "অগ্রিম জমা · $customerName" else "বাকি সমন্বয় · $customerName"
        )
        db.withTransaction {
            tx.upsertCustomerPayment(entity)
            tx.insertLedgerEntries(listOf(cashEntry, recEntry))
            enqueue(ownerUid, "customerPayments", entity.id)
            enqueue(ownerUid, "ledgerEntries", cashEntry.id)
            enqueue(ownerUid, "ledgerEntries", recEntry.id)
        }
        entity
    }

    // --- Suppliers ---
    suspend fun saveSupplier(
        ownerUid: String,
        existingId: String? = null,
        name: String,
        businessName: String,
        phone: String,
        address: String,
        openingPayablePoisha: Long,
        notes: String
    ): Result<SupplierEntity> = runCatching {
        val now = System.currentTimeMillis()
        val prev = existingId?.let { core.getSupplierById(ownerUid, it) }
        val entity = SupplierEntity(
            id = prev?.id ?: newId(),
            ownerUid = ownerUid,
            name = name.trim(),
            businessName = businessName.trim(),
            phone = phone.trim(),
            address = address.trim(),
            openingPayablePoisha = openingPayablePoisha,
            notes = notes.trim(),
            archived = prev?.archived ?: false,
            syncStatus = SyncStatus.PENDING,
            createdAt = prev?.createdAt ?: now,
            updatedAt = now
        )
        db.withTransaction {
            core.upsertSupplier(entity)
            if (prev == null && openingPayablePoisha != 0L) {
                val entry = LedgerEntryEntity(
                    id = newId(),
                    ownerUid = ownerUid,
                    entryDate = now,
                    account = LedgerAccount.PAYABLE,
                    creditPoisha = if (openingPayablePoisha > 0L) openingPayablePoisha else 0L,
                    debitPoisha = if (openingPayablePoisha < 0L) -openingPayablePoisha else 0L,
                    partyId = entity.id,
                    referenceType = "OPENING_SUPPLIER",
                    referenceId = entity.id,
                    description = "সরবরাহকারীর প্রারম্ভিক দেনা: ${entity.name}"
                )
                tx.insertLedgerEntries(listOf(entry))
                enqueue(ownerUid, "ledgerEntries", entry.id)
            }
            enqueue(ownerUid, "suppliers", entity.id)
        }
        entity
    }

    suspend fun recordSupplierPayment(
        ownerUid: String,
        supplierId: String,
        supplierName: String,
        amountPoisha: Long,
        isAdvance: Boolean,
        paymentDate: Long = System.currentTimeMillis(),
        notes: String = "",
        purchaseId: String? = null
    ): Result<SupplierPaymentEntity> = runCatching {
        require(amountPoisha > 0L) { "টাকার পরিমাণ শূন্যের বেশি হতে হবে।" }
        val now = System.currentTimeMillis()
        val entity = SupplierPaymentEntity(
            id = newId(),
            ownerUid = ownerUid,
            supplierId = supplierId,
            supplierName = supplierName,
            purchaseId = purchaseId,
            amountPoisha = amountPoisha,
            paymentType = if (isAdvance) PaymentType.ADVANCE else PaymentType.SUPPLIER_PAYMENT,
            paymentDate = paymentDate,
            notes = notes.trim(),
            status = TxStatus.ACTIVE,
            syncStatus = SyncStatus.PENDING,
            createdAt = now,
            updatedAt = now
        )
        // Supplier debt repayment NEVER counts as a new purchase! Debit Payable, Credit Cash.
        val payableEntry = LedgerEntryEntity(
            id = newId(), ownerUid = ownerUid, entryDate = paymentDate,
            account = LedgerAccount.PAYABLE, debitPoisha = amountPoisha,
            partyId = supplierId, referenceType = "SUPPLIER_PAYMENT", referenceId = entity.id,
            description = if (isAdvance) "পাইকারকে অগ্রিম প্রদান · $supplierName" else "দেনা পরিশোধ · $supplierName"
        )
        val cashEntry = LedgerEntryEntity(
            id = newId(), ownerUid = ownerUid, entryDate = paymentDate,
            account = LedgerAccount.CASH, creditPoisha = amountPoisha,
            partyId = supplierId, referenceType = "SUPPLIER_PAYMENT", referenceId = entity.id,
            description = "টাকা প্রদান · $supplierName"
        )
        db.withTransaction {
            tx.upsertSupplierPayment(entity)
            tx.insertLedgerEntries(listOf(payableEntry, cashEntry))
            enqueue(ownerUid, "supplierPayments", entity.id)
            enqueue(ownerUid, "ledgerEntries", payableEntry.id)
            enqueue(ownerUid, "ledgerEntries", cashEntry.id)
        }
        entity
    }

    // --- Products & Optional Variants ---
    suspend fun saveProduct(
        ownerUid: String,
        existingId: String? = null,
        name: String,
        code: String,
        category: String,
        purchasePricePoisha: Long,
        sellingPricePoisha: Long,
        unit: String,
        quantity: Int,
        minStockLevel: Int,
        supplierId: String?,
        imageUri: String,
        description: String,
        variants: List<ProductVariantEntity> = emptyList()
    ): Result<ProductEntity> = runCatching {
        val now = System.currentTimeMillis()
        val prev = existingId?.let { core.getProductById(ownerUid, it) }
        val prodId = prev?.id ?: newId()
        val hasVariants = variants.isNotEmpty()
        val totalQty = if (hasVariants) variants.sumOf { maxOf(0, it.quantity) } else maxOf(0, quantity)
        val wAvg = prev?.weightedAvgCostPoisha?.takeIf { it > 0L } ?: purchasePricePoisha

        val entity = ProductEntity(
            id = prodId,
            ownerUid = ownerUid,
            name = name.trim(),
            code = code.trim(),
            category = category.trim().ifBlank { "অন্যান্য পোশাক" },
            purchasePricePoisha = maxOf(0L, purchasePricePoisha),
            sellingPricePoisha = maxOf(0L, sellingPricePoisha),
            weightedAvgCostPoisha = wAvg,
            unit = unit.trim().ifBlank { "পিস" },
            quantity = totalQty,
            minStockLevel = maxOf(0, minStockLevel),
            supplierId = supplierId,
            imageUri = imageUri,
            description = description.trim(),
            hasVariants = hasVariants,
            archived = prev?.archived ?: false,
            syncStatus = SyncStatus.PENDING,
            createdAt = prev?.createdAt ?: now,
            updatedAt = now
        )
        db.withTransaction {
            core.upsertProduct(entity)
            if (hasVariants) {
                variants.forEach { v ->
                    core.upsertVariant(
                        v.copy(
                            ownerUid = ownerUid,
                            productId = prodId,
                            weightedAvgCostPoisha = if (v.weightedAvgCostPoisha > 0L) v.weightedAvgCostPoisha else v.purchasePricePoisha,
                            updatedAt = now
                        )
                    )
                }
            }
            enqueue(ownerUid, "products", entity.id)
        }
        entity
    }

    suspend fun archiveProduct(ownerUid: String, productId: String): Result<Unit> = runCatching {
        val prev = core.getProductById(ownerUid, productId) ?: return@runCatching
        val updated = prev.copy(archived = true, updatedAt = System.currentTimeMillis(), syncStatus = SyncStatus.PENDING)
        db.withTransaction {
            core.upsertProduct(updated)
            enqueue(ownerUid, "products", updated.id)
        }
    }

    suspend fun adjustStock(
        ownerUid: String,
        productId: String,
        variantId: String?,
        quantityDelta: Int,
        movementType: String,
        reason: String
    ): Result<Unit> = runCatching {
        require(quantityDelta != 0) { "স্টক পরিবর্তনের সংখ্যা শূন্য হতে পারে না।" }
        val now = System.currentTimeMillis()
        db.withTransaction {
            val product = core.getProductById(ownerUid, productId) ?: error("পণ্য পাওয়া যায়নি")
            var variantLabel = ""
            if (variantId != null) {
                val variant = core.getVariantById(ownerUid, variantId) ?: error("ভ্যারিয়েন্ট পাওয়া যায়নি")
                val newQty = maxOf(0, variant.quantity + quantityDelta)
                core.upsertVariant(variant.copy(quantity = newQty, updatedAt = now, syncStatus = SyncStatus.PENDING))
                variantLabel = "${variant.size} / ${variant.color}"
                val allVars = core.getVariantsForProduct(ownerUid, productId)
                core.upsertProduct(product.copy(quantity = allVars.sumOf { it.quantity }, updatedAt = now, syncStatus = SyncStatus.PENDING))
            } else {
                val newQty = maxOf(0, product.quantity + quantityDelta)
                core.upsertProduct(product.copy(quantity = newQty, updatedAt = now, syncStatus = SyncStatus.PENDING))
            }
            core.insertStockMovement(
                StockMovementEntity(
                    id = newId(),
                    ownerUid = ownerUid,
                    productId = productId,
                    variantId = variantId,
                    productName = product.name,
                    variantLabel = variantLabel,
                    movementType = movementType,
                    quantityDelta = quantityDelta,
                    unitCostPoisha = product.weightedAvgCostPoisha,
                    reason = reason.trim().ifBlank { "হাতে স্টক সমন্বয়" },
                    movementDate = now
                )
            )
            enqueue(ownerUid, "products", product.id)
        }
    }

    // --- Sales ---
    suspend fun createSale(
        ownerUid: String,
        customerId: String?,
        customerName: String,
        items: List<LineItemDraft>,
        discountPoisha: Long,
        paidPoisha: Long,
        saleDate: Long = System.currentTimeMillis(),
        notes: String = "",
        stockManagementEnabled: Boolean
    ): Result<SaleEntity> = runCatching {
        require(items.isNotEmpty()) { "কমপক্ষে একটি পণ্য যোগ করুন।" }
        val subtotal = items.sumOf { it.lineTotalPoisha }
        val (total, safePaid, rawDue) = AccountingEngine.calculateSaleTotals(subtotal, discountPoisha, paidPoisha)
        if (rawDue > 0L && customerId.isNullOrBlank()) {
            throw IllegalArgumentException("বাকি বিক্রির জন্য একজন কাস্টমার নির্বাচন করুন।")
        }
        val paymentType = when {
            rawDue <= 0L -> PaymentType.CASH
            safePaid == 0L -> PaymentType.CREDIT
            else -> PaymentType.PARTIAL
        }
        val now = System.currentTimeMillis()
        val seq = tx.countSales(ownerUid) + 1L
        val invoiceNo = BengaliFormat.formatInvoiceNumber("বিক্রি", seq)
        val saleId = newId()

        val builtItems = mutableListOf<SaleItemEntity>()
        var totalCost = 0L

        db.withTransaction {
            for (draft in items) {
                var effectiveUnitCost = draft.unitCostPoisha
                if (draft.productId != null) {
                    val product = core.getProductById(ownerUid, draft.productId)
                    if (product != null) {
                        if (draft.variantId != null) {
                            val variant = core.getVariantById(ownerUid, draft.variantId)
                            if (variant != null) {
                                effectiveUnitCost = if (variant.weightedAvgCostPoisha > 0L) variant.weightedAvgCostPoisha else variant.purchasePricePoisha
                                if (stockManagementEnabled) {
                                    core.upsertVariant(
                                        variant.copy(
                                            quantity = maxOf(0, variant.quantity - draft.quantity),
                                            updatedAt = now,
                                            syncStatus = SyncStatus.PENDING
                                        )
                                    )
                                    val sumQty = core.getVariantsForProduct(ownerUid, product.id).sumOf { it.quantity }
                                    core.upsertProduct(product.copy(quantity = sumQty, updatedAt = now, syncStatus = SyncStatus.PENDING))
                                    core.insertStockMovement(
                                        StockMovementEntity(
                                            id = newId(), ownerUid = ownerUid, productId = product.id,
                                            variantId = variant.id, productName = product.name,
                                            variantLabel = draft.variantLabel,
                                            movementType = StockMovementType.SALE,
                                            quantityDelta = -draft.quantity,
                                            unitCostPoisha = effectiveUnitCost,
                                            referenceId = saleId,
                                            reason = "বিক্রি: $invoiceNo",
                                            movementDate = saleDate
                                        )
                                    )
                                    enqueue(ownerUid, "products", product.id)
                                }
                            }
                        } else {
                            if (effectiveUnitCost <= 0L) {
                                effectiveUnitCost = if (product.weightedAvgCostPoisha > 0L) product.weightedAvgCostPoisha else product.purchasePricePoisha
                            }
                            if (stockManagementEnabled) {
                                core.upsertProduct(
                                    product.copy(
                                        quantity = maxOf(0, product.quantity - draft.quantity),
                                        updatedAt = now,
                                        syncStatus = SyncStatus.PENDING
                                    )
                                )
                                core.insertStockMovement(
                                    StockMovementEntity(
                                        id = newId(), ownerUid = ownerUid, productId = product.id,
                                        productName = product.name,
                                        movementType = StockMovementType.SALE,
                                        quantityDelta = -draft.quantity,
                                        unitCostPoisha = effectiveUnitCost,
                                        referenceId = saleId,
                                        reason = "বিক্রি: $invoiceNo",
                                        movementDate = saleDate
                                    )
                                )
                                enqueue(ownerUid, "products", product.id)
                            }
                        }
                    }
                }
                val itemEntity = SaleItemEntity(
                    id = newId(),
                    ownerUid = ownerUid,
                    saleId = saleId,
                    productId = draft.productId,
                    variantId = draft.variantId,
                    productName = draft.productName.trim(),
                    variantLabel = draft.variantLabel,
                    quantity = draft.quantity,
                    unitPricePoisha = draft.unitPricePoisha,
                    unitCostPoisha = effectiveUnitCost,
                    lineTotalPoisha = draft.lineTotalPoisha,
                    createdAt = now
                )
                totalCost += draft.quantity.toLong() * effectiveUnitCost
                builtItems.add(itemEntity)
            }

            val sale = SaleEntity(
                id = saleId,
                ownerUid = ownerUid,
                invoiceNumber = invoiceNo,
                customerId = customerId,
                customerName = customerName.ifBlank { "নগদ কাস্টমার" },
                subtotalPoisha = subtotal,
                discountPoisha = discountPoisha.coerceIn(0L, subtotal),
                totalPoisha = total,
                paidPoisha = safePaid,
                duePoisha = rawDue,
                totalCostPoisha = totalCost,
                paymentType = paymentType,
                saleDate = saleDate,
                notes = notes.trim(),
                status = TxStatus.ACTIVE,
                syncStatus = SyncStatus.PENDING,
                createdAt = now,
                updatedAt = now
            )

            tx.upsertSale(sale)
            tx.insertSaleItems(builtItems)

            val entries = mutableListOf<LedgerEntryEntity>()
            entries.add(
                LedgerEntryEntity(
                    id = newId(), ownerUid = ownerUid, entryDate = saleDate,
                    account = LedgerAccount.SALES_REVENUE, creditPoisha = total,
                    partyId = customerId, referenceType = "SALE", referenceId = saleId,
                    description = "বিক্রি ($invoiceNo) · ${sale.customerName}"
                )
            )
            val cashReceived = minOf(safePaid, total)
            if (cashReceived > 0L) {
                entries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = saleDate,
                        account = LedgerAccount.CASH, debitPoisha = cashReceived,
                        partyId = customerId, referenceType = "SALE", referenceId = saleId,
                        description = "নগদ বিক্রি প্রাপ্তি ($invoiceNo)"
                    )
                )
            }
            if (rawDue > 0L) {
                entries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = saleDate,
                        account = LedgerAccount.RECEIVABLE, debitPoisha = rawDue,
                        partyId = customerId, referenceType = "SALE", referenceId = saleId,
                        description = "বাকি বিক্রি ($invoiceNo) · ${sale.customerName}"
                    )
                )
            } else if (rawDue < 0L) {
                entries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = saleDate,
                        account = LedgerAccount.RECEIVABLE, creditPoisha = -rawDue,
                        partyId = customerId, referenceType = "SALE", referenceId = saleId,
                        description = "বিক্রির সময় অতিরিক্ত/অগ্রিম জমা ($invoiceNo)"
                    )
                )
            }
            if (totalCost > 0L) {
                entries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = saleDate,
                        account = LedgerAccount.COGS, debitPoisha = totalCost,
                        partyId = customerId, referenceType = "SALE", referenceId = saleId,
                        description = "বিক্রীত পণ্যের খরচ ($invoiceNo)"
                    )
                )
            }
            tx.insertLedgerEntries(entries)
            enqueue(ownerUid, "sales", sale.id)
            entries.forEach { enqueue(ownerUid, "ledgerEntries", it.id) }
            sale
        }
    }

    suspend fun returnSale(
        ownerUid: String,
        saleId: String,
        reason: String,
        stockManagementEnabled: Boolean
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val sale = tx.getSaleById(ownerUid, saleId) ?: error("বিক্রি পাওয়া যায়নি")
            if (sale.status != TxStatus.ACTIVE) error("এই বিক্রিটি ইতিমধ্যে ফেরত বা বাতিল করা হয়েছে।")
            val items = tx.getSaleItems(ownerUid, saleId)

            val updated = sale.copy(status = TxStatus.RETURNED, updatedAt = now, syncStatus = SyncStatus.PENDING)
            tx.upsertSale(updated)

            if (stockManagementEnabled) {
                for (item in items) {
                    if (item.productId != null) {
                        val product = core.getProductById(ownerUid, item.productId) ?: continue
                        if (item.variantId != null) {
                            val variant = core.getVariantById(ownerUid, item.variantId)
                            if (variant != null) {
                                core.upsertVariant(variant.copy(quantity = variant.quantity + item.quantity, updatedAt = now))
                                val sumQty = core.getVariantsForProduct(ownerUid, product.id).sumOf { it.quantity }
                                core.upsertProduct(product.copy(quantity = sumQty, updatedAt = now))
                            }
                        } else {
                            core.upsertProduct(product.copy(quantity = product.quantity + item.quantity, updatedAt = now))
                        }
                        core.insertStockMovement(
                            StockMovementEntity(
                                id = newId(), ownerUid = ownerUid, productId = product.id,
                                variantId = item.variantId, productName = item.productName,
                                variantLabel = item.variantLabel,
                                movementType = StockMovementType.SALE_RETURN,
                                quantityDelta = item.quantity,
                                unitCostPoisha = item.unitCostPoisha,
                                referenceId = sale.id,
                                reason = "বিক্রি ফেরত: ${sale.invoiceNumber}",
                                movementDate = now
                            )
                        )
                        enqueue(ownerUid, "products", product.id)
                    }
                }
            }

            val revEntries = mutableListOf(
                LedgerEntryEntity(
                    id = newId(), ownerUid = ownerUid, entryDate = now,
                    account = LedgerAccount.SALES_RETURN, debitPoisha = sale.totalPoisha,
                    partyId = sale.customerId, referenceType = "SALE_RETURN", referenceId = sale.id,
                    description = "বিক্রি ফেরত (${sale.invoiceNumber})", isReversal = true
                )
            )
            if (sale.duePoisha > 0L) {
                revEntries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = now,
                        account = LedgerAccount.RECEIVABLE, creditPoisha = sale.duePoisha,
                        partyId = sale.customerId, referenceType = "SALE_RETURN", referenceId = sale.id,
                        description = "বাকি সমন্বয় — ফেরত (${sale.invoiceNumber})", isReversal = true
                    )
                )
            }
            if (sale.paidPoisha > 0L) {
                revEntries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = now,
                        account = LedgerAccount.CASH, creditPoisha = minOf(sale.paidPoisha, sale.totalPoisha),
                        partyId = sale.customerId, referenceType = "SALE_RETURN", referenceId = sale.id,
                        description = "নগদ ফেরত (${sale.invoiceNumber})", isReversal = true
                    )
                )
            }
            tx.insertLedgerEntries(revEntries)
            tx.insertAuditLog(
                AuditLogEntity(
                    id = newId(), ownerUid = ownerUid, entityType = "SALE", entityId = sale.id,
                    action = "RETURN", summary = "বিক্রি ফেরত (${sale.invoiceNumber})",
                    beforeAmountPoisha = sale.totalPoisha, afterAmountPoisha = 0L,
                    reason = reason.trim().ifBlank { "কাস্টমার পণ্য ফেরত দিয়েছেন" },
                    timestamp = now
                )
            )
            enqueue(ownerUid, "sales", sale.id)
            revEntries.forEach { enqueue(ownerUid, "ledgerEntries", it.id) }
        }
    }

    // --- Purchases ---
    suspend fun createPurchase(
        ownerUid: String,
        supplierId: String?,
        supplierName: String,
        items: List<LineItemDraft>,
        discountPoisha: Long,
        paidPoisha: Long,
        purchaseDate: Long = System.currentTimeMillis(),
        notes: String = "",
        stockManagementEnabled: Boolean
    ): Result<PurchaseEntity> = runCatching {
        require(items.isNotEmpty()) { "কমপক্ষে একটি পণ্য যোগ করুন।" }
        val subtotal = items.sumOf { it.lineTotalPoisha }
        val (total, safePaid, payable) = AccountingEngine.calculateSaleTotals(subtotal, discountPoisha, paidPoisha)
        if (payable > 0L && supplierId.isNullOrBlank()) {
            throw IllegalArgumentException("বাকি ক্রয়ের জন্য সরবরাহকারী নির্বাচন করুন।")
        }
        val now = System.currentTimeMillis()
        val seq = tx.countPurchases(ownerUid) + 1L
        val invoiceNo = BengaliFormat.formatInvoiceNumber("ক্রয়", seq)
        val purchaseId = newId()

        db.withTransaction {
            val builtItems = mutableListOf<PurchaseItemEntity>()
            for (draft in items) {
                if (draft.productId != null) {
                    val product = core.getProductById(ownerUid, draft.productId)
                    if (product != null) {
                        if (draft.variantId != null) {
                            val variant = core.getVariantById(ownerUid, draft.variantId)
                            if (variant != null) {
                                val newWAvg = AccountingEngine.calculateWeightedAverageCostPoisha(
                                    variant.quantity,
                                    if (variant.weightedAvgCostPoisha > 0L) variant.weightedAvgCostPoisha else variant.purchasePricePoisha,
                                    draft.quantity,
                                    draft.unitPricePoisha
                                )
                                if (stockManagementEnabled) {
                                    core.upsertVariant(
                                        variant.copy(
                                            quantity = variant.quantity + draft.quantity,
                                            purchasePricePoisha = draft.unitPricePoisha,
                                            weightedAvgCostPoisha = newWAvg,
                                            updatedAt = now,
                                            syncStatus = SyncStatus.PENDING
                                        )
                                    )
                                    val sumQty = core.getVariantsForProduct(ownerUid, product.id).sumOf { it.quantity }
                                    core.upsertProduct(product.copy(quantity = sumQty, updatedAt = now, syncStatus = SyncStatus.PENDING))
                                    core.insertStockMovement(
                                        StockMovementEntity(
                                            id = newId(), ownerUid = ownerUid, productId = product.id,
                                            variantId = variant.id, productName = product.name,
                                            variantLabel = draft.variantLabel,
                                            movementType = StockMovementType.PURCHASE,
                                            quantityDelta = draft.quantity,
                                            unitCostPoisha = draft.unitPricePoisha,
                                            referenceId = purchaseId,
                                            reason = "ক্রয়: $invoiceNo",
                                            movementDate = purchaseDate
                                        )
                                    )
                                    enqueue(ownerUid, "products", product.id)
                                }
                            }
                        } else {
                            val newWAvg = AccountingEngine.calculateWeightedAverageCostPoisha(
                                product.quantity,
                                if (product.weightedAvgCostPoisha > 0L) product.weightedAvgCostPoisha else product.purchasePricePoisha,
                                draft.quantity,
                                draft.unitPricePoisha
                            )
                            if (stockManagementEnabled) {
                                core.upsertProduct(
                                    product.copy(
                                        quantity = product.quantity + draft.quantity,
                                        purchasePricePoisha = draft.unitPricePoisha,
                                        weightedAvgCostPoisha = newWAvg,
                                        updatedAt = now,
                                        syncStatus = SyncStatus.PENDING
                                    )
                                )
                                core.insertStockMovement(
                                    StockMovementEntity(
                                        id = newId(), ownerUid = ownerUid, productId = product.id,
                                        productName = product.name,
                                        movementType = StockMovementType.PURCHASE,
                                        quantityDelta = draft.quantity,
                                        unitCostPoisha = draft.unitPricePoisha,
                                        referenceId = purchaseId,
                                        reason = "ক্রয়: $invoiceNo",
                                        movementDate = purchaseDate
                                    )
                                )
                                enqueue(ownerUid, "products", product.id)
                            }
                        }
                    }
                }
                builtItems.add(
                    PurchaseItemEntity(
                        id = newId(),
                        ownerUid = ownerUid,
                        purchaseId = purchaseId,
                        productId = draft.productId,
                        variantId = draft.variantId,
                        productName = draft.productName.trim(),
                        variantLabel = draft.variantLabel,
                        quantity = draft.quantity,
                        unitCostPoisha = draft.unitPricePoisha,
                        lineTotalPoisha = draft.lineTotalPoisha,
                        createdAt = now
                    )
                )
            }

            val purchase = PurchaseEntity(
                id = purchaseId,
                ownerUid = ownerUid,
                invoiceNumber = invoiceNo,
                supplierId = supplierId,
                supplierName = supplierName.ifBlank { "সাধারণ সরবরাহকারী" },
                subtotalPoisha = subtotal,
                discountPoisha = discountPoisha.coerceIn(0L, subtotal),
                totalPoisha = total,
                paidPoisha = safePaid,
                payablePoisha = payable,
                purchaseDate = purchaseDate,
                notes = notes.trim(),
                status = TxStatus.ACTIVE,
                syncStatus = SyncStatus.PENDING,
                createdAt = now,
                updatedAt = now
            )

            tx.upsertPurchase(purchase)
            tx.insertPurchaseItems(builtItems)

            val entries = mutableListOf(
                LedgerEntryEntity(
                    id = newId(), ownerUid = ownerUid, entryDate = purchaseDate,
                    account = LedgerAccount.PURCHASES, debitPoisha = total,
                    partyId = supplierId, referenceType = "PURCHASE", referenceId = purchaseId,
                    description = "ক্রয় ($invoiceNo) · ${purchase.supplierName}"
                )
            )
            val cashPaid = minOf(safePaid, total)
            if (cashPaid > 0L) {
                entries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = purchaseDate,
                        account = LedgerAccount.CASH, creditPoisha = cashPaid,
                        partyId = supplierId, referenceType = "PURCHASE", referenceId = purchaseId,
                        description = "ক্রয় নগদ প্রদান ($invoiceNo)"
                    )
                )
            }
            if (payable > 0L) {
                entries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = purchaseDate,
                        account = LedgerAccount.PAYABLE, creditPoisha = payable,
                        partyId = supplierId, referenceType = "PURCHASE", referenceId = purchaseId,
                        description = "বাকি ক্রয় দেনা ($invoiceNo) · ${purchase.supplierName}"
                    )
                )
            }
            tx.insertLedgerEntries(entries)
            enqueue(ownerUid, "purchases", purchase.id)
            entries.forEach { enqueue(ownerUid, "ledgerEntries", it.id) }
            purchase
        }
    }

    suspend fun returnPurchase(
        ownerUid: String,
        purchaseId: String,
        reason: String,
        stockManagementEnabled: Boolean
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val purchase = tx.getPurchaseById(ownerUid, purchaseId) ?: error("ক্রয় পাওয়া যায়নি")
            if (purchase.status != TxStatus.ACTIVE) error("এই ক্রয়টি ইতিমধ্যে ফেরত দেওয়া হয়েছে।")
            val items = tx.getPurchaseItems(ownerUid, purchaseId)
            tx.upsertPurchase(purchase.copy(status = TxStatus.RETURNED, updatedAt = now, syncStatus = SyncStatus.PENDING))

            if (stockManagementEnabled) {
                for (item in items) {
                    if (item.productId != null) {
                        val product = core.getProductById(ownerUid, item.productId) ?: continue
                        if (item.variantId != null) {
                            val v = core.getVariantById(ownerUid, item.variantId)
                            if (v != null) {
                                core.upsertVariant(v.copy(quantity = maxOf(0, v.quantity - item.quantity), updatedAt = now))
                                val sumQty = core.getVariantsForProduct(ownerUid, product.id).sumOf { it.quantity }
                                core.upsertProduct(product.copy(quantity = sumQty, updatedAt = now))
                            }
                        } else {
                            core.upsertProduct(product.copy(quantity = maxOf(0, product.quantity - item.quantity), updatedAt = now))
                        }
                        core.insertStockMovement(
                            StockMovementEntity(
                                id = newId(), ownerUid = ownerUid, productId = product.id,
                                variantId = item.variantId, productName = item.productName,
                                variantLabel = item.variantLabel,
                                movementType = StockMovementType.PURCHASE_RETURN,
                                quantityDelta = -item.quantity,
                                unitCostPoisha = item.unitCostPoisha,
                                referenceId = purchase.id,
                                reason = "ক্রয় ফেরত: ${purchase.invoiceNumber}",
                                movementDate = now
                            )
                        )
                        enqueue(ownerUid, "products", product.id)
                    }
                }
            }

            val revEntries = mutableListOf(
                LedgerEntryEntity(
                    id = newId(), ownerUid = ownerUid, entryDate = now,
                    account = LedgerAccount.PURCHASE_RETURN, creditPoisha = purchase.totalPoisha,
                    partyId = purchase.supplierId, referenceType = "PURCHASE_RETURN", referenceId = purchase.id,
                    description = "ক্রয় ফেরত (${purchase.invoiceNumber})", isReversal = true
                )
            )
            if (purchase.payablePoisha > 0L) {
                revEntries.add(
                    LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = now,
                        account = LedgerAccount.PAYABLE, debitPoisha = purchase.payablePoisha,
                        partyId = purchase.supplierId, referenceType = "PURCHASE_RETURN", referenceId = purchase.id,
                        description = "দেনা সমন্বয় — ক্রয় ফেরত (${purchase.invoiceNumber})", isReversal = true
                    )
                )
            }
            tx.insertLedgerEntries(revEntries)
            tx.insertAuditLog(
                AuditLogEntity(
                    id = newId(), ownerUid = ownerUid, entityType = "PURCHASE", entityId = purchase.id,
                    action = "RETURN", summary = "ক্রয় ফেরত (${purchase.invoiceNumber})",
                    beforeAmountPoisha = purchase.totalPoisha, afterAmountPoisha = 0L,
                    reason = reason.trim().ifBlank { "সরবরাহকারীকে পণ্য ফেরত" }, timestamp = now
                )
            )
            enqueue(ownerUid, "purchases", purchase.id)
            revEntries.forEach { enqueue(ownerUid, "ledgerEntries", it.id) }
        }
    }

    // --- Expenses & Custom Categories ---
    suspend fun addCustomExpenseCategory(ownerUid: String, name: String): Result<Unit> = runCatching {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "ক্যাটাগরির নাম লিখুন।" }
        core.insertExpenseCategory(
            ExpenseCategoryEntity(id = newId(), ownerUid = ownerUid, name = trimmed, isCustom = true)
        )
    }

    suspend fun saveExpense(
        ownerUid: String,
        existingId: String? = null,
        category: String,
        amountPoisha: Long,
        description: String,
        receiptUri: String,
        expenseDate: Long = System.currentTimeMillis(),
        editReason: String = ""
    ): Result<ExpenseEntity> = runCatching {
        require(amountPoisha > 0L) { "খরচের পরিমাণ শূন্যের বেশি হতে হবে।" }
        val now = System.currentTimeMillis()
        val prev = existingId?.let { tx.getExpenseById(ownerUid, it) }
        val entity = ExpenseEntity(
            id = prev?.id ?: newId(),
            ownerUid = ownerUid,
            category = category.trim().ifBlank { "অন্যান্য খরচ" },
            amountPoisha = amountPoisha,
            description = description.trim(),
            receiptUri = receiptUri,
            expenseDate = expenseDate,
            revisionCount = if (prev != null) prev.revisionCount + 1 else 0,
            status = TxStatus.ACTIVE,
            syncStatus = SyncStatus.PENDING,
            createdAt = prev?.createdAt ?: now,
            updatedAt = now
        )
        db.withTransaction {
            tx.upsertExpense(entity)
            if (prev != null) {
                tx.insertAuditLog(
                    AuditLogEntity(
                        id = newId(), ownerUid = ownerUid, entityType = "EXPENSE", entityId = entity.id,
                        action = "EDIT", summary = "খরচ সংশোধন · ${entity.category}",
                        beforeAmountPoisha = prev.amountPoisha, afterAmountPoisha = entity.amountPoisha,
                        reason = editReason.trim().ifBlank { "হিসাব সংশোধন" }, timestamp = now
                    )
                )
                val diff = entity.amountPoisha - prev.amountPoisha
                if (diff != 0L) {
                    val adj = LedgerEntryEntity(
                        id = newId(), ownerUid = ownerUid, entryDate = now,
                        account = LedgerAccount.EXPENSE,
                        debitPoisha = if (diff > 0L) diff else 0L,
                        creditPoisha = if (diff < 0L) -diff else 0L,
                        referenceType = "EXPENSE_ADJUST", referenceId = entity.id,
                        description = "খরচ সংশোধন (${entity.category})", isReversal = diff < 0L
                    )
                    tx.insertLedgerEntries(listOf(adj))
                    enqueue(ownerUid, "ledgerEntries", adj.id)
                }
            } else {
                val exEntry = LedgerEntryEntity(
                    id = newId(), ownerUid = ownerUid, entryDate = expenseDate,
                    account = LedgerAccount.EXPENSE, debitPoisha = amountPoisha,
                    referenceType = "EXPENSE", referenceId = entity.id,
                    description = "খরচ · ${entity.category}"
                )
                val cashEntry = LedgerEntryEntity(
                    id = newId(), ownerUid = ownerUid, entryDate = expenseDate,
                    account = LedgerAccount.CASH, creditPoisha = amountPoisha,
                    referenceType = "EXPENSE", referenceId = entity.id,
                    description = "খরচ প্রদান · ${entity.category}"
                )
                tx.insertLedgerEntries(listOf(exEntry, cashEntry))
                enqueue(ownerUid, "ledgerEntries", exEntry.id)
                enqueue(ownerUid, "ledgerEntries", cashEntry.id)
            }
            enqueue(ownerUid, "expenses", entity.id)
        }
        entity
    }

    // --- Additional Income ---
    suspend fun addAdditionalIncome(
        ownerUid: String,
        category: String,
        amountPoisha: Long,
        description: String,
        notes: String,
        incomeDate: Long = System.currentTimeMillis()
    ): Result<AdditionalIncomeEntity> = runCatching {
        require(amountPoisha > 0L) { "আয়ের পরিমাণ শূন্যের বেশি হতে হবে।" }
        val now = System.currentTimeMillis()
        val entity = AdditionalIncomeEntity(
            id = newId(),
            ownerUid = ownerUid,
            category = category.trim().ifBlank { "অন্যান্য ব্যবসায়িক আয়" },
            amountPoisha = amountPoisha,
            description = description.trim(),
            notes = notes.trim(),
            incomeDate = incomeDate,
            status = TxStatus.ACTIVE,
            syncStatus = SyncStatus.PENDING,
            createdAt = now,
            updatedAt = now
        )
        val incEntry = LedgerEntryEntity(
            id = newId(), ownerUid = ownerUid, entryDate = incomeDate,
            account = LedgerAccount.ADDITIONAL_INCOME, creditPoisha = amountPoisha,
            referenceType = "ADDITIONAL_INCOME", referenceId = entity.id,
            description = "অতিরিক্ত আয় · ${entity.category}"
        )
        val cashEntry = LedgerEntryEntity(
            id = newId(), ownerUid = ownerUid, entryDate = incomeDate,
            account = LedgerAccount.CASH, debitPoisha = amountPoisha,
            referenceType = "ADDITIONAL_INCOME", referenceId = entity.id,
            description = "অতিরিক্ত আয় প্রাপ্তি · ${entity.category}"
        )
        db.withTransaction {
            tx.upsertAdditionalIncome(entity)
            tx.insertLedgerEntries(listOf(incEntry, cashEntry))
            enqueue(ownerUid, "additionalIncomes", entity.id)
            enqueue(ownerUid, "ledgerEntries", incEntry.id)
            enqueue(ownerUid, "ledgerEntries", cashEntry.id)
        }
        entity
    }

    // --- Daily Closing ---
    suspend fun saveDailyClosing(
        ownerUid: String,
        summary: com.example.domain.DailyCashSummary,
        actualCashPoisha: Long,
        notes: String
    ): Result<DailyClosingEntity> = runCatching {
        val now = System.currentTimeMillis()
        val existing = tx.getDailyClosingByDay(ownerUid, summary.dayKey)
        val entity = DailyClosingEntity(
            id = existing?.id ?: newId(),
            ownerUid = ownerUid,
            dayKey = summary.dayKey,
            closingDate = now,
            openingCashPoisha = summary.openingCashPoisha,
            totalSalesPoisha = summary.totalSalesPoisha,
            cashSalesPoisha = summary.cashSalesPoisha,
            creditSalesPoisha = summary.creditSalesPoisha,
            duesCollectedPoisha = summary.duesCollectedPoisha,
            totalPurchasesPoisha = summary.totalPurchasesPoisha,
            supplierPaymentsPoisha = summary.supplierPaymentsPoisha,
            totalExpensesPoisha = summary.totalExpensesPoisha,
            additionalIncomePoisha = summary.additionalIncomePoisha,
            netCashMovementPoisha = summary.netCashMovementPoisha,
            expectedCashPoisha = summary.expectedCashPoisha,
            actualCashPoisha = actualCashPoisha,
            variancePoisha = actualCashPoisha - summary.expectedCashPoisha,
            notes = notes.trim(),
            syncStatus = SyncStatus.PENDING,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        db.withTransaction {
            tx.upsertDailyClosing(entity)
            enqueue(ownerUid, "dailyClosings", entity.id)
        }
        entity
    }

    // --- Cloud Sync (Idempotent Queue Push) ---
    suspend fun runCloudSync(ownerUid: String): SyncRunResult {
        val queue = tx.getPendingSyncItems(ownerUid)
        if (queue.isEmpty()) {
            prefs.setLastSyncEpochMs(System.currentTimeMillis())
            return SyncRunResult(0, 0)
        }
        var pushed = 0
        var failed = 0
        var lastError = ""
        val now = System.currentTimeMillis()

        for (item in queue) {
            val result: Result<Unit> = try {
                when (item.entityType) {
                    "shopProfiles" -> core.getShopProfile(ownerUid)?.let { syncService.pushShopProfile(it) } ?: Result.success(Unit)
                    "customers" -> core.getCustomerById(ownerUid, item.entityId)?.let { syncService.pushCustomer(it) } ?: Result.success(Unit)
                    "suppliers" -> core.getSupplierById(ownerUid, item.entityId)?.let { syncService.pushSupplier(it) } ?: Result.success(Unit)
                    "products" -> core.getProductById(ownerUid, item.entityId)?.let { syncService.pushProduct(it) } ?: Result.success(Unit)
                    "sales" -> tx.getSaleById(ownerUid, item.entityId)?.let { syncService.pushSale(it) } ?: Result.success(Unit)
                    "purchases" -> tx.getPurchaseById(ownerUid, item.entityId)?.let { syncService.pushPurchase(it) } ?: Result.success(Unit)
                    "customerPayments" -> tx.getAllCustomerPayments(ownerUid).firstOrNull { it.id == item.entityId }?.let { syncService.pushCustomerPayment(it) } ?: Result.success(Unit)
                    "supplierPayments" -> tx.getAllSupplierPayments(ownerUid).firstOrNull { it.id == item.entityId }?.let { syncService.pushSupplierPayment(it) } ?: Result.success(Unit)
                    "expenses" -> tx.getExpenseById(ownerUid, item.entityId)?.let { syncService.pushExpense(it) } ?: Result.success(Unit)
                    "additionalIncomes" -> tx.getAllAdditionalIncomes(ownerUid).firstOrNull { it.id == item.entityId }?.let { syncService.pushAdditionalIncome(it) } ?: Result.success(Unit)
                    "dailyClosings" -> tx.getAllDailyClosings(ownerUid).firstOrNull { it.id == item.entityId }?.let { syncService.pushDailyClosing(it) } ?: Result.success(Unit)
                    "ledgerEntries" -> tx.getAllLedgerEntries(ownerUid).firstOrNull { it.id == item.entityId }?.let { syncService.pushLedgerEntry(it) } ?: Result.success(Unit)
                    else -> Result.success(Unit)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }

            if (result.isSuccess) {
                tx.updateSyncItemStatus(item.id, SyncStatus.SYNCED, item.retryCount, "", now)
                pushed++
            } else {
                val msg = result.exceptionOrNull()?.localizedMessage ?: "সিঙ্ক ব্যর্থ হয়েছে"
                tx.updateSyncItemStatus(item.id, SyncStatus.FAILED, item.retryCount + 1, msg, now)
                failed++
                lastError = msg
            }
        }
        if (pushed > 0 || failed == 0) {
            prefs.setLastSyncEpochMs(System.currentTimeMillis())
        }
        return SyncRunResult(pushed, failed, lastError)
    }

    // --- Cloud Restore (Pull from Firestore into Room) ---
    suspend fun restoreFromCloud(ownerUid: String): Result<Int> = runCatching {
        var restored = 0
        syncService.pullCollection("shopProfiles").getOrNull()?.firstOrNull()?.let { doc ->
            val data = doc.data ?: return@let
            core.upsertShopProfile(
                ShopProfileEntity(
                    id = doc.id,
                    ownerUid = ownerUid,
                    shopName = (data["shopName"] as? String).orEmpty(),
                    ownerName = (data["ownerName"] as? String).orEmpty(),
                    address = (data["address"] as? String).orEmpty(),
                    phone = (data["phone"] as? String).orEmpty(),
                    receiptFooter = (data["receiptFooter"] as? String).orEmpty(),
                    openingCashPoisha = (data["openingCashPoisha"] as? Number)?.toLong() ?: 0L,
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = (data["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                )
            )
            restored++
        }
        syncService.pullCollection("customers").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            core.upsertCustomer(
                CustomerEntity(
                    id = doc.id, ownerUid = ownerUid,
                    name = (d["name"] as? String).orEmpty(),
                    phone = (d["phone"] as? String).orEmpty(),
                    address = (d["address"] as? String).orEmpty(),
                    openingBalancePoisha = (d["openingBalancePoisha"] as? Number)?.toLong() ?: 0L,
                    notes = (d["notes"] as? String).orEmpty(),
                    archived = (d["archived"] as? Boolean) ?: false,
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = (d["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                )
            )
            restored++
        }
        syncService.pullCollection("suppliers").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            core.upsertSupplier(
                SupplierEntity(
                    id = doc.id, ownerUid = ownerUid,
                    name = (d["name"] as? String).orEmpty(),
                    businessName = (d["businessName"] as? String).orEmpty(),
                    phone = (d["phone"] as? String).orEmpty(),
                    address = (d["address"] as? String).orEmpty(),
                    openingPayablePoisha = (d["openingPayablePoisha"] as? Number)?.toLong() ?: 0L,
                    notes = (d["notes"] as? String).orEmpty(),
                    archived = (d["archived"] as? Boolean) ?: false,
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = (d["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                )
            )
            restored++
        }
        syncService.pullCollection("products").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            core.upsertProduct(
                ProductEntity(
                    id = doc.id, ownerUid = ownerUid,
                    name = (d["name"] as? String).orEmpty(),
                    code = (d["code"] as? String).orEmpty(),
                    category = (d["category"] as? String) ?: "অন্যান্য পোশাক",
                    purchasePricePoisha = (d["purchasePricePoisha"] as? Number)?.toLong() ?: 0L,
                    sellingPricePoisha = (d["sellingPricePoisha"] as? Number)?.toLong() ?: 0L,
                    weightedAvgCostPoisha = (d["weightedAvgCostPoisha"] as? Number)?.toLong() ?: 0L,
                    unit = (d["unit"] as? String) ?: "পিস",
                    quantity = (d["quantity"] as? Number)?.toInt() ?: 0,
                    minStockLevel = (d["minStockLevel"] as? Number)?.toInt() ?: 5,
                    supplierId = d["supplierId"] as? String,
                    description = (d["description"] as? String).orEmpty(),
                    hasVariants = (d["hasVariants"] as? Boolean) ?: false,
                    archived = (d["archived"] as? Boolean) ?: false,
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = (d["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                )
            )
            restored++
        }
        syncService.pullCollection("sales").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            tx.upsertSale(
                SaleEntity(
                    id = doc.id, ownerUid = ownerUid,
                    invoiceNumber = (d["invoiceNumber"] as? String).orEmpty(),
                    customerId = d["customerId"] as? String,
                    customerName = (d["customerName"] as? String) ?: "নগদ কাস্টমার",
                    subtotalPoisha = (d["subtotalPoisha"] as? Number)?.toLong() ?: 0L,
                    discountPoisha = (d["discountPoisha"] as? Number)?.toLong() ?: 0L,
                    totalPoisha = (d["totalPoisha"] as? Number)?.toLong() ?: 0L,
                    paidPoisha = (d["paidPoisha"] as? Number)?.toLong() ?: 0L,
                    duePoisha = (d["duePoisha"] as? Number)?.toLong() ?: 0L,
                    totalCostPoisha = (d["totalCostPoisha"] as? Number)?.toLong() ?: 0L,
                    paymentType = (d["paymentType"] as? String) ?: PaymentType.CASH,
                    saleDate = (d["saleDateMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    notes = (d["notes"] as? String).orEmpty(),
                    status = (d["status"] as? String) ?: TxStatus.ACTIVE,
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = (d["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                )
            )
            restored++
        }
        syncService.pullCollection("purchases").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            tx.upsertPurchase(
                PurchaseEntity(
                    id = doc.id, ownerUid = ownerUid,
                    invoiceNumber = (d["invoiceNumber"] as? String).orEmpty(),
                    supplierId = d["supplierId"] as? String,
                    supplierName = (d["supplierName"] as? String) ?: "সাধারণ সরবরাহকারী",
                    subtotalPoisha = (d["subtotalPoisha"] as? Number)?.toLong() ?: 0L,
                    discountPoisha = (d["discountPoisha"] as? Number)?.toLong() ?: 0L,
                    totalPoisha = (d["totalPoisha"] as? Number)?.toLong() ?: 0L,
                    paidPoisha = (d["paidPoisha"] as? Number)?.toLong() ?: 0L,
                    payablePoisha = (d["payablePoisha"] as? Number)?.toLong() ?: 0L,
                    purchaseDate = (d["purchaseDateMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    notes = (d["notes"] as? String).orEmpty(),
                    status = (d["status"] as? String) ?: TxStatus.ACTIVE,
                    syncStatus = SyncStatus.SYNCED,
                    updatedAt = (d["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
                )
            )
            restored++
        }
        syncService.pullCollection("customerPayments").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            tx.upsertCustomerPayment(
                CustomerPaymentEntity(
                    id = doc.id, ownerUid = ownerUid,
                    customerId = (d["customerId"] as? String).orEmpty(),
                    customerName = (d["customerName"] as? String).orEmpty(),
                    saleId = d["saleId"] as? String,
                    amountPoisha = (d["amountPoisha"] as? Number)?.toLong() ?: 0L,
                    paymentType = (d["paymentType"] as? String) ?: PaymentType.DUE_COLLECTION,
                    paymentDate = (d["paymentDateMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    notes = (d["notes"] as? String).orEmpty(),
                    status = (d["status"] as? String) ?: TxStatus.ACTIVE,
                    syncStatus = SyncStatus.SYNCED
                )
            )
            restored++
        }
        syncService.pullCollection("supplierPayments").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            tx.upsertSupplierPayment(
                SupplierPaymentEntity(
                    id = doc.id, ownerUid = ownerUid,
                    supplierId = (d["supplierId"] as? String).orEmpty(),
                    supplierName = (d["supplierName"] as? String).orEmpty(),
                    purchaseId = d["purchaseId"] as? String,
                    amountPoisha = (d["amountPoisha"] as? Number)?.toLong() ?: 0L,
                    paymentType = (d["paymentType"] as? String) ?: PaymentType.SUPPLIER_PAYMENT,
                    paymentDate = (d["paymentDateMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    notes = (d["notes"] as? String).orEmpty(),
                    status = (d["status"] as? String) ?: TxStatus.ACTIVE,
                    syncStatus = SyncStatus.SYNCED
                )
            )
            restored++
        }
        syncService.pullCollection("expenses").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            tx.upsertExpense(
                ExpenseEntity(
                    id = doc.id, ownerUid = ownerUid,
                    category = (d["category"] as? String) ?: "অন্যান্য খরচ",
                    amountPoisha = (d["amountPoisha"] as? Number)?.toLong() ?: 0L,
                    description = (d["description"] as? String).orEmpty(),
                    expenseDate = (d["expenseDateMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    revisionCount = (d["revisionCount"] as? Number)?.toInt() ?: 0,
                    status = (d["status"] as? String) ?: TxStatus.ACTIVE,
                    syncStatus = SyncStatus.SYNCED
                )
            )
            restored++
        }
        syncService.pullCollection("additionalIncomes").getOrNull()?.forEach { doc ->
            val d = doc.data ?: return@forEach
            tx.upsertAdditionalIncome(
                AdditionalIncomeEntity(
                    id = doc.id, ownerUid = ownerUid,
                    category = (d["category"] as? String) ?: "অন্যান্য ব্যবসায়িক আয়",
                    amountPoisha = (d["amountPoisha"] as? Number)?.toLong() ?: 0L,
                    description = (d["description"] as? String).orEmpty(),
                    notes = (d["notes"] as? String).orEmpty(),
                    incomeDate = (d["incomeDateMs"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    status = (d["status"] as? String) ?: TxStatus.ACTIVE,
                    syncStatus = SyncStatus.SYNCED
                )
            )
            restored++
        }
        prefs.setLastSyncEpochMs(System.currentTimeMillis())
        restored
    }

    // --- Local JSON Full Backup Export ---
    suspend fun buildBackupJson(ownerUid: String): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        core.getShopProfile(ownerUid)?.let { p ->
            root.put("shopProfile", JSONObject().apply {
                put("shopName", p.shopName); put("ownerName", p.ownerName)
                put("address", p.address); put("phone", p.phone)
                put("receiptFooter", p.receiptFooter); put("openingCashPoisha", p.openingCashPoisha)
            })
        }
        root.put("customers", JSONArray().apply {
            core.getAllCustomers(ownerUid).forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("name", c.name); put("phone", c.phone)
                    put("address", c.address); put("openingBalancePoisha", c.openingBalancePoisha)
                    put("notes", c.notes)
                })
            }
        })
        root.put("suppliers", JSONArray().apply {
            core.getAllSuppliers(ownerUid).forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("name", s.name); put("businessName", s.businessName)
                    put("phone", s.phone); put("address", s.address)
                    put("openingPayablePoisha", s.openingPayablePoisha); put("notes", s.notes)
                })
            }
        })
        root.put("products", JSONArray().apply {
            core.getAllProducts(ownerUid).forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("name", p.name); put("code", p.code)
                    put("category", p.category); put("purchasePricePoisha", p.purchasePricePoisha)
                    put("sellingPricePoisha", p.sellingPricePoisha); put("quantity", p.quantity)
                })
            }
        })
        root.put("salesCount", tx.countSales(ownerUid))
        root.put("purchasesCount", tx.countPurchases(ownerUid))
        root.put("expensesCount", tx.getAllExpenses(ownerUid).size)
        return root.toString(2)
    }

    suspend fun getSaleItemsForInvoice(ownerUid: String, saleId: String): List<SaleItemEntity> =
        tx.getSaleItems(ownerUid, saleId)

    suspend fun getPurchaseItemsForInvoice(ownerUid: String, purchaseId: String): List<PurchaseItemEntity> =
        tx.getPurchaseItems(ownerUid, purchaseId)
}
