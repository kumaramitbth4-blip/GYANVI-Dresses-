package com.example.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DEFAULT_SHARED_APP_URL
import com.example.data.effectiveAppUrl
import com.example.ui.GyanviViewModel
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun AdminSettingsScreen(viewModel: GyanviViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val saved by viewModel.storeSettings.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()

    var s by remember { mutableStateOf(saved) }
    var isDirty by remember { mutableStateOf(false) }

    var codAdvanceText by remember { mutableStateOf(saved.codAdvanceValue.toInt().toString()) }
    var minWithdrawalText by remember { mutableStateOf(saved.minWithdrawalLimit.toInt().toString()) }
    var prepaidDiscountText by remember { mutableStateOf(saved.prepaidDiscountValue.toInt().toString()) }
    var smsBuyQty by remember { mutableStateOf("500") }

    val storyVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val persisted = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "story_vid", "mp4")
                }
                s = s.copy(storyVideoLink = persisted)
                isDirty = true
            }
        }
    }

    LaunchedEffect(saved) {
        if (!isDirty) {
            s = saved
            codAdvanceText = saved.codAdvanceValue.toInt().toString()
            minWithdrawalText = saved.minWithdrawalLimit.toInt().toString()
            prepaidDiscountText = saved.prepaidDiscountValue.toInt().toString()
        } else {
            s = s.copy(smsBalance = saved.smsBalance)
        }
    }

    fun commitSettings(updated: com.example.data.StoreSettingsEntity = s) {
        val merged = updated.copy(
            codAdvanceValue = codAdvanceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: updated.codAdvanceValue,
            minWithdrawalLimit = minWithdrawalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: updated.minWithdrawalLimit,
            prepaidDiscountValue = prepaidDiscountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: updated.prepaidDiscountValue
        )
        s = merged
        isDirty = false
        viewModel.saveStoreSettings(merged)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Store Information, Marquee, Testimonials & Stories
        item {
            SettingsCard("Store Info, Marquee, Testimonials & Stories") {
                OutlinedTextField(
                    value = s.storeName,
                    onValueChange = { s = s.copy(storeName = it); isDirty = true },
                    label = { Text("Store Name") },
                    modifier = Modifier.fillMaxWidth().testTag("settings_store_name")
                )
                OutlinedTextField(
                    value = s.tagline,
                    onValueChange = { s = s.copy(tagline = it); isDirty = true },
                    label = { Text("Tagline") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = s.phone,
                        onValueChange = { s = s.copy(phone = it); isDirty = true },
                        label = { Text("Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = s.whatsappNumber,
                        onValueChange = { s = s.copy(whatsappNumber = it); isDirty = true },
                        label = { Text("WhatsApp No") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = s.email,
                    onValueChange = { s = s.copy(email = it); isDirty = true },
                    label = { Text("Store Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.marqueeText,
                    onValueChange = { s = s.copy(marqueeText = it); isDirty = true },
                    label = { Text("Marquee Ticker Text") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.testimonialsText,
                    onValueChange = { s = s.copy(testimonialsText = it); isDirty = true },
                    label = { Text("Customer Testimonials") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.storyTitle,
                    onValueChange = { s = s.copy(storyTitle = it); isDirty = true },
                    label = { Text("Story / Post Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    products.forEach { p ->
                        FilterChip(
                            selected = s.storyProductName == p.name,
                            onClick = { s = s.copy(storyProductName = p.name); isDirty = true },
                            label = { Text(p.name.take(18)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = s.storyVideoLink,
                    onValueChange = { s = s.copy(storyVideoLink = it); isDirty = true },
                    label = { Text("Story Video Link (YouTube or MP4)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { storyVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.weight(1f).testTag("settings_pick_story_video")
                    ) { Text("Pick Gallery Video (MP4)") }
                    Button(
                        onClick = { commitSettings() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Store & Stories") }
                }
            }
        }

        // Promotion & Footer
        item {
            SettingsCard("Promotion & App Footer") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Show App Promotion Banner")
                    Switch(checked = s.promotionActive, onCheckedChange = { s = s.copy(promotionActive = it); isDirty = true })
                }
                OutlinedTextField(
                    value = s.promotionText,
                    onValueChange = { s = s.copy(promotionText = it); isDirty = true },
                    label = { Text("Promotion Banner Text") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.footerText,
                    onValueChange = { s = s.copy(footerText = it); isDirty = true },
                    label = { Text("App & Website Footer Detail") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { commitSettings() }) { Text("Save Promotion & Footer") }
            }
        }

        // Order & Wallet Rules
        item {
            SettingsCard("Order & Wallet Rules (COD Advance & Prepaid Discount)") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("COD Allowed (On / Off)")
                    Switch(checked = s.codAllowed, onCheckedChange = { s = s.copy(codAllowed = it); isDirty = true })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.codAdvanceType == "AMOUNT", onClick = { s = s.copy(codAdvanceType = "AMOUNT"); isDirty = true }, label = { Text("COD Adv ₹") })
                    FilterChip(selected = s.codAdvanceType == "PERCENT", onClick = { s = s.copy(codAdvanceType = "PERCENT"); isDirty = true }, label = { Text("COD Adv %") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = codAdvanceText,
                        onValueChange = { codAdvanceText = it.filter { ch -> ch.isDigit() || ch == '.' }; isDirty = true },
                        label = { Text("COD Prepaid Advance") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minWithdrawalText,
                        onValueChange = { minWithdrawalText = it.filter { ch -> ch.isDigit() || ch == '.' }; isDirty = true },
                        label = { Text("Withdrawal Limit ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.prepaidDiscountType == "AMOUNT", onClick = { s = s.copy(prepaidDiscountType = "AMOUNT"); isDirty = true }, label = { Text("Prepaid Disc ₹") })
                    FilterChip(selected = s.prepaidDiscountType == "PERCENT", onClick = { s = s.copy(prepaidDiscountType = "PERCENT"); isDirty = true }, label = { Text("Prepaid Disc %") })
                }
                OutlinedTextField(
                    value = prepaidDiscountText,
                    onValueChange = { prepaidDiscountText = it.filter { ch -> ch.isDigit() || ch == '.' }; isDirty = true },
                    label = { Text("Prepaid Discount Value") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { commitSettings() }) { Text("Update Order & Wallet Rules") }
            }
        }

        // Payment Gateway (Razorpay / PhonePe)
        item {
            SettingsCard("Payment Gateway (Razorpay / PhonePe)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.paymentGateway == "RAZORPAY", onClick = { s = s.copy(paymentGateway = "RAZORPAY"); isDirty = true }, label = { Text("Razorpay") })
                    FilterChip(selected = s.paymentGateway == "PHONEPE", onClick = { s = s.copy(paymentGateway = "PHONEPE"); isDirty = true }, label = { Text("PhonePe / Phone Pay") })
                }
                OutlinedTextField(
                    value = s.razorpayKey,
                    onValueChange = { s = s.copy(razorpayKey = it); isDirty = true },
                    label = { Text("Razorpay Key / PhonePe ID") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.razorpaySecret,
                    onValueChange = { s = s.copy(razorpaySecret = it); isDirty = true },
                    label = { Text("Razorpay Secret") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.merchantAccountNumber,
                    onValueChange = { s = s.copy(merchantAccountNumber = it); isDirty = true },
                    label = { Text("Bank Account Number") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.accountType == "CURRENT", onClick = { s = s.copy(accountType = "CURRENT"); isDirty = true }, label = { Text("Current") })
                    FilterChip(selected = s.accountType == "SAVINGS", onClick = { s = s.copy(accountType = "SAVINGS"); isDirty = true }, label = { Text("Savings") })
                }
                Button(onClick = { commitSettings() }) { Text("Update Payment") }
            }
        }

        // STEP 1: Shipping
        item {
            SettingsCard("Step 1: Shipping (Shiprocket & Custom Courier)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = s.shipmentType == "SHIPROCKET", onClick = { s = s.copy(shipmentType = "SHIPROCKET"); isDirty = true }, label = { Text("Shiprocket") })
                    FilterChip(selected = s.shipmentType == "CUSTOM_COURIER", onClick = { s = s.copy(shipmentType = "CUSTOM_COURIER"); isDirty = true }, label = { Text("Custom Courier") })
                }
                OutlinedTextField(
                    value = s.shiprocketUsername,
                    onValueChange = { s = s.copy(shiprocketUsername = it); isDirty = true },
                    label = { Text("Shiprocket Username") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.shiprocketPassword,
                    onValueChange = { s = s.copy(shiprocketPassword = it); isDirty = true },
                    label = { Text("Shiprocket Password") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.defaultCourierName,
                    onValueChange = { s = s.copy(defaultCourierName = it); isDirty = true },
                    label = { Text("Default Courier Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { commitSettings() }) { Text("Save Shipping Settings") }
            }
        }

        // STEP 2: Theme
        item {
            SettingsCard("Step 2: Theme Customization") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ROYAL_MAROON", "EMERALD_SILK", "MIDNIGHT_NAVY", "ROSE_TERRACOTTA").forEach { preset ->
                        FilterChip(
                            selected = s.themePreset == preset,
                            onClick = { commitSettings(s.copy(themePreset = preset)) },
                            label = { Text(preset.replace("_", " ")) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Dark Mode Theme")
                    Switch(checked = s.darkModeEnabled, onCheckedChange = { commitSettings(s.copy(darkModeEnabled = it)) })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Compact Product Cards")
                    Switch(checked = s.compactCards, onCheckedChange = { commitSettings(s.copy(compactCards = it)) })
                }
            }
        }

        // STEP 3: Notification
        item {
            SettingsCard("Step 3: Notification & User Verification") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Auth Notification")
                    Switch(checked = s.authNotificationOn, onCheckedChange = { s = s.copy(authNotificationOn = it); isDirty = true })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("SMS Service Enabled")
                    Switch(checked = s.smsServiceOn, onCheckedChange = { s = s.copy(smsServiceOn = it); isDirty = true })
                }
                Text("User Verification Type:", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("FIREBASE", "MSG91", "INTERAKT", "MSGSSA").forEach { prov ->
                        FilterChip(selected = s.verificationProvider == prov, onClick = { s = s.copy(verificationProvider = prov); isDirty = true }, label = { Text(prov) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Connect Interakt WhatsApp API")
                    Switch(checked = s.interaktConnected, onCheckedChange = { s = s.copy(interaktConnected = it); isDirty = true })
                }
                OutlinedTextField(
                    value = s.interaktApiKey,
                    onValueChange = { s = s.copy(interaktApiKey = it); isDirty = true },
                    label = { Text("Interakt API Key") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { commitSettings() }) { Text("Update") }
            }
        }

        // STEP 4: SMS Service
        item {
            val qtyInt = smsBuyQty.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val totalAmt = qtyInt * s.smsUnitPrice
            SettingsCard("Step 4: SMS Service & Balance") {
                Text("Available SMS Balance: ${saved.smsBalance} SMS", style = MaterialTheme.typography.titleMedium, color = SuccessGreen, fontWeight = FontWeight.Bold)
                Text("Buy More SMS (₹${s.smsUnitPrice} / SMS)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = smsBuyQty,
                        onValueChange = { smsBuyQty = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Amount", style = MaterialTheme.typography.labelSmall)
                        Text("₹${String.format(Locale.US, "%.2f", totalAmt)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = { if (qtyInt > 0) viewModel.buyMoreSms(qtyInt) },
                    modifier = Modifier.testTag("admin_buy_sms_button")
                ) { Text("Buy now") }
            }
        }

        // STEP 5: Marketing (Facebook Pixel)
        item {
            SettingsCard("Step 5: Marketing — Facebook Pixel Integration") {
                OutlinedTextField(
                    value = s.facebookPixelCode,
                    onValueChange = { s = s.copy(facebookPixelCode = it); isDirty = true },
                    label = { Text("Copy-Paste Facebook Pixel Code") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { commitSettings() }) { Text("Update") }
            }
        }

        // Separate App & Website Links
        item {
            SettingsCard("Separate App & Website Links") {
                Text(
                    "Built-in App link uses gyanvidresses://shop. Add your Play Store or custom hosted website URL below if deployed externally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = s.appUrlLink,
                    onValueChange = { s = s.copy(appUrlLink = it); isDirty = true },
                    label = { Text("Play Store / Hosted App URL") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_app_url_input")
                )
                OutlinedTextField(
                    value = s.appDeepLink,
                    onValueChange = { s = s.copy(appDeepLink = it); isDirty = true },
                    label = { Text("Android App Deep Link") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.websiteUrl,
                    onValueChange = { s = s.copy(websiteUrl = it); isDirty = true },
                    label = { Text("Website Storefront URL") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = s.adminPortalUrl,
                    onValueChange = { s = s.copy(adminPortalUrl = it); isDirty = true },
                    label = { Text("Admin Panel URL") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { commitSettings() }, modifier = Modifier.weight(1f)) { Text("Save Links") }
                    OutlinedButton(onClick = {
                        val liveAppUrl = s.effectiveAppUrl()
                        ShareAndExportUtils.copyToClipboard(
                            context,
                            "App & Web Links",
                            "App Link: $liveAppUrl\nDeep Link: ${s.appDeepLink}\nWebsite: ${s.websiteUrl}\nAdmin: ${s.adminPortalUrl}"
                        )
                    }, modifier = Modifier.weight(1f)) { Text("Copy Links") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val liveAppUrl = s.effectiveAppUrl()
                            ShareAndExportUtils.sharePlainText(
                                context,
                                "Share ${s.storeName} App Link",
                                "Open ${s.storeName} App:\n$liveAppUrl\nWebsite: ${s.websiteUrl}"
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_share_app_url_btn")
                    ) {
                        Text("Share Link")
                    }
                    Button(
                        onClick = {
                            coroutineScope.launch { ShareAndExportUtils.shareAppApkAsync(context, s) }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_share_app_apk_btn")
                    ) {
                        Text("Share App APK")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
