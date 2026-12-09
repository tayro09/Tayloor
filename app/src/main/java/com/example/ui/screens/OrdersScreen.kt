package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ClientEntity
import com.example.data.local.DesignEntity
import com.example.data.local.MeasurementEntity
import com.example.data.local.OrderEntity
import com.example.domain.TailorCalculations
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.OrderStatusChip
import com.example.ui.theme.BurgundyAlert
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep

@Composable
fun OrdersScreen(
    orders: List<OrderEntity>,
    clients: List<ClientEntity>,
    measurements: List<MeasurementEntity>,
    designs: List<DesignEntity>,
    currency: String,
    openNewOrderImmediately: Boolean = false,
    onConsumeOpenNewOrder: () -> Unit = {},
    onSaveOrder: (OrderEntity, Double, String) -> Unit,
    onUpdateStatus: (OrderEntity, String) -> Unit,
    onDeleteOrder: (OrderEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val clientsById = remember(clients) { clients.associateBy { it.id } }

    var selectedStatus by remember { mutableStateOf("ALL") }
    var editingOrder by remember { mutableStateOf<OrderEntity?>(null) }
    var showNewOrderDialog by remember { mutableStateOf(openNewOrderImmediately) }

    if (openNewOrderImmediately) {
        onConsumeOpenNewOrder()
    }

    val filtered = remember(orders, selectedStatus) {
        if (selectedStatus == "ALL") orders else orders.filter { it.status == selectedStatus }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewOrderDialog = true },
                containerColor = NavyDeep,
                contentColor = GoldPrimary,
                modifier = Modifier.testTag("add_order_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.newOrder)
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
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val statuses = listOf(
                    "ALL" to strings.filterAll,
                    "IN_TAILORING" to strings.statusInTailoring,
                    "FITTING" to strings.statusFitting,
                    "READY" to strings.statusReady,
                    "DELIVERED" to strings.statusDelivered
                )
                statuses.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedStatus == code,
                        onClick = { selectedStatus = code },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyAtelierState(message = strings.noOrdersYet)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { order ->
                        val client = clientsById[order.clientId]
                        val isOverdue = order.status != "DELIVERED" && order.deliveryDate < System.currentTimeMillis()
                        var statusMenuOpen by remember { mutableStateOf(false) }

                        AtelierCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (isOverdue) BurgundyAlert else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(order.garmentType, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            client?.name ?: "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        OrderStatusChip(order.status)
                                        DropdownMenu(
                                            expanded = statusMenuOpen,
                                            onDismissRequest = { statusMenuOpen = false }
                                        ) {
                                            listOf(
                                                "IN_TAILORING" to strings.statusInTailoring,
                                                "FITTING" to strings.statusFitting,
                                                "READY" to strings.statusReady,
                                                "DELIVERED" to strings.statusDelivered
                                            ).forEach { (code, label) ->
                                                DropdownMenuItem(
                                                    text = { Text(label) },
                                                    onClick = {
                                                        onUpdateStatus(order, code)
                                                        statusMenuOpen = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${strings.deliveryDate}: ${TailorCalculations.formatDate(order.deliveryDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOverdue) BurgundyAlert else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    order.fittingDate?.let { fit ->
                                        Text(
                                            "${strings.fittingDate}: ${TailorCalculations.formatDate(fit)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            "${strings.totalCost}: ${TailorCalculations.formatCurrency(order.totalCost, currency)}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Text(
                                            "${strings.sellingPrice}: ${TailorCalculations.formatCurrency(order.sellingPrice, currency)} • ${strings.netProfit}: ${TailorCalculations.formatCurrency(order.profit, currency)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (order.profit >= 0) EmeraldSuccess else BurgundyAlert,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row {
                                        TextButton(onClick = { statusMenuOpen = true }) {
                                            Text(strings.edit)
                                        }
                                        IconButton(onClick = { editingOrder = order }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                        }
                                        IconButton(onClick = { onDeleteOrder(order) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = BurgundyAlert)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewOrderDialog || editingOrder != null) {
        OrderFormDialog(
            initial = editingOrder,
            clients = clients,
            measurements = measurements,
            designs = designs,
            currency = currency,
            onDismiss = {
                showNewOrderDialog = false
                editingOrder = null
            },
            onSave = { order, deposit ->
                onSaveOrder(order, deposit, "${strings.advanceDeposit}: ${order.garmentType}")
                showNewOrderDialog = false
                editingOrder = null
            }
        )
    }
}

@Composable
private fun OrderFormDialog(
    initial: OrderEntity?,
    clients: List<ClientEntity>,
    measurements: List<MeasurementEntity>,
    designs: List<DesignEntity>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (OrderEntity, Double) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedClientId by remember { mutableStateOf(initial?.clientId ?: clients.firstOrNull()?.id) }
    var selectedMeasurementId by remember { mutableStateOf(initial?.measurementId) }
    var selectedDesignId by remember { mutableStateOf(initial?.designId) }
    var garmentType by remember { mutableStateOf(initial?.garmentType ?: strings.templateSuit) }
    var status by remember { mutableStateOf(initial?.status ?: "IN_TAILORING") }
    var daysUntilDelivery by remember { mutableStateOf("7") }
    var daysUntilFitting by remember { mutableStateOf("3") }

    var fabricCost by remember { mutableStateOf(initial?.fabricCost?.toString() ?: "0") }
    var liningCost by remember { mutableStateOf(initial?.liningCost?.toString() ?: "0") }
    var buttonsCost by remember { mutableStateOf(initial?.buttonsCost?.toString() ?: "0") }
    var zippersCost by remember { mutableStateOf(initial?.zippersCost?.toString() ?: "0") }
    var threadCost by remember { mutableStateOf(initial?.threadCost?.toString() ?: "0") }
    var embroideryCost by remember { mutableStateOf(initial?.embroideryCost?.toString() ?: "0") }
    var laborCost by remember { mutableStateOf(initial?.laborCost?.toString() ?: "0") }
    var sellingPrice by remember { mutableStateOf(initial?.sellingPrice?.toString() ?: "") }
    var depositStr by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var clientDropdown by remember { mutableStateOf(false) }

    val totalCostVal = listOf(
        fabricCost, liningCost, buttonsCost, zippersCost, threadCost, embroideryCost, laborCost
    ).sumOf { it.toDoubleOrNull() ?: 0.0 }
    val sellingVal = sellingPrice.toDoubleOrNull() ?: 0.0
    val profitVal = sellingVal - totalCostVal

    val clientMeasurements = remember(measurements, selectedClientId) {
        measurements.filter { it.clientId == selectedClientId }
    }
    val clientDesigns = remember(designs, selectedClientId) {
        designs.filter { it.clientId == selectedClientId }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newOrder) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Client selector
                OutlinedButton(
                    onClick = { clientDropdown = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val cName = clients.firstOrNull { it.id == selectedClientId }?.name ?: strings.selectClient
                    Text("${strings.selectClient}: $cName")
                }
                DropdownMenu(expanded = clientDropdown, onDismissRequest = { clientDropdown = false }) {
                    clients.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c.name) },
                            onClick = {
                                selectedClientId = c.id
                                selectedMeasurementId = measurements.firstOrNull { it.clientId == c.id }?.id
                                selectedDesignId = designs.firstOrNull { it.clientId == c.id }?.id
                                clientDropdown = false
                            }
                        )
                    }
                }

                if (clientMeasurements.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        clientMeasurements.forEach { m ->
                            FilterChip(
                                selected = selectedMeasurementId == m.id,
                                onClick = { selectedMeasurementId = m.id },
                                label = { Text("${m.garmentTemplate} (${TailorCalculations.formatDate(m.recordedAt)})") }
                            )
                        }
                    }
                }
                if (clientDesigns.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        clientDesigns.forEach { d ->
                            FilterChip(
                                selected = selectedDesignId == d.id,
                                onClick = { selectedDesignId = d.id },
                                label = { Text(d.title) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = garmentType,
                    onValueChange = { garmentType = it },
                    label = { Text(strings.garmentType) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (initial == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = daysUntilFitting,
                            onValueChange = { daysUntilFitting = it },
                            label = { Text("${strings.fittingDate} (+d)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = daysUntilDelivery,
                            onValueChange = { daysUntilDelivery = it },
                            label = { Text("${strings.deliveryDate} (+d)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(strings.costBreakdown, style = MaterialTheme.typography.titleSmall)
                val costFields = listOf(
                    Triple(strings.costFabric, fabricCost) { v: String -> fabricCost = v },
                    Triple(strings.costLining, liningCost) { v: String -> liningCost = v },
                    Triple(strings.costButtons, buttonsCost) { v: String -> buttonsCost = v },
                    Triple(strings.costZippers, zippersCost) { v: String -> zippersCost = v },
                    Triple(strings.costThread, threadCost) { v: String -> threadCost = v },
                    Triple(strings.costEmbroidery, embroideryCost) { v: String -> embroideryCost = v },
                    Triple(strings.costLabor, laborCost) { v: String -> laborCost = v }
                )
                costFields.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (label, value, setter) ->
                            OutlinedTextField(
                                value = value,
                                onValueChange = setter,
                                label = { Text(label) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sellingPrice,
                        onValueChange = { sellingPrice = it; errorMsg = null },
                        label = { Text("${strings.sellingPrice} ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_selling_price_input")
                    )
                    if (initial == null) {
                        OutlinedTextField(
                            value = depositStr,
                            onValueChange = { depositStr = it },
                            label = { Text(strings.advanceDeposit) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "${strings.totalCost}: ${TailorCalculations.formatCurrency(totalCostVal, currency)} | ${strings.netProfit}: ${TailorCalculations.formatCurrency(profitVal, currency)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (profitVal >= 0) EmeraldSuccess else BurgundyAlert
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.clientNotes) },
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
                    val cid = selectedClientId
                    val price = sellingPrice.toDoubleOrNull()
                    when {
                        cid == null -> errorMsg = strings.validationOrderClient
                        price == null || price <= 0.0 -> errorMsg = strings.validationOrderPrice
                        else -> {
                            val now = System.currentTimeMillis()
                            val dDays = daysUntilDelivery.toLongOrNull() ?: 7L
                            val fDays = daysUntilFitting.toLongOrNull()
                            val order = (initial ?: OrderEntity(
                                clientId = cid,
                                garmentType = garmentType.ifBlank { strings.templateSuit },
                                deliveryDate = now + dDays * 86_400_000L
                            )).copy(
                                clientId = cid,
                                measurementId = selectedMeasurementId,
                                designId = selectedDesignId,
                                garmentType = garmentType.ifBlank { strings.templateSuit },
                                status = status,
                                fittingDate = initial?.fittingDate ?: fDays?.let { now + it * 86_400_000L },
                                deliveryDate = initial?.deliveryDate ?: (now + dDays * 86_400_000L),
                                fabricCost = fabricCost.toDoubleOrNull() ?: 0.0,
                                liningCost = liningCost.toDoubleOrNull() ?: 0.0,
                                buttonsCost = buttonsCost.toDoubleOrNull() ?: 0.0,
                                zippersCost = zippersCost.toDoubleOrNull() ?: 0.0,
                                threadCost = threadCost.toDoubleOrNull() ?: 0.0,
                                embroideryCost = embroideryCost.toDoubleOrNull() ?: 0.0,
                                laborCost = laborCost.toDoubleOrNull() ?: 0.0,
                                sellingPrice = price,
                                notes = notes.trim()
                            )
                            onSave(order, depositStr.toDoubleOrNull() ?: 0.0)
                        }
                    }
                },
                modifier = Modifier.testTag("save_order_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
