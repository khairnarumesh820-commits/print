package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminTab
import com.example.data.PrintSetuCrypto
import com.example.ui.AdminUiState
import com.example.ui.components.ActionChipButton
import com.example.ui.components.AdminSectionCard
import com.example.ui.components.CardHeader
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerButton
import com.example.ui.theme.PrintSetuTheme
import com.example.ui.theme.SuccessButton
import com.example.ui.theme.TealButton
import com.example.ui.theme.WarningButton

@Composable
fun HomeScreen(
    state: AdminUiState,
    onNavigateTab: (AdminTab) -> Unit,
    onToggleMaintenance: () -> Unit,
    onToggleFreeMode: () -> Unit,
    onToggleOtp: () -> Unit
) {
    val ext = PrintSetuTheme.colors
    val today = remember { PrintSetuCrypto.todayYmd() }
    val soon = remember { PrintSetuCrypto.addDaysYmd(today, 7) }

    val activeCount = remember(state.users, today) {
        state.users.count { !it.blocked && (it.expiryYmd.isBlank() || it.expiryYmd >= today) }
    }
    val expiringUsers = remember(state.users, today, soon) {
        state.users.filter {
            !it.blocked && it.expiryYmd.length == 8 && it.expiryYmd >= today && it.expiryYmd <= soon
        }.sortedBy { it.expiryYmd }
    }
    val pendingPayCount = remember(state.payments) {
        state.payments.count { it.status.equals("PENDING", ignoreCase = true) }
    }
    val openTicketCount = remember(state.tickets) {
        state.tickets.count { it.status.equals("OPEN", ignoreCase = true) }
    }
    val totalRevenue = remember(state.users) {
        state.users.sumOf { it.amountPaid.coerceAtLeast(0.0) }
    }

    val maintOn = state.maintenance.active
    val freeModeOn = state.upi.freeModeAllTools
    val otpOn = state.otpPolicy.gmailOtpRequired

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.lastSyncedLabel.isNotBlank()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Last synced: ${state.lastSyncedLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted
                    )
                    StatusPill(
                        label = if (maintOn) "MAINTENANCE" else "LIVE",
                        tone = if (maintOn) PillTone.DANGER else PillTone.SUCCESS
                    )
                }
            }
        }

        // 2-Column KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        value = state.users.size.toString(),
                        label = "Total Users",
                        icon = Icons.Rounded.Group,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.USERS) }
                    )
                    KpiCard(
                        value = activeCount.toString(),
                        label = "Active Users",
                        icon = Icons.Rounded.VerifiedUser,
                        accent = ext.success,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.USERS) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        value = expiringUsers.size.toString(),
                        label = "Expiring ≤ 7 Days",
                        icon = Icons.Rounded.Schedule,
                        accent = ext.warning,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.USERS) }
                    )
                    KpiCard(
                        value = pendingPayCount.toString(),
                        label = "Pending Payments",
                        icon = Icons.Rounded.CurrencyRupee,
                        accent = ext.orangeAccent,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.PAYMENTS) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard(
                        value = PrintSetuCrypto.formatRupees(totalRevenue),
                        label = "Total Revenue",
                        icon = Icons.Rounded.CurrencyRupee,
                        accent = ext.success,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.PAYMENTS) }
                    )
                    KpiCard(
                        value = openTicketCount.toString(),
                        label = "Open Tickets",
                        icon = Icons.Rounded.SupportAgent,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.TICKETS) }
                    )
                }
            }
        }

        // Quick Emergency Switches Card
        item {
            AdminSectionCard {
                CardHeader(
                    icon = Icons.Rounded.Bolt,
                    title = "Quick Emergency Switches",
                    accent = ext.warning
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionChipButton(
                        text = if (maintOn) "Maintenance: ON" else "Maintenance: OFF",
                        containerColor = if (maintOn) DangerButton else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (maintOn) Color.White else MaterialTheme.colorScheme.onSurface,
                        icon = Icons.Rounded.Build,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_maint_toggle",
                        onClick = onToggleMaintenance
                    )
                    ActionChipButton(
                        text = if (freeModeOn) "Free Mode: ON" else "Paid Mode: ON",
                        containerColor = if (freeModeOn) WarningButton else SuccessButton,
                        contentColor = Color.White,
                        icon = Icons.Rounded.CurrencyRupee,
                        modifier = Modifier.weight(1f),
                        testTag = "quick_free_toggle",
                        onClick = onToggleFreeMode
                    )
                }
                Spacer(Modifier.height(8.dp))
                ActionChipButton(
                    text = if (otpOn) "Global Admin Gmail OTP: ON" else "Global Admin Gmail OTP: OFF",
                    containerColor = if (otpOn) TealButton else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (otpOn) Color.White else MaterialTheme.colorScheme.onSurface,
                    icon = Icons.Rounded.MarkEmailRead,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "quick_otp_toggle",
                    onClick = onToggleOtp
                )

                Spacer(Modifier.height(14.dp))

                if (expiringUsers.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.successContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = ext.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "No accounts expiring in the next 7 days.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.success
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.warningContainer)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Expiring in 7 days (${expiringUsers.size}):",
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.warning
                        )
                        expiringUsers.forEach { user ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• ${user.name} (${user.phone.ifBlank { "-" }})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = PrintSetuCrypto.fmtYmd(user.expiryYmd),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.warning
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    value: String,
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = PrintSetuTheme.colors
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ext.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (ext.isDark) 0.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
