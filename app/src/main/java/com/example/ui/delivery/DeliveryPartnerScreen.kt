package com.example.ui.delivery

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.OrderEntity
import com.example.data.TWELVE_TRACKING_STAGES
import com.example.ui.GyanviViewModel
import com.example.ui.components.LiveRouteMapCanvas
import com.example.ui.components.OrderStage12Stepper
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.launch

@Composable
fun DeliveryPartnerScreen(viewModel: GyanviViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val allTrackingEvents by viewModel.allTrackingEvents.collectAsStateWithLifecycle()

    var filterMode by remember { mutableStateOf("ACTIVE") }
    var selectedOrderId by remember { mutableStateOf<Long?>(null) }
    var otpVerifyOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCheckedInGps by remember { mutableStateOf(false) }
    var currentLat by remember { mutableDoubleStateOf(21.1702) }
    var currentLng by remember { mutableDoubleStateOf(72.8311) }
    var gpsStatus by remember { mutableStateOf(if (hasLocationPermission) "Foreground GPS Ready (Google Satellite)" else "Using Hub Route Coordinates") }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        hasLocationPermission = granted
        if (granted) {
            val loc = readLastKnownCoordinates(context)
            if (loc != null) {
                currentLat = loc.first
                currentLng = loc.second
            }
            hasCheckedInGps = true
            scope.launch {
                val place = ShareAndExportUtils.resolveLocationPlaceNameAsync(context, currentLat, currentLng)
                gpsStatus = "GPS Check-in: $place"
            }
            viewModel.notify("Foreground GPS checked in for Rider Dispatch")
        } else {
            gpsStatus = "Permission Denied — Using Hub Preset Coordinates"
            viewModel.notify("Using hub route coordinates for tracking")
        }
    }

    val filtered = remember(allOrders, filterMode) {
        when (filterMode) {
            "DELIVERED" -> allOrders.filter { it.orderStatus == "DELIVERED" }
            else -> allOrders.filter { it.orderStatus != "DELIVERED" && it.orderStatus != "REJECTED" }
        }
    }

    val selectedOrder = remember(allOrders, selectedOrderId, filtered) {
        allOrders.firstOrNull { it.id == selectedOrderId } ?: filtered.firstOrNull()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("delivery_panel_root"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Delivery Partner Dispatch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(gpsStatus, style = MaterialTheme.typography.bodySmall)
                        }
                        FilledTonalButton(
                            onClick = {
                                if (hasLocationPermission) {
                                    val loc = readLastKnownCoordinates(context)
                                    if (loc != null) {
                                        currentLat = loc.first
                                        currentLng = loc.second
                                    } else if (selectedOrder != null) {
                                        currentLat = selectedOrder.liveLat
                                        currentLng = selectedOrder.liveLng
                                    }
                                    hasCheckedInGps = true
                                    scope.launch {
                                        val place = ShareAndExportUtils.resolveLocationPlaceNameAsync(
                                            context = context,
                                            lat = currentLat,
                                            lng = currentLng,
                                            city = selectedOrder?.city.orEmpty(),
                                            state = selectedOrder?.state.orEmpty(),
                                            pincode = selectedOrder?.pincode.orEmpty()
                                        )
                                        gpsStatus = "GPS Synced: $place"
                                        viewModel.notify("GPS Place: $place")
                                    }
                                } else {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("rider_gps_checkin_btn")
                        ) {
                            Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("GPS Check-In")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = filterMode == "ACTIVE",
                            onClick = { filterMode = "ACTIVE" },
                            label = { Text("Active Tasks (${allOrders.count { it.orderStatus != "DELIVERED" && it.orderStatus != "REJECTED" }})") }
                        )
                        FilterChip(
                            selected = filterMode == "DELIVERED",
                            onClick = { filterMode = "DELIVERED" },
                            label = { Text("Delivered (${allOrders.count { it.orderStatus == "DELIVERED" }})") }
                        )
                    }
                }
            }
        }

        if (selectedOrder != null) {
            item {
                val orderLatestEvent = remember(allTrackingEvents, selectedOrder.id) {
                    allTrackingEvents.filter { it.orderId == selectedOrder.id }.maxByOrNull { it.createdAt }
                }
                val activeLat = if (hasCheckedInGps) currentLat else selectedOrder.liveLat
                val activeLng = if (hasCheckedInGps) currentLng else selectedOrder.liveLng
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Active Dispatch: ${selectedOrder.orderCode}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            AssistChip(onClick = {}, label = { Text(selectedOrder.paymentMode) })
                        }
                        Text("${selectedOrder.customerName} (${selectedOrder.customerPhone})", style = MaterialTheme.typography.titleSmall)
                        Text("${selectedOrder.address}, ${selectedOrder.city}, ${selectedOrder.state} - ${selectedOrder.pincode}", style = MaterialTheme.typography.bodySmall)
                        LiveRouteMapCanvas(
                            liveLat = activeLat,
                            liveLng = activeLng,
                            stage12 = selectedOrder.trackingStage12,
                            destinationCity = selectedOrder.city,
                            destinationState = selectedOrder.state,
                            destinationPincode = selectedOrder.pincode,
                            currentHubText = orderLatestEvent?.locationText.orEmpty()
                        )
                        OrderStage12Stepper(stage12 = selectedOrder.trackingStage12, orderStatus = selectedOrder.orderStatus)

                        val nextStage = (selectedOrder.trackingStage12 + 1).coerceAtMost(12)
                        val nextLabel = TWELVE_TRACKING_STAGES.getOrElse(nextStage - 1) { "Completed" }
                        if (selectedOrder.trackingStage12 < 12 && selectedOrder.orderStatus != "DELIVERED") {
                            Button(
                                onClick = {
                                    if (nextStage == 12) {
                                        otpVerifyOrder = selectedOrder
                                    } else {
                                        scope.launch {
                                            val place = ShareAndExportUtils.resolveLocationPlaceNameAsync(
                                                context = context,
                                                lat = activeLat,
                                                lng = activeLng,
                                                fallbackHub = orderLatestEvent?.locationText.orEmpty(),
                                                city = selectedOrder.city,
                                                state = selectedOrder.state,
                                                pincode = selectedOrder.pincode
                                            )
                                            viewModel.advanceOrderTrackingStage12(
                                                order = selectedOrder,
                                                targetStage = nextStage,
                                                locationText = place,
                                                lat = activeLat,
                                                lng = activeLng
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("rider_advance_stage_btn")
                            ) {
                                Icon(Icons.Outlined.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (nextStage == 12) "Verify Buyer OTP & Complete Delivery (12/12)"
                                    else "Advance to Stage $nextStage/12: $nextLabel"
                                )
                            }
                        } else {
                            Surface(color = SuccessGreen.copy(alpha = 0.14f), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Delivered & OTP Verified (12/12)",
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Assigned Route Manifest (${filtered.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        items(filtered, key = { it.id }) { order ->
            val isSel = selectedOrder?.id == order.id
            Card(
                onClick = { selectedOrderId = order.id },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${order.orderCode} • ${order.city}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${order.customerName} • ₹${order.totalPayable.toInt()} (${order.paymentMode})", style = MaterialTheme.typography.bodySmall)
                        Text("Stage ${order.trackingStage12}/12 • ${TWELVE_TRACKING_STAGES.getOrElse(order.trackingStage12 - 1) { "" }}", style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Inspect dispatch")
                }
            }
        }
    }

    otpVerifyOrder?.let { ord ->
        var otpInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { otpVerifyOrder = null },
            title = { Text("Delivery OTP Verification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ask ${ord.customerName} for the 4-digit Delivery OTP shown on their live tracking screen.")
                    Text("Order: ${ord.orderCode} (Hint for testing: ${ord.deliveryOtp})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { otpInput = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Enter 4-Digit Delivery OTP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rider_otp_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.advanceOrderTrackingStage12(
                            order = ord,
                            targetStage = 12,
                            locationText = "Handed over to ${ord.customerName} (${ord.city})",
                            lat = currentLat,
                            lng = currentLng,
                            enteredOtp = otpInput
                        ) { res ->
                            if (res.isSuccess) otpVerifyOrder = null
                        }
                    },
                    modifier = Modifier.testTag("rider_confirm_otp_btn")
                ) {
                    Text("Verify & Deliver")
                }
            },
            dismissButton = { TextButton(onClick = { otpVerifyOrder = null }) { Text("Cancel") } }
        )
    }
}

@SuppressLint("MissingPermission")
private fun readLastKnownCoordinates(context: Context): Pair<Double, Double>? {
    return runCatching {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@runCatching null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        for (p in providers) {
            val loc = lm.getLastKnownLocation(p)
            if (loc != null) return@runCatching loc.latitude to loc.longitude
        }
        null
    }.getOrNull()
}
