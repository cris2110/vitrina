package com.example.ui.tutorial

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.VitrinaTab
import com.example.ui.theme.LocalVitrinaGlass

private data class SectionHighlight(
    val icon: ImageVector,
    val text: String
)

private data class SectionTourStep(
    val tab: VitrinaTab,
    val title: String,
    val subtitle: String,
    val description: String,
    val highlights: List<SectionHighlight>
)

private val SECTION_TOUR_STEPS = listOf(
    SectionTourStep(
        tab = VitrinaTab.PRODUCTS,
        title = "Catálogo",
        subtitle = "Tu inventario listo para vender",
        description = "Administra todos tus productos, precios, fotos y variantes desde un solo lugar.",
        highlights = listOf(
            SectionHighlight(Icons.Rounded.Inventory2, "Crea, duplica, ordena y marca artículos agotados al instante."),
            SectionHighlight(Icons.Rounded.AutoAwesome, "Importa productos desde publicaciones de Instagram con IA."),
            SectionHighlight(Icons.Rounded.Bolt, "Configura combos, precios por mayor y ofertas flash.")
        )
    ),
    SectionTourStep(
        tab = VitrinaTab.STOREFRONT,
        title = "Tienda",
        subtitle = "Así te ven tus clientes",
        description = "Explora tu tienda pública en tiempo real, con filtros, reseñas y carrito conectado a WhatsApp.",
        highlights = listOf(
            SectionHighlight(Icons.Rounded.ShoppingBag, "Tus compradores arman su carrito y envían el pedido listo por WhatsApp."),
            SectionHighlight(Icons.Rounded.LocalOffer, "Muestra descuentos automáticos, variantes y horarios o políticas."),
            SectionHighlight(Icons.Rounded.Star, "Reseñas verificadas y aviso de reposición para artículos agotados.")
        )
    ),
    SectionTourStep(
        tab = VitrinaTab.ORDERS,
        title = "Pedidos",
        subtitle = "Seguimiento y métricas",
        description = "Controla cada venta que entra por tu catálogo y haz crecer tu tienda con datos claros.",
        highlights = listOf(
            SectionHighlight(Icons.Rounded.Search, "Busca pedidos por nombre o número y filtra por estado."),
            SectionHighlight(Icons.Rounded.Chat, "Cambia estados y responde por WhatsApp o pide una reseña con un toque."),
            SectionHighlight(Icons.Rounded.TrendingUp, "Consulta tu resumen de ventas y estadísticas avanzadas (Pro/Pro+).")
        )
    ),
    SectionTourStep(
        tab = VitrinaTab.SETTINGS,
        title = "Ajustes",
        subtitle = "Marca, envíos y apariencia",
        description = "Personaliza el estilo de tu tienda, comparte tu enlace y vuelve a ver estas guías cuando quieras.",
        highlights = listOf(
            SectionHighlight(Icons.Rounded.QrCode2, "Comparte tu enlace, código QR y herramientas de crecimiento."),
            SectionHighlight(Icons.Rounded.DarkMode, "Elige entre modo claro, oscuro o automático del sistema."),
            SectionHighlight(Icons.Rounded.Settings, "Define horarios, métodos de pago, políticas y tarifas de envío.")
        )
    )
)

/**
 * Recorrido interactivo dentro de la app que muestra los 4 apartados reales
 * (Catálogo, Tienda, Pedidos y Ajustes) resaltando su pestaña en la barra inferior.
 */
@Composable
fun SectionsTourOverlay(
    currentTab: VitrinaTab,
    onSelectTab: (VitrinaTab) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVitrinaGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val primaryText = remember(primary, tokens.isDark) {
        VitrinaConfig.readableAccent(primary, tokens.isDark)
    }
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    val stepIndex = SECTION_TOUR_STEPS.indexOfFirst { it.tab == currentTab }.coerceAtLeast(0)
    val isFirst = stepIndex == 0
    val isLast = stepIndex == SECTION_TOUR_STEPS.lastIndex

    BackHandler {
        if (isFirst) {
            onFinish()
        } else {
            onSelectTab(SECTION_TOUR_STEPS[stepIndex - 1].tab)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "sections_tour_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_pulse_alpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Velo semitransparente encima del contenido real; deja la barra inferior nítida y visible.
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        if (tokens.isDark) {
                            Color.Black.copy(alpha = 0.62f)
                        } else {
                            Color(0xFF1E1318).copy(alpha = 0.40f)
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* Consume taps fuera de la tarjeta para mantener el foco en el recorrido */ }
                    )
            )
            // Deja descubierta el área exacta de la FloatingGlassTabBar (10 + 64 + 10 = 84.dp + insets).
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(84.dp)
            )
        }

        // Cabecera superior con contador y botón Saltar.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(tokens.glass3Fill)
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(100.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = primaryText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Recorrido · ${stepIndex + 1} de ${SECTION_TOUR_STEPS.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = onFinish,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(tokens.glass3Fill)
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(100.dp))
                    .testTag("sections_tour_skip")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = tokens.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Saltar",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Tarjeta explicativa flotante + flecha indicadora alineada a la pestaña activa.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassCard(
                level = GlassLevel.LEVEL_3,
                cornerRadius = 28.dp,
                accentGlow = primary,
                elevationOverride = 20.dp,
                contentPadding = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 520.dp)
                    .testTag("sections_tour_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedContent(
                        targetState = stepIndex,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(220)) + slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { dir * (it / 8) }) togetherWith
                                (fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { -dir * (it / 10) })
                        },
                        label = "sections_tour_step_content"
                    ) { index ->
                        val step = SECTION_TOUR_STEPS[index]
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(primary, primary.copy(alpha = 0.78f))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = step.tab.selectedIcon,
                                        contentDescription = step.title,
                                        tint = onPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "APARTADO ${index + 1} DE ${SECTION_TOUR_STEPS.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryText,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = tokens.textPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = step.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.textSecondary
                                    )
                                }
                            }

                            Text(
                                text = step.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.textPrimary
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                step.highlights.forEach { item ->
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tokens.glass1Fill.copy(alpha = if (tokens.isDark) 0.55f else 0.65f))
                                            .border(1.dp, tokens.glassBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = primaryText,
                                            modifier = Modifier
                                                .padding(top = 1.dp)
                                                .size(18.dp)
                                        )
                                        Text(
                                            text = item.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Indicadores de progreso interactivos por apartado.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SECTION_TOUR_STEPS.forEachIndexed { idx, step ->
                            val active = idx == stepIndex
                            val dotWidth by animateDpAsState(
                                targetValue = if (active) 24.dp else 8.dp,
                                animationSpec = spring(stiffness = 420f, dampingRatio = 0.78f),
                                label = "tour_dot_w_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(8.dp)
                                    .width(dotWidth)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(
                                        if (active) primary else tokens.textSecondary.copy(alpha = 0.35f)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelectTab(step.tab) }
                                    )
                            )
                        }
                    }

                    Text(
                        text = "Tip: también puedes tocar cualquier pestaña de abajo para verla al instante.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isFirst) {
                            OutlinedButton(
                                onClick = { onSelectTab(SECTION_TOUR_STEPS[stepIndex - 1].tab) },
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("sections_tour_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = primaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Anterior",
                                    color = primaryText,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (isLast) {
                                    onFinish()
                                } else {
                                    onSelectTab(SECTION_TOUR_STEPS[stepIndex + 1].tab)
                                }
                            },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = onPrimary
                            ),
                            modifier = Modifier
                                .weight(if (isFirst) 1f else 1.25f)
                                .height(48.dp)
                                .testTag("sections_tour_next")
                        ) {
                            Text(
                                text = if (isLast) "¡Entendido!" else "Siguiente",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Flecha inferior y anillo de enfoque sobre la pestaña seleccionada en FloatingGlassTabBar.
            val pointerColor = tokens.glass3Fill
            val tabsCount = VitrinaTab.entries.size
            val density = LocalDensity.current

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(horizontal = 6.dp)
            ) {
                val slotWidth = maxWidth / tabsCount
                val slotWidthPx = with(density) { slotWidth.toPx() }
                val offsetPx by animateFloatAsState(
                    targetValue = slotWidthPx * stepIndex,
                    animationSpec = spring(stiffness = 380f, dampingRatio = 0.82f),
                    label = "tour_pointer_offset_px"
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationX = offsetPx }
                        .width(slotWidth)
                        .height(12.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Canvas(modifier = Modifier.size(width = 22.dp, height = 10.dp)) {
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width / 2f, size.height)
                            close()
                        }
                        drawPath(path = path, color = pointerColor)
                    }
                }
            }

            // Espacio reservado exacto para la FloatingGlassTabBar (vertical = 10.dp, height = 64.dp, inner pad = 6.dp)
            Spacer(modifier = Modifier.height(6.dp))
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(64.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val slotWidth = maxWidth / tabsCount
                val slotWidthPx = with(density) { slotWidth.toPx() }
                val ringOffsetPx by animateFloatAsState(
                    targetValue = slotWidthPx * stepIndex,
                    animationSpec = spring(stiffness = 380f, dampingRatio = 0.82f),
                    label = "tour_spotlight_offset_px"
                )

                // Anillo pulsante luminoso sobre el botón activo de la barra inferior.
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = ringOffsetPx
                            scaleX = pulseScale
                            scaleY = pulseScale
                        }
                        .width(slotWidth)
                        .height(52.dp)
                        .border(
                            width = 2.5.dp,
                            color = primary.copy(alpha = pulseAlpha),
                            shape = RoundedCornerShape(26.dp)
                        )
                )

                // Zonas clicables transparentes para saltar directamente a cualquier apartado.
                Row(modifier = Modifier.fillMaxSize()) {
                    VitrinaTab.entries.forEach { tab ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelectTab(tab) }
                                )
                                .testTag("sections_tour_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}
