package com.example.ui.products

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.config.VitrinaPlans
import com.example.data.PricingCalculator
import com.example.data.ProductCombo
import com.example.data.ProductItem
import com.example.data.StoreProfile
import com.example.data.WhatsAppUtils
import com.example.data.WholesaleTier
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalVitrinaGlass

/**
 * Mejoras 6 y 8: Gestión de precios por mayor, combos ("3×$20") y ofertas flash programadas.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CombosAndFlashSheet(
    store: StoreProfile,
    products: List<ProductItem>,
    combos: List<ProductCombo>,
    isBusy: Boolean,
    onSaveCombo: (ProductCombo) -> Unit,
    onDeleteCombo: (String) -> Unit,
    onSaveProduct: (ProductItem, onSuccess: () -> Unit) -> Unit,
    onShowUpgrade: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalVitrinaGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tier = VitrinaPlans.tierOf(store.plan)
    var activeTab by remember { mutableIntStateOf(0) } // 0=Combos, 1=Mayoreo, 2=Flash

    var comboName by remember { mutableStateOf("") }
    var comboQty by remember { mutableStateOf("3") }
    var comboPrice by remember { mutableStateOf("") }

    var selectedProductId by remember { mutableStateOf(products.firstOrNull()?.id.orEmpty()) }
    var tierMinQty by remember { mutableStateOf("6") }
    var tierPrice by remember { mutableStateOf("") }

    var flashPriceText by remember { mutableStateOf("") }
    var flashDurationHours by remember { mutableIntStateOf(6) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.glass3Fill,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Promos y Mayoreo", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Combos", "Mayoreo", "Flash").forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable { activeTab = idx }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    if (!tier.wholesaleAndCombos) {
                        ProGateBanner("Combos (ej. 3×\$20)") { onShowUpgrade("Combos y precios por mayor") }
                    }
                    OutlinedTextField(
                        value = comboName,
                        onValueChange = { comboName = it.take(80) },
                        label = { Text("Nombre del combo (ej. 3×\$20)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = comboQty,
                            onValueChange = { comboQty = it.filter { c -> c.isDigit() } },
                            label = { Text("Cantidad") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = comboPrice,
                            onValueChange = { comboPrice = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Precio (${store.currencyCode})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            if (!tier.wholesaleAndCombos) {
                                onShowUpgrade("Combos y precios por mayor")
                                return@Button
                            }
                            onSaveCombo(
                                ProductCombo(
                                    name = comboName.trim(),
                                    requiredQty = comboQty.toIntOrNull() ?: 3,
                                    comboPrice = comboPrice.toDoubleOrNull() ?: 0.0,
                                    active = true
                                )
                            )
                            comboName = ""
                            comboPrice = ""
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Crear combo", fontWeight = FontWeight.Bold)
                    }
                    combos.forEach { combo ->
                        GlassCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(combo.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${combo.requiredQty} artículos por ${WhatsAppUtils.formatMoney(combo.comboPrice, store.currencyCode)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteCombo(combo.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar combo", tint = tokens.error)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (!tier.wholesaleAndCombos) {
                        ProGateBanner("Tramos por mayor") { onShowUpgrade("Precios por mayor") }
                    }
                    if (products.isEmpty()) {
                        Text("Primero agrega un producto.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            products.take(10).forEach { prod ->
                                val selected = prod.id == selectedProductId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { selectedProductId = prod.id }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        prod.name.take(18),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        val selectedProduct = products.firstOrNull { it.id == selectedProductId }
                        if (selectedProduct != null) {
                            Text(
                                "Precio normal: ${WhatsAppUtils.formatMoney(selectedProduct.price, store.currencyCode)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = tierMinQty,
                                    onValueChange = { tierMinQty = it.filter { c -> c.isDigit() } },
                                    label = { Text("Desde (cant.)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = tierPrice,
                                    onValueChange = { tierPrice = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("Precio unitario") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Button(
                                onClick = {
                                    if (!tier.wholesaleAndCombos) {
                                        onShowUpgrade("Precios por mayor")
                                        return@Button
                                    }
                                    val qty = tierMinQty.toIntOrNull() ?: return@Button
                                    val unit = tierPrice.toDoubleOrNull() ?: return@Button
                                    if (qty < 2 || unit <= 0.0) return@Button
                                    val updatedTiers = (selectedProduct.parsedWholesaleTiers.filter { it.minQty != qty } + WholesaleTier(qty, unit))
                                        .sortedBy { it.minQty }
                                        .map { it.toFirestoreMap() }
                                    onSaveProduct(selectedProduct.copy(wholesaleTiers = updatedTiers)) {}
                                    tierPrice = ""
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Agregar tramo mayorista", fontWeight = FontWeight.Bold)
                            }
                            selectedProduct.parsedWholesaleTiers.forEach { wt ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${wt.minQty}+ unidades → ${WhatsAppUtils.formatMoney(wt.unitPrice, store.currencyCode)} c/u",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    TextButton(onClick = {
                                        val remaining = selectedProduct.parsedWholesaleTiers
                                            .filter { it.minQty != wt.minQty }
                                            .map { it.toFirestoreMap() }
                                        onSaveProduct(selectedProduct.copy(wholesaleTiers = remaining)) {}
                                    }) {
                                        Text("Quitar", color = tokens.error)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (!tier.flashSales) {
                        ProGateBanner("Ofertas flash con cuenta regresiva") { onShowUpgrade("Ofertas flash programadas") }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        products.take(10).forEach { prod ->
                            val selected = prod.id == selectedProductId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { selectedProductId = prod.id }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    prod.name.take(18),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    val selectedProduct = products.firstOrNull { it.id == selectedProductId }
                    if (selectedProduct != null) {
                        if (selectedProduct.isFlashActive()) {
                            GlassBadge(
                                text = "Flash activa · ${PricingCalculator.formatCountdown(selectedProduct.flashEndMs ?: 0L)}",
                                backgroundColor = tokens.error.copy(alpha = 0.16f),
                                contentColor = tokens.error
                            )
                        }
                        OutlinedTextField(
                            value = flashPriceText,
                            onValueChange = { flashPriceText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Precio flash (menor a ${WhatsAppUtils.formatMoney(selectedProduct.price, store.currencyCode)})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 6, 24, 72).forEach { hours ->
                                val selected = flashDurationHours == hours
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(if (selected) tokens.error else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { flashDurationHours = hours }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (hours < 24) "${hours}h" else "${hours / 24}d",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) VitrinaConfig.contrastContentColor(tokens.error) else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (!tier.flashSales) {
                                    onShowUpgrade("Ofertas flash programadas")
                                    return@Button
                                }
                                val fp = flashPriceText.toDoubleOrNull() ?: return@Button
                                if (fp <= 0.0 || fp >= selectedProduct.price) return@Button
                                val now = System.currentTimeMillis()
                                val end = now + flashDurationHours * 3_600_000L
                                onSaveProduct(
                                    selectedProduct.copy(
                                        flashPrice = fp,
                                        flashStartMs = now,
                                        flashEndMs = end
                                    )
                                ) {}
                                flashPriceText = ""
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Activar oferta flash", fontWeight = FontWeight.Bold)
                        }
                        if (selectedProduct.flashPrice != null) {
                            TextButton(
                                onClick = {
                                    onSaveProduct(
                                        selectedProduct.copy(flashPrice = null, flashStartMs = null, flashEndMs = null)
                                    ) {}
                                }
                            ) {
                                Text("Finalizar oferta flash", color = tokens.error)
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Text(
                "Nota: En este modo móvil los cálculos se validan al crear el pedido; la validación antifraude absoluta requiere backend/Cloud Functions.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProGateBanner(feature: String, onUpgrade: () -> Unit) {
    val tokens = LocalVitrinaGlass.current
    GlassCard(
        cornerRadius = 16.dp,
        contentPadding = 12.dp,
        fillOverride = tokens.goldAccent.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$feature (Pro / Pro+)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onUpgrade) {
                Text("Ver planes", fontWeight = FontWeight.Bold)
            }
        }
    }
}
