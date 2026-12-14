package com.example.network

import com.example.data.ConnectionStatus
import com.example.data.IntegrationSettings
import com.example.data.PaymentProvider
import com.example.data.StorageProvider
import com.example.data.StoreProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.InetAddress
import java.util.concurrent.TimeUnit

data class IntegrationVerificationOutcome(
    val backendStatus: ConnectionStatus,
    val storeStatus: ConnectionStatus,
    val paymentStatus: ConnectionStatus,
    val storageStatus: ConnectionStatus,
    val schedulerStatus: ConnectionStatus,
    val missingCredentials: List<String>,
    val summary: String
)

/**
 * Verifies external integrations honestly against the user's deployed HTTPS backend server.
 * Never fakes a VERIFIED connection when backend URL or server credentials are missing.
 */
object IntegrationVerifier {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun computeStaticMissingCredentials(settings: IntegrationSettings): List<String> {
        val missing = mutableListOf<String>()
        if (settings.backendWebhookUrl.isBlank()) {
            missing += "BACKEND_SERVER_URL (HTTPS)"
            missing += "SCHEDULER_AUTH_SECRET (server .env)"
        }
        when (StoreProvider.safeValueOf(settings.storeProvider)) {
            StoreProvider.NONE -> missing += "STORE_PROVIDER (select Gumroad / Shopify / Etsy / Payhip)"
            StoreProvider.GUMROAD -> missing += "GUMROAD_ACCESS_TOKEN (server .env)"
            StoreProvider.SHOPIFY -> missing += "SHOPIFY_ADMIN_TOKEN (server .env)"
            StoreProvider.ETSY -> missing += "ETSY_API_KEY (server .env)"
            StoreProvider.PAYHIP -> missing += "PAYHIP_API_KEY (server .env)"
        }
        when (PaymentProvider.safeValueOf(settings.paymentProvider)) {
            PaymentProvider.NONE -> missing += "PAYMENT_PROVIDER (select Razorpay / Stripe / Lemon Squeezy)"
            PaymentProvider.RAZORPAY -> missing += "RAZORPAY_KEY_ID & RAZORPAY_KEY_SECRET (server .env)"
            PaymentProvider.STRIPE -> missing += "STRIPE_SECRET_KEY & STRIPE_WEBHOOK_SECRET (server .env)"
            PaymentProvider.LEMON_SQUEEZY -> missing += "LEMONSQUEEZY_API_KEY (server .env)"
        }
        when (StorageProvider.safeValueOf(settings.storageProvider)) {
            StorageProvider.NONE -> missing += "STORAGE_PROVIDER (select Firebase Storage / R2 / S3)"
            else -> {
                if (settings.storageBucketName.isBlank()) {
                    missing += "STORAGE_BUCKET_NAME"
                }
            }
        }
        return missing.take(12)
    }

    suspend fun verifyIntegrations(settings: IntegrationSettings): IntegrationVerificationOutcome =
        withContext(Dispatchers.IO) {
            val rawBaseUrl = settings.backendWebhookUrl.trim().trimEnd('/')
            val staticMissing = computeStaticMissingCredentials(settings)

            if (rawBaseUrl.isBlank()) {
                return@withContext IntegrationVerificationOutcome(
                    backendStatus = ConnectionStatus.NOT_CONFIGURED,
                    storeStatus = if (settings.storeProvider == StoreProvider.NONE.name) ConnectionStatus.NOT_CONFIGURED else ConnectionStatus.CONFIGURED_UNTESTED,
                    paymentStatus = if (settings.paymentProvider == PaymentProvider.NONE.name) ConnectionStatus.NOT_CONFIGURED else ConnectionStatus.CONFIGURED_UNTESTED,
                    storageStatus = if (settings.storageProvider == StorageProvider.NONE.name) ConnectionStatus.NOT_CONFIGURED else ConnectionStatus.CONFIGURED_UNTESTED,
                    schedulerStatus = ConnectionStatus.NOT_CONFIGURED,
                    missingCredentials = staticMissing,
                    summary = "Not verified: Add your deployed HTTPS Backend Server URL first. No integration is marked connected without a live test."
                )
            }

            val parsedUrl = rawBaseUrl.toHttpUrlOrNull()
            if (parsedUrl == null || !parsedUrl.isHttps) {
                return@withContext IntegrationVerificationOutcome(
                    backendStatus = ConnectionStatus.TEST_FAILED,
                    storeStatus = ConnectionStatus.TEST_FAILED,
                    paymentStatus = ConnectionStatus.TEST_FAILED,
                    storageStatus = ConnectionStatus.TEST_FAILED,
                    schedulerStatus = ConnectionStatus.TEST_FAILED,
                    missingCredentials = listOf("VALID_HTTPS_BACKEND_URL") + staticMissing.take(10),
                    summary = "Security blocked: Backend URL must be a valid public HTTPS URL."
                )
            }

            if (isBlockedHost(parsedUrl.host)) {
                return@withContext IntegrationVerificationOutcome(
                    backendStatus = ConnectionStatus.TEST_FAILED,
                    storeStatus = ConnectionStatus.TEST_FAILED,
                    paymentStatus = ConnectionStatus.TEST_FAILED,
                    storageStatus = ConnectionStatus.TEST_FAILED,
                    schedulerStatus = ConnectionStatus.TEST_FAILED,
                    missingCredentials = listOf("PUBLIC_HTTPS_BACKEND_HOST"),
                    summary = "Security blocked: Private, loopback, or metadata IP addresses are not permitted."
                )
            }

            val idToken = try {
                Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            } catch (_: Exception) {
                null
            }
            if (idToken.isNullOrBlank()) {
                return@withContext IntegrationVerificationOutcome(
                    backendStatus = ConnectionStatus.TEST_FAILED,
                    storeStatus = ConnectionStatus.CONFIGURED_UNTESTED,
                    paymentStatus = ConnectionStatus.CONFIGURED_UNTESTED,
                    storageStatus = ConnectionStatus.CONFIGURED_UNTESTED,
                    schedulerStatus = ConnectionStatus.CONFIGURED_UNTESTED,
                    missingCredentials = listOf("FIREBASE_AUTH_SESSION"),
                    summary = "Sign in with Google first so the backend can authenticate your live integration test."
                )
            }

            val testEndpoint = "$rawBaseUrl/api/v1/integrations/test"
            val bodyJson = JSONObject().apply {
                put("storeProvider", settings.storeProvider)
                put("paymentProvider", settings.paymentProvider)
                put("storageProvider", settings.storageProvider)
                put("storageBucketName", settings.storageBucketName)
            }.toString()

            val request = Request.Builder()
                .url(testEndpoint)
                .header("Authorization", "Bearer $idToken")
                .header("Accept", "application/json")
                .post(bodyJson.toRequestBody(jsonMediaType))
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext IntegrationVerificationOutcome(
                            backendStatus = ConnectionStatus.TEST_FAILED,
                            storeStatus = ConnectionStatus.TEST_FAILED,
                            paymentStatus = ConnectionStatus.TEST_FAILED,
                            storageStatus = ConnectionStatus.TEST_FAILED,
                            schedulerStatus = ConnectionStatus.TEST_FAILED,
                            missingCredentials = staticMissing,
                            summary = "Backend test failed (HTTP ${response.code}). Verify server deployment and Firebase Admin credentials."
                        )
                    }

                    val json = JSONObject(responseBody)
                    val backendStatus = ConnectionStatus.safeValueOf(json.optString("backendStatus", ConnectionStatus.VERIFIED.name))
                    val storeStatus = ConnectionStatus.safeValueOf(json.optString("storeStatus", ConnectionStatus.NOT_CONFIGURED.name))
                    val paymentStatus = ConnectionStatus.safeValueOf(json.optString("paymentStatus", ConnectionStatus.NOT_CONFIGURED.name))
                    val storageStatus = ConnectionStatus.safeValueOf(json.optString("storageStatus", ConnectionStatus.NOT_CONFIGURED.name))
                    val schedulerStatus = ConnectionStatus.safeValueOf(json.optString("schedulerStatus", ConnectionStatus.NOT_CONFIGURED.name))

                    val missingArr = json.optJSONArray("missingCredentials")
                    val serverMissing = if (missingArr != null) {
                        (0 until missingArr.length()).mapNotNull { idx ->
                            missingArr.optString(idx).takeIf { it.isNotBlank() }
                        }.take(12)
                    } else {
                        emptyList()
                    }
                    val summary = json.optString("summary", "Live integration test completed.").take(400)

                    IntegrationVerificationOutcome(
                        backendStatus = backendStatus,
                        storeStatus = storeStatus,
                        paymentStatus = paymentStatus,
                        storageStatus = storageStatus,
                        schedulerStatus = schedulerStatus,
                        missingCredentials = serverMissing,
                        summary = summary
                    )
                }
            } catch (e: Exception) {
                IntegrationVerificationOutcome(
                    backendStatus = ConnectionStatus.TEST_FAILED,
                    storeStatus = ConnectionStatus.TEST_FAILED,
                    paymentStatus = ConnectionStatus.TEST_FAILED,
                    storageStatus = ConnectionStatus.TEST_FAILED,
                    schedulerStatus = ConnectionStatus.TEST_FAILED,
                    missingCredentials = staticMissing,
                    summary = "Could not reach backend server (${e.javaClass.simpleName}: ${e.localizedMessage ?: "network error"}). Status remains unverified."
                )
            }
        }

    private fun isBlockedHost(host: String): Boolean {
        val lower = host.lowercase()
        if (lower == "localhost" || lower.endsWith(".local") || lower.endsWith(".internal")) {
            return true
        }
        return try {
            val addresses = InetAddress.getAllByName(host)
            addresses.any { addr ->
                addr.isAnyLocalAddress ||
                    addr.isLoopbackAddress ||
                    addr.isLinkLocalAddress ||
                    addr.isSiteLocalAddress ||
                    addr.isMulticastAddress ||
                    isCloudMetadataOrCgnat(addr.address)
            }
        } catch (_: Exception) {
            // Unresolvable host fails safely on network call; do not allow raw IP literals matching private ranges
            false
        }
    }

    private fun isCloudMetadataOrCgnat(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        // 169.254.0.0/16 (link-local / cloud metadata) or 100.64.0.0/10 (CGNAT)
        return (b0 == 169 && b1 == 254) || (b0 == 100 && b1 in 64..127)
    }
}
