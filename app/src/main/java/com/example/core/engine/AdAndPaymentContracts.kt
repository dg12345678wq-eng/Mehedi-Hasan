package com.example.core.engine

/**
 * Modular Ad Network Adapter contract.
 * Strict policy rules:
 * - Never incentivize ad clicks or force interactions.
 * - Never fabricate SDK keys or simulate fake ad revenue.
 * - Obtain network approval before switching testMode -> false.
 */
enum class AdFormat {
    BANNER,
    INTERSTITIAL,
    REWARDED_VIDEO
}

data class AdPlacementRequest(
    val format: AdFormat,
    val placementId: String,
    val hasAdvertisingConsent: Boolean,
    val testMode: Boolean
)

sealed interface AdLoadResult {
    data class Ready(val networkId: String, val isTestFill: Boolean) : AdLoadResult
    data class Blocked(val reason: String) : AdLoadResult
}

interface AdNetworkAdapter {
    val networkId: String
    val displayName: String
    fun validateConfiguration(publisherAppId: String, consentGiven: Boolean): AdLoadResult
}

class StartIoAdAdapter : AdNetworkAdapter {
    override val networkId: String = "START_IO"
    override val displayName: String = "Start.io"

    override fun validateConfiguration(publisherAppId: String, consentGiven: Boolean): AdLoadResult {
        if (!consentGiven) return AdLoadResult.Blocked("User advertising consent not granted")
        if (publisherAppId.isBlank()) {
            return AdLoadResult.Blocked("Start.io App ID not configured in Admin")
        }
        return AdLoadResult.Ready(networkId, isTestFill = true)
    }
}

class AdsterraAdAdapter : AdNetworkAdapter {
    override val networkId: String = "ADSTERRA"
    override val displayName: String = "Adsterra"

    override fun validateConfiguration(publisherAppId: String, consentGiven: Boolean): AdLoadResult {
        if (!consentGiven) return AdLoadResult.Blocked("User advertising consent not granted")
        if (publisherAppId.isBlank()) {
            return AdLoadResult.Blocked("Adsterra Placement/Key not configured in Admin")
        }
        return AdLoadResult.Ready(networkId, isTestFill = true)
    }
}

class AdverticaAdAdapter : AdNetworkAdapter {
    override val networkId: String = "ADVERTICA"
    override val displayName: String = "Advertica (Pending SDK Docs Verification)"

    override fun validateConfiguration(publisherAppId: String, consentGiven: Boolean): AdLoadResult {
        if (!consentGiven) return AdLoadResult.Blocked("User advertising consent not granted")
        if (publisherAppId.isBlank()) {
            return AdLoadResult.Blocked("Verify official Advertica provider docs & credentials first")
        }
        return AdLoadResult.Ready(networkId, isTestFill = true)
    }
}

/**
 * Payment gateway contract for Bangladesh disbursement methods.
 * Never confirms payout without real merchant webhook/API confirmation.
 */
enum class BdPaymentMethod(val labelBn: String, val labelEn: String) {
    BKASH("বিকাশ (bKash)", "bKash"),
    NAGAD("নগদ (Nagad)", "Nagad"),
    BANK("ব্যাংক ট্রান্সফার", "Bank Transfer")
}

data class PaymentValidationResult(
    val valid: Boolean,
    val maskedAccount: String,
    val errorBn: String? = null,
    val errorEn: String? = null
)

object PaymentGatewayValidator {
    private val bdPhoneRegex = Regex("^01[3-9]\\d{8}$")

    fun validateAccount(method: BdPaymentMethod, rawInput: String): PaymentValidationResult {
        val cleaned = rawInput.trim().replace(" ", "").replace("-", "")
        return when (method) {
            BdPaymentMethod.BKASH, BdPaymentMethod.NAGAD -> {
                if (!bdPhoneRegex.matches(cleaned)) {
                    PaymentValidationResult(
                        valid = false,
                        maskedAccount = "",
                        errorBn = "সঠিক ১১ ডিজিটের বাংলাদেশি মোবাইল নম্বর দিন (যেমন: 017XXXXXXXX)",
                        errorEn = "Enter a valid 11-digit Bangladeshi mobile number (e.g. 017XXXXXXXX)"
                    )
                } else {
                    val masked = cleaned.take(3) + "****" + cleaned.takeLast(4)
                    PaymentValidationResult(valid = true, maskedAccount = masked)
                }
            }
            BdPaymentMethod.BANK -> {
                if (cleaned.length < 8) {
                    PaymentValidationResult(
                        valid = false,
                        maskedAccount = "",
                        errorBn = "সঠিক ব্যাংক একাউন্ট নম্বর ও ব্যাংকের নাম লিখুন (কমপক্ষে ৮ অক্ষর)",
                        errorEn = "Enter a valid bank account number & bank name (min 8 chars)"
                    )
                } else {
                    val masked = "****" + cleaned.takeLast(4)
                    PaymentValidationResult(valid = true, maskedAccount = masked)
                }
            }
        }
    }
}

/**
 * Contract for bridging native Unity 3D / WebGL external game modules when attached.
 */
interface ExternalGameEngineBridge {
    val engineName: String
    val supportsNative3D: Boolean
    fun launchContractInfo(): String
}

object UnityEngineBridgeContract : ExternalGameEngineBridge {
    override val engineName: String = "Unity 3D (IL2CPP / UaaL Bridge)"
    override val supportsNative3D: Boolean = true
    override fun launchContractInfo(): String =
        "On-device 60fps 3D-perspective Compose engine active; Unity as a Library (UaaL) bridge ready."
}
