package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SupplierEntity
import com.example.data.local.TxStatus
import com.example.domain.SupplierSummary
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuppliersScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    initialOpenAddDialog: Boolean = false,
    initialOpenPayDialog: Boolean = false,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val dokanColors = LocalDokanColors.current

    var query by remember { mutableStateOf("") }
    var onlyPayable by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(initialOpenAddDialog) }
    var editingSupplier by remember { mutableStateOf<SupplierEntity?>(null) }
    var selectedSupplier by remember { mutableStateOf<SupplierSummary?>(null) }
    var payTarget by remember { mutableStateOf<SupplierSummary?>(null) }

    LaunchedEffect(initialOpenPayDialog, state.supplierSummaries) {
        if (initialOpenPayDialog && payTarget == null && state.supplierSummaries.isNotEmpty()) {
            payTarget = state.supplierSummaries.maxByOrNull { it.currentPayablePoisha }
        }
    }

    val filtered = remember(state.supplierSummaries, query, onlyPayable) {
        state.supplierSummaries.filter { ss ->
            val matchQ = query.isBlank() ||
                ss.supplier.name.contains(query, ignoreCase = true) ||
                ss.supplier.businessName.contains(query, ignoreCase = true) ||
                ss.supplier.phone.contains(query)
            val matchP = !onlyPayable || ss.currentPayablePoisha > 0L
            matchQ && matchP
        }.sortedByDescending { it.currentPayablePoisha }
    }

    val totalPayable = state.supplierSummaries.sumOf { it.currentPayablePoisha }

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "পাইকারি দোকান ও সরবরাহকারী",
                subtitle = "মোট দেনা: ${BengaliFormat.formatTaka(totalPayable)}",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editingSupplier = null; showAddDialog = true },
                icon = { Icon(Icons.Rounded.Store, contentDescription = null) },
                text = { Text("নতুন সরবরাহকারী") },
                modifier = Modifier.testTag("add_supplier_fab")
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
                    placeholder = { Text("নাম, দোকানের নাম বা মোবাইল দিয়ে খুঁজুন") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !onlyPayable,
                        onClick = { onlyPayable = false },
                        label = { Text("সবাই (${BengaliFormat.formatInt(state.supplierSummaries.size)})") }
                    )
                    FilterChip(
                        selected = onlyPayable,
                        onClick = { onlyPayable = true },
                        label = { Text("শুধু দেনা (${BengaliFormat.formatInt(state.supplierSummaries.count { it.currentPayablePoisha > 0L })})") }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.LocalShipping,
                    title = if (query.isBlank()) "কোনো সরবরাহকারী নেই" else "কোনো সরবরাহকারী পাওয়া যায়নি",
                    subtitle = "পাইকারি দোকানের ক্রয় ও দেনা হিসাব আলাদাভাবে রাখতে যোগ করুন।",
                    actionLabel = "সরবরাহকারী যোগ করুন",
                    onAction = { editingSupplier = null; showAddDialog = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.supplier.id }) { ss ->
                        DokanCard(onClick = { selectedSupplier = ss }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(dokanColors.brassContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = dokanColors.brass, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        ss.supplier.businessName.ifBlank { ss.supplier.name },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        listOfNotNull(
                                            ss.supplier.name.takeIf { ss.supplier.businessName.isNotBlank() },
                                            ss.supplier.phone.takeIf { it.isNotBlank() }?.let { BengaliFormat.displayPhone(it) }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (ss.currentPayablePoisha > 0L) {
                                        Text("মোট দেনা", style = MaterialTheme.typography.labelSmall, color = dokanColors.due)
                                        Text(
                                            BengaliFormat.formatTaka(ss.currentPayablePoisha),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = dokanColors.due
                                        )
                                    } else if (ss.advancePaidPoisha > 0L) {
                                        Text("অগ্রিম প্রদান", style = MaterialTheme.typography.labelSmall, color = dokanColors.profit)
                                        Text(
                                            BengaliFormat.formatTaka(ss.advancePaidPoisha),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = dokanColors.profit
                                        )
                                    } else {
                                        StatusPill("পরিশোধিত", dokanColors.profit, dokanColors.profitContainer)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { payTarget = ss },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.CallMade, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("টাকা প্রদান")
                                }
                                OutlinedButton(
                                    onClick = { editingSupplier = ss.supplier; showAddDialog = true },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        SupplierFormDialog(
            existing = editingSupplier,
            onDismiss = { showAddDialog = false },
            onSave = { name, businessName, phone, address, openingPoisha, notes ->
                viewModel.saveSupplier(
                    existingId = editingSupplier?.id,
                    name = name, businessName = businessName, phone = phone,
                    address = address, openingPayablePoisha = openingPoisha, notes = notes,
                    onDone = { showAddDialog = false }
                )
            }
        )
    }

    payTarget?.let { target ->
        SupplierPaymentDialog(
            supplierName = target.supplier.businessName.ifBlank { target.supplier.name },
            currentPayablePoisha = target.currentPayablePoisha,
            onDismiss = { payTarget = null },
            onConfirm = { amountPoisha, isAdvance, notes ->
                viewModel.paySupplier(
                    supplierId = target.supplier.id,
                    supplierName = target.supplier.businessName.ifBlank { target.supplier.name },
                    amountPoisha = amountPoisha,
                    isAdvance = isAdvance,
                    notes = notes,
                    onDone = { payTarget = null }
                )
            }
        )
    }

    selectedSupplier?.let { summary ->
        val fresh = state.supplierSummaries.find { it.supplier.id == summary.supplier.id } ?: summary
        val suppPurchases = state.snapshot.purchases.filter { it.supplierId == fresh.supplier.id }
        val suppPays = state.snapshot.supplierPayments.filter { it.supplierId == fresh.supplier.id }

        ModalBottomSheet(onDismissRequest = { selectedSupplier = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(fresh.supplier.businessName.ifBlank { fresh.supplier.name }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (fresh.supplier.name.isNotBlank()) Text("যোগাযোগ: ${fresh.supplier.name}", style = MaterialTheme.typography.bodyMedium)
                if (fresh.supplier.phone.isNotBlank()) Text("মোবাইল: ${BengaliFormat.displayPhone(fresh.supplier.phone)}", style = MaterialTheme.typography.bodySmall)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniBox("মোট ক্রয়", BengaliFormat.formatTaka(fresh.totalPurchasesPoisha), Modifier.weight(1f))
                    StatMiniBox("মোট প্রদান", BengaliFormat.formatTaka(fresh.totalPaymentsMadePoisha), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniBox("পূর্বের দেনা", BengaliFormat.formatTaka(fresh.supplier.openingPayablePoisha), Modifier.weight(1f))
                    StatMiniBox("বর্তমান দেনা", BengaliFormat.formatTaka(fresh.currentPayablePoisha), Modifier.weight(1f), highlight = dokanColors.due)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { selectedSupplier = null; payTarget = fresh },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("টাকা প্রদান") }
                    OutlinedButton(
                        onClick = {
                            val rows = mutableListOf(
                                "প্রারম্ভিক দেনা" to BengaliFormat.formatTaka(fresh.supplier.openingPayablePoisha),
                                "মোট ক্রয়" to BengaliFormat.formatTaka(fresh.totalPurchasesPoisha),
                                "মোট পরিশোধ" to BengaliFormat.formatTaka(fresh.totalPaymentsMadePoisha),
                                "বর্তমান দেনা" to BengaliFormat.formatTaka(fresh.currentPayablePoisha)
                            )
                            suppPurchases.forEach { p ->
                                rows.add("ক্রয় ${p.invoiceNumber} (${BengaliFormat.formatDate(p.purchaseDate)})" to BengaliFormat.formatTaka(p.totalPoisha))
                            }
                            suppPays.forEach { pay ->
                                rows.add("পরিশোধ (${BengaliFormat.formatDate(pay.paymentDate)})" to "-${BengaliFormat.formatTaka(pay.amountPoisha)}")
                            }
                            val pdf = viewModel.exportManager.generateReportPdf(
                                shopName = state.snapshot.shopProfile?.shopName ?: "Smart Dokan",
                                reportTitle = "সরবরাহকারী স্টেটমেন্ট: ${fresh.supplier.businessName.ifBlank { fresh.supplier.name }}",
                                periodLabel = "সর্বমোট হিসাব",
                                rows = rows
                            )
                            viewModel.exportManager.shareFile(pdf, "application/pdf", "স্টেটমেন্ট শেয়ার করুন")
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }

                HorizontalDivider()
                Text("ক্রয় ও পরিশোধের ইতিহাস", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (suppPurchases.isEmpty() && suppPays.isEmpty()) {
                    Text("কোনো লেনদেন পাওয়া যায়নি।", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                suppPurchases.forEach { p ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("ক্রয় ${p.invoiceNumber}" + if (p.status == TxStatus.RETURNED) " (ফেরত)" else "", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(BengaliFormat.formatDate(p.purchaseDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(BengaliFormat.formatTaka(p.totalPoisha), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            if (p.payablePoisha > 0L) Text("দেনা ${BengaliFormat.formatTaka(p.payablePoisha)}", style = MaterialTheme.typography.labelSmall, color = dokanColors.due)
                        }
                    }
                }
                suppPays.forEach { pay ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("টাকা প্রদান (${pay.notes.ifBlank { "দেনা পরিশোধ" }})", style = MaterialTheme.typography.bodyMedium, color = dokanColors.profit)
                            Text(BengaliFormat.formatDate(pay.paymentDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("-${BengaliFormat.formatTaka(pay.amountPoisha)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = dokanColors.profit)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SupplierFormDialog(
    existing: SupplierEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var businessName by remember { mutableStateOf(existing?.businessName.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var opening by remember { mutableStateOf(existing?.let { BengaliFormat.poishaToEditable(it.openingPayablePoisha) }.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "নতুন সরবরাহকারী যোগ" else "সরবরাহকারী সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = businessName, onValueChange = { businessName = it }, label = { Text("পাইকারি দোকানের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("মালিক / প্রতিনিধির নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, modifier = Modifier.fillMaxWidth())
                AmountTextField(value = opening, onValueChange = { opening = it }, label = "পূর্বের দেনা / প্রারম্ভিক জের")
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val op = BengaliFormat.parseTakaToPoisha(opening, allowNegative = true) ?: 0L
                onSave(name, businessName, phone, address, op, notes)
            }) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
private fun SupplierPaymentDialog(
    supplierName: String,
    currentPayablePoisha: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Boolean, String) -> Unit
) {
    var amount by remember { mutableStateOf(if (currentPayablePoisha > 0L) BengaliFormat.poishaToEditable(currentPayablePoisha) else "") }
    var isAdvance by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("টাকা প্রদান — $supplierName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("বর্তমান দেনা: ${BengaliFormat.formatTaka(currentPayablePoisha)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AmountTextField(value = amount, onValueChange = { amount = it }, label = "পরিশোধের পরিমাণ *")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isAdvance, onClick = { isAdvance = false }, label = { Text("দেনা পরিশোধ") })
                    FilterChip(selected = isAdvance, onClick = { isAdvance = true }, label = { Text("অগ্রিম প্রদান") })
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("মন্তব্য (ঐচ্ছিক)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = BengaliFormat.parseTakaToPoisha(amount) ?: 0L
                if (p > 0L) onConfirm(p, isAdvance, notes)
            }) { Text("নিশ্চিত করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
