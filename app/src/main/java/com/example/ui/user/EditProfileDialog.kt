package com.example.ui.user

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.UserEntity
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.ChampagneGoldLight

private enum class EditProfileTab(val label: String) {
    PRIMARY("Primary"),
    OTHER_INFO("Other Info"),
    SETTINGS("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileDialog(
    currentUser: UserEntity,
    onPickPicture: () -> Unit,
    onSaveProfile: (
        name: String,
        phone: String,
        email: String,
        gender: String,
        languagesSpoken: String,
        address: String,
        city: String,
        state: String,
        country: String,
        pincode: String,
        businessName: String,
        bio: String,
        dob: String
    ) -> Unit,
    onDeleteAccount: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableStateOf(EditProfileTab.PRIMARY) }
    var pName by remember(currentUser.id) { mutableStateOf(currentUser.name) }
    var pPhone by remember(currentUser.id) { mutableStateOf(currentUser.phone) }
    var pEmail by remember(currentUser.id) { mutableStateOf(currentUser.email) }
    var pGender by remember(currentUser.id) { mutableStateOf(currentUser.gender.ifBlank { "Female" }) }
    var pLanguages by remember(currentUser.id) { mutableStateOf(currentUser.languagesSpoken.ifBlank { "English, Hindi" }) }
    var pAddr by remember(currentUser.id) { mutableStateOf(currentUser.primaryAddress) }
    var pCity by remember(currentUser.id) { mutableStateOf(currentUser.city) }
    var pState by remember(currentUser.id) { mutableStateOf(currentUser.state) }
    var pCountry by remember(currentUser.id) { mutableStateOf(currentUser.country.ifBlank { "India" }) }
    var pPin by remember(currentUser.id) { mutableStateOf(currentUser.pincode) }
    var pBusiness by remember(currentUser.id) { mutableStateOf(currentUser.businessName) }
    var pBio by remember(currentUser.id) { mutableStateOf(currentUser.bio) }
    var pDob by remember(currentUser.id) { mutableStateOf(currentUser.dob) }

    var genderMenuOpen by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val allSpokenOptions = listOf("English", "Hindi", "Gujarati", "Marathi", "Tamil", "Bengali")

    fun commitSave() {
        onSaveProfile(
            pName, pPhone, pEmail, pGender, pLanguages,
            pAddr, pCity, pState, pCountry, pPin, pBusiness, pBio, pDob
        )
        onDismiss()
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
                // Top Bar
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
                            text = "EDIT PROFILE INFORMATION",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 3 Tabs: Primary | Other Info | Settings
                TabRow(selectedTabIndex = activeTab.ordinal) {
                    EditProfileTab.entries.forEach { tab ->
                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            modifier = Modifier.testTag("edit_profile_tab_${tab.name.lowercase()}"),
                            text = { Text(tab.label, maxLines = 1) }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeTab) {
                        EditProfileTab.PRIMARY -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (currentUser.avatarUri.isNotBlank()) {
                                    GyanviAsyncImage(
                                        imageUri = currentUser.avatarUri,
                                        contentDescription = pName,
                                        maxSizePx = 260,
                                        modifier = Modifier.size(84.dp).clip(CircleShape)
                                    )
                                } else {
                                    Surface(
                                        color = ChampagneGoldLight,
                                        shape = CircleShape,
                                        modifier = Modifier.size(84.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                pName.take(1).uppercase().ifBlank { "G" },
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2B1F00)
                                            )
                                        }
                                    }
                                }
                                TextButton(onClick = onPickPicture) {
                                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("ADD PICTURE", fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedTextField(
                                value = pName,
                                onValueChange = { pName = it },
                                label = { Text("Full Name *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                            )
                            OutlinedTextField(
                                value = pPhone,
                                onValueChange = { pPhone = it },
                                label = { Text("Phone Number *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pEmail,
                                onValueChange = { pEmail = it },
                                label = { Text("Email ID *") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pDob,
                                onValueChange = { pDob = it },
                                label = { Text("Date of Birth (DD/MM/YYYY)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            ExposedDropdownMenuBox(
                                expanded = genderMenuOpen,
                                onExpandedChange = { genderMenuOpen = it }
                            ) {
                                OutlinedTextField(
                                    value = pGender,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Gender *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderMenuOpen) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = genderMenuOpen,
                                    onDismissRequest = { genderMenuOpen = false }
                                ) {
                                    listOf("Female", "Male", "Other").forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                pGender = option
                                                genderMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            Text("Languages Spoken *", style = MaterialTheme.typography.labelLarge)
                            val selectedLangs = remember(pLanguages) {
                                pLanguages.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableSet()
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allSpokenOptions.take(3).forEach { lang ->
                                    val checked = lang in selectedLangs
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            val next = selectedLangs.toMutableSet()
                                            if (checked && next.size > 1) next.remove(lang) else next.add(lang)
                                            pLanguages = next.joinToString(", ")
                                        },
                                        label = { Text(lang) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allSpokenOptions.drop(3).forEach { lang ->
                                    val checked = lang in selectedLangs
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            val next = selectedLangs.toMutableSet()
                                            if (checked && next.size > 1) next.remove(lang) else next.add(lang)
                                            pLanguages = next.joinToString(", ")
                                        },
                                        label = { Text(lang) }
                                    )
                                }
                            }

                            Button(
                                onClick = { commitSave() },
                                enabled = pName.isNotBlank() && pPhone.filter { it.isDigit() }.length >= 10,
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("edit_profile_save_btn")
                            ) {
                                Text("Save", fontWeight = FontWeight.Bold)
                            }
                        }

                        EditProfileTab.OTHER_INFO -> {
                            OutlinedTextField(
                                value = pAddr,
                                onValueChange = { pAddr = it },
                                label = { Text("Delivery Address") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = pCity,
                                    onValueChange = { pCity = it },
                                    label = { Text("City") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = pState,
                                    onValueChange = { pState = it },
                                    label = { Text("State") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = pCountry,
                                    onValueChange = { pCountry = it },
                                    label = { Text("Country") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = pPin,
                                    onValueChange = { pPin = it },
                                    label = { Text("Pincode") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = pBusiness,
                                onValueChange = { pBusiness = it },
                                label = { Text("Boutique / Business Name (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pBio,
                                onValueChange = { pBio = it },
                                label = { Text("Style Preferences / Bio") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { commitSave() },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("edit_profile_other_save_btn")
                            ) {
                                Text("Save Details", fontWeight = FontWeight.Bold)
                            }
                        }

                        EditProfileTab.SETTINGS -> {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { showDeleteConfirm = true }
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteForever,
                                            contentDescription = null,
                                            tint = Color(0xFFD32F2F)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Delete My Account",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color(0xFFD32F2F),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "You will not be able to access your personal data including your old orders, saved addresses, payment methods etc.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = { showDeleteConfirm = true },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F)),
                                        border = BorderStroke(1.dp, Color(0xFFD32F2F)),
                                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("delete_account_btn")
                                    ) {
                                        Text("Delete My Account")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Permanently?") },
            text = {
                Text("This removes your profile, wishlist, shared history, and saved addresses from this device. You can register again anytime.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDismiss()
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    modifier = Modifier.testTag("confirm_delete_account_btn")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
