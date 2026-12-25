package com.example.base.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.base.R
import com.example.base.ui.activities.MainActivity
import com.example.base.ui.base.storage.OPEN_APP_FROM_NOTIFICATION_FCM
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.io.IOException

internal const val RC_NOTIFICATION_FCM = 1
internal const val ID_NOTIFICATION_FCM = 96

class MyFirebaseMessagingService : FirebaseMessagingService() {

    @Deprecated("Deprecated in Java")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val notification = remoteMessage.notification
        if (notification != null) {
            val title = notification.title
            val message = notification.body
            val imageUrl = notification.imageUrl
            sendNotification(title, message, imageUrl)
        }
    }

    private fun sendNotification(title: String?, message: String?, uriImage: Uri?) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        intent.putExtra(OPEN_APP_FROM_NOTIFICATION_FCM, true)
        val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.getActivity(
                this,
                RC_NOTIFICATION_FCM,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        } else {
            PendingIntent.getActivity(
                this,
                RC_NOTIFICATION_FCM,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
        val builder =
            NotificationCompat.Builder(this, "fcm_notification_channel")
                .setSmallIcon(R.drawable.ic_notification_small)
                .setDefaults(Notification.DEFAULT_VIBRATE and Notification.DEFAULT_SOUND)
                .setLights(Color.BLUE, 5000, 5000)
                .setAutoCancel(true)
                .setDefaults(NotificationCompat.DEFAULT_VIBRATE)
                .setContentTitle(title ?: "")
                .setContentText(message ?: "")
                .setContentIntent(pendingIntent)
        if (uriImage != null && uriImage.toString() != "") {
            try {
                Glide.with(this).asBitmap().load(uriImage)
                    .listener(object : RequestListener<Bitmap> {
                        override fun onLoadFailed(
                            e: GlideException?,
                            model: Any?,
                            target: Target<Bitmap>,
                            isFirstResource: Boolean
                        ): Boolean {
                            return false
                        }

                        override fun onResourceReady(
                            resource: Bitmap,
                            model: Any,
                            target: Target<Bitmap>?,
                            dataSource: DataSource,
                            isFirstResource: Boolean
                        ): Boolean {
                            builder.setStyle(
                                NotificationCompat.BigPictureStyle().bigPicture(resource)
                                    .setSummaryText(message)
                            )
                            val notificationManager =
                                getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                            createNotificationChannel(
                                this@MyFirebaseMessagingService,
                                notificationManager
                            )
                            notificationManager.notify(ID_NOTIFICATION_FCM, builder.build())
                            return true
                        }
                    }).submit()

            } catch (e: IOException) {
                e.printStackTrace()
            }
        } else {
            val notificationManager =
                getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            createNotificationChannel(
                this@MyFirebaseMessagingService,
                notificationManager
            )
            notificationManager.notify(ID_NOTIFICATION_FCM, builder.build())
        }
    }

    private fun createNotificationChannel(
        context: Context,
        notificationManager: NotificationManager
    ) {
        // Create the NotificationChannel, but only on API 26+ because
        // the NotificationChannel class is new and not in the support library
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = context.getString(R.string.app_name)
            val descriptionText = context.getString(R.string.app_name)
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(
                "fcm_notification_channel",
                name,
                importance
            ).apply {
                description = descriptionText
            }
            notificationManager.createNotificationChannel(channel)
        }
    }
}