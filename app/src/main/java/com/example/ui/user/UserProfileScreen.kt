package com.example.ui.user

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DEFAULT_SHARED_APP_URL
import com.example.data.ProductEntity
import com.example.data.effectiveAppUrl
import com.example.data.isCustomHostedHttpUrl
import com.example.ui.AppMode
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UserProfileScreen(
    viewModel: GyanviViewModel,
    onOpenQrStudio: () -> Unit,
    onSwitchMode: (AppMode) -> Unit,
    onOpenProduct: (ProductEntity) -> Unit = {},
    onExploreCatalog: () -> Unit = {},
    onOpenOrders: () -> Unit = {},
    onOpenCart: () -> Unit = {},
    onOpenAiStylist: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val campaigns by viewModel.campaigns.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    val userOrders by viewModel.userOrders.collectAsStateWithLifecycle()
    val wishlistedIds by viewModel.wishlistedProductIds.collectAsStateWithLifecycle()
    val sharedProducts by viewModel.sharedProducts.collectAsStateWithLifecycle()
    val viewedProducts by viewModel.viewedProducts.collectAsStateWithLifecycle()
    val inviteContacts by viewModel.inviteContacts.collectAsStateWithLifecycle()
    val followedShops by viewModel.followedShops.collectAsStateWithLifecycle()
    val refundRequests by viewModel.refundRequests.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val deliveryAddresses by viewModel.deliveryAddresses.collectAsStateWithLifecycle()
    val savedPaymentMethods by viewModel.savedPaymentMethods.collectAsStateWithLifecycle()
    val supportMessages by viewModel.supportMessages.collectAsStateWithLifecycle()
    val returnTickets by viewModel.userReturnTickets.collectAsStateWithLifecycle()
    val cartCount = remember(cartItems) { cartItems.sumOf { it.quantity } }

    val current = user ?: return
    val myTxs = remember(transactions, current.id) { transactions.filter { it.userId == current.id } }
    val wishlistedProducts = remember(products, wishlistedIds) {
        products.filter { it.id in wishlistedIds }
    }
    val followingShopCount = remember(followedShops) { followedShops.count { it.entryType == "SHOP" && it.isFollowing } }
    val isHindi = remember(current.preferredLanguage) {
        current.preferredLanguage.contains("Hindi", ignoreCase = true) ||
            current.preferredLanguage.contains("हिन्दी")
    }

    var showSupplierHubDialog by remember { mutableStateOf(false) }
    var showHelpCentreDialog by remember { mutableStateOf(false) }
    var showReferEarnDialog by remember { mutableStateOf(false) }
    var showBankDialog by remember { mutableStateOf(false) }
    var showPaymentRefundDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showMyProductsTab by remember { mutableStateOf<MyProductsTab?>(null) }
    var showFollowedShopsDialog by remember { mutableStateOf(false) }
    var showWalletBalanceDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showRateAppDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showWithdrawDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var showAddressesDialog by remember { mutableStateOf(false) }
    var showSavedPaymentsDialog by remember { mutableStateOf(false) }
    var showLiveSupportDialog by remember { mutableStateOf(false) }
    var showProductReturnsDialog by remember { mutableStateOf(false) }
    var showAppUrlDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.notify(if (granted) "Push notifications enabled!" else "Notification permission denied")
    }
    val avatarPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "avatar", "jpg")
                }
                viewModel.updateUserAvatar(savedUri)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .testTag("user_profile_list"),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.Top
    ) {
        // Go to Supplier Hub Banner
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Outlined.Storefront,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isHindi) "सप्लायर हब पर जाएं" else "Go to Supplier Hub",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = { showSupplierHubDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag("account_supplier_hub_proceed")
                    ) {
                        Text(if (isHindi) "आगे बढ़ें" else "Proceed")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Account Profile Card (Avatar + Camera Picker + User Name + > + Balance/Shares)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clickable {
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("account_avatar_picker")
                        ) {
                            if (current.avatarUri.isNotBlank()) {
                                GyanviAsyncImage(
                                    imageUri = current.avatarUri,
                                    contentDescription = current.name,
                                    maxSizePx = 240,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Surface(
                                    color = ChampagneGoldLight,
                                    shape = CircleShape,
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = current.name.trim().take(1).uppercase().ifBlank { "G" },
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF2B1F00)
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.PhotoCamera,
                                        contentDescription = "Change profile photo",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showEditProfileDialog = true }
                                .padding(vertical = 4.dp)
                                .testTag("account_edit_profile_row")
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = current.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${current.phone} • ${current.email}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.Filled.ChevronRight,
                                contentDescription = "Edit Profile",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isHindi) "ग्यान्वी बैलेंस" else "Gyanvi Balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "₹${current.walletBalance.toInt()}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isHindi) "कमीशन" else "Commission",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "₹${current.commissionBalance.toInt()}",
                                style = MaterialTheme.typography.titleLarge,
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("${current.shareCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(if (isHindi) "शेयर" else "Shares", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    val totalWithdrawable = current.walletBalance + current.commissionBalance
                    Surface(
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindi) "कुल निकासी योग्य राशि" else "Total Withdrawable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "₹${totalWithdrawable.toInt()} (Wallet + Commission)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ChampagneGoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FilledTonalButton(
                                onClick = { showWithdrawDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 42.dp).testTag("profile_total_withdraw_btn")
                            ) {
                                Text(if (isHindi) "सारा पैसा निकालें" else "Withdraw All")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Help Centre + Refer & Earn 2-Column Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccountQuickTile(
                    icon = Icons.Outlined.PhoneInTalk,
                    title = if (isHindi) "हेल्प सेंटर" else "Help Centre",
                    subtitle = if (isHindi) "24×7 सहायता" else "24×7 Support",
                    iconTint = Color(0xFF2E63D4),
                    modifier = Modifier.weight(1f).testTag("account_help_centre"),
                    onClick = { showHelpCentreDialog = true }
                )
                AccountQuickTile(
                    icon = Icons.Outlined.CardGiftcard,
                    title = if (isHindi) "रेफर और कमाएं" else "Refer & Earn",
                    subtitle = "Code: ${current.referralCode}",
                    iconTint = Color(0xFF4C6EF5),
                    modifier = Modifier.weight(1f).testTag("account_refer_earn"),
                    onClick = { showReferEarnDialog = true }
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        // My Payments Section
        item {
            Text(
                text = if (isHindi) "मेरे पेमेंट्स" else "My Payments",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        item(key = "row_bank_upi") {
            ProfileActionRow(
                icon = Icons.Outlined.AccountBalance,
                iconTint = Color(0xFF1976D2),
                title = if (isHindi) "बैंक और UPI विवरण" else "Bank & UPI Details",
                subtitle = if (current.bankAccountNo.isNotBlank()) {
                    "${current.bankName.ifBlank { "Bank" }} • ****${current.bankAccountNo.takeLast(4)} ${if (current.upiId.isNotBlank()) "• ${current.upiId}" else ""}"
                } else if (current.upiId.isNotBlank()) {
                    "UPI: ${current.upiId}"
                } else {
                    "Add Bank A/C or UPI for payouts"
                },
                position = ProfileRowPosition.TOP,
                modifier = Modifier.testTag("profile_bank_button"),
                onClick = { showBankDialog = true }
            )
        }
        item(key = "row_payment_refund") {
            ProfileActionRow(
                icon = Icons.Outlined.CreditScore,
                iconTint = Color(0xFF3F51B5),
                title = if (isHindi) "पेमेंट और रिफंड" else "Payment & Refund",
                subtitle = "${userOrders.size} orders • ${refundRequests.size} refunds",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_payment_refund"),
                onClick = { showPaymentRefundDialog = true }
            )
        }
        item(key = "row_product_returns") {
            ProfileActionRow(
                icon = Icons.AutoMirrored.Outlined.AssignmentReturn,
                iconTint = Color(0xFFC62828),
                title = if (isHindi) "प्रोडक्ट्स रिटर्न और कस्टमर सर्विस" else "Products Return & Customer Service",
                subtitle = "Tracking, AWB, photo/video upload & Other (${returnTickets.size} tickets)",
                badgeText = if (returnTickets.isNotEmpty()) "${returnTickets.size}" else "Return",
                badgeContainerColor = Color(0xFFFFEBEE),
                badgeContentColor = Color(0xFFC62828),
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("profile_product_returns_button"),
                onClick = { showProductReturnsDialog = true }
            )
        }
        item(key = "row_saved_payments") {
            ProfileActionRow(
                icon = Icons.Outlined.CreditCard,
                iconTint = Color(0xFF00796B),
                title = if (isHindi) "सेव्ड UPI और कार्ड" else "Saved UPI & Masked Cards",
                subtitle = "${savedPaymentMethods.size} saved methods",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_saved_payments"),
                onClick = { showSavedPaymentsDialog = true }
            )
        }
        item(key = "row_withdraw_commission") {
            val totalAvailable = current.walletBalance + current.commissionBalance
            ProfileActionRow(
                icon = Icons.Outlined.Payments,
                iconTint = SuccessGreen,
                title = if (isHindi) "कुल निकासी (Total Withdrawal)" else "Total Withdrawal (Withdraw All)",
                subtitle = "Total ₹${totalAvailable.toInt()} (Wallet ₹${current.walletBalance.toInt()} + Comm ₹${current.commissionBalance.toInt()})",
                position = ProfileRowPosition.BOTTOM,
                modifier = Modifier.testTag("profile_withdraw_button"),
                onClick = { showWithdrawDialog = true }
            )
            Spacer(Modifier.height(14.dp))
        }

        // My Activity Section
        item {
            Text(
                text = if (isHindi) "मेरी गतिविधि" else "My Activity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        item(key = "row_change_language") {
            ProfileActionRow(
                icon = Icons.Outlined.Translate,
                iconTint = Color(0xFF9C27B0),
                title = if (isHindi) "भाषा बदलें" else "Change Language",
                subtitle = "Active: ${current.preferredLanguage}",
                badgeText = current.preferredLanguage.substringBefore(" "),
                badgeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                position = ProfileRowPosition.TOP,
                modifier = Modifier.testTag("account_change_language"),
                onClick = { showLanguageDialog = true }
            )
        }
        item(key = "row_wishlisted") {
            ProfileActionRow(
                icon = Icons.Filled.Favorite,
                iconTint = Color(0xFFD32F2F),
                title = if (isHindi) "पसंदीदा उत्पाद (Wishlist)" else "Wishlisted Products",
                subtitle = if (wishlistedProducts.isEmpty()) "Save dresses you love" else "${wishlistedProducts.size} saved dresses",
                badgeText = "${wishlistedProducts.size}",
                badgeContainerColor = Color(0xFFFFEBEE),
                badgeContentColor = Color(0xFFC62828),
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_wishlisted"),
                onClick = { showMyProductsTab = MyProductsTab.WISHLIST }
            )
        }
        item(key = "row_shared_products") {
            ProfileActionRow(
                icon = Icons.Outlined.Share,
                iconTint = Color(0xFFAB47BC),
                title = if (isHindi) "शेयर किए गए उत्पाद" else "Shared Products",
                subtitle = "${sharedProducts.size} dresses shared • ₹${sharedProducts.size * 5} bonus",
                badgeText = "${sharedProducts.size}",
                badgeContainerColor = Color(0xFFF3E5F5),
                badgeContentColor = Color(0xFF6A1B9A),
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_shared_products"),
                onClick = { showMyProductsTab = MyProductsTab.SHARED }
            )
        }
        item(key = "row_viewed_products") {
            ProfileActionRow(
                icon = Icons.Outlined.Visibility,
                iconTint = Color(0xFF00897B),
                title = if (isHindi) "देखे गए उत्पाद" else "Viewed Products",
                subtitle = "${viewedProducts.size} recently viewed dresses",
                badgeText = "${viewedProducts.size}",
                badgeContainerColor = Color(0xFFE0F2F1),
                badgeContentColor = Color(0xFF00695C),
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_viewed_products"),
                onClick = { showMyProductsTab = MyProductsTab.VIEWED }
            )
        }
        item(key = "row_followed_shops") {
            ProfileActionRow(
                icon = Icons.Outlined.Store,
                iconTint = Color(0xFFEF6C00),
                title = if (isHindi) "फ़ॉलो की गई दुकानें" else "Followed Shops",
                subtitle = "$followingShopCount boutiques followed",
                badgeText = "New",
                badgeContainerColor = Color(0xFFE3F2FD),
                badgeContentColor = Color(0xFF1565C0),
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_followed_shops"),
                onClick = { showFollowedShopsDialog = true }
            )
        }
        item(key = "row_qr_studio") {
            ProfileActionRow(
                icon = Icons.Outlined.QrCodeScanner,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "QR Code Generator & Screener",
                subtitle = "Create shipping QR or scan AWB labels",
                position = ProfileRowPosition.MIDDLE,
                onClick = onOpenQrStudio
            )
        }
        item(key = "row_ai_stylist") {
            ProfileActionRow(
                icon = Icons.Filled.AutoAwesome,
                iconTint = MaterialTheme.colorScheme.primary,
                title = if (isHindi) "AI फैशन स्टाइलिस्ट (Gemini)" else "AI Fashion Stylist",
                subtitle = "Outfit recommendations, colour matching & photo advice",
                badgeText = "AI",
                badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_ai_stylist"),
                onClick = onOpenAiStylist
            )
        }
        item(key = "row_notifications") {
            ProfileActionRow(
                icon = Icons.Outlined.NotificationsActive,
                iconTint = Color(0xFFE65100),
                title = "Notifications (${campaigns.size + userOrders.size})",
                subtitle = "Campaign offers, order tracking & alerts",
                position = ProfileRowPosition.BOTTOM,
                modifier = Modifier.testTag("profile_notifications_button"),
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    showNotificationsDialog = true
                }
            )
            Spacer(Modifier.height(14.dp))
        }

        // Others Section
        item {
            Text(
                text = if (isHindi) "अन्य" else "Others",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        item(key = "row_wallet_balance") {
            ProfileActionRow(
                icon = Icons.Outlined.AccountBalanceWallet,
                iconTint = Color(0xFF8E24AA),
                title = if (isHindi) "ग्यान्वी बैलेंस" else "Gyanvi Balance",
                subtitle = "Add wallet money or check passbook",
                badgeText = "₹${current.walletBalance.toInt()}",
                badgeContainerColor = Color(0xFFE8F5E9),
                badgeContentColor = SuccessGreen,
                position = ProfileRowPosition.TOP,
                modifier = Modifier.testTag("account_wallet_balance"),
                onClick = { showWalletBalanceDialog = true }
            )
        }
        item(key = "row_settings") {
            ProfileActionRow(
                icon = Icons.Outlined.Settings,
                iconTint = Color(0xFF607D8B),
                title = if (isHindi) "सेटिंग्स" else "Settings",
                subtitle = "Theme, cards, notifications & website",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_settings"),
                onClick = { showSettingsDialog = true }
            )
        }
        item(key = "row_rate_app") {
            ProfileActionRow(
                icon = Icons.Filled.Star,
                iconTint = Color(0xFFD81B60),
                title = if (isHindi) "ग्यान्वी ड्रेसेस को रेट करें" else "Rate ${settings.storeName}",
                subtitle = if (current.appRating > 0) "Your rating: ${current.appRating}★ — Tap to update" else "Share your boutique experience",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_rate_app"),
                onClick = { showRateAppDialog = true }
            )
        }
        item(key = "row_app_url_link") {
            val resolvedAppUrl = settings.effectiveAppUrl()
            ProfileActionRow(
                icon = Icons.Outlined.Link,
                iconTint = MaterialTheme.colorScheme.primary,
                title = if (isHindi) "ऐप लिंक और APK शेयर" else "App Link & Share APK",
                subtitle = resolvedAppUrl,
                badgeText = "OPEN",
                badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_app_url_link"),
                onClick = { showAppUrlDialog = true }
            )
        }
        item(key = "row_saved_addresses") {
            ProfileActionRow(
                icon = Icons.Outlined.LocationOn,
                iconTint = Color(0xFF00897B),
                title = if (isHindi) "डिलीवरी पते" else "Saved Delivery Addresses",
                subtitle = "${deliveryAddresses.size} saved addresses",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_saved_addresses"),
                onClick = { showAddressesDialog = true }
            )
        }
        item(key = "row_live_support") {
            ProfileActionRow(
                icon = Icons.Outlined.Chat,
                iconTint = Color(0xFF2E63D4),
                title = if (isHindi) "लाइव सहायता चैट" else "Live Support Chat",
                subtitle = "${supportMessages.size} messages with Gyanvi Support",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_live_support"),
                onClick = { showLiveSupportDialog = true }
            )
        }
        item(key = "row_seller_panel_link") {
            ProfileActionRow(
                icon = Icons.Outlined.Store,
                iconTint = MaterialTheme.colorScheme.primary,
                title = if (isHindi) "सेलर पार्टनर हब खोलें" else "Open Seller Partner Hub",
                subtitle = "Manage seller KYC, inventory & payouts",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_open_seller_panel"),
                onClick = { onSwitchMode(AppMode.SELLER_PANEL) }
            )
        }
        item(key = "row_delivery_panel_link") {
            ProfileActionRow(
                icon = Icons.Outlined.DeliveryDining,
                iconTint = SuccessGreen,
                title = if (isHindi) "डिलीवरी राइडर पैनल खोलें" else "Open Delivery Rider Panel",
                subtitle = "GPS check-in, 12-stage tracking & OTP",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_open_delivery_panel"),
                onClick = { onSwitchMode(AppMode.DELIVERY_PANEL) }
            )
        }
        item(key = "row_legal") {
            ProfileActionRow(
                icon = Icons.Outlined.Gavel,
                iconTint = Color(0xFFEF6C00),
                title = if (isHindi) "नियम और नीतियां" else "Legal and Policies",
                subtitle = "13 policies: Terms, Privacy, G-Deliver & Affiliate",
                position = ProfileRowPosition.MIDDLE,
                modifier = Modifier.testTag("account_legal"),
                onClick = { showLegalDialog = true }
            )
        }
        item(key = "row_logout") {
            ProfileActionRow(
                icon = Icons.AutoMirrored.Filled.Logout,
                iconTint = Color(0xFF1976D2),
                title = if (isHindi) "लॉगआउट" else "Logout",
                subtitle = "Sign out from ${current.phone}",
                position = ProfileRowPosition.BOTTOM,
                modifier = Modifier.testTag("logout_button"),
                onClick = { showLogoutConfirmDialog = true }
            )
            Spacer(Modifier.height(14.dp))
        }

        // Recent Wallet & Commission Ledger
        if (myTxs.isNotEmpty()) {
            item {
                Text(
                    "Wallet & Commission History (${myTxs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            items(myTxs.take(5), key = { it.id }) { tx ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${tx.type} • ${tx.status}", style = MaterialTheme.typography.labelLarge)
                            Text(tx.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = if (tx.type == "WITHDRAWAL" || tx.type == "ORDER_PAY") "-₹${tx.amount.toInt()}" else "+₹${tx.amount.toInt()}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (tx.type == "WITHDRAWAL" || tx.type == "ORDER_PAY") MaterialTheme.colorScheme.error else SuccessGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(6.dp)) }
        }

        // Made with love for Bharat Footer Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth().testTag("made_for_bharat_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0x18FF9933),
                                    Color(0x10FFFFFF),
                                    Color(0x18138808)
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Made with love\nfor Bharat",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${settings.storeName} • Surat, India",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(Modifier.width(42.dp).height(6.dp).background(Color(0xFFFF9933), RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)))
                            Box(
                                modifier = Modifier.width(42.dp).height(6.dp).background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(Modifier.size(4.dp).clip(CircleShape).background(Color(0xFF000080)))
                            }
                            Box(Modifier.width(42.dp).height(6.dp).background(Color(0xFF138808), RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)))
                            Spacer(Modifier.height(4.dp))
                            Text("🇮🇳 Proudly Indian", style = MaterialTheme.typography.labelSmall, color = Color(0xFF212121))
                        }
                    }
                }
            }
        }
    }

    if (showSupplierHubDialog) {
        SupplierHubDialog(
            suppliers = suppliers,
            currentUser = current,
            onRegisterSupplier = { name, phone, city, gst, notes ->
                viewModel.registerSupplierHub(name, phone, city, gst, notes)
            },
            onOpenAdminSuppliers = if (current.role == "ADMIN") {
                { onSwitchMode(AppMode.ADMIN_PANEL) }
            } else null,
            onDismiss = { showSupplierHubDialog = false }
        )
    }

    if (showHelpCentreDialog) {
        HelpCentreDialog(
            settings = settings,
            currentUser = current,
            orders = userOrders,
            onOpenLanguage = { showLanguageDialog = true },
            onOpenPaymentRefund = { showPaymentRefundDialog = true },
            onSubmitTicket = { subj, msg -> viewModel.submitHelpTicket(subj, msg) },
            onOpenOrders = onOpenOrders,
            onDismiss = { showHelpCentreDialog = false }
        )
    }

    if (showReferEarnDialog) {
        InviteAndEarnDialog(
            currentUser = current,
            settings = settings,
            contacts = inviteContacts,
            onShareReferral = { viewModel.incrementShareCount("Referral Invite (${current.referralCode})") },
            onInviteContact = { contact -> viewModel.sendInviteToContact(contact) },
            onAddContact = { name, phone -> viewModel.addInviteContact(name, phone) },
            onRedeemCode = { code -> viewModel.redeemReferralCode(code) },
            onDismiss = { showReferEarnDialog = false }
        )
    }

    if (showPaymentRefundDialog) {
        PaymentAndRefundDialog(
            orders = userOrders,
            refunds = refundRequests,
            onRequestRefund = { ord, reason -> viewModel.requestOrderRefund(ord, reason) },
            onOpenProductReturns = {
                showPaymentRefundDialog = false
                showProductReturnsDialog = true
            },
            onDismiss = { showPaymentRefundDialog = false }
        )
    }

    if (showProductReturnsDialog) {
        ProductReturnsServiceDialog(
            currentUser = current,
            orders = userOrders,
            tickets = returnTickets,
            isHindi = isHindi,
            onSubmitReturnTicket = { order, productSummary, serviceType, reason, otherDetails, trackingNo, awbNo, courier, address, images, videos ->
                viewModel.submitProductReturnTicket(
                    order = order,
                    productSummary = productSummary,
                    serviceType = serviceType,
                    returnReason = reason,
                    otherOptionDetails = otherDetails,
                    trackingNumber = trackingNo,
                    awbNumber = awbNo,
                    courierName = courier,
                    pickupAddress = address,
                    imageUris = images,
                    videoUris = videos,
                    context = context
                )
            },
            onUpdateReturnTicket = { ticket, trackingNo, awbNo, courier, otherDetails, images, videos ->
                viewModel.updateProductReturnTicket(
                    ticket = ticket,
                    trackingNumber = trackingNo,
                    awbNumber = awbNo,
                    courierName = courier,
                    otherOptionDetails = otherDetails,
                    imageUris = images,
                    videoUris = videos
                )
            },
            onDeleteReturnTicket = { ticket -> viewModel.deleteProductReturnTicket(ticket) },
            onDismiss = { showProductReturnsDialog = false }
        )
    }

    if (showLanguageDialog) {
        ChangeLanguageDialog(
            currentLanguage = current.preferredLanguage,
            onSelectLanguage = { lang -> viewModel.setPreferredLanguage(lang) },
            onDismiss = { showLanguageDialog = false }
        )
    }

    showMyProductsTab?.let { startTab ->
        MyProductsDialog(
            initialTab = startTab,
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
                        includeTextAsImage = current.includeTextAsImage
                    )
                    viewModel.recordProductShare(prod, "WhatsApp")
                }
            },
            onOpenProduct = onOpenProduct,
            onOpenCart = onOpenCart,
            onExploreCatalog = onExploreCatalog,
            onDismiss = { showMyProductsTab = null }
        )
    }

    if (showFollowedShopsDialog) {
        FollowedShopsDialog(
            userName = current.name,
            shops = followedShops,
            onToggleFollow = { shop -> viewModel.toggleFollowShop(shop) },
            onBrowseBoutique = onExploreCatalog,
            onDismiss = { showFollowedShopsDialog = false }
        )
    }

    if (showWalletBalanceDialog) {
        GyanviWalletBalanceDialog(
            currentUser = current,
            transactions = myTxs,
            onAddMoney = { amt, method -> viewModel.addWalletMoney(amt, method) },
            onOpenWithdraw = { showWithdrawDialog = true },
            onDismiss = { showWalletBalanceDialog = false }
        )
    }

    if (showSettingsDialog) {
        AccountSettingsDialog(
            currentUser = current,
            settings = settings,
            viewModel = viewModel,
            onSwitchWebsite = { onSwitchMode(AppMode.WEBSITE_VIEW) },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showAppUrlDialog) {
        val resolvedAppUrl = settings.effectiveAppUrl()
        val hasCustomHttp = settings.appUrlLink.isCustomHostedHttpUrl()
        AlertDialog(
            onDismissRequest = { showAppUrlDialog = false },
            title = { Text("${settings.storeName} App & Web Links") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_app_url_dialog"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (hasCustomHttp) {
                            "Open your custom App URL, launch inside Android App, or share the installable APK:"
                        } else {
                            "Open directly inside the Android App, launch the standalone Browser Website, or share the installable App APK:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Working App Link:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(resolvedAppUrl, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text("App Deep Link:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(settings.appDeepLink, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            Text("Website Storefront:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(settings.websiteUrl, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                ShareAndExportUtils.copyToClipboard(context, "App Link", resolvedAppUrl)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_app_url_btn")
                        ) {
                            Text("Copy Link")
                        }
                        OutlinedButton(
                            onClick = {
                                showAppUrlDialog = false
                                if (hasCustomHttp) {
                                    ShareAndExportUtils.openExternalUrl(context, resolvedAppUrl)
                                } else {
                                    ShareAndExportUtils.openExternalUrl(context, settings.appDeepLink.ifBlank { DEFAULT_SHARED_APP_URL })
                                    onExploreCatalog()
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_app_url_btn")
                        ) {
                            Text("Open App")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                showAppUrlDialog = false
                                if (settings.websiteUrl.isCustomHostedHttpUrl()) {
                                    ShareAndExportUtils.openExternalUrl(context, settings.websiteUrl)
                                } else {
                                    onSwitchMode(AppMode.WEBSITE_VIEW)
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("open_web_store_btn")
                        ) {
                            Text("Open Website")
                        }
                        OutlinedButton(
                            onClick = {
                                ShareAndExportUtils.sharePlainText(
                                    context,
                                    "Share ${settings.storeName} App",
                                    "Open ${settings.storeName} App:\n$resolvedAppUrl\nWebsite: ${settings.websiteUrl}"
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("share_app_url_btn")
                        ) {
                            Text("Share Link")
                        }
                    }
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                ShareAndExportUtils.shareAppApkAsync(context, settings)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("share_app_apk_btn")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Installable App APK")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAppUrlDialog = false }) { Text("Close") } }
        )
    }

    if (showRateAppDialog) {
        RateAppDialog(
            currentRating = current.appRating,
            currentFeedback = current.appReviewText,
            storeName = settings.storeName,
            onSubmitRating = { stars, feedback -> viewModel.submitAppRating(stars, feedback) },
            onDismiss = { showRateAppDialog = false }
        )
    }

    if (showBankDialog) {
        var holder by remember { mutableStateOf(current.bankHolderName) }
        var accNo by remember { mutableStateOf(current.bankAccountNo) }
        var ifsc by remember { mutableStateOf(current.bankIfsc) }
        var bankName by remember { mutableStateOf(current.bankName) }
        var upi by remember { mutableStateOf(current.upiId) }
        AlertDialog(
            onDismissRequest = { showBankDialog = false },
            title = { Text("Bank Account & UPI") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = holder, onValueChange = { holder = it }, label = { Text("Account Holder Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = accNo, onValueChange = { accNo = it }, label = { Text("Account Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC Code") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID (Optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveBankDetails(holder, accNo, ifsc, bankName, upi)
                    showBankDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBankDialog = false }) { Text("Cancel") } }
        )
    }

    if (showWithdrawDialog) {
        val totalAvailable = current.walletBalance + current.commissionBalance
        var amt by remember(totalAvailable) { mutableStateOf(totalAvailable.toInt().toString()) }
        var inlineUpi by remember(current.upiId, current.bankAccountNo) {
            mutableStateOf(
                current.upiId.ifBlank {
                    if (current.bankAccountNo.isNotBlank()) "${current.bankName} • ${current.bankAccountNo}" else ""
                }
            )
        }
        AlertDialog(
            onDismissRequest = { showWithdrawDialog = false },
            title = { Text("Total Withdrawal (Bank / UPI)") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("withdraw_dialog_body"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Wallet: ₹${current.walletBalance.toInt()}  +  Commission: ₹${current.commissionBalance.toInt()}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Total Withdrawable: ₹${totalAvailable.toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    OutlinedTextField(
                        value = inlineUpi,
                        onValueChange = { inlineUpi = it },
                        label = { Text("UPI ID or Bank A/C for Payout") },
                        placeholder = { Text("e.g. name@upi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_upi_input")
                    )
                    OutlinedTextField(
                        value = amt,
                        onValueChange = { amt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Custom Amount (₹) — or tap Withdraw All") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val v = amt.toDoubleOrNull() ?: 0.0
                            viewModel.requestTotalWithdrawal(amount = v, inlinePayoutHandle = inlineUpi, context = context)
                            showWithdrawDialog = false
                        },
                        enabled = (amt.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_custom_btn")
                    ) {
                        Text("Withdraw ₹${amt.ifBlank { "0" }} Only")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.requestTotalWithdrawal(amount = null, inlinePayoutHandle = inlineUpi, context = context)
                        showWithdrawDialog = false
                    },
                    enabled = totalAvailable > 0.0,
                    modifier = Modifier.testTag("withdraw_total_all_btn")
                ) {
                    Text("Withdraw All (₹${totalAvailable.toInt()})")
                }
            },
            dismissButton = { TextButton(onClick = { showWithdrawDialog = false }) { Text("Cancel") } }
        )
    }

    if (showNotificationsDialog) {
        NotificationsCenterDialog(
            currentUser = current,
            campaigns = campaigns,
            orders = userOrders,
            onToggleNotifications = { enabled -> viewModel.setUserNotificationsEnabled(enabled) },
            onOpenOrders = onOpenOrders,
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentUser = current,
            onPickPicture = {
                avatarPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onSaveProfile = { name, phone, email, gender, langs, addr, city, state, country, pin, business, bio, dob ->
                viewModel.updateFullProfile(
                    name = name,
                    phone = phone,
                    email = email,
                    gender = gender,
                    languagesSpoken = langs,
                    address = addr,
                    city = city,
                    state = state,
                    country = country,
                    pincode = pin,
                    businessName = business,
                    bio = bio,
                    dob = dob
                )
            },
            onDeleteAccount = { viewModel.deleteCurrentAccount() },
            onDismiss = { showEditProfileDialog = false }
        )
    }

    if (showAddressesDialog) {
        SavedAddressesDialog(
            addresses = deliveryAddresses,
            currentUser = current,
            onSaveAddress = { viewModel.saveDeliveryAddress(it) },
            onSetDefault = { viewModel.setDefaultDeliveryAddress(it) },
            onDeleteAddress = { viewModel.deleteDeliveryAddress(it) },
            onDismiss = { showAddressesDialog = false }
        )
    }

    if (showSavedPaymentsDialog) {
        SavedPaymentMethodsDialog(
            methods = savedPaymentMethods,
            onSaveMethod = { viewModel.savePaymentMethod(it) },
            onSetDefault = { viewModel.setDefaultPaymentMethod(it) },
            onDeleteMethod = { viewModel.deletePaymentMethod(it) },
            onDismiss = { showSavedPaymentsDialog = false }
        )
    }

    if (showLiveSupportDialog) {
        LiveSupportChatDialog(
            messages = supportMessages,
            onSendMessage = { subj, msg -> viewModel.sendSupportMessage(subj, msg) },
            onDismiss = { showLiveSupportDialog = false }
        )
    }

    if (showLegalDialog) {
        LegalAndPoliciesDialog(
            settings = settings,
            onDismiss = { showLegalDialog = false }
        )
    }

    if (showLogoutConfirmDialog) {
        LogoutConfirmationDialog(
            phone = current.phone,
            onConfirmLogout = { viewModel.logout(context) },
            onDismiss = { showLogoutConfirmDialog = false }
        )
    }
}

@Composable
private fun AccountQuickTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 86.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private enum class ProfileRowPosition { SINGLE, TOP, MIDDLE, BOTTOM }

@Composable
private fun ProfileActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    badgeText: String? = null,
    badgeContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    position: ProfileRowPosition = ProfileRowPosition.SINGLE,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = when (position) {
        ProfileRowPosition.SINGLE -> RoundedCornerShape(16.dp)
        ProfileRowPosition.TOP -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        ProfileRowPosition.MIDDLE -> RoundedCornerShape(0.dp)
        ProfileRowPosition.BOTTOM -> RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            onClick = onClick,
            color = MaterialTheme.colorScheme.surface,
            shape = shape,
            shadowElevation = 1.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = iconTint)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = badgeContainerColor,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeContentColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (position == ProfileRowPosition.TOP || position == ProfileRowPosition.MIDDLE) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
