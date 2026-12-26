package com.module.billing

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

object PlayBillingLinks {
    /** User cancels/changes a plan in Google Play. This does not refund a purchase. */
    fun manageSubscription(context: Context, productId: String? = null): Boolean {
        val builder = "https://play.google.com/store/account/subscriptions".toUri().buildUpon()
        if (!productId.isNullOrBlank()) builder.appendQueryParameter("sku", productId)
            .appendQueryParameter("package", context.packageName)
        val uri = builder.build()
        return open(context, uri, preferPlay = true)
    }

    /** Google determines refund eligibility; opening this page never means a refund was issued. */
    fun requestRefund(context: Context): Boolean =
        open(context, "https://support.google.com/googleplay/answer/15574897".toUri(), false)

    private fun open(context: Context, uri: Uri, preferPlay: Boolean): Boolean {
        fun intent() = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (preferPlay) try {
            context.startActivity(intent().setPackage("com.android.vending")); return true
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
        return try {
            context.startActivity(intent()); true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
