package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.data.QrCodeUtils
import com.example.data.QrShareFormat
import com.example.data.StoreProfile
import com.example.ui.theme.LocalVitrinaGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hoja modal de generación y compartición del código QR del catálogo digital,
 * con formatos listos para Historias de Instagram, Feed y uso impreso.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrShareSheet(
    store: StoreProfile,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalVitrinaGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val brandColor = remember(store.brandColorHex) { VitrinaConfig.parseHexColor(store.brandColorHex) }
    val brandText = remember(brandColor, tokens.isDark) { VitrinaConfig.readableAccent(brandColor, tokens.isDark) }
    val brandOn = remember(brandColor) { VitrinaConfig.contrastContentColor(brandColor) }
    val storeUrl = remember(store.slug) { VitrinaConfig.storeUrl(store.slug) }
    val displayUrl = remember(store.slug) { VitrinaConfig.displayStorePath(store.slug) }

    var selectedFormat by remember { mutableStateOf(QrShareFormat.STORY) }
    var highContrastQr by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }

    val cardBitmap = remember(store.name, store.slug, store.instagramHandle, store.brandColorHex, selectedFormat, highContrastQr) {
        QrCodeUtils.renderShareableQrCard(
            storeName = store.name,
            storeSlug = store.slug,
            instagramHandle = store.instagramHandle,
            brandHex = store.brandColorHex,
            format = selectedFormat,
            highContrastQr = highContrastQr
        )
    }

    val shareCaption = remember(store.name, storeUrl) {
        "¡Mira nuestro catálogo digital de ${store.name}! Escanea el código QR o entra aquí para pedir por WhatsApp:\n$storeUrl"
    }

    val copyToClipboard: (String, String, String) -> Unit = { label, text, msg ->
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cabecera
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(brandColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = brandOn,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Código QR para Instagram",
                        style = MaterialTheme.typography.headlineSmall,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Enlaza directo a tu catálogo digital",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary
                    )
                }
            }

            // Selector de formato (Historia / Post / Solo QR)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(100.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QrShareFormat.entries.forEach { fmt ->
                    val selected = fmt == selectedFormat
                    val bg by animateColorAsState(
                        targetValue = if (selected) brandColor else Color.Transparent,
                        animationSpec = tween(200),
                        label = "qr_fmt_bg_${fmt.id}"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) brandOn else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(200),
                        label = "qr_fmt_fg_${fmt.id}"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(bg)
                            .clickable { selectedFormat = fmt }
                            .testTag("qr_format_${fmt.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = fmt.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            // Vista previa de la tarjeta lista para compartir
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val previewRatio = selectedFormat.widthPx.toFloat() / selectedFormat.heightPx.toFloat()
                val previewWidth = when (selectedFormat) {
                    QrShareFormat.STORY -> 212.dp
                    QrShareFormat.POST -> 244.dp
                    QrShareFormat.PLAIN -> 240.dp
                }
                Box(
                    modifier = Modifier
                        .width(previewWidth)
                        .aspectRatio(previewRatio)
                        .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = tokens.coralShadow, spotColor = tokens.coralShadow)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(24.dp))
                        .testTag("qr_preview_card"),
                    contentAlignment = Alignment.Center
                ) {
                    if (cardBitmap != null) {
                        Image(
                            bitmap = cardBitmap.asImageBitmap(),
                            contentDescription = "Vista previa del código QR de ${store.name}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = "No se pudo generar el QR",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.error
                        )
                    }
                }
            }

            // Enlace directo con copia rápida
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = brandText,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = displayUrl,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { copyToClipboard("Enlace Vitrina", storeUrl, "Enlace copiado para tu bio de Instagram") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qr_copy_link_button")
                    ) {
                        Text("Copiar", color = brandText, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Interruptor de alto contraste para escaneo impreso o poca luz
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "QR en alto contraste (negro)",
                            style = MaterialTheme.typography.titleSmall,
                            color = tokens.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Ideal para imprimir en etiquetas, cajas o flyers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textSecondary
                        )
                    }
                    Switch(
                        checked = highContrastQr,
                        onCheckedChange = { highContrastQr = it },
                        modifier = Modifier.testTag("qr_high_contrast_switch")
                    )
                }
            }

            // Acciones principales: Compartir imagen / Guardar PNG / Copiar texto
            Button(
                onClick = {
                    val bmp = cardBitmap ?: return@Button
                    scope.launch {
                        isWorking = true
                        val res = withContext(Dispatchers.Default) {
                            QrCodeUtils.shareQrImage(context, bmp, store.slug, shareCaption)
                        }
                        isWorking = false
                        res.onFailure {
                            Toast.makeText(context, "No se pudo compartir la imagen QR", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = !isWorking && cardBitmap != null,
                shape = RoundedCornerShape(100.dp),
                colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = brandOn),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("qr_share_image_button")
            ) {
                if (isWorking) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = brandOn, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartir en Instagram", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        val bmp = cardBitmap ?: return@OutlinedButton
                        scope.launch {
                            isWorking = true
                            val res = QrCodeUtils.saveQrToGallery(context, bmp, store.slug, selectedFormat.id)
                            isWorking = false
                            Toast.makeText(
                                context,
                                if (res.isSuccess) "Guardado en Galería/Pictures/Vitrina" else "No se pudo guardar el QR",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = !isWorking && cardBitmap != null,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("qr_save_png_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = brandText, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Guardar PNG", color = brandText, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { copyToClipboard("Texto Instagram", shareCaption, "Texto promocional copiado") },
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("qr_copy_caption_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = brandText, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar texto", color = brandText, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }

            // Consejo rápido para Instagram Stories
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(brandColor.copy(alpha = if (tokens.isDark) 0.16f else 0.10f))
                    .border(1.dp, brandColor.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = brandText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Tip para Stories: sube esta tarjeta, agrega el sticker de «Enlace» pegando tu link copiado y guárdala en tus Destacadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
