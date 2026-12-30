package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.repository.LineItemDraft
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    initialOpenNewSale: Boolean = false,
    onBackHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val dokanColors = LocalDokanColors.current
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0=সব, 1=নগদ, 2=বাকি, 3=ফেরত
    var showNewSaleSheet by remember { mutableStateOf(initialOpenNewSale) }
    var selectedSale by remember { mutableStateOf<SaleEntity?>(null) }
    var returnTarget by remember { mutableStateOf<SaleEntity?>(null) }

    LaunchedEffect(initialOpenNewSale) {
        if (initialOpenNewSale) {
            showNewSaleSheet = true
            onBackHandled()
        }
    }

    val filteredSales = remember(state.snapshot.sales, query, filterMode) {
        state.snapshot.sales.filter { s ->
            val matchQ = query.isBlank() ||
                s.invoiceNumber.contains(query, true) ||
                s.customerName.contains(query, true)
            val matchF = when (filterMode) {
                1 -> s.status == TxStatus.ACTIVE && s.duePoisha <= 0L
                2 -> s.status == TxStatus.ACTIVE && s.duePoisha > 0L
                3 -> s.status == TxStatus.RETURNED
                else -> true
            }
            matchQ && matchF
        }
    }

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "বিক্রির হিসাব",
                subtitle = "মোট বিক্রি রেকর্ড: ${BengaliFormat.formatInt(state.snapshot.sales.size)} টি"
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewSaleSheet = true },
                icon = { Icon(Icons.Rounded.PointOfSale, contentDescription = null) },
                text = { Text("নতুন বিক্রি") },
                modifier = Modifier.testTag("new_sale_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ইনভয়েস বা কাস্টমারের নাম খুঁজুন") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("সব", "নগদ", "বাকি", "ফেরত").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = filterMode == idx,
                            onClick = { filterMode = idx },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filteredSales.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.PointOfSale,
                    title = "কোনো বিক্রি রেকর্ড নেই",
                    subtitle = "নগদ, বাকি বা আংশিক পরিশোধের বিক্রি লিখে বাংলা রশিদ তৈরি করুন।",
                    actionLabel = "নতুন বিক্রি করুন",
                    onAction = { showNewSaleSheet = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredSales, key = { it.id }) { sale ->
                        DokanCard(onClick = { selectedSale = sale }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sale.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${sale.invoiceNumber} • ${BengaliFormat.formatDateTime(sale.saleDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        BengaliFormat.formatTaka(sale.totalPoisha),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sale.status == TxStatus.RETURNED) dokanColors.due else MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    when {
                                        sale.status == TxStatus.RETURNED -> StatusPill("ফেরত", dokanColors.due, dokanColors.dueContainer)
                                        sale.duePoisha > 0L -> StatusPill("বাকি ${BengaliFormat.formatTaka(sale.duePoisha)}", dokanColors.due, dokanColors.dueContainer)
                                        else -> StatusPill("নগদ", dokanColors.profit, dokanColors.profitContainer)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.shareSaleReceiptPdf(sale, print = false) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("রশিদ শেয়ার")
                                }
                                TextButton(onClick = { viewModel.shareSaleReceiptPdf(sale, print = true, activityContext = context) }) {
                                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("প্রিন্ট")
                                }
                                if (sale.status == TxStatus.ACTIVE) {
                                    TextButton(onClick = { returnTarget = sale }) {
                                        Icon(Icons.Rounded.Undo, contentDescription = null, tint = dokanColors.due, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ফেরত", color = dokanColors.due)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewSaleSheet) {
        NewSaleDialog(
            state = state,
            onDismiss = { showNewSaleSheet = false },
            onSave = { custId, custName, items, discountP, paidP, notes ->
                viewModel.createSale(
                    customerId = custId,
                    customerName = custName,
                    items = items,
                    discountPoisha = discountP,
                    paidPoisha = paidP,
                    saleDate = System.currentTimeMillis(),
                    notes = notes,
                    onSuccess = { showNewSaleSheet = false }
                )
            }
        )
    }

    selectedSale?.let { sale ->
        AlertDialog(
            onDismissRequest = { selectedSale = null },
            title = { Text("ইনভয়েস: ${sale.invoiceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("কাস্টমার: ${sale.customerName}")
                    Text("তারিখ: ${BengaliFormat.formatDateTime(sale.saleDate)}")
                    Text("উপ-মোট: ${BengaliFormat.formatTaka(sale.subtotalPoisha)}")
                    if (sale.discountPoisha > 0L) Text("ছাড়: -${BengaliFormat.formatTaka(sale.discountPoisha)}")
                    Text("সর্বমোট বিল: ${BengaliFormat.formatTaka(sale.totalPoisha)}", fontWeight = FontWeight.Bold)
                    Text("পরিশোধিত: ${BengaliFormat.formatTaka(sale.paidPoisha)}", color = dokanColors.profit)
                    if (sale.duePoisha > 0L) Text("বাকি: ${BengaliFormat.formatTaka(sale.duePoisha)}", color = dokanColors.due, fontWeight = FontWeight.Bold)
                    if (sale.notes.isNotBlank()) Text("নোট: ${sale.notes}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.shareSaleReceiptPdf(sale, print = false) }) {
                    Text("PDF রশিদ")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedSale = null }) { Text("বন্ধ করুন") }
            }
        )
    }

    returnTarget?.let { sale ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { returnTarget = null },
            title = { Text("বিক্রি ফেরত (${sale.invoiceNumber})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ফেরত দিলে বিক্রির আয়, কাস্টমার বাকি ও (চালু থাকলে) স্টক স্বয়ংক্রিয়ভাবে সমন্বয় হবে।")
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("ফেরতের কারণ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = dokanColors.due),
                    onClick = { viewModel.returnSale(sale.id, reason); returnTarget = null }
                ) { Text("ফেরত নিশ্চিত করুন") }
            },
            dismissButton = { TextButton(onClick = { returnTarget = null }) { Text("বাতিল") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewSaleDialog(
    state: DokanUiState,
    onDismiss: () -> Unit,
    onSave: (String?, String, List<LineItemDraft>, Long, Long, String) -> Unit
) {
    val dokanColors = LocalDokanColors.current
    var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var custMenuExpanded by remember { mutableStateOf(false) }

    val lineItems = remember { mutableStateListOf<LineItemDraft>() }
    var itemName by remember { mutableStateOf("") }
    var itemQty by remember { mutableStateOf("1") }
    var itemPrice by remember { mutableStateOf("") }
    var itemCost by remember { mutableStateOf("") }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var prodMenuExpanded by remember { mutableStateOf(false) }

    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var fullPaidAuto by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }

    val subtotal = lineItems.sumOf { it.lineTotalPoisha }
    val discountP = (BengaliFormat.parseTakaToPoisha(discountText) ?: 0L).coerceIn(0L, subtotal)
    val total = subtotal - discountP
    val paidP = if (fullPaidAuto) total else (BengaliFormat.parseTakaToPoisha(paidText) ?: 0L)
    val dueP = total - paidP

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("নতুন বিক্রি লিখুন", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            // Customer picker
            ExposedDropdownMenuBox(expanded = custMenuExpanded, onExpandedChange = { custMenuExpanded = it }) {
                OutlinedTextField(
                    value = selectedCustomer?.name ?: "নগদ কাস্টমার (Walk-in)",
                    onValueChange = {}, readOnly = true,
                    label = { Text("কাস্টমার") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(custMenuExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = custMenuExpanded, onDismissRequest = { custMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("নগদ কাস্টমার (Walk-in)") }, onClick = { selectedCustomer = null; custMenuExpanded = false })
                    state.snapshot.customers.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c.name + if (c.phone.isNotBlank()) " (${BengaliFormat.displayPhone(c.phone)})" else "") },
                            onClick = { selectedCustomer = c; custMenuExpanded = false }
                        )
                    }
                }
            }

            HorizontalDivider()
            Text("পণ্য যোগ করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            if (state.snapshot.products.isNotEmpty()) {
                ExposedDropdownMenuBox(expanded = prodMenuExpanded, onExpandedChange = { prodMenuExpanded = it }) {
                    OutlinedTextField(
                        value = selectedProduct?.name ?: "তালিকা থেকে পণ্য বাছুন (ঐচ্ছিক)",
                        onValueChange = {}, readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(prodMenuExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = prodMenuExpanded, onDismissRequest = { prodMenuExpanded = false }) {
                        state.snapshot.products.filter { !it.archived }.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.name} — ${BengaliFormat.formatTaka(p.sellingPricePoisha)}") },
                                onClick = {
                                    selectedProduct = p
                                    itemName = p.name
                                    itemPrice = BengaliFormat.poishaToEditable(p.sellingPricePoisha)
                                    itemCost = BengaliFormat.poishaToEditable(if (p.weightedAvgCostPoisha > 0L) p.weightedAvgCostPoisha else p.purchasePricePoisha)
                                    prodMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("পণ্যের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = itemQty, onValueChange = { itemQty = it },
                    label = { Text("পরিমাণ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.width(86.dp)
                )
                AmountTextField(value = itemPrice, onValueChange = { itemPrice = it }, label = "বিক্রয় দর *", modifier = Modifier.weight(1f))
            }
            if (!state.settings.stockManagementEnabled) {
                AmountTextField(value = itemCost, onValueChange = { itemCost = it }, label = "কেনা দর (ঐচ্ছিক — সঠিক লাভের জন্য)")
            }

            OutlinedButton(
                onClick = {
                    val q = BengaliFormat.toEnglishDigits(itemQty).toIntOrNull() ?: 0
                    val price = BengaliFormat.parseTakaToPoisha(itemPrice) ?: 0L
                    val cost = BengaliFormat.parseTakaToPoisha(itemCost) ?: (selectedProduct?.weightedAvgCostPoisha ?: 0L)
                    if (itemName.isNotBlank() && q > 0 && price > 0L) {
                        lineItems.add(
                            LineItemDraft(
                                productId = selectedProduct?.id,
                                productName = itemName.trim(),
                                quantity = q,
                                unitPricePoisha = price,
                                unitCostPoisha = cost
                            )
                        )
                        selectedProduct = null; itemName = ""; itemQty = "1"; itemPrice = ""; itemCost = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("তালিকায় যোগ করুন")
            }

            if (lineItems.isNotEmpty()) {
                DokanCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    lineItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${item.productName} × ${BengaliFormat.formatQuantity(item.quantity)}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(BengaliFormat.formatTaka(item.lineTotalPoisha), fontWeight = FontWeight.Bold)
                            IconButton(onClick = { lineItems.remove(item) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "বাদ দিন", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            AmountTextField(value = discountText, onValueChange = { discountText = it }, label = "ছাড় (ঐচ্ছিক)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = fullPaidAuto, onClick = { fullPaidAuto = true }, label = { Text("পূর্ণ নগদ") })
                FilterChip(selected = !fullPaidAuto, onClick = { fullPaidAuto = false; paidText = "0" }, label = { Text("বাকি / আংশিক") })
            }
            if (!fullPaidAuto) {
                AmountTextField(value = paidText, onValueChange = { paidText = it }, label = "নগদ জমা")
            }
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("সর্বমোট বিল")
                        Text(BengaliFormat.formatTaka(total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("জমা")
                        Text(BengaliFormat.formatTaka(paidP), color = dokanColors.profit, fontWeight = FontWeight.SemiBold)
                    }
                    if (dueP > 0L) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("বাকি থাকবে")
                            Text(BengaliFormat.formatTaka(dueP), color = dokanColors.due, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (lineItems.isEmpty() && itemName.isNotBlank()) {
                        val q = BengaliFormat.toEnglishDigits(itemQty).toIntOrNull() ?: 1
                        val price = BengaliFormat.parseTakaToPoisha(itemPrice) ?: 0L
                        val cost = BengaliFormat.parseTakaToPoisha(itemCost) ?: (selectedProduct?.weightedAvgCostPoisha ?: 0L)
                        if (q > 0 && price > 0L) {
                            lineItems.add(LineItemDraft(productId = selectedProduct?.id, productName = itemName.trim(), quantity = q, unitPricePoisha = price, unitCostPoisha = cost))
                        }
                    }
                    val finalSub = lineItems.sumOf { it.lineTotalPoisha }
                    val finalDisc = (BengaliFormat.parseTakaToPoisha(discountText) ?: 0L).coerceIn(0L, finalSub)
                    val finalTotal = finalSub - finalDisc
                    val finalPaid = if (fullPaidAuto) finalTotal else (BengaliFormat.parseTakaToPoisha(paidText) ?: 0L)
                    onSave(
                        selectedCustomer?.id,
                        selectedCustomer?.name ?: "নগদ কাস্টমার",
                        lineItems.toList(),
                        finalDisc,
                        finalPaid,
                        notes
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_save_sale_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("বিক্রি সংরক্ষণ করুন", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
