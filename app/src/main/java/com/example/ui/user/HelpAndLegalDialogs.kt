package com.example.ui.user

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.*
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils

internal val GYANVI_BALANCE_FAQS: List<Pair<String, String>> = listOf(
    "What is Gyanvi Balance?" to "Gyanvi Balance is your instant boutique wallet inside Gyanvi Dresses for faster checkout, instant refunds, and referral cash rewards.",
    "How can I add money to Gyanvi Balance?" to "Open Account > Gyanvi Balance, choose ₹250/₹500/₹1000 or a custom amount, pick UPI Instant or Card, and tap Add Money Now.",
    "How do I check my current Gyanvi Balance?" to "Your live balance is displayed on your Account card, next to Gyanvi Balance in Account > Others, and inside the Wallet Passbook.",
    "Can I use Gyanvi Balance with partial payment?" to "If your Gyanvi Balance covers the order total, pay 100% via Wallet. Otherwise add top-up funds or choose Prepaid/COD at checkout.",
    "Is Gyanvi Balance accepted on all dresses?" to "Yes! Gyanvi Balance can be used across Ethnic Wear, Kurtis & Sets, Kids Couture, and Bridal Lehenga collections.",
    "Can I withdraw Gyanvi Balance as cash to my bank?" to "Added top-up & refund Gyanvi Balance is reserved for shopping on Gyanvi Dresses, while Referral/Share Commission is withdrawable to Bank/UPI.",
    "How fast are refunds credited to Gyanvi Balance?" to "Instant Refund is credited to your Gyanvi Balance immediately after pickup confirmation or prepaid order cancellation.",
    "What is the validity of Gyanvi Balance?" to "Promotional & referral rewards stay valid for 1 year from credit date. Wallet top-ups remain active until spent.",
    "What happens to Gyanvi Balance if I return a dress?" to "The refund amount is credited straight back to your Gyanvi Balance without needing to re-enter bank details.",
    "Can I transfer Gyanvi Balance to another user?" to "No, Gyanvi Balance is linked to your verified mobile number and cannot be transferred to another account.",
    "What happens if an order paid with Gyanvi Balance is cancelled?" to "100% of the paid Gyanvi Balance is restored instantly to your wallet ledger.",
    "Will I lose my Gyanvi Balance if I uninstall the app?" to "No, as long as you do not delete your account, signing back in with your mobile number restores your profile.",
    "How do I earn referral rewards in Gyanvi Balance?" to "Invite friends via Refer & Earn or apply a friend's referral code to unlock ₹100+ cashback milestones.",
    "Are there extra discounts on paying via Gyanvi Balance?" to "Look for seasonal Gyanvi Balance & Prepaid deals offering up to 12% extra savings on your next boutique order.",
    "Can I pay shipping charges with Gyanvi Balance?" to "Yes, product price, GST, and applicable delivery charges are all covered seamlessly when paying with Gyanvi Balance.",
    "How do I track my wallet credit and debit passbook?" to "Every top-up, refund, referral bonus, and order deduction appears in Gyanvi Balance > Recent Transactions.",
    "Why was my COD advance refunded to Gyanvi Balance?" to "For faster settlement without bank delays, cancelled COD advance amounts credit directly to your Gyanvi Balance.",
    "Who do I contact for Gyanvi Balance disputes?" to "Reach our 24×7 Help Centre via WhatsApp support, Call Store, or raise a support ticket under Refund & Payment."
)

@Composable
fun HelpCentreDialog(
    settings: StoreSettingsEntity,
    currentUser: UserEntity,
    orders: List<OrderEntity>,
    onOpenLanguage: () -> Unit,
    onOpenPaymentRefund: () -> Unit,
    onSubmitTicket: (subject: String, message: String) -> Unit,
    onOpenOrders: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var subject by remember { mutableStateOf("Order / Delivery Help") }
    var message by remember { mutableStateOf("") }
    var showAllTopics by remember { mutableStateOf(false) }
    var expandedFaq by remember { mutableIntStateOf(0) }
    val latestOrder = orders.firstOrNull()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = if (showAllTopics) "GYANVI BALANCE & HELP FAQS" else "HELP CENTRE",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (showAllTopics) {
                            TextButton(onClick = { showAllTopics = false }) { Text("Back") }
                        }
                    }
                }

                if (showAllTopics) {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("All Help Topics (${GYANVI_BALANCE_FAQS.size} FAQs)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        GYANVI_BALANCE_FAQS.forEachIndexed { idx, (q, a) ->
                            Surface(
                                onClick = { expandedFaq = if (expandedFaq == idx) -1 else idx },
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${idx + 1}. $q", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        Icon(if (expandedFaq == idx) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                                    }
                                    if (expandedFaq == idx) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Multi-language Banner
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF2FF)),
                            border = BorderStroke(1.dp, Color(0xFF90CAF9))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.Translate, contentDescription = null, tint = Color(0xFF1565C0))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Help centre is now available in multiple languages",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF0D47A1)
                                    )
                                    Text("Active: ${currentUser.preferredLanguage}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1976D2))
                                }
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenLanguage()
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 38.dp).testTag("help_change_language_btn")
                                ) {
                                    Text("CHANGE LANGUAGE", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Quick Help with Orders
                        Text("Quick help with orders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (latestOrder != null) {
                            Card(
                                onClick = {
                                    onDismiss()
                                    onOpenOrders()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Last Order • ${latestOrder.orderCode}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                if (latestOrder.paymentMode == "COD") "COD Order" else "Prepaid Order",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(latestOrder.itemsSummary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(8.dp).background(SuccessGreen, CircleShape))
                                        Spacer(Modifier.width(6.dp))
                                        Text("${latestOrder.orderStatus} • ₹${latestOrder.totalPayable.toInt()}", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                onDismiss()
                                onOpenOrders()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Previous Orders (${orders.size})", style = MaterialTheme.typography.titleSmall)
                                Icon(Icons.Filled.ChevronRight, contentDescription = null)
                            }
                        }

                        // Order Related Issues
                        Text("Order related issues", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        listOf(
                            Triple("Order Status & Delivery", Icons.Outlined.LocalShipping, "ORDER_STATUS"),
                            Triple("Refund & Payment", Icons.Outlined.AccountBalanceWallet, "REFUND"),
                            Triple("Return & Exchange", Icons.Outlined.AssignmentReturn, "RETURN")
                        ).forEach { (label, icon, tag) ->
                            Surface(
                                onClick = {
                                    if (tag == "REFUND") {
                                        onDismiss()
                                        onOpenPaymentRefund()
                                    } else {
                                        subject = label
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null)
                                }
                            }
                        }

                        // Browse All Help Topics
                        FilledTonalButton(
                            onClick = { showAllTopics = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("help_browse_all_topics_btn")
                        ) {
                            Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Browse all help topics (${GYANVI_BALANCE_FAQS.size} FAQs)")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilledTonalButton(
                                onClick = {
                                    ShareAndExportUtils.openWhatsAppSupport(
                                        context,
                                        settings.whatsappNumber,
                                        "Hi ${settings.storeName}, I need help with my account (${currentUser.phone})."
                                    )
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                            ) {
                                Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp")
                            }
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.phone}"))
                                        dial.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(dial)
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                            ) {
                                Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call Store")
                            }
                        }

                        HorizontalDivider()
                        Text("Raise Support Ticket", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Topic / Order Code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            label = { Text("Describe your issue") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("help_ticket_message")
                        )
                        Button(
                            onClick = {
                                if (message.isNotBlank()) {
                                    onSubmitTicket(subject, message)
                                    onDismiss()
                                }
                            },
                            enabled = message.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("help_ticket_submit")
                        ) {
                            Text("Submit Ticket")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GyanviWalletBalanceDialog(
    currentUser: UserEntity,
    transactions: List<WalletTransactionEntity>,
    onAddMoney: (Double, String) -> Unit,
    onOpenWithdraw: () -> Unit,
    onDismiss: () -> Unit
) {
    var topUpAmount by remember { mutableStateOf("500") }
    var method by remember { mutableStateOf("UPI Instant") }
    var subPage by remember { mutableStateOf("MAIN") } // MAIN, TERMS, FAQS
    var expandHowToGet by remember { mutableStateOf(false) }
    var expandHowToUse by remember { mutableStateOf(false) }
    var expandWhyUse by remember { mutableStateOf(true) }
    var videoWalkthroughPlaying by remember { mutableStateOf(false) }
    var expandedFaq by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (subPage == "MAIN") onDismiss() else subPage = "MAIN" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = when (subPage) {
                                "TERMS" -> "GYANVI BALANCE TERMS"
                                "FAQS" -> "GYANVI BALANCE FAQS"
                                else -> "GYANVI BALANCE"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) { Text("Done") }
                    }
                }

                when (subPage) {
                    "TERMS" -> {
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Terms of Use", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            listOf(
                                "Instant Refund After Pickup" to "Choose Gyanvi Balance during dress return for instant credit once courier pickup succeeds.",
                                "Use Across Gyanvi Dresses" to "Balance can be applied toward any boutique order including prepaid & express dispatches.",
                                "Non-Withdrawable Wallet Balance" to "Added funds & refund credits remain inside your wallet for shopping; commission payouts can still be withdrawn to Bank/UPI.",
                                "1-Year Validity on Promotional Rewards" to "Promotional & referral credits remain active for 365 days from the date of credit."
                            ).forEach { (title, body) ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Text(
                                "Read All Terms & Conditions under Account > Legal and Policies.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    "FAQS" -> {
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GYANVI_BALANCE_FAQS.forEachIndexed { idx, (q, a) ->
                                Surface(
                                    onClick = { expandedFaq = if (expandedFaq == idx) -1 else idx },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            Icon(if (expandedFaq == idx) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                                        }
                                        if (expandedFaq == idx) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Balance Card
                            val totalWithdrawable = currentUser.walletBalance + currentUser.commissionBalance
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Your Balance", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                                            Text("₹${currentUser.walletBalance.toInt()}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Commission", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                                            Text("₹${currentUser.commissionBalance.toInt()}", style = MaterialTheme.typography.titleLarge, color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f))
                                    Text(
                                        text = "Total Withdrawable (Wallet + Commission): ₹${totalWithdrawable.toInt()}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ChampagneGoldLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Add Money Section
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Add Money to Gyanvi Balance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("250", "500", "1000", "2000").forEach { preset ->
                                            FilterChip(selected = topUpAmount == preset, onClick = { topUpAmount = preset }, label = { Text("₹$preset") })
                                        }
                                    }
                                    OutlinedTextField(
                                        value = topUpAmount,
                                        onValueChange = { topUpAmount = it },
                                        label = { Text("Top-up Amount (₹)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("UPI Instant", "Card / NetBanking").forEach { m ->
                                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            val amt = topUpAmount.toDoubleOrNull() ?: 0.0
                                            onAddMoney(amt, method)
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wallet_add_money_btn")
                                    ) {
                                        Text("Add Money Now", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenWithdraw()
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("wallet_total_withdraw_btn")
                                    ) {
                                        Text("Total Withdrawal (Withdraw All ₹${(currentUser.walletBalance + currentUser.commissionBalance).toInt()})")
                                    }
                                }
                            }

                            // Accordion 1: How to get Gyanvi Balance?
                            WalletAccordionCard(
                                title = "How to get Gyanvi Balance?",
                                expanded = expandHowToGet,
                                onToggle = { expandHowToGet = !expandHowToGet }
                            ) {
                                Text(
                                    "1. Select Gyanvi Balance as your refund method during return.\n2. Invite friends via Refer & Earn for ₹119 milestone rewards.\n3. Add instant top-up via UPI or Card above.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    onClick = { videoWalkthroughPlaying = !videoWalkthroughPlaying },
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            if (videoWalkthroughPlaying) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle,
                                            contentDescription = "Walkthrough preview",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Column {
                                            Text(
                                                if (videoWalkthroughPlaying) "Playing Walkthrough..." else "Watch 30-sec Refund Guide",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text("Step-by-step instant credit after pickup", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            // Accordion 2: How to use on the next order?
                            WalletAccordionCard(
                                title = "How to use on the next order?",
                                expanded = expandHowToUse,
                                onToggle = { expandHowToUse = !expandHowToUse }
                            ) {
                                Text(
                                    "At Cart or Direct Checkout, select Wallet (Gyanvi Balance) under Payment Mode to deduct the full amount instantly with zero gateway fees.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Accordion 3: Why use Gyanvi Balance?
                            WalletAccordionCard(
                                title = "Why use Gyanvi Balance?",
                                expanded = expandWhyUse,
                                onToggle = { expandWhyUse = !expandWhyUse }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WalletBenefitTile("RETURN", "No payment details needed", Icons.Outlined.AssignmentReturn, Modifier.weight(1f))
                                    WalletBenefitTile("REFUND", "Instant Refund after pickup", Icons.Outlined.Bolt, Modifier.weight(1f))
                                    WalletBenefitTile("NEXT ORDER", "Upto 12% OFF on next order", Icons.Outlined.LocalOffer, Modifier.weight(1f))
                                }
                            }

                            // Terms of Use > & FAQs >
                            Surface(
                                onClick = { subPage = "TERMS" },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("wallet_terms_btn")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Terms of Use", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null)
                                }
                            }
                            Surface(
                                onClick = { subPage = "FAQS" },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("wallet_faqs_btn")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("FAQs (${GYANVI_BALANCE_FAQS.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null)
                                }
                            }

                            Text("Recent Transactions (${transactions.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            transactions.take(8).forEach { tx ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tx.note, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${tx.type} • ${tx.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            text = if (tx.type == "WITHDRAWAL" || tx.type == "ORDER_PAY") "-₹${tx.amount.toInt()}" else "+₹${tx.amount.toInt()}",
                                            color = if (tx.type == "WITHDRAWAL" || tx.type == "ORDER_PAY") MaterialTheme.colorScheme.error else SuccessGreen,
                                            fontWeight = FontWeight.Bold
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
}

@Composable
private fun WalletAccordionCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                content()
            }
        }
    }
}

@Composable
private fun WalletBenefitTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

@Composable
fun LegalAndPoliciesDialog(
    settings: StoreSettingsEntity,
    onDismiss: () -> Unit
) {
    val policies = remember(settings) {
        listOf(
            "Terms and Conditions" to "Welcome to ${settings.storeName}. All orders are fulfilled by verified boutique sellers from ${settings.address}. COD orders require advance confirmation (₹${settings.codAdvanceValue.toInt()}) and referral/share commissions settle above ₹${settings.minWithdrawalLimit.toInt()}.",
            "Responsible Disclosure Policy" to "If you discover a security vulnerability in ${settings.storeName}, please email ${settings.email} with reproduction steps before public disclosure.",
            "Privacy Policy" to "${settings.storeName} collects only necessary order, phone, shipping address, and UPI/bank payout details strictly for fulfillment, courier AWB labels, and support.",
            "Anti Phishing Alert" to "${settings.storeName} never asks for OTPs, ATM PINs, or UPI PINs over phone calls or external links. Always pay inside the official app.",
            "Intellectual Property Policy" to "All Gyanvi Dresses brand marks, custom catalog artwork, zari designs, and photography belong to their respective boutique owners.",
            "Returns, Refunds and Replacement Policy" to "Unused dresses with intact original packer tags qualify for 7-day easy returns. Prepaid and Wallet refunds credit instantly to Gyanvi Balance upon pickup.",
            "Hall of Fame" to "We thank security researchers and verified boutique contributors helping keep Gyanvi Dresses safe for shoppers across Bharat.",
            "Cancellation Policy" to "Orders can be cancelled before dispatch directly under Payment & Refund or Orders. Prepaid amounts are refunded immediately to Gyanvi Balance.",
            "Whistleblower Policy" to "Report counterfeit items, unethical billing, or courier misconduct confidentially to our compliance desk at ${settings.email}.",
            "G-Deliver" to "G-Deliver is Gyanvi Dresses's integrated multi-courier dispatch network connecting ${settings.defaultCourierName} and partner carriers with QR tracking.",
            "Third Party Functionality - Terms and Conditions" to "Payment gateways (${settings.paymentGateway}), courier tracking URLs, and WhatsApp sharing launch official external apps governed by their respective terms.",
            "Influencer Marketing Terms and Conditions" to "Boutique creators sharing lookbooks and referral links earn transparent per-order commissions upon confirmed delivery beyond the return window.",
            "Gyanvi Mall Affiliate Marketing Program Terms and Conditions" to "Approved boutique stores and affiliate curators agree to accurate fabric, sizing, and pricing disclosures across Gyanvi Mall."
        )
    }
    var selectedPolicy by remember { mutableStateOf<Pair<String, String>?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (selectedPolicy == null) onDismiss() else selectedPolicy = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = selectedPolicy?.first ?: "LEGAL AND POLICIES",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismiss) { Text("Close") }
                    }
                }

                if (selectedPolicy != null) {
                    val (title, body) = selectedPolicy!!
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("legal_policy_detail_title")
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        Text(
                            "Contact Legal & Support: ${settings.email} • ${settings.phone}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        policies.forEachIndexed { idx, policy ->
                            Surface(
                                onClick = { selectedPolicy = policy },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth().testTag("legal_policy_item_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        policy.first,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
