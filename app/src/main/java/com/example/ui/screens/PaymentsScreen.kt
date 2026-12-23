package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PaymentRequest
import com.example.data.PrintSetuCrypto
import com.example.ui.AdminUiState
import com.example.ui.components.ActionChipButton
import com.example.ui.components.AdminSectionCard
import com.example.ui.components.CardHeader
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerButton
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrintSetuTheme
import com.example.ui.theme.SuccessButton

@Composable
fun PaymentsScreen(
    state: AdminUiState,
    onHandlePayment: (String, Boolean) -> Unit
) {
    var pendingOnly by remember { mutableStateOf(false) }

    val pendingCount = remember(state.payments) {
        state.payments.count { it.status.equals("PENDING", ignoreCase = true) }
    }
    val displayed = remember(state.payments, pendingOnly) {
        if (pendingOnly) state.payments.filter { it.status.equals("PENDING", ignoreCase = true) }
        else state.payments
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionCard {
                CardHeader(
                    icon = Icons.Rounded.CreditCard,
                    title = "UPI Recharge & Scan Unlock Requests",
                    accent = PrintSetuTheme.colors.orangeAccent
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Before approving, verify the UTR & exact amount in your bank, PhonePe Business, or Vyapar app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !pendingOnly,
                        onClick = { pendingOnly = false },
                        label = { Text("All (${state.payments.size})") }
                    )
                    FilterChip(
                        selected = pendingOnly,
                        onClick = { pendingOnly = true },
                        label = { Text("Pending ($pendingCount)") }
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                AdminSectionCard {
                    EmptyStatePanel(
                        title = if (pendingOnly) "All caught up!" else "No payment requests",
                        subtitle = if (pendingOnly) {
                            "There are no pending UPI approvals waiting right now."
                        } else {
                            "Customer recharge & scan unlock requests will appear here."
                        },
                        icon = Icons.Rounded.CreditCard
                    )
                }
            }
        } else {
            items(displayed, key = { it.id }) { pay ->
                PaymentItemCard(
                    payment = pay,
                    isBusy = pay.id in state.busyPaymentIds,
                    onApprove = { onHandlePayment(pay.id, true) },
                    onReject = { onHandlePayment(pay.id, false) }
                )
            }
        }
    }
}

@Composable
private fun PaymentItemCard(
    payment: PaymentRequest,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val ext = PrintSetuTheme.colors
    val statusUpper = payment.status.uppercase()
    val tone = when (statusUpper) {
        "APPROVED" -> PillTone.SUCCESS
        "REJECTED" -> PillTone.DANGER
        else -> PillTone.WARNING
    }

    AdminSectionCard(
        borderColor = if (statusUpper == "PENDING") ext.warning.copy(alpha = 0.5f) else ext.cardBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${payment.userName.ifBlank { "Customer" }} — ${PrintSetuCrypto.formatRupees(payment.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                val typeText = if (payment.type == "scan_onetime") {
                    "SCAN LIFETIME"
                } else {
                    "+${payment.credits} Credits"
                }
                Text(
                    text = typeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "UTR: ${payment.utr.ifBlank { "-" }}",
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (payment.time.isNotBlank()) {
                    Text(
                        text = payment.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(label = statusUpper, tone = tone)
        }

        if (statusUpper == "PENDING") {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionChipButton(
                    text = if (isBusy) "Working…" else "Approve",
                    containerColor = SuccessButton,
                    icon = Icons.Rounded.Check,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                    onClick = onApprove
                )
                ActionChipButton(
                    text = "Reject",
                    containerColor = DangerButton,
                    icon = Icons.Rounded.Close,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                    onClick = onReject
                )
            }
        }
    }
}
