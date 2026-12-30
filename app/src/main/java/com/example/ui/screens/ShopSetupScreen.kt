package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.AmountTextField
import com.example.ui.viewmodel.DokanViewModel
import com.example.util.BengaliFormat

@Composable
fun ShopSetupScreen(
    viewModel: DokanViewModel,
    defaultOwnerName: String = "",
    onSetupDone: () -> Unit
) {
    var shopName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf(defaultOwnerName) }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var openingCash by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Text(
                    "আপনার দোকানের তথ্য দিন",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "রশিদ ও রিপোর্টে আপনার দোকানের নাম ও ঠিকানা দেখানো হবে। পরে সেটিংস থেকে পরিবর্তন করতে পারবেন।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it; errorMsg = null },
                    label = { Text("দোকানের নাম *") },
                    placeholder = { Text("যেমন: নিউ ফ্যাশন হাউজ") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shop_name_input")
                )

                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("মালিকের নাম") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    placeholder = { Text("01XXXXXXXXX") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("দোকানের ঠিকানা") },
                    placeholder = { Text("মার্কেট, এলাকা, শহর") },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                AmountTextField(
                    value = openingCash,
                    onValueChange = { openingCash = it },
                    label = "শুরুর ক্যাশ টাকা (ঐচ্ছিক)",
                    supportingText = "দৈনিক হিসাব মিলানোর জন্য প্রারম্ভিক ক্যাশ ব্যালেন্স"
                )

                if (errorMsg != null) {
                    Text(
                        errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (shopName.isBlank()) {
                            errorMsg = "অনুগ্রহ করে দোকানের নাম লিখুন।"
                            return@Button
                        }
                        val cashPoisha = BengaliFormat.parseTakaToPoisha(openingCash) ?: 0L
                        viewModel.saveShopProfile(
                            shopName = shopName,
                            ownerName = ownerName,
                            address = address,
                            phone = phone,
                            logoUri = "",
                            receiptFooter = "আমাদের দোকান থেকে কেনাকাটার জন্য ধন্যবাদ।",
                            openingCashPoisha = cashPoisha,
                            onDone = onSetupDone
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_shop_setup_button")
                ) {
                    Text("হিসাব খাতা শুরু করুন", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
