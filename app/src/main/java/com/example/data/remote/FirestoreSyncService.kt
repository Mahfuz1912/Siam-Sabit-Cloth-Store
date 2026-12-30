package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Idempotent, owner-isolated Firestore synchronization client using the provisioned named database.
 * Path structure: /users/{userId}/{collection}/{docId}
 *
 * Notice: Never writes `"id"` inside document maps (doc ID is the client-generated UUID key),
 * always writes FieldValue.serverTimestamp() for server timestamps, and always strips null keys.
 */
class FirestoreSyncService(private val dbProvider: () -> FirebaseFirestore) {

    constructor(db: FirebaseFirestore) : this({ db })

    constructor(context: Context) : this({
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    })

    private val db: FirebaseFirestore by lazy(dbProvider)

    private fun requireUserId(): String {
        return Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("ক্লাউড সিঙ্কের জন্য Google দিয়ে সাইন ইন করুন।")
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    suspend fun pushShopProfile(profile: ShopProfileEntity): Result<Unit> = safeWrite(
        uid = profile.ownerUid,
        collection = "shopProfiles",
        docId = profile.id,
        payload = mapOf(
            "ownerUid" to profile.ownerUid,
            "shopName" to profile.shopName.take(120),
            "ownerName" to profile.ownerName.take(120),
            "address" to profile.address.take(300),
            "phone" to profile.phone.take(40),
            "receiptFooter" to profile.receiptFooter.take(300),
            "openingCashPoisha" to profile.openingCashPoisha,
            "currency" to profile.currency,
            "dateFormat" to profile.dateFormat,
            "updatedAtMs" to profile.updatedAt
        )
    )

    suspend fun pushCustomer(c: CustomerEntity): Result<Unit> = safeWrite(
        c.ownerUid, "customers", c.id,
        mapOf(
            "ownerUid" to c.ownerUid,
            "name" to c.name.take(120),
            "phone" to c.phone.take(40),
            "address" to c.address.take(300),
            "openingBalancePoisha" to c.openingBalancePoisha,
            "notes" to c.notes.take(400),
            "archived" to c.archived,
            "updatedAtMs" to c.updatedAt
        )
    )

    suspend fun pushSupplier(s: SupplierEntity): Result<Unit> = safeWrite(
        s.ownerUid, "suppliers", s.id,
        mapOf(
            "ownerUid" to s.ownerUid,
            "name" to s.name.take(120),
            "businessName" to s.businessName.take(150),
            "phone" to s.phone.take(40),
            "address" to s.address.take(300),
            "openingPayablePoisha" to s.openingPayablePoisha,
            "notes" to s.notes.take(400),
            "archived" to s.archived,
            "updatedAtMs" to s.updatedAt
        )
    )

    suspend fun pushProduct(p: ProductEntity): Result<Unit> = safeWrite(
        p.ownerUid, "products", p.id,
        mapOf(
            "ownerUid" to p.ownerUid,
            "name" to p.name.take(150),
            "code" to p.code.take(60),
            "category" to p.category.take(80),
            "purchasePricePoisha" to p.purchasePricePoisha,
            "sellingPricePoisha" to p.sellingPricePoisha,
            "weightedAvgCostPoisha" to p.weightedAvgCostPoisha,
            "unit" to p.unit.take(40),
            "quantity" to p.quantity.toLong(),
            "minStockLevel" to p.minStockLevel.toLong(),
            "supplierId" to p.supplierId,
            "description" to p.description.take(400),
            "hasVariants" to p.hasVariants,
            "archived" to p.archived,
            "updatedAtMs" to p.updatedAt
        )
    )

    suspend fun pushSale(s: SaleEntity): Result<Unit> = safeWrite(
        s.ownerUid, "sales", s.id,
        mapOf(
            "ownerUid" to s.ownerUid,
            "invoiceNumber" to s.invoiceNumber.take(60),
            "customerId" to s.customerId,
            "customerName" to s.customerName.take(120),
            "subtotalPoisha" to s.subtotalPoisha,
            "discountPoisha" to s.discountPoisha,
            "totalPoisha" to s.totalPoisha,
            "paidPoisha" to s.paidPoisha,
            "duePoisha" to s.duePoisha,
            "totalCostPoisha" to s.totalCostPoisha,
            "paymentType" to s.paymentType,
            "saleDateMs" to s.saleDate,
            "notes" to s.notes.take(400),
            "status" to s.status,
            "updatedAtMs" to s.updatedAt
        )
    )

    suspend fun pushPurchase(p: PurchaseEntity): Result<Unit> = safeWrite(
        p.ownerUid, "purchases", p.id,
        mapOf(
            "ownerUid" to p.ownerUid,
            "invoiceNumber" to p.invoiceNumber.take(60),
            "supplierId" to p.supplierId,
            "supplierName" to p.supplierName.take(120),
            "subtotalPoisha" to p.subtotalPoisha,
            "discountPoisha" to p.discountPoisha,
            "totalPoisha" to p.totalPoisha,
            "paidPoisha" to p.paidPoisha,
            "payablePoisha" to p.payablePoisha,
            "purchaseDateMs" to p.purchaseDate,
            "notes" to p.notes.take(400),
            "status" to p.status,
            "updatedAtMs" to p.updatedAt
        )
    )

    suspend fun pushCustomerPayment(cp: CustomerPaymentEntity): Result<Unit> = safeWrite(
        cp.ownerUid, "customerPayments", cp.id,
        mapOf(
            "ownerUid" to cp.ownerUid,
            "customerId" to cp.customerId,
            "customerName" to cp.customerName.take(120),
            "saleId" to cp.saleId,
            "amountPoisha" to cp.amountPoisha,
            "paymentType" to cp.paymentType,
            "paymentDateMs" to cp.paymentDate,
            "notes" to cp.notes.take(400),
            "status" to cp.status,
            "updatedAtMs" to cp.updatedAt
        )
    )

    suspend fun pushSupplierPayment(sp: SupplierPaymentEntity): Result<Unit> = safeWrite(
        sp.ownerUid, "supplierPayments", sp.id,
        mapOf(
            "ownerUid" to sp.ownerUid,
            "supplierId" to sp.supplierId,
            "supplierName" to sp.supplierName.take(120),
            "purchaseId" to sp.purchaseId,
            "amountPoisha" to sp.amountPoisha,
            "paymentType" to sp.paymentType,
            "paymentDateMs" to sp.paymentDate,
            "notes" to sp.notes.take(400),
            "status" to sp.status,
            "updatedAtMs" to sp.updatedAt
        )
    )

    suspend fun pushExpense(e: ExpenseEntity): Result<Unit> = safeWrite(
        e.ownerUid, "expenses", e.id,
        mapOf(
            "ownerUid" to e.ownerUid,
            "category" to e.category.take(80),
            "amountPoisha" to e.amountPoisha,
            "description" to e.description.take(400),
            "expenseDateMs" to e.expenseDate,
            "revisionCount" to e.revisionCount.toLong(),
            "status" to e.status,
            "updatedAtMs" to e.updatedAt
        )
    )

    suspend fun pushAdditionalIncome(inc: AdditionalIncomeEntity): Result<Unit> = safeWrite(
        inc.ownerUid, "additionalIncomes", inc.id,
        mapOf(
            "ownerUid" to inc.ownerUid,
            "category" to inc.category.take(80),
            "amountPoisha" to inc.amountPoisha,
            "description" to inc.description.take(400),
            "notes" to inc.notes.take(400),
            "incomeDateMs" to inc.incomeDate,
            "status" to inc.status,
            "updatedAtMs" to inc.updatedAt
        )
    )

    suspend fun pushDailyClosing(dc: DailyClosingEntity): Result<Unit> = safeWrite(
        dc.ownerUid, "dailyClosings", dc.id,
        mapOf(
            "ownerUid" to dc.ownerUid,
            "dayKey" to dc.dayKey,
            "closingDateMs" to dc.closingDate,
            "openingCashPoisha" to dc.openingCashPoisha,
            "totalSalesPoisha" to dc.totalSalesPoisha,
            "cashSalesPoisha" to dc.cashSalesPoisha,
            "creditSalesPoisha" to dc.creditSalesPoisha,
            "duesCollectedPoisha" to dc.duesCollectedPoisha,
            "totalPurchasesPoisha" to dc.totalPurchasesPoisha,
            "supplierPaymentsPoisha" to dc.supplierPaymentsPoisha,
            "totalExpensesPoisha" to dc.totalExpensesPoisha,
            "additionalIncomePoisha" to dc.additionalIncomePoisha,
            "netCashMovementPoisha" to dc.netCashMovementPoisha,
            "expectedCashPoisha" to dc.expectedCashPoisha,
            "actualCashPoisha" to dc.actualCashPoisha,
            "variancePoisha" to dc.variancePoisha,
            "notes" to dc.notes.take(400),
            "updatedAtMs" to dc.updatedAt
        )
    )

    suspend fun pushLedgerEntry(entry: LedgerEntryEntity): Result<Unit> = safeWrite(
        entry.ownerUid, "ledgerEntries", entry.id,
        mapOf(
            "ownerUid" to entry.ownerUid,
            "entryDateMs" to entry.entryDate,
            "account" to entry.account,
            "debitPoisha" to entry.debitPoisha,
            "creditPoisha" to entry.creditPoisha,
            "partyId" to entry.partyId,
            "referenceType" to entry.referenceType,
            "referenceId" to entry.referenceId,
            "description" to entry.description.take(400),
            "reversal" to entry.isReversal,
            "updatedAtMs" to entry.createdAt
        )
    )

    private suspend fun safeWrite(
        uid: String,
        collection: String,
        docId: String,
        payload: Map<String, Any?>
    ): Result<Unit> {
        var docPath = "users/$uid/$collection/$docId"
        return try {
            val authUid = requireUserId()
            require(authUid == uid) { "Owner UID mismatch" }
            val docRef = userRoot(authUid).collection(collection).document(docId)
            docPath = docRef.path
            val clean = payload.filterValues { it != null }.toMutableMap()
            clean["serverUpdatedAt"] = FieldValue.serverTimestamp()
            docRef.set(clean, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pullCollection(collection: String): Result<List<DocumentSnapshot>> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/$collection"
        return try {
            val snap = userRoot(uid).collection(collection).get().await()
            Result.success(snap.documents)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}
