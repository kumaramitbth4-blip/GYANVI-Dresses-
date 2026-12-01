package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ProductEntity
import com.example.data.SharedProductEntity
import com.example.data.ViewedProductEntity
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MyProductsTab(val label: String) {
    WISHLIST("Wishlist"),
    SHARED("Shared"),
    VIEWED("Viewed")
}

@Composable
fun MyProductsDialog(
    initialTab: MyProductsTab = MyProductsTab.WISHLIST,
    wishlistedProducts: List<ProductEntity>,
    sharedProducts: List<SharedProductEntity>,
    viewedProducts: List<ViewedProductEntity>,
    allProducts: List<ProductEntity>,
    wishlistedIds: Set<Long>,
    cartCount: Int = 0,
    onToggleWishlist: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onShareProduct: (ProductEntity) -> Unit,
    onOpenProduct: (ProductEntity) -> Unit,
    onOpenCart: () -> Unit,
    onExploreCatalog: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var inStockOnly by remember { mutableStateOf(false) }
    val productsById = remember(allProducts) { allProducts.associateBy { it.id } }
    val dayFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Top Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp).testTag("my_products_close")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "MY PRODUCTS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                onDismiss()
                                onExploreCatalog()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search products")
                        }
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge { Text(cartCount.toString()) }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onOpenCart()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.ShoppingCart, contentDescription = "Cart")
                            }
                        }
                    }
                }

                // 3 Tabs: Wishlist | Shared | Viewed
                TabRow(selectedTabIndex = activeTab.ordinal) {
                    MyProductsTab.entries.forEach { tab ->
                        val count = when (tab) {
                            MyProductsTab.WISHLIST -> wishlistedProducts.size
                            MyProductsTab.SHARED -> sharedProducts.size
                            MyProductsTab.VIEWED -> viewedProducts.size
                        }
                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            modifier = Modifier.testTag("my_products_tab_${tab.name.lowercase()}"),
                            text = {
                                Text(
                                    "${tab.label} ($count)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                // "Show in stock products only" Switch row
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Show in stock products only",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Hide sold-out dresses from your saved lists",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = inStockOnly,
                            onCheckedChange = { inStockOnly = it },
                            modifier = Modifier.testTag("my_products_instock_switch")
                        )
                    }
                }
                HorizontalDivider()

                // Tab Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        MyProductsTab.WISHLIST -> {
                            val filtered = remember(wishlistedProducts, inStockOnly) {
                                if (!inStockOnly) wishlistedProducts
                                else wishlistedProducts.filter { it.status != "OUT_OF_STOCK" && it.stockQty > 0 }
                            }
                            if (filtered.isEmpty()) {
                                MyProductsEmptyState(
                                    icon = Icons.Outlined.FavoriteBorder,
                                    title = if (inStockOnly && wishlistedProducts.isNotEmpty()) "No in-stock wishlisted dresses" else "Your Wishlist is empty",
                                    subtitle = "Tap the heart icon on any Gyanvi dress to save it here.",
                                    ctaLabel = "Browse Dresses",
                                    onCta = {
                                        onDismiss()
                                        onExploreCatalog()
                                    }
                                )
                            } else {
                                MyProductsTwoColGrid(
                                    products = filtered,
                                    wishlistedIds = wishlistedIds,
                                    onToggleWishlist = onToggleWishlist,
                                    onAddToCart = onAddToCart,
                                    onShareProduct = onShareProduct,
                                    onOpenProduct = {
                                        onDismiss()
                                        onOpenProduct(it)
                                    }
                                )
                            }
                        }

                        MyProductsTab.SHARED -> {
                            Surface(
                                color = SuccessGreen.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Total Share Bonus Earned: ₹${sharedProducts.size * 5} (₹5 per WhatsApp share)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SuccessGreen,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            val resolved = remember(sharedProducts, productsById, inStockOnly) {
                                sharedProducts.mapNotNull { entry ->
                                    val prod = productsById[entry.productId]
                                        ?: ProductEntity(
                                            id = entry.productId,
                                            name = entry.productName,
                                            categoryName = "Shared Dress",
                                            subcategoryName = entry.channel,
                                            description = "Shared on ${dayFormatter.format(Date(entry.sharedAt))}",
                                            price = entry.productPrice,
                                            strikePrice = entry.productPrice * 1.3,
                                            imageUri = entry.productImageUri
                                        )
                                    if (inStockOnly && (prod.status == "OUT_OF_STOCK" || prod.stockQty <= 0)) null
                                    else dayFormatter.format(Date(entry.sharedAt)) to prod
                                }
                            }
                            if (resolved.isEmpty()) {
                                MyProductsEmptyState(
                                    icon = Icons.Outlined.Share,
                                    title = "No shared products yet",
                                    subtitle = "Share any dress catalog on WhatsApp to track history & earn commission.",
                                    ctaLabel = "Explore Catalog",
                                    onCta = {
                                        onDismiss()
                                        onExploreCatalog()
                                    }
                                )
                            } else {
                                resolved.groupBy({ it.first }, { it.second }).forEach { (dateLabel, itemsOnDate) ->
                                    Text(
                                        "Shared on $dateLabel",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    MyProductsTwoColGrid(
                                        products = itemsOnDate.distinctBy { it.id },
                                        wishlistedIds = wishlistedIds,
                                        onToggleWishlist = onToggleWishlist,
                                        onAddToCart = onAddToCart,
                                        onShareProduct = onShareProduct,
                                        onOpenProduct = {
                                            onDismiss()
                                            onOpenProduct(it)
                                        }
                                    )
                                }
                            }
                        }

                        MyProductsTab.VIEWED -> {
                            val resolved = remember(viewedProducts, productsById, inStockOnly) {
                                viewedProducts.mapNotNull { entry ->
                                    val prod = productsById[entry.productId]
                                        ?: ProductEntity(
                                            id = entry.productId,
                                            name = entry.productName,
                                            categoryName = "Recently Viewed",
                                            subcategoryName = "Boutique",
                                            description = "Recently viewed dress",
                                            price = entry.productPrice,
                                            strikePrice = entry.productPrice * 1.25,
                                            imageUri = entry.productImageUri
                                        )
                                    if (inStockOnly && (prod.status == "OUT_OF_STOCK" || prod.stockQty <= 0)) null
                                    else dayFormatter.format(Date(entry.viewedAt)) to prod
                                }
                            }
                            if (resolved.isEmpty()) {
                                MyProductsEmptyState(
                                    icon = Icons.Outlined.Visibility,
                                    title = "No recently viewed dresses",
                                    subtitle = "Dresses you open appear automatically here grouped by date.",
                                    ctaLabel = "Discover Dresses",
                                    onCta = {
                                        onDismiss()
                                        onExploreCatalog()
                                    }
                                )
                            } else {
                                resolved.groupBy({ it.first }, { it.second }).forEach { (dateLabel, itemsOnDate) ->
                                    Text(
                                        "Viewed on $dateLabel",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    MyProductsTwoColGrid(
                                        products = itemsOnDate.distinctBy { it.id },
                                        wishlistedIds = wishlistedIds,
                                        onToggleWishlist = onToggleWishlist,
                                        onAddToCart = onAddToCart,
                                        onShareProduct = onShareProduct,
                                        onOpenProduct = {
                                            onDismiss()
                                            onOpenProduct(it)
                                        }
                                    )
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
private fun MyProductsTwoColGrid(
    products: List<ProductEntity>,
    wishlistedIds: Set<Long>,
    onToggleWishlist: (ProductEntity) -> Unit,
    onAddToCart: (ProductEntity) -> Unit,
    onShareProduct: (ProductEntity) -> Unit,
    onOpenProduct: (ProductEntity) -> Unit
) {
    val rows = remember(products) { products.chunked(2) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { prod ->
                    val isOut = prod.status == "OUT_OF_STOCK" || prod.stockQty <= 0
                    val isFav = prod.id in wishlistedIds
                    val disc = if (prod.strikePrice > prod.price && prod.strikePrice > 0) {
                        (((prod.strikePrice - prod.price) / prod.strikePrice) * 100).toInt()
                    } else 0
                    Card(
                        onClick = { onOpenProduct(prod) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(155.dp)
                            ) {
                                GyanviAsyncImage(
                                    imageUri = prod.imageUri,
                                    contentDescription = prod.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isOut) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.52f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            color = Color.White.copy(alpha = 0.92f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                "OUT OF STOCK",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFC62828),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                if (disc > 0) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.padding(6.dp).align(Alignment.TopStart)
                                    ) {
                                        Text(
                                            "$disc% OFF",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onToggleWishlist(prod) },
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.padding(6.dp).size(34.dp).align(Alignment.TopEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Toggle wishlist",
                                            tint = if (isFav) Color(0xFFD32F2F) else Color(0xFF424242),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    prod.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        "₹${prod.price.toInt()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (prod.codEligible) {
                                        Surface(
                                            color = SuccessGreen.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                "with COD • UPI",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SuccessGreen,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = SuccessGreen,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            "${prod.rating} ★",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        IconButton(
                                            onClick = { onShareProduct(prod) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share", tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onAddToCart(prod) },
                                            enabled = !isOut,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Outlined.AddShoppingCart, contentDescription = "Add to cart", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MyProductsEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCta: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            }
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onCta, modifier = Modifier.heightIn(min = 46.dp)) {
            Text(ctaLabel)
        }
    }
}
