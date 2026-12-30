package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.backup.PdfExportManager
import com.example.data.local.CatalogModelEntity
import com.example.data.local.ClientEntity
import com.example.data.local.DesignEntity
import com.example.data.local.MeasurementEntity
import com.example.data.prefs.AtelierSettings
import com.example.domain.TailorCalculations
import com.example.domain.TailorStyleAdvisor
import com.example.domain.TailoringOccasion
import com.example.domain.TailoringSeason
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.studio.DrawStroke
import com.example.ui.studio.GarmentRenderer
import com.example.ui.studio.ImportModelPickerDialog
import com.example.ui.studio.PatternDraftingEngine
import com.example.ui.studio.PatternDraftingSection
import com.example.ui.studio.StrokePoint
import com.example.ui.studio.StudioLayerVisibility
import com.example.ui.theme.GoldPrimary

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DesignStudioScreen(
    clients: List<ClientEntity>,
    measurements: List<MeasurementEntity>,
    designs: List<DesignEntity>,
    catalogModels: List<CatalogModelEntity> = emptyList(),
    activeClientId: Long?,
    settings: AtelierSettings,
    onSelectClient: (Long) -> Unit,
    onSaveDesign: (DesignEntity, Bitmap) -> Unit,
    onSaveMeasurement: (MeasurementEntity) -> Unit = {},
    onOpenVirtualTryOn: (Long) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val language = AppLanguage.fromCode(settings.languageCode)

    val selectedClient = clients.firstOrNull { it.id == activeClientId } ?: clients.firstOrNull()
    val clientMeasurements = remember(measurements, selectedClient) {
        measurements.filter { it.clientId == selectedClient?.id }
    }
    var selectedMeasurementId by remember(selectedClient?.id, clientMeasurements) {
        mutableStateOf(clientMeasurements.firstOrNull()?.id)
    }
    val activeMeasurement = remember(clientMeasurements, selectedMeasurementId) {
        clientMeasurements.firstOrNull { it.id == selectedMeasurementId } ?: clientMeasurements.firstOrNull()
    }

    var title by remember { mutableStateOf("") }
    var bodyType by remember { mutableStateOf("FEMALE") }
    var garmentCut by remember { mutableStateOf("CAFTAN") }
    var collarStyle by remember { mutableStateOf("ROYAL") }
    var sleeveStyle by remember { mutableStateOf("FLARED") }
    var buttonStyle by remember { mutableStateOf("GOLD_SFIFA") }
    var pocketStyle by remember { mutableStateOf("HIDDEN") }
    var lengthStyle by remember { mutableStateOf("FLOOR") }
    var embroideryStyle by remember { mutableStateOf("ZOUAK_GOLD") }
    var fabricColorHex by remember { mutableStateOf("#1B2A41") }
    var fabricPattern by remember { mutableStateOf("BROCADE") }
    var fabricImageUri by remember { mutableStateOf<String?>(null) }
    var fabricBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var layers by remember { mutableStateOf(StudioLayerVisibility()) }
    var studioMode by remember { mutableIntStateOf(0) } // 0 = Mannequin Design, 1 = Pattern Drafting
    var toolTab by remember { mutableIntStateOf(0) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var useInches by remember { mutableStateOf(false) }

    // Imported Model & Pattern state
    var showModelPicker by remember { mutableStateOf(false) }
    var selectedReferenceModel by remember { mutableStateOf<CatalogModelEntity?>(null) }
    var showMeasurementEditor by remember { mutableStateOf(false) }
    val designsById = remember(designs) { designs.associateBy { it.id } }
    val linkedReferenceDesign = selectedReferenceModel?.designId?.let { designsById[it] }

    // Drawing state
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    val redoStack = remember { mutableStateListOf<DrawStroke>() }
    val patternChalkStrokes = remember { mutableStateListOf<DrawStroke>() }
    val patternChalkRedo = remember { mutableStateListOf<DrawStroke>() }
    var currentBrushColor by remember { mutableStateOf("#C9A227") }
    var brushWidth by remember { mutableFloatStateOf(6f) }
    var drawingEnabled by remember { mutableStateOf(false) }

    var clientMenuOpen by remember { mutableStateOf(false) }
    var occasion by remember { mutableStateOf(TailoringOccasion.WEDDING) }
    var season by remember { mutableStateOf(TailoringSeason.SPRING_AUTUMN) }
    var savedBanner by remember { mutableStateOf(false) }

    val fabricPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            fabricImageUri = uri.toString()
            fabricPattern = "CUSTOM"
            fabricBitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                        .copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.getOrNull()
        }
    }

    val currentDesign = DesignEntity(
        clientId = selectedClient?.id ?: 0L,
        title = title.ifBlank { "$garmentCut • ${selectedClient?.name ?: ""}" },
        bodyType = bodyType,
        garmentCut = garmentCut,
        collarStyle = collarStyle,
        sleeveStyle = sleeveStyle,
        buttonStyle = buttonStyle,
        pocketStyle = pocketStyle,
        lengthStyle = lengthStyle,
        embroideryStyle = embroideryStyle,
        fabricColorHex = fabricColorHex,
        fabricPattern = fabricPattern,
        fabricImageUri = fabricImageUri,
        strokesJson = GarmentRenderer.encodeStrokes(strokes)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Bar: Client Picker, Import From Models, Zoom
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box {
                    OutlinedButton(
                        onClick = { clientMenuOpen = true },
                        modifier = Modifier.testTag("studio_client_picker")
                    ) {
                        Text(
                            text = selectedClient?.name ?: strings.selectClient,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = clientMenuOpen, onDismissRequest = { clientMenuOpen = false }) {
                        clients.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name) },
                                onClick = {
                                    onSelectClient(c.id)
                                    clientMenuOpen = false
                                }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showModelPicker = true },
                    modifier = Modifier.testTag("import_from_models_btn")
                ) {
                    Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.importFromModels, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.7f) }) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = null)
                }
                IconButton(onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(2.0f) }) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = null)
                }
                TextButton(onClick = { zoomScale = 1f }) {
                    Text(strings.zoomReset, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Studio Mode Switcher: Design Mannequin vs Pattern Drafting
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = studioMode == 0,
                onClick = { studioMode = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Rounded.Checkroom, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("studio_mode_design")
            ) {
                Text(strings.designStudioTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SegmentedButton(
                selected = studioMode == 1,
                onClick = { studioMode = 1; drawingEnabled = false },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Rounded.Architecture, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("studio_mode_pattern")
            ) {
                Text(strings.patternTab, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        val computedPatternSpec = remember(garmentCut, activeMeasurement, bodyType, lengthStyle, sleeveStyle, collarStyle) {
            PatternDraftingEngine.computePatternSpec(
                garmentCut = garmentCut,
                measurement = activeMeasurement,
                bodyType = bodyType,
                lengthStyle = lengthStyle,
                sleeveStyle = sleeveStyle,
                collarStyle = collarStyle
            )
        }

        if (studioMode == 1) {
            PatternDraftingSection(
                spec = computedPatternSpec,
                selectedClient = selectedClient,
                clientMeasurements = clientMeasurements,
                selectedMeasurementId = selectedMeasurementId,
                onSelectMeasurement = { selectedMeasurementId = it },
                onEditMeasurement = { showMeasurementEditor = true },
                garmentCut = garmentCut,
                onChangeGarmentCut = { newCut ->
                    garmentCut = newCut
                    if (newCut in listOf("DRESS", "CAFTAN", "ABAYA")) {
                        bodyType = "FEMALE"
                        lengthStyle = "FLOOR"
                    } else if (newCut == "SUIT") {
                        bodyType = "MALE"
                        lengthStyle = "STANDARD"
                    }
                },
                selectedReferenceModel = selectedReferenceModel,
                linkedReferenceDesign = linkedReferenceDesign,
                onClearReferenceModel = { selectedReferenceModel = null },
                useInches = useInches,
                onToggleInches = { useInches = it },
                zoomScale = zoomScale,
                chalkStrokes = patternChalkStrokes,
                chalkRedoStack = patternChalkRedo,
                shopName = settings.shopName,
                designTitle = currentDesign.title
            )
        } else {
        // Interactive Mannequin & Drawing Canvas
        AtelierCard(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                        .pointerInput(drawingEnabled, currentBrushColor, brushWidth) {
                            if (!drawingEnabled) return@pointerInput
                            detectDragGestures(
                                onDragStart = { offset ->
                                    redoStack.clear()
                                    val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                    strokes.add(
                                        DrawStroke(
                                            colorHex = currentBrushColor,
                                            width = brushWidth,
                                            points = listOf(StrokePoint(nx, ny))
                                        )
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val last = strokes.lastOrNull() ?: return@detectDragGestures
                                    val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                                    strokes[strokes.lastIndex] = last.copy(
                                        points = last.points + StrokePoint(nx, ny)
                                    )
                                }
                            )
                        }
                ) {
                    drawIntoCanvas { composeCanvas ->
                        GarmentRenderer.drawToAndroidCanvas(
                            canvas = composeCanvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            design = currentDesign,
                            measurement = activeMeasurement,
                            strokes = strokes,
                            layers = layers,
                            includeMannequin = true,
                            fabricTextureBitmap = fabricBitmap
                        )
                    }
                }
            }
        }

        // Body Type Selector
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "MALE" to strings.bodyTypeMale,
                "FEMALE" to strings.bodyTypeFemale,
                "CHILD" to strings.bodyTypeChild
            ).forEach { (code, label) ->
                FilterChip(
                    selected = bodyType == code,
                    onClick = { bodyType = code },
                    label = { Text(label) }
                )
            }
        }

        // Tool Tabs: Fabric/Parts | Free Draw | Layers | Smart Advisor
        PrimaryTabRow(selectedTabIndex = toolTab) {
            Tab(selected = toolTab == 0, onClick = { toolTab = 0; drawingEnabled = false }, text = { Text(strings.fabricTab) })
            Tab(selected = toolTab == 1, onClick = { toolTab = 1; drawingEnabled = true }, text = { Text(strings.drawTab) })
            Tab(selected = toolTab == 2, onClick = { toolTab = 2; drawingEnabled = false }, text = { Text(strings.layersTab) })
            Tab(selected = toolTab == 3, onClick = { toolTab = 3; drawingEnabled = false }, text = { Text(strings.advisorTab) })
        }

        when (toolTab) {
            0 -> {
                AtelierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Color Swatches + Upload Custom Fabric
                        val palette = listOf("#1B2A41", "#8B1E2F", "#164A3D", "#C9A227", "#2B303A", "#EFE5D1", "#5C3A21", "#3B2654")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                palette.forEach { hex ->
                                    val c = Color(GarmentRenderer.parseColor(hex))
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (fabricColorHex == hex) 3.dp else 1.dp,
                                                color = if (fabricColorHex == hex) GoldPrimary else Color.Gray,
                                                shape = CircleShape
                                            )
                                            .clickable { fabricColorHex = hex }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("SOLID", "PINSTRIPE", "HERRINGBONE", "BROCADE", "FLORAL").forEach { pat ->
                                FilterChip(
                                    selected = fabricPattern == pat,
                                    onClick = { fabricPattern = pat },
                                    label = { Text(pat) }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    fabricPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.uploadFabricPhoto)
                            }
                        }

                        // Garment Parts
                        PartChipRow(strings.partCut, listOf("CAFTAN", "SUIT", "DRESS", "JELLABA", "SHIRT", "ABAYA"), garmentCut) { garmentCut = it }
                        PartChipRow(strings.partCollar, listOf("ROYAL", "MANDARIN", "NOTCH_LAPEL", "V_NECK", "SHAWL"), collarStyle) { collarStyle = it }
                        PartChipRow(strings.partSleeves, listOf("LONG", "SHORT", "FLARED", "CUFFED", "SLEEVELESS"), sleeveStyle) { sleeveStyle = it }
                        PartChipRow(strings.partButtons, listOf("GOLD_SFIFA", "SINGLE", "DOUBLE_BREASTED", "HIDDEN"), buttonStyle) { buttonStyle = it }
                        PartChipRow(strings.partPockets, listOf("HIDDEN", "PATCH", "WELT", "FLAP"), pocketStyle) { pocketStyle = it }
                        PartChipRow(strings.partLength, listOf("SHORT", "STANDARD", "KNEE", "FLOOR"), lengthStyle) { lengthStyle = it }
                        PartChipRow(strings.partEmbroidery, listOf("NONE", "ZOUAK_GOLD", "CHEST_ORNAMENT", "HEM_BORDER"), embroideryStyle) { embroideryStyle = it }
                    }
                }
            }

            1 -> {
                AtelierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("#C9A227", "#FAF6EE", "#8B1E2F", "#1B2A41", "#164A3D").forEach { hex ->
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(GarmentRenderer.parseColor(hex)))
                                            .border(
                                                if (currentBrushColor == hex) 3.dp else 1.dp,
                                                if (currentBrushColor == hex) GoldPrimary else Color.Gray,
                                                CircleShape
                                            )
                                            .clickable { currentBrushColor = hex }
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        if (strokes.isNotEmpty()) {
                                            redoStack.add(strokes.removeAt(strokes.lastIndex))
                                        }
                                    }
                                ) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = strings.undo) }
                                IconButton(
                                    onClick = {
                                        if (redoStack.isNotEmpty()) {
                                            strokes.add(redoStack.removeAt(redoStack.lastIndex))
                                        }
                                    }
                                ) { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = strings.redo) }
                                IconButton(
                                    onClick = {
                                        strokes.clear()
                                        redoStack.clear()
                                    }
                                ) { Icon(Icons.Rounded.DeleteSweep, contentDescription = strings.clearDrawing) }
                            }
                        }
                        Slider(
                            value = brushWidth,
                            onValueChange = { brushWidth = it },
                            valueRange = 2f..18f
                        )
                    }
                }
            }

            2 -> {
                AtelierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        LayerToggleRow("Mannequin", layers.mannequin) { layers = layers.copy(mannequin = it) }
                        LayerToggleRow(strings.fabricTab, layers.garment) { layers = layers.copy(garment = it) }
                        LayerToggleRow(strings.partEmbroidery, layers.embroidery) { layers = layers.copy(embroidery = it) }
                        LayerToggleRow(strings.drawTab, layers.freehand) { layers = layers.copy(freehand = it) }
                    }
                }
            }

            3 -> {
                AtelierCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GoldPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.smartStyleSuggestions, style = MaterialTheme.typography.titleSmall)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TailoringOccasion.entries.forEach { occ ->
                                FilterChip(
                                    selected = occasion == occ,
                                    onClick = { occasion = occ },
                                    label = { Text(occ.name) }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TailoringSeason.entries.forEach { s ->
                                FilterChip(
                                    selected = season == s,
                                    onClick = { season = s },
                                    label = { Text(s.name) }
                                )
                            }
                        }
                        val suggestions = TailorStyleAdvisor.getSuggestions(occasion, season, language)
                        suggestions.forEach { sug ->
                            AtelierCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { fabricColorHex = sug.primaryHex }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(GarmentRenderer.parseColor(sug.primaryHex)))
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(GarmentRenderer.parseColor(sug.accentHex)))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(sug.paletteName, style = MaterialTheme.typography.titleSmall)
                                        Text(sug.fabricRecommendation, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            sug.tailoringTip,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        } // end studioMode == 0

        OutlinedTextField(
            value = title,
            onValueChange = { title = it; savedBanner = false },
            label = { Text(strings.designTitleHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (savedBanner) {
            Text(
                text = "✓ ${strings.saveDesignToClient}",
                style = MaterialTheme.typography.labelLarge,
                color = GoldPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        // Save & Export Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val transparentGarment = GarmentRenderer.renderDesignBitmap(
                        design = currentDesign,
                        measurement = activeMeasurement,
                        strokes = strokes,
                        layers = layers,
                        includeMannequin = false,
                        fabricTextureBitmap = fabricBitmap
                    )
                    onSaveDesign(currentDesign, transparentGarment)
                    savedBanner = true
                },
                enabled = selectedClient != null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_design_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.saveDesignToClient, maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val bmp = GarmentRenderer.renderDesignBitmap(
                        design = currentDesign,
                        measurement = activeMeasurement,
                        strokes = strokes,
                        layers = layers,
                        includeMannequin = true,
                        fabricTextureBitmap = fabricBitmap
                    )
                    val uri = PdfExportManager.exportBitmapForShare(context, bmp, "design")
                    PdfExportManager.shareFile(context, uri, "image/png", strings.exportPngShare)
                }
            ) {
                Icon(Icons.Rounded.Share, contentDescription = strings.exportPngShare)
            }
            OutlinedButton(
                onClick = {
                    val bmp = GarmentRenderer.renderDesignBitmap(
                        design = currentDesign,
                        measurement = activeMeasurement,
                        strokes = strokes,
                        layers = layers,
                        includeMannequin = true,
                        fabricTextureBitmap = fabricBitmap
                    )
                    val uri = PdfExportManager.exportDesignPdf(context, settings.shopName, currentDesign, bmp)
                    PdfExportManager.shareFile(context, uri, "application/pdf", strings.exportPdfShare)
                }
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = strings.exportPdfShare)
            }
        }

        val clientSavedDesigns = designs.filter { it.clientId == selectedClient?.id }
        if (clientSavedDesigns.isNotEmpty()) {
            Text(strings.clientGallery, style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                clientSavedDesigns.forEach { d ->
                    AtelierCard(
                        onClick = {
                            title = d.title
                            bodyType = d.bodyType
                            garmentCut = d.garmentCut
                            collarStyle = d.collarStyle
                            sleeveStyle = d.sleeveStyle
                            buttonStyle = d.buttonStyle
                            pocketStyle = d.pocketStyle
                            lengthStyle = d.lengthStyle
                            embroideryStyle = d.embroideryStyle
                            fabricColorHex = d.fabricColorHex
                            fabricPattern = d.fabricPattern
                            strokes.clear()
                            strokes.addAll(GarmentRenderer.decodeStrokes(d.strokesJson))
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(d.title, style = MaterialTheme.typography.labelLarge)
                            IconButton(
                                onClick = { onOpenVirtualTryOn(d.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Checkroom, contentDescription = strings.virtualTryOn, tint = GoldPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showModelPicker) {
        ImportModelPickerDialog(
            models = catalogModels,
            designsById = designsById,
            strings = strings,
            onDismiss = { showModelPicker = false },
            onSelectModel = { model ->
                selectedReferenceModel = model
                title = model.title
                val linked = model.designId?.let { designsById[it] }
                if (linked != null) {
                    bodyType = linked.bodyType
                    garmentCut = linked.garmentCut
                    collarStyle = linked.collarStyle
                    sleeveStyle = linked.sleeveStyle
                    buttonStyle = linked.buttonStyle
                    pocketStyle = linked.pocketStyle
                    lengthStyle = linked.lengthStyle
                    embroideryStyle = linked.embroideryStyle
                    fabricColorHex = linked.fabricColorHex
                    fabricPattern = linked.fabricPattern
                } else {
                    when (model.category) {
                        "DRESS" -> {
                            garmentCut = "DRESS"
                            bodyType = "FEMALE"
                            lengthStyle = "FLOOR"
                        }
                        "CAFTAN" -> {
                            garmentCut = "CAFTAN"
                            bodyType = "FEMALE"
                            lengthStyle = "FLOOR"
                        }
                        "ABAYA" -> {
                            garmentCut = "ABAYA"
                            bodyType = "FEMALE"
                            lengthStyle = "FLOOR"
                        }
                        "JELLABA" -> {
                            garmentCut = "JELLABA"
                            lengthStyle = "FLOOR"
                        }
                        "SUIT" -> {
                            garmentCut = "SUIT"
                            bodyType = "MALE"
                            lengthStyle = "STANDARD"
                        }
                        else -> {
                            garmentCut = "DRESS"
                            bodyType = "FEMALE"
                        }
                    }
                }
                studioMode = 1
                drawingEnabled = false
                showModelPicker = false
            }
        )
    }

    if (showMeasurementEditor && selectedClient != null) {
        val initialMeasurement = activeMeasurement ?: TailorCalculations.defaultTemplateFor(
            category = when {
                bodyType == "CHILD" -> "KIDS"
                garmentCut in listOf("DRESS", "CAFTAN", "ABAYA") || bodyType == "FEMALE" -> "WOMEN"
                else -> "MEN"
            },
            template = garmentCut,
            clientId = selectedClient.id
        )
        MeasurementEditorDialog(
            initial = initialMeasurement,
            useInchesInitial = useInches,
            onDismiss = { showMeasurementEditor = false },
            onSave = { updated ->
                onSaveMeasurement(updated)
                showMeasurementEditor = false
            }
        )
    }
}

@Composable
private fun PartChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { opt ->
                FilterChip(
                    selected = selected == opt,
                    onClick = { onSelect(opt) },
                    label = { Text(opt, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun LayerToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Checkbox(checked = checked, onCheckedChange = onChange)
    }
}
