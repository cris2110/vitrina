package com.example.ui.storefront

import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.data.CartItem
import com.example.data.PricingCalculator
import com.example.data.ProductCombo
import com.example.data.ProductItem
import com.example.data.ProductReview
import com.example.data.ReviewStatus
import com.example.data.ShippingZone
import com.example.data.StoreProfile
import com.example.data.StoreThemeOption
import com.example.data.WhatsAppUtils
import com.example.ui.components.AmbientBlobBackground
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.InteractiveGlassCard
import com.example.ui.components.ProductPhoto
import com.example.ui.components.springClickable
import com.example.ui.theme.LocalVitrinaGlass
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.WhatsAppGreenDark
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay
import java.util.Locale

private enum class StoreSort(val label: String) {
    NEWEST("Novedades"),
    PRICE_ASC("Menor precio"),
    PRICE_DESC("Mayor precio")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorefrontScreen(
    store: StoreProfile,
    productsState: UiState<List<ProductItem>>,
    cartItems: List<CartItem>,
    isBusy: Boolean,
    combos: List<ProductCombo> = emptyList(),
    shippingZones: List<ShippingZone> = emptyList(),
    reviews: List<ProductReview> = emptyList(),
    onAddToCart: (ProductItem, variant: String, qty: Int) -> Unit,
    onUpdateCartQty: (String, Int) -> Unit,
    onAddToWaitlist: (ProductItem, variant: String, buyerName: String, buyerWhatsapp: String, consent: Boolean, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onSubmitReview: (token: String, rating: Int, comment: String, photoRefs: List<String>, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onCompressPhoto: (suspend (Context, Uri) -> Result<String>)? = null,
    onOpenQrShare: () -> Unit = {},
    onPlaceOrder: (
        subtotalAmount: Double,
        discountApplied: Double,
        shippingZoneName: String,
        shippingFee: Double,
        total: Double,
        buyerName: String,
        buyerWhatsapp: String,
        deliveryMethod: String,
        deliveryAddress: String,
        notes: String,
        whatsappConsent: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val storeTheme = remember(store.themeId) { StoreThemeOption.fromId(store.themeId) }
    val brandColor = remember(store.brandColorHex) { VitrinaConfig.parseHexColor(store.brandColorHex) }
    val brandTextColor = remember(brandColor, storeTheme.isDark) {
        VitrinaConfig.readableAccent(brandColor, storeTheme.isDark)
    }
    val brandOnColor = remember(brandColor) {
        VitrinaConfig.contrastContentColor(brandColor)
    }
    val textPrimary = if (storeTheme.isDark) Color(0xFFFFF8F5) else Color(0xFF2A1614)
    val textSecondary = if (storeTheme.isDark) Color(0xFFE7D4CE) else Color(0xFF6B4D48)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var sortMode by remember { mutableStateOf(StoreSort.NEWEST) }
    var detailProduct by remember { mutableStateOf<ProductItem?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val hasAnyFlash = remember(products) { products.any { it.flashPrice != null && it.flashEndMs != null } }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hasAnyFlash) {
        if (hasAnyFlash) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val activeCombos = remember(combos) { combos.filter { it.active && it.requiredQty >= 2 && it.comboPrice > 0.0 } }
    val approvedReviews = remember(reviews) { reviews.filter { it.statusEnum == ReviewStatus.APPROVED } }
    val storeAvgRating = remember(approvedReviews) {
        if (approvedReviews.isEmpty()) null else approvedReviews.map { it.rating }.average()
    }

    val featured = remember(products) { products.filter { it.featured && !it.outOfStock } }
    val categories = remember(products) { listOf("Todos") + products.map { it.category }.distinct().sorted() }
    val filtered = remember(products, searchQuery, selectedCategory, sortMode, nowMs) {
        val base = products.filter { p ->
            val catOk = selectedCategory == "Todos" || p.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val qOk = q.isEmpty() || p.name.lowercase().contains(q) || p.description.lowercase().contains(q)
            catOk && qOk
        }
        when (sortMode) {
            StoreSort.NEWEST -> base
            StoreSort.PRICE_ASC -> base.sortedBy { it.effectiveBasePrice(nowMs) }
            StoreSort.PRICE_DESC -> base.sortedByDescending { it.effectiveBasePrice(nowMs) }
        }
    }

    val totalCartCount = remember(cartItems) { cartItems.sumOf { it.quantity } }
    val cartPricingPreview = remember(cartItems, products, activeCombos, nowMs) {
        PricingCalculator.calculateCartPricing(cartItems, products, activeCombos, 0.0, nowMs)
    }
    val totalCartAmount = cartPricingPreview.finalTotal
    val chunkedProducts = remember(filtered) { filtered.chunked(2) }

    val isDetailOpen = detailProduct != null
    val bgScaleState = animateFloatAsState(
        targetValue = if (isDetailOpen) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
        label = "storefront_depth_scale"
    )
    val bgCornerState = animateDpAsState(
        targetValue = if (isDetailOpen) 26.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f),
        label = "storefront_depth_corner"
    )

    AmbientBlobBackground(
        accentColor = brandColor,
        baseColor = storeTheme.previewBg,
        isDarkOverride = storeTheme.isDark
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = bgScaleState.value
                    scaleX = s
                    scaleY = s
                    val corner = bgCornerState.value
                    if (corner > 0.5.dp) {
                        shape = RoundedCornerShape(corner)
                        clip = true
                    } else {
                        clip = false
                    }
                },
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (totalCartCount > 0) 172.dp else 108.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Portada de la tienda con identidad del vendedor
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    level = GlassLevel.LEVEL_1,
                    cornerRadius = (storeTheme.cardCornerDp + 6).dp,
                    fillOverride = storeTheme.previewSurface,
                    contentPadding = 18.dp
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(brandColor, brandColor.copy(alpha = 0.72f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = store.name.trim().take(2).uppercase().ifBlank { "VT" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = brandOnColor,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = store.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tema ${storeTheme.label} · ${VitrinaConfig.displayStorePath(store.slug)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = brandTextColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (storeAvgRating != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(LocalVitrinaGlass.current.goldAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = LocalVitrinaGlass.current.goldAccent, modifier = Modifier.size(14.dp))
                                Text(
                                    text = String.format(Locale.forLanguageTag("es-419"), "%.1f · %d reseña%s", storeAvgRating, approvedReviews.size, if (approvedReviews.size == 1) "" else "s"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (store.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = store.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    WhatsAppUtils.openWhatsApp(
                                        context,
                                        store.whatsappNumber,
                                        "¡Hola ${store.name}! Vi tu catálogo en ${VitrinaConfig.APP_NAME} y quiero hacer una consulta."
                                    )
                                },
                                shape = RoundedCornerShape(100.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreenDark, contentColor = Color.White),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WhatsApp", maxLines = 1)
                            }
                            if (store.instagramHandle.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { WhatsAppUtils.openInstagram(context, store.instagramHandle) },
                                    shape = RoundedCornerShape(100.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.AlternateEmail, contentDescription = null, modifier = Modifier.size(16.dp), tint = textPrimary)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        store.instagramHandle.take(16),
                                        color = textPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenQrShare,
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("storefront_qr_button")
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp), tint = textPrimary)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("QR", color = textPrimary, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Aviso modo vacaciones
            if (store.vacationMode) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        fillOverride = LocalVitrinaGlass.current.warning.copy(alpha = 0.22f),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.PauseCircleOutline,
                                contentDescription = null,
                                tint = LocalVitrinaGlass.current.warning
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Tienda de vacaciones: puedes ver el catálogo, los pedidos están pausados temporalmente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = textPrimary
                            )
                        }
                    }
                }
            }

            // Información de la tienda (horarios, métodos de pago y políticas)
            if (store.businessHours.isNotBlank() || store.paymentInfo.isNotBlank() || store.policies.isNotBlank()) {
                item {
                    StoreInfoAccordionCard(
                        businessHours = store.businessHours,
                        paymentInfo = store.paymentInfo,
                        policies = store.policies,
                        storeTheme = storeTheme,
                        brandColor = brandColor,
                        brandTextColor = brandTextColor,
                        cardSurface = storeTheme.previewSurface,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        cornerRadius = (storeTheme.cardCornerDp + 2).dp
                    )
                }
            }

            // Tira de combos activos
            if (activeCombos.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeCombos, key = { "combo_${it.id}" }) { combo ->
                            GlassCard(
                                fillOverride = brandColor.copy(alpha = 0.14f),
                                cornerRadius = 18.dp,
                                contentPadding = 12.dp
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = brandTextColor, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text(combo.name, style = MaterialTheme.typography.labelLarge, color = textPrimary, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${combo.requiredQty} × ${WhatsAppUtils.formatMoney(combo.comboPrice, store.currencyCode)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = brandTextColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Destacados
            if (featured.isNotEmpty()) {
                item {
                    Text(
                        text = "Destacados",
                        style = MaterialTheme.typography.titleLarge,
                        color = textPrimary
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(featured, key = { "feat_${it.id}" }) { item ->
                            val featPrice = item.effectiveBasePrice(nowMs)
                            val featSecondary = if (store.secondaryCurrencyCode.isNotBlank() && store.exchangeRate > 0.0) {
                                PricingCalculator.convertToSecondary(featPrice, store.exchangeRate)
                            } else null
                            val isFeatFlash = item.isFlashActive(nowMs)
                            InteractiveGlassCard(
                                onClick = { detailProduct = item },
                                modifier = Modifier.width(168.dp),
                                fillOverride = storeTheme.previewSurface,
                                accentGlow = if (isFeatFlash) LocalVitrinaGlass.current.error else brandColor,
                                restingElevation = 11.dp,
                                pressedElevation = 24.dp,
                                cornerRadius = (storeTheme.cardCornerDp + 2).dp,
                                contentPadding = 8.dp
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 4.2f)
                                            .clip(RoundedCornerShape((storeTheme.cardCornerDp - 4).coerceAtLeast(12).dp))
                                            .border(
                                                0.9.dp,
                                                Color.White.copy(alpha = if (storeTheme.isDark) 0.22f else 0.72f),
                                                RoundedCornerShape((storeTheme.cardCornerDp - 4).coerceAtLeast(12).dp)
                                            )
                                    ) {
                                        ProductPhoto(
                                            photoRef = item.primaryPhoto,
                                            contentDescription = item.name,
                                            cornerRadius = (storeTheme.cardCornerDp - 4).coerceAtLeast(12).dp,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .height(28.dp)
                                                .background(
                                                    Brush.verticalGradient(listOf(Color.Transparent, Color(0x661A0E0C)))
                                                )
                                        )
                                        if (isFeatFlash || item.hasDiscount) {
                                            val featBadgeBg = LocalVitrinaGlass.current.error.copy(alpha = 0.94f)
                                            GlassBadge(
                                                text = if (isFeatFlash) "Flash" else "Oferta",
                                                backgroundColor = featBadgeBg,
                                                contentColor = VitrinaConfig.contrastContentColor(featBadgeBg),
                                                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(7.dp))
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = WhatsAppUtils.formatMoney(featPrice, store.currencyCode),
                                        style = PriceTextStyle,
                                        color = if (isFeatFlash) (if (storeTheme.isDark) Color(0xFFFF8EA1) else Color(0xFFE11D48)) else brandTextColor
                                    )
                                    if (featSecondary != null) {
                                        Text(
                                            text = "aprox. ${WhatsAppUtils.formatMoney(featSecondary, store.secondaryCurrencyCode)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Buscador y orden
            if (products.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Buscar producto…", color = textSecondary) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = textSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(100.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                cursorColor = brandTextColor,
                                focusedBorderColor = brandTextColor,
                                unfocusedBorderColor = if (storeTheme.isDark) Color(0x3DFFFFFF) else Color(0xFFE3C8C0),
                                focusedContainerColor = storeTheme.previewSurface,
                                unfocusedContainerColor = storeTheme.previewSurface,
                                focusedPlaceholderColor = textSecondary,
                                unfocusedPlaceholderColor = textSecondary,
                                focusedLeadingIconColor = brandTextColor,
                                unfocusedLeadingIconColor = textSecondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .height(52.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(storeTheme.previewSurface)
                                .border(1.dp, if (storeTheme.isDark) Color(0x38FFFFFF) else Color(0xFFE3C8C0), RoundedCornerShape(100.dp))
                                .springClickable {
                                    val all = StoreSort.entries
                                    sortMode = all[(all.indexOf(sortMode) + 1) % all.size]
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Sort, contentDescription = "Cambiar orden", tint = textPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(sortMode.label, style = MaterialTheme.typography.labelSmall, color = textPrimary)
                            }
                        }
                    }
                }
                if (categories.size > 2) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val selected = cat == selectedCategory
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(if (selected) brandColor else storeTheme.previewSurface)
                                        .border(
                                            1.dp,
                                            if (selected) brandColor else (if (storeTheme.isDark) Color(0x38FFFFFF) else Color(0xFFE3C8C0)),
                                            RoundedCornerShape(100.dp)
                                        )
                                        .springClickable { selectedCategory = cat }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) brandOnColor else textPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Rejilla estilo Instagram (2 columnas)
            if (products.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        fillOverride = storeTheme.previewSurface,
                        cornerRadius = 24.dp,
                        contentPadding = 24.dp
                    ) {
                        Text(
                            text = "Agrega productos en la pestaña Catálogo para ver tu tienda pública aquí.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                items(chunkedProducts, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { product ->
                            StorefrontGridCard(
                                product = product,
                                currencyCode = store.currencyCode,
                                secondaryCurrencyCode = store.secondaryCurrencyCode,
                                exchangeRate = store.exchangeRate,
                                nowMs = nowMs,
                                brandColor = brandColor,
                                brandTextColor = brandTextColor,
                                isDarkStore = storeTheme.isDark,
                                cardSurface = storeTheme.previewSurface,
                                textPrimary = textPrimary,
                                textSecondary = textSecondary,
                                cornerDp = storeTheme.cardCornerDp,
                                onClick = { detailProduct = product },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Pie Plan Gratis
            if (store.plan == "free") {
                item {
                    Text(
                        text = "Hecho con ${VitrinaConfig.APP_NAME} — crea tu catálogo gratis",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    )
                }
            }
        }

        // Barra flotante del carrito
        AnimatedVisibility(
            visible = totalCartCount > 0 && !isDetailOpen,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = 92.dp)
        ) {
            Button(
                onClick = { showCartSheet = true },
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOnColor),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("open_cart_button")
            ) {
                Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ver pedido ($totalCartCount)",
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = WhatsAppUtils.formatMoney(totalCartAmount, store.currencyCode),
                    style = PriceTextStyle.copy(color = brandOnColor)
                )
            }
        }
    }

    AnimatedProductDetailOverlay(
        store = store,
        product = detailProduct,
        brandColor = brandColor,
        nowMs = nowMs,
        reviews = reviews,
        isBusy = isBusy,
        onDismiss = { detailProduct = null },
        onAddToCart = { item, variant, qty ->
            onAddToCart(item, variant, qty)
            detailProduct = null
        },
        onAddToWaitlist = onAddToWaitlist,
        onSubmitReview = onSubmitReview,
        onCompressPhoto = onCompressPhoto
    )

    if (showCartSheet) {
        CartCheckoutSheet(
            store = store,
            products = products,
            combos = activeCombos,
            shippingZones = shippingZones.filter { it.active },
            cartItems = cartItems,
            nowMs = nowMs,
            brandColor = brandColor,
            isBusy = isBusy,
            onUpdateQty = onUpdateCartQty,
            onDismiss = { showCartSheet = false },
            onPlaceOrder = { subtotal, discount, zoneName, fee, total, name, phone, delivery, address, notes, consent ->
                onPlaceOrder(subtotal, discount, zoneName, fee, total, name, phone, delivery, address, notes, consent)
                showCartSheet = false
            }
        )
    }
}

@Composable
private fun StoreInfoAccordionCard(
    businessHours: String,
    paymentInfo: String,
    policies: String,
    storeTheme: StoreThemeOption,
    brandColor: Color,
    brandTextColor: Color,
    cardSurface: Color,
    textPrimary: Color,
    textSecondary: Color,
    cornerRadius: androidx.compose.ui.unit.Dp
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "store_info_chevron"
    )
    val summaryParts = remember(businessHours, paymentInfo, policies) {
        buildList {
            if (businessHours.isNotBlank()) add("Horarios")
            if (paymentInfo.isNotBlank()) add("Pagos")
            if (policies.isNotBlank()) add("Políticas")
        }.joinToString(" · ")
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        fillOverride = cardSurface,
        accentGlow = brandColor,
        elevationOverride = 10.dp,
        cornerRadius = cornerRadius,
        contentPadding = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(cornerRadius))
                    .clickable { expanded = !expanded }
                    .testTag("store_info_toggle")
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Información de la tienda",
                        style = MaterialTheme.typography.titleSmall,
                        color = textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = summaryParts,
                        style = MaterialTheme.typography.labelSmall,
                        color = brandTextColor
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Ocultar información" else "Ver información",
                    tint = textPrimary,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = if (storeTheme.isDark) Color(0x38FFFFFF) else Color(0xFFE3C8C0))
                    if (businessHours.isNotBlank()) {
                        StoreInfoDetailRow(
                            icon = Icons.Rounded.Schedule,
                            label = "Horarios de atención",
                            value = businessHours,
                            brandColor = brandTextColor,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary
                        )
                    }
                    if (paymentInfo.isNotBlank()) {
                        StoreInfoDetailRow(
                            icon = Icons.Rounded.Payments,
                            label = "Métodos de pago",
                            value = paymentInfo,
                            brandColor = brandTextColor,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary
                        )
                    }
                    if (policies.isNotBlank()) {
                        StoreInfoDetailRow(
                            icon = Icons.Rounded.Policy,
                            label = "Cambios y políticas",
                            value = policies,
                            brandColor = brandTextColor,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreInfoDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    brandColor: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(brandColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = brandColor, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = textPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = textSecondary
            )
        }
    }
}

@Composable
private fun StorefrontGridCard(
    product: ProductItem,
    currencyCode: String,
    secondaryCurrencyCode: String,
    exchangeRate: Double,
    nowMs: Long,
    brandColor: Color,
    brandTextColor: Color,
    isDarkStore: Boolean,
    cardSurface: Color,
    textPrimary: Color,
    textSecondary: Color,
    cornerDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFlash = product.isFlashActive(nowMs)
    val displayPrice = product.effectiveBasePrice(nowMs)
    val secondaryPrice = if (secondaryCurrencyCode.isNotBlank() && exchangeRate > 0.0) {
        PricingCalculator.convertToSecondary(displayPrice, exchangeRate)
    } else null
    val discountPct = remember(product.price, product.compareAtPrice, product.flashPrice, isFlash) {
        when {
            isFlash && product.price > 0.0 ->
                (((product.price - (product.flashPrice ?: product.price)) / product.price) * 100).toInt().takeIf { it > 0 }
            product.hasDiscount && (product.compareAtPrice ?: 0.0) > 0.0 ->
                ((((product.compareAtPrice ?: 0.0) - product.price) / (product.compareAtPrice ?: 1.0)) * 100).toInt().takeIf { it > 0 }
            else -> null
        }
    }
    val photoCorner = (cornerDp - 4).coerceAtLeast(12).dp
    val accentGlow = when {
        isFlash -> LocalVitrinaGlass.current.error
        product.featured -> brandColor
        else -> null
    }

    InteractiveGlassCard(
        onClick = onClick,
        modifier = modifier,
        fillOverride = cardSurface,
        accentGlow = accentGlow,
        restingElevation = if (accentGlow != null) 12.dp else 9.dp,
        pressedElevation = if (accentGlow != null) 25.dp else 22.dp,
        cornerRadius = (cornerDp + 2).dp,
        contentPadding = 8.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f)
                    .clip(RoundedCornerShape(photoCorner))
                    .border(
                        width = 0.9.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.78f),
                                Color.White.copy(alpha = 0.18f)
                            )
                        ),
                        shape = RoundedCornerShape(photoCorner)
                    )
            ) {
                ProductPhoto(
                    photoRef = product.primaryPhoto,
                    contentDescription = product.name,
                    cornerRadius = photoCorner,
                    modifier = Modifier.fillMaxSize()
                )
                // Gradiente inferior suave para que el contador de fotos se lea con nitidez
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0x661A0E0C))
                            )
                        )
                )
                val badgeText = when {
                    product.outOfStock -> "Agotado"
                    isFlash -> "Flash ${PricingCalculator.formatCountdown(product.flashEndMs ?: nowMs, nowMs)}"
                    product.hasDiscount -> if (discountPct != null) "-$discountPct%" else "Oferta"
                    product.parsedWholesaleTiers.isNotEmpty() -> "Mayoreo"
                    product.tags.isNotEmpty() -> product.tags.first()
                    else -> null
                }
                if (badgeText != null) {
                    val badgeBg = when {
                        product.outOfStock -> Color(0xD9241615)
                        isFlash || product.hasDiscount -> LocalVitrinaGlass.current.error.copy(alpha = 0.94f)
                        else -> brandColor.copy(alpha = 0.94f)
                    }
                    GlassBadge(
                        text = badgeText,
                        backgroundColor = badgeBg,
                        contentColor = VitrinaConfig.contrastContentColor(badgeBg),
                        borderColor = Color.White.copy(alpha = 0.44f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    )
                }
                if (product.photoRefs.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(Color(0xB81A0E0C))
                            .border(0.8.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(100.dp))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Collections,
                            contentDescription = "${product.photoRefs.size} fotos",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = product.photoRefs.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = WhatsAppUtils.formatMoney(displayPrice, currencyCode),
                    style = PriceTextStyle,
                    color = if (isFlash) (if (isDarkStore) Color(0xFFFF8EA1) else Color(0xFFE11D48)) else brandTextColor
                )
                if (isFlash || product.hasDiscount) {
                    val oldVal = if (isFlash) product.price else (product.compareAtPrice ?: 0.0)
                    Text(
                        text = WhatsAppUtils.formatMoney(oldVal, currencyCode),
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
            }
            if (secondaryPrice != null) {
                Text(
                    text = "aprox. ${WhatsAppUtils.formatMoney(secondaryPrice, secondaryCurrencyCode)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = textSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CartCheckoutSheet(
    store: StoreProfile,
    products: List<ProductItem>,
    combos: List<ProductCombo>,
    shippingZones: List<ShippingZone>,
    cartItems: List<CartItem>,
    nowMs: Long,
    brandColor: Color,
    isBusy: Boolean,
    onUpdateQty: (String, Int) -> Unit,
    onDismiss: () -> Unit,
    onPlaceOrder: (
        subtotalAmount: Double,
        discountApplied: Double,
        shippingZoneName: String,
        shippingFee: Double,
        total: Double,
        buyerName: String,
        buyerWhatsapp: String,
        deliveryMethod: String,
        deliveryAddress: String,
        notes: String,
        whatsappConsent: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val options = store.deliveryOptions.ifEmpty { VitrinaConfig.defaultDeliveryOptions }
    var buyerName by remember { mutableStateOf("") }
    var buyerWhatsapp by remember { mutableStateOf("") }
    var deliveryMethod by remember { mutableStateOf(options.first()) }
    var selectedZone by remember(shippingZones) { mutableStateOf<ShippingZone?>(shippingZones.firstOrNull()) }
    var deliveryAddress by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val needsShipping = deliveryMethod.contains("envío", ignoreCase = true) || deliveryMethod.contains("domicilio", ignoreCase = true)
    val effectiveShippingFee = when {
        !needsShipping -> 0.0
        selectedZone != null -> selectedZone?.fee ?: 0.0
        else -> store.deliveryFee
    }
    val pricing = remember(cartItems, products, combos, effectiveShippingFee, nowMs) {
        PricingCalculator.calculateCartPricing(cartItems, products, combos, effectiveShippingFee, nowMs)
    }
    val secondaryTotal = if (store.secondaryCurrencyCode.isNotBlank() && store.exchangeRate > 0.0) {
        PricingCalculator.convertToSecondary(pricing.finalTotal, store.exchangeRate)
    } else null

    val sheetTokens = LocalVitrinaGlass.current
    val sheetBrandText = remember(brandColor, sheetTokens.isDark) {
        VitrinaConfig.readableAccent(brandColor, sheetTokens.isDark)
    }
    val sheetBrandOn = remember(brandColor) {
        VitrinaConfig.contrastContentColor(brandColor)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetTokens.glass3Fill,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Tu pedido", style = MaterialTheme.typography.headlineMedium)

            cartItems.forEach { item ->
                val liveUnitPrice = products.firstOrNull { it.id == item.productId }
                    ?.resolveUnitPrice(item.variant, nowMs)
                    ?: item.unitPrice
                val liveLineSubtotal = liveUnitPrice * item.quantity
                GlassCard(cornerRadius = 18.dp, contentPadding = 10.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProductPhoto(
                            photoRef = item.photoRef,
                            contentDescription = item.name,
                            cornerRadius = 12.dp,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (item.variant.isNotBlank()) {
                                Text(item.variant, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                WhatsAppUtils.formatMoney(liveLineSubtotal, store.currencyCode),
                                style = PriceTextStyle,
                                color = sheetBrandText
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onUpdateQty(item.key, -1) }) {
                                Icon(
                                    if (item.quantity == 1) Icons.Rounded.DeleteOutline else Icons.Rounded.Remove,
                                    contentDescription = "Quitar uno",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text("${item.quantity}", style = MaterialTheme.typography.titleSmall)
                            IconButton(onClick = { onUpdateQty(item.key, 1) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Sumar uno", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(WhatsAppUtils.formatMoney(pricing.rawSubtotal, store.currencyCode), style = MaterialTheme.typography.bodyMedium)
                }
                if (pricing.totalDiscount > 0.0) {
                    val discLabel = if (!pricing.appliedComboName.isNullOrBlank()) {
                        "Combo ${pricing.appliedComboName}"
                    } else {
                        "Descuento por mayor"
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(discLabel, style = MaterialTheme.typography.bodyMedium, color = LocalVitrinaGlass.current.success)
                        Text(
                            "-${WhatsAppUtils.formatMoney(pricing.totalDiscount, store.currencyCode)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalVitrinaGlass.current.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (pricing.shippingFee > 0.0) {
                    val zName = selectedZone?.name?.let { " ($it)" }.orEmpty()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Envío$zName", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(WhatsAppUtils.formatMoney(pricing.shippingFee, store.currencyCode), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Total", style = MaterialTheme.typography.titleLarge)
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            WhatsAppUtils.formatMoney(pricing.finalTotal, store.currencyCode),
                            style = PriceTextStyle.copy(fontSize = MaterialTheme.typography.headlineSmall.fontSize),
                            color = sheetBrandText
                        )
                        if (secondaryTotal != null) {
                            Text(
                                "aprox. ${WhatsAppUtils.formatMoney(secondaryTotal, store.secondaryCurrencyCode)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = buyerName,
                onValueChange = {
                    buyerName = it.take(80)
                    errorMsg = null
                },
                label = { Text("Tu nombre") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("checkout_buyer_name_input")
            )
            OutlinedTextField(
                value = buyerWhatsapp,
                onValueChange = { buyerWhatsapp = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(20) },
                label = { Text("Tu WhatsApp (opcional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Método de entrega", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { method ->
                    val selected = deliveryMethod == method
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (selected) brandColor else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { deliveryMethod = method }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = method,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) sheetBrandOn else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (needsShipping) {
                if (shippingZones.isNotEmpty()) {
                    Text("Zona de envío", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        shippingZones.forEach { zone ->
                            val isSelected = selectedZone?.id == zone.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (isSelected) brandColor else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { selectedZone = zone }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "${zone.name} · ${WhatsAppUtils.formatMoney(zone.fee, store.currencyCode)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) sheetBrandOn else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = deliveryAddress,
                    onValueChange = { deliveryAddress = it.take(240) },
                    label = { Text("Dirección de entrega") },
                    singleLine = false,
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(400) },
                label = { Text("Notas para el vendedor (opcional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        consent = !consent
                        errorMsg = null
                    }
                    .padding(vertical = 4.dp)
            ) {
                Checkbox(checked = consent, onCheckedChange = {
                    consent = it
                    errorMsg = null
                })
                Text(
                    text = "Acepto que ${store.name} me contacte por WhatsApp para coordinar este pedido.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (store.paymentInfo.isNotBlank()) {
                Text(
                    text = "Pagos: ${store.paymentInfo}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalVitrinaGlass.current.error
                )
            }

            Button(
                onClick = {
                    when {
                        buyerName.trim().isEmpty() -> errorMsg = "Escribe tu nombre para enviar el pedido."
                        !consent -> errorMsg = "Marca la casilla de consentimiento para continuar."
                        store.vacationMode -> errorMsg = "Esta tienda está pausada temporalmente."
                        else -> onPlaceOrder(
                            pricing.rawSubtotal,
                            pricing.totalDiscount,
                            if (needsShipping) selectedZone?.name.orEmpty() else "",
                            pricing.shippingFee,
                            pricing.finalTotal,
                            buyerName,
                            buyerWhatsapp,
                            deliveryMethod,
                            deliveryAddress,
                            notes,
                            consent
                        )
                    }
                },
                enabled = !isBusy && cartItems.isNotEmpty() && !store.vacationMode,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreenDark, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("checkout_submit_whatsapp_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pedir por WhatsApp", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
