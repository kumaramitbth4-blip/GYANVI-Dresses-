package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.util.ShareAndExportUtils
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

enum class AppMode { USER_APP, SELLER_PANEL, DELIVERY_PANEL, ADMIN_PANEL, WEBSITE_VIEW }
enum class ProductSort { NEWEST, PRICE_LOW_HIGH, PRICE_HIGH_LOW, TOP_RATED }

class GyanviViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GyanviDatabase.getInstance(application)
    private val dao = db.gyanviDao()
    private val firestoreSync: FirestoreSyncRepository? = runCatching {
        if (FirebaseAuthManager.isFirebaseAvailable(application)) FirestoreSyncRepository(application) else null
    }.getOrNull()
    private val repo = GyanviRepository(dao, db, firestoreSync)

    private val _loggedInUserId = MutableStateFlow<Long?>(null)
    val loggedInUserId: StateFlow<Long?> = _loggedInUserId.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _appMode = MutableStateFlow(AppMode.USER_APP)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    val firebaseUser: StateFlow<FirebaseUser?> = (
        if (FirebaseAuthManager.isFirebaseAvailable(application)) FirebaseAuthManager.authStateFlow()
        else flowOf(null)
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _syncUiState = MutableStateFlow<UiState<Unit>>(UiState.Success(Unit))
    val syncUiState: StateFlow<UiState<Unit>> = _syncUiState.asStateFlow()

    private val _geminiStylistState = MutableStateFlow<GeminiUiState>(GeminiUiState.Idle)
    val geminiStylistState: StateFlow<GeminiUiState> = _geminiStylistState.asStateFlow()

    private val _geminiCopyState = MutableStateFlow<GeminiUiState>(GeminiUiState.Idle)
    val geminiCopyState: StateFlow<GeminiUiState> = _geminiCopyState.asStateFlow()

    private var stylistJob: Job? = null
    private var copyJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            SeedData.populate(db)
        }
    }

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 10)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val selectedProductId = MutableStateFlow<Long?>(null)

    // Search, Filter & Sort state
    val searchQuery = MutableStateFlow("")
    val selectedCategoryFilter = MutableStateFlow("ALL")
    val selectedSubcategoryFilter = MutableStateFlow("ALL")
    val selectedCollectionFilter = MutableStateFlow("ALL")
    val selectedSizeFilter = MutableStateFlow("ALL")
    val codOnlyFilter = MutableStateFlow(false)
    val productSort = MutableStateFlow(ProductSort.NEWEST)

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUser: StateFlow<UserEntity?> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(null) else repo.observeUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val cartItems: StateFlow<List<CartItemEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeCart(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userOrders: StateFlow<List<OrderEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeUserOrders(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val wishlistedItems: StateFlow<List<WishlistEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeWishlist(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wishlistedProductIds: StateFlow<Set<Long>> = wishlistedItems
        .map { list -> list.map { it.productId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    @OptIn(ExperimentalCoroutinesApi::class)
    val sharedProducts: StateFlow<List<SharedProductEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeSharedProducts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val followedShops: StateFlow<List<FollowedShopEntity>> = _loggedInUserId
        .flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList())
            else flow {
                repo.ensureCustomerShopsSeeded(uid)
                emitAll(repo.observeFollowedShops(uid))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val refundRequests: StateFlow<List<RefundRequestEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeRefundRequests(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val viewedProducts: StateFlow<List<ViewedProductEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeViewedProducts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val inviteContacts: StateFlow<List<InviteContactEntity>> = _loggedInUserId
        .flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList())
            else flow {
                repo.ensureInviteContactsSeeded(uid)
                emitAll(repo.observeInviteContacts(uid))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val users: StateFlow<List<UserEntity>> = repo.users.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val categories: StateFlow<List<CategoryEntity>> = repo.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val subcategories: StateFlow<List<SubcategoryEntity>> = repo.subcategories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val collections: StateFlow<List<CollectionEntity>> = repo.collections.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val products: StateFlow<List<ProductEntity>> = repo.products.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val banners: StateFlow<List<BannerEntity>> = repo.banners.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val coupons: StateFlow<List<CouponEntity>> = repo.coupons.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allOrders: StateFlow<List<OrderEntity>> = repo.allOrders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reviews: StateFlow<List<ReviewEntity>> = repo.reviews.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val leads: StateFlow<List<LeadEntity>> = repo.leads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val couriers: StateFlow<List<CourierEntity>> = repo.couriers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val suppliers: StateFlow<List<SupplierEntity>> = repo.suppliers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val transactions: StateFlow<List<WalletTransactionEntity>> = repo.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val campaigns: StateFlow<List<CampaignNotificationEntity>> = repo.campaigns.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val campaignGroups: StateFlow<List<CampaignGroupEntity>> = repo.campaignGroups.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allDeliveryAddresses: StateFlow<List<DeliveryAddressEntity>> = repo.allDeliveryAddresses.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val activityLogs: StateFlow<List<ActivityLogEntity>> = repo.activityLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val storeSettings: StateFlow<StoreSettingsEntity> = repo.storeSettings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoreSettingsEntity())
    val priceHistory: StateFlow<List<PriceHistoryEntity>> = repo.priceHistory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val sellerProfiles: StateFlow<List<SellerProfileEntity>> = repo.sellerProfiles.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val expenseEntries: StateFlow<List<ExpenseEntryEntity>> = repo.expenseEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allSupportMessages: StateFlow<List<ChatMessageEntity>> = repo.allSupportMessages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allTrackingEvents: StateFlow<List<OrderTrackingEventEntity>> = repo.allTrackingEvents.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allReturnTickets: StateFlow<List<ProductReturnTicketEntity>> = repo.allReturnTickets.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val allSellerReturnClaims: StateFlow<List<SellerReturnClaimEntity>> = repo.allSellerReturnClaims.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val deliveryAddresses: StateFlow<List<DeliveryAddressEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeDeliveryAddresses(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val savedPaymentMethods: StateFlow<List<SavedPaymentMethodEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeSavedPaymentMethods(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val mySellerProfile: StateFlow<SellerProfileEntity?> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(null) else repo.observeSellerForUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val supportMessages: StateFlow<List<ChatMessageEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeSupportMessages(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val userReturnTickets: StateFlow<List<ProductReturnTicketEntity>> = _loggedInUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repo.observeUserReturnTickets(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun notify(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    fun setAppMode(mode: AppMode) {
        _appMode.value = mode
    }

    fun loginOrRegister(
        name: String,
        phoneOrEmail: String,
        password: String,
        isSignUp: Boolean,
        role: String = "CUSTOMER",
        onError: (String) -> Unit
    ) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            try {
                val result = repo.loginOrRegister(name, phoneOrEmail, password, isSignUp, role)
                result.onSuccess { user ->
                    _loggedInUserId.value = user.id
                    _appMode.value = if (user.role == "ADMIN") AppMode.ADMIN_PANEL else AppMode.USER_APP
                    notify("Welcome ${user.name}!")
                }.onFailure { err ->
                    onError(err.message ?: "Authentication failed")
                }
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun quickDemoSignIn(role: String) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            try {
                val user = repo.getQuickUserByRole(role)
                if (user != null) {
                    _loggedInUserId.value = user.id
                    _appMode.value = if (role == "ADMIN") AppMode.ADMIN_PANEL else AppMode.USER_APP
                    notify("Signed in as ${user.name}")
                }
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun sendMobileOtp(
        context: Context,
        rawPhone: String,
        onSent: (phone: String, otp: String, provider: String, expiresAt: Long) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_isAuthLoading.value) return
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 10) {
            onError("कृपया सही 10-अंकों का मोबाइल नंबर दर्ज करें (Enter valid 10-digit mobile number)")
            return
        }
        val normalized = digits.takeLast(10)
        val settings = storeSettings.value
        if (settings.smsServiceOn && settings.smsBalance <= 0) {
            onError("SMS balance is 0. Please recharge SMS credits in Admin Settings Step 4.")
            return
        }
        viewModelScope.launch {
            _isAuthLoading.value = true
            try {
                val otp = kotlin.random.Random.nextInt(100000, 999999).toString()
                val updatedSettings = repo.consumeOneSmsCredit()
                val provider = updatedSettings.verificationProvider
                if (updatedSettings.authNotificationOn) {
                    ShareAndExportUtils.showLocalNotification(
                        context = context,
                        title = "GYANVI DRESSES — Login OTP",
                        body = "Your verification OTP is $otp (via $provider). Valid for 5 minutes."
                    )
                }
                val expiresAt = System.currentTimeMillis() + 5 * 60 * 1000L
                onSent(normalized, otp, provider, expiresAt)
                notify("OTP sent to +91 $normalized via $provider")
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun verifyMobileOtp(
        phone: String,
        enteredOtp: String,
        expectedOtp: String,
        expiresAt: Long,
        name: String,
        onError: (String) -> Unit
    ) {
        if (_isAuthLoading.value) return
        val cleanOtp = enteredOtp.trim()
        if (cleanOtp.length != 6) {
            onError("Please enter the 6-digit OTP")
            return
        }
        if (System.currentTimeMillis() > expiresAt) {
            onError("OTP expired. Please tap Resend OTP.")
            return
        }
        if (cleanOtp != expectedOtp) {
            onError("Invalid OTP. Please check and try again.")
            return
        }
        viewModelScope.launch {
            _isAuthLoading.value = true
            try {
                val user = repo.loginOrRegisterWithPhoneOtp(phone, name)
                _loggedInUserId.value = user.id
                _appMode.value = if (user.role == "ADMIN") AppMode.ADMIN_PANEL else AppMode.USER_APP
                notify("Verified! Welcome ${user.name}")
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun signInWithGoogleUser(fbUser: FirebaseUser) {
        if (_isAuthLoading.value) return
        viewModelScope.launch {
            _isAuthLoading.value = true
            _syncUiState.value = UiState.Loading
            try {
                val user = repo.loginOrSyncGoogleUser(
                    firebaseUid = fbUser.uid,
                    name = fbUser.displayName.orEmpty(),
                    email = fbUser.email.orEmpty()
                )
                if (user.isBlocked) {
                    notify("Account is blocked by Admin. Contact Gyanvi Support.")
                    return@launch
                }
                _loggedInUserId.value = user.id
                _appMode.value = if (user.role == "ADMIN") AppMode.ADMIN_PANEL else AppMode.USER_APP
                _syncUiState.value = UiState.Success(Unit)
                notify("Signed in with Google: ${user.name}")
            } catch (e: Exception) {
                _syncUiState.value = UiState.Error(e.localizedMessage ?: "Cloud sync error")
                notify(e.localizedMessage ?: "Google sign-in sync failed")
            } finally {
                _isAuthLoading.value = false
            }
        }
    }

    fun logout(context: Context? = null) {
        _loggedInUserId.value = null
        _appMode.value = AppMode.USER_APP
        if (context != null && FirebaseAuthManager.isFirebaseAvailable(context)) {
            runCatching {
                val cm = CredentialManager.create(context)
                FirebaseAuthManager.signOut(cm, viewModelScope)
            }
        }
    }

    fun clearFilters() {
        searchQuery.value = ""
        selectedCategoryFilter.value = "ALL"
        selectedSubcategoryFilter.value = "ALL"
        selectedCollectionFilter.value = "ALL"
        selectedSizeFilter.value = "ALL"
        codOnlyFilter.value = false
        productSort.value = ProductSort.NEWEST
    }

    fun addToCart(
        product: ProductEntity,
        sizeName: String,
        sizeNumber: String,
        colour: String,
        quantity: Int,
        note: String,
        mediaUri: String,
        youtubeBucketLink: String
    ) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.addToCart(uid, product, sizeName, sizeNumber, colour, quantity, note, mediaUri, youtubeBucketLink)
            notify("${product.name} added to cart")
        }
    }

    fun updateCartItem(item: CartItemEntity) {
        viewModelScope.launch {
            if (item.quantity <= 0) repo.deleteCartItem(item) else repo.updateCartItem(item)
        }
    }

    fun deleteCartItem(item: CartItemEntity) {
        viewModelScope.launch { repo.deleteCartItem(item) }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        paymentMode: String,
        coupon: CouponEntity?,
        onResult: (Result<OrderEntity>) -> Unit
    ) {
        val user = currentUser.value ?: return
        val items = cartItems.value
        val prodMap = products.value.associateBy { it.id }
        val settings = storeSettings.value
        viewModelScope.launch {
            val res = repo.placeOrder(
                user = user,
                cartItems = items,
                productsMap = prodMap,
                customerName = customerName,
                customerPhone = customerPhone,
                address = address,
                city = city,
                state = state,
                country = country,
                pincode = pincode,
                paymentMode = paymentMode,
                coupon = coupon,
                settings = settings
            )
            res.onSuccess {
                notify("Order ${it.orderCode} placed successfully!")
            }.onFailure {
                notify(it.message ?: "Checkout error")
            }
            onResult(res)
        }
    }

    fun placeDirectOrder(
        product: ProductEntity,
        sizeName: String,
        sizeNumber: String,
        colour: String,
        quantity: Int,
        note: String,
        mediaUri: String,
        youtubeBucketLink: String,
        customerName: String,
        customerPhone: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        paymentMode: String,
        coupon: CouponEntity?,
        onResult: (Result<OrderEntity>) -> Unit
    ) {
        val user = currentUser.value ?: return
        val settings = storeSettings.value
        val directItem = CartItemEntity(
            userId = user.id,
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
        viewModelScope.launch {
            val res = repo.placeOrder(
                user = user,
                cartItems = listOf(directItem),
                productsMap = mapOf(product.id to product),
                customerName = customerName,
                customerPhone = customerPhone,
                address = address,
                city = city,
                state = state,
                country = country,
                pincode = pincode,
                paymentMode = paymentMode,
                coupon = coupon,
                settings = settings,
                clearCartAfterOrder = false
            )
            res.onSuccess {
                notify("Order ${it.orderCode} placed successfully!")
            }.onFailure {
                notify(it.message ?: "Checkout error")
            }
            onResult(res)
        }
    }

    fun placeWebCartOrder(
        items: List<CartItemEntity>,
        customerName: String,
        customerPhone: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        paymentMode: String,
        coupon: CouponEntity?,
        onResult: (Result<OrderEntity>) -> Unit = {}
    ) {
        val user = currentUser.value ?: return
        if (items.isEmpty()) return
        val prodMap = products.value.associateBy { it.id }
        val settings = storeSettings.value
        viewModelScope.launch {
            val res = repo.placeOrder(
                user = user,
                cartItems = items.map { it.copy(userId = user.id) },
                productsMap = prodMap,
                customerName = customerName,
                customerPhone = customerPhone,
                address = address,
                city = city,
                state = state,
                country = country,
                pincode = pincode,
                paymentMode = paymentMode,
                coupon = coupon,
                settings = settings,
                clearCartAfterOrder = false
            )
            res.onSuccess {
                notify("Website order ${it.orderCode} placed & synced!")
            }.onFailure {
                notify(it.message ?: "Website checkout error")
            }
            onResult(res)
        }
    }

    fun incrementShareCount(productName: String, product: ProductEntity? = null, channel: String = "WhatsApp") {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.incrementShareCount(uid, productName, product, channel)
            notify("Shared! +₹5 referral commission & share count updated")
        }
    }

    fun recordProductShare(product: ProductEntity, channel: String = "WhatsApp") {
        incrementShareCount(product.name, product, channel)
    }

    fun recordBatchProductShare(products: List<ProductEntity>, channel: String = "WhatsApp") {
        val uid = _loggedInUserId.value ?: return
        if (products.isEmpty()) return
        viewModelScope.launch {
            repo.recordBatchProductShare(uid, products, channel)
            notify("Shared ${products.size} products! +₹${products.size * 5} referral bonus")
        }
    }

    fun toggleWishlist(product: ProductEntity) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            val added = repo.toggleWishlist(uid, product)
            notify(if (added) "Added '${product.name}' to Wishlisted Products" else "Removed from Wishlisted Products")
        }
    }

    fun toggleFollowShop(shop: FollowedShopEntity) {
        viewModelScope.launch {
            val following = repo.toggleFollowShop(shop)
            notify(if (following) "Following ${shop.shopName}" else "Unfollowed ${shop.shopName}")
        }
    }

    fun updateUserAvatar(avatarUri: String) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.updateUserAvatar(uid, avatarUri)
            notify("Profile photo updated")
        }
    }

    fun setPreferredLanguage(language: String) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.updateUserLanguage(uid, language)
            notify("Language changed to $language")
        }
    }

    fun setUserNotificationsEnabled(enabled: Boolean) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.updateNotificationPreference(uid, enabled)
            notify(if (enabled) "Order & offer notifications enabled" else "Notifications muted")
        }
    }

    fun redeemReferralCode(code: String) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            val res = repo.redeemReferralCode(uid, code)
            notify(res.getOrElse { it.message ?: "Unable to redeem referral code" })
        }
    }

    fun addWalletMoney(amount: Double, method: String = "UPI Instant") {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            val res = repo.addWalletMoney(uid, amount, method)
            notify(res.getOrElse { it.message ?: "Failed to add money" })
        }
    }

    fun requestOrderRefund(order: OrderEntity, reason: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val res = repo.requestOrderRefund(user, order, reason)
            notify(res.getOrElse { it.message ?: "Unable to process refund" })
        }
    }

    fun submitAppRating(rating: Int, reviewText: String) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.submitAppRating(uid, rating, reviewText)
            notify("Thank you for rating Gyanvi Dresses $rating★!")
        }
    }

    fun registerSupplierHub(name: String, phone: String, city: String, gst: String, notes: String) {
        viewModelScope.launch {
            repo.registerSupplierHub(name, phone, city, gst, notes)
            notify("Supplier application submitted to Gyanvi Supplier Hub!")
        }
    }

    fun submitHelpTicket(subject: String, message: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repo.submitLead(user.name, user.phone, null, "SUPPORT [$subject]: $message")
            notify("Support ticket submitted! Our Help Centre team will contact you soon.")
        }
    }

    fun saveBankDetails(holder: String, accNo: String, ifsc: String, bankName: String, upi: String) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.saveBankDetails(uid, holder, accNo, ifsc, bankName, upi)
            notify("Bank & UPI details saved")
        }
    }

    fun requestWithdrawal(amount: Double) {
        val uid = _loggedInUserId.value ?: return
        val minLimit = storeSettings.value.minWithdrawalLimit
        viewModelScope.launch {
            val res = repo.requestWithdrawal(uid, amount, minLimit)
            notify(res.getOrElse { it.message ?: "Withdrawal failed" })
        }
    }

    fun requestTotalWithdrawal(amount: Double? = null, inlinePayoutHandle: String = "", context: Context? = null) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            val res = repo.requestTotalWithdrawal(uid, amount, inlinePayoutHandle)
            res.onSuccess { msg ->
                if (context != null && currentUser.value?.notificationsEnabled == true) {
                    ShareAndExportUtils.showLocalNotification(context, "Withdrawal Submitted", msg)
                }
                notify(msg)
            }.onFailure { err ->
                notify(err.message ?: "Total withdrawal failed")
            }
        }
    }

    fun adminCreditWallet(userId: Long, amount: Double, note: String) {
        viewModelScope.launch {
            repo.adminCreditWallet(userId, amount, note)
            notify("Credited ₹${amount.toInt()} to user wallet")
        }
    }

    fun updateUserCustomCollection(userId: Long, note: String) {
        viewModelScope.launch {
            repo.updateUserCustomCollection(userId, note)
            notify("Updated user custom collection")
        }
    }

    fun updateOrderStatus(order: OrderEntity, status: String, courier: String = order.courierName, awb: String = order.awbNumber) {
        viewModelScope.launch {
            repo.updateOrderStatus(order, status, courier, awb)
            notify("Order ${order.orderCode} -> $status")
        }
    }

    fun submitOrderReturnOrExchange(order: OrderEntity, isExchange: Boolean, reason: String, exchangeSize: String = "") {
        viewModelScope.launch {
            val res = repo.submitOrderReturnOrExchange(order, isExchange, reason, exchangeSize)
            notify(res.fold({ "${if (isExchange) "Exchange" else "Return"} requested for ${it.orderCode}" }, { it.message ?: "Request failed" }))
        }
    }

    fun approveReturnOrRtoRefund(order: OrderEntity, finalStatus: String) {
        viewModelScope.launch {
            val res = repo.approveReturnOrRtoRefund(order, finalStatus)
            notify(res.getOrElse { it.message ?: "Status update failed" })
        }
    }

    fun updateOrderCustomerInfo(order: OrderEntity) {
        viewModelScope.launch {
            repo.updateOrderCustomerInfo(order)
            notify("Customer order details updated")
        }
    }

    fun bulkAcceptPendingOrders() {
        viewModelScope.launch {
            repo.bulkAcceptPendingOrders()
            notify("All pending orders accepted!")
        }
    }

    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            repo.saveProduct(product)
            notify("Product '${product.name}' published to App & Website")
        }
    }

    fun saveMultipleProducts(products: List<ProductEntity>, groupNote: String = "") {
        viewModelScope.launch {
            val savedCount = repo.saveMultipleProducts(products)
            if (savedCount > 0) {
                val suffix = if (groupNote.isNotBlank()) " ($groupNote)" else ""
                notify("Published $savedCount products/variants$suffix!")
            }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repo.deleteProduct(product)
            notify("Product deleted")
        }
    }

    fun importThirdPartyProducts(platform: String) {
        viewModelScope.launch {
            repo.importThirdPartyProducts(platform)
            notify("Imported catalog from $platform & synced to App + Website")
        }
    }

    fun importCatalogFromText(platform: String, rawText: String, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val res = repo.importCatalogFromText(platform, rawText)
            res.onSuccess { count ->
                val msg = "Imported $count dresses from $platform to App & Website!"
                notify(msg)
                onDone(true, msg)
            }.onFailure { err ->
                val msg = err.message ?: "Unable to parse CSV/JSON catalog"
                notify(msg)
                onDone(false, msg)
            }
        }
    }

    fun saveCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repo.saveCategory(category)
            notify("Category '${category.name}' saved")
        }
    }

    fun saveCategoryWithOptionalSubcategory(
        category: CategoryEntity,
        subcategoryName: String,
        alsoCollection: Boolean = false
    ) {
        viewModelScope.launch {
            repo.saveCategoryWithOptionalSubcategory(category, subcategoryName, alsoCollection)
            notify("Category '${category.name}' saved")
        }
    }

    fun updateUserProfile(
        name: String,
        email: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String
    ) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.updateUserProfile(uid, name, email, address, city, state, country, pincode)
            notify("Profile & address updated")
        }
    }

    fun updateFullProfile(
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
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.updateFullProfile(
                userId = uid,
                name = name,
                phone = phone,
                email = email,
                gender = gender,
                languagesSpoken = languagesSpoken,
                address = address,
                city = city,
                state = state,
                country = country,
                pincode = pincode,
                businessName = businessName,
                bio = bio,
                dob = dob
            )
            notify("Profile information saved!")
        }
    }

    fun updateDeliveryLocation(city: String, pincode: String) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.updateDeliveryLocation(uid, city, pincode)
            notify("Delivering to ${city.trim()} - ${pincode.trim()}")
        }
    }

    fun setIncludeTextAsImage(enabled: Boolean) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.updateIncludeTextAsImage(uid, enabled)
            notify(
                if (enabled) "Share images will include product details"
                else "Share images will send clean dress photo only"
            )
        }
    }

    fun deleteCurrentAccount() {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.deleteUserAccount(uid)
            _loggedInUserId.value = null
            _appMode.value = AppMode.USER_APP
            notify("Your account and saved data have been deleted.")
        }
    }

    fun recordProductView(product: ProductEntity) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.recordProductView(uid, product)
        }
    }

    fun sendInviteToContact(contact: InviteContactEntity) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            val isNew = repo.sendInviteToContact(uid, contact)
            notify(
                if (isNew) "WhatsApp invite sent to ${contact.contactName}! Milestone progress updated."
                else "Re-shared invite with ${contact.contactName}"
            )
        }
    }

    fun addInviteContact(name: String, phone: String) {
        val uid = _loggedInUserId.value ?: return
        if (name.isBlank() || phone.filter { it.isDigit() }.length < 10) {
            notify("Enter a valid friend name and 10-digit mobile number")
            return
        }
        viewModelScope.launch {
            repo.addInviteContact(uid, name, phone)
            notify("${name.trim()} added to invite list")
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repo.deleteCategory(category)
            notify("Category deleted")
        }
    }

    fun saveSubcategory(sub: SubcategoryEntity) {
        viewModelScope.launch {
            repo.saveSubcategory(sub)
            notify("Subcategory '${sub.name}' saved")
        }
    }

    fun deleteSubcategory(sub: SubcategoryEntity) {
        viewModelScope.launch { repo.deleteSubcategory(sub) }
    }

    fun saveCollection(col: CollectionEntity) {
        viewModelScope.launch {
            repo.saveCollection(col)
            notify("Collection '${col.name}' saved")
        }
    }

    fun deleteCollection(col: CollectionEntity) {
        viewModelScope.launch { repo.deleteCollection(col) }
    }

    fun saveBanner(banner: BannerEntity) {
        viewModelScope.launch {
            repo.saveBanner(banner)
            notify("Banner published")
        }
    }

    fun deleteBanner(banner: BannerEntity) {
        viewModelScope.launch { repo.deleteBanner(banner) }
    }

    fun saveCoupon(coupon: CouponEntity) {
        viewModelScope.launch {
            repo.saveCoupon(coupon)
            notify("Coupon ${coupon.code} saved")
        }
    }

    fun deleteCoupon(coupon: CouponEntity) {
        viewModelScope.launch { repo.deleteCoupon(coupon) }
    }

    fun submitReview(
        product: ProductEntity,
        reviewerName: String,
        rating: Int,
        title: String,
        message: String,
        imageUri: String,
        dateText: String = ""
    ) {
        viewModelScope.launch {
            repo.submitReview(product, reviewerName, rating, title, message, imageUri, dateText)
            notify("Review published")
        }
    }

    fun deleteReview(review: ReviewEntity) {
        viewModelScope.launch {
            repo.deleteReview(review)
            notify("Review deleted")
        }
    }

    fun submitLead(name: String, phone: String, product: ProductEntity?, message: String) {
        viewModelScope.launch {
            repo.submitLead(name, phone, product, message)
            notify("Enquiry sent to Gyanvi Boutique!")
        }
    }

    fun updateLead(lead: LeadEntity) {
        viewModelScope.launch { repo.updateLead(lead) }
    }

    fun deleteLead(lead: LeadEntity) {
        viewModelScope.launch {
            repo.deleteLead(lead)
            notify("Lead deleted")
        }
    }

    fun saveCourier(courier: CourierEntity) {
        viewModelScope.launch {
            repo.saveCourier(courier)
            notify("Courier '${courier.name}' saved")
        }
    }

    fun deleteCourier(courier: CourierEntity) {
        viewModelScope.launch { repo.deleteCourier(courier) }
    }

    fun saveSupplier(supplier: SupplierEntity) {
        viewModelScope.launch {
            repo.saveSupplier(supplier)
            notify("Supplier saved")
        }
    }

    fun deleteSupplier(supplier: SupplierEntity) {
        viewModelScope.launch { repo.deleteSupplier(supplier) }
    }

    fun approveWithdrawal(tx: WalletTransactionEntity) {
        viewModelScope.launch {
            repo.approveWithdrawal(tx)
            notify("Withdrawal marked paid")
        }
    }

    fun publishCampaign(context: Context, campaign: CampaignNotificationEntity) {
        viewModelScope.launch {
            repo.saveCampaign(campaign)
            if (campaign.appNotificationOn) {
                ShareAndExportUtils.showLocalNotification(context, campaign.title, campaign.body)
            }
            notify("Campaign notification sent!")
        }
    }

    fun deleteCampaign(campaign: CampaignNotificationEntity) {
        viewModelScope.launch { repo.deleteCampaign(campaign) }
    }

    fun saveCampaignGroup(name: String, urlLink: String) {
        if (name.isBlank() || urlLink.isBlank()) return
        viewModelScope.launch {
            repo.saveCampaignGroup(name, urlLink)
            notify("Campaign Group '${name.trim()}' created!")
        }
    }

    fun deleteCampaignGroup(group: CampaignGroupEntity) {
        viewModelScope.launch {
            repo.deleteCampaignGroup(group)
            notify("Campaign group deleted")
        }
    }

    fun saveStoreSettings(settings: StoreSettingsEntity) {
        viewModelScope.launch {
            repo.saveStoreSettings(settings)
            notify("Store settings updated")
        }
    }

    fun buyMoreSms(qty: Int) {
        viewModelScope.launch {
            repo.buyMoreSms(qty)
            notify("Purchased +$qty SMS credits!")
        }
    }

    // Delivery Addresses CRUD
    fun saveDeliveryAddress(address: DeliveryAddressEntity) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.saveDeliveryAddress(address.copy(userId = uid))
            notify("Delivery address '${address.label}' saved!")
        }
    }

    fun setDefaultDeliveryAddress(address: DeliveryAddressEntity) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.setDefaultDeliveryAddress(uid, address)
            notify("Default address updated to ${address.label}")
        }
    }

    fun deleteDeliveryAddress(address: DeliveryAddressEntity) {
        viewModelScope.launch {
            repo.deleteDeliveryAddress(address)
            notify("Address removed")
        }
    }

    // Masked Payment Vault CRUD
    fun savePaymentMethod(method: SavedPaymentMethodEntity) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.savePaymentMethod(method.copy(userId = uid))
            notify("Payment method '${method.label}' saved safely!")
        }
    }

    fun setDefaultPaymentMethod(method: SavedPaymentMethodEntity) {
        val uid = _loggedInUserId.value ?: return
        viewModelScope.launch {
            repo.setDefaultPaymentMethod(uid, method)
            notify("${method.label} set as default")
        }
    }

    fun deletePaymentMethod(method: SavedPaymentMethodEntity) {
        viewModelScope.launch {
            repo.deletePaymentMethod(method)
            notify("Payment method deleted")
        }
    }

    // Seller Panel & KYC Moderation
    fun saveSellerProfile(seller: SellerProfileEntity) {
        val uid = _loggedInUserId.value ?: 1L
        val targetUid = if (seller.userId > 0L) seller.userId else uid
        viewModelScope.launch {
            repo.saveSellerProfile(seller.copy(userId = targetUid))
            notify("Seller store '${seller.storeName}' saved!")
        }
    }

    fun updateSellerKycStatus(seller: SellerProfileEntity, status: String, commissionPct: Double) {
        viewModelScope.launch {
            repo.updateSellerKycStatus(seller, status, commissionPct)
            notify("Seller '${seller.storeName}' marked $status")
        }
    }

    fun deleteSellerProfile(seller: SellerProfileEntity) {
        viewModelScope.launch {
            repo.deleteSellerProfile(seller)
            notify("Seller KYC '${seller.storeName}' deleted")
        }
    }

    // Price Control & Product Moderation
    fun updateProductPriceSingle(product: ProductEntity, newPrice: Double, newStrikePrice: Double, reason: String) {
        val actor = currentUser.value?.name ?: "Admin"
        viewModelScope.launch {
            repo.updateProductPriceSingle(product, newPrice, newStrikePrice, reason, actor)
            notify("Price updated to ₹${newPrice.toInt()} & logged")
        }
    }

    fun bulkAdjustProductPrices(categoryFilter: String, mode: String, value: Double, reason: String) {
        val actor = currentUser.value?.name ?: "Admin"
        viewModelScope.launch {
            val count = repo.bulkAdjustProductPrices(categoryFilter, mode, value, reason, actor)
            notify("Bulk updated prices on $count products")
        }
    }

    fun updateProductApproval(product: ProductEntity, approvalStatus: String) {
        viewModelScope.launch {
            repo.updateProductApproval(product, approvalStatus)
            notify("${product.name} marked $approvalStatus")
        }
    }

    // 12-Stage Delivery Partner Tracking & OTP Verification
    fun advanceOrderTrackingStage12(
        order: OrderEntity,
        targetStage: Int,
        locationText: String,
        lat: Double,
        lng: Double,
        enteredOtp: String? = null,
        onResult: (Result<OrderEntity>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repo.advanceOrderTrackingStage12(order, targetStage, locationText, lat, lng, enteredOtp)
            res.onSuccess {
                notify("Order ${order.orderCode} updated to Stage ${it.trackingStage12}/12")
            }.onFailure {
                notify(it.message ?: "Unable to update delivery stage")
            }
            onResult(res)
        }
    }

    // Financial & Expense Ledger
    fun saveExpenseEntry(entry: ExpenseEntryEntity) {
        viewModelScope.launch {
            repo.saveExpenseEntry(entry)
            notify("Expense '${entry.title}' recorded")
        }
    }

    fun deleteExpenseEntry(entry: ExpenseEntryEntity) {
        viewModelScope.launch {
            repo.deleteExpenseEntry(entry)
            notify("Expense removed")
        }
    }

    // Support Chat
    fun sendSupportMessage(subject: String, message: String, targetUserId: Long? = null, asSupport: Boolean = false) {
        val uid = targetUserId ?: _loggedInUserId.value ?: return
        val sender = currentUser.value?.name ?: "Buyer"
        if (message.isBlank()) return
        viewModelScope.launch {
            repo.sendSupportMessage(
                userId = uid,
                senderName = if (asSupport) "Gyanvi Support" else sender,
                senderRole = if (asSupport) "SUPPORT" else "BUYER",
                subject = subject,
                message = message
            )
            notify(if (asSupport) "Reply sent to buyer" else "Support message sent!")
        }
    }

    fun resolveSupportTicket(msg: ChatMessageEntity) {
        viewModelScope.launch {
            repo.resolveSupportTicket(msg)
            notify("Ticket marked RESOLVED")
        }
    }

    // Admin Master Control (RBAC + User Block)
    fun updateUserAccessControl(user: UserEntity, role: String, staffRole: String, isBlocked: Boolean) {
        viewModelScope.launch {
            val res = repo.updateUserAccessControl(user, role, staffRole, isBlocked)
            notify(res.fold({ "Updated access for ${user.name}" }, { it.message ?: "Action blocked" }))
        }
    }

    // Product Returns & Customer Return Service
    fun submitProductReturnTicket(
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
        videoUris: List<String>,
        context: Context? = null,
        onSubmitted: (ProductReturnTicketEntity) -> Unit = {}
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val res = repo.submitProductReturnTicket(
                user = user,
                order = order,
                productSummary = productSummary,
                serviceType = serviceType,
                returnReason = returnReason,
                otherOptionDetails = otherOptionDetails,
                trackingNumber = trackingNumber,
                awbNumber = awbNumber,
                courierName = courierName,
                pickupAddress = pickupAddress,
                imageUris = imageUris,
                videoUris = videoUris
            )
            res.onSuccess { ticket ->
                if (context != null && user.notificationsEnabled) {
                    ShareAndExportUtils.showLocalNotification(
                        context = context,
                        title = "Return Ticket ${ticket.ticketNumber} Raised",
                        body = "Track: ${ticket.trackingNumber} | AWB: ${ticket.awbNumber} (${ticket.orderCode})"
                    )
                }
                notify("Return ticket ${ticket.ticketNumber} raised! Track: ${ticket.trackingNumber}")
                onSubmitted(ticket)
            }.onFailure { err ->
                notify(err.message ?: "Unable to raise return ticket")
            }
        }
    }

    fun updateProductReturnTicket(
        ticket: ProductReturnTicketEntity,
        trackingNumber: String = ticket.trackingNumber,
        awbNumber: String = ticket.awbNumber,
        courierName: String = ticket.courierName,
        otherOptionDetails: String = ticket.otherOptionDetails,
        imageUris: List<String>? = null,
        videoUris: List<String>? = null,
        ticketStatus: String = ticket.ticketStatus,
        supportReply: String = ticket.supportReply
    ) {
        viewModelScope.launch {
            val updated = repo.updateProductReturnTicket(
                ticket = ticket,
                trackingNumber = trackingNumber,
                awbNumber = awbNumber,
                courierName = courierName,
                otherOptionDetails = otherOptionDetails,
                imageUris = imageUris,
                videoUris = videoUris,
                ticketStatus = ticketStatus,
                supportReply = supportReply
            )
            notify("Return ticket ${updated.ticketNumber} updated (${updated.ticketStatus})")
        }
    }

    fun deleteProductReturnTicket(ticket: ProductReturnTicketEntity) {
        viewModelScope.launch {
            repo.deleteProductReturnTicket(ticket)
            notify("Return ticket ${ticket.ticketNumber} deleted")
        }
    }

    // Seller Return/RTO Claims, Tracking & Help Center
    fun submitSellerReturnClaim(
        sellerId: Long,
        issueCategory: String,
        issueTitle: String,
        description: String,
        callbackPhone: String,
        order: OrderEntity?,
        customOrderCode: String = "",
        productName: String = "",
        categoryName: String = "",
        trackingNumber: String = "",
        awbNumber: String = "",
        courierName: String = "Shiprocket Express",
        returnType: String = "CUSTOMER_RETURN",
        rtoStatus: String = "IN_TRANSIT",
        weightGrams: Int = 450,
        otherDetails: String = "",
        imageUris: List<String> = emptyList(),
        videoUris: List<String> = emptyList(),
        helpfulVote: String = "",
        context: Context? = null,
        onSubmitted: (SellerReturnClaimEntity) -> Unit = {}
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val res = repo.submitSellerReturnClaim(
                user = user,
                sellerId = sellerId,
                issueCategory = issueCategory,
                issueTitle = issueTitle,
                description = description,
                callbackPhone = callbackPhone,
                order = order,
                customOrderCode = customOrderCode,
                productName = productName,
                categoryName = categoryName,
                trackingNumber = trackingNumber,
                awbNumber = awbNumber,
                courierName = courierName,
                returnType = returnType,
                rtoStatus = rtoStatus,
                weightGrams = weightGrams,
                otherDetails = otherDetails,
                imageUris = imageUris,
                videoUris = videoUris,
                helpfulVote = helpfulVote
            )
            res.onSuccess { claim ->
                if (context != null && user.notificationsEnabled) {
                    ShareAndExportUtils.showLocalNotification(
                        context = context,
                        title = "Seller Claim ${claim.claimNumber} Created",
                        body = "${claim.issueTitle} • AWB: ${claim.awbNumber} • Response within 1 day"
                    )
                }
                notify("Ticket ${claim.claimNumber} submitted! Track in Claim Tracking.")
                onSubmitted(claim)
            }.onFailure { err ->
                notify(err.message ?: "Unable to submit claim")
            }
        }
    }

    fun updateSellerReturnClaim(
        claim: SellerReturnClaimEntity,
        claimStatus: String = claim.claimStatus,
        rtoStatus: String = claim.rtoStatus,
        compensationAmount: Double = claim.compensationAmount,
        adminReply: String = claim.adminReply
    ) {
        viewModelScope.launch {
            val updated = repo.updateSellerReturnClaim(
                claim = claim,
                claimStatus = claimStatus,
                rtoStatus = rtoStatus,
                compensationAmount = compensationAmount,
                adminReply = adminReply
            )
            notify("Claim ${updated.claimNumber} updated (${updated.claimStatus})")
        }
    }

    fun deleteSellerReturnClaim(claim: SellerReturnClaimEntity) {
        viewModelScope.launch {
            repo.deleteSellerReturnClaim(claim)
            notify("Claim ${claim.claimNumber} deleted")
        }
    }

    fun updateOrderReturnRtoStage(order: OrderEntity, nextOrderStatus: String, trackingNote: String = "") {
        viewModelScope.launch {
            val updated = repo.updateOrderReturnRtoStage(order, nextOrderStatus, trackingNote)
            notify("Order ${updated.orderCode} -> ${updated.orderStatus}")
        }
    }

    fun recordHelpArticleFeedback(topic: String, helpful: Boolean, optOutRequested: Boolean = false) {
        viewModelScope.launch {
            repo.logHelpArticleFeedback(topic, helpful, optOutRequested)
            notify(
                if (optOutRequested) "Wrong/Defective Returns opt-out preference recorded"
                else if (helpful) "Thank you for your feedback!"
                else "Feedback noted — tap Raise a Ticket for 1-day support."
            )
        }
    }

    // Gemini AI Stylist (Streaming + Multimodal Vision via Firebase AI Logic)
    fun askGeminiStylist(question: String, imageUri: Uri? = null) {
        val trimmed = question.trim()
        if (trimmed.isBlank() && imageUri == null) {
            _geminiStylistState.value = GeminiUiState.Error("Please enter a style question or pick a dress photo.")
            return
        }
        val effectiveQuestion = if (trimmed.isNotBlank()) trimmed else {
            "Suggest matching outfits, color combinations, and styling ideas from Gyanvi Dresses for the dress in this photo."
        }
        stylistJob?.cancel()
        stylistJob = viewModelScope.launch {
            _geminiStylistState.value = GeminiUiState.Loading
            val accumulated = StringBuilder()
            try {
                val bitmap = if (imageUri != null) {
                    GeminiAiService.decodeScaledBitmapForGemini(getApplication(), imageUri)
                } else {
                    null
                }
                val prompt = GeminiAiService.buildStylistPrompt(
                    userQuestion = effectiveQuestion,
                    storeName = storeSettings.value.storeName,
                    catalogProducts = products.value,
                    preferredLanguage = currentUser.value?.preferredLanguage ?: "English"
                )
                withTimeout(60_000L) {
                    GeminiAiService.streamStylistAdvice(prompt, bitmap).collect { chunk ->
                        accumulated.append(chunk)
                        _geminiStylistState.value = GeminiUiState.Streaming(accumulated.toString())
                    }
                }
                if (accumulated.isNotBlank()) {
                    _geminiStylistState.value = GeminiUiState.Success(accumulated.toString())
                } else {
                    _geminiStylistState.value = GeminiUiState.Error("Gemini returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("GyanviAiViewModel", "Gemini stylist generation timed out", e)
                _geminiStylistState.value = GeminiUiState.Error("Generation timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GyanviAiViewModel", "Gemini stylist generation failed", e)
                _geminiStylistState.value = GeminiUiState.Error(
                    e.localizedMessage ?: "Unable to connect to Gemini AI."
                )
            }
        }
    }

    fun resetGeminiStylist() {
        stylistJob?.cancel()
        _geminiStylistState.value = GeminiUiState.Idle
    }

    // Gemini Structured JSON Product Description Generator (for Admin / Seller)
    fun generateAiProductCopy(
        name: String,
        category: String,
        subcategory: String,
        colour: String,
        fabric: String,
        priceInr: Double,
        onSuccess: (GeneratedProductCopy) -> Unit
    ) {
        val cleanName = name.trim().ifBlank { subcategory.trim() }
        if (cleanName.isBlank()) {
            _geminiCopyState.value = GeminiUiState.Error("Enter a product name before generating an AI description.")
            return
        }
        copyJob?.cancel()
        copyJob = viewModelScope.launch {
            _geminiCopyState.value = GeminiUiState.Loading
            try {
                val generated = GeminiAiService.generateStructuredProductCopy(
                    name = cleanName,
                    category = category,
                    subcategory = subcategory,
                    colour = colour,
                    fabric = fabric,
                    priceInr = priceInr
                )
                val formatted = generated.toFormattedProductDescription()
                _geminiCopyState.value = GeminiUiState.Success(formatted)
                onSuccess(generated)
            } catch (e: TimeoutCancellationException) {
                Log.e("GyanviAiViewModel", "Gemini structured product copy timed out", e)
                _geminiCopyState.value = GeminiUiState.Error("AI description timed out after 60 seconds. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("GyanviAiViewModel", "Gemini structured product copy failed", e)
                _geminiCopyState.value = GeminiUiState.Error(
                    e.localizedMessage ?: "Failed to generate product description."
                )
            }
        }
    }

    fun resetGeminiCopyState() {
        copyJob?.cancel()
        _geminiCopyState.value = GeminiUiState.Idle
    }
}
