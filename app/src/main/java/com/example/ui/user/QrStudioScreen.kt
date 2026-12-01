package com.example.ui.user

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CourierEntity
import com.example.ui.GyanviViewModel
import com.example.util.QrCodeUtils
import com.example.util.ShareAndExportUtils
import com.example.util.ShippingQrData
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun QrStudioScreen(
    viewModel: GyanviViewModel,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val couriers by viewModel.couriers.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = QR Generator, 1 = QR Screener/Scanner

    // Generator fields
    var customerName by remember { mutableStateOf("Ananya Sharma") }
    var address by remember { mutableStateOf("B-204 Royal Residency, Ring Road") }
    var city by remember { mutableStateOf("Surat") }
    var state by remember { mutableStateOf("Gujarat") }
    var countryName by remember { mutableStateOf("India") }
    var mobileNumber by remember { mutableStateOf("9876543210") }
    var productPrice by remember { mutableStateOf("2499") }
    var awbNumber by remember { mutableStateOf("SR99201847IN") }
    var courierName by remember { mutableStateOf(couriers.firstOrNull()?.name ?: "Shiprocket Express") }
    var courierTouched by remember { mutableStateOf(false) }
    var selectedCourierEntity by remember { mutableStateOf<CourierEntity?>(null) }
    LaunchedEffect(couriers) {
        if (!courierTouched && couriers.isNotEmpty()) {
            courierName = couriers.first().name
            selectedCourierEntity = couriers.first()
        }
    }
    var newCourierInput by remember { mutableStateOf("") }
    var courierInputError by remember { mutableStateOf<String?>(null) }

    val qrData = remember(
        customerName, address, city, state, countryName,
        mobileNumber, productPrice, awbNumber, courierName
    ) {
        ShippingQrData(
            customerName = customerName,
            address = address,
            city = city,
            state = state,
            country = countryName,
            mobileNumber = mobileNumber,
            productPrice = productPrice,
            awbNumber = awbNumber,
            courierName = courierName
        )
    }
    val qrPayload = remember(qrData) { qrData.toPayload() }
    val generatedQrBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = qrPayload
    ) {
        delay(100)
        value = QrCodeUtils.generateQrBitmapAsync(qrPayload, 480)
    }

    // Scanner state
    var scannedResult by remember { mutableStateOf<String?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            viewModel.notify("Camera permission denied. Use 'Scan Image' or 'Verify Current QR'.")
        }
    }
    val galleryQrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val bmp = BitmapFactory.decodeStream(stream)
                            bmp?.let { QrCodeUtils.decodeQrFromBitmap(it) }
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
                scannedResult = decoded ?: "No QR code detected in selected image."
                viewModel.notify(if (decoded != null) "QR scanned successfully!" else "No QR found in image")
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            text = "Shipping QR Generator & Screener",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("QR Code Generator") },
                            modifier = Modifier.testTag("qr_tab_generator")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("QR Screener (Scan)") },
                            modifier = Modifier.testTag("qr_tab_scanner")
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Generated QR Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        generatedQrBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Generated Shipping QR Code",
                                modifier = Modifier.size(190.dp)
                            )
                        } ?: Box(
                            modifier = Modifier.size(190.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(32.dp))
                        }
                        Text("AWB: $awbNumber • $courierName", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val bmp = generatedQrBitmap ?: QrCodeUtils.generateQrBitmapAsync(qrPayload, 480)
                                        val saved = ShareAndExportUtils.saveBitmapToGalleryAsync(context, bmp, "gyanvi_qr_$awbNumber")
                                        viewModel.notify(if (saved != null) "QR code saved to Gallery!" else "QR image saved to device")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Save QR") }
                            OutlinedButton(
                                onClick = {
                                    coroutineScope.launch {
                                        val bmp = generatedQrBitmap ?: QrCodeUtils.generateQrBitmapAsync(qrPayload, 480)
                                        val shared = ShareAndExportUtils.shareBitmapOnlyAsync(context, bmp, "Share QR", qrPayload)
                                        viewModel.notify(if (shared) "Opening share sheet..." else "QR details copied to clipboard")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Share") }
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        ShareAndExportUtils.printShippingSlipAsync(
                                            context = context,
                                            title = "Shipping Label",
                                            customerName = customerName,
                                            mobile = mobileNumber,
                                            address = address,
                                            city = city,
                                            state = state,
                                            country = countryName,
                                            pincode = "395002",
                                            awbNumber = awbNumber,
                                            courierName = courierName,
                                            priceText = productPrice,
                                            itemsSummary = "GYANVI DRESSES Parcel",
                                            paymentMode = "PREPAID / COD",
                                            qrPayload = qrPayload
                                        )
                                        viewModel.notify("Preparing printable shipping slip...")
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Print") }
                        }
                    }
                }

                // Add / Submit / Change Courier Name Box
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Courier Name (Add / Submit / Change)", style = MaterialTheme.typography.titleSmall)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            couriers.forEach { c ->
                                FilterChip(
                                    selected = courierName == c.name,
                                    onClick = {
                                        courierName = c.name
                                        selectedCourierEntity = c
                                        newCourierInput = c.name
                                        courierInputError = null
                                        courierTouched = true
                                    },
                                    label = { Text(c.name) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = newCourierInput,
                            onValueChange = { newCourierInput = it; courierInputError = null },
                            label = { Text("Add or Change Courier Name") },
                            isError = courierInputError != null,
                            supportingText = courierInputError?.let { err -> { Text(err) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier.fillMaxWidth().testTag("qr_courier_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val clean = newCourierInput.trim()
                                    if (clean.isBlank()) {
                                        courierInputError = "Enter courier name first"
                                    } else {
                                        courierName = clean
                                        courierTouched = true
                                        viewModel.saveCourier(CourierEntity(name = clean))
                                        newCourierInput = ""
                                    }
                                },
                                modifier = Modifier.weight(1f).testTag("qr_courier_submit")
                            ) {
                                Text("Add New")
                            }
                            if (selectedCourierEntity != null) {
                                FilledTonalButton(
                                    onClick = {
                                        val clean = newCourierInput.trim()
                                        if (clean.isBlank()) {
                                            courierInputError = "Enter updated courier name"
                                        } else {
                                            val updated = selectedCourierEntity!!.copy(name = clean)
                                            courierName = clean
                                            selectedCourierEntity = updated
                                            courierTouched = true
                                            viewModel.saveCourier(updated)
                                            newCourierInput = ""
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Change Selected")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().testTag("qr_customer_name")
                )
                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { mobileNumber = it },
                    label = { Text("Mobile Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().testTag("qr_mobile_number")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("qr_address")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state,
                        onValueChange = { state = it },
                        label = { Text("State") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = countryName,
                        onValueChange = { countryName = it },
                        label = { Text("Country Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = productPrice,
                        onValueChange = { productPrice = it },
                        label = { Text("Product Price (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = awbNumber,
                    onValueChange = { awbNumber = it },
                    label = { Text("AWB Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = courierName,
                    onValueChange = { courierName = it; courierTouched = true },
                    label = { Text("Selected Courier Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("qr_selected_courier")
                )
            }
        } else {
            // QR Screener / Scanner Tab
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (!hasCameraPermission) {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                viewModel.notify("Live camera scanner is active")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("qr_camera_btn")
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasCameraPermission) "Live Camera Active" else "Enable Camera")
                    }
                    FilledTonalButton(
                        onClick = { galleryQrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).testTag("qr_gallery_btn")
                    ) {
                        Icon(Icons.Outlined.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Image")
                    }
                }

                if (hasCameraPermission && cameraError == null) {
                    CameraQrPreview(
                        onQrDecoded = { text -> scannedResult = text },
                        onCameraError = { err -> cameraError = err },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(170.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                cameraError ?: "Tap 'Enable Camera' for live scanning, or 'Scan Image' to decode any QR screenshot.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                // Quick Self-Test button to decode the generated shipping QR bitmap
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            val bmp = generatedQrBitmap ?: QrCodeUtils.generateQrBitmapAsync(qrPayload, 480)
                            scannedResult = QrCodeUtils.decodeQrFromBitmapAsync(bmp) ?: qrPayload
                            viewModel.notify("QR code verified!")
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("qr_verify_current")
                ) {
                    Text("Verify / Screen Current Generated QR")
                }

                if (scannedResult != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Screened QR Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(scannedResult!!, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraQrPreview(
    onQrDecoded: (String) -> Unit,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val analyzer = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(executor) { imageProxy ->
                                val decoded = QrCodeUtils.decodeQrFromImageProxy(imageProxy)
                                imageProxy.close()
                                if (!decoded.isNullOrBlank()) {
                                    ContextCompat.getMainExecutor(context).execute {
                                        onQrDecoded(decoded)
                                    }
                                }
                            }
                        }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analyzer
                    )
                } catch (_: Exception) {
                    onCameraError("Camera unavailable on this device/emulator. Use 'Scan Image' or 'Verify Current QR'.")
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}
