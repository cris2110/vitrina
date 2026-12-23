package com.example.ui.products

import android.content.Context
import android.net.Uri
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.data.ProductItem
import com.example.data.StoreProfile
import com.example.data.WhatsAppUtils
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.InteractiveGlassCard
import com.example.ui.components.ProductPhoto
import com.example.ui.components.ShimmerBox
import com.example.ui.components.glassSurface
import com.example.ui.components.springClickable
import com.example.ui.theme.LocalVitrinaGlass
import com.example.ui.theme.PriceTextStyle
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

private enum class ProductStatusFilter(val label: String) {
    ALL("Todos"),
    ACTIVE("Activos"),
    OUT_OF_STOCK("Agotados"),
    FEATURED("Destacados"),
    ON_SALE("Con oferta")
}

private enum class ProductSortMode(val label: String) {
    MANUAL("Manual"),
    NEWEST("Novedades"),
    PRICE_ASC("Menor precio"),
    PRICE_DESC("Mayor precio")
}

@Composable
fun ProductsScreen(
    store: StoreProfile,
    productsState: UiState<List<ProductItem>>,
    isBusy: Boolean,
    onSaveProduct: (ProductItem, onSuccess: () -> Unit) -> Unit,
    onDeleteProduct: (String, onSuccess: () -> Unit) -> Unit,
    onDuplicateProduct: (ProductItem) -> Unit,
    onToggleStock: (ProductItem) -> Unit,
    onReorderProduct: (String, Boolean) -> Unit,
    onSeedSampleCatalog: () -> Unit,
    onCompressPhoto: suspend (Context, Uri) -> Result<String>,
    onOpenStorefront: () -> Unit,
    onOpenInstagramImport: () -> Unit = {},
    onOpenPromosFlash: () -> Unit = {},
    onOpenQrShare: () -> Unit = {}
) {
    val tokens = LocalVitrinaGlass.current
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 28 }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var statusFilter by remember { mutableStateOf(ProductStatusFilter.ALL) }
    var sortMode by remember { mutableStateOf(ProductSortMode.MANUAL) }
    var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var pendingDeleteProduct by remember { mutableStateOf<ProductItem?>(null) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val isFreePlan = store.plan == "free"
    val limitReached = isFreePlan && products.size >= VitrinaConfig.FREE_MAX_PRODUCTS
    val brandColor = remember(store.brandColorHex) { VitrinaConfig.parseHexColor(store.brandColorHex) }

    val categories = remember(products) {
        listOf("Todos") + products.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val activeCount = remember(products) { products.count { !it.outOfStock } }
    val outOfStockCount = remember(products) { products.count { it.outOfStock } }
    val featuredCount = remember(products) { products.count { it.featured } }

    val canManualReorder = sortMode == ProductSortMode.MANUAL &&
        searchQuery.isBlank() &&
        selectedCategory == "Todos" &&
        statusFilter == ProductStatusFilter.ALL

    val filteredProducts = remember(products, searchQuery, selectedCategory, statusFilter, sortMode) {
        val q = searchQuery.trim().lowercase()
        val filtered = products.filter { item ->
            val matchesCat = selectedCategory == "Todos" || item.category == selectedCategory
            val matchesStatus = when (statusFilter) {
                ProductStatusFilter.ALL -> true
                ProductStatusFilter.ACTIVE -> !item.outOfStock
                ProductStatusFilter.OUT_OF_STOCK -> item.outOfStock
                ProductStatusFilter.FEATURED -> item.featured
                ProductStatusFilter.ON_SALE -> item.hasDiscount || item.isFlashActive()
            }
            val matchesSearch = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.parsedVariants.any { it.name.lowercase().contains(q) }
            matchesCat && matchesStatus && matchesSearch
        }
        when (sortMode) {
            ProductSortMode.MANUAL -> filtered
            ProductSortMode.NEWEST -> filtered.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            ProductSortMode.PRICE_ASC -> filtered.sortedBy { it.price }
            ProductSortMode.PRICE_DESC -> filtered.sortedByDescending { it.price }
        }
    }

    // Cabecera estilo iOS sin relayout: solo interpola GPU alpha/scale al hacer scroll
    val headerGlassAlphaState = animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "header_glass_alpha"
    )
    val titleScaleState = animateFloatAsState(
        targetValue = if (isScrolled) 0.78f else 1f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
        label = "header_title_scale"
    )
    val listDepthScaleState = animateFloatAsState(
        targetValue = if (showEditor) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f),
        label = "products_depth_scale"
    )
    val listDepthAlphaState = animateFloatAsState(
        targetValue = if (showEditor) 0.88f else 1f,
        animationSpec = tween(200),
        label = "products_depth_alpha"
    )
    val seenProductIds = remember { mutableSetOf<String>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val s = listDepthScaleState.value
                scaleX = s
                scaleY = s
                alpha = listDepthAlphaState.value
            }
    ) {
        // Cabecera superior de vidrio esmerilado con crossfade en GPU (cero relayout al scroll)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = headerGlassAlphaState.value }
                    .glassSurface(
                        level = GlassLevel.LEVEL_2,
                        shape = RoundedCornerShape(28.dp),
                        elevation = 12.dp
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tu catálogo",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            val s = titleScaleState.value
                            scaleX = s
                            scaleY = s
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                    )
                    AnimatedVisibility(
                        visible = !isScrolled,
                        enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                        exit = fadeOut(tween(130)) + slideOutVertically { -it / 2 }
                    ) {
                        Text(
                            text = store.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onOpenQrShare,
                        modifier = Modifier
                            .size(48.dp)
                            .glassSurface(
                                level = GlassLevel.LEVEL_2,
                                shape = CircleShape,
                                elevation = 4.dp
                            )
                            .testTag("products_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "Código QR del catálogo",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Button(
                        onClick = {
                            editingProduct = ProductItem(category = VitrinaConfig.defaultCategories.first())
                            showEditor = true
                        },
                        enabled = !limitReached && !isBusy,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp, pressedElevation = 2.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_product_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nuevo", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "plan_summary") {
                PlanSummaryGlassCard(
                    isFreePlan = isFreePlan,
                    limitReached = limitReached,
                    totalProducts = products.size,
                    activeCount = activeCount,
                    outOfStockCount = outOfStockCount,
                    featuredCount = featuredCount
                )
            }

            item(key = "growth_quick_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .glassSurface(
                                level = GlassLevel.LEVEL_1,
                                shape = RoundedCornerShape(100.dp),
                                elevation = 5.dp
                            )
                            .springClickable(onClick = onOpenInstagramImport)
                            .testTag("open_ig_import_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✦ Importar IG (IA)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .glassSurface(
                                level = GlassLevel.LEVEL_1,
                                shape = RoundedCornerShape(100.dp),
                                elevation = 5.dp
                            )
                            .springClickable(onClick = onOpenPromosFlash)
                            .testTag("open_promos_flash_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "⚡ Promos / Flash",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (products.isNotEmpty()) {
                item(key = "search_and_sort") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FrostedSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Buscar producto o variante…",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("products_search_input")
                        )

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(50.dp)
                                .glassSurface(
                                    level = GlassLevel.LEVEL_1,
                                    shape = RoundedCornerShape(100.dp),
                                    elevation = 6.dp
                                )
                                .springClickable {
                                    val entries = ProductSortMode.entries
                                    sortMode = entries[(sortMode.ordinal + 1) % entries.size]
                                }
                                .padding(horizontal = 14.dp)
                                .testTag("products_sort_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "Cambiar orden",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                AnimatedContent(
                                    targetState = sortMode.label,
                                    transitionSpec = {
                                        (fadeIn(tween(180)) + slideInVertically { it / 3 }) togetherWith
                                            (fadeOut(tween(120)) + slideOutVertically { -it / 3 })
                                    },
                                    label = "sort_label_anim"
                                ) { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "status_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProductStatusFilter.entries.forEach { filter ->
                            FilterChipPill(
                                label = filter.label,
                                selected = filter == statusFilter,
                                selectedColor = MaterialTheme.colorScheme.primary,
                                onClick = { statusFilter = filter }
                            )
                        }
                    }
                }

                if (categories.size > 2) {
                    item(key = "category_filters") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                FilterChipPill(
                                    label = cat,
                                    selected = cat == selectedCategory,
                                    selectedColor = brandColor,
                                    onClick = { selectedCategory = cat }
                                )
                            }
                        }
                    }
                }
            }

            when (productsState) {
                is UiState.Loading -> {
                    items(3, key = { "skeleton_$it" }) {
                        ProductSkeletonCard()
                    }
                }
                is UiState.Error -> {
                    item(key = "error_card") {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem(),
                            cornerRadius = 26.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No pudimos cargar tu catálogo",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.error
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = productsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    if (products.isEmpty()) {
                        item(key = "empty_catalog") {
                            EmptyCatalogCard(
                                isBusy = isBusy,
                                onAddProduct = {
                                    editingProduct = ProductItem(category = VitrinaConfig.defaultCategories.first())
                                    showEditor = true
                                },
                                onSeedSampleCatalog = onSeedSampleCatalog,
                                modifier = Modifier.animateItem()
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = filteredProducts,
                            key = { _, item -> item.id }
                        ) { index, product ->
                            SellerProductRow(
                                product = product,
                                currencyCode = store.currencyCode,
                                animationIndex = index,
                                shouldAnimateEntrance = seenProductIds.add(product.id),
                                canDuplicate = !limitReached && !isBusy,
                                canMoveUp = canManualReorder && !isBusy && index > 0,
                                canMoveDown = canManualReorder && !isBusy && index < filteredProducts.lastIndex,
                                onMoveUp = { onReorderProduct(product.id, true) },
                                onMoveDown = { onReorderProduct(product.id, false) },
                                onToggleStock = { onToggleStock(product) },
                                onEdit = {
                                    editingProduct = product
                                    showEditor = true
                                },
                                onDuplicate = { onDuplicateProduct(product) },
                                onDeleteRequest = { pendingDeleteProduct = product },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                    placementSpec = spring(
                                        dampingRatio = 0.82f,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    fadeOutSpec = tween(durationMillis = 180)
                                )
                            )
                        }
                        if (filteredProducts.isEmpty()) {
                            item(key = "no_filter_matches") {
                                GlassCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    level = GlassLevel.LEVEL_1,
                                    cornerRadius = 24.dp,
                                    contentPadding = 22.dp
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Sin resultados",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "No encontramos productos con esos filtros.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        TextButton(
                                            onClick = {
                                                searchQuery = ""
                                                selectedCategory = "Todos"
                                                statusFilter = ProductStatusFilter.ALL
                                            }
                                        ) {
                                            Text("Limpiar filtros", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            item(key = "preview_storefront_cta") {
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .glassSurface(
                                            level = GlassLevel.LEVEL_1,
                                            shape = RoundedCornerShape(100.dp),
                                            elevation = 6.dp
                                        )
                                        .springClickable(onClick = onOpenStorefront)
                                        .animateItem(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Ver cómo luce mi tienda pública",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor && editingProduct != null) {
        ProductEditorSheet(
            initialProduct = editingProduct!!,
            currencyCode = store.currencyCode,
            isBusy = isBusy,
            onCompressPhoto = onCompressPhoto,
            onDismiss = {
                showEditor = false
                editingProduct = null
            },
            onSave = { updated ->
                onSaveProduct(updated) {
                    showEditor = false
                    editingProduct = null
                }
            },
            onDelete = if (editingProduct!!.id.isNotBlank()) {
                {
                    val id = editingProduct!!.id
                    onDeleteProduct(id) {
                        showEditor = false
                        editingProduct = null
                    }
                }
            } else null
        )
    }

    pendingDeleteProduct?.let { productToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            containerColor = tokens.glass3Fill,
            title = { Text("Eliminar producto") },
            text = { Text("¿Seguro que quieres eliminar \"${productToDelete.name}\"? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = productToDelete.id
                        pendingDeleteProduct = null
                        onDeleteProduct(id) {}
                    }
                ) {
                    Text("Eliminar", color = tokens.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProduct = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PlanSummaryGlassCard(
    isFreePlan: Boolean,
    limitReached: Boolean,
    totalProducts: Int,
    activeCount: Int,
    outOfStockCount: Int,
    featuredCount: Int
) {
    val tokens = LocalVitrinaGlass.current
    val targetRatio = (totalProducts.toFloat() / VitrinaConfig.FREE_MAX_PRODUCTS.toFloat()).coerceIn(0f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "plan_ratio"
    )
    val barColor by animateColorAsState(
        targetValue = if (limitReached) tokens.warning else MaterialTheme.colorScheme.primary,
        animationSpec = tween(260),
        label = "plan_bar_color"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        level = GlassLevel.LEVEL_1,
        cornerRadius = 24.dp,
        contentPadding = 14.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassBadge(
                    text = if (isFreePlan) "Plan Gratis" else "Plan Pro",
                    backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.isDark) 0.24f else 0.14f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
                AnimatedContent(
                    targetState = if (isFreePlan) {
                        "$totalProducts / ${VitrinaConfig.FREE_MAX_PRODUCTS} productos"
                    } else {
                        "$totalProducts productos"
                    },
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    },
                    label = "plan_count_anim"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (isFreePlan) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedRatio)
                            .height(8.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(barColor, tokens.goldAccent)
                                )
                            )
                    )
                }
                Text(
                    text = if (limitReached) {
                        "Llegaste al límite de ${VitrinaConfig.FREE_MAX_PRODUCTS} productos del Plan Gratis. Elimina o edita alguno para continuar."
                    } else {
                        "Hasta ${VitrinaConfig.MAX_PHOTOS_PER_PRODUCT} fotos y ${VitrinaConfig.MAX_VARIANTS_PER_PRODUCT} variantes por producto en Plan Gratis."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (totalProducts > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniPill("Activos", activeCount, tokens.success, Modifier.weight(1f))
                    StatMiniPill("Agotados", outOfStockCount, tokens.error, Modifier.weight(1f))
                    StatMiniPill("Destacados", featuredCount, tokens.goldAccent, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVitrinaGlass.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (tokens.isDark) 0.42f else 0.56f))
            .border(1.dp, tokens.glassBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.8f))
            },
            label = "stat_value_$label"
        ) { num ->
            Text(
                text = num.toString(),
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FrostedSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVitrinaGlass.current
    Row(
        modifier = modifier
            .height(50.dp)
            .glassSurface(
                level = GlassLevel.LEVEL_1,
                shape = RoundedCornerShape(100.dp),
                elevation = 6.dp
            )
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        AnimatedVisibility(
            visible = value.isNotEmpty(),
            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.75f),
            exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.75f)
        ) {
            IconButton(onClick = { onValueChange("") }) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Limpiar búsqueda",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit
) {
    val tokens = LocalVitrinaGlass.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedColor else tokens.glass1Fill,
        animationSpec = tween(220),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) selectedColor else tokens.glassBorder,
        animationSpec = tween(220),
        label = "chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) VitrinaConfig.contrastContentColor(selectedColor) else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(200),
        label = "chip_text"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f),
        label = "chip_scale"
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .glassSurface(
                level = GlassLevel.LEVEL_1,
                shape = RoundedCornerShape(100.dp),
                elevation = if (selected) 8.dp else 3.dp,
                overrideFill = bgColor,
                overrideBorder = borderColor
            )
            .springClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ProductSkeletonCard() {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        level = GlassLevel.LEVEL_1,
        cornerRadius = 24.dp,
        contentPadding = 12.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ShimmerBox(modifier = Modifier.size(86.dp), cornerRadius = 18.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.7f).height(16.dp), cornerRadius = 8.dp)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.38f).height(18.dp), cornerRadius = 8.dp)
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.54f).height(20.dp), cornerRadius = 100.dp)
                }
            }
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(42.dp), cornerRadius = 16.dp)
        }
    }
}

@Composable
private fun EmptyCatalogCard(
    isBusy: Boolean,
    onAddProduct: () -> Unit,
    onSeedSampleCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 280f))
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = reveal.value.coerceIn(0f, 1f)
                val s = 0.94f + 0.06f * reveal.value
                scaleX = s
                scaleY = s
                translationY = (1f - reveal.value) * 28f
            },
        level = GlassLevel.LEVEL_1,
        cornerRadius = 28.dp,
        contentPadding = 24.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primary.copy(alpha = 0.28f), Color.Transparent)
                            ),
                            radius = size.minDimension * 0.68f
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.14f))
                        .border(1.dp, primary.copy(alpha = 0.24f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Sube tu primer producto",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Agrega hasta ${VitrinaConfig.MAX_PHOTOS_PER_PRODUCT} fotos, precio y variantes con stock. Tus clientes verán todo listo para pedir por WhatsApp.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAddProduct,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Agregar producto", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onSeedSampleCatalog,
                enabled = !isBusy,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("seed_sample_catalog_button")
            ) {
                Text("Cargar 3 productos de ejemplo")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerProductRow(
    product: ProductItem,
    currencyCode: String,
    animationIndex: Int,
    shouldAnimateEntrance: Boolean,
    canDuplicate: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleStock: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDeleteRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVitrinaGlass.current
    val variants = product.parsedVariants
    val trackedStock = product.totalTrackedStock

    // Entrada escalonada solo la primera vez que aparece el ítem (scroll siempre instantáneo)
    val enterProgress = remember(product.id) { Animatable(if (shouldAnimateEntrance) 0f else 1f) }
    LaunchedEffect(product.id) {
        if (shouldAnimateEntrance && enterProgress.value < 1f) {
            val stagger = (animationIndex.coerceAtMost(5) * 28L)
            if (stagger > 0L) delay(stagger)
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f)
            )
        }
    }

    val contentAlphaState = animateFloatAsState(
        targetValue = if (product.outOfStock) 0.62f else 1f,
        animationSpec = tween(220),
        label = "stock_alpha"
    )
    val stockIconColor by animateColorAsState(
        targetValue = if (product.outOfStock) tokens.success else tokens.warning,
        animationSpec = tween(220),
        label = "stock_icon_color"
    )

    val isFlashActive = product.isFlashActive()
    val hasWholesale = product.parsedWholesaleTiers.isNotEmpty()
    val accentGlow = when {
        isFlashActive -> tokens.error
        product.featured -> tokens.goldAccent
        else -> null
    }
    val discountPct = remember(product.price, product.compareAtPrice, product.flashPrice, isFlashActive) {
        when {
            isFlashActive && product.price > 0.0 ->
                (((product.price - (product.flashPrice ?: product.price)) / product.price) * 100).toInt().takeIf { it > 0 }
            product.hasDiscount && (product.compareAtPrice ?: 0.0) > 0.0 ->
                ((((product.compareAtPrice ?: 0.0) - product.price) / (product.compareAtPrice ?: 1.0)) * 100).toInt().takeIf { it > 0 }
            else -> null
        }
    }

    InteractiveGlassCard(
        onClick = onEdit,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = enterProgress.value
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 20f
            }
            .testTag("product_item_card_${product.id}"),
        level = GlassLevel.LEVEL_1,
        cornerRadius = 26.dp,
        accentGlow = accentGlow,
        restingElevation = if (accentGlow != null) 13.dp else 10.dp,
        pressedElevation = if (accentGlow != null) 26.dp else 22.dp,
        contentPadding = 12.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = contentAlphaState.value },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(20.dp),
                            ambientColor = tokens.coralShadow,
                            spotColor = tokens.coralShadow
                        )
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (tokens.isDark) 0.34f else 0.92f),
                                    Color.White.copy(alpha = if (tokens.isDark) 0.08f else 0.32f)
                                )
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    ProductPhoto(
                        photoRef = product.primaryPhoto,
                        contentDescription = product.name,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Gradiente inferior suave para mejorar contraste de la píldora de fotos
                    if (product.photoRefs.size > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(32.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0x801A0E0C))
                                    )
                                )
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = product.featured,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.6f),
                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.6f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(tokens.goldAccent, tokens.goldAccent.copy(alpha = 0.82f))
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.78f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Destacado",
                                tint = VitrinaConfig.contrastContentColor(tokens.goldAccent),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    if (product.photoRefs.size > 1) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color(0xB81A0E0C))
                                .border(0.8.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(100.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = "${product.photoRefs.size} fotos",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = product.photoRefs.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = WhatsAppUtils.formatMoney(product.effectiveBasePrice(), currencyCode),
                            style = PriceTextStyle,
                            color = if (isFlashActive) tokens.error else MaterialTheme.colorScheme.primary
                        )
                        if (isFlashActive || product.hasDiscount) {
                            val oldVal = if (isFlashActive) product.price else (product.compareAtPrice ?: 0.0)
                            Text(
                                text = WhatsAppUtils.formatMoney(oldVal, currencyCode),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                        if (discountPct != null) {
                            GlassBadge(
                                text = "-$discountPct%",
                                backgroundColor = tokens.error.copy(alpha = 0.14f),
                                contentColor = tokens.error,
                                borderColor = tokens.error.copy(alpha = 0.30f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GlassBadge(
                            text = product.category,
                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (tokens.isDark) 0.56f else 0.72f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            borderColor = tokens.glassBorder.copy(alpha = 0.5f)
                        )
                        if (isFlashActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(tokens.error.copy(alpha = 0.16f))
                                    .border(0.8.dp, tokens.error.copy(alpha = 0.32f), RoundedCornerShape(100.dp))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tokens.error, modifier = Modifier.size(12.dp))
                                Text("Flash", style = MaterialTheme.typography.labelSmall, color = tokens.error, fontWeight = FontWeight.Bold)
                            }
                        } else if (hasWholesale) {
                            GlassBadge(
                                text = "Mayoreo",
                                backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.primary,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            )
                        }
                        AnimatedContent(
                            targetState = product.outOfStock,
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.86f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.86f))
                            },
                            label = "stock_badge_anim"
                        ) { isOut ->
                            if (isOut) {
                                GlassBadge(
                                    text = "Agotado",
                                    backgroundColor = tokens.error.copy(alpha = 0.16f),
                                    contentColor = tokens.error,
                                    borderColor = tokens.error.copy(alpha = 0.32f)
                                )
                            } else if (variants.isNotEmpty()) {
                                val summary = if (trackedStock != null) {
                                    "${variants.size} op. · $trackedStock disp."
                                } else {
                                    "${variants.size} opciones"
                                }
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dock de vidrio esmerilado para acciones rápidas con área táctil >= 48.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = if (tokens.isDark) 0.46f else 0.70f),
                                MaterialTheme.colorScheme.surface.copy(alpha = if (tokens.isDark) 0.28f else 0.46f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                tokens.innerHighlight.copy(alpha = if (tokens.isDark) 0.24f else 0.85f),
                                tokens.glassBorder.copy(alpha = 0.35f)
                            )
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(
                        Icons.Rounded.ArrowUpward,
                        contentDescription = "Subir orden",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(
                        Icons.Rounded.ArrowDownward,
                        contentDescription = "Bajar orden",
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onToggleStock) {
                    AnimatedContent(
                        targetState = product.outOfStock,
                        transitionSpec = {
                            (fadeIn(tween(150)) + scaleIn(initialScale = 0.75f)) togetherWith
                                (fadeOut(tween(100)) + scaleOut(targetScale = 0.75f))
                        },
                        label = "stock_icon_anim"
                    ) { isOut ->
                        Icon(
                            imageVector = if (isOut) Icons.Rounded.CheckCircleOutline else Icons.Rounded.RemoveCircleOutline,
                            contentDescription = if (isOut) "Marcar disponible" else "Marcar agotado",
                            tint = stockIconColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Editar producto",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onDuplicate, enabled = canDuplicate) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Duplicar producto",
                        tint = if (canDuplicate) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDeleteRequest) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar producto",
                        tint = tokens.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
