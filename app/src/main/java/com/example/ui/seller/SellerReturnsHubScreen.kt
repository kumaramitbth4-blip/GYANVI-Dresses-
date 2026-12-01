package com.example.ui.seller

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.GyanviViewModel
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.launch

private enum class ReturnsSubTab(val label: String) {
    OVERVIEW("Overview"),
    RETURN_TRACKING("Return Tracking"),
    CLAIM_TRACKING("Claim Tracking")
}

private enum class TrackingStatusFilter(val label: String, val isNew: Boolean = false, val hasInfo: Boolean = false) {
    ALL("All"),
    IN_TRANSIT("In transit"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    LOST("Lost"),
    NO_RETURN_NO_CHARGE("No Return No Charge", isNew = true, hasInfo = true),
    DISPOSED("Disposed", hasInfo = true)
}

private enum class FilterPaneCategory(val label: String) {
    RETURN_CREATED("Return Created"),
    CATEGORY("Category"),
    EXPECTED_DELIVERY("Expected Delivery Date"),
    COURIER_PARTNER("Courier Partner"),
    RETURN_TYPE("Return Type")
}

private data class ReturnsFilterState(
    val createdWindow: String = "All Time",
    val category: String = "All Categories",
    val expectedDelivery: String = "Any Date",
    val courierPartner: String = "All Couriers",
    val returnType: String = "All Types"
)

private data class ReturnShipmentRow(
    val uniqueKey: String,
    val referenceCode: String,
    val orderCode: String,
    val title: String,
    val category: String,
    val courierName: String,
    val awbNumber: String,
    val trackingNumber: String,
    val trackingBucket: TrackingStatusFilter,
    val returnTypeLabel: String,
    val reverseChargeInr: Double,
    val createdAt: Long,
    val linkedOrder: OrderEntity? = null,
    val linkedClaim: SellerReturnClaimEntity? = null,
    val linkedTicket: ProductReturnTicketEntity? = null
)

@Composable
fun SellerReturnsHubScreen(
    viewModel: GyanviViewModel,
    sellerId: Long,
    sellerProducts: List<ProductEntity>,
    sellerOrders: List<OrderEntity>,
    returnTickets: List<ProductReturnTicketEntity>,
    sellerClaims: List<SellerReturnClaimEntity>,
    categories: List<CategoryEntity>,
    defaultCallbackPhone: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var subTab by remember { mutableStateOf(ReturnsSubTab.OVERVIEW) }
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var showHowItWorks by remember { mutableStateOf(false) }
    var showRateCard by remember { mutableStateOf(false) }
    var showTrendDialog by remember { mutableStateOf(false) }
    var showFiltersDialog by remember { mutableStateOf(false) }
    var initialFilterPane by remember { mutableStateOf(FilterPaneCategory.RETURN_CREATED) }
    var showDownloadModal by remember { mutableStateOf(false) }
    var infoPopupTitle by remember { mutableStateOf<String?>(null) }

    var showHelpDialog by remember { mutableStateOf(false) }
    var helpStartDirectTicket by remember { mutableStateOf(false) }
    var helpInitialIssue by remember { mutableStateOf<String?>(null) }
    var helpInitialOrder by remember { mutableStateOf<OrderEntity?>(null) }

    // Overview controls
    var summaryPeriod by remember { mutableStateOf("Last 1 Month") }
    var periodDropdownExpanded by remember { mutableStateOf(false) }
    var productSortMode by remember { mutableStateOf("Highest Returns") }
    var sortDropdownExpanded by remember { mutableStateOf(false) }

    // Return Tracking controls
    var statusFilter by remember { mutableStateOf(TrackingStatusFilter.ALL) }
    var filterState by remember { mutableStateOf(ReturnsFilterState()) }

    // Claim Tracking controls
    var claimStatusFilter by remember { mutableStateOf("ALL") }

    val periodCutoffMillis = remember(summaryPeriod, filterState.createdWindow) {
        val now = System.currentTimeMillis()
        val window = if (subTab == ReturnsSubTab.OVERVIEW) summaryPeriod else filterState.createdWindow
        when (window) {
            "Yesterday" -> now - 86_400_000L * 2
            "Last 3 days", "Last 3 Days" -> now - 86_400_000L * 3
            "Last 1 week", "Last 1 Week" -> now - 86_400_000L * 7
            "Last 2 weeks" -> now - 86_400_000L * 14
            "Last 1 month", "Last 1 Month" -> now - 86_400_000L * 30
            "Last 3 months", "Last 3 Months" -> now - 86_400_000L * 90
            else -> 0L
        }
    }

    val returnOrders = remember(sellerOrders) {
        sellerOrders.filter {
            it.orderStatus in setOf("RETURN_REQUESTED", "EXCHANGE_REQUESTED", "QUALITY_CHECK", "RETURNED", "RTO", "REFUNDED")
        }
    }

    val combinedShipments = remember(returnOrders, returnTickets, sellerClaims, sellerProducts) {
        val list = mutableListOf<ReturnShipmentRow>()
        returnOrders.forEach { ord ->
            val bucket = when (ord.orderStatus) {
                "RETURN_REQUESTED", "EXCHANGE_REQUESTED" -> TrackingStatusFilter.IN_TRANSIT
                "QUALITY_CHECK" -> TrackingStatusFilter.OUT_FOR_DELIVERY
                "RETURNED", "RTO" -> TrackingStatusFilter.DELIVERED
                "REFUNDED" -> TrackingStatusFilter.NO_RETURN_NO_CHARGE
                else -> TrackingStatusFilter.IN_TRANSIT
            }
            val matchedCat = sellerProducts.firstOrNull { ord.itemsSummary.contains(it.name.take(12), ignoreCase = true) }?.categoryName ?: "Ethnic Wear"
            val matchedWeight = sellerProducts.firstOrNull { ord.itemsSummary.contains(it.name.take(12), ignoreCase = true) }?.weightGrams ?: 450
            val revCharge = if (ord.orderStatus == "RTO" || ord.orderStatus == "REFUNDED") 0.0 else calculateReverseShippingCharge(matchedWeight)
            list += ReturnShipmentRow(
                uniqueKey = "ORD_${ord.id}",
                referenceCode = ord.orderCode,
                orderCode = ord.orderCode,
                title = ord.itemsSummary,
                category = matchedCat,
                courierName = ord.courierName,
                awbNumber = ord.awbNumber,
                trackingNumber = ord.awbNumber,
                trackingBucket = bucket,
                returnTypeLabel = when (ord.orderStatus) {
                    "RTO" -> "Courier RTO"
                    "EXCHANGE_REQUESTED" -> "Exchange"
                    "REFUNDED" -> "Returnless Refund"
                    else -> "Customer Return"
                },
                reverseChargeInr = revCharge,
                createdAt = ord.updatedAt,
                linkedOrder = ord
            )
        }
        returnTickets.forEach { tkt ->
            val bucket = when (tkt.ticketStatus) {
                "IN_TRANSIT", "PICKUP_SCHEDULED" -> TrackingStatusFilter.IN_TRANSIT
                "QC_PASSED" -> TrackingStatusFilter.OUT_FOR_DELIVERY
                "RESOLVED" -> TrackingStatusFilter.DELIVERED
                "REJECTED" -> TrackingStatusFilter.DISPOSED
                else -> TrackingStatusFilter.IN_TRANSIT
            }
            list += ReturnShipmentRow(
                uniqueKey = "TKT_${tkt.id}",
                referenceCode = tkt.ticketNumber,
                orderCode = tkt.orderCode,
                title = tkt.productSummary,
                category = "Customer Return",
                courierName = tkt.courierName,
                awbNumber = tkt.awbNumber,
                trackingNumber = tkt.trackingNumber,
                trackingBucket = bucket,
                returnTypeLabel = if (tkt.serviceType == "SIZE_EXCHANGE") "Exchange" else "Customer Return",
                reverseChargeInr = 157.0,
                createdAt = tkt.updatedAt,
                linkedTicket = tkt
            )
        }
        sellerClaims.forEach { clm ->
            val bucket = when (clm.rtoStatus) {
                "OUT_FOR_DELIVERY" -> TrackingStatusFilter.OUT_FOR_DELIVERY
                "DELIVERED" -> TrackingStatusFilter.DELIVERED
                "LOST" -> TrackingStatusFilter.LOST
                "NO_RETURN_NO_CHARGE" -> TrackingStatusFilter.NO_RETURN_NO_CHARGE
                "DISPOSED" -> TrackingStatusFilter.DISPOSED
                else -> TrackingStatusFilter.IN_TRANSIT
            }
            list += ReturnShipmentRow(
                uniqueKey = "CLM_${clm.id}",
                referenceCode = clm.claimNumber,
                orderCode = clm.orderCode,
                title = "${clm.issueTitle} — ${clm.productName}",
                category = clm.categoryName.ifBlank { "Ethnic Wear" },
                courierName = clm.courierName,
                awbNumber = clm.awbNumber,
                trackingNumber = clm.trackingNumber,
                trackingBucket = bucket,
                returnTypeLabel = when (clm.returnType) {
                    "RTO" -> "Courier RTO"
                    "EXCHANGE" -> "Exchange"
                    "RETURNLESS_REFUND" -> "Returnless Refund"
                    else -> "Customer Return"
                },
                reverseChargeInr = clm.reverseShippingCharge,
                createdAt = clm.updatedAt,
                linkedClaim = clm
            )
        }
        list.sortedByDescending { it.createdAt }
    }

    val filteredShipments = remember(combinedShipments, statusFilter, filterState, searchQuery, periodCutoffMillis) {
        val q = searchQuery.trim().lowercase()
        combinedShipments.filter { row ->
            val matchBucket = statusFilter == TrackingStatusFilter.ALL || row.trackingBucket == statusFilter
            val matchCat = filterState.category == "All Categories" || row.category.equals(filterState.category, ignoreCase = true)
            val matchCourier = filterState.courierPartner == "All Couriers" || row.courierName.contains(filterState.courierPartner, ignoreCase = true)
            val matchType = filterState.returnType == "All Types" || row.returnTypeLabel.equals(filterState.returnType, ignoreCase = true)
            val matchTime = periodCutoffMillis == 0L || row.createdAt >= periodCutoffMillis
            val matchSearch = q.isBlank() ||
                row.referenceCode.lowercase().contains(q) ||
                row.orderCode.lowercase().contains(q) ||
                row.title.lowercase().contains(q) ||
                row.awbNumber.lowercase().contains(q) ||
                row.trackingNumber.lowercase().contains(q)
            matchBucket && matchCat && matchCourier && matchType && matchTime && matchSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("seller_returns_hub_root")) {
        // Header Bar: Return/RTO Orders + Search + Help (?)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Return/RTO Orders",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { searchVisible = !searchVisible },
                    modifier = Modifier.size(48.dp).testTag("seller_returns_search_toggle")
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search Return/RTO orders")
                }
                IconButton(
                    onClick = {
                        helpStartDirectTicket = false
                        helpInitialIssue = null
                        helpInitialOrder = null
                        showHelpDialog = true
                    },
                    modifier = Modifier.size(48.dp).testTag("seller_returns_help_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = "Return/RTO Help Desk")
                }
            }
        }

        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Order #, AWB, Tracking #, Product or Claim") },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).testTag("seller_returns_search_input")
            )
        }

        HorizontalDivider()
        // Compact combined banner: Learn how Return / RTO works + View Rate Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f))
                .padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable { showHowItWorks = true }
                    .padding(horizontal = 4.dp)
                    .testTag("learn_return_rto_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color(0xFFD32F2F),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier.size(width = 24.dp, height = 18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    "Learn how Return / RTO works",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = { showRateCard = true },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("view_rate_card_btn")
            ) {
                Text("View Rate Card", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        // Primary 3 Sub-Tabs: Overview | Return Tracking | Claim Tracking
        TabRow(selectedTabIndex = subTab.ordinal) {
            ReturnsSubTab.entries.forEach { tab ->
                Tab(
                    selected = subTab == tab,
                    onClick = { subTab = tab },
                    text = {
                        Text(
                            tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (subTab == tab) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("returns_subtab_${tab.name.lowercase()}")
                )
            }
        }

        when (subTab) {
            ReturnsSubTab.OVERVIEW -> {
                val filteredProducts = remember(sellerProducts, filterState, searchQuery, productSortMode) {
                    val q = searchQuery.trim().lowercase()
                    val base = sellerProducts.filter { p ->
                        val matchCat = filterState.category == "All Categories" || p.categoryName.equals(filterState.category, ignoreCase = true)
                        val matchQ = q.isBlank() || p.name.lowercase().contains(q) || p.categoryName.lowercase().contains(q)
                        matchCat && matchQ
                    }
                    when (productSortMode) {
                        "Lowest Returns" -> base.sortedBy { it.returnsCount }
                        "Highest Revenue Impact" -> base.sortedByDescending { it.returnsCount * it.price }
                        else -> base.sortedByDescending { it.returnsCount }
                    }
                }
                val totalReturnsCount = remember(filteredProducts, combinedShipments) {
                    filteredProducts.sumOf { it.returnsCount } + combinedShipments.size
                }
                val totalRtoCount = combinedShipments.count { it.returnTypeLabel == "Courier RTO" }
                val totalRevFee = combinedShipments.sumOf { it.reverseChargeInr }.toInt()

                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("returns_overview_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                Box {
                                    TextButton(
                                        onClick = { periodDropdownExpanded = true },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("summary_period_dropdown")
                                    ) {
                                        Text(summaryPeriod, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Select timeframe")
                                    }
                                    DropdownMenu(
                                        expanded = periodDropdownExpanded,
                                        onDismissRequest = { periodDropdownExpanded = false }
                                    ) {
                                        listOf("Last 3 Days", "Last 1 Week", "Last 1 Month", "Last 3 Months", "All Time").forEach { opt ->
                                            DropdownMenuItem(
                                                text = { Text(opt) },
                                                onClick = {
                                                    summaryPeriod = opt
                                                    periodDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            TextButton(
                                onClick = { showTrendDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("view_trend_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.TrendingUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("View Trend", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ReturnsKpiCard("Return + RTO", "$totalReturnsCount", "${sellerClaims.size} active claims", Modifier.weight(1f))
                            ReturnsKpiCard("Reverse Fee", "₹$totalRevFee", "$totalRtoCount RTO (₹0)", Modifier.weight(1f))
                        }
                    }

                    item {
                        HorizontalDivider()
                        Spacer(Modifier.height(6.dp))
                        Text("Product Performance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { sortDropdownExpanded = true },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("overview_sort_btn")
                                ) {
                                    Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sort: $productSortMode", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                DropdownMenu(
                                    expanded = sortDropdownExpanded,
                                    onDismissRequest = { sortDropdownExpanded = false }
                                ) {
                                    listOf("Highest Returns", "Lowest Returns", "Highest Revenue Impact").forEach { mode ->
                                        DropdownMenuItem(
                                            text = { Text(mode) },
                                            onClick = {
                                                productSortMode = mode
                                                sortDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    initialFilterPane = FilterPaneCategory.CATEGORY
                                    showFiltersDialog = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("overview_filter_btn")
                            ) {
                                Icon(Icons.Outlined.FilterAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Filter", maxLines = 1)
                            }
                        }
                    }

                    if (filteredProducts.isEmpty()) {
                        item {
                            EmptyReturnPlaceholder("No data as of now.")
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { prod ->
                            val retRate = if (prod.ordersCount > 0) (prod.returnsCount * 100.0 / prod.ordersCount) else 0.0
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${prod.categoryName} • Orders: ${prod.ordersCount} • Weight: ${prod.weightGrams}gm",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Reverse Slab Fee: ₹${calculateReverseShippingCharge(prod.weightGrams).toInt()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${prod.returnsCount} returns", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            String.format("%.1f%% rate", retRate),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (retRate > 8.0) MaterialTheme.colorScheme.error else SuccessGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ReturnsSubTab.RETURN_TRACKING -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("return_tracking_list"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Status Chip Strip matching screenshot #7 & #8
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TrackingStatusFilter.entries.forEach { st ->
                                val count = if (st == TrackingStatusFilter.ALL) combinedShipments.size
                                else combinedShipments.count { it.trackingBucket == st }
                                FilterChip(
                                    selected = statusFilter == st,
                                    onClick = { statusFilter = st },
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("${st.label} ($count)")
                                            if (st.isNew) {
                                                Surface(color = Color(0xFFD32F2F), shape = RoundedCornerShape(4.dp)) {
                                                    Text("New", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                                }
                                            }
                                            if (st.hasInfo) {
                                                Icon(
                                                    Icons.Outlined.Info,
                                                    contentDescription = "${st.label} info",
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clickable { infoPopupTitle = st.label }
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("tracking_chip_${st.name.lowercase()}")
                                )
                            }
                        }
                    }

                    // Quick Filter Row: Return Created | Category | Filter
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    initialFilterPane = FilterPaneCategory.RETURN_CREATED
                                    showFiltersDialog = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tracking_return_created_btn")
                            ) {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Return Created", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    initialFilterPane = FilterPaneCategory.CATEGORY
                                    showFiltersDialog = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tracking_category_btn")
                            ) {
                                Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Category", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    initialFilterPane = FilterPaneCategory.RETURN_CREATED
                                    showFiltersDialog = true
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("tracking_filter_btn")
                            ) {
                                Icon(Icons.Outlined.FilterAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Filter", maxLines = 1)
                            }
                        }
                    }

                    // Download Table Data Accordion Bar matching screenshot #7 & #10
                    item {
                        Surface(
                            onClick = { showDownloadModal = true },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().testTag("download_table_data_bar")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Outlined.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        "${filteredShipments.size}/${combinedShipments.size} files ready • Download Table Data",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Open Download Table Data")
                            }
                        }
                    }

                    if (filteredShipments.isEmpty()) {
                        item {
                            EmptyReturnPlaceholder("No Return / RTO shipments match this filter.")
                        }
                    } else {
                        items(filteredShipments, key = { it.uniqueKey }) { row ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${row.referenceCode} • ${row.orderCode}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        AssistChip(onClick = {}, label = { Text(row.trackingBucket.label) })
                                    }
                                    Text(row.title, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${row.returnTypeLabel} • ${row.category} • Courier: ${row.courierName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "AWB: ${row.awbNumber} | Track: ${row.trackingNumber} | Reverse Charge: ₹${row.reverseChargeInr.toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                helpInitialIssue = "I have received wrong return"
                                                helpInitialOrder = row.linkedOrder
                                                helpStartDirectTicket = true
                                                showHelpDialog = true
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Raise Claim")
                                        }
                                        if (row.linkedOrder != null) {
                                            FilledTonalButton(
                                                onClick = { viewModel.updateOrderReturnRtoStage(row.linkedOrder, "RETURNED", "Marked Delivered at Seller Warehouse") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Mark Delivered")
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.updateOrderReturnRtoStage(row.linkedOrder, "RTO", "Marked Courier RTO (₹0 Reverse Fee)") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Mark RTO")
                                            }
                                        }
                                        if (row.linkedClaim != null) {
                                            FilledTonalButton(
                                                onClick = { viewModel.updateSellerReturnClaim(row.linkedClaim, rtoStatus = "DELIVERED") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Mark Delivered")
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.updateSellerReturnClaim(row.linkedClaim, rtoStatus = "LOST") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Mark Lost")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ReturnsSubTab.CLAIM_TRACKING -> {
                val visibleClaims = remember(sellerClaims, claimStatusFilter, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    sellerClaims.filter { clm ->
                        val matchSt = claimStatusFilter == "ALL" || clm.claimStatus == claimStatusFilter
                        val matchQ = q.isBlank() ||
                            clm.claimNumber.lowercase().contains(q) ||
                            clm.orderCode.lowercase().contains(q) ||
                            clm.issueTitle.lowercase().contains(q) ||
                            clm.awbNumber.lowercase().contains(q)
                        matchSt && matchQ
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("claim_tracking_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Button(
                            onClick = {
                                helpInitialIssue = "I have received wrong return"
                                helpInitialOrder = null
                                helpStartDirectTicket = true
                                showHelpDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("seller_raise_claim_btn")
                        ) {
                            Icon(Icons.Outlined.ReportProblem, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Raise Wrong Return / RTO Claim")
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("ALL", "OPEN", "UNDER_REVIEW", "APPROVED", "COMPENSATED", "REJECTED").forEach { st ->
                                val count = if (st == "ALL") sellerClaims.size else sellerClaims.count { it.claimStatus == st }
                                FilterChip(
                                    selected = claimStatusFilter == st,
                                    onClick = { claimStatusFilter = st },
                                    label = { Text("${st.replace("_", " ")} ($count)") }
                                )
                            }
                        }
                    }

                    if (visibleClaims.isEmpty()) {
                        item {
                            EmptyReturnPlaceholder("No Wrong Return / RTO claims submitted yet.")
                        }
                    } else {
                        items(visibleClaims, key = { it.id }) { clm ->
                            val imgCount = clm.imageUris.split("|").count { it.isNotBlank() }
                            val vidCount = clm.videoUris.split("|").count { it.isNotBlank() }
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("claim_card_${clm.orderCode}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${clm.claimNumber} • ${clm.claimStatus}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(clm.orderCode, style = MaterialTheme.typography.labelLarge)
                                    }
                                    Text(clm.issueTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(clm.description, style = MaterialTheme.typography.bodySmall)
                                    Text("Product: ${clm.productName}", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        "Track: ${clm.trackingNumber} | AWB: ${clm.awbNumber} | Status: ${clm.rtoStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreen
                                    )
                                    Text(
                                        "Callback: ${clm.callbackPhone} • Proof: $imgCount photos, $vidCount videos • Comp: ₹${clm.compensationAmount.toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (clm.adminReply.isNotBlank()) {
                                        Text("Support Update: ${clm.adminReply}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (clm.claimStatus == "OPEN") {
                                            FilledTonalButton(
                                                onClick = { viewModel.updateSellerReturnClaim(clm, claimStatus = "UNDER_REVIEW", adminReply = "Claim escalated to QC & Logistics verification team.") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Escalate Review")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.deleteSellerReturnClaim(clm) },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Delete")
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

    if (showHowItWorks) {
        HowItWorksDialog(
            onOpenHelpCenter = {
                helpStartDirectTicket = false
                helpInitialIssue = null
                showHelpDialog = true
            },
            onDismiss = { showHowItWorks = false }
        )
    }

    if (showRateCard) {
        RateCardDialog(onDismiss = { showRateCard = false })
    }

    if (showTrendDialog) {
        val totalOrd = sellerOrders.size.coerceAtLeast(1)
        val custRetRate = (combinedShipments.count { it.returnTypeLabel == "Customer Return" } * 100.0) / totalOrd
        val rtoRate = (combinedShipments.count { it.returnTypeLabel == "Courier RTO" } * 100.0) / totalOrd
        val compensatedTotal = sellerClaims.sumOf { it.compensationAmount }.toInt()
        AlertDialog(
            onDismissRequest = { showTrendDialog = false },
            title = { Text("Return & RTO Trend ($summaryPeriod)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("view_trend_dialog")) {
                    ReturnsKpiCard("Customer Return Rate", String.format("%.1f%%", custRetRate), "Target benchmark: < 8%", Modifier.fillMaxWidth())
                    ReturnsKpiCard("Courier RTO Rate", String.format("%.1f%%", rtoRate), "Zero reverse shipping fee on RTO", Modifier.fillMaxWidth())
                    ReturnsKpiCard("Wrong Return Compensation", "₹$compensatedTotal", "${sellerClaims.count { it.claimStatus == "COMPENSATED" }} settled claims", Modifier.fillMaxWidth())
                    Text("Courier-wise Return Breakdown:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    listOf("Shiprocket Express", "Delhivery Air", "BlueDart Priority").forEach { courier ->
                        val cCount = combinedShipments.count { it.courierName.contains(courier.substringBefore(" "), ignoreCase = true) }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(courier, style = MaterialTheme.typography.bodySmall)
                            Text("$cCount shipments", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrendDialog = false }) { Text("Close") }
            }
        )
    }

    if (showFiltersDialog) {
        ReturnsFilterModal(
            initialPane = initialFilterPane,
            currentFilter = filterState,
            categoryNames = (categories.map { it.name } + sellerProducts.map { it.categoryName } + listOf("Ethnic Wear", "Kurtis & Sets", "Kids Couture", "Bridal Lehenga")).distinct(),
            matchingCount = filteredShipments.size,
            onApply = { next ->
                filterState = next
                showFiltersDialog = false
            },
            onDismiss = { showFiltersDialog = false }
        )
    }

    if (showDownloadModal) {
        AlertDialog(
            onDismissRequest = { showDownloadModal = false },
            title = { Text("Download Table Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("download_table_dialog")) {
                    Text(
                        "Export ${filteredShipments.size} Return/RTO shipments, ${returnTickets.size} customer return tickets, and ${sellerClaims.size} seller claims to a ready-to-open CSV report.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                ShareAndExportUtils.exportReturnRtoCsvAsync(
                                    context = context,
                                    orders = returnOrders,
                                    returnTickets = returnTickets,
                                    claims = sellerClaims
                                )
                            }
                            showDownloadModal = false
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_return_table_data_btn")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Export Data")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDownloadModal = false }) { Text("Close") }
            }
        )
    }

    infoPopupTitle?.let { title ->
        val body = when (title) {
            "No Return No Charge" -> "Returnless Refund or cancelled-in-transit orders where ₹0 reverse shipping fee is deducted from your Seller payout."
            "Disposed" -> "Unclaimed RTO parcels held beyond warehouse SLA are disposed safely as per marketplace policy."
            else -> "Live courier return tracking state synced with your Gyanvi Seller Hub."
        }
        AlertDialog(
            onDismissRequest = { infoPopupTitle = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = { TextButton(onClick = { infoPopupTitle = null }) { Text("Got it") } }
        )
    }

    if (showHelpDialog) {
        SellerReturnsHelpDialog(
            viewModel = viewModel,
            sellerId = sellerId,
            orders = sellerOrders,
            initialIssueTitle = helpInitialIssue,
            initialOrder = helpInitialOrder,
            startDirectlyAtTicket = helpStartDirectTicket,
            defaultCallbackPhone = defaultCallbackPhone,
            onTicketSubmitted = {
                showHelpDialog = false
                subTab = ReturnsSubTab.CLAIM_TRACKING
            },
            onDismiss = { showHelpDialog = false }
        )
    }
}

@Composable
private fun ReturnsKpiCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
        }
    }
}

@Composable
private fun EmptyReturnPlaceholder(message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.AutoMirrored.Outlined.AssignmentReturn,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(message, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReturnsFilterModal(
    initialPane: FilterPaneCategory,
    currentFilter: ReturnsFilterState,
    categoryNames: List<String>,
    matchingCount: Int,
    onApply: (ReturnsFilterState) -> Unit,
    onDismiss: () -> Unit
) {
    var activePane by remember { mutableStateOf(initialPane) }
    var draft by remember { mutableStateOf(currentFilter) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Filters", fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Filters")
                }
            }
        },
        text = {
            Column(modifier = Modifier.heightIn(max = 380.dp).testTag("returns_2pane_filter_dialog")) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Left Filter Rail
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        FilterPaneCategory.entries.forEach { pane ->
                            val isSelected = activePane == pane
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activePane = pane }
                                    .testTag("filter_rail_${pane.name.lowercase()}")
                            ) {
                                Text(
                                    pane.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)
                                )
                            }
                            HorizontalDivider()
                        }
                    }

                    // Right Options Pane
                    Column(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp)
                    ) {
                        val options: List<String> = when (activePane) {
                            FilterPaneCategory.RETURN_CREATED -> listOf(
                                "All Time", "Yesterday", "Last 3 days", "Last 1 week", "Last 2 weeks", "Last 1 month", "Last 3 months"
                            )
                            FilterPaneCategory.CATEGORY -> listOf("All Categories") + categoryNames
                            FilterPaneCategory.EXPECTED_DELIVERY -> listOf("Any Date", "Next 2 Days", "Within 7 Days", "Overdue (> 7 Days)")
                            FilterPaneCategory.COURIER_PARTNER -> listOf("All Couriers", "Shiprocket Express", "Delhivery Air", "BlueDart Priority")
                            FilterPaneCategory.RETURN_TYPE -> listOf("All Types", "Customer Return", "Courier RTO", "Exchange", "Returnless Refund")
                        }
                        val currentSelection = when (activePane) {
                            FilterPaneCategory.RETURN_CREATED -> draft.createdWindow
                            FilterPaneCategory.CATEGORY -> draft.category
                            FilterPaneCategory.EXPECTED_DELIVERY -> draft.expectedDelivery
                            FilterPaneCategory.COURIER_PARTNER -> draft.courierPartner
                            FilterPaneCategory.RETURN_TYPE -> draft.returnType
                        }
                        options.forEach { opt ->
                            val checked = currentSelection == opt
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draft = when (activePane) {
                                            FilterPaneCategory.RETURN_CREATED -> draft.copy(createdWindow = opt)
                                            FilterPaneCategory.CATEGORY -> draft.copy(category = opt)
                                            FilterPaneCategory.EXPECTED_DELIVERY -> draft.copy(expectedDelivery = opt)
                                            FilterPaneCategory.COURIER_PARTNER -> draft.copy(courierPartner = opt)
                                            FilterPaneCategory.RETURN_TYPE -> draft.copy(returnType = opt)
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = checked, onClick = null)
                                Spacer(Modifier.width(6.dp))
                                Text(opt, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                Text(
                    "$matchingCount matching shipments • Active: ${draft.createdWindow}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(draft) },
                modifier = Modifier.testTag("filter_done_btn")
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    val reset = ReturnsFilterState()
                    draft = reset
                    onApply(reset)
                },
                modifier = Modifier.testTag("filter_clear_btn")
            ) {
                Text("Clear Filter")
            }
        }
    )
}
