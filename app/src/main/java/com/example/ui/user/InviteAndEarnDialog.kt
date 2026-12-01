package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.DEFAULT_SHARED_APP_URL
import com.example.data.InviteContactEntity
import com.example.data.StoreSettingsEntity
import com.example.data.UserEntity
import com.example.data.effectiveAppUrl
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils

@Composable
fun InviteAndEarnDialog(
    currentUser: UserEntity,
    settings: StoreSettingsEntity,
    contacts: List<InviteContactEntity>,
    onShareReferral: () -> Unit,
    onInviteContact: (InviteContactEntity) -> Unit,
    onAddContact: (name: String, phone: String) -> Unit,
    onRedeemCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var friendCode by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showQaModal by remember { mutableStateOf(false) }
    var showAddFriendDialog by remember { mutableStateOf(false) }

    val filteredContacts = remember(contacts, searchQuery) {
        if (searchQuery.isBlank()) contacts
        else contacts.filter {
            it.contactName.contains(searchQuery, ignoreCase = true) ||
                it.phoneNumber.contains(searchQuery)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar with Back, Title, Q&A '?' button, and Done button
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "REFER & EARN",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showQaModal = true },
                            modifier = Modifier.size(48.dp).testTag("invite_qa_btn")
                        ) {
                            Icon(Icons.Outlined.HelpOutline, contentDescription = "Questions and Answers")
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Hero Banner: Invite New Friends - Earn Cash + 3-Step Flow
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.86f)
                                        )
                                    )
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Invite New Friends — Earn Cash",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Code: ${currentUser.referralCode} • Earned ₹${currentUser.commissionBalance.toInt()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChampagneGoldLight
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        ShareAndExportUtils.copyToClipboard(context, "Referral Code", currentUser.referralCode)
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                InviteStepChip("1", "Share Link", Icons.Outlined.Share, Modifier.weight(1f))
                                InviteStepChip("2", "1st Order Delivered", Icons.Outlined.LocalShipping, Modifier.weight(1f))
                                InviteStepChip("3", "Earn ₹119 Cash", Icons.Outlined.CurrencyRupee, Modifier.weight(1f))
                            }
                        }
                    }

                    // 4 Milestone Lock Badges (₹119 each for 1st, 2nd, 3rd, 4th Invite)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Referral Milestones (${currentUser.referralInvitesSent}/4 Invited)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Up to ₹476 Bonus",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val labels = listOf("1st Invite", "2nd Invite", "3rd Invite", "4th Invite")
                                labels.forEachIndexed { idx, lbl ->
                                    val unlocked = currentUser.referralInvitesSent >= idx + 1
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (unlocked) SuccessGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                1.5.dp,
                                                if (unlocked) SuccessGreen else MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier.size(54.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Icon(
                                                        if (unlocked) Icons.Filled.LockOpen else Icons.Outlined.Lock,
                                                        contentDescription = null,
                                                        tint = if (unlocked) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        "₹119",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (unlocked) SuccessGreen else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(lbl, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }

                    // Redeem Friend's Referral Code Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Redeem Friend's Referral Code", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (currentUser.referredByCode.isNotBlank()) {
                                Surface(
                                    color = SuccessGreen.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "✓ Bonus already claimed with code ${currentUser.referredByCode}",
                                        color = SuccessGreen,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            } else {
                                OutlinedTextField(
                                    value = friendCode,
                                    onValueChange = { friendCode = it.uppercase() },
                                    label = { Text("Enter Referral Code (e.g. FRIEND100)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("refer_code_input")
                                )
                                Button(
                                    onClick = { onRedeemCode(friendCode) },
                                    enabled = friendCode.trim().length >= 4,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).testTag("refer_redeem_btn")
                                ) {
                                    Text("Apply Code & Claim ₹100")
                                }
                            }
                        }
                    }

                    // Invite New Friends Contact List (Manual / Saved Invitees — Zero Contacts Permission)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Invite new friends", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(
                            onClick = { showAddFriendDialog = true },
                            modifier = Modifier.testTag("invite_add_friend_btn")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Friend")
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search friends to invite") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("invite_search_input")
                    )

                    filteredContacts.forEach { contact ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            contact.contactName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(contact.contactName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("+91 ${contact.phoneNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = {
                                        val appUrl = settings.effectiveAppUrl()
                                        val msg = "Hi ${contact.contactName}! Shop ethnic & designer dresses on ${settings.storeName}. Use my invite code ${currentUser.referralCode} for ₹100 welcome bonus!\nApp: $appUrl\nWeb: ${settings.websiteUrl}"
                                        ShareAndExportUtils.openWhatsAppSupport(context, contact.phoneNumber, msg)
                                        onInviteContact(contact)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (contact.invited) SuccessGreen else MaterialTheme.colorScheme.primary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 40.dp).testTag("invite_contact_btn_${contact.id}")
                                ) {
                                    Text(if (contact.invited) "Invited ✓" else "Invite Now", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // Sticky Bottom WhatsApp Invite Bar
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                val appUrl = settings.effectiveAppUrl()
                                val msg = "Shop royal ethnic & kids wear on ${settings.storeName}! Use my code ${currentUser.referralCode} for ₹100 welcome bonus!\nApp: $appUrl\nWeb: ${settings.websiteUrl}"
                                ShareAndExportUtils.openWhatsAppSupport(context, "", msg)
                                onShareReferral()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("refer_whatsapp_btn")
                        ) {
                            Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Invite Via Whatsapp", fontWeight = FontWeight.Bold)
                        }
                        FilledTonalIconButton(
                            onClick = {
                                val appUrl = settings.effectiveAppUrl()
                                ShareAndExportUtils.copyToClipboard(
                                    context,
                                    "Referral Invite",
                                    "Use ${currentUser.referralCode} on ${settings.storeName}: $appUrl (${settings.websiteUrl})"
                                )
                                onShareReferral()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share link")
                        }
                    }
                }
            }
        }
    }

    if (showQaModal) {
        val qaList = listOf(
            "How will I get my reward?" to "Rewards are credited directly to your Gyanvi Balance once your referred friend's 1st order is delivered.",
            "When will I get it?" to "Within 24 hours after the 7-day return window of your friend's first delivered order completes.",
            "Who is a successful referral?" to "Any new shopper who signs up using your code ${currentUser.referralCode} and completes their first order.",
            "How will I know my referral status?" to "Track unlocked invite milestones right above and view detailed reward credits in your Gyanvi Balance passbook.",
            "What is Gyanvi Balance and where do I find it?" to "Gyanvi Balance is your boutique wallet under Account > Gyanvi Balance. Use it at checkout for instant savings."
        )
        var expandedIdx by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showQaModal = false },
            title = { Text("Questions & Answers") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    qaList.forEachIndexed { idx, (q, a) ->
                        Surface(
                            onClick = { expandedIdx = if (expandedIdx == idx) -1 else idx },
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Icon(
                                        if (expandedIdx == idx) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                                if (expandedIdx == idx) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { showQaModal = false }) { Text("Got It") } }
        )
    }

    if (showAddFriendDialog) {
        var fName by remember { mutableStateOf("") }
        var fPhone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddFriendDialog = false },
            title = { Text("Add Friend to Invite") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fName,
                        onValueChange = { fName = it },
                        label = { Text("Friend Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fPhone,
                        onValueChange = { fPhone = it },
                        label = { Text("10-Digit WhatsApp Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddContact(fName, fPhone)
                        showAddFriendDialog = false
                    },
                    enabled = fName.isNotBlank() && fPhone.filter { it.isDigit() }.length >= 10
                ) { Text("Save Friend") }
            },
            dismissButton = { TextButton(onClick = { showAddFriendDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun InviteStepChip(
    step: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ChampagneGoldLight, modifier = Modifier.size(18.dp))
            Text("$step. $label", style = MaterialTheme.typography.labelSmall, color = Color.White, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}
