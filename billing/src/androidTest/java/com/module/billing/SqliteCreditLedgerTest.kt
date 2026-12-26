package com.module.billing

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SqliteCreditLedgerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    @Before fun clean() { context.deleteDatabase(SqliteCreditLedger.DATABASE) }
    @After fun cleanup() { context.deleteDatabase(SqliteCreditLedger.DATABASE) }
    private val pack = listOf(ProductSpec("pack", ProductKind.CONSUMABLE, 200))
    @Test fun journalAndBalanceSurviveRestartWithoutDuplicateGrant() {
        SqliteCreditLedger(context).use { ledger ->
            assertEquals(200L, ledger.grantOnce("receipt", pack, 1).added)
            ledger.markFulfilled("receipt")
        }
        SqliteCreditLedger(context).use { ledger ->
            assertEquals(0L, ledger.grantOnce("receipt", pack, 1).added)
            assertEquals(200L, ledger.state.value.balance)
            assertTrue(ledger.isFulfilled("receipt"))
        }
    }
    @Test fun spendIsIdempotentAndRejectsInsufficientBalance() {
        SqliteCreditLedger(context).use { ledger ->
            ledger.grantOnce("receipt", pack, 1)
            assertTrue(ledger.spend(150, "operation"))
            assertTrue(ledger.spend(150, "operation"))
            assertEquals(50L, ledger.state.value.balance)
            assertFalse(ledger.spend(100, "other-operation"))
            assertEquals(50L, ledger.state.value.balance)
        }
    }
    @Test fun overflowRollsBackReceiptAndBalanceTogether() {
        SqliteCreditLedger(context).use { ledger ->
            ledger.grantOnce("existing", listOf(ProductSpec("max", ProductKind.CONSUMABLE, Long.MAX_VALUE)), 1)
            try { ledger.grantOnce("overflow", pack, 1); fail() } catch (_: ArithmeticException) { }
            assertEquals(Long.MAX_VALUE, ledger.state.value.balance)
            assertEquals(0L, ledger.grantOnce("overflow", listOf(ProductSpec("zero", ProductKind.CONSUMABLE, 0)), 1).added)
        }
    }
}
