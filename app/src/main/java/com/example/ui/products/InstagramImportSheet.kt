package com.example.ui.products

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.config.VitrinaConfig
import com.example.config.VitrinaPlans
import com.example.data.AiImportDraft
import com.example.data.StoreProfile
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.ProductPhoto
import com.example.ui.theme.LocalVitrinaGlass
import kotlinx.coroutines.launch

/**
 * Mejora 1: Importación desde Instagram con IA (Firebase AI Logic).
 * Sin scraping: el vendedor pega el texto y/o elige fotos/capturas.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InstagramImportSheet(
    store: StoreProfile,
    remainingImports: Int?,
    isBusy: Boolean,
    onAnalyzePost: suspend (Context, StoreProfile, String, Uri?) -> Result<AiImportDraft>,
    onPublishDrafts: (List<AiImportDraft>, onComplete: (Int) -> Unit) -> Unit,
    onShowUpgrade: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = LocalVitrinaGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var captionsInput by remember { mutableStateOf("") }
    val selectedUris = remember { mutableStateListOf<Uri>() }
    val drafts = remember { mutableStateListOf<AiImportDraft>() }
    var analyzing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 240f),
        label = "ai_import_progress"
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = VitrinaPlans.MAX_IMPORT_BATCH)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        selectedUris.clear()
        selectedUris.addAll(uris.take(VitrinaPlans.MAX_IMPORT_BATCH))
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Importar de Instagram", style = MaterialTheme.typography.headlineSmall)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar importador")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pega descripciones (separa varias con ---) y/o sube capturas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                GlassBadge(
                    text = if (remainingImports == null) "Ilimitado" else "$remainingImports restantes",
                    backgroundColor = if (remainingImports == 0) tokens.warning.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    contentColor = if (remainingImports == 0) tokens.warning else MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = captionsInput,
                onValueChange = {
                    captionsInput = it
                    errorMsg = null
                },
                label = { Text("Texto de publicación(es)") },
                placeholder = { Text("Vela artesanal de vainilla 240g \$15. Frasco ámbar...\n---\nAretes dorados...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("instagram_caption_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !analyzing,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (selectedUris.isEmpty()) "Fotos / capturas" else "${selectedUris.size} foto(s)",
                        maxLines = 1
                    )
                }
                if (selectedUris.isNotEmpty()) {
                    TextButton(onClick = { selectedUris.clear() }, enabled = !analyzing) {
                        Text("Quitar")
                    }
                }
            }

            Button(
                onClick = {
                    if (remainingImports == 0) {
                        onShowUpgrade("Importación masiva desde Instagram con IA")
                        return@Button
                    }
                    val captionParts = captionsInput
                        .split(Regex("(?m)^---+$"))
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    val totalTasks = maxOf(captionParts.size, selectedUris.size)
                        .coerceAtMost(VitrinaPlans.MAX_IMPORT_BATCH)
                    if (totalTasks == 0) {
                        errorMsg = "Pega un texto o elige al menos una imagen."
                        return@Button
                    }
                    errorMsg = null
                    analyzing = true
                    progress = 0.05f
                    scope.launch {
                        var successes = 0
                        var lastErr: String? = null
                        for (i in 0 until totalTasks) {
                            statusText = "Analizando publicación ${i + 1} de $totalTasks…"
                            val cap = captionParts.getOrNull(i).orEmpty()
                            val uri = selectedUris.getOrNull(i)
                            val res = onAnalyzePost(context, store, cap, uri)
                            res.onSuccess { draft ->
                                drafts.add(draft)
                                successes++
                            }.onFailure { err ->
                                lastErr = err.localizedMessage
                            }
                            progress = (i + 1).toFloat() / totalTasks.toFloat()
                        }
                        analyzing = false
                        statusText = if (successes > 0) "Se generaron $successes borrador(es). Revísalos antes de publicar." else ""
                        if (successes == 0 && lastErr != null) {
                            errorMsg = lastErr
                        } else if (successes > 0) {
                            captionsInput = ""
                            selectedUris.clear()
                        }
                    }
                },
                enabled = !analyzing && !isBusy,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("analyze_instagram_button")
            ) {
                if (analyzing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analizando con IA…", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Crear borradores", fontWeight = FontWeight.Bold)
                }
            }

            AnimatedVisibility(visible = analyzing || statusText.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (analyzing) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(100.dp))
                        )
                    }
                    if (statusText.isNotBlank()) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.error
                )
            }

            if (drafts.isNotEmpty()) {
                Text(
                    text = "Borradores por revisar (${drafts.count { it.approved }} seleccionados)",
                    style = MaterialTheme.typography.titleMedium
                )
                drafts.forEachIndexed { idx, draft ->
                    DraftReviewCard(
                        draft = draft,
                        currencyCode = store.currencyCode,
                        onUpdate = { drafts[idx] = it },
                        onDiscard = { drafts.removeAt(idx) }
                    )
                }

                Button(
                    onClick = {
                        val approvedCount = drafts.count { it.approved }
                        if (approvedCount == 0) {
                            Toast.makeText(context, "Aprueba al menos un borrador.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        onPublishDrafts(drafts.toList()) { published ->
                            if (published > 0) {
                                drafts.clear()
                                onDismiss()
                            }
                        }
                    },
                    enabled = !isBusy && !analyzing,
                    shape = RoundedCornerShape(100.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.success,
                        contentColor = VitrinaConfig.contrastContentColor(tokens.success)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("publish_drafts_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Publicar ${drafts.count { it.approved }} aprobados", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftReviewCard(
    draft: AiImportDraft,
    currencyCode: String,
    onUpdate: (AiImportDraft) -> Unit,
    onDiscard: () -> Unit
) {
    val tokens = LocalVitrinaGlass.current
    var priceText by remember(draft.id) {
        mutableStateOf(draft.detectedPrice?.toString()?.removeSuffix(".0").orEmpty())
    }

    GlassCard(
        cornerRadius = 22.dp,
        contentPadding = 12.dp,
        fillOverride = if (draft.approved) null else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProductPhoto(
                    photoRef = draft.photoRef,
                    contentDescription = draft.name,
                    cornerRadius = 14.dp,
                    modifier = Modifier.size(56.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { onUpdate(draft.copy(name = it.take(80))) },
                        label = { Text("Nombre") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                IconButton(onClick = onDiscard) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Descartar", tint = tokens.error)
                }
            }

            if (draft.reviewFlags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    draft.reviewFlags.forEach { flag ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100.dp))
                                .background(tokens.warning.copy(alpha = 0.18f))
                                .border(1.dp, tokens.warning.copy(alpha = 0.4f), RoundedCornerShape(100.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = tokens.warning, modifier = Modifier.size(13.dp))
                            Text(
                                text = "Revisar: $flag",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.warning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        priceText = cleaned
                        onUpdate(draft.copy(detectedPrice = cleaned.toDoubleOrNull()))
                    },
                    label = { Text("Precio ($currencyCode)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.category,
                    onValueChange = { onUpdate(draft.copy(category = it.take(40))) },
                    label = { Text("Categoría") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (draft.suggestedVariants.isEmpty()) "Sin variantes detectadas"
                    else "Variantes: ${draft.suggestedVariants.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onUpdate(draft.copy(approved = !draft.approved)) }) {
                    Text(
                        if (draft.approved) "Aprobado ✓" else "Aprobar",
                        color = if (draft.approved) tokens.success else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
