package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.backup.PdfExportManager
import com.example.data.local.ClientEntity
import com.example.data.local.DesignEntity
import com.example.data.local.MeasurementEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PaymentEntity
import com.example.data.prefs.AtelierSettings
import com.example.domain.TailorCalculations
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.components.ClientAvatar
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.OrderStatusChip
import com.example.ui.theme.BurgundyAlert
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldPrimary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClientDetailScreen(
    client: ClientEntity,
    measurements: List<MeasurementEntity>,
    designs: List<DesignEntity>,
    orders: List<OrderEntity>,
    payments: List<PaymentEntity>,
    settings: AtelierSettings,
    onBack: () -> Unit,
    onSaveClient: (ClientEntity) -> Unit,
    onDeleteClient: (ClientEntity) -> Unit,
    onSaveMeasurement: (MeasurementEntity) -> Unit,
    onDeleteMeasurement: (MeasurementEntity) -> Unit,
    onOpenCameraMeasure: (Long) -> Unit,
    onOpenDesignInStudio: (Long) -> Unit,
    onOpenTryOnForDesign: (Long) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var useInches by remember { mutableStateOf(false) }
    var showEditClient by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var editingMeasurement by remember { mutableStateOf<MeasurementEntity?>(null) }

    val totalBilled = orders.sumOf { it.sellingPrice }
    val totalPaid = payments.sumOf { it.amount }
    val remaining = (totalBilled - totalPaid).coerceAtLeast(0.0)

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(client.name, maxLines = 1) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                }
            },
            actions = {
                IconButton(onClick = { showEditClient = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                }
                IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = BurgundyAlert)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        // Profile Summary Header
        AtelierCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClientAvatar(name = client.name, photoUri = client.photoUri, sizeDp = 56)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(client.phone, style = MaterialTheme.typography.titleSmall)
                        if (client.address.isNotBlank()) {
                            Text(
                                client.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${strings.registeredOn}: ${TailorCalculations.formatDate(client.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { PdfExportManager.dialPhone(context, client.phone) }) {
                        Icon(Icons.Rounded.Call, contentDescription = strings.callClient, tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = {
                        PdfExportManager.openWhatsAppMessage(context, client.phone, "السلام عليكم ${client.name}")
                    }) {
                        Icon(Icons.Rounded.Chat, contentDescription = strings.whatsappClient, tint = EmeraldSuccess)
                    }
                }
                if (client.notes.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = client.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.measurements) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.clientGallery) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.navOrders) })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (useInches) strings.unitInch else strings.unitCm,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = useInches,
                                    onCheckedChange = { useInches = it }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenCameraMeasure(client.id) },
                                    modifier = Modifier.testTag("client_camera_measure_btn")
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.cameraMeasure)
                                }
                                Button(
                                    onClick = {
                                        editingMeasurement = TailorCalculations.defaultTemplateFor("MEN", "SUIT", client.id)
                                    },
                                    modifier = Modifier.testTag("client_add_measurement_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.addMeasurement)
                                }
                            }
                        }
                    }

                    if (measurements.isEmpty()) {
                        item {
                            EmptyAtelierState(message = strings.noMeasurementsYet, showIllustration = false)
                        }
                    } else {
                        items(measurements, key = { it.id }) { m ->
                            val unit = if (useInches) strings.unitInch else strings.unitCm
                            AtelierCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Straighten, contentDescription = null, tint = GoldPrimary)
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "${templateLabel(m.garmentTemplate, strings)} • ${categoryLabel(m.category, strings)}",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                Text(
                                                    text = "${TailorCalculations.formatDate(m.recordedAt)} (${m.source})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { editingMeasurement = m }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                            }
                                            IconButton(onClick = { onDeleteMeasurement(m) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = BurgundyAlert)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    val summaryFields = listOf(
                                        strings.fieldTotalLength to m.totalLength,
                                        strings.fieldShoulder to m.shoulder,
                                        strings.fieldChest to m.chest,
                                        strings.fieldWaist to m.waist,
                                        strings.fieldHip to m.hip,
                                        strings.fieldSleeveLength to m.sleeveLength,
                                        strings.fieldArmCircumference to m.armCircumference,
                                        strings.fieldWrist to m.wrist,
                                        strings.fieldNeck to m.neck,
                                        strings.fieldBackLength to m.backLength,
                                        strings.fieldTrouserLength to m.trouserLength,
                                        strings.fieldThigh to m.thigh,
                                        strings.fieldKnee to m.knee,
                                        strings.fieldAnkleHem to m.ankleHem,
                                        strings.fieldCrotchRise to m.crotchRise
                                    ).filter { it.second > 0.0 }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        summaryFields.forEach { (label, value) ->
                                            Text(
                                                text = "$label: ${TailorCalculations.formatMeasurement(value, useInches)} $unit",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                    if (m.notes.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = m.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (designs.isEmpty()) {
                        item { EmptyAtelierState(message = strings.noDesignsYet, showIllustration = false) }
                    } else {
                        items(designs, key = { it.id }) { design ->
                            AtelierCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(design.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${design.garmentCut} • ${design.fabricPattern} • ${TailorCalculations.formatDate(design.createdAt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row {
                                            OutlinedButton(onClick = { onOpenDesignInStudio(client.id) }) {
                                                Text(strings.navStudio)
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Button(onClick = { onOpenTryOnForDesign(design.id) }) {
                                                Icon(Icons.Rounded.Checkroom, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.virtualTryOn)
                                            }
                                        }
                                    }
                                    if (!design.tryOnPhotoPath.isNullOrBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        AsyncImage(
                                            model = design.tryOnPhotoPath,
                                            contentDescription = design.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(180.dp)
                                                .clip(MaterialTheme.shapes.medium)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AtelierCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(strings.totalBilled, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            TailorCalculations.formatCurrency(totalBilled, settings.currency),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    Column {
                                        Text(strings.totalPaid, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            TailorCalculations.formatCurrency(totalPaid, settings.currency),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = EmeraldSuccess
                                        )
                                    }
                                    Column {
                                        Text(strings.remainingDebt, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            TailorCalculations.formatCurrency(remaining, settings.currency),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (remaining > 0) BurgundyAlert else EmeraldSuccess
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val uri = PdfExportManager.exportClientStatementPdf(
                                                context, settings.shopName, settings.currency, client, orders, payments
                                            )
                                            PdfExportManager.shareFile(context, uri, "application/pdf", strings.exportStatementPdf)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.exportStatementPdf, maxLines = 1)
                                    }
                                    if (remaining > 0) {
                                        Button(
                                            onClick = {
                                                val msg = String.format(
                                                    strings.debtReminderTemplate,
                                                    client.name,
                                                    settings.shopName,
                                                    TailorCalculations.formatCurrency(remaining, settings.currency)
                                                )
                                                PdfExportManager.openWhatsAppMessage(context, client.phone, msg)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.whatsappClient, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    items(orders, key = { it.id }) { order ->
                        AtelierCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(order.garmentType, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${strings.deliveryDate}: ${TailorCalculations.formatDate(order.deliveryDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    OrderStatusChip(order.status)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        TailorCalculations.formatCurrency(order.sellingPrice, settings.currency),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditClient) {
        ClientFormDialog(
            initial = client,
            onDismiss = { showEditClient = false },
            onConfirm = { updated ->
                onSaveClient(updated)
                showEditClient = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteClient) },
            text = { Text(strings.confirmDeleteClient) },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDeleteClient(client)
                    onBack()
                }) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    editingMeasurement?.let { m ->
        MeasurementEditorDialog(
            initial = m,
            useInchesInitial = useInches,
            onDismiss = { editingMeasurement = null },
            onSave = { saved ->
                onSaveMeasurement(saved)
                editingMeasurement = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeasurementEditorDialog(
    initial: MeasurementEntity,
    useInchesInitial: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (MeasurementEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    var category by remember { mutableStateOf(initial.category) }
    var template by remember { mutableStateOf(initial.garmentTemplate) }
    var useInches by remember { mutableStateOf(useInchesInitial) }
    var notes by remember { mutableStateOf(initial.notes) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun fmt(v: Double) = TailorCalculations.formatMeasurement(v, useInches)

    var totalLength by remember { mutableStateOf(fmt(initial.totalLength)) }
    var shoulder by remember { mutableStateOf(fmt(initial.shoulder)) }
    var chest by remember { mutableStateOf(fmt(initial.chest)) }
    var waist by remember { mutableStateOf(fmt(initial.waist)) }
    var hip by remember { mutableStateOf(fmt(initial.hip)) }
    var sleeveLength by remember { mutableStateOf(fmt(initial.sleeveLength)) }
    var armCirc by remember { mutableStateOf(fmt(initial.armCircumference)) }
    var wrist by remember { mutableStateOf(fmt(initial.wrist)) }
    var neck by remember { mutableStateOf(fmt(initial.neck)) }
    var backLength by remember { mutableStateOf(fmt(initial.backLength)) }
    var trouserLength by remember { mutableStateOf(fmt(initial.trouserLength)) }
    var thigh by remember { mutableStateOf(fmt(initial.thigh)) }
    var knee by remember { mutableStateOf(fmt(initial.knee)) }
    var ankleHem by remember { mutableStateOf(fmt(initial.ankleHem)) }
    var crotchRise by remember { mutableStateOf(fmt(initial.crotchRise)) }

    val templatesForCategory = when (category) {
        "WOMEN" -> listOf("DRESS", "SKIRT", "CAFTAN", "ABAYA")
        "KIDS" -> listOf("KIDS", "SHIRT", "TROUSERS")
        else -> listOf("SHIRT", "TROUSERS", "SUIT", "JELLABA", "ABAYA")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addMeasurement) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("MEN", "WOMEN", "KIDS").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                template = when (cat) {
                                    "WOMEN" -> "CAFTAN"
                                    "KIDS" -> "KIDS"
                                    else -> "SUIT"
                                }
                            },
                            label = { Text(categoryLabel(cat, strings)) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    templatesForCategory.forEach { tpl ->
                        FilterChip(
                            selected = template == tpl,
                            onClick = { template = tpl },
                            label = { Text(templateLabel(tpl, strings)) }
                        )
                    }
                }

                val fields = listOf(
                    Triple(strings.fieldTotalLength, totalLength) { v: String -> totalLength = v },
                    Triple(strings.fieldShoulder, shoulder) { v: String -> shoulder = v },
                    Triple(strings.fieldChest, chest) { v: String -> chest = v },
                    Triple(strings.fieldWaist, waist) { v: String -> waist = v },
                    Triple(strings.fieldHip, hip) { v: String -> hip = v },
                    Triple(strings.fieldSleeveLength, sleeveLength) { v: String -> sleeveLength = v },
                    Triple(strings.fieldArmCircumference, armCirc) { v: String -> armCirc = v },
                    Triple(strings.fieldWrist, wrist) { v: String -> wrist = v },
                    Triple(strings.fieldNeck, neck) { v: String -> neck = v },
                    Triple(strings.fieldBackLength, backLength) { v: String -> backLength = v },
                    Triple(strings.fieldTrouserLength, trouserLength) { v: String -> trouserLength = v },
                    Triple(strings.fieldThigh, thigh) { v: String -> thigh = v },
                    Triple(strings.fieldKnee, knee) { v: String -> knee = v },
                    Triple(strings.fieldAnkleHem, ankleHem) { v: String -> ankleHem = v },
                    Triple(strings.fieldCrotchRise, crotchRise) { v: String -> crotchRise = v }
                )

                val unitSuffix = if (useInches) strings.unitInch else strings.unitCm
                fields.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (label, value, setter) ->
                            OutlinedTextField(
                                value = value,
                                onValueChange = { setter(it); errorMsg = null },
                                label = { Text("$label ($unitSuffix)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.measurementNotes) },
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
                    fun parseCm(raw: String): Double? {
                        if (raw.isBlank()) return 0.0
                        val num = raw.replace(',', '.').toDoubleOrNull() ?: return null
                        if (num < 0.0) return null
                        return if (useInches) TailorCalculations.inchToCm(num) else num
                    }

                    val parsed = listOf(
                        parseCm(totalLength), parseCm(shoulder), parseCm(chest),
                        parseCm(waist), parseCm(hip), parseCm(sleeveLength),
                        parseCm(armCirc), parseCm(wrist), parseCm(neck),
                        parseCm(backLength), parseCm(trouserLength), parseCm(thigh),
                        parseCm(knee), parseCm(ankleHem), parseCm(crotchRise)
                    )
                    if (parsed.any { it == null }) {
                        errorMsg = strings.validationMeasurementPositive
                    } else {
                        onSave(
                            initial.copy(
                                category = category,
                                garmentTemplate = template,
                                recordedAt = if (initial.id == 0L) System.currentTimeMillis() else initial.recordedAt,
                                totalLength = parsed[0]!!,
                                shoulder = parsed[1]!!,
                                chest = parsed[2]!!,
                                waist = parsed[3]!!,
                                hip = parsed[4]!!,
                                sleeveLength = parsed[5]!!,
                                armCircumference = parsed[6]!!,
                                wrist = parsed[7]!!,
                                neck = parsed[8]!!,
                                backLength = parsed[9]!!,
                                trouserLength = parsed[10]!!,
                                thigh = parsed[11]!!,
                                knee = parsed[12]!!,
                                ankleHem = parsed[13]!!,
                                crotchRise = parsed[14]!!,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_measurement_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

private fun categoryLabel(code: String, strings: AppStrings): String = when (code) {
    "MEN" -> strings.categoryMen
    "WOMEN" -> strings.categoryWomen
    "KIDS" -> strings.categoryKids
    else -> code
}

private fun templateLabel(code: String, strings: AppStrings): String = when (code) {
    "SHIRT" -> strings.templateShirt
    "TROUSERS" -> strings.templateTrousers
    "SUIT" -> strings.templateSuit
    "JELLABA" -> strings.templateJellaba
    "ABAYA" -> strings.templateAbaya
    "DRESS" -> strings.templateDress
    "SKIRT" -> strings.templateSkirt
    "CAFTAN" -> strings.templateCaftan
    "KIDS" -> strings.templateKids
    else -> code
}
