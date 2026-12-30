package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.ui.auth.signOutUser
import com.example.ui.components.*
import com.example.ui.theme.LocalDokanColors
import com.example.ui.viewmodel.DokanUiState
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(
    state: DokanUiState,
    viewModel: DokanViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val dokanColors = LocalDokanColors.current
    val shop = state.snapshot.shopProfile
    val userEmail = Firebase.auth.currentUser?.email.orEmpty()

    var showEditShop by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            DokanTopBar(
                title = "অন্যান্য ও সেটিংস",
                subtitle = shop?.shopName ?: "Smart Dokan"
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
            // Shop Profile Card
            item {
                DokanCard(onClick = { showEditShop = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(shop?.shopName ?: "দোকানের নাম যোগ করুন", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (!shop?.address.isNullOrBlank()) Text(shop!!.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!shop?.phone.isNullOrBlank()) Text(BengaliFormat.displayPhone(shop!!.phone), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Optional Stock Management Toggle (default OFF)
            item {
                DokanCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("স্টক ম্যানেজমেন্ট", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                if (state.settings.stockManagementEnabled) {
                                    "চালু আছে — সাইজ/কালার ভ্যারিয়েন্ট ও মজুদ ট্র্যাক হচ্ছে"
                                } else {
                                    "বন্ধ আছে (সহজ খাতা মোড) — মজুদ বাধ্যতামূলক নয়"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.settings.stockManagementEnabled,
                            onCheckedChange = { viewModel.setStockManagementEnabled(it) },
                            modifier = Modifier.testTag("settings_stock_toggle")
                        )
                    }
                }
            }

            // Theme Mode
            item {
                DokanCard {
                    Text("থিম (আলো / অন্ধকার)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.settings.darkMode == null,
                            onClick = { viewModel.setThemeMode(null) },
                            label = { Text("সিস্টেম") }
                        )
                        FilterChip(
                            selected = state.settings.darkMode == false,
                            onClick = { viewModel.setThemeMode(false) },
                            label = { Text("হালকা") }
                        )
                        FilterChip(
                            selected = state.settings.darkMode == true,
                            onClick = { viewModel.setThemeMode(true) },
                            label = { Text("ডার্ক") }
                        )
                    }
                }
            }

            // Cloud Sync & Backup
            item {
                DokanCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("ক্লাউড সিঙ্ক ও ব্যাকআপ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        SyncStatusPill(
                            isOnline = state.isOnline,
                            isSyncing = state.isSyncing,
                            pendingCount = state.snapshot.pendingSyncCount,
                            failedCount = state.snapshot.failedSyncCount,
                            onClick = { viewModel.triggerManualSync() }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (state.settings.lastSyncEpochMs > 0L) {
                        Text(
                            "সর্বশেষ সিঙ্ক: ${BengaliFormat.formatDateTime(state.settings.lastSyncEpochMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("স্বয়ংক্রিয় ব্যাকগ্রাউন্ড সিঙ্ক", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = state.settings.autoSyncEnabled,
                            onCheckedChange = { viewModel.setAutoSyncEnabled(it) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.triggerManualSync() },
                            enabled = !state.isSyncing,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("এখনই সিঙ্ক")
                        }
                        OutlinedButton(
                            onClick = { viewModel.restoreFromCloud() },
                            enabled = !state.isSyncing,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("পুনরুদ্ধার")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.exportJsonBackup() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("সম্পূর্ণ ডেটা ব্যাকআপ (JSON)")
                    }
                }
            }

            // Localization Info
            item {
                DokanCard {
                    Text("ভাষা ও মুদ্রা", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("ভাষা ও সংখ্যা: বাংলা (৳১,২৫০)", style = MaterialTheme.typography.bodyMedium)
                    Text("তারিখ ও সময়: DD/MM/YYYY • Asia/Dhaka", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("মুদ্রা: বাংলাদেশী টাকা (BDT ৳)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Google Account & Sign Out
            item {
                DokanCard {
                    Text("মালিকের অ্যাকাউন্ট", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (userEmail.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showSignOutConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = dokanColors.due),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("সাইন আউট করুন")
                    }
                }
            }

            // About
            item {
                DokanCard {
                    Text("Smart Dokan সম্পর্কে", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "সংস্করণ ১.০ • বাংলাদেশের পোশাকের দোকানের জন্য অফলাইন-ফার্স্ট ডিজিটাল হিসাব খাতা।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showEditShop) {
        EditShopDialog(
            shop = shop,
            onDismiss = { showEditShop = false },
            onSave = { name, owner, addr, phone, logo, footer, openCash ->
                viewModel.saveShopProfile(name, owner, addr, phone, logo, footer, openCash) { showEditShop = false }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("সাইন আউট করবেন?") },
            text = { Text("আপনার স্থানীয় হিসাব ডিভাইসে নিরাপদ থাকবে। পরে আবার Google দিয়ে সাইন ইন করলেই সব তথ্য ফিরে পাবেন।") },
            confirmButton = {
                Button(onClick = {
                    showSignOutConfirm = false
                    signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                }) { Text("সাইন আউট") }
            },
            dismissButton = { TextButton(onClick = { showSignOutConfirm = false }) { Text("বাতিল") } }
        )
    }
}

@Composable
private fun EditShopDialog(
    shop: com.example.data.local.ShopProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, Long) -> Unit
) {
    var name by remember { mutableStateOf(shop?.shopName.orEmpty()) }
    var owner by remember { mutableStateOf(shop?.ownerName.orEmpty()) }
    var phone by remember { mutableStateOf(shop?.phone.orEmpty()) }
    var addr by remember { mutableStateOf(shop?.address.orEmpty()) }
    var logo by remember { mutableStateOf(shop?.logoUri.orEmpty()) }
    var footer by remember { mutableStateOf(shop?.receiptFooter ?: "আমাদের দোকান থেকে কেনাকাটার জন্য ধন্যবাদ।") }
    var openingCash by remember { mutableStateOf(shop?.let { BengaliFormat.poishaToEditable(it.openingCashPoisha) }.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) logo = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("দোকানের তথ্য সম্পাদনা") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(if (logo.isBlank()) "দোকানের লোগো যোগ করুন" else "লোগো পরিবর্তন করুন") }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("দোকানের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("মালিকের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text("ঠিকানা") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("রশিদের নিচের বার্তা") }, modifier = Modifier.fillMaxWidth())
                AmountTextField(value = openingCash, onValueChange = { openingCash = it }, label = "প্রারম্ভিক ক্যাশ ব্যালেন্স")
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(name, owner, addr, phone, logo, footer, BengaliFormat.parseTakaToPoisha(openingCash) ?: 0L)
            }) { Text("সংরক্ষণ করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
