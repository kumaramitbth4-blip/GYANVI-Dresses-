package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

fun isCouponWithinDateWindow(coupon: CouponEntity, nowMillis: Long = System.currentTimeMillis()): Boolean {
    if (!coupon.isActive) return false
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    val todayStr = fmt.format(Date(nowMillis))
    val startOk = coupon.startDate.trim().let { s -> s.length != 10 || todayStr >= s }
    val endOk = coupon.validTo.trim().let { e -> e.length != 10 || todayStr <= e }
    return startOk && endOk
}

fun computeCollectionCouponDiscount(
    coupon: CouponEntity?,
    cartItems: List<CartItemEntity>,
    productsMap: Map<Long, ProductEntity>,
    fallbackSubtotal: Double
): Double {
    if (coupon == null || !isCouponWithinDateWindow(coupon)) return 0.0
    val scope = coupon.collectionName.trim()
    val eligibleSubtotal = if (scope.isBlank() || scope.equals("ALL", ignoreCase = true)) {
        fallbackSubtotal
    } else {
        cartItems.sumOf { ci ->
            val prod = productsMap[ci.productId]
            val matches = prod != null && (
                prod.collectionName.equals(scope, ignoreCase = true) ||
                    prod.categoryName.equals(scope, ignoreCase = true)
                )
            if (matches) {
                val unit = if (ci.unitPrice > 0.0) ci.unitPrice else prod!!.effectivePriceForSize(ci.selectedSizeName)
                unit * ci.quantity
            } else {
                0.0
            }
        }
    }
    if (eligibleSubtotal <= 0.0) return 0.0
    return if (coupon.discountType == "PERCENT") {
        eligibleSubtotal * (coupon.discountValue / 100.0)
    } else {
        minOf(coupon.discountValue, eligibleSubtotal)
    }
}

val TWELVE_TRACKING_STAGES = listOf(
    "Order Placed",
    "Confirmed by Seller",
    "Quality Check Passed",
    "Packed & Labelled",
    "Pickup Scheduled",
    "Picked Up by Courier",
    "Arrived at Origin Hub (Surat)",
    "In Transit to Destination",
    "Arrived at Local Hub",
    "Out for Delivery",
    "Delivery Attempt / OTP Verify",
    "Delivered"
)

data class ShippingEstimate(
    val courierName: String,
    val costInr: Double,
    val estimatedDays: Int,
    val codAvailable: Boolean,
    val summaryText: String
)

fun estimateShippingRate(
    pincode: String,
    courierName: String,
    weightGrams: Int,
    orderSubtotal: Double
): ShippingEstimate {
    val cleanPin = pincode.filter { it.isDigit() }.take(6)
    val baseZoneDays = when {
        cleanPin.startsWith("39") || cleanPin.startsWith("38") || cleanPin.startsWith("40") -> 2
        cleanPin.startsWith("11") || cleanPin.startsWith("56") || cleanPin.startsWith("70") -> 4
        else -> 5
    }
    val courierSpeedOffset = when {
        courierName.contains("BlueDart", ignoreCase = true) || courierName.contains("Blue Dart", ignoreCase = true) -> -1
        courierName.contains("India Post", ignoreCase = true) -> 2
        else -> 0
    }
    val days = (baseZoneDays + courierSpeedOffset).coerceIn(2, 8)
    val weightKgSteps = ((weightGrams.coerceAtLeast(250) + 499) / 500)
    val baseFee = when {
        orderSubtotal >= 1499.0 -> 0.0
        courierName.contains("BlueDart", ignoreCase = true) -> 60.0 + (weightKgSteps - 1) * 35.0
        courierName.contains("Delhivery", ignoreCase = true) -> 45.0 + (weightKgSteps - 1) * 28.0
        courierName.contains("India Post", ignoreCase = true) -> 35.0 + (weightKgSteps - 1) * 20.0
        else -> 40.0 + (weightKgSteps - 1) * 25.0
    }
    val codOk = cleanPin.length == 6
    val feeLabel = if (baseFee == 0.0) "FREE Shipping" else "₹${baseFee.toInt()}"
    return ShippingEstimate(
        courierName = courierName.ifBlank { "Shiprocket Express" },
        costInr = baseFee,
        estimatedDays = days,
        codAvailable = codOk,
        summaryText = "$feeLabel • Est. Delivery in $days-${days + 1} Days via ${courierName.ifBlank { "Shiprocket Express" }}"
    )
}

class GyanviRepository(
    private val dao: GyanviDao,
    private val db: GyanviDatabase? = null,
    private val firestoreSync: FirestoreSyncRepository? = null
) {
    private suspend fun ensurePopulated() {
        if (db != null) {
            SeedData.populate(db)
        } else {
            SeedData.populate(dao)
        }
    }

    private suspend inline fun syncIfSignedIn(crossinline block: suspend (FirestoreSyncRepository) -> Unit) {
        val sync = firestoreSync ?: return
        val hasUser = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
        if (hasUser) {
            runCatching { block(sync) }
        }
    }

    val users: Flow<List<UserEntity>> = dao.observeUsers()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val subcategories: Flow<List<SubcategoryEntity>> = dao.observeSubcategories()
    val collections: Flow<List<CollectionEntity>> = dao.observeCollections()
    val products: Flow<List<ProductEntity>> = dao.observeProducts()
    val banners: Flow<List<BannerEntity>> = dao.observeBanners()
    val coupons: Flow<List<CouponEntity>> = dao.observeCoupons()
    val allOrders: Flow<List<OrderEntity>> = dao.observeAllOrders()
    val reviews: Flow<List<ReviewEntity>> = dao.observeReviews()
    val leads: Flow<List<LeadEntity>> = dao.observeLeads()
    val couriers: Flow<List<CourierEntity>> = dao.observeCouriers()
    val suppliers: Flow<List<SupplierEntity>> = dao.observeSuppliers()
    val transactions: Flow<List<WalletTransactionEntity>> = dao.observeTransactions()
    val campaigns: Flow<List<CampaignNotificationEntity>> = dao.observeCampaigns()
    val campaignGroups: Flow<List<CampaignGroupEntity>> = dao.observeCampaignGroups()
    val allDeliveryAddresses: Flow<List<DeliveryAddressEntity>> = dao.observeAllDeliveryAddresses()
    val activityLogs: Flow<List<ActivityLogEntity>> = dao.observeActivityLogs()
    val storeSettings: Flow<StoreSettingsEntity> = dao.observeStoreSettings().map { it ?: StoreSettingsEntity() }
    val priceHistory: Flow<List<PriceHistoryEntity>> = dao.observePriceHistory()
    val sellerProfiles: Flow<List<SellerProfileEntity>> = dao.observeSellerProfiles()
    val expenseEntries: Flow<List<ExpenseEntryEntity>> = dao.observeExpenseEntries()
    val allSupportMessages: Flow<List<ChatMessageEntity>> = dao.observeAllSupportMessages()
    val allTrackingEvents: Flow<List<OrderTrackingEventEntity>> = dao.observeAllTrackingEvents()
    val allReturnTickets: Flow<List<ProductReturnTicketEntity>> = dao.observeAllReturnTickets()
    val allSellerReturnClaims: Flow<List<SellerReturnClaimEntity>> = dao.observeAllSellerReturnClaims()

    fun observeUser(userId: Long): Flow<UserEntity?> = dao.observeUserById(userId)
    fun observeCart(userId: Long): Flow<List<CartItemEntity>> = dao.observeCart(userId)
    fun observeUserOrders(userId: Long): Flow<List<OrderEntity>> = dao.observeUserOrders(userId)
    fun observeWishlist(userId: Long): Flow<List<WishlistEntity>> = dao.observeWishlist(userId)
    fun observeSharedProducts(userId: Long): Flow<List<SharedProductEntity>> = dao.observeSharedProducts(userId)
    fun observeFollowedShops(userId: Long): Flow<List<FollowedShopEntity>> = dao.observeFollowedShops(userId)
    fun observeRefundRequests(userId: Long): Flow<List<RefundRequestEntity>> = dao.observeRefundRequests(userId)
    fun observeViewedProducts(userId: Long): Flow<List<ViewedProductEntity>> = dao.observeViewedProducts(userId)
    fun observeInviteContacts(userId: Long): Flow<List<InviteContactEntity>> = dao.observeInviteContacts(userId)
    fun observeDeliveryAddresses(userId: Long): Flow<List<DeliveryAddressEntity>> = dao.observeDeliveryAddresses(userId)
    fun observeSavedPaymentMethods(userId: Long): Flow<List<SavedPaymentMethodEntity>> = dao.observeSavedPaymentMethods(userId)
    fun observeSellerForUser(userId: Long): Flow<SellerProfileEntity?> = dao.observeSellerForUser(userId)
    fun observeSupportMessages(userId: Long): Flow<List<ChatMessageEntity>> = dao.observeSupportMessages(userId)
    fun observeTrackingEventsForOrder(orderId: Long): Flow<List<OrderTrackingEventEntity>> = dao.observeTrackingEventsForOrder(orderId)
    fun observeUserReturnTickets(userId: Long): Flow<List<ProductReturnTicketEntity>> = dao.observeReturnTicketsForUser(userId)

    suspend fun ensureCustomerShopsSeeded(userId: Long) {
        if (dao.getFollowedShopsCount(userId) == 0) {
            dao.insertFollowedShops(SeedData.defaultBoutiqueShops(userId))
        }
    }

    suspend fun ensureInviteContactsSeeded(userId: Long) {
        if (dao.getInviteContactsCount(userId) == 0) {
            dao.insertInviteContacts(SeedData.defaultInviteContacts(userId))
        }
    }

    suspend fun loginOrSyncGoogleUser(firebaseUid: String, name: String, email: String): UserEntity {
        ensurePopulated()
        val cleanEmail = email.trim().ifBlank { "google_${firebaseUid.take(8)}@gyanvidresses.shop" }
        val isBootstrapAdmin = cleanEmail.equals("amitkumarpatwa477@gmail.com", ignoreCase = true)
        val existing = dao.findUserByLogin(cleanEmail)
        val saved = if (existing != null) {
            val updated = existing.copy(
                name = name.trim().ifBlank { existing.name },
                firebaseUid = firebaseUid,
                role = if (isBootstrapAdmin) "ADMIN" else existing.role
            )
            dao.updateUser(updated)
            updated
        } else {
            val newUser = UserEntity(
                name = name.trim().ifBlank { "Gyanvi Buyer" },
                phone = "98${Random.nextInt(10000000, 99999999)}",
                email = cleanEmail,
                password = "",
                role = if (isBootstrapAdmin) "ADMIN" else "CUSTOMER",
                walletBalance = 500.0,
                commissionBalance = 0.0,
                referralCode = "GYN${Random.nextInt(100, 999)}",
                firebaseUid = firebaseUid
            )
            val id = dao.insertUser(newUser)
            val created = dao.getUserById(id) ?: newUser.copy(id = id)
            dao.insertTransaction(
                WalletTransactionEntity(
                    userId = created.id,
                    userName = created.name,
                    type = "CREDIT",
                    amount = 500.0,
                    note = "Welcome Joining Bonus (Google Sign-In)"
                )
            )
            dao.insertActivityLog(
                ActivityLogEntity(
                    title = "Google Account Linked",
                    detail = "${created.name} ($cleanEmail)",
                    category = "AUTH"
                )
            )
            created
        }
        syncIfSignedIn { it.upsertUserProfile(saved) }
        return saved
    }

    suspend fun loginOrRegister(
        name: String,
        phoneOrEmail: String,
        password: String,
        isSignUp: Boolean,
        role: String = "CUSTOMER"
    ): Result<UserEntity> {
        ensurePopulated()
        val cleanInput = phoneOrEmail.trim()
        val existing = dao.findUserByLogin(cleanInput)
        if (!isSignUp) {
            return if (existing != null && (existing.password == password || password == "demo")) {
                Result.success(existing)
            } else if (existing == null) {
                Result.failure(IllegalArgumentException("Account not found. Please Sign Up."))
            } else {
                Result.failure(IllegalArgumentException("Incorrect password."))
            }
        } else {
            if (existing != null) {
                return Result.failure(IllegalArgumentException("Account already exists. Please Login."))
            }
            val isPhone = cleanInput.all { it.isDigit() || it == '+' }
            val newUser = UserEntity(
                name = name.ifBlank { "Gyanvi Shopper" },
                phone = if (isPhone) cleanInput else "98${Random.nextInt(10000000, 99999999)}",
                email = if (!isPhone) cleanInput else "${name.lowercase().replace(" ", "")}@gyanvidresses.shop",
                password = password.ifBlank { "123456" },
                role = role,
                walletBalance = 500.0,
                commissionBalance = 0.0,
                referralCode = "GYN${Random.nextInt(100, 999)}"
            )
            val id = dao.insertUser(newUser)
            val saved = dao.getUserById(id) ?: newUser.copy(id = id)
            dao.insertTransaction(
                WalletTransactionEntity(
                    userId = saved.id,
                    userName = saved.name,
                    type = "CREDIT",
                    amount = 500.0,
                    note = "Welcome Joining Bonus"
                )
            )
            dao.insertActivityLog(ActivityLogEntity(title = "New Customer Registered", detail = "${saved.name} joined Gyanvi Dresses", category = "USER"))
            return Result.success(saved)
        }
    }

    suspend fun getQuickUserByRole(role: String): UserEntity? {
        ensurePopulated()
        val target = if (role == "ADMIN") "admin@gyanvidresses.shop" else "ananya@gyanvidresses.shop"
        return dao.findUserByLogin(target)
    }

    suspend fun consumeOneSmsCredit(): StoreSettingsEntity {
        ensurePopulated()
        val current = dao.getStoreSettings() ?: StoreSettingsEntity()
        val updated = if (current.smsServiceOn && current.smsBalance > 0) {
            current.copy(smsBalance = current.smsBalance - 1)
        } else current
        dao.saveStoreSettings(updated)
        return updated
    }

    suspend fun loginOrRegisterWithPhoneOtp(phone: String, name: String): UserEntity {
        ensurePopulated()
        val normalized = phone.filter { it.isDigit() }.takeLast(10)
        val existing = dao.findUserByLogin(normalized) ?: dao.findUserByLogin(phone.trim())
        if (existing != null) {
            dao.insertActivityLog(
                ActivityLogEntity(
                    title = "Mobile OTP Login",
                    detail = "${existing.name} ($normalized) logged in via OTP",
                    category = "AUTH"
                )
            )
            return existing
        }
        val cleanName = name.trim().ifBlank { "Gyanvi Shopper" }
        val newUser = UserEntity(
            name = cleanName,
            phone = normalized,
            email = "user$normalized@gyanvidresses.shop",
            password = Random.nextInt(100000, 999999).toString(),
            role = "CUSTOMER",
            walletBalance = 500.0,
            commissionBalance = 0.0,
            referralCode = "GYN${Random.nextInt(100, 999)}"
        )
        val id = dao.insertUser(newUser)
        val saved = dao.getUserById(id) ?: newUser.copy(id = id)
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = saved.id,
                userName = saved.name,
                type = "CREDIT",
                amount = 500.0,
                note = "Welcome Joining Bonus (OTP Signup)"
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "New OTP Customer Registered",
                detail = "${saved.name} ($normalized) joined Gyanvi Dresses",
                category = "USER"
            )
        )
        return saved
    }

    suspend fun addToCart(
        userId: Long,
        product: ProductEntity,
        sizeName: String,
        sizeNumber: String,
        colour: String,
        quantity: Int,
        note: String,
        mediaUri: String,
        youtubeBucketLink: String
    ) {
        dao.insertCartItem(
            CartItemEntity(
                userId = userId,
                productId = product.id,
                selectedSizeName = sizeName,
                selectedSizeNumber = sizeNumber,
                selectedColour = colour,
                quantity = quantity.coerceAtLeast(1),
                customerNote = note,
                attachedMediaUri = mediaUri,
                youtubeBucketLink = youtubeBucketLink,
                unitPrice = product.effectivePriceForSize(sizeName)
            )
        )
    }

    suspend fun updateCartItem(item: CartItemEntity) = dao.updateCartItem(item)
    suspend fun deleteCartItem(item: CartItemEntity) = dao.deleteCartItem(item)

    suspend fun placeOrder(
        user: UserEntity,
        cartItems: List<CartItemEntity>,
        productsMap: Map<Long, ProductEntity>,
        customerName: String,
        customerPhone: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        paymentMode: String, // COD, PREPAID, WALLET
        coupon: CouponEntity?,
        settings: StoreSettingsEntity,
        clearCartAfterOrder: Boolean = true
    ): Result<OrderEntity> {
        if (cartItems.isEmpty()) return Result.failure(IllegalStateException("Cart is empty"))
        if (paymentMode == "COD" && !settings.codAllowed) {
            return Result.failure(IllegalStateException("Cash on Delivery is currently disabled by Admin"))
        }

        var subtotal = 0.0
        var totalQty = 0
        var shippingCharge = 0.0
        val summaryParts = mutableListOf<String>()
        var combinedNotes = ""
        var attachedMedia = ""
        var bucketVideo = ""

        for (ci in cartItems) {
            val prod = productsMap[ci.productId] ?: continue
            if (paymentMode == "COD" && !prod.codEligible) {
                return Result.failure(IllegalStateException("${prod.name} is not eligible for COD"))
            }
            val linePrice = if (ci.unitPrice > 0.0) ci.unitPrice else prod.effectivePriceForSize(ci.selectedSizeName)
            subtotal += linePrice * ci.quantity
            totalQty += ci.quantity
            shippingCharge += prod.shippingPrice
            summaryParts += "${prod.name} (${ci.selectedSizeName}/${ci.selectedSizeNumber}, ${ci.selectedColour}) x${ci.quantity}"
            if (ci.customerNote.isNotBlank()) combinedNotes += "${ci.customerNote}; "
            if (ci.attachedMediaUri.isNotBlank() && attachedMedia.isBlank()) attachedMedia = ci.attachedMediaUri
            if (ci.youtubeBucketLink.isNotBlank() && bucketVideo.isBlank()) bucketVideo = ci.youtubeBucketLink
        }

        val couponDiscount = computeCollectionCouponDiscount(coupon, cartItems, productsMap, subtotal)

        val afterCoupon = max(0.0, subtotal - couponDiscount)
        val prepaidDiscount = if (paymentMode == "PREPAID") {
            if (settings.prepaidDiscountType == "PERCENT") afterCoupon * (settings.prepaidDiscountValue / 100.0)
            else settings.prepaidDiscountValue
        } else 0.0

        val totalPayable = max(0.0, afterCoupon - prepaidDiscount + shippingCharge)
        val avgGstRate = cartItems.mapNotNull { productsMap[it.productId]?.gstPercent }.average().takeIf { !it.isNaN() } ?: 5.0
        val gstAmount = ((totalPayable * avgGstRate / (100.0 + avgGstRate)) * 100.0).roundToInt() / 100.0
        val firstSellerId = cartItems.firstNotNullOfOrNull { productsMap[it.productId]?.sellerId } ?: 1L
        val deliveryOtp = Random.nextInt(1000, 9999).toString()

        val codAdvance = if (paymentMode == "COD") {
            if (settings.codAdvanceType == "PERCENT") totalPayable * (settings.codAdvanceValue / 100.0)
            else settings.codAdvanceValue
        } else 0.0

        if (paymentMode == "WALLET") {
            if (user.walletBalance < totalPayable) {
                return Result.failure(IllegalStateException("Insufficient Wallet Balance (₹${user.walletBalance.toInt()}). Please use Prepaid/COD or ask Admin to credit wallet."))
            }
            dao.updateUser(user.copy(walletBalance = user.walletBalance - totalPayable))
            dao.insertTransaction(
                WalletTransactionEntity(
                    userId = user.id,
                    userName = user.name,
                    type = "ORDER_PAY",
                    amount = totalPayable,
                    note = "Order payment via Wallet"
                )
            )
        }

        val orderCode = "GYN-${Random.nextInt(2000, 9999)}"
        val awb = "AWB${Random.nextInt(100000, 999999)}IN"
        val courier = settings.defaultCourierName.ifBlank { "Shiprocket Express" }
        val qrPayload = "GYANVI|ORDER:$orderCode|AWB:$awb|NAME:$customerName|PH:$customerPhone|ADDR:$address, $city, $state, $country - $pincode|PRICE:${String.format(Locale.US, "%.2f", totalPayable)}|COURIER:$courier"

        val order = OrderEntity(
            orderCode = orderCode,
            userId = user.id,
            customerName = customerName,
            customerPhone = customerPhone,
            address = address,
            city = city,
            state = state,
            country = country,
            pincode = pincode,
            itemsSummary = summaryParts.joinToString(" • "),
            totalQty = totalQty,
            subtotal = subtotal,
            discountAmount = couponDiscount,
            couponCode = coupon?.code ?: "",
            prepaidDiscount = prepaidDiscount,
            shippingCharge = shippingCharge,
            codAdvancePaid = codAdvance,
            totalPayable = totalPayable,
            paymentMode = paymentMode,
            orderStatus = "PENDING",
            courierName = courier,
            awbNumber = awb,
            qrPayload = qrPayload,
            customerNote = combinedNotes.trim(),
            attachedMediaUri = attachedMedia,
            youtubeVideoLink = bucketVideo,
            trackingStage12 = 1,
            gstAmount = gstAmount,
            sellerId = firstSellerId,
            deliveryOtp = deliveryOtp,
            liveLat = 21.1702,
            liveLng = 72.8311
        )

        val orderId = dao.insertOrder(order)
        val savedOrder = order.copy(id = orderId)

        dao.insertTrackingEvent(
            OrderTrackingEventEntity(
                orderId = orderId,
                stageNumber = 1,
                stageTitle = TWELVE_TRACKING_STAGES.first(),
                locationText = "Order confirmed • Ring Road Hub, Surat",
                lat = 21.1702,
                lng = 72.8311
            )
        )

        // Update product stats & stock
        for (ci in cartItems) {
            val prod = productsMap[ci.productId] ?: continue
            val newStock = (prod.stockQty - ci.quantity).coerceAtLeast(0)
            val newStatus = if (newStock == 0) "OUT_OF_STOCK" else prod.status
            dao.updateProduct(
                prod.copy(
                    stockQty = newStock,
                    status = newStatus,
                    ordersCount = prod.ordersCount + ci.quantity,
                    revenueTotal = prod.revenueTotal + (prod.price * ci.quantity)
                )
            )
        }

        // Award share/referral commission if user has shares
        val commissionEarned = (totalPayable * (settings.commissionPercent / 100.0)).coerceAtMost(250.0)
        val freshUser = dao.getUserById(user.id) ?: user
        dao.updateUser(
            freshUser.copy(
                commissionBalance = freshUser.commissionBalance + commissionEarned,
                primaryAddress = address,
                city = city,
                state = state,
                country = country,
                pincode = pincode
            )
        )
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                userName = user.name,
                type = "COMMISSION",
                amount = commissionEarned,
                note = "Cashback & Commission on $orderCode"
            )
        )

        if (clearCartAfterOrder) {
            dao.clearCart(user.id)
        }
        dao.insertActivityLog(ActivityLogEntity(title = "Order Placed #$orderCode", detail = "$customerName • $paymentMode • ₹${totalPayable.toInt()} (OTP $deliveryOtp)", category = "ORDER"))
        syncIfSignedIn { it.syncOrder(savedOrder) }
        return Result.success(savedOrder)
    }

    suspend fun incrementShareCount(userId: Long, productName: String, product: ProductEntity? = null, channel: String = "WhatsApp") {
        val user = dao.getUserById(userId) ?: return
        val newCount = user.shareCount + 1
        dao.updateUser(user.copy(shareCount = newCount, commissionBalance = user.commissionBalance + 5.0))
        if (product != null) {
            dao.insertSharedProduct(
                SharedProductEntity(
                    userId = userId,
                    productId = product.id,
                    productName = product.name,
                    productImageUri = product.imageUri,
                    productPrice = product.price,
                    channel = channel
                )
            )
        }
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = userId,
                userName = user.name,
                type = "COMMISSION",
                amount = 5.0,
                note = "WhatsApp Share Bonus: $productName"
            )
        )
        dao.insertActivityLog(ActivityLogEntity(title = "Product Shared", detail = "${user.name} shared $productName (Total shares: $newCount)", category = "SHARE"))
    }

    suspend fun recordBatchProductShare(userId: Long, products: List<ProductEntity>, channel: String = "WhatsApp") {
        if (products.isEmpty()) return
        val user = dao.getUserById(userId) ?: return
        val bonusTotal = products.size * 5.0
        products.forEach { prod ->
            dao.insertSharedProduct(
                SharedProductEntity(
                    userId = userId,
                    productId = prod.id,
                    productName = prod.name,
                    productImageUri = prod.imageUri,
                    productPrice = prod.price,
                    channel = channel
                )
            )
        }
        dao.updateUser(
            user.copy(
                shareCount = user.shareCount + products.size,
                commissionBalance = user.commissionBalance + bonusTotal
            )
        )
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = userId,
                userName = user.name,
                type = "COMMISSION",
                amount = bonusTotal,
                note = "Batch Share Bonus (${products.size} dresses via $channel)"
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Batch Shared ${products.size} Dresses",
                detail = "${user.name} shared ${products.size} styles (+₹${bonusTotal.toInt()} bonus)",
                category = "SHARE"
            )
        )
    }

    suspend fun toggleWishlist(userId: Long, product: ProductEntity): Boolean {
        val existing = dao.findWishlistItem(userId, product.id)
        return if (existing != null) {
            dao.deleteWishlist(existing)
            dao.insertActivityLog(ActivityLogEntity(title = "Removed from Wishlist", detail = product.name, category = "WISHLIST"))
            false
        } else {
            dao.insertWishlist(WishlistEntity(userId = userId, productId = product.id))
            dao.insertActivityLog(ActivityLogEntity(title = "Added to Wishlist", detail = product.name, category = "WISHLIST"))
            true
        }
    }

    suspend fun toggleFollowShop(shop: FollowedShopEntity): Boolean {
        val nextFollowing = !shop.isFollowing
        val nextCount = if (nextFollowing) shop.followersCount + 1 else (shop.followersCount - 1).coerceAtLeast(0)
        dao.updateFollowedShop(
            shop.copy(
                isFollowing = nextFollowing,
                followersCount = nextCount,
                followedAt = System.currentTimeMillis()
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = if (nextFollowing) "Followed ${shop.shopName}" else "Unfollowed ${shop.shopName}",
                detail = shop.city,
                category = "SHOP"
            )
        )
        return nextFollowing
    }

    suspend fun updateUserAvatar(userId: Long, avatarUri: String) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(user.copy(avatarUri = avatarUri))
    }

    suspend fun updateUserLanguage(userId: Long, language: String) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(user.copy(preferredLanguage = language))
        dao.insertActivityLog(ActivityLogEntity(title = "Language Changed", detail = "${user.name} selected $language", category = "SETTINGS"))
    }

    suspend fun updateNotificationPreference(userId: Long, enabled: Boolean) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(user.copy(notificationsEnabled = enabled))
    }

    suspend fun redeemReferralCode(userId: Long, rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase()
        if (code.length < 4) return Result.failure(IllegalArgumentException("Enter a valid referral code"))
        val user = dao.getUserById(userId) ?: return Result.failure(IllegalStateException("User not found"))
        if (user.referredByCode.isNotBlank()) {
            return Result.failure(IllegalStateException("Referral bonus already redeemed (${user.referredByCode})"))
        }
        if (code == user.referralCode.uppercase()) {
            return Result.failure(IllegalArgumentException("You cannot apply your own referral code"))
        }
        val bonus = 100.0
        dao.updateUser(
            user.copy(
                walletBalance = user.walletBalance + bonus,
                referredByCode = code
            )
        )
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                userName = user.name,
                type = "CREDIT",
                amount = bonus,
                note = "Refer & Earn Bonus ($code)"
            )
        )
        dao.insertActivityLog(ActivityLogEntity(title = "Referral Code Redeemed", detail = "${user.name} redeemed $code (+₹100)", category = "REFERRAL"))
        return Result.success("₹100 Gyanvi Balance credited for code $code!")
    }

    suspend fun addWalletMoney(userId: Long, amount: Double, method: String): Result<String> {
        if (amount < 50.0) return Result.failure(IllegalArgumentException("Minimum add amount is ₹50"))
        val user = dao.getUserById(userId) ?: return Result.failure(IllegalStateException("User not found"))
        dao.updateUser(user.copy(walletBalance = user.walletBalance + amount))
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                userName = user.name,
                type = "CREDIT",
                amount = amount,
                note = "Wallet Top-up via $method"
            )
        )
        dao.insertActivityLog(ActivityLogEntity(title = "Wallet Top-up", detail = "${user.name} added ₹${amount.toInt()} via $method", category = "WALLET"))
        return Result.success("₹${amount.toInt()} added to Gyanvi Balance!")
    }

    suspend fun requestOrderRefund(user: UserEntity, order: OrderEntity, reason: String): Result<String> {
        val cleanReason = reason.trim().ifBlank { "Customer return / cancellation request" }
        val existing = dao.findRefundForOrder(order.id)
        if (existing != null) {
            return Result.failure(IllegalStateException("Refund already ${existing.status} for ${order.orderCode}"))
        }
        val refundableAmount = when (order.paymentMode) {
            "PREPAID", "WALLET" -> order.totalPayable
            "COD" -> order.codAdvancePaid
            else -> 0.0
        }
        val status = if (refundableAmount > 0.0) "CREDITED_TO_WALLET" else "CANCELLED"
        dao.insertRefundRequest(
            RefundRequestEntity(
                userId = user.id,
                orderId = order.id,
                orderCode = order.orderCode,
                amount = refundableAmount,
                reason = cleanReason,
                status = status
            )
        )
        dao.updateOrder(
            order.copy(
                orderStatus = "REJECTED",
                updatedAt = System.currentTimeMillis()
            )
        )
        if (refundableAmount > 0.0) {
            val freshUser = dao.getUserById(user.id) ?: user
            dao.updateUser(freshUser.copy(walletBalance = freshUser.walletBalance + refundableAmount))
            dao.insertTransaction(
                WalletTransactionEntity(
                    userId = user.id,
                    userName = user.name,
                    type = "CREDIT",
                    amount = refundableAmount,
                    note = "Instant Refund for ${order.orderCode}"
                )
            )
        }
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Refund Processed ${order.orderCode}",
                detail = if (refundableAmount > 0.0) "₹${refundableAmount.toInt()} refunded to Gyanvi Balance ($cleanReason)" else "Order cancelled ($cleanReason)",
                category = "REFUND"
            )
        )
        return Result.success(
            if (refundableAmount > 0.0) "₹${refundableAmount.toInt()} refunded to your Gyanvi Balance!"
            else "Order ${order.orderCode} return/cancellation confirmed."
        )
    }

    suspend fun submitAppRating(userId: Long, rating: Int, reviewText: String) {
        val user = dao.getUserById(userId) ?: return
        val clamped = rating.coerceIn(1, 5)
        dao.updateUser(user.copy(appRating = clamped, appReviewText = reviewText.trim()))
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "App Rated $clamped★",
                detail = "${user.name}: ${reviewText.trim().ifBlank { "Rated Gyanvi Dresses" }}",
                category = "RATING"
            )
        )
    }

    suspend fun registerSupplierHub(name: String, phone: String, city: String, gst: String, notes: String) {
        dao.insertSupplier(
            SupplierEntity(
                name = name.trim(),
                phone = phone.trim(),
                city = city.trim(),
                gstNumber = gst.trim(),
                notes = notes.trim()
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Supplier Hub Registration",
                detail = "${name.trim()} ($city) joined Gyanvi Supplier Hub",
                category = "SUPPLIER"
            )
        )
    }

    suspend fun saveBankDetails(userId: Long, holder: String, accNo: String, ifsc: String, bankName: String, upi: String) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(
            user.copy(
                bankHolderName = holder,
                bankAccountNo = accNo,
                bankIfsc = ifsc,
                bankName = bankName,
                upiId = upi
            )
        )
    }

    suspend fun requestWithdrawal(userId: Long, amount: Double, minLimit: Double): Result<String> {
        val user = dao.getUserById(userId) ?: return Result.failure(IllegalStateException("User not found"))
        if (amount < minLimit) return Result.failure(IllegalArgumentException("Minimum withdrawal limit is ₹${minLimit.toInt()}"))
        if (amount > user.commissionBalance) return Result.failure(IllegalArgumentException("Insufficient commission balance"))
        if (user.bankAccountNo.isBlank() && user.upiId.isBlank()) return Result.failure(IllegalArgumentException("Please add Bank Account or UPI first"))

        dao.updateUser(user.copy(commissionBalance = user.commissionBalance - amount))
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = user.id,
                userName = user.name,
                type = "WITHDRAWAL",
                amount = amount,
                note = "Payout to ${user.bankName.ifBlank { user.upiId }}",
                status = "PENDING"
            )
        )
        dao.insertActivityLog(ActivityLogEntity(title = "Withdrawal Requested", detail = "${user.name} requested ₹${amount.toInt()}", category = "FINANCE"))
        return Result.success("Withdrawal of ₹${amount.toInt()} submitted!")
    }

    suspend fun requestTotalWithdrawal(
        userId: Long,
        requestedAmount: Double? = null,
        inlinePayoutHandle: String = ""
    ): Result<String> {
        val user = dao.getUserById(userId) ?: return Result.failure(IllegalStateException("User not found"))
        val trimmedHandle = inlinePayoutHandle.trim()
        val effectiveUser = if (user.bankAccountNo.isBlank() && user.upiId.isBlank() && trimmedHandle.isNotBlank()) {
            val saved = if (trimmedHandle.contains("@")) user.copy(upiId = trimmedHandle)
            else user.copy(bankAccountNo = trimmedHandle)
            dao.updateUser(saved)
            saved
        } else {
            user
        }
        if (effectiveUser.bankAccountNo.isBlank() && effectiveUser.upiId.isBlank()) {
            return Result.failure(IllegalArgumentException("Please add Bank Account or UPI ID first"))
        }
        val totalAvailable = effectiveUser.walletBalance + effectiveUser.commissionBalance
        if (totalAvailable <= 0.0) {
            return Result.failure(IllegalArgumentException("No balance available to withdraw"))
        }
        val amountToWithdraw = (requestedAmount ?: totalAvailable).coerceAtMost(totalAvailable)
        if (amountToWithdraw <= 0.0) {
            return Result.failure(IllegalArgumentException("Enter a valid withdrawal amount"))
        }
        val fromCommission = minOf(effectiveUser.commissionBalance, amountToWithdraw)
        val fromWallet = (amountToWithdraw - fromCommission).coerceAtLeast(0.0)
        val updated = effectiveUser.copy(
            commissionBalance = (effectiveUser.commissionBalance - fromCommission).coerceAtLeast(0.0),
            walletBalance = (effectiveUser.walletBalance - fromWallet).coerceAtLeast(0.0)
        )
        dao.updateUser(updated)
        val payoutTarget = effectiveUser.upiId.ifBlank { effectiveUser.bankName.ifBlank { "Bank ****${effectiveUser.bankAccountNo.takeLast(4)}" } }
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = effectiveUser.id,
                userName = effectiveUser.name,
                type = "WITHDRAWAL",
                amount = amountToWithdraw,
                note = "Total Payout to $payoutTarget",
                status = "PENDING"
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Total Withdrawal Requested",
                detail = "${effectiveUser.name} withdrew ₹${amountToWithdraw.toInt()} to $payoutTarget",
                category = "FINANCE"
            )
        )
        syncIfSignedIn { it.upsertUserProfile(updated) }
        return Result.success("₹${amountToWithdraw.toInt()} total payout submitted to $payoutTarget!")
    }

    suspend fun adminCreditWallet(userId: Long, amount: Double, note: String) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(user.copy(walletBalance = user.walletBalance + amount))
        dao.insertTransaction(
            WalletTransactionEntity(
                userId = userId,
                userName = user.name,
                type = "CREDIT",
                amount = amount,
                note = note.ifBlank { "Admin Wallet Credit" }
            )
        )
        dao.insertActivityLog(ActivityLogEntity(title = "Admin Credited Wallet", detail = "₹${amount.toInt()} added to ${user.name}", category = "WALLET"))
    }

    suspend fun updateUserCustomCollection(userId: Long, note: String) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(user.copy(customCollectionsNote = note))
    }

    suspend fun updateUserProfile(
        userId: Long,
        name: String,
        email: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String
    ) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(
            user.copy(
                name = name.trim().ifBlank { user.name },
                email = email.trim().ifBlank { user.email },
                primaryAddress = address.trim(),
                city = city.trim(),
                state = state.trim(),
                country = country.trim(),
                pincode = pincode.trim()
            )
        )
    }

    suspend fun updateFullProfile(
        userId: Long,
        name: String,
        phone: String,
        email: String,
        gender: String,
        languagesSpoken: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        businessName: String,
        bio: String,
        dob: String = ""
    ) {
        val user = dao.getUserById(userId) ?: return
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10).ifBlank { user.phone }
        val updated = user.copy(
            name = name.trim().ifBlank { user.name },
            phone = cleanPhone,
            email = email.trim().ifBlank { user.email },
            gender = gender.trim().ifBlank { user.gender },
            languagesSpoken = languagesSpoken.trim().ifBlank { user.languagesSpoken },
            primaryAddress = address.trim(),
            city = city.trim(),
            state = state.trim(),
            country = country.trim().ifBlank { "India" },
            pincode = pincode.trim(),
            businessName = businessName.trim(),
            bio = bio.trim(),
            dob = dob.trim().ifBlank { user.dob }
        )
        dao.updateUser(updated)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Profile Updated",
                detail = "${updated.name} updated profile details",
                category = "USER"
            )
        )
        syncIfSignedIn { it.upsertUserProfile(updated) }
    }

    suspend fun updateDeliveryLocation(userId: Long, city: String, pincode: String) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(
            user.copy(
                city = city.trim().ifBlank { user.city },
                pincode = pincode.trim().ifBlank { user.pincode }
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Delivery Pincode Updated",
                detail = "${city.trim()} - ${pincode.trim()}",
                category = "LOCATION"
            )
        )
    }

    suspend fun updateIncludeTextAsImage(userId: Long, enabled: Boolean) {
        val user = dao.getUserById(userId) ?: return
        dao.updateUser(user.copy(includeTextAsImage = enabled))
    }

    suspend fun deleteUserAccount(userId: Long) {
        val user = dao.getUserById(userId)
        dao.clearCart(userId)
        dao.deleteWishlistsByUser(userId)
        dao.deleteSharedProductsByUser(userId)
        dao.deleteViewedProductsByUser(userId)
        dao.deleteFollowedShopsByUser(userId)
        dao.deleteInviteContactsByUser(userId)
        dao.deleteRefundRequestsByUser(userId)
        dao.deleteReturnTicketsByUser(userId)
        dao.deleteSellerReturnClaimsByUser(userId)
        dao.deleteUserById(userId)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Account Deleted",
                detail = "${user?.name ?: "User"} deleted account data",
                category = "USER"
            )
        )
    }

    suspend fun recordProductView(userId: Long, product: ProductEntity) {
        val existing = dao.findViewedProduct(userId, product.id)
        val now = System.currentTimeMillis()
        if (existing != null) {
            dao.updateViewedProduct(
                existing.copy(
                    productName = product.name,
                    productImageUri = product.imageUri,
                    productPrice = product.price,
                    viewedAt = now
                )
            )
        } else {
            dao.insertViewedProduct(
                ViewedProductEntity(
                    userId = userId,
                    productId = product.id,
                    productName = product.name,
                    productImageUri = product.imageUri,
                    productPrice = product.price,
                    viewedAt = now
                )
            )
        }
    }

    suspend fun sendInviteToContact(userId: Long, contact: InviteContactEntity): Boolean {
        val user = dao.getUserById(userId) ?: return false
        val now = System.currentTimeMillis()
        val alreadyInvited = contact.invited
        dao.updateInviteContact(contact.copy(invited = true, invitedAt = now))
        if (!alreadyInvited) {
            val nextInvites = user.referralInvitesSent + 1
            val milestoneBonus = if (nextInvites <= 4) 119.0 else 0.0
            dao.updateUser(
                user.copy(
                    referralInvitesSent = nextInvites,
                    shareCount = user.shareCount + 1,
                    commissionBalance = user.commissionBalance + milestoneBonus
                )
            )
            if (milestoneBonus > 0) {
                dao.insertTransaction(
                    WalletTransactionEntity(
                        userId = userId,
                        userName = user.name,
                        type = "COMMISSION",
                        amount = milestoneBonus,
                        note = "Invite #$nextInvites Reward (${contact.contactName})"
                    )
                )
            }
            dao.insertActivityLog(
                ActivityLogEntity(
                    title = "Friend Invited",
                    detail = "${user.name} invited ${contact.contactName} (+₹${milestoneBonus.toInt()} milestone)",
                    category = "REFERRAL"
                )
            )
        }
        return !alreadyInvited
    }

    suspend fun addInviteContact(userId: Long, name: String, phone: String): Long {
        val cleanName = name.trim().ifBlank { "Friend" }
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        return dao.insertInviteContact(
            InviteContactEntity(
                userId = userId,
                contactName = cleanName,
                phoneNumber = cleanPhone.ifBlank { "9800000000" }
            )
        )
    }

    // Order Admin actions
    suspend fun updateOrderStatus(order: OrderEntity, newStatus: String, courierName: String = order.courierName, awbNumber: String = order.awbNumber) {
        val finalAwb = awbNumber.ifBlank { if (order.awbNumber.startsWith("PENDING")) "SR${Random.nextInt(100000, 999999)}IN" else order.awbNumber }
        val payload = "GYANVI|ORDER:${order.orderCode}|AWB:$finalAwb|NAME:${order.customerName}|PH:${order.customerPhone}|ADDR:${order.address}, ${order.city}, ${order.state}, ${order.country}|PRICE:${order.totalPayable}|COURIER:$courierName"
        val stage12 = when (newStatus) {
            "PENDING" -> 1
            "ACCEPTED" -> max(order.trackingStage12, 2)
            "PROCESSING", "HOLD" -> max(order.trackingStage12, 3)
            "READY_TO_SHIP" -> max(order.trackingStage12, 4)
            "TRANSIT" -> max(order.trackingStage12, 8)
            "DELIVERED", "RETURN_REQUESTED", "EXCHANGE_REQUESTED", "QUALITY_CHECK", "RETURNED", "RTO", "REFUNDED" -> 12
            else -> order.trackingStage12
        }
        dao.updateOrder(
            order.copy(
                orderStatus = newStatus,
                courierName = courierName,
                awbNumber = finalAwb,
                qrPayload = payload,
                trackingStage12 = stage12,
                updatedAt = System.currentTimeMillis()
            )
        )
        dao.insertTrackingEvent(
            OrderTrackingEventEntity(
                orderId = order.id,
                stageNumber = stage12,
                stageTitle = newStatus.replace("_", " "),
                locationText = "${order.city} Hub ($courierName)",
                lat = order.liveLat,
                lng = order.liveLng
            )
        )
        dao.insertActivityLog(ActivityLogEntity(title = "Order ${order.orderCode} -> $newStatus", detail = "Courier: $courierName | AWB: $finalAwb", category = "ORDER"))
    }

    suspend fun submitOrderReturnOrExchange(
        order: OrderEntity,
        isExchange: Boolean,
        reason: String,
        exchangeSize: String = ""
    ): Result<OrderEntity> {
        val cleanReason = reason.trim().ifBlank { if (isExchange) "Size Exchange Request" else "Product Return Request" }
        val targetStatus = if (isExchange) "EXCHANGE_REQUESTED" else "RETURN_REQUESTED"
        val updated = order.copy(
            orderStatus = targetStatus,
            returnReason = cleanReason,
            exchangeSize = if (isExchange) exchangeSize.trim().ifBlank { "M / 38" } else "",
            updatedAt = System.currentTimeMillis()
        )
        dao.updateOrder(updated)
        dao.insertTrackingEvent(
            OrderTrackingEventEntity(
                orderId = order.id,
                stageNumber = order.trackingStage12,
                stageTitle = if (isExchange) "Exchange Pickup Scheduled" else "Return Pickup Scheduled",
                locationText = "${order.city} • $cleanReason",
                lat = order.liveLat,
                lng = order.liveLng
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "${if (isExchange) "Exchange" else "Return"} Requested #${order.orderCode}",
                detail = cleanReason + if (isExchange && exchangeSize.isNotBlank()) " -> New Size: $exchangeSize" else "",
                category = "RETURN"
            )
        )
        return Result.success(updated)
    }

    suspend fun approveReturnOrRtoRefund(order: OrderEntity, finalStatus: String): Result<String> {
        val updated = order.copy(orderStatus = finalStatus, updatedAt = System.currentTimeMillis())
        dao.updateOrder(updated)
        if (finalStatus == "REFUNDED") {
            val existing = dao.findRefundForOrder(order.id)
            if (existing == null && order.totalPayable > 0.0) {
                val user = dao.getUserById(order.userId)
                if (user != null) {
                    dao.updateUser(user.copy(walletBalance = user.walletBalance + order.totalPayable))
                    dao.insertTransaction(
                        WalletTransactionEntity(
                            userId = user.id,
                            userName = user.name,
                            type = "CREDIT",
                            amount = order.totalPayable,
                            note = "Return/RTO Refund for ${order.orderCode}"
                        )
                    )
                }
                dao.insertRefundRequest(
                    RefundRequestEntity(
                        userId = order.userId,
                        orderId = order.id,
                        orderCode = order.orderCode,
                        amount = order.totalPayable,
                        reason = order.returnReason.ifBlank { "Admin Approved Return/RTO Refund" },
                        status = "CREDITED_TO_WALLET"
                    )
                )
            }
        }
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Order ${order.orderCode} -> $finalStatus",
                detail = "Return/RTO workflow updated by Admin",
                category = "RETURN"
            )
        )
        return Result.success("Order ${order.orderCode} updated to $finalStatus")
    }

    suspend fun advanceOrderTrackingStage12(
        order: OrderEntity,
        targetStage: Int,
        locationText: String,
        lat: Double,
        lng: Double,
        enteredOtp: String? = null
    ): Result<OrderEntity> {
        val clamped = targetStage.coerceIn(1, 12)
        if (clamped == 12 && enteredOtp != null && enteredOtp.trim() != order.deliveryOtp) {
            return Result.failure(IllegalArgumentException("Invalid Delivery OTP. Ask buyer for 4-digit OTP (${order.deliveryOtp})."))
        }
        val mappedStatus = when {
            clamped <= 1 -> "PENDING"
            clamped <= 3 -> "ACCEPTED"
            clamped <= 5 -> "PROCESSING"
            clamped <= 11 -> "TRANSIT"
            else -> "DELIVERED"
        }
        val updated = order.copy(
            trackingStage12 = clamped,
            orderStatus = mappedStatus,
            liveLat = lat,
            liveLng = lng,
            updatedAt = System.currentTimeMillis()
        )
        dao.updateOrder(updated)
        val stageTitle = TWELVE_TRACKING_STAGES.getOrElse(clamped - 1) { "Stage $clamped" }
        dao.insertTrackingEvent(
            OrderTrackingEventEntity(
                orderId = order.id,
                stageNumber = clamped,
                stageTitle = stageTitle,
                locationText = locationText.ifBlank { "${order.city} Delivery Hub" },
                lat = lat,
                lng = lng
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Tracking #${order.orderCode}: Stage $clamped/12",
                detail = "$stageTitle • ${locationText.ifBlank { order.city }}",
                category = "DELIVERY"
            )
        )
        return Result.success(updated)
    }

    suspend fun updateOrderCustomerInfo(order: OrderEntity) {
        val payload = "GYANVI|ORDER:${order.orderCode}|AWB:${order.awbNumber}|NAME:${order.customerName}|PH:${order.customerPhone}|ADDR:${order.address}, ${order.city}, ${order.state}, ${order.country}|PRICE:${order.totalPayable}|COURIER:${order.courierName}"
        dao.updateOrder(order.copy(qrPayload = payload, updatedAt = System.currentTimeMillis()))
    }

    suspend fun bulkAcceptPendingOrders() {
        dao.bulkAcceptPendingOrders()
        dao.insertActivityLog(ActivityLogEntity(title = "Bulk Accepted Orders", detail = "All pending orders moved to Accepted", category = "ORDER"))
    }

    // Catalog Admin actions
    suspend fun saveProduct(product: ProductEntity) {
        val id = dao.insertProduct(product)
        val saved = if (product.id > 0) product else product.copy(id = id)
        dao.insertActivityLog(ActivityLogEntity(title = "Product Saved", detail = "${saved.name} (${saved.status})", category = "CATALOG"))
        syncIfSignedIn { it.syncProduct(saved) }
    }

    suspend fun saveMultipleProducts(products: List<ProductEntity>): Int {
        var count = 0
        products.forEach { prod ->
            if (prod.name.isNotBlank()) {
                val id = dao.insertProduct(prod)
                val saved = if (prod.id > 0) prod else prod.copy(id = id)
                syncIfSignedIn { it.syncProduct(saved) }
                count++
            }
        }
        if (count > 0) {
            dao.insertActivityLog(
                ActivityLogEntity(
                    title = "Multi-Product / Variant Upload ($count items)",
                    detail = products.take(3).joinToString { "${it.name} [${it.colourName}] ₹${it.price.toInt()}" },
                    category = "CATALOG"
                )
            )
        }
        return count
    }

    suspend fun deleteProduct(product: ProductEntity) = dao.deleteProduct(product)

    suspend fun updateProductPriceSingle(
        product: ProductEntity,
        newPrice: Double,
        newStrikePrice: Double,
        reason: String,
        changedBy: String
    ) {
        val safePrice = newPrice.coerceAtLeast(1.0)
        val safeStrike = max(safePrice, newStrikePrice)
        val history = PriceHistoryEntity(
            productId = product.id,
            productName = product.name,
            oldPrice = product.price,
            newPrice = safePrice,
            oldStrikePrice = product.strikePrice,
            newStrikePrice = safeStrike,
            reason = reason.ifBlank { "Manual Price Adjustment" },
            changedBy = changedBy.ifBlank { "Admin" }
        )
        val updated = product.copy(price = safePrice, strikePrice = safeStrike)
        dao.updateProduct(updated)
        dao.insertPriceHistory(history)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Price Updated: ${product.name}",
                detail = "₹${product.price.toInt()} -> ₹${safePrice.toInt()} ($reason)",
                category = "PRICING"
            )
        )
        syncIfSignedIn { sync ->
            sync.syncProduct(updated)
            sync.syncPriceHistory(history)
        }
    }

    suspend fun bulkAdjustProductPrices(
        categoryFilter: String,
        adjustmentMode: String, // PERCENT_UP, PERCENT_DOWN, FIXED_UP, FIXED_DOWN
        value: Double,
        reason: String,
        changedBy: String
    ): Int {
        val all = dao.observeProducts().first()
        val targets = if (categoryFilter == "ALL") all else all.filter { it.categoryName.equals(categoryFilter, ignoreCase = true) }
        var count = 0
        for (prod in targets) {
            val delta = when (adjustmentMode) {
                "PERCENT_UP" -> prod.price * (value / 100.0)
                "PERCENT_DOWN" -> -(prod.price * (value / 100.0))
                "FIXED_UP" -> value
                "FIXED_DOWN" -> -value
                else -> 0.0
            }
            val newPrice = max(49.0, (prod.price + delta).roundToInt().toDouble())
            if (newPrice != prod.price) {
                val newStrike = max(newPrice, prod.strikePrice)
                updateProductPriceSingle(prod, newPrice, newStrike, reason.ifBlank { "Bulk $adjustmentMode" }, changedBy)
                count++
            }
        }
        return count
    }

    suspend fun updateProductApproval(product: ProductEntity, approvalStatus: String) {
        val nextStatus = if (approvalStatus == "APPROVED" && product.stockQty > 0) "ACTIVE" else if (approvalStatus == "REJECTED") "INACTIVE" else product.status
        val updated = product.copy(approvalStatus = approvalStatus, status = nextStatus)
        dao.updateProduct(updated)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Product $approvalStatus",
                detail = "${product.name} (${product.sellerName})",
                category = "MODERATION"
            )
        )
        syncIfSignedIn { it.syncProduct(updated) }
    }

    suspend fun importThirdPartyProducts(platform: String) {
        val imported = listOf(
            ProductEntity(
                name = "$platform Silk Festive Drape Saree",
                categoryName = "Ethnic Wear",
                subcategoryName = "Banarasi Silk",
                collectionName = "Festive Edit",
                description = "Imported seamlessly from $platform catalog with rich woven pallu and unstitched blouse piece.",
                sizeName = "Free Size",
                sizeNumber = "42",
                age = "20-55",
                years = "Adult",
                colourName = "Peacock Teal & Gold",
                price = 2199.0,
                strikePrice = 3499.0,
                imageUri = "drawable:img_cat_ethnic",
                status = "ACTIVE",
                stockQty = 20
            ),
            ProductEntity(
                name = "$platform Pastel Organza Kurti Set",
                categoryName = "Kurtis & Sets",
                subcategoryName = "Floral Palazzo Sets",
                collectionName = "Daily Chic",
                description = "Synced from $platform inventory: floral digital-print organza kurti with pearl buttons.",
                sizeName = "S, M, L, XL",
                sizeNumber = "36, 38, 40, 42",
                age = "18-40",
                years = "Adult",
                colourName = "Peach Blossom",
                price = 1599.0,
                strikePrice = 2499.0,
                imageUri = "drawable:img_hero_kurti",
                status = "ACTIVE",
                stockQty = 30
            )
        )
        dao.insertProducts(imported)
        dao.insertActivityLog(ActivityLogEntity(title = "$platform Bulk Import", detail = "Imported ${imported.size} dresses into catalog", category = "IMPORT"))
    }

    suspend fun importCatalogFromText(platform: String, rawText: String): Result<Int> {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Paste CSV or JSON catalog data first"))
        }
        val parsed = mutableListOf<ProductEntity>()
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            runCatching {
                val arr = if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed).optJSONArray("products") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", obj.optString("title")).trim()
                    if (name.isBlank()) continue
                    val price = obj.optDouble("price", 999.0).coerceAtLeast(1.0)
                    val strike = maxOf(price, obj.optDouble("strikePrice", obj.optDouble("mrp", price * 1.35)))
                    val cat = obj.optString("category", obj.optString("categoryName", "WOMEN")).ifBlank { "WOMEN" }
                    val sub = obj.optString("subcategory", obj.optString("subcategoryName", "Imported Styles")).ifBlank { "Imported Styles" }
                    val col = obj.optString("collection", obj.optString("collectionName", "Festive Edit")).ifBlank { "Festive Edit" }
                    val colour = obj.optString("colour", obj.optString("color", "Assorted")).ifBlank { "Assorted" }
                    val sizes = obj.optString("sizes", obj.optString("sizeName", "S, M, L, XL")).ifBlank { "S, M, L, XL" }
                    val stock = obj.optInt("stock", obj.optInt("stockQty", 25)).coerceAtLeast(1)
                    val desc = obj.optString("description", obj.optString("body", "Imported via $platform catalog")).ifBlank { "Imported via $platform catalog" }
                    val img = obj.optString("imageUri", obj.optString("image", "drawable:img_hero_kurti")).ifBlank { "drawable:img_hero_kurti" }
                    parsed += ProductEntity(
                        name = name,
                        categoryName = cat,
                        subcategoryName = sub,
                        collectionName = col,
                        description = desc,
                        sizeName = sizes,
                        sizeNumber = "36, 38, 40, 42",
                        colourName = colour,
                        price = price,
                        strikePrice = strike,
                        upiOfferPrice = price,
                        codPrice = maxOf(price, strike),
                        imageUri = img,
                        status = "ACTIVE",
                        approvalStatus = "APPROVED",
                        stockQty = stock,
                        sku = obj.optString("sku", "IMP-${Random.nextInt(1000, 9999)}"),
                        sellerName = obj.optString("seller", "GYANVI DRESSES").ifBlank { "GYANVI DRESSES" }
                    )
                }
            }
        } else {
            val lines = trimmed.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (lines.isNotEmpty()) {
                val firstCols = parseCsvRow(lines.first()).map { it.lowercase() }
                val hasHeader = firstCols.any { it.contains("title") || it.contains("name") || it.contains("price") }
                val dataLines = if (hasHeader) lines.drop(1) else lines
                dataLines.forEachIndexed { idx, line ->
                    val cols = parseCsvRow(line)
                    val name = cols.getOrNull(0)?.trim().orEmpty()
                    if (name.isBlank()) return@forEachIndexed
                    val price = cols.getOrNull(6)?.filter { it.isDigit() || it == '.' }?.toDoubleOrNull()
                        ?: cols.getOrNull(1)?.filter { it.isDigit() || it == '.' }?.toDoubleOrNull()
                        ?: 899.0
                    val strike = cols.getOrNull(7)?.filter { it.isDigit() || it == '.' }?.toDoubleOrNull()
                        ?.coerceAtLeast(price) ?: (price * 1.35)
                    val stock = cols.getOrNull(8)?.filter { it.isDigit() }?.toIntOrNull()?.coerceAtLeast(1) ?: 25
                    parsed += ProductEntity(
                        name = name,
                        categoryName = cols.getOrNull(1)?.takeIf { it.isNotBlank() && it.toDoubleOrNull() == null } ?: "WOMEN",
                        subcategoryName = cols.getOrNull(2)?.ifBlank { "Imported Styles" } ?: "Imported Styles",
                        collectionName = cols.getOrNull(3)?.ifBlank { "Festive Edit" } ?: "Festive Edit",
                        colourName = cols.getOrNull(4)?.ifBlank { "Assorted" } ?: "Assorted",
                        sizeName = cols.getOrNull(5)?.ifBlank { "S, M, L, XL" } ?: "S, M, L, XL",
                        sizeNumber = "36, 38, 40, 42",
                        price = price,
                        strikePrice = strike,
                        upiOfferPrice = price,
                        codPrice = strike,
                        stockQty = stock,
                        description = cols.getOrNull(9)?.ifBlank { "Imported seamlessly from $platform CSV" }
                            ?: "Imported seamlessly from $platform CSV",
                        imageUri = if (idx % 2 == 0) "drawable:img_hero_kurti" else "drawable:img_cat_ethnic",
                        status = "ACTIVE",
                        approvalStatus = "APPROVED",
                        sku = "CSV-${Random.nextInt(1000, 9999)}"
                    )
                }
            }
        }
        if (parsed.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid product rows found. Use CSV: Title,Category,Subcategory,Collection,Colour,Sizes,Price,MRP,Stock,Description"))
        }
        dao.insertProducts(parsed)
        parsed.forEach { prod -> syncIfSignedIn { it.syncProduct(prod) } }
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "$platform Catalog Import",
                detail = "Imported ${parsed.size} products via CSV/JSON & synced to App + Website",
                category = "IMPORT"
            )
        )
        return Result.success(parsed.size)
    }

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result += cur.toString().trim()
                    cur.clear()
                }
                else -> cur.append(ch)
            }
        }
        result += cur.toString().trim()
        return result
    }

    suspend fun saveCategory(category: CategoryEntity): Long {
        val id = dao.insertCategory(category)
        dao.insertActivityLog(ActivityLogEntity(title = "Category Saved", detail = category.name, category = "CATALOG"))
        return id
    }

    suspend fun saveCategoryWithOptionalSubcategory(
        category: CategoryEntity,
        subcategoryName: String,
        alsoCollection: Boolean = false
    ) {
        val insertedId = dao.insertCategory(category)
        val realCatId = if (category.id > 0L) category.id else insertedId
        if (category.id > 0L) {
            dao.updateSubcategoryParentName(realCatId, category.name)
        }
        if (subcategoryName.isNotBlank()) {
            dao.insertSubcategory(
                SubcategoryEntity(
                    categoryId = realCatId,
                    categoryName = category.name,
                    name = subcategoryName.trim(),
                    imageUri = category.imageUri
                )
            )
        }
        if (alsoCollection) {
            dao.insertCollection(CollectionEntity(name = category.name, imageUri = category.imageUri, productCount = 0))
        }
        dao.insertActivityLog(ActivityLogEntity(title = "Category Saved", detail = category.name, category = "CATALOG"))
    }

    suspend fun deleteCategory(category: CategoryEntity) = dao.deleteCategory(category)
    suspend fun saveSubcategory(sub: SubcategoryEntity) = dao.insertSubcategory(sub)
    suspend fun deleteSubcategory(sub: SubcategoryEntity) = dao.deleteSubcategory(sub)
    suspend fun saveCollection(col: CollectionEntity) = dao.insertCollection(col)
    suspend fun deleteCollection(col: CollectionEntity) = dao.deleteCollection(col)
    suspend fun saveBanner(banner: BannerEntity) = dao.insertBanner(banner)
    suspend fun deleteBanner(banner: BannerEntity) = dao.deleteBanner(banner)
    suspend fun saveCoupon(coupon: CouponEntity) = dao.insertCoupon(coupon)
    suspend fun deleteCoupon(coupon: CouponEntity) = dao.deleteCoupon(coupon)
    suspend fun deleteReview(review: ReviewEntity) = dao.deleteReview(review)

    suspend fun submitReview(
        product: ProductEntity,
        reviewerName: String,
        rating: Int,
        title: String,
        message: String,
        imageUri: String,
        dateText: String = ""
    ) {
        val finalDate = dateText.trim().ifBlank { SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date()) }
        dao.insertReview(
            ReviewEntity(
                productId = product.id,
                productName = product.name,
                reviewerName = reviewerName,
                rating = rating.coerceIn(1, 5),
                title = title,
                message = message,
                imageUri = imageUri,
                dateText = finalDate
            )
        )
    }

    suspend fun submitLead(name: String, phone: String, product: ProductEntity?, message: String) {
        dao.insertLead(
            LeadEntity(
                customerName = name,
                phoneNumber = phone,
                productId = product?.id ?: 0L,
                productName = product?.name ?: "General Boutique Enquiry",
                message = message,
                status = "NEW"
            )
        )
        dao.insertActivityLog(ActivityLogEntity(title = "New Product Lead", detail = "$name enquired about ${product?.name ?: "Store"}", category = "LEAD"))
    }

    suspend fun updateLead(lead: LeadEntity) = dao.updateLead(lead)
    suspend fun deleteLead(lead: LeadEntity) = dao.deleteLead(lead)

    suspend fun saveCourier(courier: CourierEntity) {
        dao.insertCourier(courier)
        dao.insertActivityLog(ActivityLogEntity(title = "Courier Updated", detail = courier.name, category = "SHIPPING"))
    }

    suspend fun deleteCourier(courier: CourierEntity) = dao.deleteCourier(courier)
    suspend fun saveSupplier(supplier: SupplierEntity) = dao.insertSupplier(supplier)
    suspend fun deleteSupplier(supplier: SupplierEntity) = dao.deleteSupplier(supplier)
    suspend fun approveWithdrawal(tx: WalletTransactionEntity) = dao.updateTransaction(tx.copy(status = "SUCCESS"))

    suspend fun saveCampaign(campaign: CampaignNotificationEntity) {
        dao.insertCampaign(campaign)
        dao.insertActivityLog(ActivityLogEntity(title = "Campaign Sent", detail = campaign.title, category = "CAMPAIGN"))
    }

    suspend fun deleteCampaign(campaign: CampaignNotificationEntity) = dao.deleteCampaign(campaign)

    suspend fun saveCampaignGroup(name: String, urlLink: String): Long {
        val cleanName = name.trim()
        val cleanUrl = urlLink.trim()
        val id = dao.insertCampaignGroup(CampaignGroupEntity(name = cleanName, urlLink = cleanUrl))
        dao.insertActivityLog(ActivityLogEntity(title = "Campaign Group Created", detail = "$cleanName -> $cleanUrl", category = "CAMPAIGN"))
        return id
    }

    suspend fun deleteCampaignGroup(group: CampaignGroupEntity) = dao.deleteCampaignGroup(group)
    suspend fun saveStoreSettings(settings: StoreSettingsEntity) {
        dao.saveStoreSettings(settings)
        dao.insertActivityLog(ActivityLogEntity(title = "Settings Updated", detail = "Store configuration saved", category = "SETTINGS"))
        syncIfSignedIn { it.syncStoreConfig(settings) }
    }

    suspend fun buyMoreSms(qty: Int) {
        val current = dao.getStoreSettings() ?: StoreSettingsEntity()
        val cost = qty * current.smsUnitPrice
        dao.saveStoreSettings(current.copy(smsBalance = current.smsBalance + qty))
        dao.insertActivityLog(ActivityLogEntity(title = "SMS Credits Purchased", detail = "+$qty SMS added (₹${cost.toInt()})", category = "SMS"))
    }

    // Multi-Address Book CRUD
    suspend fun saveDeliveryAddress(address: DeliveryAddressEntity) {
        if (address.isDefault) {
            dao.clearDefaultAddresses(address.userId)
        }
        val id = dao.insertDeliveryAddress(address)
        val saved = if (address.id > 0) address else address.copy(id = id)
        dao.insertActivityLog(ActivityLogEntity(title = "Delivery Address Saved", detail = "${saved.label}: ${saved.city} - ${saved.pincode}", category = "ADDRESS"))
        syncIfSignedIn { it.syncAddress(saved) }
    }

    suspend fun setDefaultDeliveryAddress(userId: Long, address: DeliveryAddressEntity) {
        dao.clearDefaultAddresses(userId)
        val updated = address.copy(isDefault = true)
        dao.updateDeliveryAddress(updated)
        syncIfSignedIn { it.syncAddress(updated) }
    }

    suspend fun deleteDeliveryAddress(address: DeliveryAddressEntity) = dao.deleteDeliveryAddress(address)

    // Saved Payment Methods (Masked UPI / Card Last-4 Only — never CVV/PIN/PAN)
    suspend fun savePaymentMethod(method: SavedPaymentMethodEntity) {
        if (method.isDefault) {
            dao.clearDefaultPaymentMethods(method.userId)
        }
        val safeHandle = if (method.methodType == "CARD") {
            val digits = method.maskedHandle.filter { it.isDigit() }.takeLast(4).ifBlank { "4242" }
            "XXXX-XXXX-XXXX-$digits"
        } else {
            method.maskedHandle.trim().ifBlank { "buyer@upi" }
        }
        val clean = method.copy(maskedHandle = safeHandle)
        val id = dao.insertSavedPaymentMethod(clean)
        val saved = if (clean.id > 0) clean else clean.copy(id = id)
        syncIfSignedIn { it.syncPaymentMethod(saved) }
    }

    suspend fun setDefaultPaymentMethod(userId: Long, method: SavedPaymentMethodEntity) {
        dao.clearDefaultPaymentMethods(userId)
        val updated = method.copy(isDefault = true)
        dao.insertSavedPaymentMethod(updated)
        syncIfSignedIn { it.syncPaymentMethod(updated) }
    }

    suspend fun deletePaymentMethod(method: SavedPaymentMethodEntity) = dao.deleteSavedPaymentMethod(method)

    // Seller Registration & KYC Moderation
    suspend fun saveSellerProfile(seller: SellerProfileEntity) {
        val id = dao.insertSellerProfile(seller)
        val saved = if (seller.id > 0) seller else seller.copy(id = id)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Seller Store Updated",
                detail = "${saved.storeName} (${saved.kycStatus})",
                category = "SELLER"
            )
        )
        syncIfSignedIn { it.syncSellerProfile(saved) }
    }

    suspend fun updateSellerKycStatus(seller: SellerProfileEntity, kycStatus: String, commissionPercent: Double) {
        val updated = seller.copy(kycStatus = kycStatus, commissionPercent = commissionPercent)
        dao.updateSellerProfile(updated)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Seller KYC $kycStatus",
                detail = "${seller.storeName} • Commission ${commissionPercent}%",
                category = "SELLER"
            )
        )
    }

    suspend fun deleteSellerProfile(seller: SellerProfileEntity) {
        dao.deleteSellerProfile(seller)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Seller KYC Deleted",
                detail = "${seller.storeName} (${seller.sellerName}) removed",
                category = "SELLER"
            )
        )
    }

    // Expense Ledger (Admin Finance)
    suspend fun saveExpenseEntry(entry: ExpenseEntryEntity) {
        val id = dao.insertExpenseEntry(entry)
        val saved = if (entry.id > 0) entry else entry.copy(id = id)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Expense Recorded",
                detail = "${saved.title} • ₹${saved.amount.toInt()} (${saved.category})",
                category = "FINANCE"
            )
        )
        syncIfSignedIn { it.syncExpense(saved) }
    }

    suspend fun deleteExpenseEntry(entry: ExpenseEntryEntity) = dao.deleteExpenseEntry(entry)

    // Support Chat Messages
    suspend fun sendSupportMessage(
        userId: Long,
        senderName: String,
        senderRole: String,
        subject: String,
        message: String
    ) {
        val msg = ChatMessageEntity(
            userId = userId,
            senderName = senderName.ifBlank { "Gyanvi User" },
            senderRole = senderRole,
            subject = subject.ifBlank { "Order Support" },
            message = message.trim(),
            ticketStatus = if (senderRole == "SUPPORT") "REPLIED" else "OPEN"
        )
        val id = dao.insertSupportMessage(msg)
        val saved = msg.copy(id = id)
        syncIfSignedIn { it.syncSupportMessage(saved) }
    }

    suspend fun resolveSupportTicket(msg: ChatMessageEntity) {
        dao.updateSupportMessage(msg.copy(ticketStatus = "RESOLVED"))
    }

    // Admin Master Control: Staff RBAC & User Block
    suspend fun updateUserAccessControl(user: UserEntity, role: String, staffRole: String, isBlocked: Boolean): Result<Unit> {
        if (user.email.equals("admin@gyanvidresses.shop", ignoreCase = true) && isBlocked) {
            return Result.failure(IllegalStateException("Primary Super Admin cannot be blocked."))
        }
        val updated = user.copy(role = role, staffRole = staffRole, isBlocked = isBlocked)
        dao.updateUser(updated)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Access Updated: ${user.name}",
                detail = "Role: $role | Staff: ${staffRole.ifBlank { "NONE" }} | Blocked: $isBlocked",
                category = "SECURITY"
            )
        )
        return Result.success(Unit)
    }

    // Product Return & Customer Return Service Tickets
    suspend fun submitProductReturnTicket(
        user: UserEntity,
        order: OrderEntity?,
        productSummary: String,
        serviceType: String,
        returnReason: String,
        otherOptionDetails: String,
        trackingNumber: String,
        awbNumber: String,
        courierName: String,
        pickupAddress: String,
        imageUris: List<String>,
        videoUris: List<String>
    ): Result<ProductReturnTicketEntity> {
        val cleanProduct = productSummary.trim().ifBlank { order?.itemsSummary ?: "Custom Return Product" }
        val cleanReason = returnReason.trim().ifBlank { "Customer return service request" }
        val cleanOther = otherOptionDetails.trim()
        val finalTracking = trackingNumber.trim().ifBlank { "TRK-${Random.nextInt(1000000, 9999999)}" }
        val finalAwb = awbNumber.trim().ifBlank { "AWB-RET-${Random.nextInt(100000, 999999)}" }
        val finalCourier = courierName.trim().ifBlank { "Shiprocket Reverse" }
        val finalAddress = pickupAddress.trim().ifBlank {
            listOf(user.primaryAddress, user.city, user.state, user.pincode)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { "Surat Pickup Hub" }
        }
        val ticketNo = "RET-${Random.nextInt(10000, 99999)}"
        val now = System.currentTimeMillis()
        val cleanImages = imageUris.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val cleanVideos = videoUris.map { it.trim() }.filter { it.isNotBlank() }.distinct()

        val ticket = ProductReturnTicketEntity(
            ticketNumber = ticketNo,
            userId = user.id,
            customerName = user.name,
            customerPhone = user.phone,
            orderId = order?.id ?: 0L,
            orderCode = order?.orderCode ?: "OTHER",
            productSummary = cleanProduct,
            serviceType = serviceType.ifBlank { "RETURN_REFUND" },
            returnReason = cleanReason,
            otherOptionDetails = cleanOther,
            trackingNumber = finalTracking,
            awbNumber = finalAwb,
            courierName = finalCourier,
            pickupAddress = finalAddress,
            imageUris = cleanImages.joinToString("|"),
            videoUris = cleanVideos.joinToString("|"),
            ticketStatus = "OPEN",
            supportReply = "Return ticket $ticketNo created. Reverse pickup & QC team notified.",
            refundAmount = order?.totalPayable ?: 0.0,
            createdAt = now,
            updatedAt = now
        )
        val insertedId = dao.insertReturnTicket(ticket)
        val savedTicket = ticket.copy(id = insertedId)

        if (order != null) {
            val targetStatus = if (serviceType == "SIZE_EXCHANGE") "EXCHANGE_REQUESTED" else "RETURN_REQUESTED"
            dao.updateOrder(
                order.copy(
                    orderStatus = targetStatus,
                    returnReason = if (cleanOther.isNotBlank()) "$cleanReason • Other: $cleanOther" else cleanReason,
                    updatedAt = now
                )
            )
            dao.insertTrackingEvent(
                OrderTrackingEventEntity(
                    orderId = order.id,
                    stageNumber = order.trackingStage12,
                    stageTitle = "Return Ticket $ticketNo",
                    locationText = "$finalCourier • Track: $finalTracking • AWB: $finalAwb",
                    lat = order.liveLat,
                    lng = order.liveLng
                )
            )
        }

        val supportMsg = ChatMessageEntity(
            userId = user.id,
            senderName = user.name.ifBlank { "Buyer" },
            senderRole = "BUYER",
            subject = "Return Ticket $ticketNo (${order?.orderCode ?: "OTHER"})",
            message = buildString {
                append("Service: $serviceType | Product: $cleanProduct | Reason: $cleanReason")
                if (cleanOther.isNotBlank()) append(" | Other: $cleanOther")
                append(" | Tracking: $finalTracking | AWB: $finalAwb | Photos: ${cleanImages.size} | Videos: ${cleanVideos.size}")
            },
            ticketStatus = "OPEN",
            createdAt = now
        )
        val msgId = dao.insertSupportMessage(supportMsg)
        syncIfSignedIn { it.syncSupportMessage(supportMsg.copy(id = msgId)) }

        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Return Ticket $ticketNo Raised",
                detail = "${order?.orderCode ?: "OTHER"} • Track $finalTracking • AWB $finalAwb (${cleanImages.size} img, ${cleanVideos.size} vid)",
                category = "RETURN"
            )
        )
        return Result.success(savedTicket)
    }

    suspend fun updateProductReturnTicket(
        ticket: ProductReturnTicketEntity,
        trackingNumber: String = ticket.trackingNumber,
        awbNumber: String = ticket.awbNumber,
        courierName: String = ticket.courierName,
        otherOptionDetails: String = ticket.otherOptionDetails,
        imageUris: List<String>? = null,
        videoUris: List<String>? = null,
        ticketStatus: String = ticket.ticketStatus,
        supportReply: String = ticket.supportReply
    ): ProductReturnTicketEntity {
        val nextImages = imageUris?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct()?.joinToString("|") ?: ticket.imageUris
        val nextVideos = videoUris?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct()?.joinToString("|") ?: ticket.videoUris
        val updated = ticket.copy(
            trackingNumber = trackingNumber.trim().ifBlank { ticket.trackingNumber },
            awbNumber = awbNumber.trim().ifBlank { ticket.awbNumber },
            courierName = courierName.trim().ifBlank { ticket.courierName },
            otherOptionDetails = otherOptionDetails.trim(),
            imageUris = nextImages,
            videoUris = nextVideos,
            ticketStatus = ticketStatus.ifBlank { ticket.ticketStatus },
            supportReply = supportReply.trim(),
            updatedAt = System.currentTimeMillis()
        )
        dao.updateReturnTicket(updated)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Return Ticket ${updated.ticketNumber} -> ${updated.ticketStatus}",
                detail = "Track: ${updated.trackingNumber} | AWB: ${updated.awbNumber}",
                category = "RETURN"
            )
        )
        return updated
    }

    suspend fun deleteProductReturnTicket(ticket: ProductReturnTicketEntity) {
        dao.deleteReturnTicket(ticket)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Return Ticket ${ticket.ticketNumber} Removed",
                detail = "${ticket.orderCode} • ${ticket.productSummary}",
                category = "RETURN"
            )
        )
    }

    // Seller Return/RTO Claims & Help Center Ticketing
    suspend fun submitSellerReturnClaim(
        user: UserEntity,
        sellerId: Long,
        issueCategory: String,
        issueTitle: String,
        description: String,
        callbackPhone: String,
        order: OrderEntity?,
        customOrderCode: String,
        productName: String,
        categoryName: String,
        trackingNumber: String,
        awbNumber: String,
        courierName: String,
        returnType: String,
        rtoStatus: String,
        weightGrams: Int,
        otherDetails: String,
        imageUris: List<String>,
        videoUris: List<String>,
        helpfulVote: String = ""
    ): Result<SellerReturnClaimEntity> {
        val cleanDesc = description.trim()
        if (cleanDesc.isBlank()) {
            return Result.failure(IllegalArgumentException("Please describe your issue before submitting"))
        }
        val cleanPhone = callbackPhone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone.length < 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit callback number"))
        }
        val now = System.currentTimeMillis()
        val claimNo = "CLM-${Random.nextInt(10000, 99999)}"
        val resolvedOrderCode = order?.orderCode ?: customOrderCode.trim().ifBlank { "OTHER" }
        val resolvedProduct = productName.trim().ifBlank { order?.itemsSummary ?: "Custom Return / RTO Parcel" }
        val resolvedTracking = trackingNumber.trim().ifBlank { "TRK-RTO-${Random.nextInt(100000, 999999)}" }
        val resolvedAwb = awbNumber.trim().ifBlank { order?.awbNumber?.takeIf { it.isNotBlank() && !it.startsWith("PENDING") } ?: "AWB-RTO-${Random.nextInt(100000, 999999)}" }
        val resolvedCourier = courierName.trim().ifBlank { order?.courierName ?: "Shiprocket Express" }
        val reverseCharge = if (rtoStatus == "NO_RETURN_NO_CHARGE") 0.0 else calculateReverseShippingCharge(weightGrams)
        val cleanImages = imageUris.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val cleanVideos = videoUris.map { it.trim() }.filter { it.isNotBlank() }.distinct()

        val claim = SellerReturnClaimEntity(
            claimNumber = claimNo,
            sellerId = sellerId,
            userId = user.id,
            issueCategory = issueCategory.ifBlank { "Returns/RTO & Exchange" },
            issueTitle = issueTitle.ifBlank { "Other Returns/RTO and Exchange related issue" },
            description = cleanDesc.take(1000),
            callbackPhone = cleanPhone,
            orderId = order?.id ?: 0L,
            orderCode = resolvedOrderCode,
            productName = resolvedProduct,
            categoryName = categoryName.ifBlank { "Ethnic Wear" },
            trackingNumber = resolvedTracking,
            awbNumber = resolvedAwb,
            courierName = resolvedCourier,
            returnType = returnType.ifBlank { "CUSTOMER_RETURN" },
            rtoStatus = rtoStatus.ifBlank { "IN_TRANSIT" },
            weightGrams = weightGrams.coerceAtLeast(100),
            reverseShippingCharge = reverseCharge,
            otherDetails = otherDetails.trim(),
            imageUris = cleanImages.joinToString("|"),
            videoUris = cleanVideos.joinToString("|"),
            claimStatus = "OPEN",
            compensationAmount = 0.0,
            adminReply = "Ticket $claimNo logged. Expect response in 1 day.",
            helpfulVote = helpfulVote,
            createdAt = now,
            updatedAt = now
        )
        val insertedId = dao.insertSellerReturnClaim(claim)
        val saved = claim.copy(id = insertedId)

        if (order != null) {
            dao.insertTrackingEvent(
                OrderTrackingEventEntity(
                    orderId = order.id,
                    stageNumber = order.trackingStage12,
                    stageTitle = "Seller Claim $claimNo",
                    locationText = "$issueTitle • AWB: $resolvedAwb • $rtoStatus",
                    lat = order.liveLat,
                    lng = order.liveLng
                )
            )
        }

        val supportMsg = ChatMessageEntity(
            userId = user.id,
            senderName = user.name.ifBlank { "Seller" },
            senderRole = "SELLER",
            subject = "Claim $claimNo • $issueTitle",
            message = "$cleanDesc | Callback: $cleanPhone | Order: $resolvedOrderCode | Track: $resolvedTracking | AWB: $resolvedAwb",
            ticketStatus = "OPEN",
            createdAt = now
        )
        val msgId = dao.insertSupportMessage(supportMsg)
        syncIfSignedIn { it.syncSupportMessage(supportMsg.copy(id = msgId)) }

        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Seller Claim $claimNo Submitted",
                detail = "$issueCategory -> $issueTitle ($resolvedOrderCode, AWB $resolvedAwb)",
                category = "SELLER_CLAIM"
            )
        )
        return Result.success(saved)
    }

    suspend fun updateSellerReturnClaim(
        claim: SellerReturnClaimEntity,
        claimStatus: String = claim.claimStatus,
        rtoStatus: String = claim.rtoStatus,
        compensationAmount: Double = claim.compensationAmount,
        adminReply: String = claim.adminReply
    ): SellerReturnClaimEntity {
        val nextCharge = if (rtoStatus == "NO_RETURN_NO_CHARGE") 0.0 else claim.reverseShippingCharge
        val updated = claim.copy(
            claimStatus = claimStatus,
            rtoStatus = rtoStatus,
            reverseShippingCharge = nextCharge,
            compensationAmount = compensationAmount.coerceAtLeast(0.0),
            adminReply = adminReply.trim(),
            updatedAt = System.currentTimeMillis()
        )
        dao.updateSellerReturnClaim(updated)
        if ((claimStatus == "COMPENSATED" || claimStatus == "APPROVED") && compensationAmount > 0.0 && claim.claimStatus != "COMPENSATED") {
            val sellers = dao.observeSellerProfiles().first()
            val targetSeller = sellers.firstOrNull { it.id == claim.sellerId } ?: sellers.firstOrNull()
            if (targetSeller != null) {
                dao.updateSellerProfile(
                    targetSeller.copy(availableBalance = targetSeller.availableBalance + compensationAmount)
                )
            }
            dao.insertTransaction(
                WalletTransactionEntity(
                    userId = claim.userId,
                    userName = targetSeller?.storeName ?: "Seller Partner",
                    type = "CREDIT",
                    amount = compensationAmount,
                    note = "Wrong/RTO Compensation for ${claim.claimNumber} (${claim.orderCode})"
                )
            )
        }
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Claim ${updated.claimNumber} -> ${updated.claimStatus}",
                detail = "RTO Status: ${updated.rtoStatus} | Compensation: ₹${updated.compensationAmount.toInt()}",
                category = "SELLER_CLAIM"
            )
        )
        return updated
    }

    suspend fun deleteSellerReturnClaim(claim: SellerReturnClaimEntity) {
        dao.deleteSellerReturnClaim(claim)
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Claim ${claim.claimNumber} Removed",
                detail = "${claim.orderCode} • ${claim.issueTitle}",
                category = "SELLER_CLAIM"
            )
        )
    }

    suspend fun updateOrderReturnRtoStage(order: OrderEntity, nextOrderStatus: String, trackingNote: String): OrderEntity {
        val now = System.currentTimeMillis()
        val updated = order.copy(
            orderStatus = nextOrderStatus,
            returnReason = trackingNote.ifBlank { order.returnReason },
            updatedAt = now
        )
        dao.updateOrder(updated)
        dao.insertTrackingEvent(
            OrderTrackingEventEntity(
                orderId = order.id,
                stageNumber = order.trackingStage12,
                stageTitle = "Return/RTO: $nextOrderStatus",
                locationText = trackingNote.ifBlank { "${order.courierName} • AWB: ${order.awbNumber}" },
                lat = order.liveLat,
                lng = order.liveLng
            )
        )
        dao.insertActivityLog(
            ActivityLogEntity(
                title = "Order ${order.orderCode} -> $nextOrderStatus",
                detail = trackingNote.ifBlank { "Updated in Seller Return Tracking" },
                category = "RETURN"
            )
        )
        syncIfSignedIn { it.syncOrder(updated) }
        return updated
    }

    suspend fun logHelpArticleFeedback(topic: String, helpful: Boolean, optOutRequested: Boolean = false) {
        dao.insertActivityLog(
            ActivityLogEntity(
                title = if (optOutRequested) "Wrong/Defective Feature Opt-Out" else "Help Feedback: ${if (helpful) "Helpful" else "Needs Improvement"}",
                detail = topic,
                category = "HELP"
            )
        )
    }
}
