package com.example.data

import org.json.JSONObject

enum class ConnectionMode(val id: String, val displayName: String) {
    PROXY("proxy", "Cloudflare Worker Proxy (Recommended)"),
    FIREBASE("firebase", "Direct Firebase RTDB URL + Secret");

    companion object {
        fun fromId(id: String?): ConnectionMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PROXY
    }
}

enum class AdminTab(val label: String) {
    HOME("Home"),
    USERS("Users"),
    PAYMENTS("Pay"),
    CONTROL("Control"),
    TICKETS("Tickets")
}

data class ConnectionConfig(
    val mode: ConnectionMode = ConnectionMode.PROXY,
    val url: String = "",
    val secret: String = "",
    val customSigningSecret: String = ""
)

data class UserRecord(
    val id: String = "",
    val name: String = "",
    val loginUsername: String = "",
    val phone: String = "",
    val pin: String = "",
    val deviceId: String = "DIRECT-LOGIN",
    val key: String = "",
    val expiryYmd: String = "",
    val createdDateYmd: String = "",
    val lastRenewYmd: String = "",
    val amountPaid: Double = 0.0,
    val printCredits: Long = 0L,
    val creditMode: String = "limited",
    val printsUsed: Long = 0L,
    val blocked: Boolean = false,
    val lockedPcFp: String = "",
    val forceLogoutTs: Long = 0L,
    val scanAccess: String = "",
    val scanOneTimePaidAt: String = "",
    val rawJson: JSONObject = JSONObject()
) {
    fun toMergedJson(): JSONObject {
        val obj = JSONObject(rawJson.toString())
        obj.put("id", id)
        obj.put("name", name)
        obj.put("loginUsername", loginUsername.ifBlank { phone })
        obj.put("phone", phone)
        obj.put("pin", pin)
        obj.put("deviceId", deviceId.ifBlank { "DIRECT-LOGIN" })
        obj.put("key", key)
        obj.put("expiryYmd", expiryYmd)
        if (createdDateYmd.isNotBlank()) obj.put("createdDateYmd", createdDateYmd)
        if (lastRenewYmd.isNotBlank()) obj.put("lastRenewYmd", lastRenewYmd)
        obj.put("amountPaid", if (amountPaid % 1.0 == 0.0) amountPaid.toLong() else amountPaid)
        obj.put("printCredits", printCredits)
        obj.put("creditMode", creditMode.ifBlank { "limited" })
        obj.put("printsUsed", printsUsed)
        obj.put("blocked", blocked)
        obj.put("lockedPcFp", lockedPcFp)
        if (forceLogoutTs > 0L) obj.put("forceLogoutTs", forceLogoutTs)
        if (scanAccess.isNotBlank()) obj.put("scanAccess", scanAccess)
        if (scanOneTimePaidAt.isNotBlank()) obj.put("scanOneTimePaidAt", scanOneTimePaidAt)
        if (!obj.has("permissions")) {
            obj.put(
                "permissions",
                JSONObject()
                    .put("passport", true)
                    .put("pvc", true)
                    .put("printExport", true)
                    .put("aiApi", true)
                    .put("microXerox", true)
                    .put("scanMode", "global")
            )
        }
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): UserRecord = UserRecord(
            id = obj.optString("id"),
            name = obj.optString("name"),
            loginUsername = obj.optString("loginUsername"),
            phone = obj.optString("phone"),
            pin = obj.optString("pin"),
            deviceId = obj.optString("deviceId", "DIRECT-LOGIN"),
            key = obj.optString("key"),
            expiryYmd = obj.optString("expiryYmd"),
            createdDateYmd = obj.optString("createdDateYmd"),
            lastRenewYmd = obj.optString("lastRenewYmd"),
            amountPaid = obj.optDouble("amountPaid", 0.0).takeIf { !it.isNaN() } ?: 0.0,
            printCredits = obj.optLong("printCredits", 0L),
            creditMode = obj.optString("creditMode", "limited"),
            printsUsed = obj.optLong("printsUsed", 0L),
            blocked = obj.optBoolean("blocked", false),
            lockedPcFp = obj.optString("lockedPcFp"),
            forceLogoutTs = obj.optLong("forceLogoutTs", 0L),
            scanAccess = obj.optString("scanAccess"),
            scanOneTimePaidAt = obj.optString("scanOneTimePaidAt"),
            rawJson = JSONObject(obj.toString())
        )
    }
}

data class PaymentRequest(
    val id: String = "",
    val userName: String = "",
    val userKey: String = "",
    val type: String = "recharge",
    val amount: Double = 0.0,
    val credits: Long = 0L,
    val utr: String = "",
    val time: String = "",
    val status: String = "PENDING",
    val approvedAt: String = "",
    val rawJson: JSONObject = JSONObject()
) {
    fun toMergedJson(): JSONObject {
        val obj = JSONObject(rawJson.toString())
        obj.put("id", id)
        obj.put("status", status)
        if (approvedAt.isNotBlank()) obj.put("approvedAt", approvedAt)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): PaymentRequest = PaymentRequest(
            id = obj.optString("id"),
            userName = obj.optString("userName"),
            userKey = obj.optString("userKey"),
            type = obj.optString("type", "recharge"),
            amount = obj.optDouble("amount", 0.0).takeIf { !it.isNaN() } ?: 0.0,
            credits = obj.optLong("credits", 0L),
            utr = obj.optString("utr"),
            time = obj.optString("time"),
            status = obj.optString("status", "PENDING").ifBlank { "PENDING" },
            approvedAt = obj.optString("approvedAt"),
            rawJson = JSONObject(obj.toString())
        )
    }
}

data class SupportTicket(
    val id: String = "",
    val userName: String = "",
    val phone: String = "",
    val time: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val diagnosticsPretty: String? = null,
    val rawJson: JSONObject = JSONObject()
) {
    fun toMergedJson(): JSONObject {
        val obj = JSONObject(rawJson.toString())
        obj.put("id", id)
        obj.put("status", status)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): SupportTicket {
            val diag = obj.opt("diagnostics")
            val diagStr = when (diag) {
                is JSONObject -> diag.toString(2)
                null, JSONObject.NULL -> null
                else -> diag.toString().takeIf { it.isNotBlank() && it != "null" }
            }
            return SupportTicket(
                id = obj.optString("id"),
                userName = obj.optString("userName"),
                phone = obj.optString("phone"),
                time = obj.optString("time"),
                message = obj.optString("message"),
                status = obj.optString("status", "OPEN").ifBlank { "OPEN" },
                diagnosticsPretty = diagStr,
                rawJson = JSONObject(obj.toString())
            )
        }
    }
}

data class UpiConfig(
    val minRechargeRs: Int = 1,
    val freeModeAllTools: Boolean = false,
    val rawJson: JSONObject = JSONObject()
) {
    fun toMergedJson(): JSONObject {
        val obj = JSONObject(rawJson.toString())
        obj.put("minRechargeRs", minRechargeRs.coerceIn(1, 50000))
        obj.put("freeModeAllTools", freeModeAllTools)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject?): UpiConfig {
            if (obj == null) return UpiConfig()
            val min = obj.optDouble("minRechargeRs", 1.0)
                .takeIf { !it.isNaN() && it >= 1.0 }?.toInt()?.coerceIn(1, 50000) ?: 1
            return UpiConfig(
                minRechargeRs = min,
                freeModeAllTools = obj.optBoolean("freeModeAllTools", false),
                rawJson = JSONObject(obj.toString())
            )
        }
    }
}

data class MaintenanceConfig(
    val active: Boolean = false,
    val messageEn: String = "",
    val messageMr: String = "",
    val updatedAt: String = ""
) {
    fun toJson(): JSONObject = JSONObject()
        .put("active", active)
        .put("messageEn", messageEn)
        .put("messageMr", messageMr)
        .put("updatedAt", updatedAt)

    companion object {
        fun fromJson(obj: JSONObject?): MaintenanceConfig {
            if (obj == null) return MaintenanceConfig()
            return MaintenanceConfig(
                active = obj.optBoolean("active", false),
                messageEn = obj.optString("messageEn"),
                messageMr = obj.optString("messageMr"),
                updatedAt = obj.optString("updatedAt")
            )
        }
    }
}

data class AppUpdateConfig(
    val active: Boolean = false,
    val version: String = "",
    val url: String = "",
    val note: String = "",
    val forceUpdate: Boolean = false,
    val updatedAt: String = ""
) {
    fun toJson(): JSONObject = JSONObject()
        .put("active", active)
        .put("forceUpdate", forceUpdate)
        .put("version", version)
        .put("url", url)
        .put("note", note)
        .apply { if (updatedAt.isNotBlank()) put("updatedAt", updatedAt) }

    companion object {
        fun fromJson(obj: JSONObject?): AppUpdateConfig {
            if (obj == null) return AppUpdateConfig()
            return AppUpdateConfig(
                active = obj.optBoolean("active", false),
                version = obj.optString("version"),
                url = obj.optString("url"),
                note = obj.optString("note"),
                forceUpdate = obj.optBoolean("forceUpdate", false),
                updatedAt = obj.optString("updatedAt")
            )
        }
    }
}

data class Admin2faPolicy(
    val gmailOtpRequired: Boolean = false,
    val displayEmail: String = "",
    val updatedAt: String = "",
    val updatedBy: String = "mobile_admin"
) {
    fun toJson(): JSONObject = JSONObject()
        .put("gmailOtpRequired", gmailOtpRequired)
        .put("displayEmail", displayEmail)
        .put("updatedAt", updatedAt)
        .put("updatedBy", updatedBy)

    companion object {
        fun fromJson(obj: JSONObject?): Admin2faPolicy {
            if (obj == null) return Admin2faPolicy()
            return Admin2faPolicy(
                gmailOtpRequired = obj.optBoolean("gmailOtpRequired", false),
                displayEmail = obj.optString("displayEmail"),
                updatedAt = obj.optString("updatedAt"),
                updatedBy = obj.optString("updatedBy", "mobile_admin")
            )
        }
    }
}

data class ToastMessage(
    val id: Long = System.nanoTime(),
    val text: String,
    val isError: Boolean = false
)
