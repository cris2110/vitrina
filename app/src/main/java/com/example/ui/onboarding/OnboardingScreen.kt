package com.example.ui.onboarding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.data.CurrencyOption
import com.example.data.QrCodeUtils
import com.example.data.StoreProfile
import com.example.data.StoreThemeOption
import com.example.data.WhatsAppUtils
import com.example.ui.components.AmbientBlobBackground
import com.example.ui.components.AnimatedOrderSuccessCheck
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.theme.LocalVitrinaGlass
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    ownerId: String,
    isBusy: Boolean,
    onCreateStore: (StoreProfile, onDone: () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var storeName by remember { mutableStateOf("") }
    var instagram by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var brandColorHex by remember { mutableStateOf(VitrinaConfig.DEFAULT_BRAND_COLOR_HEX) }
    var themeId by remember { mutableStateOf(StoreThemeOption.MINIMAL.id) }
    var currencyCode by remember { mutableStateOf(VitrinaConfig.DEFAULT_CURRENCY_CODE) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var createdSlug by remember { mutableStateOf("") }

    val totalInputSteps = 3
    val targetBrandColor = remember(brandColorHex) { VitrinaConfig.parseHexColor(brandColorHex) }
    val brandColor by animateColorAsState(
        targetValue = targetBrandColor,
        animationSpec = tween(260),
        label = "onboarding_brand_color"
    )
    val tokens = LocalVitrinaGlass.current
    val brandTextColor = remember(brandColor, tokens.isDark) {
        VitrinaConfig.readableAccent(brandColor, tokens.isDark)
    }
    val brandOnColor = remember(brandColor) {
        VitrinaConfig.contrastContentColor(brandColor)
    }

    BackHandler(enabled = step in 1..2) {
        validationError = null
        step--
    }

    AmbientBlobBackground(accentColor = brandColor) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Header superior con progreso
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (step in 1..2) {
                        IconButton(
                            onClick = {
                                validationError = null
                                step--
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    } else {
                        Text(
                            text = VitrinaConfig.APP_NAME,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (step < 3) {
                        TextButton(onClick = onSignOut) {
                            Text("Salir", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (step < 3) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(totalInputSteps) { idx ->
                            val active = idx <= step
                            val barColor by animateColorAsState(
                                targetValue = if (active) brandColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
                                animationSpec = tween(240),
                                label = "onboarding_bar_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(barColor)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val dir = if (targetState >= initialState) 1 else -1
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { dir * (it / 5) }) togetherWith
                            (fadeOut(tween(170)) +
                                slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -dir * (it / 6) })
                    },
                    label = "onboarding_step"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            level = GlassLevel.LEVEL_1,
                            cornerRadius = 28.dp,
                            contentPadding = 22.dp
                        ) {
                            Column {
                                Text(
                                    text = "Paso 1 de 3",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brandTextColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "¿Cómo se llama tu tienda?",
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Con esto creamos tu enlace único para la bio de Instagram.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                OutlinedTextField(
                                    value = storeName,
                                    onValueChange = {
                                        storeName = it.take(60)
                                        validationError = null
                                    },
                                    label = { Text("Nombre de la tienda") },
                                    placeholder = { Text("Ej. Casa Vela, Luna Joyería") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_store_name_input")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                val previewSlug = WhatsAppUtils.slugify(storeName)
                                Text(
                                    text = "Tu enlace: ${VitrinaConfig.displayStorePath(previewSlug)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brandTextColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedTextField(
                                    value = description,
                                    onValueChange = { description = it.take(280) },
                                    label = { Text("Descripción corta (opcional)") },
                                    placeholder = { Text("Ej. Velas artesanales hechas en casa") },
                                    minLines = 2,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                ValidationText(validationError)
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        if (storeName.trim().length < 2) {
                                            validationError = "Escribe al menos 2 letras para tu tienda."
                                        } else {
                                            validationError = null
                                            step = 1
                                        }
                                    },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOnColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("onboarding_next_button")
                                ) {
                                    Text("Continuar", fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        1 -> GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            level = GlassLevel.LEVEL_1,
                            cornerRadius = 28.dp,
                            contentPadding = 22.dp
                        ) {
                            Column {
                                Text(
                                    text = "Paso 2 de 3",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brandTextColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tus canales de contacto",
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Los pedidos llegarán ordenados a este WhatsApp con un solo toque.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                OutlinedTextField(
                                    value = instagram,
                                    onValueChange = { instagram = it.take(40) },
                                    label = { Text("Usuario de Instagram") },
                                    placeholder = { Text("@casavela.shop") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_instagram_input")
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedTextField(
                                    value = whatsapp,
                                    onValueChange = {
                                        whatsapp = it.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(20)
                                        validationError = null
                                    },
                                    label = { Text("WhatsApp con código de país") },
                                    placeholder = { Text("5215512345678") },
                                    supportingText = { Text("Solo números con código (ej. 52 México, 57 Colombia, 54 Argentina).") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_whatsapp_input")
                                )
                                ValidationText(validationError)
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        val digits = WhatsAppUtils.cleanPhone(whatsapp)
                                        if (digits.length < 7) {
                                            validationError = "Ingresa al menos 7 dígitos con código de país."
                                        } else {
                                            validationError = null
                                            step = 2
                                        }
                                    },
                                    shape = RoundedCornerShape(100.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOnColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("onboarding_next_step2")
                                ) {
                                    Text("Continuar", fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        2 -> GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            level = GlassLevel.LEVEL_1,
                            cornerRadius = 28.dp,
                            contentPadding = 22.dp
                        ) {
                            Column {
                                Text(
                                    text = "Paso 3 de 3",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brandTextColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Dale tu estilo",
                                    style = MaterialTheme.typography.headlineLarge
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Color principal de tu marca",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VitrinaConfig.brandColorSwatches.forEach { (hex, label) ->
                                        val swatch = VitrinaConfig.parseHexColor(hex)
                                        val selected = hex.equals(brandColorHex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(
                                                    width = if (selected) 3.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.onBackground else (if (LocalVitrinaGlass.current.isDark) Color.White.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline),
                                                    shape = CircleShape
                                                )
                                                .clickable { brandColorHex = hex },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = label,
                                                    tint = VitrinaConfig.contrastContentColor(swatch),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = "Tema de tu tienda",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StoreThemeOption.entries.forEach { option ->
                                        val selected = themeId == option.id
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(
                                                    if (selected) brandColor else MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (selected) brandColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                                    shape = RoundedCornerShape(100.dp)
                                                )
                                                .clickable { themeId = option.id }
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) brandOnColor else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = "Moneda de tus precios",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CurrencyOption.entries.forEach { currency ->
                                        val selected = currencyCode == currency.code
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(
                                                    if (selected) brandColor else MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (selected) brandColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                                    shape = RoundedCornerShape(100.dp)
                                                )
                                                .clickable { currencyCode = currency.code }
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            Text(
                                                text = "${currency.code} (${currency.symbol})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) brandOnColor else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(22.dp))
                                Button(
                                    onClick = {
                                        val slug = WhatsAppUtils.slugify(storeName)
                                        val profile = StoreProfile(
                                            ownerId = ownerId,
                                            name = storeName.trim(),
                                            slug = slug,
                                            description = description.trim(),
                                            instagramHandle = WhatsAppUtils.cleanInstagram(instagram),
                                            whatsappNumber = WhatsAppUtils.cleanPhone(whatsapp),
                                            brandColorHex = brandColorHex,
                                            themeId = themeId,
                                            currencyCode = currencyCode,
                                            deliveryOptions = VitrinaConfig.defaultDeliveryOptions,
                                            plan = "free"
                                        )
                                        createdSlug = slug
                                        onCreateStore(profile) {
                                            step = 3
                                        }
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(100.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOnColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("onboarding_create_store_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = brandOnColor,
                                            strokeWidth = 2.5.dp
                                        )
                                    } else {
                                        Text("Crear mi tienda gratis", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        else -> {
                            val slug = createdSlug.ifBlank { WhatsAppUtils.slugify(storeName) }
                            val url = VitrinaConfig.storeUrl(slug)
                            val qrBitmap = remember(url, brandColorHex) {
                                QrCodeUtils.generateQrBitmap(url, 480, brandColorHex)
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                level = GlassLevel.LEVEL_1,
                                cornerRadius = 28.dp,
                                contentPadding = 24.dp
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnimatedOrderSuccessCheck(accentColor = brandColor)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "¡Tu enlace está listo!",
                                        style = MaterialTheme.typography.headlineLarge,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = VitrinaConfig.displayStorePath(slug),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = brandTextColor,
                                        textAlign = TextAlign.Center
                                    )

                                    if (qrBitmap != null) {
                                        Spacer(modifier = Modifier.height(18.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(180.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(Color.White)
                                                .padding(12.dp)
                                        ) {
                                            Image(
                                                bitmap = qrBitmap.asImageBitmap(),
                                                contentDescription = "Código QR de tu tienda",
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("Enlace Vitrina", url))
                                                Toast.makeText(context, "Enlace copiado para tu bio de Instagram", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(100.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOnColor),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Copiar bio", maxLines = 1)
                                        }
                                        if (qrBitmap != null) {
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        val res = QrCodeUtils.saveQrToGallery(context, qrBitmap, slug)
                                                        Toast.makeText(
                                                            context,
                                                            if (res.isSuccess) "QR guardado en Galería" else "No se pudo guardar el QR",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                },
                                                shape = RoundedCornerShape(100.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Bajar QR", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ValidationText(error: String?) {
    if (!error.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = error,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}
