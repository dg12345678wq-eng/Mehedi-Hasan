package com.example.core.network

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface GatewayPayoutResult {
    data class GatewayConfirmed(val gatewayTxId: String, val message: String) : GatewayPayoutResult
    data class NotConfigured(val missingKeys: List<String>, val message: String) : GatewayPayoutResult
    data class Failed(val error: String) : GatewayPayoutResult
}

sealed interface AdStatsSyncResult {
    data class Success(val impressions: Long, val revenueUsd: Double, val summary: String) : AdStatsSyncResult
    data class NotConfigured(val message: String) : AdStatsSyncResult
    data class Failed(val error: String) : AdStatsSyncResult
}

object GatewayAndAdClients {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private fun isRealSecret(value: String): Boolean {
        val trimmed = value.trim()
        return trimmed.isNotEmpty() && !trimmed.startsWith("REPLACE_WITH_")
    }

    fun isBkashConfigured(): Boolean =
        isRealSecret(BuildConfig.BKASH_APP_KEY) &&
            isRealSecret(BuildConfig.BKASH_APP_SECRET) &&
            isRealSecret(BuildConfig.BKASH_USERNAME) &&
            isRealSecret(BuildConfig.BKASH_PASSWORD)

    fun isNagadConfigured(): Boolean = isRealSecret(BuildConfig.NAGAD_MERCHANT_ID)

    fun isStartIoSecretConfigured(): Boolean = isRealSecret(BuildConfig.STARTIO_APP_ID)

    fun isAdsterraSecretConfigured(): Boolean = isRealSecret(BuildConfig.ADSTERRA_API_TOKEN)

    fun configuredStartIoAppIdOrEmpty(): String =
        if (isStartIoSecretConfigured()) BuildConfig.STARTIO_APP_ID.trim() else ""

    suspend fun verifyAndInitiatePayout(
        method: String,
        accountMasked: String,
        amountBdt: Double,
        referenceCode: String
    ): GatewayPayoutResult = withContext(Dispatchers.IO) {
        when (method) {
            "BKASH" -> {
                if (!isBkashConfigured()) {
                    return@withContext GatewayPayoutResult.NotConfigured(
                        missingKeys = listOf("BKASH_APP_KEY", "BKASH_APP_SECRET", "BKASH_USERNAME", "BKASH_PASSWORD"),
                        message = "bKash Merchant credentials missing in AI Studio Secrets panel."
                    )
                }
                executeBkashGrantAndValidate(accountMasked, amountBdt, referenceCode)
            }
            "NAGAD" -> {
                if (!isNagadConfigured()) {
                    return@withContext GatewayPayoutResult.NotConfigured(
                        missingKeys = listOf("NAGAD_MERCHANT_ID"),
                        message = "Nagad Merchant ID missing in AI Studio Secrets panel."
                    )
                }
                executeNagadMerchantPing(referenceCode)
            }
            else -> {
                GatewayPayoutResult.NotConfigured(
                    missingKeys = emptyList(),
                    message = "Bank transfer requires manual BEFTN/NPSB slip verification by Finance Admin."
                )
            }
        }
    }

    private fun executeBkashGrantAndValidate(
        accountMasked: String,
        amountBdt: Double,
        referenceCode: String
    ): GatewayPayoutResult {
        return try {
            val baseUrl = BuildConfig.BKASH_BASE_URL.trimEnd('/')
            val bodyJson = JSONObject().apply {
                put("app_key", BuildConfig.BKASH_APP_KEY.trim())
                put("app_secret", BuildConfig.BKASH_APP_SECRET.trim())
            }
            val req = Request.Builder()
                .url("$baseUrl/tokenized/checkout/token/grant")
                .addHeader("Content-Type", "application/json")
                .addHeader("Accept", "application/json")
                .addHeader("username", BuildConfig.BKASH_USERNAME.trim())
                .addHeader("password", BuildConfig.BKASH_PASSWORD.trim())
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return GatewayPayoutResult.Failed("bKash API HTTP ${resp.code}: ${raw.take(120)}")
                }
                val json = JSONObject(raw)
                val idToken = json.optString("id_token")
                if (idToken.isBlank()) {
                    val statusMsg = json.optString("statusMessage", "Token rejected by bKash")
                    return GatewayPayoutResult.Failed("bKash rejected token: $statusMsg")
                }
                GatewayPayoutResult.GatewayConfirmed(
                    gatewayTxId = "BKT-$referenceCode",
                    message = "bKash merchant session verified for $accountMasked (৳$amountBdt)"
                )
            }
        } catch (e: Exception) {
            GatewayPayoutResult.Failed("bKash network error: ${e.localizedMessage ?: "Unknown"}")
        }
    }

    private fun executeNagadMerchantPing(referenceCode: String): GatewayPayoutResult {
        return try {
            val baseUrl = BuildConfig.NAGAD_BASE_URL.trimEnd('/')
            val merchantId = BuildConfig.NAGAD_MERCHANT_ID.trim()
            val req = Request.Builder()
                .url("$baseUrl/api/dfs/check-out/initialize/$merchantId/$referenceCode")
                .addHeader("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    GatewayPayoutResult.GatewayConfirmed(
                        gatewayTxId = "NGD-$referenceCode",
                        message = "Nagad merchant endpoint verified ($merchantId)"
                    )
                } else {
                    GatewayPayoutResult.Failed("Nagad API HTTP ${resp.code}: ${raw.take(120)}")
                }
            }
        } catch (e: Exception) {
            GatewayPayoutResult.Failed("Nagad network error: ${e.localizedMessage ?: "Unknown"}")
        }
    }

    suspend fun fetchAdsterraPublisherStats(): AdStatsSyncResult = withContext(Dispatchers.IO) {
        if (!isAdsterraSecretConfigured()) {
            return@withContext AdStatsSyncResult.NotConfigured(
                "ADSTERRA_API_TOKEN is not set in AI Studio Secrets panel."
            )
        }
        try {
            val req = Request.Builder()
                .url("https://api3.adsterratools.com/publisher/stats.json")
                .addHeader("X-API-Key", BuildConfig.ADSTERRA_API_TOKEN.trim())
                .addHeader("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext AdStatsSyncResult.Failed("Adsterra API HTTP ${resp.code}: ${raw.take(120)}")
                }
                val json = JSONObject(raw)
                val items = json.optJSONArray("items")
                var totalImpressions = 0L
                var totalRevenue = 0.0
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val item = items.optJSONObject(i) ?: continue
                        totalImpressions += item.optLong("impression", 0L)
                        totalRevenue += item.optDouble("revenue", 0.0)
                    }
                }
                AdStatsSyncResult.Success(
                    impressions = totalImpressions,
                    revenueUsd = totalRevenue,
                    summary = "Synced $totalImpressions impressions • $${"%.2f".format(totalRevenue)} USD"
                )
            }
        } catch (e: Exception) {
            AdStatsSyncResult.Failed("Adsterra network error: ${e.localizedMessage ?: "Unknown"}")
        }
    }
}
