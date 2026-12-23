package com.example.ui.products

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.data.ImageStorageUtils
import com.example.data.ProductItem
import com.example.data.ProductVariant
import com.example.data.WhatsAppUtils
import com.example.ui.components.GlassBadge
import com.example.ui.components.ProductPhoto
import com.example.ui.theme.LocalVitrinaGlass
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductEditorSheet(
    initialProduct: ProductItem,
    currencyCode: String,
    isBusy: Boolean,
    onCompressPhoto: suspend (Context, Uri) -> Result<String>,
    onDismiss: () -> Unit,
    onSave: (ProductItem) -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalVitrinaGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(initialProduct.name) }
    var description by remember { mutableStateOf(initialProduct.description) }
    var priceText by remember {
        mutableStateOf(if (initialProduct.price > 0.0) initialProduct.price.toString().removeSuffix(".0") else "")
    }
    var compareAtText by remember {
        mutableStateOf(initialProduct.compareAtPrice?.toString()?.removeSuffix(".0") ?: "")
    }
    var category by remember { mutableStateOf(initialProduct.category.ifBlank { VitrinaConfig.defaultCategories.first() }) }
    var customCategory by remember { mutableStateOf("") }
    var featured by remember { mutableStateOf(initialProduct.featured) }
    var outOfStock by remember { mutableStateOf(initialProduct.outOfStock) }
    val selectedTags = remember { mutableStateListOf<String>().apply { addAll(initialProduct.tags) } }
    val photos = remember { mutableStateListOf<String>().apply { addAll(initialProduct.photoRefs.distinct().take(VitrinaConfig.MAX_PHOTOS_PER_PRODUCT)) } }
    val variantList = remember { mutableStateListOf<ProductVariant>().apply { addAll(initialProduct.parsedVariants.take(VitrinaConfig.MAX_VARIANTS_PER_PRODUCT)) } }

    var editingVariantIndex by remember { mutableIntStateOf(-1) }
    var variantName by remember { mutableStateOf("") }
    var variantPriceText by remember { mutableStateOf("") }
    var variantStockText by remember { mutableStateOf("") }
    var variantOutOfStock by remember { mutableStateOf(false) }
    var variantError by remember { mutableStateOf<String?>(null) }

    var compressing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val remainingPhotos = (VitrinaConfig.MAX_PHOTOS_PER_PRODUCT - photos.size).coerceAtLeast(0)
    val parsedPricePreview = priceText.toDoubleOrNull() ?: 0.0
    val parsedComparePreview = compareAtText.toDoubleOrNull()
    val discountPercent = if (parsedComparePreview != null && parsedComparePreview > parsedPricePreview && parsedPricePreview > 0.0) {
        (((parsedComparePreview - parsedPricePreview) / parsedComparePreview) * 100.0).roundToInt()
    } else null

    val multiPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = VitrinaConfig.MAX_PHOTOS_PER_PRODUCT)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val slice = uris.take((VitrinaConfig.MAX_PHOTOS_PER_PRODUCT - photos.size).coerceAtLeast(0))
        if (slice.isEmpty()) {
            Toast.makeText(context, "Máximo ${VitrinaConfig.MAX_PHOTOS_PER_PRODUCT} fotos por producto", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        compressing = true
        scope.launch {
            var added = 0
            var failed = 0
            slice.forEach { uri ->
                onCompressPhoto(context, uri)
                    .onSuccess { path ->
                        if (photos.size < VitrinaConfig.MAX_PHOTOS_PER_PRODUCT && !photos.contains(path)) {
                            photos.add(path)
                            added++
                        }
                    }
                    .onFailure { failed++ }
            }
            compressing = false
            val msg = when {
                added > 0 && failed == 0 -> if (added == 1) "Foto agregada y optimizada" else "$added fotos agregadas y optimizadas"
                added > 0 -> "Se agregaron $added fotos ($failed no se pudieron procesar)"
                else -> "No se pudieron procesar las imágenes"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun resetVariantForm() {
        editingVariantIndex = -1
        variantName = ""
        variantPriceText = ""
        variantStockText = ""
        variantOutOfStock = false
        variantError = null
    }

    val categoryOptions = remember(category) {
        (VitrinaConfig.defaultCategories + category).filter { it.isNotBlank() }.distinct()
    }

    val contentReveal = remember(initialProduct.id) { Animatable(0f) }
    LaunchedEffect(initialProduct.id) {
        contentReveal.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
    }

    val animateDismiss: () -> Unit = {
        scope.launch {
            sheetState.hide()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = animateDismiss,
        sheetState = sheetState,
        containerColor = tokens.glass3Fill,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = (0.35f + 0.65f * contentReveal.value).coerceIn(0f, 1f)
                    translationY = (1f - contentReveal.value) * 24f
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialProduct.id.isBlank()) "Nuevo producto" else "Editar producto",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = animateDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar editor",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Sección de múltiples fotos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fotos del producto", style = MaterialTheme.typography.titleSmall)
                GlassBadge(
                    text = "${photos.size} / ${VitrinaConfig.MAX_PHOTOS_PER_PRODUCT} fotos",
                    backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.primary
                )
            }

            if (photos.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    itemsIndexed(photos, key = { _, ref -> ref }) { index, ref ->
                        EditorPhotoCard(
                            photoRef = ref,
                            index = index,
                            total = photos.size,
                            onMoveLeft = {
                                if (index > 0) {
                                    val moved = photos.removeAt(index)
                                    photos.add(index - 1, moved)
                                }
                            },
                            onMoveRight = {
                                if (index < photos.lastIndex) {
                                    val moved = photos.removeAt(index)
                                    photos.add(index + 1, moved)
                                }
                            },
                            onMakeCover = {
                                if (index > 0) {
                                    val moved = photos.removeAt(index)
                                    photos.add(0, moved)
                                }
                            },
                            onRemove = { photos.removeAt(index) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        multiPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !compressing && remainingPhotos > 0,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_photos_button")
                ) {
                    if (compressing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (remainingPhotos == 0) "Límite alcanzado" else "Agregar fotos ($remainingPhotos)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Muestras rápidas:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                ImageStorageUtils.bundledPhotoOptions.forEach { (ref, label) ->
                    val alreadyAdded = photos.contains(ref)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .background(
                                if (alreadyAdded) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            )
                            .clickable(enabled = !alreadyAdded && remainingPhotos > 0) {
                                photos.add(ref)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (alreadyAdded) "✓ $label" else "+ $label",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alreadyAdded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = tokens.glassBorder)

            // Datos básicos
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(80)
                    errorMsg = null
                },
                label = { Text("Nombre del producto") },
                supportingText = { Text("${name.length}/80") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = {
                        priceText = sanitizeDecimal(it)
                        errorMsg = null
                    },
                    label = { Text("Precio ($currencyCode)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input")
                )
                OutlinedTextField(
                    value = compareAtText,
                    onValueChange = { compareAtText = sanitizeDecimal(it) },
                    label = { Text("Antes (tachado)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }
            if (discountPercent != null && discountPercent > 0) {
                GlassBadge(
                    text = "Descuento calculado: -$discountPercent%",
                    backgroundColor = tokens.success.copy(alpha = 0.16f),
                    contentColor = tokens.success
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(500) },
                label = { Text("Descripción corta") },
                supportingText = { Text("${description.length}/500") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Categoría", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categoryOptions.forEach { cat ->
                    val selected = category == cat
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            )
                            .clickable { category = cat }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customCategory,
                    onValueChange = { customCategory = it.take(40) },
                    placeholder = { Text("Otra categoría…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val cleaned = customCategory.trim()
                        if (cleaned.isNotEmpty()) {
                            category = cleaned
                            customCategory = ""
                        }
                    },
                    enabled = customCategory.trim().isNotEmpty(),
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Usar")
                }
            }

            Text("Etiquetas", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VitrinaConfig.productTagOptions.forEach { tag ->
                    val selected = selectedTags.contains(tag)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .background(
                                if (selected) tokens.goldAccent
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            )
                            .clickable {
                                if (selected) selectedTags.remove(tag) else selectedTags.add(tag)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) VitrinaConfig.contrastContentColor(tokens.goldAccent) else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            HorizontalDivider(color = tokens.glassBorder)

            // Sección de variantes ricas (precio y stock opcionales)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Variantes (tallas, colores, tamaños)", style = MaterialTheme.typography.titleSmall)
                GlassBadge(
                    text = "${variantList.size} / ${VitrinaConfig.MAX_VARIANTS_PER_PRODUCT}",
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VitrinaConfig.variantPresets.forEach { (presetLabel, values) ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .border(1.dp, tokens.glassBorder, RoundedCornerShape(100.dp))
                            .background(tokens.glass1Fill)
                            .clickable {
                                val existing = variantList.map { it.name.lowercase() }.toMutableSet()
                                values.forEach { label ->
                                    if (variantList.size < VitrinaConfig.MAX_VARIANTS_PER_PRODUCT && existing.add(label.lowercase())) {
                                        variantList.add(ProductVariant(name = label))
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "+ $presetLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(tokens.glass1Fill)
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (editingVariantIndex >= 0) "Editar variante" else "Agregar variante",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = variantName,
                    onValueChange = {
                        variantName = it.take(40)
                        variantError = null
                    },
                    placeholder = { Text("Ej. Chica, Dorado, Vainilla") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("variant_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = variantPriceText,
                        onValueChange = { variantPriceText = sanitizeDecimal(it) },
                        label = { Text("Precio opcional") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = variantStockText,
                        onValueChange = { variantStockText = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Stock opcional") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Variante agotada", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = variantOutOfStock, onCheckedChange = { variantOutOfStock = it })
                }
                if (!variantError.isNullOrBlank()) {
                    Text(
                        text = variantError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.error
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingVariantIndex >= 0) {
                        OutlinedButton(
                            onClick = ::resetVariantForm,
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Cancelar")
                        }
                    }
                    Button(
                        onClick = {
                            val trimmed = variantName.trim()
                            val duplicate = variantList.indices.any { i ->
                                i != editingVariantIndex && variantList[i].name.equals(trimmed, ignoreCase = true)
                            }
                            when {
                                trimmed.isEmpty() -> variantError = "Escribe el nombre de la variante."
                                duplicate -> variantError = "Ya existe una variante con ese nombre."
                                editingVariantIndex < 0 && variantList.size >= VitrinaConfig.MAX_VARIANTS_PER_PRODUCT ->
                                    variantError = "Límite de ${VitrinaConfig.MAX_VARIANTS_PER_PRODUCT} variantes alcanzado."
                                else -> {
                                    val updated = ProductVariant(
                                        name = trimmed,
                                        priceOverride = variantPriceText.toDoubleOrNull()?.takeIf { it >= 0.0 },
                                        stock = variantStockText.toIntOrNull()?.takeIf { it >= 0 },
                                        outOfStock = variantOutOfStock
                                    )
                                    if (editingVariantIndex in variantList.indices) {
                                        variantList[editingVariantIndex] = updated
                                    } else {
                                        variantList.add(updated)
                                    }
                                    resetVariantForm()
                                }
                            }
                        },
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_variant_button")
                    ) {
                        Icon(
                            if (editingVariantIndex >= 0) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editingVariantIndex >= 0) "Actualizar opción" else "Agregar opción")
                    }
                }
            }

            if (variantList.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    variantList.forEachIndexed { index, variant ->
                        VariantSummaryRow(
                            variant = variant,
                            currencyCode = currencyCode,
                            onEdit = {
                                editingVariantIndex = index
                                variantName = variant.name
                                variantPriceText = variant.priceOverride?.toString()?.removeSuffix(".0") ?: ""
                                variantStockText = variant.stock?.toString() ?: ""
                                variantOutOfStock = variant.outOfStock
                                variantError = null
                            },
                            onDelete = {
                                if (editingVariantIndex == index) resetVariantForm()
                                else if (editingVariantIndex > index) editingVariantIndex--
                                variantList.removeAt(index)
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = tokens.glassBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Destacar en portada", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = featured, onCheckedChange = { featured = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Marcar producto como agotado", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = outOfStock, onCheckedChange = { outOfStock = it })
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.error
                )
            }

            Button(
                onClick = {
                    val parsedPrice = priceText.toDoubleOrNull()
                    if (name.trim().isEmpty()) {
                        errorMsg = "Escribe el nombre del producto."
                    } else if (parsedPrice == null || parsedPrice < 0.0) {
                        errorMsg = "Ingresa un precio válido."
                    } else {
                        val compareAt = compareAtText.toDoubleOrNull()?.takeIf { it > parsedPrice }
                        val saved = initialProduct.copy(
                            name = name.trim(),
                            description = description.trim(),
                            price = parsedPrice,
                            compareAtPrice = compareAt,
                            category = category.trim().ifBlank { "Otros" },
                            tags = selectedTags.toList(),
                            variants = variantList.map { it.name },
                            variantDetails = variantList.map { it.toFirestoreMap() },
                            photoRefs = photos.toList(),
                            featured = featured,
                            outOfStock = outOfStock
                        )
                        onSave(saved)
                    }
                },
                enabled = !isBusy && !compressing,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(
                        if (initialProduct.id.isBlank()) "Guardar producto" else "Actualizar producto",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onDelete != null) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("editor_delete_product_button")
                ) {
                    Text("Eliminar producto", color = tokens.error)
                }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = tokens.glass3Fill,
            title = { Text("Eliminar producto") },
            text = { Text("¿Seguro que quieres eliminar \"${initialProduct.name}\"? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Eliminar", color = tokens.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun EditorPhotoCard(
    photoRef: String,
    index: Int,
    total: Int,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMakeCover: () -> Unit,
    onRemove: () -> Unit
) {
    val tokens = LocalVitrinaGlass.current
    Column(
        modifier = Modifier
            .width(158.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.glass1Fill)
            .border(
                width = if (index == 0) 1.5.dp else 1.dp,
                color = if (index == 0) MaterialTheme.colorScheme.primary else tokens.glassBorder,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            ProductPhoto(
                photoRef = photoRef,
                contentDescription = "Foto ${index + 1}",
                cornerRadius = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            )
            if (index == 0) {
                GlassBadge(
                    text = "Portada",
                    backgroundColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xB3000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Quitar foto ${index + 1}",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMoveLeft, enabled = index > 0) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Mover a la izquierda",
                    modifier = Modifier.size(18.dp)
                )
            }
            if (index > 0) {
                IconButton(onClick = onMakeCover) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = "Hacer portada",
                        tint = tokens.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(onClick = onMoveRight, enabled = index < total - 1) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Mover a la derecha",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun VariantSummaryRow(
    variant: ProductVariant,
    currencyCode: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalVitrinaGlass.current
    val priceLabel = variant.priceOverride?.let { WhatsAppUtils.formatMoney(it, currencyCode) } ?: "Precio base"
    val stockLabel = when {
        variant.outOfStock -> "Agotada"
        variant.stock != null && variant.stock <= 0 -> "Agotada (0)"
        variant.stock != null -> "${variant.stock} en stock"
        else -> "Ilimitado"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tokens.glass1Fill)
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(16.dp))
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = variant.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$priceLabel · $stockLabel",
                style = MaterialTheme.typography.bodySmall,
                color = if (!variant.isAvailable) tokens.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onEdit) {
            Icon(
                Icons.Rounded.Edit,
                contentDescription = "Editar variante ${variant.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = "Eliminar variante ${variant.name}",
                tint = tokens.error,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

private fun sanitizeDecimal(raw: String): String {
    var seenDot = false
    val sb = StringBuilder()
    raw.forEach { c ->
        if (c.isDigit()) {
            sb.append(c)
        } else if (c == '.' && !seenDot) {
            seenDot = true
            sb.append(c)
        }
    }
    return sb.toString()
}
