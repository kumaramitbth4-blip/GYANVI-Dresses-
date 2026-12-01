package com.example.ui.seller

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.launch

data class SellerHelpTopic(
    val title: String,
    val category: String,
    val guidance: String,
    val checklist: List<String>
)

val RETURNS_RTO_EXCHANGE_ISSUES: List<SellerHelpTopic> = listOf(
    SellerHelpTopic(
        title = "I have received wrong return",
        category = "Returns/RTO & Exchange",
        guidance = "Raise a Wrong Return claim within 48 hours of return delivery with clear unboxing photos, shipping label, and barcode visible.",
        checklist = listOf("Capture 360-degree parcel unboxing video/photos", "Verify AWB & Return Tracking Number", "Submit claim for 100% reimbursement review")
    ),
    SellerHelpTopic(
        title = "I have received damaged return",
        category = "Returns/RTO & Exchange",
        guidance = "If the dress, embroidery, or packaging arrived torn or stained in reverse transit, attach damage photos and video proof to claim protection.",
        checklist = listOf("Photo of damaged product & outer polybag", "AWB sticker closeup", "Expected claim review within 1 business day")
    ),
    SellerHelpTopic(
        title = "I have not received my Return/RTO shipment",
        category = "Returns/RTO & Exchange",
        guidance = "Shipments older than 21 days from return creation without delivery are eligible for Lost Return/RTO compensation.",
        checklist = listOf("Check Return Tracking status (In transit / Out for Delivery)", "Confirm dispatch manifest date", "Raise ticket if overdue > 21 days")
    ),
    SellerHelpTopic(
        title = "Item/s are missing in my return",
        category = "Returns/RTO & Exchange",
        guidance = "When dupatta, blouse piece, or multi-quantity items are missing from a returned parcel, upload parcel weight & unboxing proof.",
        checklist = listOf("Mention exact missing item count", "Upload parcel weighing scale image if available", "Attach AWB & order code")
    ),
    SellerHelpTopic(
        title = "I have received a wrong barcoded package in RTO",
        category = "Returns/RTO & Exchange",
        guidance = "Scan or enter the mismatched AWB/barcode printed on the RTO pouch alongside your original manifest order code.",
        checklist = listOf("Photo showing barcode mismatch", "Original order code & AWB number", "Wrong RTO compensation credited after hub verification")
    ),
    SellerHelpTopic(
        title = "I have received used product as return",
        category = "Returns/RTO & Exchange",
        guidance = "Worn, washed, or tag-removed garments violate buyer return QC. Upload tag & fabric condition images for Wrong/Defective claim.",
        checklist = listOf("Close-up of missing price tag or wear marks", "Unboxing video proof", "Full seller protection payout upon verification")
    ),
    SellerHelpTopic(
        title = "Return/RTO product not received but marked delivered - Need Proof of Delivery",
        category = "Returns/RTO & Exchange",
        guidance = "Request signed Proof of Delivery (POD) and courier executive OTP/GPS log if Return Tracking shows Delivered without physical handover.",
        checklist = listOf("Verify warehouse receiver details", "Raise POD request within 72 hours", "Courier hub will share POD & geo-stamp within 1 day")
    ),
    SellerHelpTopic(
        title = "I have an issue with Exchange order",
        category = "Returns/RTO & Exchange",
        guidance = "Track size-exchange pickups and forward replacement dispatches together using the linked AWB and exchange tracking ID.",
        checklist = listOf("Enter original & exchange AWB", "Specify size/colour mismatch or pickup delay", "Priority logistics escalation")
    ),
    SellerHelpTopic(
        title = "Return/RTO Delivery Issue - False Attempt by Logistic Partner",
        category = "Returns/RTO & Exchange",
        guidance = "Report fake 'Warehouse Closed' or 'Seller Unavailable' courier remarks to trigger immediate next-day re-attempt.",
        checklist = listOf("Confirm warehouse pickup hours & phone", "Attach screenshot/attempt timestamp", "Courier nodal team schedules urgent re-attempt")
    ),
    SellerHelpTopic(
        title = "I am not able to generate invoice for exchange order",
        category = "Returns/RTO & Exchange",
        guidance = "Exchange GST invoices auto-sync once original item passes Return QC. Raise a ticket with Order Code to regenerate GST credit/debit note.",
        checklist = listOf("Provide Order Code & Seller GSTIN", "Check Buyer state code & HSN", "GST invoice link unlocked in Orders tab")
    ),
    SellerHelpTopic(
        title = "I have received an RTO in a non-barcoded package",
        category = "Returns/RTO & Exchange",
        guidance = "Non-barcoded RTO packets require inner invoice slip + outer package photo for hub reconciliation and claim eligibility.",
        checklist = listOf("Upload photo of outer non-barcoded pouch", "Enter AWB & courier partner name", "Reconciliation team links packet to your ledger")
    ),
    SellerHelpTopic(
        title = "I am unable to raise Wrong Return / RTO claims",
        category = "Returns/RTO & Exchange",
        guidance = "If the claim button is disabled due to missing AWB sync or expired window, submit manual claim details here with proof.",
        checklist = listOf("Enter Order Code & AWB Number manually", "Attach images/video", "Manual override ticket processed in 1 day")
    ),
    SellerHelpTopic(
        title = "Order return shipping charge fee issue",
        category = "Returns/RTO & Exchange",
        guidance = "Reverse shipping charges (Incl. GST) follow the weight slab Rate Card (₹157 upto 500gm, ₹175 for 501-1000gm, ₹218 for 1001-1500gm). RTO & No Return No Charge carry ₹0 reverse charge.",
        checklist = listOf("Compare charged weight vs product Rate Card slab", "Check if order was No Return No Charge", "Overcharge variance refunded to Seller balance")
    ),
    SellerHelpTopic(
        title = "When will I receive my wrong return related compensation",
        category = "Returns/RTO & Exchange",
        guidance = "Approved Wrong Return & Lost RTO compensations are credited directly to your Seller Available Balance within 48 hours of QC verification.",
        checklist = listOf("Track live payout state in Claim Tracking", "Check Wallet & Seller Payout ledger", "Escalate if APPROVED > 48 hours")
    ),
    SellerHelpTopic(
        title = "I want to stop using the Wrong/Defective Returns Feature",
        category = "Returns/RTO & Exchange",
        guidance = "You can opt out of the Wrong/Defective auto-claim screening workflow at any time by submitting an opt-out confirmation below.",
        checklist = listOf("Pending claims stay active until settled", "Standard RTO tracking continues normally", "Opt-out takes effect within 24 hours")
    ),
    SellerHelpTopic(
        title = "My order has been marked as Returnless Refund. What is Returnless Refund?",
        category = "Returns/RTO & Exchange",
        guidance = "For low-ticket items where reverse logistics exceeds item cost, buyers receive instant refund without physical return; eligible seller protection credits apply automatically.",
        checklist = listOf("₹0 reverse shipping fee deducted", "No physical parcel return expected", "Raise ticket if seller protection credit is missing")
    ),
    SellerHelpTopic(
        title = "Other Returns/RTO and Exchange related issue",
        category = "Returns/RTO & Exchange",
        guidance = "Describe any custom Return, RTO, Exchange, AWB, courier, or reverse fee query. Expect response within 1 day.",
        checklist = listOf("Include Order Code, Tracking & AWB", "Attach photo or video evidence", "Callback number for priority Seller Support")
    )
)

val SELLER_HELP_CATEGORIES: Map<String, List<SellerHelpTopic>> = linkedMapOf(
    "Returns/RTO & Exchange" to RETURNS_RTO_EXCHANGE_ISSUES,
    "Cataloging & Pricing" to listOf(
        SellerHelpTopic(
            title = "High ASP category eligibility criteria?",
            category = "Cataloging & Pricing",
            guidance = "Catalogs above ₹1,499 with verified fabric specs, multi-angle photos, and low return rate (<6%) qualify for High ASP Bridal & Couture visibility.",
            checklist = listOf("Maintain >= 4.2★ rating", "Provide exact size chart & GST/HSN", "Enable prepaid & COD rules properly")
        ),
        SellerHelpTopic(
            title = "When will my catalog be eligible to get the Gold tag?",
            category = "Cataloging & Pricing",
            guidance = "Gold Supplier Tag unlocks automatically after 25 fulfilled orders with <3% seller cancellations and >= 4.5★ buyer rating.",
            checklist = listOf("Complete Seller KYC verification", "Maintain 24h dispatch SLA", "Tag refreshes weekly")
        ),
        SellerHelpTopic(
            title = "How to find catalogs in High ASP category?",
            category = "Cataloging & Pricing",
            guidance = "Open Products tab in Seller Hub and filter Bridal Lehenga, Royal Ethnic Silk, and Festive Sets priced ₹1,499+.",
            checklist = listOf("Use high-res studio shots", "Add product short video link", "Set competitive strike MRP")
        ),
        SellerHelpTopic(
            title = "Others",
            category = "Cataloging & Pricing",
            guidance = "Raise a cataloging, HSN, GST %, price update, or approval queue query.",
            checklist = listOf("Provide Product ID / SKU", "Describe update needed")
        )
    ),
    "Orders & Delivery" to listOf(
        SellerHelpTopic("Order pickup delayed by courier partner", "Orders & Delivery", "Raise pickup escalation with Order Code & AWB for same-day courier hub follow-up.", listOf("Keep parcel packed & labelled", "Share AWB")),
        SellerHelpTopic("Unable to mark Ready to Ship / generate label", "Orders & Delivery", "Verify buyer pincode & parcel weight before label generation.", listOf("Check Courier & AWB in Orders tab"))
    ),
    "Payments" to listOf(
        SellerHelpTopic("Settlement payout not credited to bank/UPI", "Payments", "Check KYC & Bank details (IFSC, Account No, UPI ID) and order delivery settlement cycle.", listOf("Verify KYC status APPROVED")),
        SellerHelpTopic("TDS / TCS / GST commission invoice query", "Payments", "Download Financial CSV or GST invoices for monthly tax reconciliation.", listOf("Verify Seller GSTIN"))
    ),
    "Inventory" to listOf(
        SellerHelpTopic("Stock count mismatch or Out of Stock alert", "Inventory", "Edit product stock directly in Products tab to immediately sync App & Website visibility.", listOf("Check pending orders reserved stock"))
    ),
    "Account" to listOf(
        SellerHelpTopic("Update GSTIN, PAN, Warehouse address or Bank KYC", "Account", "Open Seller Hub -> KYC & Bank tab to edit or delete and resubmit KYC details.", listOf("Keep PAN & Bank IFSC ready"))
    ),
    "Advertisements & Promotions" to listOf(
        SellerHelpTopic("Boost my festive dresses with homepage banner / coupon", "Advertisements & Promotions", "Contact Seller Growth desk to feature collections in Festive Edit or apply coupon campaigns.", listOf("Provide collection name & discount %"))
    ),
    "Instant Cash" to listOf(
        SellerHelpTopic("Early payout / Instant Cash settlement eligibility", "Instant Cash", "Approved KYC sellers with regular deliveries unlock instant settlement requests.", listOf("Check Available Balance in Dashboard"))
    ),
    "Others" to listOf(
        SellerHelpTopic("Other seller marketplace query", "Others", "Submit any general marketplace, technical, or policy question for 1-day response.", listOf("Describe issue & callback number"))
    )
)

private enum class HelpScreenStep {
    ISSUES_HOME,
    ISSUE_DETAIL,
    TICKET_STEP_1,
    TICKET_STEP_2
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerReturnsHelpDialog(
    viewModel: GyanviViewModel,
    sellerId: Long,
    orders: List<OrderEntity>,
    initialCategory: String = "Returns/RTO & Exchange",
    initialIssueTitle: String? = null,
    initialOrder: OrderEntity? = null,
    startDirectlyAtTicket: Boolean = false,
    defaultCallbackPhone: String,
    onTicketSubmitted: (SellerReturnClaimEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var activeCategory by remember { mutableStateOf(initialCategory) }
    var helpSearch by remember { mutableStateOf("") }
    val issuesForCategory = remember(activeCategory) {
        SELLER_HELP_CATEGORIES[activeCategory] ?: RETURNS_RTO_EXCHANGE_ISSUES
    }
    var selectedTopic by remember {
        mutableStateOf(
            issuesForCategory.firstOrNull { it.title == initialIssueTitle }
                ?: issuesForCategory.first()
        )
    }
    var currentStep by remember {
        mutableStateOf(
            when {
                startDirectlyAtTicket -> HelpScreenStep.TICKET_STEP_1
                initialIssueTitle != null -> HelpScreenStep.ISSUE_DETAIL
                else -> HelpScreenStep.ISSUES_HOME
            }
        )
    }
    var helpfulVote by remember { mutableStateOf("") }

    // Step 1 fields
    var issueDropdownExpanded by remember { mutableStateOf(false) }
    var selectedIssueText by remember { mutableStateOf(initialIssueTitle ?: selectedTopic.title) }
    var description by remember { mutableStateOf("") }
    var callbackPhone by remember {
        mutableStateOf(defaultCallbackPhone.filter { it.isDigit() }.takeLast(10).ifBlank { "9876543210" })
    }

    // Step 2 extra fields
    var selectedOrderId by remember { mutableStateOf(initialOrder?.id ?: -1L) }
    var customOrderCode by remember { mutableStateOf(initialOrder?.orderCode ?: "") }
    var productName by remember { mutableStateOf(initialOrder?.itemsSummary ?: "") }
    var categoryName by remember { mutableStateOf("Ethnic Wear") }
    var trackingNumber by remember { mutableStateOf("") }
    var awbNumber by remember { mutableStateOf(initialOrder?.awbNumber?.takeIf { !it.startsWith("PENDING") }.orEmpty()) }
    var courierName by remember { mutableStateOf(initialOrder?.courierName ?: "Shiprocket Express") }
    var returnType by remember { mutableStateOf("CUSTOMER_RETURN") }
    var rtoStatus by remember { mutableStateOf("IN_TRANSIT") }
    var weightGramsText by remember { mutableStateOf("450") }
    var otherDetails by remember { mutableStateOf("") }
    val uploadedImages = remember { mutableStateListOf<String>() }
    val uploadedVideos = remember { mutableStateListOf<String>() }
    var manualVideoInput by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        uris.forEach { uri ->
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val s = uri.toString()
            if (s !in uploadedImages) uploadedImages.add(s)
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val s = uri.toString()
            if (s !in uploadedVideos) uploadedVideos.add(s)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().testTag("seller_help_dialog"),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (currentStep) {
                                    HelpScreenStep.ISSUES_HOME -> activeCategory
                                    HelpScreenStep.ISSUE_DETAIL -> "Help Article"
                                    HelpScreenStep.TICKET_STEP_1 -> "Describe your issue"
                                    HelpScreenStep.TICKET_STEP_2 -> "Additional Claim Details"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    when (currentStep) {
                                        HelpScreenStep.ISSUES_HOME -> onDismiss()
                                        HelpScreenStep.ISSUE_DETAIL -> currentStep = HelpScreenStep.ISSUES_HOME
                                        HelpScreenStep.TICKET_STEP_1 -> currentStep = HelpScreenStep.ISSUE_DETAIL
                                        HelpScreenStep.TICKET_STEP_2 -> currentStep = HelpScreenStep.TICKET_STEP_1
                                    }
                                },
                                modifier = Modifier.size(48.dp).testTag("seller_help_back_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(48.dp).testTag("seller_help_close_btn")
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close Help")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                when (currentStep) {
                    HelpScreenStep.ISSUES_HOME -> {
                        val visibleTopics = remember(issuesForCategory, helpSearch) {
                            val q = helpSearch.trim().lowercase()
                            if (q.isBlank()) issuesForCategory
                            else issuesForCategory.filter {
                                it.title.lowercase().contains(q) || it.guidance.lowercase().contains(q)
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("seller_help_issues_list"),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item {
                                OutlinedTextField(
                                    value = helpSearch,
                                    onValueChange = { helpSearch = it },
                                    label = { Text("Search $activeCategory topics") },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("seller_help_search_input")
                                )
                            }
                            items(visibleTopics, key = { "${it.category}::${it.title}" }) { topic ->
                                Card(
                                    onClick = {
                                        selectedTopic = topic
                                        selectedIssueText = topic.title
                                        helpfulVote = ""
                                        currentStep = HelpScreenStep.ISSUE_DETAIL
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            topic.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Open topic",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            item {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "FIND MORE HELP",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                            items(SELLER_HELP_CATEGORIES.keys.toList(), key = { it }) { catName ->
                                val isActive = catName == activeCategory
                                Card(
                                    onClick = {
                                        activeCategory = catName
                                        helpSearch = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.testTag("help_category_${catName.lowercase().replace(" ", "_")}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                            Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text(catName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                        }
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open category")
                                    }
                                }
                            }
                        }
                    }

                    HelpScreenStep.ISSUE_DETAIL -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                                .testTag("seller_help_detail_view"),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(selectedTopic.category, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(selectedTopic.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(selectedTopic.guidance, style = MaterialTheme.typography.bodyLarge)
                                    HorizontalDivider()
                                    Text("Quick Action Checklist", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    selectedTopic.checklist.forEach { step ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                            Text(step, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }

                            if (selectedTopic.title.contains("stop using the Wrong/Defective", ignoreCase = true)) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.recordHelpArticleFeedback(selectedTopic.title, helpful = true, optOutRequested = true)
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("Submit Wrong/Defective Returns Opt-Out Request")
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Was this information helpful?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FilterChip(
                                            selected = helpfulVote == "YES",
                                            onClick = {
                                                helpfulVote = "YES"
                                                viewModel.recordHelpArticleFeedback(selectedTopic.title, helpful = true)
                                            },
                                            label = { Text("Yes") },
                                            leadingIcon = { Icon(Icons.Outlined.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            modifier = Modifier.testTag("help_feedback_yes_btn")
                                        )
                                        FilterChip(
                                            selected = helpfulVote == "NO",
                                            onClick = {
                                                helpfulVote = "NO"
                                                viewModel.recordHelpArticleFeedback(selectedTopic.title, helpful = false)
                                            },
                                            label = { Text("No") },
                                            leadingIcon = { Icon(Icons.Outlined.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            modifier = Modifier.testTag("help_feedback_no_btn")
                                        )
                                    }
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Having this issue?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("Expect response in 1 day", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(
                                        onClick = {
                                            selectedIssueText = selectedTopic.title
                                            currentStep = HelpScreenStep.TICKET_STEP_1
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("help_raise_ticket_btn")
                                    ) {
                                        Text("Raise a Ticket")
                                    }
                                }
                            }
                        }
                    }

                    HelpScreenStep.TICKET_STEP_1 -> {
                        val allDropdownIssues = remember(activeCategory) {
                            (SELLER_HELP_CATEGORIES[activeCategory]?.map { it.title } ?: emptyList()) +
                                RETURNS_RTO_EXCHANGE_ISSUES.map { it.title }
                        }.distinct()
                        val validPhone = callbackPhone.filter { it.isDigit() }.length >= 10
                        val canProceed = description.isNotBlank() && validPhone

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .imePadding()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                                .testTag("ticket_step_1_form"),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("Step 1 of 2 • Issue & Callback Details", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

                            ExposedDropdownMenuBox(
                                expanded = issueDropdownExpanded,
                                onExpandedChange = { issueDropdownExpanded = !issueDropdownExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedIssueText,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Issue *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = issueDropdownExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor().testTag("ticket_issue_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = issueDropdownExpanded,
                                    onDismissRequest = { issueDropdownExpanded = false }
                                ) {
                                    allDropdownIssues.forEach { issueOpt ->
                                        DropdownMenuItem(
                                            text = { Text(issueOpt, style = MaterialTheme.typography.bodyMedium) },
                                            onClick = {
                                                selectedIssueText = issueOpt
                                                issueDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = Color(0xFFFFF8E1),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFFFE082)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, tint = Color(0xFFF57F17))
                                    Text(
                                        "Tell us more about the issue for better assistance — extra inputs will be asked on the Next step",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF4E342E)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedTextField(
                                    value = description,
                                    onValueChange = { if (it.length <= 1000) description = it },
                                    label = { Text("Description *") },
                                    placeholder = { Text("Explain what happened with Return/RTO, parcel, or fee...") },
                                    minLines = 4,
                                    modifier = Modifier.fillMaxWidth().testTag("ticket_description_input")
                                )
                                Text(
                                    "${description.length}/1000",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.End).testTag("ticket_char_counter")
                                )
                            }

                            OutlinedTextField(
                                value = callbackPhone,
                                onValueChange = { callbackPhone = it.filter { ch -> ch.isDigit() }.take(10) },
                                label = { Text("Callback Number *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("ticket_callback_input")
                            )

                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ticket_step1_cancel_btn")
                                ) {
                                    Text("Cancel")
                                }
                                Button(
                                    onClick = { currentStep = HelpScreenStep.TICKET_STEP_2 },
                                    enabled = canProceed,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ticket_step1_next_btn")
                                ) {
                                    Text("Next")
                                }
                            }
                        }
                    }

                    HelpScreenStep.TICKET_STEP_2 -> {
                        val linkedOrder = orders.firstOrNull { it.id == selectedOrderId }
                        val parsedWeight = weightGramsText.toIntOrNull()?.coerceAtLeast(100) ?: 450
                        val estReverseFee = if (rtoStatus == "NO_RETURN_NO_CHARGE") 0 else calculateReverseShippingCharge(parsedWeight).toInt()

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .imePadding()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                                .testTag("ticket_step_2_form"),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Step 2 of 2 • Tracking, AWB, Media Proof & Other Details", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("Issue: $selectedIssueText", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)

                            Text("Select Related Order (or Other)", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedOrderId == -1L,
                                    onClick = { selectedOrderId = -1L },
                                    label = { Text("Other / Custom") },
                                    modifier = Modifier.testTag("claim_order_other_chip")
                                )
                                orders.forEach { ord ->
                                    FilterChip(
                                        selected = selectedOrderId == ord.id,
                                        onClick = {
                                            selectedOrderId = ord.id
                                            customOrderCode = ord.orderCode
                                            productName = ord.itemsSummary
                                            awbNumber = ord.awbNumber
                                            courierName = ord.courierName
                                        },
                                        label = { Text(ord.orderCode) }
                                    )
                                }
                            }

                            if (selectedOrderId == -1L) {
                                OutlinedTextField(
                                    value = customOrderCode,
                                    onValueChange = { customOrderCode = it.uppercase() },
                                    label = { Text("Order / Sub-order Code") },
                                    placeholder = { Text("e.g. GYN-1042 or OTHER") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("claim_order_code_input")
                                )
                            }
                            OutlinedTextField(
                                value = productName,
                                onValueChange = { productName = it },
                                label = { Text("Product / SKU Summary") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("claim_product_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = trackingNumber,
                                    onValueChange = { trackingNumber = it.uppercase() },
                                    label = { Text("Tracking Number") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("claim_tracking_input")
                                )
                                OutlinedTextField(
                                    value = awbNumber,
                                    onValueChange = { awbNumber = it.uppercase() },
                                    label = { Text("AWB Number") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("claim_awb_input")
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = courierName,
                                    onValueChange = { courierName = it },
                                    label = { Text("Courier Partner") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = weightGramsText,
                                    onValueChange = { weightGramsText = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = { Text("Weight (gm) • Est ₹$estReverseFee") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Text("Return Type & Tracking State", style = MaterialTheme.typography.labelMedium)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("CUSTOMER_RETURN", "RTO", "EXCHANGE", "RETURNLESS_REFUND").forEach { rt ->
                                    FilterChip(
                                        selected = returnType == rt,
                                        onClick = { returnType = rt },
                                        label = { Text(rt.replace("_", " ")) }
                                    )
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED", "LOST", "NO_RETURN_NO_CHARGE", "DISPOSED").forEach { st ->
                                    FilterChip(
                                        selected = rtoStatus == st,
                                        onClick = { rtoStatus = st },
                                        label = { Text(st.replace("_", " ")) }
                                    )
                                }
                            }

                            Text("Upload Photo & Video Evidence (Zero-Permission Picker)", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                FilledTonalButton(
                                    onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("claim_upload_images_btn")
                                ) {
                                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Upload Images (${uploadedImages.size})")
                                }
                                FilledTonalButton(
                                    onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("claim_upload_video_btn")
                                ) {
                                    Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Upload Video (${uploadedVideos.size})")
                                }
                            }
                            if (uploadedImages.isNotEmpty()) {
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    uploadedImages.forEach { uri ->
                                        GyanviAsyncImage(
                                            imageUri = uri,
                                            contentDescription = "Uploaded claim image",
                                            maxSizePx = 140,
                                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = manualVideoInput,
                                    onValueChange = { manualVideoInput = it },
                                    label = { Text("Or Paste Unboxing Video URL") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("claim_video_link_input")
                                )
                                Button(
                                    onClick = {
                                        if (manualVideoInput.isNotBlank()) {
                                            uploadedVideos.add(manualVideoInput.trim())
                                            manualVideoInput = ""
                                        }
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("claim_add_video_btn")
                                ) { Text("Add") }
                            }

                            OutlinedTextField(
                                value = otherDetails,
                                onValueChange = { otherDetails = it },
                                label = { Text("Other Option / Additional Notes (POD, Package Weight, GST)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("claim_other_details_input")
                            )

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedButton(
                                    onClick = { currentStep = HelpScreenStep.TICKET_STEP_1 },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Back")
                                }
                                Button(
                                    onClick = {
                                        viewModel.submitSellerReturnClaim(
                                            sellerId = sellerId,
                                            issueCategory = activeCategory,
                                            issueTitle = selectedIssueText,
                                            description = description,
                                            callbackPhone = callbackPhone,
                                            order = linkedOrder,
                                            customOrderCode = customOrderCode,
                                            productName = productName,
                                            categoryName = categoryName,
                                            trackingNumber = trackingNumber,
                                            awbNumber = awbNumber,
                                            courierName = courierName,
                                            returnType = returnType,
                                            rtoStatus = rtoStatus,
                                            weightGrams = parsedWeight,
                                            otherDetails = otherDetails,
                                            imageUris = uploadedImages.toList(),
                                            videoUris = uploadedVideos.toList(),
                                            helpfulVote = helpfulVote,
                                            context = context,
                                            onSubmitted = { claim -> onTicketSubmitted(claim) }
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("claim_submit_ticket_btn")
                                ) {
                                    Text("Submit Ticket")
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
fun HowItWorksDialog(
    onOpenHelpCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeLangGuide by remember { mutableStateOf("ENGLISH") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("How it Works?", fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close How it Works")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()).testTag("how_it_works_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(
                    Triple("ENGLISH", "Return Reconciliation Panel Help Video (English)", "Learn how to track In-transit/RTO parcels, verify Rate Card weight slabs, export CSV data, and raise Wrong Return claims with photo/video proof."),
                    Triple("HINDI", "Return Reconciliation Panel Help Video (Hindi)", "जानें Return / RTO ऑर्डर्स को ट्रैक करना, Rate Card चार्ज देखना, Table CSV डाउनलोड करना और Wrong/Damaged Return का क्लेम दर्ज करना।")
                ).forEach { (key, title, summary) ->
                    val expanded = activeLangGuide == key
                    Card(
                        onClick = { activeLangGuide = key },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    color = Color(0xFFD32F2F),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.size(width = 40.dp, height = 28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = "Play guide video", tint = Color.White)
                                    }
                                }
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            }
                            if (expanded) {
                                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = {
                                            runCatching {
                                                val query = Uri.encode("ecommerce return reconciliation seller help $key")
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$query")))
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Watch Video")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenHelpCenter()
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Open Help Desk")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun RateCardDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sampleWeightInput by remember { mutableStateOf("450") }
    val sampleGrams = sampleWeightInput.toIntOrNull()?.coerceAtLeast(100) ?: 450
    val sampleFee = calculateReverseShippingCharge(sampleGrams).toInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Rate Card", fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Rate Card")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()).testTag("rate_card_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Reverse shipping charges (Including GST) based on parcel weight.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Charges applicable include reverse shipping costs of logistics partner, other platform fees/charges (as may be applicable to you) and applicable taxes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Horizontal scrollable slab grid matching screenshot
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    REVERSE_SHIPPING_RATE_CARD.forEach { slab ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.width(118.dp).padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(slab.weightLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                HorizontalDivider()
                                Text("₹${slab.chargeInr}${if (slab.minGrams > 2500) "+" else ""}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(slab.gstIncludedNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Interactive slab calculator
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Check Reverse Charge for Parcel Weight", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = sampleWeightInput,
                            onValueChange = { sampleWeightInput = it.filter { c -> c.isDigit() }.take(5) },
                            label = { Text("Parcel Weight (grams)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Estimated Reverse Charge (Incl. GST): ₹$sampleFee (RTO & No Return No Charge = ₹0)",
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "To see rate card for 2500gm and above weight slabs,",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = { scope.launch { ShareAndExportUtils.exportRateCardCsvAsync(context) } },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("download_entire_rate_card_btn")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Download entire rate card", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
