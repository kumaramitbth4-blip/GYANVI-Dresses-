package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ProductEntity
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.components.BrandTopBar
import com.example.ui.delivery.DeliveryPartnerScreen
import com.example.ui.seller.SellerPanelScreen
import com.example.ui.theme.GyanviDressesTheme
import com.example.ui.user.*
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class UserTab(val label: String) {
    HOME("Home"),
    PRODUCTS("Products"),
    VIDEOS("Videos"),
    CART("Cart"),
    ORDERS("Orders"),
    PROFILE("Profile")
}

@Composable
fun GyanviRootApp(viewModel: GyanviViewModel) {
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    GyanviDressesTheme(
        themePreset = settings.themePreset,
        darkTheme = settings.darkModeEnabled
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            if (currentUser == null) {
                AuthScreen(viewModel = viewModel)
            } else {
                key(currentUser?.id) {
                    GyanviMainWorkspace(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun GyanviMainWorkspace(viewModel: GyanviViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val appMode by viewModel.appMode.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val userOrders by viewModel.userOrders.collectAsStateWithLifecycle()
    val cartCount = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val notificationCount = remember(campaigns, userOrders) { campaigns.size + userOrders.size }

    val selectedProductId by viewModel.selectedProductId.collectAsStateWithLifecycle()
    val selectedProduct = remember(products, selectedProductId) {
        selectedProductId?.let { id -> products.firstOrNull { it.id == id } }
    }

    var userTab by remember { mutableStateOf(UserTab.HOME) }
    var showCategoriesAll by remember { mutableStateOf(false) }
    var showQrStudio by remember { mutableStateOf(false) }
    var showHomeReferDialog by remember { mutableStateOf(false) }
    var showHomeWishlistDialog by remember { mutableStateOf(false) }
    var showHomeNotificationsDialog by remember { mutableStateOf(false) }
    var showAiStylistDialog by remember { mutableStateOf(false) }
    var quickEnquiryProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Full-screen overlay routes (with BackHandler + SnackbarHost inside each screen)
    when {
        selectedProduct != null -> {
            ProductDetailScreen(
                product = selectedProduct,
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
                onOpenSearch = {
                    viewModel.selectedProductId.value = null
                    viewModel.setAppMode(AppMode.USER_APP)
                    userTab = UserTab.PRODUCTS
                },
                onOpenCart = {
                    viewModel.selectedProductId.value = null
                    viewModel.setAppMode(AppMode.USER_APP)
                    userTab = UserTab.CART
                },
                onOrderPlaced = {
                    viewModel.selectedProductId.value = null
                    viewModel.setAppMode(AppMode.USER_APP)
                    userTab = UserTab.ORDERS
                },
                onBack = { viewModel.selectedProductId.value = null }
            )
            return
        }
        showCategoriesAll -> {
            CategoriesViewAllScreen(
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
                onSelectCategory = { catName, subName ->
                    viewModel.clearFilters()
                    viewModel.selectedCategoryFilter.value = catName
                    if (!subName.isNullOrBlank()) {
                        viewModel.selectedSubcategoryFilter.value = subName
                    }
                    showCategoriesAll = false
                    viewModel.setAppMode(AppMode.USER_APP)
                    userTab = UserTab.PRODUCTS
                },
                onBack = { showCategoriesAll = false }
            )
            return
        }
        showQrStudio -> {
            QrStudioScreen(
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
                onBack = { showQrStudio = false }
            )
            return
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            BrandTopBar(
                storeName = settings.storeName,
                appMode = appMode,
                cartCount = cartCount,
                notificationCount = notificationCount,
                onModeChange = { viewModel.setAppMode(it) },
                onSearchClick = {
                    viewModel.setAppMode(AppMode.USER_APP)
                    userTab = UserTab.PRODUCTS
                },
                onNotificationsClick = { showHomeNotificationsDialog = true },
                onQrClick = { showQrStudio = true },
                onCartClick = {
                    viewModel.setAppMode(AppMode.USER_APP)
                    userTab = UserTab.CART
                }
            )
        },
        bottomBar = {
            if (appMode == AppMode.USER_APP) {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars
                ) {
                    UserTab.entries.forEach { tab ->
                        val selected = userTab == tab
                        val icon = when (tab) {
                            UserTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                            UserTab.PRODUCTS -> if (selected) Icons.Filled.Checkroom else Icons.Outlined.Checkroom
                            UserTab.VIDEOS -> if (selected) Icons.Filled.PlayCircle else Icons.Outlined.PlayCircle
                            UserTab.CART -> if (selected) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag
                            UserTab.ORDERS -> if (selected) Icons.Filled.LocalShipping else Icons.Outlined.LocalShipping
                            UserTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { userTab = tab },
                            icon = {
                                if (tab == UserTab.CART && cartCount > 0) {
                                    BadgedBox(badge = { Badge { Text(cartCount.toString()) } }) {
                                        Icon(icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(icon, contentDescription = tab.label)
                                }
                            },
                            label = { Text(tab.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (appMode) {
                AppMode.USER_APP -> {
                    when (userTab) {
                        UserTab.HOME -> {
                            val banners by viewModel.banners.collectAsStateWithLifecycle()
                            val categories by viewModel.categories.collectAsStateWithLifecycle()
                            val collections by viewModel.collections.collectAsStateWithLifecycle()
                            val coupons by viewModel.coupons.collectAsStateWithLifecycle()
                            val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
                            val wishlistedIds by viewModel.wishlistedProductIds.collectAsStateWithLifecycle()
                            UserHomeScreen(
                                settings = settings,
                                banners = banners,
                                categories = categories,
                                collections = collections,
                                coupons = coupons,
                                products = products,
                                campaigns = campaigns,
                                currentUser = currentUser,
                                cartCount = cartCount,
                                notificationCount = notificationCount,
                                wishlistedProductIds = wishlistedIds,
                                onOpenReferEarn = { showHomeReferDialog = true },
                                onOpenNotifications = { showHomeNotificationsDialog = true },
                                onOpenWishlist = { showHomeWishlistDialog = true },
                                onOpenCart = { userTab = UserTab.CART },
                                onOpenVideos = { userTab = UserTab.VIDEOS },
                                onSearchQuerySubmit = { query ->
                                    val numericId = query.trim().toLongOrNull()
                                    val byId = if (numericId != null) products.firstOrNull { it.id == numericId } else null
                                    if (byId != null) {
                                        viewModel.selectedProductId.value = byId.id
                                    } else {
                                        viewModel.clearFilters()
                                        viewModel.searchQuery.value = query.trim()
                                        userTab = UserTab.PRODUCTS
                                    }
                                },
                                onUpdateDeliveryLocation = { city, pin ->
                                    viewModel.updateDeliveryLocation(city, pin)
                                },
                                onToggleWishlist = { viewModel.toggleWishlist(it) },
                                onBatchShareRecorded = { chosen ->
                                    viewModel.recordBatchProductShare(chosen, "WhatsApp Batch")
                                },
                                onNotify = { msg -> viewModel.notify(msg) },
                                onViewAllCategories = { showCategoriesAll = true },
                                onCategoryClick = { catName ->
                                    viewModel.clearFilters()
                                    viewModel.selectedCategoryFilter.value = catName
                                    userTab = UserTab.PRODUCTS
                                },
                                onCollectionClick = { colName ->
                                    viewModel.clearFilters()
                                    viewModel.selectedCollectionFilter.value = colName
                                    userTab = UserTab.PRODUCTS
                                },
                                onProductBannerClick = { target ->
                                    val match = products.firstOrNull {
                                        it.name.contains(target, ignoreCase = true) || it.id.toString() == target.trim()
                                    }
                                    if (match != null) {
                                        viewModel.selectedProductId.value = match.id
                                    } else {
                                        viewModel.clearFilters()
                                        viewModel.searchQuery.value = target
                                        userTab = UserTab.PRODUCTS
                                    }
                                },
                                onProductClick = { viewModel.selectedProductId.value = it.id },
                                onShareWhatsApp = { prod ->
                                    coroutineScope.launch {
                                        ShareAndExportUtils.shareProductWithLongImageAsync(
                                            context,
                                            prod,
                                            preferWhatsApp = true,
                                            includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                        )
                                        viewModel.recordProductShare(prod, "WhatsApp")
                                    }
                                },
                                onEnquiryProduct = { quickEnquiryProduct = it },
                                onQuickAdd = { prod ->
                                    val firstSize = prod.sizeName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "M" }
                                    val firstNum = prod.sizeNumber.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "38" }
                                    val firstCol = prod.colourName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "Classic" }
                                    viewModel.addToCart(prod, firstSize, firstNum, firstCol, 1, "", "", prod.videoLink)
                                },
                                onOpenQrStudio = { showQrStudio = true },
                                onExploreCatalog = { userTab = UserTab.PRODUCTS },
                                onOpenAiStylist = { showAiStylistDialog = true }
                            )
                        }

                        UserTab.PRODUCTS -> UserCatalogScreen(
                            viewModel = viewModel,
                            onProductClick = { viewModel.selectedProductId.value = it.id },
                            onShareWhatsApp = { prod ->
                                coroutineScope.launch {
                                    ShareAndExportUtils.shareProductWithLongImageAsync(
                                        context,
                                        prod,
                                        preferWhatsApp = true,
                                        includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                    )
                                    viewModel.recordProductShare(prod, "WhatsApp")
                                }
                            },
                            onEnquiryProduct = { quickEnquiryProduct = it },
                            onQuickAdd = { prod ->
                                val firstSize = prod.sizeName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "M" }
                                val firstNum = prod.sizeNumber.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "38" }
                                val firstCol = prod.colourName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "Classic" }
                                viewModel.addToCart(prod, firstSize, firstNum, firstCol, 1, "", "", prod.videoLink)
                            },
                            onOpenCategoriesAll = { showCategoriesAll = true }
                        )

                        UserTab.VIDEOS -> UserVideosScreen(
                            viewModel = viewModel,
                            onOpenProduct = { viewModel.selectedProductId.value = it.id },
                            onQuickAdd = { prod ->
                                val firstSize = prod.sizeName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "M" }
                                val firstNum = prod.sizeNumber.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "38" }
                                val firstCol = prod.colourName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "Classic" }
                                viewModel.addToCart(prod, firstSize, firstNum, firstCol, 1, "", "", prod.videoLink)
                            },
                            onShareWhatsApp = { prod ->
                                coroutineScope.launch {
                                    ShareAndExportUtils.shareProductWithLongImageAsync(
                                        context,
                                        prod,
                                        preferWhatsApp = true,
                                        includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                    )
                                    viewModel.recordProductShare(prod, "WhatsApp")
                                }
                            }
                        )

                        UserTab.CART -> UserCartScreen(
                            viewModel = viewModel,
                            onOrderPlaced = { userTab = UserTab.ORDERS }
                        )

                        UserTab.ORDERS -> UserOrdersScreen(viewModel = viewModel)

                        UserTab.PROFILE -> UserProfileScreen(
                            viewModel = viewModel,
                            onOpenQrStudio = { showQrStudio = true },
                            onSwitchMode = { viewModel.setAppMode(it) },
                            onOpenProduct = { viewModel.selectedProductId.value = it.id },
                            onExploreCatalog = { userTab = UserTab.PRODUCTS },
                            onOpenOrders = { userTab = UserTab.ORDERS },
                            onOpenCart = { userTab = UserTab.CART },
                            onOpenAiStylist = { showAiStylistDialog = true }
                        )
                    }
                }

                AppMode.SELLER_PANEL -> SellerPanelScreen(viewModel = viewModel)

                AppMode.DELIVERY_PANEL -> DeliveryPartnerScreen(viewModel = viewModel)

                AppMode.ADMIN_PANEL -> AdminDashboardScreen(viewModel = viewModel)

                AppMode.WEBSITE_VIEW -> WebsiteModeScreen(viewModel = viewModel)
            }
        }
    }

    quickEnquiryProduct?.let { prod ->
        var qName by remember { mutableStateOf(currentUser?.name ?: "") }
        var qPhone by remember { mutableStateOf(currentUser?.phone ?: "") }
        var qMsg by remember { mutableStateOf("Enquiry for ${prod.name}") }
        AlertDialog(
            onDismissRequest = { quickEnquiryProduct = null },
            title = { Text("Enquiry Now — ${prod.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qName, onValueChange = { qName = it }, label = { Text("Name") })
                    OutlinedTextField(value = qPhone, onValueChange = { qPhone = it }, label = { Text("Mobile Number") })
                    OutlinedTextField(value = qMsg, onValueChange = { qMsg = it }, label = { Text("Requirement / Message") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (qName.isNotBlank() && qPhone.isNotBlank()) {
                        viewModel.submitLead(qName, qPhone, prod, qMsg)
                        quickEnquiryProduct = null
                    }
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { quickEnquiryProduct = null }) { Text("Cancel") } }
        )
    }

    if (showHomeReferDialog && currentUser != null) {
        val contacts by viewModel.inviteContacts.collectAsStateWithLifecycle()
        InviteAndEarnDialog(
            currentUser = currentUser!!,
            settings = settings,
            contacts = contacts,
            onShareReferral = { viewModel.incrementShareCount("Referral Invite (${currentUser!!.referralCode})") },
            onInviteContact = { contact -> viewModel.sendInviteToContact(contact) },
            onAddContact = { name, phone -> viewModel.addInviteContact(name, phone) },
            onRedeemCode = { code -> viewModel.redeemReferralCode(code) },
            onDismiss = { showHomeReferDialog = false }
        )
    }

    if (showHomeWishlistDialog && currentUser != null) {
        val wishlistedIds by viewModel.wishlistedProductIds.collectAsStateWithLifecycle()
        val sharedProducts by viewModel.sharedProducts.collectAsStateWithLifecycle()
        val viewedProducts by viewModel.viewedProducts.collectAsStateWithLifecycle()
        val wishlistedProducts = remember(products, wishlistedIds) {
            products.filter { it.id in wishlistedIds }
        }
        MyProductsDialog(
            initialTab = MyProductsTab.WISHLIST,
            wishlistedProducts = wishlistedProducts,
            sharedProducts = sharedProducts,
            viewedProducts = viewedProducts,
            allProducts = products,
            wishlistedIds = wishlistedIds,
            cartCount = cartCount,
            onToggleWishlist = { prod -> viewModel.toggleWishlist(prod) },
            onAddToCart = { prod ->
                val firstSize = prod.sizeName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "M" }
                val firstNum = prod.sizeNumber.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "38" }
                val firstCol = prod.colourName.split(",").firstOrNull()?.trim().orEmpty().ifBlank { "Classic" }
                viewModel.addToCart(prod, firstSize, firstNum, firstCol, 1, "", "", prod.videoLink)
            },
            onShareProduct = { prod ->
                coroutineScope.launch {
                    ShareAndExportUtils.shareProductWithLongImageAsync(
                        context,
                        prod,
                        preferWhatsApp = true,
                        includeTextAsImage = currentUser?.includeTextAsImage ?: true
                    )
                    viewModel.recordProductShare(prod, "WhatsApp")
                }
            },
            onOpenProduct = { viewModel.selectedProductId.value = it.id },
            onOpenCart = { userTab = UserTab.CART },
            onExploreCatalog = { userTab = UserTab.PRODUCTS },
            onDismiss = { showHomeWishlistDialog = false }
        )
    }

    if (showHomeNotificationsDialog && currentUser != null) {
        NotificationsCenterDialog(
            currentUser = currentUser,
            campaigns = campaigns,
            orders = userOrders,
            onToggleNotifications = { enabled -> viewModel.setUserNotificationsEnabled(enabled) },
            onOpenOrders = {
                viewModel.setAppMode(AppMode.USER_APP)
                userTab = UserTab.ORDERS
            },
            onDismiss = { showHomeNotificationsDialog = false }
        )
    }

    if (showAiStylistDialog) {
        val stylistState by viewModel.geminiStylistState.collectAsStateWithLifecycle()
        GeminiStylistDialog(
            storeName = settings.storeName,
            uiState = stylistState,
            onAsk = { question, imageUri -> viewModel.askGeminiStylist(question, imageUri) },
            onClear = { viewModel.resetGeminiStylist() },
            onDismiss = { showAiStylistDialog = false }
        )
    }
}
