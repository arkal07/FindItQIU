package com.qiu.findit.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.qiu.findit.FindItApp
import com.qiu.findit.R
import com.qiu.findit.model.Item
import com.qiu.findit.ui.ItemDetailActivity

/** Local heads-up notifications for newly posted items. */
object Notifier {
    @SuppressLint("MissingPermission")
    fun newItem(context: Context, item: Item) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(context, ItemDetailActivity::class.java)
            .putExtra(ItemDetailActivity.EXTRA_ID, item.id)
        val pending = PendingIntent.getActivity(
            context, item.id.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val what = if (item.type == Item.TYPE_FOUND) "Found" else "Lost"
        val notification = NotificationCompat.Builder(context, FindItApp.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("$what: ${item.title}")
            .setContentText(if (item.place.isNotBlank()) item.place else item.category)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(context).notify(item.id.hashCode(), notification)
    }
}
