package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.SupportTicket
import com.example.ui.AdminUiState
import com.example.ui.components.ActionChipButton
import com.example.ui.components.AdminSectionCard
import com.example.ui.components.CardHeader
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrintSetuTheme
import com.example.ui.theme.SuccessButton
import com.example.ui.theme.TealButton

@Composable
fun TicketsScreen(
    state: AdminUiState,
    onResolveTicket: (String) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionCard {
                CardHeader(
                    icon = Icons.Rounded.SupportAgent,
                    title = "Support Tickets & Diagnostics (${state.tickets.size})",
                    accent = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (state.tickets.isEmpty()) {
            item {
                AdminSectionCard {
                    EmptyStatePanel(
                        title = "No support tickets",
                        subtitle = "Incoming diagnostics and customer messages will show up here.",
                        icon = Icons.Rounded.SupportAgent
                    )
                }
            }
        } else {
            items(state.tickets, key = { it.id }) { ticket ->
                TicketItemCard(
                    ticket = ticket,
                    onResolve = { onResolveTicket(ticket.id) },
                    onWhatsAppReply = {
                        openWhatsApp(
                            context,
                            ticket.phone,
                            "Namaskar ${ticket.userName}, PrintSetu Support:"
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun TicketItemCard(
    ticket: SupportTicket,
    onResolve: () -> Unit,
    onWhatsAppReply: () -> Unit
) {
    val ext = PrintSetuTheme.colors
    val resolved = ticket.status.equals("RESOLVED", ignoreCase = true)

    AdminSectionCard(
        borderColor = if (!resolved) ext.warning.copy(alpha = 0.45f) else ext.cardBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${ticket.userName.ifBlank { "Customer" }} (${ticket.phone.ifBlank { "-" }})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (ticket.time.isNotBlank()) {
                    Text(
                        text = ticket.time,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(
                label = if (resolved) "RESOLVED" else ticket.status.uppercase(),
                tone = if (resolved) PillTone.SUCCESS else PillTone.WARNING
            )
        }

        if (ticket.message.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = ticket.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (!ticket.diagnosticsPretty.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ext.codeBackground)
                    .border(1.dp, ext.strongBorder, RoundedCornerShape(10.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                Text(
                    text = ticket.diagnosticsPretty,
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.codeText
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!resolved) {
                ActionChipButton(
                    text = "Resolve",
                    containerColor = SuccessButton,
                    icon = Icons.Rounded.CheckCircle,
                    modifier = Modifier.weight(1f),
                    onClick = onResolve
                )
            }
            ActionChipButton(
                text = "WA Reply",
                containerColor = TealButton,
                modifier = Modifier.weight(1f),
                onClick = onWhatsAppReply
            )
        }
    }
}
