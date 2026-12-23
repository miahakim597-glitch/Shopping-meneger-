package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.BengaliStrings
import com.example.core.EnglishStrings
import com.example.core.LocalStrings
import com.example.core.configureAppCheck
import com.example.data.local.HakimDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.remote.CloudSyncRepository
import com.example.data.repository.AuthLocalRepository
import com.example.data.repository.BackupAndAnalyticsRepository
import com.example.data.repository.ShopRepository
import com.example.ui.navigation.MainAppShell
import com.example.ui.screens.AppSplashScreen
import com.example.ui.screens.AuthGateScreen
import com.example.ui.theme.HakimShopTheme
import com.example.ui.viewmodel.AiInsightsViewModel
import com.example.ui.viewmodel.AuthGateState
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.GrowthViewModel
import com.example.ui.viewmodel.ShopViewModel
import com.example.utils.GoogleSignInHelper
import com.example.utils.NotificationHelper

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val appCtx = applicationContext
        NotificationHelper.ensureChannel(appCtx)

        val db = HakimDatabase.getInstance(appCtx)
        val settings = SettingsDataStore(appCtx)
        val cloudSyncRepo = CloudSyncRepository(appCtx)
        val authRepo = AuthLocalRepository(db)
        val shopRepo = ShopRepository(db)
        val backupRepo = BackupAndAnalyticsRepository(db)

        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                        AuthViewModel(authRepo, settings, cloudSyncRepo, appCtx) as T
                    }
                    modelClass.isAssignableFrom(ShopViewModel::class.java) -> {
                        ShopViewModel(shopRepo, backupRepo, authRepo, settings, cloudSyncRepo, appCtx) as T
                    }
                    modelClass.isAssignableFrom(GrowthViewModel::class.java) -> {
                        GrowthViewModel(db.growthDao(), shopRepo, settings) as T
                    }
                    modelClass.isAssignableFrom(AiInsightsViewModel::class.java) -> {
                        AiInsightsViewModel() as T
                    }
                    else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }

        setContent {
            val authViewModel: AuthViewModel = viewModel(factory = factory)
            val shopViewModel: ShopViewModel = viewModel(factory = factory)
            val growthViewModel: GrowthViewModel = viewModel(factory = factory)
            val aiViewModel: AiInsightsViewModel = viewModel(factory = factory)

            val authState by authViewModel.uiState.collectAsStateWithLifecycle()
            val prefs by shopViewModel.preferences.collectAsStateWithLifecycle()
            val strings = remember(prefs.language) {
                if (prefs.language == "en") EnglishStrings else BengaliStrings
            }
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (prefs.themeMode) {
                "DARK" -> true
                "SYSTEM" -> systemDark
                else -> false
            }
            val lifecycleOwner = LocalLifecycleOwner.current
            val credentialManager = remember { CredentialManager.create(this) }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> authViewModel.onAppBackgrounded()
                        Lifecycle.Event.ON_RESUME -> authViewModel.onAppResumed()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(Unit) {
                GoogleSignInHelper.attemptAutoSignIn(
                    context = this@MainActivity,
                    credentialManager = credentialManager,
                    scope = this,
                    onAuthSuccess = { uid -> authViewModel.onGoogleVerified(uid) },
                    onUnauthenticated = { /* Stay offline seamlessly */ },
                )
            }

            var showSplash by rememberSaveable { mutableStateOf(true) }

            CompositionLocalProvider(LocalStrings provides strings) {
                HakimShopTheme(darkTheme = useDarkTheme) {
                    AnimatedContent(
                        targetState = showSplash,
                        transitionSpec = {
                            if (targetState) {
                                fadeIn(tween(250)) togetherWith fadeOut(tween(250))
                            } else {
                                (fadeIn(tween(420)) + scaleIn(initialScale = 0.96f, animationSpec = tween(420))) togetherWith
                                    fadeOut(tween(320))
                            }
                        },
                        label = "splash_to_app",
                    ) { isSplash ->
                        if (isSplash) {
                            AppSplashScreen(
                                shopPhotoUri = prefs.shopPhotoUri,
                                soundEnabled = prefs.notificationSound,
                                onFinished = { showSplash = false },
                            )
                        } else {
                            when (authState.gateState) {
                                AuthGateState.LOADING -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                                AuthGateState.NEEDS_SETUP,
                                AuthGateState.LOGIN_REQUIRED,
                                AuthGateState.PIN_LOCKED -> {
                                    AuthGateScreen(uiState = authState, authViewModel = authViewModel)
                                }
                                AuthGateState.UNLOCKED -> {
                                    MainAppShell(
                                        shopViewModel = shopViewModel,
                                        authViewModel = authViewModel,
                                        growthViewModel = growthViewModel,
                                        aiViewModel = aiViewModel,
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
