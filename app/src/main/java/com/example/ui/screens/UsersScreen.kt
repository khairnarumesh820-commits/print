package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PrintSetuCrypto
import com.example.data.UserRecord
import com.example.ui.AdminUiState
import com.example.ui.components.ActionChipButton
import com.example.ui.components.AdminSectionCard
import com.example.ui.components.AdminTextField
import com.example.ui.components.CardHeader
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.openWhatsApp
import com.example.ui.theme.DangerButton
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrintSetuTheme
import com.example.ui.theme.PurpleButton
import com.example.ui.theme.SuccessButton
import com.example.ui.theme.TealButton
import com.example.ui.theme.WarningButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsersScreen(
    state: AdminUiState,
    onAddUser: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onAddCredits: (String, Long) -> Unit,
    onRenewDays: (String, Int) -> Unit,
    onToggleBlock: (String) -> Unit,
    onResetPc: (String) -> Unit,
    onForceLogout: (String) -> Unit,
    onUpdateCustom: (String, String, Long, String, Double, String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = PrintSetuTheme.colors

    var addExpanded by remember { mutableStateOf(false) }
    var nuName by remember { mutableStateOf("") }
    var nuPhone by remember { mutableStateOf("") }
    var nuDays by remember { mutableStateOf("365") }
    var nuCredits by remember { mutableStateOf("50") }
    var nuAmount by remember { mutableStateOf("500") }
    var nuPin by remember { mutableStateOf("") }

    var searchQuery by remember { mutableStateOf("") }
    var editingUser by remember { mutableStateOf<UserRecord?>(null) }
    var confirmAction by remember { mutableStateOf<Pair<String, UserRecord>?>(null) }

    val filteredUsers = remember(state.users, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.users
        else state.users.filter {
            it.name.lowercase().contains(q) ||
                it.phone.contains(q) ||
                it.key.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Collapsible Add New User Card
        item {
            AdminSectionCard(borderColor = ext.success.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { addExpanded = !addExpanded }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        CardHeader(
                            icon = Icons.Rounded.PersonAdd,
                            title = "Add New User (Finite Credits)",
                            accent = ext.success
                        )
                    }
                    Icon(
                        imageVector = if (addExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (addExpanded) "Collapse form" else "Expand form",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = addExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminTextField(
                                value = nuName,
                                onValueChange = { nuName = it },
                                label = "Shop / User Name",
                                modifier = Modifier.weight(1f).testTag("nu_name_input")
                            )
                            AdminTextField(
                                value = nuPhone,
                                onValueChange = { if (it.length <= 12) nuPhone = it },
                                label = "10-Digit Mobile",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f).testTag("nu_phone_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminTextField(
                                value = nuDays,
                                onValueChange = { nuDays = it.filter(Char::isDigit) },
                                label = "Days (e.g. 30/365)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f).testTag("nu_days_input")
                            )
                            AdminTextField(
                                value = nuCredits,
                                onValueChange = { nuCredits = it.filter(Char::isDigit) },
                                label = "Exact Credits",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f).testTag("nu_credits_input")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminTextField(
                                value = nuAmount,
                                onValueChange = { nuAmount = it },
                                label = "Amount ₹",
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f).testTag("nu_amount_input")
                            )
                            AdminTextField(
                                value = nuPin,
                                onValueChange = { nuPin = it },
                                label = "Unique PIN (rec.)",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f).testTag("nu_pin_input")
                            )
                        }
                        Text(
                            text = "Tip: When adding 2 new users on the same day, give each a different PIN (otherwise the same Direct Key is generated).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ActionChipButton(
                            text = "Generate Key & Save User",
                            containerColor = SuccessButton,
                            icon = Icons.Rounded.Key,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "add_user_button",
                            onClick = {
                                onAddUser(nuName, nuPhone, nuDays, nuCredits, nuAmount, nuPin) {
                                    nuName = ""
                                    nuPhone = ""
                                    nuPin = ""
                                    addExpanded = false
                                }
                            }
                        )
                    }
                }
            }
        }

        // Search Bar
        item {
            AdminSectionCard {
                CardHeader(
                    icon = Icons.Rounded.Group,
                    title = "Manage Users (${filteredUsers.size})",
                    accent = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                AdminTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Search name, mobile or key",
                    placeholder = "Type to filter…",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    } else null,
                    modifier = Modifier.testTag("user_search_input")
                )
            }
        }

        if (filteredUsers.isEmpty()) {
            item {
                AdminSectionCard {
                    EmptyStatePanel(
                        title = "No matching users",
                        subtitle = if (state.users.isEmpty()) {
                            "Tap 'Add New User' above to generate your first license key."
                        } else {
                            "Try clearing the search query or searching by mobile number."
                        }
                    )
                }
            }
        } else {
            items(filteredUsers, key = { it.key.ifBlank { it.id } }) { user ->
                val isBusy = user.key in state.busyUserKeys
                UserItemCard(
                    user = user,
                    isBusy = isBusy,
                    onCopyKey = {
                        copyToClipboard(context, "PrintSetu Key", user.key)
                        onNotify("License key copied!")
                    },
                    onEdit = { editingUser = user },
                    onAdd20 = { onAddCredits(user.key, 20L) },
                    onSub10 = { onAddCredits(user.key, -10L) },
                    onRenew30 = { onRenewDays(user.key, 30) },
                    onBlockClick = { confirmAction = "block" to user },
                    onResetPcClick = { confirmAction = "resetpc" to user },
                    onLogoutClick = { confirmAction = "logout" to user },
                    onWhatsApp = {
                        val pinLine = if (user.pin.isNotBlank()) "\nPIN: ${user.pin}" else ""
                        val txt = "Namaskar ${user.name},\nPrintSetu Login Details:\n" +
                            "Mobile: ${user.phone}\nKey: ${user.key}$pinLine\n" +
                            "Valid Till: ${PrintSetuCrypto.fmtYmd(user.expiryYmd)}\n" +
                            "Credits: ${user.printCredits}"
                        openWhatsApp(context, user.phone, txt)
                    }
                )
            }
        }
    }

    // Custom User Edit Dialog
    editingUser?.let { target ->
        EditUserDialog(
            user = target,
            onDismiss = { editingUser = null },
            onSave = { name, credits, expYmd, amount, pin ->
                onUpdateCustom(target.key, name, credits, expYmd, amount, pin)
                editingUser = null
            }
        )
    }

    // Confirmation Dialog for high-impact user actions
    confirmAction?.let { (action, user) ->
        val (title, body, btnLabel, btnColor) = when (action) {
            "block" -> if (user.blocked) {
                Quad("Unblock ${user.name}?", "This customer PC will regain access immediately.", "Unblock", SuccessButton)
            } else {
                Quad("Block ${user.name}?", "This will immediately lock out their PrintSetu access.", "Block", DangerButton)
            }
            "resetpc" -> Quad(
                "Reset PC Lock?",
                "Unbinds the current PC fingerprint for ${user.name} and sends a logout signal so they can activate on another PC.",
                "Reset PC",
                WarningButton
            )
            else -> Quad(
                "Force Logout ${user.name}?",
                "Their active PrintSetu desktop session will be signed out remotely.",
                "Logout",
                PurpleButton
            )
        }
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(title, style = MaterialTheme.typography.titleMedium) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                ActionChipButton(
                    text = btnLabel,
                    containerColor = btnColor,
                    onClick = {
                        when (action) {
                            "block" -> onToggleBlock(user.key)
                            "resetpc" -> onResetPc(user.key)
                            "logout" -> onForceLogout(user.key)
                        }
                        confirmAction = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserItemCard(
    user: UserRecord,
    isBusy: Boolean,
    onCopyKey: () -> Unit,
    onEdit: () -> Unit,
    onAdd20: () -> Unit,
    onSub10: () -> Unit,
    onRenew30: () -> Unit,
    onBlockClick: () -> Unit,
    onResetPcClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val ext = PrintSetuTheme.colors
    AdminSectionCard(
        borderColor = if (user.blocked) ext.danger.copy(alpha = 0.45f) else ext.cardBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.name.ifBlank { "Unnamed User" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Mobile: ${user.phone.ifBlank { "-" }}  •  Exp: ${PrintSetuCrypto.fmtYmd(user.expiryYmd)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Credits: ${user.printCredits}  •  Paid: ${PrintSetuCrypto.formatRupees(user.amountPaid)}" +
                        if (user.pin.isNotBlank()) "  •  PIN: ${user.pin}" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.warning
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(
                    label = if (user.blocked) "BLOCKED" else "ACTIVE",
                    tone = if (user.blocked) PillTone.DANGER else PillTone.SUCCESS
                )
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_user),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCopyKey) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_key),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // License Key box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ext.inputBackground)
                .border(1.dp, ext.cardBorder, RoundedCornerShape(8.dp))
                .clickable(onClick = onCopyKey)
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Text(
                text = user.key,
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.labelMedium,
                color = ext.keyAccent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ActionChipButton("+20 Cr", SuccessButton, enabled = !isBusy, onClick = onAdd20)
            ActionChipButton("-10 Cr", WarningButton, enabled = !isBusy, onClick = onSub10)
            ActionChipButton("+30d", TealButton, enabled = !isBusy, onClick = onRenew30)
            ActionChipButton(
                text = if (user.blocked) "Unblock" else "Block",
                containerColor = if (user.blocked) SuccessButton else DangerButton,
                enabled = !isBusy,
                onClick = onBlockClick
            )
            ActionChipButton(
                text = "Reset PC",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface,
                enabled = !isBusy,
                onClick = onResetPcClick
            )
            ActionChipButton("Logout", PurpleButton, enabled = !isBusy, onClick = onLogoutClick)
            ActionChipButton("WA", TealButton, onClick = onWhatsApp)
        }
    }
}

@Composable
private fun EditUserDialog(
    user: UserRecord,
    onDismiss: () -> Unit,
    onSave: (String, Long, String, Double, String) -> Unit
) {
    var name by remember { mutableStateOf(user.name) }
    var credits by remember { mutableStateOf(user.printCredits.toString()) }
    var expiryYmd by remember { mutableStateOf(user.expiryYmd) }
    var amount by remember {
        mutableStateOf(
            if (user.amountPaid % 1.0 == 0.0) user.amountPaid.toLong().toString()
            else user.amountPaid.toString()
        )
    }
    var pin by remember { mutableStateOf(user.pin) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit ${user.name}",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminTextField(name, { name = it }, label = "Shop / User Name")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminTextField(
                        credits,
                        { credits = it.filter(Char::isDigit) },
                        label = "Credits",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    AdminTextField(
                        amount,
                        { amount = it },
                        label = "Paid ₹",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminTextField(
                        expiryYmd,
                        { if (it.length <= 8) expiryYmd = it.filter(Char::isDigit) },
                        label = "Expiry YYYYMMDD",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                    AdminTextField(
                        pin,
                        { pin = it },
                        label = "PIN",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            ActionChipButton(
                text = stringResource(R.string.action_save),
                containerColor = SuccessButton,
                onClick = {
                    onSave(
                        name,
                        credits.toLongOrNull() ?: user.printCredits,
                        expiryYmd,
                        amount.toDoubleOrNull() ?: user.amountPaid,
                        pin
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
