package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AdminUiState
import com.example.ui.components.ActionChipButton
import com.example.ui.components.AdminTextField
import com.example.ui.theme.DangerButton
import com.example.ui.theme.PrintSetuTheme
import com.example.ui.theme.SuccessButton
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: AdminUiState,
    onDismiss: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onSaveSigningSecret: (String) -> Unit,
    onLogout: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = PrintSetuTheme.colors
    var customSecret by remember(state.connection.customSigningSecret) {
        mutableStateOf(state.connection.customSigningSecret)
    }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Console Settings",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Connection Summary
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Connected via ${state.connection.mode.displayName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = state.connection.url.ifBlank { "-" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = ext.cardBorder)

            // Theme Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            onClick = { onThemeChange(mode) },
                            selected = state.themeMode == mode
                        ) {
                            Text(mode.label, maxLines = 1)
                        }
                    }
                }
            }

            // Biometric Lock Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Biometric / Phone Lock",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Require fingerprint or PIN when opening app",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = state.biometricLockEnabled,
                    onCheckedChange = onBiometricChange
                )
            }

            HorizontalDivider(color = ext.cardBorder)

            // Optional Signing Secret Override
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VpnKey,
                        contentDescription = null,
                        tint = ext.warning
                    )
                    Text(
                        text = "License Key Signing Secret (Optional)",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Text(
                    text = "Leave blank to use the built-in PrintSetu v13.0 secret matching your desktop .exe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AdminTextField(
                    value = customSecret,
                    onValueChange = { customSecret = it },
                    label = "Custom Signing Secret",
                    placeholder = "Built-in default active",
                    visualTransformation = PasswordVisualTransformation()
                )
                ActionChipButton(
                    text = "Save Secret Override",
                    containerColor = SuccessButton,
                    onClick = { onSaveSigningSecret(customSecret) }
                )
            }

            HorizontalDivider(color = ext.cardBorder)

            ActionChipButton(
                text = "Disconnect & Logout",
                containerColor = DangerButton,
                icon = Icons.Rounded.Logout,
                modifier = Modifier.fillMaxWidth(),
                onClick = { showLogoutConfirm = true }
            )
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Disconnect Admin Console?") },
            text = { Text("Your encrypted token will be removed from this phone.") },
            confirmButton = {
                ActionChipButton(
                    text = stringResource(R.string.action_logout),
                    containerColor = DangerButton,
                    onClick = {
                        showLogoutConfirm = false
                        onDismiss()
                        onLogout()
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
