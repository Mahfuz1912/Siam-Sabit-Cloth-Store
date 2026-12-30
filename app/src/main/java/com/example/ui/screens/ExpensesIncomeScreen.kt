package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DefaultCategories
import com.example.data.local.ExpenseEntity
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat

@Composable
fun ExpensesIncomeScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    initialTab: Int = 0, // 0 = Expenses, 1 = Additional Income
    initialOpenAddExpense: Boolean = false,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val dokanColors = LocalDokanColors.current
    var tab by remember { mutableIntStateOf(initialTab) }
    var showExpenseDialog by remember { mutableStateOf(initialOpenAddExpense) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showIncomeDialog by remember { mutableStateOf(false) }
    var showCustomCatDialog by remember { mutableStateOf(false) }
    var filterCat by remember { mutableStateOf("সব") }

    val allExpenseCategories = remember(state.snapshot.expenseCategories) {
        (DefaultCategories.EXPENSE_CATEGORIES + state.snapshot.expenseCategories.map { it.name }).distinct()
    }

    val totalExpenses = state.snapshot.expenses.sumOf { it.amountPoisha }
    val totalIncome = state.snapshot.additionalIncomes.sumOf { it.amountPoisha }

    Scaffold(
        topBar = {
            DokanTopBar(
                title = if (tab == 0) "দোকানের খরচ" else "অতিরিক্ত আয়",
                subtitle = if (tab == 0) "সর্বমোট খরচ: ${BengaliFormat.formatTaka(totalExpenses)}" else "সর্বমোট অতিরিক্ত আয়: ${BengaliFormat.formatTaka(totalIncome)}",
                onBack = onBack,
                actions = {
                    if (tab == 0) {
                        IconButton(onClick = { showCustomCatDialog = true }) {
                            Icon(Icons.Rounded.Category, contentDescription = "নতুন খরচের খাত")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (tab == 0) {
                        editingExpense = null; showExpenseDialog = true
                    } else {
                        showIncomeDialog = true
                    }
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(if (tab == 0) "নতুন খরচ" else "নতুন আয়") },
                modifier = Modifier.testTag("add_expense_income_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("দোকানের খরচ") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("অতিরিক্ত আয়") })
            }

            if (tab == 0) {
                val filtered = state.snapshot.expenses.filter { filterCat == "সব" || it.category == filterCat }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "কোনো খরচ যুক্ত হয়নি",
                        subtitle = "দোকান ভাড়া, বিদ্যুৎ বিল, বেতন ও অন্যান্য খরচ লিখে রাখুন।",
                        actionLabel = "খরচ যোগ করুন",
                        onAction = { editingExpense = null; showExpenseDialog = true }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = filterCat == "সব",
                                    onClick = { filterCat = "সব" },
                                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                                ) { Text("সব খাত") }
                                SegmentedButton(
                                    selected = filterCat != "সব",
                                    onClick = { filterCat = allExpenseCategories.first() },
                                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                                ) { Text(if (filterCat == "সব") "নির্দিষ্ট খাত" else filterCat) }
                            }
                        }
                        items(filtered, key = { it.id }) { ex ->
                            DokanCard(onClick = { editingExpense = ex; showExpenseDialog = true }) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ex.category, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        if (ex.description.isNotBlank()) {
                                            Text(ex.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            BengaliFormat.formatDate(ex.expenseDate) + if (ex.revisionCount > 0) " • সংশোধিত (${BengaliFormat.formatInt(ex.revisionCount)})" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        BengaliFormat.formatTaka(ex.amountPoisha),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dokanColors.due
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Additional Income strictly separated from product sales!
                if (state.snapshot.additionalIncomes.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.AddCard,
                        title = "কোনো অতিরিক্ত আয় নেই",
                        subtitle = "কমিশন, সার্ভিস আয় বা অন্য ব্যবসায়িক আয় বিক্রির হিসাব থেকে আলাদা রাখুন।",
                        actionLabel = "অতিরিক্ত আয় যোগ",
                        onAction = { showIncomeDialog = true }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.snapshot.additionalIncomes, key = { it.id }) { inc ->
                            DokanCard {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(inc.category, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        if (inc.description.isNotBlank()) {
                                            Text(inc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(BengaliFormat.formatDate(inc.incomeDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        "+${BengaliFormat.formatTaka(inc.amountPoisha)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dokanColors.profit
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpenseDialog) {
        ExpenseFormDialog(
            existing = editingExpense,
            categories = allExpenseCategories,
            onDismiss = { showExpenseDialog = false },
            onSave = { cat, amt, desc, receipt, reason ->
                viewModel.saveExpense(
                    existingId = editingExpense?.id,
                    category = cat, amountPoisha = amt, description = desc,
                    receiptUri = receipt, expenseDate = editingExpense?.expenseDate ?: System.currentTimeMillis(),
                    editReason = reason, onDone = { showExpenseDialog = false }
                )
            }
        )
    }

    if (showIncomeDialog) {
        IncomeFormDialog(
            onDismiss = { showIncomeDialog = false },
            onSave = { cat, amt, desc, notes ->
                viewModel.addAdditionalIncome(cat, amt, desc, notes, System.currentTimeMillis()) { showIncomeDialog = false }
            }
        )
    }

    if (showCustomCatDialog) {
        var catName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomCatDialog = false },
            title = { Text("নতুন খরচের খাত যোগ করুন") },
            text = {
                OutlinedTextField(
                    value = catName, onValueChange = { catName = it },
                    label = { Text("খাতের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { viewModel.addCustomExpenseCategory(catName) { showCustomCatDialog = false } }) { Text("যোগ করুন") }
            },
            dismissButton = { TextButton(onClick = { showCustomCatDialog = false }) { Text("বাতিল") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseFormDialog(
    existing: ExpenseEntity?,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, String, String) -> Unit
) {
    var selectedCat by remember { mutableStateOf(existing?.category ?: categories.first()) }
    var expanded by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf(existing?.let { BengaliFormat.poishaToEditable(it.amountPoisha) }.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var receiptUri by remember { mutableStateOf(existing?.receiptUri.orEmpty()) }
    var reason by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) receiptUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "নতুন খরচ যোগ" else "খরচ সংশোধন (অডিটসহ)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = selectedCat, onValueChange = {}, readOnly = true,
                        label = { Text("খরচের খাত") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = { selectedCat = cat; expanded = false })
                        }
                    }
                }
                AmountTextField(value = amount, onValueChange = { amount = it }, label = "টাকার পরিমাণ *")
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("বিবরণ") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (receiptUri.isBlank()) "রশিদের ছবি (ঐচ্ছিক)" else "রশিদ সংযুক্ত আছে")
                }
                if (existing != null) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("সংশোধনের কারণ") }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = BengaliFormat.parseTakaToPoisha(amount) ?: 0L
                if (p > 0L) onSave(selectedCat, p, desc, receiptUri, reason)
            }) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IncomeFormDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, String, String) -> Unit
) {
    var cat by remember { mutableStateOf(DefaultCategories.INCOME_CATEGORIES.first()) }
    var expanded by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন অতিরিক্ত আয়") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = cat, onValueChange = {}, readOnly = true,
                        label = { Text("আয়ের খাত") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DefaultCategories.INCOME_CATEGORIES.forEach { c ->
                            DropdownMenuItem(text = { Text(c) }, onClick = { cat = c; expanded = false })
                        }
                    }
                }
                AmountTextField(value = amount, onValueChange = { amount = it }, label = "টাকার পরিমাণ *")
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("বিবরণ") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = BengaliFormat.parseTakaToPoisha(amount) ?: 0L
                if (p > 0L) onSave(cat, p, desc, notes)
            }) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
