package com.example

import android.app.Application
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
class MarketplaceFeaturesTest {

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
    fun `seller panel, delivery rider panel, price control and master control modes render cleanly`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_admin_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("mode_seller_panel").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch to Seller Partner Hub
        composeRule.onNodeWithTag("mode_seller_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_panel_root").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch to Delivery Partner Panel
        composeRule.onNodeWithTag("mode_delivery_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("delivery_panel_root").fetchSemanticsNodes().isNotEmpty()
        }

        // Switch back to Admin Panel and test Price & Finance + Master Control tabs
        composeRule.onNodeWithTag("mode_admin_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_tab_price_finance").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("admin_tab_price_finance").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_price_finance_root").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("admin_tab_master_control").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_master_control_root").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `repository handles bulk pricing, seller KYC, 12-stage OTP delivery, addresses, masked cards, expenses and support`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, GyanviDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.gyanviDao()
            SeedData.populate(dao)
            val repo = GyanviRepository(dao)

            // 1. Bulk Price Control + Price History Audit
            val changedCount = repo.bulkAdjustProductPrices(
                categoryFilter = "ALL",
                adjustmentMode = "PERCENT_DOWN",
                value = 10.0,
                reason = "Diwali Flash Markdown",
                changedBy = "Amit Admin"
            )
            assertTrue(changedCount > 0)
            val auditLogs = dao.observePriceHistory().first()
            assertTrue(auditLogs.any { it.reason == "Diwali Flash Markdown" && it.changedBy == "Amit Admin" })

            // 2. Seller KYC Profile, Approval & Delete
            repo.saveSellerProfile(
                SellerProfileEntity(
                    userId = 2L,
                    sellerName = "Meera Textiles",
                    storeName = "Meera Surat Silks",
                    phone = "9825011223",
                    gstNumber = "24ABCDE9999F1Z5",
                    kycStatus = "PENDING"
                )
            )
            val seller = dao.observeSellerProfiles().first().first { it.storeName == "Meera Surat Silks" }
            repo.updateSellerKycStatus(seller, "APPROVED", 6.5)
            val approvedSeller = dao.observeSellerProfiles().first().first { it.id == seller.id }
            assertEquals("APPROVED", approvedSeller.kycStatus)
            assertEquals(6.5, approvedSeller.commissionPercent, 0.01)

            repo.deleteSellerProfile(approvedSeller)
            assertFalse(dao.observeSellerProfiles().first().any { it.id == approvedSeller.id })
            assertTrue(dao.observeActivityLogs().first().any { it.title == "Seller KYC Deleted" })

            // 3. 12-Stage Delivery Tracking, Seed Alignment & OTP Guard
            val seededOrders = dao.observeAllOrders().first()
            assertEquals(8, seededOrders.first { it.orderCode == "GYN-1042" }.trackingStage12)
            assertEquals(12, seededOrders.first { it.orderCode == "GYN-1039" }.trackingStage12)
            assertEquals(
                "Ring Road Textile Hub, Surat, Gujarat",
                com.example.util.ShareAndExportUtils.resolveFallbackPlaceName(21.1702, 72.8311)
            )
            assertEquals(
                "Bharuch NH-48 Express Hub, Gujarat",
                com.example.util.ShareAndExportUtils.resolveFallbackPlaceName(21.7051, 72.9959)
            )
            val satUrl = com.example.util.ShareAndExportUtils.googleSatelliteEmbedUrl(21.7051, 72.9959)
            assertTrue(satUrl.contains("t=k") && satUrl.contains("21.7051"))

            val order = seededOrders.first { it.orderCode == "GYN-1043" }
            val stage8 = repo.advanceOrderTrackingStage12(order, 8, "Vadodara Transit Hub", 22.3072, 73.1812)
            assertTrue(stage8.isSuccess)
            assertEquals(8, stage8.getOrThrow().trackingStage12)
            assertEquals("TRANSIT", stage8.getOrThrow().orderStatus)

            val wrongOtp = repo.advanceOrderTrackingStage12(stage8.getOrThrow(), 12, "Buyer Doorstep", 21.1702, 72.8311, enteredOtp = "0000")
            assertTrue(wrongOtp.isFailure)

            val rightOtp = repo.advanceOrderTrackingStage12(stage8.getOrThrow(), 12, "Buyer Doorstep", 21.1702, 72.8311, enteredOtp = order.deliveryOtp)
            assertTrue(rightOtp.isSuccess)
            assertEquals("DELIVERED", rightOtp.getOrThrow().orderStatus)
            assertEquals(12, rightOtp.getOrThrow().trackingStage12)

            // 4. Multi-address Book & Masked Card Payment Vault
            val customer = repo.getQuickUserByRole("CUSTOMER")!!
            repo.saveDeliveryAddress(
                DeliveryAddressEntity(
                    userId = customer.id,
                    label = "Boutique",
                    recipientName = customer.name,
                    phone = customer.phone,
                    street = "Shop 18 Silk Arcade",
                    city = "Surat",
                    state = "Gujarat",
                    pincode = "395002",
                    isDefault = true
                )
            )
            assertTrue(dao.observeDeliveryAddresses(customer.id).first().any { it.label == "Boutique" && it.isDefault })

            repo.savePaymentMethod(
                SavedPaymentMethodEntity(
                    userId = customer.id,
                    methodType = "CARD",
                    label = "HDFC Card",
                    maskedHandle = "4812",
                    brand = "VISA",
                    isDefault = true
                )
            )
            val savedCard = dao.observeSavedPaymentMethods(customer.id).first().first { it.label == "HDFC Card" }
            assertEquals("XXXX-XXXX-XXXX-4812", savedCard.maskedHandle)

            // 5. Expense Ledger & Support Chat Ticket
            repo.saveExpenseEntry(ExpenseEntryEntity(title = "Courier Polybags", category = "PACKAGING", amount = 1200.0, gstInputCredit = 216.0))
            assertTrue(dao.observeExpenseEntries().first().any { it.title == "Courier Polybags" })

            repo.sendSupportMessage(customer.id, customer.name, "BUYER", "Order Help", "Need size exchange")
            val ticket = dao.observeSupportMessages(customer.id).first().first { it.message == "Need size exchange" }
            repo.resolveSupportTicket(ticket)
            val resolved = dao.observeSupportMessages(customer.id).first().first { it.id == ticket.id }
            assertEquals("RESOLVED", resolved.ticketStatus)

            // 6. Shipping Rate & Delivery Calculator
            val freeEst = estimateShippingRate("395002", "BlueDart Air", 600, 1599.0)
            assertEquals(0.0, freeEst.costInr, 0.01)
            assertEquals(2, freeEst.estimatedDays)
            assertTrue(freeEst.codAvailable)

            val paidEst = estimateShippingRate("110001", "Delhivery Surface", 1200, 999.0)
            assertTrue(paidEst.costInr > 0.0)
            assertEquals(4, paidEst.estimatedDays)

            // 7. Return / Exchange & Wallet Refund Workflow
            val deliveredOrder = dao.observeAllOrders().first().first { it.id == order.id }
            val exchRes = repo.submitOrderReturnOrExchange(deliveredOrder, isExchange = true, reason = "Need bigger size", exchangeSize = "XL / 42")
            assertTrue(exchRes.isSuccess)
            assertEquals("EXCHANGE_REQUESTED", exchRes.getOrThrow().orderStatus)
            assertEquals("XL / 42", exchRes.getOrThrow().exchangeSize)

            val prevWallet = dao.getUserById(deliveredOrder.userId)?.walletBalance ?: 0.0
            val refundRes = repo.approveReturnOrRtoRefund(exchRes.getOrThrow(), "REFUNDED")
            assertTrue(refundRes.isSuccess)
            val afterWallet = dao.getUserById(deliveredOrder.userId)?.walletBalance ?: 0.0
            assertEquals(prevWallet + deliveredOrder.totalPayable, afterWallet, 0.01)
            assertNotNull(dao.findRefundForOrder(deliveredOrder.id))

            // 8. 8 Marketplace Categories & Live Synchronized Website HTML
            val allCats = dao.observeCategories().first().map { it.name.uppercase() }
            assertTrue(allCats.containsAll(listOf("WOMEN", "MEN", "GIRLS", "BOYS", "KIDS", "FOOTWEAR", "ACCESSORIES", "OTHER CATEGORIES")))
            val settings = dao.getStoreSettings() ?: StoreSettingsEntity()
            val html = com.example.util.ShareAndExportUtils.generateWebsiteHtml(
                settings = settings,
                products = dao.observeProducts().first(),
                categories = dao.observeCategories().first(),
                coupons = dao.observeCoupons().first()
            )
            assertTrue(html.contains(settings.websiteTitle))
            assertTrue(html.contains(settings.aboutUsText))
            assertTrue(html.contains("showTab('about')"))
            assertTrue(html.contains("showTab('policies')"))

            // 9. Batch Product Share (with Description) & Total Withdrawal (100% combined Wallet + Commission)
            val batchProducts = dao.observeProducts().first().take(3)
            val batchText = com.example.util.ShareAndExportUtils.buildBatchShareText(batchProducts)
            batchProducts.forEach { prod ->
                assertTrue(batchText.contains(prod.name))
                if (prod.description.isNotBlank()) {
                    assertTrue(batchText.contains(prod.description.trim()))
                }
            }
            val sharesBefore = dao.getUserById(customer.id)!!.shareCount
            val commBefore = dao.getUserById(customer.id)!!.commissionBalance
            repo.recordBatchProductShare(customer.id, batchProducts, "WhatsApp Batch")
            val afterBatch = dao.getUserById(customer.id)!!
            assertEquals(sharesBefore + 3, afterBatch.shareCount)
            assertEquals(commBefore + 15.0, afterBatch.commissionBalance, 0.01)

            val freshBeforeWithdraw = dao.getUserById(customer.id)!!
            val totalBefore = freshBeforeWithdraw.walletBalance + freshBeforeWithdraw.commissionBalance
            assertTrue(totalBefore > 0.0)
            val totalWithdrawRes = repo.requestTotalWithdrawal(
                userId = customer.id,
                requestedAmount = null,
                inlinePayoutHandle = "ananya.buyer@upi"
            )
            assertTrue(totalWithdrawRes.isSuccess)
            val afterTotalWithdraw = dao.getUserById(customer.id)!!
            assertEquals(0.0, afterTotalWithdraw.walletBalance, 0.01)
            assertEquals(0.0, afterTotalWithdraw.commissionBalance, 0.01)
            assertTrue(
                dao.observeTransactions().first().any {
                    it.userId == customer.id && it.type == "WITHDRAWAL" && kotlin.math.abs(it.amount - totalBefore) < 0.01
                }
            )

            // 10. Profile Product Return & Customer Return Service Ticket (Tracking, AWB, Media, Other)
            val returnRes = repo.submitProductReturnTicket(
                user = customer,
                order = deliveredOrder,
                productSummary = deliveredOrder.itemsSummary,
                serviceType = "OTHER",
                returnReason = "Other Option",
                otherOptionDetails = "Prefer doorstep pickup after 5 PM & UPI refund",
                trackingNumber = "TRK-771122",
                awbNumber = "AWB-RET-889900",
                courierName = "Shiprocket Reverse",
                pickupAddress = "Ring Road, Surat",
                imageUris = listOf("file:///tmp/return_img_1.jpg", "file:///tmp/return_img_2.jpg"),
                videoUris = listOf("file:///tmp/return_unbox.mp4")
            )
            assertTrue(returnRes.isSuccess)
            val createdTicket = returnRes.getOrThrow()
            assertTrue(createdTicket.ticketNumber.startsWith("RET-"))
            assertEquals("TRK-771122", createdTicket.trackingNumber)
            assertEquals("AWB-RET-889900", createdTicket.awbNumber)
            assertTrue(createdTicket.imageUris.contains("return_img_1.jpg"))
            assertTrue(createdTicket.videoUris.contains("return_unbox.mp4"))
            assertEquals("Prefer doorstep pickup after 5 PM & UPI refund", createdTicket.otherOptionDetails)

            val updatedTicket = repo.updateProductReturnTicket(
                ticket = createdTicket,
                trackingNumber = "TRK-771122-UPD",
                awbNumber = "AWB-RET-889901",
                ticketStatus = "PICKUP_SCHEDULED",
                supportReply = "Rider assigned for 5:30 PM pickup"
            )
            assertEquals("PICKUP_SCHEDULED", updatedTicket.ticketStatus)
            assertEquals("AWB-RET-889901", updatedTicket.awbNumber)
            assertTrue(dao.observeReturnTicketsForUser(customer.id).first().any { it.ticketNumber == createdTicket.ticketNumber })
        } finally {
            db.close()
        }
    }

    @Test
    fun `multi-select batch bar, notifications dialog, dedicated videos screen, and total withdrawal work in UI`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("top_notifications_button").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Notifications Center Dialog from top bell icon
        composeRule.onNodeWithTag("top_notifications_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("notifications_center_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("notifications_toggle_switch").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // 2. Dedicated Videos Screen via bottom NavigationBar
        composeRule.onNodeWithTag("nav_videos").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("user_videos_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Catalog Multi-Select -> Select All -> Batch Gallery & Share All bar
        composeRule.onNodeWithTag("nav_products").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("catalog_multiselect_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_multiselect_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("catalog_select_all_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_select_all_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("catalog_batch_bar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithTag("batch_gallery_btn")[0]
        composeRule.onAllNodesWithTag("batch_share_btn")[0]
        composeRule.onNodeWithTag("batch_desc_preview_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("batch_action_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("batch_description_input")
        composeRule.onNodeWithTag("dialog_batch_copy_btn").performClick()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()

        // 4. Customer Profile -> Total Withdrawal dialog
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("user_profile_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("profile_withdraw_button"))
        composeRule.onNodeWithTag("profile_withdraw_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("withdraw_total_all_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("withdraw_total_all_btn").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `admin KYC and listing edit, seller order inspect, seller KYC delete, and google satellite place tracking work end-to-end`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_admin_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("admin_tab_master_control").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // 1. Admin Master Control -> Open & Edit Seller KYC + Open & Edit Product Listing
        composeRule.onNodeWithTag("admin_tab_master_control").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_moderation_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("admin_open_seller_kyc_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("admin_moderation_list").performScrollToNode(hasTestTag("admin_open_seller_kyc_1"))
        composeRule.onNodeWithTag("admin_open_seller_kyc_1").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_seller_kyc_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("admin_edit_seller_store_input").performScrollTo().performTextReplacement("Gyanvi Royal Couture Verified")
        composeRule.onNodeWithTag("admin_save_seller_kyc_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_seller_kyc_dialog").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("Gyanvi Royal Couture Verified")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // Open & Edit Product Listing #1
        composeRule.onNodeWithTag("admin_moderation_list").performScrollToNode(hasTestTag("admin_open_product_listing_1"))
        composeRule.onNodeWithTag("admin_open_product_listing_1").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_product_listing_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("admin_edit_product_name_input").performScrollTo().performTextReplacement("Royal Crimson Anarkali Edited")
        composeRule.onNodeWithTag("admin_save_product_listing_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_product_listing_dialog").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("Royal Crimson Anarkali Edited")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // 2. Seller Panel -> Inspect & Verify Order GYN-1043 -> Delete Seller KYC Profile
        composeRule.onNodeWithTag("mode_seller_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_tab_orders").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seller_tab_orders").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_orders_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seller_orders_list").performScrollToNode(hasTestTag("seller_inspect_order_GYN-1043"))
        composeRule.onNodeWithTag("seller_inspect_order_GYN-1043").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_order_inspect_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seller_inspect_awb_input").performScrollTo().performTextReplacement("DLV123456IN")
        composeRule.onNodeWithTag("seller_verify_accept_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_order_inspect_dialog").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("GYN-1043 • ACCEPTED")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // Delete Seller KYC Profile from Seller Panel -> KYC & Bank tab
        composeRule.onNodeWithTag("seller_tab_kyc_payouts").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_delete_kyc_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seller_delete_kyc_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_delete_kyc_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seller_confirm_delete_kyc_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_delete_kyc_btn").fetchSemanticsNodes().isEmpty()
        }
        composeRule.mainClock.advanceTimeBy(5000)
        composeRule.waitForIdle()

        // 3. Delivery Partner Panel -> Google Satellite Map + Courier Location Place Name
        composeRule.onNodeWithTag("mode_delivery_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("delivery_panel_root").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("delivery_panel_root").performScrollToNode(hasTestTag("map_place_name_text"))
        composeRule.onNodeWithTag("map_place_name_text").assertExists()
        composeRule.onNodeWithTag("delivery_panel_root").performScrollToNode(hasTestTag("map_satellite_toggle"))
        composeRule.onNodeWithTag("map_satellite_toggle").performClick()
        composeRule.onNodeWithText("Route Vector").assertExists()
        composeRule.onNodeWithTag("map_satellite_toggle").performClick()
        composeRule.onNodeWithText("Google Satellite • On").assertExists()

        composeRule.onNodeWithTag("open_google_satellite_btn").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("google_satellite_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `profile product returns service supports tracking, AWB, image and video uploads, tickets and other option`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("nav_profile").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("user_profile_list").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("user_profile_list").performScrollToNode(hasTestTag("profile_product_returns_button"))
        composeRule.onNodeWithTag("profile_product_returns_button").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("product_returns_service_dialog").fetchSemanticsNodes().isNotEmpty()
        }

        // Select "Other / Custom Order" and "Other Service"
        composeRule.onNodeWithTag("return_order_other_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("return_service_other_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("return_product_summary_input").performScrollTo().performTextReplacement("Festive Silk Kurti Custom Return")
        composeRule.onNodeWithTag("return_other_details_input").performScrollTo().performTextReplacement("Pickup between 4-6 PM, exchange or refund")
        composeRule.onNodeWithTag("return_tracking_input").performScrollTo().performTextReplacement("TRK-998877")
        composeRule.onNodeWithTag("return_awb_input").performScrollTo().performTextReplacement("AWB-RET-554433")

        // Verify Image & Video Upload buttons and attach video clip link
        composeRule.onNodeWithTag("return_upload_image_btn").performScrollTo().assertExists()
        composeRule.onNodeWithTag("return_upload_video_btn").performScrollTo().assertExists()
        composeRule.onNodeWithTag("return_video_link_input").performScrollTo().performTextReplacement("https://gyanvidresses.shop/unboxing_proof.mp4")
        composeRule.onNodeWithTag("return_add_video_link_btn").performClick()

        // Submit return ticket
        composeRule.onNodeWithTag("submit_return_ticket_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 6000) {
            composeRule.onAllNodesWithTag("my_return_tickets_list").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(androidx.compose.ui.test.hasText("Tracking No: TRK-998877")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("AWB No: AWB-RET-554433 (Shiprocket Reverse)").assertExists()
        composeRule.onNodeWithText("Other Option: Pickup between 4-6 PM, exchange or refund").assertExists()
        composeRule.onNodeWithTag("close_product_returns_dialog").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `seller returns hub rate card, filters, how it works, help categories, and 2-step claim wizard work end-to-end`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_admin_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("mode_seller_panel").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mode_seller_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_tab_returns").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seller_tab_returns").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_returns_hub_root").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Verify How it Works? dialog (English & Hindi help videos)
        composeRule.onNodeWithTag("learn_return_rto_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("how_it_works_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Return Reconciliation Panel Help Video (English)").assertExists()
        composeRule.onNodeWithText("Return Reconciliation Panel Help Video (Hindi)").assertExists()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("how_it_works_dialog").fetchSemanticsNodes().isEmpty()
        }

        // 2. Verify Rate Card dialog (weight slabs + Download entire rate card)
        composeRule.onNodeWithTag("view_rate_card_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("rate_card_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Upto 500gm").assertExists()
        composeRule.onNodeWithText("₹157").assertExists()
        composeRule.onNodeWithTag("download_entire_rate_card_btn").assertExists()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("rate_card_dialog").fetchSemanticsNodes().isEmpty()
        }

        // 3. Verify View Trend dialog
        composeRule.onNodeWithTag("returns_overview_list").performScrollToNode(hasTestTag("view_trend_btn"))
        composeRule.onNodeWithTag("view_trend_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("view_trend_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("view_trend_dialog").fetchSemanticsNodes().isEmpty()
        }

        // 4. Switch to Return Tracking -> check status chips, 2-pane Filters, and Download Table Data modal
        composeRule.onNodeWithTag("returns_subtab_return_tracking").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("return_tracking_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tracking_chip_no_return_no_charge").performScrollTo().assertExists()
        composeRule.onNodeWithTag("tracking_chip_disposed").performScrollTo().assertExists()

        composeRule.onNodeWithTag("return_tracking_list").performScrollToNode(hasTestTag("tracking_filter_btn"))
        composeRule.onNodeWithTag("tracking_filter_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("returns_2pane_filter_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("filter_rail_courier_partner").performClick()
        composeRule.onNodeWithTag("filter_rail_return_type").performClick()
        composeRule.onNodeWithTag("filter_done_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("returns_2pane_filter_dialog").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithTag("return_tracking_list").performScrollToNode(hasTestTag("download_table_data_bar"))
        composeRule.onNodeWithTag("download_table_data_bar").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("download_table_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("export_return_table_data_btn").assertExists()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("download_table_dialog").fetchSemanticsNodes().isEmpty()
        }

        // 5. Open Help (?) -> verify 17 Returns/RTO issues + FIND MORE HELP + 2-Step Raise a Ticket flow
        composeRule.onNodeWithTag("seller_returns_help_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_help_issues_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("I have received wrong return").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_help_detail_view").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("help_feedback_yes_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("help_raise_ticket_btn").performScrollTo().performClick()

        // Step 1: Describe your issue (0/1000 counter + Callback + Next)
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("ticket_step_1_form").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("ticket_description_input").performScrollTo().performTextReplacement("Received wrong saree in return parcel")
        composeRule.onNodeWithTag("ticket_callback_input").performScrollTo().performTextReplacement("9876543210")
        composeRule.onNodeWithTag("ticket_step1_next_btn").performScrollTo().performClick()

        // Step 2: Extra inputs (Tracking, AWB, Video URL, Other Details) -> Submit Ticket
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("ticket_step_2_form").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("claim_order_other_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("claim_order_code_input").performScrollTo().performTextReplacement("GYN-1042")
        composeRule.onNodeWithTag("claim_tracking_input").performScrollTo().performTextReplacement("TRK-CLAIM-881")
        composeRule.onNodeWithTag("claim_awb_input").performScrollTo().performTextReplacement("AWB-CLM-881")
        composeRule.onNodeWithTag("claim_other_details_input").performScrollTo().performTextReplacement("Barcode mismatch unboxing attached")
        composeRule.onNodeWithTag("claim_submit_ticket_btn").performScrollTo().performClick()

        // Verify persisted claim renders inside Claim Tracking tab
        composeRule.waitUntil(timeoutMillis = 6000) {
            composeRule.onAllNodesWithTag("claim_tracking_list").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(androidx.compose.ui.test.hasText("No Wrong Return / RTO claims submitted yet.")).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("claim_tracking_list").performScrollToNode(
            androidx.compose.ui.test.hasText("Received wrong saree in return parcel")
        )
        composeRule.onNodeWithText("Received wrong saree in return parcel").assertExists()
        composeRule.onNodeWithText("Track: TRK-CLAIM-881 | AWB: AWB-CLM-881 | Status: IN_TRANSIT").assertExists()
    }

    @Test
    fun `multi product upload and single upload color size price variants work end to end`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_admin_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("mode_seller_panel").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Seller Panel
        composeRule.onNodeWithTag("mode_seller_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_overview_list").fetchSemanticsNodes().isNotEmpty()
        }

        // 1. Multi-Product Upload -> Clone + Variant -> customize Color, Sizes, Price -> Publish (3)
        composeRule.onNodeWithTag("seller_overview_list").performScrollToNode(hasTestTag("seller_multi_upload_btn"))
        composeRule.onNodeWithTag("seller_multi_upload_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("multi_clone_add_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("multi_clone_add_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("multi_upload_list").performScrollToNode(hasTestTag("multi_item_card_2"))
        composeRule.onNodeWithTag("multi_color_2").performScrollTo().performTextReplacement("Emerald Green")
        composeRule.onNodeWithTag("multi_sizes_2").performScrollTo().performTextReplacement("M, L, XL")
        composeRule.onNodeWithTag("multi_price_2").performScrollTo().performTextReplacement("499")
        composeRule.onNodeWithTag("multi_upload_publish_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("multi_upload_publish_btn").fetchSemanticsNodes().isEmpty()
        }
        composeRule.mainClock.advanceTimeBy(4500)
        composeRule.waitForIdle()

        // 2. Single Product Upload + Inline Variant (same/other color, changed size & price)
        composeRule.onNodeWithTag("seller_tab_inventory").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_inventory_add_product_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seller_inventory_add_product_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("single_prod_name_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("single_prod_name_input").performScrollTo().performTextReplacement("Festive Chikankari Kurti")
        composeRule.onNodeWithTag("single_prod_color_input").performScrollTo().performTextReplacement("Pink")
        composeRule.onNodeWithTag("single_prod_price_input").performScrollTo().performTextReplacement("599")
        composeRule.onNodeWithTag("single_add_variant_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("variant_color_input_0").performScrollTo().performTextReplacement("Pink")
        composeRule.onNodeWithTag("variant_sizes_input_0").performScrollTo().performTextReplacement("XXL, XXXL")
        composeRule.onNodeWithTag("variant_price_input_0").performScrollTo().performTextReplacement("649")
        composeRule.onNodeWithTag("single_prod_submit_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("single_prod_submit_btn").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `meesho style product detail shows similar variants, size price switch, highlights copy, and size chart`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("nav_products").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_products").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("catalog_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_search_input").performTextInput("Pink Floral")
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithText("Women's Pink Floral Printed Fit & Flare Midi Dress").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Women's Pink Floral Printed Fit & Flare Midi Dress").performClick()

        // Verify top Meesho-style elements & 6 Similar Products strip
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("similar_products_strip").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("6 Similar Products").assertExists()

        // Scroll to price & offers section (item 1)
        composeRule.onNodeWithTag("product_detail_list").performScrollToNode(hasTestTag("detail_upi_offer_label"))
        composeRule.onNodeWithTag("detail_active_price").assertTextContains("₹344")
        composeRule.onNodeWithText("UPI Offer applied for you!!").assertExists()
        composeRule.onNodeWithTag("detail_cod_price_label").assertTextContains("₹369 with COD")

        // Tap size XXXL -> verify dynamic price changes from ₹344 to ₹399
        composeRule.onNodeWithTag("product_detail_list").performScrollToNode(hasTestTag("size_chip_XXXL"))
        composeRule.onNodeWithTag("size_chip_XXXL").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("product_detail_list").performScrollToNode(hasTestTag("detail_active_price"))
        composeRule.onNodeWithTag("detail_active_price").assertTextContains("₹399")

        // Expand Size Chart & tap COPY on Product Highlights
        composeRule.onNodeWithTag("product_detail_list").performScrollToNode(hasTestTag("size_chart_toggle"))
        composeRule.onNodeWithTag("size_chart_toggle").performScrollTo().performClick()
        composeRule.onNodeWithText("Bust (in)").assertExists()

        composeRule.onNodeWithTag("product_detail_list").performScrollToNode(hasTestTag("detail_sold_by_card"))
        composeRule.onNodeWithText("Radhe Krishna Textile2025").assertExists()

        composeRule.onNodeWithTag("product_detail_list").performScrollToNode(hasTestTag("copy_highlights_btn"))
        composeRule.onNodeWithTag("copy_highlights_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Switch to Purple Similar Variant in-place and confirm updated price/title
        composeRule.onNodeWithTag("product_detail_list").performScrollToNode(hasTestTag("similar_products_strip"))
        composeRule.onNodeWithText("Purple").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("Women's Purple Floral Printed Fit & Flare Midi Dress").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("product_detail_list").performScrollToNode(hasTestTag("detail_active_price"))
        composeRule.onNodeWithTag("detail_active_price").assertTextContains("₹338")
    }

    @Test
    fun `website mode renders interactive storefront html with images, cart, detail modal, and browser toolbar`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val settings = StoreSettingsEntity()
        val products = listOf(
            ProductEntity(
                id = 101L,
                name = "Website Festive Anarkali",
                categoryName = "Ethnic Wear",
                subcategoryName = "Anarkali",
                description = "Festive embroidered Anarkali dress",
                price = 799.0,
                strikePrice = 1299.0,
                sizeName = "S, M, L, XXXL",
                sizePriceOverrides = "XXXL:899",
                colourName = "Maroon",
                imageUri = "drawable:img_hero_festive",
                variantGroupId = "VG-WEB-1",
                status = "ACTIVE"
            )
        )
        val categories = listOf(
            CategoryEntity(id = 1L, name = "Ethnic Wear", collectionTag = "Royal Silk", imageUri = "drawable:img_cat_ethnic")
        )
        val coupons = listOf(
            CouponEntity(id = 1L, code = "GYANVI20", discountType = "PERCENT", discountValue = 20.0, isActive = true)
        )

        // 1. Live WebView mode uses virtual media streaming URLs + full JS bridge
        val liveHtml = com.example.util.WebsiteStorefrontGenerator.generateWebsiteHtml(
            settings = settings,
            products = products,
            categories = categories,
            coupons = coupons
        )
        assertTrue(liveHtml.contains("https://gyanvi.local/media?uri="))
        assertTrue(liveHtml.contains("openDetail"))
        assertTrue(liveHtml.contains("openCartDrawer"))
        assertTrue(liveHtml.contains("submitWebOrder"))
        assertTrue(liveHtml.contains("window.GyanviWeb"))
        assertTrue(liveHtml.contains("UPI Offer applied for you!!"))

        // 2. Standalone Export mode embeds base64 images directly for external browsers
        val standaloneHtml = com.example.util.WebsiteStorefrontGenerator.generateWebsiteHtml(
            settings = settings,
            products = products,
            categories = categories,
            coupons = coupons,
            embedImagesContext = context
        )
        assertTrue(standaloneHtml.contains("data:image/jpeg;base64,"))

        // 3. UI check: Switch to Web tab -> verify compact browser chrome toolbar & Links dialog
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("mode_website").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("mode_website").performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("web_address_pill").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("web_refresh_btn").assertExists()
        composeRule.onNodeWithTag("web_open_browser_btn").assertExists()
        composeRule.onNodeWithTag("web_links_share_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("web_links_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dialog_export_html_btn").assertExists()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("web_links_dialog").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun `notebook checklist persistence, collection coupons, csv json bulk import, and full website parity`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, GyanviDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.gyanviDao()
            val repo = GyanviRepository(dao)

            // 1. CampaignGroupEntity CRUD
            val groupId = repo.saveCampaignGroup("Diwali Broadcast", "https://gyanvidresses.shop/diwali")
            assertTrue(groupId > 0L)
            val groupsAfterInsert = repo.campaignGroups.first()
            assertEquals(1, groupsAfterInsert.size)
            assertEquals("Diwali Broadcast", groupsAfterInsert.first().name)
            repo.deleteCampaignGroup(groupsAfterInsert.first())
            assertTrue(repo.campaignGroups.first().isEmpty())

            // 2. BannerEntity.resolvedMobileImage() fallback & override
            val desktopOnlyBanner = BannerEntity(
                title = "Festive Desk",
                imageUri = "drawable:img_hero_festive",
                mobileImageUri = ""
            )
            assertEquals("drawable:img_hero_festive", desktopOnlyBanner.resolvedMobileImage())
            val splitBanner = desktopOnlyBanner.copy(mobileImageUri = "drawable:img_hero_kurti")
            assertEquals("drawable:img_hero_kurti", splitBanner.resolvedMobileImage())

            // 3. observeAllDeliveryAddresses()
            dao.insertDeliveryAddress(
                DeliveryAddressEntity(
                    userId = 42L,
                    label = "Home",
                    recipientName = "Meera Shah",
                    phone = "9876501234",
                    street = "14 Ring Road",
                    city = "Surat",
                    state = "Gujarat",
                    pincode = "395002",
                    isDefault = true
                )
            )
            val allAddresses = repo.allDeliveryAddresses.first()
            assertEquals(1, allAddresses.size)
            assertEquals("Meera Shah", allAddresses.first().recipientName)

            // 4. Bulk CSV (with quoted commas) + JSON import
            val csvPayload = """
                Title,Category,Subcategory,Collection,Colour,Sizes,Price,MRP,Stock,Description
                "Zari, Banarasi Saree",WOMEN,Silk Sarees,Bridal Edit,Crimson,"Free Size",1499,2499,18,"Handloom zari border, pure silk"
            """.trimIndent()
            val csvRes = repo.importCatalogFromText("Shopify", csvPayload)
            assertTrue(csvRes.isSuccess)
            assertEquals(1, csvRes.getOrNull())

            val jsonPayload = """
                [{"name":"Emerald Mirror Lehenga","category":"WOMEN","collection":"Festive Edit","colour":"Emerald","sizes":"M, L, XL","price":2199,"strikePrice":3299,"stock":12,"description":"Mirror work festive lehenga"}]
            """.trimIndent()
            val jsonRes = repo.importCatalogFromText("3P JSON", jsonPayload)
            assertTrue(jsonRes.isSuccess)
            assertEquals(1, jsonRes.getOrNull())

            val importedProducts = dao.observeProducts().first()
            val saree = importedProducts.first { it.name == "Zari, Banarasi Saree" }
            val lehenga = importedProducts.first { it.name == "Emerald Mirror Lehenga" }
            assertEquals("Bridal Edit", saree.collectionName)
            assertEquals("Handloom zari border, pure silk", saree.description)

            // 5. Review with custom dateText & photo
            repo.submitReview(
                product = saree,
                reviewerName = "Kavita Patel",
                rating = 5,
                title = "Rich Zari",
                message = "Loved the border weave!",
                imageUri = "drawable:img_hero_festive",
                dateText = "28 Nov 2026"
            )
            val reviews = dao.observeReviews().first().filter { it.productId == saree.id }
            assertEquals(1, reviews.size)
            assertEquals("28 Nov 2026", reviews.first().dateText)
            assertEquals("drawable:img_hero_festive", reviews.first().imageUri)

            // 6. Collection-scoped & date-window coupon discount
            val prodMap = mapOf(saree.id to saree, lehenga.id to lehenga)
            val sareeCart = listOf(
                CartItemEntity(
                    id = 1L,
                    userId = 1L,
                    productId = saree.id,
                    selectedSizeName = "Free Size",
                    selectedSizeNumber = "38",
                    selectedColour = "Crimson",
                    quantity = 1,
                    unitPrice = 1499.0
                ),
                CartItemEntity(
                    id = 2L,
                    userId = 1L,
                    productId = lehenga.id,
                    selectedSizeName = "M",
                    selectedSizeNumber = "38",
                    selectedColour = "Emerald",
                    quantity = 1,
                    unitPrice = 2199.0
                )
            )
            val bridalCoupon = CouponEntity(
                code = "BRIDAL10",
                collectionName = "Bridal Edit",
                discountType = "PERCENT",
                discountValue = 10.0,
                startDate = "2020-01-01",
                validTo = "2099-12-31",
                isActive = true
            )
            // Applies 10% ONLY to saree (1499), not lehenga (2199)
            assertEquals(149.9, computeCollectionCouponDiscount(bridalCoupon, sareeCart, prodMap, 3698.0), 0.01)

            // Collection mismatch -> 0
            val onlyLehengaCart = listOf(sareeCart[1])
            assertEquals(0.0, computeCollectionCouponDiscount(bridalCoupon, onlyLehengaCart, prodMap, 2199.0), 0.01)

            // Expired or future coupon -> 0
            val expiredCoupon = bridalCoupon.copy(validTo = "2020-01-02")
            val futureCoupon = bridalCoupon.copy(startDate = "2099-01-01")
            assertEquals(0.0, computeCollectionCouponDiscount(expiredCoupon, sareeCart, prodMap, 3698.0), 0.01)
            assertEquals(0.0, computeCollectionCouponDiscount(futureCoupon, sareeCart, prodMap, 3698.0), 0.01)

            // ALL scope -> full subtotal
            val allScopeCoupon = bridalCoupon.copy(collectionName = "ALL", discountType = "AMOUNT", discountValue = 300.0)
            assertEquals(300.0, computeCollectionCouponDiscount(allScopeCoupon, sareeCart, prodMap, 3698.0), 0.01)

            // 7. WebsiteStorefrontGenerator parity verification
            val webSettings = StoreSettingsEntity(
                codAllowed = false,
                facebookPixelCode = "<script>fbq('init','99887766');</script>"
            )
            val banners = listOf(splitBanner.copy(id = 5L, isActive = true))
            val campaigns = listOf(
                CampaignNotificationEntity(
                    id = 9L,
                    title = "Mega Bridal Flash",
                    body = "Extra festive perks today",
                    discountOffer = "FLAT 25% OFF",
                    type = "COLLECTION",
                    targetName = "Bridal Edit",
                    webNotificationOn = true,
                    appNotificationOn = true
                )
            )
            val collections = listOf(CollectionEntity(id = 1L, name = "Bridal Edit", isActive = true))
            val subcategories = listOf(SubcategoryEntity(id = 1L, categoryId = 1L, categoryName = "WOMEN", name = "Silk Sarees"))

            val html = com.example.util.WebsiteStorefrontGenerator.generateWebsiteHtml(
                settings = webSettings,
                products = listOf(saree.copy(videoLink = "https://youtube.com/watch?v=test123"), lehenga),
                categories = listOf(CategoryEntity(id = 1L, name = "WOMEN", collectionTag = "Royal")),
                coupons = listOf(bridalCoupon),
                banners = banners,
                campaigns = campaigns,
                collections = collections,
                subcategories = subcategories,
                reviews = reviews
            )
            assertTrue(html.contains("fbq('init','99887766')"))
            assertTrue(html.contains("web-campaign"))
            assertTrue(html.contains("FLAT 25% OFF"))
            assertTrue(html.contains("banner-desk"))
            assertTrue(html.contains("banner-mob"))
            assertTrue(html.contains("filterCol('bridal edit'"))
            assertTrue(html.contains("Silk Sarees"))
            assertTrue(html.contains("28 Nov 2026"))
            assertTrue(html.contains("Watch Product Video"))
            assertTrue(html.contains("Share WhatsApp (w/ Desc)"))
            assertTrue(html.contains("submitLeadJson"))
            assertTrue(html.contains("\"codAllowed\":false"))
            assertTrue(html.contains("computeWebCouponDiscount"))
            assertTrue(html.contains(DEFAULT_SHARED_APP_URL))
            assertTrue(html.contains("Copy App Link"))
            assertEquals(DEFAULT_SHARED_APP_URL, StoreSettingsEntity().effectiveAppUrl())
            assertEquals(
                DEFAULT_SHARED_APP_URL,
                StoreSettingsEntity(appUrlLink = "https://ais-pre-dead.asia-northeast1.run.app").effectiveAppUrl()
            )
            assertEquals(
                "https://play.google.com/store/apps/details?id=com.gyanvi",
                StoreSettingsEntity(appUrlLink = "https://play.google.com/store/apps/details?id=com.gyanvi").effectiveAppUrl()
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun `app check debug token persists synchronously and gemini stylist plus ai copywriter ui work`() {
        val app = ApplicationProvider.getApplicationContext<Application>()

        // 1. Verify App Check helper persists debug token into Firebase App Check SharedPreferences synchronously
        val tokenIntent = android.content.Intent().apply {
            putExtra("FIREBASE_APPCHECK_DEBUG_TOKEN", "test-debug-token-12345")
        }
        com.example.util.configureAppCheck(app, tokenIntent)
        val firebaseApp = com.google.firebase.FirebaseApp.getApps(app).firstOrNull()
        if (firebaseApp != null) {
            val prefs = app.getSharedPreferences(
                "com.google.firebase.appcheck.debug.store.${firebaseApp.persistenceKey}",
                android.content.Context.MODE_PRIVATE
            )
            assertEquals("test-debug-token-12345", prefs.getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null))
        }

        // 2. Verify Gemini model constant & prompt/copy formatting
        assertEquals("gemini-3.8-flash", GEMINI_DEFAULT_MODEL)
        val formattedCopy = GeneratedProductCopy(
            description = "Elegant pink rayon kurti with hand-block floral prints.",
            highlights = listOf("Breathable rayon", "A-line flared fit"),
            stylingTip = "Pair with ivory jhumkas and Kolhapuri flats."
        ).toFormattedProductDescription()
        assertTrue(formattedCopy.contains("Elegant pink rayon kurti"))
        assertTrue(formattedCopy.contains("Key Highlights:"))
        assertTrue(formattedCopy.contains("• Breathable rayon"))
        assertTrue(formattedCopy.contains("Style Tip: Pair with ivory jhumkas"))

        val stylistPrompt = GeminiAiService.buildStylistPrompt(
            userQuestion = "Suggest festive wear",
            storeName = "GYANVI DRESSES",
            catalogProducts = listOf(
                ProductEntity(
                    id = 1L,
                    name = "Floral Pink Kurti",
                    categoryName = "WOMEN",
                    subcategoryName = "Kurtis",
                    colourName = "Pink",
                    fabricMaterial = "Rayon",
                    description = "Festive kurti",
                    price = 799.0,
                    strikePrice = 1199.0,
                    status = "ACTIVE"
                )
            )
        )
        assertTrue(stylistPrompt.contains("GYANVI DRESSES"))
        assertTrue(stylistPrompt.contains("Floral Pink Kurti"))
        assertTrue(stylistPrompt.contains("Suggest festive wear"))

        // 3. Verify Customer AI Stylist dialog opens from Home
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_customer_login").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10000) {
            composeRule.onAllNodesWithTag("user_home_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("user_home_list").performScrollToNode(hasTestTag("home_ai_stylist_btn"))
        composeRule.onNodeWithTag("home_ai_stylist_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("gemini_stylist_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("gemini_stylist_input").assertExists()
        composeRule.onNodeWithTag("gemini_stylist_photo_btn").assertExists()
        composeRule.onNodeWithTag("gemini_stylist_send_btn").assertExists()
        composeRule.onNodeWithTag("gemini_stylist_close_btn").performClick()

        // 4. Verify Admin Product Editor displays AI Write Description button
        composeRule.onNodeWithTag("mode_admin_panel").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_tab_products").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("admin_tab_products").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("admin_add_product_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("admin_add_product_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithTag("seller_ai_write_desc_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("seller_ai_write_desc_btn").performScrollTo().assertExists()
    }
}
