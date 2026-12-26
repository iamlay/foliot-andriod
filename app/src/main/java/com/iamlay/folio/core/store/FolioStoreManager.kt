package com.iamlay.folio.core.store

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.iamlay.folio.BuildConfig
import com.iamlay.folio.core.localization.L10n
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.storage.FolioPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class ProFeatureTrigger(val rawValue: String) {
    GENERAL("general"),
    A4_IMPOSITION("a4Imposition"),
    CLOUD_SYNC("cloudSync"),
    POSTER_THEMES("posterThemes");

    val headline: String
        get() = when (this) {
            GENERAL -> L10n.tr("一次买断，永久珍藏")
            A4_IMPOSITION -> L10n.tr("解锁 A4 省纸多张拼版打印")
            CLOUD_SYNC -> L10n.tr("解锁云盘私有跨设备同步")
            POSTER_THEMES -> L10n.tr("解锁高级海报主题与票根长图")
        }

    val subtitle: String
        get() = when (this) {
            GENERAL -> L10n.tr("告别按月订阅，一次性解锁 Foliot 全部专业收藏与导出工具。")
            A4_IMPOSITION -> L10n.tr("单张 1:1 打印永久免费；升级 Pro 即可将多张火车票拼入单页 A4（每页最多 8 张）并批量导出。")
            CLOUD_SYNC -> L10n.tr("本地存储与 JSON 备份永久免费；升级 Pro 即可通过您个人的 Google 云端硬盘或系统云盘目录自动跨设备同步。")
            POSTER_THEMES -> L10n.tr("暗夜美术馆年度海报永久免费；升级 Pro 解锁复古手账纸、经典铁路蓝与票根收藏长图导出。")
        }
}

/**
 * Android Google Play Billing Library v7 implementation replacing Apple StoreKit 2.
 * Product ID: `com.iamlay.folio.pro.lifetime` (Non-Consumable one-time purchase).
 */
object FolioStoreManager : PurchasesUpdatedListener {
    const val PRO_LIFETIME_PRODUCT_ID = "com.iamlay.folio.pro.lifetime"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var billingClient: BillingClient? = null
    private var isConnected = false
    private var hasPlayPurchase = false

    var proProductDetails by mutableStateOf<ProductDetails?>(null)
        private set

    var isProUnlocked by mutableStateOf(false)
        private set

    var isLoadingProduct by mutableStateOf(false)
        private set

    var isPurchasing by mutableStateOf(false)
        private set

    var isRestoring by mutableStateOf(false)
        private set

    var statusMessage by mutableStateOf<String?>(null)
    var errorMessage by mutableStateOf<String?>(null)

    private var _debugProOverride by mutableStateOf(false)
    var debugProOverride: Boolean
        get() = BuildConfig.DEBUG && _debugProOverride
        set(value) {
            if (BuildConfig.DEBUG) {
                _debugProOverride = value
                recomputeEntitlement()
            }
        }

    val effectivePriceText: String
        get() = proProductDetails?.oneTimePurchaseOfferDetails?.formattedPrice ?: "¥18"

    fun init(context: Context) {
        isProUnlocked = FolioPreferences.isProCached
        val appContext = context.applicationContext
        val client = BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .build()
        billingClient = client
        connectIfNeeded()
    }

    fun connectIfNeeded(onReady: (() -> Unit)? = null) {
        val client = billingClient ?: return
        if (isConnected && client.isReady) {
            onReady?.invoke()
            return
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    isConnected = true
                    loadProducts()
                    refreshEntitlements()
                    onReady?.invoke()
                } else {
                    isConnected = false
                }
            }

            override fun onBillingServiceDisconnected() {
                isConnected = false
            }
        })
    }

    fun loadProducts() {
        val client = billingClient ?: return
        if (!client.isReady || isLoadingProduct) return
        isLoadingProduct = true

        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRO_LIFETIME_PRODUCT_ID)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        client.queryProductDetailsAsync(params) { result, detailsList ->
            scope.launch {
                isLoadingProduct = false
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    proProductDetails = detailsList.firstOrNull { it.productId == PRO_LIFETIME_PRODUCT_ID }
                }
            }
        }
    }

    fun refreshEntitlements(onFinished: (() -> Unit)? = null) {
        val client = billingClient
        if (client == null || !client.isReady) {
            recomputeEntitlement()
            onFinished?.invoke()
            return
        }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        client.queryPurchasesAsync(params) { result, purchases ->
            scope.launch {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    var unlocked = false
                    for (purchase in purchases) {
                        if (purchase.products.contains(PRO_LIFETIME_PRODUCT_ID) &&
                            purchase.purchaseState == Purchase.PurchaseState.PURCHASED
                        ) {
                            unlocked = true
                            acknowledgeIfNeeded(purchase)
                        }
                    }
                    hasPlayPurchase = unlocked
                    recomputeEntitlement()
                }
                onFinished?.invoke()
            }
        }
    }

    fun purchasePro(activity: Activity) {
        errorMessage = null
        statusMessage = null

        val client = billingClient
        if (client == null || !client.isReady) {
            connectIfNeeded {
                loadProducts()
            }
            errorMessage = L10n.tr("暂未获取到 Google Play 商品信息。请检查网络与 Play 商店服务，或在调试模式下开启模拟 Pro 测试。")
            return
        }

        val details = proProductDetails
        if (details == null) {
            loadProducts()
            errorMessage = L10n.tr("暂未获取到 Google Play 商品信息。请检查网络与 Play 商店服务，或在调试模式下开启模拟 Pro 测试。")
            return
        }

        isPurchasing = true
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        val launchResult = client.launchBillingFlow(activity, flowParams)
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            isPurchasing = false
            errorMessage = L10n.fmt("购买未能完成：%s", launchResult.debugMessage.ifEmpty { "Code ${launchResult.responseCode}" })
        }
    }

    fun restorePurchases() {
        errorMessage = null
        statusMessage = null
        isRestoring = true
        connectIfNeeded {
            refreshEntitlements {
                isRestoring = false
                if (isProUnlocked) {
                    statusMessage = L10n.tr("已恢复你的 Foliot Pro 永久权益。")
                    HapticManager.success()
                } else {
                    statusMessage = L10n.tr("当前 Google 账号下未找到历史购买记录。")
                }
            }
        }
        if (billingClient == null || !isConnected) {
            isRestoring = false
            statusMessage = L10n.tr("当前 Google 账号下未找到历史购买记录。")
        }
    }

    fun openPlayRedeemCode(context: Context) {
        errorMessage = null
        statusMessage = null
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/redeem")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            errorMessage = L10n.tr("未检测到 Google Play 商店，无法打开兑换页")
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        scope.launch {
            isPurchasing = false
            when (billingResult.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    val matched = purchases.orEmpty().firstOrNull {
                        it.products.contains(PRO_LIFETIME_PRODUCT_ID)
                    }
                    if (matched != null) {
                        when (matched.purchaseState) {
                            Purchase.PurchaseState.PURCHASED -> {
                                acknowledgeIfNeeded(matched)
                                hasPlayPurchase = true
                                recomputeEntitlement()
                                statusMessage = L10n.tr("已成功解锁 Foliot Pro，感谢支持！")
                                HapticManager.success()
                            }
                            Purchase.PurchaseState.PENDING -> {
                                statusMessage = L10n.tr("购买正在等待审批（例如家人共享请求），通过后将自动解锁。")
                            }
                            else -> Unit
                        }
                    }
                }
                BillingClient.BillingResponseCode.USER_CANCELED -> Unit
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                    refreshEntitlements()
                    statusMessage = L10n.tr("已恢复你的 Foliot Pro 永久权益。")
                    HapticManager.success()
                }
                else -> {
                    errorMessage = L10n.fmt(
                        "购买未能完成：%s",
                        billingResult.debugMessage.ifEmpty { "Code ${billingResult.responseCode}" }
                    )
                }
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val client = billingClient ?: return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        client.acknowledgePurchase(params) { _ -> }
    }

    private fun recomputeEntitlement() {
        val unlocked = hasPlayPurchase || debugProOverride
        isProUnlocked = unlocked
        FolioPreferences.isProCached = unlocked
    }
}
