package com.example.notificationlog.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.notificationlog.model.NotificationItem
import java.util.UUID

class DatabaseHelper private constructor(private val appContext: Context) :
    SQLiteOpenHelper(appContext, "notifications.db", null, 1) {

    companion object {
        @Volatile
        private var instance: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: DatabaseHelper(context.applicationContext).also { instance = it }
            }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE Notifications (
                Id INTEGER PRIMARY KEY AUTOINCREMENT,
                Uid TEXT NOT NULL,
                MsgKey TEXT NOT NULL,
                PackageName TEXT NOT NULL,
                AppName TEXT NOT NULL,
                Title TEXT NOT NULL,
                Text TEXT NOT NULL,
                BigText TEXT NOT NULL,
                SubText TEXT NOT NULL,
                Category TEXT NOT NULL,
                NotifKey TEXT NOT NULL,
                AppIconFile TEXT NOT NULL,
                AvatarFile TEXT NOT NULL,
                PictureFile TEXT NOT NULL,
                PostTime INTEGER NOT NULL,
                RepeatCount INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_uid ON Notifications(Uid)")
        db.execSQL("CREATE INDEX idx_msgkey ON Notifications(MsgKey)")
        db.execSQL("CREATE INDEX idx_pkg ON Notifications(PackageName)")
        db.execSQL("CREATE INDEX idx_posttime ON Notifications(PostTime)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun add(item: NotificationItem): Int {
        val uid = item.uid.ifEmpty { UUID.randomUUID().toString().replace("-", "") }
        val values = toValues(item.copy(uid = uid))
        return writableDatabase.insert("Notifications", null, values).toInt()
    }

    fun incrementRepeat(id: Int, postTime: Long) {
        writableDatabase.execSQL(
            "UPDATE Notifications SET RepeatCount = RepeatCount + 1, PostTime = ? WHERE Id = ?",
            arrayOf<Any>(postTime, id)
        )
    }

    fun upsertByUid(item: NotificationItem): Boolean {
        val db = writableDatabase
        val existingId = db.rawQuery(
            "SELECT Id FROM Notifications WHERE Uid = ? LIMIT 1",
            arrayOf(item.uid)
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else null }

        return if (existingId == null) {
            db.insert("Notifications", null, toValues(item))
            true
        } else {
            db.update("Notifications", toValues(item), "Id = ?", arrayOf(existingId.toString()))
            false
        }
    }

    fun getById(id: Int): NotificationItem? {
        return readableDatabase.rawQuery(
            "SELECT * FROM Notifications WHERE Id = ? LIMIT 1",
            arrayOf(id.toString())
        ).use { c -> if (c.moveToFirst()) fromCursor(c) else null }
    }

    fun get(search: String?, limit: Int?): List<NotificationItem> {
        val args = mutableListOf<String>()
        val where = buildSearchClause(search, args)
        val limitSql = if (limit != null) " LIMIT $limit" else ""
        val sql = "SELECT * FROM Notifications$where ORDER BY PostTime DESC$limitSql"
        val list = mutableListOf<NotificationItem>()
        readableDatabase.rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) list.add(fromCursor(c))
        }
        return list
    }

    fun getAllForExport(): List<NotificationItem> {
        val list = mutableListOf<NotificationItem>()
        readableDatabase.rawQuery("SELECT * FROM Notifications ORDER BY PostTime ASC", null).use { c ->
            while (c.moveToNext()) list.add(fromCursor(c))
        }
        return list
    }

    fun count(search: String?): Int {
        val args = mutableListOf<String>()
        val where = buildSearchClause(search, args)
        return readableDatabase.rawQuery("SELECT COUNT(*) FROM Notifications$where", args.toTypedArray())
            .use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
    }

    fun msgKeyExists(msgKey: String): Boolean {
        return readableDatabase.rawQuery(
            "SELECT 1 FROM Notifications WHERE MsgKey = ? LIMIT 1",
            arrayOf(msgKey)
        ).use { it.moveToFirst() }
    }

    fun countOlder(cutoff: Long): Int {
        return readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM Notifications WHERE PostTime < ?",
            arrayOf(cutoff.toString())
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
    }

    fun deleteOlder(cutoff: Long) {
        writableDatabase.delete("Notifications", "PostTime < ?", arrayOf(cutoff.toString()))
        cleanupMedia()
    }

    fun deleteRange(fromPostTime: Long, toPostTime: Long) {
        writableDatabase.delete(
            "Notifications",
            "PostTime >= ? AND PostTime <= ?",
            arrayOf(fromPostTime.toString(), toPostTime.toString())
        )
        cleanupMedia()
    }

    fun deleteIds(ids: Collection<Int>) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (id in ids) {
                db.delete("Notifications", "Id = ?", arrayOf(id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        cleanupMedia()
    }

    fun deleteAll() {
        writableDatabase.delete("Notifications", null, null)
        cleanupMedia()
    }

    private fun cleanupMedia() {
        try {
            val used = mutableSetOf<String>()
            readableDatabase.rawQuery(
                "SELECT AppIconFile, AvatarFile, PictureFile FROM Notifications",
                null
            ).use { c ->
                while (c.moveToNext()) {
                    val icon = c.getString(0)
                    val av = c.getString(1)
                    val pics = c.getString(2)
                    if (icon.isNotEmpty()) used.add(icon)
                    if (av.isNotEmpty()) used.add(av)
                    pics.split(';').filter { it.isNotBlank() }.forEach { used.add(it) }
                }
            }
            val cutoff = System.currentTimeMillis() - 60_000L
            MediaHelper.dir(appContext).listFiles()?.forEach { file ->
                if (file.name !in used && file.lastModified() < cutoff) {
                    file.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun buildSearchClause(search: String?, args: MutableList<String>): String {
        if (search.isNullOrBlank()) return ""
        val pattern = "%${search.trim()}%"
        repeat(5) { args.add(pattern) }
        return " WHERE Title LIKE ? OR Text LIKE ? OR BigText LIKE ? OR AppName LIKE ? OR SubText LIKE ?"
    }

    private fun toValues(item: NotificationItem) = ContentValues().apply {
        put("Uid", item.uid)
        put("MsgKey", item.msgKey)
        put("PackageName", item.packageName)
        put("AppName", item.appName)
        put("Title", item.title)
        put("Text", item.text)
        put("BigText", item.bigText)
        put("SubText", item.subText)
        put("Category", item.category)
        put("NotifKey", item.notifKey)
        put("AppIconFile", item.appIconFile)
        put("AvatarFile", item.avatarFile)
        put("PictureFile", item.pictureFile)
        put("PostTime", item.postTime)
        put("RepeatCount", item.repeatCount)
    }

    private fun fromCursor(c: Cursor) = NotificationItem(
        id = c.getInt(c.getColumnIndexOrThrow("Id")),
        uid = c.getString(c.getColumnIndexOrThrow("Uid")),
        msgKey = c.getString(c.getColumnIndexOrThrow("MsgKey")),
        packageName = c.getString(c.getColumnIndexOrThrow("PackageName")),
        appName = c.getString(c.getColumnIndexOrThrow("AppName")),
        title = c.getString(c.getColumnIndexOrThrow("Title")),
        text = c.getString(c.getColumnIndexOrThrow("Text")),
        bigText = c.getString(c.getColumnIndexOrThrow("BigText")),
        subText = c.getString(c.getColumnIndexOrThrow("SubText")),
        category = c.getString(c.getColumnIndexOrThrow("Category")),
        notifKey = c.getString(c.getColumnIndexOrThrow("NotifKey")),
        appIconFile = c.getString(c.getColumnIndexOrThrow("AppIconFile")),
        avatarFile = c.getString(c.getColumnIndexOrThrow("AvatarFile")),
        pictureFile = c.getString(c.getColumnIndexOrThrow("PictureFile")),
        postTime = c.getLong(c.getColumnIndexOrThrow("PostTime")),
        repeatCount = c.getInt(c.getColumnIndexOrThrow("RepeatCount"))
    )
}
