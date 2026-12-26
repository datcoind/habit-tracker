package com.module.billing

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest

class PurchaseProcessor(
    private val ledger: PurchaseLedger,
    private val fulfillment: PurchaseFulfillment,
    private val verifier: ReceiptVerifier,
) {
    private val mutex = Mutex()
    suspend fun process(purchase: BillingPurchase, config: BillingConfiguration): ProcessingResult =
        mutex.withLock {
            if (purchase.status == PurchaseStatus.PENDING) return@withLock ProcessingResult.Pending
            if (purchase.status != PurchaseStatus.PURCHASED || purchase.suspended) return@withLock ProcessingResult.Ignored
            if (purchase.token.isBlank() || purchase.packageName != config.packageName ||
                !verifier.verify(purchase, config.publicKey)
            ) throw BillingException(BillingError.INVALID_RECEIPT)
            val known = config.products.associateBy { it.id }
            if (purchase.products.isEmpty() || purchase.products.distinct().size != purchase.products.size) throw BillingException(
                BillingError.INVALID_RECEIPT
            )
            val products = purchase.products.map {
                known[it] ?: throw BillingException(BillingError.UNKNOWN_PRODUCT)
            }
            if (products.map { it.kind }
                    .distinct().size != 1) throw BillingException(BillingError.INVALID_RECEIPT)
            val id = receiptId(purchase.token)
            val grant = ledger.grantOnce(id, products, purchase.quantity)
            if (ledger.isFulfilled(id)) return@withLock ProcessingResult.Delivered(
                purchase.products,
                grant
            )
            if (products.first().kind == ProductKind.CONSUMABLE) fulfillment.consume(purchase.token)
            else if (!purchase.acknowledged) fulfillment.acknowledge(purchase.token)
            ledger.markFulfilled(id)
            ProcessingResult.Delivered(purchase.products, grant)
        }
}

internal fun receiptId(token: String): String = MessageDigest.getInstance("SHA-256")
    .digest(token.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
