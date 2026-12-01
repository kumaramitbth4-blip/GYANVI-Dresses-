package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.ui.GyanviViewModel
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils

@Composable
fun SupplierHubDialog(
    suppliers: List<SupplierEntity>,
    currentUser: UserEntity,
    onRegisterSupplier: (name: String, phone: String, city: String, gst: String, notes: String) -> Unit,
    onOpenAdminSuppliers: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var shopName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(currentUser.phone) }
    var city by remember { mutableStateOf(currentUser.city.ifBlank { "Surat" }) }
    var gst by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gyanvi Supplier Hub") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Sell Your Ethnic & Kids Wear on Gyanvi Dresses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("0% onboarding fee • Pan-India Shiprocket pickup • Weekly bank payouts", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Text("Register as a Boutique Supplier", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Shop / Mill Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("supplier_hub_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Mobile") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = gst,
                    onValueChange = { gst = it.uppercase() },
                    label = { Text("GST Number (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Dress Categories & Wholesale Info") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Text("Active Verified Suppliers (${suppliers.size})", style = MaterialTheme.typography.labelLarge)
                suppliers.take(5).forEach { sup ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(sup.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${sup.city} • ${sup.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (sup.notes.isNotBlank()) {
                                Text(sup.notes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (shopName.isNotBlank() && phone.isNotBlank()) {
                        onRegisterSupplier(shopName, phone, city, gst, notes)
                        onDismiss()
                    }
                },
                enabled = shopName.isNotBlank() && phone.isNotBlank(),
                modifier = Modifier.testTag("supplier_hub_submit")
            ) {
                Text("Join Hub")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onOpenAdminSuppliers != null) {
                    TextButton(onClick = {
                        onDismiss()
                        onOpenAdminSuppliers()
                    }) {
                        Text("Admin View")
                    }
                }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
fun PaymentAndRefundDialog(
    orders: List<OrderEntity>,
    refunds: List<RefundRequestEntity>,
    onRequestRefund: (OrderEntity, String) -> Unit,
    onOpenProductReturns: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var selectedOrderForRefund by remember { mutableStateOf<OrderEntity?>(null) }
    var refundReason by remember { mutableStateOf("Size or fit issue") }
    val refundedOrderIds = remember(refunds) { refunds.map { it.orderId }.toSet() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Payments & Refunds") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onOpenProductReturns != null) {
                    FilledTonalButton(
                        onClick = onOpenProductReturns,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("payment_dialog_open_returns_btn")
                    ) {
                        Text("Open Product Return, AWB & Media Ticket Service")
                    }
                }
                if (selectedOrderForRefund != null) {
                    val ord = selectedOrderForRefund!!
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Request Return / Refund for ${ord.orderCode}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = refundReason,
                                onValueChange = { refundReason = it },
                                label = { Text("Reason") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { selectedOrderForRefund = null }, modifier = Modifier.weight(1f)) {
                                    Text("Back")
                                }
                                Button(
                                    onClick = {
                                        onRequestRefund(ord, refundReason)
                                        selectedOrderForRefund = null
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Confirm Refund")
                                }
                            }
                        }
                    }
                }

                Text("Order Payment Ledger (${orders.size})", style = MaterialTheme.typography.labelLarge)
                if (orders.isEmpty()) {
                    Text("No orders placed yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    orders.take(10).forEach { order ->
                        val isRefunded = order.id in refundedOrderIds
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${order.orderCode} • ${order.paymentMode}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("₹${order.totalPayable.toInt()}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                Text(order.itemsSummary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("Status: ${order.orderStatus} • ${ShareAndExportUtils.formatShortDateTime(order.createdAt)}", style = MaterialTheme.typography.labelSmall)
                                if (order.codAdvancePaid > 0) {
                                    Text("COD Advance Paid: ₹${order.codAdvancePaid.toInt()}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                                }
                                if (isRefunded) {
                                    Text("✓ Refund Credited / Cancelled", style = MaterialTheme.typography.labelMedium, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                                } else if (order.orderStatus != "REJECTED") {
                                    OutlinedButton(
                                        onClick = { selectedOrderForRefund = order },
                                        modifier = Modifier.padding(top = 4.dp).heightIn(min = 40.dp)
                                    ) {
                                        Text("Request Return / Refund")
                                    }
                                }
                            }
                        }
                    }
                }

                if (refunds.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Recent Refunds (${refunds.size})", style = MaterialTheme.typography.labelLarge)
                    refunds.forEach { ref ->
                        Surface(
                            color = SuccessGreen.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${ref.orderCode} • ₹${ref.amount.toInt()} (${ref.status})", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                                Text(ref.reason, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ChangeLanguageDialog(
    currentLanguage: String,
    onSelectLanguage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val languages = listOf(
        "English" to "Default English storefront & labels",
        "हिन्दी (Hindi)" to "हिन्दी अकाउंट व स्टोर लेबल्स",
        "Hinglish" to "Hindi + English easy boutique mix",
        "ગુજરાતી (Gujarati)" to "સુરત બુટિક ગુજરાતી સપોર્ટ",
        "मराठी (Marathi)" to "मराठी ग्राहक अनुभव"
    )
    var chosen by remember { mutableStateOf(currentLanguage.ifBlank { "English" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change App Language") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                languages.forEach { (lang, desc) ->
                    Surface(
                        onClick = { chosen = lang },
                        shape = RoundedCornerShape(12.dp),
                        color = if (chosen == lang) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (chosen == lang) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = chosen == lang, onClick = { chosen = lang })
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(lang, style = MaterialTheme.typography.titleSmall)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSelectLanguage(chosen)
                    onDismiss()
                },
                modifier = Modifier.testTag("language_apply_btn")
            ) {
                Text("Apply Language")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private enum class FollowedCommunityTab(val label: String, val typeKey: String) {
    FOLLOWERS("Followers", "FOLLOWER"),
    SHOPS("Shops Followed", "SHOP"),
    PROFILES("Profiles Followed", "PROFILE")
}

@Composable
fun FollowedShopsDialog(
    userName: String,
    shops: List<FollowedShopEntity>,
    onToggleFollow: (FollowedShopEntity) -> Unit,
    onBrowseBoutique: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableStateOf(FollowedCommunityTab.SHOPS) }
    val tabEntries = remember(shops, activeTab) {
        shops.filter { it.entryType == activeTab.typeKey }
    }
    val followedInTab = remember(tabEntries) { tabEntries.filter { it.isFollowing } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = userName.ifBlank { "Community" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) { Text("Done") }
                    }
                }

                TabRow(selectedTabIndex = activeTab.ordinal) {
                    FollowedCommunityTab.entries.forEach { tab ->
                        val tabCount = shops.count { it.entryType == tab.typeKey && it.isFollowing }
                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            modifier = Modifier.testTag("followed_tab_${tab.typeKey.lowercase()}"),
                            text = {
                                Text("${tab.label} ($tabCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (followedInTab.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = when (activeTab) {
                                        FollowedCommunityTab.SHOPS -> "You haven't followed any shops yet"
                                        FollowedCommunityTab.PROFILES -> "You haven't followed any profiles yet"
                                        FollowedCommunityTab.FOLLOWERS -> "No active followers connected yet"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Tap Follow on any Gyanvi boutique or curator below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    tabEntries.forEach { shop ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = CircleShape,
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                if (shop.entryType == "SHOP") Icons.Filled.Storefront else Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(shop.shopName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${shop.city} • ★ ${shop.rating} • ${shop.followersCount} followers", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Text(shop.specialty, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (shop.isFollowing) {
                                        OutlinedButton(
                                            onClick = { onToggleFollow(shop) },
                                            modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("follow_toggle_${shop.id}")
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Following")
                                        }
                                    } else {
                                        Button(
                                            onClick = { onToggleFollow(shop) },
                                            modifier = Modifier.weight(1f).heightIn(min = 42.dp).testTag("follow_toggle_${shop.id}")
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Follow")
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            onDismiss()
                                            onBrowseBoutique()
                                        },
                                        modifier = Modifier.heightIn(min = 42.dp)
                                    ) {
                                        Text("Visit")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountSettingsDialog(
    currentUser: UserEntity,
    settings: StoreSettingsEntity,
    viewModel: GyanviViewModel,
    onSwitchWebsite: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resolvedAppUrl = settings.effectiveAppUrl()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Share Settings", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Include text as image while sharing", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Embed price, sizes & QR catalog info onto WhatsApp image shares",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = currentUser.includeTextAsImage,
                        onCheckedChange = { viewModel.setIncludeTextAsImage(it) },
                        modifier = Modifier.testTag("settings_include_text_image_switch")
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dark Theme", style = MaterialTheme.typography.titleSmall)
                        Text("Comfortable low-light browsing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.darkModeEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.saveStoreSettings(settings.copy(darkModeEnabled = enabled))
                        }
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Compact Dress Cards", style = MaterialTheme.typography.titleSmall)
                        Text("Show denser 2-column grid", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.compactCards,
                        onCheckedChange = { compact ->
                            viewModel.saveStoreSettings(settings.copy(compactCards = compact))
                        }
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Order & Offer Notifications", style = MaterialTheme.typography.titleSmall)
                        Text("Alerts for dispatch & flash coupons", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = currentUser.notificationsEnabled,
                        onCheckedChange = { viewModel.setUserNotificationsEnabled(it) }
                    )
                }
                HorizontalDivider()
                OutlinedButton(
                    onClick = {
                        viewModel.clearFilters()
                        viewModel.notify("Search & catalog filters cleared")
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text("Reset Catalog Search & Filters")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSwitchWebsite()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text("Open Web Storefront (${settings.websiteUrl})")
                }
                OutlinedButton(
                    onClick = {
                        ShareAndExportUtils.copyToClipboard(context, "App URL Link", resolvedAppUrl)
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text("Copy App URL ($resolvedAppUrl)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = {
                        ShareAndExportUtils.sharePlainText(
                            context,
                            "Share ${settings.storeName} App",
                            "Open ${settings.storeName} App:\n$resolvedAppUrl\nDeep Link: ${settings.appDeepLink}"
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) {
                    Text("Share App URL Link")
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun RateAppDialog(
    currentRating: Int,
    currentFeedback: String,
    storeName: String,
    onSubmitRating: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var stars by remember { mutableIntStateOf(if (currentRating > 0) currentRating else 5) }
    var feedback by remember { mutableStateOf(currentFeedback) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Would you like to rate us on Play Store?") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Your feedback helps us make your experience better",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { value ->
                        IconButton(
                            onClick = { stars = value },
                            modifier = Modifier.size(46.dp).testTag("rate_star_$value")
                        ) {
                            Icon(
                                imageVector = if (value <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$value Stars",
                                tint = if (value <= stars) Color(0xFFFFB300) else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("WORST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("BEST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = feedback,
                    onValueChange = { feedback = it },
                    label = { Text("Share your feedback (Optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("rate_feedback_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitRating(stars, feedback)
                    onDismiss()
                },
                modifier = Modifier.testTag("rate_submit_btn")
            ) {
                Text("Submit $stars★ Rating")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun LogoutConfirmationDialog(
    phone: String,
    onConfirmLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Are you sure you want to logout?") },
        text = {
            Text("You will be signed out from $phone on Gyanvi Dresses. Your orders, Gyanvi Balance, and saved items stay safe.")
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onConfirmLogout()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_logout_btn")
            ) {
                Text("Logout")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_logout_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}
