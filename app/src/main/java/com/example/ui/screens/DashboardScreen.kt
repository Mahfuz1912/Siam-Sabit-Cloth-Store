package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.util.BengaliFormat

@Composable
fun DashboardScreen(
    state: DokanUiState,
    onQuickNewSale: () -> Unit,
    onQuickNewPurchase: () -> Unit,
    onQuickNewCustomer: () -> Unit,
    onQuickNewSupplier: () -> Unit,
    onQuickNewExpense: () -> Unit,
    onQuickReceiveMoney: () -> Unit,
    onQuickPayMoney: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenSuppliers: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenReports: () -> Unit,
    onSyncNow: () -> Unit
) {
    val dokanColors = LocalDokanColors.current
    val dash = state.dashboard
    val shop = state.snapshot.shopProfile
    var selectedChartTab by remember { mutableIntStateOf(0) } // 0=দৈনিক বিক্রি, 1=মাসিক বিক্রি, 2=মাসিক লাভ

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Warm Teal-Gold Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(dokanColors.heroStart, dokanColors.heroEnd)
                        ),
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
                    )
                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = shop?.shopName ?: "Smart Dokan",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "আজ: ${BengaliFormat.formatDate(System.currentTimeMillis())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        SyncStatusPill(
                            isOnline = state.isOnline,
                            isSyncing = state.isSyncing,
                            pendingCount = state.snapshot.pendingSyncCount,
                            failedCount = state.snapshot.failedSyncCount,
                            onClick = onSyncNow
                        )
                    }

                    // Gold hairline divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(dokanColors.brass.copy(alpha = 0.6f))
                    )

                    // Today's Total Sales & Profit Spotlight
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "আজকের মোট বিক্রি",
                                style = MaterialTheme.typography.bodySmall,
                                color = dokanColors.brassContainer
                            )
                            Text(
                                text = BengaliFormat.formatTaka(dash.todayTotalSalesPoisha),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "আজকের নিট লাভ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = dokanColors.brassContainer
                                )
                                Text(
                                    text = BengaliFormat.formatTaka(dash.todayNetProfitPoisha),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dash.todayNetProfitPoisha >= 0L) Color(0xFFB5F2CE) else Color(0xFFFFCFC7)
                                )
                            }
                        }
                    }

                    // Cash vs Credit mini-strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMiniPill(
                            label = "নগদ বিক্রি",
                            value = BengaliFormat.formatTaka(dash.todayCashSalesPoisha),
                            modifier = Modifier.weight(1f)
                        )
                        HeroMiniPill(
                            label = "বাকিতে বিক্রি",
                            value = BengaliFormat.formatTaka(dash.todayCreditSalesPoisha),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Quick Actions (All 7 required quick actions!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(
                    title = "দ্রুত কাজ",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        QuickActionButton("নতুন বিক্রি", Icons.Rounded.PointOfSale, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, onQuickNewSale, "quick_new_sale")
                    }
                    item {
                        QuickActionButton("নতুন ক্রয়", Icons.Rounded.ShoppingBag, dokanColors.brass, dokanColors.brassContainer, onQuickNewPurchase, "quick_new_purchase")
                    }
                    item {
                        QuickActionButton("টাকা গ্রহণ", Icons.Rounded.CallReceived, dokanColors.profit, dokanColors.profitContainer, onQuickReceiveMoney, "quick_receive_money")
                    }
                    item {
                        QuickActionButton("টাকা প্রদান", Icons.Rounded.CallMade, dokanColors.due, dokanColors.dueContainer, onQuickPayMoney, "quick_pay_money")
                    }
                    item {
                        QuickActionButton("নতুন খরচ", Icons.Rounded.ReceiptLong, dokanColors.due, dokanColors.dueContainer, onQuickNewExpense, "quick_new_expense")
                    }
                    item {
                        QuickActionButton("নতুন কাস্টমার", Icons.Rounded.PersonAdd, dokanColors.cash, dokanColors.cashContainer, onQuickNewCustomer, "quick_new_customer")
                    }
                    item {
                        QuickActionButton("নতুন পাইকার", Icons.Rounded.Store, dokanColors.brass, dokanColors.brassContainer, onQuickNewSupplier, "quick_new_supplier")
                    }
                }
            }
        }

        // Core Today Metrics Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        label = "আজকের মোট ক্রয়",
                        amountPoisha = dash.todayTotalPurchasesPoisha,
                        icon = Icons.Rounded.Inventory2,
                        accentColor = dokanColors.cash,
                        accentBg = dokanColors.cashContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickNewPurchase
                    )
                    MetricCard(
                        label = "আজকের মোট খরচ",
                        amountPoisha = dash.todayTotalExpensesPoisha,
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accentColor = dokanColors.due,
                        accentBg = dokanColors.dueContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onQuickNewExpense
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        label = "কাস্টমারের কাছে পাওনা",
                        amountPoisha = dash.totalCustomerDuePoisha,
                        icon = Icons.Rounded.Groups,
                        accentColor = dokanColors.profit,
                        accentBg = dokanColors.profitContainer,
                        subtitle = if (dash.topDueCustomers.isNotEmpty()) "${BengaliFormat.formatInt(dash.topDueCustomers.size)} জন বাকি" else "কোনো বাকি নেই",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenCustomers
                    )
                    MetricCard(
                        label = "পাইকারের কাছে দেনা",
                        amountPoisha = dash.totalSupplierPayablePoisha,
                        icon = Icons.Rounded.LocalShipping,
                        accentColor = dokanColors.due,
                        accentBg = dokanColors.dueContainer,
                        subtitle = if (dash.topPayableSuppliers.isNotEmpty()) "${BengaliFormat.formatInt(dash.topPayableSuppliers.size)} জনকে দেনা" else "কোনো দেনা নেই",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSuppliers
                    )
                }
                if (state.settings.stockManagementEnabled) {
                    MetricCard(
                        label = "মোট পণ্যের স্টক মূল্য",
                        amountPoisha = dash.totalStockValuePoisha,
                        icon = Icons.Rounded.Checkroom,
                        accentColor = dokanColors.brass,
                        accentBg = dokanColors.brassContainer,
                        subtitle = "${BengaliFormat.formatInt(state.snapshot.products.count { !it.archived })} টি পণ্য তালিকাভুক্ত",
                        onClick = onOpenCatalog
                    )
                }
            }
        }

        // Low-Stock Alert Banner (when stock mode is enabled)
        if (state.settings.stockManagementEnabled && dash.lowStockCount > 0) {
            item {
                DokanCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    containerColor = dokanColors.dueContainer,
                    borderColor = dokanColors.due.copy(alpha = 0.4f),
                    onClick = onOpenCatalog
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = dokanColors.due, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "কম স্টকের সতর্কতা (${BengaliFormat.formatInt(dash.lowStockCount)}টি পণ্য)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = dokanColors.due
                            )
                            Text(
                                dash.lowStockProducts.take(3).joinToString(", ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = dokanColors.due)
                    }
                }
            }
        }

        // Sales & Profit Chart Card
        item {
            DokanCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionTitle(title = "বিক্রি ও লাভের চার্ট", actionLabel = "সব রিপোর্ট", onAction = onOpenReports)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("দৈনিক বিক্রি", "মাসিক বিক্রি", "মাসিক লাভ").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = selectedChartTab == idx,
                            onClick = { selectedChartTab = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                when (selectedChartTab) {
                    0 -> BengaliBarChart(
                        points = dash.dailySalesChart,
                        barColor = MaterialTheme.colorScheme.primary
                    )
                    1 -> BengaliBarChart(
                        points = dash.monthlySalesChart,
                        barColor = dokanColors.brass
                    )
                    else -> BengaliBarChart(
                        points = dash.monthlyProfitChart,
                        barColor = dokanColors.profit,
                        negativeBarColor = dokanColors.due
                    )
                }
            }
        }

        // Monthly Expense Donut Chart
        item {
            DokanCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionTitle(title = "চলতি মাসের খরচের বিশ্লেষণ")
                Spacer(Modifier.height(12.dp))
                ExpenseDonutChart(items = dash.expenseBreakdown)
            }
        }

        // Customer Due Summary & Supplier Payable Summary
        if (dash.topDueCustomers.isNotEmpty() || dash.topPayableSuppliers.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (dash.topDueCustomers.isNotEmpty()) {
                        DokanCard(onClick = onOpenCustomers) {
                            SectionTitle(title = "শীর্ষ বাকি কাস্টমার")
                            Spacer(Modifier.height(8.dp))
                            dash.topDueCustomers.take(3).forEach { cs ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cs.customer.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(BengaliFormat.formatTaka(cs.currentDuePoisha), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = dokanColors.due)
                                }
                            }
                        }
                    }
                    if (dash.topPayableSuppliers.isNotEmpty()) {
                        DokanCard(onClick = onOpenSuppliers) {
                            SectionTitle(title = "শীর্ষ পাইকারি দেনা")
                            Spacer(Modifier.height(8.dp))
                            dash.topPayableSuppliers.take(3).forEach { ss ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(ss.supplier.businessName.ifBlank { ss.supplier.name }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(BengaliFormat.formatTaka(ss.currentPayablePoisha), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = dokanColors.due)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionTitle(
                title = "সাম্প্রতিক লেনদেন",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (dash.recentTransactions.isEmpty()) {
            item {
                DokanCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateView(
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        title = "এখনও কোনো লেনদেন নেই",
                        subtitle = "প্রথম বিক্রি বা ক্রয় যোগ করলেই ড্যাশবোর্ডে আসল হিসাব দেখা যাবে।",
                        actionLabel = "প্রথম বিক্রি লিখুন",
                        onAction = onQuickNewSale
                    )
                }
            }
        } else {
            items(dash.recentTransactions, key = { "${it.type}_${it.id}" }) { item ->
                val badgeColor = if (item.isInflow) dokanColors.profit else dokanColors.due
                val badgeBg = if (item.isInflow) dokanColors.profitContainer else dokanColors.dueContainer
                val icon = when (item.type) {
                    "SALE" -> Icons.Rounded.PointOfSale
                    "PURCHASE" -> Icons.Rounded.ShoppingBag
                    "CUST_PAY" -> Icons.Rounded.CallReceived
                    "SUPP_PAY" -> Icons.Rounded.CallMade
                    "EXPENSE" -> Icons.Rounded.ReceiptLong
                    "INCOME" -> Icons.Rounded.AddCard
                    else -> Icons.Rounded.Undo
                }
                DokanCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.subtitle} • ${BengaliFormat.formatDate(item.timestamp)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = (if (item.isInflow) "+" else "-") + BengaliFormat.formatTaka(item.amountPoisha),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMiniPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = MaterialTheme.typography.labelSmall.lineHeight
        )
    }
}
