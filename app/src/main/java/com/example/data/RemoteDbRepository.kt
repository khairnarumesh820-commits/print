package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SyncSnapshot(
    val users: List<UserRecord>,
    val payments: List<PaymentRequest>,
    val tickets: List<SupportTicket>,
    val upi: UpiConfig,
    val maintenance: MaintenanceConfig,
    val appUpdate: AppUpdateConfig,
    val otpPolicy: Admin2faPolicy
)

class RemoteDbRepository {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun requestJson(
        config: ConnectionConfig,
        method: String,
        path: String,
        bodyJson: JSONObject? = null
    ): JSONObject? = withContext(Dispatchers.IO) {
        val baseUrl = config.url.trim().trimEnd('/')
        val cleanPath = path.trimStart('/')
        val requestBuilder = Request.Builder()

        if (config.mode == ConnectionMode.PROXY) {
            val encodedPath = URLEncoder.encode(cleanPath, "UTF-8")
            requestBuilder.url("$baseUrl/api/db?path=$encodedPath")
            requestBuilder.header("X-PrintSetu-Admin-Token", config.secret)
        } else {
            val authQuery = if (config.secret.isNotBlank()) {
                "?auth=${URLEncoder.encode(config.secret, "UTF-8")}"
            } else {
                ""
            }
            requestBuilder.url("$baseUrl/$cleanPath.json$authQuery")
        }

        if (method.equals("GET", ignoreCase = true)) {
            requestBuilder.get()
        } else {
            val payload = (bodyJson?.toString() ?: "null").toRequestBody(jsonMediaType)
            requestBuilder.method(method.uppercase(), payload)
            requestBuilder.header("Content-Type", "application/json")
        }

        client.newCall(requestBuilder.build()).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            when (response.code) {
                401 -> throw IOException("Unauthorized (401) — Wrong APP_ADMIN_TOKEN / Secret!")
                403 -> throw IOException("Forbidden (403) — Use APP_ADMIN_TOKEN, not APP_CLIENT_TOKEN!")
            }
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}${if (response.message.isNotBlank()) " (${response.message})" else ""}")
            }
            val trimmed = rawBody.trim()
            if (trimmed.isEmpty() || trimmed == "null") return@withContext null
            val parsed = runCatching { JSONTokener(trimmed).nextValue() }.getOrNull()
            parsed as? JSONObject
        }
    }

    suspend fun getObject(config: ConnectionConfig, path: String): JSONObject? =
        requestJson(config, "GET", path, null)

    suspend fun putObject(config: ConnectionConfig, path: String, data: JSONObject): JSONObject? =
        requestJson(config, "PUT", path, data)

    suspend fun syncAll(config: ConnectionConfig): SyncSnapshot = coroutineScope {
        val usersD = async { getObject(config, "sagar_studio/users") }
        val paysD = async { getObject(config, "sagar_studio/payment_requests") }
        val ticketsD = async { getObject(config, "sagar_studio/support_tickets") }
        val upiD = async { getObject(config, "sagar_studio/upi_config") }
        val maintD = async { getObject(config, "sagar_studio/maintenance") }
        val updD = async { getObject(config, "sagar_studio/app_update") }
        val otpD = async { getObject(config, "sagar_studio/admin_2fa_policy") }

        val users = parseMapValues(usersD.await()) { UserRecord.fromJson(it) }
        val pays = parseMapValues(paysD.await()) { PaymentRequest.fromJson(it) }
            .sortedByDescending { it.id }
        val tickets = parseMapValues(ticketsD.await()) { SupportTicket.fromJson(it) }
            .sortedByDescending { it.id }

        SyncSnapshot(
            users = users,
            payments = pays,
            tickets = tickets,
            upi = UpiConfig.fromJson(upiD.await()),
            maintenance = MaintenanceConfig.fromJson(maintD.await()),
            appUpdate = AppUpdateConfig.fromJson(updD.await()),
            otpPolicy = Admin2faPolicy.fromJson(otpD.await())
        )
    }

    private fun <T> parseMapValues(obj: JSONObject?, mapper: (JSONObject) -> T): List<T> {
        if (obj == null) return emptyList()
        val list = mutableListOf<T>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val child = obj.optJSONObject(k)
            if (child != null) {
                list.add(mapper(child))
            }
        }
        return list
    }
}
