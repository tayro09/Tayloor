package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.backup.PdfExportManager
import com.example.data.local.ClientEntity
import com.example.data.local.OrderEntity
import com.example.domain.ClientBalanceSummary
import com.example.domain.TailorCalculations
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.components.ClientAvatar
import com.example.ui.components.EmptyAtelierState
import com.example.ui.theme.BurgundyAlert
import com.example.ui.theme.BurgundySoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep

private enum class ClientFilter { ALL, DEBTORS, ACTIVE }

@Composable
fun ClientsScreen(
    clientBalances: List<ClientBalanceSummary>,
    orders: List<OrderEntity>,
    currency: String,
    openAddDialogImmediately: Boolean = false,
    onConsumeOpenAdd: () -> Unit = {},
    onOpenClientDetail: (Long) -> Unit,
    onSaveClient: (ClientEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ClientFilter.ALL) }
    var showClientDialog by remember { mutableStateOf(openAddDialogImmediately) }

    if (openAddDialogImmediately) {
        onConsumeOpenAdd()
    }

    val activeClientIds = remember(orders) {
        orders.filter { it.status != "DELIVERED" }.map { it.clientId }.toSet()
    }

    val filtered = remember(clientBalances, query, filter, activeClientIds) {
        clientBalances.filter { item ->
            val matchesQuery = query.isBlank() ||
                item.client.name.contains(query, ignoreCase = true) ||
                item.client.phone.contains(query, ignoreCase = true)
            val matchesFilter = when (filter) {
                ClientFilter.ALL -> true
                ClientFilter.DEBTORS -> item.remainingDebt > 0.0
                ClientFilter.ACTIVE -> activeClientIds.contains(item.client.id)
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showClientDialog = true },
                containerColor = NavyDeep,
                contentColor = GoldPrimary,
                modifier = Modifier.testTag("add_client_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addClient)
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
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchClientsHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_clients_input")
            )
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter == ClientFilter.ALL,
                    onClick = { filter = ClientFilter.ALL },
                    label = { Text(strings.filterAll) }
                )
                FilterChip(
                    selected = filter == ClientFilter.DEBTORS,
                    onClick = { filter = ClientFilter.DEBTORS },
                    label = { Text(strings.filterDebtors) }
                )
                FilterChip(
                    selected = filter == ClientFilter.ACTIVE,
                    onClick = { filter = ClientFilter.ACTIVE },
                    label = { Text(strings.filterActive) }
                )
            }
            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyAtelierState(message = strings.noClientsFound)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.client.id }) { summary ->
                        val client = summary.client
                        AtelierCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("client_card_${client.id}"),
                            onClick = { onOpenClientDetail(client.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ClientAvatar(
                                    name = client.name,
                                    photoUri = client.photoUri,
                                    sizeDp = 50
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = client.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = client.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (summary.remainingDebt > 0) {
                                        Spacer(Modifier.height(4.dp))
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = BurgundySoft
                                        ) {
                                            Text(
                                                text = "${strings.remainingDebt}: ${TailorCalculations.formatCurrency(summary.remainingDebt, currency)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BurgundyAlert,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { PdfExportManager.dialPhone(context, client.phone) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = strings.callClient,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        PdfExportManager.openWhatsAppMessage(
                                            context,
                                            client.phone,
                                            "السلام عليكم ${client.name}"
                                        )
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Chat,
                                        contentDescription = strings.whatsappClient,
                                        tint = EmeraldSuccess
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClientDialog) {
        ClientFormDialog(
            initial = null,
            onDismiss = { showClientDialog = false },
            onConfirm = { client ->
                onSaveClient(client)
                showClientDialog = false
            }
        )
    }
}

@Composable
fun ClientFormDialog(
    initial: ClientEntity?,
    onDismiss: () -> Unit,
    onConfirm: (ClientEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var photoUri by remember { mutableStateOf(initial?.photoUri) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) strings.addClient else strings.editClient,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClientAvatar(name = name, photoUri = photoUri, sizeDp = 52)
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pickPhoto)
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(strings.clientName) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text(strings.clientPhone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_phone_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.clientAddress) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(strings.clientNotes) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val trimmedPhone = phone.trim()
                    val digitsCount = trimmedPhone.count { it.isDigit() }
                    when {
                        trimmedName.isEmpty() -> errorMsg = strings.validationNameRequired
                        trimmedPhone.isEmpty() -> errorMsg = strings.validationPhoneRequired
                        digitsCount < 7 -> errorMsg = strings.validationPhoneInvalid
                        else -> onConfirm(
                            (initial ?: ClientEntity(name = trimmedName, phone = trimmedPhone)).copy(
                                name = trimmedName,
                                phone = trimmedPhone,
                                address = address.trim(),
                                notes = notes.trim(),
                                photoUri = photoUri
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_client_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
