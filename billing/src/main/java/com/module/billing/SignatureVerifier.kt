package com.module.billing

import android.util.Base64
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

/** Play's RSA licensing PUBLIC key; never a service-account/private key. */
class PlaySignatureVerifier(
    private val decode: (String) -> ByteArray = { Base64.decode(it, Base64.DEFAULT) },
) : ReceiptVerifier {
    override fun verify(purchase: BillingPurchase, publicKey: String): Boolean = runCatching {
        if (publicKey.isBlank() || purchase.signature.isBlank()) return false
        val key = KeyFactory.getInstance("RSA").generatePublic(
            X509EncodedKeySpec(decode(publicKey))
        )
        Signature.getInstance("SHA1withRSA").run {
            initVerify(key)
            update(purchase.signedData.toByteArray(Charsets.UTF_8))
            verify(decode(purchase.signature))
        }
    }.getOrDefault(false)
}
