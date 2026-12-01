package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.components.ProductShowcaseCard
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

@Composable
fun UserHomeScreen(
    settings: StoreSettingsEntity,
    banners: List<BannerEntity>,
    categories: List<CategoryEntity>,
    collections: List<CollectionEntity>,
    coupons: List<CouponEntity>,
    products: List<ProductEntity>,
    campaigns: List<CampaignNotificationEntity> = emptyList(),
    currentUser: UserEntity? = null,
    cartCount: Int = 0,
    notificationCount: Int = 0,
    wishlistedProductIds: Set<Long> = emptySet(),
    onOpenReferEarn: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenWishlist: () -> Unit = {},
    onOpenCart: () -> Unit = {},
    onOpenVideos: () -> Unit = {},
    onSearchQuerySubmit: (String) -> Unit = {},
    onUpdateDeliveryLocation: (city: String, pincode: String) -> Unit = { _, _ -> },
    onToggleWishlist: (ProductEntity) -> Unit = {},
    onBatchShareRecorded: (List<ProductEntity>) -> Unit = {},
    onNotify: (String) -> Unit = {},
    onViewAllCategories: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onCollectionClick: (String) -> Unit,
    onProductBannerClick: (String) -> Unit,
    onProductClick: (ProductEntity) -> Unit,
    onShareWhatsApp: (ProductEntity) -> Unit,
    onEnquiryProduct: (ProductEntity) -> Unit,
    onQuickAdd: (ProductEntity) -> Unit,
    onOpenQrStudio: () -> Unit,
    onExploreCatalog: () -> Unit,
    onOpenAiStylist: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var homeSearchText by remember { mutableStateOf("") }
    var showLocationDialog by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showBatchDialog by remember { mutableStateOf(false) }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                homeSearchText = spoken
                onSearchQuerySubmit(spoken)
            }
        }
    }
    val sliderBanners = remember(banners) {
        banners.filter { it.isActive && (it.bannerType == "SLIDER" || it.bannerType == "HEADER" || it.bannerType == "MOBILE") }
            .ifEmpty { banners.filter { it.isActive } }
    }
    val separatorBanners = remember(banners) {
        banners.filter { it.isActive && (it.bannerType == "SEPARATOR" || it.bannerType == "TOP_PICKS" || it.bannerType == "COLLECTION") }
    }
    val activeAppCampaign = remember(campaigns) {
        campaigns.firstOrNull { it.appNotificationOn }
    }
    val activeProducts = remember(products) { products.filter { it.status == "ACTIVE" } }
    val activeCoupons = remember(coupons) { coupons.filter { it.isActive } }
    val collectionCounts = remember(products) {
        products.groupingBy { it.collectionName.lowercase() }.eachCount()
    }
    val chunkedProducts = remember(activeProducts) { activeProducts.chunked(2) }
    val pagerState = rememberPagerState(pageCount = { sliderBanners.size.coerceAtLeast(1) })
    val isPagerDragged by pagerState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(sliderBanners.size) {
        if (sliderBanners.size > 1) {
            while (true) {
                delay(3800)
                if (!isPagerDragged && !pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % sliderBanners.size
                    pagerState.animateScrollToPage(next)
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("user_home_list"),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        if (settings.maintenanceMode) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Boutique Maintenance Mode Active — Browsing Enabled",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
        // Home Top Bar: Avatar + Refer and Earn Pill + Wishlist + Cart
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = ChampagneGoldLight,
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = currentUser?.name?.take(1)?.uppercase()?.ifBlank { "G" } ?: "G",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2B1F00)
                                )
                            }
                        }
                        Surface(
                            onClick = onOpenReferEarn,
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.heightIn(min = 38.dp).testTag("home_refer_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("Refer and Earn", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BadgedBox(
                            badge = {
                                if (notificationCount > 0) {
                                    Badge { Text(notificationCount.toString()) }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.size(44.dp).testTag("home_notifications_btn")
                            ) {
                                Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                            }
                        }
                        BadgedBox(
                            badge = {
                                if (wishlistedProductIds.isNotEmpty()) {
                                    Badge { Text(wishlistedProductIds.size.toString()) }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = onOpenWishlist,
                                modifier = Modifier.size(44.dp).testTag("home_wishlist_btn")
                            ) {
                                Icon(
                                    if (wishlistedProductIds.isNotEmpty()) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = "Wishlist",
                                    tint = if (wishlistedProductIds.isNotEmpty()) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge { Text(cartCount.toString()) }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = onOpenCart,
                                modifier = Modifier.size(44.dp).testTag("home_cart_btn")
                            ) {
                                Icon(Icons.Outlined.ShoppingCart, contentDescription = "Cart")
                            }
                        }
                    }
                }

                // Search by Keyword or Product ID + Voice + Camera/QR
                OutlinedTextField(
                    value = homeSearchText,
                    onValueChange = { homeSearchText = it },
                    placeholder = { Text("Search by Keyword or Product ID", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = {
                        IconButton(onClick = { onSearchQuerySubmit(homeSearchText) }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search")
                        }
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    try {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search dresses by voice")
                                        }
                                        voiceSearchLauncher.launch(intent)
                                    } catch (_: Exception) {
                                        onSearchQuerySubmit(homeSearchText)
                                    }
                                },
                                modifier = Modifier.testTag("home_voice_search_btn")
                            ) {
                                Icon(Icons.Outlined.Mic, contentDescription = "Voice search")
                            }
                            IconButton(
                                onClick = onOpenQrStudio,
                                modifier = Modifier.testTag("home_camera_qr_btn")
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = "QR & Camera Scan")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchQuerySubmit(homeSearchText) }),
                    modifier = Modifier.fillMaxWidth().testTag("home_search_input")
                )

                // Delivering to City - Pincode >
                val cityLabel = currentUser?.city?.ifBlank { "Surat" } ?: "Surat"
                val pinLabel = currentUser?.pincode?.ifBlank { "395002" } ?: "395002"
                Surface(
                    onClick = { showLocationDialog = true },
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("home_delivery_location_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Delivering to $cityLabel - $pinLabel",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Change delivery pincode", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Marquee Ticker
        if (settings.marqueeText.isNotBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ChampagneGoldLight, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = settings.marqueeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = ChampagneGoldLight,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Promotion Strip
        if (settings.promotionActive && settings.promotionText.isNotBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = settings.promotionText,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Active App Campaign Notification Alert
        if (activeAppCampaign != null) {
            item {
                val cmp = activeAppCampaign
                Card(
                    onClick = {
                        when {
                            cmp.type.equals("COLLECTION", ignoreCase = true) && cmp.targetName.isNotBlank() ->
                                onCollectionClick(cmp.targetName)
                            cmp.type.equals("PRODUCT", ignoreCase = true) && cmp.targetName.isNotBlank() ->
                                onProductBannerClick(cmp.targetName)
                            else -> onOpenNotifications()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_app_campaign_card")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (cmp.imageUri.isNotBlank()) {
                            GyanviAsyncImage(
                                imageUri = cmp.imageUri,
                                contentDescription = cmp.title,
                                maxSizePx = 180,
                                modifier = Modifier.size(50.dp).clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(cmp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                if (cmp.discountOffer.isNotBlank()) {
                                    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = cmp.discountOffer,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(cmp.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Sliding Hero Banners
        if (sliderBanners.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(205.dp)
                            .clip(RoundedCornerShape(22.dp))
                    ) { page ->
                        val banner = sliderBanners[page]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable {
                                    when (banner.redirectType) {
                                        "CATEGORY" -> onCategoryClick(banner.redirectTarget)
                                        "PRODUCT" -> onProductBannerClick(banner.redirectTarget)
                                        "URL" -> ShareAndExportUtils.openExternalUrl(context, banner.redirectTarget)
                                        else -> onCollectionClick(banner.redirectTarget)
                                    }
                                }
                        ) {
                            GyanviAsyncImage(
                                imageUri = banner.resolvedMobileImage(),
                                contentDescription = banner.title,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            ) {
                                Surface(
                                    color = ChampagneGoldLight,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = banner.bannerType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF2B1F00),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = banner.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                if (banner.subtitle.isNotBlank()) {
                                    Text(
                                        text = banner.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.9f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (sliderBanners.size > 1) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            repeat(sliderBanners.size) { idx ->
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(if (pagerState.currentPage == idx) 18.dp else 7.dp, 7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (pagerState.currentPage == idx) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Action Shortcuts: QR Scan, WhatsApp, Videos, Shop All
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickShortcutCard(
                        title = "QR Scan",
                        icon = Icons.Outlined.QrCode2,
                        modifier = Modifier.weight(1f).testTag("home_qr_shortcut"),
                        onClick = onOpenQrStudio
                    )
                    QuickShortcutCard(
                        title = "WhatsApp",
                        icon = Icons.Outlined.Chat,
                        modifier = Modifier.weight(1f).testTag("home_wa_shortcut"),
                        onClick = {
                            ShareAndExportUtils.openWhatsAppSupport(
                                context,
                                settings.whatsappNumber,
                                "Hello ${settings.storeName}, I need assistance with dress sizing & orders."
                            )
                        }
                    )
                    QuickShortcutCard(
                        title = "Videos",
                        icon = Icons.Outlined.PlayCircle,
                        modifier = Modifier.weight(1f).testTag("home_videos_shortcut"),
                        onClick = onOpenVideos
                    )
                    QuickShortcutCard(
                        title = "Shop All",
                        icon = Icons.Outlined.Checkroom,
                        modifier = Modifier.weight(1f).testTag("home_shop_all"),
                        onClick = onExploreCatalog
                    )
                }

                Surface(
                    onClick = {
                        selectionMode = !selectionMode
                        if (!selectionMode) selectedIds = emptySet()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectionMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (selectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("home_top_multiselect_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (selectionMode) Icons.Filled.Checklist else Icons.Outlined.Collections,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (selectionMode) {
                                "Multi-Select Active (${selectedIds.size} selected) • Tap dresses below"
                            } else {
                                "Multi-Select Products — Share & Save to Gallery with Description"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                Surface(
                    onClick = onOpenAiStylist,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("home_ai_stylist_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = "AI Fashion Stylist",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ask Gyanvi AI Stylist & Outfit Finder",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Get outfit matches, festive looks & colour advice",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Categories Section with "View All"
        item {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Shop by Category", style = MaterialTheme.typography.headlineSmall)
                    TextButton(
                        onClick = onViewAllCategories,
                        modifier = Modifier.testTag("categories_view_all")
                    ) {
                        Text("View All")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(categories, key = { it.id }) { cat ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(92.dp)
                                .clickable { onCategoryClick(cat.name) }
                        ) {
                            GyanviAsyncImage(
                                imageUri = cat.imageUri,
                                contentDescription = cat.name,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Active Coupons Strip
        if (activeCoupons.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(activeCoupons, key = { it.id }) { coupon ->
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.clickable {
                                ShareAndExportUtils.copyToClipboard(context, "Coupon Code", coupon.code)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.ConfirmationNumber, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("CODE: ${coupon.code}", style = MaterialTheme.typography.labelLarge, color = SuccessGreen)
                                    Text(coupon.message, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Collections
        if (collections.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("Curated Collections", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(collections, key = { it.id }) { col ->
                            val liveCount = collectionCounts[col.name.lowercase()] ?: 0
                            FilterChip(
                                selected = false,
                                onClick = { onCollectionClick(col.name) },
                                label = { Text("${col.name} ($liveCount)") },
                                leadingIcon = { Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // Separator / Top Picks Banners (render all active)
        if (separatorBanners.isNotEmpty()) {
            items(separatorBanners, key = { "sep_${it.id}" }) { sep ->
                Card(
                    onClick = {
                        when (sep.redirectType) {
                            "CATEGORY" -> onCategoryClick(sep.redirectTarget)
                            "PRODUCT" -> onProductBannerClick(sep.redirectTarget)
                            "URL" -> ShareAndExportUtils.openExternalUrl(context, sep.redirectTarget)
                            else -> onCollectionClick(sep.redirectTarget)
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(124.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        GyanviAsyncImage(
                            imageUri = sep.resolvedMobileImage(),
                            contentDescription = sep.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.48f))
                                .padding(16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column {
                                Text(sep.bannerType.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = ChampagneGoldLight)
                                Text(sep.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text(sep.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                            }
                        }
                    }
                }
            }
        }

        // Boutique Story & YouTube Video Spotlight
        if (settings.storyTitle.isNotBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Watch Boutique Story", tint = Color.White)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(settings.storyTitle, style = MaterialTheme.typography.titleSmall)
                            Text("Featured: ${settings.storyProductName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalButton(
                            onClick = { ShareAndExportUtils.openExternalUrl(context, settings.storyVideoLink) },
                            modifier = Modifier.heightIn(min = 42.dp)
                        ) {
                            Text("Watch")
                        }
                    }
                }
            }
        }

        // Trending Products Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Trending Boutique Dresses",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = onExploreCatalog) {
                        Text("See All (${activeProducts.size})")
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = selectionMode,
                        onClick = {
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedIds = emptySet()
                        },
                        label = { Text(if (selectionMode) "Selecting (${selectedIds.size})" else "Multi-Select Share/Save") },
                        leadingIcon = {
                            Icon(
                                if (selectionMode) Icons.Filled.Checklist else Icons.Outlined.Checklist,
                                contentDescription = "Multi-select trending dresses",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("home_multiselect_btn")
                    )
                    if (selectionMode) {
                        val allIds = activeProducts.map { it.id }.toSet()
                        val allSelected = allIds.isNotEmpty() && allIds.all { it in selectedIds }
                        TextButton(onClick = { selectedIds = if (allSelected) emptySet() else allIds }) {
                            Text(if (allSelected) "Clear All" else "Select All")
                        }
                    }
                }
            }
        }

        // 2-column Product Rows
        items(chunkedProducts, key = { rowItems -> rowItems.first().id }) { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { prod ->
                    val isSelected = prod.id in selectedIds
                    ProductShowcaseCard(
                        product = prod,
                        compact = settings.compactCards,
                        isWishlisted = prod.id in wishlistedProductIds,
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        onToggleSelect = {
                            selectedIds = if (isSelected) selectedIds - prod.id else selectedIds + prod.id
                        },
                        onLongClick = {
                            if (!selectionMode) {
                                selectionMode = true
                                selectedIds = setOf(prod.id)
                            } else {
                                selectedIds = if (isSelected) selectedIds - prod.id else selectedIds + prod.id
                            }
                        },
                        onToggleWishlist = { onToggleWishlist(prod) },
                        onClick = { onProductClick(prod) },
                        onShareWhatsApp = { onShareWhatsApp(prod) },
                        onQuickEnquiry = { onEnquiryProduct(prod) },
                        onQuickAdd = { onQuickAdd(prod) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // Testimonials & Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (settings.testimonialsText.isNotBlank()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Customer Love & Testimonials", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(settings.testimonialsText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.onBackground,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = settings.footerText,
                        style = MaterialTheme.typography.labelMedium,
                        color = ChampagneGoldLight,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        }

        if (selectionMode) {
            val chosen = remember(activeProducts, selectedIds) {
                activeProducts.filter { it.id in selectedIds }
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("home_batch_bar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${chosen.size} selected (with Description)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { showBatchDialog = true },
                            enabled = chosen.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("home_batch_desc_btn")
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("View / Edit Desc")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (chosen.isNotEmpty()) {
                                    coroutineScope.launch {
                                        val count = ShareAndExportUtils.saveMultipleProductsToGalleryAsync(
                                            context = context,
                                            products = chosen,
                                            includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                        )
                                        ShareAndExportUtils.copyToClipboard(
                                            context,
                                            "Gyanvi Dresses Description",
                                            ShareAndExportUtils.buildBatchShareText(chosen)
                                        )
                                        onNotify("Saved $count dress photos with description to Gallery & copied caption!")
                                    }
                                }
                            },
                            enabled = chosen.isNotEmpty(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_batch_gallery_btn")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gallery")
                        }
                        Button(
                            onClick = {
                                if (chosen.isNotEmpty()) {
                                    coroutineScope.launch {
                                        ShareAndExportUtils.shareMultipleProductsAsync(
                                            context = context,
                                            products = chosen,
                                            preferWhatsApp = true,
                                            includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                        )
                                        onBatchShareRecorded(chosen)
                                    }
                                }
                            },
                            enabled = chosen.isNotEmpty(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_batch_share_btn")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share All")
                        }
                    }
                }
            }

            if (showBatchDialog && chosen.isNotEmpty()) {
                BatchCatalogActionDialog(
                    selectedProducts = chosen,
                    initialIncludeDescOnImage = currentUser?.includeTextAsImage ?: true,
                    onGallerySaved = { count, _ ->
                        onNotify("Saved $count dress photos with description to Gallery & copied caption!")
                    },
                    onShareCompleted = { shared ->
                        onBatchShareRecorded(shared)
                    },
                    onDismiss = { showBatchDialog = false }
                )
            }
        }
    }

    if (showLocationDialog) {
        var cityInput by remember(currentUser?.city) { mutableStateOf(currentUser?.city?.ifBlank { "Surat" } ?: "Surat") }
        var pinInput by remember(currentUser?.pincode) { mutableStateOf(currentUser?.pincode?.ifBlank { "395002" } ?: "395002") }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text("Enter Delivery Pincode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Check express delivery & COD availability for your city.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("location_city_input")
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("6-Digit Pincode") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("location_pincode_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDeliveryLocation(cityInput, pinInput)
                        showLocationDialog = false
                    },
                    enabled = cityInput.isNotBlank() && pinInput.length >= 6,
                    modifier = Modifier.testTag("location_save_btn")
                ) {
                    Text("Save Location")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickShortcutCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 66.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
