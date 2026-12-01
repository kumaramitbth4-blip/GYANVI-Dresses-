package com.example.ui.user

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ProductEntity
import com.example.ui.GyanviViewModel
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.ChampagneGoldLight
import com.example.ui.theme.SuccessGreen
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun UserVideosScreen(
    viewModel: GyanviViewModel,
    onOpenProduct: (ProductEntity) -> Unit,
    onQuickAdd: (ProductEntity) -> Unit,
    onShareWhatsApp: (ProductEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    var filterTab by remember { mutableStateOf("ALL") }
    var playingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAttachDialog by remember { mutableStateOf(false) }
    var attachTargetProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val activeProducts = remember(products) { products.filter { it.status == "ACTIVE" } }
    val videoProducts = remember(activeProducts, filterTab) {
        val base = activeProducts.filter { it.shortVideoUri.isNotBlank() || it.videoLink.isNotBlank() }
            .ifEmpty { activeProducts }
        when (filterTab) {
            "ALL" -> base
            "UPLOADED" -> activeProducts.filter { it.shortVideoUri.isNotBlank() }
            else -> base.filter { it.categoryName.equals(filterTab, ignoreCase = true) }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val target = attachTargetProduct
        if (uri != null && target != null) {
            scope.launch {
                val savedUri = withContext(Dispatchers.IO) {
                    ShareAndExportUtils.persistPickedMedia(context.applicationContext, uri, "reel_vid", "mp4")
                }
                viewModel.saveProduct(target.copy(shortVideoUri = savedUri))
                viewModel.notify("Short dress video uploaded for ${target.name}!")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("user_videos_screen")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dress Videos & Style Reels",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Watch fabric drape, fittings & boutique reels before you buy",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showAttachDialog = true },
                        modifier = Modifier.heightIn(min = 44.dp).testTag("videos_upload_btn")
                    ) {
                        Icon(Icons.Outlined.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Video")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL", "UPLOADED", "Ethnic Wear", "Kurtis & Sets", "Kids Couture", "WOMEN", "MEN").forEach { tab ->
                        FilterChip(
                            selected = filterTab == tab,
                            onClick = { filterTab = tab },
                            label = {
                                Text(
                                    when (tab) {
                                        "ALL" -> "All Videos"
                                        "UPLOADED" -> "Saved Reels"
                                        else -> tab
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("videos_feed_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (settings.storyVideoLink.isNotBlank()) {
                item(key = "boutique_story_banner") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Movie, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(settings.storyTitle.ifBlank { "Boutique Feature Film" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Featured: ${settings.storyProductName}", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = { ShareAndExportUtils.openExternalUrl(context, settings.storyVideoLink) },
                                modifier = Modifier.heightIn(min = 42.dp)
                            ) {
                                Text("Watch")
                            }
                        }
                    }
                }
            }

            if (videoProducts.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.VideoLibrary, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("No videos in this filter yet", style = MaterialTheme.typography.titleMedium)
                            Button(onClick = { showAttachDialog = true }) {
                                Text("Upload First Dress Video")
                            }
                        }
                    }
                }
            } else {
                items(videoProducts, key = { it.id }) { prod ->
                    val hasLocalVideo = prod.shortVideoUri.isNotBlank()
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp)
                                    .clickable { playingProduct = prod }
                            ) {
                                GyanviAsyncImage(
                                    imageUri = prod.imageUri,
                                    contentDescription = prod.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.65f))
                                            )
                                        )
                                )
                                Surface(
                                    color = ChampagneGoldLight,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.padding(10.dp).align(Alignment.TopStart)
                                ) {
                                    Text(
                                        text = if (hasLocalVideo) "IN-APP REEL" else "YOUTUBE / STUDIO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2B1F00),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    onClick = { playingProduct = prod },
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(60.dp).align(Alignment.Center).testTag("video_play_btn_${prod.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${prod.name}", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(34.dp))
                                    }
                                }
                                Column(
                                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                                ) {
                                    Text(
                                        prod.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "₹${prod.price.toInt()} • ${prod.categoryName} • ${prod.fabricMaterial}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChampagneGoldLight
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { playingProduct = prod },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = { onQuickAdd(prod) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) {
                                    Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", maxLines = 1)
                                }
                                OutlinedIconButton(
                                    onClick = { onOpenProduct(prod) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Outlined.Visibility, contentDescription = "View dress details")
                                }
                                OutlinedIconButton(
                                    onClick = { onShareWhatsApp(prod) },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share on WhatsApp", tint = SuccessGreen)
                                }
                                OutlinedIconButton(
                                    onClick = {
                                        scope.launch {
                                            val count = ShareAndExportUtils.saveMultipleProductsToGalleryAsync(
                                                context,
                                                listOf(prod),
                                                includeTextAsImage = currentUser?.includeTextAsImage ?: true
                                            )
                                            viewModel.notify(if (count > 0) "Saved ${prod.name} to Gallery!" else "Unable to save image")
                                        }
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = "Save to gallery")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    playingProduct?.let { prod ->
        Dialog(
            onDismissRequest = { playingProduct = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { playingProduct = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close player")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("₹${prod.price.toInt()} • ${prod.colourName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Button(onClick = {
                            playingProduct = null
                            onOpenProduct(prod)
                        }) {
                            Text("Buy Now")
                        }
                    }

                    if (prod.shortVideoUri.isNotBlank()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setVideoURI(Uri.parse(prod.shortVideoUri))
                                        val mc = MediaController(ctx)
                                        mc.setAnchorView(this)
                                        setMediaController(mc)
                                        start()
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    GyanviAsyncImage(
                                        imageUri = prod.imageUri,
                                        contentDescription = prod.name,
                                        modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(16.dp))
                                    )
                                    Text(prod.description, style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        if (prod.videoLink.isNotBlank()) {
                                            Button(
                                                onClick = { ShareAndExportUtils.openExternalUrl(context, prod.videoLink) },
                                                modifier = Modifier.weight(1f).height(48.dp)
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Watch Link")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                attachTargetProduct = prod
                                                playingProduct = null
                                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                            },
                                            modifier = Modifier.weight(1f).height(48.dp)
                                        ) {
                                            Text("Upload MP4")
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

    if (showAttachDialog && activeProducts.isNotEmpty()) {
        var selectedProd by remember { mutableStateOf(activeProducts.first()) }
        var urlInput by remember(selectedProd.id) { mutableStateOf(selectedProd.videoLink) }
        AlertDialog(
            onDismissRequest = { showAttachDialog = false },
            title = { Text("Attach Video to Product") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeProducts.take(8).forEach { p ->
                            FilterChip(
                                selected = selectedProd.id == p.id,
                                onClick = { selectedProd = p },
                                label = { Text(p.name.take(18)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("YouTube / Reel URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            attachTargetProduct = selectedProd
                            showAttachDialog = false
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick MP4 Video from Gallery")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveProduct(selectedProd.copy(videoLink = urlInput.trim()))
                    showAttachDialog = false
                }) { Text("Save Link") }
            },
            dismissButton = { TextButton(onClick = { showAttachDialog = false }) { Text("Cancel") } }
        )
    }
}
