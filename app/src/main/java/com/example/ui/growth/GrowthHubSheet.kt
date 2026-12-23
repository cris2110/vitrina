package com.example.ui.growth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.config.VitrinaPlans
import com.example.data.ProductReview
import com.example.data.QrCodeUtils
import com.example.data.ReviewStatus
import com.example.data.ShippingZone
import com.example.data.StoreProfile
import com.example.data.TrackingLink
import com.example.data.TrackingSource
import com.example.data.WaitlistEntry
import com.example.data.WhatsAppUtils
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalVitrinaGlass
import com.example.ui.theme.WhatsAppGreenDark

/**
 * Centro unificado de crecimiento:
 * - Reseñas y moderación (Mejora 3)
 * - Lista de espera de agotados (Mejora 4)
 * - Zonas de envío (Mejora 7)
 * - Enlaces rastreables + QR (Mejora 9)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GrowthHubSheet(
    initialTab: Int = 0,
    store: StoreProfile,
    reviews: List<ProductReview>,
    waitlist: List<WaitlistEntry>,
    shippingZones: List<ShippingZone>,
    trackingLinks: List<TrackingLink>,
    isBusy: Boolean,
    onModerateReview: (String, ReviewStatus) -> Unit,
    onDeleteReview: (String) -> Unit,
    onMarkWaitlistNotified: (String) -> Unit,
    onSaveZone: (ShippingZone) -> Unit,
    onDeleteZone: (String) -> Unit,
    onCreateTrackingLink: (String, TrackingSource) -> Unit,
    onRecordTrackingClick: (String) -> Unit,
    onDeleteTrackingLink: (String) -> Unit,
    onShowUpgrade: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalVitrinaGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val planTier = VitrinaPlans.tierOf(store.plan)
    var selectedTab by remember { mutableIntStateOf(initialTab) }

    var zoneName by remember { mutableStateOf("") }
    var zoneFee by remember { mutableStateOf("") }
    var zoneEta by remember { mutableStateOf("") }

    var linkLabel by remember { mutableStateOf("") }
    var linkSource by remember { mutableStateOf(TrackingSource.INSTAGRAM) }
    var qrForLink by remember { mutableStateOf<Pair<String, String>?>(null) }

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
                Text("Herramientas de venta", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Reseñas", "Espera", "Envíos", "Enlaces").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .clickable { selectedTab = idx }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    val approvedCount = reviews.count { it.statusEnum == ReviewStatus.APPROVED }
                    val limitLabel = planTier.maxVisibleReviews?.let { "$approvedCount / $it visibles" } ?: "$approvedCount visibles"
                    Text(
                        "Reseñas verificadas · $limitLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (reviews.isEmpty()) {
                        Text(
                            "Genera un código de reseña desde un pedido marcado como Entregado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        reviews.forEach { review ->
                            GlassCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = tokens.success, modifier = Modifier.size(16.dp))
                                            Text(review.buyerName, style = MaterialTheme.typography.titleSmall)
                                        }
                                        GlassBadge(
                                            text = if (review.tokenUsed) review.statusEnum.label else "Código: ${review.token}",
                                            backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text("${review.productName} · Pedido #${review.orderNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (review.tokenUsed) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            repeat(review.rating) {
                                                Icon(Icons.Rounded.Star, contentDescription = null, tint = tokens.goldAccent, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        if (review.comment.isNotBlank()) {
                                            Text(review.comment, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(onClick = { onModerateReview(review.id, ReviewStatus.APPROVED) }) {
                                                Text("Publicar", color = tokens.success, fontWeight = FontWeight.Bold)
                                            }
                                            TextButton(onClick = { onModerateReview(review.id, ReviewStatus.HIDDEN) }) {
                                                Text("Ocultar")
                                            }
                                            TextButton(onClick = { onDeleteReview(review.id) }) {
                                                Text("Eliminar", color = tokens.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Text(
                        "${waitlist.count { !it.notified }} persona(s) esperando reposición",
                        style = MaterialTheme.typography.titleSmall
                    )
                    if (!planTier.canNotifyWaitlist) {
                        GlassCard(cornerRadius = 16.dp, contentPadding = 12.dp, fillOverride = tokens.goldAccent.copy(alpha = 0.14f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "En Plan Gratis solo ves el contador. Pasa a Pro para avisar 1×1 por WhatsApp.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onShowUpgrade("Lista de espera con aviso 1×1") }) {
                                    Text("Planes", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else if (waitlist.isEmpty()) {
                        Text("Nadie anotado aún en productos agotados.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        waitlist.forEach { entry ->
                            GlassCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${entry.buyerName} · ${entry.productName}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        if (entry.notified) {
                                            GlassBadge("Avisado", tokens.success.copy(alpha = 0.16f), tokens.success)
                                        }
                                    }
                                    if (entry.variant.isNotBlank()) {
                                        Text("Opción: ${entry.variant}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (!entry.notified) {
                                        Button(
                                            onClick = {
                                                val msg = WhatsAppUtils.buildWaitlistNotifyMessage(store.name, entry)
                                                WhatsAppUtils.openWhatsApp(context, entry.buyerWhatsapp, msg)
                                                onMarkWaitlistNotified(entry.id)
                                            },
                                            shape = RoundedCornerShape(100.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreenDark, contentColor = Color.White),
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Avisar por WhatsApp", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    val maxZ = planTier.maxShippingZones
                    val atLimit = maxZ != null && shippingZones.size >= maxZ
                    Text(
                        "Zonas de envío (${shippingZones.size}${if (maxZ != null) "/$maxZ" else ""})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = zoneName,
                        onValueChange = { zoneName = it.take(60) },
                        label = { Text("Zona (ej. Centro, Norte)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = zoneFee,
                            onValueChange = { zoneFee = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Costo (${store.currencyCode})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = zoneEta,
                            onValueChange = { zoneEta = it.take(60) },
                            label = { Text("Tiempo est.") },
                            placeholder = { Text("24-48h") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            if (atLimit) {
                                onShowUpgrade("Zonas de envío ilimitadas")
                                return@Button
                            }
                            onSaveZone(
                                ShippingZone(
                                    name = zoneName.trim(),
                                    fee = zoneFee.toDoubleOrNull() ?: 0.0,
                                    estimatedTime = zoneEta.trim(),
                                    active = true
                                )
                            )
                            zoneName = ""
                            zoneFee = ""
                            zoneEta = ""
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (atLimit) "Ver planes para más zonas" else "Guardar zona", fontWeight = FontWeight.Bold)
                    }
                    shippingZones.forEach { z ->
                        GlassCard(cornerRadius = 16.dp, contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(z.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${WhatsAppUtils.formatMoney(z.fee, store.currencyCode)}${if (z.estimatedTime.isNotBlank()) " · ${z.estimatedTime}" else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteZone(z.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar zona", tint = tokens.error)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    val maxLinks = planTier.maxTrackingLinks
                    val atLimit = maxLinks != null && trackingLinks.size >= maxLinks
                    Text(
                        "Enlaces rastreables (${trackingLinks.size}${if (maxLinks != null) "/$maxLinks" else ""})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "Conteo agregado sin cookies ni seguimiento personal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = linkLabel,
                        onValueChange = { linkLabel = it.take(60) },
                        label = { Text("Etiqueta (ej. Bio IG, Reel mayo)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TrackingSource.entries.forEach { src ->
                            val selected = linkSource == src
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { linkSource = src }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    src.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (atLimit) {
                                onShowUpgrade("Enlaces rastreables ilimitados")
                                return@Button
                            }
                            onCreateTrackingLink(linkLabel.trim(), linkSource)
                            linkLabel = ""
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(if (atLimit) "Ver planes para más enlaces" else "Crear enlace + QR", fontWeight = FontWeight.Bold)
                    }
                    trackingLinks.forEach { link ->
                        val url = "${VitrinaConfig.storeUrl(store.slug)}?src=${link.source}"
                        GlassCard(cornerRadius = 18.dp, contentPadding = 12.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${link.label} (${link.sourceEnum.label})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    GlassBadge("${link.clicks} clics", MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), MaterialTheme.colorScheme.primary)
                                }
                                Text(url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Enlace Vitrina", url))
                                            onRecordTrackingClick(link.id)
                                            Toast.makeText(context, "Enlace copiado", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(100.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Copiar")
                                    }
                                    OutlinedButton(
                                        onClick = { qrForLink = link.label to url },
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = "Ver QR", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onDeleteTrackingLink(link.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = tokens.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    qrForLink?.let { (label, url) ->
        val bmp = remember(url, store.brandColorHex) {
            QrCodeUtils.generateQrBitmap(url, 480, store.brandColorHex)
        }
        AlertDialog(
            onDismissRequest = { qrForLink = null },
            containerColor = tokens.glass3Fill,
            title = { Text("QR · $label") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    if (bmp != null) {
                        Box(
                            modifier = Modifier
                                .size(200.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(10.dp)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "QR rastreable",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = { qrForLink = null }) { Text("Cerrar") }
            }
        )
    }
}
