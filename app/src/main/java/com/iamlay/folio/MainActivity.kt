package com.iamlay.folio

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.iamlay.folio.app.LaunchSplashView
import com.iamlay.folio.app.OnboardingView
import com.iamlay.folio.core.localization.FolioLanguageManager
import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.motion.MotionManager
import com.iamlay.folio.core.storage.FolioBackupService
import com.iamlay.folio.core.storage.FolioCloudSyncManager
import com.iamlay.folio.core.storage.FolioPreferences
import com.iamlay.folio.core.storage.PendingSharedImport
import com.iamlay.folio.core.store.FolioStoreManager
import com.iamlay.folio.core.theme.FolioAppearanceManager
import com.iamlay.folio.core.theme.FolioThemePalette
import com.iamlay.folio.core.theme.LocalFolioPalette
import com.iamlay.folio.features.deck.DeckView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Extends FragmentActivity (required for androidx.biometric.BiometricPrompt).
 */
class MainActivity : FragmentActivity() {
    private var incomingSharedImport by mutableStateOf<PendingSharedImport?>(null)
    private var requestedCategory by mutableStateOf<CardCategory?>(null)
    private var motionToken: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val app = application as FolioApplication

        setContent {
            FolioRootContent(
                app = app,
                incomingSharedImport = incomingSharedImport,
                onClearSharedImport = { incomingSharedImport = null },
                requestedCategory = requestedCategory,
                onClearRequestedCategory = { requestedCategory = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (motionToken == null) {
            motionToken = MotionManager.beginUpdates()
        }
        FolioStoreManager.connectIfNeeded {
            FolioStoreManager.refreshEntitlements()
        }
        val app = application as FolioApplication
        lifecycleScope.launch {
            app.repository.syncWidgetsNow()
        }
    }

    override fun onPause() {
        super.onPause()
        motionToken?.let {
            MotionManager.endUpdates(it)
            motionToken = null
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        // 1. Handle Android Share Receiver (ACTION_SEND: image/* or text/plain)
        if (intent.action == Intent.ACTION_SEND) {
            val mime = intent.type.orEmpty()
            if (mime.startsWith("image/")) {
                val streamUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri != null) {
                    lifecycleScope.launch {
                        val bytes = withContext(Dispatchers.IO) {
                            runCatching {
                                contentResolver.openInputStream(streamUri)?.use { it.readBytes() }
                            }.getOrNull()
                        }
                        if (bytes != null && bytes.isNotEmpty()) {
                            incomingSharedImport = PendingSharedImport(imageBytes = bytes)
                        }
                    }
                }
                return
            } else if (mime.startsWith("text/")) {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrBlank()) {
                    incomingSharedImport = PendingSharedImport(text = sharedText)
                }
                return
            }
        }

        // 2. Handle folio:// deep links (from widgets or external links)
        val uri = intent.data ?: return
        if (uri.scheme == "folio") {
            when (uri.host?.lowercase()) {
                "deck" -> {
                    val catRaw = uri.getQueryParameter("category")
                    requestedCategory = CardCategory.entries.firstOrNull {
                        it.rawValue.equals(catRaw, ignoreCase = true)
                    }
                }
                "import" -> {
                    val text = uri.getQueryParameter("text")
                    if (!text.isNullOrBlank()) {
                        incomingSharedImport = PendingSharedImport(text = text)
                    }
                }
            }
        }
    }
}

@Composable
private fun FolioRootContent(
    app: FolioApplication,
    incomingSharedImport: PendingSharedImport?,
    onClearSharedImport: () -> Unit,
    requestedCategory: CardCategory?,
    onClearRequestedCategory: () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = FolioAppearanceManager.isDarkTheme(systemDark)
    val palette = remember(isDark) { FolioThemePalette.resolve(isDark) }
    val selectedLang = FolioLanguageManager.selectedLanguage
    val scope = rememberCoroutineScope()

    val activeCards by app.repository.activeCards.collectAsState(initial = emptyList())
    val trashedCards by app.repository.trashedCards.collectAsState(initial = emptyList())

    var showSplash by remember { mutableStateOf(true) }
    var showOnboarding by remember { mutableStateOf(!FolioPreferences.hasCompletedOnboarding) }

    LaunchedEffect(Unit) {
        app.repository.initializeStore()
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accentBlue,
            background = palette.canvasTop,
            surface = palette.sheetBackground
        )
    } else {
        lightColorScheme(
            primary = palette.accentBlue,
            background = palette.canvasTop,
            surface = palette.sheetBackground
        )
    }

    val deckScale by animateFloatAsState(
        targetValue = if (showSplash) 0.96f else 1f,
        animationSpec = tween(420),
        label = "deckRevealScale"
    )

    // Recompose tree cleanly when language toggles
    key(selectedLang) {
        MaterialTheme(colorScheme = colorScheme) {
            CompositionLocalProvider(LocalFolioPalette provides palette) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Main Deck View
                    Box(modifier = Modifier.fillMaxSize().scale(deckScale)) {
                        DeckView(
                            cards = activeCards,
                            trashedCards = trashedCards,
                            incomingSharedImport = incomingSharedImport,
                            onClearSharedImport = onClearSharedImport,
                            requestedCategory = requestedCategory,
                            onClearRequestedCategory = onClearRequestedCategory,
                            onCreateCard = { card -> scope.launch { app.repository.createCard(card) } },
                            onUpdateCard = { card -> scope.launch { app.repository.updateCard(card) } },
                            onMoveToTrash = { card -> scope.launch { app.repository.moveToTrash(card) } },
                            onRestoreCard = { card -> scope.launch { app.repository.restoreCard(card) } },
                            onPermanentDeleteCard = { card -> scope.launch { app.repository.permanentDelete(card) } },
                            onEmptyTrash = { scope.launch { app.repository.emptyTrash() } },
                            onSyncCloudNow = { FolioCloudSyncManager.syncNow(app, app.repository) },
                            onRestoreBackupUri = { uri ->
                                runCatching {
                                    FolioBackupService.restoreFromUri(app, uri, app.repository)
                                }
                            },
                            onReplayOnboarding = { showOnboarding = true }
                        )
                    }

                    // Interactive 4-Page Onboarding Overlay
                    AnimatedVisibility(
                        visible = showOnboarding && !showSplash,
                        enter = fadeIn(tween(300)),
                        exit = fadeOut(tween(320))
                    ) {
                        OnboardingView(
                            onFinish = {
                                FolioPreferences.hasCompletedOnboarding = true
                                showOnboarding = false
                            }
                        )
                    }

                    // Pastel Launch Splash Choreography Overlay
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(1)),
                        exit = fadeOut(tween(260))
                    ) {
                        LaunchSplashView(
                            onFinish = { showSplash = false }
                        )
                    }
                }
            }
        }
    }
}
