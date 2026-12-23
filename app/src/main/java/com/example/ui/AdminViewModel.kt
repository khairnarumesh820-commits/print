package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Admin2faPolicy
import com.example.data.AdminTab
import com.example.data.AppUpdateConfig
import com.example.data.ConnectionConfig
import com.example.data.ConnectionMode
import com.example.data.KeystoreVault
import com.example.data.MaintenanceConfig
import com.example.data.PaymentRequest
import com.example.data.PreferencesStore
import com.example.data.PrintSetuCrypto
import com.example.data.RemoteDbRepository
import com.example.data.SupportTicket
import com.example.data.ToastMessage
import com.example.data.UpiConfig
import com.example.data.UserRecord
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class AdminUiState(
    val isInitializing: Boolean = true,
    val isConnected: Boolean = false,
    val isLocked: Boolean = false,
    val isConnecting: Boolean = false,
    val isSyncing: Boolean = false,
    val connectError: String? = null,
    val activeTab: AdminTab = AdminTab.HOME,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val biometricLockEnabled: Boolean = false,
    val connection: ConnectionConfig = ConnectionConfig(),
    val users: List<UserRecord> = emptyList(),
    val payments: List<PaymentRequest> = emptyList(),
    val tickets: List<SupportTicket> = emptyList(),
    val upi: UpiConfig = UpiConfig(),
    val maintenance: MaintenanceConfig = MaintenanceConfig(),
    val appUpdate: AppUpdateConfig = AppUpdateConfig(),
    val otpPolicy: Admin2faPolicy = Admin2faPolicy(),
    val busyPaymentIds: Set<String> = emptySet(),
    val busyUserKeys: Set<String> = emptySet(),
    val toast: ToastMessage? = null,
    val lastSyncedLabel: String = ""
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val vault = KeystoreVault(application)
    private val prefsStore = PreferencesStore(application)
    private val repo = RemoteDbRepository()

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = prefsStore.getSnapshot()
            val secret = vault.getSecret(KeystoreVault.KEY_ADMIN_TOKEN)
            val customSigningSecret = vault.getSecret(KeystoreVault.KEY_SIGNING_SECRET)
            val config = ConnectionConfig(
                mode = prefs.savedMode,
                url = prefs.savedUrl,
                secret = secret,
                customSigningSecret = customSigningSecret
            )
            val restoredSession = prefs.hasActiveSession && prefs.savedUrl.isNotBlank() &&
                (prefs.savedMode == ConnectionMode.FIREBASE || secret.isNotBlank())
            val startLocked = restoredSession && prefs.biometricLockEnabled

            _uiState.update {
                it.copy(
                    isInitializing = false,
                    themeMode = prefs.themeMode,
                    biometricLockEnabled = prefs.biometricLockEnabled,
                    connection = config,
                    isConnected = restoredSession,
                    isLocked = startLocked
                )
            }
            if (restoredSession && !startLocked) {
                syncAll(silentOnSuccess = true)
            }
        }
    }

    fun showToast(text: String, isError: Boolean = false) {
        _uiState.update { it.copy(toast = ToastMessage(text = text, isError = isError)) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toast = null) }
    }

    fun selectTab(tab: AdminTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch { prefsStore.setThemeMode(mode) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        _uiState.update { it.copy(biometricLockEnabled = enabled) }
        viewModelScope.launch { prefsStore.setBiometricLockEnabled(enabled) }
        showToast(if (enabled) "Phone lock protection enabled." else "Phone lock protection disabled.")
    }

    fun lockIfEnabled() {
        val state = _uiState.value
        if (state.isConnected && state.biometricLockEnabled && !state.isLocked) {
            _uiState.update { it.copy(isLocked = true) }
        }
    }

    fun onUnlocked() {
        val shouldSync = _uiState.value.isConnected && _uiState.value.users.isEmpty()
        _uiState.update { it.copy(isLocked = false) }
        if (shouldSync) {
            syncAll(silentOnSuccess = true)
        }
    }

    fun saveCustomSigningSecret(secret: String) {
        val trimmed = secret.trim()
        vault.putSecret(KeystoreVault.KEY_SIGNING_SECRET, trimmed)
        _uiState.update { it.copy(connection = it.connection.copy(customSigningSecret = trimmed)) }
        showToast(
            if (trimmed.isEmpty()) "Using built-in PrintSetu v13.0 signing secret."
            else "Custom signing secret saved securely."
        )
    }

    fun connect(mode: ConnectionMode, rawUrl: String, rawSecret: String) {
        val url = rawUrl.trim().trimEnd('/')
        val secret = rawSecret.trim()

        if (!url.startsWith("https://", ignoreCase = true) || url.length <= 8) {
            _uiState.update {
                it.copy(connectError = "Enter a valid https:// URL (e.g. https://your-worker.workers.dev).")
            }
            return
        }
        if (mode == ConnectionMode.PROXY && secret.isBlank()) {
            _uiState.update { it.copy(connectError = "APP_ADMIN_TOKEN is required for Proxy mode.") }
            return
        }

        val config = _uiState.value.connection.copy(mode = mode, url = url, secret = secret)
        _uiState.update { it.copy(isConnecting = true, connectError = null) }

        viewModelScope.launch {
            try {
                val snapshot = repo.syncAll(config)
                vault.putSecret(KeystoreVault.KEY_ADMIN_TOKEN, secret)
                prefsStore.saveConnection(mode, url)
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        isConnected = true,
                        isLocked = false,
                        connection = config,
                        users = snapshot.users,
                        payments = snapshot.payments,
                        tickets = snapshot.tickets,
                        upi = snapshot.upi,
                        maintenance = snapshot.maintenance,
                        appUpdate = snapshot.appUpdate,
                        otpPolicy = snapshot.otpPolicy,
                        lastSyncedLabel = PrintSetuCrypto.nowLabelEnIn(),
                        connectError = null
                    )
                }
                showToast("Connected & synced live!")
            } catch (e: Exception) {
                val msg = e.message ?: "Unable to connect"
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        connectError = "Connect failed: $msg"
                    )
                }
                showToast("Connect failed: $msg", isError = true)
            }
        }
    }

    fun logout() {
        val customSecret = _uiState.value.connection.customSigningSecret
        viewModelScope.launch {
            prefsStore.clearConnection()
            vault.putSecret(KeystoreVault.KEY_ADMIN_TOKEN, "")
            _uiState.update {
                AdminUiState(
                    isInitializing = false,
                    themeMode = it.themeMode,
                    biometricLockEnabled = it.biometricLockEnabled,
                    connection = ConnectionConfig(
                        mode = it.connection.mode,
                        customSigningSecret = customSecret
                    )
                )
            }
            showToast("Disconnected safely.")
        }
    }

    fun syncAll(silentOnSuccess: Boolean = false) {
        val config = _uiState.value.connection
        if (!_uiState.value.isConnected || config.url.isBlank()) return
        if (_uiState.value.isSyncing) return

        _uiState.update { it.copy(isSyncing = true) }
        viewModelScope.launch {
            try {
                val snapshot = repo.syncAll(config)
                _uiState.update {
                    it.copy(
                        isSyncing = false,
                        users = snapshot.users,
                        payments = snapshot.payments,
                        tickets = snapshot.tickets,
                        upi = snapshot.upi,
                        maintenance = snapshot.maintenance,
                        appUpdate = snapshot.appUpdate,
                        otpPolicy = snapshot.otpPolicy,
                        lastSyncedLabel = PrintSetuCrypto.nowLabelEnIn()
                    )
                }
                if (!silentOnSuccess) showToast("Synced live!")
            } catch (e: Exception) {
                _uiState.update { it.copy(isSyncing = false) }
                showToast("Sync failed: ${e.message}", isError = true)
            }
        }
    }

    fun addUser(
        nameRaw: String,
        phoneRaw: String,
        daysRaw: String,
        creditsRaw: String,
        amountRaw: String,
        pinRaw: String,
        onSuccess: () -> Unit
    ) {
        val phone = PrintSetuCrypto.normMob(phoneRaw)
        if (phone.isEmpty()) {
            showToast("Enter a valid 10-digit mobile number!", isError = true)
            return
        }
        val name = nameRaw.trim().ifBlank { phone }
        val days = (daysRaw.toIntOrNull() ?: 30).coerceAtLeast(1)
        val credits = (creditsRaw.toLongOrNull() ?: 0L).coerceAtLeast(0L)
        val amount = (amountRaw.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val pin = pinRaw.trim()
        val today = PrintSetuCrypto.todayYmd()
        val expYmd = PrintSetuCrypto.addDaysYmd(today, days)
        val config = _uiState.value.connection
        val key = PrintSetuCrypto.makeDirectKey(expYmd, pin, config.customSigningSecret)
        val safeKey = PrintSetuCrypto.safeKey(key)

        viewModelScope.launch {
            try {
                val existing = repo.getObject(config, "sagar_studio/users/$safeKey")
                if (existing != null) {
                    val existingPhone = existing.optString("phone")
                    if (existingPhone.isNotBlank() && existingPhone != phone) {
                        showToast("Same key already exists! Enter a unique PIN or change Days.", isError = true)
                        return@launch
                    }
                }
                val record = UserRecord(
                    id = System.currentTimeMillis().toString(),
                    name = name,
                    loginUsername = phone,
                    phone = phone,
                    pin = pin,
                    deviceId = "DIRECT-LOGIN",
                    key = key,
                    expiryYmd = expYmd,
                    createdDateYmd = today,
                    amountPaid = amount,
                    printCredits = credits,
                    creditMode = "limited",
                    printsUsed = 0L,
                    blocked = false
                )
                repo.putObject(config, "sagar_studio/users/$safeKey", record.toMergedJson())
                _uiState.update { state ->
                    val updated = state.users.toMutableList()
                    val idx = updated.indexOfFirst { it.key == key }
                    if (idx >= 0) updated[idx] = record else updated.add(0, record)
                    state.copy(users = updated)
                }
                onSuccess()
                showToast("User saved ($credits Cr)! Tap WA to share.")
            } catch (e: Exception) {
                showToast("Add user failed: ${e.message}", isError = true)
            }
        }
    }

    fun mutateUser(userKey: String, transform: (UserRecord) -> UserRecord, successMsg: String = "Updated live!") {
        val config = _uiState.value.connection
        val safeKey = PrintSetuCrypto.safeKey(userKey)
        _uiState.update { it.copy(busyUserKeys = it.busyUserKeys + userKey) }

        viewModelScope.launch {
            try {
                val freshJson = repo.getObject(config, "sagar_studio/users/$safeKey")
                if (freshJson == null) {
                    showToast("User not found on server!", isError = true)
                    return@launch
                }
                val updated = transform(UserRecord.fromJson(freshJson))
                repo.putObject(config, "sagar_studio/users/$safeKey", updated.toMergedJson())
                _uiState.update { state ->
                    val list = state.users.map { if (it.key == userKey) updated else it }
                    state.copy(users = list)
                }
                showToast(successMsg)
            } catch (e: Exception) {
                showToast("Update failed: ${e.message}", isError = true)
            } finally {
                _uiState.update { it.copy(busyUserKeys = it.busyUserKeys - userKey) }
            }
        }
    }

    fun addCredits(userKey: String, delta: Long) = mutateUser(
        userKey = userKey,
        transform = { u ->
            u.copy(
                creditMode = "limited",
                printCredits = (u.printCredits + delta).coerceAtLeast(0L)
            )
        },
        successMsg = if (delta >= 0) "+$delta credits added!" else "$delta credits deducted!"
    )

    fun renewDays(userKey: String, days: Int) = mutateUser(
        userKey = userKey,
        transform = { u ->
            val today = PrintSetuCrypto.todayYmd()
            val base = if (u.expiryYmd.length == 8 && u.expiryYmd > today) u.expiryYmd else today
            u.copy(
                expiryYmd = PrintSetuCrypto.addDaysYmd(base, days),
                lastRenewYmd = today
            )
        },
        successMsg = "Renewed +$days days!"
    )

    fun toggleBlockUser(userKey: String) = mutateUser(
        userKey = userKey,
        transform = { u -> u.copy(blocked = !u.blocked) },
        successMsg = "User status updated!"
    )

    fun resetUserPc(userKey: String) = mutateUser(
        userKey = userKey,
        transform = { u -> u.copy(lockedPcFp = "", forceLogoutTs = System.currentTimeMillis()) },
        successMsg = "PC lock reset & session logged out!"
    )

    fun forceLogoutUser(userKey: String) = mutateUser(
        userKey = userKey,
        transform = { u -> u.copy(forceLogoutTs = System.currentTimeMillis()) },
        successMsg = "Force logout signal sent!"
    )

    fun updateUserCustom(
        userKey: String,
        newName: String,
        newCredits: Long,
        newExpiryYmd: String,
        newAmountPaid: Double,
        newPin: String
    ) = mutateUser(
        userKey = userKey,
        transform = { u ->
            u.copy(
                name = newName.trim().ifBlank { u.name },
                printCredits = newCredits.coerceAtLeast(0L),
                creditMode = "limited",
                expiryYmd = newExpiryYmd.trim().ifBlank { u.expiryYmd },
                amountPaid = newAmountPaid.coerceAtLeast(0.0),
                pin = newPin.trim(),
                lastRenewYmd = PrintSetuCrypto.todayYmd()
            )
        },
        successMsg = "User details saved!"
    )

    fun handlePayment(paymentId: String, approve: Boolean) {
        val config = _uiState.value.connection
        _uiState.update { it.copy(busyPaymentIds = it.busyPaymentIds + paymentId) }

        viewModelScope.launch {
            try {
                val freshPayJson = repo.getObject(config, "sagar_studio/payment_requests/$paymentId")
                if (freshPayJson == null) {
                    showToast("Payment request not found!", isError = true)
                    return@launch
                }
                val freshPay = PaymentRequest.fromJson(freshPayJson)
                if (!freshPay.status.equals("PENDING", ignoreCase = true)) {
                    _uiState.update { state ->
                        state.copy(payments = state.payments.map { if (it.id == paymentId) freshPay else it })
                    }
                    showToast("Already ${freshPay.status}!", isError = true)
                    return@launch
                }

                val updatedPay = freshPay.copy(
                    status = if (approve) "APPROVED" else "REJECTED",
                    approvedAt = if (approve) PrintSetuCrypto.nowLabelEnIn() else freshPay.approvedAt
                )
                val updatedPayJson = updatedPay.toMergedJson()
                repo.putObject(config, "sagar_studio/payment_requests/${freshPay.id}", updatedPayJson)
                if (freshPay.userKey.isNotBlank()) {
                    val safeUserKey = PrintSetuCrypto.safeKey(freshPay.userKey)
                    repo.putObject(config, "sagar_studio/user_payments/$safeUserKey/${freshPay.id}", updatedPayJson)
                }

                var updatedUser: UserRecord? = null
                if (approve && freshPay.userKey.isNotBlank()) {
                    val safeUserKey = PrintSetuCrypto.safeKey(freshPay.userKey)
                    val freshUserJson = repo.getObject(config, "sagar_studio/users/$safeUserKey")
                    if (freshUserJson != null) {
                        val freshUser = UserRecord.fromJson(freshUserJson)
                        val mergedJson = JSONObject(freshUser.toMergedJson().toString())
                        if (freshPay.type == "scan_onetime") {
                            val perms = mergedJson.optJSONObject("permissions") ?: JSONObject()
                            perms.put("scanMode", "paid")
                            mergedJson.put("permissions", perms)
                            mergedJson.put("scanAccess", "paid")
                            mergedJson.put("scanOneTimePaidAt", PrintSetuCrypto.nowLabelEnIn())
                        } else {
                            mergedJson.put("creditMode", "limited")
                            mergedJson.put(
                                "printCredits",
                                freshUser.printCredits.coerceAtLeast(0L) + freshPay.credits.coerceAtLeast(0L)
                            )
                        }
                        val nextAmount = freshUser.amountPaid.coerceAtLeast(0.0) + freshPay.amount.coerceAtLeast(0.0)
                        mergedJson.put("amountPaid", if (nextAmount % 1.0 == 0.0) nextAmount.toLong() else nextAmount)
                        mergedJson.put("lastRenewYmd", PrintSetuCrypto.todayYmd())
                        repo.putObject(config, "sagar_studio/users/$safeUserKey", mergedJson)
                        updatedUser = UserRecord.fromJson(mergedJson)
                    }
                }

                _uiState.update { state ->
                    state.copy(
                        payments = state.payments.map { if (it.id == paymentId) updatedPay else it },
                        users = if (updatedUser != null) {
                            state.users.map { if (it.key == updatedUser.key) updatedUser else it }
                        } else state.users
                    )
                }
                showToast(
                    if (approve) "Payment approved & credits added!"
                    else "Payment rejected."
                )
            } catch (e: Exception) {
                showToast("Payment action failed: ${e.message}", isError = true)
            } finally {
                _uiState.update { it.copy(busyPaymentIds = it.busyPaymentIds - paymentId) }
            }
        }
    }

    fun saveMinRecharge(rawAmount: String) {
        val minRs = (rawAmount.toIntOrNull() ?: 1).coerceIn(1, 50000)
        val config = _uiState.value.connection
        viewModelScope.launch {
            try {
                val fresh = UpiConfig.fromJson(repo.getObject(config, "sagar_studio/upi_config"))
                val next = fresh.copy(minRechargeRs = minRs)
                repo.putObject(config, "sagar_studio/upi_config", next.toMergedJson())
                _uiState.update { it.copy(upi = next) }
                showToast("Minimum Recharge set to ₹$minRs!")
            } catch (e: Exception) {
                showToast("Save failed: ${e.message}", isError = true)
            }
        }
    }

    fun toggleFreeMode() {
        val config = _uiState.value.connection
        viewModelScope.launch {
            try {
                val fresh = UpiConfig.fromJson(repo.getObject(config, "sagar_studio/upi_config"))
                val next = fresh.copy(freeModeAllTools = !fresh.freeModeAllTools)
                repo.putObject(config, "sagar_studio/upi_config", next.toMergedJson())
                _uiState.update { it.copy(upi = next) }
                showToast(if (next.freeModeAllTools) "Free Mode ON!" else "Paid Mode ON!")
            } catch (e: Exception) {
                showToast("Error: ${e.message}", isError = true)
            }
        }
    }

    fun setGlobalOtpPolicy(enabled: Boolean, displayEmail: String? = null) {
        val config = _uiState.value.connection
        val email = (displayEmail ?: _uiState.value.otpPolicy.displayEmail).trim().take(80)
        val policy = Admin2faPolicy(
            gmailOtpRequired = enabled,
            displayEmail = email,
            updatedAt = PrintSetuCrypto.nowLabelEnIn(),
            updatedBy = "mobile_admin"
        )
        viewModelScope.launch {
            try {
                repo.putObject(config, "sagar_studio/admin_2fa_policy", policy.toJson())
                _uiState.update { it.copy(otpPolicy = policy) }
                showToast(if (enabled) "Global Gmail OTP ON for ALL PCs!" else "Global Gmail OTP OFF.")
            } catch (e: Exception) {
                showToast("OTP policy failed: ${e.message}", isError = true)
            }
        }
    }

    fun setMaintenance(active: Boolean, msgEn: String = "", msgMr: String = "") {
        val config = _uiState.value.connection
        val next = MaintenanceConfig(
            active = active,
            messageEn = if (active) msgEn.trim().ifBlank { "Scheduled maintenance. Please try shortly." } else "",
            messageMr = if (active) msgMr.trim().ifBlank { "Server dekhbhal suru ahe. Krupaya thodya velane try kara." } else "",
            updatedAt = PrintSetuCrypto.nowLabelEnIn()
        )
        viewModelScope.launch {
            try {
                repo.putObject(config, "sagar_studio/maintenance", next.toJson())
                _uiState.update { it.copy(maintenance = next) }
                showToast(if (active) "Maintenance ON!" else "Maintenance OFF!")
            } catch (e: Exception) {
                showToast("Error: ${e.message}", isError = true)
            }
        }
    }

    fun pushUpdate(versionRaw: String, urlRaw: String, noteRaw: String, forceUpdate: Boolean) {
        val version = versionRaw.trim()
        val url = urlRaw.trim()
        if (version.isBlank() || url.isBlank()) {
            showToast("Enter version & download URL!", isError = true)
            return
        }
        val config = _uiState.value.connection
        val next = AppUpdateConfig(
            active = true,
            version = version,
            url = url,
            note = noteRaw.trim(),
            forceUpdate = forceUpdate,
            updatedAt = PrintSetuCrypto.nowLabelEnIn()
        )
        viewModelScope.launch {
            try {
                repo.putObject(config, "sagar_studio/app_update", next.toJson())
                _uiState.update { it.copy(appUpdate = next) }
                showToast("Update v$version pushed!")
            } catch (e: Exception) {
                showToast("Error: ${e.message}", isError = true)
            }
        }
    }

    fun clearUpdate() {
        val config = _uiState.value.connection
        val next = AppUpdateConfig(active = false, forceUpdate = false)
        viewModelScope.launch {
            try {
                repo.putObject(config, "sagar_studio/app_update", next.toJson())
                _uiState.update { it.copy(appUpdate = next) }
                showToast("Update alert cleared.")
            } catch (e: Exception) {
                showToast("Error: ${e.message}", isError = true)
            }
        }
    }

    fun pushBroadcast(messageRaw: String, onSuccess: () -> Unit = {}) {
        val message = messageRaw.trim()
        if (message.isBlank()) {
            showToast("Enter broadcast message!", isError = true)
            return
        }
        val config = _uiState.value.connection
        val payload = JSONObject()
            .put("id", "BC-${System.currentTimeMillis()}")
            .put("active", true)
            .put("type", "info")
            .put("message", message)
            .put("time", PrintSetuCrypto.nowLabelEnIn())
        viewModelScope.launch {
            try {
                repo.putObject(config, "sagar_studio/broadcast", payload)
                onSuccess()
                showToast("Broadcast sent!")
            } catch (e: Exception) {
                showToast("Error: ${e.message}", isError = true)
            }
        }
    }

    fun clearBroadcast() {
        val config = _uiState.value.connection
        val payload = JSONObject()
            .put("active", false)
            .put("message", "")
        viewModelScope.launch {
            try {
                repo.putObject(config, "sagar_studio/broadcast", payload)
                showToast("Broadcast cleared.")
            } catch (e: Exception) {
                showToast("Error: ${e.message}", isError = true)
            }
        }
    }

    fun resolveTicket(ticketId: String) {
        val ticket = _uiState.value.tickets.firstOrNull { it.id == ticketId } ?: return
        val updated = ticket.copy(status = "RESOLVED")
        val config = _uiState.value.connection
        viewModelScope.launch {
            try {
                repo.putObject(config, "sagar_studio/support_tickets/${ticket.id}", updated.toMergedJson())
                _uiState.update { state ->
                    state.copy(tickets = state.tickets.map { if (it.id == ticketId) updated else it })
                }
                showToast("Ticket resolved!")
            } catch (e: Exception) {
                showToast("Error: ${e.message}", isError = true)
            }
        }
    }
}
