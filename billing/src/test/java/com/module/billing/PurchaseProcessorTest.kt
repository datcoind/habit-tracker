package com.module.billing

import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Test

class PurchaseProcessorTest {
    private val product = ProductSpec("credits_200", ProductKind.CONSUMABLE, 200)
    private val config = BillingConfiguration("test.app", "public-key", listOf(product))
    private fun purchase(state: PurchaseStatus = PurchaseStatus.PURCHASED, quantity: Int = 1) =
        BillingPurchase("token", listOf(product.id), state, quantity, false, "test.app", "signed-json", "signature")
    private class Ledger : PurchaseLedger {
        var balance = 0L
        val receipts = mutableSetOf<String>()
        var grants = 0
        val fulfilled = mutableSetOf<String>()
        override fun grantOnce(receiptId: String, products: List<ProductSpec>, quantity: Int): CreditGrant {
            if (!receipts.add(receiptId)) return CreditGrant(0, balance)
            val amount = creditAmount(products, quantity)
            balance = Math.addExact(balance, amount)
            grants++
            return CreditGrant(amount, balance)
        }
        override fun isFulfilled(receiptId: String) = receiptId in fulfilled
        override fun markFulfilled(receiptId: String) { fulfilled += receiptId }
    }
    private class Fulfillment : PurchaseFulfillment {
        var consumes = 0
        var acknowledgements = 0
        var fail = false
        override suspend fun consume(token: String) { consumes++; if (fail) throw BillingException(BillingError.FULFILLMENT_FAILED) }
        override suspend fun acknowledge(token: String) { acknowledgements++ }
    }
    @Test fun concurrentCallbacksGrantAndConsumeOnlyOnce() = runTest {
        val ledger = Ledger()
        var consumes = 0
        val fulfillment = object : PurchaseFulfillment {
            override suspend fun consume(token: String) { consumes++; kotlinx.coroutines.delay(100) }
            override suspend fun acknowledge(token: String) { }
        }
        val processor = PurchaseProcessor(ledger, fulfillment, { _, _ -> true })
        kotlinx.coroutines.coroutineScope {
            repeat(10) { launch { processor.process(purchase(), config) } }
        }
        assertEquals(200L, ledger.balance)
        assertEquals(1, consumes)
    }
    @Test fun storageFailureDoesNotConsumeUnrecordedPurchase() = runTest {
        val play = Fulfillment()
        val broken = object : PurchaseLedger {
            override fun grantOnce(receiptId: String, products: List<ProductSpec>, quantity: Int): CreditGrant = throw IllegalStateException("storage failed")
            override fun isFulfilled(receiptId: String) = false
            override fun markFulfilled(receiptId: String) { }
        }
        try { PurchaseProcessor(broken, play, { _, _ -> true }).process(purchase(), config); fail() }
        catch (_: IllegalStateException) { }
        assertEquals(0, play.consumes)
    }
    @Test fun verifiesRealRsaSignatureAndRejectsAlteredPayload() {
        val pair = java.security.KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val data = "signed purchase bytes"
        val signature = java.security.Signature.getInstance("SHA1withRSA").run {
            initSign(pair.private); update(data.toByteArray()); sign()
        }
        val publicKey = java.util.Base64.getEncoder().encodeToString(pair.public.encoded)
        val receipt = purchase().copy(signedData = data, signature = java.util.Base64.getEncoder().encodeToString(signature))
        val verifier = PlaySignatureVerifier { java.util.Base64.getDecoder().decode(it) }
        assertTrue(verifier.verify(receipt, publicKey))
        assertFalse(verifier.verify(receipt.copy(signedData = "tampered"), publicKey))
        assertFalse(verifier.verify(receipt, "not a public key"))
    }
    @Test fun nonConsumableAcknowledgesOnceAndNeverConsumes() = runTest {
        val item = product.copy(kind = ProductKind.NON_CONSUMABLE, credits = 0)
        val ledger = Ledger(); val play = Fulfillment()
        val processor = PurchaseProcessor(ledger, play, { _, _ -> true })
        processor.process(purchase(), config.copy(products = listOf(item)))
        processor.process(purchase(), config.copy(products = listOf(item)))
        assertEquals(1, play.acknowledgements); assertEquals(0, play.consumes)
    }
    @Test fun suspendedSubscriptionDoesNotGrant() = runTest {
        val ledger = Ledger(); val play = Fulfillment()
        val result = PurchaseProcessor(ledger, play, { _, _ -> true }).process(purchase().copy(suspended = true), config)
        assertTrue(result is ProcessingResult.Ignored); assertEquals(0L, ledger.balance)
    }
    @Test fun cancellationPropagatesAndRetryCannotDuplicateCommittedCredits() = runTest {
        val ledger = Ledger()
        val cancelled = object : PurchaseFulfillment {
            override suspend fun consume(token: String): Unit = throw kotlinx.coroutines.CancellationException()
            override suspend fun acknowledge(token: String) { }
        }
        try { PurchaseProcessor(ledger, cancelled, { _, _ -> true }).process(purchase(), config); fail() }
        catch (_: kotlinx.coroutines.CancellationException) { }
        assertEquals(200L, ledger.balance)
        PurchaseProcessor(ledger, Fulfillment(), { _, _ -> true }).process(purchase(), config)
        assertEquals(200L, ledger.balance)
    }
    @Test fun pendingNeverGrantsOrConsumes() = runTest {
        val ledger = Ledger(); val play = Fulfillment()
        val result = PurchaseProcessor(ledger, play, { _, _ -> true }).process(purchase(PurchaseStatus.PENDING), config)
        assertTrue(result is ProcessingResult.Pending)
        assertEquals(0L, ledger.balance); assertEquals(0, play.consumes)
    }
    @Test fun duplicateCallbacksGrantOnceButRetryConsumption() = runTest {
        val ledger = Ledger(); val play = Fulfillment(); val engine = PurchaseProcessor(ledger, play, { _, _ -> true })
        assertEquals(200L, (engine.process(purchase(), config) as ProcessingResult.Delivered).grant.added)
        assertEquals(0L, (engine.process(purchase(), config) as ProcessingResult.Delivered).grant.added)
        assertEquals(200L, ledger.balance); assertEquals(1, play.consumes)
    }
    @Test fun failedConsumptionRetainsCreditsAndDoesNotGrantAgainOnRetry() = runTest {
        val ledger = Ledger(); val play = Fulfillment().apply { fail = true }
        val engine = PurchaseProcessor(ledger, play, { _, _ -> true })
        try { engine.process(purchase(), config); fail() } catch (_: BillingException) { }
        assertEquals(200L, ledger.balance)
        play.fail = false; engine.process(purchase(), config)
        assertEquals(200L, ledger.balance); assertEquals(1, ledger.grants)
    }
    @Test fun invalidSignatureOrPackageNeverGrants() = runTest {
        val ledger = Ledger(); val play = Fulfillment()
        try { PurchaseProcessor(ledger, play, { _, _ -> false }).process(purchase(), config); fail() } catch (_: BillingException) { }
        try { PurchaseProcessor(ledger, play, { _, _ -> true }).process(purchase().copy(packageName = "other.app"), config); fail() } catch (_: BillingException) { }
        assertEquals(0L, ledger.balance); assertEquals(0, play.consumes)
    }
    @Test fun unknownProductNeverConsumes() = runTest {
        val ledger = Ledger(); val play = Fulfillment()
        try { PurchaseProcessor(ledger, play, { _, _ -> true }).process(purchase().copy(products = listOf("unknown")), config); fail() } catch (_: BillingException) { }
        assertEquals(0L, ledger.balance); assertEquals(0, play.consumes)
    }
    @Test fun quantityIsAppliedAndInvalidQuantityRejected() = runTest {
        assertEquals(600L, creditAmount(listOf(product), 3))
        try { creditAmount(listOf(product), 0); fail() } catch (_: IllegalArgumentException) { }
        try { creditAmount(listOf(product.copy(credits = Long.MAX_VALUE)), 2); fail() } catch (_: ArithmeticException) { }
    }
    @Test fun acknowledgedSubscriptionDoesNotGetAcknowledgedAgain() = runTest {
        val sub = ProductSpec(product.id, ProductKind.SUBSCRIPTION, 20)
        val ledger = Ledger(); val play = Fulfillment()
        PurchaseProcessor(ledger, play, { _, _ -> true }).process(purchase().copy(acknowledged = true), config.copy(products = listOf(sub)))
        assertEquals(20L, ledger.balance); assertEquals(0, play.acknowledgements); assertEquals(0, play.consumes)
    }
}
