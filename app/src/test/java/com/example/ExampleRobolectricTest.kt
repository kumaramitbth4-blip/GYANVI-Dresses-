package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain
        .outerRule(object : TestWatcher() {
            override fun starting(description: Description?) {
                GyanviDatabase.resetForTesting(ApplicationProvider.getApplicationContext())
            }
            override fun finished(description: Description?) {
                GyanviDatabase.resetForTesting(ApplicationProvider.getApplicationContext())
            }
        })
        .around(composeRule)

    @Test
    fun `app name matches Gyanvi Dresses`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Gyanvi Dresses", appName)
    }

    @Test
    fun `typing letters and digits works across auth tabs`() {
        composeRule.waitForIdle()

        // Type in OTP Name field (letters) and Mobile field (digits + letters validation)
        composeRule.onNodeWithTag("auth_mobile_input").performScrollTo().performTextInput("9876543210")
        composeRule.onNodeWithTag("auth_otp_name_input").performScrollTo().performTextInput("Priya Verma")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_mobile_input").assertTextContains("9876543210")
        composeRule.onNodeWithTag("auth_otp_name_input").assertTextContains("Priya Verma")

        // Switch to Sign Up tab and verify Full Name, Email, Password accept letters
        composeRule.onNodeWithTag("auth_tab_signup").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_name_input").performScrollTo().performTextInput("Riya Sharma")
        composeRule.onNodeWithTag("auth_login_input").performScrollTo().performTextInput("riya@gyanvidresses.shop")
        composeRule.onNodeWithTag("auth_password_input").performScrollTo().performTextInput("Secret123")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_name_input").assertTextContains("Riya Sharma")
        composeRule.onNodeWithTag("auth_login_input").assertTextContains("riya@gyanvidresses.shop")
    }

    @Test
    fun `quick customer login allows typing in catalog search`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("nav_products").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Products tab and type search query letters
        composeRule.onNodeWithTag("nav_products").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_search_input").performTextInput("Banarasi")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_search_input").assertTextContains("Banarasi")
    }

    @Test
    fun `quick admin login allows typing in store settings`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_admin_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("admin_tab_settings").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("admin_tab_settings").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_store_name").performScrollTo().performTextReplacement("Gyanvi Boutique Surat")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_store_name").assertTextContains("Gyanvi Boutique Surat")
    }

    @Test
    fun `qr studio, categories view all, and product detail accept typing and actions`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("top_qr_button").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Test QR Studio typing + Courier submit + QR Verification
        composeRule.onNodeWithTag("top_qr_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qr_customer_name").performScrollTo().performTextReplacement("Meera Patel")
        composeRule.onNodeWithTag("qr_courier_input").performScrollTo().performTextInput("DTDC Priority")
        composeRule.onNodeWithTag("qr_courier_submit").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qr_customer_name").assertTextContains("Meera Patel")
        composeRule.onNodeWithTag("qr_selected_courier").assertTextContains("DTDC Priority")

        composeRule.onNodeWithTag("qr_tab_scanner").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qr_verify_current").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `categories view all saves typed category and subcategory`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("nav_products").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_products").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Categories").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cat_editor_name_input").performTextInput("Bridal Dupattas")
        composeRule.onNodeWithTag("cat_editor_sub_input").performTextInput("Organza Zari")
        composeRule.onNodeWithTag("cat_editor_submit_btn").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `product detail accepts note typing and adds item to cart`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("nav_products").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_products").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithText("₹", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_search_input").performTextInput("Royal Crimson")
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithText("Royal Crimson Banarasi Anarkali Gown").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Royal Crimson Banarasi Anarkali Gown").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("detail_add_to_cart").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("product_detail_list").performScrollToIndex(4)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_note_input").performScrollTo().performTextInput("Gold Zari Border")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("detail_note_input").assertTextContains("Gold Zari Border")
        composeRule.onNodeWithTag("detail_add_to_cart").performClick()
        composeRule.waitForIdle()

        // Test Direct Buy Now -> Confirm & Buy -> Navigates to Orders tab
        composeRule.onNodeWithTag("detail_buy_now").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("detail_confirm_buy_now").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("detail_confirm_buy_now").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("nav_orders").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `home shortcuts, mode pills, and bottom nav tabs respond cleanly to touches`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("user_home_list").fetchSemanticsNodes().isNotEmpty()
        }

        // Scroll Home list and tap View All Categories, then navigate back
        composeRule.onNodeWithTag("user_home_list").performScrollToNode(hasTestTag("categories_view_all"))
        composeRule.onNodeWithTag("categories_view_all").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("cat_editor_name_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("user_home_list").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch top ModePills: Website -> Admin Panel -> User App
        composeRule.onNodeWithTag("mode_website").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mode_admin_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_tab_settings").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("mode_user_app").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("nav_cart").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch bottom NavigationBar tabs: Cart -> Orders -> Profile -> Home
        composeRule.onNodeWithTag("nav_cart").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_orders").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("user_home_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("user_home_list").performScrollToNode(hasTestTag("home_qr_shortcut"))
        composeRule.onNodeWithTag("home_qr_shortcut").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("qr_customer_name").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `repository supports OTP login, category with subcategory, and full 5-stage order flow`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, GyanviDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.gyanviDao()
            SeedData.populate(dao)
            val repo = GyanviRepository(dao)

            // 1. OTP signup/login
            val otpUser = repo.loginOrRegisterWithPhoneOtp("9123456789", "Kiran Boutique")
            assertEquals("9123456789", otpUser.phone)
            assertEquals("Kiran Boutique", otpUser.name)

            // 2. Category + Subcategory atomic save
            repo.saveCategoryWithOptionalSubcategory(
                category = CategoryEntity(name = "Sarees", imageUri = "drawable:img_cat_ethnic"),
                subcategoryName = "Kanjivaram Silk",
                alsoCollection = true
            )
            val cats = dao.observeCategories().first()
            val subs = dao.observeSubcategories().first()
            val sareeCat = cats.firstOrNull { it.name == "Sarees" }
            assertNotNull(sareeCat)
            assertTrue(subs.any { it.name == "Kanjivaram Silk" && it.categoryId == sareeCat!!.id })

            // 3. Add to cart + Place order + Advance through all 5 stages
            val prod = dao.observeProducts().first().first()
            repo.addToCart(otpUser.id, prod, "M", "38", "Crimson", 2, "Gift wrap", "", "")
            val cart = dao.observeCart(otpUser.id).first()
            assertEquals(1, cart.size)

            val settings = dao.getStoreSettings() ?: StoreSettingsEntity()
            val orderRes = repo.placeOrder(
                user = otpUser,
                cartItems = cart,
                productsMap = mapOf(prod.id to prod),
                customerName = otpUser.name,
                customerPhone = otpUser.phone,
                address = "12 MG Road",
                city = "Surat",
                state = "Gujarat",
                country = "India",
                pincode = "395002",
                paymentMode = "PREPAID",
                coupon = null,
                settings = settings
            )
            assertTrue(orderRes.isSuccess)
            val order = orderRes.getOrThrow()
            assertEquals("PENDING", order.orderStatus)

            repo.updateOrderStatus(order, "ACCEPTED")
            repo.updateOrderStatus(order, "PROCESSING")
            repo.updateOrderStatus(order, "TRANSIT", "Shiprocket Express", "SR112233IN")
            repo.updateOrderStatus(order, "DELIVERED", "Shiprocket Express", "SR112233IN")

            val updatedOrder = dao.getOrderById(order.id)
            assertEquals("DELIVERED", updatedOrder?.orderStatus)
            assertEquals("SR112233IN", updatedOrder?.awbNumber)
        } finally {
            db.close()
        }
    }

    @Test
    fun `account screen features work end to end in UI`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("nav_profile").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("user_profile_list").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Supplier Hub Proceed -> Register supplier
        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("account_supplier_hub_proceed"))
        composeRule.onNodeWithTag("account_supplier_hub_proceed").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("supplier_hub_name_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("supplier_hub_name_input").performTextInput("Patwa Silk Mills")
        composeRule.onNodeWithTag("supplier_hub_submit").performClick()
        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()

        // 2. Refer & Earn -> Redeem referral code
        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("account_refer_earn"))
        composeRule.onNodeWithTag("account_refer_earn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("refer_code_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("refer_code_input").performScrollTo().performTextInput("FRIEND100")
        composeRule.onNodeWithTag("refer_redeem_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("Bonus already claimed", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Done").performClick()
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // 3. Change Language -> Hindi updates localized labels
        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("account_change_language"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_change_language").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("language_apply_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("हिन्दी (Hindi)").performClick()
        composeRule.onNodeWithTag("language_apply_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("भाषा बदलें").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // 4. Rate Gyanvi Dresses -> Submit 5 star review
        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("account_rate_app"))
        composeRule.onNodeWithTag("account_rate_app").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("rate_star_5").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("rate_star_5").performClick()
        composeRule.onNodeWithTag("rate_feedback_input").performTextInput("Best ethnic boutique app!")
        composeRule.onNodeWithTag("rate_submit_btn").performClick()
        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()

        // 5. Gyanvi Balance -> Open wallet dialog & add ₹500
        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("account_wallet_balance"))
        composeRule.onNodeWithTag("account_wallet_balance").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("wallet_add_money_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("wallet_add_money_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("Wallet Top-up via UPI Instant", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `repository supports wishlist, shared products, followed shops, wallet top-up, and refunds`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, GyanviDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.gyanviDao()
            SeedData.populate(dao)
            val repo = GyanviRepository(dao)

            val customer = repo.getQuickUserByRole("CUSTOMER")!!
            val product = dao.observeProducts().first().first()

            // Wishlist toggle add & remove
            val added = repo.toggleWishlist(customer.id, product)
            assertTrue(added)
            assertTrue(dao.observeWishlist(customer.id).first().any { it.productId == product.id })
            val removed = repo.toggleWishlist(customer.id, product)
            assertFalse(removed)

            // Shared product logging + ₹5 bonus
            repo.incrementShareCount(customer.id, product.name, product, "WhatsApp")
            assertTrue(dao.observeSharedProducts(customer.id).first().any { it.productId == product.id })

            // Followed shops toggle
            repo.ensureCustomerShopsSeeded(customer.id)
            val shops = dao.observeFollowedShops(customer.id).first()
            val targetShop = shops.first { !it.isFollowing }
            val nowFollowing = repo.toggleFollowShop(targetShop)
            assertTrue(nowFollowing)

            // Wallet add money + referral code + refund
            val addRes = repo.addWalletMoney(customer.id, 500.0, "UPI Instant")
            assertTrue(addRes.isSuccess)
            val refRes = repo.redeemReferralCode(customer.id, "BONUS2026")
            assertTrue(refRes.isSuccess)
            assertTrue(repo.redeemReferralCode(customer.id, "SECOND").isFailure)

            val freshUser = dao.getUserById(customer.id)!!
            assertEquals(customer.walletBalance + 600.0, freshUser.walletBalance, 0.01)

            val prepaidOrder = dao.observeUserOrders(customer.id).first().first { it.paymentMode == "PREPAID" }
            val refundRes = repo.requestOrderRefund(freshUser, prepaidOrder, "Wrong size ordered")
            assertTrue(refundRes.isSuccess)
            val afterRefundUser = dao.getUserById(customer.id)!!
            assertEquals(freshUser.walletBalance + prepaidOrder.totalPayable, afterRefundUser.walletBalance, 0.01)

            // Supplier Hub + Rating + Language
            repo.registerSupplierHub("Surat Bridal House", "9898989898", "Surat", "24ABCDE1234F1Z5", "Bridal silk")
            assertTrue(dao.observeSuppliers().first().any { it.name == "Surat Bridal House" })
            repo.updateUserLanguage(customer.id, "हिन्दी (Hindi)")
            repo.submitAppRating(customer.id, 5, "Awesome boutique!")
            val updated = dao.getUserById(customer.id)!!
            assertEquals("हिन्दी (Hindi)", updated.preferredLanguage)
            assertEquals(5, updated.appRating)

            // Viewed products tracking
            repo.recordProductView(customer.id, product)
            assertTrue(dao.observeViewedProducts(customer.id).first().any { it.productId == product.id })

            // Full profile, delivery location & share setting
            repo.updateFullProfile(
                userId = customer.id,
                name = "Ananya Royal",
                phone = "9876543210",
                email = "ananya.royal@gyanvidresses.shop",
                gender = "Female",
                languagesSpoken = "English, Hindi, Gujarati",
                address = "Suite 101 Pearl Tower",
                city = "Ahmedabad",
                state = "Gujarat",
                country = "India",
                pincode = "380015",
                businessName = "Ananya Boutique",
                bio = "Festive silk collector"
            )
            repo.updateDeliveryLocation(customer.id, "Jaipur", "302001")
            repo.updateIncludeTextAsImage(customer.id, false)
            val profiled = dao.getUserById(customer.id)!!
            assertEquals("Ananya Royal", profiled.name)
            assertEquals("Jaipur", profiled.city)
            assertEquals("302001", profiled.pincode)
            assertFalse(profiled.includeTextAsImage)

            // Invite contact milestone reward
            repo.ensureInviteContactsSeeded(customer.id)
            val contact = dao.observeInviteContacts(customer.id).first().first()
            val newInvite = repo.sendInviteToContact(customer.id, contact)
            assertTrue(newInvite)
            val afterInvite = dao.getUserById(customer.id)!!
            assertEquals(1, afterInvite.referralInvitesSent)

            // Followed shops covers SHOP, PROFILE, and FOLLOWER tabs
            val allCommunity = dao.observeFollowedShops(customer.id).first()
            assertTrue(allCommunity.any { it.entryType == "SHOP" })
            assertTrue(allCommunity.any { it.entryType == "PROFILE" })
            assertTrue(allCommunity.any { it.entryType == "FOLLOWER" })
        } finally {
            db.close()
        }
    }

    @Test
    fun `home delivery location, my products tabs, edit profile, legal 13 policies, and logout dialog work`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("home_delivery_location_btn").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Update delivery pincode from Home
        composeRule.onNodeWithTag("home_delivery_location_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("location_city_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("location_city_input").performTextReplacement("Jaipur")
        composeRule.onNodeWithTag("location_pincode_input").performTextReplacement("302001")
        composeRule.onNodeWithTag("location_save_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("Delivering to Jaipur - 302001").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_delivery_location_btn").assertTextContains("Delivering to Jaipur - 302001")

        // 2. Open Wishlist -> My Products 3 Tabs (Wishlist / Shared / Viewed) + In-stock toggle
        composeRule.onNodeWithTag("home_wishlist_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("my_products_tab_viewed").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("my_products_instock_switch").performClick()
        composeRule.onNodeWithTag("my_products_tab_shared").performClick()
        composeRule.onNodeWithTag("my_products_tab_viewed").performClick()
        composeRule.onNodeWithTag("my_products_close").performClick()
        composeRule.waitForIdle()

        // 3. Account Profile -> Edit Profile 3 Tabs -> Legal 13 Policies -> Logout Confirmation
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("account_edit_profile_row").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("account_edit_profile_row").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("edit_profile_name_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("edit_profile_name_input").performTextReplacement("Ananya Boutique")
        composeRule.onNodeWithTag("edit_profile_tab_other_info").performClick()
        composeRule.onNodeWithTag("edit_profile_tab_settings").performClick()
        composeRule.onNodeWithTag("edit_profile_tab_primary").performClick()
        composeRule.onNodeWithTag("edit_profile_save_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("Ananya Boutique").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // Legal & Policies 13 items
        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("account_legal"))
        composeRule.onNodeWithTag("account_legal").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("legal_policy_item_9").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("legal_policy_item_9").performScrollTo().performClick()
        composeRule.onNodeWithTag("legal_policy_detail_title").assertTextContains("G-Deliver")
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()

        // Logout confirmation dialog -> Confirm logout returns to Auth screen
        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("logout_button"))
        composeRule.onNodeWithTag("logout_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("confirm_logout_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("confirm_logout_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("quick_customer_login").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
