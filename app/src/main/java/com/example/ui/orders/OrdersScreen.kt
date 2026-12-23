package com.example.ui.orders

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.config.VitrinaPlans
import com.example.data.OrderNotificationHelper
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.PdfReceiptGenerator
import com.example.data.PricingCalculator
import com.example.data.StoreProfile
import com.example.data.WhatsAppUtils
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.InteractiveGlassCard
import com.example.ui.components.ShimmerBox
import com.example.ui.components.glassSurface
import com.example.ui.components.springClickable
import com.example.ui.theme.LocalVitrinaGlass
import com.example.ui.theme.PriceTextStyle
import com.example.ui.theme.WhatsAppGreenDark
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun OrdersScreen(
    store: StoreProfile,
    ordersState: UiState<List<OrderRecord>>,
    isBusy: Boolean,
    onUpdateStatus: (OrderRecord, OrderStatus) -> Unit,
    onMarkResponded: (String) -> Unit,
    onCreateReviewToken: (OrderRecord) -> Unit,
    onUpdateStore: (StoreProfile) -> Unit,
    onShowUpgrade: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalVitrinaGlass.current
    val planTier = VitrinaPlans.tierOf(store.plan)
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedOrder by remember { mutableStateOf<OrderRecord?>(null) }
    var showReminderSettings by remember { mutableStateOf(false) }

    // Reloj real por minuto para etiquetas de tiempo transcurrido en pedidos sin responder
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    // Dispara notificación local real para pedidos sin responder en segundo plano de la pantalla
    LaunchedEffect(orders, store.reminderEnabled, store.quietStartHour, store.quietEndHour) {
        OrderNotificationHelper.checkAndNotifyPendingOrders(
            context = context,
            store = store,
            orders = orders,
            allowPush = planTier.pushOrderReminders
        )
    }

    // Pedidos sin responder siempre arriba, ordenados por antigüedad
    val filtered = remember(orders, statusFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val base = orders.filter { order ->
            val statusOk = statusFilter == null || order.statusEnum == statusFilter
            val queryOk = q.isEmpty() ||
                order.orderNumber.lowercase().contains(q) ||
                order.buyerName.lowercase().contains(q) ||
                order.buyerWhatsapp.lowercase().contains(q)
            statusOk && queryOk
        }
        base.sortedWith(
            compareByDescending<OrderRecord> { it.isUnanswered }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }
    val unansweredCount = remember(orders) { orders.count { it.isUnanswered } }
    val avgResponseMin = remember(orders) { PricingCalculator.averageResponseMinutes(orders) }
    val totalSales = remember(orders) {
        orders.filter { it.statusEnum != OrderStatus.CANCELADO }.sumOf { it.total }
    }

    val activeOrder = selectedOrder?.let { sel ->
        orders.firstOrNull { it.id == sel.id } ?: sel
    }
    val listDepthScaleState = animateFloatAsState(
        targetValue = if (activeOrder != null) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 340f),
        label = "orders_depth_scale"
    )
    val listDepthAlphaState = animateFloatAsState(
        targetValue = if (activeOrder != null) 0.88f else 1f,
        animationSpec = tween(200),
        label = "orders_depth_alpha"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val s = listDepthScaleState.value
                scaleX = s
                scaleY = s
                alpha = listDepthAlphaState.value
            },
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pedidos",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Pendientes arriba hasta que respondas o cambies su estado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showReminderSettings = true },
                    modifier = Modifier.testTag("order_reminders_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Configurar recordatorios",
                        tint = if (store.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Resumen rápido con vidrio esmerilado y acentos semánticos
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 24.dp,
                    accentGlow = if (unansweredCount > 0) tokens.warning else tokens.success,
                    elevationOverride = 12.dp,
                    contentPadding = 12.dp
                ) {
                    Column {
                        Text("Sin responder", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(3.dp))
                        AnimatedContent(
                            targetState = "$unansweredCount",
                            transitionSpec = {
                                (fadeIn(tween(180)) + scaleIn(initialScale = 0.9f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.9f))
                            },
                            label = "orders_new_count"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (unansweredCount > 0) tokens.warning else tokens.success
                            )
                        }
                    }
                }
                GlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 24.dp,
                    elevationOverride = 10.dp,
                    contentPadding = 12.dp
                ) {
                    Column {
                        Text("Resp. prom.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (avgResponseMin == null) "—" else "${avgResponseMin}m",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                GlassCard(
                    modifier = Modifier.weight(1.25f),
                    cornerRadius = 24.dp,
                    accentGlow = MaterialTheme.colorScheme.primary,
                    elevationOverride = 12.dp,
                    contentPadding = 12.dp
                ) {
                    Column {
                        Text("Total pedidos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = WhatsAppUtils.formatMoney(totalSales, store.currencyCode),
                            style = PriceTextStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Estadísticas avanzadas (exclusivas Pro y Pro+)
        if (orders.isNotEmpty() || !planTier.advancedAnalytics) {
            item {
                AdvancedAnalyticsCard(
                    orders = orders,
                    currencyCode = store.currencyCode,
                    unlocked = planTier.advancedAnalytics,
                    onShowUpgrade = { onShowUpgrade("Estadísticas avanzadas de ventas") }
                )
            }
        }

        // Aviso de horario de silencio / plan
        if (PricingCalculator.isInQuietHours(store.quietStartHour, store.quietEndHour)) {
            item {
                GlassCard(
                    cornerRadius = 16.dp,
                    contentPadding = 10.dp,
                    fillOverride = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Horario de silencio activo (${store.quietStartHour}:00 – ${store.quietEndHour}:00). No enviaremos alertas nocturnas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Buscador y filtros por estado
        if (orders.isNotEmpty()) {
            item {
                FrostedOrdersSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(60) },
                    placeholder = "Buscar por cliente o #pedido…",
                    modifier = Modifier.fillMaxWidth().testTag("orders_search_input")
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusChip("Todos", statusFilter == null) { statusFilter = null }
                    OrderStatus.entries.forEach { st ->
                        StatusChip(st.label, statusFilter == st) { statusFilter = st }
                    }
                }
            }
        }

        when (ordersState) {
            is UiState.Loading -> {
                items(3) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth().height(92.dp), cornerRadius = 22.dp)
                }
            }
            is UiState.Error -> {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(ordersState.message, color = tokens.error, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is UiState.Success -> {
                if (orders.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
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
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text("Aún no tienes pedidos", style = MaterialTheme.typography.headlineSmall)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Cuando alguien te pida desde tu tienda, aparecerá aquí listo para confirmar y responder por WhatsApp.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else if (filtered.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 24.dp,
                            contentPadding = 22.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
                                Text("Sin coincidencias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "No encontramos pedidos que coincidan con tu búsqueda o filtro.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                TextButton(onClick = { searchQuery = ""; statusFilter = null }) {
                                    Text("Limpiar filtros", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { order ->
                        OrderSummaryCard(
                            order = order,
                            nowMs = nowMs,
                            onClick = { selectedOrder = order },
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(220, easing = FastOutSlowInEasing),
                                placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = tween(160)
                            )
                        )
                    }
                }
            }
        }
    }

    if (activeOrder != null) {
        OrderDetailSheet(
            store = store,
            order = activeOrder,
            isBusy = isBusy,
            onUpdateStatus = { newStatus -> onUpdateStatus(activeOrder, newStatus) },
            onMarkResponded = { onMarkResponded(activeOrder.id) },
            onCreateReviewToken = { onCreateReviewToken(activeOrder) },
            onShowUpgrade = onShowUpgrade,
            onDismiss = { selectedOrder = null }
        )
    }

    if (showReminderSettings) {
        ReminderSettingsDialog(
            store = store,
            allowPush = planTier.pushOrderReminders,
            onSave = { enabled, startH, endH ->
                onUpdateStore(
                    store.copy(
                        reminderEnabled = enabled,
                        quietStartHour = startH,
                        quietEndHour = endH
                    )
                )
                showReminderSettings = false
            },
            onShowUpgrade = {
                showReminderSettings = false
                onShowUpgrade("Notificaciones push de pedidos sin responder")
            },
            onDismiss = { showReminderSettings = false }
        )
    }
}

@Composable
private fun ReminderSettingsDialog(
    store: StoreProfile,
    allowPush: Boolean,
    onSave: (enabled: Boolean, quietStart: Int, quietEnd: Int) -> Unit,
    onShowUpgrade: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(store.reminderEnabled) }
    var quietStart by remember { mutableIntStateOf(store.quietStartHour) }
    var quietEnd by remember { mutableIntStateOf(store.quietEndHour) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "Activa las notificaciones del sistema para recibir alertas.", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalVitrinaGlass.current.glass3Fill,
        title = { Text("Recordatorios de pedidos") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Un pedido se marca 'sin responder' mientras siga en Nuevo y no toques Responder por WhatsApp ni cambies su estado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Alertas a 15, 30 y 60 min", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = enabled,
                        onCheckedChange = { next ->
                            enabled = next
                            if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !OrderNotificationHelper.hasNotificationPermission(context)
                            ) {
                                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                }
                if (!allowPush) {
                    TextButton(onClick = onShowUpgrade) {
                        Text("Plan Gratis: solo aviso interno. Ver Pro/Pro+", fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Horario de silencio", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Inicio: ${quietStart}:00", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { quietStart = (quietStart + 1) % 24 }) { Text("+1h") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Fin: ${quietEnd}:00", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { quietEnd = (quietEnd + 1) % 24 }) { Text("+1h") }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(enabled, quietStart, quietEnd) }, shape = RoundedCornerShape(100.dp)) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun FrostedOrdersSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(50.dp)
            .glassSurface(
                level = GlassLevel.LEVEL_1,
                shape = RoundedCornerShape(100.dp),
                elevation = 8.dp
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
        androidx.compose.animation.AnimatedVisibility(visible = value.isNotEmpty()) {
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
private fun AdvancedAnalyticsCard(
    orders: List<OrderRecord>,
    currencyCode: String,
    unlocked: Boolean,
    onShowUpgrade: () -> Unit
) {
    val tokens = LocalVitrinaGlass.current
    val validOrders = remember(orders) { orders.filter { it.statusEnum != OrderStatus.CANCELADO } }
    val deliveredCount = remember(orders) { orders.count { it.statusEnum == OrderStatus.ENTREGADO } }
    val avgTicket = remember(validOrders) {
        if (validOrders.isEmpty()) 0.0 else validOrders.sumOf { it.total } / validOrders.size
    }
    val deliveryRate = remember(orders, deliveredCount) {
        if (orders.isEmpty()) 0 else ((deliveredCount.toFloat() / orders.size) * 100).toInt()
    }
    val topProducts = remember(validOrders) {
        val counts = mutableMapOf<String, Long>()
        validOrders.forEach { order ->
            order.parsedItems.forEach { item ->
                if (item.name.isNotBlank()) {
                    counts[item.name] = (counts[item.name] ?: 0L) + item.quantity
                }
            }
        }
        counts.entries.sortedByDescending { it.value }.take(3)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth().testTag("advanced_analytics_card"),
        level = GlassLevel.LEVEL_1,
        cornerRadius = 26.dp,
        accentGlow = if (unlocked) tokens.goldAccent else MaterialTheme.colorScheme.primary,
        elevationOverride = 12.dp,
        contentPadding = 16.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.Insights else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (unlocked) tokens.goldAccent else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("Estadísticas avanzadas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                GlassBadge(
                    text = if (unlocked) "Pro activo" else "Pro / Pro+",
                    backgroundColor = (if (unlocked) tokens.goldAccent else MaterialTheme.colorScheme.primary).copy(alpha = 0.16f),
                    contentColor = if (unlocked) tokens.goldAccent else MaterialTheme.colorScheme.primary,
                    borderColor = (if (unlocked) tokens.goldAccent else MaterialTheme.colorScheme.primary).copy(alpha = 0.32f)
                )
            }

            if (!unlocked) {
                Text(
                    text = "Desbloquea ticket promedio, tasa de entrega y tus productos más vendidos para tomar mejores decisiones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onShowUpgrade,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analytics_upgrade_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver planes Pro y Pro+", fontWeight = FontWeight.Bold)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (tokens.isDark) 0.42f else 0.58f))
                            .padding(10.dp)
                    ) {
                        Text("Ticket promedio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = WhatsAppUtils.formatMoney(avgTicket, currencyCode),
                            style = PriceTextStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (tokens.isDark) 0.42f else 0.58f))
                            .padding(10.dp)
                    ) {
                        Text("Tasa de entrega", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "$deliveryRate%",
                            style = PriceTextStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                            color = tokens.success
                        )
                    }
                }
                if (topProducts.isNotEmpty()) {
                    val maxQty = topProducts.maxOf { it.value }.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Más vendidos", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        topProducts.forEach { (name, qty) ->
                            val frac by animateFloatAsState(
                                targetValue = (qty.toFloat() / maxQty.toFloat()).coerceIn(0.08f, 1f),
                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
                                label = "top_prod_$name"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text("$qty u.", style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(MaterialTheme.colorScheme.primary)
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

@Composable
private fun StatusChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = LocalVitrinaGlass.current
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else tokens.glass1Fill,
        animationSpec = tween(200),
        label = "order_chip_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else tokens.glassBorder,
        animationSpec = tween(200),
        label = "order_chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(180),
        label = "order_chip_text"
    )
    Box(
        modifier = Modifier
            .glassSurface(
                level = GlassLevel.LEVEL_1,
                shape = RoundedCornerShape(100.dp),
                elevation = if (selected) 8.dp else 4.dp,
                overrideFill = bg,
                overrideBorder = border
            )
            .springClickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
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
private fun OrderSummaryCard(order: OrderRecord, nowMs: Long, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalVitrinaGlass.current
    val statusColor = statusTint(order.statusEnum)
    val itemCount = remember(order.items) { order.parsedItems.sumOf { it.quantity }.toInt() }
    val dateLabel = remember(order.createdAt) {
        val date = order.createdAt?.toDate()
        if (date != null) SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("es-419")).format(date) else "Ahora"
    }
    val elapsedMin = PricingCalculator.elapsedMinutes(order.createdAt?.toDate()?.time, nowMs)
    val accentGlow = when {
        order.isUnanswered && elapsedMin >= 30 -> tokens.error
        order.isUnanswered -> tokens.warning
        order.statusEnum == OrderStatus.ENTREGADO -> tokens.success
        else -> null
    }

    InteractiveGlassCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("order_card_${order.orderNumber}"),
        level = GlassLevel.LEVEL_1,
        cornerRadius = 24.dp,
        accentGlow = accentGlow,
        restingElevation = if (accentGlow != null) 12.dp else 9.dp,
        pressedElevation = if (accentGlow != null) 24.dp else 21.dp,
        contentPadding = 14.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${order.orderNumber} · ${order.buyerName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (order.isUnanswered && elapsedMin >= 1) {
                    val urgencyColor = if (elapsedMin >= 30) tokens.error else tokens.warning
                    GlassBadge(
                        text = "${elapsedMin}m sin resp.",
                        backgroundColor = urgencyColor.copy(alpha = 0.18f),
                        contentColor = urgencyColor,
                        borderColor = urgencyColor.copy(alpha = 0.32f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                GlassBadge(
                    text = order.statusEnum.label,
                    backgroundColor = statusColor.copy(alpha = 0.16f),
                    contentColor = statusColor,
                    borderColor = statusColor.copy(alpha = 0.30f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$itemCount art. · ${order.deliveryMethod} · $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = WhatsAppUtils.formatMoney(order.total, order.currencyCode),
                    style = PriceTextStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OrderDetailSheet(
    store: StoreProfile,
    order: OrderRecord,
    isBusy: Boolean,
    onUpdateStatus: (OrderStatus) -> Unit,
    onMarkResponded: () -> Unit,
    onCreateReviewToken: () -> Unit,
    onShowUpgrade: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalVitrinaGlass.current
    val planTier = VitrinaPlans.tierOf(store.plan)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isLocked = order.statusEnum.isTerminal
    var generatingPdf by remember { mutableStateOf(false) }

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
                Column {
                    Text("Pedido #${order.orderNumber}", style = MaterialTheme.typography.headlineMedium)
                    Text(order.buyerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val color = statusTint(order.statusEnum)
                GlassBadge(order.statusEnum.label, color.copy(alpha = 0.16f), color)
            }

            GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Artículos", style = MaterialTheme.typography.titleSmall)
                    order.parsedItems.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            val opt = if (item.variant.isNotBlank()) " (${item.variant})" else ""
                            Text("${item.quantity} × ${item.name}$opt", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(WhatsAppUtils.formatMoney(item.unitPrice * item.quantity, order.currencyCode), style = PriceTextStyle)
                        }
                    }
                    if (order.discountApplied > 0.0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Descuento combo/mayoreo", style = MaterialTheme.typography.bodySmall, color = tokens.success)
                            Text("-${WhatsAppUtils.formatMoney(order.discountApplied, order.currencyCode)}", style = MaterialTheme.typography.bodySmall, color = tokens.success)
                        }
                    }
                    if (order.shippingFee > 0.0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Envío ${if (order.shippingZoneName.isNotBlank()) "(${order.shippingZoneName})" else ""}", style = MaterialTheme.typography.bodySmall)
                            Text(WhatsAppUtils.formatMoney(order.shippingFee, order.currencyCode), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = WhatsAppUtils.formatMoney(order.total, order.currencyCode),
                            style = PriceTextStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (order.secondaryCurrencyCode.isNotBlank() && order.exchangeRateUsed > 0.0) {
                        Text(
                            text = "Tasa guardada: 1 ${order.currencyCode} = ${order.exchangeRateUsed} ${order.secondaryCurrencyCode} (${WhatsAppUtils.formatMoney(order.total * order.exchangeRateUsed, order.secondaryCurrencyCode)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            GlassCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Entrega y contacto", style = MaterialTheme.typography.titleSmall)
                    Text("Método: ${order.deliveryMethod}", style = MaterialTheme.typography.bodyMedium)
                    if (order.deliveryAddress.isNotBlank()) Text("Dirección: ${order.deliveryAddress}", style = MaterialTheme.typography.bodyMedium)
                    if (order.buyerWhatsapp.isNotBlank()) Text("WhatsApp comprador: ${order.buyerWhatsapp}", style = MaterialTheme.typography.bodyMedium)
                    if (order.notes.isNotBlank()) Text("Notas: ${order.notes}", style = MaterialTheme.typography.bodyMedium)
                    Text("Consentimiento de contacto por WhatsApp otorgado.", style = MaterialTheme.typography.bodySmall, color = tokens.success)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Estado del pedido", style = MaterialTheme.typography.titleSmall)
                if (isLocked) Icon(Icons.Rounded.Lock, contentDescription = "Estado final", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrderStatus.entries.forEach { st ->
                    val selected = order.statusEnum == st
                    val tint = statusTint(st)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (selected) tint else tint.copy(alpha = 0.12f))
                            .springClickable(enabled = !isLocked && !isBusy && !selected) { onUpdateStatus(st) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            st.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) VitrinaConfig.contrastContentColor(tint) else tint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Comprobante PDF (Mejora 11) e invitación de reseña verificada (Mejora 3)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (!planTier.pdfReceipts) {
                            onShowUpgrade("Comprobantes PDF para compartir")
                            return@OutlinedButton
                        }
                        generatingPdf = true
                        scope.launch {
                            val res = PdfReceiptGenerator.generateAndShareReceipt(context, store, order)
                            generatingPdf = false
                            res.onFailure {
                                Toast.makeText(context, "No se pudo generar el PDF.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !generatingPdf,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("pdf_receipt_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (generatingPdf) "Creando…" else "PDF", maxLines = 1)
                }
                if (order.statusEnum == OrderStatus.ENTREGADO) {
                    OutlinedButton(
                        onClick = onCreateReviewToken,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("request_review_button")
                    ) {
                        Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pedir reseña", maxLines = 1)
                    }
                }
            }

            Button(
                onClick = {
                    val reply = WhatsAppUtils.buildStatusReplyMessage(store.name, order, store.externalPaymentLink)
                    val targetPhone = order.buyerWhatsapp.ifBlank { store.whatsappNumber }
                    if (order.isUnanswered) onMarkResponded()
                    WhatsAppUtils.openWhatsApp(context, targetPhone, reply)
                },
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreenDark, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("reply_whatsapp_button")
            ) {
                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Responder por WhatsApp", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun statusTint(status: OrderStatus): Color {
    val tokens = LocalVitrinaGlass.current
    return when (status) {
        OrderStatus.NUEVO -> MaterialTheme.colorScheme.primary
        OrderStatus.CONFIRMADO -> if (tokens.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        OrderStatus.PAGADO -> tokens.success
        OrderStatus.ENVIADO -> if (tokens.isDark) Color(0xFFC4B5FD) else Color(0xFF7C3AED)
        OrderStatus.ENTREGADO -> if (tokens.isDark) Color(0xFF4ADE80) else Color(0xFF047857)
        OrderStatus.CANCELADO -> tokens.error
    }
}
