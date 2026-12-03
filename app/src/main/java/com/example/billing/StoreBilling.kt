package com.example.billing

import android.app.Activity
import android.content.Context
import android.os.Build
import com.example.calendar.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Supported distribution channels sharing the exact same applicationId.
 * Allows switching billing adapters across Google Play, Cafe Bazaar, and Myket
 * without changing core calendar features or hard-wiring Play Services.
 */
enum class StoreChannel(
    val installerPackage: String?,
    val labelFa: String,
    val labelAr: String,
    val labelEn: String
) {
    GOOGLE_PLAY("com.android.vending", "گوگل‌پلی", "جوجل بلاي", "Google Play"),
    CAFE_BAZAAR("com.farsitel.bazaar", "کافه‌بازار", "كافه بازار", "Cafe Bazaar"),
    MYKET("ir.mservices.market", "مایکت", "مايكت", "Myket"),
    DIRECT(null, "نصب مستقیم", "تثبيت مباشر", "Direct")
}

data class StoreProduct(
    val sku: String,
    val titleFa: String,
    val titleEn: String,
    val formattedPrice: String,
    val isOneTime: Boolean = true
)

sealed interface StorePurchaseState {
    data object Idle : StorePurchaseState
    data object Unavailable : StorePurchaseState
    data class Owned(val ownedSkus: Set<String>) : StorePurchaseState
    data class Failed(val reason: String) : StorePurchaseState
}

interface StoreBillingClient {
    val channel: StoreChannel
    val purchaseState: StateFlow<StorePurchaseState>
    val isBillingAvailable: Boolean

    fun connect()
    fun disconnect()
    fun queryProducts(): List<StoreProduct>
    fun launchPurchase(activity: Activity, sku: String): Boolean
    fun restorePurchases()
}

private class StandardStoreBillingAdapter(
    private val context: Context,
    override val channel: StoreChannel
) : StoreBillingClient {

    private val _purchaseState = MutableStateFlow<StorePurchaseState>(StorePurchaseState.Idle)
    override val purchaseState: StateFlow<StorePurchaseState> = _purchaseState.asStateFlow()

    override val isBillingAvailable: Boolean
        get() {
            val pkg = channel.installerPackage ?: return false
            return runCatching {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }

    override fun connect() {
        _purchaseState.value = if (isBillingAvailable) {
            StorePurchaseState.Idle
        } else {
            StorePurchaseState.Unavailable
        }
    }

    override fun disconnect() {
        _purchaseState.value = StorePurchaseState.Idle
    }

    override fun queryProducts(): List<StoreProduct> = emptyList()

    override fun launchPurchase(activity: Activity, sku: String): Boolean {
        if (!isBillingAvailable) {
            _purchaseState.value = StorePurchaseState.Unavailable
            return false
        }
        return false
    }

    override fun restorePurchases() {
        if (!isBillingAvailable) {
            _purchaseState.value = StorePurchaseState.Unavailable
        }
    }
}

object StoreBillingFactory {
    fun detectChannel(context: Context): StoreChannel {
        val installer = runCatching {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(context.packageName)
            }
        }.getOrNull()

        return when (installer) {
            StoreChannel.GOOGLE_PLAY.installerPackage -> StoreChannel.GOOGLE_PLAY
            StoreChannel.CAFE_BAZAAR.installerPackage -> StoreChannel.CAFE_BAZAAR
            StoreChannel.MYKET.installerPackage -> StoreChannel.MYKET
            else -> StoreChannel.DIRECT
        }
    }

    fun create(context: Context, overrideChannel: StoreChannel? = null): StoreBillingClient {
        val resolved = overrideChannel ?: detectChannel(context)
        return StandardStoreBillingAdapter(context.applicationContext, resolved)
    }

    fun channelDisplayName(channel: StoreChannel, language: AppLanguage): String = when (language) {
        AppLanguage.PERSIAN -> channel.labelFa
        AppLanguage.ARABIC -> channel.labelAr
        AppLanguage.ENGLISH -> channel.labelEn
    }
}
