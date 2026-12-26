package com.module.billing

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Atomic receipt+balance journal. Consumed credits cannot be reconstructed from Play after data loss. */
class SqliteCreditLedger(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE, null, 1), PurchaseLedger {
    private val mutableState = MutableStateFlow(CreditState())
    val state = mutableState.asStateFlow()

    init {
        reload()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE wallet (id INTEGER PRIMARY KEY CHECK(id=1), balance INTEGER NOT NULL CHECK(balance>=0), synced INTEGER NOT NULL)")
        db.execSQL("INSERT INTO wallet VALUES(1,0,0)")
        db.execSQL("CREATE TABLE receipts (id TEXT PRIMARY KEY, credits INTEGER NOT NULL, fulfilled INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE owned (product TEXT PRIMARY KEY, kind TEXT NOT NULL)")
        db.execSQL("CREATE TABLE spends (id TEXT PRIMARY KEY, amount INTEGER NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Unsupported billing database migration")
    }

    @Synchronized
    override fun grantOnce(
        receiptId: String,
        products: List<ProductSpec>,
        quantity: Int
    ): CreditGrant {
        val amount = creditAmount(products, quantity)
        var grant: CreditGrant? = null
        transaction { db ->
            val existing = db.rawQuery("SELECT id FROM receipts WHERE id=?", arrayOf(receiptId))
                .use { it.moveToFirst() }
            val current = balance(db)
            if (existing) {
                grant = CreditGrant(0, current); return@transaction
            }
            val updated = Math.addExact(current, amount)
            db.insertOrThrow(
                "receipts",
                null,
                ContentValues().apply {
                    put("id", receiptId); put(
                    "credits",
                    amount
                ); put("fulfilled", 0)
                })
            db.execSQL("UPDATE wallet SET balance=? WHERE id=1", arrayOf(updated))
            products.filter { it.kind != ProductKind.CONSUMABLE }.forEach { product ->
                db.insertWithOnConflict(
                    "owned",
                    null,
                    ContentValues().apply {
                        put("product", product.id); put(
                        "kind",
                        product.kind.name
                    )
                    },
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            grant = CreditGrant(amount, updated)
        }
        return checkNotNull(grant)
    }

    @Synchronized
    override fun isFulfilled(receiptId: String): Boolean = readableDatabase.rawQuery(
        "SELECT fulfilled FROM receipts WHERE id=?", arrayOf(receiptId)
    ).use { it.moveToFirst() && it.getInt(0) == 1 }

    @Synchronized
    override fun markFulfilled(receiptId: String) {
        writableDatabase.execSQL("UPDATE receipts SET fulfilled=1 WHERE id=?", arrayOf(receiptId))
    }

    /** Caller supplies a stable operation ID; retrying the same debit does not spend twice. */
    @Synchronized
    fun spend(amount: Long, operationId: String): Boolean {
        require(amount > 0 && operationId.isNotBlank())
        var accepted = false
        transaction { db ->
            val previous = db.rawQuery("SELECT amount FROM spends WHERE id=?", arrayOf(operationId))
                .use { if (it.moveToFirst()) it.getLong(0) else null }
            if (previous != null) {
                require(previous == amount); accepted = true; return@transaction
            }
            val current = balance(db)
            if (current < amount) return@transaction
            db.execSQL("UPDATE wallet SET balance=? WHERE id=1", arrayOf(current - amount))
            db.insertOrThrow(
                "spends",
                null,
                ContentValues().apply { put("id", operationId); put("amount", amount) })
            accepted = true
        }
        return accepted
    }

    /** Only invoke with a complete, successfully queried and verified ownership snapshot. */
    @Synchronized
    fun replaceOwned(products: List<ProductSpec>) {
        transaction { db ->
            db.delete("owned", null, null)
            products.filter { it.kind != ProductKind.CONSUMABLE }.distinctBy { it.id }
                .forEach { product ->
                    db.insertOrThrow(
                        "owned",
                        null,
                        ContentValues().apply {
                            put("product", product.id); put(
                            "kind",
                            product.kind.name
                        )
                        })
                }
            db.execSQL("UPDATE wallet SET synced=? WHERE id=1", arrayOf(System.currentTimeMillis()))
        }
    }

    private fun balance(db: SQLiteDatabase): Long =
        db.rawQuery("SELECT balance FROM wallet WHERE id=1", null)
            .use { check(it.moveToFirst()); it.getLong(0) }

    private fun transaction(block: (SQLiteDatabase) -> Unit) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            block(db); db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        reload()
    }

    @Synchronized
    private fun reload() {
        val db = readableDatabase
        val owned = db.rawQuery("SELECT product FROM owned", null)
            .use { cursor -> buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) } }
        val synced = db.rawQuery("SELECT synced FROM wallet WHERE id=1", null)
            .use { it.moveToFirst(); it.getLong(0) }
        mutableState.value = CreditState(balance(db), owned, synced)
    }

    companion object {
        const val DATABASE = "offline_billing.db"
    }
}
