package com.example.domain

import com.example.data.local.*
import com.example.util.BengaliFormat
import java.util.Calendar

enum class DateRangePreset(val labelBn: String) {
    TODAY("আজ"),
    YESTERDAY("গতকাল"),
    THIS_WEEK("এই সপ্তাহ"),
    THIS_MONTH("এই মাস"),
    PREV_MONTH("গত মাস"),
    THIS_YEAR("এই বছর"),
    PREV_YEAR("গত বছর"),
    CUSTOM("নিজস্ব তারিখ")
}

data class DateRange(
    val startMs: Long,
    val endMs: Long,
    val labelBn: String
)

data class CustomerSummary(
    val customer: CustomerEntity,
    val totalPurchasesPoisha: Long,
    val totalCreditSalesPoisha: Long,
    val totalPaymentsReceivedPoisha: Long,
    val advancePaidPoisha: Long,
    val currentDuePoisha: Long
)

data class SupplierSummary(
    val supplier: SupplierEntity,
    val totalPurchasesPoisha: Long,
    val totalPaymentsMadePoisha: Long,
    val advancePaidPoisha: Long,
    val currentPayablePoisha: Long
)

data class ProfitAndLossReport(
    val totalSalesPoisha: Long,
    val salesReturnsPoisha: Long,
    val netSalesPoisha: Long,
    val cogsPoisha: Long,
    val usedPurchaseBasisForCogs: Boolean,
    val grossProfitPoisha: Long,
    val operatingExpensesPoisha: Long,
    val additionalIncomePoisha: Long,
    val netProfitPoisha: Long,
    val totalReceivablesPoisha: Long,
    val totalPayablesPoisha: Long,
    val inventoryValuationPoisha: Long
)

data class DailyCashSummary(
    val dayKey: String,
    val openingCashPoisha: Long,
    val totalSalesPoisha: Long,
    val cashSalesPoisha: Long,
    val creditSalesPoisha: Long,
    val duesCollectedPoisha: Long,
    val totalPurchasesPoisha: Long,
    val cashPurchasesPoisha: Long,
    val supplierPaymentsPoisha: Long,
    val totalExpensesPoisha: Long,
    val additionalIncomePoisha: Long,
    val netCashMovementPoisha: Long,
    val expectedCashPoisha: Long
)

data class ChartPoint(
    val label: String,
    val valuePoisha: Long
)

data class RecentTransactionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountPoisha: Long,
    val timestamp: Long,
    val type: String, // SALE, PURCHASE, CUST_PAY, SUPP_PAY, EXPENSE, INCOME, RETURN
    val isInflow: Boolean
)

data class DashboardMetrics(
    val todayTotalSalesPoisha: Long = 0L,
    val todayCashSalesPoisha: Long = 0L,
    val todayCreditSalesPoisha: Long = 0L,
    val todayTotalPurchasesPoisha: Long = 0L,
    val todayTotalExpensesPoisha: Long = 0L,
    val todayGrossProfitPoisha: Long = 0L,
    val todayNetProfitPoisha: Long = 0L,
    val totalCustomerDuePoisha: Long = 0L,
    val totalSupplierPayablePoisha: Long = 0L,
    val totalStockValuePoisha: Long = 0L,
    val lowStockCount: Int = 0,
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val dailySalesChart: List<ChartPoint> = emptyList(),
    val monthlySalesChart: List<ChartPoint> = emptyList(),
    val monthlyProfitChart: List<ChartPoint> = emptyList(),
    val expenseBreakdown: List<ChartPoint> = emptyList(),
    val recentTransactions: List<RecentTransactionItem> = emptyList(),
    val topDueCustomers: List<CustomerSummary> = emptyList(),
    val topPayableSuppliers: List<SupplierSummary> = emptyList()
)

enum class ReportType(val titleBn: String, val subtitleBn: String) {
    DAILY_SALES("দৈনিক বিক্রি রিপোর্ট", "তারিখ অনুযায়ী মোট ও নগদ/বাকি বিক্রি"),
    MONTHLY_SALES("মাসিক বিক্রি রিপোর্ট", "চলতি বা নির্বাচিত মাসের বিক্রির সারসংক্ষেপ"),
    YEARLY_SALES("বার্ষিক বিক্রি রিপোর্ট", "মাসওয়ারী বার্ষিক বিক্রি বিশ্লেষণ"),
    PURCHASE("পণ্য ক্রয় রিপোর্ট", "সরবরাহকারীভিত্তিক ক্রয় ও বাকি"),
    EXPENSE("দোকানের খরচ রিপোর্ট", "খাতওয়ারী খরচ ও বিস্তারিত তালিকা"),
    PROFIT_AND_LOSS("লাভ-ক্ষতি বিবরণী", "নিট বিক্রি, ক্রয়মূল্য, মোট ও নিট লাভ"),
    CUSTOMER_DUE("কাস্টমার পাওনা রিপোর্ট", "সকল বাকি কাস্টমারের তালিকা ও মোট পাওনা"),
    SUPPLIER_PAYABLE("সরবরাহকারী দেনা রিপোর্ট", "পাইকারি দোকানের মোট দেনা বিবরণী"),
    PRODUCT_STOCK("পণ্য ও স্টক রিপোর্ট", "বর্তমান মজুদ, ক্রয়মূল্য ও স্টক ভ্যালু"),
    CUSTOMER_STATEMENT("কাস্টমার স্টেটমেন্ট", "নির্দিষ্ট কাস্টমারের পূর্ণ লেজার হিসাব"),
    SUPPLIER_STATEMENT("সরবরাহকারী স্টেটমেন্ট", "নির্দিষ্ট পাইকারের পূর্ণ লেজার হিসাব"),
    DAILY_CLOSING("দৈনিক ক্লোজিং রিপোর্ট", "সংরক্ষিত দৈনিক হিসাব ও ক্যাশ পার্থক্য")
}

data class DokanSnapshot(
    val shopProfile: ShopProfileEntity? = null,
    val customers: List<CustomerEntity> = emptyList(),
    val suppliers: List<SupplierEntity> = emptyList(),
    val products: List<ProductEntity> = emptyList(),
    val variants: List<ProductVariantEntity> = emptyList(),
    val sales: List<SaleEntity> = emptyList(),
    val saleItems: List<SaleItemEntity> = emptyList(),
    val purchases: List<PurchaseEntity> = emptyList(),
    val purchaseItems: List<PurchaseItemEntity> = emptyList(),
    val customerPayments: List<CustomerPaymentEntity> = emptyList(),
    val supplierPayments: List<SupplierPaymentEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val additionalIncomes: List<AdditionalIncomeEntity> = emptyList(),
    val stockMovements: List<StockMovementEntity> = emptyList(),
    val dailyClosings: List<DailyClosingEntity> = emptyList(),
    val ledgerEntries: List<LedgerEntryEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val expenseCategories: List<ExpenseCategoryEntity> = emptyList(),
    val pendingSyncCount: Int = 0,
    val failedSyncCount: Int = 0
)

/**
 * Pure, decimal-safe (Long poisha) accounting engine enforcing every Smart Dokan accounting rule:
 * 1. Credit sales count as revenue; due collections NEVER count as sales revenue.
 * 2. Credit purchases increase supplier payables; repayments NEVER count as new purchases.
 * 3. Sales/Purchase returns reverse revenue, cost, stock, and party balances cleanly.
 * 4. Net Sales = Total Sales - Sales Returns
 *    Gross Profit = Net Sales - Cost of Goods Sold
 *    Net Profit = Gross Profit + Additional Income - Operating Expenses
 * 5. Daily cash movement is strictly separated from profit.
 */
object AccountingEngine {

    fun resolveDateRange(
        preset: DateRangePreset,
        nowMs: Long = System.currentTimeMillis(),
        customStartMs: Long? = null,
        customEndMs: Long? = null
    ): DateRange {
        val cal = Calendar.getInstance(BengaliFormat.DHAKA_TZ).apply { timeInMillis = nowMs }
        return when (preset) {
            DateRangePreset.TODAY -> DateRange(
                BengaliFormat.startOfDay(nowMs),
                BengaliFormat.endOfDay(nowMs),
                "আজ (${BengaliFormat.formatDate(nowMs)})"
            )
            DateRangePreset.YESTERDAY -> {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                val t = cal.timeInMillis
                DateRange(BengaliFormat.startOfDay(t), BengaliFormat.endOfDay(t), "গতকাল (${BengaliFormat.formatDate(t)})")
            }
            DateRangePreset.THIS_WEEK -> {
                // Week starts Saturday in Bangladesh
                val end = BengaliFormat.endOfDay(nowMs)
                val startCal = Calendar.getInstance(BengaliFormat.DHAKA_TZ).apply {
                    timeInMillis = BengaliFormat.startOfDay(nowMs)
                    val dow = get(Calendar.DAY_OF_WEEK)
                    val daysSinceSat = (dow + 7 - Calendar.SATURDAY) % 7
                    add(Calendar.DAY_OF_YEAR, -daysSinceSat)
                }
                DateRange(startCal.timeInMillis, end, "এই সপ্তাহ")
            }
            DateRangePreset.THIS_MONTH -> DateRange(
                BengaliFormat.startOfMonth(nowMs),
                BengaliFormat.endOfMonth(nowMs),
                BengaliFormat.formatMonthYear(nowMs)
            )
            DateRangePreset.PREV_MONTH -> {
                cal.add(Calendar.MONTH, -1)
                val t = cal.timeInMillis
                DateRange(BengaliFormat.startOfMonth(t), BengaliFormat.endOfMonth(t), BengaliFormat.formatMonthYear(t))
            }
            DateRangePreset.THIS_YEAR -> DateRange(
                BengaliFormat.startOfYear(nowMs),
                BengaliFormat.endOfYear(nowMs),
                "বছর ${BengaliFormat.toBengaliDigits(cal.get(Calendar.YEAR).toString())}"
            )
            DateRangePreset.PREV_YEAR -> {
                cal.add(Calendar.YEAR, -1)
                val t = cal.timeInMillis
                DateRange(BengaliFormat.startOfYear(t), BengaliFormat.endOfYear(t), "বছর ${BengaliFormat.toBengaliDigits(cal.get(Calendar.YEAR).toString())}")
            }
            DateRangePreset.CUSTOM -> {
                val s = BengaliFormat.startOfDay(customStartMs ?: nowMs)
                val e = BengaliFormat.endOfDay(customEndMs ?: nowMs)
                DateRange(minOf(s, e), maxOf(s, e), "${BengaliFormat.formatDate(minOf(s, e))} - ${BengaliFormat.formatDate(maxOf(s, e))}")
            }
        }
    }

    /**
     * Weighted average cost calculation (integer poisha, safe against division by zero).
     */
    fun calculateWeightedAverageCostPoisha(
        existingQty: Int,
        existingAvgCostPoisha: Long,
        incomingQty: Int,
        incomingUnitCostPoisha: Long
    ): Long {
        if (incomingQty <= 0) return existingAvgCostPoisha
        if (existingQty <= 0) return incomingUnitCostPoisha
        val totalQty = existingQty.toLong() + incomingQty.toLong()
        val totalValue = (existingQty.toLong() * existingAvgCostPoisha) + (incomingQty.toLong() * incomingUnitCostPoisha)
        return totalValue / totalQty
    }

    fun calculateSaleTotals(
        subtotalPoisha: Long,
        discountPoisha: Long,
        paidPoisha: Long
    ): Triple<Long, Long, Long> {
        val safeSubtotal = maxOf(0L, subtotalPoisha)
        val safeDiscount = discountPoisha.coerceIn(0L, safeSubtotal)
        val total = safeSubtotal - safeDiscount
        val safePaid = maxOf(0L, paidPoisha)
        val due = total - safePaid // positive = due, negative = advance/overpaid
        return Triple(total, safePaid, due)
    }

    /**
     * Customer Balance = Opening Due + Active Credit Sales (duePoisha) - Subsequent Due Collections/Advances
     * Returns/Reversals are excluded by filtering status == ACTIVE.
     */
    fun computeCustomerSummaries(
        customers: List<CustomerEntity>,
        sales: List<SaleEntity>,
        payments: List<CustomerPaymentEntity>
    ): List<CustomerSummary> {
        return customers.map { customer ->
            val custSales = sales.filter { it.customerId == customer.id && it.status == TxStatus.ACTIVE }
            val custPayments = payments.filter { it.customerId == customer.id && it.status == TxStatus.ACTIVE }

            val totalPurchases = custSales.sumOf { it.totalPoisha }
            val totalCreditAdded = custSales.sumOf { it.duePoisha }
            val paidAtSale = custSales.sumOf { it.paidPoisha }
            val standalonePayments = custPayments.sumOf { it.amountPoisha }

            val currentBalance = customer.openingBalancePoisha + totalCreditAdded - standalonePayments
            val advance = if (currentBalance < 0L) -currentBalance else 0L
            val due = maxOf(0L, currentBalance)

            CustomerSummary(
                customer = customer,
                totalPurchasesPoisha = totalPurchases,
                totalCreditSalesPoisha = custSales.filter { it.duePoisha > 0L }.sumOf { it.duePoisha },
                totalPaymentsReceivedPoisha = paidAtSale + standalonePayments,
                advancePaidPoisha = advance,
                currentDuePoisha = due
            )
        }
    }

    /**
     * Supplier Payable = Opening Payable + Active Purchases Unpaid (payablePoisha) - Standalone Supplier Payments
     */
    fun computeSupplierSummaries(
        suppliers: List<SupplierEntity>,
        purchases: List<PurchaseEntity>,
        payments: List<SupplierPaymentEntity>
    ): List<SupplierSummary> {
        return suppliers.map { supplier ->
            val suppPurchases = purchases.filter { it.supplierId == supplier.id && it.status == TxStatus.ACTIVE }
            val suppPayments = payments.filter { it.supplierId == supplier.id && it.status == TxStatus.ACTIVE }

            val totalPurchases = suppPurchases.sumOf { it.totalPoisha }
            val unpaidFromPurchases = suppPurchases.sumOf { it.payablePoisha }
            val paidAtPurchase = suppPurchases.sumOf { it.paidPoisha }
            val standalonePayments = suppPayments.sumOf { it.amountPoisha }

            val balance = supplier.openingPayablePoisha + unpaidFromPurchases - standalonePayments
            val advance = if (balance < 0L) -balance else 0L
            val payable = maxOf(0L, balance)

            SupplierSummary(
                supplier = supplier,
                totalPurchasesPoisha = totalPurchases,
                totalPaymentsMadePoisha = paidAtPurchase + standalonePayments,
                advancePaidPoisha = advance,
                currentPayablePoisha = payable
            )
        }
    }

    /**
     * Inventory valuation using weighted average cost (or purchase price if WAvg is 0).
     */
    fun computeInventoryValuation(
        products: List<ProductEntity>,
        variants: List<ProductVariantEntity>
    ): Long {
        val variantsByProduct = variants.groupBy { it.productId }
        return products.filter { !it.archived }.sumOf { product ->
            val prodVariants = variantsByProduct[product.id].orEmpty()
            if (product.hasVariants && prodVariants.isNotEmpty()) {
                prodVariants.sumOf { v ->
                    val cost = if (v.weightedAvgCostPoisha > 0L) v.weightedAvgCostPoisha else v.purchasePricePoisha
                    maxOf(0, v.quantity).toLong() * cost
                }
            } else {
                val cost = if (product.weightedAvgCostPoisha > 0L) product.weightedAvgCostPoisha else product.purchasePricePoisha
                maxOf(0, product.quantity).toLong() * cost
            }
        }
    }

    /**
     * Accrual Profit & Loss Statement strictly obeying:
     * Net Sales = Total Sales - Sales Returns
     * Gross Profit = Net Sales - COGS
     * Net Profit = Gross Profit + Additional Income - Operating Expenses
     * Never calculates profit from cash-in minus cash-out.
     */
    fun computeProfitAndLoss(
        snapshot: DokanSnapshot,
        startMs: Long,
        endMs: Long,
        stockManagementEnabled: Boolean
    ): ProfitAndLossReport {
        val periodSales = snapshot.sales.filter { it.saleDate in startMs..endMs }
        val activeSales = periodSales.filter { it.status == TxStatus.ACTIVE }
        val returnedSales = periodSales.filter { it.status == TxStatus.RETURNED }

        val totalSales = periodSales.filter { it.status != TxStatus.REVERSED }.sumOf { it.totalPoisha }
        val salesReturns = returnedSales.sumOf { it.totalPoisha }
        val netSales = totalSales - salesReturns

        val recordedCogs = activeSales.sumOf { it.totalCostPoisha }
        val periodPurchases = snapshot.purchases
            .filter { it.purchaseDate in startMs..endMs && it.status == TxStatus.ACTIVE }
            .sumOf { it.totalPoisha }

        // If stock tracking is ON or sales carry explicit item costs, use COGS directly.
        // In simple notebook mode where no item cost was entered, fall back cleanly to net purchases.
        val usePurchaseBasis = !stockManagementEnabled && recordedCogs == 0L && periodPurchases > 0L
        val cogs = if (usePurchaseBasis) periodPurchases else recordedCogs

        val grossProfit = netSales - cogs
        val operatingExpenses = snapshot.expenses
            .filter { it.expenseDate in startMs..endMs && it.status == TxStatus.ACTIVE }
            .sumOf { it.amountPoisha }
        val additionalIncome = snapshot.additionalIncomes
            .filter { it.incomeDate in startMs..endMs && it.status == TxStatus.ACTIVE }
            .sumOf { it.amountPoisha }
        val netProfit = grossProfit + additionalIncome - operatingExpenses

        val totalReceivables = computeCustomerSummaries(
            snapshot.customers, snapshot.sales, snapshot.customerPayments
        ).sumOf { it.currentDuePoisha }

        val totalPayables = computeSupplierSummaries(
            snapshot.suppliers, snapshot.purchases, snapshot.supplierPayments
        ).sumOf { it.currentPayablePoisha }

        val inventoryValue = if (stockManagementEnabled) {
            computeInventoryValuation(snapshot.products, snapshot.variants)
        } else 0L

        return ProfitAndLossReport(
            totalSalesPoisha = totalSales,
            salesReturnsPoisha = salesReturns,
            netSalesPoisha = netSales,
            cogsPoisha = cogs,
            usedPurchaseBasisForCogs = usePurchaseBasis,
            grossProfitPoisha = grossProfit,
            operatingExpensesPoisha = operatingExpenses,
            additionalIncomePoisha = additionalIncome,
            netProfitPoisha = netProfit,
            totalReceivablesPoisha = totalReceivables,
            totalPayablesPoisha = totalPayables,
            inventoryValuationPoisha = inventoryValue
        )
    }

    /**
     * Daily Cash Movement reconciliation (strictly separate from profit!).
     */
    fun computeDailyCashSummary(
        snapshot: DokanSnapshot,
        dayEpochMs: Long,
        openingCashPoisha: Long
    ): DailyCashSummary {
        val start = BengaliFormat.startOfDay(dayEpochMs)
        val end = BengaliFormat.endOfDay(dayEpochMs)
        val dayKey = BengaliFormat.formatDayKey(dayEpochMs)

        val daySales = snapshot.sales.filter { it.saleDate in start..end && it.status == TxStatus.ACTIVE }
        val totalSales = daySales.sumOf { it.totalPoisha }
        val cashSales = daySales.sumOf { minOf(it.paidPoisha, it.totalPoisha) }
        val creditSales = daySales.sumOf { maxOf(0L, it.duePoisha) }

        val duesCollected = snapshot.customerPayments
            .filter { it.paymentDate in start..end && it.status == TxStatus.ACTIVE }
            .sumOf { it.amountPoisha }

        val dayPurchases = snapshot.purchases.filter { it.purchaseDate in start..end && it.status == TxStatus.ACTIVE }
        val totalPurchases = dayPurchases.sumOf { it.totalPoisha }
        val cashPurchases = dayPurchases.sumOf { minOf(it.paidPoisha, it.totalPoisha) }

        val supplierPayments = snapshot.supplierPayments
            .filter { it.paymentDate in start..end && it.status == TxStatus.ACTIVE }
            .sumOf { it.amountPoisha }

        val totalExpenses = snapshot.expenses
            .filter { it.expenseDate in start..end && it.status == TxStatus.ACTIVE }
            .sumOf { it.amountPoisha }

        val additionalIncome = snapshot.additionalIncomes
            .filter { it.incomeDate in start..end && it.status == TxStatus.ACTIVE }
            .sumOf { it.amountPoisha }

        val cashIn = cashSales + duesCollected + additionalIncome
        val cashOut = cashPurchases + supplierPayments + totalExpenses
        val netCashMovement = cashIn - cashOut
        val expectedCash = openingCashPoisha + netCashMovement

        return DailyCashSummary(
            dayKey = dayKey,
            openingCashPoisha = openingCashPoisha,
            totalSalesPoisha = totalSales,
            cashSalesPoisha = cashSales,
            creditSalesPoisha = creditSales,
            duesCollectedPoisha = duesCollected,
            totalPurchasesPoisha = totalPurchases,
            cashPurchasesPoisha = cashPurchases,
            supplierPaymentsPoisha = supplierPayments,
            totalExpensesPoisha = totalExpenses,
            additionalIncomePoisha = additionalIncome,
            netCashMovementPoisha = netCashMovement,
            expectedCashPoisha = expectedCash
        )
    }

    fun computeDashboardMetrics(
        snapshot: DokanSnapshot,
        stockManagementEnabled: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): DashboardMetrics {
        val todayStart = BengaliFormat.startOfDay(nowMs)
        val todayEnd = BengaliFormat.endOfDay(nowMs)

        val todaySales = snapshot.sales.filter { it.saleDate in todayStart..todayEnd && it.status == TxStatus.ACTIVE }
        val todayTotalSales = todaySales.sumOf { it.totalPoisha }
        val todayCashSales = todaySales.sumOf { minOf(it.paidPoisha, it.totalPoisha) }
        val todayCreditSales = todaySales.sumOf { maxOf(0L, it.duePoisha) }

        val todayTotalPurchases = snapshot.purchases
            .filter { it.purchaseDate in todayStart..todayEnd && it.status == TxStatus.ACTIVE }
            .sumOf { it.totalPoisha }

        val todayExpenses = snapshot.expenses
            .filter { it.expenseDate in todayStart..todayEnd && it.status == TxStatus.ACTIVE }
            .sumOf { it.amountPoisha }

        val todayPnl = computeProfitAndLoss(snapshot, todayStart, todayEnd, stockManagementEnabled)

        val custSummaries = computeCustomerSummaries(snapshot.customers, snapshot.sales, snapshot.customerPayments)
        val suppSummaries = computeSupplierSummaries(snapshot.suppliers, snapshot.purchases, snapshot.supplierPayments)

        val totalCustDue = custSummaries.sumOf { it.currentDuePoisha }
        val totalSuppPayable = suppSummaries.sumOf { it.currentPayablePoisha }

        val variantsByProd = snapshot.variants.groupBy { it.productId }
        val lowStockProds = if (stockManagementEnabled) {
            snapshot.products.filter { p ->
                if (p.archived) return@filter false
                val totalQty = if (p.hasVariants && !variantsByProd[p.id].isNullOrEmpty()) {
                    variantsByProd[p.id]!!.sumOf { it.quantity }
                } else p.quantity
                totalQty <= p.minStockLevel
            }
        } else emptyList()

        // 7-day daily sales chart
        val dailyChart = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance(BengaliFormat.DHAKA_TZ).apply {
                timeInMillis = nowMs
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val s = BengaliFormat.startOfDay(cal.timeInMillis)
            val e = BengaliFormat.endOfDay(cal.timeInMillis)
            val total = snapshot.sales
                .filter { it.saleDate in s..e && it.status == TxStatus.ACTIVE }
                .sumOf { it.totalPoisha }
            ChartPoint(BengaliFormat.bengaliWeekdayShort(cal.get(Calendar.DAY_OF_WEEK)), total)
        }

        // 6-month sales & profit charts
        val monthlySales = mutableListOf<ChartPoint>()
        val monthlyProfit = mutableListOf<ChartPoint>()
        for (monthsAgo in 5 downTo 0) {
            val cal = Calendar.getInstance(BengaliFormat.DHAKA_TZ).apply {
                timeInMillis = nowMs
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -monthsAgo)
            }
            val s = BengaliFormat.startOfMonth(cal.timeInMillis)
            val e = BengaliFormat.endOfMonth(cal.timeInMillis)
            val label = BengaliFormat.bengaliMonthShort(cal.get(Calendar.MONTH))
            val pnl = computeProfitAndLoss(snapshot, s, e, stockManagementEnabled)
            monthlySales.add(ChartPoint(label, pnl.netSalesPoisha))
            monthlyProfit.add(ChartPoint(label, pnl.netProfitPoisha))
        }

        // Current month expense breakdown
        val monthStart = BengaliFormat.startOfMonth(nowMs)
        val monthEnd = BengaliFormat.endOfMonth(nowMs)
        val expenseBreakdown = snapshot.expenses
            .filter { it.expenseDate in monthStart..monthEnd && it.status == TxStatus.ACTIVE }
            .groupBy { it.category }
            .map { (cat, list) -> ChartPoint(cat, list.sumOf { it.amountPoisha }) }
            .sortedByDescending { it.valuePoisha }

        // Recent transactions unified feed
        val recents = mutableListOf<RecentTransactionItem>()
        snapshot.sales.take(15).forEach { s ->
            recents.add(
                RecentTransactionItem(
                    id = s.id,
                    title = "বিক্রি · ${s.customerName}",
                    subtitle = "${s.invoiceNumber} • ${if (s.status == TxStatus.RETURNED) "ফেরত" else if (s.duePoisha > 0L) "বাকি" else "নগদ"}",
                    amountPoisha = s.totalPoisha,
                    timestamp = s.saleDate,
                    type = if (s.status == TxStatus.RETURNED) "RETURN" else "SALE",
                    isInflow = s.status != TxStatus.RETURNED
                )
            )
        }
        snapshot.purchases.take(10).forEach { p ->
            recents.add(
                RecentTransactionItem(
                    id = p.id,
                    title = "ক্রয় · ${p.supplierName}",
                    subtitle = p.invoiceNumber,
                    amountPoisha = p.totalPoisha,
                    timestamp = p.purchaseDate,
                    type = "PURCHASE",
                    isInflow = false
                )
            )
        }
        snapshot.customerPayments.take(10).forEach { cp ->
            recents.add(
                RecentTransactionItem(
                    id = cp.id,
                    title = "টাকা গ্রহণ · ${cp.customerName}",
                    subtitle = "পূর্বের বকেয়া আদায়",
                    amountPoisha = cp.amountPoisha,
                    timestamp = cp.paymentDate,
                    type = "CUST_PAY",
                    isInflow = true
                )
            )
        }
        snapshot.supplierPayments.take(10).forEach { sp ->
            recents.add(
                RecentTransactionItem(
                    id = sp.id,
                    title = "টাকা প্রদান · ${sp.supplierName}",
                    subtitle = "পাইকারের দেনা পরিশোধ",
                    amountPoisha = sp.amountPoisha,
                    timestamp = sp.paymentDate,
                    type = "SUPP_PAY",
                    isInflow = false
                )
            )
        }
        snapshot.expenses.take(10).forEach { ex ->
            recents.add(
                RecentTransactionItem(
                    id = ex.id,
                    title = "খরচ · ${ex.category}",
                    subtitle = ex.description.ifBlank { "দোকানের খরচ" },
                    amountPoisha = ex.amountPoisha,
                    timestamp = ex.expenseDate,
                    type = "EXPENSE",
                    isInflow = false
                )
            )
        }
        snapshot.additionalIncomes.take(10).forEach { inc ->
            recents.add(
                RecentTransactionItem(
                    id = inc.id,
                    title = "অতিরিক্ত আয় · ${inc.category}",
                    subtitle = inc.description.ifBlank { "অন্যান্য আয়" },
                    amountPoisha = inc.amountPoisha,
                    timestamp = inc.incomeDate,
                    type = "INCOME",
                    isInflow = true
                )
            )
        }

        return DashboardMetrics(
            todayTotalSalesPoisha = todayTotalSales,
            todayCashSalesPoisha = todayCashSales,
            todayCreditSalesPoisha = todayCreditSales,
            todayTotalPurchasesPoisha = todayTotalPurchases,
            todayTotalExpensesPoisha = todayExpenses,
            todayGrossProfitPoisha = todayPnl.grossProfitPoisha,
            todayNetProfitPoisha = todayPnl.netProfitPoisha,
            totalCustomerDuePoisha = totalCustDue,
            totalSupplierPayablePoisha = totalSuppPayable,
            totalStockValuePoisha = if (stockManagementEnabled) computeInventoryValuation(snapshot.products, snapshot.variants) else 0L,
            lowStockCount = lowStockProds.size,
            lowStockProducts = lowStockProds,
            dailySalesChart = dailyChart,
            monthlySalesChart = monthlySales,
            monthlyProfitChart = monthlyProfit,
            expenseBreakdown = expenseBreakdown,
            recentTransactions = recents.sortedByDescending { it.timestamp }.take(10),
            topDueCustomers = custSummaries.filter { it.currentDuePoisha > 0L }.sortedByDescending { it.currentDuePoisha }.take(5),
            topPayableSuppliers = suppSummaries.filter { it.currentPayablePoisha > 0L }.sortedByDescending { it.currentPayablePoisha }.take(5)
        )
    }
}
