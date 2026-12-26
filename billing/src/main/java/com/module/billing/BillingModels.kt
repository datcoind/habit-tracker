package com.module.billing

enum class ProductKind { CONSUMABLE, NON_CONSUMABLE, SUBSCRIPTION }
data class ProductSpec(val id: String, val kind: ProductKind, val credits: Long = 0) {
    init {
        require(id.isNotBlank() && credits >= 0)
    }
}

data class BillingConfiguration(
    val packageName: String,
    val publicKey: String,
    val products: List<ProductSpec>
) {
    init {
        require(packageName.isNotBlank()); require(products.map { it.id }
            .distinct().size == products.size)
    }
}

enum class PurchaseStatus { PURCHASED, PENDING, UNSPECIFIED }
data class BillingPurchase(
    val token: String,
    val products: List<String>,
    val status: PurchaseStatus,
    val quantity: Int,
    val acknowledged: Boolean,
    val packageName: String,
    val signedData: String,
    val signature: String,
    val suspended: Boolean = false,
) {
    override fun toString() =
        "BillingPurchase(status=$status, products=$products, quantity=$quantity, token=<redacted>)"
}

enum class BillingError {
    NOT_CONFIGURED, DISCONNECTED, TIMEOUT, STORE_UNAVAILABLE, PRODUCT_UNAVAILABLE,
    OFFER_UNAVAILABLE, USER_CANCELLED, ALREADY_OWNED, PURCHASE_IN_PROGRESS,
    INVALID_RECEIPT, UNKNOWN_PRODUCT, STORAGE_FAILED, FULFILLMENT_FAILED, UNKNOWN,
}

class BillingException(val reason: BillingError, val responseCode: Int? = null) :
    Exception(reason.name)

data class CreditGrant(val added: Long, val balance: Long)
interface PurchaseLedger {
    /** Atomic insertion of receipt and credit balance; duplicate receipt must return added=0. */
    fun grantOnce(receiptId: String, products: List<ProductSpec>, quantity: Int): CreditGrant
    fun isFulfilled(receiptId: String): Boolean
    fun markFulfilled(receiptId: String)
}

interface PurchaseFulfillment {
    suspend fun consume(token: String)
    suspend fun acknowledge(token: String)
}

fun interface ReceiptVerifier {
    fun verify(purchase: BillingPurchase, publicKey: String): Boolean
}

sealed interface ProcessingResult {
    data object Pending : ProcessingResult
    data object Ignored : ProcessingResult
    data class Delivered(val products: List<String>, val grant: CreditGrant) : ProcessingResult
}

data class CreditState(
    val balance: Long = 0,
    val ownedProducts: Set<String> = emptySet(),
    val lastSyncedAt: Long = 0
)

data class PricePhase(
    val formattedPrice: String,
    val priceMicros: Long,
    val currencyCode: String,
    val billingPeriod: String,
    val cycles: Int,
    val recurrenceMode: Int
)

data class StoreOffer(
    val productId: String,
    val kind: ProductKind,
    val title: String,
    val offerToken: String?,
    val basePlanId: String? = null,
    val offerId: String? = null,
    val purchaseOptionId: String? = null,
    val tags: List<String> = emptyList(),
    val phases: List<PricePhase>,
) {
    val price get() = phases.firstOrNull()?.formattedPrice.orEmpty()
    override fun toString() =
        "StoreOffer(productId=$productId, basePlanId=$basePlanId, offerId=$offerId)"
}

data class BillingState(
    val connected: Boolean = false,
    val loading: Boolean = false,
    val purchasing: Boolean = false,
    val offers: List<StoreOffer> = emptyList(),
    val credits: CreditState = CreditState(),
    val pendingProducts: Set<String> = emptySet(),
    val error: BillingError? = null,
)

sealed interface BillingEvent {
    data class Delivered(val products: List<String>, val addedCredits: Long) : BillingEvent
    data class Pending(val products: List<String>) : BillingEvent
    data class Failed(val error: BillingError, val responseCode: Int? = null) : BillingEvent
    data object Restored : BillingEvent
}

/** Initial grant only: subscription renewals are not a complete transaction ledger in BillingClient. */
internal fun creditAmount(products: List<ProductSpec>, quantity: Int): Long {
    require(quantity > 0)
    return products.fold(0L) { total, p ->
        Math.addExact(
            total,
            Math.multiplyExact(p.credits, quantity.toLong())
        )
    }
}
