package com.example.notificationlog.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.notificationlog.data.AppSettings
import com.example.notificationlog.data.DatabaseHelper
import com.example.notificationlog.data.ExportBackupHelper
import com.example.notificationlog.model.AppRow
import com.example.notificationlog.model.DayRow
import com.example.notificationlog.model.GroupMode
import com.example.notificationlog.model.ItemRow
import com.example.notificationlog.model.ListRow
import com.example.notificationlog.model.NotificationItem
import com.example.notificationlog.model.ThemeMode
import com.example.notificationlog.service.ListenerAccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = DatabaseHelper.getInstance(application)
    private val settings = AppSettings(application)
    private val pageSize = 300

    private var rawItems: List<NotificationItem> = emptyList()
    private var limit = pageSize
    private var searchJob: Job? = null
    private var reloadJob: Job? = null

    var rows by mutableStateOf<List<ListRow>>(emptyList())
        private set

    var search by mutableStateOf("")
        private set

    var mode by mutableStateOf(GroupMode.BOTH)
        private set

    var themeMode by mutableStateOf(settings.themeMode)
        private set

    var displayFilterMode by mutableStateOf(settings.displayFilterMode)
        private set

    var hasAccess by mutableStateOf(true)
        private set

    var batteryRestricted by mutableStateOf(false)
        private set

    var total by mutableIntStateOf(0)
        private set

    var hasMore by mutableStateOf(false)
        private set

    var selectionMode by mutableStateOf(false)
        private set

    var selectedIds by mutableStateOf<Set<Int>>(emptySet())
        private set

    var retentionPromptCount by mutableIntStateOf(0)
        private set

    val isSearching: Boolean
        get() = search.isNotBlank()

    val isDisplayFiltered: Boolean
        get() = displayFilterMode != "off"

    val displayFilterLabel: String
        get() = when (displayFilterMode) {
            "black" -> "عرض: قائمة سوداء"
            "white" -> "عرض: قائمة بيضاء"
            else -> "عرض: الكل"
        }

    val summary: String
        get() = if (hasMore) "الإشعارات: $total   |   المعروض: ${rawItems.size}" else "الإشعارات: $total"

    val deleteAllText: String
        get() = when {
            isSearching -> "حذف نتائج البحث"
            isDisplayFiltered -> "حذف المعروض"
            else -> "حذف الكل"
        }

    val selectedText: String
        get() = "حذف المحدد (${selectedIds.size})"

    init {
        refreshAccess()
        load()
        checkRetention()
    }

    fun refreshAccess() {
        val ctx = getApplication<Application>()
        hasAccess = ListenerAccess.isEnabled(ctx)
        batteryRestricted = !ListenerAccess.isBatteryUnrestricted(ctx)
    }

    fun onSearchChange(value: String) {
        if (search == value) return
        search = value
        limit = pageSize
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300)
            loadSuspend()
        }
    }

    fun onNotificationBroadcast() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch {
            delay(400)
            loadSuspend()
        }
    }

    fun load() {
        viewModelScope.launch { loadSuspend() }
    }

    fun loadMore() {
        limit += pageSize
        load()
    }

    fun cycleMode() {
        mode = mode.next()
        rebuild()
    }

    fun updateThemeMode(newMode: ThemeMode) {
        if (themeMode == newMode) return
        themeMode = newMode
        settings.themeMode = newMode
    }

    fun cycleThemeMode() {
        updateThemeMode(themeMode.next())
    }

    fun cycleDisplayFilterMode() {
        val next = when (displayFilterMode) {
            "off" -> "black"
            "black" -> "white"
            else -> "off"
        }
        displayFilterMode = next
        settings.displayFilterMode = next
        limit = pageSize
        load()
    }

    fun startSelection(itemId: Int) {
        selectionMode = true
        selectedIds = selectedIds + itemId
    }

    fun toggleSelect(itemId: Int) {
        selectedIds = if (itemId in selectedIds) selectedIds - itemId else selectedIds + itemId
    }

    fun endSelection() {
        selectionMode = false
        selectedIds = emptySet()
    }

    fun deleteSelected() {
        val ids = selectedIds
        if (ids.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteIds(ids) }
            endSelection()
            loadSuspend()
        }
    }

    fun deleteGroup(items: List<NotificationItem>) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteIds(items.map { it.id }) }
            loadSuspend()
        }
    }

    fun deleteItem(id: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteIds(listOf(id)) }
            loadSuspend()
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (isSearching || settings.displayFilterMode != "off") {
                    val matches = db.get(search, null).filter { settings.isDisplayAllowed(it.packageName) }
                    db.deleteIds(matches.map { it.id })
                } else {
                    db.deleteAll()
                }
            }
            loadSuspend()
        }
    }

    fun export(format: String, onReady: (File, String) -> Unit) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val items = db.get(search, null).filter { settings.isDisplayAllowed(it.packageName) }
                if (items.isEmpty()) return@withContext null
                ExportBackupHelper.export(getApplication(), items, format)
            } ?: return@launch
            val mime = when (format) {
                "csv" -> "text/csv"
                "json" -> "application/json"
                else -> "text/plain"
            }
            onReady(file, mime)
        }
    }

    fun exportBackup(onReady: (File) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    ExportBackupHelper.exportBackup(getApplication())
                }
                onReady(file)
            } catch (e: Exception) {
                onError(e.message ?: "تعذّر إنشاء النسخة الاحتياطية")
            }
        }
    }

    fun getItemById(id: Int): NotificationItem? {
        return rawItems.firstOrNull { it.id == id } ?: db.getById(id)
    }

    private fun checkRetention() {
        val days = settings.retentionDays
        if (days <= 0) return
        viewModelScope.launch {
            val cutoff = System.currentTimeMillis() - days * 86_400_000L
            val oldCount = withContext(Dispatchers.IO) { db.countOlder(cutoff) }
            if (oldCount == 0) return@launch
            if (settings.retentionAuto) {
                withContext(Dispatchers.IO) { db.deleteOlder(cutoff) }
                loadSuspend()
            } else {
                val today = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                if (settings.lastRetentionPrompt != today) {
                    settings.lastRetentionPrompt = today
                    retentionPromptCount = oldCount
                }
            }
        }
    }

    fun confirmRetentionDelete() {
        val days = settings.retentionDays
        retentionPromptCount = 0
        if (days <= 0) return
        viewModelScope.launch {
            val cutoff = System.currentTimeMillis() - days * 86_400_000L
            withContext(Dispatchers.IO) { db.deleteOlder(cutoff) }
            loadSuspend()
        }
    }

    fun dismissRetentionPrompt() {
        retentionPromptCount = 0
    }

    private suspend fun loadSuspend() {
        val query = search
        displayFilterMode = settings.displayFilterMode
        val result = withContext(Dispatchers.IO) {
            if (settings.displayFilterMode == "off") {
                val list = db.get(query, limit)
                val count = db.count(query)
                list to count
            } else {
                val filtered = db.get(query, null).filter { settings.isDisplayAllowed(it.packageName) }
                filtered.take(limit) to filtered.size
            }
        }
        rawItems = result.first
        total = result.second
        rebuild()
    }

    private fun rebuild() {
        val nameByPkg = rawItems.groupBy { it.packageName }.mapValues { it.value.first().appName }
        val normalized = rawItems.map { it.copy(appName = nameByPkg[it.packageName] ?: it.appName) }
        val built = mutableListOf<ListRow>()

        when (mode) {
            GroupMode.APP -> {
                normalized.groupBy { it.packageName }
                    .values
                    .sortedByDescending { g -> g.maxOf { it.postTime } }
                    .forEach { items ->
                        built.add(AppRow(items[0].packageName, items[0].appName, items[0].appIconFile, items))
                        items.forEach { built.add(ItemRow(it)) }
                    }
            }
            GroupMode.DAY -> {
                normalized.groupBy { dayStart(it.postTime) }
                    .toSortedMap(compareByDescending { it })
                    .forEach { (day, items) ->
                        built.add(DayRow(dayLabel(day), items))
                        items.forEach { built.add(ItemRow(it)) }
                    }
            }
            GroupMode.BOTH -> {
                normalized.groupBy { dayStart(it.postTime) }
                    .toSortedMap(compareByDescending { it })
                    .forEach { (day, dayItems) ->
                        val title = dayLabel(day)
                        built.add(DayRow(title, dayItems))
                        dayItems.groupBy { it.packageName }
                            .values
                            .sortedByDescending { g -> g.maxOf { it.postTime } }
                            .forEach { items ->
                                built.add(AppRow(items[0].packageName, items[0].appName, items[0].appIconFile, items, title))
                                items.forEach { built.add(ItemRow(it)) }
                            }
                    }
            }
        }

        rows = built
        hasMore = rawItems.size < total
    }

    private fun dayStart(millis: Long): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis
    }

    private fun dayLabel(dayMillis: Long): String {
        val today = dayStart(System.currentTimeMillis())
        val yesterday = today - 86_400_000L
        return when (dayMillis) {
            today -> "اليوم"
            yesterday -> "أمس"
            else -> SimpleDateFormat("EEEE d MMMM yyyy", Locale("ar")).format(Date(dayMillis))
        }
    }
}
