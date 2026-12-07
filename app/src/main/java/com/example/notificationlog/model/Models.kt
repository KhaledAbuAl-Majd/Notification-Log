package com.example.notificationlog.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class GroupMode(val label: String) {
    APP("حسب التطبيق"),
    DAY("حسب اليوم"),
    BOTH("اليوم والتطبيق");

    fun next(): GroupMode = entries[(ordinal + 1) % entries.size]
}

enum class ThemeMode(val key: String, val label: String, val shortLabel: String) {
    SYSTEM("system", "وضع الهاتف", "الهاتف"),
    LIGHT("light", "فاتح", "فاتح"),
    DARK("dark", "داكن", "داكن");

    fun next(): ThemeMode = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class NotificationItem(
    val id: Int = 0,
    val uid: String = "",
    val msgKey: String = "",
    val packageName: String = "",
    val appName: String = "",
    val title: String = "",
    val text: String = "",
    val bigText: String = "",
    val subText: String = "",
    val category: String = "",
    val notifKey: String = "",
    val appIconFile: String = "",
    val avatarFile: String = "",
    val pictureFile: String = "",
    val postTime: Long = 0L,
    val repeatCount: Int = 1
) {
    val fullText: String
        get() = if (bigText.isNotBlank()) bigText else text

    val pictureFiles: List<String>
        get() = pictureFile.split(';').filter { it.isNotBlank() }

    val hasPicture: Boolean
        get() = pictureFiles.isNotEmpty()

    val hasMultiplePictures: Boolean
        get() = pictureFiles.size > 1

    val pictureCountText: String
        get() = "+${pictureFiles.size - 1}"

    val hasRepeat: Boolean
        get() = repeatCount > 1

    val repeatText: String
        get() = "×$repeatCount"

    val hasTitle: Boolean
        get() = title.isNotBlank()

    val hasText: Boolean
        get() = fullText.isNotBlank()

    val hasAvatar: Boolean
        get() = avatarFile.isNotEmpty()

    val hasHeaderRow: Boolean
        get() = hasTitle || hasAvatar

    val hasCategory: Boolean
        get() = category.isNotBlank()

    val hasSubText: Boolean
        get() = subText.isNotBlank()

    val lengthText: String
        get() = "${fullText.length} حرفًا"

    val timeText: String
        get() {
            val ar = Locale("ar")
            val itemCal = Calendar.getInstance().apply { timeInMillis = postTime }
            val todayCal = Calendar.getInstance()
            val isToday = itemCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                itemCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
            val pattern = if (isToday) "h:mm a" else "yyyy/MM/dd  h:mm a"
            return SimpleDateFormat(pattern, ar).format(Date(postTime))
        }

    val detailTime: String
        get() = SimpleDateFormat("yyyy/MM/dd  HH:mm:ss", Locale.US).format(Date(postTime))

    fun toShareText(): String = buildString {
        appendLine(appName)
        if (hasTitle) appendLine(title)
        appendLine(fullText)
        append(timeText)
    }

    fun toDetails(): String = buildString {
        appendLine("التطبيق: $appName")
        appendLine("الحزمة: $packageName")
        appendLine("الوقت: $detailTime")
        appendLine("العنوان: $title")
        appendLine("النص الفرعي: $subText")
        appendLine("التصنيف: $category")
        appendLine("مرفق صورة: ${if (hasPicture) "نعم" else "لا"}")
        if (hasRepeat) appendLine("تكرر: $repeatCount مرة")
        appendLine("طول النص: ${fullText.length} حرفًا")
        appendLine()
        append(fullText)
    }
}

sealed interface ListRow {
    val rowKey: String
}

data class DayRow(
    val title: String,
    val items: List<NotificationItem>
) : ListRow {
    val countText: String get() = "${items.size} إشعار"
    override val rowKey: String get() = "day_$title"
}

data class AppRow(
    val packageName: String,
    val name: String,
    val iconFile: String,
    val items: List<NotificationItem>,
    val scopeKey: String = ""
) : ListRow {
    override val rowKey: String get() = "app_${scopeKey}_$packageName"
}

data class ItemRow(
    val item: NotificationItem
) : ListRow {
    override val rowKey: String get() = "item_${item.id}"
}

data class AppFilterRow(
    val packageName: String,
    val name: String,
    val checked: Boolean
)
