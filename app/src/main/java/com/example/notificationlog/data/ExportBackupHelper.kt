package com.example.notificationlog.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.notificationlog.model.NotificationItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ImportResult(val added: Int, val updated: Int, val media: Int)

object ExportBackupHelper {

    fun export(context: Context, items: List<NotificationItem>, format: String): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val out = File(context.cacheDir, "notifications_$stamp.$format")
        val content = when (format) {
            "csv" -> buildString {
                append("\uFEFF")
                appendLine("الوقت,التطبيق,الحزمة,العنوان,النص,النص الفرعي,التصنيف,مرفق صورة")
                for (i in items) {
                    val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(i.postTime))
                    appendLine(
                        listOf(
                            csv(time), csv(i.appName), csv(i.packageName),
                            csv(i.title), csv(i.fullText), csv(i.subText),
                            csv(i.category), csv(if (i.hasPicture) "نعم" else "لا")
                        ).joinToString(",")
                    )
                }
            }
            "json" -> {
                val arr = JSONArray()
                for (i in items) {
                    val time = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date(i.postTime))
                    arr.put(
                        JSONObject().apply {
                            put("Time", time)
                            put("AppName", i.appName)
                            put("PackageName", i.packageName)
                            put("Title", i.title)
                            put("Text", i.fullText)
                            put("SubText", i.subText)
                            put("Category", i.category)
                            put("HasPicture", i.hasPicture)
                        }
                    )
                }
                arr.toString(2)
            }
            else -> buildString {
                append("\uFEFF")
                for (i in items) {
                    appendLine(i.toDetails())
                    appendLine("-".repeat(40))
                }
            }
        }
        out.writeText(content, Charsets.UTF_8)
        return out
    }

    fun exportBackup(context: Context): File {
        val items = DatabaseHelper.getInstance(context).getAllForExport()
        val arr = JSONArray()
        for (i in items) {
            arr.put(
                JSONObject().apply {
                    put("Uid", i.uid)
                    put("MsgKey", i.msgKey)
                    put("PackageName", i.packageName)
                    put("AppName", i.appName)
                    put("Title", i.title)
                    put("Text", i.text)
                    put("BigText", i.bigText)
                    put("SubText", i.subText)
                    put("Category", i.category)
                    put("Key", i.notifKey)
                    put("AppIconFile", i.appIconFile)
                    put("AvatarFile", i.avatarFile)
                    put("PictureFile", i.pictureFile)
                    put("PostTime", i.postTime)
                }
            )
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val zipFile = File(context.cacheDir, "backup_$stamp.nlbackup")
        if (zipFile.exists()) zipFile.delete()

        ZipOutputStream(FileOutputStream(zipFile)).use { zip ->
            zip.putNextEntry(ZipEntry("data.json"))
            zip.write(arr.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            MediaHelper.dir(context).listFiles()?.forEach { file ->
                if (file.isFile) {
                    zip.putNextEntry(ZipEntry("media/${file.name}"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
        return zipFile
    }

    fun importBackup(context: Context, uri: Uri): ImportResult {
        var jsonText: String? = null
        var mediaCount = 0
        val mediaDir = MediaHelper.dir(context)

        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        when {
                            entry.name == "data.json" -> {
                                jsonText = zip.readBytes().toString(Charsets.UTF_8)
                            }
                            entry.name.startsWith("media/") -> {
                                val fileName = File(entry.name).name
                                val dest = File(mediaDir, fileName)
                                if (!dest.exists()) {
                                    dest.writeBytes(zip.readBytes())
                                    mediaCount++
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } ?: throw IllegalStateException("تعذّر قراءة الملف.")

        val rawJson = jsonText ?: throw IllegalStateException("ملف النسخة الاحتياطية غير صالح.")
        val arr = JSONArray(rawJson)
        val db = DatabaseHelper.getInstance(context)
        var added = 0
        var updated = 0

        for (idx in 0 until arr.length()) {
            val obj = arr.getJSONObject(idx)
            val item = NotificationItem(
                uid = obj.optString("Uid"),
                msgKey = obj.optString("MsgKey"),
                packageName = obj.optString("PackageName"),
                appName = obj.optString("AppName"),
                title = obj.optString("Title"),
                text = obj.optString("Text"),
                bigText = obj.optString("BigText"),
                subText = obj.optString("SubText"),
                category = obj.optString("Category"),
                notifKey = obj.optString("Key"),
                appIconFile = obj.optString("AppIconFile"),
                avatarFile = obj.optString("AvatarFile"),
                pictureFile = obj.optString("PictureFile"),
                postTime = obj.optLong("PostTime")
            )
            if (db.upsertByUid(item)) added++ else updated++
        }
        return ImportResult(added, updated, mediaCount)
    }

    fun shareFile(context: Context, file: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareMultipleImages(context: Context, files: List<File>, title: String) {
        val uris = ArrayList<Uri>()
        for (f in files) {
            if (f.exists()) {
                val copy = File(context.cacheDir, f.name)
                f.copyTo(copy, overwrite = true)
                uris.add(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy))
            }
        }
        if (uris.isEmpty()) return
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun csv(s: String): String = "\"${s.replace("\"", "\"\"")}\""
}
