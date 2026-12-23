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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AdminUiState
import com.example.ui.components.ActionChipButton
import com.example.ui.components.AdminSectionCard
import com.example.ui.components.AdminTextField
import com.example.ui.components.CardHeader
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerButton
import com.example.ui.theme.PrintSetuTheme
import com.example.ui.theme.PurpleButton
import com.example.ui.theme.SuccessButton
import com.example.ui.theme.TealButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlScreen(
    state: AdminUiState,
    onSaveMinRecharge: (String) -> Unit,
    onSetGlobalOtp: (Boolean, String) -> Unit,
    onSetMaintenance: (Boolean, String, String) -> Unit,
    onPushUpdate: (String, String, String, Boolean) -> Unit,
    onClearUpdate: () -> Unit,
    onPushBroadcast: (String, () -> Unit) -> Unit,
    onClearBroadcast: () -> Unit
) {
    val ext = PrintSetuTheme.colors

    var minRecharge by remember { mutableStateOf(state.upi.minRechargeRs.toString()) }
    LaunchedEffect(state.upi.minRechargeRs) {
        minRecharge = state.upi.minRechargeRs.toString()
    }

    var otpEmailLabel by remember { mutableStateOf(state.otpPolicy.displayEmail) }
    LaunchedEffect(state.otpPolicy.displayEmail) {
        if (otpEmailLabel.isBlank() && state.otpPolicy.displayEmail.isNotBlank()) {
            otpEmailLabel = state.otpPolicy.displayEmail
        }
    }

    var maintMsgEn by remember { mutableStateOf(state.maintenance.messageEn) }
    var maintMsgMr by remember { mutableStateOf(state.maintenance.messageMr) }

    var updVer by remember { mutableStateOf(state.appUpdate.version) }
    var updUrl by remember { mutableStateOf(state.appUpdate.url) }
    var updNote by remember { mutableStateOf(state.appUpdate.note) }
    var updForce by remember { mutableStateOf(state.appUpdate.forceUpdate) }
    var forceMenuExpanded by remember { mutableStateOf(false) }
    var showForceConfirm by remember { mutableStateOf(false) }

    var broadcastMsg by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Minimum Recharge Amount
        item {
            AdminSectionCard(borderColor = ext.success.copy(alpha = 0.5f)) {
                CardHeader(
                    icon = Icons.Rounded.CurrencyRupee,
                    title = "Minimum Recharge Amount (₹)",
                    accent = ext.success
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AdminTextField(
                        value = minRecharge,
                        onValueChange = { minRecharge = it.filter(Char::isDigit) },
                        label = "Min ₹ (1 – 50000)",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f).testTag("min_recharge_input")
                    )
                    ActionChipButton(
                        text = "Save Min ₹",
                        containerColor = SuccessButton,
                        icon = Icons.Rounded.Save,
                        testTag = "save_min_recharge_button",
                        onClick = { onSaveMinRecharge(minRecharge) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Customer PCs cannot submit recharge requests below this amount.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Global Admin Gmail OTP Policy
        item {
            val otpOn = state.otpPolicy.gmailOtpRequired
            AdminSectionCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)) {
                CardHeader(
                    icon = Icons.Rounded.MarkEmailRead,
                    title = "Global Admin Gmail OTP (All .EXE PCs)",
                    accent = MaterialTheme.colorScheme.primary,
                    trailing = {
                        StatusPill(
                            label = if (otpOn) "ON" else "OFF",
                            tone = if (otpOn) PillTone.SUCCESS else PillTone.NEUTRAL
                        )
                    }
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Saves only the ON/OFF switch (+ optional email label) to sagar_studio/admin_2fa_policy. Webhook URL and secret stay safely inside Cloudflare Worker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                AdminTextField(
                    value = otpEmailLabel,
                    onValueChange = { otpEmailLabel = it },
                    label = "Display Gmail Label (Optional)",
                    placeholder = "e.g. u***@gmail.com",
                    keyboardType = KeyboardType.Email,
                    modifier = Modifier.testTag("otp_email_label_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChipButton(
                        text = "Turn OTP ON",
                        containerColor = SuccessButton,
                        modifier = Modifier.weight(1f),
                        testTag = "otp_on_button",
                        onClick = { onSetGlobalOtp(true, otpEmailLabel) }
                    )
                    ActionChipButton(
                        text = "Turn OTP OFF",
                        containerColor = DangerButton,
                        modifier = Modifier.weight(1f),
                        testTag = "otp_off_button",
                        onClick = { onSetGlobalOtp(false, otpEmailLabel) }
                    )
                }
            }
        }

        // 3. Remote Maintenance Switch (EN + Marathi)
        item {
            AdminSectionCard(borderColor = ext.warning.copy(alpha = 0.55f)) {
                CardHeader(
                    icon = Icons.Rounded.Build,
                    title = "Remote Maintenance Switch",
                    accent = ext.warning,
                    trailing = {
                        StatusPill(
                            label = if (state.maintenance.active) "ON" else "OFF",
                            tone = if (state.maintenance.active) PillTone.DANGER else PillTone.SUCCESS
                        )
                    }
                )
                Spacer(Modifier.height(10.dp))
                AdminTextField(
                    value = maintMsgEn,
                    onValueChange = { maintMsgEn = it },
                    label = "English Message",
                    placeholder = "Server maintenance in progress. Please try shortly.",
                    singleLine = false,
                    maxLines = 3
                )
                Spacer(Modifier.height(8.dp))
                AdminTextField(
                    value = maintMsgMr,
                    onValueChange = { maintMsgMr = it },
                    label = "Marathi Message (मराठी)",
                    placeholder = "Server dekhbhal suru ahe. Krupaya thodya velane try kara.",
                    singleLine = false,
                    maxLines = 3
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChipButton(
                        text = "Maintenance ON",
                        containerColor = DangerButton,
                        modifier = Modifier.weight(1f),
                        testTag = "maint_on_button",
                        onClick = { onSetMaintenance(true, maintMsgEn, maintMsgMr) }
                    )
                    ActionChipButton(
                        text = "Maintenance OFF",
                        containerColor = SuccessButton,
                        modifier = Modifier.weight(1f),
                        testTag = "maint_off_button",
                        onClick = { onSetMaintenance(false, "", "") }
                    )
                }
            }
        }

        // 4. Remote Update / Force-Update Push
        item {
            AdminSectionCard(borderColor = PurpleButton.copy(alpha = 0.6f)) {
                CardHeader(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Remote Update / Force-Update Push",
                    accent = PurpleButton,
                    trailing = {
                        if (state.appUpdate.active) {
                            StatusPill(
                                label = "v${state.appUpdate.version}",
                                tone = if (state.appUpdate.forceUpdate) PillTone.DANGER else PillTone.WARNING
                            )
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                AdminTextField(
                    value = updVer,
                    onValueChange = { updVer = it },
                    label = "Version (e.g. 13.0.0)",
                    placeholder = "13.0.0"
                )
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(
                    expanded = forceMenuExpanded,
                    onExpandedChange = { forceMenuExpanded = !forceMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = if (updForce) "FORCE UPDATE (Mandatory Lock)" else "Soft Alert (Dismissible)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Update Mode") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = forceMenuExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ext.inputBackground,
                            unfocusedContainerColor = ext.inputBackground,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = ext.strongBorder
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = forceMenuExpanded,
                        onDismissRequest = { forceMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Soft Alert (Dismissible)") },
                            onClick = { updForce = false; forceMenuExpanded = false }
                        )
                        DropdownMenuItem(
                            text = { Text("FORCE UPDATE (Mandatory Lock)") },
                            onClick = { updForce = true; forceMenuExpanded = false }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                AdminTextField(
                    value = updUrl,
                    onValueChange = { updUrl = it },
                    label = "Download URL",
                    placeholder = "https://drive.google.com/...",
                    keyboardType = KeyboardType.Uri
                )
                Spacer(Modifier.height(8.dp))
                AdminTextField(
                    value = updNote,
                    onValueChange = { updNote = it },
                    label = "Release Note",
                    placeholder = "Important bug fix & speed update",
                    singleLine = false,
                    maxLines = 3
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChipButton(
                        text = "Push Update",
                        containerColor = PurpleButton,
                        modifier = Modifier.weight(1f),
                        testTag = "push_update_button",
                        onClick = {
                            if (updForce && updVer.isNotBlank() && updUrl.isNotBlank()) {
                                showForceConfirm = true
                            } else {
                                onPushUpdate(updVer, updUrl, updNote, updForce)
                            }
                        }
                    )
                    ActionChipButton(
                        text = "Clear Alert",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = onClearUpdate
                    )
                }
            }
        }

        // 5. Live Broadcast Notice
        item {
            AdminSectionCard {
                CardHeader(
                    icon = Icons.Rounded.Campaign,
                    title = "Live Broadcast Notice",
                    accent = TealButton
                )
                Spacer(Modifier.height(10.dp))
                AdminTextField(
                    value = broadcastMsg,
                    onValueChange = { broadcastMsg = it },
                    label = "Notice for all active PCs",
                    placeholder = "Enter notice message…",
                    singleLine = false,
                    maxLines = 3
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChipButton(
                        text = "Send Broadcast",
                        containerColor = TealButton,
                        modifier = Modifier.weight(1f),
                        onClick = { onPushBroadcast(broadcastMsg) { broadcastMsg = "" } }
                    )
                    ActionChipButton(
                        text = "Clear Notice",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        onClick = onClearBroadcast
                    )
                }
            }
        }
    }

    if (showForceConfirm) {
        AlertDialog(
            onDismissRequest = { showForceConfirm = false },
            title = { Text("Push Mandatory Force Update?") },
            text = {
                Text(
                    "All customer PCs will be locked on v$updVer until they download and install from:\n$updUrl",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                ActionChipButton(
                    text = "Push Force Update",
                    containerColor = DangerButton,
                    onClick = {
                        onPushUpdate(updVer, updUrl, updNote, true)
                        showForceConfirm = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showForceConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
