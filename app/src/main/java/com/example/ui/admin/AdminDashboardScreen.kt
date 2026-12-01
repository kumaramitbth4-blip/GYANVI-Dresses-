package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.GyanviViewModel
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils

enum class AdminTab(val label: String) {
    OVERVIEW("Overview & Activity"),
    ORDERS("Orders"),
    PRODUCTS("Products"),
    CATEGORIES("Categories & Collections"),
    BANNERS_COUPONS("Banners & Coupons"),
    OPERATIONS("Leads, Users & Ops"),
    PRICE_FINANCE("Price & Finance"),
    MASTER_CONTROL("Master Control"),
    SETTINGS("Settings & Steps 1-5")
}

@Composable
fun AdminDashboardScreen(
    viewModel: GyanviViewModel
) {
    var selectedTab by remember { mutableStateOf(AdminTab.OVERVIEW) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            AdminTab.OVERVIEW -> AdminOverviewTab(viewModel = viewModel, onJump = { selectedTab = it })
            AdminTab.ORDERS -> AdminOrdersScreen(viewModel = viewModel)
            AdminTab.PRODUCTS -> AdminProductsScreen(viewModel = viewModel)
            AdminTab.CATEGORIES -> AdminCategoriesCollectionsTab(viewModel = viewModel)
            AdminTab.BANNERS_COUPONS -> AdminBannersCouponsTab(viewModel = viewModel)
            AdminTab.OPERATIONS -> AdminOperationsScreen(viewModel = viewModel)
            AdminTab.PRICE_FINANCE -> AdminPriceAndFinanceScreen(viewModel = viewModel)
            AdminTab.MASTER_CONTROL -> AdminMasterControlScreen(viewModel = viewModel)
            AdminTab.SETTINGS -> AdminSettingsScreen(viewModel = viewModel)
        }
    }
}

@Composable
private fun AdminOverviewTab(
    viewModel: GyanviViewModel,
    onJump: (AdminTab) -> Unit
) {
    val orders by viewModel.allOrders.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val leads by viewModel.leads.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val logs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()

    val totalRevenue = remember(orders) {
        orders.filter { it.orderStatus != "REJECTED" }.sumOf { it.totalPayable }
    }
    val pendingCount = remember(orders) { orders.count { it.orderStatus == "PENDING" } }
    val activeProds = remember(products) { products.count { it.status == "ACTIVE" } }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("${settings.storeName} — Business Control", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Total Revenue", "₹${totalRevenue.toInt()}", "${orders.size} orders", Modifier.weight(1f)) { onJump(AdminTab.ORDERS) }
                KpiCard("Pending Orders", "$pendingCount", "Tap to Accept", Modifier.weight(1f)) { onJump(AdminTab.ORDERS) }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Active Dresses", "$activeProds / ${products.size}", "Catalog items", Modifier.weight(1f)) { onJump(AdminTab.PRODUCTS) }
                KpiCard("Leads & Users", "${leads.size} / ${users.size}", "SMS Bal: ${settings.smsBalance}", Modifier.weight(1f)) { onJump(AdminTab.OPERATIONS) }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick Control Shortcuts", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { onJump(AdminTab.ORDERS) }, modifier = Modifier.weight(1f)) { Text("Manage Orders") }
                        OutlinedButton(onClick = { onJump(AdminTab.PRODUCTS) }, modifier = Modifier.weight(1f)) { Text("+ Add Product") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onJump(AdminTab.SETTINGS) }, modifier = Modifier.weight(1f)) { Text("Steps 1-5 Config") }
                        OutlinedButton(onClick = { onJump(AdminTab.OPERATIONS) }, modifier = Modifier.weight(1f)) { Text("Send Campaign") }
                    }
                }
            }
        }

        item {
            Text("Business Activity & Tracking Feed (${logs.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(logs, key = { it.id }) { log ->
            val timeStr = remember(log.createdAt) { ShareAndExportUtils.formatShortDateTime(log.createdAt) }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Timeline, contentDescription = null, tint = SuccessGreen)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.title, style = MaterialTheme.typography.titleSmall)
                        Text(log.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
        }
    }
}
