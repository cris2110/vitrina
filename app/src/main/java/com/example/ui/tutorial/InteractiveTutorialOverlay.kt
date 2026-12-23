package com.example.ui.tutorial

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.data.WhatsAppUtils
import com.example.ui.components.AmbientBlobBackground
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.springClickable
import com.example.ui.theme.LocalVitrinaGlass
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.WhatsAppGreenDark
import kotlinx.coroutines.launch

private const val TUTORIAL_PAGE_COUNT = 5

/**
 * Guía básica e interactiva de primer inicio para Vitrina.
 * Cada paso incluye una mini-interacción real para que el usuario pruebe el flujo.
 */
@Composable
fun InteractiveTutorialOverlay(
    onFinish: () -> Unit
) {
    val tokens = LocalVitrinaGlass.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { TUTORIAL_PAGE_COUNT })

    val isLastPage = pagerState.currentPage == TUTORIAL_PAGE_COUNT - 1

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onFinish()
        }
    }

    AmbientBlobBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Barra superior: marca + paso + Saltar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            tokens.goldAccent
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Guía rápida",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Paso ${pagerState.currentPage + 1} de $TUTORIAL_PAGE_COUNT",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text(
                            text = if (isLastPage) "Cerrar" else "Saltar",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Carrusel interactivo
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    pageSpacing = 14.dp
                ) { page ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        when (page) {
                            0 -> WelcomeTutorialStep()
                            1 -> CatalogAiTutorialStep()
                            2 -> ThemePersonalizeTutorialStep()
                            3 -> WhatsAppOrderTutorialStep()
                            4 -> GrowthToolsTutorialStep()
                        }
                    }
                }

                // Indicadores en píldora + controles Atrás / Siguiente
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(TUTORIAL_PAGE_COUNT) { idx ->
                            val active = pagerState.currentPage == idx
                            val width by animateDpAsState(
                                targetValue = if (active) 28.dp else 8.dp,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
                                label = "tutorial_dot_w_$idx"
                            )
                            val color by animateColorAsState(
                                targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f),
                                animationSpec = tween(220),
                                label = "tutorial_dot_c_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(idx) }
                                    }
                                    .padding(vertical = 12.dp, horizontal = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(width)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(visible = pagerState.currentPage > 0) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                },
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier.height(52.dp).testTag("tutorial_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Anterior",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Atrás")
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastPage) {
                                    onFinish()
                                } else {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                            },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag(if (isLastPage) "tutorial_finish_button" else "tutorial_next_button")
                        ) {
                            Text(
                                text = if (isLastPage) "¡Empezar a vender!" else "Siguiente",
                                fontWeight = FontWeight.Bold
                            )
                            if (!isLastPage) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialStepHeader(
    badge: String,
    title: String,
    subtitle: String
) {
    val tokens = LocalVitrinaGlass.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        GlassBadge(
            text = badge,
            backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            contentColor = MaterialTheme.colorScheme.primary
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = tokens.textSecondary
        )
    }
}

/**
 * Paso 1: Dos caras de Vitrina (panel del vendedor vs. tienda pública).
 */
@Composable
private fun WelcomeTutorialStep() {
    var previewAsBuyer by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TutorialStepHeader(
            badge = "BIENVENIDO",
            title = "Tu catálogo listo en 10 minutos",
            subtitle = "Un solo enlace para tu bio de Instagram: tus clientes eligen sin crear cuenta y te escriben directo a WhatsApp."
        )

        GlassCard(
            level = GlassLevel.LEVEL_2,
            cornerRadius = 28.dp,
            contentPadding = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(100.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(false to "Tú (Vendedor)", true to "Tu cliente").forEach { (isBuyer, label) ->
                        val selected = previewAsBuyer == isBuyer
                        val bg by animateColorAsState(
                            targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            animationSpec = tween(220),
                            label = "welcome_toggle_bg_$isBuyer"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(bg)
                                .springClickable { previewAsBuyer = isBuyer },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = previewAsBuyer,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically { it / 5 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically { -it / 5 })
                    },
                    label = "welcome_preview_content"
                ) { asBuyer ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!asBuyer) {
                            MiniFeatureLine(Icons.Rounded.AutoAwesome, "Sube fotos o pega tu post de Instagram para crear borradores con IA.")
                            MiniFeatureLine(Icons.Rounded.Schedule, "Ve pedidos nuevos arriba y mide cuánto tardas en responder.")
                            MiniFeatureLine(Icons.Rounded.PictureAsPdf, "Envía comprobantes PDF y comparte tu QR en un toque.")
                        } else {
                            MiniFeatureLine(Icons.Rounded.Storefront, "Entra desde tu bio de Instagram sin descargar nada ni crear cuenta.")
                            MiniFeatureLine(Icons.Rounded.Add, "Elige tallas, colores, combos o aprovecha ofertas flash.")
                            MiniFeatureLine(Icons.Rounded.Chat, "Envía el pedido ya ordenado directo a tu WhatsApp.")
                        }
                    }
                }
            }
        }

        Text(
            text = "Toca las pestañas de arriba para probar ambas vistas",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * Paso 2: Simulación interactiva de borrador creado con IA desde Instagram.
 */
@Composable
private fun CatalogAiTutorialStep() {
    var useAi by remember { mutableStateOf(true) }
    var approved by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TutorialStepHeader(
            badge = "PASO 1 · CATÁLOGO",
            title = "Agrega productos o importa con IA",
            subtitle = "Pega el texto de tu publicación de Instagram y la foto: la IA ordena el borrador y marca en amarillo lo que debes revisar."
        )

        GlassCard(
            level = GlassLevel.LEVEL_2,
            cornerRadius = 28.dp,
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModePill(
                        label = "Importar IG (IA)",
                        selected = useAi,
                        onClick = { useAi = true; approved = false },
                        modifier = Modifier.weight(1f)
                    )
                    ModePill(
                        label = "Carga manual",
                        selected = !useAi,
                        onClick = { useAi = false; approved = false },
                        modifier = Modifier.weight(1f)
                    )
                }

                GlassCard(
                    level = GlassLevel.LEVEL_1,
                    cornerRadius = 20.dp,
                    contentPadding = 14.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (useAi) "Borrador detectado: Vela Vainilla" else "Vela Artesanal Vainilla",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (useAi) "Categoría: Velas y decoración · 2 colores" else "Hasta 5 fotos · Variantes y stock",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$14",
                                style = PriceTextStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (useAi) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LocalVitrinaGlass.current.warning.copy(alpha = 0.18f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = LocalVitrinaGlass.current.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Revisar: confirma precio exacto y stock disponible.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Button(
                            onClick = { approved = !approved },
                            shape = RoundedCornerShape(100.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (approved) LocalVitrinaGlass.current.success else MaterialTheme.colorScheme.primary,
                                contentColor = if (approved) VitrinaConfig.contrastContentColor(LocalVitrinaGlass.current.success) else MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            AnimatedContent(
                                targetState = approved,
                                transitionSpec = { (fadeIn() + scaleIn()) togetherWith (fadeOut() + scaleOut()) },
                                label = "tutorial_approve_btn"
                            ) { isDone ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (isDone) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = if (isDone) "¡Publicado en tu catálogo!" else "Toca para aprobar ejemplo",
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
}

/**
 * Paso 3: Selector en vivo de color de marca y estilo de tienda pública.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePersonalizeTutorialStep() {
    val swatches = remember {
        listOf(
            Color(0xFFFF6B4A) to "Coral",
            Color(0xFFE09F3E) to "Dorado",
            Color(0xFF10B981) to "Esmeralda",
            Color(0xFF6366F1) to "Índigo"
        )
    }
    var selectedSwatch by remember { mutableIntStateOf(0) }
    var darkPreview by remember { mutableStateOf(false) }
    val brandColor by animateColorAsState(swatches[selectedSwatch].first, tween(260), label = "tut_brand_color")
    val previewBg by animateColorAsState(if (darkPreview) Color(0xFF1B1212) else Color(0xFFFFF8F5), tween(260), label = "tut_preview_bg")
    val previewText by animateColorAsState(if (darkPreview) Color(0xFFFFF4F0) else Color(0xFF2A1614), tween(260), label = "tut_preview_text")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TutorialStepHeader(
            badge = "PASO 2 · TU MARCA",
            title = "Personaliza tu tienda pública",
            subtitle = "Elige tu color principal y un estilo visual. Así la verán tus compradores cuando abran el enlace de tu bio."
        )

        // Vista previa en vivo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(previewBg)
                .border(1.dp, LocalVitrinaGlass.current.glassBorder, RoundedCornerShape(28.dp))
                .padding(18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(brandColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "MT",
                        color = VitrinaConfig.contrastContentColor(brandColor),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text("Mi Tienda Bonita", color = previewText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = VitrinaConfig.displayStorePath("mi-tienda"),
                    color = VitrinaConfig.readableAccent(brandColor, darkPreview),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(brandColor)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        "Pedir por WhatsApp",
                        color = VitrinaConfig.contrastContentColor(brandColor),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Controles interactivos
        GlassCard(cornerRadius = 22.dp, contentPadding = 14.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = VitrinaConfig.readableAccent(brandColor, LocalVitrinaGlass.current.isDark),
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Prueba un color:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.forEachIndexed { idx, (color, label) ->
                        val active = idx == selectedSwatch
                        val scale by animateFloatAsState(if (active) 1.06f else 1f, spring(stiffness = 420f), label = "swatch_$idx")
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .graphicsLayer { scaleX = scale; scaleY = scale }
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (active) color.copy(alpha = 0.16f) else Color.Transparent)
                                .border(1.dp, if (active) color else LocalVitrinaGlass.current.glassBorder, RoundedCornerShape(100.dp))
                                .springClickable { selectedSwatch = idx }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(color))
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ModePill("Estilo claro", !darkPreview, { darkPreview = false }, Modifier.weight(1f))
                    ModePill("Lujo oscuro", darkPreview, { darkPreview = true }, Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Paso 4: Carrito interactivo con combo/mayoreo y vista previa del mensaje de WhatsApp.
 */
@Composable
private fun WhatsAppOrderTutorialStep() {
    var qty by remember { mutableIntStateOf(2) }
    var showMsg by remember { mutableStateOf(false) }
    val unitPrice = 10.0
    val rawSubtotal = unitPrice * qty
    val discount = if (qty >= 3) 4.0 * (qty / 3) else 0.0
    val total = rawSubtotal - discount

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TutorialStepHeader(
            badge = "PASO 3 · PEDIDOS",
            title = "Pedidos claros directo a tu WhatsApp",
            subtitle = "El carrito aplica combos y precios por mayor automáticamente. Sin pagos obligatorios en la app: cobras como siempre."
        )

        GlassCard(
            level = GlassLevel.LEVEL_2,
            cornerRadius = 28.dp,
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pulsera dorada", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (qty >= 3) "¡Promo 3×$26 aplicada!" else "Agrega 1 más para activar combo",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (qty >= 3) LocalVitrinaGlass.current.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        IconButton(onClick = { if (qty > 1) qty--; showMsg = false }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Quitar uno", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "$qty",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(onClick = { if (qty < 6) qty++; showMsg = false }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Sumar uno", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total estimado", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = WhatsAppUtils.formatMoney(total, "USD"),
                        style = PriceTextStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick = { showMsg = !showMsg },
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreenDark, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showMsg) "Ocultar mensaje" else "Ver mensaje de ejemplo", fontWeight = FontWeight.Bold)
                }

                AnimatedVisibility(visible = showMsg) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WhatsAppGreenDark.copy(alpha = 0.12f))
                            .border(1.dp, WhatsAppGreenDark.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = buildString {
                                append("¡Hola! Quiero hacer este pedido (#1042):\n")
                                append("• $qty × Pulsera dorada\n")
                                if (discount > 0.0) append("Descuento combo: -${WhatsAppUtils.formatMoney(discount, "USD")}\n")
                                append("Total: ${WhatsAppUtils.formatMoney(total, "USD")}\n")
                                append("Entrega: Envío a domicilio")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Paso 5: Explorador interactivo de herramientas de venta (alertas, PDF, reseñas, lista de espera).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GrowthToolsTutorialStep() {
    val tools = remember {
        listOf(
            Triple("Alertas", Icons.Rounded.Schedule, "Los pedidos sin responder suben arriba con contador ámbar/rojo y horario de silencio para descansar."),
            Triple("PDF", Icons.Rounded.PictureAsPdf, "Genera un comprobante PDF con el color de tu marca y aviso claro de que no es factura fiscal."),
            Triple("Reseñas", Icons.Rounded.Verified, "Al entregar un pedido generas un código único para recibir reseñas reales con foto y sello de compra verificada."),
            Triple("Agotados", Icons.Rounded.NotificationsActive, "Cuando un producto se agota, tus clientes dejan su WhatsApp y les avisas 1 a 1 al reponer stock.")
        )
    }
    var activeIdx by remember { mutableIntStateOf(0) }
    val active = tools[activeIdx]

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        TutorialStepHeader(
            badge = "PASO 4 · CRECE",
            title = "Herramientas para vender más",
            subtitle = "Todo integrado desde Pedidos y Ajustes. Toca cada botón para conocerlo:"
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tools.forEachIndexed { idx, (label, icon, _) ->
                val selected = idx == activeIdx
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else LocalVitrinaGlass.current.glass1Fill)
                        .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else LocalVitrinaGlass.current.glassBorder, RoundedCornerShape(100.dp))
                        .springClickable { activeIdx = idx }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        GlassCard(
            level = GlassLevel.LEVEL_2,
            cornerRadius = 24.dp,
            contentPadding = 18.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = active,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically { it / 5 }) togetherWith
                        (fadeOut(tween(140)) + slideOutVertically { -it / 5 })
                },
                label = "growth_tool_detail"
            ) { (title, icon, desc) ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = LocalVitrinaGlass.current.goldAccent, modifier = Modifier.size(16.dp))
            Text(
                text = "Puedes volver a ver esta guía en Ajustes cuando quieras.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MiniFeatureLine(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LocalVitrinaGlass.current.glass1Fill)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else LocalVitrinaGlass.current.glass1Fill,
        animationSpec = tween(200),
        label = "mode_pill_bg_$label"
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(bg)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else LocalVitrinaGlass.current.glassBorder, RoundedCornerShape(100.dp))
            .springClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
