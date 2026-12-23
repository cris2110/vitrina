package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.config.VitrinaConfig
import com.example.data.ImageStorageUtils
import com.example.ui.theme.BlobCoral
import com.example.ui.theme.BlobGold
import com.example.ui.theme.BlobPeach
import com.example.ui.theme.BlobRose
import com.example.ui.theme.LocalVitrinaGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class GlassLevel { LEVEL_1, LEVEL_2, LEVEL_3 }

/**
 * Fondo vivo con 4 manchas desenfocadas (coral, durazno, rosa, dorado) en movimiento lento (34 s).
 * Nunca es un fondo plano; da profundidad real a las superficies de vidrio esmerilado.
 */
@Composable
fun AmbientBlobBackground(
    accentColor: Color = BlobCoral,
    baseColor: Color? = null,
    isDarkOverride: Boolean? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalVitrinaGlass.current
    val isDark = isDarkOverride ?: glass.isDark
    val resolvedBase = baseColor ?: glass.baseBackground

    val infiniteTransition = rememberInfiniteTransition(label = "vitrina_ambient_blobs")
    val phaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blob_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(resolvedBase)
            .drawBehind {
                // Lectura diferida: solo ejecuta la fase Draw, sin recomponer el árbol
                val phase = phaseState.value
                val w = size.width
                val h = size.height
                val alphaFactor = if (isDark) 0.13f else 0.34f

                val c1 = Offset(
                    x = w * (0.18f + 0.14f * cos(phase)),
                    y = h * (0.16f + 0.08f * sin(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = alphaFactor), Color.Transparent),
                        center = c1,
                        radius = w * 0.85f
                    ),
                    center = c1,
                    radius = w * 0.85f
                )

                val c2 = Offset(
                    x = w * (0.86f + 0.10f * sin(phase * 0.8f)),
                    y = h * (0.34f + 0.12f * cos(phase * 0.9f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BlobPeach.copy(alpha = alphaFactor * 0.95f), Color.Transparent),
                        center = c2,
                        radius = w * 0.78f
                    ),
                    center = c2,
                    radius = w * 0.78f
                )

                val c3 = Offset(
                    x = w * (0.28f + 0.15f * sin(phase * 0.7f + 1.4f)),
                    y = h * (0.82f + 0.09f * cos(phase * 0.6f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BlobRose.copy(alpha = alphaFactor * 0.80f), Color.Transparent),
                        center = c3,
                        radius = w * 0.82f
                    ),
                    center = c3,
                    radius = w * 0.82f
                )

                val c4 = Offset(
                    x = w * (0.78f + 0.12f * cos(phase * 0.5f + 2.1f)),
                    y = h * (0.88f + 0.06f * sin(phase * 0.7f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(BlobGold.copy(alpha = alphaFactor * 0.72f), Color.Transparent),
                        center = c4,
                        radius = w * 0.72f
                    ),
                    center = c4,
                    radius = w * 0.72f
                )
            },
        content = content
    )
}

/**
 * Superficie estilo vidrio esmerilado iOS con borde de 1px, brillo interno superior y sombra coral suave.
 */
fun Modifier.glassSurface(
    level: GlassLevel = GlassLevel.LEVEL_1,
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp? = null,
    overrideFill: Color? = null,
    overrideBorder: Color? = null,
    accentGlow: Color? = null
): Modifier = composed {
    val tokens = LocalVitrinaGlass.current
    val fill = overrideFill ?: when (level) {
        GlassLevel.LEVEL_1 -> tokens.glass1Fill
        GlassLevel.LEVEL_2 -> tokens.glass2Fill
        GlassLevel.LEVEL_3 -> tokens.glass3Fill
    }
    val borderColor = overrideBorder ?: tokens.glassBorder
    val resolvedElevation = elevation ?: when (level) {
        GlassLevel.LEVEL_1 -> 10.dp
        GlassLevel.LEVEL_2 -> 16.dp
        GlassLevel.LEVEL_3 -> 22.dp
    }
    val resolvedShadowColor = accentGlow?.copy(alpha = if (tokens.isDark) 0.34f else 0.22f) ?: tokens.coralShadow

    val borderBrush = remember(tokens, borderColor, accentGlow) {
        val rimHighlight = tokens.innerHighlight.copy(alpha = if (tokens.isDark) 0.38f else 0.96f)
        val midRim = accentGlow?.copy(alpha = if (tokens.isDark) 0.38f else 0.28f) ?: borderColor
        val bottomRim = if (tokens.isDark) {
            Color.White.copy(alpha = 0.12f)
        } else {
            (accentGlow ?: tokens.coralShadow).copy(alpha = 0.16f)
        }
        Brush.linearGradient(
            colors = listOf(rimHighlight, midRim, bottomRim)
        )
    }
    val fillBrush = remember(fill, tokens.isDark) {
        Brush.linearGradient(
            colors = listOf(
                fill.copy(alpha = (fill.alpha + if (tokens.isDark) 0.06f else 0.14f).coerceAtMost(0.98f)),
                fill,
                fill.copy(alpha = (fill.alpha - 0.02f).coerceAtLeast(if (tokens.isDark) 0.80f else 0.50f))
            )
        )
    }
    val topHighlightBrush = remember(tokens.innerHighlight) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                tokens.innerHighlight.copy(alpha = if (tokens.isDark) 0.34f else 0.95f),
                Color.Transparent
            )
        )
    }
    val bottomRefractionBrush = remember(tokens.isDark, accentGlow) {
        val tint = if (tokens.isDark) Color.White.copy(alpha = 0.09f)
        else (accentGlow ?: Color.White).copy(alpha = 0.35f)
        Brush.horizontalGradient(
            colors = listOf(Color.Transparent, tint, Color.Transparent)
        )
    }
    val sheenColor = remember(tokens.isDark, accentGlow) {
        if (tokens.isDark) {
            (accentGlow ?: Color.White).copy(alpha = 0.075f)
        } else {
            Color.White.copy(alpha = 0.36f)
        }
    }

    this
        .shadow(
            elevation = resolvedElevation,
            shape = shape,
            ambientColor = resolvedShadowColor,
            spotColor = resolvedShadowColor
        )
        .clip(shape)
        .background(brush = fillBrush)
        .drawWithContent {
            // Resplandor especular diagonal suave en la esquina superior izquierda
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(sheenColor, Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.08f),
                    radius = size.maxDimension * 0.72f
                ),
                center = Offset(size.width * 0.16f, size.height * 0.08f),
                radius = size.maxDimension * 0.72f
            )
            // Tinte sutil de refracción inferior derecha cuando hay acento
            if (accentGlow != null) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentGlow.copy(alpha = if (tokens.isDark) 0.14f else 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.96f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.96f),
                    radius = size.maxDimension * 0.55f
                )
            }
            drawContent()
            // Brillo interno superior tipo borde de vidrio biselado
            drawLine(
                brush = topHighlightBrush,
                start = Offset(x = size.width * 0.08f, y = 1.5f),
                end = Offset(x = size.width * 0.92f, y = 1.5f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )
            // Refracción sutil en el borde inferior
            drawLine(
                brush = bottomRefractionBrush,
                start = Offset(x = size.width * 0.16f, y = size.height - 1.2f),
                end = Offset(x = size.width * 0.84f, y = size.height - 1.2f),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round
            )
        }
        .border(width = 1.dp, brush = borderBrush, shape = shape)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.LEVEL_1,
    cornerRadius: Dp = 24.dp,
    fillOverride: Color? = null,
    borderOverride: Color? = null,
    accentGlow: Color? = null,
    elevationOverride: Dp? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .glassSurface(
                level = level,
                shape = RoundedCornerShape(cornerRadius),
                elevation = elevationOverride,
                overrideFill = fillOverride,
                overrideBorder = borderOverride,
                accentGlow = accentGlow
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Tarjeta de vidrio esmerilado interactiva con respuesta física en GPU:
 * escala con resorte, elevación dinámica de sombra, sutil resplandor especular y feedback háptico al pulsar.
 */
@Composable
fun InteractiveGlassCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    level: GlassLevel = GlassLevel.LEVEL_1,
    cornerRadius: Dp = 24.dp,
    restingElevation: Dp? = null,
    pressedElevation: Dp? = null,
    fillOverride: Color? = null,
    borderOverride: Color? = null,
    accentGlow: Color? = null,
    contentPadding: Dp = 16.dp,
    hapticOnPress: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val tokens = LocalVitrinaGlass.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(pressed) {
        if (pressed && enabled && hapticOnPress) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val baseElevation = restingElevation ?: when (level) {
        GlassLevel.LEVEL_1 -> 10.dp
        GlassLevel.LEVEL_2 -> 16.dp
        GlassLevel.LEVEL_3 -> 22.dp
    }
    val targetPressedElevation = pressedElevation ?: (baseElevation + 12.dp)
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled) 0.962f else 1f,
        animationSpec = spring(
            dampingRatio = if (pressed) 0.72f else 0.62f,
            stiffness = if (pressed) 540f else 380f
        ),
        label = "interactive_glass_scale"
    )
    val elevationState = animateDpAsState(
        targetValue = if (pressed && enabled) targetPressedElevation else baseElevation,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "interactive_glass_elevation"
    )
    val translateYState = animateDpAsState(
        targetValue = if (pressed && enabled) (-2.5).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f),
        label = "interactive_glass_lift_y"
    )
    val sheenAlphaState = animateFloatAsState(
        targetValue = if (pressed && enabled) (if (tokens.isDark) 0.11f else 0.22f) else 0f,
        animationSpec = tween(durationMillis = if (pressed) 120 else 240, easing = FastOutSlowInEasing),
        label = "interactive_glass_sheen"
    )

    val resolvedShadowColor = accentGlow?.copy(
        alpha = if (tokens.isDark) 0.40f else 0.28f
    ) ?: tokens.coralShadow

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
                translationY = with(density) { translateYState.value.toPx() }
                shadowElevation = with(density) { elevationState.value.toPx() }
                this.shape = shape
                ambientShadowColor = resolvedShadowColor
                spotShadowColor = resolvedShadowColor
                clip = false
            }
            .glassSurface(
                level = level,
                shape = shape,
                elevation = 0.dp,
                overrideFill = fillOverride,
                overrideBorder = borderOverride,
                accentGlow = accentGlow
            )
            .drawWithContent {
                drawContent()
                val sheen = sheenAlphaState.value
                if (sheen > 0.005f) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = sheen),
                                Color.White.copy(alpha = sheen * 0.28f),
                                Color.Transparent
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        )
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Feedback táctil estilo iOS: se reduce a scale(0.97) al presionar y regresa con resorte.
 */
fun Modifier.springClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(stiffness = 560f, dampingRatio = 0.72f),
        label = "spring_press_scale"
    )
    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun ProductPhoto(
    photoRef: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp
) {
    val drawableRes = ImageStorageUtils.resolveDrawableRes(photoRef)
    val model = ImageStorageUtils.resolveCoilModel(photoRef)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)),
        contentAlignment = Alignment.Center
    ) {
        when {
            drawableRes != null -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            model != null -> {
                AsyncImage(
                    model = model,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

enum class VitrinaTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PRODUCTS("Catálogo", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2, "tab_products"),
    STOREFRONT("Tienda", Icons.Rounded.Storefront, Icons.Outlined.Storefront, "tab_storefront"),
    ORDERS("Pedidos", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "tab_orders"),
    SETTINGS("Ajustes", Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings")
}

/**
 * Tab bar inferior flotante de vidrio con píldora deslizante animada (respetando navigationBarsPadding).
 */
@Composable
fun FloatingGlassTabBar(
    selectedTab: VitrinaTab,
    newOrdersCount: Int,
    cartItemCount: Int,
    onSelectTab: (VitrinaTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = VitrinaTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val tokens = LocalVitrinaGlass.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .glassSurface(
                    level = GlassLevel.LEVEL_2,
                    shape = RoundedCornerShape(32.dp),
                    elevation = 14.dp
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val slotWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) { slotWidth.toPx() }
            val pillOffsetPx = animateFloatAsState(
                targetValue = slotWidthPx * selectedIndex,
                animationSpec = spring(stiffness = 380f, dampingRatio = 0.82f),
                label = "tab_pill_offset_px"
            )

            // Píldora deslizante movida en GPU (sin relayout)
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = pillOffsetPx.value }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        MaterialTheme.colorScheme.primary.copy(
                            alpha = if (tokens.isDark) 0.24f else 0.14f
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.26f),
                        shape = RoundedCornerShape(26.dp)
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val selected = tab == selectedTab
                    val badgeCount = when (tab) {
                        VitrinaTab.ORDERS -> newOrdersCount
                        VitrinaTab.STOREFRONT -> cartItemCount
                        else -> 0
                    }
                    val tint = androidx.compose.animation.animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "tab_tint_${tab.name}"
                    )
                    val iconScale = animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
                        label = "tab_icon_scale_${tab.name}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .testTag(tab.testTag)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    val s = iconScale.value
                                    scaleX = s
                                    scaleY = s
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = tint.value,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 8.dp, y = (-5).dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint.value,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Skeleton con brillo suave en vez de rueda de carga.
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp
) {
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val shiftState = infinite.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val highlight = Color.White.copy(alpha = if (LocalVitrinaGlass.current.isDark) 0.14f else 0.72f)

    Canvas(modifier = modifier.clip(RoundedCornerShape(cornerRadius))) {
        val startX = size.width * shiftState.value
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(startX, 0f),
                end = Offset(startX + size.width * 0.6f, size.height)
            ),
            cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
        )
    }
}

/**
 * Check animado que se dibuja con partículas sutiles al enviar un pedido por WhatsApp.
 */
@Composable
fun AnimatedOrderSuccessCheck(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val particleProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
        particleProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
        )
    }

    Box(modifier = modifier.size(116.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val circleRadius = size.minDimension * 0.36f

            // Partículas sutiles
            val p = particleProgress.value
            if (p > 0f && p < 1f) {
                val particleAlpha = (1f - p) * 0.85f
                val count = 8
                for (i in 0 until count) {
                    val angle = (2 * PI * i / count).toFloat()
                    val dist = circleRadius * (1.15f + p * 0.55f)
                    val dotPos = Offset(
                        center.x + cos(angle) * dist,
                        center.y + sin(angle) * dist
                    )
                    val color = if (i % 2 == 0) accentColor else BlobGold
                    drawCircle(
                        color = color.copy(alpha = particleAlpha),
                        radius = (5.dp.toPx()) * (1f - p * 0.5f),
                        center = dotPos
                    )
                }
            }

            // Círculo principal
            drawCircle(
                color = accentColor.copy(alpha = 0.16f),
                radius = circleRadius * 1.15f * progress.value,
                center = center
            )
            drawCircle(
                color = accentColor,
                radius = circleRadius * (0.6f + 0.4f * progress.value),
                center = center
            )

            // Trazo de check animado
            val checkPath = Path().apply {
                moveTo(center.x - circleRadius * 0.42f, center.y + circleRadius * 0.02f)
                lineTo(center.x - circleRadius * 0.12f, center.y + circleRadius * 0.34f)
                lineTo(center.x + circleRadius * 0.44f, center.y - circleRadius * 0.28f)
            }
            val pm = PathMeasure()
            pm.setPath(checkPath, false)
            val segment = Path()
            pm.getSegment(0f, pm.length * progress.value, segment, true)
            drawPath(
                path = segment,
                color = VitrinaConfig.contrastContentColor(accentColor),
                style = Stroke(
                    width = 4.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
fun GlassBadge(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.White.copy(alpha = 0.34f)
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(100.dp),
        modifier = modifier
            .border(width = 0.8.dp, color = borderColor, shape = RoundedCornerShape(100.dp))
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
