package com.example.ui.studio

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.backup.PdfExportManager
import com.example.data.local.CatalogModelEntity
import com.example.data.local.ClientEntity
import com.example.data.local.DesignEntity
import com.example.data.local.MeasurementEntity
import com.example.domain.TailorCalculations
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.theme.BurgundyAlert
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatternDraftingSection(
    spec: PatternSpec,
    selectedClient: ClientEntity?,
    clientMeasurements: List<MeasurementEntity>,
    selectedMeasurementId: Long?,
    onSelectMeasurement: (Long) -> Unit,
    onEditMeasurement: () -> Unit,
    garmentCut: String,
    onChangeGarmentCut: (String) -> Unit,
    selectedReferenceModel: CatalogModelEntity?,
    linkedReferenceDesign: DesignEntity?,
    onClearReferenceModel: () -> Unit,
    useInches: Boolean,
    onToggleInches: (Boolean) -> Unit,
    zoomScale: Float,
    chalkStrokes: MutableList<DrawStroke>,
    chalkRedoStack: MutableList<DrawStroke>,
    shopName: String,
    designTitle: String
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val unitLabel = if (useInches) strings.unitInch else strings.unitCm
    var chalkEnabled by remember { mutableStateOf(false) }
    var chalkColorHex by remember { mutableStateOf("#E3C25B") }

    // Reference Model Card (when a dress/suit was imported from Models)
    if (selectedReferenceModel != null) {
        AtelierCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModelThumbnailBox(
                    model = selectedReferenceModel,
                    linkedDesign = linkedReferenceDesign,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.selectedReferenceModel,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedReferenceModel.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedReferenceModel.description.isNotBlank()) {
                        Text(
                            text = selectedReferenceModel.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onClearReferenceModel) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close)
                }
            }
        }
    }

    // Garment Cut Quick Selector for Pattern Drafting
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            "DRESS" to strings.templateDress,
            "SUIT" to strings.templateSuit,
            "CAFTAN" to strings.templateCaftan,
            "JELLABA" to strings.templateJellaba,
            "ABAYA" to strings.templateAbaya,
            "SHIRT" to strings.templateShirt
        ).forEach { (code, label) ->
            FilterChip(
                selected = garmentCut == code,
                onClick = { onChangeGarmentCut(code) },
                label = { Text(label) }
            )
        }
    }

    // Architectural Blueprint Pattern Canvas
    AtelierCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(Color(0xFF102036))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                        .pointerInput(chalkEnabled, chalkColorHex) {
                            if (!chalkEnabled) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    chalkRedoStack.clear()
                                    val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                    chalkStrokes.add(
                                        DrawStroke(
                                            colorHex = chalkColorHex,
                                            width = 5f,
                                            points = listOf(StrokePoint(nx, ny))
                                        )
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val last = chalkStrokes.lastOrNull() ?: return@detectDragGestures
                                    val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                                    chalkStrokes[chalkStrokes.lastIndex] = last.copy(
                                        points = last.points + StrokePoint(nx, ny)
                                    )
                                }
                            )
                        }
                ) {
                    drawIntoCanvas { composeCanvas ->
                        PatternDraftingEngine.drawPatternToCanvas(
                            canvas = composeCanvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            spec = spec,
                            strings = strings,
                            useInches = useInches,
                            strokes = chalkStrokes
                        )
                    }
                }
            }

            // Chalk annotation & unit controls bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = chalkEnabled,
                        onClick = { chalkEnabled = !chalkEnabled },
                        leadingIcon = {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(strings.drawTab, style = MaterialTheme.typography.labelSmall) }
                    )
                    if (chalkEnabled) {
                        listOf("#E3C25B", "#FAF6EE", "#7CC4FA").forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(GarmentRenderer.parseColor(hex)))
                                    .border(
                                        if (chalkColorHex == hex) 2.dp else 1.dp,
                                        GoldPrimary,
                                        CircleShape
                                    )
                                    .clickable { chalkColorHex = hex }
                            )
                        }
                        IconButton(
                            onClick = {
                                if (chalkStrokes.isNotEmpty()) {
                                    chalkRedoStack.add(chalkStrokes.removeAt(chalkStrokes.lastIndex))
                                }
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = strings.undo)
                        }
                        IconButton(
                            onClick = {
                                if (chalkRedoStack.isNotEmpty()) {
                                    chalkStrokes.add(chalkRedoStack.removeAt(chalkRedoStack.lastIndex))
                                }
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = strings.redo)
                        }
                        IconButton(
                            onClick = {
                                chalkStrokes.clear()
                                chalkRedoStack.clear()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = strings.clearDrawing)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = !useInches,
                        onClick = { onToggleInches(false) },
                        label = { Text(strings.unitCm) }
                    )
                    FilterChip(
                        selected = useInches,
                        onClick = { onToggleInches(true) },
                        label = { Text(strings.unitInch) }
                    )
                }
            }
        }
    }

    // Export Pattern PNG / PDF Buttons
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = {
                val bmp = PatternDraftingEngine.renderPatternBitmap(
                    spec = spec,
                    strings = strings,
                    useInches = useInches,
                    strokes = chalkStrokes
                )
                val uri = PdfExportManager.exportPatternPdf(
                    context = context,
                    shopName = shopName,
                    clientName = selectedClient?.name ?: "-",
                    designTitle = designTitle,
                    patternBitmap = bmp,
                    spec = spec,
                    useInches = useInches,
                    strings = strings
                )
                PdfExportManager.shareFile(context, uri, "application/pdf", strings.exportPatternPdf)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("export_pattern_pdf_btn")
        ) {
            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.exportPatternPdf, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = {
                val bmp = PatternDraftingEngine.renderPatternBitmap(
                    spec = spec,
                    strings = strings,
                    useInches = useInches,
                    strokes = chalkStrokes
                )
                val uri = PdfExportManager.exportBitmapForShare(context, bmp, "pattern_${spec.garmentCut}")
                PdfExportManager.shareFile(context, uri, "image/png", strings.exportPatternPng)
            },
            modifier = Modifier
                .weight(1f)
                .testTag("export_pattern_png_btn")
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.exportPatternPng, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }

    // Client Measurement Snapshot Selector & Fallback Warning
    AtelierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Architecture, contentDescription = null, tint = GoldPrimary)
                    Text(
                        text = strings.clientFullMeasurements,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = onEditMeasurement,
                    enabled = selectedClient != null,
                    modifier = Modifier.testTag("studio_edit_measurement_btn")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (clientMeasurements.isEmpty()) strings.addMeasurement else strings.edit)
                }
            }

            if (clientMeasurements.size > 1) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    clientMeasurements.forEach { snap ->
                        FilterChip(
                            selected = snap.id == selectedMeasurementId,
                            onClick = { onSelectMeasurement(snap.id) },
                            label = {
                                Text("${snap.garmentTemplate} • ${TailorCalculations.formatDate(snap.recordedAt)}")
                            }
                        )
                    }
                }
            }

            if (spec.usingStandardFallback) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BurgundyAlert.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noClientMeasurementFallback,
                        style = MaterialTheme.typography.bodySmall,
                        color = BurgundyAlert,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            val m = spec.resolvedMeasurement
            fun dim(cm: Double) = PatternDraftingEngine.formatDim(cm, useInches, unitLabel)

            val fullRows = listOf(
                strings.fieldTotalLength to dim(m.totalLength),
                strings.fieldShoulder to dim(m.shoulder),
                strings.fieldChest to dim(m.chest),
                strings.fieldWaist to dim(m.waist),
                strings.fieldHip to dim(m.hip),
                strings.fieldSleeveLength to dim(m.sleeveLength),
                strings.fieldArmCircumference to dim(m.armCircumference),
                strings.fieldWrist to dim(m.wrist),
                strings.fieldNeck to dim(m.neck),
                strings.fieldBackLength to dim(m.backLength),
                strings.fieldTrouserLength to dim(m.trouserLength),
                strings.fieldThigh to dim(m.thigh),
                strings.fieldKnee to dim(m.knee),
                strings.fieldAnkleHem to dim(m.ankleHem),
                strings.fieldCrotchRise to dim(m.crotchRise)
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fullRows.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (label, value) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.titleSmall,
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

    // Calculated Cutting Dimensions & Estimated Fabric Yardage Card
    AtelierCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            fun dim(cm: Double) = PatternDraftingEngine.formatDim(cm, useInches, unitLabel)

            Text(
                text = strings.patternCuttingDimensions,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            HorizontalDivider(color = GoldSoft.copy(alpha = 0.5f))

            val cuttingSpecs = listOf(
                strings.quarterChestEase to dim(spec.quarterChestCm),
                strings.quarterWaistDart to dim(spec.quarterWaistCm),
                strings.quarterHipEase to dim(spec.quarterHipCm),
                strings.armholeDepth to dim(spec.armholeDepthCm),
                strings.neckOpening to "${dim(spec.neckWidthCm)} × ${dim(spec.neckFrontDropCm)}",
                strings.sleeveCapHeight to dim(spec.sleeveCapHeightCm),
                strings.hemSweep to dim(spec.hemHalfWidthCm * 2.0)
            )

            cuttingSpecs.forEach { (label, valStr) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium)
                    Text(valStr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = GoldSoft.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.estimatedFabricMeters,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyDeep
                ) {
                    Text(
                        text = "${spec.estimatedFabricMeters} ${strings.metersUnit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = strings.seamAllowanceNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ImportModelPickerDialog(
    models: List<CatalogModelEntity>,
    designsById: Map<Long, DesignEntity>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSelectModel: (CatalogModelEntity) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.importFromModels) },
        text = {
            if (models.isEmpty()) {
                Text(strings.noModelsYet, style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    models.forEach { model ->
                        val linked = model.designId?.let { designsById[it] }
                        AtelierCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_model_${model.id}"),
                            onClick = { onSelectModel(model) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ModelThumbnailBox(
                                    model = model,
                                    linkedDesign = linked,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = model.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = model.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldPrimary
                                    )
                                    if (model.description.isNotBlank()) {
                                        Text(
                                            text = model.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}

@Composable
private fun ModelThumbnailBox(
    model: CatalogModelEntity,
    linkedDesign: DesignEntity?,
    modifier: Modifier = Modifier
) {
    val renderedBitmap: Bitmap? = remember(model.imagePath, linkedDesign) {
        if (model.imagePath.isNullOrBlank() && linkedDesign != null) {
            GarmentRenderer.renderDesignBitmap(
                design = linkedDesign,
                measurement = null,
                strokes = GarmentRenderer.decodeStrokes(linkedDesign.strokesJson),
                layers = StudioLayerVisibility(),
                includeMannequin = true,
                width = 240,
                height = 300
            )
        } else {
            null
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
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
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.Checkroom,
                    contentDescription = model.title,
                    tint = GoldPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
