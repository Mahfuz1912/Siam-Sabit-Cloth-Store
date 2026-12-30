package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.DokanCard
import com.example.ui.components.DokanTopBar
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.util.BengaliFormat

@Composable
fun AccountingHubScreen(
    state: DokanUiState,
    onOpenCustomers: () -> Unit,
    onOpenSuppliers: () -> Unit,
    onOpenExpenses: () -> Unit,
    onOpenAdditionalIncome: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenDailyClosing: () -> Unit,
    onOpenReports: () -> Unit
) {
    val dokanColors = LocalDokanColors.current
    val dash = state.dashboard

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "হিসাব কেন্দ্র",
                subtitle = "বাকি, দেনা, খরচ, স্টক, ক্লোজিং ও ১২টি রিপোর্ট"
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HubTile(
                    icon = Icons.Rounded.Groups,
                    title = "কাস্টমার ও পাওনা",
                    subtitle = "মোট ${BengaliFormat.formatInt(state.customerSummaries.size)} জন • বাকি পাওনা: ${BengaliFormat.formatTaka(dash.totalCustomerDuePoisha)}",
                    tint = dokanColors.profit,
                    bg = dokanColors.profitContainer,
                    onClick = onOpenCustomers,
                    testTag = "hub_customers"
                )
            }
            item {
                HubTile(
                    icon = Icons.Rounded.LocalShipping,
                    title = "পাইকারি দোকান ও সরবরাহকারী",
                    subtitle = "মোট ${BengaliFormat.formatInt(state.supplierSummaries.size)} জন • মোট দেনা: ${BengaliFormat.formatTaka(dash.totalSupplierPayablePoisha)}",
                    tint = dokanColors.due,
                    bg = dokanColors.dueContainer,
                    onClick = onOpenSuppliers,
                    testTag = "hub_suppliers"
                )
            }
            item {
                HubTile(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "দোকানের খরচ",
                    subtitle = "আজকের খরচ: ${BengaliFormat.formatTaka(dash.todayTotalExpensesPoisha)} • ৮টি খাত ও কাস্টম খাত",
                    tint = dokanColors.due,
                    bg = dokanColors.dueContainer,
                    onClick = onOpenExpenses,
                    testTag = "hub_expenses"
                )
            }
            item {
                HubTile(
                    icon = Icons.Rounded.AddCard,
                    title = "অতিরিক্ত আয়",
                    subtitle = "কমিশন, সার্ভিস ও অন্যান্য আয় (বিক্রি থেকে আলাদা)",
                    tint = dokanColors.profit,
                    bg = dokanColors.profitContainer,
                    onClick = onOpenAdditionalIncome,
                    testTag = "hub_income"
                )
            }
            item {
                HubTile(
                    icon = Icons.Rounded.Checkroom,
                    title = "পণ্য ও স্টক ম্যানেজমেন্ট",
                    subtitle = if (state.settings.stockManagementEnabled) {
                        "চালু আছে • স্টক মূল্য: ${BengaliFormat.formatTaka(dash.totalStockValuePoisha)}"
                    } else {
                        "বন্ধ আছে (সহজ খাতা মোড) — চাইলে চালু করুন"
                    },
                    tint = dokanColors.brass,
                    bg = dokanColors.brassContainer,
                    onClick = onOpenCatalog,
                    testTag = "hub_catalog"
                )
            }
            item {
                HubTile(
                    icon = Icons.Rounded.EventAvailable,
                    title = "দৈনিক হিসাব (ক্লোজিং)",
                    subtitle = "দিনের নগদ প্রবাহ, হাতে গোনা ক্যাশ ও পার্থক্য মিলান",
                    tint = dokanColors.cash,
                    bg = dokanColors.cashContainer,
                    onClick = onOpenDailyClosing,
                    testTag = "hub_daily_closing"
                )
            }
            item {
                HubTile(
                    icon = Icons.Rounded.Assessment,
                    title = "রিপোর্ট ও লাভ-ক্ষতি",
                    subtitle = "মাসিক, বার্ষিক ও সকল ১২টি রিপোর্ট (PDF ও Excel CSV)",
                    tint = MaterialTheme.colorScheme.primary,
                    bg = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenReports,
                    testTag = "hub_reports"
                )
            }
        }
    }
}

@Composable
private fun HubTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    bg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    DokanCard(onClick = onClick, modifier = Modifier.testTag(testTag)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
