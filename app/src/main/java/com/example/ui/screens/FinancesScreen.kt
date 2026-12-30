package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.backup.PdfExportManager
import com.example.data.local.ClientEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PaymentEntity
import com.example.data.prefs.AtelierSettings
import com.example.domain.ClientBalanceSummary
import com.example.domain.DashboardMetrics
import com.example.domain.MonthlyRevenuePoint
import com.example.domain.TailorCalculations
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AtelierCard
import com.example.ui.components.ClientAvatar
import com.example.ui.theme.BurgundyAlert
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldPrimary

@Composable
fun FinancesScreen(
    clientBalances: List<ClientBalanceSummary>,
    orders: List<OrderEntity>,
    payments: List<PaymentEntity>,
    metrics: DashboardMetrics,
    settings: AtelierSettings,
    onAddPayment: (PaymentEntity) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val clientsById = remember(clientBalances) { clientBalances.associate { it.client.id to it.client } }
    var paymentTargetClient by remember { mutableStateOf<ClientEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Financial Summary Banner
        item {
            AtelierCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = GoldPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.financesTitle, style = MaterialTheme.typography.titleLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(strings.marketDebtTotal, style = MaterialTheme.typography.labelSmall)
                            Text(
                                TailorCalculations.formatCurrency(metrics.totalMarketDebt, settings.currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = BurgundyAlert,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(strings.todayIncome, style = MaterialTheme.typography.labelSmall)
                            Text(
                                TailorCalculations.formatCurrency(metrics.todayIncome, settings.currency),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(strings.monthIncome, style = MaterialTheme.typography.labelSmall)
                            Text(
                                TailorCalculations.formatCurrency(metrics.monthIncome, settings.currency),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Private 6-month Revenue Chart
        item {
            AtelierCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.revenueOverview,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    FinancesRevenueBarChart(
                        points = metrics.monthlyRevenue,
                        currency = settings.currency
                    )
                }
            }
        }

        // Client Balances & Debt Actions
        items(clientBalances.sortedByDescending { it.remainingDebt }, key = { "client_${it.client.id}" }) { summary ->
            val client = summary.client
            AtelierCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (summary.remainingDebt > 0) BurgundyAlert.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            ClientAvatar(name = client.name, photoUri = client.photoUri, sizeDp = 42)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(client.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${strings.totalBilled}: ${TailorCalculations.formatCurrency(summary.totalBilled, settings.currency)} • ${strings.totalPaid}: ${TailorCalculations.formatCurrency(summary.totalPaid, settings.currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = TailorCalculations.formatCurrency(summary.remainingDebt, settings.currency),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (summary.remainingDebt > 0) BurgundyAlert else EmeraldSuccess,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { paymentTargetClient = client },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("record_payment_btn_${client.id}")
                        ) {
                            Icon(Icons.Rounded.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.recordPayment, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val cOrders = orders.filter { it.clientId == client.id }
                                val cPayments = payments.filter { it.clientId == client.id }
                                val uri = PdfExportManager.exportClientStatementPdf(
                                    context, settings.shopName, settings.currency, client, cOrders, cPayments
                                )
                                PdfExportManager.shareFile(context, uri, "application/pdf", strings.exportStatementPdf)
                            }
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = strings.exportStatementPdf)
                        }
                        if (summary.remainingDebt > 0) {
                            OutlinedButton(
                                onClick = {
                                    val msg = String.format(
                                        strings.debtReminderTemplate,
                                        client.name,
                                        settings.shopName,
                                        TailorCalculations.formatCurrency(summary.remainingDebt, settings.currency)
                                    )
                                    PdfExportManager.openWhatsAppMessage(context, client.phone, msg)
                                }
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = strings.sendDebtReminder, tint = EmeraldSuccess)
                            }
                        }
                    }
                }
            }
        }

        // Payment History
        if (payments.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text(strings.paymentHistory, style = MaterialTheme.typography.titleMedium)
            }
            items(payments.take(25), key = { "payment_${it.id}" }) { payment ->
                val client = clientsById[payment.clientId]
                AtelierCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${client?.name ?: ""} • ${TailorCalculations.formatCurrency(payment.amount, settings.currency)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "${TailorCalculations.formatDate(payment.paidAt)} • ${payment.method}${if (payment.isDeposit) " • ${strings.isDeposit}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (payment.note.isNotBlank()) {
                                Text(payment.note, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(onClick = { onDeletePayment(payment) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = BurgundyAlert)
                        }
                    }
                }
            }
        }
    }

    paymentTargetClient?.let { client ->
        RecordPaymentDialog(
            client = client,
            currency = settings.currency,
            onDismiss = { paymentTargetClient = null },
            onSave = { payment ->
                onAddPayment(payment)
                paymentTargetClient = null
            }
        )
    }
}

@Composable
private fun RecordPaymentDialog(
    client: ClientEntity,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (PaymentEntity) -> Unit
) {
    val strings = LocalAppStrings.current
    var amountStr by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var isDeposit by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.recordPayment} — ${client.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it; errorMsg = null },
                    label = { Text("${strings.paymentAmount} ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "CASH" to strings.methodCash,
                        "CARD" to strings.methodCard,
                        "TRANSFER" to strings.methodTransfer
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = method == code,
                            onClick = { method = code },
                            label = { Text(label) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDeposit, onCheckedChange = { isDeposit = it })
                    Text(strings.isDeposit, style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.paymentNote) },
                    singleLine = true,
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
                    val amount = amountStr.replace(',', '.').toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        errorMsg = strings.validationPaymentAmount
                    } else {
                        onSave(
                            PaymentEntity(
                                clientId = client.id,
                                amount = amount,
                                method = method,
                                isDeposit = isDeposit,
                                note = note.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("save_payment_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun FinancesRevenueBarChart(
    points: List<MonthlyRevenuePoint>,
    currency: String
) {
    val maxAmount = (points.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)
    val barColor = GoldPrimary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.48f).coerceAtMost(44f)

            points.forEachIndexed { idx, pt ->
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                val ratio = (pt.amount / maxAmount).toFloat().coerceIn(0f, 1f)
                val barHeight = (size.height * ratio).coerceAtLeast(if (pt.amount > 0) 10f else 0f)
                if (barHeight > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (pt.amount > 0) {
                        Text(
                            text = "${(pt.amount / 1000).toInt()}k $currency",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
