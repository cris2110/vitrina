package com.example.ui.storefront

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.config.VitrinaConfig
import com.example.config.VitrinaPlans
import com.example.data.PricingCalculator
import com.example.data.ProductItem
import com.example.data.ProductReview
import com.example.data.ReviewStatus
import com.example.data.StoreProfile
import com.example.data.WhatsAppUtils
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.ProductPhoto
import com.example.ui.components.glassSurface
import com.example.ui.components.springClickable
import com.example.ui.theme.LocalVitrinaGlass
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.WhatsAppGreenDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/**
 * Superposición de detalle de producto con transiciones suaves de vidrio esmerilado:
 * entrada/salida con resorte, arrastre vertical para cerrar, carrusel con paralaje
 * y animaciones fluidas de precio, variantes y cantidad.
 */
@Composable
fun AnimatedProductDetailOverlay(
    store: StoreProfile,
    product: ProductItem?,
    brandColor: Color,
    nowMs: Long = System.currentTimeMillis(),
    reviews: List<ProductReview> = emptyList(),
    isBusy: Boolean = false,
    onDismiss: () -> Unit,
    onAddToCart: (ProductItem, variant: String, qty: Int) -> Unit,
    onAddToWaitlist: (ProductItem, variant: String, buyerName: String, buyerWhatsapp: String, consent: Boolean, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onSubmitReview: (token: String, rating: Int, comment: String, photoRefs: List<String>, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onCompressPhoto: (suspend (Context, Uri) -> Result<String>)? = null
) {
    // Mantiene el último producto visible durante la animación de salida
    var cachedProduct by remember { mutableStateOf<ProductItem?>(null) }
    LaunchedEffect(product) {
        if (product != null) {
            cachedProduct = product
        } else if (cachedProduct != null) {
            delay(280L)
            cachedProduct = null
        }
    }

    val isVisible = product != null
    val activeProduct = product ?: cachedProduct

    val scrimAlpha by animateFloatAsState(
        targetValue = if (isVisible) 0.44f else 0f,
        animationSpec = tween(durationMillis = if (isVisible) 260 else 220, easing = FastOutSlowInEasing),
        label = "detail_scrim_alpha"
    )

    if (activeProduct != null || scrimAlpha > 0.005f) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            )
        ) {
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            LaunchedEffect(dialogWindow) {
                dialogWindow?.setDimAmount(0f)
            }

            BackHandler(enabled = isVisible) {
                onDismiss()
            }

            Box(modifier = Modifier.fillMaxSize()) {
                // Fondo oscurecido translúcido que responde al toque
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = scrimAlpha))
                        .then(
                            if (isVisible) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onDismiss
                                )
                            } else {
                                Modifier
                            }
                        )
                )

                AnimatedVisibility(
                    visible = isVisible,
                    enter = slideInVertically(
                        initialOffsetY = { (it * 0.92f).roundToInt() },
                        animationSpec = spring(
                            dampingRatio = 0.84f,
                            stiffness = 320f
                        )
                    ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(190)),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    activeProduct?.let { item ->
                        ProductDetailSheetContent(
                            store = store,
                            product = item,
                            brandColor = brandColor,
                            nowMs = nowMs,
                            reviews = reviews,
                            isBusy = isBusy,
                            onDismiss = onDismiss,
                            onAddToCart = { variant, qty -> onAddToCart(item, variant, qty) },
                            onAddToWaitlist = { variant, name, wa, consent, done ->
                                onAddToWaitlist(item, variant, name, wa, consent, done)
                            },
                            onSubmitReview = onSubmitReview,
                            onCompressPhoto = onCompressPhoto
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductDetailSheetContent(
    store: StoreProfile,
    product: ProductItem,
    brandColor: Color,
    nowMs: Long,
    reviews: List<ProductReview>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onAddToCart: (variant: String, qty: Int) -> Unit,
    onAddToWaitlist: (variant: String, buyerName: String, buyerWhatsapp: String, consent: Boolean, onSuccess: () -> Unit) -> Unit,
    onSubmitReview: (token: String, rating: Int, comment: String, photoRefs: List<String>, onSuccess: () -> Unit) -> Unit,
    onCompressPhoto: (suspend (Context, Uri) -> Result<String>)?
) {
    val context = LocalContext.current
    val tokens = LocalVitrinaGlass.current
    val scope = rememberCoroutineScope()
    val brandTextColor = remember(brandColor, tokens.isDark) {
        VitrinaConfig.readableAccent(brandColor, tokens.isDark)
    }
    val brandOnColor = remember(brandColor) {
        VitrinaConfig.contrastContentColor(brandColor)
    }

    val isFlashActive = product.isFlashActive(nowMs)
    val variants = remember(product.id, product.variantDetails, product.variants) { product.parsedVariants }
    var selectedVariant by remember(product.id) {
        mutableStateOf(
            variants.firstOrNull { it.isAvailable }?.name
                ?: variants.firstOrNull()?.name.orEmpty()
        )
    }
    val selectedVariantObj = remember(selectedVariant, variants) {
        variants.firstOrNull { it.name == selectedVariant }
    }
    val effectiveUnitPrice = remember(selectedVariant, product, isFlashActive) {
        product.resolveUnitPrice(selectedVariant, nowMs)
    }
    val maxQuantity = selectedVariantObj?.stock?.coerceAtLeast(1) ?: 99
    var quantity by remember(product.id, selectedVariant) { mutableIntStateOf(1) }
    var lastQtyIncreased by remember { mutableStateOf(true) }

    val secondaryConverted = if (store.secondaryCurrencyCode.isNotBlank() && store.exchangeRate > 0.0) {
        PricingCalculator.convertToSecondary(effectiveUnitPrice, store.exchangeRate)
    } else null
    val wholesaleTiers = remember(product.id, product.wholesaleTiers) { product.parsedWholesaleTiers }

    val maxReviews = VitrinaPlans.tierOf(store.plan).maxVisibleReviews
    val approvedReviews = remember(reviews, product.id, maxReviews) {
        val list = reviews.filter { it.productId == product.id && it.statusEnum == ReviewStatus.APPROVED }
        if (maxReviews != null) list.take(maxReviews) else list
    }
    val allApprovedForProduct = remember(reviews, product.id) {
        reviews.filter { it.productId == product.id && it.statusEnum == ReviewStatus.APPROVED }
    }
    val avgRating = remember(allApprovedForProduct) {
        if (allApprovedForProduct.isEmpty()) null else allApprovedForProduct.map { it.rating }.average()
    }

    val photos = remember(product.id, product.photoRefs) {
        if (product.photoRefs.isNotEmpty()) product.photoRefs else listOf(null)
    }
    val pagerState = rememberPagerState(pageCount = { photos.size })
    val variantUnavailable = selectedVariantObj != null && !selectedVariantObj.isAvailable
    val canAddToCart = !product.outOfStock && !store.vacationMode && !variantUnavailable

    // Arrastre suave hacia abajo para cerrar la hoja
    var dragOffsetY by remember(product.id) { mutableFloatStateOf(0f) }
    val animatedDragOffset by animateFloatAsState(
        targetValue = dragOffsetY,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 500f),
        label = "detail_drag_offset"
    )

    // Entrada escalonada de los bloques internos para dar sensación fluida
    val contentReveal = remember(product.id) { Animatable(0f) }
    LaunchedEffect(product.id) {
        contentReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
        )
    }

    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(0, animatedDragOffset.roundToInt().coerceAtLeast(0)) }
            .glassSurface(
                level = GlassLevel.LEVEL_3,
                shape = sheetShape,
                elevation = 24.dp
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Barra superior arrastrable con indicador estilo iOS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(product.id) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                val next = dragOffsetY + dragAmount
                                dragOffsetY = next.coerceAtLeast(0f)
                            },
                            onDragEnd = {
                                if (dragOffsetY > 180f) {
                                    onDismiss()
                                } else {
                                    dragOffsetY = 0f
                                }
                            },
                            onDragCancel = { dragOffsetY = 0f }
                        )
                    }
                    .padding(top = 10.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Carrusel de fotos con paralaje y botón de cierre flotante de vidrio
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3.25f)
                        .graphicsLayer {
                            val p = contentReveal.value
                            val s = 0.94f + 0.06f * p
                            scaleX = s
                            scaleY = s
                            alpha = (0.4f + 0.6f * p).coerceIn(0f, 1f)
                        }
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        pageSpacing = 10.dp
                    ) { page ->
                        val pageOffset = (
                            (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue.coerceIn(0f, 1f)
                        val pageScale = 0.93f + (1f - pageOffset) * 0.07f
                        val pageAlpha = 0.78f + (1f - pageOffset) * 0.22f

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = pageScale
                                    scaleY = pageScale
                                    alpha = pageAlpha
                                }
                                .clip(RoundedCornerShape(24.dp))
                                .border(
                                    width = 1.dp,
                                    color = tokens.innerHighlight.copy(alpha = if (tokens.isDark) 0.22f else 0.75f),
                                    shape = RoundedCornerShape(24.dp)
                                )
                        ) {
                            ProductPhoto(
                                photoRef = photos[page],
                                contentDescription = "${product.name} - foto ${page + 1}",
                                cornerRadius = 24.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Insignia de estado/oferta/flash en la esquina superior izquierda
                    val highlightBadge = when {
                        product.outOfStock -> "Agotado" to Color(0xCC2A1614)
                        isFlashActive -> "Flash · ${PricingCalculator.formatCountdown(product.flashEndMs ?: nowMs, nowMs)}" to tokens.error
                        product.hasDiscount -> "Oferta" to tokens.error
                        product.tags.isNotEmpty() -> product.tags.first() to brandColor
                        else -> null
                    }
                    highlightBadge?.let { (label, bg) ->
                        GlassBadge(
                            text = label,
                            backgroundColor = bg,
                            contentColor = VitrinaConfig.contrastContentColor(bg),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        )
                    }

                    // Botón cerrar de vidrio esmerilado con área táctil >= 48.dp
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .minimumInteractiveComponentSize()
                            .springClickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0x991A0E0C))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar detalle",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Contador animado e indicadores en píldora para múltiples fotos
                    if (photos.size > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color(0xB31A0E0C))
                                .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(100.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            AnimatedContent(
                                targetState = pagerState.currentPage + 1,
                                transitionSpec = {
                                    (fadeIn(tween(150)) + slideInVertically { it / 3 }) togetherWith
                                        (fadeOut(tween(110)) + slideOutVertically { -it / 3 })
                                },
                                label = "photo_counter_anim"
                            ) { current ->
                                Text(
                                    text = "$current/${photos.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color(0x661A0E0C))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(photos.size) { index ->
                                val isActive = pagerState.currentPage == index
                                val dotWidth by animateDpAsState(
                                    targetValue = if (isActive) 20.dp else 6.dp,
                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
                                    label = "dot_width_$index"
                                )
                                val dotColor by animateColorAsState(
                                    targetValue = if (isActive) Color.White else Color.White.copy(alpha = 0.48f),
                                    animationSpec = tween(200),
                                    label = "dot_color_$index"
                                )
                                Box(
                                    modifier = Modifier
                                        .width(dotWidth)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                        .clickable {
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        }
                                )
                            }
                        }
                    }
                }

                // Título y precio con transición suave
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.graphicsLayer {
                        val p = ((contentReveal.value - 0.12f) / 0.88f).coerceIn(0f, 1f)
                        alpha = p
                        translationY = (1f - p) * 24f
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = product.category,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            AnimatedContent(
                                targetState = effectiveUnitPrice,
                                transitionSpec = {
                                    (fadeIn(tween(180)) + slideInVertically { it / 3 }) togetherWith
                                        (fadeOut(tween(130)) + slideOutVertically { -it / 3 })
                                },
                                label = "detail_price_anim"
                            ) { priceVal ->
                                Text(
                                    text = WhatsAppUtils.formatMoney(priceVal, store.currencyCode),
                                    style = PriceTextStyle.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize),
                                    color = brandTextColor
                                )
                            }
                            AnimatedVisibility(
                                visible = isFlashActive || (product.hasDiscount && selectedVariantObj?.priceOverride == null),
                                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.88f),
                                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.88f)
                            ) {
                                val oldPrice = if (isFlashActive) product.price else (product.compareAtPrice ?: 0.0)
                                Text(
                                    text = WhatsAppUtils.formatMoney(oldPrice, store.currencyCode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                            if (secondaryConverted != null) {
                                Text(
                                    text = "aprox. ${WhatsAppUtils.formatMoney(secondaryConverted, store.secondaryCurrencyCode)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (isFlashActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.error.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tokens.error, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Oferta flash termina en ${PricingCalculator.formatCountdown(product.flashEndMs ?: nowMs, nowMs)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = tokens.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (wholesaleTiers.isNotEmpty()) {
                        GlassCard(cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Precios por mayor",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    wholesaleTiers.forEach { tier ->
                                        GlassBadge(
                                            text = "${tier.minQty}+ u. · ${WhatsAppUtils.formatMoney(tier.unitPrice, store.currencyCode)} c/u",
                                            backgroundColor = brandColor.copy(alpha = 0.16f),
                                            contentColor = brandTextColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (product.description.isNotBlank()) {
                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (variants.isNotEmpty()) {
                        Text("Elige una opción", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            variants.forEach { variant ->
                                val selected = selectedVariant == variant.name
                                val available = variant.isAvailable
                                val chipBg by animateColorAsState(
                                    targetValue = when {
                                        !available -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                        selected -> brandColor
                                        else -> tokens.glass1Fill
                                    },
                                    animationSpec = tween(200),
                                    label = "variant_bg_${variant.name}"
                                )
                                val chipBorder by animateColorAsState(
                                    targetValue = when {
                                        !available -> Color.Transparent
                                        selected -> brandColor
                                        else -> tokens.glassBorder
                                    },
                                    animationSpec = tween(200),
                                    label = "variant_border_${variant.name}"
                                )
                                val chipText by animateColorAsState(
                                    targetValue = when {
                                        !available -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.56f)
                                        selected -> brandOnColor
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    animationSpec = tween(180),
                                    label = "variant_text_${variant.name}"
                                )
                                val chipScale by animateFloatAsState(
                                    targetValue = if (selected && available) 1.04f else 1f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                                    label = "variant_scale_${variant.name}"
                                )
                                val label = buildString {
                                    append(variant.name)
                                    if (variant.priceOverride != null) {
                                        append(" · ")
                                        append(WhatsAppUtils.formatMoney(variant.priceOverride, store.currencyCode))
                                    }
                                    if (!available) {
                                        append(" (Agotada)")
                                    } else if (variant.stock != null) {
                                        append(" (${variant.stock})")
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = chipScale
                                            scaleY = chipScale
                                        }
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(chipBg)
                                        .border(1.dp, chipBorder, RoundedCornerShape(100.dp))
                                        .springClickable(enabled = available) {
                                            selectedVariant = variant.name
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = chipText,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        textDecoration = if (!available) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                }
                            }
                        }
                    }

                    // Selector de cantidad en cápsula de vidrio
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Cantidad", style = MaterialTheme.typography.titleSmall)
                            AnimatedVisibility(visible = selectedVariantObj?.stock != null && selectedVariantObj.isAvailable) {
                                Text(
                                    text = "${selectedVariantObj?.stock ?: 0} disponibles",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .glassSurface(
                                    level = GlassLevel.LEVEL_1,
                                    shape = RoundedCornerShape(100.dp),
                                    elevation = 4.dp
                                )
                                .padding(horizontal = 4.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (quantity > 1) {
                                        lastQtyIncreased = false
                                        quantity--
                                    }
                                },
                                enabled = quantity > 1
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Disminuir")
                            }
                            AnimatedContent(
                                targetState = quantity,
                                transitionSpec = {
                                    val dir = if (lastQtyIncreased) 1 else -1
                                    (fadeIn(tween(140)) + slideInVertically { dir * it / 2 }) togetherWith
                                        (fadeOut(tween(100)) + slideOutVertically { -dir * it / 2 })
                                },
                                label = "qty_number_anim"
                            ) { q ->
                                Text(
                                    text = q.toString(),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (quantity < maxQuantity) {
                                        lastQtyIncreased = true
                                        quantity++
                                    }
                                },
                                enabled = quantity < maxQuantity
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Aumentar")
                            }
                        }
                    }

                    // Botón principal con transición animada del total
                    val buttonBg by animateColorAsState(
                        targetValue = if (canAddToCart) brandColor else MaterialTheme.colorScheme.surfaceVariant,
                        animationSpec = tween(220),
                        label = "add_cart_btn_bg"
                    )
                    Button(
                        onClick = { onAddToCart(selectedVariant, quantity) },
                        enabled = canAddToCart,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonBg,
                            contentColor = brandOnColor,
                            disabledContainerColor = buttonBg,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp, pressedElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("add_to_cart_button")
                    ) {
                        val ctaText = when {
                            store.vacationMode -> "Pedidos pausados por vacaciones"
                            product.outOfStock -> "Agotado por el momento"
                            variantUnavailable -> "Opción agotada"
                            else -> "Agregar al pedido · ${WhatsAppUtils.formatMoney(effectiveUnitPrice * quantity, store.currencyCode)}"
                        }
                        AnimatedContent(
                            targetState = ctaText,
                            transitionSpec = {
                                fadeIn(tween(160)) togetherWith fadeOut(tween(110))
                            },
                            label = "cta_text_anim"
                        ) { label ->
                            Text(
                                text = label,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Botón secundario de consulta por WhatsApp en vidrio esmerilado
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .glassSurface(
                                level = GlassLevel.LEVEL_1,
                                shape = RoundedCornerShape(100.dp),
                                elevation = 4.dp,
                                overrideFill = tokens.whatsAppAccent.copy(alpha = if (tokens.isDark) 0.14f else 0.08f),
                                overrideBorder = tokens.whatsAppAccent.copy(alpha = 0.34f)
                            )
                            .springClickable {
                                val msg = WhatsAppUtils.buildProductInquiryMessage(
                                    storeName = store.name,
                                    product = product,
                                    selectedVariant = selectedVariant,
                                    currencyCode = store.currencyCode
                                )
                                WhatsAppUtils.openWhatsApp(context, store.whatsappNumber, msg)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = tokens.whatsAppAccent
                            )
                            Text(
                                text = "Preguntar por este producto",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.whatsAppAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    // Mejora 4: Lista de espera para productos o variantes agotadas
                    if (product.outOfStock || variantUnavailable) {
                        WaitlistInlineCard(
                            storeName = store.name,
                            isBusy = isBusy,
                            brandColor = brandColor,
                            onSubmit = { name, wa, consent, done ->
                                onAddToWaitlist(selectedVariant, name, wa, consent, done)
                            }
                        )
                    }

                    // Mejora 3: Reseñas verificadas del producto + formulario por código
                    ProductReviewsSection(
                        avgRating = avgRating,
                        totalApprovedCount = allApprovedForProduct.size,
                        reviews = approvedReviews,
                        isBusy = isBusy,
                        brandColor = brandColor,
                        onSubmitReview = onSubmitReview,
                        onCompressPhoto = onCompressPhoto
                    )
                }
            }
        }
    }
}

@Composable
private fun WaitlistInlineCard(
    storeName: String,
    isBusy: Boolean,
    brandColor: Color,
    onSubmit: (buyerName: String, buyerWa: String, consent: Boolean, onSuccess: () -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }

    GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = VitrinaConfig.readableAccent(brandColor, LocalVitrinaGlass.current.isDark), modifier = Modifier.size(18.dp))
                    Text(
                        text = if (saved) "¡Listo! Te avisaremos al llegar" else "Avísame cuando llegue",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!saved) {
                    TextButton(onClick = { expanded = !expanded }) {
                        Text(if (expanded) "Ocultar" else "Anotarme")
                    }
                }
            }
            AnimatedVisibility(visible = expanded && !saved) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80); errorMsg = null },
                        label = { Text("Tu nombre") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(20); errorMsg = null },
                        label = { Text("Tu WhatsApp") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { consent = !consent; errorMsg = null }
                    ) {
                        Checkbox(checked = consent, onCheckedChange = { consent = it; errorMsg = null })
                        Text(
                            text = "Acepto que $storeName me escriba por WhatsApp cuando haya stock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    errorMsg?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = LocalVitrinaGlass.current.error)
                    }
                    Button(
                        onClick = {
                            when {
                                name.trim().isEmpty() -> errorMsg = "Escribe tu nombre."
                                whatsapp.filter { it.isDigit() }.length < 7 -> errorMsg = "Escribe un WhatsApp válido."
                                !consent -> errorMsg = "Marca el consentimiento para continuar."
                                else -> onSubmit(name, whatsapp, consent) {
                                    saved = true
                                    expanded = false
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brandColor,
                            contentColor = VitrinaConfig.contrastContentColor(brandColor)
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("waitlist_submit_button")
                    ) {
                        Text("Avísame cuando llegue", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductReviewsSection(
    avgRating: Double?,
    totalApprovedCount: Int,
    reviews: List<ProductReview>,
    isBusy: Boolean,
    brandColor: Color,
    onSubmitReview: (token: String, rating: Int, comment: String, photoRefs: List<String>, onSuccess: () -> Unit) -> Unit,
    onCompressPhoto: (suspend (Context, Uri) -> Result<String>)?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalVitrinaGlass.current
    var showForm by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf("") }
    var rating by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }
    val photoRefs = remember { mutableStateListOf<String>() }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 2)
    ) { uris ->
        val compressor = onCompressPhoto ?: return@rememberLauncherForActivityResult
        scope.launch {
            uris.take(2 - photoRefs.size).forEach { uri ->
                compressor(context, uri).onSuccess { ref -> photoRefs.add(ref) }
            }
        }
    }

    GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reseñas verificadas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (avgRating != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = String.format(Locale.forLanguageTag("es-419"), "%.1f · %d opinión%s", avgRating, totalApprovedCount, if (totalApprovedCount == 1) "" else "es"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "Aún sin reseñas publicadas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = { showForm = !showForm }) {
                    Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showForm) "Cerrar" else "Tengo código")
                }
            }

            reviews.forEach { review ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.glass1Fill)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(5) { idx ->
                                Icon(
                                    imageVector = if (idx < review.rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = null,
                                    tint = if (idx < review.rating) tokens.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(review.buyerName.ifBlank { "Cliente" }, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        if (review.verifiedPurchase) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = tokens.success, modifier = Modifier.size(13.dp))
                                Text("Verificada", style = MaterialTheme.typography.labelSmall, color = tokens.success)
                            }
                        }
                    }
                    if (review.comment.isNotBlank()) {
                        Text(review.comment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (review.photoRefs.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            review.photoRefs.take(2).forEach { ref ->
                                ProductPhoto(
                                    photoRef = ref,
                                    contentDescription = "Foto de reseña",
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(64.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showForm) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it.trim().take(24); errorMsg = null },
                        label = { Text("Código único de tu pedido") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Calificación:", style = MaterialTheme.typography.labelMedium)
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "$star estrellas",
                                    tint = if (star <= rating) tokens.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it.take(400); errorMsg = null },
                        label = { Text("Cuéntanos tu experiencia") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (onCompressPhoto != null && photoRefs.size < 2) {
                        OutlinedButton(
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Agregar foto (${photoRefs.size}/2)")
                        }
                    }
                    if (photoRefs.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            photoRefs.forEachIndexed { idx, ref ->
                                Box {
                                    ProductPhoto(photoRef = ref, contentDescription = "Foto seleccionada", cornerRadius = 10.dp, modifier = Modifier.size(60.dp))
                                    IconButton(
                                        onClick = { photoRefs.removeAt(idx) },
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Quitar foto", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                    errorMsg?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = tokens.error)
                    }
                    Button(
                        onClick = {
                            if (tokenInput.length < 4) {
                                errorMsg = "Ingresa el código que te envió la tienda."
                            } else {
                                onSubmitReview(tokenInput, rating, comment.trim(), photoRefs.toList()) {
                                    showForm = false
                                    tokenInput = ""
                                    comment = ""
                                    photoRefs.clear()
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brandColor,
                            contentColor = VitrinaConfig.contrastContentColor(brandColor)
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_review_button")
                    ) {
                        Text("Enviar reseña verificada", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
