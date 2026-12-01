package com.example.ui.user

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProductEntity
import com.example.ui.components.GyanviAsyncImage
import com.example.util.ShareAndExportUtils
import kotlinx.coroutines.launch

@Composable
fun BatchCatalogActionDialog(
    selectedProducts: List<ProductEntity>,
    initialIncludeDescOnImage: Boolean,
    onGallerySaved: (Int, String) -> Unit,
    onShareCompleted: (List<ProductEntity>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var includeDescOnImage by remember(initialIncludeDescOnImage) { mutableStateOf(initialIncludeDescOnImage) }
    var captionText by remember(selectedProducts) {
        mutableStateOf(ShareAndExportUtils.buildBatchShareText(selectedProducts))
    }
    var isProcessing by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Collections, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Batch Share & Gallery (${selectedProducts.size})")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("batch_action_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedProducts.forEach { prod ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(86.dp)
                        ) {
                            Column(modifier = Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                GyanviAsyncImage(
                                    imageUri = prod.imageUri,
                                    contentDescription = prod.name,
                                    maxSizePx = 220,
                                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    text = prod.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Draw Description on Images", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("Adds title, price & description to Gallery cards", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(
                            checked = includeDescOnImage,
                            onCheckedChange = { includeDescOnImage = it },
                            modifier = Modifier.testTag("batch_include_desc_switch")
                        )
                    }
                }

                OutlinedTextField(
                    value = captionText,
                    onValueChange = { captionText = it },
                    label = { Text("Combined Description & Share Text") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth().testTag("batch_description_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            ShareAndExportUtils.copyToClipboard(context, "Gyanvi Dresses Catalog", captionText)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialog_batch_copy_btn")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Desc", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = {
                            if (!isProcessing && selectedProducts.isNotEmpty()) {
                                isProcessing = true
                                scope.launch {
                                    val count = ShareAndExportUtils.saveMultipleProductsToGalleryAsync(
                                        context = context,
                                        products = selectedProducts,
                                        includeTextAsImage = includeDescOnImage
                                    )
                                    ShareAndExportUtils.copyToClipboard(context, "Gyanvi Dresses Catalog", captionText)
                                    isProcessing = false
                                    onGallerySaved(count, captionText)
                                    onDismiss()
                                }
                            }
                        },
                        enabled = !isProcessing && selectedProducts.isNotEmpty(),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialog_batch_gallery_btn")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gallery", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!isProcessing && selectedProducts.isNotEmpty()) {
                        isProcessing = true
                        scope.launch {
                            ShareAndExportUtils.shareMultipleProductsAsync(
                                context = context,
                                products = selectedProducts,
                                preferWhatsApp = true,
                                includeTextAsImage = includeDescOnImage,
                                customCaption = captionText
                            )
                            isProcessing = false
                            onShareCompleted(selectedProducts)
                            onDismiss()
                        }
                    }
                },
                enabled = !isProcessing && selectedProducts.isNotEmpty(),
                modifier = Modifier.testTag("dialog_batch_share_btn")
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share All")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
