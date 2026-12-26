package com.example.base.domain.premium

import kotlinx.coroutines.flow.StateFlow

/** Local simulation only; no receipt, subscription or Play Billing entitlement is claimed. */
interface PremiumRepository {
    val active: StateFlow<Boolean>
    suspend fun purchaseSimulated()
}
