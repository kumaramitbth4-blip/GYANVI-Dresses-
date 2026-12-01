package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GyanviDao {
    // Users
    @Query("SELECT * FROM users ORDER BY id ASC")
    fun observeUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUserById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Query("SELECT * FROM users WHERE phone = :phoneOrEmail OR LOWER(email) = LOWER(:phoneOrEmail) LIMIT 1")
    suspend fun findUserByLogin(phoneOrEmail: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity): Long

    @Update
    suspend fun updateUser(user: UserEntity)

    // Categories & Subcategories & Collections
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("SELECT * FROM subcategories ORDER BY id ASC")
    fun observeSubcategories(): Flow<List<SubcategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubcategory(subcategory: SubcategoryEntity): Long

    @Update
    suspend fun updateSubcategory(subcategory: SubcategoryEntity)

    @Delete
    suspend fun deleteSubcategory(subcategory: SubcategoryEntity)

    @Query("UPDATE subcategories SET categoryName = :newName WHERE categoryId = :categoryId")
    suspend fun updateSubcategoryParentName(categoryId: Long, newName: String)

    @Query("SELECT * FROM collections ORDER BY id DESC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: CollectionEntity): Long

    @Update
    suspend fun updateCollection(collection: CollectionEntity)

    @Delete
    suspend fun deleteCollection(collection: CollectionEntity)

    // Products
    @Query("SELECT * FROM products ORDER BY id DESC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    // Banners & Coupons
    @Query("SELECT * FROM banners ORDER BY id DESC")
    fun observeBanners(): Flow<List<BannerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBanner(banner: BannerEntity): Long

    @Delete
    suspend fun deleteBanner(banner: BannerEntity)

    @Query("SELECT * FROM coupons ORDER BY id DESC")
    fun observeCoupons(): Flow<List<CouponEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoupon(coupon: CouponEntity): Long

    @Update
    suspend fun updateCoupon(coupon: CouponEntity)

    @Delete
    suspend fun deleteCoupon(coupon: CouponEntity)

    // Cart
    @Query("SELECT * FROM cart_items WHERE userId = :userId ORDER BY id DESC")
    fun observeCart(userId: Long): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE userId = :userId")
    suspend fun getCartList(userId: Long): List<CartItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItem(item: CartItemEntity): Long

    @Update
    suspend fun updateCartItem(item: CartItemEntity)

    @Delete
    suspend fun deleteCartItem(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE userId = :userId")
    suspend fun clearCart(userId: Long)

    // Orders
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserOrders(userId: Long): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id LIMIT 1")
    suspend fun getOrderById(id: Long): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity): Long

    @Update
    suspend fun updateOrder(order: OrderEntity)

    @Query("UPDATE orders SET orderStatus = 'ACCEPTED', updatedAt = :now WHERE orderStatus = 'PENDING'")
    suspend fun bulkAcceptPendingOrders(now: Long = System.currentTimeMillis())

    // Reviews
    @Query("SELECT * FROM reviews ORDER BY createdAt DESC")
    fun observeReviews(): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity): Long

    @Delete
    suspend fun deleteReview(review: ReviewEntity)

    // Leads
    @Query("SELECT * FROM leads ORDER BY createdAt DESC")
    fun observeLeads(): Flow<List<LeadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLead(lead: LeadEntity): Long

    @Update
    suspend fun updateLead(lead: LeadEntity)

    @Delete
    suspend fun deleteLead(lead: LeadEntity)

    // Couriers
    @Query("SELECT * FROM couriers ORDER BY isDefault DESC, id ASC")
    fun observeCouriers(): Flow<List<CourierEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourier(courier: CourierEntity): Long

    @Update
    suspend fun updateCourier(courier: CourierEntity)

    @Delete
    suspend fun deleteCourier(courier: CourierEntity)

    // Suppliers
    @Query("SELECT * FROM suppliers ORDER BY id DESC")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Delete
    suspend fun deleteSupplier(supplier: SupplierEntity)

    // Wallet Transactions
    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC")
    fun observeTransactions(): Flow<List<WalletTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTransactionEntity): Long

    @Update
    suspend fun updateTransaction(tx: WalletTransactionEntity)

    // Campaigns
    @Query("SELECT * FROM campaign_notifications ORDER BY createdAt DESC")
    fun observeCampaigns(): Flow<List<CampaignNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampaign(campaign: CampaignNotificationEntity): Long

    @Delete
    suspend fun deleteCampaign(campaign: CampaignNotificationEntity)

    // Campaign Groups
    @Query("SELECT * FROM campaign_groups ORDER BY id DESC")
    fun observeCampaignGroups(): Flow<List<CampaignGroupEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCampaignGroup(group: CampaignGroupEntity): Long

    @Delete
    suspend fun deleteCampaignGroup(group: CampaignGroupEntity)

    // Activity Logs
    @Query("SELECT * FROM activity_logs ORDER BY createdAt DESC LIMIT 100")
    fun observeActivityLogs(): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity): Long

    // Store Settings
    @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
    fun observeStoreSettings(): Flow<StoreSettingsEntity?>

    @Query("SELECT * FROM store_settings WHERE id = 1 LIMIT 1")
    suspend fun getStoreSettings(): StoreSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveStoreSettings(settings: StoreSettingsEntity)

    // Wishlists
    @Query("SELECT * FROM wishlists WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeWishlist(userId: Long): Flow<List<WishlistEntity>>

    @Query("SELECT * FROM wishlists WHERE userId = :userId AND productId = :productId LIMIT 1")
    suspend fun findWishlistItem(userId: Long, productId: Long): WishlistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlist(item: WishlistEntity): Long

    @Delete
    suspend fun deleteWishlist(item: WishlistEntity)

    // Shared Products
    @Query("SELECT * FROM shared_products WHERE userId = :userId ORDER BY sharedAt DESC")
    fun observeSharedProducts(userId: Long): Flow<List<SharedProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSharedProduct(item: SharedProductEntity): Long

    // Followed Shops
    @Query("SELECT * FROM followed_shops WHERE userId = :userId ORDER BY isFollowing DESC, id ASC")
    fun observeFollowedShops(userId: Long): Flow<List<FollowedShopEntity>>

    @Query("SELECT COUNT(*) FROM followed_shops WHERE userId = :userId")
    suspend fun getFollowedShopsCount(userId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowedShops(shops: List<FollowedShopEntity>)

    @Update
    suspend fun updateFollowedShop(shop: FollowedShopEntity)

    // Refund Requests
    @Query("SELECT * FROM refund_requests WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeRefundRequests(userId: Long): Flow<List<RefundRequestEntity>>

    @Query("SELECT * FROM refund_requests WHERE orderId = :orderId LIMIT 1")
    suspend fun findRefundForOrder(orderId: Long): RefundRequestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRefundRequest(request: RefundRequestEntity): Long

    // Viewed Products
    @Query("SELECT * FROM viewed_products WHERE userId = :userId ORDER BY viewedAt DESC")
    fun observeViewedProducts(userId: Long): Flow<List<ViewedProductEntity>>

    @Query("SELECT * FROM viewed_products WHERE userId = :userId AND productId = :productId LIMIT 1")
    suspend fun findViewedProduct(userId: Long, productId: Long): ViewedProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertViewedProduct(item: ViewedProductEntity): Long

    @Update
    suspend fun updateViewedProduct(item: ViewedProductEntity)

    // Invite Contacts
    @Query("SELECT * FROM invite_contacts WHERE userId = :userId ORDER BY invited ASC, id ASC")
    fun observeInviteContacts(userId: Long): Flow<List<InviteContactEntity>>

    @Query("SELECT COUNT(*) FROM invite_contacts WHERE userId = :userId")
    suspend fun getInviteContactsCount(userId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInviteContacts(contacts: List<InviteContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInviteContact(contact: InviteContactEntity): Long

    @Update
    suspend fun updateInviteContact(contact: InviteContactEntity)

    // Account Deletion Cascade
    @Query("DELETE FROM wishlists WHERE userId = :userId")
    suspend fun deleteWishlistsByUser(userId: Long)

    @Query("DELETE FROM shared_products WHERE userId = :userId")
    suspend fun deleteSharedProductsByUser(userId: Long)

    @Query("DELETE FROM viewed_products WHERE userId = :userId")
    suspend fun deleteViewedProductsByUser(userId: Long)

    @Query("DELETE FROM followed_shops WHERE userId = :userId")
    suspend fun deleteFollowedShopsByUser(userId: Long)

    @Query("DELETE FROM invite_contacts WHERE userId = :userId")
    suspend fun deleteInviteContactsByUser(userId: Long)

    @Query("DELETE FROM refund_requests WHERE userId = :userId")
    suspend fun deleteRefundRequestsByUser(userId: Long)

    @Query("DELETE FROM product_return_tickets WHERE userId = :userId")
    suspend fun deleteReturnTicketsByUser(userId: Long)

    @Query("DELETE FROM seller_return_claims WHERE userId = :userId")
    suspend fun deleteSellerReturnClaimsByUser(userId: Long)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: Long)

    // Price History
    @Query("SELECT * FROM price_history ORDER BY createdAt DESC LIMIT 150")
    fun observePriceHistory(): Flow<List<PriceHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPriceHistory(entry: PriceHistoryEntity): Long

    // Delivery Addresses
    @Query("SELECT * FROM delivery_addresses ORDER BY isDefault DESC, id DESC")
    fun observeAllDeliveryAddresses(): Flow<List<DeliveryAddressEntity>>

    @Query("SELECT * FROM delivery_addresses WHERE userId = :userId ORDER BY isDefault DESC, id DESC")
    fun observeDeliveryAddresses(userId: Long): Flow<List<DeliveryAddressEntity>>

    @Query("SELECT COUNT(*) FROM delivery_addresses WHERE userId = :userId")
    suspend fun getDeliveryAddressCount(userId: Long): Int

    @Query("UPDATE delivery_addresses SET isDefault = 0 WHERE userId = :userId")
    suspend fun clearDefaultAddresses(userId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeliveryAddress(address: DeliveryAddressEntity): Long

    @Update
    suspend fun updateDeliveryAddress(address: DeliveryAddressEntity)

    @Delete
    suspend fun deleteDeliveryAddress(address: DeliveryAddressEntity)

    // Saved Payment Methods (Masked metadata only)
    @Query("SELECT * FROM saved_payment_methods WHERE userId = :userId ORDER BY isDefault DESC, id DESC")
    fun observeSavedPaymentMethods(userId: Long): Flow<List<SavedPaymentMethodEntity>>

    @Query("UPDATE saved_payment_methods SET isDefault = 0 WHERE userId = :userId")
    suspend fun clearDefaultPaymentMethods(userId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPaymentMethod(method: SavedPaymentMethodEntity): Long

    @Delete
    suspend fun deleteSavedPaymentMethod(method: SavedPaymentMethodEntity)

    // Seller Profiles
    @Query("SELECT * FROM seller_profiles ORDER BY createdAt DESC")
    fun observeSellerProfiles(): Flow<List<SellerProfileEntity>>

    @Query("SELECT * FROM seller_profiles WHERE userId = :userId LIMIT 1")
    fun observeSellerForUser(userId: Long): Flow<SellerProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSellerProfile(seller: SellerProfileEntity): Long

    @Update
    suspend fun updateSellerProfile(seller: SellerProfileEntity)

    @Delete
    suspend fun deleteSellerProfile(seller: SellerProfileEntity)

    // Expense Entries (Admin Finance)
    @Query("SELECT * FROM expense_entries ORDER BY createdAt DESC")
    fun observeExpenseEntries(): Flow<List<ExpenseEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenseEntry(entry: ExpenseEntryEntity): Long

    @Delete
    suspend fun deleteExpenseEntry(entry: ExpenseEntryEntity)

    // Support Chat Messages
    @Query("SELECT * FROM support_messages WHERE userId = :userId ORDER BY createdAt ASC")
    fun observeSupportMessages(userId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM support_messages ORDER BY createdAt DESC")
    fun observeAllSupportMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupportMessage(msg: ChatMessageEntity): Long

    @Update
    suspend fun updateSupportMessage(msg: ChatMessageEntity)

    // Order Tracking Events (12-stage history & GPS logs)
    @Query("SELECT * FROM order_tracking_events ORDER BY createdAt DESC")
    fun observeAllTrackingEvents(): Flow<List<OrderTrackingEventEntity>>

    @Query("SELECT * FROM order_tracking_events WHERE orderId = :orderId ORDER BY stageNumber ASC, createdAt ASC")
    fun observeTrackingEventsForOrder(orderId: Long): Flow<List<OrderTrackingEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrackingEvent(event: OrderTrackingEventEntity): Long

    // Product Return Tickets & Customer Return Service
    @Query("SELECT * FROM product_return_tickets WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeReturnTicketsForUser(userId: Long): Flow<List<ProductReturnTicketEntity>>

    @Query("SELECT * FROM product_return_tickets ORDER BY createdAt DESC")
    fun observeAllReturnTickets(): Flow<List<ProductReturnTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReturnTicket(ticket: ProductReturnTicketEntity): Long

    @Update
    suspend fun updateReturnTicket(ticket: ProductReturnTicketEntity)

    @Delete
    suspend fun deleteReturnTicket(ticket: ProductReturnTicketEntity)

    // Seller Return/RTO & Help Compensation Claims
    @Query("SELECT * FROM seller_return_claims ORDER BY createdAt DESC")
    fun observeAllSellerReturnClaims(): Flow<List<SellerReturnClaimEntity>>

    @Query("SELECT * FROM seller_return_claims WHERE sellerId = :sellerId ORDER BY createdAt DESC")
    fun observeSellerReturnClaimsForSeller(sellerId: Long): Flow<List<SellerReturnClaimEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSellerReturnClaim(claim: SellerReturnClaimEntity): Long

    @Update
    suspend fun updateSellerReturnClaim(claim: SellerReturnClaimEntity)

    @Delete
    suspend fun deleteSellerReturnClaim(claim: SellerReturnClaimEntity)
}
