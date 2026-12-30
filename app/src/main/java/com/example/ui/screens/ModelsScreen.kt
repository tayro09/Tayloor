package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.backup.PdfExportManager
import com.example.data.local.CatalogModelEntity
import com.example.data.local.DesignEntity
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.components.EmptyAtelierState
import com.example.ui.studio.GarmentRenderer
import com.example.ui.studio.StudioLayerVisibility
import com.example.ui.theme.BurgundyAlert
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep

@Composable
fun ModelsScreen(
    models: List<CatalogModelEntity>,
    designs: List<DesignEntity>,
    openUploadImmediately: Boolean = false,
    onConsumeOpenUpload: () -> Unit = {},
    onSaveModel: (CatalogModelEntity, Uri?) -> Unit,
    onImportDesign: (DesignEntity) -> Unit,
    onDeleteModel: (CatalogModelEntity) -> Unit,
    onOpenVirtualTryOn: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val designsById = remember(designs) { designs.associateBy { it.id } }

    var selectedCategory by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(openUploadImmediately) }
    var showStudioPicker by remember { mutableStateOf(false) }

    if (openUploadImmediately) {
        onConsumeOpenUpload()
    }

    val filtered = remember(models, selectedCategory) {
        if (selectedCategory == "ALL") models else models.filter { it.category == selectedCategory }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = NavyDeep,
                contentColor = GoldPrimary,
                modifier = Modifier.testTag("add_model_fab")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = strings.addModel)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.modelsTitle,
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("upload_model_photo_btn")
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.uploadModelPhoto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { showStudioPicker = true },
                    enabled = designs.isNotEmpty(),
                    modifier = Modifier.testTag("import_studio_model_btn")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.importFromStudio, maxLines = 1)
                }
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val categories = listOf(
                    "ALL" to strings.filterAll,
                    "DRESS" to strings.templateDress,
                    "CAFTAN" to strings.templateCaftan,
                    "JELLABA" to strings.templateJellaba,
                    "SUIT" to strings.templateSuit,
                    "ABAYA" to strings.templateAbaya,
                    "STUDIO_PRODUCT" to strings.navStudio
                )
                categories.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedCategory == code,
                        onClick = { selectedCategory = code },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyAtelierState(message = strings.noModelsYet)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { "model_${it.id}" }) { model ->
                        val linkedDesign = model.designId?.let { designsById[it] }
                        ModelShowcaseCard(
                            model = model,
                            linkedDesign = linkedDesign,
                            strings = strings,
                            onShare = { bmp ->
                                if (bmp != null) {
                                    val uri = PdfExportManager.exportBitmapForShare(context, bmp, "model_${model.id}")
                                    PdfExportManager.shareFile(context, uri, "image/png", model.title)
                                }
                            },
                            onTryOn = linkedDesign?.let { d -> { onOpenVirtualTryOn(d.id) } },
                            onDelete = { onDeleteModel(model) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddModelDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { model, uri ->
                onSaveModel(model, uri)
                showAddDialog = false
            }
        )
    }

    if (showStudioPicker) {
        AlertDialog(
            onDismissRequest = { showStudioPicker = false },
            title = { Text(strings.importFromStudio) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    designs.forEach { design ->
                        AtelierCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onImportDesign(design)
                                showStudioPicker = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(design.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${design.garmentCut} • ${design.fabricPattern}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GoldPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStudioPicker = false }) {
                    Text(strings.close)
                }
            }
        )
    }
}

@Composable
fun ModelShowcaseCard(
    model: CatalogModelEntity,
    linkedDesign: DesignEntity?,
    strings: AppStrings,
    modifier: Modifier = Modifier,
    onShare: ((Bitmap?) -> Unit)? = null,
    onTryOn: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val renderedBitmap = remember(model.imagePath, linkedDesign) {
        if (model.imagePath.isNullOrBlank() && linkedDesign != null) {
            GarmentRenderer.renderDesignBitmap(
                design = linkedDesign,
                measurement = null,
                strokes = GarmentRenderer.decodeStrokes(linkedDesign.strokesJson),
                layers = StudioLayerVisibility(),
                includeMannequin = true
            )
        } else {
            null
        }
    }

    AtelierCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    !model.imagePath.isNullOrBlank() -> {
                        AsyncImage(
                            model = model.imagePath,
                            contentDescription = model.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    renderedBitmap != null -> {
                        Image(
                            bitmap = renderedBitmap.asImageBitmap(),
                            contentDescription = model.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Rounded.Checkroom,
                            contentDescription = model.title,
                            tint = GoldPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = NavyDeep.copy(alpha = 0.82f)
                ) {
                    Text(
                        text = categoryDisplayName(model.category, strings),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldSoft,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = model.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (model.description.isNotBlank()) {
                    Text(
                        text = model.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onShare != null || onTryOn != null || onDelete != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (onTryOn != null) {
                            IconButton(onClick = onTryOn, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Checkroom, contentDescription = strings.virtualTryOn, tint = GoldPrimary)
                            }
                        }
                        if (onShare != null && renderedBitmap != null) {
                            IconButton(onClick = { onShare(renderedBitmap) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Share, contentDescription = strings.exportPngShare)
                            }
                        }
                        if (onDelete != null) {
                            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = BurgundyAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddModelDialog(
    onDismiss: () -> Unit,
    onConfirm: (CatalogModelEntity, Uri?) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("DRESS") }
    var description by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            errorMsg = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addModel) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (pickedUri != null) {
                        AsyncImage(
                            model = pickedUri,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        OutlinedButton(
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.pickPhoto)
                        }
                    }
                }
                if (pickedUri != null) {
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.pickPhoto)
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text(strings.modelTitleHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("model_title_input")
                )

                Text(strings.modelCategory, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DRESS", "CAFTAN", "JELLABA", "SUIT", "ABAYA", "STUDIO_PRODUCT").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(categoryDisplayName(cat, strings)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.modelDescriptionHint) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    when {
                        trimmed.isEmpty() -> errorMsg = strings.validationModelTitle
                        pickedUri == null -> errorMsg = strings.validationModelImage
                        else -> onConfirm(
                            CatalogModelEntity(
                                title = trimmed,
                                category = category,
                                description = description.trim(),
                                featuredOnHome = true
                            ),
                            pickedUri
                        )
                    }
                },
                modifier = Modifier.testTag("save_model_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

private fun categoryDisplayName(code: String, strings: AppStrings): String = when (code) {
    "DRESS" -> strings.templateDress
    "CAFTAN" -> strings.templateCaftan
    "JELLABA" -> strings.templateJellaba
    "SUIT" -> strings.templateSuit
    "ABAYA" -> strings.templateAbaya
    "STUDIO_PRODUCT" -> strings.navStudio
    else -> code
}
