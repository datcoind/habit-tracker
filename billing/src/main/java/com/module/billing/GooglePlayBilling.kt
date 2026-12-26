package com.module.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryProductDetailsResult
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.milliseconds

/** Keep ONE instance per process. No Activity is retained by this class. */
class GooglePlayBilling(
    context: Context,
    private val configuration: () -> BillingConfiguration,
    val ledger: SqliteCreditLedger = SqliteCreditLedger(context),
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connecting = Mutex()
    private val refreshing = Mutex()
    private val mutableState = MutableStateFlow(BillingState(credits = ledger.state.value))
    val state = mutableState.asStateFlow()
    private val mutableEvents = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 64)
    val events = mutableEvents.asSharedFlow()
    private val details = mutableMapOf<String, ProductDetails>()
    private val verifier = PlaySignatureVerifier()
    private val client = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases ->
            scope.launch {
                try {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        val config = configuration()
                        purchases.orEmpty().forEach { processSafely(it, config) }
                    } else {
                        fail(result.toException())
                        if (result.responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) refresh()
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    fail(error.asBillingException())
                } finally {
                    mutableState.update { it.copy(purchasing = false) }
                }
            }
        }
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().enablePrepaidPlans().build()
        )
        .enableAutoServiceReconnection()
        .build()
    private val processor = PurchaseProcessor(ledger, object : PurchaseFulfillment {
        override suspend fun consume(token: String) {
            val result = withTimeout(15_000L.milliseconds) {
                suspendCancellableCoroutine<BillingResult> { c ->
                    client.consumeAsync(
                        ConsumeParams.newBuilder().setPurchaseToken(token).build()
                    ) { result, _ ->
                        if (c.isActive) c.resume(result)
                    }
                }
            }
            if (result.responseCode != BillingClient.BillingResponseCode.OK) throw BillingException(
                BillingError.FULFILLMENT_FAILED,
                result.responseCode
            )
        }

        override suspend fun acknowledge(token: String) {
            val result = withTimeout(15_000L.milliseconds) {
                suspendCancellableCoroutine<BillingResult> { c ->
                    client.acknowledgePurchase(
                        AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
                    ) { result ->
                        if (c.isActive) c.resume(result)
                    }
                }
            }
            if (result.responseCode != BillingClient.BillingResponseCode.OK) throw BillingException(
                BillingError.FULFILLMENT_FAILED,
                result.responseCode
            )
        }
    }, verifier)

    init {
        scope.launch { ledger.state.collect { credits -> mutableState.update { it.copy(credits = credits) } } }
    }

    fun refreshAsync() {
        scope.launch { refresh() }
    }

    fun restoreAsync() {
        scope.launch { if (refresh()) mutableEvents.emit(BillingEvent.Restored) }
    }

    /** Refreshing queries are single-flight; never automatically reopens a purchase sheet. */
    suspend fun refresh(): Boolean = withContext(Dispatchers.Main.immediate) {
        if (!refreshing.tryLock()) return@withContext false
        mutableState.update { it.copy(loading = true, error = null) }
        try {
            val config = configuration()
            requireConfigured(config)
            connect()
            val freshDetails = mutableMapOf<String, ProductDetails>()
            var missing = false
            for (type in listOf(BillingClient.ProductType.INAPP, BillingClient.ProductType.SUBS)) {
                val specs = config.products.filter { it.playType() == type }
                if (specs.isEmpty()) continue
                val result = withTimeout(15_000L.milliseconds) {
                    suspendCancellableCoroutine<QueryProductDetailsResult> { c ->
                        client.queryProductDetailsAsync(
                            QueryProductDetailsParams.newBuilder().setProductList(specs.map {
                                QueryProductDetailsParams.Product.newBuilder().setProductId(it.id)
                                    .setProductType(type).build()
                            }).build()
                        ) { result, products ->
                            if (c.isActive) {
                                if (result.responseCode == BillingClient.BillingResponseCode.OK) c.resume(
                                    products
                                )
                                else c.resumeWithException(result.toException())
                            }
                        }
                    }
                }
                result.productDetailsList.forEach { freshDetails[it.productId] = it }
                missing = missing || result.unfetchedProductList.isNotEmpty()
            }
            details.clear(); details.putAll(freshDetails)
            val offers =
                config.products.flatMap { spec -> details[spec.id]?.toOffers(spec.kind).orEmpty() }
            mutableState.update {
                it.copy(
                    connected = true,
                    offers = offers,
                    error = if (missing) BillingError.PRODUCT_UNAVAILABLE else null
                )
            }
            // Build the entire ownership snapshot before changing cached entitlements.
            val owned = mutableListOf<Purchase>()
            for (type in listOf(BillingClient.ProductType.INAPP, BillingClient.ProductType.SUBS)) {
                if (config.products.none { it.playType() == type }) continue
                owned += queryOwned(type)
            }
            var allVerified = true
            val validOwned = mutableSetOf<String>()
            val pending = mutableSetOf<String>()
            owned.forEach { purchase ->
                val receipt = purchase.toReceipt()
                if (receipt.status == PurchaseStatus.PENDING) pending += receipt.products
                val verified = receipt.status == PurchaseStatus.PURCHASED && !receipt.suspended &&
                        receipt.packageName == config.packageName && verifier.verify(
                    receipt,
                    config.publicKey
                )
                if (receipt.status == PurchaseStatus.PURCHASED && !receipt.suspended && !verified) allVerified =
                    false
                if (verified) validOwned += receipt.products
                processSafely(purchase, config)
            }
            if (allVerified) withContext(Dispatchers.IO) {
                ledger.replaceOwned(config.products.filter { it.id in validOwned && it.kind != ProductKind.CONSUMABLE })
            }
            mutableState.update { it.copy(pendingProducts = pending) }
            allVerified && mutableState.value.error == null
        } catch (timeout: TimeoutCancellationException) {
            fail(BillingException(BillingError.TIMEOUT)); false
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            fail(error.asBillingException()); false
        } finally {
            mutableState.update { it.copy(loading = false, connected = client.isReady) }
            refreshing.unlock()
        }
    }

    /** offer must come from the current state.offers; there is NO silent fallback to another offer. */
    suspend fun buy(
        activity: Activity,
        offer: StoreOffer,
        change: SubscriptionChange? = null,
        personalized: Boolean = false,
        obfuscatedAccountId: String? = null,
        obfuscatedProfileId: String? = null
    ): Boolean =
        withContext(Dispatchers.Main.immediate) {
            if (mutableState.value.purchasing) {
                fail(BillingException(BillingError.PURCHASE_IN_PROGRESS)); return@withContext false
            }
            // Reserve before connection suspends, preventing a second purchase sheet on double tap.
            mutableState.update { it.copy(purchasing = true, error = null) }
            try {
                val config = configuration(); requireConfigured(config)
                if (offer !in state.value.offers) throw BillingException(BillingError.OFFER_UNAVAILABLE)
                connect()
                if (activity.isFinishing || activity.isDestroyed) throw BillingException(
                    BillingError.STORE_UNAVAILABLE
                )
                val product = details[offer.productId]
                    ?: throw BillingException(BillingError.PRODUCT_UNAVAILABLE)
                if (change != null && offer.kind != ProductKind.SUBSCRIPTION) throw BillingException(
                    BillingError.INVALID_RECEIPT
                )
                val param =
                    BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product)
                offer.offerToken?.let(param::setOfferToken)
                change?.let {
                    require(it.oldProductId.isNotBlank())
                    param.setSubscriptionProductReplacementParams(
                        BillingFlowParams.ProductDetailsParams.SubscriptionProductReplacementParams.newBuilder()
                            .setOldProductId(it.oldProductId).setReplacementMode(it.replacementMode)
                            .build()
                    )
                }
                val params = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(listOf(param.build()))
                    .setIsOfferPersonalized(personalized)
                obfuscatedAccountId?.let {
                    require(it.length in 1..64); params.setObfuscatedAccountId(
                    it
                )
                }
                obfuscatedProfileId?.let {
                    require(it.length in 1..64); params.setObfuscatedProfileId(
                    it
                )
                }
                change?.let {
                    require(it.oldPurchaseToken.isNotBlank())
                    params.setSubscriptionUpdateParams(
                        BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                            .setOldPurchaseToken(it.oldPurchaseToken).build()
                    )
                }
                val result = client.launchBillingFlow(activity, params.build())
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    mutableState.update { it.copy(purchasing = false) }; throw result.toException()
                }
                true
            } catch (timeout: TimeoutCancellationException) {
                mutableState.update { it.copy(purchasing = false) }
                fail(BillingException(BillingError.TIMEOUT)); false
            } catch (cancelled: CancellationException) {
                mutableState.update { it.copy(purchasing = false) }
                throw cancelled
            } catch (error: Exception) {
                mutableState.update { it.copy(purchasing = false) }
                fail(error.asBillingException()); false
            }
        }

    /** Retrieves and verifies the previous owned token; no cached token or order ID guessing. */
    suspend fun changeSubscription(
        activity: Activity,
        newOffer: StoreOffer,
        oldProductId: String,
        replacementMode: Int
    ): Boolean =
        withContext(Dispatchers.Main.immediate) {
            try {
                if (newOffer.kind != ProductKind.SUBSCRIPTION) throw BillingException(BillingError.OFFER_UNAVAILABLE)
                connect()
                val config = configuration(); requireConfigured(config)
                val previous = queryOwned(BillingClient.ProductType.SUBS).firstOrNull {
                    oldProductId in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isSuspended &&
                            it.packageName == config.packageName && verifier.verify(
                        it.toReceipt(),
                        config.publicKey
                    )
                } ?: throw BillingException(BillingError.PRODUCT_UNAVAILABLE)
                buy(
                    activity,
                    newOffer,
                    SubscriptionChange(previous.purchaseToken, oldProductId, replacementMode)
                )
            } catch (timeout: TimeoutCancellationException) {
                fail(BillingException(BillingError.TIMEOUT)); false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                fail(error.asBillingException()); false
            }
        }

    suspend fun spendCredits(amount: Long, operationId: String): Boolean =
        withContext(Dispatchers.IO) { ledger.spend(amount, operationId) }

    fun subscriptionsSupported(): Boolean =
        client.isReady && client.isFeatureSupported(BillingClient.FeatureType.SUBSCRIPTIONS).responseCode == BillingClient.BillingResponseCode.OK

    /** For application shutdown/tests only; don't release when switching between paywalls. */
    fun close() {
        client.endConnection(); scope.cancel(); ledger.close()
    }

    private suspend fun connect() = connecting.withLock {
        if (client.isReady) return@withLock
        withTimeout(15_000L.milliseconds) {
            suspendCancellableCoroutine<Unit> { c ->
                client.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (!c.isActive) return
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) c.resume(
                            Unit
                        )
                        else c.resumeWithException(result.toException())
                    }

                    override fun onBillingServiceDisconnected() {
                        mutableState.update { it.copy(connected = false) }
                        if (c.isActive) c.resumeWithException(BillingException(BillingError.DISCONNECTED))
                    }
                })
            }
        }
    }

    private suspend fun queryOwned(type: String): List<Purchase> =
        withTimeout(15_000L.milliseconds) {
            suspendCancellableCoroutine { c ->
                client.queryPurchasesAsync(
                    QueryPurchasesParams.newBuilder().setProductType(type).build()
                ) { result, purchases ->
                    if (c.isActive) {
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) c.resume(
                            purchases
                        )
                        else c.resumeWithException(result.toException())
                    }
                }
            }
        }

    private suspend fun processSafely(purchase: Purchase, config: BillingConfiguration) {
        try {
            val receipt = purchase.toReceipt()
            // Signature check + SQLite transaction runs off main; native fulfillment returns through callbacks.
            when (val result = withContext(Dispatchers.IO) { processor.process(receipt, config) }) {
                ProcessingResult.Pending -> {
                    mutableState.update { it.copy(pendingProducts = it.pendingProducts + receipt.products) }
                    mutableEvents.emit(BillingEvent.Pending(receipt.products))
                }

                is ProcessingResult.Delivered -> {
                    mutableState.update { it.copy(pendingProducts = it.pendingProducts - receipt.products.toSet()) }
                    mutableEvents.emit(BillingEvent.Delivered(result.products, result.grant.added))
                }

                ProcessingResult.Ignored -> Unit
            }
        } catch (timeout: TimeoutCancellationException) {
            fail(BillingException(BillingError.TIMEOUT))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            fail(error.asBillingException())
        }
    }

    private fun requireConfigured(config: BillingConfiguration) {
        if (config.products.isEmpty() || config.publicKey.isBlank()) throw BillingException(
            BillingError.NOT_CONFIGURED
        )
    }

    private suspend fun fail(error: BillingException) {
        mutableState.update { it.copy(error = error.reason) }
        mutableEvents.emit(BillingEvent.Failed(error.reason, error.responseCode))
    }
}

data class SubscriptionChange(
    val oldPurchaseToken: String,
    val oldProductId: String,
    val replacementMode: Int
) {
    override fun toString() =
        "SubscriptionChange(token=<redacted>, replacementMode=$replacementMode)"
}

private fun Exception.asBillingException() = this as? BillingException ?: BillingException(
    if (this is android.database.SQLException || this is ArithmeticException) BillingError.STORAGE_FAILED else BillingError.UNKNOWN
)

private fun BillingResult.toException() = BillingException(
    when (responseCode) {
        BillingClient.BillingResponseCode.USER_CANCELED -> BillingError.USER_CANCELLED
        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> BillingError.ALREADY_OWNED
        BillingClient.BillingResponseCode.SERVICE_DISCONNECTED -> BillingError.DISCONNECTED
        BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> BillingError.PRODUCT_UNAVAILABLE
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE, BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingClient.BillingResponseCode.NETWORK_ERROR -> BillingError.STORE_UNAVAILABLE

        else -> BillingError.UNKNOWN
    }, responseCode
)

private fun ProductSpec.playType() =
    if (kind == ProductKind.SUBSCRIPTION) BillingClient.ProductType.SUBS else BillingClient.ProductType.INAPP

private fun Purchase.toReceipt() = BillingPurchase(
    purchaseToken, products, when (purchaseState) {
        Purchase.PurchaseState.PURCHASED -> PurchaseStatus.PURCHASED
        Purchase.PurchaseState.PENDING -> PurchaseStatus.PENDING
        else -> PurchaseStatus.UNSPECIFIED
    }, quantity, isAcknowledged, packageName, originalJson, signature, isSuspended
)

private fun ProductDetails.toOffers(kind: ProductKind): List<StoreOffer> =
    if (kind == ProductKind.SUBSCRIPTION) subscriptionOfferDetails.orEmpty().map { offer ->
        StoreOffer(
            productId,
            kind,
            title,
            offer.offerToken,
            offer.basePlanId,
            offer.offerId,
            tags = offer.offerTags.orEmpty(),
            phases = offer.pricingPhases.pricingPhaseList.map {
                PricePhase(
                    it.formattedPrice,
                    it.priceAmountMicros,
                    it.priceCurrencyCode,
                    it.billingPeriod,
                    it.billingCycleCount,
                    it.recurrenceMode
                )
            })
    } else oneTimePurchaseOfferDetailsList.orEmpty().map { offer ->
        StoreOffer(
            productId,
            kind,
            title,
            offer.offerToken,
            offerId = offer.offerId,
            purchaseOptionId = offer.purchaseOptionId,
            tags = offer.offerTags.orEmpty(),
            phases = listOf(
                PricePhase(
                    offer.formattedPrice,
                    offer.priceAmountMicros,
                    offer.priceCurrencyCode,
                    "",
                    1,
                    0
                )
            )
        )
    }
