package com.example.base.utils

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.example.base.BuildConfig

const val REQUEST_PICK_IMAGE = 1

object OpenUtils {
    fun openPicture(activity: Activity) {
        val intent = Intent()
        intent.type = "image/*"
        intent.action = "android.intent.action.GET_CONTENT"
        activity.startActivityForResult(
            Intent.createChooser(intent, "Select Picture"),
            REQUEST_PICK_IMAGE
        )
    }

    fun openMarket(context: Context, packageName: String) {
        try {
            val i = Intent(Intent.ACTION_VIEW)
            i.data = "market://details?id=$packageName".toUri()
            context.startActivity(i)
        } catch (ex: ActivityNotFoundException) {
            openBrowser(
                context,
                "https://play.google.com/store/apps/details?id=" + BuildConfig.APPLICATION_ID
            )
        }
    }

    fun openGoogleStore(context: Context, nameDeveloper: String) {
        try {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                "https://play.google.com/store/apps/developer?id=$nameDeveloper".toUri()
            )
            context.startActivity(marketIntent)
        } catch (e: java.lang.Exception) {
            e.printStackTrace()
        }
    }

    fun openBrowser(context: Context, url: String) {
        try {
            var mUrl = url
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                mUrl = "https://$url"
            }
            val browserIntent = Intent(Intent.ACTION_VIEW, mUrl.toUri())
            context.startActivity(browserIntent)
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
    }
}