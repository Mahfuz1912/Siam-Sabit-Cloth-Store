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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val dokanColors = LocalDokanColors.current
    val stockOn = state.settings.stockManagementEnabled

    var query by remember { mutableStateOf("") }
    var showProductDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var adjustTarget by remember { mutableStateOf<ProductEntity?>(null) }

    val variantsByProduct = remember(state.snapshot.variants) {
        state.snapshot.variants.groupBy { it.productId }
    }
    val filtered = remember(state.snapshot.products, query) {
        state.snapshot.products.filter { !it.archived && (query.isBlank() || it.name.contains(query, true) || it.code.contains(query, true)) }
    }

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "পণ্য ও স্টক",
                subtitle = if (stockOn) "মোট স্টক মূল্য: ${BengaliFormat.formatTaka(state.dashboard.totalStockValuePoisha)}" else "সহজ খাতা মোড (স্টক বন্ধ)",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editingProduct = null; showProductDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("নতুন পণ্য") },
                modifier = Modifier.testTag("add_product_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Optional Stock Toggle Banner
            DokanCard(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                containerColor = if (stockOn) dokanColors.profitContainer else dokanColors.brassContainer
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (stockOn) "স্টক ম্যানেজমেন্ট চালু আছে" else "স্টক ম্যানেজমেন্ট বন্ধ (সহজ মোড)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (stockOn) "সাইজ, কালার, SKU ও কম স্টক অ্যালার্ট সক্রিয়।" else "চাইলে চালু করে পোশাকের সাইজ/কালার ও মজুদ ট্র্যাক করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = stockOn,
                        onCheckedChange = { viewModel.setStockManagementEnabled(it) },
                        modifier = Modifier.testTag("catalog_stock_toggle")
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("পণ্যের নাম বা কোড খুঁজুন") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Checkroom,
                    title = "কোনো পণ্য তালিকাভুক্ত নেই",
                    subtitle = "পোশাকের নাম, দর এবং ঐচ্ছিকভাবে সাইজ/কালার ভ্যারিয়েন্ট যোগ করুন।",
                    actionLabel = "পণ্য যোগ করুন",
                    onAction = { editingProduct = null; showProductDialog = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { prod ->
                        val vars = variantsByProduct[prod.id].orEmpty()
                        val totalQty = if (prod.hasVariants && vars.isNotEmpty()) vars.sumOf { it.quantity } else prod.quantity
                        val isLow = stockOn && totalQty <= prod.minStockLevel

                        DokanCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (prod.imageUri.isNotBlank()) {
                                    AsyncImage(
                                        model = prod.imageUri,
                                        contentDescription = prod.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Checkroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${prod.category}" + if (prod.code.isNotBlank()) " • ${prod.code}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "ক্রয়: ${BengaliFormat.formatTaka(prod.purchasePricePoisha)}  •  বিক্রয়: ${BengaliFormat.formatTaka(prod.sellingPricePoisha)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (stockOn) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "${BengaliFormat.formatQuantity(totalQty)} ${prod.unit}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLow) dokanColors.due else dokanColors.profit
                                        )
                                        if (isLow) {
                                            StatusPill("কম স্টক", dokanColors.due, dokanColors.dueContainer)
                                        }
                                    }
                                }
                            }
                            if (vars.isNotEmpty() && stockOn) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    vars.joinToString("  |  ") { "${it.size}/${it.color}: ${BengaliFormat.formatQuantity(it.quantity)}" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (stockOn) {
                                    OutlinedButton(
                                        onClick = { adjustTarget = prod },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("স্টক সমন্বয়")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { editingProduct = prod; showProductDialog = true },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(18.dp)) }
                                OutlinedButton(
                                    onClick = { viewModel.archiveProduct(prod.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Icon(Icons.Rounded.Archive, contentDescription = "আর্কাইভ", modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProductDialog) {
        ProductFormDialog(
            existing = editingProduct,
            existingVariants = editingProduct?.let { variantsByProduct[it.id].orEmpty() }.orEmpty(),
            stockEnabled = stockOn,
            ownerUid = state.ownerUid,
            onDismiss = { showProductDialog = false },
            onSave = { name, code, cat, buyP, sellP, unit, qty, minLvl, img, desc, vars ->
                viewModel.saveProduct(
                    existingId = editingProduct?.id,
                    name = name, code = code, category = cat,
                    purchasePricePoisha = buyP, sellingPricePoisha = sellP,
                    unit = unit, quantity = qty, minStockLevel = minLvl,
                    supplierId = null, imageUri = img, description = desc, variants = vars,
                    onDone = { showProductDialog = false }
                )
            }
        )
    }

    adjustTarget?.let { prod ->
        StockAdjustDialog(
            product = prod,
            variants = variantsByProduct[prod.id].orEmpty(),
            onDismiss = { adjustTarget = null },
            onConfirm = { variantId, delta, type, reason ->
                viewModel.adjustStock(prod.id, variantId, delta, type, reason) { adjustTarget = null }
            }
        )
    }
}

@Composable
private fun ProductFormDialog(
    existing: ProductEntity?,
    existingVariants: List<ProductVariantEntity>,
    stockEnabled: Boolean,
    ownerUid: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long, Long, String, Int, Int, String, String, List<ProductVariantEntity>) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var code by remember { mutableStateOf(existing?.code.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: DefaultCategories.PRODUCT_CATEGORIES.first()) }
    var buyPrice by remember { mutableStateOf(existing?.let { BengaliFormat.poishaToEditable(it.purchasePricePoisha) }.orEmpty()) }
    var sellPrice by remember { mutableStateOf(existing?.let { BengaliFormat.poishaToEditable(it.sellingPricePoisha) }.orEmpty()) }
    var unit by remember { mutableStateOf(existing?.unit ?: "পিস") }
    var qtyText by remember { mutableStateOf(existing?.quantity?.toString() ?: "0") }
    var minLvlText by remember { mutableStateOf(existing?.minStockLevel?.toString() ?: "5") }
    var imgUri by remember { mutableStateOf(existing?.imageUri.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    val variants = remember { mutableStateListOf<ProductVariantEntity>().apply { addAll(existingVariants) } }
    var vSize by remember { mutableStateOf("L") }
    var vColor by remember { mutableStateOf("নীল") }
    var vQty by remember { mutableStateOf("5") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imgUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "নতুন পণ্য যোগ" else "পণ্য সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (imgUri.isBlank()) "পণ্যের ছবি (ঐচ্ছিক)" else "ছবি পরিবর্তন করুন")
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("পণ্যের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("পণ্য কোড / SKU") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("ক্যাটাগরি") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                AmountTextField(value = buyPrice, onValueChange = { buyPrice = it }, label = "ক্রয় মূল্য")
                AmountTextField(value = sellPrice, onValueChange = { sellPrice = it }, label = "বিক্রয় মূল্য")
                if (stockEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText, onValueChange = { qtyText = it }, label = { Text("মজুদ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minLvlText, onValueChange = { minLvlText = it }, label = { Text("কম স্টক সীমা") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider()
                    Text("সাইজ ও কালার ভ্যারিয়েন্ট", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = vSize, onValueChange = { vSize = it }, label = { Text("সাইজ") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = vColor, onValueChange = { vColor = it }, label = { Text("কালার") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = vQty, onValueChange = { vQty = it }, label = { Text("সংখ্যা") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, modifier = Modifier.width(68.dp)
                        )
                    }
                    TextButton(onClick = {
                        val bP = BengaliFormat.parseTakaToPoisha(buyPrice) ?: 0L
                        val sP = BengaliFormat.parseTakaToPoisha(sellPrice) ?: 0L
                        val q = BengaliFormat.toEnglishDigits(vQty).toIntOrNull() ?: 0
                        if (vSize.isNotBlank() && vColor.isNotBlank()) {
                            variants.add(
                                ProductVariantEntity(
                                    id = UUID.randomUUID().toString(),
                                    ownerUid = ownerUid,
                                    productId = existing?.id.orEmpty(),
                                    size = vSize.trim(),
                                    color = vColor.trim(),
                                    sku = "${code.ifBlank { "SKU" }}-${vSize.trim()}-${vColor.trim().take(2)}",
                                    purchasePricePoisha = bP,
                                    sellingPricePoisha = sP,
                                    weightedAvgCostPoisha = bP,
                                    quantity = q
                                )
                            )
                        }
                    }) { Text("+ ভ্যারিয়েন্ট যুক্ত করুন") }
                    variants.forEach { v ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${v.size} / ${v.color} (${BengaliFormat.formatQuantity(v.quantity)} $unit)", style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { variants.remove(v) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "বাদ দিন", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("একক (পিস/সেট/গজ)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("বিবরণ") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val bP = BengaliFormat.parseTakaToPoisha(buyPrice) ?: 0L
                val sP = BengaliFormat.parseTakaToPoisha(sellPrice) ?: 0L
                val q = BengaliFormat.toEnglishDigits(qtyText).toIntOrNull() ?: 0
                val minL = BengaliFormat.toEnglishDigits(minLvlText).toIntOrNull() ?: 5
                onSave(name, code, category, bP, sP, unit, q, minL, imgUri, desc, variants.toList())
            }) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
private fun StockAdjustDialog(
    product: ProductEntity,
    variants: List<ProductVariantEntity>,
    onDismiss: () -> Unit,
    onConfirm: (String?, Int, String, String) -> Unit
) {
    var isStockIn by remember { mutableStateOf(true) }
    var qtyText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var selectedVariantId by remember { mutableStateOf(variants.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("স্টক সমন্বয় — ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isStockIn, onClick = { isStockIn = true }, label = { Text("স্টক ইন (+)") })
                    FilterChip(selected = !isStockIn, onClick = { isStockIn = false }, label = { Text("স্টক আউট (-)") })
                }
                if (variants.isNotEmpty()) {
                    Text("ভ্যারিয়েন্ট নির্বাচন করুন:", style = MaterialTheme.typography.labelMedium)
                    variants.forEach { v ->
                        FilterChip(
                            selected = selectedVariantId == v.id,
                            onClick = { selectedVariantId = v.id },
                            label = { Text("${v.size}/${v.color} (${BengaliFormat.formatQuantity(v.quantity)})") }
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText, onValueChange = { qtyText = it },
                    label = { Text("পরিমাণ *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason, onValueChange = { reason = it },
                    label = { Text("কারণ (যেমন: নতুন চালান/ক্ষতিগ্রস্ত)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = BengaliFormat.toEnglishDigits(qtyText).toIntOrNull() ?: 0
                if (q > 0) {
                    onConfirm(
                        selectedVariantId,
                        if (isStockIn) q else -q,
                        if (isStockIn) StockMovementType.STOCK_IN else StockMovementType.STOCK_OUT,
                        reason
                    )
                }
            }) { Text("সমন্বয় করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
