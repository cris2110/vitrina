package com.example.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import com.example.config.PlanTier
import com.example.config.VitrinaConfig
import com.example.config.VitrinaPlans
import com.example.data.AppThemeMode
import com.example.data.CurrencyOption
import com.example.data.StoreProfile
import com.example.data.StoreThemeOption
import com.example.data.WhatsAppUtils
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.theme.LocalVitrinaGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    store: StoreProfile,
    productCount: Int,
    userEmail: String?,
    isBusy: Boolean,
    onUpdateStore: (StoreProfile) -> Unit,
    onSignOut: () -> Unit,
    onOpenGrowthHub: (Int) -> Unit = {},
    onShowUpgrade: (String?) -> Unit = {},
    onReplayTutorial: () -> Unit = {},
    onReplaySectionsTour: () -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    isAdmin: Boolean = false,
    onAdminSwitchPlan: (PlanTier) -> Unit = {},
    onAdminResetAiImports: () -> Unit = {},
    onOpenInstagramImport: () -> Unit = {},
    onOpenCombosFlash: () -> Unit = {},
    onOpenQrShare: () -> Unit = {}
) {
    val context = LocalContext.current

    var name by remember(store.name) { mutableStateOf(store.name) }
    var description by remember(store.description) { mutableStateOf(store.description) }
    var instagram by remember(store.instagramHandle) { mutableStateOf(store.instagramHandle) }
    var whatsapp by remember(store.whatsappNumber) { mutableStateOf(store.whatsappNumber) }
    var brandColorHex by remember(store.brandColorHex) { mutableStateOf(store.brandColorHex) }
    var themeId by remember(store.themeId) { mutableStateOf(store.themeId) }
    var currencyCode by remember(store.currencyCode) { mutableStateOf(store.currencyCode) }
    var deliveryFeeText by remember(store.deliveryFee) {
        mutableStateOf(if (store.deliveryFee > 0) store.deliveryFee.toString().removeSuffix(".0") else "")
    }
    var paymentInfo by remember(store.paymentInfo) { mutableStateOf(store.paymentInfo) }
    var businessHours by remember(store.businessHours) { mutableStateOf(store.businessHours) }
    var policies by remember(store.policies) { mutableStateOf(store.policies) }
    var vacationMode by remember(store.vacationMode) { mutableStateOf(store.vacationMode) }
    var secondaryCurrency by remember(store.secondaryCurrencyCode) { mutableStateOf(store.secondaryCurrencyCode) }
    var exchangeRateText by remember(store.exchangeRate) {
        mutableStateOf(if (store.exchangeRate > 0.0) store.exchangeRate.toString() else "")
    }
    var externalPaymentLink by remember(store.externalPaymentLink) { mutableStateOf(store.externalPaymentLink) }

    val storeUrl = VitrinaConfig.storeUrl(store.slug)
    val targetBrandColor = remember(brandColorHex) { VitrinaConfig.parseHexColor(brandColorHex) }
    val brandColor by animateColorAsState(
        targetValue = targetBrandColor,
        animationSpec = tween(260),
        label = "settings_brand_color"
    )
    val tokens = LocalVitrinaGlass.current
    val brandTextColor = remember(brandColor, tokens.isDark) {
        VitrinaConfig.readableAccent(brandColor, tokens.isDark)
    }
    val brandOnColor = remember(brandColor) {
        VitrinaConfig.contrastContentColor(brandColor)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Ajustes",
                    style = MaterialTheme.typography.displaySmall
                )
                if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Enlace y código QR
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                level = GlassLevel.LEVEL_1,
                cornerRadius = 26.dp,
                elevationOverride = 12.dp,
                accentGlow = brandColor
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tu enlace para Instagram", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = VitrinaConfig.displayStorePath(store.slug),
                        style = MaterialTheme.typography.titleLarge,
                        color = brandTextColor
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Enlace Vitrina", storeUrl))
                                Toast.makeText(context, "Enlace copiado para tu bio", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOnColor),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copiar", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenQrShare,
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("open_qr_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ver QR", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                WhatsAppUtils.shareText(
                                    context,
                                    "¡Mira el catálogo de ${store.name} y haz tu pedido por WhatsApp!\n$storeUrl"
                                )
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Compartir enlace", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Apariencia (Auto / Claro / Oscuro)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                level = GlassLevel.LEVEL_1,
                cornerRadius = 26.dp,
                elevationOverride = 11.dp,
                accentGlow = MaterialTheme.colorScheme.secondary
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text("Apariencia", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Elige modo claro, oscuro o automático según tu dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(0.8.dp, LocalVitrinaGlass.current.glassBorder, RoundedCornerShape(100.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = mode == themeMode
                            val bg by animateColorAsState(
                                targetValue = if (selected) brandColor else Color.Transparent,
                                animationSpec = tween(220),
                                label = "app_theme_bg_${mode.wireValue}"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) brandOnColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(200),
                                label = "app_theme_fg_${mode.wireValue}"
                            )
                            val icon = when (mode) {
                                AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                AppThemeMode.DARK -> Icons.Rounded.DarkMode
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(bg)
                                    .clickable { onThemeModeChange(mode) }
                                    .testTag("theme_mode_${mode.wireValue}")
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fg,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Panel exclusivo de administrador (solo visible para la cuenta verificada)
        if (isAdmin) {
            item {
                val activeTier = VitrinaPlans.tierOf(store.plan)
                val gold = tokens.goldAccent
                val goldText = remember(gold, tokens.isDark) {
                    VitrinaConfig.readableAccent(gold, tokens.isDark)
                }
                val goldOn = remember(gold) {
                    VitrinaConfig.contrastContentColor(gold)
                }
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_panel_card"),
                    level = GlassLevel.LEVEL_2,
                    cornerRadius = 26.dp,
                    elevationOverride = 14.dp,
                    accentGlow = gold
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(gold.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = goldText,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Panel de Administrador",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = userEmail ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            GlassBadge(
                                text = "ADMIN",
                                backgroundColor = gold,
                                contentColor = goldOn
                            )
                        }

                        Text(
                            text = "Acceso exclusivo para probar toda la app. Cambia entre planes en vivo para verificar límites o desbloquear todas las funciones.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(100.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PlanTier.entries.forEach { tier ->
                                val selected = activeTier == tier
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) gold else Color.Transparent,
                                    animationSpec = tween(200),
                                    label = "admin_tier_bg_${tier.wireId}"
                                )
                                val pillFg by animateColorAsState(
                                    targetValue = if (selected) goldOn else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = tween(200),
                                    label = "admin_tier_fg_${tier.wireId}"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(pillBg)
                                        .clickable(enabled = !isBusy && !selected) {
                                            onAdminSwitchPlan(tier)
                                        }
                                        .testTag("admin_plan_${tier.wireId}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tier.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = pillFg,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenCombosFlash,
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_open_combos_button")
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Combos/Flash", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenInstagramImport,
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_open_ig_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Importar IG", maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = onAdminResetAiImports,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_reset_ai_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reiniciar cupo IA (${store.monthlyAiImports} este mes)", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Plan y herramientas de venta
        item {
            val planTier = VitrinaPlans.tierOf(store.plan)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                elevationOverride = 12.dp,
                accentGlow = if (store.plan == "free") brandColor else LocalVitrinaGlass.current.goldAccent
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Plan ${planTier.displayName} activo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (isAdmin) {
                                GlassBadge(
                                    text = "Admin",
                                    backgroundColor = tokens.goldAccent.copy(alpha = 0.22f),
                                    contentColor = VitrinaConfig.readableAccent(tokens.goldAccent, tokens.isDark)
                                )
                            }
                        }
                        TextButton(
                            onClick = { onShowUpgrade(null) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Ver planes", fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "$productCount / ${planTier.maxProducts?.toString() ?: "∞"} productos · ${planTier.maxPhotosPerProduct} fotos por producto · Pedidos por WhatsApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Aviso: Vitrina no procesa pagos automáticos entre comprador y vendedor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                elevationOverride = 11.dp,
                accentGlow = brandColor
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Herramientas de venta", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenGrowthHub(0) }, shape = RoundedCornerShape(100.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Reseñas", maxLines = 1)
                        }
                        OutlinedButton(onClick = { onOpenGrowthHub(1) }, shape = RoundedCornerShape(100.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Lista espera", maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenGrowthHub(2) }, shape = RoundedCornerShape(100.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Zonas envío", maxLines = 1)
                        }
                        OutlinedButton(onClick = { onOpenGrowthHub(3) }, shape = RoundedCornerShape(100.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Enlaces QR", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Modo vacaciones
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                elevationOverride = 10.dp,
                accentGlow = if (vacationMode) LocalVitrinaGlass.current.warning else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tienda de vacaciones", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Pausa temporalmente los pedidos en tu vitrina pública.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = vacationMode, onCheckedChange = { vacationMode = it })
                }
            }
        }

        // Formulario de datos de tienda
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                elevationOverride = 12.dp,
                accentGlow = brandColor
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Datos y estilo de tu tienda", style = MaterialTheme.typography.titleMedium)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(60) },
                        label = { Text("Nombre de la tienda") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(280) },
                        label = { Text("Descripción de portada") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = instagram,
                        onValueChange = { instagram = it.take(40) },
                        label = { Text("Usuario de Instagram") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(20) },
                        label = { Text("WhatsApp con código de país") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Color de marca", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VitrinaConfig.brandColorSwatches.forEach { (hex, label) ->
                            val swatch = VitrinaConfig.parseHexColor(hex)
                            val selected = hex.equals(brandColorHex, ignoreCase = true)
                            val swatchScaleState = animateFloatAsState(
                                targetValue = if (selected) 1.08f else 1f,
                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
                                label = "swatch_scale_$hex"
                            )
                            val swatchBorder by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.onBackground else (if (tokens.isDark) Color.White.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline),
                                animationSpec = tween(200),
                                label = "swatch_border_$hex"
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer {
                                        val s = swatchScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(if (selected) 3.dp else 1.dp, swatchBorder, CircleShape)
                                    .clickable { brandColorHex = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = selected,
                                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.6f),
                                    exit = fadeOut(tween(100)) + scaleOut(targetScale = 0.6f)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = label, tint = VitrinaConfig.contrastContentColor(swatch))
                                }
                            }
                        }
                    }

                    Text("Tema de tienda pública", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StoreThemeOption.entries.forEach { option ->
                            val selected = themeId == option.id
                            val bg by animateColorAsState(
                                targetValue = if (selected) brandColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                animationSpec = tween(200),
                                label = "theme_bg_${option.id}"
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (selected) brandOnColor else MaterialTheme.colorScheme.onSurface,
                                animationSpec = tween(180),
                                label = "theme_txt_${option.id}"
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(bg)
                                    .clickable { themeId = option.id }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = textColor
                                )
                            }
                        }
                    }

                    Text("Moneda", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyOption.entries.forEach { cur ->
                            val selected = currencyCode == cur.code
                            val bg by animateColorAsState(
                                targetValue = if (selected) brandColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                animationSpec = tween(200),
                                label = "cur_bg_${cur.code}"
                            )
                            val textColor by animateColorAsState(
                                targetValue = if (selected) brandOnColor else MaterialTheme.colorScheme.onSurface,
                                animationSpec = tween(180),
                                label = "cur_txt_${cur.code}"
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(bg)
                                    .clickable { currencyCode = cur.code }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = cur.code,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = textColor
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = deliveryFeeText,
                        onValueChange = { deliveryFeeText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Costo fijo de envío (opcional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paymentInfo,
                        onValueChange = { paymentInfo = it.take(400) },
                        label = { Text("Datos de pago para compradores") },
                        placeholder = { Text("Ej. Transferencia bancaria, efectivo al recibir") },
                        minLines = 2,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = businessHours,
                        onValueChange = { businessHours = it.take(200) },
                        label = { Text("Horario de atención") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = policies,
                        onValueChange = { policies = it.take(500) },
                        label = { Text("Cambios y garantías") },
                        minLines = 2,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Moneda secundaria (manual, Pro/Pro+)", style = MaterialTheme.typography.titleSmall)
                    if (com.example.data.PricingCalculator.isRateStale(store.rateUpdatedAtMs)) {
                        Text(
                            text = "Tu tasa de cambio lleva más de 7 días sin actualizar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalVitrinaGlass.current.warning,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val secOptions = listOf("" to "Ninguna") + CurrencyOption.entries
                            .filter { it.code != currencyCode }
                            .map { it.code to it.code }
                        secOptions.forEach { (code, label) ->
                            val selected = secondaryCurrency == code
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (selected) brandColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                    .clickable { secondaryCurrency = code }
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) brandOnColor else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    if (secondaryCurrency.isNotBlank()) {
                        OutlinedTextField(
                            value = exchangeRateText,
                            onValueChange = { exchangeRateText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Tasa: 1 $currencyCode = ? $secondaryCurrency") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = externalPaymentLink,
                        onValueChange = { externalPaymentLink = it.take(300) },
                        label = { Text("Enlace de pago propio (opcional)") },
                        placeholder = { Text("Ej. https://paypal.me/tu-tienda o link de cobro") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            val newRate = exchangeRateText.toDoubleOrNull() ?: 0.0
                            val rateChanged = newRate != store.exchangeRate && newRate > 0.0
                            onUpdateStore(
                                store.copy(
                                    name = name.trim(),
                                    slug = WhatsAppUtils.slugify(name),
                                    description = description.trim(),
                                    instagramHandle = WhatsAppUtils.cleanInstagram(instagram),
                                    whatsappNumber = WhatsAppUtils.cleanPhone(whatsapp),
                                    brandColorHex = brandColorHex,
                                    themeId = themeId,
                                    currencyCode = currencyCode,
                                    deliveryFee = deliveryFeeText.toDoubleOrNull() ?: 0.0,
                                    paymentInfo = paymentInfo.trim(),
                                    businessHours = businessHours.trim(),
                                    policies = policies.trim(),
                                    vacationMode = vacationMode,
                                    secondaryCurrencyCode = secondaryCurrency,
                                    exchangeRate = newRate,
                                    rateUpdatedAtMs = if (rateChanged) System.currentTimeMillis() else store.rateUpdatedAtMs,
                                    externalPaymentLink = externalPaymentLink.trim()
                                )
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOnColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_settings_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = brandOnColor, strokeWidth = 2.dp)
                        } else {
                            Text("Guardar cambios", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Volver a ver el recorrido por apartados
        item {
            OutlinedButton(
                onClick = onReplaySectionsTour,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("replay_sections_tour_button")
            ) {
                Icon(
                    Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = brandTextColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Recorrido por apartados", color = brandTextColor, fontWeight = FontWeight.SemiBold)
            }
        }

        // Volver a ver la guía interactiva
        item {
            OutlinedButton(
                onClick = onReplayTutorial,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("replay_tutorial_button")
            ) {
                Icon(
                    Icons.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = brandTextColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ver guía interactiva", color = brandTextColor, fontWeight = FontWeight.SemiBold)
            }
        }

        // Cerrar sesión
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = LocalVitrinaGlass.current.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión", color = LocalVitrinaGlass.current.error, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
