package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FirebaseAuthManager
import com.example.ui.components.GyanviAsyncImage
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay

private enum class AuthTab { MOBILE_OTP, LOGIN, SIGN_UP }

@Composable
fun AuthScreen(
    viewModel: GyanviViewModel
) {
    val context = LocalContext.current
    val settings by viewModel.storeSettings.collectAsStateWithLifecycle()
    val isAuthLoading by viewModel.isAuthLoading.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(AuthTab.MOBILE_OTP) }

    // Mobile OTP state
    var mobileInput by remember { mutableStateOf("") }
    var otpCustomerName by remember { mutableStateOf("") }
    var otpInput by remember { mutableStateOf("") }
    var sentPhone by remember { mutableStateOf("") }
    var generatedOtp by remember { mutableStateOf<String?>(null) }
    var otpProvider by remember { mutableStateOf("") }
    var otpExpiresAt by remember { mutableLongStateOf(0L) }
    var resendSeconds by remember { mutableIntStateOf(0) }

    // Password Login / Signup state
    var name by remember { mutableStateOf("") }
    var phoneOrEmail by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    LaunchedEffect(Unit) {
        if (credentialManager != null && FirebaseAuthManager.isFirebaseAvailable(context)) {
            FirebaseAuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { fbUser -> viewModel.signInWithGoogleUser(fbUser) },
                onUnauthenticated = {},
                scope = coroutineScope
            )
        }
    }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000)
            resendSeconds -= 1
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .safeDrawingPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))
            GyanviAsyncImage(
                imageUri = "drawable:img_gyanvi_logo",
                contentDescription = "Gyanvi Dresses Logo",
                maxSizePx = 256,
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "GYANVI DRESSES",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Ethnic Couture • Kurti Studio • Kids Lehenga",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedTab == AuthTab.MOBILE_OTP,
                            onClick = { selectedTab = AuthTab.MOBILE_OTP; errorMsg = null },
                            label = { Text("Mobile OTP") },
                            modifier = Modifier.weight(1f).testTag("auth_tab_otp")
                        )
                        FilterChip(
                            selected = selectedTab == AuthTab.LOGIN,
                            onClick = { selectedTab = AuthTab.LOGIN; errorMsg = null },
                            label = { Text("Password") },
                            modifier = Modifier.weight(1f).testTag("auth_tab_login")
                        )
                        FilterChip(
                            selected = selectedTab == AuthTab.SIGN_UP,
                            onClick = { selectedTab = AuthTab.SIGN_UP; errorMsg = null },
                            label = { Text("Sign Up") },
                            modifier = Modifier.weight(1f).testTag("auth_tab_signup")
                        )
                    }

                    if (isAuthLoading) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Spacer(Modifier.height(14.dp))

                    if (selectedTab == AuthTab.MOBILE_OTP) {
                        if (generatedOtp == null) {
                            val hasNonDigits = mobileInput.any { !it.isDigit() }
                            OutlinedTextField(
                                value = mobileInput,
                                onValueChange = { input ->
                                    mobileInput = input.take(15)
                                    errorMsg = null
                                },
                                label = { Text("10-Digit Mobile Number") },
                                prefix = { Text("+91 ") },
                                isError = hasNonDigits,
                                supportingText = if (hasNonDigits) {
                                    { Text("Please enter 10 digits only (use Password/Sign Up tab for email)") }
                                } else null,
                                leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Next
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_mobile_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = otpCustomerName,
                                onValueChange = { otpCustomerName = it },
                                label = { Text("Your Name (For new users)") },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Done
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_otp_name_input")
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Gateway: ${settings.verificationProvider} • SMS Balance: ${settings.smsBalance}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (errorMsg != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                            }

                            Spacer(Modifier.height(14.dp))
                            Button(
                                enabled = !isAuthLoading,
                                onClick = {
                                    errorMsg = null
                                    viewModel.sendMobileOtp(
                                        context = context,
                                        rawPhone = mobileInput,
                                        onSent = { phone, otp, provider, expiresAt ->
                                            sentPhone = phone
                                            generatedOtp = otp
                                            otpProvider = provider
                                            otpExpiresAt = expiresAt
                                            otpInput = ""
                                            resendSeconds = 30
                                        },
                                        onError = { err -> errorMsg = err }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_send_otp_button")
                            ) {
                                Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Send OTP", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            // OTP Verification Step
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "OTP Sent to +91 $sentPhone ($otpProvider)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "SMS Verification Code: $generatedOtp",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { input ->
                                    otpInput = input.filter { it.isDigit() }.take(6)
                                },
                                label = { Text("Enter 6-Digit OTP") },
                                leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_otp_code_input")
                            )

                            if (errorMsg != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                            }

                            Spacer(Modifier.height(14.dp))
                            Button(
                                enabled = !isAuthLoading,
                                onClick = {
                                    errorMsg = null
                                    viewModel.verifyMobileOtp(
                                        phone = sentPhone,
                                        enteredOtp = otpInput,
                                        expectedOtp = generatedOtp ?: "",
                                        expiresAt = otpExpiresAt,
                                        name = otpCustomerName,
                                        onError = { err -> errorMsg = err }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_verify_otp_button")
                            ) {
                                Text("Verify OTP & Login", fontWeight = FontWeight.Bold)
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { generatedOtp = null; otpInput = ""; errorMsg = null }) {
                                    Text("Change Number")
                                }
                                TextButton(
                                    enabled = resendSeconds == 0,
                                    onClick = {
                                        viewModel.sendMobileOtp(
                                            context = context,
                                            rawPhone = sentPhone,
                                            onSent = { phone, otp, provider, expiresAt ->
                                                sentPhone = phone
                                                generatedOtp = otp
                                                otpProvider = provider
                                                otpExpiresAt = expiresAt
                                                resendSeconds = 30
                                            },
                                            onError = { err -> errorMsg = err }
                                        )
                                    }
                                ) {
                                    Text(if (resendSeconds > 0) "Resend in ${resendSeconds}s" else "Resend OTP")
                                }
                            }
                        }
                    } else {
                        val isSignUp = selectedTab == AuthTab.SIGN_UP
                        if (isSignUp) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Full Name") },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Next
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        OutlinedTextField(
                            value = phoneOrEmail,
                            onValueChange = { phoneOrEmail = it },
                            label = { Text("Mobile Number or Email") },
                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("auth_login_input")
                        )
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (phoneOrEmail.isNotBlank()) {
                                        viewModel.loginOrRegister(
                                            name = name,
                                            phoneOrEmail = phoneOrEmail,
                                            password = password.ifBlank { "123456" },
                                            isSignUp = isSignUp
                                        ) { err -> errorMsg = err }
                                    }
                                }
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                        )

                        if (errorMsg != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        }

                        Spacer(Modifier.height(16.dp))

                        Button(
                            enabled = !isAuthLoading,
                            onClick = {
                                errorMsg = null
                                if (phoneOrEmail.isBlank()) {
                                    errorMsg = "Enter mobile number or email"
                                    return@Button
                                }
                                viewModel.loginOrRegister(
                                    name = name,
                                    phoneOrEmail = phoneOrEmail,
                                    password = password.ifBlank { "123456" },
                                    isSignUp = isSignUp
                                ) { err -> errorMsg = err }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("auth_submit_button")
                        ) {
                            Text(
                                text = if (isSignUp) "Create Gyanvi Account" else "Login to Store",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        enabled = !isAuthLoading,
                        onClick = {
                            errorMsg = null
                            val cm = credentialManager
                            if (cm == null) {
                                errorMsg = "Google Credential Manager unavailable on this device."
                                return@Button
                            }
                            FirebaseAuthManager.onGoogleSignInClicked(
                                context = context,
                                credentialManager = cm,
                                onAuthSuccess = { fbUser -> viewModel.signInWithGoogleUser(fbUser) },
                                onAuthError = { msg -> errorMsg = msg },
                                scope = coroutineScope,
                                onAuthCancelled = { errorMsg = null }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auth_google_signin_btn")
                    ) {
                        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign in with Google", fontWeight = FontWeight.Bold)
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))

                    Text(
                        "Quick Instant Access",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            enabled = !isAuthLoading,
                            onClick = { viewModel.quickDemoSignIn("CUSTOMER") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("quick_customer_login")
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Customer App")
                        }
                        OutlinedButton(
                            enabled = !isAuthLoading,
                            onClick = { viewModel.quickDemoSignIn("ADMIN") },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("quick_admin_login")
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Admin Panel")
                        }
                    }
                }
            }
        }
    }
}
