package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.InstagramImportService
import com.example.ai.configureAppCheck
import com.example.config.VitrinaAdmin
import com.example.config.VitrinaConfig
import com.example.data.CartStorage
import com.example.data.OrderStatus
import com.example.data.QrCodeUtils
import com.example.data.StoreProfile
import com.example.data.VitrinaExpansionRepository
import com.example.data.VitrinaRepository
import com.example.data.WhatsAppUtils
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.AmbientBlobBackground
import com.example.ui.components.AnimatedOrderSuccessCheck
import com.example.ui.components.FloatingGlassTabBar
import com.example.ui.components.QrShareSheet
import com.example.ui.components.ShimmerBox
import com.example.ui.components.UpgradePlanSheet
import com.example.ui.components.VitrinaTab
import com.example.ui.growth.GrowthHubSheet
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.orders.OrdersScreen
import com.example.ui.products.CombosAndFlashSheet
import com.example.ui.products.InstagramImportSheet
import com.example.ui.products.ProductsScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.storefront.StorefrontScreen
import com.example.ui.theme.LocalVitrinaGlass
import com.example.ui.theme.VitrinaTheme
import com.example.ui.theme.WhatsAppGreenDark
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.example.data.AppThemeMode
import com.example.data.ThemePreferences
import com.example.data.TutorialPreferences
import androidx.compose.animation.AnimatedVisibility
import com.example.ui.tutorial.InteractiveTutorialOverlay
import com.example.ui.tutorial.SectionsTourOverlay
import com.example.viewmodel.UiState
import com.example.viewmodel.VitrinaEvent
import com.example.viewmodel.VitrinaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val themePrefs = remember { ThemePreferences(this) }
            var themeMode by remember { mutableStateOf(themePrefs.loadThemeMode()) }
            val useDarkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            LaunchedEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkTheme) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }
            VitrinaTheme(darkTheme = useDarkTheme) {
                AppContent(
                    themeMode = themeMode,
                    onThemeModeChange = { nextMode ->
                        themeMode = nextMode
                        themePrefs.saveThemeMode(nextMode)
                    }
                )
            }
        }
    }
}

@Composable
private fun AppContent(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current
    val tutorialPrefs = remember(context) { TutorialPreferences(context) }
    var showTutorial by remember { mutableStateOf(!tutorialPrefs.hasSeenTutorial()) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    AnimatedContent(
        targetState = showTutorial,
        transitionSpec = {
            (fadeIn(tween(260, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.97f, animationSpec = tween(260))) togetherWith
                (fadeOut(tween(200)) + scaleOut(targetScale = 1.02f, animationSpec = tween(200)))
        },
        label = "app_tutorial_transition"
    ) { showingGuide ->
        if (showingGuide) {
            InteractiveTutorialOverlay(
                onFinish = {
                    tutorialPrefs.setSeenTutorial(true)
                    showTutorial = false
                }
            )
        } else {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            } else {
                key(user.uid) {
                    VitrinaAuthenticatedApp(
                        currentUserId = user.uid,
                        userEmail = user.email,
                        isAdmin = VitrinaAdmin.isAdmin(user.email, user.isEmailVerified),
                        onReplayTutorial = { showTutorial = true },
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange
                    )
                }
            }
        }
    }
}

@Composable
private fun VitrinaAuthenticatedApp(
    currentUserId: String,
    userEmail: String?,
    isAdmin: Boolean,
    onReplayTutorial: () -> Unit,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: VitrinaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VitrinaViewModel(
                    repository = VitrinaRepository(db),
                    expansionRepo = VitrinaExpansionRepository(db),
                    importService = InstagramImportService(),
                    cartStorage = CartStorage(app, currentUserId),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val storeState by viewModel.storeState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val reviews by viewModel.reviewsState.collectAsStateWithLifecycle()
    val waitlist by viewModel.waitlistState.collectAsStateWithLifecycle()
    val shippingZones by viewModel.shippingZonesState.collectAsStateWithLifecycle()
    val combos by viewModel.combosState.collectAsStateWithLifecycle()
    val trackingLinks by viewModel.trackingLinksState.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(VitrinaTab.PRODUCTS) }
    val tutorialPrefs = remember(context) { TutorialPreferences(context) }
    var showSectionsTour by remember { mutableStateOf(!tutorialPrefs.hasSeenSectionsTour()) }
    var placedOrderEvent by remember { mutableStateOf<VitrinaEvent.OrderPlaced?>(null) }
    var reviewTokenEvent by remember { mutableStateOf<VitrinaEvent.ReviewTokenCreated?>(null) }
    var justCreatedStore by remember { mutableStateOf(false) }

    var showInstagramImport by remember { mutableStateOf(false) }
    var showCombosFlash by remember { mutableStateOf(false) }
    var growthHubInitialTab by remember { mutableStateOf<Int?>(null) }
    var showUpgradeSheet by remember { mutableStateOf(false) }
    var upgradeFeatureLabel by remember { mutableStateOf<String?>(null) }
    var showQrShareSheet by remember { mutableStateOf(false) }

    val openUpgrade: (String?) -> Unit = { feature ->
        upgradeFeatureLabel = feature
        showUpgradeSheet = true
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is VitrinaEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is VitrinaEvent.OrderPlaced -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    placedOrderEvent = event
                }
                is VitrinaEvent.ReviewTokenCreated -> {
                    reviewTokenEvent = event
                }
            }
        }
    }

    val handleSignOut: () -> Unit = {
        signOutUser(context = context, scope = scope)
    }

    when (val s = storeState) {
        is UiState.Loading -> {
            AmbientBlobBackground {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(34.dp), cornerRadius = 12.dp)
                    ShimmerBox(modifier = Modifier.fillMaxWidth().height(92.dp), cornerRadius = 24.dp)
                    ShimmerBox(modifier = Modifier.fillMaxWidth().height(120.dp), cornerRadius = 24.dp)
                    ShimmerBox(modifier = Modifier.fillMaxWidth().height(120.dp), cornerRadius = 24.dp)
                }
            }
        }
        is UiState.Error -> {
            AmbientBlobBackground {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No pudimos cargar tu tienda",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = s.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = handleSignOut, shape = RoundedCornerShape(100.dp)) {
                            Text("Cerrar sesión")
                        }
                    }
                }
            }
        }
        is UiState.Success -> {
            val store = s.data
            if (store == null) {
                OnboardingScreen(
                    ownerId = currentUserId,
                    isBusy = isBusy,
                    onCreateStore = { draft, _ ->
                        justCreatedStore = true
                        viewModel.createStore(draft)
                    },
                    onSignOut = handleSignOut
                )
            } else {
                // Volver a Catálogo con el botón atrás si estamos en otra pestaña
                BackHandler(enabled = selectedTab != VitrinaTab.PRODUCTS) {
                    selectedTab = VitrinaTab.PRODUCTS
                }

                val productsList = (productsState as? UiState.Success)?.data.orEmpty()
                val ordersList = (ordersState as? UiState.Success)?.data.orEmpty()
                val newOrdersCount = ordersList.count { it.statusEnum == OrderStatus.NUEVO }
                val cartCount = cartItems.sumOf { it.quantity }

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = 84.dp)
                        )
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        AmbientBlobBackground {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = innerPadding.calculateTopPadding())
                            ) {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        val forward = targetState.ordinal > initialState.ordinal
                                        val dir = if (forward) 1 else -1
                                        (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { dir * (it / 10) }) togetherWith
                                            (fadeOut(tween(150)) +
                                                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -dir * (it / 12) })
                                    },
                                    label = "main_tab_transition"
                                ) { tab ->
                                    when (tab) {
                                        VitrinaTab.PRODUCTS -> ProductsScreen(
                                            store = store,
                                            productsState = productsState,
                                            isBusy = isBusy,
                                            onSaveProduct = viewModel::saveProduct,
                                            onDeleteProduct = viewModel::deleteProduct,
                                            onDuplicateProduct = viewModel::duplicateProduct,
                                            onToggleStock = viewModel::toggleProductStock,
                                            onReorderProduct = viewModel::reorderProduct,
                                            onSeedSampleCatalog = viewModel::seedSampleCatalog,
                                            onCompressPhoto = viewModel::compressProductPhoto,
                                            onOpenStorefront = { selectedTab = VitrinaTab.STOREFRONT },
                                            onOpenInstagramImport = { showInstagramImport = true },
                                            onOpenPromosFlash = { showCombosFlash = true },
                                            onOpenQrShare = { showQrShareSheet = true }
                                        )
                                        VitrinaTab.STOREFRONT -> StorefrontScreen(
                                            store = store,
                                            productsState = productsState,
                                            cartItems = cartItems,
                                            isBusy = isBusy,
                                            combos = combos,
                                            shippingZones = shippingZones,
                                            reviews = reviews,
                                            onAddToCart = viewModel::addToCart,
                                            onUpdateCartQty = viewModel::updateCartQuantity,
                                            onAddToWaitlist = viewModel::addToWaitlist,
                                            onSubmitReview = viewModel::submitReview,
                                            onCompressPhoto = viewModel::compressProductPhoto,
                                            onOpenQrShare = { showQrShareSheet = true },
                                            onPlaceOrder = { subtotal, discount, zoneName, shippingFee, total, buyerName, buyerWa, delivery, address, notes, consent ->
                                                val itemsSnapshot = cartItems
                                                viewModel.placeOrder(
                                                    store = store,
                                                    subtotalAmount = subtotal,
                                                    discountApplied = discount,
                                                    shippingZoneName = zoneName,
                                                    shippingFee = shippingFee,
                                                    total = total,
                                                    buyerName = buyerName,
                                                    buyerWhatsapp = buyerWa,
                                                    deliveryMethod = delivery,
                                                    deliveryAddress = address,
                                                    notes = notes,
                                                    whatsappConsent = consent,
                                                    whatsappMessageBuilder = { orderNumber ->
                                                        WhatsAppUtils.buildOrderMessage(
                                                            storeName = store.name,
                                                            orderNumber = orderNumber,
                                                            items = itemsSnapshot,
                                                            total = total,
                                                            currencyCode = store.currencyCode,
                                                            buyerName = buyerName,
                                                            deliveryMethod = delivery,
                                                            deliveryAddress = address,
                                                            notes = notes,
                                                            shippingZoneName = zoneName,
                                                            shippingFee = shippingFee,
                                                            discountApplied = discount,
                                                            secondaryCurrencyCode = store.secondaryCurrencyCode,
                                                            exchangeRateUsed = store.exchangeRate
                                                        )
                                                    }
                                                )
                                            }
                                        )
                                        VitrinaTab.ORDERS -> OrdersScreen(
                                            store = store,
                                            ordersState = ordersState,
                                            isBusy = isBusy,
                                            onUpdateStatus = viewModel::updateOrderStatus,
                                            onMarkResponded = viewModel::markOrderResponded,
                                            onCreateReviewToken = viewModel::createReviewToken,
                                            onUpdateStore = { viewModel.updateStore(it) },
                                            onShowUpgrade = { label -> openUpgrade(label) }
                                        )
                                        VitrinaTab.SETTINGS -> SettingsScreen(
                                            store = store,
                                            productCount = productsList.size,
                                            userEmail = userEmail,
                                            isBusy = isBusy,
                                            onUpdateStore = { viewModel.updateStore(it) },
                                            onSignOut = handleSignOut,
                                            onOpenGrowthHub = { tabIdx -> growthHubInitialTab = tabIdx },
                                            onShowUpgrade = openUpgrade,
                                            onReplayTutorial = onReplayTutorial,
                                            onReplaySectionsTour = {
                                                selectedTab = VitrinaTab.PRODUCTS
                                                showSectionsTour = true
                                            },
                                            themeMode = themeMode,
                                            onThemeModeChange = onThemeModeChange,
                                            isAdmin = isAdmin,
                                            onAdminSwitchPlan = viewModel::adminSwitchPlan,
                                            onAdminResetAiImports = viewModel::adminResetAiImports,
                                            onOpenInstagramImport = { showInstagramImport = true },
                                            onOpenCombosFlash = { showCombosFlash = true },
                                            onOpenQrShare = { showQrShareSheet = true }
                                        )
                                    }
                                }
                            }
                        }

                        // Tab bar flotante de vidrio con píldora deslizante
                        FloatingGlassTabBar(
                            selectedTab = selectedTab,
                            newOrdersCount = newOrdersCount,
                            cartItemCount = cartCount,
                            onSelectTab = { selectedTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )

                        // Recorrido interactivo por los 4 apartados de la app
                        AnimatedVisibility(
                            visible = showSectionsTour && !justCreatedStore &&
                                placedOrderEvent == null && reviewTokenEvent == null &&
                                !showInstagramImport && !showCombosFlash &&
                                growthHubInitialTab == null && !showUpgradeSheet && !showQrShareSheet,
                            enter = fadeIn(tween(240)),
                            exit = fadeOut(tween(180))
                        ) {
                            SectionsTourOverlay(
                                currentTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                                onFinish = {
                                    tutorialPrefs.setSeenSectionsTour(true)
                                    showSectionsTour = false
                                }
                            )
                        }
                    }
                }

                // Diálogo celebratorio al terminar onboarding con QR y enlace para bio
                if (justCreatedStore) {
                    StoreReadyDialog(
                        store = store,
                        onDismiss = { justCreatedStore = false }
                    )
                }

                // Confirmación animada de pedido enviado antes de abrir WhatsApp
                placedOrderEvent?.let { event ->
                    OrderPlacedDialog(
                        event = event,
                        onOpenWhatsApp = {
                            WhatsAppUtils.openWhatsApp(context, event.whatsappPhone, event.whatsappMessage)
                            placedOrderEvent = null
                            selectedTab = VitrinaTab.ORDERS
                        },
                        onDismiss = {
                            placedOrderEvent = null
                            selectedTab = VitrinaTab.ORDERS
                        }
                    )
                }

                // Mejora 3: Diálogo con código único de reseña verificada
                reviewTokenEvent?.let { event ->
                    ReviewTokenCreatedDialog(
                        storeName = store.name,
                        event = event,
                        onDismiss = { reviewTokenEvent = null }
                    )
                }

                // Mejora 1: Importación desde Instagram con IA
                if (showInstagramImport) {
                    InstagramImportSheet(
                        store = store,
                        remainingImports = viewModel.remainingAiImports(store),
                        isBusy = isBusy,
                        onAnalyzePost = viewModel::analyzeInstagramPost,
                        onPublishDrafts = { drafts, onComplete ->
                            viewModel.publishImportedDrafts(drafts) { count ->
                                onComplete(count)
                                showInstagramImport = false
                            }
                        },
                        onShowUpgrade = { label ->
                            showInstagramImport = false
                            openUpgrade(label)
                        },
                        onDismiss = { showInstagramImport = false }
                    )
                }

                // Mejoras 6 y 8: Combos, precios por mayor y ofertas flash
                if (showCombosFlash) {
                    CombosAndFlashSheet(
                        store = store,
                        products = productsList,
                        combos = combos,
                        isBusy = isBusy,
                        onSaveCombo = { combo -> viewModel.saveCombo(combo) },
                        onDeleteCombo = viewModel::deleteCombo,
                        onSaveProduct = viewModel::saveProduct,
                        onShowUpgrade = { label ->
                            showCombosFlash = false
                            openUpgrade(label)
                        },
                        onDismiss = { showCombosFlash = false }
                    )
                }

                // Mejoras 3, 4, 7 y 9: Centro de crecimiento
                growthHubInitialTab?.let { initTab ->
                    GrowthHubSheet(
                        initialTab = initTab,
                        store = store,
                        reviews = reviews,
                        waitlist = waitlist,
                        shippingZones = shippingZones,
                        trackingLinks = trackingLinks,
                        isBusy = isBusy,
                        onModerateReview = viewModel::moderateReview,
                        onDeleteReview = viewModel::deleteReview,
                        onMarkWaitlistNotified = viewModel::markWaitlistNotified,
                        onSaveZone = { zone -> viewModel.saveShippingZone(zone) },
                        onDeleteZone = viewModel::deleteShippingZone,
                        onCreateTrackingLink = { label, src -> viewModel.createTrackingLink(label, src) },
                        onRecordTrackingClick = viewModel::recordTrackingClick,
                        onDeleteTrackingLink = viewModel::deleteTrackingLink,
                        onShowUpgrade = { label ->
                            growthHubInitialTab = null
                            openUpgrade(label)
                        },
                        onDismiss = { growthHubInitialTab = null }
                    )
                }

                // Modal comparativo de planes
                if (showUpgradeSheet) {
                    UpgradePlanSheet(
                        currentPlanWire = store.plan,
                        highlightedFeature = upgradeFeatureLabel,
                        onDismiss = {
                            showUpgradeSheet = false
                            upgradeFeatureLabel = null
                        }
                    )
                }

                // Generador y pantalla para compartir código QR del catálogo en Instagram
                if (showQrShareSheet) {
                    QrShareSheet(
                        store = store,
                        onDismiss = { showQrShareSheet = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreReadyDialog(
    store: StoreProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val url = VitrinaConfig.storeUrl(store.slug)
    val brandColor = VitrinaConfig.parseHexColor(store.brandColorHex)
    val tokens = LocalVitrinaGlass.current
    val brandTextColor = remember(brandColor, tokens.isDark) {
        VitrinaConfig.readableAccent(brandColor, tokens.isDark)
    }
    val brandOnColor = remember(brandColor) {
        VitrinaConfig.contrastContentColor(brandColor)
    }
    val qrBitmap = remember(url, store.brandColorHex) {
        QrCodeUtils.generateQrBitmap(url, 440, store.brandColorHex)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = tokens.glass3Fill,
        title = { Text("¡Tu tienda está lista!", textAlign = TextAlign.Center) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                AnimatedOrderSuccessCheck(accentColor = brandColor, modifier = Modifier.size(92.dp))
                Text(
                    text = VitrinaConfig.displayStorePath(store.slug),
                    style = MaterialTheme.typography.titleMedium,
                    color = brandTextColor,
                    fontWeight = FontWeight.Bold
                )
                if (qrBitmap != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .padding(10.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Código QR de tu nueva tienda",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Enlace Vitrina", url))
                        Toast.makeText(context, "Enlace copiado para tu bio de Instagram", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOnColor),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar para mi bio de Instagram", maxLines = 1)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Ir a mi catálogo", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun OrderPlacedDialog(
    event: VitrinaEvent.OrderPlaced,
    onOpenWhatsApp: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalVitrinaGlass.current.glass3Fill,
        title = { Text("Pedido #${event.orderNumber} guardado", textAlign = TextAlign.Center) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                AnimatedOrderSuccessCheck(accentColor = WhatsAppGreenDark)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tu pedido ya quedó registrado en el panel. Toca abajo para enviarlo ordenado por WhatsApp.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenWhatsApp,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreenDark, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Enviar por WhatsApp", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Ver en Pedidos") }
        }
    )
}

@Composable
private fun ReviewTokenCreatedDialog(
    storeName: String,
    event: VitrinaEvent.ReviewTokenCreated,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val inviteMsg = remember(storeName, event) {
        WhatsAppUtils.buildReviewInviteMessage(
            storeName = storeName,
            buyerName = event.buyerName,
            productName = event.productName,
            token = event.token
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalVitrinaGlass.current.glass3Fill,
        title = { Text("Código de reseña listo", textAlign = TextAlign.Center) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Comparte este código de un solo uso con ${event.buyerName} para que deje una reseña verificada de ${event.productName}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = event.token,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                TextButton(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Código reseña", event.token))
                        Toast.makeText(context, "Código copiado", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar código")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    WhatsAppUtils.openWhatsApp(context, event.phone, inviteMsg)
                    onDismiss()
                },
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreenDark, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pedir opinión por WhatsApp", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
