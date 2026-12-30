package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TxStatus
import com.example.domain.AccountingEngine
import com.example.domain.DateRangePreset
import com.example.domain.ReportType
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat

@Composable
fun ReportsScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val dokanColors = LocalDokanColors.current
    var selectedReport by remember { mutableStateOf<ReportType?>(null) }
    var selectedPreset by remember { mutableStateOf(DateRangePreset.THIS_MONTH) }
    var customStartMs by remember { mutableStateOf<Long?>(null) }
    var customEndMs by remember { mutableStateOf<Long?>(null) }
    var showDateRangePicker by remember { mutableStateOf(false) }

    val dateRange = remember(selectedPreset, customStartMs, customEndMs) {
        AccountingEngine.resolveDateRange(
            preset = selectedPreset,
            customStartMs = customStartMs,
            customEndMs = customEndMs
        )
    }
    val pnl = remember(state.snapshot, dateRange, state.settings.stockManagementEnabled) {
        AccountingEngine.computeProfitAndLoss(
            state.snapshot, dateRange.startMs, dateRange.endMs, state.settings.stockManagementEnabled
        )
    }

    if (showDateRangePicker) {
        CustomDateRangeDialog(
            initialStartMs = customStartMs ?: dateRange.startMs,
            initialEndMs = customEndMs ?: dateRange.endMs,
            onDismiss = { showDateRangePicker = false },
            onConfirm = { start, end ->
                customStartMs = start
                customEndMs = end
                selectedPreset = DateRangePreset.CUSTOM
                showDateRangePicker = false
            }
        )
    }

    if (selectedReport != null) {
        ReportDetailView(
            reportType = selectedReport!!,
            dateRangeLabel = dateRange.labelBn,
            selectedPreset = selectedPreset,
            onSelectPreset = { preset ->
                if (preset == DateRangePreset.CUSTOM) {
                    showDateRangePicker = true
                } else {
                    selectedPreset = preset
                }
            },
            state = state,
            pnl = pnl,
            startMs = dateRange.startMs,
            endMs = dateRange.endMs,
            viewModel = viewModel,
            activityContext = context,
            onBack = { selectedReport = null }
        )
        return
    }

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "রিপোর্ট ও লাভ-ক্ষতি",
                subtitle = "মাসিক, বার্ষিক ও সকল ১২টি আর্থিক রিপোর্ট",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Instant Monthly P&L Spotlight
            item {
                DokanCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        "চলতি মাসের লাভ-ক্ষতি (${dateRange.labelBn})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("নিট বিক্রি", style = MaterialTheme.typography.labelSmall)
                            Text(BengaliFormat.formatTaka(pnl.netSalesPoisha), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("মোট লাভ", style = MaterialTheme.typography.labelSmall)
                            Text(BengaliFormat.formatTaka(pnl.grossProfitPoisha), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = dokanColors.profit)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("নিট লাভ", style = MaterialTheme.typography.labelSmall)
                            Text(
                                BengaliFormat.formatTaka(pnl.netProfitPoisha),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (pnl.netProfitPoisha >= 0L) dokanColors.profit else dokanColors.due
                            )
                        }
                    }
                }
            }

            item { SectionTitle(title = "সকল রিপোর্ট (${BengaliFormat.formatInt(ReportType.entries.size)}টি)") }

            items(ReportType.entries) { report ->
                DokanCard(onClick = { selectedReport = report }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Assessment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(report.titleBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(report.subtitleBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportDetailView(
    reportType: ReportType,
    dateRangeLabel: String,
    selectedPreset: DateRangePreset,
    onSelectPreset: (DateRangePreset) -> Unit,
    state: DokanUiState,
    pnl: com.example.domain.ProfitAndLossReport,
    startMs: Long,
    endMs: Long,
    viewModel: DokanViewModel,
    activityContext: android.content.Context,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val dokanColors = LocalDokanColors.current
    val shopName = state.snapshot.shopProfile?.shopName ?: "Smart Dokan"

    val rows: List<Pair<String, String>> = remember(reportType, state, pnl, startMs, endMs) {
        when (reportType) {
            ReportType.PROFIT_AND_LOSS -> listOf(
                "মোট বিক্রি" to BengaliFormat.formatTaka(pnl.totalSalesPoisha),
                "বিক্রি ফেরত" to "-${BengaliFormat.formatTaka(pnl.salesReturnsPoisha)}",
                "নিট বিক্রি (Net Sales)" to BengaliFormat.formatTaka(pnl.netSalesPoisha),
                (if (pnl.usedPurchaseBasisForCogs) "পণ্য ক্রয়মূল্য (ক্রয় ভিত্তিক)" else "বিক্রীত পণ্যের খরচ (COGS)") to BengaliFormat.formatTaka(pnl.cogsPoisha),
                "মোট লাভ (Gross Profit)" to BengaliFormat.formatTaka(pnl.grossProfitPoisha),
                "অতিরিক্ত আয়" to BengaliFormat.formatTaka(pnl.additionalIncomePoisha),
                "পরিচালন খরচ (Expenses)" to "-${BengaliFormat.formatTaka(pnl.operatingExpensesPoisha)}",
                "নিট লাভ (Net Profit)" to BengaliFormat.formatTaka(pnl.netProfitPoisha),
                "মোট কাস্টমার পাওনা" to BengaliFormat.formatTaka(pnl.totalReceivablesPoisha),
                "মোট সরবরাহকারী দেনা" to BengaliFormat.formatTaka(pnl.totalPayablesPoisha),
                "সমাপনী স্টক মূল্য" to BengaliFormat.formatTaka(pnl.inventoryValuationPoisha)
            )
            ReportType.DAILY_SALES, ReportType.MONTHLY_SALES, ReportType.YEARLY_SALES -> {
                val periodSales = state.snapshot.sales.filter { it.saleDate in startMs..endMs && it.status == TxStatus.ACTIVE }
                buildList {
                    add("মোট বিক্রি" to BengaliFormat.formatTaka(periodSales.sumOf { it.totalPoisha }))
                    add("নগদ প্রাপ্তি" to BengaliFormat.formatTaka(periodSales.sumOf { minOf(it.paidPoisha, it.totalPoisha) }))
                    add("বাকিতে বিক্রি" to BengaliFormat.formatTaka(periodSales.sumOf { maxOf(0L, it.duePoisha) }))
                    periodSales.forEach { s ->
                        add("${s.invoiceNumber} · ${s.customerName} (${BengaliFormat.formatDate(s.saleDate)})" to BengaliFormat.formatTaka(s.totalPoisha))
                    }
                }
            }
            ReportType.PURCHASE -> {
                val list = state.snapshot.purchases.filter { it.purchaseDate in startMs..endMs && it.status == TxStatus.ACTIVE }
                buildList {
                    add("মোট ক্রয়" to BengaliFormat.formatTaka(list.sumOf { it.totalPoisha }))
                    add("পরিশোধিত" to BengaliFormat.formatTaka(list.sumOf { minOf(it.paidPoisha, it.totalPoisha) }))
                    add("বাকি দেনা" to BengaliFormat.formatTaka(list.sumOf { maxOf(0L, it.payablePoisha) }))
                    list.forEach { p ->
                        add("${p.invoiceNumber} · ${p.supplierName} (${BengaliFormat.formatDate(p.purchaseDate)})" to BengaliFormat.formatTaka(p.totalPoisha))
                    }
                }
            }
            ReportType.EXPENSE -> {
                val list = state.snapshot.expenses.filter { it.expenseDate in startMs..endMs && it.status == TxStatus.ACTIVE }
                buildList {
                    add("মোট খরচ" to BengaliFormat.formatTaka(list.sumOf { it.amountPoisha }))
                    list.groupBy { it.category }.forEach { (cat, items) ->
                        add("খাত: $cat" to BengaliFormat.formatTaka(items.sumOf { it.amountPoisha }))
                    }
                    list.forEach { e ->
                        add("${e.category} · ${BengaliFormat.formatDate(e.expenseDate)}" to BengaliFormat.formatTaka(e.amountPoisha))
                    }
                }
            }
            ReportType.CUSTOMER_DUE, ReportType.CUSTOMER_STATEMENT -> {
                buildList {
                    add("মোট পাওনা" to BengaliFormat.formatTaka(state.customerSummaries.sumOf { it.currentDuePoisha }))
                    state.customerSummaries.sortedByDescending { it.currentDuePoisha }.forEach { cs ->
                        add("${cs.customer.name} (${BengaliFormat.displayPhone(cs.customer.phone)})" to BengaliFormat.formatTaka(cs.currentDuePoisha))
                    }
                }
            }
            ReportType.SUPPLIER_PAYABLE, ReportType.SUPPLIER_STATEMENT -> {
                buildList {
                    add("মোট দেনা" to BengaliFormat.formatTaka(state.supplierSummaries.sumOf { it.currentPayablePoisha }))
                    state.supplierSummaries.sortedByDescending { it.currentPayablePoisha }.forEach { ss ->
                        add(ss.supplier.businessName.ifBlank { ss.supplier.name } to BengaliFormat.formatTaka(ss.currentPayablePoisha))
                    }
                }
            }
            ReportType.PRODUCT_STOCK -> {
                buildList {
                    add("মোট স্টক মূল্য" to BengaliFormat.formatTaka(state.dashboard.totalStockValuePoisha))
                    state.snapshot.products.filter { !it.archived }.forEach { p ->
                        val cost = if (p.weightedAvgCostPoisha > 0L) p.weightedAvgCostPoisha else p.purchasePricePoisha
                        add("${p.name} (${BengaliFormat.formatQuantity(p.quantity)} ${p.unit})" to BengaliFormat.formatTaka(p.quantity.toLong() * cost))
                    }
                }
            }
            ReportType.DAILY_CLOSING -> {
                state.snapshot.dailyClosings.map { dc ->
                    "${BengaliFormat.formatDate(dc.closingDate)} (পার্থক্য: ${BengaliFormat.formatTaka(dc.variancePoisha)})" to BengaliFormat.formatTaka(dc.actualCashPoisha)
                }.ifEmpty { listOf("কোনো ক্লোজিং সংরক্ষিত নেই" to "৳০") }
            }
        }
    }

    Scaffold(
        topBar = {
            DokanTopBar(title = reportType.titleBn, subtitle = dateRangeLabel, onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DateRangePreset.entries) { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.labelBn) }
                    )
                }
            }

            // Export Actions Row: PDF Share, Print, Excel CSV
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val pdf = viewModel.exportManager.generateReportPdf(shopName, reportType.titleBn, dateRangeLabel, rows)
                        viewModel.exportManager.shareFile(pdf, "application/pdf", "${reportType.titleBn} শেয়ার")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF")
                }
                OutlinedButton(
                    onClick = {
                        val pdf = viewModel.exportManager.generateReportPdf(shopName, reportType.titleBn, dateRangeLabel, rows)
                        viewModel.exportManager.printPdfFile(activityContext, pdf, reportType.titleBn)
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("প্রিন্ট")
                }
                OutlinedButton(
                    onClick = {
                        val csv = viewModel.exportManager.generateCsvReport(
                            fileName = reportType.name.lowercase(),
                            headers = listOf("বিবরণ", "পরিমাণ"),
                            rows = rows.map { listOf(it.first, it.second) }
                        )
                        viewModel.exportManager.shareFile(csv, "text/csv", "${reportType.titleBn} Excel CSV")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Excel")
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (reportType == ReportType.PROFIT_AND_LOSS && pnl.usedPurchaseBasisForCogs) {
                    item {
                        Surface(color = dokanColors.brassContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "সহজ খাতা মোডে পণ্যের ক্রয়মূল্য না থাকলে মোট ক্রয়কে COGS হিসেবে ধরা হয়েছে। স্টক ম্যানেজমেন্ট চালু করলে Weighted Average Cost ব্যবহার হবে।",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                items(rows) { (label, value) ->
                    DokanCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                value,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (value.startsWith("-")) dokanColors.due else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDateRangeDialog(
    initialStartMs: Long,
    initialEndMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit
) {
    val pickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialStartMs,
        initialSelectedEndDateMillis = initialEndMs
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val start = pickerState.selectedStartDateMillis
                    val end = pickerState.selectedEndDateMillis ?: start
                    if (start != null && end != null) {
                        onConfirm(start, end)
                    } else {
                        onDismiss()
                    }
                },
                enabled = pickerState.selectedStartDateMillis != null
            ) {
                Text("প্রয়োগ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    ) {
        DateRangePicker(
            state = pickerState,
            title = { Text("তারিখের পরিসর নির্বাচন করুন", modifier = Modifier.padding(16.dp)) },
            modifier = Modifier.heightIn(max = 460.dp)
        )
    }
}
