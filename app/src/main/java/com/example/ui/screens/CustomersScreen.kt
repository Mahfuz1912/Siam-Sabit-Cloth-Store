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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CustomerEntity
import com.example.data.local.TxStatus
import com.example.domain.CustomerSummary
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    initialOpenAddDialog: Boolean = false,
    initialOpenReceivePayment: Boolean = false,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val dokanColors = LocalDokanColors.current

    var query by remember { mutableStateOf("") }
    var onlyDue by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(initialOpenAddDialog) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var selectedCustomer by remember { mutableStateOf<CustomerSummary?>(null) }
    var paymentTarget by remember { mutableStateOf<CustomerSummary?>(null) }

    LaunchedEffect(initialOpenReceivePayment, state.customerSummaries) {
        if (initialOpenReceivePayment && paymentTarget == null && state.customerSummaries.isNotEmpty()) {
            paymentTarget = state.customerSummaries.maxByOrNull { it.currentDuePoisha }
        }
    }

    val filtered = remember(state.customerSummaries, query, onlyDue) {
        state.customerSummaries.filter { cs ->
            val matchQ = query.isBlank() ||
                cs.customer.name.contains(query, ignoreCase = true) ||
                cs.customer.phone.contains(query)
            val matchDue = !onlyDue || cs.currentDuePoisha > 0L
            matchQ && matchDue
        }.sortedByDescending { it.currentDuePoisha }
    }

    val totalDue = state.customerSummaries.sumOf { it.currentDuePoisha }

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "কাস্টমার ও পাওনা",
                subtitle = "মোট পাওনা: ${BengaliFormat.formatTaka(totalDue)}",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editingCustomer = null; showAddDialog = true },
                icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                text = { Text("নতুন কাস্টমার") },
                modifier = Modifier.testTag("add_customer_fab")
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
                    placeholder = { Text("নাম বা মোবাইল নম্বর দিয়ে খুঁজুন") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !onlyDue,
                        onClick = { onlyDue = false },
                        label = { Text("সবাই (${BengaliFormat.formatInt(state.customerSummaries.size)})") }
                    )
                    FilterChip(
                        selected = onlyDue,
                        onClick = { onlyDue = true },
                        label = { Text("শুধু বাকি (${BengaliFormat.formatInt(state.customerSummaries.count { it.currentDuePoisha > 0L })})") }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Groups,
                    title = if (query.isBlank()) "কোনো কাস্টমার যোগ করা হয়নি" else "কোনো কাস্টমার পাওয়া যায়নি",
                    subtitle = "বাকি বিক্রি ও পাওনা আদায়ের হিসাব রাখতে কাস্টমার যোগ করুন।",
                    actionLabel = "কাস্টমার যোগ করুন",
                    onAction = { editingCustomer = null; showAddDialog = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.customer.id }) { cs ->
                        DokanCard(onClick = { selectedCustomer = cs }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (cs.customer.photoUri.isNotBlank()) {
                                    AsyncImage(
                                        model = cs.customer.photoUri,
                                        contentDescription = cs.customer.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(46.dp).clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            cs.customer.name.take(1),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cs.customer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    if (cs.customer.phone.isNotBlank()) {
                                        Text(
                                            BengaliFormat.displayPhone(cs.customer.phone),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (cs.currentDuePoisha > 0L) {
                                        Text("বাকি পাওনা", style = MaterialTheme.typography.labelSmall, color = dokanColors.due)
                                        Text(
                                            BengaliFormat.formatTaka(cs.currentDuePoisha),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = dokanColors.due
                                        )
                                    } else if (cs.advancePaidPoisha > 0L) {
                                        Text("অগ্রিম জমা", style = MaterialTheme.typography.labelSmall, color = dokanColors.profit)
                                        Text(
                                            BengaliFormat.formatTaka(cs.advancePaidPoisha),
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
                                    onClick = { paymentTarget = cs },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.CallReceived, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("টাকা গ্রহণ")
                                }
                                OutlinedButton(
                                    onClick = { editingCustomer = cs.customer; showAddDialog = true },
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
        CustomerFormDialog(
            existing = editingCustomer,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, address, photo, openingPoisha, notes ->
                viewModel.saveCustomer(
                    existingId = editingCustomer?.id,
                    name = name, phone = phone, address = address,
                    photoUri = photo, openingBalancePoisha = openingPoisha, notes = notes,
                    onDone = { showAddDialog = false }
                )
            }
        )
    }

    paymentTarget?.let { target ->
        ReceivePaymentDialog(
            title = "টাকা গ্রহণ — ${target.customer.name}",
            subtitle = "বর্তমান বাকি: ${BengaliFormat.formatTaka(target.currentDuePoisha)}",
            suggestedPoisha = target.currentDuePoisha,
            onDismiss = { paymentTarget = null },
            onConfirm = { amountPoisha, isAdvance, notes ->
                viewModel.receiveCustomerPayment(
                    customerId = target.customer.id,
                    customerName = target.customer.name,
                    amountPoisha = amountPoisha,
                    isAdvance = isAdvance,
                    notes = notes,
                    onDone = { paymentTarget = null }
                )
            }
        )
    }

    selectedCustomer?.let { summary ->
        val fresh = state.customerSummaries.find { it.customer.id == summary.customer.id } ?: summary
        val custSales = state.snapshot.sales.filter { it.customerId == fresh.customer.id }
        val custPays = state.snapshot.customerPayments.filter { it.customerId == fresh.customer.id }

        ModalBottomSheet(onDismissRequest = { selectedCustomer = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(fresh.customer.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (fresh.customer.phone.isNotBlank()) {
                    Text("মোবাইল: ${BengaliFormat.displayPhone(fresh.customer.phone)}", style = MaterialTheme.typography.bodyMedium)
                }
                if (fresh.customer.address.isNotBlank()) {
                    Text("ঠিকানা: ${fresh.customer.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniBox("মোট কেনাকাটা", BengaliFormat.formatTaka(fresh.totalPurchasesPoisha), Modifier.weight(1f))
                    StatMiniBox("মোট পরিশোধ", BengaliFormat.formatTaka(fresh.totalPaymentsReceivedPoisha), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatMiniBox("প্রারম্ভিক জের", BengaliFormat.formatTaka(fresh.customer.openingBalancePoisha), Modifier.weight(1f))
                    StatMiniBox("বর্তমান বাকি", BengaliFormat.formatTaka(fresh.currentDuePoisha), Modifier.weight(1f), highlight = dokanColors.due)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { selectedCustomer = null; paymentTarget = fresh },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("টাকা গ্রহণ")
                    }
                    OutlinedButton(
                        onClick = {
                            val rows = mutableListOf(
                                "প্রারম্ভিক জের" to BengaliFormat.formatTaka(fresh.customer.openingBalancePoisha),
                                "মোট কেনাকাটা" to BengaliFormat.formatTaka(fresh.totalPurchasesPoisha),
                                "মোট পরিশোধ" to BengaliFormat.formatTaka(fresh.totalPaymentsReceivedPoisha),
                                "বর্তমান বাকি পাওনা" to BengaliFormat.formatTaka(fresh.currentDuePoisha)
                            )
                            custSales.forEach { s ->
                                rows.add("বিক্রি ${s.invoiceNumber} (${BengaliFormat.formatDate(s.saleDate)})" to BengaliFormat.formatTaka(s.totalPoisha))
                            }
                            custPays.forEach { p ->
                                rows.add("জমা (${BengaliFormat.formatDate(p.paymentDate)})" to "-${BengaliFormat.formatTaka(p.amountPoisha)}")
                            }
                            val pdf = viewModel.exportManager.generateReportPdf(
                                shopName = state.snapshot.shopProfile?.shopName ?: "Smart Dokan",
                                reportTitle = "কাস্টমার স্টেটমেন্ট: ${fresh.customer.name}",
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
                Text("লেনদেনের ইতিহাস", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (custSales.isEmpty() && custPays.isEmpty()) {
                    Text("কোনো লেনদেন পাওয়া যায়নি।", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                custSales.forEach { s ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("বিক্রি ${s.invoiceNumber}" + if (s.status == TxStatus.RETURNED) " (ফেরত)" else "", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(BengaliFormat.formatDate(s.saleDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(BengaliFormat.formatTaka(s.totalPoisha), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            if (s.duePoisha > 0L) Text("বাকি ${BengaliFormat.formatTaka(s.duePoisha)}", style = MaterialTheme.typography.labelSmall, color = dokanColors.due)
                        }
                    }
                }
                custPays.forEach { p ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("টাকা গ্রহণ (${p.notes.ifBlank { "বাকি আদায়" }})", style = MaterialTheme.typography.bodyMedium, color = dokanColors.profit)
                            Text(BengaliFormat.formatDate(p.paymentDate), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("-${BengaliFormat.formatTaka(p.amountPoisha)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = dokanColors.profit)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun CustomerFormDialog(
    existing: CustomerEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phone.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var photoUri by remember { mutableStateOf(existing?.photoUri.orEmpty()) }
    var opening by remember { mutableStateOf(existing?.let { BengaliFormat.poishaToEditable(it.openingBalancePoisha) }.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "নতুন কাস্টমার যোগ" else "কাস্টমার তথ্য সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri.isBlank()) "ছবি যুক্ত করুন (ঐচ্ছিক)" else "ছবি পরিবর্তন করুন")
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("কাস্টমারের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, modifier = Modifier.fillMaxWidth())
                AmountTextField(value = opening, onValueChange = { opening = it }, label = "পূর্বের বাকি / প্রারম্ভিক জের")
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট (ঐচ্ছিক)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val op = BengaliFormat.parseTakaToPoisha(opening, allowNegative = true) ?: 0L
                onSave(name, phone, address, photoUri, op, notes)
            }) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun ReceivePaymentDialog(
    title: String,
    subtitle: String,
    suggestedPoisha: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Boolean, String) -> Unit
) {
    var amount by remember { mutableStateOf(if (suggestedPoisha > 0L) BengaliFormat.poishaToEditable(suggestedPoisha) else "") }
    var isAdvance by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AmountTextField(value = amount, onValueChange = { amount = it }, label = "টাকার পরিমাণ *")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isAdvance, onClick = { isAdvance = false }, label = { Text("বাকি আদায়") })
                    FilterChip(selected = isAdvance, onClick = { isAdvance = true }, label = { Text("অগ্রিম জমা") })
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

@Composable
fun StatMiniBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: androidx.compose.ui.graphics.Color? = null
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = highlight ?: MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
