package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AccountingEngine
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat

@Composable
fun DailyClosingScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val dokanColors = LocalDokanColors.current
    val nowMs = System.currentTimeMillis()
    val openingCash = state.snapshot.shopProfile?.openingCashPoisha ?: 0L
    val summary = remember(state.snapshot, openingCash) {
        AccountingEngine.computeDailyCashSummary(state.snapshot, nowMs, openingCash)
    }

    var actualCashText by remember { mutableStateOf(BengaliFormat.poishaToEditable(summary.expectedCashPoisha)) }
    var notes by remember { mutableStateOf("") }
    val actualCashPoisha = BengaliFormat.parseTakaToPoisha(actualCashText) ?: 0L
    val variancePoisha = actualCashPoisha - summary.expectedCashPoisha

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "দৈনিক হিসাব (ক্লোজিং)",
                subtitle = BengaliFormat.formatDate(nowMs),
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = dokanColors.cashContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = dokanColors.cash)
                        Text(
                            "নোট: দৈনিক নগদ প্রবাহ (Cash Movement) ও দৈনিক লাভ (Profit) সম্পূর্ণ আলাদা হিসাব।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            item {
                DokanCard {
                    Text("আজকের সারসংক্ষেপ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    ClosingRow("প্রারম্ভিক ক্যাশ ব্যালেন্স", summary.openingCashPoisha)
                    ClosingRow("মোট বিক্রি (নগদ + বাকি)", summary.totalSalesPoisha)
                    ClosingRow("  • নগদ বিক্রি প্রাপ্তি", summary.cashSalesPoisha, dokanColors.profit)
                    ClosingRow("  • বাকিতে বিক্রি", summary.creditSalesPoisha, dokanColors.brass)
                    ClosingRow("কাস্টমার বাকি আদায়", summary.duesCollectedPoisha, dokanColors.profit)
                    ClosingRow("অতিরিক্ত আয়", summary.additionalIncomePoisha, dokanColors.profit)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    ClosingRow("মোট ক্রয় (তথ্য)", summary.totalPurchasesPoisha)
                    ClosingRow("  • ক্রয় নগদ প্রদান", -summary.cashPurchasesPoisha, dokanColors.due)
                    ClosingRow("সরবরাহকারীকে প্রদান", -summary.supplierPaymentsPoisha, dokanColors.due)
                    ClosingRow("মোট খরচ", -summary.totalExpensesPoisha, dokanColors.due)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    ClosingRow("নিট দৈনিক নগদ প্রবাহ", summary.netCashMovementPoisha, MaterialTheme.colorScheme.primary, bold = true)
                    ClosingRow("প্রত্যাশিত ক্যাশ ব্যালেন্স", summary.expectedCashPoisha, MaterialTheme.colorScheme.primary, bold = true)
                }
            }

            item {
                DokanCard {
                    Text("ক্যাশ মিলানো (ক্লোজিং)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    AmountTextField(
                        value = actualCashText,
                        onValueChange = { actualCashText = it },
                        label = "হাতে গোনা প্রকৃত ক্যাশ টাকা *"
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = when {
                            variancePoisha == 0L -> dokanColors.profitContainer
                            variancePoisha > 0L -> dokanColors.cashContainer
                            else -> dokanColors.dueContainer
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                when {
                                    variancePoisha == 0L -> "ক্যাশ সম্পূর্ণ মিলে গেছে"
                                    variancePoisha > 0L -> "অতিরিক্ত ক্যাশ (+)"
                                    else -> "ক্যাশ ঘাটতি (-)"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                BengaliFormat.formatTaka(variancePoisha),
                                fontWeight = FontWeight.Bold,
                                color = if (variancePoisha < 0L) dokanColors.due else dokanColors.profit
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("মন্তব্য (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.saveDailyClosing(summary, actualCashPoisha, notes) },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_daily_closing_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("আজকের ক্লোজিং সংরক্ষণ করুন")
                    }
                }
            }

            if (state.snapshot.dailyClosings.isNotEmpty()) {
                item {
                    SectionTitle(title = "পূর্ববর্তী ক্লোজিং রিপোর্ট")
                }
                items(state.snapshot.dailyClosings, key = { it.id }) { dc ->
                    DokanCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(BengaliFormat.formatDate(dc.closingDate), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "পার্থক্য: ${BengaliFormat.formatTaka(dc.variancePoisha)}",
                                color = if (dc.variancePoisha < 0L) dokanColors.due else dokanColors.profit,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "বিক্রি: ${BengaliFormat.formatTaka(dc.totalSalesPoisha)} • প্রত্যাশিত: ${BengaliFormat.formatTaka(dc.expectedCashPoisha)} • প্রকৃত: ${BengaliFormat.formatTaka(dc.actualCashPoisha)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClosingRow(
    label: String,
    amountPoisha: Long,
    valueColor: androidx.compose.ui.graphics.Color? = null,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            BengaliFormat.formatTaka(amountPoisha),
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}
