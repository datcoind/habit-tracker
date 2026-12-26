# Offline Google Play Billing

Reusable Android library (`com.module.billing`) built on Google Play Billing 9.1.0. Kotlin, minSdk24, compileSdk37, Java17. No Firebase or app-specific dependency inside the module.

## Supported

- Consumables (repeatable credit packs), non-consumables and subscriptions.
- Real ProductDetails, localized prices, currencies, subscription pricing phases, base plans/offer IDs/tags and one-time purchase options.
- Explicit offer selection; no fallback to a different plan/price when an offer disappears.
- Upgrade/downgrade using Billing9 product replacement parameters.
- Pending/prepaid purchase support; no entitlement or credits while PENDING or suspended.
- Single client and serialized connection/refresh/receipt processing; purchase guard set before connection suspends.
- Owned purchase refresh and Restore; cached ownership is only replaced after complete successful queries and verification.
- RSA Play signature checking on-device with the app's public licensing key.
- Atomic SQLite receipt/credit journal, token hashes, quantity/overflow checks and retryable fulfillment.
- Durable idempotent credit debit using a caller-provided operation ID.
- StateFlow for UI and SharedFlow for transient events. Never use event delivery as the credit ledger.
- Google Play subscription management and refund-help links with browser fallback.

## Create one instance

```kotlin
val billing = GooglePlayBilling(applicationContext, configuration = {
    BillingConfiguration(
        packageName = applicationContext.packageName,
        publicKey = "YOUR_PLAY_PUBLIC_LICENSING_KEY",
        products = listOf(
            ProductSpec("YOUR_CREDIT_PRODUCT_ID", ProductKind.CONSUMABLE, credits = 200),
            ProductSpec("YOUR_SUBSCRIPTION_PRODUCT_ID", ProductKind.SUBSCRIPTION),
            ProductSpec("YOUR_PERMANENT_UNLOCK_ID", ProductKind.NON_CONSUMABLE),
        ),
    )
})
```

Use a singleton scoped to the app process, never one per paywall. No Activity is stored. Call `refreshAsync()` when the app/paywall resumes, or `restoreAsync()` for explicit Restore. A failed connection remains retryable; the next operation connects again. Automatic service reconnection is enabled. Product/ownership calls have15s timeouts, and a purchase sheet is never automatically reopened. Keep sold product IDs configured so unfinished deliveries can be restored.

```kotlin
// Choose exact identifiers from state.offers (null offerId means the regular base plan).
val offer = billing.state.value.offers.first {
    it.productId == productId && it.basePlanId == basePlanId && it.offerId == offerId
}
// Main thread coroutine:
billing.buy(activity, offer)
// Optional obfuscatedAccountId/obfuscatedProfileId must be hashes/non-PII, <=64 characters.

billing.changeSubscription(activity, newOffer, oldProductId,
    BillingFlowParams.ProductDetailsParams.SubscriptionProductReplacementParams.ReplacementMode.DEFERRED)

val accepted = billing.spendCredits(amount = 20, operationId = "stable-edit-operation-id")
// Retry with the SAME operationId+amount if a debit request's result is uncertain.
// The caller determines pricing and when a service/edit operation deserves a debit.

PlayBillingLinks.manageSubscription(activity, subscriptionProductId)
PlayBillingLinks.requestRefund(activity)
```

`ownedProducts` only contains non-consumables/subscriptions. Buying a credit pack must not make the user Premium. `lastSyncedAt` indicates the last successful ownership query; it is not a verified subscription expiry date. Use Play-reported ownership rather than `isAutoRenewing`: cancelling renewal does not necessarily end current paid access.

## Fulfillment ordering

1. Require PURCHASED, expected package, valid local signature and known product IDs.
2. Atomically insert token hash and credit delta; a repeated token adds zero.
3. Consume consumables or acknowledge non-consumables/subscriptions.
4. Mark fulfillment complete. An unfinished transaction is retried on the next query/callback without adding credits again.

No raw purchase tokens, signatures, keys or signed payloads are logged. Do not log StoreOffer/BillingPurchase internals yourself. SqliteCreditLedger uses private app storage, not a cryptographic server ledger. The host app must exclude the ledger database and its sidecars from cloud backup/device transfer (already done in this project).

## Offline limits — deliberate

- Google Play itself still needs connectivity for product fetching, purchases and ownership refresh. Offline means no developer verification server.
- Local RSA signature verification reduces forged-receipt mistakes; it does not stop a modified/rooted client, replay after data reset or cloned device data.
- Consumed purchases disappear from active-owned queries. Uninstall, Clear data or moving devices can permanently lose remaining credits and processed-token history. Restore does not recreate a consumed credit wallet.
- There is no reliable client-only refund feed for consumed credits. This module does not automatically claw back refunded credits. Refund requests are submitted/decided by Google or the developer through Play Console; opening a link is not a refund.
- Cached subscription ownership cannot reliably determine expiry/refund while completely disconnected. Refresh when online; no offline timer is presented as authoritative expiry.
- `ProductSpec.credits` on a subscription is a ONE-TIME initial token bonus, not a recurring allowance. Restores do not add it again on the same local journal. Renewals often retain the token and missed renewal history is unavailable offline; do not promise credits every billing cycle without adding a backend/authoritative renewal ledger. Reinstallation can also regrant an initial bonus for an active subscription because the old journal was deleted.
- Trials/developer-determined offer eligibility and the correct disclosure text remain the host app's responsibility. Normal Play-eligible offers are taken from ProductDetails. Rental access expiry, alternative billing and subscription add-on business rules are outside this app's purchase model.

## Validation

Pure JVM tests: pending, duplicate callback, failed consume/retry, invalid signatures/packages, unknown products, quantity/overflow, already-acknowledged subscriptions, non-consumables, suspended purchases, cancellation and RSA signature tampering. Android instrumentation tests cover actual SQLite restart/idempotent spend/rollback and require a device/emulator.

Before release, use Play internal testing plus license testers to test purchase, cancellation, pending approval, app kill before/after delivery, restore, upgrade/downgrade, refund and expiry. Native Billing/SQLite/UI device tests cannot be replaced by JVM checks or compile-only binding stubs.
