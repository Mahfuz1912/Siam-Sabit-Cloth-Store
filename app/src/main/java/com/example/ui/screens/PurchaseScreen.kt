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
fun PurchaseScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    initialOpenNewPurchase: Boolean = false,
    onBackHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val dokanColors = LocalDokanColors.current
    var query by remember { mutableStateOf("") }
    var showNewPurchase by remember { mutableStateOf(initialOpenNewPurchase) }
    var returnTarget by remember { mutableStateOf<PurchaseEntity?>(null) }

    LaunchedEffect(initialOpenNewPurchase) {
        if (initialOpenNewPurchase) {
            showNewPurchase = true
            onBackHandled()
        }
    }

    val filtered = remember(state.snapshot.purchases, query) {
        state.snapshot.purchases.filter { p ->
            query.isBlank() ||
                p.invoiceNumber.contains(query, true) ||
                p.supplierName.contains(query, true)
        }
    }

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "পণ্য ক্রয়ের হিসাব",
                subtitle = "মোট ক্রয় রেকর্ড: ${BengaliFormat.formatInt(state.snapshot.purchases.size)} টি"
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewPurchase = true },
                icon = { Icon(Icons.Rounded.ShoppingBag, contentDescription = null) },
                text = { Text("নতুন ক্রয়") },
                modifier = Modifier.testTag("new_purchase_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("চালান নং বা সরবরাহকারীর নাম খুঁজুন") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
            )

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.ShoppingBag,
                    title = "কোনো ক্রয় রেকর্ড নেই",
                    subtitle = "পাইকারি দোকান থেকে পণ্য ক্রয়ের হিসাব ও দেনা সংরক্ষণ করুন।",
                    actionLabel = "নতুন ক্রয় লিখুন",
                    onAction = { showNewPurchase = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { purchase ->
                        DokanCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(purchase.supplierName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${purchase.invoiceNumber} • ${BengaliFormat.formatDateTime(purchase.purchaseDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        BengaliFormat.formatTaka(purchase.totalPoisha),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dokanColors.cash
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    when {
                                        purchase.status == TxStatus.RETURNED -> StatusPill("ফেরত", dokanColors.due, dokanColors.dueContainer)
                                        purchase.payablePoisha > 0L -> StatusPill("দেনা ${BengaliFormat.formatTaka(purchase.payablePoisha)}", dokanColors.due, dokanColors.dueContainer)
                                        else -> StatusPill("পরিশোধিত", dokanColors.profit, dokanColors.profitContainer)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.sharePurchaseInvoicePdf(purchase, print = false) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("চালান শেয়ার")
                                }
                                TextButton(onClick = { viewModel.sharePurchaseInvoicePdf(purchase, print = true, activityContext = context) }) {
                                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("প্রিন্ট")
                                }
                                if (purchase.status == TxStatus.ACTIVE) {
                                    TextButton(onClick = { returnTarget = purchase }) {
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

    if (showNewPurchase) {
        NewPurchaseDialog(
            state = state,
            onDismiss = { showNewPurchase = false },
            onSave = { suppId, suppName, items, discP, paidP, notes ->
                viewModel.createPurchase(
                    supplierId = suppId,
                    supplierName = suppName,
                    items = items,
                    discountPoisha = discP,
                    paidPoisha = paidP,
                    purchaseDate = System.currentTimeMillis(),
                    notes = notes,
                    onSuccess = { showNewPurchase = false }
                )
            }
        )
    }

    returnTarget?.let { p ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { returnTarget = null },
            title = { Text("ক্রয় ফেরত (${p.invoiceNumber})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ফেরত দিলে পাইকারের দেনা ও (চালু থাকলে) স্টক সমন্বয় হবে।")
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("ফেরতের কারণ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = dokanColors.due),
                    onClick = { viewModel.returnPurchase(p.id, reason); returnTarget = null }
                ) { Text("ফেরত নিশ্চিত করুন") }
            },
            dismissButton = { TextButton(onClick = { returnTarget = null }) { Text("বাতিল") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewPurchaseDialog(
    state: DokanUiState,
    onDismiss: () -> Unit,
    onSave: (String?, String, List<LineItemDraft>, Long, Long, String) -> Unit
) {
    val dokanColors = LocalDokanColors.current
    var selectedSupplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var suppExpanded by remember { mutableStateOf(false) }

    val lineItems = remember { mutableStateListOf<LineItemDraft>() }
    var itemName by remember { mutableStateOf("") }
    var itemQty by remember { mutableStateOf("1") }
    var itemPrice by remember { mutableStateOf("") }
    var selectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var prodExpanded by remember { mutableStateOf(false) }

    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var fullPaidAuto by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("") }

    val subtotal = lineItems.sumOf { it.lineTotalPoisha }
    val discP = (BengaliFormat.parseTakaToPoisha(discountText) ?: 0L).coerceIn(0L, subtotal)
    val total = subtotal - discP
    val paidP = if (fullPaidAuto) total else (BengaliFormat.parseTakaToPoisha(paidText) ?: 0L)
    val payableP = total - paidP

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("নতুন পণ্য ক্রয়", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            ExposedDropdownMenuBox(expanded = suppExpanded, onExpandedChange = { suppExpanded = it }) {
                OutlinedTextField(
                    value = selectedSupplier?.let { it.businessName.ifBlank { it.name } } ?: "সাধারণ সরবরাহকারী (নগদ)",
                    onValueChange = {}, readOnly = true,
                    label = { Text("সরবরাহকারী / পাইকারি দোকান") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(suppExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = suppExpanded, onDismissRequest = { suppExpanded = false }) {
                    DropdownMenuItem(text = { Text("সাধারণ সরবরাহকারী (নগদ)") }, onClick = { selectedSupplier = null; suppExpanded = false })
                    state.snapshot.suppliers.forEach { s ->
                        DropdownMenuItem(
                            text = { Text(s.businessName.ifBlank { s.name }) },
                            onClick = { selectedSupplier = s; suppExpanded = false }
                        )
                    }
                }
            }

            if (state.snapshot.products.isNotEmpty()) {
                ExposedDropdownMenuBox(expanded = prodExpanded, onExpandedChange = { prodExpanded = it }) {
                    OutlinedTextField(
                        value = selectedProduct?.name ?: "তালিকা থেকে পণ্য বাছুন (ঐচ্ছিক)",
                        onValueChange = {}, readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(prodExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = prodExpanded, onDismissRequest = { prodExpanded = false }) {
                        state.snapshot.products.filter { !it.archived }.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.name} — ক্রয় দর ${BengaliFormat.formatTaka(p.purchasePricePoisha)}") },
                                onClick = {
                                    selectedProduct = p
                                    itemName = p.name
                                    itemPrice = BengaliFormat.poishaToEditable(p.purchasePricePoisha)
                                    prodExpanded = false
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
                AmountTextField(value = itemPrice, onValueChange = { itemPrice = it }, label = "ক্রয় দর *", modifier = Modifier.weight(1f))
            }

            OutlinedButton(
                onClick = {
                    val q = BengaliFormat.toEnglishDigits(itemQty).toIntOrNull() ?: 0
                    val price = BengaliFormat.parseTakaToPoisha(itemPrice) ?: 0L
                    if (itemName.isNotBlank() && q > 0 && price > 0L) {
                        lineItems.add(LineItemDraft(productId = selectedProduct?.id, productName = itemName.trim(), quantity = q, unitPricePoisha = price, unitCostPoisha = price))
                        selectedProduct = null; itemName = ""; itemQty = "1"; itemPrice = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("তালিকায় যোগ করুন")
            }

            if (lineItems.isNotEmpty()) {
                DokanCard(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    lineItems.forEach { item ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${item.productName} × ${BengaliFormat.formatQuantity(item.quantity)}", modifier = Modifier.weight(1f))
                            Text(BengaliFormat.formatTaka(item.lineTotalPoisha), fontWeight = FontWeight.Bold)
                            IconButton(onClick = { lineItems.remove(item) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "বাদ দিন", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            AmountTextField(value = discountText, onValueChange = { discountText = it }, label = "ছাড় (ঐচ্ছিক)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = fullPaidAuto, onClick = { fullPaidAuto = true }, label = { Text("পূর্ণ পরিশোধ") })
                FilterChip(selected = !fullPaidAuto, onClick = { fullPaidAuto = false; paidText = "0" }, label = { Text("বাকি / আংশিক") })
            }
            if (!fullPaidAuto) {
                AmountTextField(value = paidText, onValueChange = { paidText = it }, label = "পরিশোধিত টাকা")
            }
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Surface(color = dokanColors.cashContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("মোট ক্রয় বিল")
                        Text(BengaliFormat.formatTaka(total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (payableP > 0L) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("বাকি দেনা থাকবে")
                            Text(BengaliFormat.formatTaka(payableP), color = dokanColors.due, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (lineItems.isEmpty() && itemName.isNotBlank()) {
                        val q = BengaliFormat.toEnglishDigits(itemQty).toIntOrNull() ?: 1
                        val price = BengaliFormat.parseTakaToPoisha(itemPrice) ?: 0L
                        if (q > 0 && price > 0L) {
                            lineItems.add(LineItemDraft(productId = selectedProduct?.id, productName = itemName.trim(), quantity = q, unitPricePoisha = price, unitCostPoisha = price))
                        }
                    }
                    val fSub = lineItems.sumOf { it.lineTotalPoisha }
                    val fDisc = (BengaliFormat.parseTakaToPoisha(discountText) ?: 0L).coerceIn(0L, fSub)
                    val fTotal = fSub - fDisc
                    val fPaid = if (fullPaidAuto) fTotal else (BengaliFormat.parseTakaToPoisha(paidText) ?: 0L)
                    onSave(
                        selectedSupplier?.id,
                        selectedSupplier?.let { it.businessName.ifBlank { it.name } } ?: "সাধারণ সরবরাহকারী",
                        lineItems.toList(),
                        fDisc,
                        fPaid,
                        notes
                    )
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_save_purchase_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("ক্রয় সংরক্ষণ করুন", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
