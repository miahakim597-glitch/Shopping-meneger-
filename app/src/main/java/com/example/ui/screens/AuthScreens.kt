package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.Constants
import com.example.core.LocalStrings
import com.example.ui.components.HakimCard
import com.example.ui.components.HakimCircularLogo
import com.example.ui.theme.LocalHakimColors
import com.example.ui.viewmodel.AuthGateState
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.AuthViewModel
import com.example.utils.BiometricHelper
import com.example.utils.GoogleSignInHelper

@Composable
fun AuthGateScreen(
    uiState: AuthUiState,
    authViewModel: AuthViewModel,
) {
    // Show 4-slide preview showcase first before login/register (skip only on quick PIN_LOCKED resume)
    var showPreview by rememberSaveable { mutableStateOf(true) }
    var selectedAuthTab by rememberSaveable {
        mutableIntStateOf(if (uiState.gateState == AuthGateState.NEEDS_SETUP) 1 else 0)
    }

    val effectiveShowPreview = showPreview && uiState.gateState != AuthGateState.PIN_LOCKED

    AnimatedContent(
        targetState = effectiveShowPreview,
        transitionSpec = {
            if (targetState) {
                (fadeIn() + slideInHorizontally { -it / 4 }) togetherWith (fadeOut() + slideOutHorizontally { it / 4 })
            } else {
                (fadeIn() + slideInHorizontally { it / 4 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 4 })
            }
        },
        label = "auth_preview_transition",
    ) { isPreview ->
        if (isPreview) {
            OnboardingPreviewScreen(
                onProceedToAuth = { startOnRegister ->
                    selectedAuthTab = if (startOnRegister || uiState.gateState == AuthGateState.NEEDS_SETUP) 1 else 0
                    showPreview = false
                },
                onLanguageChange = { authViewModel.setLanguage(it) },
            )
        } else {
            if (uiState.gateState != AuthGateState.PIN_LOCKED) {
                BackHandler { showPreview = true }
            }
            LoginRegisterScreen(
                uiState = uiState,
                authViewModel = authViewModel,
                selectedTab = selectedAuthTab,
                onSelectTab = {
                    authViewModel.clearMessages()
                    selectedAuthTab = it
                },
                onBackToPreview = { showPreview = true },
            )
        }
    }
}

@Composable
private fun LoginRegisterScreen(
    uiState: AuthUiState,
    authViewModel: AuthViewModel,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBackToPreview: () -> Unit,
) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        hakimColors.navyBlue.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.background,
                        hakimColors.royalRed.copy(alpha = 0.06f),
                    )
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Controls: Back to Preview + Language Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (uiState.gateState != AuthGateState.PIN_LOCKED) {
                    TextButton(
                        onClick = onBackToPreview,
                        modifier = Modifier.testTag("back_to_preview_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.viewAppPreview,
                            tint = hakimColors.navyBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.viewAppPreview,
                            color = hakimColors.navyBlue,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = hakimColors.successSoft,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = hakimColors.success,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                strings.offlineReadyBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = hakimColors.success,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = strings.langCode == "bn",
                        onClick = { authViewModel.setLanguage("bn") },
                        label = { Text("বাংলা") },
                    )
                    FilterChip(
                        selected = strings.langCode == "en",
                        onClick = { authViewModel.setLanguage("en") },
                        label = { Text("EN") },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Branded Hero Banner
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(hakimColors.navyBlue, Color(0xFF163A70), hakimColors.royalRed)
                            )
                        )
                        .padding(vertical = 22.dp, horizontal = 18.dp),
                ) {
                    // Subtle decorative ambient glow rings for premium depth
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .align(Alignment.TopEnd)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                                ),
                                shape = RoundedCornerShape(55.dp),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .align(Alignment.BottomStart)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
                                ),
                                shape = RoundedCornerShape(45.dp),
                            ),
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        HakimCircularLogo(size = 76.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = Constants.OFFICIAL_APP_NAME,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Default.Security,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.offlineReadyBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Error & Info Messages
            AnimatedVisibility(visible = uiState.error != null) {
                Surface(
                    color = hakimColors.dangerSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    Text(
                        text = uiState.error.orEmpty(),
                        color = hakimColors.danger,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            AnimatedVisibility(visible = uiState.infoMessage != null) {
                Surface(
                    color = hakimColors.successSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                ) {
                    Text(
                        text = uiState.infoMessage.orEmpty(),
                        color = hakimColors.success,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            when (uiState.gateState) {
                AuthGateState.LOADING -> {
                    CircularProgressIndicator(
                        color = hakimColors.royalRed,
                        modifier = Modifier.padding(24.dp),
                    )
                }

                AuthGateState.PIN_LOCKED -> {
                    PinLockCard(uiState = uiState, authViewModel = authViewModel)
                }

                AuthGateState.NEEDS_SETUP,
                AuthGateState.LOGIN_REQUIRED -> {
                    // Segmented Login | Register Tab Switcher
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = hakimColors.navySoft,
                        border = BorderStroke(1.dp, hakimColors.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            AuthSegmentButton(
                                text = strings.loginTab,
                                icon = Icons.Default.Lock,
                                selected = selectedTab == 0,
                                selectedColor = hakimColors.navyBlue,
                                onClick = { onSelectTab(0) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_login"),
                            )
                            AuthSegmentButton(
                                text = strings.registerTab,
                                icon = Icons.Default.PersonAdd,
                                selected = selectedTab == 1,
                                selectedColor = hakimColors.royalRed,
                                onClick = { onSelectTab(1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_register"),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    AnimatedContent(
                        targetState = selectedTab,
                        label = "login_register_content",
                    ) { tab ->
                        if (tab == 0) {
                            if (uiState.gateState == AuthGateState.NEEDS_SETUP) {
                                // Friendly prompt if user opens Login tab before registering
                                HakimCard {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            Icons.Default.PersonAdd,
                                            contentDescription = null,
                                            tint = hakimColors.navyBlue,
                                            modifier = Modifier.size(38.dp),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = if (strings.langCode == "bn") {
                                                "প্রথমে অ্যাকাউন্ট তৈরি করুন"
                                            } else {
                                                "Create an Account First"
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = hakimColors.navyBlue,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (strings.langCode == "bn") {
                                                "এই ডিভাইসে এখনো কোনো অ্যাকাউন্ট তৈরি করা হয়নি। রেজিস্ট্রেশন করুন অথবা নিচে Google দিয়ে এক ক্লিকে শুরু করুন।"
                                            } else {
                                                "No account exists on this device yet. Switch to Register or continue directly with Google below."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Button(
                                            onClick = { onSelectTab(1) },
                                            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("switch_to_register_btn"),
                                        ) {
                                            Text(strings.createOwnerVault)
                                        }
                                    }
                                }
                            } else {
                                OwnerLoginCard(uiState = uiState, authViewModel = authViewModel)
                            }
                        } else {
                            if (uiState.gateState == AuthGateState.NEEDS_SETUP) {
                                OwnerSetupCard(uiState = uiState, authViewModel = authViewModel)
                            } else {
                                // Enforce Owner-Only protection once registered
                                HakimCard(containerColor = hakimColors.royalRedSoft) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            Icons.Default.Security,
                                            contentDescription = null,
                                            tint = hakimColors.royalRed,
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = strings.loginTab,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = hakimColors.royalRed,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = strings.ownerRegisteredNotice,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Button(
                                            onClick = { onSelectTab(0) },
                                            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("go_to_login_btn"),
                                        ) {
                                            Text(strings.goToLogin)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AuthGateState.UNLOCKED -> Unit
            }

            Spacer(Modifier.height(14.dp))

            // Clean OR divider separating primary auth card from Google Sign-In
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = hakimColors.cardBorder)
                Text(
                    text = strings.orDivider,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = hakimColors.cardBorder)
            }

            Spacer(Modifier.height(12.dp))

            // Google Sign-In / Register for everyone (Credential Manager)
            HakimCard {
                Text(
                    text = strings.googleAdminVerify,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = hakimColors.navyBlue,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.googleSignInDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                var googleLoading by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        googleLoading = true
                        authViewModel.clearMessages()
                        GoogleSignInHelper.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = { uid ->
                                googleLoading = false
                                authViewModel.signInOrRegisterWithGoogle(uid, null, null)
                            },
                            onAuthUser = { uid, displayName, email ->
                                googleLoading = false
                                authViewModel.signInOrRegisterWithGoogle(uid, displayName, email)
                            },
                            onAuthError = { err ->
                                googleLoading = false
                                authViewModel.setAuthError(err)
                            },
                            onAuthCancelled = { googleLoading = false },
                        )
                    },
                    enabled = !googleLoading && !uiState.isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = hakimColors.navyBlue,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("google_signin_button"),
                ) {
                    if (googleLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (strings.langCode == "bn") {
                                "Google দিয়ে লগইন / রেজিস্ট্রেশন"
                            } else {
                                "Continue with Google"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (uiState.firebaseUser != null) {
                    Spacer(Modifier.height(8.dp))
                    val fbUser = uiState.firebaseUser
                    Text(
                        text = "${strings.superAdminVerified}: ${fbUser.email ?: fbUser.displayName.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = hakimColors.success,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (uiState.biometricAvailable && uiState.owner?.biometricEnabled == true &&
                    (uiState.gateState == AuthGateState.LOGIN_REQUIRED || uiState.gateState == AuthGateState.PIN_LOCKED)
                ) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            BiometricHelper.authenticate(
                                context = context,
                                title = Constants.OFFICIAL_APP_NAME,
                                subtitle = strings.unlockWithFingerprint,
                                negativeButtonText = strings.cancel,
                                onSuccess = { authViewModel.onBiometricSuccess() },
                                onError = { authViewModel.setAuthError(it) },
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("biometric_unlock_button"),
                    ) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.unlockWithFingerprint)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = null,
                    tint = hakimColors.success,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.otpSecurityHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AuthSegmentButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedColor else Color.Transparent,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun OwnerSetupCard(uiState: AuthUiState, authViewModel: AuthViewModel) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    var ownerName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf("") }
    var biometric by remember { mutableStateOf(uiState.biometricAvailable) }
    var showPass by remember { mutableStateOf(false) }

    HakimCard {
        Text(
            text = strings.setupOwnerAccount,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = hakimColors.navyBlue,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = ownerName,
            onValueChange = { ownerName = it },
            label = { Text(if (strings.langCode == "bn") "মালিকের নাম" else "Owner Name") },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("setup_name_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(strings.email) },
            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("setup_email_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text(strings.phone) },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("setup_phone_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(strings.password) },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { showPass = !showPass }) {
                    Icon(if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle password")
                }
            },
            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("setup_password_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
            label = { Text(strings.pinLabel) },
            leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("setup_pin_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = recovery,
            onValueChange = { recovery = it },
            label = { Text(strings.recoveryCode) },
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("setup_recovery_input"),
        )
        if (uiState.biometricAvailable) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.unlockWithFingerprint, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = biometric, onCheckedChange = { biometric = it })
            }
        }
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                authViewModel.createOwnerVault(ownerName, email, phone, password, pin, recovery, biometric)
            },
            enabled = !uiState.isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("create_owner_button"),
        ) {
            if (uiState.isBusy) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
            else Text(strings.createOwnerVault, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OwnerLoginCard(uiState: AuthUiState, authViewModel: AuthViewModel) {
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    var identifier by remember { mutableStateOf(uiState.owner?.email?.ifBlank { uiState.owner.phone } ?: "") }
    var password by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var usePinTab by remember { mutableStateOf(true) }
    var showRecovery by remember { mutableStateOf(false) }
    var recCode by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }

    HakimCard {
        Text(
            text = strings.ownerLoginTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = hakimColors.navyBlue,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = usePinTab && !showRecovery,
                onClick = { usePinTab = true; showRecovery = false },
                label = { Text(strings.unlockWithPin) },
            )
            FilterChip(
                selected = !usePinTab && !showRecovery,
                onClick = { usePinTab = false; showRecovery = false },
                label = { Text(strings.password) },
            )
        }
        Spacer(Modifier.height(10.dp))

        if (showRecovery) {
            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(strings.emailOrPhone) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = recCode,
                onValueChange = { recCode = it },
                label = { Text(strings.recoveryCode) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newPass,
                onValueChange = { newPass = it },
                label = { Text("New Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newPin,
                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                label = { Text("New PIN (4-6 digits)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { authViewModel.recoverAccount(identifier, recCode, newPass, newPin) },
                colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text(strings.recoverAccount, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { showRecovery = false }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(strings.cancel)
            }
        } else if (usePinTab) {
            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                label = { Text(strings.pinLabel) },
                leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("login_pin_input"),
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { authViewModel.unlockWithPin(pin) },
                colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("login_pin_button"),
            ) {
                Text(strings.unlockWithPin, fontWeight = FontWeight.Bold)
            }
        } else {
            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(strings.emailOrPhone) },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("login_id_input"),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(strings.password) },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle")
                    }
                },
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { authViewModel.loginWithPassword(identifier, password) },
                colors = ButtonDefaults.buttonColors(containerColor = hakimColors.navyBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("login_password_button"),
            ) {
                Text(strings.signIn, fontWeight = FontWeight.Bold)
            }
        }

        if (!showRecovery) {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            TextButton(
                onClick = { showRecovery = true },
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(strings.forgotPassword, color = hakimColors.royalRed)
            }
        }
    }
}

@Composable
private fun PinLockCard(uiState: AuthUiState, authViewModel: AuthViewModel) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val hakimColors = LocalHakimColors.current
    var pin by remember { mutableStateOf("") }
    var autoPrompted by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.biometricAvailable, uiState.owner?.biometricEnabled) {
        if (!autoPrompted && uiState.biometricAvailable && uiState.owner?.biometricEnabled == true) {
            autoPrompted = true
            BiometricHelper.authenticate(
                context = context,
                title = Constants.OFFICIAL_APP_NAME,
                subtitle = strings.unlockWithFingerprint,
                negativeButtonText = strings.cancel,
                onSuccess = { authViewModel.onBiometricSuccess() },
                onError = { authViewModel.setAuthError(it) },
            )
        }
    }

    HakimCard {
        Text(
            text = strings.unlockWithPin,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = hakimColors.navyBlue,
        )
        Text(
            text = uiState.owner?.ownerName.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
            label = { Text(strings.pinLabel) },
            leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("pin_lock_input"),
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { authViewModel.unlockWithPin(pin) },
            colors = ButtonDefaults.buttonColors(containerColor = hakimColors.royalRed),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pin_unlock_button"),
        ) {
            Text(strings.unlockWithPin, fontWeight = FontWeight.Bold)
        }
        if (uiState.biometricAvailable && uiState.owner?.biometricEnabled == true) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    BiometricHelper.authenticate(
                        context = context,
                        title = Constants.OFFICIAL_APP_NAME,
                        subtitle = strings.unlockWithFingerprint,
                        negativeButtonText = strings.cancel,
                        onSuccess = { authViewModel.onBiometricSuccess() },
                        onError = { authViewModel.setAuthError(it) },
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pin_biometric_button"),
            ) {
                Icon(Icons.Default.Fingerprint, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.unlockWithFingerprint)
            }
        }
        TextButton(
            onClick = { authViewModel.secureLogout() },
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(strings.logout, color = hakimColors.royalRed)
        }
    }
}
