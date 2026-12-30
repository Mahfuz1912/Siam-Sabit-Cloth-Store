package com.example.ui.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.DokanSettings
import com.example.data.remote.SyncWorker
import com.example.data.repository.DokanRepository
import com.example.data.repository.LineItemDraft
import com.example.domain.*
import com.example.export.ExportManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DokanUiState(
    val isLoading: Boolean = true,
    val ownerUid: String = "",
    val snapshot: DokanSnapshot = DokanSnapshot(),
    val settings: DokanSettings = DokanSettings(),
    val dashboard: DashboardMetrics = DashboardMetrics(),
    val customerSummaries: List<CustomerSummary> = emptyList(),
    val supplierSummaries: List<SupplierSummary> = emptyList(),
    val isSyncing: Boolean = false,
    val isOnline: Boolean = true,
    val snackbarMessage: String? = null
)

class DokanViewModel(
    private val appContext: Context,
    private val ownerUid: String,
    private val repository: DokanRepository,
    private val prefs: AppPreferences,
    val exportManager: ExportManager
) : ViewModel() {

    private val _isSyncing = MutableStateFlow(false)
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private fun checkOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    val uiState: StateFlow<DokanUiState> = combine(
        repository.observeSnapshot(ownerUid),
        prefs.settings,
        _isSyncing,
        _snackbarMessage
    ) { snapshot, settings, syncing, snack ->
        val custSummaries = AccountingEngine.computeCustomerSummaries(
            snapshot.customers, snapshot.sales, snapshot.customerPayments
        )
        val suppSummaries = AccountingEngine.computeSupplierSummaries(
            snapshot.suppliers, snapshot.purchases, snapshot.supplierPayments
        )
        val dash = AccountingEngine.computeDashboardMetrics(
            snapshot = snapshot,
            stockManagementEnabled = settings.stockManagementEnabled
        )
        DokanUiState(
            isLoading = false,
            ownerUid = ownerUid,
            snapshot = snapshot,
            settings = settings,
            dashboard = dash,
            customerSummaries = custSummaries,
            supplierSummaries = suppSummaries,
            isSyncing = syncing,
            isOnline = checkOnline(),
            snackbarMessage = snack
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DokanUiState(ownerUid = ownerUid, isLoading = true)
    )

    init {
        viewModelScope.launch {
            prefs.setLastActiveOwnerUid(ownerUid)
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun scheduleSync() {
        if (uiState.value.settings.autoSyncEnabled) {
            SyncWorker.enqueueNow(appContext)
        }
    }

    // --- Settings ---
    fun setThemeMode(darkMode: Boolean?) {
        viewModelScope.launch { prefs.setThemeMode(darkMode) }
    }

    fun setStockManagementEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setStockManagementEnabled(enabled)
            _snackbarMessage.value = if (enabled) {
                "স্টক ম্যানেজমেন্ট চালু করা হয়েছে।"
            } else {
                "স্টক ম্যানেজমেন্ট বন্ধ করা হয়েছে (সহজ খাতা মোড)।"
            }
        }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoSyncEnabled(enabled) }
    }

    fun saveShopProfile(
        shopName: String,
        ownerName: String,
        address: String,
        phone: String,
        logoUri: String,
        receiptFooter: String,
        openingCashPoisha: Long,
        onDone: () -> Unit = {}
    ) {
        if (shopName.isBlank()) {
            _snackbarMessage.value = "দোকানের নাম লিখুন।"
            return
        }
        viewModelScope.launch {
            repository.saveShopProfile(
                ownerUid, shopName, ownerName, address, phone, logoUri, receiptFooter, openingCashPoisha
            ).onSuccess {
                _snackbarMessage.value = "দোকানের তথ্য সংরক্ষিত হয়েছে।"
                scheduleSync()
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "সংরক্ষণ ব্যর্থ হয়েছে।"
            }
        }
    }

    // --- Customers ---
    fun saveCustomer(
        existingId: String? = null,
        name: String,
        phone: String,
        address: String,
        photoUri: String,
        openingBalancePoisha: Long,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        if (name.isBlank()) {
            _snackbarMessage.value = "কাস্টমারের নাম লিখুন।"
            return
        }
        viewModelScope.launch {
            repository.saveCustomer(ownerUid, existingId, name, phone, address, photoUri, openingBalancePoisha, notes)
                .onSuccess {
                    _snackbarMessage.value = if (existingId == null) "নতুন কাস্টমার যোগ হয়েছে।" else "কাস্টমারের তথ্য হালনাগাদ হয়েছে।"
                    scheduleSync()
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "কাস্টমার সংরক্ষণ ব্যর্থ।" }
        }
    }

    fun receiveCustomerPayment(
        customerId: String,
        customerName: String,
        amountPoisha: Long,
        isAdvance: Boolean,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordCustomerPayment(ownerUid, customerId, customerName, amountPoisha, isAdvance, notes = notes)
                .onSuccess {
                    _snackbarMessage.value = if (isAdvance) "অগ্রিম জমা সংরক্ষিত হয়েছে।" else "টাকা গ্রহণ সংরক্ষিত হয়েছে।"
                    scheduleSync()
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "টাকা গ্রহণ ব্যর্থ।" }
        }
    }

    // --- Suppliers ---
    fun saveSupplier(
        existingId: String? = null,
        name: String,
        businessName: String,
        phone: String,
        address: String,
        openingPayablePoisha: Long,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        if (name.isBlank()) {
            _snackbarMessage.value = "সরবরাহকারীর নাম লিখুন।"
            return
        }
        viewModelScope.launch {
            repository.saveSupplier(ownerUid, existingId, name, businessName, phone, address, openingPayablePoisha, notes)
                .onSuccess {
                    _snackbarMessage.value = if (existingId == null) "নতুন সরবরাহকারী যোগ হয়েছে।" else "সরবরাহকারীর তথ্য হালনাগাদ হয়েছে।"
                    scheduleSync()
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "সরবরাহকারী সংরক্ষণ ব্যর্থ।" }
        }
    }

    fun paySupplier(
        supplierId: String,
        supplierName: String,
        amountPoisha: Long,
        isAdvance: Boolean,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.recordSupplierPayment(ownerUid, supplierId, supplierName, amountPoisha, isAdvance, notes = notes)
                .onSuccess {
                    _snackbarMessage.value = if (isAdvance) "পাইকারকে অগ্রিম প্রদান সংরক্ষিত হয়েছে।" else "দেনা পরিশোধ সংরক্ষিত হয়েছে।"
                    scheduleSync()
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "টাকা প্রদান ব্যর্থ।" }
        }
    }

    // --- Products & Stock ---
    fun saveProduct(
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
        variants: List<ProductVariantEntity> = emptyList(),
        onDone: () -> Unit = {}
    ) {
        if (name.isBlank()) {
            _snackbarMessage.value = "পণ্যের নাম লিখুন।"
            return
        }
        viewModelScope.launch {
            repository.saveProduct(
                ownerUid, existingId, name, code, category, purchasePricePoisha, sellingPricePoisha,
                unit, quantity, minStockLevel, supplierId, imageUri, description, variants
            ).onSuccess {
                _snackbarMessage.value = if (existingId == null) "নতুন পণ্য যোগ হয়েছে।" else "পণ্য হালনাগাদ হয়েছে।"
                scheduleSync()
                onDone()
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "পণ্য সংরক্ষণ ব্যর্থ।" }
        }
    }

    fun archiveProduct(productId: String) {
        viewModelScope.launch {
            repository.archiveProduct(ownerUid, productId)
                .onSuccess {
                    _snackbarMessage.value = "পণ্যটি আর্কাইভ করা হয়েছে।"
                    scheduleSync()
                }
        }
    }

    fun adjustStock(
        productId: String,
        variantId: String?,
        quantityDelta: Int,
        movementType: String,
        reason: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.adjustStock(ownerUid, productId, variantId, quantityDelta, movementType, reason)
                .onSuccess {
                    _snackbarMessage.value = "স্টক হালনাগাদ হয়েছে।"
                    scheduleSync()
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "স্টক সমন্বয় ব্যর্থ।" }
        }
    }

    // --- Sales ---
    fun createSale(
        customerId: String?,
        customerName: String,
        items: List<LineItemDraft>,
        discountPoisha: Long,
        paidPoisha: Long,
        saleDate: Long,
        notes: String,
        onSuccess: (SaleEntity) -> Unit
    ) {
        viewModelScope.launch {
            repository.createSale(
                ownerUid = ownerUid,
                customerId = customerId,
                customerName = customerName,
                items = items,
                discountPoisha = discountPoisha,
                paidPoisha = paidPoisha,
                saleDate = saleDate,
                notes = notes,
                stockManagementEnabled = uiState.value.settings.stockManagementEnabled
            ).onSuccess { sale ->
                _snackbarMessage.value = "বিক্রি সংরক্ষিত হয়েছে (${sale.invoiceNumber})।"
                scheduleSync()
                onSuccess(sale)
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "বিক্রি সংরক্ষণ ব্যর্থ।" }
        }
    }

    fun returnSale(saleId: String, reason: String) {
        viewModelScope.launch {
            repository.returnSale(ownerUid, saleId, reason, uiState.value.settings.stockManagementEnabled)
                .onSuccess {
                    _snackbarMessage.value = "বিক্রি ফেরত ও হিসাব সমন্বয় সম্পন্ন হয়েছে।"
                    scheduleSync()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ফেরত প্রক্রিয়া ব্যর্থ।" }
        }
    }

    // --- Purchases ---
    fun createPurchase(
        supplierId: String?,
        supplierName: String,
        items: List<LineItemDraft>,
        discountPoisha: Long,
        paidPoisha: Long,
        purchaseDate: Long,
        notes: String,
        onSuccess: (PurchaseEntity) -> Unit
    ) {
        viewModelScope.launch {
            repository.createPurchase(
                ownerUid = ownerUid,
                supplierId = supplierId,
                supplierName = supplierName,
                items = items,
                discountPoisha = discountPoisha,
                paidPoisha = paidPoisha,
                purchaseDate = purchaseDate,
                notes = notes,
                stockManagementEnabled = uiState.value.settings.stockManagementEnabled
            ).onSuccess { purchase ->
                _snackbarMessage.value = "ক্রয় সংরক্ষিত হয়েছে (${purchase.invoiceNumber})।"
                scheduleSync()
                onSuccess(purchase)
            }.onFailure { _snackbarMessage.value = it.localizedMessage ?: "ক্রয় সংরক্ষণ ব্যর্থ।" }
        }
    }

    fun returnPurchase(purchaseId: String, reason: String) {
        viewModelScope.launch {
            repository.returnPurchase(ownerUid, purchaseId, reason, uiState.value.settings.stockManagementEnabled)
                .onSuccess {
                    _snackbarMessage.value = "ক্রয় ফেরত ও দেনা সমন্বয় সম্পন্ন হয়েছে।"
                    scheduleSync()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ক্রয় ফেরত ব্যর্থ।" }
        }
    }

    // --- Expenses & Income ---
    fun addCustomExpenseCategory(name: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addCustomExpenseCategory(ownerUid, name)
                .onSuccess {
                    _snackbarMessage.value = "নতুন খরচের খাত যোগ হয়েছে।"
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "যোগ করা যায়নি।" }
        }
    }

    fun saveExpense(
        existingId: String? = null,
        category: String,
        amountPoisha: Long,
        description: String,
        receiptUri: String,
        expenseDate: Long,
        editReason: String = "",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveExpense(ownerUid, existingId, category, amountPoisha, description, receiptUri, expenseDate, editReason)
                .onSuccess {
                    _snackbarMessage.value = if (existingId == null) "খরচ সংরক্ষিত হয়েছে।" else "খরচ সংশোধন ও অডিট লগ সংরক্ষিত হয়েছে।"
                    scheduleSync()
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "খরচ সংরক্ষণ ব্যর্থ।" }
        }
    }

    fun addAdditionalIncome(
        category: String,
        amountPoisha: Long,
        description: String,
        notes: String,
        incomeDate: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addAdditionalIncome(ownerUid, category, amountPoisha, description, notes, incomeDate)
                .onSuccess {
                    _snackbarMessage.value = "অতিরিক্ত আয় সংরক্ষিত হয়েছে।"
                    scheduleSync()
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "সংরক্ষণ ব্যর্থ।" }
        }
    }

    // --- Daily Closing ---
    fun saveDailyClosing(summary: DailyCashSummary, actualCashPoisha: Long, notes: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveDailyClosing(ownerUid, summary, actualCashPoisha, notes)
                .onSuccess {
                    _snackbarMessage.value = "দৈনিক হিসাব ক্লোজিং সংরক্ষিত হয়েছে।"
                    scheduleSync()
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "ক্লোজিং সংরক্ষণ ব্যর্থ।" }
        }
    }

    // --- Sync & Backup ---
    fun triggerManualSync() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val res = repository.runCloudSync(ownerUid)
            _isSyncing.value = false
            _snackbarMessage.value = when {
                res.failedCount > 0 -> "সিঙ্কে সমস্যা: ${res.failedCount}টি বাকি (${res.lastError})"
                res.pushedCount > 0 -> "${res.pushedCount}টি রেকর্ড ক্লাউডে সিঙ্ক হয়েছে।"
                else -> "সব হিসাব ইতিমধ্যে ক্লাউডে সিঙ্ক করা আছে।"
            }
        }
    }

    fun restoreFromCloud() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            repository.restoreFromCloud(ownerUid)
                .onSuccess { count ->
                    _snackbarMessage.value = "ক্লাউড থেকে ${count}টি রেকর্ড পুনরুদ্ধার হয়েছে।"
                }
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "পুনরুদ্ধার ব্যর্থ হয়েছে।"
                }
            _isSyncing.value = false
        }
    }

    fun exportJsonBackup() {
        viewModelScope.launch {
            val json = repository.buildBackupJson(ownerUid)
            val file = exportManager.saveJsonBackupFile(json)
            exportManager.shareFile(file, "application/json", "Smart Dokan ব্যাকআপ শেয়ার করুন")
        }
    }

    // --- Receipt & Invoice Exports ---
    fun shareSaleReceiptPdf(sale: SaleEntity, print: Boolean = false, activityContext: Context? = null) {
        viewModelScope.launch {
            val items = repository.getSaleItemsForInvoice(ownerUid, sale.id)
            val pdf = exportManager.generateSaleReceiptPdf(uiState.value.snapshot.shopProfile, sale, items)
            if (print && activityContext != null) {
                exportManager.printPdfFile(activityContext, pdf, "বিক্রির রশিদ ${sale.invoiceNumber}")
            } else {
                exportManager.shareFile(pdf, "application/pdf", "বিক্রির রশিদ শেয়ার করুন")
            }
        }
    }

    fun sharePurchaseInvoicePdf(purchase: PurchaseEntity, print: Boolean = false, activityContext: Context? = null) {
        viewModelScope.launch {
            val items = repository.getPurchaseItemsForInvoice(ownerUid, purchase.id)
            val pdf = exportManager.generatePurchaseInvoicePdf(uiState.value.snapshot.shopProfile, purchase, items)
            if (print && activityContext != null) {
                exportManager.printPdfFile(activityContext, pdf, "ক্রয় চালান ${purchase.invoiceNumber}")
            } else {
                exportManager.shareFile(pdf, "application/pdf", "ক্রয় চালান শেয়ার করুন")
            }
        }
    }
}
