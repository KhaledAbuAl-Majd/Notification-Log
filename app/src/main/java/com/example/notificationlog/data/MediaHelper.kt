package com.example.notificationlog.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

object MediaHelper {

    fun dir(context: Context): File {
        val folder = File(context.applicationContext.filesDir, "media")
        if (!folder.exists()) folder.mkdirs()
        return folder
    }

    fun file(context: Context, name: String): File = File(dir(context), name)

    fun decodeBitmap(context: Context, name: String, maxDim: Int = 1024): Bitmap? {
        if (name.isBlank()) return null
        val f = file(context, name)
        if (!f.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            var sample = 1
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            while (largest / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(f.absolutePath, opts)
        } catch (_: Exception) {
            null
        }
    }

    fun saveBitmap(context: Context, source: Bitmap?, prefix: String, jpeg: Boolean, maxSide: Int): String {
        if (source == null) return ""
        return try {
            val side = maxOf(source.width, source.height)
            val bmp = if (side > maxSide) {
                val scale = maxSide.toDouble() / side
                Bitmap.createScaledBitmap(
                    source,
                    maxOf(1, (source.width * scale).toInt()),
                    maxOf(1, (source.height * scale).toInt()),
                    true
                )
            } else {
                source
            }

            val out = ByteArrayOutputStream()
            val format = if (jpeg) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
            bmp.compress(format, if (jpeg) 90 else 100, out)
            val bytes = out.toByteArray()

            val digest = MessageDigest.getInstance("SHA-1").digest(bytes)
            val hex = digest.joinToString("") { "%02X".format(it) }.take(16)
            val ext = if (jpeg) "jpg" else "png"
            val name = "${prefix}_${hex}.$ext"
            val target = file(context, name)
            if (target.exists()) {
                target.setLastModified(System.currentTimeMillis())
            } else {
                target.writeBytes(bytes)
            }
            name
        } catch (_: Exception) {
            ""
        }
    }

    fun saveToGallery(context: Context, path: File): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !path.exists()) return false
        return try {
            val resolver = context.contentResolver
            val mime = if (path.name.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, path.name)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NotificationLog")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                path.inputStream().use { input -> input.copyTo(out) }
            } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }
}
