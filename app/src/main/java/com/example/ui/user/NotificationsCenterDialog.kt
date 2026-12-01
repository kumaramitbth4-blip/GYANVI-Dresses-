package com.example.ui.user

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils

@Composable
fun NotificationsCenterDialog(
    currentUser: UserEntity?,
    campaigns: List<CampaignNotificationEntity>,
    orders: List<OrderEntity>,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenOrders: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf("ALL") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ShareAndExportUtils.showLocalNotification(
                context,
                "GYANVI DRESSES Alerts Active",
                "You will receive live order, offer & payout updates!"
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Notifications (${campaigns.size + orders.size})")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("notifications_center_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Push Alerts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Order dispatch, refunds & flash offers", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = currentUser?.notificationsEnabled ?: true,
                            onCheckedChange = { enabled ->
                                onToggleNotifications(enabled)
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.testTag("notifications_toggle_switch")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = activeTab == "ALL", onClick = { activeTab = "ALL" }, label = { Text("All (${campaigns.size + orders.size})") })
                    FilterChip(selected = activeTab == "OFFERS", onClick = { activeTab = "OFFERS" }, label = { Text("Offers (${campaigns.size})") })
                    FilterChip(selected = activeTab == "ORDERS", onClick = { activeTab = "ORDERS" }, label = { Text("Orders (${orders.size})") })
                }

                if (activeTab == "ALL" || activeTab == "ORDERS") {
                    orders.take(5).forEach { ord ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Order #${ord.orderCode}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(ord.orderStatus, style = MaterialTheme.typography.labelSmall, color = SuccessGreen, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "Stage ${ord.trackingStage12}/12 • ${TWELVE_TRACKING_STAGES.getOrElse(ord.trackingStage12 - 1) { ord.orderStatus }} • ₹${ord.totalPayable.toInt()}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                TextButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenOrders()
                                    },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("Track Order →")
                                }
                            }
                        }
                    }
                }

                if (activeTab == "ALL" || activeTab == "OFFERS") {
                    if (campaigns.isEmpty() && activeTab == "OFFERS") {
                        Text("No promotional alerts yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        campaigns.take(8).forEach { camp ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (camp.imageUri.isNotBlank()) {
                                        GyanviAsyncImage(
                                            imageUri = camp.imageUri,
                                            contentDescription = camp.title,
                                            modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Text(camp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(camp.body, style = MaterialTheme.typography.bodySmall)
                                    if (camp.groupName.isNotBlank()) {
                                        TextButton(onClick = {
                                            if (camp.groupUrl.isNotBlank()) ShareAndExportUtils.openExternalUrl(context, camp.groupUrl)
                                        }) {
                                            Text("Join Group: ${camp.groupName}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ShareAndExportUtils.showLocalNotification(
                                context,
                                "GYANVI DRESSES — Live Store Alert",
                                "Flat festive offers & order tracking notifications are active!"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("test_local_notification_btn")
                ) {
                    Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Test Alert")
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}
