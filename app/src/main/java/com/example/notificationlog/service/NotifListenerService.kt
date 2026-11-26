package com.example.notificationlog.service

import android.app.Notification
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.notificationlog.data.AppSettings
import com.example.notificationlog.data.DatabaseHelper
import com.example.notificationlog.data.MediaHelper
import com.example.notificationlog.model.NotificationItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Objects
import java.util.concurrent.Executors

class NotifListenerService : NotificationListenerService() {

    companion object {
        const val ACTION_NOTIFICATION_ADDED = "com.example.notificationlog.NOTIFICATION_ADDED"
        private val executor = Executors.newSingleThreadExecutor()
        private val lastByKey = HashMap<String, Pair<Int, Int>>()
        private val iconCache = HashMap<String, String>()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        process(sbn, catchUp = false)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val now = SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.US).format(Date())
        AppSettings(this).lastConnected = now
        try {
            activeNotifications?.forEach { process(it, catchUp = true) }
        } catch (_: Exception) {
        }
    }

    override fun onListenerDisconnected() {
        val now = SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.US).format(Date())
        AppSettings(this).lastDisconnected = now
        super.onListenerDisconnected()
        requestRebind(ComponentName(this, NotifListenerService::class.java))
    }

    @Suppress("DEPRECATION")
    private fun process(sbn: StatusBarNotification?, catchUp: Boolean) {
        try {
            val n = sbn?.notification ?: return
            val pkg = sbn.packageName ?: return
            if (pkg == packageName) return
            if (!AppSettings(this).isAllowed(pkg)) return
            if ((n.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
            if ((n.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

            val extras = n.extras ?: return
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
            val sub = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString() ?: ""
            var big = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""

            val pics = mutableListOf<Bitmap>()

            try {
                val msgs = extras.getParcelableArray("android.messages")
                if (!msgs.isNullOrEmpty()) {
                    val lines = mutableListOf<String>()
                    for (m in msgs) {
                        val b = m as? Bundle ?: continue
                        val who = b.getCharSequence("sender")?.toString()
                        var body = b.getCharSequence("text")?.toString() ?: ""
                        val mime = b.getString("type")
                        val dataUri = b.getParcelable("uri") as? Uri
                        if (mime != null && mime.startsWith("image/") && dataUri != null) {
                            loadUriBitmap(dataUri)?.let { pics.add(it) }
                            if (body.isEmpty()) body = "📷 صورة"
                        }
                        if (body.isNotEmpty()) {
                            lines.add(if (who.isNullOrEmpty()) body else "$who: $body")
                        }
                    }
                    if (lines.isNotEmpty()) big = lines.joinToString("\n")
                }
            } catch (_: Exception) {
            }

            if (big.isEmpty()) {
                val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                if (!textLines.isNullOrEmpty()) {
                    big = textLines.joinToString("\n") { it?.toString() ?: "" }
                }
            }

            if (pics.isEmpty()) {
                try {
                    var pic = extras.getParcelable(Notification.EXTRA_PICTURE) as? Bitmap
                    if (pic == null) {
                        val pi = extras.getParcelable("android.pictureIcon") as? Icon
                        if (pi != null) pic = toBitmap(pi.loadDrawable(this))
                    }
                    if (pic != null) pics.add(pic)
                } catch (_: Exception) {
                }
            }

            val large = try {
                toBitmap(n.getLargeIcon()?.loadDrawable(this))
            } catch (_: Exception) {
                null
            }

            if (title.isBlank() && text.isBlank() && big.isBlank() && pics.isEmpty()) return

            val key = sbn.key ?: ""
            val msgKey = Objects.hash(key, title, text, big).toString()
            val postTime = sbn.postTime
            val appName = getAppName(pkg)
            val category = n.category ?: ""

            executor.execute {
                val db = DatabaseHelper.getInstance(this)
                if (catchUp && db.msgKeyExists(msgKey)) return@execute

                val iconFile = getAppIconFile(pkg)
                val avatarFile = MediaHelper.saveBitmap(this, large, "av", false, 128)
                val pictureFile = pics.map { MediaHelper.saveBitmap(this, it, "pic", true, 1600) }
                    .filter { it.isNotEmpty() }
                    .joinToString(";")

                val fullHash = Objects.hash(pkg, title, text, big, pictureFile)

                if (!catchUp) {
                    val prev = synchronized(lastByKey) { lastByKey[key] }
                    if (prev != null && prev.second == fullHash) {
                        db.incrementRepeat(prev.first, postTime)
                        notifyUi()
                        return@execute
                    }
                }

                val item = NotificationItem(
                    msgKey = msgKey,
                    packageName = pkg,
                    appName = appName,
                    title = title,
                    text = text,
                    bigText = big,
                    subText = sub,
                    category = category,
                    notifKey = key,
                    appIconFile = iconFile,
                    avatarFile = avatarFile,
                    pictureFile = pictureFile,
                    postTime = postTime
                )
                val id = db.add(item)
                synchronized(lastByKey) {
                    if (lastByKey.size > 1000) lastByKey.clear()
                    lastByKey[key] = id to fullHash
                }
                notifyUi()
            }
        } catch (_: Exception) {
        }
    }

    private fun notifyUi() {
        val intent = Intent(ACTION_NOTIFICATION_ADDED).setPackage(packageName)
        sendBroadcast(intent)
    }

    private fun getAppName(pkg: String): String {
        return try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg
        }
    }

    private fun getAppIconFile(pkg: String): String {
        synchronized(iconCache) {
            iconCache[pkg]?.let { return it }
        }
        val name = try {
            MediaHelper.saveBitmap(this, toBitmap(packageManager.getApplicationIcon(pkg)), "ic", false, 96)
        } catch (_: Exception) {
            ""
        }
        synchronized(iconCache) {
            iconCache[pkg] = name
        }
        return name
    }

    private fun loadUriBitmap(uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            val max = maxOf(bounds.outWidth, bounds.outHeight)
            while (max / sample > 2560) sample *= 2
            contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun toBitmap(drawable: Drawable?): Bitmap? {
        if (drawable == null) return null
        if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap
        val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 96
        val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 96
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bmp
    }
}
