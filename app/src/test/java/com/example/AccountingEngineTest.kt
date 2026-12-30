package com.example

import com.example.data.local.*
import com.example.domain.AccountingEngine
import com.example.domain.DokanSnapshot
import com.example.util.BengaliFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingEngineTest {

    @Test
    fun bengaliFormat_formatsTakaAndDigitsAccurately() {
        assertEquals("৳১,২৫০", BengaliFormat.formatTaka(125000L))
        assertEquals("৳১,২৫০.৫০", BengaliFormat.formatTaka(125050L))
        assertEquals("-৳৫০০", BengaliFormat.formatTaka(-50000L))
        assertEquals("৳১,২৫,০০০", BengaliFormat.formatTaka(12500000L))
        assertEquals(125050L, BengaliFormat.parseTakaToPoisha("৳১,২৫০.৫০"))
        assertEquals(200000L, BengaliFormat.parseTakaToPoisha("2000"))
    }

    @Test
    fun customerLedger_matchesPromptExampleAndDoesNotInflateSalesRevenue() {
        // Prompt example: Previous due ৳2,000 + New purchase ৳1,500 - Payment received ৳1,000 = Current due ৳2,500
        val customer = CustomerEntity(
            id = "c1", ownerUid = "u1", name = "করিম সাহেব", openingBalancePoisha = 200000L
        )
        val sale = SaleEntity(
            id = "s1", ownerUid = "u1", invoiceNumber = "বিক্রি-০০০০১",
            customerId = "c1", customerName = "করিম সাহেব",
            subtotalPoisha = 150000L, discountPoisha = 0L, totalPoisha = 150000L,
            paidPoisha = 0L, duePoisha = 150000L, totalCostPoisha = 100000L,
            saleDate = 1000L
        )
        val payment = CustomerPaymentEntity(
            id = "cp1", ownerUid = "u1", customerId = "c1", customerName = "করিম সাহেব",
            amountPoisha = 100000L, paymentDate = 2000L
        )

        val summary = AccountingEngine.computeCustomerSummaries(
            listOf(customer), listOf(sale), listOf(payment)
        ).first()

        assertEquals(250000L, summary.currentDuePoisha)
        assertEquals(150000L, summary.totalPurchasesPoisha)
        assertEquals(100000L, summary.totalPaymentsReceivedPoisha)

        // Verify due collection NEVER inflates sales revenue!
        val pnl = AccountingEngine.computeProfitAndLoss(
            DokanSnapshot(
                customers = listOf(customer),
                sales = listOf(sale),
                customerPayments = listOf(payment)
            ),
            startMs = 0L, endMs = 10000L, stockManagementEnabled = true
        )
        assertEquals(150000L, pnl.netSalesPoisha) // NOT 250000L!
        assertEquals(50000L, pnl.grossProfitPoisha)
        assertEquals(50000L, pnl.netProfitPoisha)
    }

    @Test
    fun supplierLedger_matchesPromptExampleAndDoesNotInflatePurchases() {
        // Prompt example: Previous payable ৳10,000 + New purchase ৳5,000 - Payment made ৳7,000 = Current payable ৳8,000
        val supplier = SupplierEntity(
            id = "sup1", ownerUid = "u1", name = "নূর ক্লথ স্টোর", openingPayablePoisha = 1000000L
        )
        val purchase = PurchaseEntity(
            id = "p1", ownerUid = "u1", invoiceNumber = "ক্রয়-০০০০১",
            supplierId = "sup1", supplierName = "নূর ক্লথ স্টোর",
            subtotalPoisha = 500000L, discountPoisha = 0L, totalPoisha = 500000L,
            paidPoisha = 0L, payablePoisha = 500000L, purchaseDate = 1000L
        )
        val payment = SupplierPaymentEntity(
            id = "sp1", ownerUid = "u1", supplierId = "sup1", supplierName = "নূর ক্লথ স্টোর",
            amountPoisha = 700000L, paymentDate = 2000L
        )

        val summary = AccountingEngine.computeSupplierSummaries(
            listOf(supplier), listOf(purchase), listOf(payment)
        ).first()

        assertEquals(800000L, summary.currentPayablePoisha)
        assertEquals(500000L, summary.totalPurchasesPoisha)
        assertEquals(700000L, summary.totalPaymentsMadePoisha)
    }

    @Test
    fun profitAndLoss_appliesExactFormulasAndExcludesReturns() {
        val activeSale = SaleEntity(
            id = "s1", ownerUid = "u1", invoiceNumber = "বিক্রি-০০০০১",
            subtotalPoisha = 1000000L, discountPoisha = 50000L, totalPoisha = 950000L,
            paidPoisha = 500000L, duePoisha = 450000L, totalCostPoisha = 600000L,
            saleDate = 5000L, status = TxStatus.ACTIVE
        )
        val returnedSale = SaleEntity(
            id = "s2", ownerUid = "u1", invoiceNumber = "বিক্রি-০০০০২",
            subtotalPoisha = 200000L, discountPoisha = 0L, totalPoisha = 200000L,
            paidPoisha = 200000L, duePoisha = 0L, totalCostPoisha = 120000L,
            saleDate = 5500L, status = TxStatus.RETURNED
        )
        val expense = ExpenseEntity(
            id = "e1", ownerUid = "u1", category = "দোকান ভাড়া",
            amountPoisha = 150000L, expenseDate = 6000L
        )
        val extraIncome = AdditionalIncomeEntity(
            id = "i1", ownerUid = "u1", category = "কমিশন",
            amountPoisha = 30000L, incomeDate = 6500L
        )

        val pnl = AccountingEngine.computeProfitAndLoss(
            DokanSnapshot(
                sales = listOf(activeSale, returnedSale),
                expenses = listOf(expense),
                additionalIncomes = listOf(extraIncome)
            ),
            startMs = 0L, endMs = 10000L, stockManagementEnabled = true
        )

        // Total Sales = 9,500 + 2,000 = 11,500; Returns = 2,000 -> Net Sales = 9,500
        assertEquals(1150000L, pnl.totalSalesPoisha)
        assertEquals(200000L, pnl.salesReturnsPoisha)
        assertEquals(950000L, pnl.netSalesPoisha)
        // Gross Profit = 9,500 - 6,000 = 3,500
        assertEquals(350000L, pnl.grossProfitPoisha)
        // Net Profit = 3,500 + 300 - 1,500 = 2,300
        assertEquals(230000L, pnl.netProfitPoisha)
        assertFalse(pnl.usedPurchaseBasisForCogs)
    }

    @Test
    fun weightedAverageCost_computesAccuratelyInPoisha() {
        // 10 pcs @ ৳500 + 10 pcs @ ৳700 = 20 pcs @ ৳600
        val avg = AccountingEngine.calculateWeightedAverageCostPoisha(
            existingQty = 10, existingAvgCostPoisha = 50000L,
            incomingQty = 10, incomingUnitCostPoisha = 70000L
        )
        assertEquals(60000L, avg)
    }

    @Test
    fun dailyClosing_separatesCashMovementFromProfit() {
        val now = BengaliFormat.startOfDay(1_767_000_000_000L) + 3600_000L
        val snapshot = DokanSnapshot(
            sales = listOf(
                SaleEntity(
                    id = "s1", ownerUid = "u1", invoiceNumber = "বিক্রি-০০০০১",
                    subtotalPoisha = 500000L, totalPoisha = 500000L,
                    paidPoisha = 300000L, duePoisha = 200000L, totalCostPoisha = 350000L,
                    saleDate = now
                )
            ),
            customerPayments = listOf(
                CustomerPaymentEntity(
                    id = "cp1", ownerUid = "u1", customerId = "c1", customerName = "রহিম",
                    amountPoisha = 100000L, paymentDate = now
                )
            ),
            expenses = listOf(
                ExpenseEntity(
                    id = "e1", ownerUid = "u1", category = "খাবার খরচ",
                    amountPoisha = 50000L, expenseDate = now
                )
            )
        )

        val daily = AccountingEngine.computeDailyCashSummary(snapshot, now, openingCashPoisha = 200000L)
        // Cash in = 3,000 + 1,000 = 4,000; Cash out = 500; Net movement = +3,500
        assertEquals(350000L, daily.netCashMovementPoisha)
        // Expected cash = 2,000 + 3,500 = 5,500
        assertEquals(550000L, daily.expectedCashPoisha)
        // Verify Profit is separate from Cash Movement (Net Profit = 5,000 - 3,500 - 500 = 1,000)
        val pnl = AccountingEngine.computeProfitAndLoss(
            snapshot, BengaliFormat.startOfDay(now), BengaliFormat.endOfDay(now), true
        )
        assertEquals(100000L, pnl.netProfitPoisha)
        assertTrue(pnl.netProfitPoisha != daily.netCashMovementPoisha)
    }
}
